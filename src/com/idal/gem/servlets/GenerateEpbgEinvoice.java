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
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.constants.WfActionConstants;
import com.idal.gem.entities.ChallanMaster;
import com.idal.gem.events.GenerateEpbgPaymentReceipt;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IEpbgService;
import com.idal.gem.interfaces.IUtlityWS;
import com.idal.gem.service.EpbgServiceImpl;
import com.idal.gem.service.UtilityWsImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.LoggerUtility;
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
@WebServlet("/GenerateEpbgEinvoice")
public class GenerateEpbgEinvoice extends HttpServlet {

	private static final long serialVersionUID = -1L;
	private static final Logger LOGGER = LogManager.getLogger(GenerateEpbgEinvoice.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public GenerateEpbgEinvoice() {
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
					"SELECT e.SELLER_DETAILS,a.payment_id,a.challan_number,a.amount,a.cgst,a.sgst,a.igst,a.amount_without_tax,DATE_FORMAT(a.transaction_date,'%d/%m/%Y') AS transaction_date,");
							lPercentageQuery.append("a.invoice_number,a.seller_address ");
							lPercentageQuery.append(" FROM ot_payment_transaction a INNER JOIN `transaction_einvoice` AS e ON e.payment_id = a.payment_id "); 
							lPercentageQuery.append(" WHERE e.STATUS = ? AND e.challan_number IS NOT NULL LIMIT 100 ");
			LMDataAccessObject lAccessObject = new LMDataAccessObject();
			List<String> lQueryParam = new ArrayList<String>();
			lQueryParam.add(WorkflowConstants.NEW);
			List<HashMap<String, Object>> lDataList = lAccessObject.fetchValues(lPercentageQuery.toString(),
					lQueryParam);
			if (lDataList != null && !lDataList.isEmpty()) {
				for (int i = 0; i < lDataList.size(); i++) {
					try {
					String InterfaceName = ConfigReader.getProperty("EINVOICE_MH_INTERFACE_NAME");
					String gemGstin = ConfigReader.getProperty("MH_GSTIN");
					String invoiveTransactionDetails = ConfigReader.getProperty("invoice_transaction_details");
					String lStrSellerAddress = lDataList.get(i).get(LiteralConstants.SELLER_ADDRESS).toString();
					String lPaymentId = lDataList.get(i).get("payment_id").toString();
					JSONObject lJsonSellerAddress = new JSONObject(lStrSellerAddress);
					JSONObject lBuyerDetails = new JSONObject();
					String buyetGstin = lJsonSellerAddress.optString("gstin", "-").toUpperCase(); // Changes for E-Invoice functionality - GEMFMT-2264
					/* START changes for E-Invoice functionality - GEMFMT-2264 */
					boolean lIsBuyerGstinMissing = false;
					/* END changes for E-Invoice functionality - GEMFMT-2264 */
					lBuyerDetails.put("Gstin", buyetGstin);
					lBuyerDetails.put("LglNm", lJsonSellerAddress.optString("organizationName", lJsonSellerAddress.optString("name", "-")));
					lBuyerDetails.put("TrdNm", lJsonSellerAddress.optString("organizationName", lJsonSellerAddress.optString("name", "-")));
					if(!buyetGstin.equalsIgnoreCase("-") && !StringUtils.isEmpty(buyetGstin)) {
						lBuyerDetails.put("Pos", buyetGstin.substring(0, 2));
					}else {
						/* START changes for E-Invoice functionality - GEMFMT-2264 */
						lIsBuyerGstinMissing = true;
						/* END changes for E-Invoice functionality - GEMFMT-2264 */
						lBuyerDetails.put("Pos", buyetGstin);
					}
					
					/* START changes for E-Invoice functionality - addition of "District name" to address field 2 - GEMFMT-2653 */
					GenerateEinvoiceHelper.buyerAddressMapper(lJsonSellerAddress, lBuyerDetails);
					/* END changes for E-Invoice functionality - addition of "District name" to address field 2 - GEMFMT-2653 */
					
					lBuyerDetails.put("Loc", lJsonSellerAddress.optString("townCityDistrict", " "));
					
					String pinCode = lJsonSellerAddress.optString("pinCode", " ");
					if(StringUtils.isNotBlank(pinCode)) {
						lBuyerDetails.put("Pin", Integer.valueOf(pinCode));
					}else {
						lBuyerDetails.put("Pin", pinCode);
					}
					
					if(!buyetGstin.equalsIgnoreCase("-") && !StringUtils.isEmpty(buyetGstin))
						lBuyerDetails.put("Stcd", buyetGstin.substring(0, 2));
						else
							lBuyerDetails.put("Stcd", buyetGstin);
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
					
					String lChallanNumber = lDataList.get(i).get("challan_number").toString();
					//item details
					BigDecimal lTransactionCharge = new BigDecimal(lDataList.get(i).get(LiteralConstants.AMOUNT_WITHOUT_TAX).toString());
					BigDecimal lCGST = new BigDecimal(lDataList.get(i).get(LiteralConstants.CGST).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					BigDecimal lSGST = new BigDecimal(lDataList.get(i).get(LiteralConstants.SGST).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					BigDecimal lIGST = new BigDecimal(lDataList.get(i).get(LiteralConstants.IGST).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					ArrayList<JSONObject> eInvoiceItemArray = new ArrayList<JSONObject>();
					BigDecimal totalCharges = lTransactionCharge.add(lCGST).add(lSGST).add(lIGST);
					JSONObject eInvoiceItemJson = new JSONObject();
					eInvoiceItemJson.put("SlNo", "1");
					eInvoiceItemJson.put("PrdDesc", "Transaction charges for Challan No " + lChallanNumber);
					eInvoiceItemJson.put("IsServc", "Y");
					eInvoiceItemJson.put("HsnCd", "998599");
					eInvoiceItemJson.put("UnitPrice", lTransactionCharge);
					eInvoiceItemJson.put("TotAmt", lTransactionCharge);
					eInvoiceItemJson.put("AssAmt", lTransactionCharge);
					eInvoiceItemJson.put("GstRt", 18);
					eInvoiceItemJson.put("IgstAmt", lIGST);
					eInvoiceItemJson.put("CgstAmt", lCGST);
					eInvoiceItemJson.put("SgstAmt", lSGST);
					eInvoiceItemJson.put("TotItemVal",totalCharges);							
					eInvoiceItemArray.add(eInvoiceItemJson);
					
					JSONObject lValueDetails = new JSONObject();
					lValueDetails.put("AssVal", lTransactionCharge);
					lValueDetails.put("CgstVal",  lCGST);
					lValueDetails.put("SgstVal", lSGST);
					lValueDetails.put("IgstVal",lIGST);
					lValueDetails.put("TotInvVal", totalCharges);

					String lTransactionDate = lDataList.get(i).get(LiteralConstants.TRANSACTION_DATE).toString();
					String lGemReceiptNumber = lDataList.get(i).get(LiteralConstants.INVOICE_NUMBER).toString();
					JSONObject lDocDetails = new JSONObject();
					lDocDetails.put("Typ", "INV");
					lDocDetails.put("No", lGemReceiptNumber);
					lDocDetails.put("Dt", lTransactionDate);

					lGstinInfo.put("ItemList", eInvoiceItemArray);
					lGstinInfo.put("ValDtls", lValueDetails);
					lGstinInfo.put("DocDtls", lDocDetails);
					lMhInvoiceObject.put("gstn_info", lGstinInfo);					
					
					/* START changes for E-Invoice functionality - GEMFMT-2264 */
					if(lIsBuyerGstinMissing) {
						this.generateInvoice(lMhInvoiceObject, null, lPaymentId, lChallanNumber, WorkflowConstants.SUCCESS_GSTIN_NA);
						continue;
					}
					/* END changes for E-Invoice functionality - GEMFMT-2264 */
					
					String responseCode = WorkflowConstants.SUCCESS;
					String responseMessage = null;
					IUtlityWS iUtlityWS = new UtilityWsImpl();
					Map<String, Object> responseMap = iUtlityWS.retrieveClientResponse(lMhInvoiceObject, responseCode, responseMessage);
					JSONObject responseJson = null;
					if(null != responseMap) {
						responseJson = responseMap.containsKey(WorkflowConstants.RESPONSE) ? (JSONObject) responseMap.get(WorkflowConstants.RESPONSE) : responseJson;
					}
					
					if(responseJson  != null)
					{
					  if(responseJson.has("Irn")) {
						  String lIrn = responseJson.getString("Irn");
						  String lAckNo = responseJson.getString("AckNo");
						  String lAckDt = responseJson.getString("AckDt");
						  String lStatus = responseJson.getString("Status");
						  String lSignedQRCode = responseJson.getString("SignedQRCode");
						  int result  =  this.updateEinvoiceTransactionSuccess(lIrn, lAckNo, lAckDt, lStatus, lSignedQRCode, lPaymentId, lMhInvoiceObject, responseJson);
						  if(result != 0) {
							  this.generateEPBGEInvoice(lChallanNumber);
						  }						  
					  }
					  else {
						  /* START changes for E-Invoice functionality - GEMFMT-2264 */
						  this.generateInvoice(lMhInvoiceObject, responseJson, lPaymentId, lChallanNumber, GenerateEinvoiceHelper.irnFailureType(responseJson, LiteralConstants.EPBG)); /* Changes for E-Invoice functionality - GEMFMT-2667 */
						  /* END changes for E-Invoice functionality - GEMFMT-2264 */
					  }
					}										
				}catch (Exception ex) {
					LOGGER.fatal("Error while verifying E-invoice - ",ex);
				 } 
			  }
			}
		} catch (Exception ex) {
			LOGGER.fatal("Error while verifying E-invoice - ",ex);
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
	 * @param pMhInvoiceObject
	 * @param pResponseJson
	 * @param pPaymentId
	 * @param pChallanNumber
	 * @param pStatus
	 * @throws Exception
	 */
	private void generateInvoice(JSONObject pMhInvoiceObject, JSONObject pResponseJson, String pPaymentId, String pChallanNumber, String pStatus) throws Exception {
		int result  = this.updateEinvoiceTransactionFailure(pMhInvoiceObject, pResponseJson, pPaymentId, pStatus);
		if(result != 0 && (pStatus.equals(WorkflowConstants.SUCCESS_GSTIN_NA) || pStatus.equals(LiteralConstants.FAILURE))) {
			this.generateEPBGEInvoice(pChallanNumber);
		}	
	}
	/* END changes for E-Invoice functionality - GEMFMT-2264 */
	
	/* START changes for E-Invoice functionality - GEMFMT-2667 */
	protected void generateEPBGEInvoice(String pChallanNumber) throws SystemException {
		GenerateEpbgPaymentReceipt generatePaymentReceipt = new GenerateEpbgPaymentReceipt();
		LoggerUtility.printDebugLog(LOGGER, "GenerateEpbgEinvoice : generateInvoice : Challan Number : %s", pChallanNumber);
		IEpbgService lEpbgService = new EpbgServiceImpl();
		ChallanMaster lChallanmaster = lEpbgService.getChallan(pChallanNumber);							
		lChallanmaster.setWfAction(WfActionConstants.paymentSuccessful);
		generatePaymentReceipt.execute(lChallanmaster);
	}
	/* END changes for E-Invoice functionality - GEMFMT-2667 */
}
