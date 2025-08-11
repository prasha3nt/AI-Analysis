/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.interfaces;

import java.util.List;

import javax.ws.rs.core.Response;

import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.entities.Order;
import com.idal.gem.exception.SystemException;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public interface IOrderServiceHelper {
	public void insertOrderAcceptancePush(List<String> pOrderList) throws SystemException;

	public JSONObject raiseAmendmentRequest(String pAmendmentDetails) throws SystemException, JSONException;

	public JSONObject orderAmendmentSellerResponse(String orderNumber, String response);

	public JSONObject orderAmendmentRequest(String pAmendmentDetails) throws SystemException, JSONException;

	public JSONObject raiseAmendmentRequestBySeller(String pAmendmentDetails) throws SystemException, JSONException;

	public JSONObject cancelAmendmentRequest(String pAmendmentDetails) throws JSONException;

	public void rollBackOrders(List<String> pSelectQueryParam, boolean pIsContractNumberIncluded, String pFinancialYear) throws Exception;
	
	public JSONObject getQuaterlyTdsDetails(String pRequestData);

	public JSONObject updateTdsCertificatePath(String pRequestData);

	public Response getTdsCertificate(String pContractNumber);

	public void rollBackOrders(Order pOrder, LMDataAccessObject pLMDataAccessObject) throws Exception;

	public JSONObject getFyTdsDetails(String pRequestData);

	public JSONObject isSellerAmcPending(String pRequestData);

	public JSONObject checkPaymentStatus(String pOrderDetails) throws JSONException;
	
	/* START changes for E-Invoice functionality - GEMFMT-2301 */
	public JSONObject fetchStateCode(String pOrderDetails);
	/* END changes for E-Invoice functionality - GEMFMT-2301 */

	public Response generatePaymentReceiptPDF(String contractNumber);
	
	public JSONObject servicePaymentStatus(String pOrderPaymentDetails) throws SystemException, JSONException;
	
	/**
	 * GEMFMT-2837 - Dashboard for Pending invoices for Service Orders - Start
	 * 
	 * @throws SystemException
	 */
	public JSONObject getPendingInvoiceData(String arxUserId) throws   SystemException, JSONException;
	
	public JSONObject getPendingInvoiceDataAsc(String arxUserId) throws   SystemException, JSONException;
	
	public JSONObject getPendingInvoiceDataByContract(String contract_number) throws   SystemException, JSONException;
	
	public JSONObject orderTransactionStatus(String pContractNumber) throws JSONException;
	
	public JSONObject transactionChargesPendingOrders(String pRequest) throws JSONException;
	
	/* START changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */
	public JSONObject generateEInvoice(String pRequest) throws JSONException, SystemException;
	public Response einvoicePdfDwonload(String pContractNumber);
	public void updateOrderAdditionalDetails(Order pOrder, String pKey, Boolean pValue) throws SystemException;
	/* END changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */
	
	/* START changes for GEMPRODSUP-RP */
	public JSONObject validateOrderNumber (String pOrderNumber, String pEncodedOrderNumber);
	public JSONObject getAddressAfterEinvoice(String pRequest) throws JSONException;
	/* End changes for GEMPRODSUP-RP */
	
	/**
	 * GEMPRODSUP-16353-Revenue Policy (Pending Chages) Admin - Start
	 */
	public JSONObject getTransactionEinvoiceDetails(String pOrderDetails) throws SystemException, JSONException;
	/**
	 * GEMPRODSUP-16353-Revenue Policy (Pending Chages) Admin - End
	 */

	// start GEMFMT-2838 CPSE
		public void rollBackOrdersCPSE(List<String> pSelectQueryParam, boolean pIsContractNumberIncluded, String pFinancialYear, String PContractNumber,String PanNumber) throws Exception;
		// End GEMFMT-2838 CPSE

		/**
		 * Revenue Policy (E-BG report) Admin - Start
		 * @param pOrderDetails
		 * @return
		 */
		//public JSONObject getBGSellerChallanDetailsImpl(String pOrderDetails);
		/**
		 * Revenue Policy (E-BG report) Admin - Start
		 */
		
	/* START changes for GEMFMT-2866*/
	public JSONObject getGstinstatus(String doctype, String docnum, String docdate) throws JSONException;
	/* END changes for GEMFMT-2866*/

}
