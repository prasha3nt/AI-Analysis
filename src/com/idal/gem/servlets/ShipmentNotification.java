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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.ws.rs.core.MediaType;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import com.idal.gem.exception.SystemException;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;
import com.polaris.tools.WebServiceUtil;
import com.sun.jersey.api.client.ClientResponse;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0 Servlet implementation class ShipmentNotification
 */
@WebServlet("/ShipmentNotification")
public class ShipmentNotification extends HttpServlet {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1890749833468358831L;
	private static final Logger LOGGER = LogManager.getLogger(ShipmentNotification.class.getName());
	private static final String RESPONSE_CODE = WorkflowConstants.RESPONSE_CODE;

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public ShipmentNotification() {
		super();
	}

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in ShipmentNotification ::  ");
		Connection lConnection = null;
		try {
			String lQuery = QueryHelper.getQueryByName("select_shipmentnotification");
			List<String> lQueryParams = new ArrayList<>();
			String lRequestId = request.getParameter("reqId");
			
			if (StringUtils.isNotBlank(lRequestId)) {
				switch (lRequestId) {
				case "1":
					lQueryParams.add(WorkflowConstants.NEW);
					lQuery += " AND `url` != ? order by creation_time";
					break;
				case "2":
					lQueryParams.add(WorkflowConstants.PAYMENT_STATUS_FAILURE);
					lQuery += " AND `url` != ? order by creation_time";
					break;
				case "3":
					lQueryParams.add(WorkflowConstants.NEW);
					lQuery += " AND `url` = ? order by creation_time";
					break;
				case "4":
					lQueryParams.add(WorkflowConstants.PAYMENT_STATUS_FAILURE);
					lQuery += " AND `url` = ? order by creation_time";
					break;
				case "5":
					lQueryParams.add(WorkflowConstants.NEW);
					lQuery += " AND `url` != ? AND creation_time <= NOW()-INTERVAL  1 Minute AND creation_time >= NOW()-INTERVAL 1 HOUR ORDER BY creation_time DESC ";
					break;
				case "6":
					lQueryParams.add(WorkflowConstants.NEW);
					lQuery += " AND `url` != ? AND creation_time <= NOW()-INTERVAL  1 HOUR AND creation_time >= NOW()-INTERVAL 2 HOUR ORDER BY creation_time DESC ";
					break;
				case "7":
					lQueryParams.add(WorkflowConstants.NEW);
					lQuery += " AND `url` != ? AND creation_time <= NOW()-INTERVAL  2 HOUR AND creation_time >= NOW()-INTERVAL 3 HOUR ORDER BY creation_time DESC ";
					break;
				case "8":
					lQueryParams.add(WorkflowConstants.NEW);
					lQuery += " AND `url` != ? AND creation_time <= NOW()-INTERVAL  3 HOUR AND creation_time >= NOW()-INTERVAL 4 HOUR ORDER BY creation_time DESC ";
					break;
				case "9":
					lQueryParams.add(WorkflowConstants.NEW);
					lQuery += " AND `url` != ? AND creation_time <= NOW()-INTERVAL  4 HOUR AND creation_time >= NOW()-INTERVAL 5 HOUR ORDER BY creation_time DESC ";
					break;
				case "10":
					lQueryParams.add(WorkflowConstants.NEW);
					lQuery += " AND `url` != ? AND creation_time <= NOW()-INTERVAL  5 HOUR AND creation_time >= NOW()-INTERVAL 6 HOUR ORDER BY creation_time DESC ";
					break;
				case "11":
					lQueryParams.add(WorkflowConstants.NEW);
					lQuery += " AND `url` != ? AND creation_time <= NOW()-INTERVAL  6 HOUR AND creation_time >= NOW()-INTERVAL 7 HOUR ORDER BY creation_time DESC ";
					break;
				case "12":
					lQueryParams.add(WorkflowConstants.NEW);
					lQuery += " AND `url` != ? AND Date(creation_time) = Date(NOW()) ORDER BY creation_time limit 200 ";
					break;
				case "13":
					lQueryParams.add("InProgress");
					lQuery += " AND modification_time <= now() - interval 30 minute  ORDER BY creation_time limit 200 ";
					break;
				default:
					break;
				}
			}
			
			lQueryParams.add("0");
			if (!"13".equalsIgnoreCase(lRequestId)) {
				lQueryParams.add(ConfigReader.getProperty("paymentSystemInvoicePushURL"));
			}

			lConnection = ServiceUtil.getInstance().getConnection();
			LMDataAccessObject lDataAccessObject = new LMDataAccessObject();
			lDataAccessObject.setConnection(lConnection);
			List<HashMap<String, Object>> queryResult = lDataAccessObject.fetchValues(lQuery, lQueryParams);
			if (StringUtils.isNotEmpty(queryResult)) {
				LoggerUtility.printDebugLog(LOGGER, "No of records for lRequestId : %s :: No of records: %s", lRequestId, queryResult.size());
				if(!"13".equalsIgnoreCase(lRequestId)) {
					updateShipmentNotificationStatus(queryResult, lDataAccessObject);
				}
				for (int i = 0; i < queryResult.size(); i++) {
					String lShipmentNumber = queryResult.get(i).get("shipment_number").toString();
					String url = "";
					if (queryResult.get(i).get("url") != null)
						url = queryResult.get(i).get("url").toString();
					String input = "";
					if (queryResult.get(i).get("input") != null)
						input = queryResult.get(i).get("input").toString();
					String action = "";
					if (queryResult.get(i).get("action") != null)
						action = queryResult.get(i).get("action").toString();
					int tryCount = 0;
					tryCount = Integer.parseInt(queryResult.get(i).get("try_count").toString());
					ClientResponse lResponse = WebServiceUtil.getClientResponse(url, input, MediaType.APPLICATION_JSON);
					String lStrResponse = "";
					String lStrStatus = "";
					try {
						lStrResponse = lResponse.getEntity(String.class);
						LoggerUtility.printDebugLog(LOGGER, "lStrResponse : %s", lStrResponse);
						JSONObject lJsonObject = new JSONObject(lStrResponse);
						if (url.contains(ConfigReader.getProperty("paymentSystemInvoicePushURL"))) {
							if (lJsonObject.has(RESPONSE_CODE) 
									&& StringUtils.isNotBlank(lJsonObject.getString(RESPONSE_CODE))) {
								String lResponseCode = lJsonObject.getString(RESPONSE_CODE);
								lStrStatus = lJsonObject.getString("responseStatus");
								LoggerUtility.printDebugLog(LOGGER, "Payments responseCode : %s : responseStatus : %s",lResponseCode, lStrStatus);
								if (lResponseCode.equalsIgnoreCase("906")) {
									updateShipmentNotification(tryCount, lStrResponse, lShipmentNumber, action, url,
											lDataAccessObject);
								} else {
									moveInvoiceToHistory(lDataAccessObject, lShipmentNumber, url, input, lStrResponse,
											lStrStatus, action);
								}
							} else {
								updateShipmentNotification(tryCount, lStrResponse, lShipmentNumber, action, url,
										lDataAccessObject);
							}
						} else {
							if (lJsonObject.has("meta")) {
								LoggerUtility.printDebugLog(LOGGER,"infi response meta : %s", lShipmentNumber);
								JSONObject lJsonMeta = lJsonObject.getJSONObject("meta");
								if (lJsonMeta.has("result")) {
									LOGGER.debug(String.format("infi response result : %s", lShipmentNumber));
									lStrStatus = lJsonMeta.getString("result");
									if (lStrStatus.equalsIgnoreCase("success")
											|| (lJsonMeta.has("message") && (lJsonMeta.getString("message")
													.equalsIgnoreCase("Shipment is already created")
													|| lJsonMeta.getString("message")
															.equalsIgnoreCase("Shipment is already invoiced")
													|| lJsonMeta.getString("message")
															.equalsIgnoreCase("Invoice number already found")))) {
										LOGGER.debug(String.format("infi response success : %s", lShipmentNumber));
										moveInvoiceToHistory(lDataAccessObject, lShipmentNumber, url, input,
												lStrResponse, lStrStatus, action);
									} else if (lStrStatus.equalsIgnoreCase("invalid_input")) {
										LOGGER.debug(String.format("infi Response invalid_input : %s", lShipmentNumber));
										updateShipmentNotification(tryCount, lStrResponse, lShipmentNumber, action, url,
												lDataAccessObject);
									}
								} else {
									LOGGER.debug(String.format("infi response result else : %s", lShipmentNumber));
									updateShipmentNotification(tryCount, lStrResponse, lShipmentNumber, action, url,
											lDataAccessObject);
								}
							} else {
								LOGGER.debug(String.format("infi response meta else : %s", lShipmentNumber));
								updateShipmentNotification(tryCount, lStrResponse, lShipmentNumber, action, url,
										lDataAccessObject);
							}
						}
					} catch (Exception e) {
						updateShipmentNotification(tryCount, lStrResponse, lShipmentNumber, action, url,
								lDataAccessObject);
						lStrStatus = "FAILURE";
						LOGGER.fatal("Exception in ShipmentNotification :: ", e);
					}
				}
			} else {
				LOGGER.fatal(String.format("No shipment for lRequestId : %s", lRequestId));
			}
		} catch (Exception exception) {
			LOGGER.fatal("Exception in ShipmentNotification : ", exception);
		} finally {
			if (lConnection != null) {
				try {
					lConnection.close();
				} catch (SQLException e) {
					LOGGER.fatal("Unable to close connection in ShipmentNotification scheduler");
				}
			}
		}
	}

	private void updateShipmentNotificationStatus(List<HashMap<String, Object>> pQueryResult,
			LMDataAccessObject pDataAccessObject) throws SystemException, SQLException {
		final List<String> lShipmentNumbers = new ArrayList<>();
		Object lShipmentNumber;
		for(final HashMap<String, Object> lResultRow: pQueryResult) {
			lShipmentNumber = lResultRow.get("shipment_number");
			if(lShipmentNumber != null) {
				lShipmentNumbers.add(lShipmentNumber.toString());
			}
		}
		final int lSize = lShipmentNumbers.size();
		if(lSize != 0) {
			final StringBuilder lUpdateQuery = new StringBuilder("update shipmentnotification set `status` = ? where shipment_number in (");
			final String lQueryPlaceHolder = LMDataAccessObject.getQueryPlaceHolder(lShipmentNumbers);
			lUpdateQuery.append(lQueryPlaceHolder).append(")");
			lShipmentNumbers.add(0,"InProgress");
			final int lResult = pDataAccessObject.executeUpdate(lUpdateQuery.toString(), lShipmentNumbers);
			if(lResult == 0) {
				throw new SystemException("Exception while updating shipment notification");
			}
		}
	}

	@SuppressWarnings("unchecked")
	public void updateShipmentNotification(int pTryCount, String pOutput, String pShipmentNumber, String pAction,
			String pUrl, LMDataAccessObject accessObject) throws SystemException, SQLException {
		pTryCount = pTryCount + 1;
		String queryToUpdateRow = QueryHelper.getQueryByName("update_shipmentnotification");
		List updateQueryParams = new ArrayList<>();
		updateQueryParams.add("FAILURE");
		updateQueryParams.add(pOutput);
		updateQueryParams.add(pTryCount);
		updateQueryParams.add(pShipmentNumber);
		updateQueryParams.add(pAction);
		updateQueryParams.add(pUrl);
		accessObject.executeUpdate(queryToUpdateRow, updateQueryParams);
	}

	public void moveInvoiceToHistory(LMDataAccessObject accessObject, String pShipmentNumber, String pURL,
			String pInput, String pOutput, String pStatus, String pAction) throws SystemException, SQLException{
		String queryToInsertInvoiceHistory = QueryHelper.getQueryByName("insert_invoiceHistory");
		List<String> paramsHistoryTable = new ArrayList<>();
		paramsHistoryTable.add(pShipmentNumber);
		paramsHistoryTable.add(pURL);
		paramsHistoryTable.add(pInput);
		paramsHistoryTable.add(pOutput);
		paramsHistoryTable.add(pStatus);
		paramsHistoryTable.add(pAction);

		int numberOfRowUpdated = accessObject.executeUpdate(queryToInsertInvoiceHistory, paramsHistoryTable);
		if (numberOfRowUpdated == 1) {
			String deleteQuery = QueryHelper.getQueryByName("delete_shipmentnotification");
			List<String> paramsDeleteQuery = new ArrayList<>();
			paramsDeleteQuery.add(pShipmentNumber);
			paramsDeleteQuery.add(pAction);
			paramsDeleteQuery.add(pURL);
			accessObject.executeUpdate(deleteQuery, paramsDeleteQuery);
		}
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		doGet(request, response);
	}
}
