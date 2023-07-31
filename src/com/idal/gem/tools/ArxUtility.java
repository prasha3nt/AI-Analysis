/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.tools;

import java.net.UnknownHostException;

import javax.ws.rs.core.MediaType;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.exception.SystemException;
import com.idal.gem.service.OrderServiceImpl;
import com.polaris.tools.WebServiceUtil;
import com.sun.jersey.api.client.ClientResponse;
import com.sun.jersey.api.client.ClientResponse.Status;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * 
 */
public class ArxUtility {
	private static final Logger logger = LogManager.getLogger(ArxUtility.class.getName());

	private ArxUtility() {
		/* Private Constructor will prevent the instantiation of this class directly */
	}

	/**
	 * 
	 * @param pArxUserId
	 * @return {@code JSONObject}
	 */
	public static JSONObject getUserDetailsByArxUserId(String pArxUserId) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getUserDetailsByArxUserId : pArxUserId : " + pArxUserId);
		}
		JSONObject lResponse = new JSONObject();
		try {
			if (StringUtils.isNotBlank(pArxUserId)) {
				OrderServiceImpl lOrderServiceImpl = new OrderServiceImpl();
				JSONObject lRequestJSON = new JSONObject();
				lRequestJSON.put("ticket", lOrderServiceImpl.getUserTicket());
				lRequestJSON.put(WorkflowConstants.USER_ID, pArxUserId);
				ClientResponse response = WebServiceUtil.getClientResponse(
						ConfigReader.getProperty("ArxLoggedInUserInfo"), lRequestJSON.toString(),
						MediaType.APPLICATION_JSON);
				if (response.getStatus() == Status.OK.getStatusCode()) {
					JSONObject lResponseJSON = new JSONObject(response.getEntity(String.class));
					JSONObject lServiceStatusResponseJSON = (JSONObject) lResponseJSON.get(LiteralConstants.SERVICE_STATUS_RESPONSE);
					int lResponseCode = (Integer) lServiceStatusResponseJSON.get(WorkflowConstants.RESPONSE_CODE);
					String lResponseMsg = (String) lServiceStatusResponseJSON.get(LiteralConstants.RESPONSE_MSG);
					if (lResponseCode == 0) {
						lResponse.put(WorkflowConstants.USER_ID, lResponseJSON.optString(WorkflowConstants.USER_ID, "-"));
						lResponse.put("firstName", lResponseJSON.optString("firstName", "-"));
						lResponse.put("lastName", lResponseJSON.optString("lastName", "-"));
						lResponse.put(WorkflowConstants.MOBILE_NUMBER, lResponseJSON.optString(WorkflowConstants.MOBILE_NUMBER, "-"));
						lResponse.put(WorkflowConstants.EMAIL_ADDRESS, lResponseJSON.optString(WorkflowConstants.EMAIL_ADDRESS, "-"));
						lResponse.put(LiteralConstants.ARX_DATA, lResponseJSON);
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
					} else if (lResponseCode > 0) {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
						SystemException systemExceptionStatus = new SystemException("249", lResponseMsg);
						logger.fatal("Error while getting user information from ARX : " + lResponseCode + " : "
								+ lResponseMsg);
						throw systemExceptionStatus;
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.INVALID_ARX_USER_ID);
			}
		} catch (UnknownHostException | JSONException | SystemException e) {
			logger.fatal("Exception in getUserDetailsByArxUserId : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in getUserDetailsByArxUserId : ", e1);
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving getUserDetailsByArxUserId : lResponse : " + lResponse);
		}
		return lResponse;
	}
	
	public static JSONObject updateSellerSahayConcent(String pSeqId, String pSellerConcent) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in updateSellerSahayConcent : pSeqId: " + pSeqId + " , pSellerConcent: "
					+ pSellerConcent);
		}
		JSONObject lResponse = new JSONObject();
		try {
			OrderServiceImpl lOrderServiceImpl = new OrderServiceImpl();
			String lUserTicket = lOrderServiceImpl.getUserTicket();
			JSONObject lRequestJSON = new JSONObject();
			lRequestJSON.put(LiteralConstants.USER_TICKET, lUserTicket);
			lRequestJSON.put("seqId", pSeqId);
			lRequestJSON.put(LiteralConstants.ENTITYENV, new JSONObject().put("seller_consent_sahay", pSellerConcent));
			ClientResponse response = WebServiceUtil.getClientResponse(
					ConfigReader.getProperty("ArxUpdateSellerSahayConcent"), lRequestJSON.toString(),
					MediaType.APPLICATION_JSON);
			if (response.getStatus() == Status.OK.getStatusCode()) {
				JSONObject lResponseJSON = new JSONObject(response.getEntity(String.class));
				if (lResponseJSON.optString(WorkflowConstants.RESPONSE_CODE) != null
						&& lResponseJSON.optString(WorkflowConstants.RESPONSE_CODE).equalsIgnoreCase("0")) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Seller Consent Updated Successfully");
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lRequestJSON.getString(LiteralConstants.RESPONSE_MSG));
				}
			}
		} catch (UnknownHostException | JSONException | SystemException e) {
			logger.fatal("Exception in updateSellerSahayConcent : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in updateSellerSahayConcent : ", e1);
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving updateSellerSahayConcent : lResponse : " + lResponse);
		}
		return lResponse;

	}
}
