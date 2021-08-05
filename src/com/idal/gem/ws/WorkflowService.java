/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.ws;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.google.gson.Gson;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.entities.WorkflowConfig;
import com.idal.gem.entities.WorkflowEvent;
import com.idal.gem.entities.WorkflowPK;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.mq.MessageProducerUtility;
import com.idal.gem.tools.JEXLUtil;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.WorkflowConstants;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * 
 */
public class WorkflowService {
	private static final Logger logger = LogManager.getLogger(WorkflowService.class.getName());
	private static final HashMap<WorkflowPK, WorkflowConfig> lWorkflowlist = new HashMap<WorkflowPK, WorkflowConfig>();
	private static final HashMap<String, String> lDBProperty = new HashMap<String, String>();
	private static final Map<String, String> lQueryDetailsProperty = new HashMap<>();
	private static final WorkflowService lWorkflowService = new WorkflowService();

	private WorkflowService() {
		buildCache();
		buildDBPropertyCache();
		buildQueryDetailsCache();
	}

	public static WorkflowService getInstance() {
		return WorkflowService.lWorkflowService;
	}

	public void clearCache() {
		lWorkflowlist.clear();
		lDBProperty.clear();
		lQueryDetailsProperty.clear();
		buildCache();
		buildDBPropertyCache();
		buildQueryDetailsCache();
	}

	public String getDBPropery(String pKey) {
		return lDBProperty.get(pKey);
	}

	public String getQueryDetailsProperty(String pKey) {
		return lQueryDetailsProperty.get(pKey);
	}

	public void buildDBPropertyCache() {
		Connection con = null;
		PreparedStatement pstmt = null;
		ResultSet rs = null;
		try {
			String lConfigQuery = QueryHelper.getQueryByName("get_config_properties");
			con = ServiceUtil.getInstance().getConnection();
			pstmt = con.prepareStatement(lConfigQuery);
			rs = pstmt.executeQuery();
			while (rs.next()) {
				String lKey = rs.getString("key");
				String lValue = rs.getString("value");
				logger.debug(lKey + " == " + lValue);
				lDBProperty.put(lKey, lValue);
			}
			if (logger.isDebugEnabled())
				logger.debug("Rule cache built for workflows");
		} catch (Exception ex) {
			logger.fatal("Unable to load workflow Config", ex);
		} finally {
			try {
				if (pstmt != null) {
					pstmt.close();
				}
				if (con != null) {
					con.close();
					con = null;
				}
			} catch (SQLException e) {
				logger.fatal("Exception in buildCache Workflow service:: ", e);
			}
		}
	}

	public void buildCache() {
		Gson lgson = new Gson();
		Connection lConnection = null;
		PreparedStatement lPreparedStatement = null;
		ResultSet lResultSet = null;
		try {
			String lWorkflowRuleQuery = QueryHelper.getQueryByName("get_workflow_rule");
			lConnection = ServiceUtil.getInstance().getConnection();
			lPreparedStatement = lConnection.prepareStatement(lWorkflowRuleQuery);
			lResultSet = lPreparedStatement.executeQuery();
			while (lResultSet.next()) {
				WorkflowConfig lWrkflowConfig = lgson.fromJson(lResultSet.getString("Rule"), WorkflowConfig.class);
				WorkflowPK lWorkflowPK = lWrkflowConfig.getWorkflowPK();
				lWorkflowlist.put(lWorkflowPK, lWrkflowConfig);
			}
			if (logger.isDebugEnabled())
				logger.debug("Rule cache built for workflows");
		} catch (Exception ex) {
			logger.fatal("Unable to load workflow Config", ex);
		} finally {
			try {
				if (lPreparedStatement != null) {
					lPreparedStatement.close();
				}
				if (lConnection != null) {
					lConnection.close();
					lConnection = null;
				}
			} catch (SQLException e) {
				logger.fatal("Exception in buildCache Workflow service:: ", e);
			}
		}
	}

	public void putWorkflowConfig(WorkflowPK pWorkflowPK, WorkflowConfig pWorkflowConfig) {
		lWorkflowlist.put(pWorkflowPK, pWorkflowConfig);
	}

	public WorkflowConfig getWorkflowConfig(WorkflowPK pWorkflowPK) {
		return lWorkflowlist.get(pWorkflowPK);
	}

	public void removeWorkflowConfig(WorkflowPK pWorkflowPK) {
		lWorkflowlist.remove(pWorkflowPK);
	}

	public boolean route(WFEntity pWFEntity) throws SystemException {
		boolean lResult = false;
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in route :: pWFEntity :: " + pWFEntity);
		}
		try {
			String lwfStage = pWFEntity.getWfStage();
			String lwfStatus = pWFEntity.getWfStatus();
			String lProject = pWFEntity.getProject();
			WorkflowPK lWPK = new WorkflowPK(lProject, lwfStage, lwfStatus);
			WorkflowConfig lWorkflowConfig = this.getWorkflowConfig(lWPK);
			// New Case
			if (pWFEntity.getWfStage().equals("") && pWFEntity.getWfStatus().equals("")) {
				if (pWFEntity.getProject().equals(WorkflowConstants.GEM_ORDER_PROCESS)) {
					pWFEntity.setWfStage("OrderPlaced");
					pWFEntity.setWfStatus("OrderPlaced");
				} else if (pWFEntity.getProject().equals(WorkflowConstants.GEM_SHIPMENT_PROCESS)) {
					pWFEntity.setWfStage("ShipmentDispatched");
					pWFEntity.setWfStatus("ShipmentDispatched");
					pWFEntity.setWfAction("Shipment Dispatched");
				}
				lWPK = new WorkflowPK(lProject, pWFEntity.getWfStage(), pWFEntity.getWfStatus());

				lWorkflowConfig = this.getWorkflowConfig(lWPK);

				if (lWorkflowConfig == null) {
					logger.fatal("lWPK : " + lWPK);
					throw new SystemException("387", "Workflow Config not found");
				}
				pWFEntity.setStageCaption(lWorkflowConfig.getStageCaption());
				pWFEntity.setStatusCaption(lWorkflowConfig.getStatusCaption());
				// excution of entry beans

				if (lWorkflowConfig.getEntryBean() != null) {
					WorkflowEvent[] lEntryBeanArray = lWorkflowConfig.getEntryBean();

					for (WorkflowEvent lBean : lEntryBeanArray) {
						String lBeanName = lBean.getName();
						String lBeanIsSync = lBean.getSync();

						if (lBeanName != null && !lBeanName.equals("")) {
							if (lBeanIsSync != null && !lBeanIsSync.equals("") && lBeanIsSync.equalsIgnoreCase("Y")) {
								IWorkflowEvent lWorkflowEvent = (IWorkflowEvent) ServiceUtil.getInstance()
										.getBean(lBeanName);
								lWorkflowEvent.execute(pWFEntity);
							} else {
								ArrayList<Object> message = new ArrayList<>();
								message.add(lBeanName);
								message.add(pWFEntity);
								MessageProducerUtility.sendMessage(message);
							}
						}
					}
				}
				// end
				return true;
			}
			// end

			if (lWorkflowConfig == null) {
				logger.fatal("lWPK : " + lWPK);
				throw new SystemException("387", "Workflow  Config not found");
			}

			// excution of entry beans
			/*
			 * if (lWorkflowConfig.getEntryBean() != null &&
			 * !(lWorkflowConfig.getEntryBean().equals(""))) { String[]
			 * lEntryBeanArray = lWorkflowConfig.getEntryBean().split(",");
			 * 
			 * for (String lBean : lEntryBeanArray) { IWorkflowEvent
			 * lWorkflowEvent = (IWorkflowEvent)
			 * ServiceUtil.getInstance().getBean(lBean);
			 * lWorkflowEvent.execute(pWFEntity); } } // end
			 */

			lResult = JEXLUtil.getInstance().evaluateWorkflowRule(pWFEntity, lWorkflowConfig);
			if (lWorkflowConfig.getRuleType().equalsIgnoreCase("expression")) {
				if (lResult) {
					pWFEntity.setWfStage(lWorkflowConfig.getTrueStage());
					pWFEntity.setWfStatus(lWorkflowConfig.getTrueStatus());
					pWFEntity.setStageCaption(lWorkflowConfig.getStageCaption());
					pWFEntity.setStatusCaption(lWorkflowConfig.getStatusCaption());
				} else {
					pWFEntity.setWfStage(lWorkflowConfig.getFalseStage());
					pWFEntity.setWfStatus(lWorkflowConfig.getFalseStatus());
				}
			}
			// execution of exit beans;
			if (lWorkflowConfig.getExitBean() != null) {
				WorkflowEvent[] lExitBeanArray = lWorkflowConfig.getExitBean();
				for (WorkflowEvent lBean : lExitBeanArray) {
					String lBeanName = lBean.getName();
					String lBeanIsSync = lBean.getSync();
					if (lBeanName != null && !lBeanName.equals("")) {
						if (lBeanIsSync != null && !lBeanIsSync.equals("") && lBeanIsSync.equalsIgnoreCase("Y")) {
							IWorkflowEvent lWorkflowEvent = (IWorkflowEvent) ServiceUtil.getInstance().getBean(lBeanName);
							lWorkflowEvent.execute(pWFEntity);
						} else {
							ArrayList<Object> message = new ArrayList<>();
							message.add(lBeanName);
							message.add(pWFEntity);
							MessageProducerUtility.sendMessage(message);
						}
					}
				}
			}
			// end
			// execute entry bean of next task
			lwfStage = pWFEntity.getWfStage();
			lwfStatus = pWFEntity.getWfStatus();
			lProject = pWFEntity.getProject();
			WorkflowPK lNextWPK = new WorkflowPK(lProject, lwfStage, lwfStatus);
			WorkflowConfig lNextWorkflowConfig = this.getWorkflowConfig(lNextWPK);
			pWFEntity.setStageCaption(lNextWorkflowConfig.getStageCaption());
			pWFEntity.setStatusCaption(lNextWorkflowConfig.getStatusCaption());
			// execution of exit beans ;
			if (lNextWorkflowConfig.getEntryBean() != null) {
				WorkflowEvent[] lEntryBeanArray = lNextWorkflowConfig.getEntryBean();
				for (WorkflowEvent lBean : lEntryBeanArray) {
					String lBeanName = lBean.getName();
					String lBeanIsSync = lBean.getSync();
					if (lBeanName != null && !lBeanName.equals("")) {
						if (lBeanIsSync != null && !lBeanIsSync.equals("") && lBeanIsSync.equalsIgnoreCase("Y")) {
							IWorkflowEvent lWorkflowEvent = (IWorkflowEvent) ServiceUtil.getInstance().getBean(lBeanName);
							lWorkflowEvent.execute(pWFEntity);
						} else {
							ArrayList<Object> message = new ArrayList<>();
							message.add(lBeanName);
							message.add(pWFEntity);
							MessageProducerUtility.sendMessage(message);
						}
					}
				}
			}
		} catch (ClassCastException cce) {
			logger.fatal("Error in rounting " + cce.getMessage());
			throw new SystemException("104", cce);
		} catch (SystemException se) {
			logger.fatal("Error in rounting " + se.getMessage());
			throw se;
		} catch (Exception ex) {
			logger.fatal("Error in rounting " + ex.getMessage());
			throw new SystemException("100", ex);
		}
		if (logger.isDebugEnabled()) {
			logger.debug("leaving route :: lResult :: " + lResult);
		}
		return lResult;
	}

	public void buildQueryDetailsCache() {
		if (logger.isDebugEnabled())
			logger.debug("Entering in buildQueryDetailsCache : ");

		Connection lConnection = null;
		PreparedStatement lPreparedStatement = null;
		ResultSet lResultSet = null;
		try {
			String lConfigQuery = QueryHelper.getQueryByName("get_query_details");
			lConnection = ServiceUtil.getInstance().getConnection();
			lPreparedStatement = lConnection.prepareStatement(lConfigQuery);
			lResultSet = lPreparedStatement.executeQuery();
			while (lResultSet.next()) {
				String lQueryId = lResultSet.getString("query_id");
				String lAuthToken = lResultSet.getString("auth_token");
				String lQuery = lResultSet.getString("query");
				String lQueryParams = lResultSet.getString("query_params") != null ? lResultSet.getString("query_params") : "";
				String lExtraParams = lResultSet.getString("extra_params") != null ? lResultSet.getString("extra_params") : "";
				String lAdditionalParams = lResultSet.getString("additional_params") != null ? lResultSet.getString("additional_params") : "";
				String lDSName = lResultSet.getString("ds_name");
				if (logger.isDebugEnabled())
					logger.debug(lQueryId + "##" + lAuthToken + " == " + lQuery + "##" + lQueryParams + "##" + lExtraParams + "##" + lAdditionalParams + "##" + lDSName);
				lQueryDetailsProperty.put(lQueryId + "##" + lAuthToken, lQuery + "##" + lQueryParams + "##" + lExtraParams + "##" + lAdditionalParams + "##" + lDSName);
			}
			if (logger.isDebugEnabled())
				logger.debug("Query details cache built successfully");
		} catch (Exception ex) {
			logger.fatal("Exception in buildQueryDetailsCache : ", ex);
		} finally {
			try {
				if (lPreparedStatement != null) {
					lPreparedStatement.close();
				}
				if (lConnection != null) {
					lConnection.close();
					lConnection = null;
				}
			} catch (SQLException e) {
				logger.fatal("Exception in buildQueryDetailsCache ::", e);
			}
		}
		if (logger.isDebugEnabled())
			logger.debug("Leaving in buildQueryDetailsCache : ");
	}
}