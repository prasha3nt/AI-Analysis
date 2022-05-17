/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.google.common.base.CaseFormat;
import com.idal.gem.interfaces.IIndiaPostService;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author Intellect Design Arena
 * @since 1.0
 * @version 1.0
 *
 */
public class IndiaPostServiceImpl implements IIndiaPostService {
	
	/**
	 * Declaring variable for class logger.
	 */
	private static final Logger LOG = LogManager.getLogger();

	@Override
	public JSONObject searchPincode(final String request) throws JSONException {
		if (LOG.isDebugEnabled()) {
			LOG.debug("Entering in IndiaPostServiceImpl searchPincode : " + request);
		}
		
		JSONObject response = new JSONObject();
		try {
			JSONObject inputJson = new JSONObject(request);
			String sourcePincode = inputJson.optString(WorkflowConstants.SOURCE_PINCODE, WorkflowConstants.EMPTY_STRING).trim();
			String destPincode = inputJson.optString(WorkflowConstants.DESTINATION_PINCODE, WorkflowConstants.EMPTY_STRING).trim();
			String validationMessage = IndiaPostServiceHelperImpl.checkPincodeValid(sourcePincode, destPincode);
			
			if(WorkflowConstants.SUCCESS.equals(validationMessage)) {
				response = retrievePincodeData(sourcePincode, WorkflowConstants.SOURCE_PINCODES, response);
				if(WorkflowConstants.SUCCESS.equals(WorkflowConstants.RESPONSE_CODE)) {
					response = retrievePincodeData(destPincode, WorkflowConstants.DESTINATION_PINCODES, response);
				}
			}else {
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, validationMessage, response);
			}
			
		} catch (Exception e) {
			LOG.fatal("Exception in searchPincode :: ", e);
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, WorkflowConstants.ERR_FAILURE, response);
		}

		if (LOG.isDebugEnabled()) {
			LOG.debug("Leaving IndiaPostServiceImpl searchPincode :: lResponse :: " + response);
		}
		return response;
	}
	
	/**
	 * Method to create request from input parameters.
	 * 
	 * @param pincode
	 * @param pincodeType
	 * @param response
	 * @return
	 * @throws JSONException
	 */
	private JSONObject retrievePincodeData(final String pincode, final String pincodeType, final JSONObject response)
			throws JSONException {

		String responseCode = WorkflowConstants.SUCCESS;
		String responseMessage = null;

		JSONObject requestJson = new JSONObject();
		requestJson.put(WorkflowConstants.MH_INPUT_PARAM_INTERFACE, WorkflowConstants.MH_INDIAPOST_PINCODE_SEARCH);
		requestJson.put(WorkflowConstants.MH_INPUT_PARAM_INPUT_PINCODE, pincode);

		Map<String, Object> responseMap = IndiaPostServiceHelperImpl.retrieveClientResponse(requestJson, responseCode, responseMessage);
		JSONArray responseJsonArray = null;
		if(null != responseMap) {
			responseJsonArray = responseMap.containsKey(WorkflowConstants.RESPONSE) ? (JSONArray) responseMap.get(WorkflowConstants.RESPONSE) : responseJsonArray;
			responseCode = responseMap.containsKey(WorkflowConstants.RESPONSE_CODE) ? (String) responseMap.get(WorkflowConstants.RESPONSE_CODE) : responseCode;
			responseMessage = responseMap.containsKey(WorkflowConstants.RESPONSE_MESSAGE) ? (String) responseMap.get(WorkflowConstants.RESPONSE_MESSAGE) : responseMessage;
		}
		
		if (null != responseJsonArray && responseJsonArray.length() > 0) {
			JSONArray validPincodeArray = new JSONArray();
			for (int i = 0; i < responseJsonArray.length(); i++) {
				JSONObject pincodeDetails = responseJsonArray.getJSONObject(i);
				if (null != pincodeDetails && pincodeDetails.has(WorkflowConstants.VALIDATION_STATUS) && pincodeDetails
						.get(WorkflowConstants.VALIDATION_STATUS).equals(WorkflowConstants.VALID_PINCODE) 
						&& pincodeDetails.has(WorkflowConstants.DELIVERY_NON_DELIVERY_OFFICE) && pincodeDetails
						.get(WorkflowConstants.DELIVERY_NON_DELIVERY_OFFICE).equals(WorkflowConstants.DELIVERY)) {
					Iterator<String> keys = pincodeDetails.keys();
					JSONObject pincodeDataJson = new JSONObject();
					  while (keys.hasNext()) {
						  String key = keys.next();
						  String value = pincodeDetails.getString(key);
						  pincodeDataJson.put(key.replaceAll(WorkflowConstants.SPACE, WorkflowConstants.UNDERSCORE)
									.replaceAll(WorkflowConstants.DASH, WorkflowConstants.UNDERSCORE)
									.replaceAll(WorkflowConstants.FORWARD_SLASH, WorkflowConstants.UNDERSCORE), value);
					  }
					validPincodeArray.put(pincodeDataJson);
				}
			}
			
			if (validPincodeArray.length() > 0) {
				response.put(pincodeType, validPincodeArray);
			} else {
				responseCode = WorkflowConstants.FAILURE;
				responseMessage = WorkflowConstants.ERR_NO_VALID_PINCODE;
			}
		}else {
			responseCode = WorkflowConstants.SUCCESS;
			responseMessage = WorkflowConstants.ERR_NO_DATA_AVAILABLE;
		}

		return IndiaPostServiceHelperImpl.setResponseStatus(responseCode, responseMessage, response);
	}
	
	@Override
	public JSONObject retrieveTariff(final String request) throws JSONException {
		if (LOG.isDebugEnabled()) {
			LOG.debug("Entering in IndiaPostServiceImpl retrieveTariff : " + request);
		}
		
		JSONObject response = new JSONObject();
		try {
			JSONArray tariffInputJsonArr = new JSONArray(request);
			String validationMessage = IndiaPostServiceHelperImpl.checkTariffDataValid(tariffInputJsonArr);
			
			if(validationMessage.equals(WorkflowConstants.SUCCESS)) {
				response = retrieveTariffData(tariffInputJsonArr);
			}else {
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, validationMessage, response);
			}
			
		} catch (Exception e) {
			LOG.fatal("Exception in retrieveTariff :: ", e);
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, WorkflowConstants.ERR_FAILURE, response);
		}

		if (LOG.isDebugEnabled()) {
			LOG.debug("Leaving IndiaPostServiceImpl retrieveTariff :: lResponse :: " + response);
		}
		return response;
	}
	
	/**
	 * Method to create request from input parameters - 
	 * pincodes and dimension details and create response data for the tariff details 
	 * received from the client response from India Post.
	 * 
	 * @param tariffInputJsonArr
	 * @return
	 * @throws JSONException
	 */
	private JSONObject retrieveTariffData(final JSONArray tariffInputJsonArr) throws JSONException {

		JSONObject response = new JSONObject();
		String responseCode = WorkflowConstants.SUCCESS;
		String responseMessage = null;

		JSONObject requestJson = new JSONObject();
		requestJson.put(WorkflowConstants.MH_INPUT_PARAM_INTERFACE, WorkflowConstants.MH_INDIAPOST_TARIFF);
		requestJson.put(WorkflowConstants.DATA, mapTariffData(tariffInputJsonArr));
		
		Map<String, Object> responseMap = IndiaPostServiceHelperImpl.retrieveClientResponse(requestJson, responseCode, responseMessage);
		
		JSONArray responseJsonArray = null;
		if(null != responseMap) {
			responseJsonArray = responseMap.containsKey(WorkflowConstants.RESPONSE) ? (JSONArray) responseMap.get(WorkflowConstants.RESPONSE) : responseJsonArray;
			responseCode = responseMap.containsKey(WorkflowConstants.RESPONSE_CODE) ? (String) responseMap.get(WorkflowConstants.RESPONSE_CODE) : responseCode;
			responseMessage = responseMap.containsKey(WorkflowConstants.RESPONSE_MESSAGE) ? (String) responseMap.get(WorkflowConstants.RESPONSE_MESSAGE) : responseMessage;
		}
		
		if (null != responseJsonArray && responseJsonArray.length() > 0) {
			JSONArray tariffDataArray = new JSONArray();
			for (int i = 0; i < responseJsonArray.length(); i++) {
				JSONObject tariffDetails = responseJsonArray.getJSONObject(i);
				Iterator<String> keys = tariffDetails.keys();
				JSONObject tariffData = new JSONObject();
				while (keys.hasNext()) {
					String key = keys.next();
					String value = tariffDetails.getString(key);
					tariffData.put(key.replaceAll(WorkflowConstants.SPACE, WorkflowConstants.UNDERSCORE)
							.replaceAll(WorkflowConstants.DASH, WorkflowConstants.UNDERSCORE)
							.replaceAll(WorkflowConstants.FORWARD_SLASH, WorkflowConstants.UNDERSCORE), value);
				}
				tariffDataArray.put(tariffData);
			}
			response.put(WorkflowConstants.DATA, tariffDataArray);
		}else {
			responseCode = WorkflowConstants.FAILURE;
			responseMessage = WorkflowConstants.ERR_NO_DATA_AVAILABLE;
		}

		return IndiaPostServiceHelperImpl.setResponseStatus(responseCode, responseMessage, response);
	}
	
	/**
	 * Method to map the input received post validation
	 * to the expected client request type input for tariff
	 * 
	 * @param pTariffInputArr
	 * @return
	 * @throws JSONException
	 */
	private JSONArray mapTariffData(final JSONArray pTariffInputArr) throws JSONException {
		JSONArray tariffJsonArr = null;
		if(null != pTariffInputArr && pTariffInputArr.length() > 0) {
			tariffJsonArr = new JSONArray();
			for(int i = 0; i < pTariffInputArr.length(); i++) {
				JSONObject tariffInput = pTariffInputArr.getJSONObject(i);
				JSONObject tariffData = new JSONObject();
				
				String service = tariffInput.optString(WorkflowConstants.SERVICE, WorkflowConstants.SERVICE_RP).trim();
				String sourcePincode = tariffInput.optString(WorkflowConstants.SOURCE_PINCODE, WorkflowConstants.EMPTY_STRING).trim();
				String destPincode = tariffInput.optString(WorkflowConstants.DESTINATION_PINCODE, WorkflowConstants.EMPTY_STRING).trim();
				String weight = tariffInput.optString(WorkflowConstants.WEIGHT, WorkflowConstants.EMPTY_STRING).trim();
				String length = tariffInput.optString(WorkflowConstants.LENGTH, WorkflowConstants.EMPTY_STRING).trim();
				String breadth = tariffInput.optString(WorkflowConstants.BREADTH, WorkflowConstants.EMPTY_STRING).trim();
				String height = tariffInput.optString(WorkflowConstants.HEIGHT, WorkflowConstants.EMPTY_STRING).trim();
				String podAck = tariffInput.optString(WorkflowConstants.POD_ACK, WorkflowConstants.NO).trim();
				int vpp = tariffInput.optInt(WorkflowConstants.VPP);
				int ins = tariffInput.optInt(WorkflowConstants.INS);
				int cod = tariffInput.optInt(WorkflowConstants.COD);
				
				tariffData.put(WorkflowConstants.SERVICE, service);
				tariffData.put(WorkflowConstants.SOURCE_PIN, sourcePincode);
				tariffData.put(WorkflowConstants.DESTINATION_PIN, destPincode);
				tariffData.put(WorkflowConstants.WEIGHT, weight);
				tariffData.put(WorkflowConstants.LENGTH, length);
				tariffData.put(WorkflowConstants.BREADTH, breadth);
				tariffData.put(WorkflowConstants.HEIGHT, height);
				tariffData.put(WorkflowConstants.POD_ACK_FLAG, podAck);
				tariffData.put(WorkflowConstants.VPP_VALUE, vpp);
				tariffData.put(WorkflowConstants.INS_VALUE, ins);
				tariffData.put(WorkflowConstants.COD_VALUE, cod);
				tariffJsonArr.put(tariffData);
			}
		}
		return tariffJsonArr;
	}

	@Override
	public JSONObject bookParcel(final String request) throws JSONException {
		if (LOG.isDebugEnabled()) {
			LOG.debug("Entering in IndiaPostServiceImpl bookParcel : " + request);
		}
		
		JSONObject response = new JSONObject();
		try {
			JSONObject bookingInput =new JSONObject(request);
			String validationMessage = IndiaPostServiceHelperImpl.isBookingDataValid(bookingInput);
			
			if(validationMessage.equals(WorkflowConstants.SUCCESS)) {
				boolean isBookingBypassed = bookingInput.optBoolean(WorkflowConstants.IS_BOOKING_BYPASSED);
				if(isBookingBypassed) {
					response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.SUCCESS, validationMessage, response);
				}else {
					response = submitBookingDetails(bookingInput);
				}
			}else {
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, validationMessage, response);
			}
		} catch (JSONException e) {
			LOG.fatal("Exception in bookParcel :: ", e);
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, WorkflowConstants.ERR_FAILURE, response);
		}

		if (LOG.isDebugEnabled()) {
			LOG.debug("Leaving IndiaPostServiceImpl bookParcel :: lResponse :: " + response);
		}
		return response;
	}
	
	/**
	 * Method to create request from input parameters - pincode, package dimensions, sender details, receiver and/or pickup details and create response data 
	 * based on success/failure received from the client response from India post.
	 * 
	 * @param bookingInput
	 * @return
	 * @throws JSONException
	 */
	public JSONObject submitBookingDetails(final JSONObject bookingInput) throws JSONException {

		JSONObject response = new JSONObject();
		String responseCode = WorkflowConstants.SUCCESS;
		String responseMessage = null;

		String bookingType = bookingInput.optString(WorkflowConstants.BOOKING_TYPE);
		
		JSONObject requestJson = new JSONObject();
		String interfaceName;
		if (WorkflowConstants.DROP.equals(bookingType)) {
			interfaceName = WorkflowConstants.MH_INDIAPOST_BOOKING_DROP;
		} else {
			interfaceName = WorkflowConstants.MH_INDIAPOST_BOOKING_PICKUP;
		}
		
		requestJson.put(WorkflowConstants.MH_INPUT_PARAM_INTERFACE, interfaceName);
		requestJson.put(WorkflowConstants.DATA, mapBookingData(bookingType, bookingInput));
		
		Map<String, Object> responseMap = IndiaPostServiceHelperImpl.retrieveClientResponse(requestJson, responseCode, responseMessage);
		
		JSONArray responseJsonArray = null;
		if(null != responseMap) {
			responseJsonArray = responseMap.containsKey(WorkflowConstants.RESPONSE) ? (JSONArray) responseMap.get(WorkflowConstants.RESPONSE) : responseJsonArray;
			responseCode = responseMap.containsKey(WorkflowConstants.RESPONSE_CODE) ? (String) responseMap.get(WorkflowConstants.RESPONSE_CODE) : responseCode;
			responseMessage = responseMap.containsKey(WorkflowConstants.RESPONSE_MESSAGE) ? (String) responseMap.get(WorkflowConstants.RESPONSE_MESSAGE) : responseMessage;
		}
		
		if (null != responseJsonArray && responseJsonArray.length() > 0) {
			JSONArray bookingDataArray = new JSONArray();
			for (int i = 0; i < responseJsonArray.length(); i++) {
				JSONObject bookingDetails = responseJsonArray.getJSONObject(i);
				Iterator<String> keys = bookingDetails.keys();
				JSONObject bookingData = new JSONObject();
				while (keys.hasNext()) {
					String key = keys.next();
					String value = bookingDetails.getString(key);
					bookingData.put(key.replaceAll(WorkflowConstants.SPACE, WorkflowConstants.UNDERSCORE)
							.replaceAll(WorkflowConstants.DASH, WorkflowConstants.UNDERSCORE)
							.replaceAll(WorkflowConstants.FORWARD_SLASH, WorkflowConstants.UNDERSCORE), value);
				}
				bookingDataArray.put(bookingData);
			}
			response.put(WorkflowConstants.DATA, bookingDataArray);
			
			boolean isBookingRequired = bookingInput.optBoolean(WorkflowConstants.IS_BOOKING_INPUT_REQUIRED);
			if(isBookingRequired) {
				response.put(WorkflowConstants.INPUT_DATA, requestJson.get(WorkflowConstants.DATA));
			}
		}else {
			responseCode = WorkflowConstants.FAILURE;
			responseMessage = WorkflowConstants.ERR_BOOKING_UNSUCCESSFUL;
		}

		return IndiaPostServiceHelperImpl.setResponseStatus(responseCode, responseMessage, response);
	}
	
	/**
	 * Method to map the input received post
	 * validation to the expected client request type input
	 * 
	 * @param bookingType
	 * @param bookingInput
	 * @return
	 * @throws JSONException
	 */
	private JSONArray mapBookingData(final String bookingType, final JSONObject bookingInput) throws JSONException {
		JSONArray bookingJsonArr = null;
		
		if(null != bookingInput) {
			if (bookingInput.has(WorkflowConstants.BOX_DETAILS) && bookingInput.getJSONArray(WorkflowConstants.BOX_DETAILS).length() > 0) {
				JSONArray boxDetailsArr = bookingInput.getJSONArray(WorkflowConstants.BOX_DETAILS);
				bookingJsonArr = new JSONArray();
				for (int i = 0; i < boxDetailsArr.length(); i++) {
					JSONObject boxDetails = boxDetailsArr.getJSONObject(i);
					JSONObject bookingData = new JSONObject();
					
					String articleType = bookingInput.optString(WorkflowConstants.ARTICLE_TYPE, WorkflowConstants.SP).trim();
					String identifier = bookingInput.optString(WorkflowConstants.IDENTIFIER, WorkflowConstants.GEM).trim();
					double articleLength = boxDetails.optDouble(WorkflowConstants.ARTICLE_LENGTH);
					double articleWidth = boxDetails.optDouble(WorkflowConstants.ARTICLE_WIDTH);
					double articleHeight = boxDetails.optDouble(WorkflowConstants.ARTICLE_HEIGHT);
					double articleWeight = boxDetails.optDouble(WorkflowConstants.ARTICLE_WEIGHT);
					int codValue = bookingInput.optInt(WorkflowConstants.CODVALUE);
					int insuranceValue = bookingInput.optInt(WorkflowConstants.INSURANCE_VALUE);
					boolean proofOfDeliveryFlag = bookingInput.optBoolean(WorkflowConstants.PROOF_OF_DELIVERY_FLAG);
					String customerId = bookingInput.optString(WorkflowConstants.CUSTOMER_ID, WorkflowConstants.EMPTY_STRING).trim();
					String contractNumber = bookingInput.optString(WorkflowConstants.CONTRACT_NUMBER, WorkflowConstants.EMPTY_STRING).trim();
					String senderName = bookingInput.optString(WorkflowConstants.SENDER_NAME, WorkflowConstants.EMPTY_STRING).trim();
					String senderAddrsLine1 = bookingInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE1, WorkflowConstants.EMPTY_STRING).trim();
					String senderAddrsLine2 = bookingInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE2, WorkflowConstants.EMPTY_STRING).trim();
					String senderAddrsLine3 = bookingInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE3, WorkflowConstants.EMPTY_STRING).trim();
					String senderCity = bookingInput.optString(WorkflowConstants.SENDER_CITY, WorkflowConstants.EMPTY_STRING).trim();
					int senderPincode = bookingInput.optInt(WorkflowConstants.SENDER_PINCODE);
					String senderCountry = bookingInput.optString(WorkflowConstants.SENDER_COUNTRY, WorkflowConstants.EMPTY_STRING).trim();
					String senderEmail = bookingInput.optString(WorkflowConstants.SENDER_EMAIL, WorkflowConstants.EMPTY_STRING).trim();
					String senderMobile = bookingInput.optString(WorkflowConstants.SENDER_MOBILE, WorkflowConstants.EMPTY_STRING).trim();
					String senderAddressLat = bookingInput.optString(WorkflowConstants.SENDER_ADDRESS_LAT, WorkflowConstants.EMPTY_STRING).trim();
					String senderAddressLong = bookingInput.optString(WorkflowConstants.SENDER_ADDRESS_LONG, WorkflowConstants.EMPTY_STRING).trim();
					String nameOfReceipient = bookingInput.optString(WorkflowConstants.NAME_OF_RECEIPIENT, WorkflowConstants.EMPTY_STRING).trim();
					String receipientAddressLine1 = bookingInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LINE1, WorkflowConstants.EMPTY_STRING).trim();
					String receipientAddressLine2 = bookingInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LINE2, WorkflowConstants.EMPTY_STRING).trim();
					String receipientAddressLine3 = bookingInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LINE3, WorkflowConstants.EMPTY_STRING).trim();
					String receipientCity = bookingInput.optString(WorkflowConstants.RECEIPIENT_CITY,WorkflowConstants.EMPTY_STRING).trim();
					String receipientCountry = bookingInput.optString(WorkflowConstants.RECEIPIENT_COUNTRY,WorkflowConstants.EMPTY_STRING).trim();
					String receipientEmail = bookingInput.optString(WorkflowConstants.RECEIPIENT_EMAIL,WorkflowConstants.EMPTY_STRING).trim();
					String receipientMobile = bookingInput.optString(WorkflowConstants.RECEIPIENT_MOBILE,WorkflowConstants.EMPTY_STRING).trim();
					int receipientPincode = bookingInput.optInt(WorkflowConstants.RECEIPIENT_PINCODE);
					String ofcFacilityId = bookingInput.optString(WorkflowConstants.OFC_FACILITY_ID, WorkflowConstants.EMPTY_STRING).trim();
					String refId = bookingInput.optString(WorkflowConstants.REF_ID, WorkflowConstants.EMPTY_STRING).trim();
					
					bookingData.put(WorkflowConstants.ARTICLE_TYPE.toLowerCase(Locale.getDefault()), articleType);
					bookingData.put(WorkflowConstants.IDENTIFIER.toLowerCase(Locale.getDefault()), identifier);
					bookingData.put(WorkflowConstants.ARTICLE_LENGTH.toLowerCase(Locale.getDefault()), articleLength);
					bookingData.put(WorkflowConstants.ARTICLE_WIDTH.toLowerCase(Locale.getDefault()), articleWidth);
					bookingData.put(WorkflowConstants.ARTICLE_HEIGHT.toLowerCase(Locale.getDefault()), articleHeight);
					bookingData.put(WorkflowConstants.ARTICLE_WEIGHT.toLowerCase(Locale.getDefault()), articleWeight);
					bookingData.put(WorkflowConstants.CODVALUE.toLowerCase(Locale.getDefault()), codValue);
					bookingData.put(WorkflowConstants.INSURANCE_VALUE.toLowerCase(Locale.getDefault()), insuranceValue);
					bookingData.put(WorkflowConstants.PROOF_OF_DELIVERY_FLAG.toLowerCase(Locale.getDefault()), proofOfDeliveryFlag);
					bookingData.put(WorkflowConstants.CUSTOMER_ID.toLowerCase(Locale.getDefault()), customerId);
					bookingData.put(WorkflowConstants.CONTRACT_NUMBER.toLowerCase(Locale.getDefault()), contractNumber);
					bookingData.put(WorkflowConstants.SENDER_NAME.toLowerCase(Locale.getDefault()), senderName);
					bookingData.put(WorkflowConstants.SENDER_ADDRESS_LINE1.toLowerCase(Locale.getDefault()), senderAddrsLine1);
					bookingData.put(WorkflowConstants.SENDER_ADDRESS_LINE2.toLowerCase(Locale.getDefault()), senderAddrsLine2);
					bookingData.put(WorkflowConstants.SENDER_ADDRESS_LINE3.toLowerCase(Locale.getDefault()), senderAddrsLine3);
					bookingData.put(WorkflowConstants.SENDER_CITY.toLowerCase(Locale.getDefault()), senderCity);
					bookingData.put(WorkflowConstants.SENDER_PINCODE.toLowerCase(Locale.getDefault()), senderPincode);
					bookingData.put(WorkflowConstants.SENDER_COUNTRY.toLowerCase(Locale.getDefault()), senderCountry);
					bookingData.put(WorkflowConstants.SENDER_EMAIL.toLowerCase(Locale.getDefault()), senderEmail);
					bookingData.put(WorkflowConstants.SENDER_MOBILE.toLowerCase(Locale.getDefault()), senderMobile);
					bookingData.put(WorkflowConstants.SENDER_ADDRESS_LAT.toLowerCase(Locale.getDefault()), senderAddressLat);
					bookingData.put(WorkflowConstants.SENDER_ADDRESS_LONG.toLowerCase(Locale.getDefault()), senderAddressLong);
					bookingData.put(WorkflowConstants.NAME_OF_RECEIPIENT.toLowerCase(Locale.getDefault()), nameOfReceipient);
					bookingData.put(WorkflowConstants.RECEIPIENT_ADDRESS_LINE1.toLowerCase(Locale.getDefault()), receipientAddressLine1);
					bookingData.put(WorkflowConstants.RECEIPIENT_ADDRESS_LINE2.toLowerCase(Locale.getDefault()), receipientAddressLine2);
					bookingData.put(WorkflowConstants.RECEIPIENT_ADDRESS_LINE3.toLowerCase(Locale.getDefault()), receipientAddressLine3);
					bookingData.put(WorkflowConstants.RECEIPIENT_CITY.toLowerCase(Locale.getDefault()), receipientCity);
					bookingData.put(WorkflowConstants.RECEIPIENT_PINCODE.toLowerCase(Locale.getDefault()), receipientPincode);
					bookingData.put(WorkflowConstants.RECEIPIENT_COUNTRY.toLowerCase(Locale.getDefault()), receipientCountry);
					bookingData.put(WorkflowConstants.RECEIPIENT_EMAIL.toLowerCase(Locale.getDefault()), receipientEmail);
					bookingData.put(WorkflowConstants.RECEIPIENT_MOBILE.toLowerCase(Locale.getDefault()), receipientMobile);
					bookingData.put(WorkflowConstants.OFC_FACILITY_ID.toLowerCase(Locale.getDefault()), ofcFacilityId);
					bookingData.put(WorkflowConstants.REF_ID.toLowerCase(Locale.getDefault()), refId);
					
					if (bookingType.equals(WorkflowConstants.PICKUP)) {
						String rcpntAddrsLat = bookingInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LAT, WorkflowConstants.EMPTY_STRING).trim();
						String rcpntAddrsLong = bookingInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LONG, WorkflowConstants.EMPTY_STRING).trim();
						String pickUpName = bookingInput.optString(WorkflowConstants.PICKUP_NAME, WorkflowConstants.EMPTY_STRING).trim();
						String pickUpAddrsLine1 = bookingInput.optString(WorkflowConstants.PICKUP_ADDRESS_LINE1, WorkflowConstants.EMPTY_STRING).trim();
						String pickUpAddrsLine2 = bookingInput.optString(WorkflowConstants.PICKUP_ADDRESS_LINE2, WorkflowConstants.EMPTY_STRING).trim();
						String pickUpAddrsLine3 = bookingInput.optString(WorkflowConstants.PICKUP_ADDRESS_LINE3, WorkflowConstants.EMPTY_STRING).trim();
						int pickUpPincode = bookingInput.optInt(WorkflowConstants.PICKUP_PINCODE);
						String pickUpCity = bookingInput.optString(WorkflowConstants.PICKUP_CITY,WorkflowConstants.EMPTY_STRING).trim();
						String pickUpCountry = bookingInput.optString(WorkflowConstants.PICKUP_COUNTRY,WorkflowConstants.EMPTY_STRING).trim();
						String pickUpAddressEmail = bookingInput.optString(WorkflowConstants.PICKUP_ADDRESS_EMAIL,WorkflowConstants.EMPTY_STRING).trim();
						String pickUpAddrsMobile = bookingInput.optString(WorkflowConstants.PICKUP_ADDRESS_MOBILE,WorkflowConstants.EMPTY_STRING).trim();
						
						bookingData.put(WorkflowConstants.RECEIPIENT_ADDRESS_LAT.toLowerCase(Locale.getDefault()), rcpntAddrsLat);
						bookingData.put(WorkflowConstants.RECEIPIENT_ADDRESS_LONG.toLowerCase(Locale.getDefault()), rcpntAddrsLong);
						bookingData.put(WorkflowConstants.PICKUP_NAME.toLowerCase(Locale.getDefault()), pickUpName);
						bookingData.put(WorkflowConstants.PICKUP_ADDRESS_LINE1.toLowerCase(Locale.getDefault()), pickUpAddrsLine1);
						bookingData.put(WorkflowConstants.PICKUP_ADDRESS_LINE2.toLowerCase(Locale.getDefault()), pickUpAddrsLine2);
						bookingData.put(WorkflowConstants.PICKUP_ADDRESS_LINE3.toLowerCase(Locale.getDefault()), pickUpAddrsLine3);
						bookingData.put(WorkflowConstants.PICKUP_PINCODE.toLowerCase(Locale.getDefault()), pickUpPincode);
						bookingData.put(WorkflowConstants.PICKUP_CITY.toLowerCase(Locale.getDefault()), pickUpCity);
						bookingData.put(WorkflowConstants.PICKUP_COUNTRY.toLowerCase(Locale.getDefault()), pickUpCountry);
						bookingData.put(WorkflowConstants.PICKUP_ADDRESS_EMAIL.toLowerCase(Locale.getDefault()), pickUpAddressEmail);
						bookingData.put(WorkflowConstants.PICKUP_ADDRESS_MOBILE.toLowerCase(Locale.getDefault()), pickUpAddrsMobile);
					}
					bookingJsonArr.put(bookingData);
				}
			}
		}
		return bookingJsonArr;
	}

	@Override
	public JSONObject fetchDetails(final String organizationId) throws JSONException {
		if (LOG.isDebugEnabled()) {
			LOG.debug("Entering in IndiaPostServiceImpl organizationId : " + organizationId);
		}
		
		JSONObject response = new JSONObject();
		try {
			String validationMessage = IndiaPostServiceHelperImpl.isOrganizationIdValid(organizationId);
			
			if(validationMessage.equals(WorkflowConstants.SUCCESS)) {
				response = fetchBookingDetails(organizationId, response);
			}else {
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, validationMessage, response);
			}
			
		} catch (Exception e) {
			LOG.fatal("Exception in organizationId :: ", e);
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, WorkflowConstants.ERR_FAILURE, response);
		}

		if (LOG.isDebugEnabled()) {
			LOG.debug("Leaving IndiaPostServiceImpl organizationId :: lResponse :: " + response);
		}
		return response;
	}
	
	/**
	 * Method to create request from input parameters -
	 * organizationId and create response based on data
	 * received from India post.
	 * 
	 * @param organizationId
	 * @param response
	 * @return
	 * @throws JSONException
	 */
	private JSONObject fetchBookingDetails(final String organizationId, final JSONObject response)
			throws JSONException {

		String responseCode = WorkflowConstants.SUCCESS;
		String responseMessage = null;

		LMDataAccessObject lmDataAccess = new LMDataAccessObject();

		try {
			String lStrSelectIndiaPostBooking = QueryHelper.getQueryByName(WorkflowConstants.QUERY_SELECT_BOOKING);
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(organizationId);
			List<HashMap<String, Object>> lDataList = lmDataAccess.fetchValues(lStrSelectIndiaPostBooking, lQueryParams);
			
			JSONArray dataList = new JSONArray();
			for (HashMap<String, Object> lData : lDataList) {
				JSONObject data = new JSONObject(lData);
				dataList.put(data);
			}
			
			if(CollectionUtils.isNotEmpty(lDataList)) {
				JSONArray bookingDetails = mapBookingDetails(dataList, WorkflowConstants.DB_CONTRACT_NUMBER, WorkflowConstants.DB_INVOICE_NUMBERS);
				for (int i = 0; i < bookingDetails.length(); i++) {
					JSONObject bookingData = bookingDetails.getJSONObject(i);
					JSONArray subBookingDetails = mapBookingDetails(bookingData.getJSONArray(WorkflowConstants.DB_INVOICE_NUMBERS), WorkflowConstants.DB_GEM_INVOICE_NO, WorkflowConstants.DB_TRACKING_DETAILS);
					bookingData.put(WorkflowConstants.DB_INVOICE_NUMBERS, subBookingDetails);
				}
				response.put(WorkflowConstants.DATA, bookingDetails);
			}else {
				responseCode = WorkflowConstants.FAILURE;
				responseMessage = WorkflowConstants.ERR_NO_DATA_AVAILABLE;
			}

		} catch (Exception e) {
			LOG.fatal("Exception in fetchBookingDetails :: ", e);
			responseCode = WorkflowConstants.FAILURE;
			responseMessage = WorkflowConstants.ERR_NO_DATA_AVAILABLE;
		} finally {
				lmDataAccess.setConnection(null);
		}
		
		return IndiaPostServiceHelperImpl.setResponseStatus(responseCode, responseMessage, response);
	}
	
	/**
	 * Method to restructure the data received from
	 * database to the desired JSON output
	 * 
	 * @param pDataList
	 * @param pBookingGroupId
	 * @param pListId
	 * @return
	 * @throws JSONException
	 */
	private JSONArray mapBookingDetails(final JSONArray pDataList, final String pBookingGroupId, final String pListId) throws JSONException {
		JSONObject bookingDetails = new JSONObject();
		JSONObject bookingObj = null;
		LinkedList<String> orderedIds = new LinkedList<>();
		for (int i = 0; i < pDataList.length(); i++) {
			JSONArray bookingList = null;
			JSONObject bookingData = pDataList.getJSONObject(i);
			String groupId = (String) bookingData.get(pBookingGroupId);
			bookingData.remove(pBookingGroupId);

			if (bookingDetails.has(groupId)) {
				JSONObject details = (JSONObject) bookingDetails.get(groupId);
				JSONArray arr = (JSONArray) details.get(pListId);
				arr.put(bookingData);
			} else {
				bookingObj = new JSONObject();
				bookingList = new JSONArray();
				bookingList.put(bookingData);
				bookingObj.put(pBookingGroupId, groupId);
				bookingObj.put(pListId, bookingList);
				bookingDetails.put(groupId, bookingObj);
				orderedIds.add(groupId);
			}
		}
		
		JSONArray bookingDetailsArr = new JSONArray();
		for (String id : orderedIds) {
			bookingDetailsArr.put((JSONObject) bookingDetails.get(id));
		}
		
		return bookingDetailsArr;
	}
	
	@Override
	public JSONObject trackArticle(final String articleNumber, final String pStatus, final boolean pUpdateFlag) throws JSONException {
		if (LOG.isDebugEnabled()) {
			LOG.debug("Entering in IndiaPostServiceImpl trackArticle : " + articleNumber);
		}
		
		JSONObject response = new JSONObject();
		try {
			String validationMessage = IndiaPostServiceHelperImpl.isTrackingIdValid(articleNumber);
			
			if(validationMessage.equals(WorkflowConstants.SUCCESS)) {
				response = retrieveArticleDetails(articleNumber, response, pStatus, pUpdateFlag);
			}else {
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, validationMessage, response);
			}
			
		} catch (Exception e) {
			LOG.fatal("Exception in trackArticle :: ", e);
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, WorkflowConstants.ERR_FAILURE, response);
		}

		if (LOG.isDebugEnabled()) {
			LOG.debug("Leaving IndiaPostServiceImpl trackArticle :: lResponse :: " + response);
		}
		return response;
	}
	
	/**
	 * Method to create request from input parameters - articleNumber and create response based on data
	 * received from India post.
	 * 
	 * @param articleNumber
	 * @param response
	 * @return
	 * @throws JSONException
	 */
	private JSONObject retrieveArticleDetails(final String articleNumber, final JSONObject response, final String pStatus, final boolean pUpdateFlag)
			throws JSONException {

		String responseCode = WorkflowConstants.SUCCESS;
		String responseMessage = null;

		JSONObject requestJson = new JSONObject();
		requestJson.put(WorkflowConstants.MH_INPUT_PARAM_INTERFACE, WorkflowConstants.MH_INDIAPOST_ARTICLE_TRACKING);
		requestJson.put(CaseFormat.LOWER_CAMEL.to(CaseFormat.UPPER_CAMEL, WorkflowConstants.ARTICLE_NUMBER.toLowerCase(Locale.getDefault())), articleNumber);

		Map<String, Object> responseMap = IndiaPostServiceHelperImpl.retrieveClientResponse(requestJson, responseCode, responseMessage);
		JSONArray trackingDetailsArray = null;
		JSONObject trackingDetailsResponse = null;
		JSONObject trackingDetailResponse = null;
		if(null != responseMap) {
			JSONObject responseJsonObject = responseMap.containsKey(WorkflowConstants.RESPONSE) ? (JSONObject) responseMap.get(WorkflowConstants.RESPONSE) : null;
			responseCode = responseMap.containsKey(WorkflowConstants.RESPONSE_CODE) ? (String) responseMap.get(WorkflowConstants.RESPONSE_CODE) : responseCode;
			responseMessage = responseMap.containsKey(WorkflowConstants.RESPONSE_MESSAGE) ? (String) responseMap.get(WorkflowConstants.RESPONSE_MESSAGE) : responseMessage;
			
			if(null != responseJsonObject && responseJsonObject.has(WorkflowConstants.CONSIGNMENT_TRACKING_DETAILS) && null != (JSONObject) responseJsonObject.get(WorkflowConstants.CONSIGNMENT_TRACKING_DETAILS)) {
				JSONObject consignmenTrackingDetails = (JSONObject) responseJsonObject.get(WorkflowConstants.CONSIGNMENT_TRACKING_DETAILS);
				if(consignmenTrackingDetails.has(WorkflowConstants.DT_DETAILS)) {
					trackingDetailsArray = consignmenTrackingDetails.has(WorkflowConstants.DT_DETAILS) ? consignmenTrackingDetails.optJSONArray(WorkflowConstants.DT_DETAILS) : null;
				}if(trackingDetailsArray==null) {
					trackingDetailResponse = consignmenTrackingDetails.has(WorkflowConstants.DT_DETAILS) ? consignmenTrackingDetails.optJSONObject(WorkflowConstants.DT_DETAILS) : null;
				}
				if(consignmenTrackingDetails.has(WorkflowConstants.DT_RESPONSE)) {
					trackingDetailsResponse = consignmenTrackingDetails.has(WorkflowConstants.DT_RESPONSE) ? consignmenTrackingDetails.getJSONObject(WorkflowConstants.DT_RESPONSE) : null;
				}
			}
		}
		JSONArray articleDataArray = new JSONArray();
		if (null != trackingDetailsArray && trackingDetailsArray.length() > 0) {
			for (int i = 0; i < trackingDetailsArray.length(); i++) {
				JSONObject articleDetails = trackingDetailsArray.getJSONObject(i);
				Iterator<String> keys = articleDetails.keys();
				JSONObject articleData = new JSONObject();
				while (keys.hasNext()) {
					String key = keys.next();
					String value = articleDetails.getString(key);
					articleData.put(CaseFormat.UPPER_CAMEL.to(CaseFormat.LOWER_CAMEL, key), value);
				}
				articleDataArray.put(articleData);
			}
			response.put(WorkflowConstants.DATA, articleDataArray);
			response.put(WorkflowConstants.RESPONSE_STATUS, trackingDetailsResponse);
		}else if(null != trackingDetailResponse){
			Iterator<String> keys = trackingDetailResponse.keys();
			JSONObject articleData = new JSONObject();
			while (keys.hasNext()) {
				String key = keys.next();
				String value = trackingDetailResponse.getString(key);
				articleData.put(CaseFormat.UPPER_CAMEL.to(CaseFormat.LOWER_CAMEL, key), value);
			}
			articleDataArray.put(articleData);
			response.put(WorkflowConstants.DATA, articleDataArray);
			response.put(WorkflowConstants.RESPONSE_STATUS, trackingDetailsResponse);
		}else if(null != trackingDetailsResponse){
			response.put(WorkflowConstants.RESPONSE_STATUS, trackingDetailsResponse);
		}else {
			responseCode = WorkflowConstants.FAILURE;
			responseMessage = WorkflowConstants.ERR_NO_DATA_AVAILABLE;
		}
		
		if(pUpdateFlag && response.has(WorkflowConstants.DATA) && StringUtils.isBlank(pStatus)) {
			int updateStatus = updateIndiaPostData(articleNumber, WorkflowConstants.IN_PROGRESS, WorkflowConstants.QUERY_UPDATE_STATUS);
			if (LOG.isDebugEnabled()) {
				LOG.debug("Workflow update status for "+ articleNumber +" :: "+updateStatus);
			}
		}

		return IndiaPostServiceHelperImpl.setResponseStatus(responseCode, responseMessage, response);
	}
	
	@Override
	public JSONObject cancelBooking(final String articleNumber, final boolean pUpdateBypassed) throws JSONException {
		if (LOG.isDebugEnabled()) {
			LOG.debug("Entering in IndiaPostServiceImpl cancelBooking : " + articleNumber);
		}
		
		JSONObject response = new JSONObject();
		try {
			String validationMessage = IndiaPostServiceHelperImpl.isTrackingIdValid(articleNumber);
			
			if(validationMessage.equals(WorkflowConstants.SUCCESS)) {
				response = cancelArticleBooking(articleNumber, response, pUpdateBypassed);
			}else {
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, validationMessage, response);
			}
			
		} catch (Exception e) {
			LOG.fatal("Exception in cancelBooking :: ", e);
			response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, WorkflowConstants.ERR_FAILURE, response);
		}

		if (LOG.isDebugEnabled()) {
			LOG.debug("Leaving IndiaPostServiceImpl cancelBooking :: lResponse :: " + response);
		}
		return response;
	}
	
	/**
	 * Method to create request from input parameters - articleNumber.
	 * 
	 * @param articleNumber
	 * @param response
	 * @return
	 * @throws JSONException
	 */
	private JSONObject cancelArticleBooking(final String articleNumber, final JSONObject response, final boolean pUpdateBypassed)
			throws JSONException {

		String responseCode = WorkflowConstants.SUCCESS;
		String responseMessage = null;

		JSONObject requestJson = new JSONObject();
		requestJson.put(WorkflowConstants.MH_INPUT_PARAM_INTERFACE, WorkflowConstants.MH_INDIAPOST_CANCELLATION);
		requestJson.put(WorkflowConstants.ARTICLE_ID.toLowerCase(Locale.getDefault()), articleNumber);

		Map<String, Object> responseMap = IndiaPostServiceHelperImpl.retrieveClientResponse(requestJson, responseCode, responseMessage);
		JSONObject responseObject = null;
		if(null != responseMap) {
			responseObject = responseMap.containsKey(WorkflowConstants.RESPONSE) ? (JSONObject) responseMap.get(WorkflowConstants.RESPONSE) : null;
			responseCode = responseMap.containsKey(WorkflowConstants.RESPONSE_CODE) ? (String) responseMap.get(WorkflowConstants.RESPONSE_CODE) : responseCode;
			responseMessage = responseMap.containsKey(WorkflowConstants.RESPONSE_MESSAGE) ? (String) responseMap.get(WorkflowConstants.RESPONSE_MESSAGE) : responseMessage;
		}
		
		int updateStatus = 0;
		if (!pUpdateBypassed && null != responseObject && responseObject.has(WorkflowConstants.RESULT) && responseObject.getString(WorkflowConstants.RESULT).equalsIgnoreCase("Request Cancelled Successfull")) {
			updateStatus = cancelArticleBooking(articleNumber);
		}
		if(updateStatus > 0 || pUpdateBypassed) {
			response.put(WorkflowConstants.DATA, responseObject.get(WorkflowConstants.RESULT));
		}else {
			responseCode = WorkflowConstants.FAILURE;
			responseMessage = WorkflowConstants.ERR_CANCEL_UNSUCCESSFUL;
		}

		return IndiaPostServiceHelperImpl.setResponseStatus(responseCode, responseMessage, response);
	}
	
	/**
	 * Method to update the database for the particular 
	 * articleNumber post cancellation of booking.
	 *  
	 * @param articleNumber
	 * @return
	 */
	private int cancelArticleBooking(final String articleNumber) {

		LMDataAccessObject lmDataAccess = new LMDataAccessObject();
		int updateStatus = 0;
		try {
			String lStrUpdateIndiaPostBooking = QueryHelper.getQueryByName(WorkflowConstants.QUERY_CANCEL_BOOKING);
			List<Object> lQueryParams = new ArrayList<>();
			lQueryParams.add(WorkflowConstants.CANCELLED);
			lQueryParams.add(IndiaPostServiceHelperImpl.getCurrentDate());
			lQueryParams.add(WorkflowConstants.USER);
			lQueryParams.add(IndiaPostServiceHelperImpl.getCurrentDate());
			lQueryParams.add(articleNumber);
			updateStatus = lmDataAccess.executeUpdate(lStrUpdateIndiaPostBooking, lQueryParams);
		} catch (Exception e) {
			LOG.fatal("Exception in cancelArticleBooking :: ", e);
		} finally {
				lmDataAccess.setConnection(null);
		}
		return updateStatus;
	}
	
	@Override
	public JSONObject downloadLabel(final String request) throws JSONException {
		if (LOG.isDebugEnabled()) {
			LOG.debug("Entering in IndiaPostServiceImpl downloadLabel : " + request);
		}
		
		JSONObject response = new JSONObject();
		try {
			JSONObject labelInput = new JSONObject(request);
			String validationMessage = IndiaPostServiceHelperImpl.isLabelDataValid(labelInput);
			
			if(WorkflowConstants.SUCCESS.equals(validationMessage)) {
				response = submitLabelData(labelInput);
			}else {
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, validationMessage, response);
			}
			
		} catch (Exception e) {
			LOG.fatal("Exception in downloadLabel :: ", e);
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, WorkflowConstants.ERR_FAILURE, response);
		}
		
		if (LOG.isDebugEnabled()) {
			LOG.debug("Leaving IndiaPostServiceImpl downloadLabel :: lResponse :: " + response);
		}
		return response;
	}
	
	/**
	 * Method to create request from input parameters, label details 
	 * and create response based on data received from India post.
	 * 
	 * @param labelInput
	 * @return
	 * @throws JSONException
	 */
	public JSONObject submitLabelData(final JSONObject labelInput) throws JSONException {
		JSONObject response = new JSONObject();
		String responseCode = WorkflowConstants.FAILURE;
		String responseMessage = null;
	
		JSONObject requestJson = mapLabelData(labelInput);
		requestJson.put(WorkflowConstants.MH_INPUT_PARAM_INTERFACE, WorkflowConstants.MH_INDIAPOST_LABEL);
		
		Map<String, Object> responseMap = IndiaPostServiceHelperImpl.retrieveClientResponse(requestJson, responseCode, responseMessage);
		
		JSONArray responseJsonArray = null;
		if(null != responseMap) {
			responseJsonArray = responseMap.containsKey(WorkflowConstants.RESPONSE) ? (JSONArray) responseMap.get(WorkflowConstants.RESPONSE) : responseJsonArray;
			responseCode = responseMap.containsKey(WorkflowConstants.RESPONSE_CODE) ? (String) responseMap.get(WorkflowConstants.RESPONSE_CODE) : responseCode;
			responseMessage = responseMap.containsKey(WorkflowConstants.RESPONSE_MESSAGE) ? (String) responseMap.get(WorkflowConstants.RESPONSE_MESSAGE) : responseMessage;
		}
		
		if (null != responseJsonArray && responseJsonArray.length() > 0) {
			JSONArray labelDataArray = new JSONArray();
			for (int i = 0; i < responseJsonArray.length(); i++) {
				JSONObject labelDetails = responseJsonArray.getJSONObject(i);
				Iterator<String> keys = labelDetails.keys();
				JSONObject labelData = new JSONObject();
				while (keys.hasNext()) {
					String key = keys.next();
					String value = labelDetails.getString(key);
					labelData.put(key, value);
				}
				labelDataArray.put(labelData);
				String articleNumber = CaseFormat.LOWER_CAMEL.to(CaseFormat.UPPER_CAMEL, WorkflowConstants.ARTICLE_NUMBER);
				if(labelData.has(articleNumber) && labelData.has(WorkflowConstants.URL)) {
					int updateStatus = updateIndiaPostData(labelData.getString(articleNumber), labelData.getString(WorkflowConstants.URL), WorkflowConstants.QUERY_UPDATE_LABEL);
					if (LOG.isDebugEnabled()) {
						LOG.debug("Label update status for "+ labelData.getString(articleNumber) +" :: "+updateStatus);
					}
				}
			}
			response.put(WorkflowConstants.DATA, labelDataArray);
			
		}else {
			responseCode = WorkflowConstants.FAILURE;
			responseMessage = WorkflowConstants.ERR_NO_DATA_AVAILABLE;
		}

		response = IndiaPostServiceHelperImpl.setResponseStatus(responseCode, responseMessage, response);
		return response;
	}
	
	/**
	 * Method to map the input received post validation to the expected client request type input
	 * 
	 * @param labelInput
	 * @return
	 * @throws JSONException
	 */
	private JSONObject mapLabelData(final JSONObject labelInput) throws JSONException {
		JSONObject labelData = new JSONObject();
		
		if(null != labelInput) {
			String articleNumber = labelInput.optString(WorkflowConstants.ARTICLE_NUMBER, WorkflowConstants.EMPTY_STRING).trim();
			String service = labelInput.optString(WorkflowConstants.SERVICE, WorkflowConstants.SP).trim();
			String senderName = labelInput.optString(WorkflowConstants.SENDER_NAME, WorkflowConstants.EMPTY_STRING).trim();
			String senderAddrsLine1 = labelInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE1, WorkflowConstants.EMPTY_STRING).trim();
			String senderAddrsLine2 = labelInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE2, WorkflowConstants.EMPTY_STRING).trim();
			String senderAddrsLine3 = labelInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE3, WorkflowConstants.EMPTY_STRING).trim();
			String senderCity = labelInput.optString(WorkflowConstants.SENDER_CITY, WorkflowConstants.EMPTY_STRING).trim();
			int senderPincode = labelInput.optInt(WorkflowConstants.SENDER_PINCODE);
			String senderMobile = labelInput.optString(WorkflowConstants.SENDER_MOBILE, WorkflowConstants.EMPTY_STRING).trim();
			String nameOfReceipient = labelInput.optString(WorkflowConstants.NAME_OF_RECEIPIENT, WorkflowConstants.EMPTY_STRING).trim();
			String rcpntAddrsLine1 = labelInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LINE1, WorkflowConstants.EMPTY_STRING).trim();
			String receipientAddressLine2 = labelInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LINE2, WorkflowConstants.EMPTY_STRING).trim();
			String receipientAddressLine3 = labelInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LINE3, WorkflowConstants.EMPTY_STRING).trim();
			String receipcientCity = labelInput.optString(WorkflowConstants.RECEIPCIENT_CITY,WorkflowConstants.EMPTY_STRING).trim();
			String receipientState = labelInput.optString(WorkflowConstants.RECEIPIENT_STATE,WorkflowConstants.EMPTY_STRING).trim();
			String receipientCountry = labelInput.optString(WorkflowConstants.RECEIPIENT_COUNTRY,WorkflowConstants.EMPTY_STRING).trim();
			String receipientMobile = labelInput.optString(WorkflowConstants.RECEIPIENT_MOBILE,WorkflowConstants.EMPTY_STRING).trim();
			int receipientPincode = labelInput.optInt(WorkflowConstants.RECEIPIENT_PINCODE);
			String customerId = labelInput.optString(WorkflowConstants.CUSTOMER_ID.toLowerCase(Locale.getDefault()), WorkflowConstants.EMPTY_STRING).trim();
			String weight = labelInput.optString(WorkflowConstants.WEIGHT, WorkflowConstants.EMPTY_STRING).trim();
			String length = labelInput.optString(WorkflowConstants.LENGTH, WorkflowConstants.EMPTY_STRING).trim();
			String breadth = labelInput.optString(WorkflowConstants.BREADTH, WorkflowConstants.EMPTY_STRING).trim();
			String height = labelInput.optString(WorkflowConstants.HEIGHT, WorkflowConstants.EMPTY_STRING).trim();
			
			
			labelData.put(WorkflowConstants.ARTICLE_NUMBER, articleNumber);
			labelData.put(WorkflowConstants.SERVICE, service);
			labelData.put(WorkflowConstants.SENDER_NAME, senderName);
			labelData.put(WorkflowConstants.SENDER_ADDRESS_LINE1, senderAddrsLine1);
			labelData.put(WorkflowConstants.SENDER_ADDRESS_LINE2, senderAddrsLine2);
			labelData.put(WorkflowConstants.SENDER_ADDRESS_LINE3, senderAddrsLine3);
			labelData.put(WorkflowConstants.SENDER_CITY, senderCity);
			labelData.put(WorkflowConstants.SENDER_PINCODE, senderPincode);
			labelData.put(WorkflowConstants.SENDER_MOBILE, senderMobile);
			labelData.put(WorkflowConstants.NAME_OF_RECEIPIENT, nameOfReceipient);
			labelData.put(WorkflowConstants.RECEIPIENT_ADDRESS_LINE1, rcpntAddrsLine1);
			labelData.put(WorkflowConstants.RECEIPIENT_ADDRESS_LINE2, receipientAddressLine2);
			labelData.put(WorkflowConstants.RECEIPIENT_ADDRESS_LINE3, receipientAddressLine3);
			labelData.put(WorkflowConstants.RECEIPCIENT_CITY, receipcientCity);
			labelData.put(WorkflowConstants.RECEIPIENT_STATE, receipientState);
			labelData.put(WorkflowConstants.RECEIPIENT_PINCODE, receipientPincode);
			labelData.put(WorkflowConstants.RECEIPIENT_COUNTRY, receipientCountry);
			labelData.put(WorkflowConstants.RECEIPIENT_MOBILE, receipientMobile);
			labelData.put(WorkflowConstants.WEIGHT.toLowerCase(Locale.getDefault()), weight);
			labelData.put(WorkflowConstants.LENGTH.toLowerCase(Locale.getDefault()), length);
			labelData.put(WorkflowConstants.BREADTH.toLowerCase(Locale.getDefault()), breadth);
			labelData.put(WorkflowConstants.HEIGHT.toLowerCase(Locale.getDefault()), height);
			labelData.put(WorkflowConstants.CUSTOMER_ID.toLowerCase(Locale.getDefault()), customerId);
			
		}
		return labelData;
	}
	
	/**
	 * Method to update the database for the particular articleNumber
	 * with label link post generation of label. 
	 * 
	 * @param articleNumber
	 * @param labelUrl
	 * @return
	 */
	private int updateIndiaPostData(final String articleNumber, final String value, final String query) {

		LMDataAccessObject lmDataAccess = new LMDataAccessObject();
		int updateStatus = 0;
		try {
			String lStrUpdateIndiaPostBooking = QueryHelper.getQueryByName(query);
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(value);
			lQueryParams.add(articleNumber);
			updateStatus = lmDataAccess.executeUpdate(lStrUpdateIndiaPostBooking, lQueryParams);
		} catch (Exception e) {
			LOG.fatal("Exception in updateLabelData :: ", e);
		} finally {
				lmDataAccess.setConnection(null);
		}
		return updateStatus;
	}
}