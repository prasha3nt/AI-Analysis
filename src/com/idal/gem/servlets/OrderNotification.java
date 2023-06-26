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

import com.idal.gem.constants.LiteralConstants;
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
 * @version 1.0 Servlet implementation class OrderNotification
 */
@WebServlet("/OrderNotification")
public class OrderNotification extends HttpServlet {

	private static final long serialVersionUID = -4252411632723108047L;
	private static final Logger logger = LogManager.getLogger(OrderNotification.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public OrderNotification() {
		super();
	}

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		if (logger.isDebugEnabled())
			logger.debug("Enter in OrderNotification : ");

		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		Connection lConnection = null;
		try {
			String lQuery = QueryHelper.getQueryByName("select_ordernotification");
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(LiteralConstants.SUCCESS);
			lConnection = ServiceUtil.getInstance().getConnection();
			lmDataAccessObject.setConnection(lConnection);
			List<HashMap<String, Object>> lQueryResult = lmDataAccessObject.fetchValues(lQuery, lQueryParams);
			for (int i = 0; i < lQueryResult.size(); i++) {
				String lContractNumber = "";
				if (lQueryResult.get(i).get(LiteralConstants.CONTRACT_NUMBER) != null)
					lContractNumber = lQueryResult.get(i).get(LiteralConstants.CONTRACT_NUMBER).toString();
				String lUrl = "";
				if (lQueryResult.get(i).get(LiteralConstants.URL) != null)
					lUrl = lQueryResult.get(i).get(LiteralConstants.URL).toString();
				String lInput = "";
				if (lQueryResult.get(i).get(WorkflowConstants.INPUT) != null)
					lInput = lQueryResult.get(i).get(WorkflowConstants.INPUT).toString();
				String lAction = "";
				if (lQueryResult.get(i).get(WorkflowConstants.ACTION) != null)
					lAction = lQueryResult.get(i).get(WorkflowConstants.ACTION).toString();
				int lTryCount = 0;
				lTryCount = Integer.parseInt(lQueryResult.get(i).get(LiteralConstants.TRY_COUNT).toString());
				ClientResponse lResponse = WebServiceUtil.getClientResponse(lUrl, lInput, MediaType.APPLICATION_JSON);
				String lStrResponse = "";
				try {
					lStrResponse = lResponse.getEntity(String.class);
					if (logger.isDebugEnabled())
						logger.debug("lStrResponse : " + lStrResponse);
					JSONObject lJsonObject = new JSONObject(lStrResponse);
					if (lUrl.contains(ConfigReader.getProperty("IM_ORDER_CANCELLATION_PUSH_URL"))) {
						if (lJsonObject.has(WorkflowConstants.RESPONSE_CODE)
								&& StringUtils.isNotBlank(lJsonObject.getString(WorkflowConstants.RESPONSE_CODE))) {
							String lResponseCode = lJsonObject.getString(WorkflowConstants.RESPONSE_CODE);
							if (logger.isDebugEnabled())
								logger.debug("IM responseCode : " + lResponseCode);
							if (lResponseCode.equalsIgnoreCase("0") || lResponseCode.equalsIgnoreCase("2")) {
								this.moveOrderNotificationToHistory(lmDataAccessObject, lContractNumber, lUrl, lInput,
										lStrResponse, WorkflowConstants.SUCCESS, lAction);
							} else {
								this.updateOrderNotification(lTryCount, lStrResponse, lContractNumber, lAction,
										lmDataAccessObject);
							}
						} else {
							this.updateOrderNotification(lTryCount, lStrResponse, lContractNumber, lAction,
									lmDataAccessObject);
						}
					} else {
						if (lJsonObject.has(LiteralConstants.META)) {
							JSONObject lJsonMeta = lJsonObject.getJSONObject(LiteralConstants.META);
							if (lJsonMeta.has(LiteralConstants.RESULT)) {
								String lResult = lJsonMeta.getString(LiteralConstants.RESULT);
								if (lResult.equalsIgnoreCase("success")) {
									this.moveOrderNotificationToHistory(lmDataAccessObject, lContractNumber, lUrl,
											lInput, lStrResponse, lResult, lAction);
								} else {
									this.updateOrderNotification(lTryCount, lStrResponse, lContractNumber, lAction,
											lmDataAccessObject);
								}
							} else {
								logger.debug("infi response result else : " + lContractNumber);
								this.updateOrderNotification(lTryCount, lStrResponse, lContractNumber, lAction,
										lmDataAccessObject);
							}
						} else {
							logger.debug("infi response meta else : " + lContractNumber);
							this.updateOrderNotification(lTryCount, lStrResponse, lContractNumber, lAction,
									lmDataAccessObject);
						}
					}
				} catch (Exception e) {
					this.updateOrderNotification(lTryCount, lStrResponse, lContractNumber, lAction, lmDataAccessObject);
					logger.fatal("Exception in OrderNotification : ", e);
				}
			}
		} catch (Exception exception) {
			logger.fatal("Exception in OrderNotification :: ", exception);
		} finally {
			try {
				if (lConnection != null)
					lConnection.close();
			} catch (SQLException e) {
				logger.fatal("Unable to close connection in OrderNotification : " + e.getMessage());
			}
		}
	}

	@SuppressWarnings("unchecked")
	private void updateOrderNotification(int pTryCount, String pOutput, String pContractNumber, String pAction,
			LMDataAccessObject pLmDataAccessObject) throws Exception {
		pTryCount = pTryCount + 1;
		List lQueryParams = new ArrayList<>();
		lQueryParams.add(pTryCount);
		lQueryParams.add(pOutput);
		lQueryParams.add(WorkflowConstants.PAYMENT_STATUS_FAILURE);
		lQueryParams.add(pContractNumber);
		lQueryParams.add(pAction);
		pLmDataAccessObject.executeUpdate(QueryHelper.getQueryByName("update_ordernotification"), lQueryParams);
	}

	private void moveOrderNotificationToHistory(LMDataAccessObject pLmDataAccessObject, String pContractNumber,
			String pUrl, String pInput, String pOutput, String pStatus, String pAction) throws Exception {
		List<String> lHistoryQueryParams = new ArrayList<>();
		lHistoryQueryParams.add(pContractNumber);
		lHistoryQueryParams.add(pUrl);
		lHistoryQueryParams.add(pInput);
		lHistoryQueryParams.add(pOutput);
		lHistoryQueryParams.add(pStatus);
		lHistoryQueryParams.add(pAction);
		int lNumberOfRowInserted = pLmDataAccessObject
				.executeUpdate(QueryHelper.getQueryByName("insert_orderNotificationHistory"), lHistoryQueryParams);
		if (lNumberOfRowInserted == 1) {
			List<String> lDeleteQueryParams = new ArrayList<>();
			lDeleteQueryParams.add(pContractNumber);
			lDeleteQueryParams.add(pAction);
			pLmDataAccessObject.executeUpdate(QueryHelper.getQueryByName("delete_ordernotification"),
					lDeleteQueryParams);
		}
	}
}
