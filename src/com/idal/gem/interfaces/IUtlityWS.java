/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.interfaces;

import java.net.UnknownHostException;
import java.util.Map;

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
public interface IUtlityWS {
	public JSONObject updateHSN(JSONObject pInput);
	public JSONObject generateOTP(String pInputDetails) throws UnknownHostException, SystemException;
	public JSONObject validateOTP(String pInputDetails) throws UnknownHostException, SystemException;
	public JSONObject validateGeneratePaymentReceiptJSON(String pInputDetails);
	public JSONObject generatePaymentReceipt(String pInputDetails);
	public JSONObject getBuyerRatingData(String pInputDetails);
	public JSONObject doStartupRunway(String pInputDetails);
	public JSONObject dashboardNotificationAPI(JSONObject pNotificationData);
	public JSONObject getEntityDetailsById(String pInputDetails);
	public JSONObject updateGemInvoiceNumber(JSONObject pInputDetails);
	public JSONObject updateApprovedFlagByStartup(JSONObject pInputDetails);
	public JSONObject getTransactionDueDetails(String pInputDetails) throws SystemException;
	public JSONObject getSoftBidStatus(JSONObject pInputDetails) throws SystemException;
	public JSONObject getBuyerFeedbacksForStartup(String pInputDetails);
	public JSONObject doCreateServiceLogs(String pInputDetails);
	public JSONObject insertDashboardNotification(JSONObject inputJson) throws JSONException;
	public JSONObject updateArxSahayConcent(JSONObject pArxSellerConcent);
	public Map<String, Object> retrieveClientResponse(JSONObject requestJson, String responseCode,
			String responseMessage) throws JSONException;
	public JSONObject activeDashboardNotifications(JSONObject inputJson) throws JSONException;
	public JSONObject getEncryptedStringValue(String details) ;
}
