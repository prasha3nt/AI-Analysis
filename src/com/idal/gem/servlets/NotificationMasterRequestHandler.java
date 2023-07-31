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
		BufferedReader br = new BufferedReader(new InputStreamReader(request.getInputStream()));
		try {
			JSONObject jo = new JSONObject(br.readLine());
			if (jo.has("operation")) {
				if (jo.get("operation").equals("get_records")) {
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
				if (jo.get("operation").equals("edit")) {
					out.print(editRecord(jo));
				}
				if (jo.get("operation").equals("move_to_history")) {
					out.print(moveNotificationToHistory(jo));
				}
				if (jo.get("operation").equals("send_notification")) {
					out.print(sendShipmentNotification(jo));
				}
			}
		} catch (JSONException exception) {

		}finally {
			try {
				if (br != null) {
					br.close();
				}
			} catch (Exception e) {
				logger.fatal("Exception in NotificationMasterRequestHandler :: ", e);
			}
		}
	}

	private String sendShipmentNotification(JSONObject pInputJSON) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in sendShipmentNotification ::  ");
		String lStrStatus = "";
		try {
			if (pInputJSON.has("actionHistory") && pInputJSON.has("numberHistory") && pInputJSON.has("urlHistory")
					&& pInputJSON.has("inputHistory") && pInputJSON.has("notificationStatus")
					&& pInputJSON.has("notificationType") && pInputJSON.has("tryCountHistory")
					&& pInputJSON.getString("notificationType").equalsIgnoreCase("shipment")) {
				String number = pInputJSON.optString("numberHistory");
				String action = pInputJSON.optString("actionHistory");
				String url = pInputJSON.optString("urlHistory");
				String input = pInputJSON.optString("inputHistory");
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
					if (url.contains(ConfigReader.getProperty("paymentSystemInvoicePushURL"))) {
						if (lJsonObject.has("responseCode")
								&& StringUtils.isNotBlank(lJsonObject.getString("responseCode"))) {
							String lResponseCode = lJsonObject.getString("responseCode");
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
						if (lJsonObject.has("meta")) {
							if (logger.isDebugEnabled())
								logger.debug("infi response meta : " + number);
							JSONObject lJsonMeta = lJsonObject.getJSONObject("meta");
							if (lJsonMeta.has("result")) {
								logger.debug("infi response result : " + number);
								lStrStatus = lJsonMeta.getString("result");
								if (lStrStatus.equalsIgnoreCase("success") || (lJsonMeta.has("message") && (lJsonMeta
										.getString("message").equalsIgnoreCase("Shipment is already created")
										|| lJsonMeta.getString("message")
												.equalsIgnoreCase("Shipment is already invoiced")
										|| lJsonMeta.getString("message")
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
			if (pInputJSON.has("actionHistory") && pInputJSON.has("numberHistory") && pInputJSON.has("urlHistory")
					&& pInputJSON.has("inputHistory") && pInputJSON.has("notificationType")
					&& pInputJSON.has("notificationStatus")) {
				String number = pInputJSON.getString("numberHistory");
				String action = pInputJSON.getString("actionHistory");
				String url = pInputJSON.getString("urlHistory");
				String input = pInputJSON.getString("inputHistory");
				String status = pInputJSON.getString("statusHistory");
				String output = pInputJSON.getString("outputHistory");
				String notificationType = pInputJSON.getString("notificationType");
				String notificationStatus = pInputJSON.getString("notificationStatus");

				if (notificationType.equalsIgnoreCase("shipment") && notificationStatus.equalsIgnoreCase("fail")) {
					historyTableName = "invoiceHistory";
					columnName = "shipment_number";
					tableName = "shipmentNotification";
				} else if (notificationType.equalsIgnoreCase("order") && notificationStatus.equalsIgnoreCase("fail")) {
					historyTableName = "orderNotificationHistory";
					columnName = WorkflowConstants.DB_CONTRACT_NUMBER;
					tableName = "orderNotification";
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
						lResponse = "Fail To move Data To History Table ";
					}
				} else {
					transactionManager.rollback();
					lResponse = "Fail To move Data To History Table ";
				}
			}
		} catch (Exception exception) {
			lResponse = "Fail To move Data To History Table ";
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
			if (pInputJSON.has("action") && pInputJSON.has("number") && pInputJSON.has("url") && pInputJSON.has("input")
					&& pInputJSON.has("notificationType") && pInputJSON.has("notificationStatus")) {
				String number = pInputJSON.getString("number");
				String action = pInputJSON.getString("action");
				String url = pInputJSON.getString("url");
				String input = pInputJSON.getString("input");
				String notificationType = pInputJSON.getString("notificationType");
				String notificationStatus = pInputJSON.getString("notificationStatus");

				if (notificationType.equalsIgnoreCase("shipment") && notificationStatus.equalsIgnoreCase("success")) {
					tableName = "invoiceHistory";
					columnName = "shipment_number";
				} else if (notificationType.equalsIgnoreCase("shipment")
						&& notificationStatus.equalsIgnoreCase("fail")) {
					tableName = "shipmentNotification";
					columnName = "shipment_number";
				} else if (notificationType.equalsIgnoreCase("order")
						&& notificationStatus.equalsIgnoreCase("success")) {
					tableName = "orderNotificationHistory";
					columnName = WorkflowConstants.DB_CONTRACT_NUMBER;
				} else if (notificationType.equalsIgnoreCase("order") && notificationStatus.equalsIgnoreCase("fail")) {
					tableName = "orderNotification";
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
					&& pInputFilterParams.has("pagination") && pInputFilterParams.has("notificationStatus")) {
				JSONObject pagination = pInputFilterParams.getJSONObject("pagination");
				JSONArray filterArray = pInputFilterParams.getJSONArray("filter");
				tableName = pInputFilterParams.getString("table_name");
				String notificationStatus = pInputFilterParams.getString("notificationStatus");
				if (tableName.equalsIgnoreCase("shipment") && notificationStatus.equalsIgnoreCase("success"))
					tableName = "invoiceHistory";
				else if (tableName.equalsIgnoreCase("shipment") && notificationStatus.equalsIgnoreCase("fail"))
					tableName = "shipmentNotification";
				else if (tableName.equalsIgnoreCase("order") && notificationStatus.equalsIgnoreCase("success"))
					tableName = "orderNotificationHistory";
				else if (tableName.equalsIgnoreCase("order") && notificationStatus.equalsIgnoreCase("fail"))
					tableName = "orderNotification";
				lQuery.append("select * from ");
				lQuery.append(tableName + " ");
				countQuery.append("select count(*) from ");
				countQuery.append(tableName);
				countQuery.append(" as recordCount ");
				if (!filterArray.getJSONObject(0).getString("column_value").equals("")) {
					lQuery.append("where ");
					countQuery.append("where ");
					if (filterArray != null) {
						for (int i = 0; i < filterArray.length(); i++) {
							JSONObject filterObject = filterArray.getJSONObject(i);
							if (filterObject != null) {
								if (i == filterArray.length() - 1) {
									lQuery.append(filterObject.getString("column_name"));
									lQuery.append(" ");
									lQuery.append(filterObject.getString("operator"));
									lQuery.append(" ");
									lQuery.append("?");
									selectQueryParams.add(filterObject.getString("column_value"));
									lQuery.append(" ");
									countQuery.append(filterObject.getString("column_name"));
									countQuery.append(" ");
									countQuery.append(filterObject.getString("operator"));
									countQuery.append(" ");
									countQuery.append("?");
									countQueryParams.add(filterObject.getString("column_value"));
								} else {
									lQuery.append(filterObject.getString("column_name"));
									lQuery.append(" ");
									lQuery.append(filterObject.getString("operator"));
									lQuery.append(" ");
									lQuery.append(filterObject.getString("column_value"));
									lQuery.append(" ");
									lQuery.append(filterObject.getString("connector"));
									lQuery.append(" ");
								}
							}
						}
					}
				}
				if (pagination != null && pagination.has("start")) {
					startNumber = pagination.getInt("start");
					endNumber = 50;
					lQuery.append("limit ");
					lQuery.append(startNumber);
					lQuery.append(", ");
					lQuery.append(endNumber);
				} else {
					throw new JSONException("Invalid input");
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
				if (tableName.equalsIgnoreCase("shipmentNotification") || tableName.equalsIgnoreCase("invoiceHistory"))
					sb.append("<th class='max-width-shipmentNumber'>Shipment Number</th>");
				if (tableName.equalsIgnoreCase("orderNotification")
						|| tableName.equalsIgnoreCase("orderNotificationHistory"))
					sb.append("<th class='max-width-shipmentNumber'>Order Number</th>");
				sb.append("<th class='max-width-url'>URL</th>");
				sb.append("<th class='max-width-input'>Input</th>");
				sb.append("<th class='max-width-input'>Output</th>");
				sb.append("<th>Status</th>");
				sb.append("<th>Action</th>");
				sb.append("<th>Try Count</th>");
				sb.append("<th>Modify</th>");
				sb.append("</tr>");

				try {
					List<HashMap<String, Object>> lResult = accessObject.fetchValues(lQuery.toString(),
							selectQueryParams);
					if (CollectionUtils.isNotEmpty(lResult)) {
						for (HashMap<String, Object> notificationMap : lResult) {
							sb.append("<tr>");
							if (tableName.equalsIgnoreCase("shipmentNotification")
									|| tableName.equalsIgnoreCase("invoiceHistory"))
								sb.append("<td class='max-width-shipmentNumber'>"
										+ notificationMap.get("shipment_number") + LiteralConstants.TD_CLOSING_TAG);
							if (tableName.equalsIgnoreCase("orderNotification")
									|| tableName.equalsIgnoreCase("orderNotificationHistory"))
								sb.append("<td class='max-width-shipmentNumber'>"
										+ notificationMap.get(WorkflowConstants.DB_CONTRACT_NUMBER) + LiteralConstants.TD_CLOSING_TAG);
							sb.append(
									"<td class='max-width-url' data-toggle=\"modal\" data-target=\"#myModal\" onclick = \"document.getElementById('"
											+ "modelBodyContent" + "').innerHTML ='" + notificationMap.get("url")
											+ "'\">" + notificationMap.get("url") + LiteralConstants.TD_CLOSING_TAG);
							sb.append(
									"<td class='max-width-input' data-toggle=\"modal\" data-target=\"#myModal\" onclick = \"document.getElementById('"
											+ "modelBodyContent" + "').innerHTML ='"
											+ notificationMap.get("input").toString() + "'\">"
											+ notificationMap.get("input") + LiteralConstants.TD_CLOSING_TAG);
							sb.append("<td class='max-width-input'>" + notificationMap.get("output") + LiteralConstants.TD_CLOSING_TAG);
							sb.append("<td>" + notificationMap.get("status") + LiteralConstants.TD_CLOSING_TAG);
							sb.append("<td>" + notificationMap.get("action") + LiteralConstants.TD_CLOSING_TAG);
							sb.append("<td>" + notificationMap.get("try_count") + LiteralConstants.TD_CLOSING_TAG);
							sb.append(
									"<td><a href='#' title='Edit' data-toggle=\"modal\" data-target=\"#editModel\" onclick=\"editNotification()\"><i class='fa fa-edit'></i></a>");
							if (notificationStatus.equalsIgnoreCase("fail")) {
								sb.append(" | "
										+ "<a href='#' title='Delete' data-toggle=\"modal\" data-target=\"#moveToHistoryModel\" onclick=\"showSelectedDataInModel()\"><i class='fa fa-trash'></i></a>"
										+ LiteralConstants.TD_CLOSING_TAG);
								sb.append("</tr>");
							}
						}
					} else {
						sb.append("<tr>");
						sb.append("<td colspan='6'>No record found</td>");
						sb.append("</tr>");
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
