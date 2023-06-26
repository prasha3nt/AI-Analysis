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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.Order;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.TransactionManager;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;
import com.polaris.tools.WebServiceUtil;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
@WebServlet("/CheckBidEpbgStatus")
public class CheckBidEpbgStatus extends HttpServlet {
	private static final long serialVersionUID = 1L;
	Logger logger = LogManager.getLogger(CheckBidEpbgStatus.class);

	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		if (logger.isDebugEnabled()) {
			logger.debug("Entering in CheckBidEpbgStatus :: ");
		}

		try {
			OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
			LMDataAccessObject dataAccessObject = new LMDataAccessObject();
			String query = "select transaction_id,contract_number,epbg_transaction_status from bid_epbg_transaction where epbg_transaction_status not in (?,?,?)";
			List<String> queryParams = new ArrayList<String>();
			queryParams.add(WorkflowConstants.BID_EPBG_VERIFIED_STATUS);
			queryParams.add(WorkflowConstants.BID_EPBG_FAILED_STATUS);
			queryParams.add(WorkflowConstants.BID_EPBG_PARTIAL_VERIFIED_STATUS);
			List<HashMap<String, Object>> resultList = dataAccessObject.fetchValues(query, queryParams);

			String clintAuthtoken = ConfigReader.getProperty(LiteralConstants.EPBG_CLIENT_AUTH_TOKEN);
			String epbgClintPath = ConfigReader.getProperty(LiteralConstants.EPBG_CLIENT_PASS_KEY);
			String url = ConfigReader.getProperty("BidEpbgStatusURL");

			for (HashMap<String, Object> resultRow : resultList) {
				TransactionManager transactionManager = new TransactionManager();
				try {
					JSONObject inputData = new JSONObject();
					String transactionNumber = resultRow.get(LiteralConstants.TRANSACTION_ID).toString();
					String contractNumber = resultRow.get(LiteralConstants.CONTRACT_NUMBER).toString();
					String lEpbgTransactionStatus = resultRow.get(WorkflowConstants.EPBG_TRANSACTION_STATUS).toString();

					inputData.put(LiteralConstants.CLIENT_AUTHTOKEN, clintAuthtoken);
					inputData.put(LiteralConstants.CLIENT_PASSKEY, epbgClintPath);
					inputData.put(LiteralConstants.EPBG_REQUEST_NUMBER, transactionNumber);
					inputData.put("epbg_contract_number", contractNumber);

					String responseString = WebServiceUtil.getResponse(url, inputData.toString(),
							WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON, WorkflowConstants.REQUEST_TYPE_POST);
					JSONObject responseObject = new JSONObject(responseString);
					if (responseObject != null && responseObject.has(LiteralConstants.RESPONSE_STATUS)) {
						String responseStatus = responseObject.getString(LiteralConstants.RESPONSE_STATUS);
						if (responseStatus.equalsIgnoreCase(WorkflowConstants.SUCCESS_1)) {
							if (responseObject.has(LiteralConstants.RESPONSE_BODY)) {
								JSONObject responseBody = responseObject.getJSONObject(LiteralConstants.RESPONSE_BODY);
								if (responseBody != null && responseBody.has(LiteralConstants.EPBG_REQUEST_STATUS)
										&& responseBody.has(LiteralConstants.MESSAGE)) {
									String status = responseBody.getString(LiteralConstants.EPBG_REQUEST_STATUS);
									String message = responseBody.getString(LiteralConstants.MESSAGE);

									if (status.equals(WorkflowConstants.BID_EPBG_PARTIAL_VERIFIED_STATUS)
											|| status.equals(WorkflowConstants.BID_EPBG_VERIFIED_STATUS)
											|| status.equals(WorkflowConstants.BID_EPBG_PENDING_STATUS)
											|| status.equals(WorkflowConstants.BID_EPBG_FAILED_STATUS)) {
										if (status.equals(WorkflowConstants.BID_EPBG_PENDING_STATUS)
												&& StringUtils.isNotBlank(lEpbgTransactionStatus)
												&& lEpbgTransactionStatus
														.equalsIgnoreCase(WorkflowConstants.BID_EPBG_PENDING_STATUS)) {
											// DO Nothing
										} else {
											String queryToUpdateStatus = "update bid_epbg_transaction set epbg_transaction_status = ?, "
													+ "epbg_transaction_message = ? where transaction_id = ?";
											List<String> queryParamsUpdateStatus = new ArrayList<>();
											queryParamsUpdateStatus.add(status);
											queryParamsUpdateStatus.add(message);
											queryParamsUpdateStatus.add(transactionNumber);
											transactionManager.begin();
											LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
											lmDataAccessObject.executeUpdate(queryToUpdateStatus,
													queryParamsUpdateStatus);

											Order lOrder = orderServiceImpl.getOrder(contractNumber);
											lOrder.setIsBidEpbgEnable(status);
											orderServiceImpl.updateOrder(lOrder);
											transactionManager.commit();
											if (logger.isDebugEnabled())
												logger.debug("Contract Number :- " + lOrder.getContract().getNumber()
														+ ", Old Bid ePBG Status = " + lOrder.getIsBidEpbgEnable()
														+ ", New Status :- " + status);
										}
									}
								}
							}
						} else {
							logger.fatal(
									"fail response while hitting epbg get status api for bid EPBG for contract Number :: ",
									contractNumber);
						}
					}
				} catch (Exception exception) {
					logger.fatal("Exception while update single row in to coloum ", exception);
				} finally {
					transactionManager.rollback();
				}
			}
		} catch (Exception exception) {
			logger.fatal("Exception while checking epbg status ", exception);
		}
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		// Do Nothing
	}
}
