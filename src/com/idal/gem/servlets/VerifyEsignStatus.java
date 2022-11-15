package com.idal.gem.servlets;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
import com.idal.gem.service.EsignServiceImpl;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.idal.gem.ws.EsignService;
import com.polaris.tools.LMDataAccessObject;

@WebServlet("/VerifyEsignStatus")
public class VerifyEsignStatus extends HttpServlet{
	
	/**
	 * 
	 */
	private static final long serialVersionUID = 4222159711460703372L;
	private static final Logger LOGGER = LogManager.getLogger(VerifyEsignStatus.class.getName());
	
	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	@Override
	protected void doGet(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		doPost(request, response);
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	@Override
	protected void doPost(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		verifyEsignStatus();
	}

	private void verifyEsignStatus() {
		LoggerUtility.printDebugLog(LOGGER, "Starting verify esign status");
		final EsignServiceImpl lEsignService = new EsignServiceImpl();
		//e-sign changes
		String lStrQuery = "select transaction_id, request_id, redirection_url, try_count FROM esign_transaction_log WHERE `STATUS` = ? AND method = ? AND createdOn <= now() - INTERVAL 10 MINUTE order by id desc";
		final LMDataAccessObject lDataAccessObj = new LMDataAccessObject();
		try {
			final List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(WorkflowConstants.TDS_PAYMENT_STATUS_PENDING);
			lQueryParam.add("esign");
			final List<HashMap<String, Object>> lDataList = lDataAccessObj.fetchValues(lStrQuery, lQueryParam);
			JSONObject lRequest = new JSONObject();
			JSONObject lResponse;
			String lTransactionId;
			String lRequestId;
			String lRedirectionUrl;
			String lResponseCode;
			int lTryCount;
			if(lDataList != null && !lDataList.isEmpty()) {
			for(final HashMap<String, Object> lResultRow : lDataList) {
				lTransactionId = lResultRow.get(LiteralConstants.TRANSACTION_ID).toString();
				lRequestId = lResultRow.get(LiteralConstants.REQUEST_ID).toString();
				lTryCount = Integer.valueOf(lResultRow.get("try_count").toString());
				lRequest.put(LiteralConstants.TRANSACTIONID, lTransactionId);
				lResponse = lEsignService.getEsignedStatus(lRequest.toString());
				lResponseCode = lResponse.optString(WorkflowConstants.RESPONSE_CODE, "");
				if(WorkflowConstants.SUCCESS.equalsIgnoreCase(lResponseCode)) {
					lRedirectionUrl = lResultRow.get("redirection_url").toString();
					Map<String, String> lQueryParams = StringUtils.getQueryMap(lRedirectionUrl);
					lRequest = new JSONObject(lQueryParams);
					//e-sign changes
					lRequest.put("try_count", lTryCount+1);
					lResponse = lEsignService.getEsignedResponse(lRequest.toString());
					LoggerUtility.printDebugLog(LOGGER, "lResponse: %s", lResponse);
				} else if(WorkflowConstants.FAILURE.equalsIgnoreCase(lResponseCode) && !lResponse.has(WorkflowConstants.RESPONSE_MESSAGE)) {
					if(lResponse.optString(LiteralConstants.ERRMSG).equalsIgnoreCase(LiteralConstants.ESIGN_CANCEL_ERROR_MSG)) {
						lEsignService.updateEsignLog(lTransactionId, lRequestId, lRequest.toString(), lResponse.toString(), LiteralConstants.CANCELLED, Integer.toString(lTryCount+1));
					} else {
						lEsignService.updateEsignLog(lTransactionId, lRequestId, lRequest.toString(), lResponse.toString(), LiteralConstants.FAILURE, Integer.toString(lTryCount+1));
					}
				}
				//e-sign change
				else {
					if(lTryCount>=5)
					{
						lEsignService.updateEsignLog(lTransactionId, lRequestId, lRequest.toString(), lResponse.toString(), LiteralConstants.ABANDON, Integer.toString(lTryCount+1));
					} else {
					lEsignService.updateEsignLog(lTransactionId, lRequestId, lRequest.toString(), lResponse.toString(), LiteralConstants.PENDING, Integer.toString(lTryCount+1));
					}
				}
				
				if (WorkflowConstants.SUCCESS.equalsIgnoreCase(lResponseCode)
						|| (WorkflowConstants.FAILURE.equalsIgnoreCase(lResponseCode)
								&& !lResponse.has(WorkflowConstants.RESPONSE_MESSAGE)
								&& !lResponse.optString(LiteralConstants.ERRMSG)
										.equalsIgnoreCase(LiteralConstants.ESIGN_CANCEL_ERROR_MSG))) {
					// GEMFMT-1985 start
					String lShipmentQuery = QueryHelper.getQueryByName("select_mail_parameters");
					final List<String> lDataParams = new ArrayList<>();
					lDataParams.add(lRequestId);
					final List<HashMap<String, Object>> lResultList = lDataAccessObj.fetchValues(lShipmentQuery,
							lDataParams);
					if (!lResultList.isEmpty() && lResultList.get(0).get("contract_number") != null
							&& lResultList.get(0).get("contract_number") != ""
							&& lResultList.get(0).get("gemInvoiceNo") != null
							&& lResultList.get(0).get("gemInvoiceNo") != "") {
						MailNotificationUtility.notifySellerForInvoiceVerification(
								(String) lResultList.get(0).get("contract_number"),
								(String) lResultList.get(0).get("gemInvoiceNo"), lResponseCode);
					}
					// GEMFMT-1985 ends
				}
			}
			}
		} catch (SystemException | JSONException | SQLException e) {
			LOGGER.fatal("Error while verifying status for paymentId", e);
		}
		
		LoggerUtility.printDebugLog(LOGGER, "leaving verify esign status");
	}
	

}
