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
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.constants.WfActionConstants;
import com.idal.gem.entities.Order;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IRevenueService;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.service.RevenueServiceImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.EncryptionUtility;
import com.idal.gem.tools.JSONUtility;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.TransactionManager;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;
import com.polaris.tools.WebServiceUtil;

/**
 * 
 * @author Ashish D
 * @since 1.0
 * @version 1.0 Servlet implementation class VerifyOrderPaymentStatus
 * 
 */
@WebServlet("/VerifyOrderPaymentTransactionStatus")
public class VerifyOrderPaymentTransactionStatus extends HttpServlet {

	private static final long serialVersionUID = -1221595090357075692L;
	private static final Logger LOGGER = LogManager.getLogger(VerifyOrderPaymentTransactionStatus.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public VerifyOrderPaymentTransactionStatus() {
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
		LoggerUtility.printDebugLog(LOGGER, "Starting verify order  transaction status");
		StringBuilder lQuery = new StringBuilder();
		String ltimeFrame = ConfigReader.getProperty("PAYMENT_AUTO_CANCEL_TIME_FRAME");
		lQuery.append("select PAYMENT_ID,BANK_TRANSACTION_ID,CONTRACT_NUMBER,BILL_NUMBER,PAYMENT_GATEWAY_NAME,AMOUNT,BUYER_ID,REQUEST_DATE,AMOUNT,BUYER_ID,TRANSACTION_DATE,RESPONSE,TRANSACTION_STATUS FROM ORDER_PAYMENT_TRANSACTION WHERE (TRANSACTION_STATUS = ? OR TRANSACTION_STATUS = ?) AND REQUEST_DATE <= now() - INTERVAL 10 MINUTE and REQUEST_DATE >= date(NOW() - INTERVAL ");
		lQuery.append(ltimeFrame);
		lQuery.append(")");
		List<String> lQueryParam = new ArrayList<>();
		lQueryParam.add(WorkflowConstants.PENDING_1);
		lQueryParam.add("New");
		String lClientId = ConfigReader.getProperty(LiteralConstants.PAYMENT_GATEWAY_CLIENT_ID);
		String lClientToken = ConfigReader.getProperty(LiteralConstants.PAYMENT_GATEWAY_CLIENT_TOKEN);
		String lUrlPaymentStatus = ConfigReader.getProperty(LiteralConstants.PAYMENT_GATEWAY_STATUSAPI_URL);
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			lConnection = ServiceUtil.getInstance().getConnection();
			lmDataAccessObject.setConnection(lConnection);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery.toString(), lQueryParam);
			if (StringUtils.isNotEmpty(lDataList)) {
				this.updateOrderPaymentTransactionStatus(lDataList, lmDataAccessObject);
				for (HashMap<String, Object> lRow : lDataList) {
					this.makeApiCall(lRow, lClientId, lClientToken, lUrlPaymentStatus);
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Error while executing verify order payment transaction status", e);
		} finally {
			if (lConnection != null) {
				try {
					lConnection.close();
				} catch (SQLException e) {
					LOGGER.fatal("Unable to close connection in verify order payment transaction status servlet", e);
				}
				lConnection = null;
				lmDataAccessObject.setConnection(null);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "Finished Verify order payment transaction status");
	}

	public JSONObject makeApiCall(HashMap<String, Object> pRow, String lClientId, String lClientToken,
			String lUrlPaymentStatus) {
		String lBankTransactionId = "";
		String lPaymentId = "";
		String lBillNumber = "";
		String lStrTransactionDate = "";
		BigDecimal lTransactionCharge = null;
		String lPaymentStatus = "";
		String lOrderId = "";
		SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat(LiteralConstants.DATE_PATTERN);
		String lRequestDate = "";
		JSONObject lJsonData = null;
		String lPaymentResponse = "";
		JSONObject lResponse = new JSONObject();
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
			lPaymentStatus = pRow.get(LiteralConstants.TRANSACTION_STATUS).toString();
			if (lPaymentStatus.equalsIgnoreCase(WorkflowConstants.PENDING_1) || lPaymentStatus.equalsIgnoreCase("New")) {
				lBankTransactionId = "";
			}
			lRequestDate = String.valueOf(new Date().getTime());

			String lAuthenticationToken = this.getAuthenticationToken(lPaymentId, lClientId, lBankTransactionId,
					lOrderId, lStrTransactionDate, lRequestDate, lBillNumber, lTransactionCharge, lClientToken);
			lJsonData = JSONUtility.getEmptyJSONObject();
			lJsonData.put(LiteralConstants.CLIENT_ID_1, lClientId);
			lJsonData.put(LiteralConstants.BANK_TRANSACTION_ID_LOWERCASE, lBankTransactionId);
			lJsonData.put(LiteralConstants.ORDER_ID, lOrderId);
			lJsonData.put(LiteralConstants.TRANSACTION_DATE, lStrTransactionDate);

			lJsonData.put(LiteralConstants.PAYMENT_ID, lPaymentId);
			lJsonData.put(LiteralConstants.REQUEST_DATE_1, lRequestDate);
			lJsonData.put(LiteralConstants.BILL_NUMBER, lBillNumber);
			lJsonData.put(LiteralConstants.AMOUNT, lTransactionCharge.toPlainString());
			lJsonData.put(LiteralConstants.AUTHENTICATION, lAuthenticationToken);
			lJsonData.put(LiteralConstants.TRANSACTION_TYPE, "double_verification");
			LoggerUtility.printDebugLog(LOGGER, "Payment transaction Status request %s", lJsonData.toString());
			lPaymentResponse = WebServiceUtil.getResponse(lUrlPaymentStatus, lJsonData.toString(),
					WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON, WorkflowConstants.REQUEST_TYPE_POST);
			LoggerUtility.printDebugLog(LOGGER, "Payment transaction Status response2 %s", lPaymentResponse);
			lResponse = this.processPaymentDVerification(lPaymentResponse, lPaymentId, lOrderId, lJsonData, lPaymentStatus);
		} catch (Exception e) {
			LOGGER.fatal(String.format("Error while verifying transaction status for paymentId %s: exception: %s",
					lPaymentId, e));
		}
		return lResponse;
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

	public boolean checkAuthenticationToken(JSONObject paymentData) {
		boolean lIsDataAuthenticated = false;
		try {
			String lClientToken = ConfigReader.getProperty(LiteralConstants.PAYMENT_GATEWAY_CLIENT_TOKEN);
			String lBankReferenceId;
			lBankReferenceId = paymentData.getString("order_bank_ref_no");
			String lOrderId = paymentData.getString("order_no");
			String lAmount = paymentData.getString("order_amt");
			String lResponseAuthenticationToken = paymentData.getString(LiteralConstants.AUTHENTICATION);
			String lSellerPTransId = paymentData.getString("seller_p_trans_id");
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
			lAuthenticationData.append(lSellerPTransId);

			String lAuthenticationToken = EncryptionUtility.generateMD5(lAuthenticationData.toString());
			return lResponseAuthenticationToken.equals(lAuthenticationToken);
		} catch (Exception e) {
			LOGGER.fatal(
					String.format("Error while authenting data for transaction payload %s ", paymentData.toString()),
					e);
		}
		return lIsDataAuthenticated;
	}

	public int updatePaymentDoubleVerificationStatus(String pBankReferenceId, JSONObject pRequest, JSONObject pResponse,
			String pOrderStatus, String pPaymentId, String pReceiptNumber) throws SystemException, SQLException {
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		String lStrQueryUpdateSuccessTransaction = "update order_payment_transaction set BANK_TRANSACTION_ID = ? , invoice_number = ? ,VERIFICATION_REQUEST_DATE = ? , VERIFICATION_REQUEST_DATA = ? , VERIFICATION_RESPONSE_DATA = ? , TRANSACTION_STATUS = ? , TRANSACTION_DATE = ?  where PAYMENT_ID = ?";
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

	public JSONObject processPaymentDVerification(String pResponse, String pPaymentId, String pOrderid, JSONObject pRequest,
			String oldStatus) {
		TransactionManager lTransactionManager = new TransactionManager();
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lJsonResponse = new JSONObject(pResponse);
			String lGemReceiptNumber = "";
			lTransactionManager.begin();

			if (lJsonResponse.has(LiteralConstants.RESPONSE_CODE) && lJsonResponse.has(LiteralConstants.RESPONSE_STATUS)) {
				if (lJsonResponse.getString(LiteralConstants.RESPONSE_CODE).equalsIgnoreCase("401")
						&& lJsonResponse.getString(LiteralConstants.RESPONSE_STATUS).equalsIgnoreCase("Error")) {
					int result = this.updatePaymentDoubleVerificationStatus("", pRequest, lJsonResponse, WorkflowConstants.FAILURE_2,
							pPaymentId, lGemReceiptNumber);
					if (result == 0) {
						throw new SystemException(LiteralConstants.UPDATE_ORDER_PAYMENT_STATUS_EXCEPTION);
					}
					IOrderService lIOrderService = new OrderServiceImpl();
					Order lOrder = lIOrderService.getOrder(pOrderid);
					lOrder.setWfAction(WfActionConstants.paymentFailed);
					lOrder.setPaymentId(pPaymentId);
					lResponse = lIOrderService.updateOrderPaymentStatus(lOrder);
					lResponse.put(LiteralConstants.PAYMENT_STATUS, WorkflowConstants.FAILURE_2);
					if (!JSONUtility.isSuccessResponse(lResponse)) {
						throw new SystemException(LiteralConstants.UPDATE_ORDER_PAYMENT_STATUS_EXCEPTION);
					}
				}
			} else {
				String lBankReferenceId = lJsonResponse.getString("order_bank_ref_no");
				String lOrderId = lJsonResponse.getString("order_no");
				String lAmount = lJsonResponse.getString("order_amt");
				String lOrderStatus = lJsonResponse.getString(WorkflowConstants.ORDER_STATUS);
				String lBillNumber = lJsonResponse.getString("order_bill_number");

				JSONObject mailDetails = new JSONObject();
				mailDetails.put(WorkflowConstants.ORDER_NUMBER, lOrderId);
				mailDetails.put(LiteralConstants.CONTRACT_NUMBER, lOrderId);
				mailDetails.put(WorkflowConstants.REFERENCE_NUMBER, lBankReferenceId);
				mailDetails.put(LiteralConstants.GEM_REFERENCE_NUMBER, lBillNumber);
				mailDetails.put(LiteralConstants.PAYMENT_DATE, pRequest.getString(LiteralConstants.TRANSACTION_DATE));
				mailDetails.put(WorkflowConstants.AMOUNT_IN_INR, lAmount);

				if (this.checkAuthenticationToken(lJsonResponse)) {
					IRevenueService lIRevenueService = new RevenueServiceImpl();
					IOrderService lIOrderService = new OrderServiceImpl();
					Order lOrder = lIOrderService.getOrder(lOrderId);
					String lFinancialYear = DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn());
					if (lOrderStatus.equalsIgnoreCase(LiteralConstants.SUCCESS)) {
						int lReceiptNumber = lIOrderService.getOrderPaymentReceiptNumber();
						Calendar now = Calendar.getInstance();
						int year = now.get(Calendar.YEAR);
						String yearInString = String.valueOf(year);
						lGemReceiptNumber = "GEM-" + yearInString + "-" + lReceiptNumber;
						int result = this.updatePaymentDoubleVerificationStatus(lBankReferenceId, pRequest,
								lJsonResponse, lOrderStatus, pPaymentId, lGemReceiptNumber);
						if (result == 0) {
							throw new SystemException(LiteralConstants.UPDATE_ORDER_PAYMENT_STATUS_EXCEPTION);
						}
						lOrder.setPaymentId(pPaymentId);
						lOrder.setPaymentTransactionCharge(new BigDecimal(lAmount));
						lOrder.setWfAction(WfActionConstants.paymentSuccessful);
						lResponse = lIOrderService.updateOrderPaymentStatus(lOrder);
						lResponse.put(LiteralConstants.PAYMENT_STATUS, LiteralConstants.SUCCESS);
						if (!JSONUtility.isSuccessResponse(lResponse)) {
							throw new SystemException(LiteralConstants.UPDATE_ORDER_PAYMENT_STATUS_EXCEPTION);
						}
						// send AMC/TC notification to seller
						lIRevenueService.sendAmcAndTcNotificationToSeller(mailDetails, lOrderStatus, lFinancialYear);
					} else if (lOrderStatus.equalsIgnoreCase(WorkflowConstants.FAILURE_2)) {
						int result = this.updatePaymentDoubleVerificationStatus(lBankReferenceId, pRequest,
								lJsonResponse, lOrderStatus, pPaymentId, lGemReceiptNumber);
						if (result == 0) {
							throw new SystemException(LiteralConstants.UPDATE_ORDER_PAYMENT_STATUS_EXCEPTION);
						}
						lOrder.setWfAction(WfActionConstants.paymentFailed);
						lOrder.setPaymentId(pPaymentId);
						lResponse = lIOrderService.updateOrderPaymentStatus(lOrder);
						lResponse.put(LiteralConstants.PAYMENT_STATUS, WorkflowConstants.FAILURE_2);
						if (!JSONUtility.isSuccessResponse(lResponse)) {
							throw new SystemException(LiteralConstants.UPDATE_ORDER_PAYMENT_STATUS_EXCEPTION);
						}
						// send AMC/TC notification to seller
						lIRevenueService.sendAmcAndTcNotificationToSeller(mailDetails, lOrderStatus, lFinancialYear);
					} else if (lOrderStatus.equalsIgnoreCase(WorkflowConstants.PENDING_1)) {
						lResponse.put(LiteralConstants.PAYMENT_STATUS, WorkflowConstants.PENDING_1);
						if (oldStatus.equalsIgnoreCase("New")) {
							lOrder.setPaymentId(pPaymentId);
							lOrder.setPaymentTransactionCharge(new BigDecimal(lAmount));
							lOrder.setWfAction("paymentPending");
							lResponse = lIOrderService.updateOrderPaymentStatus(lOrder);
							if (!JSONUtility.isSuccessResponse(lResponse)) {
								throw new SystemException(LiteralConstants.UPDATE_ORDER_PAYMENT_STATUS_EXCEPTION);
							}
							// send AMC/TC notification to seller
							lIRevenueService.sendAmcAndTcNotificationToSeller(mailDetails, lOrderStatus,
									lFinancialYear);
						}
						this.updatePaymentDoubleVerificationStatus(lBankReferenceId, pRequest, lJsonResponse,
								lOrderStatus, pPaymentId, lGemReceiptNumber);

					}
				} else {
					LOGGER.fatal(String.format("Error while verifying checksum - %s  ----- %s", pRequest.toString(),
							pResponse));
				}
			}
			lTransactionManager.commit();
		} catch (Exception e) {
			LOGGER.fatal(String.format("Error while processing verifying payment transaction status %s  ----- %s",
					pRequest.toString(), pResponse), e);
		} finally {
			lTransactionManager.rollback();
		}
		return lResponse;
	}

	private int checkCronStatus() {
		int totalNoOfRecords = 0;
		try {
			String lCountQuery = QueryHelper.getQueryByName("select_cron_status_count");
			List<String> lInputParamas = new ArrayList<>();
			lInputParamas.add(LiteralConstants.VERIFYORDERPAYMENTTRANSACTIONSTATUS);
			lInputParamas.add("1");
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lCountQuery, lInputParamas);
			if (StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null) {
				totalNoOfRecords = Integer.valueOf(lDataList.get(0).get(WorkflowConstants.TOTAL_NO_OF_RECORDS).toString());
			}
		} catch (SystemException e) {
			LOGGER.fatal(String.format("Error in checkCronStatus %s", e));
		}

		return totalNoOfRecords;
	}

	private int insertCronStatusData() {
		int recordInserted = 0;
		try {
			String lCountQuery = QueryHelper.getQueryByName("insert_cron_status");
			List<String> lInputParamas = new ArrayList<>();
			lInputParamas.add(LiteralConstants.VERIFYORDERPAYMENTTRANSACTIONSTATUS);
			lInputParamas.add("Running");
			lInputParamas.add("1");
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			recordInserted = lmDataAccessObject.executeUpdate(lCountQuery, lInputParamas);
		} catch (SystemException | SQLException e) {
			LOGGER.fatal(String.format("Error in insertCronStatusData %s", e));
		}

		return recordInserted;
	}

	private int updateCronStatus() {
		int recordInserted = 0;
		try {
			String lCountQuery = QueryHelper.getQueryByName("update_cron_status");
			List<String> lInputParamas = new ArrayList<>();
			lInputParamas.add("Completed");
			lInputParamas.add("0");
			lInputParamas.add(LiteralConstants.VERIFYORDERPAYMENTTRANSACTIONSTATUS);
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			recordInserted = lmDataAccessObject.executeUpdate(lCountQuery, lInputParamas);
		} catch (SystemException | SQLException e) {
			LOGGER.fatal(String.format("Error in updateCronStatus %s", e));
		}

		return recordInserted;
	}
	
	private void updateOrderPaymentTransactionStatus(final List<HashMap<String, Object>> pQueryResult,
			LMDataAccessObject pDataAccessObject) throws SystemException, SQLException {
		final List<String> lPaymendIds = new ArrayList<>();
		Object lPaymentId;
		for (final HashMap<String, Object> lResultRow : pQueryResult) {
			lPaymentId = lResultRow.get(WorkflowConstants.PAYMNET_ID);
			if (lPaymentId != null) {
				lPaymendIds.add(lPaymentId.toString());
			}
		}
		final int lSize = lPaymendIds.size();
		if (lSize != 0) {
			final StringBuilder lUpdateQuery = new StringBuilder(
					"update order_payment_transaction set transaction_status = ? where payment_id in (");
			final String lQueryPlaceHolder = LMDataAccessObject.getQueryPlaceHolder(lSize);
			lUpdateQuery.append(lQueryPlaceHolder).append(')');
			lPaymendIds.add(0, "InProgress");
			final int lResult = pDataAccessObject.executeUpdate(lUpdateQuery.toString(), lPaymendIds);
			if (lResult == 0) {
				throw new SystemException("Exception while order payment transaction");
			}
		}
	}
}
