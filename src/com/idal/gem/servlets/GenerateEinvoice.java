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
import java.util.HashMap;
import java.util.Iterator;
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

import com.idal.gem.entities.Order;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IUtlityWS;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.service.UtilityWsImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author Ashish D
 * @since 1.0
 * @version 1.0 Servlet implementation class VerifyOrderPaymentStatus
 * 
 */
@WebServlet("/GenerateEinvoice")
public class GenerateEinvoice extends HttpServlet {

	private static final long serialVersionUID = -1L;
	private static final Logger logger = LogManager.getLogger(GenerateEinvoice.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public GenerateEinvoice() {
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
		generateInvoice(request, response);
	}

	private void generateInvoice(HttpServletRequest request, HttpServletResponse response) {
		try {
			StringBuilder lPercentageQuery = new StringBuilder();
			lPercentageQuery.append(
					"SELECT e.contract_number,e.SELLER_DETAILS,AMOUNT,CGST,SGST,IGST,CESS,AMOUNT_WITHOUT_TAX,PERCENTAGE_CHARGE,PERCENTAGE_CGST,PERCENTAGE_SGST,PERCENTAGE_IGST,PERCENTAGE_CESS,DATE_FORMAT(TRANSACTION_DATE,'%d/%m/%Y') AS TRANSACTION_DATE,INVOICE_NUMBER,SELLER_ADDRESS,is_new_payment_structure,is_tc_applicable,is_amc_applicable,is_tds_applicable,tc_details,e.payment_id FROM transaction_einvoice e INNER JOIN ORDER_PAYMENT_TRANSACTION opt ON e.`PAYMENT_ID` = opt.`PAYMENT_ID`  where e.status = 'NEW' LIMIT 100");
			LMDataAccessObject lAccessObject = new LMDataAccessObject();
			List<String> lQueryParam = new ArrayList<String>();
			lQueryParam.add("NEW");
			List<HashMap<String, Object>> lDataList = lAccessObject.fetchValues(lPercentageQuery.toString(),
					lQueryParam);
			if (lDataList != null && !lDataList.isEmpty()) {
				for (int i = 0; i < lDataList.size(); i++) {
					IOrderService lIOrderService = new OrderServiceImpl();
					Order lOrder = lIOrderService.getOrder(lDataList.get(i).get("contract_number").toString());
					String InterfaceName = ConfigReader.getProperty("EINVOICE_MH_INTERFACE_NAME");
					String gemGstin = ConfigReader.getProperty("MH_GSTIN");
					String invoiveTransactionDetails = ConfigReader.getProperty("invoice_transaction_details");
					String lStrSellerAddress = lDataList.get(i).get("SELLER_ADDRESS").toString();
					JSONObject lJsonSellerAddress = new JSONObject(lStrSellerAddress);
					JSONObject lBuyerDetails = new JSONObject();
					String buyetGstin = lJsonSellerAddress.optString("gstin", "-");
					lBuyerDetails.put("Gstin", lJsonSellerAddress.optString("gstin", "-"));
					lBuyerDetails.put("LglNm", lOrder.getSeller().getOrganizationName());
					lBuyerDetails.put("TrdNm", lOrder.getSeller().getOrganizationName());
					lBuyerDetails.put("Pos", buyetGstin.substring(0, 2));
					lBuyerDetails.put("Addr1", lOrder.getSeller().getAddress());
					lBuyerDetails.put("Addr2", lOrder.getSeller().getAddress());
					lBuyerDetails.put("Loc", lJsonSellerAddress.optString("townCityDistrict", " "));
					lBuyerDetails.put("Pin", Integer.valueOf(lOrder.getSeller().getZip()));
					lBuyerDetails.put("Stcd", buyetGstin.substring(0, 2));
					lBuyerDetails.put("Ph", lJsonSellerAddress.optString("mobileNo", " "));
					lBuyerDetails.put("Em", lJsonSellerAddress.optString("emailId", " "));

					JSONObject lMhInvoiceObject = new JSONObject();
					lMhInvoiceObject.put("InterfaceName", InterfaceName);
					lMhInvoiceObject.put("gstin", gemGstin);
					
					JSONObject lSellerDetails = new JSONObject(lDataList.get(i).get("SELLER_DETAILS").toString());
					JSONObject lTransactionDetailsJson  = new JSONObject(invoiveTransactionDetails);
					JSONObject lGstinInfo = new JSONObject();
					lGstinInfo.put("Version", "1.1");
					lGstinInfo.put("TranDtls", lTransactionDetailsJson);
					lGstinInfo.put("SellerDtls", lSellerDetails);
					lGstinInfo.put("BuyerDtls", lBuyerDetails);

					String lIsNewPaymentStructure = lDataList.get(i).get("is_new_payment_structure").toString()
							.equalsIgnoreCase("Y") ? "Y" : "N";
					String lIsTcApplicable = lDataList.get(i).get("is_tc_applicable").toString().equalsIgnoreCase("Y")
							? "Y"
							: "N";
					String lIsAmcApplicable = lDataList.get(i).get("is_amc_applicable").toString().equalsIgnoreCase("Y")
							? "Y"
							: "N";
					String lStrTcDetails = lDataList.get(i).get("tc_details").toString();
					BigDecimal lHundread = new BigDecimal(100);
					JSONObject lTcDetailsJson = new JSONObject();
					if (StringUtils.isNotBlank(lStrTcDetails) && !lStrTcDetails.equalsIgnoreCase("-1")) {
						lTcDetailsJson = new JSONObject(lStrTcDetails);
					}
					JSONObject invoiceTemplateJson = new JSONObject();
					BigDecimal lPercentageCharge = null;
					BigDecimal lPercentageCGST = null;
					BigDecimal lPercentageSGST = null;
					BigDecimal lPercentageIGST = null;
					BigDecimal lPercentageCESS = null;
					BigDecimal lCGST = null;
					BigDecimal lSGST = null;
					BigDecimal lIGST = null;
					BigDecimal lCESS = null;
					BigDecimal lTransactionCharge = null;
					BigDecimal lTotalTransactionCharge = null;
					BigDecimal lEinvoiceTotalTransactionCharge = null;
					
					ArrayList<JSONObject> eInvoiceItemArray = new ArrayList<JSONObject>();
					if (lIsNewPaymentStructure.equalsIgnoreCase("Y")) {
						JSONObject lNetTransactionDetails = lTcDetailsJson.getJSONObject("net_transaction_details");
						if (lIsTcApplicable.equalsIgnoreCase("Y")) {
							JSONObject lOrderTcDetailsJson = lTcDetailsJson.getJSONObject("order_transaction_details");
							lPercentageCharge = new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_CHARGE").toString())
									.multiply(lHundread).setScale(2);
							lPercentageCGST = new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_CSGT").toString())
									.multiply(lHundread).setScale(2);
							lPercentageSGST = new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_SGST").toString())
									.multiply(lHundread).setScale(2);
							lPercentageIGST = new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_IGST").toString())
									.multiply(lHundread).setScale(2);
							lPercentageCESS = new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_CESS").toString())
									.multiply(lHundread).setScale(2);
							lTransactionCharge = new BigDecimal(
									lOrderTcDetailsJson.get("TRANSACTION_CHARGE").toString()).setScale(2,
											BigDecimal.ROUND_HALF_EVEN);
							lCGST = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_CGST").toString()).setScale(2,
									BigDecimal.ROUND_HALF_EVEN);
							lSGST = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_SGST").toString()).setScale(2,
									BigDecimal.ROUND_HALF_EVEN);
							lIGST = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_IGST").toString()).setScale(2,
									BigDecimal.ROUND_HALF_EVEN);
							lCESS = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_CESS").toString()).setScale(2,
									BigDecimal.ROUND_HALF_EVEN);
							lTotalTransactionCharge = new BigDecimal(
									lOrderTcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString()).setScale(2,
											BigDecimal.ROUND_HALF_EVEN);
							lEinvoiceTotalTransactionCharge = lTotalTransactionCharge;
							JSONObject eInvoiceItemJson = new JSONObject();
							eInvoiceItemJson.put("SlNo", "1");
							eInvoiceItemJson.put("PrdDesc", "Transaction charges for Order No" + lOrder.getNumber());
							eInvoiceItemJson.put("IsServc", "Y");
							eInvoiceItemJson.put("HsnCd", "998599");
							eInvoiceItemJson.put("UnitPrice", lTransactionCharge);
							eInvoiceItemJson.put("TotAmt", lTransactionCharge);
							eInvoiceItemJson.put("AssAmt", lTransactionCharge);
							eInvoiceItemJson.put("GstRt", 18);
							eInvoiceItemJson.put("IgstAmt", lIGST);
							eInvoiceItemJson.put("CgstAmt", lCGST);
							eInvoiceItemJson.put("SgstAmt", lSGST);
							eInvoiceItemJson.put("TotItemVal",lTotalTransactionCharge);							
							eInvoiceItemArray.add(eInvoiceItemJson);
						}
						if (lIsAmcApplicable.equalsIgnoreCase("Y")) {
							JSONObject lSellerAmcDetailsJson = lTcDetailsJson
									.getJSONObject("seller_amc_transaction_details");
							
							JSONObject eInvoiceItemJson = new JSONObject();
							if (eInvoiceItemArray.isEmpty())
								eInvoiceItemJson.put("SlNo", "1");
							else
								eInvoiceItemJson.put("SlNo", "2");
							eInvoiceItemJson.put("PrdDesc", "AMC charges for fy"
									+ DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn()));
							eInvoiceItemJson.put("IsServc", "Y");
							eInvoiceItemJson.put("HsnCd", "998599");
							eInvoiceItemJson.put("UnitPrice",
									new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_CHARGE").toString())
											.setScale(2));
							eInvoiceItemJson.put("TotAmt",
									new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_CHARGE").toString())
											.setScale(2));
							eInvoiceItemJson.put("AssAmt",
									new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_CHARGE").toString())
											.setScale(2));
							eInvoiceItemJson.put("GstRt",18);
							eInvoiceItemJson.put("IgstAmt",
									new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_IGST").toString()).setScale(2,
											BigDecimal.ROUND_HALF_EVEN));
							eInvoiceItemJson.put("CgstAmt",
									new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_CGST").toString()).setScale(2,
											BigDecimal.ROUND_HALF_EVEN));
							eInvoiceItemJson.put("SgstAmt",
									new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_SGST").toString()).setScale(2,
											BigDecimal.ROUND_HALF_EVEN));
							eInvoiceItemJson.put("TotItemVal",
									new BigDecimal(lSellerAmcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
											.setScale(2, BigDecimal.ROUND_HALF_EVEN));
							lEinvoiceTotalTransactionCharge = lEinvoiceTotalTransactionCharge.add(new BigDecimal(lSellerAmcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
											.setScale(2, BigDecimal.ROUND_HALF_EVEN));
							eInvoiceItemArray.add(eInvoiceItemJson);
						}
						JSONObject lValueDetails = new JSONObject();
						lValueDetails.put("AssVal", new BigDecimal(lDataList.get(i).get("AMOUNT_WITHOUT_TAX").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN));
						lValueDetails.put("CgstVal",  new BigDecimal(lNetTransactionDetails.get("TRANSACTION_CGST").toString())
								.setScale(2, BigDecimal.ROUND_HALF_EVEN));
						lValueDetails.put("SgstVal",  new BigDecimal(lNetTransactionDetails.get("TRANSACTION_SGST").toString())
								.setScale(2, BigDecimal.ROUND_HALF_EVEN));
						lValueDetails.put("IgstVal",  new BigDecimal(lNetTransactionDetails.get("TRANSACTION_IGST").toString())
								.setScale(2, BigDecimal.ROUND_HALF_EVEN));
						lValueDetails.put("TotInvVal", lEinvoiceTotalTransactionCharge);

						String lTransactionDate = lDataList.get(i).get("TRANSACTION_DATE").toString();
						String lGemReceiptNumber = lDataList.get(i).get("INVOICE_NUMBER").toString();
						JSONObject lDocDetails = new JSONObject();
						lDocDetails.put("Typ", "INV");
						lDocDetails.put("No", lGemReceiptNumber);
						lDocDetails.put("Dt", lTransactionDate);

						lGstinInfo.put("ItemList", eInvoiceItemArray);
						lGstinInfo.put("ValDtls", lValueDetails);
						lGstinInfo.put("DocDtls", lDocDetails);
						lMhInvoiceObject.put("gstn_info", lGstinInfo);						
					}
					String responseCode = WorkflowConstants.SUCCESS;
					String responseMessage = null;
					IUtlityWS iUtlityWS = new UtilityWsImpl();
					Map<String, Object> responseMap = iUtlityWS.retrieveClientResponse(lMhInvoiceObject, responseCode, responseMessage);
					JSONArray responseJsonArray = null;
					if(null != responseMap) {
						responseJsonArray = responseMap.containsKey(WorkflowConstants.RESPONSE) ? (JSONArray) responseMap.get(WorkflowConstants.RESPONSE) : responseJsonArray;
						responseCode = responseMap.containsKey(WorkflowConstants.RESPONSE_CODE) ? (String) responseMap.get(WorkflowConstants.RESPONSE_CODE) : responseCode;
						responseMessage = responseMap.containsKey(WorkflowConstants.RESPONSE_MESSAGE) ? (String) responseMap.get(WorkflowConstants.RESPONSE_MESSAGE) : responseMessage;
					}
					if (null != responseJsonArray && responseJsonArray.length() > 0) {
						JSONArray validPincodeArray = new JSONArray();
						for (int lResCount = 0; lResCount < responseJsonArray.length(); lResCount++) {
							JSONObject pincodeDetails = responseJsonArray.getJSONObject(i);
							if (null != pincodeDetails && pincodeDetails.has(WorkflowConstants.VALIDATION_STATUS) && pincodeDetails
									.get(WorkflowConstants.VALIDATION_STATUS).equals(WorkflowConstants.VALID_PINCODE) 
									&& pincodeDetails.has(WorkflowConstants.DELIVERY_NON_DELIVERY_OFFICE) && pincodeDetails
									.get(WorkflowConstants.DELIVERY_NON_DELIVERY_OFFICE).equals(WorkflowConstants.DELIVERY)) {
								Iterator<String> keys = pincodeDetails.keys();
								JSONObject pincodeDataJson = new JSONObject();
								  while (keys.hasNext()) {
									  String key = keys.next();
									  String value = pincodeDetails.getString(key);
									  pincodeDataJson.put(key.replaceAll(WorkflowConstants.SPACE, WorkflowConstants.UNDERSCORE)
												.replaceAll(WorkflowConstants.DASH, WorkflowConstants.UNDERSCORE)
												.replaceAll(WorkflowConstants.FORWARD_SLASH, WorkflowConstants.UNDERSCORE), value);
								  }
								validPincodeArray.put(pincodeDataJson);
							}
						}
						
						if (validPincodeArray.length() > 0) {
						//	response.put(pincodeType, validPincodeArray);
						} else {
							responseCode = WorkflowConstants.FAILURE;
							responseMessage = WorkflowConstants.ERR_NO_VALID_PINCODE;
						}
					}
					
				}

			}
		} catch (Exception ex) {

		}
	}
}
