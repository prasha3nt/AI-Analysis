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
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.exception.SystemException;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.EncryptionUtility;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;
import com.polaris.tools.WebServiceUtil;

/**
 * 
 * @author Ashish.D
 * @since 1.0
 * @version 1.0 Servlet implementation class VerifyOrderPaymentStatus
 * 
 */
@WebServlet("/VerifyOrderPaymentStatus")
public class VerifyOrderPaymentStatus extends HttpServlet {

	private static final long serialVersionUID = -1221595090357075691L;
	private static final Logger LOGGER = LogManager.getLogger(VerifyOrderPaymentStatus.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public VerifyOrderPaymentStatus() {
		super();
	}

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		doPost(request, response);
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		verifyPaymentStatus();
	}

	public void verifyPaymentStatus() {
		LoggerUtility.printDebugLog(LOGGER, "Starting verify order payment status");
		final String lPaymentStatusCutOff = ConfigReader.getProperty("VERIFY_PAYMENT_STATUS_CUTOFF").split("T")[0];
		final String lStrQuery = "select PAYMENT_ID,BANK_TRANSACTION_ID,CONTRACT_NUMBER,BILL_NUMBER,PAYMENT_GATEWAY_NAME,AMOUNT,BUYER_ID,REQUEST_DATE,AMOUNT,BUYER_ID,TRANSACTION_DATE,RESPONSE,TRANSACTION_STATUS FROM ORDER_PAYMENT_TRANSACTION WHERE (TRANSACTION_STATUS = ? ) AND (PAYMENT_STATUS <> ? OR PAYMENT_STATUS IS NULL) AND REQUEST_DATE < ?";
		final List<String> lQueryParam = new ArrayList<>();
		lQueryParam.add(LiteralConstants.SUCCESS);
		lQueryParam.add("Paid");
		lQueryParam.add(lPaymentStatusCutOff);
		final String lClientId = ConfigReader.getProperty(LiteralConstants.PAYMENT_GATEWAY_CLIENT_ID);
		final String lUrlPaymentStatus = ConfigReader.getProperty(LiteralConstants.PAYMENT_GATEWAY_STATUSAPI_URL);
		final String lClientToken = ConfigReader.getProperty(LiteralConstants.PAYMENT_GATEWAY_CLIENT_TOKEN);
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			lConnection = ServiceUtil.getInstance().getConnection();
			lmDataAccessObject.setConnection(lConnection);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lStrQuery, lQueryParam);
			if (StringUtils.isNotEmpty(lDataList)) {
				for (HashMap<String, Object> lRow : lDataList) {
					this.makeApiCall(lRow, lClientId, lClientToken, lUrlPaymentStatus, lmDataAccessObject);
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Error while executing verify order payment status", e);
		} finally {
			if (lConnection != null) {
				try {
					lConnection.close();
				} catch (SQLException e) {
					LOGGER.fatal("Unable to close connection in verify order payment status servlet", e);
				}
				lConnection = null;
				lmDataAccessObject.setConnection(null);
			}
		}
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Finished Verify order payment status");

	}

	private void makeApiCall(HashMap<String, Object> pRow, String lClientId, String lClientToken,
			String lUrlPaymentStatus, LMDataAccessObject pLmDataAccessObject) {
		String lBankTransactionId = "";
		String lPaymentId = "";
		String lBillNumber = "";
		String lStrTransactionDate = "";
		BigDecimal lTransactionCharge = null;
		SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat(LiteralConstants.DATE_PATTERN);
		String lOrderId = "";
		String lRequestDate = "";
		JSONObject lJsonData = null;
		String lPaymentResponse = "";
		try {
			if (pRow.get(LiteralConstants.BANK_TRANSACTION_ID) != null) {
				lBankTransactionId = pRow.get(LiteralConstants.BANK_TRANSACTION_ID).toString();
			}

			if (pRow.get(WorkflowConstants.PAYMNET_ID) != null) {
				lPaymentId = pRow.get(WorkflowConstants.PAYMNET_ID).toString();
			}

			if (pRow.get(LiteralConstants.BILL_NUMBER_UPPERCASE) != null) {
				lBillNumber = pRow.get(LiteralConstants.BILL_NUMBER_UPPERCASE).toString();
			}

			lTransactionCharge = new BigDecimal(pRow.get(LiteralConstants.AMOUNT_UPPERCASE).toString());

			if (pRow.get(LiteralConstants.TRANSACTION_DATE_1) != null) {
				Date lDateTransactionDate = (Date) pRow.get(LiteralConstants.TRANSACTION_DATE_1);
				lStrTransactionDate = lTransactionDateFormat.format(lDateTransactionDate);
			}

			lOrderId = pRow.get(WorkflowConstants.DB_CONTACT_NUMBER_1).toString();
			lRequestDate = String.valueOf(new Date().getTime());
			String lAuthenticationToken = this.getAuthenticationToken(lPaymentId, lClientId, lBankTransactionId,
					lOrderId, lStrTransactionDate, lRequestDate, lBillNumber, lTransactionCharge, lClientToken);

			lJsonData = new JSONObject();

			lJsonData.put(LiteralConstants.CLIENT_ID_1, lClientId);
			lJsonData.put(LiteralConstants.BANK_TRANSACTION_ID_LOWERCASE, lBankTransactionId);
			lJsonData.put(LiteralConstants.ORDER_ID, lOrderId);
			lJsonData.put(LiteralConstants.TRANSACTION_DATE, lStrTransactionDate);

			lJsonData.put(LiteralConstants.PAYMENT_ID, lPaymentId);
			lJsonData.put(LiteralConstants.REQUEST_DATE_1, lRequestDate);
			lJsonData.put(LiteralConstants.BILL_NUMBER, lBillNumber);
			lJsonData.put(LiteralConstants.AMOUNT, lTransactionCharge.toPlainString());
			lJsonData.put(LiteralConstants.AUTHENTICATION, lAuthenticationToken);
			lJsonData.put(LiteralConstants.TRANSACTION_TYPE, LiteralConstants.STATUS);
			LoggerUtility.printDebugLog(LOGGER, "Payment Status request %s", lJsonData.toString());
			lPaymentResponse = WebServiceUtil.getResponse(lUrlPaymentStatus, lJsonData.toString(),
					WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON, WorkflowConstants.REQUEST_TYPE_POST);
			LoggerUtility.printDebugLog(LOGGER, "Payment Status response2 %s", lPaymentResponse);
			this.processPaymentStatus(lPaymentResponse, lOrderId, lJsonData, lClientToken, pLmDataAccessObject);
		} catch (Exception e) {
			LOGGER.fatal("Error while verifying status for paymentId", e);
		}

	}

	private String getAuthenticationToken(String pPaymentId, String pClientId, String pBankTransactionId,
			String pOrderId, String pStrTransactionDate, String pRequestDate, String pBillNumber,
			BigDecimal pTransactionCharge, String pClientToken) throws Exception {
		StringBuilder lAuthenticationData = new StringBuilder();
		lAuthenticationData.append(pPaymentId).append(":").append(pClientId).append(":").append(pBankTransactionId)
				.append(":").append(pOrderId).append(":").append(pStrTransactionDate).append(":").append(pRequestDate)
				.append(":").append(pBillNumber).append(":").append(pTransactionCharge.toPlainString()).append(":")
				.append(pClientToken);
		return EncryptionUtility.generateMD5(lAuthenticationData.toString());
	}

	public void processPaymentStatus(String pResponse, String pOrderId, JSONObject pRequest, String pClientToken, LMDataAccessObject pLmDataAccessObject) {
		try {
			JSONObject lJsonResponse = new JSONObject(pResponse);
			String lSellerCreditStatus = lJsonResponse.optString("seller_credit_status", "");
			String lBillNumber = lJsonResponse.getString("order_bill_number");

			if (this.checkAuthenticationToken(lJsonResponse, pClientToken)) {
				if (lSellerCreditStatus.equalsIgnoreCase("S")) {
					this.updatePaymentPaymentStatus(pRequest, lJsonResponse, "Paid", lBillNumber, pLmDataAccessObject);
				} else if (lSellerCreditStatus.equalsIgnoreCase("P")) {
					this.updatePaymentPaymentStatus(pRequest, lJsonResponse, "PendingCredit", lBillNumber, pLmDataAccessObject);
				} else if (lSellerCreditStatus.equalsIgnoreCase("F")) {
					this.updatePaymentPaymentStatus(pRequest, lJsonResponse, "CreditFailed", lBillNumber, pLmDataAccessObject);
				}
			} else {
				LOGGER.fatal(String.format("Error while verifying checksum - %s ----- %s", pRequest.toString(), pResponse));
			}

		} catch (SystemException | JSONException | SQLException e) {
			LOGGER.fatal("Error while processing checking payment status", e);
			LOGGER.fatal(String.format("Order Id and Response for payment Status :: %s ----- %s", pOrderId, pResponse));
		}

	}

	public boolean checkAuthenticationToken(JSONObject paymentData, String pClientToken) {
		boolean lIsDataAuthenticated = false;
		try {

			final String lBankReferenceId = paymentData.getString("order_bank_ref_no");
			final String lOrderId = paymentData.getString("order_no");
			final String lAmount = paymentData.getString("order_amt");
			final String lResponseAuthenticationToken = paymentData.getString(LiteralConstants.AUTHENTICATION);
			final String lSellerPTransId = paymentData.getString("seller_p_trans_id");
			final String lBillNumber = paymentData.getString("order_bill_number");

			StringBuilder lAuthenticationData = new StringBuilder();
			lAuthenticationData.append(lBillNumber).append(":").append(lAmount).append(":").append(lOrderId).append(":")
					.append(pClientToken).append(":").append(lBankReferenceId).append(":").append(lSellerPTransId);

			String lAuthenticationToken = EncryptionUtility.generateMD5(lAuthenticationData.toString());
			return lResponseAuthenticationToken.equals(lAuthenticationToken);
		} catch (Exception e) {
			LOGGER.fatal(
					String.format("Error while authenting data for transaction payload %s ", paymentData.toString()),
					e);
		}
		return lIsDataAuthenticated;
	}

	public int updatePaymentPaymentStatus(final JSONObject pRequest, final JSONObject pResponse, final String pOrderStatus,
			final String pPaymentId, LMDataAccessObject pLmDataAccessObject) throws SystemException, SQLException {
		String lStrQueryUpdateSuccessTransaction = "update order_payment_transaction set  STATUS_REQUEST_DATE = ? , STATUS_REQUEST_DATA = ? , STATUS_RESPONSE_DATA = ? , PAYMENT_STATUS = ?  where PAYMENT_ID = ?";
		final List<String> lOrderPaymentTransactionParamList = new ArrayList<>();
		lOrderPaymentTransactionParamList.add(StringUtils.getDateAsString(new Date()));
		lOrderPaymentTransactionParamList.add(""); 
		lOrderPaymentTransactionParamList.add(""); 
		lOrderPaymentTransactionParamList.add(pOrderStatus);
		lOrderPaymentTransactionParamList.add(pPaymentId);
		return pLmDataAccessObject.executeUpdate(lStrQueryUpdateSuccessTransaction, lOrderPaymentTransactionParamList);
	}
}
