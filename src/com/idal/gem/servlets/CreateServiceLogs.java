/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.servlets;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.commons.collections.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.idal.gem.entities.Duration;
import com.idal.gem.entities.ServiceLog;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.JSONUtility;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.TransactionManager;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0 Servlet implementation class CreateServiceLogs
 * 
 */
@WebServlet("/CreateServiceLogs")
public class CreateServiceLogs extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger logger = LogManager.getLogger(CreateServiceLogs.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public CreateServiceLogs() {
		super();
	}

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		response.getWriter().append("Served at: ").append(request.getContextPath());
		doPost(request, response);
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		doCreateServiceLogs(request, response);
	}

	/**
	 * This method is used to generate logging cycles logs
	 * 
	 * @param request
	 * @param response
	 */
	@SuppressWarnings({ "rawtypes", "unchecked" })
	private void doCreateServiceLogs(HttpServletRequest request, HttpServletResponse response) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in doCreateServiceLogs : ");
		}

		TransactionManager lTransactionManager = null;
		Connection lConnection = null;
		try {
			lTransactionManager = new TransactionManager();
			lTransactionManager.begin();
			lConnection = ServiceUtil.getInstance().getConnection();
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			lmDataAccessObject.setConnection(lConnection);
			// Generate logging cycles
			IOrderService lOrderService = new OrderServiceImpl();
			SimpleDateFormat lDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
			StringBuilder lLoggingQuery = new StringBuilder();
			lLoggingQuery.append("select sl.*, o.end_date as contract_end_date, ");
			lLoggingQuery.append("oi.log_params as oi_log_params, ");
			lLoggingQuery.append("oi.log_level as oi_log_level, oi.quantity as oi_quantity ");
			lLoggingQuery.append("from service_log sl ");
			lLoggingQuery.append("inner join `order` o on sl.contract_number = o.contract_number ");
			lLoggingQuery.append("inner join orderitem oi on sl.order_item_id = oi.id and sl.contract_number = oi.contract_number ");
			// lLoggingQuery.append("where date(o.end_date) > date(now()) ");// need to re check
			lLoggingQuery.append("where date(sl.end_date) <= curdate() and sl.isNextCreated = 'N' ");
			lLoggingQuery.append("and o.wfStage != 'OrderCancelled' limit 5000");
			LMDataAccessObject lmDataAccessObjectForLogging = new LMDataAccessObject();
			List<HashMap<String, Object>> lLoggingQueryResult = lmDataAccessObjectForLogging.fetchValues(lLoggingQuery.toString(),
					null);
			if (CollectionUtils.isNotEmpty(lLoggingQueryResult)) {
				logger.debug("lLoggingQueryResult.size() = " + lLoggingQueryResult.size());
				for (HashMap<String, Object> lLoggingMap : lLoggingQueryResult) {
					int lLastLogCycleId = Integer.parseInt(lLoggingMap.get("service_log_id").toString());
					String lCurrentAggregateCycleId = lLoggingMap.get("aggregate_cycle_id").toString();
					String lContractNumber = String.valueOf(lLoggingMap.get("contract_number"));
					Date lContractEndDate = StringUtils
							.getDateFromString(lLoggingMap.get("contract_end_date").toString(), "yyyy-MM-dd");
					ServiceLog lServiceLog = new ServiceLog();
					String lLastLogCycleEndDateAsString = lLoggingMap.get("end_date").toString();
					Date lLastLogCycleEndDate = lDateFormat.parse(lLastLogCycleEndDateAsString);
					if (StringUtils.isNotBlank(lLoggingMap.get("oi_log_level").toString()) && lLoggingMap
							.get("oi_log_level").toString().equalsIgnoreCase(WorkflowConstants.CONSUMABLE_UNIT)) {
						Map<String, String> lConsumableDataMap = this.getConsumableUnitData(lContractNumber,
								lLoggingMap.get("order_item_id").toString(),
								lLoggingMap.get("consignee_arx_id").toString(), lLoggingMap.get("slot_id").toString());
						if (lConsumableDataMap != null && lConsumableDataMap.size() > 0) {
							lServiceLog.setConsumable_unit_id(
									lConsumableDataMap.get(lLoggingMap.get("consignee_arx_id").toString() + "##"
											+ lLoggingMap.get("slot_id").toString()));
							lServiceLog.setSlot_id(lLoggingMap.get("slot_id").toString());
						}
					}
					lServiceLog.setContract_number(lContractNumber);
					lServiceLog.setOrder_item_id(String.valueOf(lLoggingMap.get("order_item_id")));
					lServiceLog.setConsignee_arx_id(lLoggingMap.get("consignee_arx_id").toString());
					Date lLogCycleStartDate = DateUtility.addOrSubtractDays(lLastLogCycleEndDate, 2);
					Date lLogCycleEndDate = DateUtility
							.getEndDateByDuration(lLastLogCycleEndDate,
									new Duration(String.valueOf(lLoggingMap.get("logging_frequency_unit")),
											Integer.parseInt(lLoggingMap.get("logging_frequency_value").toString())),
									true);
					boolean isNextCreated = false;
					Date lComparableLogEndDate = StringUtils
							.getDateFromString(StringUtils.getDateAsString(lLogCycleEndDate), "yyyy-MM-dd");
					if (lComparableLogEndDate != null && lContractEndDate != null
							&& lComparableLogEndDate.after(lContractEndDate)) {
						lLogCycleEndDate = lContractEndDate;
						isNextCreated = true;
						logger.debug("lLogCycleEndDate : " + lLogCycleEndDate + " : lContractEndDate : " + lContractEndDate + " : isNextCreated : " + isNextCreated);
					}
					lServiceLog.setStart_date(lLogCycleStartDate);
					lServiceLog.setEnd_date(lLogCycleEndDate);
					JsonElement lSellerEnteredData = new JsonParser().parse(JSONUtility
							.getSellerEnteredDataFromLogParams(String.valueOf(lLoggingMap.get("oi_log_params")),
									String.valueOf(lLoggingMap.get("oi_log_level")),
									Integer.parseInt(lLoggingMap.get("oi_quantity").toString()), lLogCycleStartDate)
							.toString());
					lServiceLog.setSeller_entered_data(lSellerEnteredData);
					lServiceLog.setConsignee_approved_data(lSellerEnteredData);
					lServiceLog.setLogging_frequency_value(
							Integer.parseInt(lLoggingMap.get("logging_frequency_value").toString()));
					lServiceLog.setLogging_frequency_unit(String.valueOf(lLoggingMap.get("logging_frequency_unit")));
					lServiceLog.setWfStage("New");
					lServiceLog.setWfStatus("New");
					lServiceLog.setNextCreated(isNextCreated);

					StringBuilder lAggregateSelectQuery = new StringBuilder();
					lAggregateSelectQuery.append("select ");
					lAggregateSelectQuery.append("aggregate_cycle_end_date, isNextCreated ");
					lAggregateSelectQuery.append("from service_aggregate_cycle ");
					lAggregateSelectQuery.append("where aggregate_cycle_id = ? and is_active = 'Y' ");
					List<String> lAggregateSelectQueryParams = new ArrayList<>();
					lAggregateSelectQueryParams.add(lCurrentAggregateCycleId);
					LMDataAccessObject lmDataAccessObjectForAggregateEnd = new LMDataAccessObject();
					List<HashMap<String, Object>> lAggregateResult = lmDataAccessObjectForAggregateEnd
							.fetchValues(lAggregateSelectQuery.toString(), lAggregateSelectQueryParams);
					if (StringUtils.isNotEmpty(lAggregateResult)) {
						logger.debug("lAggregateResult.size() : " + lAggregateResult.size());
						HashMap<String, Object> lDataMap = lAggregateResult.get(0);
						Date lAggregateEndDate = StringUtils
								.getDateFromString(lDataMap.get("aggregate_cycle_end_date").toString(), "yyyy-MM-dd");
						Date lLogStartDate = StringUtils
								.getDateFromString(StringUtils.getDateAsString(lLogCycleStartDate), "yyyy-MM-dd");
						Date lLogEndDate = StringUtils.getDateFromString(StringUtils.getDateAsString(lLogCycleEndDate),
								"yyyy-MM-dd");
						if (lLogEndDate.after(lAggregateEndDate) && (lAggregateEndDate.after(lLogStartDate))
								|| lAggregateEndDate.equals(lLogStartDate)) {
							lServiceLog.setEnd_date(lAggregateEndDate);
							lLogEndDate = lAggregateEndDate;
							lServiceLog.setAggregate_cycle_id(Integer.parseInt(lCurrentAggregateCycleId));
						}
						/*if (lAggregateEndDate.after(lLogStartDate) && (lAggregateEndDate.after(lLogEndDate))
								|| lAggregateEndDate.equals(lLogEndDate)) {
							lServiceLog.setAggregate_cycle_id(Integer.parseInt(lCurrentAggregateCycleId));
						} else {*/
							StringBuilder lDateWiseAggregateQuery = new StringBuilder();
							lDateWiseAggregateQuery.append("select aggregate_cycle_id, aggregate_cycle_end_date ");
							lDateWiseAggregateQuery.append("from service_aggregate_cycle ");
							lDateWiseAggregateQuery.append("where contract_number = ? ");
							lDateWiseAggregateQuery.append("and order_item_id = ? ");
							lDateWiseAggregateQuery.append("and consignee_arx_id = ? ");
							lDateWiseAggregateQuery.append("and date(?) >= date(aggregate_cycle_start_date) ");
							lDateWiseAggregateQuery.append("and date(?) <= date(aggregate_cycle_end_date) and is_active ='Y' ");
							List<String> lDateWiseAggregateQueryParams = new ArrayList<>();
							lDateWiseAggregateQueryParams.add(lContractNumber);
							lDateWiseAggregateQueryParams.add(String.valueOf(lLoggingMap.get("order_item_id")));
							lDateWiseAggregateQueryParams.add(lLoggingMap.get("consignee_arx_id").toString());
							lDateWiseAggregateQueryParams.add(StringUtils.getDateAsString(lLogCycleStartDate));
							lDateWiseAggregateQueryParams.add(StringUtils.getDateAsString(lLogEndDate));
							List<HashMap<String, Object>> lDateWiseResult = lmDataAccessObjectForAggregateEnd
									.fetchValues(lDateWiseAggregateQuery.toString(), lDateWiseAggregateQueryParams);
							if (StringUtils.isNotEmpty(lDateWiseResult)) {
								logger.debug("lDateWiseResult.size() : " + lDateWiseResult.size());
								HashMap<String, Object> lDateWiseMap = lDateWiseResult.get(0);
								String lDateWiseAggregateCycleId = lDateWiseMap.get("aggregate_cycle_id").toString();
								Date lAggregateCycleEndDate = StringUtils
										.getDateFromString(lDateWiseMap.get("aggregate_cycle_end_date").toString(), "yyyy-MM-dd");
								lServiceLog.setAggregate_cycle_id(Integer.parseInt(lDateWiseAggregateCycleId));
								if (lLogEndDate.after(lAggregateCycleEndDate)) {
									lServiceLog.setEnd_date(lAggregateCycleEndDate);
								}
							}/* else if (lContractAndOrderItemWiseAggregateCycleIdMap
									.get(String.valueOf(lLoggingMap.get("contract_number")) + "##"
											+ String.valueOf(lLoggingMap.get("order_item_id"))) != null) {
								lServiceLog.setAggregate_cycle_id(lContractAndOrderItemWiseAggregateCycleIdMap
										.get(String.valueOf(lLoggingMap.get("contract_number")) + "##"
												+ String.valueOf(lLoggingMap.get("order_item_id"))));// get from parent
							} */else {
								//lServiceLog.setAggregate_cycle_id(Integer.parseInt(lCurrentAggregateCycleId));
								continue;
							}
//						}
					}

					boolean isNextLogNeedToCreate = true;
					Date lLastLogEndDate = StringUtils.getDateFromString(lLoggingMap.get("end_date").toString(),
							"yyyy-MM-dd");
					Date lLogStartDate = StringUtils.getDateFromString(StringUtils.getDateAsString(lLogCycleStartDate),
							"yyyy-MM-dd");
					Date lLogEndDate = StringUtils.getDateFromString(StringUtils.getDateAsString(lLogCycleEndDate),
							"yyyy-MM-dd");
					if (lLastLogEndDate.equals(lLogStartDate) || lLastLogEndDate.equals(lLogEndDate)) {
						isNextLogNeedToCreate = false;
					}
					logger.debug("isNextLogNeedToCreate : " + isNextLogNeedToCreate);
					if (isNextLogNeedToCreate) {
						JSONObject lCreateLogResponse = lOrderService.createServiceLog(lServiceLog);
						if (lCreateLogResponse.has(WorkflowConstants.RESPONSE_CODE) && lCreateLogResponse
								.getString(WorkflowConstants.RESPONSE_CODE).equalsIgnoreCase(WorkflowConstants.SUCCESS)
								&& lCreateLogResponse.has("service_log_id")) {
							logger.debug("isNextLogNeedToCreate :::: " + isNextLogNeedToCreate);
							// update last log cycle status
							StringBuilder lUpdateLogCycleQuery = new StringBuilder();
							lUpdateLogCycleQuery.append("update service_log ");
							lUpdateLogCycleQuery.append("set isNextCreated = ? ");
							lUpdateLogCycleQuery.append("where service_log_id = ? limit 1");
							List lUpdateQueryParams = new ArrayList<>();
							lUpdateQueryParams.add(true);
							lUpdateQueryParams.add(lLastLogCycleId);
							int numberOfRowUpdated = lmDataAccessObject.executeUpdate(lUpdateLogCycleQuery.toString(),
									lUpdateQueryParams);
							if (numberOfRowUpdated <= 0) {
								logger.fatal("Last log cycle status is not updated");
								throw new SystemException("",
										"Exception in doCreateServiceLogs : last log cycle status is not updated : ");
							}
						} else {
							throw new SystemException("", "Exception in doCreateServiceLogs : log not created : ");
						}
					}
					if (isNextCreated) {
						logger.debug("isNextCreated ::::: " + isNextCreated);
						// update last log cycle status
						StringBuilder lUpdateLogCycleQuery = new StringBuilder();
						lUpdateLogCycleQuery.append("update service_log ");
						lUpdateLogCycleQuery.append("set isNextCreated = ? ");
						lUpdateLogCycleQuery.append("where service_log_id = ? limit 1");
						List lUpdateQueryParams = new ArrayList<>();
						lUpdateQueryParams.add(true);
						lUpdateQueryParams.add(lLastLogCycleId);
						int numberOfRowUpdated = lmDataAccessObject.executeUpdate(lUpdateLogCycleQuery.toString(),
								lUpdateQueryParams);
						if (numberOfRowUpdated <= 0) {
							logger.fatal("Last log cycle status is not updated:");
							throw new SystemException("",
									"Exception in doCreateServiceLogs :: last log cycle status is not updated :: ");
						}
					}
					logger.debug("before commit ::::: " + lLastLogCycleId);
					//commit the transaction
					lTransactionManager.commit();
				}
			}
		} catch (Exception e1) {
			logger.fatal("Exception in doCreateServiceLogs : ", e1);
			try {
				lTransactionManager.rollback();
				try {
					lConnection.close();
				} catch (SQLException sqlException) {
					logger.fatal("Exception while closing the connection : ", sqlException);
				}
			} catch (Exception e2) {
				logger.fatal("Exception while rolling back the transaction : ", e2);
			}
		} finally {
			lTransactionManager.rollback();
			try {
				if (!lConnection.isClosed()) {
					lConnection.close();
				}
			} catch (SQLException sqlException) {
				logger.fatal("Exception while closing the connection : ", sqlException);
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving from doCreateServiceLogs : ");
		}
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private Map<String, String> getConsumableUnitData(String pContractNumber, String pOrderItemId,
			String pConsigneeArxId, String pSlotId) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getConsumableUnitData : ");
		}

		LMDataAccessObject accessObject = new LMDataAccessObject();
		StringBuilder lConsumableUnitQuery = new StringBuilder();
		lConsumableUnitQuery.append("select consumable_unit_data_id, consignee_arx_id, slot ");
		lConsumableUnitQuery.append("from consumable_unit_data ");
		lConsumableUnitQuery.append("where contract_number = ? and ");
		lConsumableUnitQuery.append("order_item_id = ? and ");
		lConsumableUnitQuery.append("consignee_arx_id = ? and ");
		lConsumableUnitQuery.append("slot = ? and ");
		lConsumableUnitQuery.append("is_active = ? ");
		List lConsumableUnitQueryParams = new ArrayList<>();
		lConsumableUnitQueryParams.add(pContractNumber);
		lConsumableUnitQueryParams.add(pOrderItemId);
		lConsumableUnitQueryParams.add(pConsigneeArxId);
		lConsumableUnitQueryParams.add(pSlotId);
		lConsumableUnitQueryParams.add("true");

		Map<String, String> lReturnMap = new HashMap<>();
		List<HashMap<String, Object>> lConsumableUnitDataList = null;
		try {
			lConsumableUnitDataList = accessObject.fetchValues(lConsumableUnitQuery.toString(),
					lConsumableUnitQueryParams);
			if (StringUtils.isNotEmpty(lConsumableUnitDataList)) {
				logger.debug("lConsumableUnitDataList.size() = " + lConsumableUnitDataList.size());
				for (HashMap<String, Object> lConsumableUnitDataMap : lConsumableUnitDataList) {
					lReturnMap.put(
							lConsumableUnitDataMap.get("consignee_arx_id").toString() + "##"
									+ lConsumableUnitDataMap.get("slot").toString(),
							lConsumableUnitDataMap.get("consumable_unit_data_id").toString());
				}
			}
		} catch (Exception e) {
			logger.fatal("Exception in getConsumableUnitData : ", e);
		}

		return lReturnMap;
	}
}
