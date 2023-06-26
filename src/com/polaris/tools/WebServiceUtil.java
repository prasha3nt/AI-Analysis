/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.polaris.tools;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.tools.WorkflowConstants;
import com.sun.jersey.api.client.Client;
import com.sun.jersey.api.client.ClientResponse;
import com.sun.jersey.api.client.WebResource;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class WebServiceUtil {
	private static final Logger logger = LogManager.getLogger(WebServiceUtil.class.getName());
	
	public static ClientResponse getClientResponse(String pUrl, String pRequestInput, String requestType) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getClientResponse : \n pUrl : " + pUrl + "\n requestType : " + requestType
					+ "\n pRequestInput : " + pRequestInput);
		}
		ClientResponse lResponse = null;
		try {
			Client lClient = Client.create();
			WebResource lWebResource = lClient.resource(pUrl);
			lResponse = lWebResource.type(requestType).post(ClientResponse.class, pRequestInput);
			logger.fatal("response status : " + lResponse.getStatus());
		} catch (Exception e) {
			logger.fatal("Exception in getClientResponse ", e);
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving getClientResponse");
		}
		return lResponse;
	}

	public static String getResponse(String pUrl, String pRequestInput, String pContentType, String pRequestType){
		URL lUrl;
		StringBuffer lStrResponse = new StringBuffer();
		try {
			lUrl = new URL(pUrl);
			HttpURLConnection lHttpUrlConnection = (HttpURLConnection) lUrl.openConnection();
			
			lHttpUrlConnection.setRequestMethod(pRequestType);
			if(!pRequestType.equals(WorkflowConstants.REQUEST_TYPE_GET))
			{
				lHttpUrlConnection.setRequestProperty("Content-Type",pContentType);
				lHttpUrlConnection.setRequestProperty("Accept",pContentType);
				lHttpUrlConnection.setDoOutput(true);
				DataOutputStream lDataOutputStream = new DataOutputStream(lHttpUrlConnection.getOutputStream());
				lDataOutputStream.writeBytes(pRequestInput);
				lDataOutputStream.flush();
				lDataOutputStream.close();
			}

			int responseCode = lHttpUrlConnection.getResponseCode();
			if(responseCode != 200)
				logger.fatal("Unable to get response : " + responseCode);
			BufferedReader lBufferedReader = new BufferedReader(new InputStreamReader(lHttpUrlConnection.getInputStream()));
			String inputLine;
			while ((inputLine = lBufferedReader.readLine()) != null) {
				lStrResponse.append(inputLine);
			}
			lBufferedReader.close();
		} catch (MalformedURLException e) {
			logger.fatal("HTTPURLCONNECTION MalformedURLException ISSUE", e);
			JSONObject lJsonObject = new JSONObject();
			JSONObject lJsonMetaObject = new JSONObject();
			try {
				lJsonMetaObject.put(WorkflowConstants.RESULT, "failure");
				lJsonMetaObject.put(WorkflowConstants.RESPONSE_MESSAGE, "MalformedURLException" + e.getMessage());
				lJsonObject.put(LiteralConstants.META,lJsonMetaObject);
			} catch (JSONException e1) {
				
			}
		} catch (IOException e) {
			logger.fatal("HTTPURLCONNECTION IOException ISSUE", e);
			JSONObject lJsonObject = new JSONObject();
			JSONObject lJsonMetaObject = new JSONObject();
			try {
				lJsonMetaObject.put(WorkflowConstants.RESULT, "FAILURE");
				lJsonMetaObject.put(WorkflowConstants.RESPONSE_MESSAGE, "IOException" + e.getMessage());
				lJsonObject.put(LiteralConstants.META,lJsonMetaObject);
			} catch (JSONException e1) {
				
			}
		} catch(Exception e){
			logger.fatal("HTTPURLCONNECTION Exception ISSUE", e);
			JSONObject lJsonObject = new JSONObject();
			JSONObject lJsonMetaObject = new JSONObject();
			try {
				lJsonMetaObject.put(WorkflowConstants.RESULT, "FAILURE");
				lJsonMetaObject.put(WorkflowConstants.RESPONSE_MESSAGE, "Exception" + e.getMessage());
				lJsonObject.put(LiteralConstants.META,lJsonMetaObject);
			} catch (JSONException e1) {
				
			}
		}
		return lStrResponse.toString();
	}

	private WebServiceUtil() {
		
	}
}
