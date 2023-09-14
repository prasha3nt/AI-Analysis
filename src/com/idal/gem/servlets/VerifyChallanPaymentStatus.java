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
import com.idal.gem.entities.ChallanMaster;
import com.idal.gem.events.GenerateEpbgPaymentReceipt;
import com.idal.gem.interfaces.IEpbgService;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.service.EpbgServiceImpl;
import com.idal.gem.service.OrderServiceImpl;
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
 * Servlet implementation class VerifyChallanPaymentStatus
 * 
 */
@WebServlet("/VerifyChallanPaymentStatus")
public class VerifyChallanPaymentStatus extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger logger = LogManager.getLogger(VerifyChallanPaymentStatus.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public VerifyChallanPaymentStatus() {
		super();
	}

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		response.getWriter().append("Served at: ").append(request.getContextPath());
		doPost(request, response);
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		verifyPaymentStatus(request, response);
	}

	private void verifyPaymentStatus(HttpServletRequest request, HttpServletResponse response) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in verifyPaymentStatus");

		StringBuilder lSelectQuery = new StringBuilder("select PAYMENT_ID, BANK_TRANSACTION_ID, CHALLAN_NUMBER, BILL_NUMBER, PAYMENT_GATEWAY_NAME, ");
		lSelectQuery.append("AMOUNT, REQUEST_DATE, AMOUNT, BUYER_ID, TRANSACTION_DATE, response_data, TRANSACTION_STATUS ");
		lSelectQuery.append("FROM OT_PAYMENT_TRANSACTION ");
		lSelectQuery.append("WHERE (TRANSACTION_STATUS = ? OR TRANSACTION_STATUS = ? OR TRANSACTION_STATUS = ? ) ");
		lSelectQuery.append("AND (PAYMENT_STATUS <> ? OR PAYMENT_STATUS IS NULL) AND REQUEST_DATE <= now() - INTERVAL 10 MINUTE");
		List<String> lQueryParam = new ArrayList<String>();
		lQueryParam.add(LiteralConstants.PENDING);
		lQueryParam.add("Success");
		lQueryParam.add("New");
		lQueryParam.add("Paid");
		String lClientId = ConfigReader.getProperty("EPBG_PAYMENT_GATEWAY_CLIENT_ID");
		String lClientToken = ConfigReader.getProperty("EPBG_PAYMENT_GATEWAY_CLIENT_TOKEN");
		String lUrlPaymentStatus = "https://api.gemorion.org/v2/paymentstatus";
		LocalDate lPaymentStatusCutOff = StringUtils
				.getDateFromString(ConfigReader.getProperty("VERIFY_PAYMENT_STATUS_CUTOFF")).toInstant()
				.atZone(ZoneId.systemDefault()).toLocalDate();
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			lConnection = ServiceUtil.getInstance().getConnection();
			lmDataAccessObject.setConnection(lConnection);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lSelectQuery.toString(), lQueryParam);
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

						SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd-MM-yyyy");

						try {
							if (lDataList.get(i).get("TRANSACTION_DATE") != null) {
								Date lDateTransactionDate = (Date) lDataList.get(i).get("TRANSACTION_DATE");
								lStrTransactionDate = lTransactionDateFormat.format(lDateTransactionDate);
							}
						} catch (Exception e) {

						}
						String lChallanNumber = lDataList.get(i).get("CHALLAN_NUMBER").toString();
						String lPaymentStatus = lDataList.get(i).get("TRANSACTION_STATUS").toString();
						LocalDate lTransactionRequestDate = StringUtils
								.getDateFromString(lDataList.get(i).get("REQUEST_DATE").toString(), "yyyy-MM-dd HH:mm:ss").toInstant()
								.atZone(ZoneId.systemDefault()).toLocalDate();

						if (lPaymentStatus.equalsIgnoreCase(LiteralConstants.PENDING) || lPaymentStatus.equalsIgnoreCase("New")) {
							lBankTransactionId = "";
						} else {
							lChallanNumber = "";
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
						lAuthenticationData.append(lChallanNumber);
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
						lJsonData.put("order_id", lChallanNumber);
						lJsonData.put(LiteralConstants.TRANSACTION_DATE, lStrTransactionDate);

						lJsonData.put("payment_id", lPaymentId);
						lJsonData.put("request_date", lRequestDate);
						lJsonData.put("bill_number", lBillNumber);
						lJsonData.put(LiteralConstants.AMOUNT, lTransactionCharge.toPlainString());
						lJsonData.put("authentication", lAuthenticationToken);
						
						if (lPaymentStatus.equalsIgnoreCase(LiteralConstants.PENDING) || lPaymentStatus.equalsIgnoreCase("New")) {
							lJsonData.put("transaction_type", "double_verification");
						} else {
							lJsonData.put("transaction_type", "status");
						}

						if (logger.isDebugEnabled())
							logger.debug("Payment Status request" + lJsonData.toString());

						/*String lPaymentResponse = "{\"order_bill_number\":\"1694607987762\",\"order_no\":\"95\",\"order_gtw_id\":\"\",\"order_status\":\"Success\",\"order_bank_ref_no\":\"abc123\",\"order_tax\":\"\",\"order_bill_email\":\"\",\"order_notes\":\"\",\"order_capt_amt\":\"\",\"order_gross_amt\":\"\",\"order_amt\":\"127440.00\",\"tracking_id\":\"\",\"order_bill_state\":\"\",\"order_bill_city\":\"\",\"order_bill_country\":\"\",\"order_discount\":\"\",\"order_TDS\":\"\",\"order_date_time\":\"\",\"order_bill_address\":\"\",\"order_ip\":\"\",\"order_currency\":\"\",\"order_fee_flat\":\"\",\"order_bill_tel\":\"\",\"order_device_type\":\"\",\"order_fraud_status\":\"\",\"order_bill_zip\":\"\",\"order_bill_name\":\"\",\"order_bank_response\":\"S\",\"seller_drcr_date\":\"55672-05-07\r\n" + 
								"23:56:44\",\"seller_p_trans_id\":\"864597\",\"order_transaction_date\":\"55672-05-07\r\n" + 
								"23:56:44\",\"seller_credit_status\":\"\",\"seller_credit_remarks\":\"\",\"order_cancel_status\":\"\",\"order_cancel_remarks\":\"\",\"authentication\":\"825ac1349416caf905a472471e5f3b5d\"}";WebServiceUtil.getResponse(lUrlPaymentStatus, lJsonData.toString(),
								WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON, WorkflowConstants.REQUEST_TYPE_POST);*/
						String lPaymentResponse = WebServiceUtil.getResponse(lUrlPaymentStatus, lJsonData.toString(),
								WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON, WorkflowConstants.REQUEST_TYPE_POST);

						if (logger.isDebugEnabled())
							logger.debug("Payment Status response2" + lPaymentResponse);

						if (lPaymentStatus.equalsIgnoreCase(LiteralConstants.PENDING) || lPaymentStatus.equalsIgnoreCase("New")) {
							this.processPaymentDVerification(lPaymentResponse, lPaymentId, lChallanNumber, lJsonData,
									lPaymentStatus);
						} else {
							this.processPaymentStatus(lPaymentResponse, lPaymentId, lChallanNumber, lJsonData);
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
			logger.debug("Leaving verifyPaymentStatus");
	}

	private void processPaymentDVerification(String pResponse, String pPaymentId, String pChallanNumber,
			JSONObject pRequest, String oldStatus) {
		TransactionManager lTransactionManager = new TransactionManager();
		try {
			JSONObject lJsonResponse = new JSONObject(pResponse);
			String lGemReceiptNumber = "";
			lTransactionManager.begin();
			
			if (lJsonResponse.has(LiteralConstants.RESPONSE_CODE) && lJsonResponse.has(LiteralConstants.RESPONSE_STATUS)) {
				if (lJsonResponse.getString(LiteralConstants.RESPONSE_CODE).equalsIgnoreCase("401")
						&& lJsonResponse.getString(LiteralConstants.RESPONSE_STATUS).equalsIgnoreCase("Error")) {
					IEpbgService lIEpbgService = new EpbgServiceImpl();
					ChallanMaster lChallanMaster = lIEpbgService.getChallan(pChallanNumber);
					if(lChallanMaster.getIsEinvoiceGenerated().equalsIgnoreCase("Y")){
						final String lSelectOrderQuery = QueryHelper.getQueryByName("select_address_transaction_einvoice_epbg");
						final List<String> lInputParam = new ArrayList<>();
						lInputParam.add(pChallanNumber);
						final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
						final List<HashMap<String, Object>> lSelectQueryResult = lmDataAccessObject.fetchValues(lSelectOrderQuery, lInputParam);
						
						if (lSelectQueryResult != null) {
							lGemReceiptNumber=lSelectQueryResult.get(0).get("invoice_number").toString();
						} 
					}
					this.updatePaymentDoubleVerificationStatus("", pRequest, lJsonResponse, "Failure", pPaymentId,
							lGemReceiptNumber);
					
					lChallanMaster.setWfAction("paymentFailed");
					lIEpbgService.updateChallanPaymentStatusByChallan(lChallanMaster);
				}
			} else {
				String lBankReferenceId = lJsonResponse.getString("order_bank_ref_no");
				String lOrderId = lJsonResponse.getString("order_no");
				String lAmount = lJsonResponse.getString("order_amt");
				String lOrderStatus = lJsonResponse.getString("order_status");
				String lBillNumber = lJsonResponse.getString("order_bill_number");

				JSONObject lMailDetailJson = new JSONObject();
				lMailDetailJson.put("challan_number", lOrderId);
				lMailDetailJson.put("reference_number", lBankReferenceId);
				lMailDetailJson.put("gem_reference_number", lBillNumber);
				lMailDetailJson.put("payment_date", pRequest.getString(LiteralConstants.TRANSACTION_DATE));
				lMailDetailJson.put("amount_in_inr", lAmount);

				if (this.checkAuthenticationToken(lJsonResponse)) {
					IEpbgService lIEpbgService = new EpbgServiceImpl();
					ChallanMaster lChallanMaster = lIEpbgService.getChallan(lOrderId);
					IOrderService lIOrderService = new OrderServiceImpl();
					if(lChallanMaster.getIsEinvoiceGenerated().equalsIgnoreCase("Y")){
						final String lSelectOrderQuery = QueryHelper.getQueryByName("select_address_transaction_einvoice_epbg");
						final List<String> lInputParam = new ArrayList<>();
						lInputParam.add(pChallanNumber);
						final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
						final List<HashMap<String, Object>> lSelectQueryResult = lmDataAccessObject.fetchValues(lSelectOrderQuery, lInputParam);
						
						if (lSelectQueryResult != null) {
							lGemReceiptNumber=lSelectQueryResult.get(0).get("invoice_number").toString();
						} 
					}
					if (lOrderStatus.equalsIgnoreCase("Success")) {
						int lReceiptNumber = lIOrderService.getOrderPaymentReceiptNumber();
						Calendar now = Calendar.getInstance();
						int year = now.get(Calendar.YEAR);
						String yearInString = String.valueOf(year);
						if(StringUtils.isEmpty(lGemReceiptNumber)) {
						lGemReceiptNumber = "GEM-" + yearInString + "-" + lReceiptNumber;
						}
						this.updatePaymentDoubleVerificationStatus(lBankReferenceId, pRequest, lJsonResponse,
								lOrderStatus, pPaymentId, lGemReceiptNumber);

						lChallanMaster.setPaymentId(pPaymentId);
						lChallanMaster.setTransactionCharge(new BigDecimal(lAmount));
						lChallanMaster.setWfAction(WfActionConstants.paymentSuccessful);
						lChallanMaster.setChallanStatus(WorkflowConstants.GEM_CHALLAN_STATUS_CHALLAN_PAID);
						lIEpbgService.updateChallanPaymentStatusByChallan(lChallanMaster);
						if(!lChallanMaster.getIsEinvoiceGenerated().equalsIgnoreCase("Y"))
							lIEpbgService.insertChallanEinvoiceData(lChallanMaster);
						GenerateEpbgPaymentReceipt generatePaymentReceipt = new GenerateEpbgPaymentReceipt();
						generatePaymentReceipt.execute(lChallanMaster);
						MailNotificationUtility.epbgChallanPaymentStatusNotification(lMailDetailJson, lOrderStatus,
								"EPBG-Challan-Payment");
					} else if (lOrderStatus.equalsIgnoreCase("Failure")) {
						
						this.updatePaymentDoubleVerificationStatus(lBankReferenceId, pRequest, lJsonResponse,
								lOrderStatus, pPaymentId, lGemReceiptNumber);

						lChallanMaster.setWfAction("paymentFailed");
						lIEpbgService.updateChallanPaymentStatusByChallan(lChallanMaster);

						MailNotificationUtility.epbgChallanPaymentStatusNotification(lMailDetailJson, lOrderStatus,
								"EPBG-Challan-Payment");
					} else if (lOrderStatus.equalsIgnoreCase(LiteralConstants.PENDING)) {
						if (oldStatus.equalsIgnoreCase("New")) {
							lChallanMaster.setPaymentId(pPaymentId);
							lChallanMaster.setTransactionCharge(new BigDecimal(lAmount));
							lChallanMaster.setWfAction("paymentPending");
							lIEpbgService.updateChallanPaymentStatusByChallan(lChallanMaster);

							MailNotificationUtility.epbgChallanPaymentStatusNotification(lMailDetailJson, lOrderStatus,
									"EPBG-Challan-Payment");
						}
						this.updatePaymentDoubleVerificationStatus(lBankReferenceId, pRequest, lJsonResponse,
								lOrderStatus, pPaymentId, lGemReceiptNumber);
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

	private int updatePaymentDoubleVerificationStatus(String pBankReferenceId, JSONObject pRequest,
			JSONObject pResponse, String pOrderStatus, String pPaymentId, String pReceiptNumber) throws Exception {
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		String lStrQueryUpdateSuccessTransaction = "update ot_payment_transaction set BANK_TRANSACTION_ID = ?, invoice_number = ?, VERIFICATION_REQUEST_DATE = ?, VERIFICATION_REQUEST_DATA = ?, VERIFICATION_RESPONSE_DATA = ?, TRANSACTION_STATUS = ?, TRANSACTION_DATE = ? where PAYMENT_ID = ?";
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
		} catch (Exception e) {
			logger.fatal("Exception in processPaymentStatus : ", e);
		}
	}

	private boolean checkAuthenticationToken(JSONObject paymentData) {
		boolean lIsDataAuthenticated = false;
		try {
			String lClientToken = ConfigReader.getProperty("EPBG_PAYMENT_GATEWAY_CLIENT_TOKEN");
			String lBankReferenceId = paymentData.getString("order_bank_ref_no");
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

	private int updatePaymentPaymentStatus(JSONObject pRequest, JSONObject pResponse, String pOrderStatus,
			String pPaymentId) throws Exception {
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		String lStrQueryUpdateSuccessTransaction = "update ot_payment_transaction set STATUS_REQUEST_DATE = ?, STATUS_REQUEST_DATA = ?, STATUS_RESPONSE_DATA = ?, PAYMENT_STATUS = ? where PAYMENT_ID = ?";
		List<String> lOrderPaymentTransactionParamList = new ArrayList<>();
		lOrderPaymentTransactionParamList.add(StringUtils.getDateAsString(new Date()));
		lOrderPaymentTransactionParamList.add(""); 
		lOrderPaymentTransactionParamList.add(""); 
		lOrderPaymentTransactionParamList.add(pOrderStatus);
		lOrderPaymentTransactionParamList.add(pPaymentId);
		return lMDataAccessObject.executeUpdate(lStrQueryUpdateSuccessTransaction, lOrderPaymentTransactionParamList);
	}
}
