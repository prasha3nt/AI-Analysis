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
import javax.ws.rs.core.MediaType;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.interfaces.IOrderServiceHelper;
import com.idal.gem.interfaces.IRevenueService;
import com.idal.gem.service.OrderServiceHelperImpl;
import com.idal.gem.service.RevenueServiceImpl;
import com.idal.gem.tools.ArxUtility;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;
import com.sun.jersey.api.client.Client;
import com.sun.jersey.api.client.ClientResponse;
import com.sun.jersey.api.client.WebResource;

/**
 * 
 * @author 
 * @since 1.0
 * @version 1.0 
 * 
 */
@WebServlet("/GenerateAutoEinvoice") 
public class GenerateAutoEinvoice extends HttpServlet {

	private static final long serialVersionUID = -1L;
	private static final Logger LOGGER = LogManager.getLogger(GenerateEinvoice.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public GenerateAutoEinvoice() {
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
		generateAutoEinvoice(request, response);
	}
	
	
	private void generateAutoEinvoice(HttpServletRequest request, HttpServletResponse response) {
		try {
			JSONObject lAutoEinvoiceDetails = new JSONObject(ConfigReader.getProperty("AUTO_EINVOICE_DETAILS"));
			String lPercentageQuery = "SELECT a.contract_number,a.arx_seller_id, a.pan_number, a.createOn FROM `order` a WHERE NOT EXISTS (SELECT b.CONTRACT_NUMBER FROM transaction_einvoice b WHERE a.contract_number = b.CONTRACT_NUMBER) AND a.createOn >= ? AND DATEDIFF(now(), a.createOn) = ? AND a.wfStatus = ? order BY a.createOn LIMIT 2;";
			LMDataAccessObject lAccessObject = new LMDataAccessObject();
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(ConfigReader.getProperty("EINVOICE_CUT_OFF_DATE"));
			lQueryParam.add(lAutoEinvoiceDetails.optString("AutoInvoiceDay"));
			lQueryParam.add(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT);
			List<HashMap<String, Object>> lDataList = lAccessObject.fetchValues(lPercentageQuery, lQueryParam);
			if (lDataList != null && !lDataList.isEmpty()) {
				String lContractNumber = null;
				String lArxSellerId = null;
				String lFinalAddress = null;
				String lFinalTanNumber = null;
				IOrderServiceHelper orderService = new OrderServiceHelperImpl();
				for (int i = 0; i < lDataList.size(); i++) {
					String lFinancialYear = DateUtility
							.getFinancialYearFromDateWithoutDate((Date) lDataList.get(i).get("createOn"));
					IRevenueService lIRevenueService = new RevenueServiceImpl();
					boolean lIsSellerPaidAmc = lIRevenueService.isSellerPaidAmc(lDataList.get(i).get("pan_number").toString(),
							lFinancialYear);
					Map<String, Object> lResult = lIRevenueService
							.isEinvoiceCreatedForAmc(lDataList.get(i).get("pan_number").toString(), lFinancialYear, lDataList.get(i).get("contract_number").toString());
					if ((!lIsSellerPaidAmc && !(boolean) lResult.get("result")) || lIsSellerPaidAmc) {
						lContractNumber = lDataList.get(i).get("contract_number").toString();
						lArxSellerId = lDataList.get(i).get("arx_seller_id").toString();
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
								if ((lAddressJson.has("status") && lAddressJson.get("status").equals("active"))
										|| (lAddressJson.has("status") && lAddressJson.get("status").equals("false")
												&& lAddressJson.has("is_gstin_verified")
												&& lAddressJson.get("is_gstin_verified").equals("true"))) {
									lFinalAddress = lAddressJson.toString();
									break;
								}
							}
							if (!lTanNumber.isEmpty()) {
								JSONArray lJsonTan = new JSONArray(lTanNumber);
								for (int j = 0; j < lJsonTan.length(); j++) {
									JSONObject lTanJson = new JSONObject(lJsonTan.get(j).toString());
									if (lTanJson.has("status") && lTanJson.getString("status").equals("active")
											&& lTanJson.has("verification_status")
											&& lTanJson.getString("verification_status").equals("verified")) {
										lFinalTanNumber = lTanJson.getString("number");
										break;
									}
								}
							}
							JSONObject lFinalJsonObject = new JSONObject();
							lFinalJsonObject.put("completeAddress", lFinalAddress);
							lFinalJsonObject.put("tanNumber", lFinalTanNumber != null ? lFinalTanNumber : "");
							lFinalJsonObject.put("contractNumber", lContractNumber);
							JSONObject lResponse = orderService.generateEInvoice(lFinalJsonObject.toString());
							if(lResponse.getString(WorkflowConstants.RESPONSE_CODE)
									.equalsIgnoreCase(WorkflowConstants.SUCCESS)) {
								String lBuyerGstin = new JSONObject(lFinalAddress).optString("gstin", "-").toUpperCase();
								if (StringUtils.isEmpty(lBuyerGstin)) {
									lBuyerGstin = "-";
								}
								MailNotificationUtility.sendMailForAutoEinvoiceGenerated(lContractNumber, lBuyerGstin);
							}
						}
					}
				}

			}
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(ConfigReader.getProperty("EINVOICE_CUT_OFF_DATE"));
			lQueryParams.add(lAutoEinvoiceDetails.optString("AutoInvoiceReminderDay"));
			lQueryParams.add(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT);
			List<HashMap<String, Object>> lData = lAccessObject.fetchValues(lPercentageQuery, lQueryParams);
			if (lData != null && !lData.isEmpty()) {
				for (int i = 0; i < lData.size(); i++) {
					String lContractNumber = lData.get(i).get("contract_number").toString();
					String lPanNumber = lData.get(i).get("pan_number").toString();
					String lFinancialYear = DateUtility
							.getFinancialYearFromDateWithoutDate((Date) lData.get(i).get("createOn"));
					IRevenueService lIRevenueService = new RevenueServiceImpl();
					boolean lIsSellerPaidAmc = lIRevenueService.isSellerPaidAmc(lPanNumber,
							lFinancialYear);
					if (!lIsSellerPaidAmc) {
					Map<String, Object> lResult = lIRevenueService
							.isEinvoiceCreatedForAmc(lPanNumber, lFinancialYear, lContractNumber);
					if ((!lIsSellerPaidAmc && !(boolean) lResult.get("result")) || lIsSellerPaidAmc) {
						MailNotificationUtility.reminderMailForAutoEinvoiceGenerated(lContractNumber);
					}
					}
				}
				}
			
		} catch (Exception ex) {
			LOGGER.fatal("Error while generateAutoEinvoice - ", ex);
		}
	}

}
	