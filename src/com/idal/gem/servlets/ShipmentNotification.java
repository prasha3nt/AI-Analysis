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

import com.idal.gem.tools.ConfigReader;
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
	private static final Logger logger = LogManager.getLogger(ShipmentNotification.class.getName());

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
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		if (logger.isDebugEnabled())
			logger.debug("Entering in ShipmentNotification ::  ");
		LMDataAccessObject lDataAccessObject = new LMDataAccessObject();
		Connection lConnection = null;
		try {
			String lQuery = QueryHelper.getQueryByName("select_shipmentnotification");
			lConnection = ServiceUtil.getInstance().getConnection();
			lDataAccessObject.setConnection(lConnection);
			List<String> lQueryParams = new ArrayList<>();
			String lRequestId = request.getParameter("reqId");
			if (StringUtils.isNotBlank(lRequestId) && lRequestId.equalsIgnoreCase("1")) {
				lQueryParams.add(WorkflowConstants.NEW);
				lQuery += " AND `url` != ? order by creation_time";
			} else if (StringUtils.isNotBlank(lRequestId) && lRequestId.equalsIgnoreCase("2")) {
				lQueryParams.add(WorkflowConstants.PAYMENT_STATUS_FAILURE);
				lQuery += " AND `url` != ? order by creation_time";
			} else if (StringUtils.isNotBlank(lRequestId) && lRequestId.equalsIgnoreCase("3")) {
				lQueryParams.add(WorkflowConstants.NEW);
				lQuery += " AND `url` = ? order by creation_time";
			} else if (StringUtils.isNotBlank(lRequestId) && lRequestId.equalsIgnoreCase("4")) {
				lQueryParams.add(WorkflowConstants.PAYMENT_STATUS_FAILURE);
				lQuery += " AND `url` = ? order by creation_time";
			}else if (StringUtils.isNotBlank(lRequestId) && lRequestId.equalsIgnoreCase("5")) {
				lQueryParams.add(WorkflowConstants.NEW);
				lQuery += " AND `url` != ? AND creation_time <= NOW()-INTERVAL  1 Minute AND creation_time >= NOW()-INTERVAL 1 HOUR ORDER BY creation_time DESC ";
			}
			else if (StringUtils.isNotBlank(lRequestId) && lRequestId.equalsIgnoreCase("6")) {
					lQueryParams.add(WorkflowConstants.NEW);
					lQuery += " AND `url` != ? AND creation_time <= NOW()-INTERVAL  1 HOUR AND creation_time >= NOW()-INTERVAL 2 HOUR ORDER BY creation_time DESC ";
				}
			else if (StringUtils.isNotBlank(lRequestId) && lRequestId.equalsIgnoreCase("7")) {
				lQueryParams.add(WorkflowConstants.NEW);
				lQuery += " AND `url` != ? AND creation_time <= NOW()-INTERVAL  2 HOUR AND creation_time >= NOW()-INTERVAL 3 HOUR ORDER BY creation_time DESC ";
			}
			else if (StringUtils.isNotBlank(lRequestId) && lRequestId.equalsIgnoreCase("8")) {
				lQueryParams.add(WorkflowConstants.NEW);
				lQuery += " AND `url` != ? AND creation_time <= NOW()-INTERVAL  3 HOUR AND creation_time >= NOW()-INTERVAL 4 HOUR ORDER BY creation_time DESC ";
			}
			else if (StringUtils.isNotBlank(lRequestId) && lRequestId.equalsIgnoreCase("9")) {
				lQueryParams.add(WorkflowConstants.NEW);
				lQuery += " AND `url` != ? AND creation_time <= NOW()-INTERVAL  4 HOUR AND creation_time >= NOW()-INTERVAL 5 HOUR ORDER BY creation_time DESC ";
			}
			else if (StringUtils.isNotBlank(lRequestId) && lRequestId.equalsIgnoreCase("10")) {
				lQueryParams.add(WorkflowConstants.NEW);
				lQuery += " AND `url` != ? AND creation_time <= NOW()-INTERVAL  5 HOUR AND creation_time >= NOW()-INTERVAL 6 HOUR ORDER BY creation_time DESC ";
			}
			else if (StringUtils.isNotBlank(lRequestId) && lRequestId.equalsIgnoreCase("11")) {
				lQueryParams.add(WorkflowConstants.NEW);
				lQuery += " AND `url` != ? AND creation_time <= NOW()-INTERVAL  6 HOUR AND creation_time >= NOW()-INTERVAL 7 HOUR ORDER BY creation_time DESC ";
			}
			else if (StringUtils.isNotBlank(lRequestId) && lRequestId.equalsIgnoreCase("12")) {
				lQueryParams.add(WorkflowConstants.NEW);
				lQuery += " AND `url` != ? AND Date(creation_time) = Date(NOW()) ORDER BY creation_time limit 200 ";
			}
			
			lQueryParams.add("0");
			lQueryParams.add(ConfigReader.getProperty("paymentSystemInvoicePushURL"));

			List<HashMap<String, Object>> queryResult = lDataAccessObject.fetchValues(lQuery, lQueryParams);
			if (queryResult != null && queryResult.size() > 0) {
				if (logger.isDebugEnabled())
					logger.debug("No of records for lRequestId : " + lRequestId + " : " + queryResult.size());
				for (int i = 0; i < queryResult.size(); i++) {
					String shipment_number = queryResult.get(i).get("shipment_number").toString();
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
					// if(tryCount < 10)
					// {
					/*
					 * String lStrResponse = WebServiceUtil.getResponse(url, input,
					 * WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON,
					 * WorkflowConstants.REQUEST_TYPE_POST);
					 */
					ClientResponse lResponse = WebServiceUtil.getClientResponse(url, input, MediaType.APPLICATION_JSON);
					String lStrResponse = "";
					String lStrStatus = "";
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
									updateShipmentNotification(tryCount, lStrResponse, shipment_number, action, url,
											lDataAccessObject);
								} else {
									moveInvoiceToHistory(lDataAccessObject, shipment_number, url, input, lStrResponse,
											lStrStatus, action);
								}
							} else {
								updateShipmentNotification(tryCount, lStrResponse, shipment_number, action, url,
										lDataAccessObject);
							}
						} else {
							if (lJsonObject.has("meta")) {
								if (logger.isDebugEnabled())
									logger.debug("infi response meta : " + shipment_number);
								JSONObject lJsonMeta = lJsonObject.getJSONObject("meta");
								if (lJsonMeta.has("result")) {
									logger.debug("infi response result : " + shipment_number);
									lStrStatus = lJsonMeta.getString("result");
									if (lStrStatus.equalsIgnoreCase("success")
											|| (lJsonMeta.has("message") && (lJsonMeta.getString("message")
													.equalsIgnoreCase("Shipment is already created")
													|| lJsonMeta.getString("message")
															.equalsIgnoreCase("Shipment is already invoiced")
													|| lJsonMeta.getString("message")
															.equalsIgnoreCase("Invoice number already found")))) {
										logger.debug("infi response success : " + shipment_number);
										moveInvoiceToHistory(lDataAccessObject, shipment_number, url, input,
												lStrResponse, lStrStatus, action);
									} else if (lStrStatus.equalsIgnoreCase("invalid_input")) {
										logger.debug("infi Response invalid_input : " + shipment_number);
										updateShipmentNotification(tryCount, lStrResponse, shipment_number, action, url,
												lDataAccessObject);
									}
								} else {
									logger.debug("infi response result else : " + shipment_number);
									updateShipmentNotification(tryCount, lStrResponse, shipment_number, action, url,
											lDataAccessObject);
								}
							} else {
								logger.debug("infi response meta else : " + shipment_number);
								updateShipmentNotification(tryCount, lStrResponse, shipment_number, action, url,
										lDataAccessObject);
							}
						}
					} catch (Exception e) {
						updateShipmentNotification(tryCount, lStrResponse, shipment_number, action, url,
								lDataAccessObject);
						lStrStatus = "FAILURE";
						logger.fatal("Exception in ShipmentNotification :: ", e);
					}
					// }
				}
			} else {
				logger.fatal("No shipment for lRequestId : " + lRequestId);
			}
		} catch (Exception exception) {
			logger.fatal("Exception in ShipmentNotification : ", exception);
		} finally {
			if (lConnection != null) {
				try {
					lConnection.close();
				} catch (SQLException e) {
					logger.fatal("Unable to close connection in ShipmentNotification scheduler");
				}
			}
		}
	}

	@SuppressWarnings("unchecked")
	public void updateShipmentNotification(int pTryCount, String pOutput, String pShipmentNumber, String pAction,
			String pUrl, LMDataAccessObject accessObject) throws Exception {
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
			String pInput, String pOutput, String pStatus, String pAction) throws Exception {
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
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		doGet(request, response);
	}
}
