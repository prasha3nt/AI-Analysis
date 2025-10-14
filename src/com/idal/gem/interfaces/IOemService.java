/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.interfaces;

import javax.ws.rs.core.Response;

import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.entities.OemSubscriptionDetails;
import com.idal.gem.exception.SystemException;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public interface IOemService {
	public OemSubscriptionDetails getOemSubscriptionDetailsById(String pOemSubscriptionDetailsId)
			throws SystemException;

	public JSONObject getOemSubscriptionDetails(String pInputDetails);

	public JSONObject getTaxPercentageBySubscription(String pInputDetails);

	public JSONObject initiateSubscriptionPayment(String pInputDetails);

	public JSONObject updateSubscriptionPaymentStatusBySubscription(OemSubscriptionDetails pOemSubscriptionDetails)
			throws SystemException, JSONException;

	public JSONObject updateOemSubscriptionDetails(OemSubscriptionDetails pOemSubscriptionDetails)
			throws SystemException;

	public JSONObject updateSubscriptionPaymentStatusByJsonResponse(String pInputDetails);

	public Response getOemSubscriptionPaymentReceipt(String pOemSubscriptionDetailsId);

	public int getOemSubscriptionInvoiceNumber() throws Exception;
	
	public JSONObject getOemSubscriptionDetailsByArxId(String pSellerArxId) throws JSONException;

	public JSONObject getOemFyTdsDetails(String pRequestData);

	public JSONObject getOemTdsFy(String pRequestData);

	public Response getOemTdsCertificate(String pOemSubscriptionId);
	
	public JSONObject insertOemEinvoiceData(OemSubscriptionDetails pOemSubscriptionDetails) throws JSONException, SystemException;

	JSONObject getOemSubscriptionPaymentDetails(String pInputDetails) throws SystemException, JSONException;
	
	public JSONObject hasNoOemSubscription(String pRequestData) throws SystemException,JSONException;


}
