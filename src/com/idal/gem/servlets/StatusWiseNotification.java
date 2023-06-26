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
public class StatusWiseNotification extends HttpServlet {

	private static final long serialVersionUID = -6357130971856537912L;
	private static final Logger LOGGER = LogManager.getLogger(StatusWiseNotification.class.getName());

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in StatusWiseNotification: doGet(): ");
		response.setContentType("text/html");
		String fetch = "getAll";
		if (request.getParameter(WorkflowConstants.FETCH) != null &&  !request.getParameter(WorkflowConstants.FETCH).equals(""))
			fetch = request.getParameter(WorkflowConstants.FETCH);
		String status = WorkflowConstants.NEW;
		if (request.getParameter(WorkflowConstants.STATUS) != null &&  !request.getParameter(WorkflowConstants.STATUS).equals(""))
			status = request.getParameter(WorkflowConstants.STATUS);
		PrintWriter out = response.getWriter();
		try {
			if (fetch.equals("getAll")) {
				out.print(getNotifications(status));
			} else if (fetch.equals("edit")) {
				out.print(editNotification(request));
			} else if (fetch.equals("delete")) {
				out.print(deleteNotification(request));
			} else if (fetch.equals("save")) {
				out.print(saveNotification(request));
			}
		} catch (SystemException e) {
			LOGGER.fatal("Error in StatusWiseNotification: doGet(): ", e);
		}
	}
	
	private String getNotifications(String status) throws SystemException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("entering in getNotifications:");
		}
		StringBuilder sb = new StringBuilder();
		try {
			sb.append("<tr>");
			sb.append("<th class='max-width-shipmentNumber'>Shipment Number</th>");
			sb.append("<th class='max-width-url'>URL</th>");
			sb.append("<th class='max-width-input'>Input</th>");
			sb.append("<th class='max-width-input'>Output</th>");
			sb.append("<th>Status</th>");
			sb.append("<th>Action</th>");
			sb.append(LiteralConstants.TR_CLOSING_TAG);
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String queryForNotification = QueryHelper.getQueryByName("select_shipmentnotification_by_status");
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(status);
			List<HashMap<String, Object>> queryResult = accessObject.fetchValues(queryForNotification, lQueryParam);
			if (CollectionUtils.isNotEmpty(queryResult)) {
				for (HashMap<String, Object> notificationMap : queryResult) {
					sb.append("<tr>");
					sb.append("<td class='max-width-shipmentNumber'>" + notificationMap.get(WorkflowConstants.SHIPMENT_NUMBER) + LiteralConstants.TD_CLOSING_TAG);
					sb.append("<td class='max-width-url'>" + notificationMap.get(LiteralConstants.URL) + LiteralConstants.TD_CLOSING_TAG);
					sb.append("<td class='max-width-input'>" + notificationMap.get(WorkflowConstants.INPUT) + LiteralConstants.TD_CLOSING_TAG);
					sb.append("<td class='max-width-input'>" + notificationMap.get(WorkflowConstants.OUTPUT) + LiteralConstants.TD_CLOSING_TAG);
					sb.append("<td>" + notificationMap.get(WorkflowConstants.STATUS) + LiteralConstants.TD_CLOSING_TAG);
					sb.append("<td><a href='#' title='Edit' onclick=\"return editNotification('"+notificationMap.get(WorkflowConstants.SHIPMENT_NUMBER)+"','"+notificationMap.get(WorkflowConstants.ACTION)+"')\"><i class='fa fa-edit'></i></a>"
							+ " | "
							+ "<a href='#' title='Delete' onclick=\"return showDeleteModal('"+notificationMap.get(WorkflowConstants.SHIPMENT_NUMBER)+"##"+notificationMap.get(WorkflowConstants.ACTION)+"')\"><i class='fa fa-trash'></i></a>"
							+ LiteralConstants.TD_CLOSING_TAG);
					sb.append(LiteralConstants.TR_CLOSING_TAG);
				}
			} else {
				sb.append("<tr>");
				sb.append("<td colspan='6'>No record found</td>");
				sb.append(LiteralConstants.TR_CLOSING_TAG);
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getNotifications: ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		}
		return sb.toString();
	}
	
	private JSONObject editNotification(HttpServletRequest request) throws SystemException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("entering in editNotification:");
		}
		JSONObject jsonObject = new JSONObject();
		try {
			String shipmentNumber = request.getParameter(WorkflowConstants.SHIPMENT_NUMBER_1);
			String action = request.getParameter(WorkflowConstants.ACTION);
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String queryForNotificationForKey = QueryHelper.getQueryByName("select_shipmentnotification_by_shipment_number_and_action");
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(shipmentNumber);
			lQueryParam.add(action);
			List<HashMap<String, Object>> queryResult = accessObject.fetchValues(queryForNotificationForKey, lQueryParam);
			if (CollectionUtils.isNotEmpty(queryResult)) {
				for (HashMap<String, Object> notificationMap : queryResult) {
					jsonObject.put(WorkflowConstants.SHIPMENT_NUMBER_1, notificationMap.get(WorkflowConstants.SHIPMENT_NUMBER));
					jsonObject.put(LiteralConstants.URL, notificationMap.get(LiteralConstants.URL));
					jsonObject.put(WorkflowConstants.INPUT, notificationMap.get(WorkflowConstants.INPUT));
					jsonObject.put(WorkflowConstants.OUTPUT, notificationMap.get(WorkflowConstants.OUTPUT));
					jsonObject.put(WorkflowConstants.STATUS, notificationMap.get(WorkflowConstants.STATUS));
					jsonObject.put(WorkflowConstants.ACTION, notificationMap.get(WorkflowConstants.ACTION));
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in editNotification: ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		}
		return jsonObject;
	}
	
	@SuppressWarnings({ "unchecked", "rawtypes" })
	private int deleteNotification(HttpServletRequest request) throws SystemException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("entering in deleteNotification:");
		}
		int lQueryStatus = 0;
		TransactionManager lTransactionManager = new TransactionManager();
		lTransactionManager.begin();
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		SystemException systemException = new SystemException("500","");
		try {
			String[] keyHidden = request.getParameter("keyHidden").split("##");
			String deleteQuery = QueryHelper.getQueryByName("delete_shipmentnotification");
			List lConfigPropertiesList = new ArrayList();
			lConfigPropertiesList.add(keyHidden[0]);
			lConfigPropertiesList.add(keyHidden[1]);
			lQueryStatus = lMDataAccessObject.executeUpdate(deleteQuery, lConfigPropertiesList);
			if (lQueryStatus == 0) {
				SystemException excOrdertable = new SystemException("919", "");
				systemException.addException(excOrdertable);
			}
			lTransactionManager.commit();
		} catch (Exception e) {
			LOGGER.fatal("Exception in deleteNotification: ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		} finally {
			try {
				lTransactionManager.rollback();
			} catch (Exception e) {
				LOGGER.fatal("Failed to rollback transaction in deleteNotification: ", e);
			}
		}
		return lQueryStatus;
	}
	
	@SuppressWarnings({ "unchecked", "rawtypes" })
	private int saveNotification(HttpServletRequest request) throws SystemException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("entering in saveNotification:");
		}
		int lQueryStatus = 0;
		TransactionManager lTransactionManager = new TransactionManager();
		lTransactionManager.begin();
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		SystemException systemException = new SystemException("500", "");
		boolean isAlreadyExist = false;
		try {
			JSONObject jsonObject = new JSONObject(request.getParameter("dataToSend"));
			String shipmentNumber = jsonObject.getString(WorkflowConstants.SHIPMENT_NUMBER_1);
			String url = jsonObject.getString(LiteralConstants.URL);
			String input = jsonObject.getString(WorkflowConstants.INPUT);
			String output = jsonObject.getString(WorkflowConstants.OUTPUT);
			String status = jsonObject.getString(WorkflowConstants.STATUS);
			String action = jsonObject.getString(WorkflowConstants.ACTION);
			String queryForNotificationForKey = QueryHelper.getQueryByName("select_shipmentnotification_by_shipment_number_and_action");
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(shipmentNumber);
			lQueryParam.add(action);
			List<HashMap<String, Object>> queryResult = lMDataAccessObject.fetchValues(queryForNotificationForKey, lQueryParam);
			if (CollectionUtils.isNotEmpty(queryResult)) {
				for (HashMap<String, Object> notificationMap : queryResult) {
					if (notificationMap.get(WorkflowConstants.SHIPMENT_NUMBER) != null && !notificationMap.get(WorkflowConstants.SHIPMENT_NUMBER).equals(""))
						isAlreadyExist = true;
				}
			}
			String queryForNotification = null;
			List lConfigPropertiesList = null;
			if(isAlreadyExist) {
				lConfigPropertiesList = new ArrayList();
				lConfigPropertiesList.add(url);
				lConfigPropertiesList.add(input);
				lConfigPropertiesList.add(output);
				lConfigPropertiesList.add(status);
				lConfigPropertiesList.add(shipmentNumber);
				lConfigPropertiesList.add(action);
				queryForNotification = QueryHelper.getQueryByName("update_shipmentnotification_by_shipment_number_and_action");
			} else {
				lConfigPropertiesList = new ArrayList();
				lConfigPropertiesList.add(shipmentNumber);
				lConfigPropertiesList.add(url);
				lConfigPropertiesList.add(input);
				lConfigPropertiesList.add(output);
				lConfigPropertiesList.add(status);
				lConfigPropertiesList.add(action);
				queryForNotification = QueryHelper.getQueryByName("insert_shipmentNotification");
			}
			lQueryStatus = lMDataAccessObject.executeUpdate(queryForNotification, lConfigPropertiesList);
			if (lQueryStatus == 0) {
				SystemException excOrdertable = new SystemException("920", "");
				systemException.addException(excOrdertable);
			}
			lTransactionManager.commit();
		} catch (Exception e) {
			LOGGER.fatal("Exception in saveNotification: ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		} finally {
			try {
				lTransactionManager.rollback();
			} catch (Exception e) {
				LOGGER.fatal("Failed to rollback transaction in saveNotification: ", e);
			}
		}
		return lQueryStatus;
	}
}