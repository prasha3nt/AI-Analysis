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
import java.time.LocalDate;
import java.time.ZoneId;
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

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.constants.WfActionConstants;
import com.idal.gem.entities.OemSubscriptionDetails;
import com.idal.gem.interfaces.IOemService;
import com.idal.gem.service.OemServiceImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.EncryptionUtility;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.ServiceUtil;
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
 * Servlet implementation class VerifyOemSubscriptionPaymentStatus
 */
@WebServlet("/VerifyOemSubscriptionPaymentStatus")
public class VerifyOemSubscriptionPaymentStatus extends HttpServlet {

	private static final long serialVersionUID = -6821965724007735446L;
	private static final Logger logger = LogManager.getLogger(VerifyOemSubscriptionPaymentStatus.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public VerifyOemSubscriptionPaymentStatus() {
		super();
	}

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		doPost(request, response);
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		verifyOemSubscriptionPaymentStatus(request, response);
	}

	private void verifyOemSubscriptionPaymentStatus(HttpServletRequest request, HttpServletResponse response) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in verifyOemSubscriptionPaymentStatus");

		StringBuilder lOemSubscriptionQuery = new StringBuilder();
		lOemSubscriptionQuery.append("select PAYMENT_ID,BANK_TRANSACTION_ID,OEM_SUBSCRIPTION_DETAILS_ID,BILL_NUMBER,PAYMENT_GATEWAY_NAME,");
		lOemSubscriptionQuery.append("AMOUNT,BUYER_ID,REQUEST_DATE,AMOUNT,BUYER_ID,TRANSACTION_DATE,RESPONSE,TRANSACTION_STATUS ");
		lOemSubscriptionQuery.append("FROM OEM_PAYMENT_TRANSACTION ");
		lOemSubscriptionQuery.append("WHERE (TRANSACTION_STATUS = ? OR TRANSACTION_STATUS = ? OR TRANSACTION_STATUS = ?) ");
		lOemSubscriptionQuery.append("AND (PAYMENT_STATUS <> ? OR PAYMENT_STATUS IS NULL) AND REQUEST_DATE <= now() - INTERVAL 10 MINUTE");
		List<String> lOemSubscriptionQueryParam = new ArrayList<String>();
		lOemSubscriptionQueryParam.add(WorkflowConstants.PENDING_1);
		lOemSubscriptionQueryParam.add(LiteralConstants.SUCCESS);
		lOemSubscriptionQueryParam.add("New");
		lOemSubscriptionQueryParam.add("Paid");
		String lClientId = ConfigReader.getProperty("OEM_PAYMENT_GATEWAY_CLIENT_ID");
		String lClientToken = ConfigReader.getProperty("OEM_PAYMENT_GATEWAY_CLIENT_TOKEN");
		String lUrlPaymentStatus = ConfigReader.getProperty(LiteralConstants.PAYMENT_GATEWAY_STATUSAPI_URL);
		LocalDate lPaymentStatusCutOff = StringUtils
				.getDateFromString(ConfigReader.getProperty("VERIFY_PAYMENT_STATUS_CUTOFF")).toInstant()
				.atZone(ZoneId.systemDefault()).toLocalDate();
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			lConnection = ServiceUtil.getInstance().getConnection();
			lmDataAccessObject.setConnection(lConnection);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lOemSubscriptionQuery.toString(),
					lOemSubscriptionQueryParam);
			if (lDataList != null && !lDataList.isEmpty()) {
				for (int i = 0; i < lDataList.size(); i++) {
					try {
						String lBankTransactionId = "";
						String lPaymentId = "";
						String lBillNumber = "";
						String lStrTransactionDate = "";

						if (lDataList.get(i).get(LiteralConstants.BANK_TRANSACTION_ID) != null)
							lBankTransactionId = lDataList.get(i).get(LiteralConstants.BANK_TRANSACTION_ID).toString();

						if (lDataList.get(i).get(WorkflowConstants.PAYMNET_ID) != null)
							lPaymentId = lDataList.get(i).get(WorkflowConstants.PAYMNET_ID).toString();

						if (lDataList.get(i).get(LiteralConstants.BILL_NUMBER_UPPERCASE) != null)
							lBillNumber = lDataList.get(i).get(LiteralConstants.BILL_NUMBER_UPPERCASE).toString();

						BigDecimal lTransactionCharge = new BigDecimal(lDataList.get(i).get(LiteralConstants.AMOUNT_UPPERCASE).toString());

						SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat(LiteralConstants.DATE_PATTERN);

						try {
							if (lDataList.get(i).get(LiteralConstants.TRANSACTION_DATE_1) != null) {
								Date lDateTransactionDate = (Date) lDataList.get(i).get(LiteralConstants.TRANSACTION_DATE_1);
								lStrTransactionDate = lTransactionDateFormat.format(lDateTransactionDate);
							}
						} catch (Exception e) {

						}
						String lOrderId = lDataList.get(i).get("OEM_SUBSCRIPTION_DETAILS_ID").toString();
						String lPaymentStatus = lDataList.get(i).get(LiteralConstants.TRANSACTION_STATUS).toString();
						LocalDate lTransactionRequestDate = StringUtils
								.getDateFromString(lDataList.get(i).get(LiteralConstants.REQUEST_DATE).toString(), LiteralConstants.DATETIME_FORMAT).toInstant()
								.atZone(ZoneId.systemDefault()).toLocalDate();

						if (lPaymentStatus.equalsIgnoreCase(WorkflowConstants.PENDING_1) || lPaymentStatus.equalsIgnoreCase("New")) {
							lBankTransactionId = "";
						} else {
							lOrderId = "";
							if(lTransactionRequestDate.isAfter(lPaymentStatusCutOff)) {
								continue;
							}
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

						lJsonData.put(LiteralConstants.CLIENT_ID_1, lClientId);
						lJsonData.put(LiteralConstants.BANK_TRANSACTION_ID_LOWERCASE, lBankTransactionId);
						lJsonData.put(LiteralConstants.ORDER_ID, lOrderId);
						lJsonData.put(LiteralConstants.TRANSACTION_DATE, lStrTransactionDate);

						lJsonData.put(LiteralConstants.PAYMENT_ID, lPaymentId);
						lJsonData.put(LiteralConstants.REQUEST_DATE_1, lRequestDate);
						lJsonData.put(LiteralConstants.BILL_NUMBER, lBillNumber);
						lJsonData.put(LiteralConstants.AMOUNT, lTransactionCharge.toPlainString());
						lJsonData.put(LiteralConstants.AUTHENTICATION, lAuthenticationToken);
						if (lPaymentStatus.equalsIgnoreCase(WorkflowConstants.PENDING_1) || lPaymentStatus.equalsIgnoreCase("New")) {
							lJsonData.put(LiteralConstants.TRANSACTION_TYPE, "double_verification");
						} else {
							lJsonData.put(LiteralConstants.TRANSACTION_TYPE, LiteralConstants.STATUS);
						}

						if (logger.isDebugEnabled())
							logger.debug("Payment Status request" + lJsonData.toString());

						String lPaymentResponse = WebServiceUtil.getResponse(lUrlPaymentStatus, lJsonData.toString(),
								WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON, WorkflowConstants.REQUEST_TYPE_POST);
						if (logger.isDebugEnabled())
							logger.debug("Payment Status response2" + lPaymentResponse);

						if (lPaymentStatus.equalsIgnoreCase(WorkflowConstants.PENDING_1) || lPaymentStatus.equalsIgnoreCase("New")) {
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

	private void processPaymentDVerification(String pResponse, String pPaymentId, String pOrderid, JSONObject pRequest,
			String oldStatus) {
		TransactionManager lTransactionManager = new TransactionManager();
		try {
			JSONObject lJsonResponse = new JSONObject(pResponse);
			String lGemReceiptNumber = "";
			lTransactionManager.begin();
			if (lJsonResponse.has(LiteralConstants.RESPONSE_CODE) && lJsonResponse.has(LiteralConstants.RESPONSE_STATUS)) {
				if (lJsonResponse.getString(LiteralConstants.RESPONSE_CODE).equalsIgnoreCase("401")
						&& lJsonResponse.getString(LiteralConstants.RESPONSE_STATUS).equalsIgnoreCase("Error")) {
					this.updatePaymentDoubleVerificationStatus("", pRequest, lJsonResponse, LiteralConstants.FAILURE, pPaymentId,
							lGemReceiptNumber);
					IOemService lIOemService = new OemServiceImpl();
					OemSubscriptionDetails lOemSubscriptionDetails = lIOemService.getOemSubscriptionDetailsById(pOrderid);
					lOemSubscriptionDetails.setWfAction(WfActionConstants.paymentFailed);
					lIOemService.updateSubscriptionPaymentStatusBySubscription(lOemSubscriptionDetails);
				}
			} else {
				SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd-MM-yyyy");
				String lBankReferenceId = lJsonResponse.getString("order_bank_ref_no");
				String lOrderId = lJsonResponse.getString("order_no");
				String lAmount = lJsonResponse.getString("order_amt");
				String lOrderStatus = lJsonResponse.getString(WorkflowConstants.ORDER_STATUS);
				String lBillNumber = lJsonResponse.getString(WorkflowConstants.ORDER_BILL_NUMBER);

				JSONObject lMailDetailJson = new JSONObject();
				lMailDetailJson.put("oem_subscription_details_id", lOrderId);
				lMailDetailJson.put(WorkflowConstants.REFERENCE_NUMBER, lBankReferenceId);
				lMailDetailJson.put(LiteralConstants.GEM_REFERENCE_NUMBER, lBillNumber);
				lMailDetailJson.put("payment_date",
						StringUtils.isNotBlank(pRequest.getString("transaction_date"))
								? pRequest.getString("transaction_date")
								: lTransactionDateFormat.format(new Date()));
				lMailDetailJson.put(WorkflowConstants.AMOUNT_IN_INR, lAmount);

				if (this.checkAuthenticationToken(lJsonResponse)) {
					IOemService lIOemService = new OemServiceImpl();
					OemSubscriptionDetails lOemSubscriptionDetails = lIOemService.getOemSubscriptionDetailsById(lOrderId);
					if (lOrderStatus.equalsIgnoreCase(LiteralConstants.SUCCESS)) {
						int lReceiptNumber = lIOemService.getOemSubscriptionInvoiceNumber();
						Calendar now = Calendar.getInstance();
						int year = now.get(Calendar.YEAR);
						String yearInString = String.valueOf(year);
						lGemReceiptNumber = "GEM-OEM-" + yearInString + "-" + lReceiptNumber;
						this.updatePaymentDoubleVerificationStatus(lBankReferenceId, pRequest, lJsonResponse,
								lOrderStatus, pPaymentId, lGemReceiptNumber);

						lOemSubscriptionDetails.setPaymentId(pPaymentId);
						lOemSubscriptionDetails.setTransactionCharges(new BigDecimal(lAmount));
						lOemSubscriptionDetails.setWfAction(WfActionConstants.paymentSuccessful);
						lIOemService.updateSubscriptionPaymentStatusBySubscription(lOemSubscriptionDetails);
						lIOemService.insertOemEinvoiceData(lOemSubscriptionDetails);
						/* START changes for GEMFMT-2118 */
						final boolean lIsTdsApplicableOnInvoice;
						final String lSelectInvoiceNum = QueryHelper.getQueryByName("tds_applicable_on_invoice_check");
						final List<String> lInputParam = new ArrayList<>();
						lInputParam.add(lOrderId);
						lInputParam.add(LiteralConstants.SUCCESS);
						final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
						final List<HashMap<String, Object>> lResultList = lmDataAccessObject
								.fetchValues(lSelectInvoiceNum, lInputParam);
						lIsTdsApplicableOnInvoice = (StringUtils.isNotEmpty(lResultList) && lResultList.get(0) != null);
						lMailDetailJson.put("is_tds_applicable_on_invoice", lIsTdsApplicableOnInvoice);
						/* END changes for GEMFMT-2118 */
						MailNotificationUtility.oemSubscriptionPaymentStatusNotification(lMailDetailJson, lOrderStatus,
								"OEM-Subscription-Payment");
					} else if (lOrderStatus.equalsIgnoreCase(LiteralConstants.FAILURE)) {
						this.updatePaymentDoubleVerificationStatus(lBankReferenceId, pRequest, lJsonResponse,
								lOrderStatus, pPaymentId, lGemReceiptNumber);

						lOemSubscriptionDetails.setWfAction(WfActionConstants.paymentFailed);
						lIOemService.updateSubscriptionPaymentStatusBySubscription(lOemSubscriptionDetails);
						MailNotificationUtility.oemSubscriptionPaymentStatusNotification(lMailDetailJson, lOrderStatus,
								"OEM-Subscription-Payment");
					} else if (lOrderStatus.equalsIgnoreCase(WorkflowConstants.PENDING_1)) {
						if (oldStatus.equalsIgnoreCase("New")) {
							lOemSubscriptionDetails.setPaymentId(pPaymentId);
							lOemSubscriptionDetails.setTransactionCharges(new BigDecimal(lAmount));
							lOemSubscriptionDetails.setWfAction("paymentPending");
							lIOemService.updateSubscriptionPaymentStatusBySubscription(lOemSubscriptionDetails);
							MailNotificationUtility.oemSubscriptionPaymentStatusNotification(lMailDetailJson,
									lOrderStatus, "OEM-Subscription-Payments");
						}
						this.updatePaymentDoubleVerificationStatus(lBankReferenceId, pRequest, lJsonResponse,
								lOrderStatus, pPaymentId, lGemReceiptNumber);
					}
				} else {
					logger.fatal("Error while verifying checksum - " + pRequest.toString() + " ------ " + pResponse);
				}
			}
			lTransactionManager.commit();
		} catch (JSONException e) {
			logger.fatal(
					"Error while processing verifying payment status " + pRequest.toString() + " ------ " + pResponse,
					e);
		} catch (Exception e) {
			logger.fatal(
					"Error while processing verifying payment status" + pRequest.toString() + " ----- " + pResponse, e);
		} finally {
			lTransactionManager.rollback();
		}
	}

	private int updatePaymentDoubleVerificationStatus(String pBankReferenceId, JSONObject pRequest, JSONObject pResponse,
			String pOrderStatus, String pPaymentId, String pReceiptNumber) throws Exception {
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		String lStrQueryUpdateSuccessTransaction = "update oem_payment_transaction set BANK_TRANSACTION_ID = ?, invoice_number = ?, VERIFICATION_REQUEST_DATE = ?, VERIFICATION_REQUEST_DATA = ?, VERIFICATION_RESPONSE_DATA = ?, TRANSACTION_STATUS = ?, TRANSACTION_DATE = ? where PAYMENT_ID = ?";
		List<String> lOrderPaymentTransactionParamList = new ArrayList<>();
		lOrderPaymentTransactionParamList.add(pBankReferenceId);
		lOrderPaymentTransactionParamList.add(pReceiptNumber);
		lOrderPaymentTransactionParamList.add(StringUtils.getDateAsString(new Date()));
		lOrderPaymentTransactionParamList.add(""); 
		lOrderPaymentTransactionParamList.add(""); 
		lOrderPaymentTransactionParamList.add(pOrderStatus);
		lOrderPaymentTransactionParamList.add(StringUtils.getDateAsString(new Date()));
		lOrderPaymentTransactionParamList.add(pPaymentId);
		return lMDataAccessObject.executeUpdate(lStrQueryUpdateSuccessTransaction, lOrderPaymentTransactionParamList);
	}

	private void processPaymentStatus(String pResponse, String pPaymentId, String pOrderid, JSONObject pRequest) {
		try {
			JSONObject lJsonResponse = new JSONObject(pResponse);
			String lSellerCreditStatus = lJsonResponse.getString("seller_credit_status");
			String lBillNumber = lJsonResponse.getString(WorkflowConstants.ORDER_BILL_NUMBER);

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
		} catch (Exception e) {

		}
	}

	private boolean checkAuthenticationToken(JSONObject paymentData) {
		boolean lIsDataAuthenticated = false;
		try {
			String lClientToken = ConfigReader.getProperty("OEM_PAYMENT_GATEWAY_CLIENT_TOKEN");
			String lBankReferenceId = paymentData.getString("order_bank_ref_no");
			String lOrderId = paymentData.getString("order_no");
			String lAmount = paymentData.getString("order_amt");
			String lResponseAuthenticationToken = paymentData.getString(LiteralConstants.AUTHENTICATION);
			String seller_p_trans_id = paymentData.getString("seller_p_trans_id");
			String lBillNumber = paymentData.getString(WorkflowConstants.ORDER_BILL_NUMBER);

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

	private int updatePaymentPaymentStatus(JSONObject pRequest, JSONObject pResponse, String pOrderStatus,
			String pPaymentId) throws Exception {
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		String lStrQueryUpdateSuccessTransaction = "update oem_payment_transaction set STATUS_REQUEST_DATE = ?, STATUS_REQUEST_DATA = ?, STATUS_RESPONSE_DATA = ?, PAYMENT_STATUS = ? where PAYMENT_ID = ?";
		List<String> lOrderPaymentTransactionParamList = new ArrayList<>();
		lOrderPaymentTransactionParamList.add(StringUtils.getDateAsString(new Date()));
		lOrderPaymentTransactionParamList.add(""); 
		lOrderPaymentTransactionParamList.add(""); 
		lOrderPaymentTransactionParamList.add(pOrderStatus);
		lOrderPaymentTransactionParamList.add(pPaymentId);
		return lMDataAccessObject.executeUpdate(lStrQueryUpdateSuccessTransaction, lOrderPaymentTransactionParamList);
	}

}