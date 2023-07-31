/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.tools;

import javax.ws.rs.core.MediaType;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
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
public class AdminUtility {
	private static final Logger logger = LogManager.getLogger(AdminUtility.class.getName());

	private AdminUtility() {
		/* Private Constructor will prevent the instantiation of this class directly */
	}

	/**
	 * This method is used to get the buyer feedbacks from Admin system for the
	 * reuqested startup by arx user id
	 * 
	 * @param pArxUserId
	 * @return {@code JSONObject}
	 */
	public static JSONObject getBuyerFeedbacksForStartupByArxUserId(String pArxUserId) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getBuyerFeedbacksForStartupByArxUserId : pArxUserId : " + pArxUserId);
		}

		JSONObject lResponse = new JSONObject();
		try {
			if (StringUtils.isNotBlank(pArxUserId)) {
				JSONArray lDataJsonArray = new JSONArray();
				JSONObject lMetaJson = new JSONObject();
				JSONObject lRequestJson = new JSONObject();
				lRequestJson.put(LiteralConstants.CLIENT_ID_1, ConfigReader.getProperty("ADMIN_CLIENT_ID"));
				lRequestJson.put("secret_key", ConfigReader.getProperty("ADMIN_SECRET_KEY"));
				lRequestJson.put(LiteralConstants.ARX_SELLER_ID, pArxUserId);
				lMetaJson.put(LiteralConstants.REQUEST, lRequestJson);
				lResponse.put(LiteralConstants.DATA, lDataJsonArray);
				lResponse.put(LiteralConstants.META, lMetaJson);
				ClientResponse response = WebServiceUtil.getClientResponse(
						ConfigReader.getProperty("ADMIN_GET_STARTUP_RUNWAY_FEEDBACK"), lRequestJson.toString(),
						MediaType.APPLICATION_JSON);
				if (response.getStatus() == Status.OK.getStatusCode()) {
					JSONObject lResponseJson = new JSONObject(response.getEntity(String.class));
					if (lResponseJson.has(WorkflowConstants.STATUS) && StringUtils.isNotBlank(lResponseJson.getString(WorkflowConstants.STATUS))
							&& lResponseJson.getString(WorkflowConstants.STATUS).equalsIgnoreCase(WorkflowConstants.SUCCESS)) {
						JSONArray lResponseJsonArray = lResponseJson.getJSONArray(LiteralConstants.DATA);
						if (lResponseJsonArray != null && lResponseJsonArray.length() > 0) {
							lResponse.put(LiteralConstants.DATA, lResponseJsonArray);
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lResponseJson.getString(WorkflowConstants.STATUS));
						} else {
							lResponse.put(LiteralConstants.DATA, lDataJsonArray);
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lResponseJson.getString(WorkflowConstants.STATUS));
						}
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lResponseJson);
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, response.getStatus());
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.INVALID_ARX_USER_ID);
			}
		} catch (JSONException e) {
			logger.fatal("Exception in getBuyerFeedbacksForStartupByArxUserId : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in getBuyerFeedbacksForStartupByArxUserId : ", e1);
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving getBuyerFeedbacksForStartupByArxUserId : lResponse : " + lResponse);
		}

		return lResponse;
	}
}
