/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.servlets;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.ws.rs.core.MediaType;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.StringUtils;
import com.polaris.tools.LMDataAccessObject;
import com.polaris.tools.WebServiceUtil;
import com.sun.jersey.api.client.ClientResponse;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * Servlet implementation class ServiceInvoiceNotification
 * 
 */
@WebServlet("/ServiceInvoiceNotification")
public class ServiceInvoiceNotification extends HttpServlet {
	private static final long serialVersionUID = 3255482688245442108L;
	private static Logger logger = LogManager.getLogger(ServiceInvoiceNotification.class);

	public void doGet(HttpServletRequest request, HttpServletResponse response) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entered in ServiceInvoiceNotification :: ");
		}
		try {
			String quertToGetNotificationData = "select billing_cycle_id, url, `input`, `action` from service_invoice_notification where `is_esign_done` != ?";
			LMDataAccessObject dataAccessObject = new LMDataAccessObject();
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add("0");
			List<HashMap<String, Object>> lResult = dataAccessObject.fetchValues(quertToGetNotificationData, lQueryParams);
			if (lResult != null) {
				for (HashMap<String, Object> lResultRow : lResult) {
					String billingCycleId = lResultRow.get("billing_cycle_id").toString();
					String url = lResultRow.get("url").toString();
					String input = lResultRow.get("input").toString();
					String action = lResultRow.get("action").toString();
					String apiResult = null;
					try {
						String lStrStatus = null;
						/*
						 * apiResult = WebServiceUtil.getResponse(url, input,
						 * WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON,
						 * WorkflowConstants.REQUEST_TYPE_POST);
						 */
						ClientResponse lResponse = WebServiceUtil.getClientResponse(url, input,
								MediaType.APPLICATION_JSON);
						apiResult = lResponse.getEntity(String.class);
						logger.debug("apiResult : " + apiResult);
						JSONObject lJsonObject = new JSONObject(apiResult);
						if (url.contains(ConfigReader.getProperty("paymentSystemInvoicePushURL"))) {
							if (lJsonObject.has("responseCode")
									&& StringUtils.isNotBlank(lJsonObject.getString("responseCode"))) {
								String responseCode = lJsonObject.getString("responseCode");
								lStrStatus = lJsonObject.getString("responseStatus");
								if (logger.isDebugEnabled())
									logger.debug("Service : Payments responseCode : " + responseCode);
//								if (responseCode.equalsIgnoreCase("408") || responseCode.equalsIgnoreCase("906")) {
								if (responseCode.equalsIgnoreCase("906")) {
									updateServiceInvoice(apiResult, "FAILURE", billingCycleId, action, url,
											dataAccessObject);
								} else {
									moveInvoiceToHistory(billingCycleId, url, input, apiResult, "Success", action,
											dataAccessObject);
								}
							} else {
								updateServiceInvoice(apiResult, "EXCEPTION", billingCycleId, action, url,
										dataAccessObject);
							}
						} else {
							if (logger.isDebugEnabled()) {
								logger.debug("Response For BillingCycleId : " + billingCycleId);
							}
							JSONObject lJsonMeta = lJsonObject.getJSONObject("meta");
							if (lJsonMeta != null) {
								lStrStatus = lJsonMeta.getString("result");
								if (lStrStatus.equalsIgnoreCase("success")) {
									moveInvoiceToHistory(billingCycleId, url, input, apiResult, "Success", action,
											dataAccessObject);
								}
								if (lStrStatus.equalsIgnoreCase("invalid_input")) {
									updateServiceInvoice(apiResult, "Invalid_input", billingCycleId, action, url,
											dataAccessObject);
								} else {
									updateServiceInvoice(apiResult, "FAILURE", billingCycleId, action, url,
											dataAccessObject);
								}
							}
						}
					} catch (Exception exception) {
						updateServiceInvoice(apiResult, "EXCEPTION", billingCycleId, action, url, dataAccessObject);
						logger.fatal("Exception while process Service Invoice Notification Row :: ", exception);
					}
				}
			}
		} catch (Exception exception) {
			logger.fatal("Exception while process Service Invoice Notification :: ", exception);
		}
	}

	private void updateServiceInvoice(String apiResult, String status, String billingCycleId, String action, String url,
			LMDataAccessObject dataAccessObject) throws Exception {
		String queryUpdateTable = "update service_invoice_notification set output = ?, `status` = ? where billing_cycle_id = ? and `action` = ? and url = ?";
		List<String> updateQueryParams = new ArrayList<>();
		updateQueryParams.add(apiResult);
		updateQueryParams.add(status);
		updateQueryParams.add(billingCycleId);
		updateQueryParams.add(action);
		updateQueryParams.add(url);
		dataAccessObject.executeUpdate(queryUpdateTable, updateQueryParams);

	}

	private void moveInvoiceToHistory(String billingCycleId, String url, String input, String apiResult, String string,
			String action, LMDataAccessObject dataAccessObject) throws Exception {
		String queryUpdateHistoryTable = "insert into service_invoice_notification_history(billing_cycle_id, url, `input`, `output`, `status`, `action`) values (?,?,?,?,?,?)";
		List<String> historyTableParams = new ArrayList<>();
		historyTableParams.add(billingCycleId);
		historyTableParams.add(url);
		historyTableParams.add(input);
		historyTableParams.add(apiResult);
		historyTableParams.add("Success");
		historyTableParams.add(action);

		int insertedRow = dataAccessObject.executeUpdate(queryUpdateHistoryTable, historyTableParams);
		if (insertedRow == 1) {
			String deleteQuery = "delete from service_invoice_notification where billing_cycle_id = ? and `action` = ? and url = ?";
			List<String> deleteQueryParams = new ArrayList<>();
			deleteQueryParams.add(billingCycleId);
			deleteQueryParams.add(action);
			deleteQueryParams.add(url);
			dataAccessObject.executeUpdate(deleteQuery, deleteQueryParams);
		}

	}
}
