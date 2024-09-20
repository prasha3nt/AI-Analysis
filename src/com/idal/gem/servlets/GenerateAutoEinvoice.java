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
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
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
import com.idal.gem.entities.Order;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IOrderServiceHelper;
import com.idal.gem.interfaces.IRevenueService;
import com.idal.gem.service.OrderServiceHelperImpl;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.service.RevenueServiceImpl;
import com.idal.gem.tools.ArxUtility;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.QueryHelper;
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
			String lAutoEinvoiceQuery = QueryHelper.getQueryByName("select_orders_with_pending_einvoice");
			StringBuilder lPercentageQuery = new StringBuilder();
			lPercentageQuery.append(lAutoEinvoiceQuery);
			lPercentageQuery.append(" >= ? order BY a.createOn");
			lPercentageQuery.append(" LIMIT ");
			lPercentageQuery.append(lAutoEinvoiceDetails.optString("Limit"));
			LMDataAccessObject lAccessObject = new LMDataAccessObject();
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(lAutoEinvoiceDetails.optString("AutoInvoiceDay"));
			List<HashMap<String, Object>> lDataList = lAccessObject.fetchValues(lPercentageQuery.toString(),
					lQueryParam);
			LOGGER.fatal("Error while generateAutoEinvoice - ", lDataList.toString());
			if (lDataList != null && !lDataList.isEmpty()) {
				String lContractNumber = null;
				String lArxSellerId = null;
				String lFinalAddress = null;
				String lRegisterdAddress = null;
				String lGstinVerfiedAddress = null;
				String lFinalTanNumber = null;
				Boolean lIsGstinAddCaptured = false;
				IOrderServiceHelper orderService = new OrderServiceHelperImpl();
				for (int i = 0; i < lDataList.size(); i++) {
					try {
						
						lFinalAddress = null;
						lRegisterdAddress = null;
						lGstinVerfiedAddress = null;
						lFinalTanNumber = null;
						lIsGstinAddCaptured = false;
						
						Date AcceptanceDate =  (Date)lDataList.get(i).get("acceptanceDate");
						Boolean isAutoEinvoiceApplicable = false;
						
						if(AcceptanceDate != null) {
							LocalDate acceptanceDate = AcceptanceDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
							//DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
							//String acceptanceDate =  StringUtils.getDateAsString(((Date)lDataList.get(i).get("acceptanceDate")), "yyyy-MM-dd HH:mm:ss");
							//LocalDate newDate = LocalDate.parse(acceptanceDate,formatter);
							//LocalDate IAcceptanceDate = LocalDate.parse(acceptanceDate, formatter);
							LocalDate IEInvoiceApplicableDate = acceptanceDate.plusDays(6);
							LocalDate ICurrentDate = LocalDate.parse(LocalDate.now().toString());
							
							isAutoEinvoiceApplicable = ICurrentDate.compareTo(IEInvoiceApplicableDate) >= 0;
							
						}
						if(isAutoEinvoiceApplicable || (AcceptanceDate == null && !isAutoEinvoiceApplicable)) {
							
							String lFinancialYear = DateUtility
									.getFinancialYearFromDateWithoutDate((Date) lDataList.get(i).get("createOn"));
							IRevenueService lIRevenueService = new RevenueServiceImpl();
							boolean lIsSellerPaidAmc = lIRevenueService
									.isSellerPaidAmc(lDataList.get(i).get("pan_number").toString(), lFinancialYear);
							Map<String, Object> lResult = lIRevenueService.isTransactionEinvoiceCreated(
									lDataList.get(i).get("pan_number").toString(), lFinancialYear,
									lDataList.get(i).get("contract_number").toString());
							if ((!(boolean) lResult.get("result"))) {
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
									
									//start changes for GEMMISC-940
									IOrderService lOrderService = new OrderServiceImpl();
									Order lOrder = lOrderService.getOrder(lContractNumber);
									
									JSONObject lTenderDetails = new JSONObject(lOrder.getTender_details().toString());

									if (lTenderDetails != null && lTenderDetails.has("registered_gstin") && lTenderDetails.get("registered_gstin") != null 
										&& StringUtils.isNotBlank(lTenderDetails.getString("registered_gstin")) && lTenderDetails.has("registered_address") && lTenderDetails.get("registered_address") != null 
												&& StringUtils.isNotBlank(lTenderDetails.getString("registered_address"))) {
										
										JSONObject tenderaddress = new JSONObject(lFinalAddress);
										
										tenderaddress.put("gstin", lTenderDetails.get("registered_gstin"));
										JSONObject registeredaddressjson = new JSONObject(lTenderDetails.get("selected_registered_address").toString());
										tenderaddress.put("flatDoorBlock", registeredaddressjson.get("flatDoorBlock"));
										tenderaddress.put("roadStreetPost", registeredaddressjson.get("roadStreetPost"));
										tenderaddress.put("areaLocality", registeredaddressjson.get("areaLocality"));
										tenderaddress.put("townCityDistrict", registeredaddressjson.get("townCityDistrict"));
										tenderaddress.put("state", registeredaddressjson.get("state"));
										tenderaddress.put("pinCode", registeredaddressjson.get("pinCode"));
										
										lFinalAddress = tenderaddress.toString();
									
									}
									
									//end changes for GEMMISC-940
  
									JSONObject lFinalJsonObject = new JSONObject();
									lFinalJsonObject.put("completeAddress", lFinalAddress);
									LOGGER.debug("User lFinalAddress : " + lFinalAddress);
									lFinalJsonObject.put("tanNumber", lFinalTanNumber != null ? lFinalTanNumber : "");
									lFinalJsonObject.put("contractNumber", lContractNumber);
									JSONObject lResponse = orderService.generateEInvoice(lFinalJsonObject.toString());
									if (lResponse.getString(WorkflowConstants.RESPONSE_CODE)
											.equalsIgnoreCase(WorkflowConstants.SUCCESS)) {
										
										//Start bug/Counter changes
										IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
										Order pOrder = lOrderService.getOrder(lContractNumber);
										lOrder.setNumber(lContractNumber); 
										lOrderServiceHelper.updateOrderAdditionalDetails(pOrder, "isAutoEinvoiceGenerated", true);
										//End bug/Counter changes
										
										String lBuyerGstin = new JSONObject(lFinalAddress).optString("gstin", "-")
												.toUpperCase();
										if (StringUtils.isEmpty(lBuyerGstin)) {
											lBuyerGstin = "-";
										}
										MailNotificationUtility.sendMailForAutoEinvoiceGenerated(lContractNumber,
												lBuyerGstin);
									}
								}
							}
						}
						 
					} catch (Exception ex) {
						LOGGER.fatal("Error while generateAutoEinvoice - ", ex);
					}
				}

			}
		} catch (Exception ex) {
			LOGGER.fatal("Error while generateAutoEinvoice - ", ex);
		}
	}
}
	