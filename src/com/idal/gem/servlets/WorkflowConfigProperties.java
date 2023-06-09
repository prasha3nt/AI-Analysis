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
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.commons.collections.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.exception.SystemException;
import com.idal.gem.tools.MessageConstants;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.TransactionManager;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
@WebServlet("/WorkflowConfigProperties")
public class WorkflowConfigProperties extends HttpServlet {

	private static final long serialVersionUID = 3148137304319469444L;
	private static final Logger LOGGER = LogManager.getLogger(WorkflowConfigProperties.class.getName());

	public WorkflowConfigProperties() {
		super();
	}

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		try {
			response.setContentType("text/html");
			PrintWriter out = response.getWriter();
			String fetch = request.getParameter("fetch");
			
			if (fetch.equals("getAll")) {
				String userPassword = request.getParameter("authKey");
				if(StringUtils.checkPasswordForConfigJsps(userPassword))
				{
					out.print(getConfigProperties());
				}
				else
				{
					out.print("Invalid Password");
				}
			} else if (fetch.equals("edit")) {
				out.print(editConfigProperties(request));
			} else if (fetch.equals("delete")) {
				out.print(deleteConfigProperties(request));
			} else if (fetch.equals("save")) {
				String userPassword = request.getParameter("authKey");
				if(StringUtils.checkPasswordForConfigJsps(userPassword))
				{
				out.print(saveConfigProperties(request));
				}
				else
				{
					out.print("Invalid Password");
				}
			}
		} catch (SystemException e) {
			LOGGER.fatal("Exception in doGet: ", e);
		}
	}
	
	private String getConfigProperties() throws SystemException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("entering in getConfigProperties:");
		}
		StringBuilder sb = new StringBuilder();
		try {
			sb.append("<tr>");
			sb.append("<th>WFStage</th>");
			sb.append("<th>WFStatus</th>");
			sb.append("<th>Project</th>");
			sb.append("<th>Rule</th>");
			sb.append("<th>Action</th>");
			sb.append("</tr>");
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String queryForworkflowConfig = QueryHelper.getQueryByName("get_workflow_rule");
			List<HashMap<String, Object>> queryResult = accessObject.fetchValues(queryForworkflowConfig, null);
			if (CollectionUtils.isNotEmpty(queryResult)) {
				for (HashMap<String, Object> workflowConfigMap : queryResult) {
					sb.append("<tr>");
					sb.append("<td>" + workflowConfigMap.get(WorkflowConstants.WF_STAGE) + LiteralConstants.TD_CLOSING_TAG);
					sb.append("<td>" + workflowConfigMap.get(WorkflowConstants.WF_STATUS) + LiteralConstants.TD_CLOSING_TAG);
					sb.append("<td>" + workflowConfigMap.get(WorkflowConstants.WF_PROJECT) + LiteralConstants.TD_CLOSING_TAG);
					sb.append("<td>" + workflowConfigMap.get("Rule") + LiteralConstants.TD_CLOSING_TAG);
					sb.append("<td><a href='#' title='Edit' onclick=\"return editConfig('"+workflowConfigMap.get(WorkflowConstants.WF_STAGE)+"','"+workflowConfigMap.get(WorkflowConstants.WF_STATUS)+"','"+workflowConfigMap.get(WorkflowConstants.WF_PROJECT)+"')\"><i class='fa fa-edit'></i></a>"
							+ " | "
							+ "<a href='#' title='Delete' onclick=\"return showDeleteModal('"+workflowConfigMap.get(WorkflowConstants.WF_STAGE)+"##"+workflowConfigMap.get(WorkflowConstants.WF_STATUS)+"##"+workflowConfigMap.get(WorkflowConstants.WF_PROJECT)+"')\"><i class='fa fa-trash'></i></a>"
							+ LiteralConstants.TD_CLOSING_TAG);
					sb.append("</tr>");
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getConfigProperties: ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		}
		return sb.toString();
	}
	
	private JSONObject editConfigProperties(HttpServletRequest request) throws SystemException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("entering in editConfigProperties:");
		}
		JSONObject jsonObject = new JSONObject();
		try {
			String wfStage = request.getParameter(WorkflowConstants.WF_STAGE_1);
			String wfStatus = request.getParameter(WorkflowConstants.WF_STATUS_1);
			String project = request.getParameter(WorkflowConstants.WF_PROJECT_1);
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String queryForworkflowConfigForKey = QueryHelper.getQueryByName("get_workflow_rule_for_key");
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(wfStage);
			lQueryParam.add(wfStatus);
			lQueryParam.add(project);
			List<HashMap<String, Object>> queryResult = accessObject.fetchValues(queryForworkflowConfigForKey, lQueryParam);
			if (CollectionUtils.isNotEmpty(queryResult)) {
				for (HashMap<String, Object> workflowConfigMap : queryResult) {
					jsonObject.put(WorkflowConstants.WF_STAGE_1, workflowConfigMap.get(WorkflowConstants.WF_STAGE));
					jsonObject.put(WorkflowConstants.WF_STATUS_1, workflowConfigMap.get(WorkflowConstants.WF_STATUS));
					jsonObject.put(WorkflowConstants.WF_PROJECT_1, workflowConfigMap.get(WorkflowConstants.WF_PROJECT));
					jsonObject.put("rule", workflowConfigMap.get("Rule"));
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in editConfigProperties: ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		}
		return jsonObject;
	}
	
	@SuppressWarnings({ "unchecked", "rawtypes" })
	private int deleteConfigProperties(HttpServletRequest request) throws SystemException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("entering in deleteConfigProperties:");
		}
		int lQueryStatus = 0;
		TransactionManager lTransactionManager = new TransactionManager();
		lTransactionManager.begin();
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		SystemException systemException = new SystemException("500","");
		try {
			String[] keyHidden = request.getParameter("keyHidden").split("##");
			String deleteQuery = QueryHelper.getQueryByName("delete_workflow_rule");
			List lConfigPropertiesList = new ArrayList();
			lConfigPropertiesList.add(keyHidden[0]);
			lConfigPropertiesList.add(keyHidden[1]);
			lConfigPropertiesList.add(keyHidden[2]);
			lQueryStatus = lMDataAccessObject.executeUpdate(deleteQuery, lConfigPropertiesList);
			if (lQueryStatus == 0) {
				SystemException excOrdertable = new SystemException("917", "");
				systemException.addException(excOrdertable);
			}
			lTransactionManager.commit();
		} catch (Exception e) {
			LOGGER.fatal("Exception in deleteConfigProperties: ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		} finally {
			try {
				lTransactionManager.rollback();
			} catch (Exception e) {
				LOGGER.fatal("Failed to rollback transaction in deleteConfigProperties: ", e);
			}
		}
		return lQueryStatus;
	}
	
	@SuppressWarnings({ "unchecked", "rawtypes" })
	private int saveConfigProperties(HttpServletRequest request) throws SystemException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("entering in saveConfigProperties:");
		}
		int lQueryStatus = 0;
		TransactionManager lTransactionManager = new TransactionManager();
		lTransactionManager.begin();
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		SystemException systemException = new SystemException("500","");
		boolean isAlreadyExist = false;
		try {
			JSONObject jsonObject = new JSONObject(request.getParameter("dataToSend"));
			String wfStage = jsonObject.getString(WorkflowConstants.WF_STAGE_1);
			String wfStatus = jsonObject.getString(WorkflowConstants.WF_STATUS_1);
			String project = jsonObject.getString(WorkflowConstants.WF_PROJECT_1);
			String rule = jsonObject.getString("rule");
			String queryForworkflowConfigForKey = QueryHelper.getQueryByName("get_workflow_rule_for_key");
			
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(wfStage);
			lQueryParam.add(wfStatus);
			lQueryParam.add(project);
			List<HashMap<String, Object>> queryResult = lMDataAccessObject.fetchValues(queryForworkflowConfigForKey, lQueryParam);
			if (CollectionUtils.isNotEmpty(queryResult)) {
				for (HashMap<String, Object> workflowConfigMap : queryResult) {
					if (workflowConfigMap.get("Rule") != null && !workflowConfigMap.get("Rule").equals(""))
						isAlreadyExist = true;
				}
			}
			List lConfigPropertiesList = new ArrayList();
			lConfigPropertiesList.add(wfStage);
			lConfigPropertiesList.add(wfStatus);
			lConfigPropertiesList.add(project);
			lConfigPropertiesList.add(rule);
			String queryForConfig = null;
			if(isAlreadyExist) {
				queryForConfig = QueryHelper.getQueryByName("update_workflow_rule");
				lConfigPropertiesList.add(wfStage);
				lConfigPropertiesList.add(wfStatus);
				lConfigPropertiesList.add(project);
			} else {
				queryForConfig = QueryHelper.getQueryByName("insert_workflow_rule");
			}
			lQueryStatus = lMDataAccessObject.executeUpdate(queryForConfig, lConfigPropertiesList);
			if (lQueryStatus == 0) {
				SystemException excOrdertable = new SystemException("918", "");
				systemException.addException(excOrdertable);
			}
			lTransactionManager.commit();
		} catch (Exception e) {
			LOGGER.fatal("Exception in saveConfigProperties: ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		} finally {
			try {
				lTransactionManager.rollback();
			} catch (Exception e) {
				LOGGER.fatal("Failed to rollback transaction in saveConfigProperties: ", e);
			}
		}
		return lQueryStatus;
	}
	
}
