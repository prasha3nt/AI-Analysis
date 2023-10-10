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
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.WordUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.Order;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IUtlityWS;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.service.UtilityWsImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author Intellect Design Arena
 * @since 1.0
 * @version 1.0 Servlet implementation class IRNEinvoice
 * 
 */
@WebServlet("/DuplicateIRNEinvoice")
public class DuplicateIRNEinvoice extends HttpServlet {

	private static final long serialVersionUID = -1L;
	private static final Logger logger = LogManager.getLogger(DuplicateIRNEinvoice.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public DuplicateIRNEinvoice() {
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
		verifyForDuplicateIRN(request, response);
	}

	/**
	 * Method to verify all the Duplicate IRN records and update success or failure based on the details received from getInvoiceDetails API
	 * @param request
	 * @param response
	 */
	private void verifyForDuplicateIRN(HttpServletRequest request, HttpServletResponse response) {
		try {
			LMDataAccessObject lAccessObject = new LMDataAccessObject();
			List<Object> lQueryParam = new ArrayList<>();
			lQueryParam.add(LiteralConstants.EPBG + WorkflowConstants.UNDERSCORE + LiteralConstants.DUPIRN);
			lQueryParam.add(LiteralConstants.OEM + WorkflowConstants.UNDERSCORE + LiteralConstants.DUPIRN);
			lQueryParam.add(LiteralConstants.DUPIRN);
			lQueryParam.add(Integer.parseInt(ConfigReader.getProperty(LiteralConstants.DUPLICATE_IRN_RECORDS_SELECT_LIMIT)));

			List<HashMap<String, Object>> lDuplicateIRNDataList = lAccessObject
					.fetchValues(QueryHelper.getQueryByName(LiteralConstants.DUPLICATE_IRN_SELECT_QUERY), lQueryParam);

			if (CollectionUtils.isNotEmpty(lDuplicateIRNDataList)) {
				for (HashMap<String, Object> lDuplicateIRNData : lDuplicateIRNDataList) {
					this.processDuplicateIRNRecord(lDuplicateIRNData);
				}
			}
		} catch (Exception ex) {
			logger.fatal("Error while verifying for Duplicate IRN : ", ex);
		}
	}
	
	private void processDuplicateIRNRecord(HashMap<String, Object> pDuplicateIRNData) {
		try {
			String lPaymentId = (String) pDuplicateIRNData.get(LiteralConstants.PAYMENT_ID.toUpperCase());

			if (StringUtils.isNotBlank(lPaymentId)) {

				String lGenerateInvoiceResponseJson = (String) pDuplicateIRNData.get(LiteralConstants.EINVOICE_RESPONSE_DATA);
				String lIRN = extractIRN(lGenerateInvoiceResponseJson);
				boolean isEinvoiceTransactionFailure = true;
				JSONObject lResponseJson = null;

				if (StringUtils.isNotBlank(lIRN)) {
					Map<String, Object> lResponseMap = retrieveInvoiceDetails(lIRN);
					isEinvoiceTransactionFailure = updateEinvoiceTransaction(lPaymentId, lResponseMap,
							lResponseJson, pDuplicateIRNData);
				}

				if (isEinvoiceTransactionFailure) {
					this.updateEinvoiceTransactionFailure(lResponseJson, lPaymentId,
							LiteralConstants.FAILURE);
				}
			}
		} catch (Exception ex) {
			logger.fatal("Error while processing for Duplicate IRN record : ", ex);
		}
	}
	
	private String extractIRN(String pGenerateInvoiceResponseJson) throws JSONException {
		String lIRN = null;
		if (StringUtils.isNotBlank(pGenerateInvoiceResponseJson)) {
			JSONObject lDuplicateIRNResponse = new JSONObject(pGenerateInvoiceResponseJson);
			JSONArray lInfoDtls = lDuplicateIRNResponse.optJSONArray(LiteralConstants.INFO_DTLS);
			if (null != lInfoDtls && lInfoDtls.length() > 0) {
				JSONObject lInfoDetail = (JSONObject) lInfoDtls.get(0);
				if (lInfoDetail.has(LiteralConstants.DESC)) {
					JSONObject lDesc = (JSONObject) lInfoDetail.get(LiteralConstants.DESC);
					if (lDesc.has(LiteralConstants.IRN)) {
						lIRN = lDesc.getString(LiteralConstants.IRN);
					}
				}
			}
		}
		return lIRN;
	}
	
	private Map<String, Object> retrieveInvoiceDetails(String lIRN) throws JSONException {
		JSONObject lMhIRNObject = new JSONObject();
		lMhIRNObject.put(LiteralConstants.MH_INPUT_PARAM_INTERFACE_NAME, LiteralConstants.MH_GSTN_GET_INVOICE_DETAILS);
		lMhIRNObject.put(LiteralConstants.IRN.toLowerCase(), lIRN);

		String responseCode = WorkflowConstants.SUCCESS;
		String responseMessage = null;
		IUtlityWS iUtlityWS = new UtilityWsImpl();
		return iUtlityWS.retrieveClientResponse(lMhIRNObject, responseCode, responseMessage);
	}
	
	private boolean updateEinvoiceTransaction(String pPaymentId, Map<String, Object> pResponseMap, JSONObject pResponseJson, HashMap<String, Object> pDuplicateIRNData) throws JSONException, SystemException, SQLException {
		boolean lIsEinvoiceTransactionFailure = true;
		if (null != pResponseMap && pResponseMap.containsKey(WorkflowConstants.MH_RESPONSE)) {
			
			JSONObject lMHResponse = (JSONObject) pResponseMap.get(WorkflowConstants.MH_RESPONSE);
			pResponseJson = lMHResponse.has(WorkflowConstants.MH_EXT_SYS_RESPONSE) ? (JSONObject) lMHResponse.get(WorkflowConstants.MH_EXT_SYS_RESPONSE) : pResponseJson;
			
			if (pResponseJson != null && !pResponseJson.has(LiteralConstants.ERROR_DETAILS)) {
				String lIrn = pResponseJson.getString(LiteralConstants.IRN);
				String lAckNo = pResponseJson.getString(WordUtils.capitalize(LiteralConstants.ACK_NO_1));
				String lAckDt = pResponseJson.getString(LiteralConstants.ACK_DT);
				String lStatus = pResponseJson.getString(WordUtils.capitalize(LiteralConstants.STATUS));
				String lSignedQRCode = pResponseJson.getString(LiteralConstants.SIGNED_QRCODE);
				int lResult = this.updateEinvoiceTransactionSuccess(lIrn, lAckNo, lAckDt, lStatus, lSignedQRCode, pPaymentId, pResponseJson);
				if (lResult != 0) {
					lIsEinvoiceTransactionFailure = this.generateInvoice(pPaymentId, pDuplicateIRNData, lIrn);
				}
			}
		}
		return lIsEinvoiceTransactionFailure;
	}
	
	private boolean generateInvoice(String pPaymentId, HashMap<String, Object> pDuplicateIRNData, String pIrn) throws SystemException, JSONException {
		boolean lIsEinvoiceTransactionFailure = false;
		try {
			String lInvoiceStatus = (String) pDuplicateIRNData.getOrDefault(LiteralConstants.STATUS.toUpperCase(), WorkflowConstants.EMPTY_STRING);
			
			switch(lInvoiceStatus) {
			case LiteralConstants.EPBG + WorkflowConstants.DASH + LiteralConstants.DUPIRN :
				String lChallanNumber = (String) pDuplicateIRNData.getOrDefault(LiteralConstants.CHALLAN_NUMBER.toUpperCase(), WorkflowConstants.EMPTY_STRING);
				new GenerateEpbgEinvoice().generateEPBGEInvoice(lChallanNumber);
				break;
			case LiteralConstants.OEM + WorkflowConstants.DASH + LiteralConstants.DUPIRN :
				String lOEMSubscriptionId = (String) pDuplicateIRNData.getOrDefault(LiteralConstants.OEM_SUBSCRIPTION_ID.toUpperCase(), WorkflowConstants.EMPTY_STRING);
				new GenerateOemEinvoice().generateOEMEInvoice(lOEMSubscriptionId);
				break;
			case LiteralConstants.DUPIRN :
				String lContractNumber = (String) pDuplicateIRNData.getOrDefault(LiteralConstants.CONTRACT_NUMBER.toUpperCase(), WorkflowConstants.EMPTY_STRING);
				IOrderService lIOrderService = new OrderServiceImpl();
				Order lOrder = lIOrderService.getOrder(lContractNumber);
				
				LMDataAccessObject lAccessObject = new LMDataAccessObject();
				List<String> lQueryParam = new ArrayList<>();
				lQueryParam.add(pPaymentId);
	
				List<HashMap<String, Object>> lPaymentDetails = lAccessObject.fetchValues(QueryHelper.getQueryByName(LiteralConstants.ORDER_PAYMENT_DETAILS_SELECT_EINVOICE_IRN), lQueryParam);
				
				String lIsTcApplicable = LiteralConstants.N;
				String lIsAmcApplicable = LiteralConstants.N;
				if (CollectionUtils.isNotEmpty(lPaymentDetails)) {
					lIsAmcApplicable = lPaymentDetails.get(0).get(LiteralConstants.IS_AMC_APPLICABLE_1).toString()
							.equalsIgnoreCase(LiteralConstants.Y) ? LiteralConstants.Y : LiteralConstants.N;
					lIsTcApplicable = lPaymentDetails.get(0).get(LiteralConstants.IS_TC_APPLICABLE_1).toString()
							.equalsIgnoreCase(LiteralConstants.Y) ? LiteralConstants.Y : LiteralConstants.N;
				}
				new GenerateEinvoice().generateEInvoiceAndTriggerEmail(lOrder, pIrn, lIsAmcApplicable, lIsTcApplicable, lContractNumber);
				break;
			default:
				lIsEinvoiceTransactionFailure = true;
				break;
			}
		} catch(Exception e) {
			logger.fatal("DuplicateIRNEinvoice : generateInvoice : ", e);
			lIsEinvoiceTransactionFailure = true;
		}
		return lIsEinvoiceTransactionFailure;
	}
	
	public int updateEinvoiceTransactionSuccess(String lIrn, String lAckNo, String lAckDt,String lStatus,String lSignedQRCode, String pPaymentId, JSONObject responseJson) throws SystemException, SQLException {
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		List<String> lOrderPaymentTransactionParamList = new ArrayList<>();
		lOrderPaymentTransactionParamList.add(responseJson.toString());
		lOrderPaymentTransactionParamList.add(lStatus);
		lOrderPaymentTransactionParamList.add(lAckNo);
		lOrderPaymentTransactionParamList.add(lAckDt);
		lOrderPaymentTransactionParamList.add(lIrn);
		lOrderPaymentTransactionParamList.add(lSignedQRCode);
		lOrderPaymentTransactionParamList.add(LiteralConstants.SUCCESS);
		lOrderPaymentTransactionParamList.add(pPaymentId);
		return lMDataAccessObject.executeUpdate(QueryHelper.getQueryByName(LiteralConstants.DUPLICATE_IRN_UPDATE_EINVOICE_TRANSACTION_SUCCESS_QUERY), lOrderPaymentTransactionParamList);
	}
	
	public int updateEinvoiceTransactionFailure(JSONObject pMhResponse, String pPaymentId, String pStatus) throws SystemException, SQLException {
		
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		List<String> lOrderPaymentTransactionParamList = new ArrayList<>();
		if(null != pMhResponse) {
			lOrderPaymentTransactionParamList.add(pMhResponse.toString());
		}else {
			lOrderPaymentTransactionParamList.add(WorkflowConstants.EMPTY_STRING);
		}
		lOrderPaymentTransactionParamList.add(pStatus);
		lOrderPaymentTransactionParamList.add(pPaymentId);
		return lMDataAccessObject.executeUpdate(QueryHelper.getQueryByName(LiteralConstants.DUPLICATE_IRN_UPDATE_EINVOICE_TRANSACTION_FAILURE_QUERY), lOrderPaymentTransactionParamList);
	}
}
