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
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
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
import org.json.JSONArray;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.Order;
import com.idal.gem.interfaces.IEpbgService;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IOrderServiceHelper;
import com.idal.gem.interfaces.IRevenueService;
import com.idal.gem.service.EpbgServiceImpl;
import com.idal.gem.service.OrderServiceHelperImpl;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.service.RevenueServiceImpl;
import com.idal.gem.tools.ArxUtility;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0 Servlet implementation class GenerateEpbgChallan
 *
 */
@WebServlet("/GenerateMonthlyEinvoiceEBG")
public class GenerateMonthlyEinvoiceEBG extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger LOGGER = LogManager.getLogger(GenerateEpbgChallan.class);

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public GenerateMonthlyEinvoiceEBG() {
		super();
	}

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		LoggerUtility.printDebugLog(LOGGER, "Starting GenerateMonthlyEinvoiceEBG");
		StringBuilder lChallanQuery = new StringBuilder();
		lChallanQuery.append("select distinct otcm.challan_number, otcm.challan_status from ot_challan_master otcm ");
		lChallanQuery.append("inner join ot_ledger_master otlm ");
		lChallanQuery.append("on otcm.challan_number = otlm.challan_number ");
		lChallanQuery.append("where otcm.challan_status = ?");
		List<String> lChallanQueryParam = new ArrayList<>();
		lChallanQueryParam.add(WorkflowConstants.CHALLAN_STATUS_DRAFT);
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			List<HashMap<String, Object>> lChallanDataList = lmDataAccessObject.fetchValues(lChallanQuery.toString(),
					lChallanQueryParam);
			if (StringUtils.isNotEmpty(lChallanDataList)) {
				IEpbgService lEpbgService = new EpbgServiceImpl();
				for (HashMap<String, Object> lDataMap : lChallanDataList) {
					String lChallanNumber = lDataMap.get("challan_number").toString();
					boolean isEpbgChallanGenerated = lEpbgService.generateEpbgChallanPdf(lChallanNumber, null,
							new Date(), true);
					LOGGER.debug("isEpbgChallanGeneratedError while executing auto cancel order payment transaction",
							isEpbgChallanGenerated);
					
					if (isEpbgChallanGenerated) {

						StringBuilder lQuery = new StringBuilder();
						lQuery.append(
								"select otcm.challan_number, otlm.contract_number from ot_challan_master otcm inner join ot_ledger_master otlm on otlm.challan_number = otcm.challan_number where otcm.challan_number = ? limit 1");
						List<String> queryParams = new ArrayList<String>();
						queryParams.add(lChallanNumber);
						List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery.toString(),
								queryParams);
						if (StringUtils.isNotEmpty(lDataList)) {
							HashMap<String, Object> lData = lDataList.get(0);
							String lContractNumber = lDataMap.get("contract_number").toString();
							IOrderService lOrderService = new OrderServiceImpl();
							Order lOrder = lOrderService.getOrder(lContractNumber);
							String lArxSellerId = lOrder.getSeller().getArx_seller_id();

							String lFinalAddress = null;
							String lRegisterdAddress = null;
							String lGstinVerfiedAddress = null;
							String lFinalTanNumber = null;
							Boolean lIsGstinAddCaptured = false;

							JSONObject lJsonObject = ArxUtility.getUserDetailsByArxUserId(lArxSellerId);
							if (lJsonObject.getString(WorkflowConstants.RESPONSE_CODE)
									.equalsIgnoreCase(WorkflowConstants.SUCCESS)) {
								lJsonObject = lJsonObject.getJSONObject(LiteralConstants.ARX_DATA);
								JSONArray lEntityDetails = lJsonObject.getJSONArray("entityDetails");
								JSONObject lEntity = lEntityDetails.optJSONObject(0).getJSONObject("entityEnv");
								String lAddressDetails = lEntity.getString("ADDRESS_DETAIL");
								JSONArray lJsonArrAddress = new JSONArray(lAddressDetails);
								String lTanNumber = lEntity.optString("tans");
								for (int k = 0; k < lJsonArrAddress.length(); k++) {
									JSONObject lAddressJson = new JSONObject(lJsonArrAddress.get(k).toString());
									if (lAddressJson.has(LiteralConstants.STATUS)
											&& lAddressJson.get(LiteralConstants.STATUS).equals("active")
											&& lAddressJson.has("typeOfAddress")
											&& lAddressJson.get("typeOfAddress").equals("Registered")) {
										lRegisterdAddress = lAddressJson.toString();
										if (lAddressJson.has(LiteralConstants.IS_GSTIN_VERIFIED) && lAddressJson
												.get(LiteralConstants.IS_GSTIN_VERIFIED).equals("true")) {
											lFinalAddress = lAddressJson.toString();
										}
										break;
									}
									if (Boolean.TRUE.equals(!lIsGstinAddCaptured
											&& lAddressJson.has(LiteralConstants.STATUS)
											&& lAddressJson.get(LiteralConstants.STATUS).equals("active")
											&& lAddressJson.has(LiteralConstants.IS_GSTIN_VERIFIED)
											&& lAddressJson.get(LiteralConstants.IS_GSTIN_VERIFIED).equals("true"))) {
										lGstinVerfiedAddress = lAddressJson.toString();
										lIsGstinAddCaptured = true;
									}
								}
								if (!StringUtils.isNotBlank(lFinalAddress)) {
									lFinalAddress = Boolean.TRUE.equals(lIsGstinAddCaptured) ? lGstinVerfiedAddress
											: lRegisterdAddress;
								}

								if (!lTanNumber.isEmpty()) {
									JSONArray lJsonTan = new JSONArray(lTanNumber);
									for (int j = 0; j < lJsonTan.length(); j++) {
										JSONObject lTanJson = new JSONObject(lJsonTan.get(j).toString());
										if (lTanJson.has(LiteralConstants.STATUS)
												&& lTanJson.getString(LiteralConstants.STATUS).equals("active")
												&& lTanJson.has("verification_status")
												&& lTanJson.getString("verification_status").equals("verified")) {
											lFinalTanNumber = lTanJson.getString("number");
											break;
										}
									}
								}

								JSONObject lFinalJsonObject = new JSONObject();
								lFinalJsonObject.put("completeAddress", lFinalAddress);
								LOGGER.debug("User lFinalAddress : " + lFinalAddress);
								lFinalJsonObject.put("tansNumber", lFinalTanNumber != null ? lFinalTanNumber : "");
								lFinalJsonObject.put("challanNumber", lChallanNumber);
								IEpbgService IEpbgService = new EpbgServiceImpl();
								JSONObject lResponse = IEpbgService.generateEpbgEInvoice(lFinalJsonObject.toString());
								if (lResponse.getString(WorkflowConstants.RESPONSE_CODE)
										.equalsIgnoreCase(WorkflowConstants.SUCCESS)) {

									String lBuyerGstin = new JSONObject(lFinalAddress).optString("gstin", "-")
											.toUpperCase();
									if (StringUtils.isEmpty(lBuyerGstin)) {
										lBuyerGstin = "-";
									}
//											MailNotificationUtility.sendMailForAutoEinvoiceGenerated(lContractNumber,
//													lBuyerGstin);
								}
							}

						}

					}

				}

			}
		} catch (

		Exception e) {
			LOGGER.fatal("Excepttion in GenerateEpbgChallan : ", e);
		}
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		doGet(request, response);
	}

}
