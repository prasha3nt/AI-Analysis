/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.servlets;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.ws.rs.core.MediaType;

import org.apache.commons.collections.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.TransactionManager;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;
import com.polaris.tools.WebServiceUtil;
import com.sun.jersey.api.client.ClientResponse;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0 Servlet implementation class NotificationMasterRequestHandler
 */
@WebServlet("/NotificationMasterRequestHandler")
public class NotificationMasterRequestHandler extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger logger = LogManager.getLogger(NotificationMasterRequestHandler.class.getName());

	public NotificationMasterRequestHandler() {
		super();

	}

	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		response.setContentType("text/html");
		PrintWriter out = response.getWriter();

		try (BufferedReader br = new BufferedReader(new InputStreamReader(request.getInputStream()))) {
			JSONObject jo = new JSONObject(br.readLine());
			if (jo.has(WorkflowConstants.OPERATION)) {
				if (jo.get(WorkflowConstants.OPERATION).equals("get_records")) {
					if (jo.has("authKey")) {
						String userPassword = jo.getString("authKey");
						if (StringUtils.checkPasswordForConfigJsps(userPassword)) {
							out.print(getQueryFromFilter(jo));
						} else {
							JSONObject invalidPasswordJson = new JSONObject();
							invalidPasswordJson.put("datatable",
									"<tr><td>Invalid Password! Contract to fulfilment Team</td></tr>");
							out.print(invalidPasswordJson.toString());
						}
					} else {
						out.print("Error code NM-1000, Please contact to Order fulfilment team ");
					}
				}
				if (jo.get(WorkflowConstants.OPERATION).equals("edit")) {
					out.print(editRecord(jo));
				}
				if (jo.get(WorkflowConstants.OPERATION).equals("move_to_history")) {
					out.print(moveNotificationToHistory(jo));
				}
				if (jo.get(WorkflowConstants.OPERATION).equals("send_notification")) {
					out.print(sendShipmentNotification(jo));
				}
			}
		} catch (JSONException exception) {

		}
	}

	private String sendShipmentNotification(JSONObject pInputJSON) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in sendShipmentNotification ::  ");
		String lStrStatus = "";
		try {
			if (pInputJSON.has(WorkflowConstants.ACTION_HISTORY) && pInputJSON.has(WorkflowConstants.NUMBER_HISTORY) && pInputJSON.has(WorkflowConstants.URL_HISTORY)
					&& pInputJSON.has(WorkflowConstants.INPUT_HISTORY) && pInputJSON.has(WorkflowConstants.NOTIFICATION_STATUS)
					&& pInputJSON.has(WorkflowConstants.NOTIFICATION_TYPE) && pInputJSON.has("tryCountHistory")
					&& pInputJSON.getString(WorkflowConstants.NOTIFICATION_TYPE).equalsIgnoreCase(WorkflowConstants.SHIPMENT)) {
				String number = pInputJSON.optString(WorkflowConstants.NUMBER_HISTORY);
				String action = pInputJSON.optString(WorkflowConstants.ACTION_HISTORY);
				String url = pInputJSON.optString(WorkflowConstants.URL_HISTORY);
				String input = pInputJSON.optString(WorkflowConstants.INPUT_HISTORY);
				Integer tryCount = Integer.parseInt(pInputJSON.optString("tryCountHistory", "0"));

				ShipmentNotification shipmentNotification = new ShipmentNotification();
				ClientResponse lResponse = WebServiceUtil.getClientResponse(url, input, MediaType.APPLICATION_JSON);
				LMDataAccessObject lDataAccessObject = new LMDataAccessObject();
				String lStrResponse = "";
				try {
					lStrResponse = lResponse.getEntity(String.class);
					if (logger.isDebugEnabled())
						logger.debug("lStrResponse : " + lStrResponse);
					JSONObject lJsonObject = new JSONObject(lStrResponse);
					if (url.contains(ConfigReader.getProperty(LiteralConstants.PAYMENT_SYSTEM_INVOICE_PUSH_URL))) {
						if (lJsonObject.has(WorkflowConstants.RESPONSE_CODE)
								&& StringUtils.isNotBlank(lJsonObject.getString(WorkflowConstants.RESPONSE_CODE))) {
							String lResponseCode = lJsonObject.getString(WorkflowConstants.RESPONSE_CODE);
							lStrStatus = lJsonObject.getString("responseStatus");
							if (logger.isDebugEnabled())
								logger.debug("Payments responseCode : " + lResponseCode + " : responseStatus : "
										+ lStrStatus);
							if (lResponseCode.equalsIgnoreCase("906")) {
								shipmentNotification.updateShipmentNotification(tryCount, lStrResponse, number, action,
										url, lDataAccessObject);
							} else {
								shipmentNotification.moveInvoiceToHistory(lDataAccessObject, number, url, input,
										lStrResponse, lStrStatus, action);
							}
						} else {
							shipmentNotification.updateShipmentNotification(tryCount, lStrResponse, number, action, url,
									lDataAccessObject);
						}
					} else {
						if (lJsonObject.has(LiteralConstants.META)) {
							if (logger.isDebugEnabled())
								logger.debug("infi response meta : " + number);
							JSONObject lJsonMeta = lJsonObject.getJSONObject(LiteralConstants.META);
							if (lJsonMeta.has(LiteralConstants.RESULT)) {
								logger.debug("infi response result : " + number);
								lStrStatus = lJsonMeta.getString(LiteralConstants.RESULT);
								if (lStrStatus.equalsIgnoreCase(WorkflowConstants.EPBG_SUCCESS) || (lJsonMeta.has(WorkflowConstants.RESPONSE_MESSAGE) && (lJsonMeta
										.getString(WorkflowConstants.RESPONSE_MESSAGE).equalsIgnoreCase("Shipment is already created")
										|| lJsonMeta.getString(WorkflowConstants.RESPONSE_MESSAGE)
												.equalsIgnoreCase("Shipment is already invoiced")
										|| lJsonMeta.getString(WorkflowConstants.RESPONSE_MESSAGE)
												.equalsIgnoreCase("Invoice number already found")))) {
									logger.debug("infi response success : " + number);
									shipmentNotification.moveInvoiceToHistory(lDataAccessObject, number, url, input,
											lStrResponse, lStrStatus, action);
								} else if (lStrStatus.equalsIgnoreCase("invalid_input")) {
									logger.debug("infi Response invalid_input : " + number);
									shipmentNotification.updateShipmentNotification(tryCount, lStrResponse, number,
											action, url, lDataAccessObject);
								}
							} else {
								logger.debug("infi response result else : " + number);
								shipmentNotification.updateShipmentNotification(tryCount, lStrResponse, number, action,
										url, lDataAccessObject);
							}
						} else {
							shipmentNotification.updateShipmentNotification(tryCount, lStrResponse, number, action, url,
									lDataAccessObject);
						}
					}
				} catch (Exception e) {
					shipmentNotification.updateShipmentNotification(tryCount, lStrResponse, number, action, url,
							lDataAccessObject);
					logger.fatal("Exception in sendShipmentNotification :: ", e);
				}
			}
		} catch (Exception e) {
			logger.fatal("Exception in sendShipmentNotification : ", e);
		}
		return lStrStatus;
	}

	private String moveNotificationToHistory(JSONObject pInputJSON) {
		String lResponse = "";
		String historyTableName = "";
		String tableName = "";
		String columnName = "";
		System.out.println("sdf");
		TransactionManager transactionManager = new TransactionManager();
		try {
			if (pInputJSON.has(WorkflowConstants.ACTION_HISTORY) && pInputJSON.has(WorkflowConstants.NUMBER_HISTORY) && pInputJSON.has(WorkflowConstants.URL_HISTORY)
					&& pInputJSON.has(WorkflowConstants.INPUT_HISTORY) && pInputJSON.has(WorkflowConstants.NOTIFICATION_TYPE)
					&& pInputJSON.has(WorkflowConstants.NOTIFICATION_STATUS)) {
				String number = pInputJSON.getString(WorkflowConstants.NUMBER_HISTORY);
				String action = pInputJSON.getString(WorkflowConstants.ACTION_HISTORY);
				String url = pInputJSON.getString(WorkflowConstants.URL_HISTORY);
				String input = pInputJSON.getString(WorkflowConstants.INPUT_HISTORY);
				String status = pInputJSON.getString("statusHistory");
				String output = pInputJSON.getString("outputHistory");
				String notificationType = pInputJSON.getString(WorkflowConstants.NOTIFICATION_TYPE);
				String notificationStatus = pInputJSON.getString(WorkflowConstants.NOTIFICATION_STATUS);

				if (notificationType.equalsIgnoreCase(WorkflowConstants.SHIPMENT) && notificationStatus.equalsIgnoreCase("fail")) {
					historyTableName = WorkflowConstants.INVOICE_HISTORY;
					columnName = WorkflowConstants.SHIPMENT_NUMBER;
					tableName = WorkflowConstants.SHIPMENT_NOTIFICATION;
				} else if (notificationType.equalsIgnoreCase(WorkflowConstants.ORDER) && notificationStatus.equalsIgnoreCase("fail")) {
					historyTableName = WorkflowConstants.ORDER_NOTIFICATION_HISTORY;
					columnName = WorkflowConstants.DB_CONTRACT_NUMBER;
					tableName = WorkflowConstants.ORDER_NOTIFICATION;
				}

				StringBuffer lInsertQuery = new StringBuffer();
				lInsertQuery.append("insert into ");
				lInsertQuery.append(historyTableName);
				lInsertQuery.append("(");
				lInsertQuery.append(columnName);
				lInsertQuery.append(", url, input, output, status,action)");
				lInsertQuery.append("values(?,?,?,?,?,?)");
				List<String> lInsertQueryParams = new ArrayList<>();
				lInsertQueryParams.add(number);
				lInsertQueryParams.add(url);
				lInsertQueryParams.add(input);
				lInsertQueryParams.add(output);
				lInsertQueryParams.add(status);
				lInsertQueryParams.add(action);

				StringBuffer lDeleteQuery = new StringBuffer();
				lDeleteQuery.append("delete from ");
				lDeleteQuery.append(tableName);
				lDeleteQuery.append(" where ");
				lDeleteQuery.append(columnName);
				lDeleteQuery.append(" = ?");
				lDeleteQuery.append(" and action = ?");
				lDeleteQuery.append(" limit 1");
				List<String> lDeleteQueryParams = new ArrayList<>();
				lDeleteQueryParams.add(number);
				lDeleteQueryParams.add(action);

				LMDataAccessObject accessObject = new LMDataAccessObject();
				transactionManager.begin();
				Connection connection = ServiceUtil.getInstance().getConnection();
				accessObject.setConnection(connection);
				int insertRow = accessObject.executeUpdate(lInsertQuery.toString(), lInsertQueryParams);
				if (insertRow == 1) {
					int deleteRow = accessObject.executeUpdate(lDeleteQuery.toString(), lDeleteQueryParams);
					if (deleteRow == 1) {
						transactionManager.commit();
						lResponse = "Data Move To History Table ";
					} else {
						transactionManager.rollback();
						lResponse = LiteralConstants.DATA_MOVEMENT_FAILED;
					}
				} else {
					transactionManager.rollback();
					lResponse = LiteralConstants.DATA_MOVEMENT_FAILED;
				}
			}
		} catch (Exception exception) {
			lResponse = LiteralConstants.DATA_MOVEMENT_FAILED;
		} finally {
			transactionManager.rollback();
		}
		return lResponse;
	}

	private String editRecord(JSONObject pInputJSON) {
		String lResponse = "";
		String tableName = "";
		String columnName = "";
		try {
			if (pInputJSON.has(WorkflowConstants.ACTION) && pInputJSON.has(WorkflowConstants.NUMBER) && pInputJSON.has(LiteralConstants.URL) && pInputJSON.has(WorkflowConstants.INPUT)
					&& pInputJSON.has(WorkflowConstants.NOTIFICATION_TYPE) && pInputJSON.has(WorkflowConstants.NOTIFICATION_STATUS)) {
				String number = pInputJSON.getString(WorkflowConstants.NUMBER);
				String action = pInputJSON.getString(WorkflowConstants.ACTION);
				String url = pInputJSON.getString(LiteralConstants.URL);
				String input = pInputJSON.getString(WorkflowConstants.INPUT);
				String notificationType = pInputJSON.getString(WorkflowConstants.NOTIFICATION_TYPE);
				String notificationStatus = pInputJSON.getString(WorkflowConstants.NOTIFICATION_STATUS);

				if (notificationType.equalsIgnoreCase(WorkflowConstants.SHIPMENT) && notificationStatus.equalsIgnoreCase(WorkflowConstants.EPBG_SUCCESS)) {
					tableName = WorkflowConstants.INVOICE_HISTORY;
					columnName = WorkflowConstants.SHIPMENT_NUMBER;
				} else if (notificationType.equalsIgnoreCase(WorkflowConstants.SHIPMENT)
						&& notificationStatus.equalsIgnoreCase("fail")) {
					tableName = WorkflowConstants.SHIPMENT_NOTIFICATION;
					columnName = WorkflowConstants.SHIPMENT_NUMBER;
				} else if (notificationType.equalsIgnoreCase(WorkflowConstants.ORDER)
						&& notificationStatus.equalsIgnoreCase(WorkflowConstants.EPBG_SUCCESS)) {
					tableName = WorkflowConstants.ORDER_NOTIFICATION_HISTORY;
					columnName = WorkflowConstants.DB_CONTRACT_NUMBER;
				} else if (notificationType.equalsIgnoreCase(WorkflowConstants.ORDER) && notificationStatus.equalsIgnoreCase("fail")) {
					tableName = WorkflowConstants.ORDER_NOTIFICATION;
					columnName = WorkflowConstants.DB_CONTRACT_NUMBER;
				}

				StringBuffer lUpdateQuery = new StringBuffer();
				lUpdateQuery.append("update ");
				lUpdateQuery.append(tableName);
				lUpdateQuery.append(" ");
				lUpdateQuery.append("set url = ?, input = ? where ");
				lUpdateQuery.append(columnName);
				lUpdateQuery.append(" = ? and action = ?");
				List<String> lUpdateQueryParams = new ArrayList<>();
				lUpdateQueryParams.add(url);
				lUpdateQueryParams.add(input);
				lUpdateQueryParams.add(number);
				lUpdateQueryParams.add(action);

				LMDataAccessObject accessObject = new LMDataAccessObject();
				int updatedRow = accessObject.executeUpdate(lUpdateQuery.toString(), lUpdateQueryParams);
				if (updatedRow > 0) {
					lResponse = "updated Successfully";
				} else {
					lResponse = "updation fail";
				}
			}
		} catch (Exception exception) {

		}
		return lResponse;
	}

	@SuppressWarnings({ "unchecked", "rawtypes", "unused" })
	private String getQueryFromFilter(JSONObject pInputFilterParams) {
		StringBuilder sb = new StringBuilder();
		StringBuffer lQuery = new StringBuffer();
		StringBuffer countQuery = new StringBuffer();
		StringBuffer paginationDropDownBuffer = new StringBuffer();
		int startNumber = 0;
		int endNumber = 0;
		int totalNumberRecord = 0;
		int numberOfpages = 0;
		String tableName = "";
		List selectQueryParams = new ArrayList<>();
		List countQueryParams = new ArrayList<>();
		try {
			if (pInputFilterParams.has("filter") && pInputFilterParams.has("table_name")
					&& pInputFilterParams.has("pagination") && pInputFilterParams.has(WorkflowConstants.NOTIFICATION_STATUS)) {
				JSONObject pagination = pInputFilterParams.getJSONObject("pagination");
				JSONArray filterArray = pInputFilterParams.getJSONArray("filter");
				tableName = pInputFilterParams.getString("table_name");
				String notificationStatus = pInputFilterParams.getString(WorkflowConstants.NOTIFICATION_STATUS);
				if (tableName.equalsIgnoreCase(WorkflowConstants.SHIPMENT) && notificationStatus.equalsIgnoreCase(WorkflowConstants.EPBG_SUCCESS))
					tableName = WorkflowConstants.INVOICE_HISTORY;
				else if (tableName.equalsIgnoreCase(WorkflowConstants.SHIPMENT) && notificationStatus.equalsIgnoreCase("fail"))
					tableName = WorkflowConstants.SHIPMENT_NOTIFICATION;
				else if (tableName.equalsIgnoreCase(WorkflowConstants.ORDER) && notificationStatus.equalsIgnoreCase(WorkflowConstants.EPBG_SUCCESS))
					tableName = WorkflowConstants.ORDER_NOTIFICATION_HISTORY;
				else if (tableName.equalsIgnoreCase(WorkflowConstants.ORDER) && notificationStatus.equalsIgnoreCase("fail"))
					tableName = WorkflowConstants.ORDER_NOTIFICATION;
				lQuery.append("select * from ");
				lQuery.append(tableName + " ");
				countQuery.append("select count(*) from ");
				countQuery.append(tableName);
				countQuery.append(" as recordCount ");
				if (!filterArray.getJSONObject(0).getString(WorkflowConstants.COLUMN_VALUE).equals("")) {
					lQuery.append(LiteralConstants.WHERE_CLAUSE);
					countQuery.append(LiteralConstants.WHERE_CLAUSE);
					if (filterArray != null) {
						for (int i = 0; i < filterArray.length(); i++) {
							JSONObject filterObject = filterArray.getJSONObject(i);
							if (filterObject != null) {
								if (i == filterArray.length() - 1) {
									lQuery.append(filterObject.getString(WorkflowConstants.COLUMN_NAME));
									lQuery.append(" ");
									lQuery.append(filterObject.getString(WorkflowConstants.OPERATOR));
									lQuery.append(" ");
									lQuery.append("?");
									selectQueryParams.add(filterObject.getString(WorkflowConstants.COLUMN_VALUE));
									lQuery.append(" ");
									countQuery.append(filterObject.getString(WorkflowConstants.COLUMN_NAME));
									countQuery.append(" ");
									countQuery.append(filterObject.getString(WorkflowConstants.OPERATOR));
									countQuery.append(" ");
									countQuery.append("?");
									countQueryParams.add(filterObject.getString(WorkflowConstants.COLUMN_VALUE));
								} else {
									lQuery.append(filterObject.getString(WorkflowConstants.COLUMN_NAME));
									lQuery.append(" ");
									lQuery.append(filterObject.getString(WorkflowConstants.OPERATOR));
									lQuery.append(" ");
									lQuery.append(filterObject.getString(WorkflowConstants.COLUMN_VALUE));
									lQuery.append(" ");
									lQuery.append(filterObject.getString(WorkflowConstants.CONNECTOR));
									lQuery.append(" ");
								}
							}
						}
					}
				}
				if (pagination != null && pagination.has(LiteralConstants.START)) {
					startNumber = pagination.getInt(LiteralConstants.START);
					endNumber = 50;
					lQuery.append("limit ");
					lQuery.append(startNumber);
					lQuery.append(", ");
					lQuery.append(endNumber);
				} else {
					throw new JSONException(WorkflowConstants.INVALID_INPUT);
				}
				LMDataAccessObject accessObject = new LMDataAccessObject();
				try {
					List<HashMap<String, Object>> countResult = accessObject.fetchValues(countQuery.toString(),
							countQueryParams);
					totalNumberRecord = Integer.parseInt(countResult.get(0).get("count(*)").toString());
					if (totalNumberRecord % 50 == 0) {
						numberOfpages = totalNumberRecord / 50;
					} else {
						numberOfpages = (totalNumberRecord / 50) + 1;
					}
					paginationDropDownBuffer.append(
							"<select id = \"startRecord\" class = \"form-control\" onchange = \"onDropDownClickHandler()\">");
					int count = 0;
					for (int i = 0; i <= totalNumberRecord; i = i + 50) {
						if (startNumber == i) {
							paginationDropDownBuffer.append("<option value = " + i + " selected = \"selected\">");
						} else {
							paginationDropDownBuffer.append("<option value = " + i + ">");
						}
						paginationDropDownBuffer.append("page : " + ++count);
						paginationDropDownBuffer.append("</option>");
					}
					paginationDropDownBuffer.append("</select>");
					System.out.println("aaa");
				} catch (Exception exception) {

				}
				sb.append("<tr>");
				if (tableName.equalsIgnoreCase(WorkflowConstants.SHIPMENT_NOTIFICATION) || tableName.equalsIgnoreCase(WorkflowConstants.INVOICE_HISTORY))
					sb.append("<th class='max-width-shipmentNumber'>Shipment Number</th>");
				if (tableName.equalsIgnoreCase(WorkflowConstants.ORDER_NOTIFICATION)
						|| tableName.equalsIgnoreCase(WorkflowConstants.ORDER_NOTIFICATION_HISTORY))
					sb.append("<th class='max-width-shipmentNumber'>Order Number</th>");
				sb.append("<th class='max-width-url'>URL</th>");
				sb.append("<th class='max-width-input'>Input</th>");
				sb.append("<th class='max-width-input'>Output</th>");
				sb.append("<th>Status</th>");
				sb.append("<th>Action</th>");
				sb.append("<th>Try Count</th>");
				sb.append("<th>Modify</th>");
				sb.append(LiteralConstants.TR_CLOSING_TAG);

				try {
					List<HashMap<String, Object>> lResult = accessObject.fetchValues(lQuery.toString(),
							selectQueryParams);
					if (CollectionUtils.isNotEmpty(lResult)) {
						for (HashMap<String, Object> notificationMap : lResult) {
							sb.append("<tr>");
							if (tableName.equalsIgnoreCase(WorkflowConstants.SHIPMENT_NOTIFICATION)
									|| tableName.equalsIgnoreCase(WorkflowConstants.INVOICE_HISTORY))
								sb.append("<td class='max-width-shipmentNumber'>"
										+ notificationMap.get(WorkflowConstants.SHIPMENT_NUMBER) + LiteralConstants.TD_CLOSING_TAG);
							if (tableName.equalsIgnoreCase(WorkflowConstants.ORDER_NOTIFICATION)
									|| tableName.equalsIgnoreCase(WorkflowConstants.ORDER_NOTIFICATION_HISTORY))
								sb.append("<td class='max-width-shipmentNumber'>"
										+ notificationMap.get(WorkflowConstants.DB_CONTRACT_NUMBER) + LiteralConstants.TD_CLOSING_TAG);
							sb.append(
									"<td class='max-width-url' data-toggle=\"modal\" data-target=\"#myModal\" onclick = \"document.getElementById('"
											+ "modelBodyContent" + "').innerHTML ='" + notificationMap.get(LiteralConstants.URL)
											+ "'\">" + notificationMap.get(LiteralConstants.URL) + LiteralConstants.TD_CLOSING_TAG);
							sb.append(
									"<td class='max-width-input' data-toggle=\"modal\" data-target=\"#myModal\" onclick = \"document.getElementById('"
											+ "modelBodyContent" + "').innerHTML ='"
											+ notificationMap.get(WorkflowConstants.INPUT).toString() + "'\">"
											+ notificationMap.get(WorkflowConstants.INPUT) + LiteralConstants.TD_CLOSING_TAG);
							sb.append("<td class='max-width-input'>" + notificationMap.get(WorkflowConstants.OUTPUT) + LiteralConstants.TD_CLOSING_TAG);
							sb.append("<td>" + notificationMap.get(LiteralConstants.STATUS) + LiteralConstants.TD_CLOSING_TAG);
							sb.append("<td>" + notificationMap.get(WorkflowConstants.ACTION) + LiteralConstants.TD_CLOSING_TAG);
							sb.append("<td>" + notificationMap.get(LiteralConstants.TRY_COUNT) + LiteralConstants.TD_CLOSING_TAG);
							sb.append(
									"<td><a href='#' title='Edit' data-toggle=\"modal\" data-target=\"#editModel\" onclick=\"editNotification()\"><i class='fa fa-edit'></i></a>");
							if (notificationStatus.equalsIgnoreCase("fail")) {
								sb.append(" | "
										+ "<a href='#' title='Delete' data-toggle=\"modal\" data-target=\"#moveToHistoryModel\" onclick=\"showSelectedDataInModel()\"><i class='fa fa-trash'></i></a>"
										+ LiteralConstants.TD_CLOSING_TAG);
								sb.append(LiteralConstants.TR_CLOSING_TAG);
							}
						}
					} else {
						sb.append("<tr>");
						sb.append("<td colspan='6'>No record found</td>");
						sb.append(LiteralConstants.TR_CLOSING_TAG);
					}

				} catch (Exception e) {
				}
			}
		} catch (JSONException jsonException) {
		}
		JSONObject lResponse = new JSONObject();
		try {
			lResponse.put("datatable", sb.toString());
			lResponse.put("paginationDropDown", paginationDropDownBuffer.toString());
		} catch (JSONException exception) {

		}
		return lResponse.toString();
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		doGet(request, response);
	}
}
