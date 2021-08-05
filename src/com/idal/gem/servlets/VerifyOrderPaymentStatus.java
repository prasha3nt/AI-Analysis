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
import java.util.Calendar;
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

import com.idal.gem.entities.Order;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IRevenueService;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.service.RevenueServiceImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.TransactionManager;
import com.idal.gem.tools.WorkflowConstants;
import com.idal.gem.tools.EncryptionUtility;
import com.idal.gem.tools.JSONUtility;
import com.polaris.tools.LMDataAccessObject;
import com.polaris.tools.WebServiceUtil;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0 Servlet implementation class VerifyOrderPaymentStatus
 * 
 */
@WebServlet("/VerifyOrderPaymentStatus")
public class VerifyOrderPaymentStatus extends HttpServlet {

	private static final long serialVersionUID = -1221595090357075691L;
	private static final Logger logger = LogManager.getLogger(VerifyOrderPaymentStatus.class.getName());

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
		verifyPaymentStatus(request, response);
	}

	public void verifyPaymentStatus(HttpServletRequest request, HttpServletResponse response) {
		if (logger.isDebugEnabled())
			logger.debug("Starting verify order payment status");
		String lStrQuery = "select PAYMENT_ID,BANK_TRANSACTION_ID,CONTRACT_NUMBER,BILL_NUMBER,PAYMENT_GATEWAY_NAME,AMOUNT,BUYER_ID,REQUEST_DATE,AMOUNT,BUYER_ID,TRANSACTION_DATE,RESPONSE,TRANSACTION_STATUS FROM ORDER_PAYMENT_TRANSACTION WHERE (TRANSACTION_STATUS = ? OR TRANSACTION_STATUS = ? OR TRANSACTION_STATUS = ? ) AND (PAYMENT_STATUS <> ? OR PAYMENT_STATUS IS NULL) AND REQUEST_DATE <= now() - INTERVAL 10 MINUTE";
		List<String> lQueryParam = new ArrayList<String>();
		lQueryParam.add("Pending");
		lQueryParam.add("Success");
		lQueryParam.add("New");
		lQueryParam.add("Paid");
		String lClientId = ConfigReader.getProperty("PAYMENT_GATEWAY_CLIENT_ID");
		String lClientToken = ConfigReader.getProperty("PAYMENT_GATEWAY_CLIENT_TOKEN");
		String lUrlPaymentStatus = ConfigReader.getProperty("PAYMENT_GATEWAY_STATUSAPI_URL");
		;
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			lConnection = ServiceUtil.getInstance().getConnection();
			lmDataAccessObject.setConnection(lConnection);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lStrQuery, lQueryParam);
			if (lDataList != null && !lDataList.isEmpty()) {
				for (int i = 0; i < lDataList.size(); i++) {
					try {
						String lBankTransactionId = "";
						String lPaymentId = "";
						String lBillNumber = "";
						String lStrTransactionDate = "";

						if (lDataList.get(i).get("BANK_TRANSACTION_ID") != null)
							lBankTransactionId = lDataList.get(i).get("BANK_TRANSACTION_ID").toString();

						if (lDataList.get(i).get("PAYMENT_ID") != null)
							lPaymentId = lDataList.get(i).get("PAYMENT_ID").toString();

						if (lDataList.get(i).get("BILL_NUMBER") != null)
							lBillNumber = lDataList.get(i).get("BILL_NUMBER").toString();

						BigDecimal lTransactionCharge = new BigDecimal(lDataList.get(i).get("AMOUNT").toString());

						SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd-MM-YYYY");

						try {
							if (lDataList.get(i).get("TRANSACTION_DATE") != null) {
								Date lDateTransactionDate = (Date) lDataList.get(i).get("TRANSACTION_DATE");
								lStrTransactionDate = lTransactionDateFormat.format(lDateTransactionDate);
							}
						} catch (Exception e) {

						}
						String lOrderId = lDataList.get(i).get("CONTRACT_NUMBER").toString();
						String lPaymentStatus = lDataList.get(i).get("TRANSACTION_STATUS").toString();

						if (lPaymentStatus.equalsIgnoreCase("Pending") || lPaymentStatus.equalsIgnoreCase("New")) {
							lBankTransactionId = "";
						} else {
							lOrderId = "";
						}

						String lRequestDate = String.valueOf(new Date().getTime());
						StringBuilder lAuthenticationData = new StringBuilder();
						lAuthenticationData.append(lPaymentId);
						lAuthenticationData.append(":");
						lAuthenticationData.append(lClientId);
						lAuthenticationData.append(":");
						lAuthenticationData.append(lBankTransactionId);
						lAuthenticationData.append(":");
						lAuthenticationData.append(lOrderId);
						lAuthenticationData.append(":");
						lAuthenticationData.append(lStrTransactionDate);
						lAuthenticationData.append(":");
						lAuthenticationData.append(lRequestDate.toString());
						lAuthenticationData.append(":");
						lAuthenticationData.append(lBillNumber);
						lAuthenticationData.append(":");
						lAuthenticationData.append(lTransactionCharge.toPlainString());
						lAuthenticationData.append(":");
						lAuthenticationData.append(lClientToken);

						String lAuthenticationToken = EncryptionUtility.generateMD5(lAuthenticationData.toString());

						JSONObject lJsonData = new JSONObject();

						lJsonData.put("client_id", lClientId);
						lJsonData.put("bank_transaction_id", lBankTransactionId);
						lJsonData.put("order_id", lOrderId);
						lJsonData.put("transaction_date", lStrTransactionDate);

						lJsonData.put("payment_id", lPaymentId);
						lJsonData.put("request_date", lRequestDate);
						lJsonData.put("bill_number", lBillNumber);
						lJsonData.put("amount", lTransactionCharge.toPlainString());
						lJsonData.put("authentication", lAuthenticationToken);
						if (lPaymentStatus.equalsIgnoreCase("Pending") || lPaymentStatus.equalsIgnoreCase("New")) {
							lJsonData.put("transaction_type", "double_verification");
						} else {
							lJsonData.put("transaction_type", "status");
						}

						if (logger.isDebugEnabled())
							logger.debug("Payment Status request" + lJsonData.toString());

						String lPaymentResponse = WebServiceUtil.getResponse(lUrlPaymentStatus, lJsonData.toString(),
								WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON, WorkflowConstants.REQUEST_TYPE_POST);
						if (logger.isDebugEnabled())
							logger.debug("Payment Status response2" + lPaymentResponse);

						if (lPaymentStatus.equalsIgnoreCase("Pending") || lPaymentStatus.equalsIgnoreCase("New")) {
							this.processPaymentDVerification(lPaymentResponse, lPaymentId, lOrderId, lJsonData,
									lPaymentStatus);
						} else {
							this.processPaymentStatus(lPaymentResponse, lPaymentId, lOrderId, lJsonData);
						}
					} catch (Exception e) {
						logger.fatal("Error while verifying status for paymentId", e);
					}
				}
			}
		} catch (Exception e) {
			logger.fatal("Error while executing verify order payment status", e);
		} finally {
			if (lConnection != null) {
				try {
					lConnection.close();
				} catch (SQLException e) {
					logger.fatal("Unable to close connection in verify order payment status servlet", e);
				}
				lConnection = null;
				lmDataAccessObject.setConnection(null);
			}
		}
		if (logger.isDebugEnabled())
			logger.debug("Finished Verify order payment status");

	}

	public void processPaymentStatus(String pResponse, String pPaymentId, String pOrderid, JSONObject pRequest) {
		try {
			String lClientToken = ConfigReader.getProperty("PAYMENT_GATEWAY_CLIENT_TOKEN");
			JSONObject lJsonResponse = new JSONObject(pResponse);
			String lSellerCreditStatus = lJsonResponse.getString("seller_credit_status");
			String lSellerCreditRemarks = lJsonResponse.getString("seller_credit_remarks");
			String lBankReferenceId = lJsonResponse.getString("order_bank_ref_no");
			String lOrderId = lJsonResponse.getString("order_no");
			String lAmount = lJsonResponse.getString("order_amt");
			String lOrderStatus = lJsonResponse.getString("order_status");
			String seller_p_trans_id = lJsonResponse.getString("seller_p_trans_id");
			String lBillNumber = lJsonResponse.getString("order_bill_number");

			if (this.checkAuthenticationToken(lJsonResponse)) {
				if (lSellerCreditStatus.equalsIgnoreCase("S")) {
					this.updatePaymentPaymentStatus(pRequest, lJsonResponse, "Paid", lBillNumber);
				} else if (lSellerCreditStatus.equalsIgnoreCase("P")) {
					this.updatePaymentPaymentStatus(pRequest, lJsonResponse, "PendingCredit", lBillNumber);
				} else if (lSellerCreditStatus.equalsIgnoreCase("F")) {
					this.updatePaymentPaymentStatus(pRequest, lJsonResponse, "CreditFailed", lBillNumber);
				}
			} else {
				logger.fatal("Error while verifying checksum - " + pRequest.toString() + " ----- " + pResponse);
			}

		} catch (JSONException e) {
			logger.fatal("Error while processing checking payment status", e);
			logger.fatal("Order Id and Response for payment Status ::"+pOrderid +" ------ "+pResponse);
		} catch (Exception e) {

		}

	}

	public boolean checkAuthenticationToken(JSONObject paymentData) {
		boolean lIsDataAuthenticated = false;
		try {
			String lClientToken = ConfigReader.getProperty("PAYMENT_GATEWAY_CLIENT_TOKEN");
			String lBankReferenceId;
			lBankReferenceId = paymentData.getString("order_bank_ref_no");
			String lOrderId = paymentData.getString("order_no");
			String lAmount = paymentData.getString("order_amt");
			String lResponseAuthenticationToken = paymentData.getString("authentication");
			String seller_p_trans_id = paymentData.getString("seller_p_trans_id");
			String lBillNumber = paymentData.getString("order_bill_number");

			StringBuilder lAuthenticationData = new StringBuilder();
			lAuthenticationData.append(lBillNumber);
			lAuthenticationData.append(":");
			lAuthenticationData.append(lAmount);
			lAuthenticationData.append(":");
			lAuthenticationData.append(lOrderId);
			lAuthenticationData.append(":");
			lAuthenticationData.append(lClientToken);
			lAuthenticationData.append(":");
			lAuthenticationData.append(lBankReferenceId);
			lAuthenticationData.append(":");
			lAuthenticationData.append(seller_p_trans_id);

			String lAuthenticationToken = EncryptionUtility.generateMD5(lAuthenticationData.toString());
			return lResponseAuthenticationToken.equals(lAuthenticationToken);
		} catch (Exception e) {
			logger.fatal("Error while authenting data for payload" + paymentData.toString(), e);
		}
		return lIsDataAuthenticated;
	}

	public int updatePaymentDoubleVerificationStatus(String pBankReferenceId, JSONObject pRequest, JSONObject pResponse,
			String pOrderStatus, String pPaymentId, String pReceiptNumber) throws Exception {
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		String lStrQueryUpdateSuccessTransaction = "update order_payment_transaction set BANK_TRANSACTION_ID = ? , invoice_number = ? ,VERIFICATION_REQUEST_DATE = ? , VERIFICATION_REQUEST_DATA = ? , VERIFICATION_RESPONSE_DATA = ? , TRANSACTION_STATUS = ? , TRANSACTION_DATE = ?  where PAYMENT_ID = ?";
		List<String> lOrderPaymentTransactionParamList = new ArrayList<>();
		lOrderPaymentTransactionParamList.add(pBankReferenceId);
		lOrderPaymentTransactionParamList.add(pReceiptNumber);
		lOrderPaymentTransactionParamList.add(StringUtils.getDateAsString(new Date()));
		lOrderPaymentTransactionParamList.add(""); // pRequest.toString()
		lOrderPaymentTransactionParamList.add(""); // pResponse.toString()
		lOrderPaymentTransactionParamList.add(pOrderStatus);
		lOrderPaymentTransactionParamList.add(StringUtils.getDateAsString(new Date()));
		lOrderPaymentTransactionParamList.add(pPaymentId);
		return lMDataAccessObject.executeUpdate(lStrQueryUpdateSuccessTransaction, lOrderPaymentTransactionParamList);
	}

	public int updatePaymentPaymentStatus(JSONObject pRequest, JSONObject pResponse, String pOrderStatus,
			String pPaymentId) throws Exception {
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		String lStrQueryUpdateSuccessTransaction = "update order_payment_transaction set  STATUS_REQUEST_DATE = ? , STATUS_REQUEST_DATA = ? , STATUS_RESPONSE_DATA = ? , PAYMENT_STATUS = ?  where PAYMENT_ID = ?";
		List<String> lOrderPaymentTransactionParamList = new ArrayList<>();
		lOrderPaymentTransactionParamList.add(StringUtils.getDateAsString(new Date()));
		lOrderPaymentTransactionParamList.add(""); // pRequest.toString()
		lOrderPaymentTransactionParamList.add(""); // pResponse.toString()
		lOrderPaymentTransactionParamList.add(pOrderStatus);
		lOrderPaymentTransactionParamList.add(pPaymentId);
		return lMDataAccessObject.executeUpdate(lStrQueryUpdateSuccessTransaction, lOrderPaymentTransactionParamList);
	}

	public void processPaymentDVerification(String pResponse, String pPaymentId, String pOrderid, JSONObject pRequest,
			String oldStatus) {
		TransactionManager lTransactionManager = new TransactionManager();
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lJsonResponse = new JSONObject(pResponse);
			String lGemReceiptNumber = "";
			lTransactionManager.begin();
			
			if (lJsonResponse.has("response_code") && lJsonResponse.has("response_status")) {
				if (lJsonResponse.getString("response_code").equalsIgnoreCase("401")
						&& lJsonResponse.getString("response_status").equalsIgnoreCase("Error")) {
					this.updatePaymentDoubleVerificationStatus("", pRequest, lJsonResponse, "Failure", pPaymentId,
							lGemReceiptNumber);
					IOrderService lIOrderService = new OrderServiceImpl();
					Order lOrder = lIOrderService.getOrder(pOrderid);
					lOrder.setWfAction("paymentFailed");
					lResponse = lIOrderService.updateOrderPaymentStatus(lOrder);
					if (!JSONUtility.isSuccessResponse(lResponse)) {
						lTransactionManager.rollback();		
					}
				}
			} else {
				String lBankReferenceId = lJsonResponse.getString("order_bank_ref_no");
				String lOrderId = lJsonResponse.getString("order_no");
				String lAmount = lJsonResponse.getString("order_amt");
				String lOrderStatus = lJsonResponse.getString("order_status");
				String lBillNumber = lJsonResponse.getString("order_bill_number");

				JSONObject mailDetails = new JSONObject();
				mailDetails.put("order_number", lOrderId);
				mailDetails.put("contract_number", lOrderId);
				mailDetails.put("reference_number", lBankReferenceId);
				mailDetails.put("gem_reference_number", lBillNumber);
				mailDetails.put("payment_date", pRequest.getString("transaction_date"));
				mailDetails.put("amount_in_inr", lAmount);

				if (this.checkAuthenticationToken(lJsonResponse)) {
					IRevenueService lIRevenueService = new RevenueServiceImpl();
					IOrderService lIOrderService = new OrderServiceImpl();
					Order lOrder = lIOrderService.getOrder(lOrderId);
					String lFinancialYear = DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn());
					if (lOrderStatus.equalsIgnoreCase("Success")) {
						int lReceiptNumber = lIOrderService.getOrderPaymentReceiptNumber();
						Calendar now = Calendar.getInstance();
						int year = now.get(Calendar.YEAR);
						String yearInString = String.valueOf(year);
						lGemReceiptNumber = "GEM-" + yearInString + "-" + lReceiptNumber;
						this.updatePaymentDoubleVerificationStatus(lBankReferenceId, pRequest, lJsonResponse,
								lOrderStatus, pPaymentId, lGemReceiptNumber);

						lOrder.setPaymentId(pPaymentId);
						lOrder.setPaymentTransactionCharge(new BigDecimal(lAmount));
						lOrder.setWfAction("paymentSuccessful");
						lResponse = lIOrderService.updateOrderPaymentStatus(lOrder);
						if (JSONUtility.isSuccessResponse(lResponse)) {
							// send AMC/TC notification to seller
							lIRevenueService.sendAmcAndTcNotificationToSeller(mailDetails, lOrderStatus, lFinancialYear);
						} else {
							lTransactionManager.rollback();
						}
					} else if (lOrderStatus.equalsIgnoreCase("Failure")) {
						this.updatePaymentDoubleVerificationStatus(lBankReferenceId, pRequest, lJsonResponse,
								lOrderStatus, pPaymentId, lGemReceiptNumber);
						lOrder.setWfAction("paymentFailed");
						lResponse = lIOrderService.updateOrderPaymentStatus(lOrder);
						if (JSONUtility.isSuccessResponse(lResponse)) {
							// send AMC/TC notification to seller
							lIRevenueService.sendAmcAndTcNotificationToSeller(mailDetails, lOrderStatus, lFinancialYear);
						} else {
							lTransactionManager.rollback();
						}
					} else if (lOrderStatus.equalsIgnoreCase("Pending")) {
						boolean lFlag = true;
						if (oldStatus.equalsIgnoreCase("New")) {
							lOrder.setPaymentId(pPaymentId);
							lOrder.setPaymentTransactionCharge(new BigDecimal(lAmount));
							lOrder.setWfAction("paymentPending");
							lResponse = lIOrderService.updateOrderPaymentStatus(lOrder);
							
							if (JSONUtility.isSuccessResponse(lResponse)) {
								// send AMC/TC notification to seller
								lIRevenueService.sendAmcAndTcNotificationToSeller(mailDetails, lOrderStatus, lFinancialYear);
							} else {
								lTransactionManager.rollback();
								lFlag = false;
							}
						}
											
						if (lFlag) {
							this.updatePaymentDoubleVerificationStatus(lBankReferenceId, pRequest, lJsonResponse,
									lOrderStatus, pPaymentId, lGemReceiptNumber);
						}
						
					}
				} else {
					logger.fatal("Error while verifying checksum - " + pRequest.toString() + " ----- " + pResponse);
				}
			}
			lTransactionManager.commit();
		} catch (JSONException e) {
			logger.fatal(
					"Error while processing verifying payment status " + pRequest.toString() + " ----- " + pResponse,
					e);
		} catch (Exception e) {
			logger.fatal(
					"Error while processing verifying payment status" + pRequest.toString() + " ----- " + pResponse, e);
		} finally {
			lTransactionManager.rollback();
		}
	}
}
