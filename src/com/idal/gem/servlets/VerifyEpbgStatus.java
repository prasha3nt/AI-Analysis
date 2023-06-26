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
import com.idal.gem.entities.ChallanMaster;
import com.idal.gem.entities.LedgerRollup;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IEpbgService;
import com.idal.gem.service.EpbgServiceImpl;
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
 * Servlet implementation class VerifyEpbgStatus
 */
@WebServlet("/VerifyEpbgStatus")
public class VerifyEpbgStatus extends HttpServlet {
	private static final long serialVersionUID = 1L;

	private static final Logger logger = LogManager.getLogger(VerifyEpbgStatus.class.getName());

	public VerifyEpbgStatus() {
		super();
	}

	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		response.getWriter().append("Served at: ").append(request.getContextPath());
		doVerifyEpbgStatus(request, response);
	}

	private void doVerifyEpbgStatus(HttpServletRequest request, HttpServletResponse response) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in VerifyEpbg status : ");
		}
		List<HashMap<String, Object>> lResultSet = null;
		String lResponseString = null;
		try {
			String lClientAuthtoken = ConfigReader.getProperty(LiteralConstants.EPBG_CLIENT_AUTH_TOKEN);
			String lClientPasskey = ConfigReader.getProperty(LiteralConstants.EPBG_CLIENT_PASS_KEY);
			String lUrl = ConfigReader.getProperty("EPBG_CALL_EPBG_TRANSACTION_STATUS_URL");
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			String lQuery = "select organization_id, epbg_reference_number, epbg_total_limit, pan_number from ot_seller_epbg_master where epbg_status != ? and epbg_status != ?";
			List<String> queryParams = new ArrayList<>();
			queryParams.add(WorkflowConstants.EPBG_SUCCESS);
			queryParams.add(WorkflowConstants.EPBG_FAIL);
			lResultSet = lmDataAccessObject.fetchValues(lQuery, queryParams);
			if (lResultSet != null) {
				for (HashMap<String, Object> resultRow : lResultSet) {
					JSONObject lRequest = new JSONObject();
					lRequest.put(LiteralConstants.CLIENT_AUTHTOKEN, lClientAuthtoken);
					lRequest.put(LiteralConstants.CLIENT_PASSKEY, lClientPasskey);
					lRequest.put(LiteralConstants.EPBG_TRANSACTION_ID, resultRow.get("epbg_reference_number"));
					lResponseString = WebServiceUtil.getResponse(lUrl, lRequest.toString(),
							WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON, WorkflowConstants.REQUEST_TYPE_POST);
					JSONObject lResponseJSON = new JSONObject(lResponseString);
					if (lResponseJSON.has(LiteralConstants.RESPONSE_BODY)) {
						JSONObject lResponseBody = lResponseJSON.getJSONObject(LiteralConstants.RESPONSE_BODY);
						if (lResponseBody.has(WorkflowConstants.EPBG_TRANSACTION_STATUS) && lResponseBody.has(LiteralConstants.EPBG_TRANSACTION_ID)
								&& lResponseBody.has("epbg_transaction_message")) {
							if (lResponseBody.getString(WorkflowConstants.EPBG_TRANSACTION_STATUS)
									.equalsIgnoreCase(WorkflowConstants.EPBG_SUCCESS)) {
								this.onSuccessResponse(resultRow);
							} else if (lResponseBody.getString(WorkflowConstants.EPBG_TRANSACTION_STATUS)
									.equalsIgnoreCase(WorkflowConstants.EPBG_FAIL)) {
								this.onFailResponse();
							}
							StringBuilder lEpbgSellerquery = new StringBuilder();
							lEpbgSellerquery.append("update ot_seller_epbg_master set epbg_status = ?, ");
							lEpbgSellerquery.append(
									"verification_request_data = ?, verification_response_data = ?, verification_request_date = ?");
							lEpbgSellerquery.append("where pan_number = ? and epbg_reference_number = ?");
							List<String> lEpbgSellerQueryParams = new ArrayList<>();
							lEpbgSellerQueryParams.add(lResponseBody.getString(WorkflowConstants.EPBG_TRANSACTION_STATUS));
							lEpbgSellerQueryParams.add(lRequest.toString());
							lEpbgSellerQueryParams.add(lResponseString);
							lEpbgSellerQueryParams.add(StringUtils.getDateAsString(new Date()));
							lEpbgSellerQueryParams.add(resultRow.get(WorkflowConstants.PAN_NUMBER).toString());
							lEpbgSellerQueryParams.add(resultRow.get("epbg_reference_number").toString());
							int numberOfRowUpdated = lmDataAccessObject.executeUpdate(lEpbgSellerquery.toString(),
									lEpbgSellerQueryParams);
							if (numberOfRowUpdated < 0)
								throw new SystemException("1214", "");
						} else {
							logger.fatal("Fields are not comming properly in response json some fields missing");
						}
					} else {
						logger.fatal("Response does not has response_body");
					}
				}
			}
		} catch (JSONException jsonException) {
			logger.fatal("Exception in VerifyEpbgStatus : while converting string response into json object :"
					+ lResponseString, jsonException);
		} catch (Exception exception) {
			logger.fatal("Exception in VerifyEpbgStatus : ", exception);
		}
	}

	private void onSuccessResponse(HashMap<String, Object> epbgSellerMasterRow) {
		TransactionManager lTransactionManager = new TransactionManager();
		try {
			lTransactionManager.begin();
			IEpbgService lIEpbgService = new EpbgServiceImpl();
			ChallanMaster lChallanMaster = new ChallanMaster();
			lChallanMaster.setOrganizationId(epbgSellerMasterRow.get(LiteralConstants.ORGANIZATION_ID).toString());
			lChallanMaster.setPanNumber(epbgSellerMasterRow.get(WorkflowConstants.PAN_NUMBER).toString());
			JSONObject lChallanCreateJsonResponse = lIEpbgService.createChallan(lChallanMaster);
			int lChallanNumber = 0;
			if (lChallanCreateJsonResponse != null && lChallanCreateJsonResponse.has(WorkflowConstants.CHALLAN_NUMBER)
					&& lChallanCreateJsonResponse.getInt(WorkflowConstants.CHALLAN_NUMBER) > 0) {
				lChallanNumber = lChallanCreateJsonResponse.getInt(WorkflowConstants.CHALLAN_NUMBER);

				LedgerRollup ledgerRollup = new LedgerRollup();
				ledgerRollup.setOrganizationId(epbgSellerMasterRow.get(LiteralConstants.ORGANIZATION_ID).toString());
				ledgerRollup.setPanNumber(epbgSellerMasterRow.get(WorkflowConstants.PAN_NUMBER).toString());
				ledgerRollup.setEpbgTotalLimit(new BigDecimal(epbgSellerMasterRow.get("epbg_total_limit").toString()));
				ledgerRollup.setNetDebitAmt(new BigDecimal(WorkflowConstants.GEM_ZERO));
				ledgerRollup.setEpbgExaustedLimit(new BigDecimal(WorkflowConstants.GEM_ZERO));
				ledgerRollup.setCurrentChallanNumber(lChallanNumber);
				lIEpbgService.createLedgerRollup(ledgerRollup);
			}
			lTransactionManager.commit();
		} catch (Exception exception) {
			logger.fatal("Exception onSuccessResponse : while inset data in challan master and ledger roll up : ",
					exception);
			lTransactionManager.rollback();
		} finally {
			lTransactionManager.rollback();
		}
	}

	private void onFailResponse() {
		//TODO
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		doGet(request, response);
	}
}
