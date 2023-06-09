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
import com.idal.gem.service.OrderServiceImpl;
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
@WebServlet("/ConfigProperties")
public class ConfigProperties extends HttpServlet {

	private static final long serialVersionUID = 3148137304319469444L;
	private static final Logger LOGGER = LogManager.getLogger(OrderServiceImpl.class.getName());

	public ConfigProperties() {
		super();
	}

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		response.setContentType("text/html");
		PrintWriter out = response.getWriter();
		String fetch = request.getParameter("fetch");
		
		try {
			if (fetch.equals("getAll")) {
				String authKey = request.getParameter("authKey");
				if(StringUtils.checkPasswordForConfigJsps(authKey))
				{
					out.print(getConfigProperties());
				}
				else
				{
					out.print("<tr><td>Invalid Password</td></tr>");
				}
			} else if (fetch.equals("edit")) {
				out.print(editConfigProperties(request));
			} else if (fetch.equals("delete")) {
				out.print(deleteConfigProperties(request));
			} else if (fetch.equals("save")) {
				String authKey = request.getParameter("authKey");
				if(StringUtils.checkPasswordForConfigJsps(authKey))
				{
					out.print(saveConfigProperties(request));
				}
				else
				{
					out.print("alert('Invalid Password')");
				}
			}
		} catch (SystemException e) {
			e.printStackTrace();
		}
	}
	
	private String getConfigProperties() throws SystemException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("entering in getConfigProperties:");
		}
		StringBuilder sb = new StringBuilder();
		try {
			sb.append("<tr>");
			sb.append("<th>Key</th>");
			sb.append("<th>Value</th>");
			sb.append("<th>isCached</th>");
			sb.append("<th>isActive</th>");
			sb.append("<th>Action</th>");
			sb.append("</tr>");
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String queryForConfigProperties = QueryHelper.getQueryByName("get_config_properties");
			List<HashMap<String, Object>> queryResult = accessObject.fetchValues(queryForConfigProperties, null);
			if (CollectionUtils.isNotEmpty(queryResult)) {
				for (HashMap<String, Object> configPropertiesMap : queryResult) {
					sb.append("<tr>");
					sb.append("<td>" + configPropertiesMap.get("key") + LiteralConstants.TD_CLOSING_TAG);
					sb.append("<td>" + configPropertiesMap.get(WorkflowConstants.VALUE) + LiteralConstants.TD_CLOSING_TAG);
					sb.append("<td>" + configPropertiesMap.get(WorkflowConstants.IS_CACHED) + LiteralConstants.TD_CLOSING_TAG);
					sb.append("<td>" + configPropertiesMap.get(WorkflowConstants.IS_ACTIVE) + LiteralConstants.TD_CLOSING_TAG);
					sb.append("<td><a href='#' title='Edit' onclick=\"return editConfig('"+configPropertiesMap.get("key")+"')\"><i class='fa fa-edit'></i></a>"
							+ " | "
							+ "<a href='#' title='Delete' onclick=\"return showDeleteModal('"+configPropertiesMap.get("key")+"')\"><i class='fa fa-trash'></i></a>"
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
			String key = request.getParameter("key");
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String queryForConfigPropertiesForKey = QueryHelper.getQueryByName("get_config_properties_for_key");
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(key);
			List<HashMap<String, Object>> queryResult = accessObject.fetchValues(queryForConfigPropertiesForKey, lQueryParam);
			if (CollectionUtils.isNotEmpty(queryResult)) {
				for (HashMap<String, Object> configPropertiesMap : queryResult) {
					jsonObject.put("key", configPropertiesMap.get("key"));
					jsonObject.put(WorkflowConstants.VALUE, configPropertiesMap.get(WorkflowConstants.VALUE));
					jsonObject.put(WorkflowConstants.IS_CACHED, configPropertiesMap.get(WorkflowConstants.IS_CACHED));
					jsonObject.put(WorkflowConstants.IS_ACTIVE, configPropertiesMap.get(WorkflowConstants.IS_ACTIVE));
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
			String keyHidden = request.getParameter("keyHidden");
			String deleteQuery = QueryHelper.getQueryByName("delete_config_properties");
			List lConfigPropertiesList = new ArrayList();
			lConfigPropertiesList.add(keyHidden);
			lQueryStatus = lMDataAccessObject.executeUpdate(deleteQuery, lConfigPropertiesList);
			if (lQueryStatus == 0) {
				SystemException excOrdertable = new SystemException("915", "");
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
		SystemException systemException = new SystemException("500", "");
		boolean isAlreadyExist = false;
		try {
			JSONObject jsonObject = new JSONObject(request.getParameter("dataToSend"));
			String key = jsonObject.getString("key");
			String value = jsonObject.getString(WorkflowConstants.VALUE);
			String isCached = jsonObject.getString(WorkflowConstants.IS_CACHED);
			String isActive = jsonObject.getString(WorkflowConstants.IS_ACTIVE);
			String queryForConfigPropertiesForKey = QueryHelper.getQueryByName("get_config_properties_for_key");
			
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(key);
			List<HashMap<String, Object>> queryResult = lMDataAccessObject.fetchValues(queryForConfigPropertiesForKey, lQueryParam);
			if (CollectionUtils.isNotEmpty(queryResult)) {
				for (HashMap<String, Object> configPropertiesMap : queryResult) {
					if (configPropertiesMap.get("key") != null && !configPropertiesMap.get("key").equals(""))
						isAlreadyExist = true;
				}
			}
			String queryForConfig = null;
			if(isAlreadyExist) {
				queryForConfig = QueryHelper.getQueryByName("update_config_properties");
			} else {
				queryForConfig = QueryHelper.getQueryByName("insert_config_properties");
			}
			List lConfigPropertiesList = new ArrayList();
			lConfigPropertiesList.add(value);
			lConfigPropertiesList.add(isCached);
			lConfigPropertiesList.add(isActive);
			lConfigPropertiesList.add(key);
			lQueryStatus = lMDataAccessObject.executeUpdate(queryForConfig, lConfigPropertiesList);
			if (lQueryStatus == 0) {
				SystemException excOrdertable = new SystemException("916", "");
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
