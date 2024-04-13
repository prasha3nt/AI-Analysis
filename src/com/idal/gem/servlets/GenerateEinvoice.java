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
import com.idal.gem.constants.WfActionConstants;
import com.idal.gem.entities.Order;
import com.idal.gem.events.GeneratePaymentReceipt;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IUtlityWS;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.service.UtilityWsImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.MailNotificationUtility;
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
	private static final Logger LOGGER = LogManager.getLogger(GenerateEinvoice.class.getName());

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
					"SELECT e.`PAYMENT_ID`,e.contract_number,e.SELLER_DETAILS,AMOUNT,CGST,SGST,IGST,CESS,AMOUNT_WITHOUT_TAX,PERCENTAGE_CHARGE,PERCENTAGE_CGST,PERCENTAGE_SGST,PERCENTAGE_IGST,PERCENTAGE_CESS,DATE_FORMAT(TRANSACTION_DATE,'%d/%m/%Y') AS TRANSACTION_DATE,opt.`INVOICE_NUMBER`,SELLER_ADDRESS,is_new_payment_structure,is_tc_applicable,is_amc_applicable,is_tds_applicable,tc_details,e.payment_id FROM transaction_einvoice e INNER JOIN ORDER_PAYMENT_TRANSACTION opt ON e.`PAYMENT_ID` = opt.`PAYMENT_ID`  where e.status = ? LIMIT 200");
			LMDataAccessObject lAccessObject = new LMDataAccessObject();
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(WorkflowConstants.NEW);
			List<HashMap<String, Object>> lDataList = lAccessObject.fetchValues(lPercentageQuery.toString(),
					lQueryParam);
			if (lDataList != null && !lDataList.isEmpty()) {
				for (int i = 0; i < lDataList.size(); i++) {
					try {
						IOrderService lIOrderService = new OrderServiceImpl();
						Order lOrder = lIOrderService
								.getOrder(lDataList.get(i).get(WorkflowConstants.DB_CONTRACT_NUMBER).toString());
						String interfaceName = ConfigReader.getProperty("EINVOICE_MH_INTERFACE_NAME");
						String gemGstin = ConfigReader.getProperty("MH_GSTIN");
						String invoiveTransactionDetails = ConfigReader.getProperty("invoice_transaction_details");
						String lStrSellerAddress = lDataList.get(i).get("SELLER_ADDRESS").toString();
						String lPaymentId = lDataList.get(i).get("PAYMENT_ID").toString();
						JSONObject lJsonSellerAddress = new JSONObject(lStrSellerAddress);
						JSONObject lBuyerDetails = new JSONObject();
						String buyetGstin = lJsonSellerAddress.optString("gstin", "-").toUpperCase(); // Changes for E-Invoice functionality - GEMFMT-2264
						/* START changes for E-Invoice functionality - GEMFMT-2264 */
						boolean lIsBuyerGstinMissing = false;
						/* END changes for E-Invoice functionality - GEMFMT-2264 */
						lBuyerDetails.put("Gstin", buyetGstin);
						lBuyerDetails.put("LglNm", lOrder.getSeller().getOrganizationName());
						lBuyerDetails.put("TrdNm", lOrder.getSeller().getOrganizationName());
						if (!buyetGstin.equalsIgnoreCase("-") && !StringUtils.isEmpty(buyetGstin)) {
							lBuyerDetails.put("Pos", buyetGstin.substring(0, 2));
						} else {
							/* START changes for E-Invoice functionality - GEMFMT-2264 */
							lIsBuyerGstinMissing = true;
							/* END changes for E-Invoice functionality - GEMFMT-2264 */
							lBuyerDetails.put("Pos", buyetGstin);
						}

						/*
						 * START changes for E-Invoice functionality - addition of "District name" to address field 2 - GEMFMT-2653
						 */
						GenerateEinvoiceHelper.buyerAddressMapper(lJsonSellerAddress, lBuyerDetails);
						/*
						 * END changes for E-Invoice functionality - addition of "District name" to address field 2 - GEMFMT-2653
						 */

						String pinCode = lJsonSellerAddress.optString("pinCode", " ");
						if (StringUtils.isNotBlank(pinCode)) {
							lBuyerDetails.put("Pin", Integer.valueOf(pinCode));
						} else {
							lBuyerDetails.put("Pin", pinCode);
						}

						lBuyerDetails.put("Loc", lJsonSellerAddress.optString("townCityDistrict", " "));
						if (!buyetGstin.equalsIgnoreCase("-") && !StringUtils.isEmpty(buyetGstin))
							lBuyerDetails.put("Stcd", buyetGstin.substring(0, 2));
						else
							lBuyerDetails.put("Stcd", buyetGstin);
						lBuyerDetails.put("Ph", lJsonSellerAddress.optString("mobileNo", " "));
						lBuyerDetails.put("Em", lJsonSellerAddress.optString("emailId", " "));

						JSONObject lMhInvoiceObject = new JSONObject();
						lMhInvoiceObject.put("InterfaceName", interfaceName);
						lMhInvoiceObject.put("gstin", gemGstin);

						JSONObject lSellerDetails = new JSONObject(lDataList.get(i).get("SELLER_DETAILS").toString());
						JSONObject lTransactionDetailsJson = new JSONObject(invoiveTransactionDetails);
						JSONObject lGstinInfo = new JSONObject();
						lGstinInfo.put("Version", "1.1");
						lGstinInfo.put("TranDtls", lTransactionDetailsJson);
						lGstinInfo.put("SellerDtls", lSellerDetails);
						lGstinInfo.put("BuyerDtls", lBuyerDetails);

						String lIsNewPaymentStructure = lDataList.get(i).get("is_new_payment_structure").toString()
								.equalsIgnoreCase("Y") ? "Y" : "N";
						String lIsTcApplicable = lDataList.get(i).get("is_tc_applicable").toString()
								.equalsIgnoreCase("Y") ? "Y" : "N";
						String lIsAmcApplicable = lDataList.get(i).get("is_amc_applicable").toString()
								.equalsIgnoreCase("Y") ? "Y" : "N";
						String lStrTcDetails = lDataList.get(i).get("tc_details").toString();
						JSONObject lTcDetailsJson = new JSONObject();
						if (StringUtils.isNotBlank(lStrTcDetails) && !lStrTcDetails.equalsIgnoreCase("-1")) {
							lTcDetailsJson = new JSONObject(lStrTcDetails);
						}
						BigDecimal lCGST = null;
						BigDecimal lSGST = null;
						BigDecimal lIGST = null;
						BigDecimal lTransactionCharge = null;
						BigDecimal lTotalTransactionCharge = null;
						BigDecimal lEinvoiceTotalTransactionCharge = new BigDecimal("0.00");
						
						/* START changes EINVOICE_MH_INTERFACE_NAME FOR E-Invoice functionality - GEMFMT-2814 */
						/*
						 * if(interfaceName == "MH_GSTN_INVOICE_ALL") { this.interfaceName =
						 * "MH_GSTN_NEW_INVOICE_ALL"; }
						 */
						/* START changes for E-Invoice functionality - GEMFMT-2814 */

						ArrayList<JSONObject> eInvoiceItemArray = new ArrayList<>();
						
						/* Adding changes for lIsNewPaymentStructure == N for E-Invoice functionality - GEMFMT-2814 */
						if (lIsNewPaymentStructure.equalsIgnoreCase("Y")) {
							JSONObject lNetTransactionDetails = lTcDetailsJson.getJSONObject("net_transaction_details");
							if (lIsTcApplicable.equalsIgnoreCase("Y")) {
								JSONObject lOrderTcDetailsJson = lTcDetailsJson
										.getJSONObject("order_transaction_details");
								lTransactionCharge = new BigDecimal(
										lOrderTcDetailsJson.get("TRANSACTION_CHARGE").toString())
										.setScale(2, BigDecimal.ROUND_HALF_EVEN);
								lCGST = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_CGST").toString())
										.setScale(2, BigDecimal.ROUND_HALF_EVEN);
								lSGST = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_SGST").toString())
										.setScale(2, BigDecimal.ROUND_HALF_EVEN);
								lIGST = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_IGST").toString())
										.setScale(2, BigDecimal.ROUND_HALF_EVEN);
								if (lIsAmcApplicable.equalsIgnoreCase("Y")) {
									lTotalTransactionCharge = new BigDecimal(
											lOrderTcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
											.setScale(2, BigDecimal.ROUND_HALF_EVEN);
								} else {
									if (lOrderTcDetailsJson.has("TDS_AMOUNT"))
										lTotalTransactionCharge = new BigDecimal(
												lOrderTcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
												.add(new BigDecimal(lOrderTcDetailsJson.get("TDS_AMOUNT").toString()))
												.setScale(2, BigDecimal.ROUND_HALF_EVEN);
									else
										lTotalTransactionCharge = new BigDecimal(
												lOrderTcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
												.setScale(2, BigDecimal.ROUND_HALF_EVEN);
								}
								lEinvoiceTotalTransactionCharge = lTotalTransactionCharge;
								JSONObject eInvoiceItemJson = new JSONObject();
								eInvoiceItemJson.put("SlNo", "1");
								eInvoiceItemJson.put("PrdDesc",
										"Transaction charges for Order No" + lOrder.getNumber());
								eInvoiceItemJson.put("IsServc", "Y");
								eInvoiceItemJson.put("HsnCd", "998599");
								eInvoiceItemJson.put("UnitPrice", lTransactionCharge);
								eInvoiceItemJson.put("TotAmt", lTransactionCharge);
								eInvoiceItemJson.put("AssAmt", lTransactionCharge);
								eInvoiceItemJson.put("GstRt", 18);
								eInvoiceItemJson.put("IgstAmt", lIGST);
								eInvoiceItemJson.put("CgstAmt", lCGST);
								eInvoiceItemJson.put("SgstAmt", lSGST);
								eInvoiceItemJson.put("TotItemVal", lTotalTransactionCharge);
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
								eInvoiceItemJson.put("GstRt", 18);
								eInvoiceItemJson.put("IgstAmt",
										new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_IGST").toString())
												.setScale(2, BigDecimal.ROUND_HALF_EVEN));
								eInvoiceItemJson.put("CgstAmt",
										new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_CGST").toString())
												.setScale(2, BigDecimal.ROUND_HALF_EVEN));
								eInvoiceItemJson.put("SgstAmt",
										new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_SGST").toString())
												.setScale(2, BigDecimal.ROUND_HALF_EVEN));
								eInvoiceItemJson.put("TotItemVal",
										new BigDecimal(lSellerAmcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
												.setScale(2, BigDecimal.ROUND_HALF_EVEN));
								lEinvoiceTotalTransactionCharge = lEinvoiceTotalTransactionCharge.add(
										new BigDecimal(lSellerAmcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
												.setScale(2, BigDecimal.ROUND_HALF_EVEN));
								eInvoiceItemArray.add(eInvoiceItemJson);
							}
							JSONObject lValueDetails = new JSONObject();
							lValueDetails.put("AssVal",
									new BigDecimal(lDataList.get(i).get("AMOUNT_WITHOUT_TAX").toString()).setScale(2,
											BigDecimal.ROUND_HALF_EVEN));
							lValueDetails.put("CgstVal",
									new BigDecimal(lNetTransactionDetails.get("TRANSACTION_CGST").toString())
											.setScale(2, BigDecimal.ROUND_HALF_EVEN));
							lValueDetails.put("SgstVal",
									new BigDecimal(lNetTransactionDetails.get("TRANSACTION_SGST").toString())
											.setScale(2, BigDecimal.ROUND_HALF_EVEN));
							lValueDetails.put("IgstVal",
									new BigDecimal(lNetTransactionDetails.get("TRANSACTION_IGST").toString())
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
						} else if (lIsNewPaymentStructure.equalsIgnoreCase("N") ) {

							String lTransactionDate = "";
							String lGemReceiptNumber = "";
							if( (lDataList.get(i).get("TRANSACTION_DATE")) != null) {

								lTransactionDate = lDataList.get(i).get("TRANSACTION_DATE").toString();
							}
							if( (lDataList.get(i).get("INVOICE_NUMBER")) != null) {
								lGemReceiptNumber = lDataList.get(i).get("INVOICE_NUMBER").toString();

							}
							JSONObject lDocDetails = new JSONObject();
							lDocDetails.put("Typ", "INV");
							lDocDetails.put("No", lGemReceiptNumber);
							lDocDetails.put("Dt", lTransactionDate);

							lGstinInfo.put("ItemList", eInvoiceItemArray);
							lGstinInfo.put("DocDtls", lDocDetails);
							lMhInvoiceObject.put("gstn_info", lGstinInfo);
						}

						/* START changes for E-Invoice functionality - GEMFMT-2264 */
						if (lIsBuyerGstinMissing) {
							this.generateInvoice(lOrder, lMhInvoiceObject, null, lPaymentId, WorkflowConstants.SUCCESS_GSTIN_NA);
							continue;
						}
						/* END changes for E-Invoice functionality - GEMFMT-2264 */

						String responseCode = WorkflowConstants.SUCCESS;
						String responseMessage = null;
						IUtlityWS iUtlityWS = new UtilityWsImpl();
						Map<String, Object> responseMap = iUtlityWS.retrieveClientResponse(lMhInvoiceObject,
								responseCode, responseMessage);
						LoggerUtility.printDebugLog(LOGGER, "GenerateEinvoice : generateInvoice : MH Response : %s", responseMap);
						JSONObject responseJson = null;
						if (null != responseMap) {
							responseJson = responseMap.containsKey(WorkflowConstants.RESPONSE)
									? (JSONObject) responseMap.get(WorkflowConstants.RESPONSE)
									: responseJson;
						}
						LoggerUtility.printDebugLog(LOGGER, "GenerateEinvoice : generateInvoice : MH Response responseJson : %s", responseJson);
						if (responseJson != null) {
							LoggerUtility.printDebugLog(LOGGER, "GenerateEinvoice : generateInvoice : Inside responseJson : %s", responseJson);	
							if (responseJson.has("Irn")) {
								String lIrn = responseJson.getString("Irn");
								String lAckNo = responseJson.getString("AckNo");
								String lAckDt = responseJson.getString("AckDt");
								String lStatus = responseJson.getString("Status");
								String lSignedQRCode = responseJson.getString("SignedQRCode");
								int result = this.updateEinvoiceTransactionSuccess(lIrn, lAckNo, lAckDt, lStatus, lSignedQRCode, lPaymentId, lMhInvoiceObject, responseJson);
								if (result != 0) {
									this.generateEInvoiceAndTriggerEmail(lOrder, lIrn, lIsAmcApplicable, lIsTcApplicable, lDataList.get(i).get(WorkflowConstants.DB_CONTRACT_NUMBER).toString());
								}

							} else {
								LoggerUtility.printDebugLog(LOGGER, "GenerateEinvoice : generateInvoice : Inside else responseJson : %s", responseJson);	
								/* START changes for E-Invoice functionality - GEMFMT-2264 */
								this.generateInvoice(lOrder, lMhInvoiceObject, responseJson, lPaymentId, GenerateEinvoiceHelper.irnFailureType(responseJson, WorkflowConstants.EMPTY_STRING)); /* Changes for E-Invoice functionality - GEMFMT-2667 */
								/* END changes for E-Invoice functionality - GEMFMT-2264 */
							}
						}
						LoggerUtility.printDebugLog(LOGGER, "GenerateEinvoice : generateInvoice : Outside responseJson : %s", responseJson);	
					} catch (Exception ex) {
						LOGGER.fatal("Error while verifying E-invoice - ", ex);
					}
				}

			}
		} catch (Exception ex) {
			LOGGER.fatal("Error while verifying E-invoice - ", ex);
		}
	}
	
	public int updateEinvoiceTransactionSuccess(String lIrn, String lAckNo, String lAckDt,String lStatus,String lSignedQRCode, String pPaymentId, JSONObject pMhRequest, JSONObject responseJson) throws Exception {
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		String lStrQueryUpdateSuccessTransaction = "UPDATE `transaction_einvoice` SET `EINVOICE_REQUEST_DATA` = ?,EINVOICE_RESPONSE_DATA = ?,`EINVOICE_STATUS` = ?,`ACK_NO`= ?,`ACK_DATE` = ?,`IRN_NO`= ?,`SIGNED_QR_CODE` = ?, STATUS = ? WHERE `PAYMENT_ID` = ?";
		List<String> lOrderPaymentTransactionParamList = new ArrayList<>();
		lOrderPaymentTransactionParamList.add(pMhRequest.toString());
		lOrderPaymentTransactionParamList.add(responseJson.toString());
		lOrderPaymentTransactionParamList.add(lStatus);
		lOrderPaymentTransactionParamList.add(lAckNo);
		lOrderPaymentTransactionParamList.add(lAckDt);
		lOrderPaymentTransactionParamList.add(lIrn);
		lOrderPaymentTransactionParamList.add(lSignedQRCode);
		lOrderPaymentTransactionParamList.add("Success");
		lOrderPaymentTransactionParamList.add(pPaymentId);
		return lMDataAccessObject.executeUpdate(lStrQueryUpdateSuccessTransaction, lOrderPaymentTransactionParamList);
	}
	public int updateEinvoiceTransactionFailure(JSONObject pMhRequest,JSONObject pMhResponse,String pPaymentId, String pStatus) throws Exception {
		
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		String lStrQueryUpdateSuccessTransaction = "UPDATE `transaction_einvoice` SET `EINVOICE_REQUEST_DATA` = ?,EINVOICE_RESPONSE_DATA = ?, STATUS = ? WHERE `PAYMENT_ID` = ?";
		List<String> lOrderPaymentTransactionParamList = new ArrayList<>();
		lOrderPaymentTransactionParamList.add(pMhRequest.toString());
		if(null != pMhResponse) {
			lOrderPaymentTransactionParamList.add(pMhResponse.toString());
		}else {
			lOrderPaymentTransactionParamList.add(WorkflowConstants.EMPTY_STRING);
		}
		lOrderPaymentTransactionParamList.add(pStatus);
		lOrderPaymentTransactionParamList.add(pPaymentId);
		return lMDataAccessObject.executeUpdate(lStrQueryUpdateSuccessTransaction, lOrderPaymentTransactionParamList);
	}
	
	/* START changes for E-Invoice functionality - GEMFMT-2264 */
	/**
	 * Method call to generate invoice and update e-invoice Transaction details.
	 * @param pOrder
	 * @param pMhInvoiceObject
	 * @param pResponseJson
	 * @param pPaymentId
	 * @param pStatus
	 * @throws Exception
	 */
	private void generateInvoice(Order pOrder, JSONObject pMhInvoiceObject, JSONObject pResponseJson, String pPaymentId, String pStatus) throws Exception {
		int result  = this.updateEinvoiceTransactionFailure(pMhInvoiceObject, pResponseJson, pPaymentId, pStatus);
		if(result != 0 && (pStatus.equals(WorkflowConstants.SUCCESS_GSTIN_NA) || pStatus.equals(LiteralConstants.FAILURE))) {
			this.generatePaymentReceipt(pOrder);
		}
	}
	/* END changes for E-Invoice functionality - GEMFMT-2264 */
	
	/* START changes for E-Invoice functionality - GEMFMT-2667 */
	protected void generateEInvoiceAndTriggerEmail(Order pOrder, String pIrn, String pIsAmcApplicable, String pIsTcApplicable, String pContractNumber) throws JSONException, SystemException {
		this.generatePaymentReceipt(pOrder);
		String amcFY = "";
		if (pIsAmcApplicable.equalsIgnoreCase("Y")) {
			amcFY = DateUtility.getFinancialYearFromDateWithoutDate(pOrder.getCreateOn());
		}
		JSONObject lInputParms = new JSONObject();
		lInputParms.put("irn", pIrn);
		lInputParms.put("order_number", pContractNumber);
		lInputParms.put("amcFY", amcFY);
		lInputParms.put("isTcApplicable", pIsTcApplicable);
		lInputParms.put("isAmcApplicable", pIsAmcApplicable);
		MailNotificationUtility.generateEInvoiceNotification(lInputParms);
	}
	
	private void generatePaymentReceipt(Order pOrder) throws SystemException {
		GeneratePaymentReceipt generatePaymentReceipt = new GeneratePaymentReceipt();
		LoggerUtility.printDebugLog(LOGGER, "GenerateEinvoice : generateInvoice : Order Number : %s", pOrder);
		pOrder.setWfAction(WfActionConstants.paymentSuccessful);
		generatePaymentReceipt.execute(pOrder);
	}
	/* END changes for E-Invoice functionality - GEMFMT-2667 */
}
