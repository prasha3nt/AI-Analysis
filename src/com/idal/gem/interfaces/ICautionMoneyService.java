/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.interfaces;

import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.exception.SystemException;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public interface ICautionMoneyService {

	public JSONObject getBankList(String pUserDetails);

	public JSONObject createAccount(String pBankDetails);

	public JSONObject getAccountManagement(String pAcountDetails);

	public JSONObject getEntity(String pEntityDetails);

	public JSONObject getBalanceEnquiry(String pAcountDetails);

	public JSONObject getPaymentInstruction(String pPaymentDetails);

	public JSONObject createPenaltyRefundDetails(String pPenaltyRefundDetails);
	
	public JSONObject penaltyUtility(String pOrgId, String pContractNumber, String pAmount, String pRate,
			String pReason, String pArxSellerId) throws SystemException, JSONException;
	
	public JSONObject withdrawalAmount(String pAcountDetails);
	
	public JSONObject getSellerThresholdLimitByArxId(String pArxUserId);
}
