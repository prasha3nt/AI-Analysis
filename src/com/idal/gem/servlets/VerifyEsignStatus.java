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
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.exception.SystemException;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.WorkflowConstants;
import com.idal.gem.ws.EsignService;
import com.polaris.tools.LMDataAccessObject;
import com.polaris.tools.WebServiceUtil;

@WebServlet("/VerifyEsignStatus")
public class VerifyEsignStatus extends HttpServlet{
	
	/**
	 * 
	 */
	private static final long serialVersionUID = 4222159711460703372L;
	private static final Logger LOGGER = LogManager.getLogger(VerifyEsignStatus.class.getName());
	
	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public VerifyEsignStatus() {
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
		verifyEsignStatus(request, response);
	}

	private void verifyEsignStatus(HttpServletRequest request, HttpServletResponse response) {
		LoggerUtility.printDebugLog(LOGGER, "Starting verify esign status");
		EsignService lEsignService = new EsignService();
		String lStrQuery = "select transaction_id, redirection_url FROM esign_transaction_log WHERE `STATUS` = ? AND createdOn <= now() - INTERVAL 10 MINUTE";
		List<String> lQueryParam = new ArrayList<>();
		lQueryParam.add("Pending");
		LMDataAccessObject lDataAccessObj = new LMDataAccessObject();
		try {
			List<HashMap<String, Object>> lDataList = lDataAccessObj.fetchValues(lStrQuery, lQueryParam);
			JSONObject lRequest = new JSONObject();
			JSONObject lResponseJson;
			String lTransactionId;
			String lRedirectionUrl;
			String lResponse;
			String lResponseCode;
			for(final HashMap<String, Object> lResultRow : lDataList) {
				lTransactionId = lResultRow.get(LiteralConstants.TRANSACTION_ID).toString();
				lRequest.put(LiteralConstants.TRANSACTIONID, lTransactionId);
				lResponse = lEsignService.getEsignedStatus(lRequest.toString());
				lResponseJson = new JSONObject(lResponse);
				lResponseCode = lResponseJson.optString(WorkflowConstants.RESPONSE_CODE, "");
				if(WorkflowConstants.SUCCESS.equalsIgnoreCase(lResponseCode)) {
					lRedirectionUrl = lResultRow.get("redirection_url").toString();
					WebServiceUtil.getResponse(lRedirectionUrl, "", "", WorkflowConstants.REQUEST_TYPE_GET);
				}
			}
		} catch (SystemException | JSONException e) {
			LOGGER.fatal("Error while verifying status for paymentId", e);
		}
		
		LoggerUtility.printDebugLog(LOGGER, "leaving verify esign status");
	}
	

}
