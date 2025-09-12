/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.interfaces;

import java.math.BigDecimal;
import java.util.Map;

import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.entities.Order;
import com.idal.gem.entities.SellerAmcDetails;
import com.idal.gem.entities.SellerAmcLedgerMaster;
import com.idal.gem.entities.SellerTdsLedgerMaster;
import com.idal.gem.exception.SystemException;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public interface IRevenueService {
	public boolean isSellerPaidAmc(String pPanNumber, String pFinancialYear) throws SystemException;

	public Map<String, Object> isSellerAmcPending(String pPanNumber, String pFinancialYear) throws SystemException;

	public String getOrderTotalForCurrentFinancialYear(String pPanNumber, String pAmcFy) throws SystemException;

	public JSONObject createSellerAmcDetails(SellerAmcDetails pSellerAmcDetails) throws JSONException, SystemException;

	public JSONObject updateSellerAmcDetails(SellerAmcDetails pSellerAmcDetails) throws JSONException, SystemException;

	public JSONObject createSellerAmcLedgerMaster(SellerAmcLedgerMaster pSellerAmcLedgerMaster) throws JSONException, SystemException;

	public JSONObject updateSellerAmcLedgerMaster(SellerAmcLedgerMaster pSellerAmcLedgerMaster) throws JSONException, SystemException;

	public boolean isExemptedFromTc(Order pOrder);

	public JSONObject getAmcAndTransactionChargeDetails(Map<String, Object> pRequestMap) throws JSONException;

	public void sendAmcAndTcNotificationToSeller(JSONObject pMailDetailJson, String pPaymentStatus, String pFinancialYear);

	public SellerTdsLedgerMaster sellerTdsLedgerMaster(String pOrgId, String pReferenceNumber, BigDecimal pBaseAmount,String pPanNumber, boolean pPerformInsertion, String pPaymentId, String pFinancialYear, boolean pIsEpbgTransaction) throws SystemException, JSONException;
	// changes for GEMMISC-2905 //String pPanNumber, boolean pPerformInsertion, String pPaymentId, String pFinancialYear, boolean pIsEpbgTransaction) throws SystemException, JSONException;
	//public SellerTdsLedgerMaster sellerTdsLedgerMaster(String pPanNumber, boolean pPerformInsertion, String pPaymentId, String pFinancialYear, boolean pIsEpbgTransaction) throws SystemException, JSONException;
	
	public boolean sellerTdsTransactionStatusHandler(String pOrgId, String pReferenceNumber, String pStatus,
			String pPaymentId, String pPanNumber, String pFinancialYear) throws SystemException;
	
	public boolean isTdsUploadPending(String pOrganizationId) throws Exception;
	
	public Map<String, BigDecimal> cumulativeTransactionAndTdsCharges(String pPanNumber, String pFinancialYear)
			throws SystemException;

	public boolean isCabOrderAutoAcceptedTc(Order pOrder);

	public JSONObject insertTransactionEinvoiceData(Order pOrder, LMDataAccessObject pLMDataAccessObject)
			throws JSONException, SystemException;
	
	public boolean isPendingTransactionPresent(String pContractNumber) throws SystemException;
	
	/* START changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */
	public Map<String, Object> isEinvoiceCreatedForAmc(String panNumber, String lFinancialYear, String pContractNumber) throws SystemException;
	public Map<String, Object> isTransactionEinvoiceCreated(String panNumber, String lFinancialYear, String pContractNumber) throws SystemException;
	
	public boolean isNewEinvoiceApplicable (String pContractNumber, String pCutoffDate) throws SystemException;

	/* END changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */
	
	/* Start changes for GEMPRODSUP-RP */
	public JSONObject getTaxPercentageAfterEinvoice(String pContractNumber) throws SystemException, JSONException;
	/* END changes for GEMPRODSUP-RP */
}
