/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.interfaces;

import org.json.JSONObject;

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
	
	public JSONObject withdrawalAmount(String pAcountDetails);
	
	public JSONObject validateAccount(String pAcountDetails);

	public JSONObject recalculateThreshold(String pUserDetails);
}
