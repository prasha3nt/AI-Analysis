/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.apache.commons.collections.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.google.common.base.CaseFormat;
import com.idal.gem.interfaces.IIndiaPostService;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.TransactionManager;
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
	private static final Logger logger = LogManager.getLogger();

	@Override
	public JSONObject searchPincode(String request) throws JSONException {
		logger.debug("Entering in IndiaPostServiceImpl searchPincode : " + request);
		
		JSONObject response = new JSONObject();
		try {
			JSONObject inputJson = new JSONObject(request);
			String sourcePincode = inputJson.optString(WorkflowConstants.SOURCE_PINCODE, WorkflowConstants.EMPTY_STRING).trim();
			String destinationPincode = inputJson.optString(WorkflowConstants.DESTINATION_PINCODE, WorkflowConstants.EMPTY_STRING).trim();
			String validationMessage = IndiaPostServiceHelperImpl.isPincodeValid(sourcePincode, destinationPincode);
			
			if(validationMessage.equals(WorkflowConstants.SUCCESS)) {
				response = retrievePincodeData(sourcePincode, WorkflowConstants.SOURCE_PINCODES, response);
				if(response.get(WorkflowConstants.RESPONSE_CODE).equals(WorkflowConstants.SUCCESS)) {
					response = retrievePincodeData(destinationPincode, WorkflowConstants.DESTINATION_PINCODES, response);
				}
			}else {
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, validationMessage, response);
			}
			
		} catch (Exception e) {
			logger.error("Exception in searchPincode :: ", e);
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, WorkflowConstants.ERR_FAILURE, response);
		}

		logger.debug("Leaving IndiaPostServiceImpl searchPincode :: lResponse :: " + response);
		return response;
	}
	
	/**
	 * Method to create request from input parameters - pincodes and
	 * create response data from the client response received from India Post through MH systems.
	 * 
	 * @param pincode
	 * @param pincodeType
	 * @param response
	 * @return
	 * @throws JSONException
	 */
	private JSONObject retrievePincodeData(String pincode, String pincodeType, JSONObject response)
			throws JSONException {

		String responseCode = WorkflowConstants.SUCCESS;
		String responseMessage = null;

		JSONObject requestJson = new JSONObject();
		requestJson.put(WorkflowConstants.MH_INPUT_PARAM_INTERFACE, WorkflowConstants.MH_INDIAPOST_PINCODE_SEARCH);
		requestJson.put(WorkflowConstants.MH_INPUT_PARAM_INPUT_PINCODE, pincode);

		Map<String, Object> responseMap = IndiaPostServiceHelperImpl.retrieveClientResponse(requestJson, responseCode, responseMessage);
		JSONArray responseJsonArray = null;
		if(null != responseMap) {
			responseJsonArray = responseMap.containsKey(WorkflowConstants.RESPONSE) ? (JSONArray) responseMap.get(WorkflowConstants.RESPONSE) : null;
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

		response = IndiaPostServiceHelperImpl.setResponseStatus(responseCode, responseMessage, response);
		return response;
	}
	
	@Override
	public JSONObject retrieveTariff(String request) throws JSONException {
		logger.debug("Entering in IndiaPostServiceImpl retrieveTariff : " + request);
		
		JSONObject response = new JSONObject();
		try {
			JSONArray tariffInputJsonArr = new JSONArray(request);
			String validationMessage = IndiaPostServiceHelperImpl.isTariffDataValid(tariffInputJsonArr);
			
			if(validationMessage.equals(WorkflowConstants.SUCCESS)) {
				response = retrieveTariffData(tariffInputJsonArr);
			}else {
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, validationMessage, response);
			}
			
		} catch (Exception e) {
			logger.error("Exception in retrieveTariff :: ", e);
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, WorkflowConstants.ERR_FAILURE, response);
		}

		logger.debug("Leaving IndiaPostServiceImpl retrieveTariff :: lResponse :: " + response);
		return response;
	}
	
	/**
	 * Method to create request from input parameters - pincodes and dimension details and create response data for the tariff details 
	 * received from the client response from India Post.
	 * 
	 * @param tariffInputJsonArr
	 * @return
	 * @throws JSONException
	 */
	private JSONObject retrieveTariffData(JSONArray tariffInputJsonArr) throws JSONException {

		JSONObject response = new JSONObject();
		String responseCode = WorkflowConstants.SUCCESS;
		String responseMessage = null;

		JSONObject requestJson = new JSONObject();
		requestJson.put(WorkflowConstants.MH_INPUT_PARAM_INTERFACE, WorkflowConstants.MH_INDIAPOST_TARIFF);
		requestJson.put(WorkflowConstants.DATA, mapTariffData(tariffInputJsonArr));
		
		Map<String, Object> responseMap = IndiaPostServiceHelperImpl.retrieveClientResponse(requestJson, responseCode, responseMessage);
		
		JSONArray responseJsonArray = null;
		if(null != responseMap) {
			responseJsonArray = responseMap.containsKey(WorkflowConstants.RESPONSE) ? (JSONArray) responseMap.get(WorkflowConstants.RESPONSE) : null;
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

		response = IndiaPostServiceHelperImpl.setResponseStatus(responseCode, responseMessage, response);
		return response;
	}
	
	/**
	 * Method to map the input received post validation to the expected client request type input for tariff
	 * 
	 * @param tariffInputJsonArr
	 * @return
	 * @throws JSONException
	 */
	private JSONArray mapTariffData(JSONArray tariffInputJsonArr) throws JSONException {
		JSONArray tariffJsonArr = null;
		if(null != tariffInputJsonArr && tariffInputJsonArr.length() > 0) {
			tariffJsonArr = new JSONArray();
			for(int i = 0; i < tariffInputJsonArr.length(); i++) {
				JSONObject tariffInput = tariffInputJsonArr.getJSONObject(i);
				JSONObject tariffData = new JSONObject();
				
				String service = tariffInput.optString(WorkflowConstants.SERVICE, WorkflowConstants.SERVICE_RP).trim();
				String sourcePincode = tariffInput.optString(WorkflowConstants.SOURCE_PINCODE, WorkflowConstants.EMPTY_STRING).trim();
				String destinationPincode = tariffInput.optString(WorkflowConstants.DESTINATION_PINCODE, WorkflowConstants.EMPTY_STRING).trim();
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
				tariffData.put(WorkflowConstants.DESTINATION_PIN, destinationPincode);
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
	public JSONObject bookParcel(String request) throws JSONException {
		logger.debug("Entering in IndiaPostServiceImpl bookParcel : " + request);
		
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
		} catch (Exception e) {
			logger.error("Exception in bookParcel :: ", e);
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, WorkflowConstants.ERR_FAILURE, response);
		}

		logger.debug("Leaving IndiaPostServiceImpl bookParcel :: lResponse :: " + response);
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
	public JSONObject submitBookingDetails(JSONObject bookingInput) throws JSONException {

		JSONObject response = new JSONObject();
		String responseCode = WorkflowConstants.SUCCESS;
		String responseMessage = null;

		String bookingType = bookingInput.optString(WorkflowConstants.BOOKING_TYPE);
		
		JSONObject requestJson = new JSONObject();
		String interfaceName = null;
		if (bookingType.equals(WorkflowConstants.DROP)) {
			interfaceName = WorkflowConstants.MH_INDIAPOST_BOOKING_DROP;
		} else {
			interfaceName = WorkflowConstants.MH_INDIAPOST_BOOKING_PICKUP;
		}
		
		requestJson.put(WorkflowConstants.MH_INPUT_PARAM_INTERFACE, interfaceName);
		requestJson.put(WorkflowConstants.DATA, mapBookingData(bookingType, bookingInput));
		
		Map<String, Object> responseMap = IndiaPostServiceHelperImpl.retrieveClientResponse(requestJson, responseCode, responseMessage);
		
		JSONArray responseJsonArray = null;
		if(null != responseMap) {
			responseJsonArray = responseMap.containsKey(WorkflowConstants.RESPONSE) ? (JSONArray) responseMap.get(WorkflowConstants.RESPONSE) : null;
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
			
			boolean isBookingInputRequired = bookingInput.optBoolean(WorkflowConstants.IS_BOOKING_INPUT_REQUIRED);
			if(isBookingInputRequired) {
				response.put(WorkflowConstants.INPUT_DATA, requestJson.get(WorkflowConstants.DATA));
			}
		}else {
			responseCode = WorkflowConstants.FAILURE;
			responseMessage = WorkflowConstants.ERR_BOOKING_UNSUCCESSFUL;
		}

		response = IndiaPostServiceHelperImpl.setResponseStatus(responseCode, responseMessage, response);
		return response;
	}
	
	/**
	 * Method to map the input received post validation to the expected client request type input
	 * 
	 * @param bookingType
	 * @param bookingInput
	 * @return
	 * @throws JSONException
	 */
	private JSONArray mapBookingData(String bookingType, JSONObject bookingInput) throws JSONException {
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
					String senderAddressLine1 = bookingInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE1, WorkflowConstants.EMPTY_STRING).trim();
					String senderAddressLine2 = bookingInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE2, WorkflowConstants.EMPTY_STRING).trim();
					String senderAddressLine3 = bookingInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE3, WorkflowConstants.EMPTY_STRING).trim();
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
					
					bookingData.put(WorkflowConstants.ARTICLE_TYPE.toLowerCase(), articleType);
					bookingData.put(WorkflowConstants.IDENTIFIER.toLowerCase(), identifier);
					bookingData.put(WorkflowConstants.ARTICLE_LENGTH.toLowerCase(), articleLength);
					bookingData.put(WorkflowConstants.ARTICLE_WIDTH.toLowerCase(), articleWidth);
					bookingData.put(WorkflowConstants.ARTICLE_HEIGHT.toLowerCase(), articleHeight);
					bookingData.put(WorkflowConstants.ARTICLE_WEIGHT.toLowerCase(), articleWeight);
					bookingData.put(WorkflowConstants.CODVALUE.toLowerCase(), codValue);
					bookingData.put(WorkflowConstants.INSURANCE_VALUE.toLowerCase(), insuranceValue);
					bookingData.put(WorkflowConstants.PROOF_OF_DELIVERY_FLAG.toLowerCase(), proofOfDeliveryFlag);
					bookingData.put(WorkflowConstants.CUSTOMER_ID.toLowerCase(), customerId);
					bookingData.put(WorkflowConstants.CONTRACT_NUMBER.toLowerCase(), contractNumber);
					bookingData.put(WorkflowConstants.SENDER_NAME.toLowerCase(), senderName);
					bookingData.put(WorkflowConstants.SENDER_ADDRESS_LINE1.toLowerCase(), senderAddressLine1);
					bookingData.put(WorkflowConstants.SENDER_ADDRESS_LINE2.toLowerCase(), senderAddressLine2);
					bookingData.put(WorkflowConstants.SENDER_ADDRESS_LINE3.toLowerCase(), senderAddressLine3);
					bookingData.put(WorkflowConstants.SENDER_CITY.toLowerCase(), senderCity);
					bookingData.put(WorkflowConstants.SENDER_PINCODE.toLowerCase(), senderPincode);
					bookingData.put(WorkflowConstants.SENDER_COUNTRY.toLowerCase(), senderCountry);
					bookingData.put(WorkflowConstants.SENDER_EMAIL.toLowerCase(), senderEmail);
					bookingData.put(WorkflowConstants.SENDER_MOBILE.toLowerCase(), senderMobile);
					bookingData.put(WorkflowConstants.SENDER_ADDRESS_LAT.toLowerCase(), senderAddressLat);
					bookingData.put(WorkflowConstants.SENDER_ADDRESS_LONG.toLowerCase(), senderAddressLong);
					bookingData.put(WorkflowConstants.NAME_OF_RECEIPIENT.toLowerCase(), nameOfReceipient);
					bookingData.put(WorkflowConstants.RECEIPIENT_ADDRESS_LINE1.toLowerCase(), receipientAddressLine1);
					bookingData.put(WorkflowConstants.RECEIPIENT_ADDRESS_LINE2.toLowerCase(), receipientAddressLine2);
					bookingData.put(WorkflowConstants.RECEIPIENT_ADDRESS_LINE3.toLowerCase(), receipientAddressLine3);
					bookingData.put(WorkflowConstants.RECEIPIENT_CITY.toLowerCase(), receipientCity);
					bookingData.put(WorkflowConstants.RECEIPIENT_PINCODE.toLowerCase(), receipientPincode);
					bookingData.put(WorkflowConstants.RECEIPIENT_COUNTRY.toLowerCase(), receipientCountry);
					bookingData.put(WorkflowConstants.RECEIPIENT_EMAIL.toLowerCase(), receipientEmail);
					bookingData.put(WorkflowConstants.RECEIPIENT_MOBILE.toLowerCase(), receipientMobile);
					bookingData.put(WorkflowConstants.OFC_FACILITY_ID.toLowerCase(), ofcFacilityId);
					bookingData.put(WorkflowConstants.REF_ID.toLowerCase(), refId);
					
					if (bookingType.equals(WorkflowConstants.PICKUP)) {
						String receipientAddressLat = bookingInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LAT, WorkflowConstants.EMPTY_STRING).trim();
						String receipientAddressLong = bookingInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LONG, WorkflowConstants.EMPTY_STRING).trim();
						String pickUpName = bookingInput.optString(WorkflowConstants.PICKUP_NAME, WorkflowConstants.EMPTY_STRING).trim();
						String pickUpAddressLine1 = bookingInput.optString(WorkflowConstants.PICKUP_ADDRESS_LINE1, WorkflowConstants.EMPTY_STRING).trim();
						String pickUpAddressLine2 = bookingInput.optString(WorkflowConstants.PICKUP_ADDRESS_LINE2, WorkflowConstants.EMPTY_STRING).trim();
						String pickUpAddressLine3 = bookingInput.optString(WorkflowConstants.PICKUP_ADDRESS_LINE3, WorkflowConstants.EMPTY_STRING).trim();
						int pickUpPincode = bookingInput.optInt(WorkflowConstants.PICKUP_PINCODE);
						String pickUpCity = bookingInput.optString(WorkflowConstants.PICKUP_CITY,WorkflowConstants.EMPTY_STRING).trim();
						String pickUpCountry = bookingInput.optString(WorkflowConstants.PICKUP_COUNTRY,WorkflowConstants.EMPTY_STRING).trim();
						String pickUpAddressEmail = bookingInput.optString(WorkflowConstants.PICKUP_ADDRESS_EMAIL,WorkflowConstants.EMPTY_STRING).trim();
						String pickUpAddressMobile = bookingInput.optString(WorkflowConstants.PICKUP_ADDRESS_MOBILE,WorkflowConstants.EMPTY_STRING).trim();
						
						bookingData.put(WorkflowConstants.RECEIPIENT_ADDRESS_LAT.toLowerCase(), receipientAddressLat);
						bookingData.put(WorkflowConstants.RECEIPIENT_ADDRESS_LONG.toLowerCase(), receipientAddressLong);
						bookingData.put(WorkflowConstants.PICKUP_NAME.toLowerCase(), pickUpName);
						bookingData.put(WorkflowConstants.PICKUP_ADDRESS_LINE1.toLowerCase(), pickUpAddressLine1);
						bookingData.put(WorkflowConstants.PICKUP_ADDRESS_LINE2.toLowerCase(), pickUpAddressLine2);
						bookingData.put(WorkflowConstants.PICKUP_ADDRESS_LINE3.toLowerCase(), pickUpAddressLine3);
						bookingData.put(WorkflowConstants.PICKUP_PINCODE.toLowerCase(), pickUpPincode);
						bookingData.put(WorkflowConstants.PICKUP_CITY.toLowerCase(), pickUpCity);
						bookingData.put(WorkflowConstants.PICKUP_COUNTRY.toLowerCase(), pickUpCountry);
						bookingData.put(WorkflowConstants.PICKUP_ADDRESS_EMAIL.toLowerCase(), pickUpAddressEmail);
						bookingData.put(WorkflowConstants.PICKUP_ADDRESS_MOBILE.toLowerCase(), pickUpAddressMobile);
					}
					bookingJsonArr.put(bookingData);
				}
			}
		}
		return bookingJsonArr;
	}

	@Override
	public JSONObject fetchDetails(String organizationId) throws JSONException {
		logger.debug("Entering in IndiaPostServiceImpl organizationId : " + organizationId);
		
		JSONObject response = new JSONObject();
		try {
			String validationMessage = IndiaPostServiceHelperImpl.isOrganizationIdValid(organizationId);
			
			if(validationMessage.equals(WorkflowConstants.SUCCESS)) {
				response = fetchBookingDetails(organizationId, response);
			}else {
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, validationMessage, response);
			}
			
		} catch (Exception e) {
			logger.error("Exception in organizationId :: ", e);
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, WorkflowConstants.ERR_FAILURE, response);
		}

		logger.debug("Leaving IndiaPostServiceImpl organizationId :: lResponse :: " + response);
		return response;
	}
	
	/**
	 * Method to create request from input parameters - organizationId and create response based on data
	 * received from India post.
	 * 
	 * @param organizationId
	 * @param response
	 * @return
	 * @throws JSONException
	 */
	private JSONObject fetchBookingDetails(String organizationId, JSONObject response)
			throws JSONException {

		String responseCode = WorkflowConstants.SUCCESS;
		String responseMessage = null;

		TransactionManager lTransactionmanager = new TransactionManager();
		Connection lConnection = null;
		ServiceUtil lServiceUtil = ServiceUtil.getInstance();
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();

		try {
			lTransactionmanager.begin();
			lConnection = lServiceUtil.getConnection();
			String lStrUpdateIndiaPostBooking = QueryHelper.getQueryByName(WorkflowConstants.QUERY_SELECT_BOOKING);
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(organizationId);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lStrUpdateIndiaPostBooking, lQueryParams);
			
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
			logger.fatal("Exception in fetchBookingDetails :: ", e);
			responseCode = WorkflowConstants.FAILURE;
			responseMessage = WorkflowConstants.ERR_CANCEL_UNSUCCESSFUL;
		} finally {
			try {
				lTransactionmanager.rollback();
			} catch (Exception e) {
				logger.fatal("Unable to rollback connection in finally block of fetchBookingDetails :: ", e);
			}
			if (lConnection != null) {
				try {
					lConnection.close();
					lmDataAccessObject.setConnection(null);
					lConnection = null;
				} catch (SQLException e) {
					logger.fatal("Unable to close connection of fetchBookingDetails :: " + e.getMessage());
				}
			}
		}
		
		response = IndiaPostServiceHelperImpl.setResponseStatus(responseCode, responseMessage, response);
		return response;
	}
	
	/**
	 * Method to restructure the data received from database to the desired JSON output
	 * 
	 * @param lDataList
	 * @param bookingGroupId
	 * @param listId
	 * @return
	 * @throws JSONException
	 */
	@SuppressWarnings("unchecked")
	private JSONArray mapBookingDetails(JSONArray lDataList, String bookingGroupId, String listId) throws JSONException {
		JSONObject bookingDetailsData = new JSONObject();
		JSONObject bookingDetails = null;
		for (int i = 0; i < lDataList.length(); i++) {
			JSONArray bookingList = null;
			JSONObject bookingData = lDataList.getJSONObject(i);
			String groupId = (String) bookingData.get(bookingGroupId);
			bookingData.remove(bookingGroupId);

			if (bookingDetailsData.has(groupId)) {
				JSONObject details = (JSONObject) bookingDetailsData.get(groupId);
				JSONArray arr = (JSONArray) details.get(listId);
				arr.put(bookingData);
			} else {
				bookingDetails = new JSONObject();
				bookingList = new JSONArray();
				bookingList.put(bookingData);
				bookingDetails.put(bookingGroupId, groupId);
				bookingDetails.put(listId, bookingList);
				bookingDetailsData.put(groupId, bookingDetails);
			}
		}
		
		JSONArray bookingDetailsArr = new JSONArray();
		Iterator<String> keys = bookingDetailsData.keys();
		while (keys.hasNext()) {
			String key = keys.next();
			bookingDetailsArr.put((JSONObject) bookingDetailsData.get(key));
		}
		
		return bookingDetailsArr;
	}
	
	@Override
	public JSONObject trackArticle(String articleNumber) throws JSONException {
		logger.debug("Entering in IndiaPostServiceImpl trackArticle : " + articleNumber);
		
		JSONObject response = new JSONObject();
		try {
			String validationMessage = IndiaPostServiceHelperImpl.isTrackingIdValid(articleNumber);
			
			if(validationMessage.equals(WorkflowConstants.SUCCESS)) {
				response = retrieveArticleDetails(articleNumber, response);
			}else {
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, validationMessage, response);
			}
			
		} catch (Exception e) {
			logger.error("Exception in trackArticle :: ", e);
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, WorkflowConstants.ERR_FAILURE, response);
		}

		logger.debug("Leaving IndiaPostServiceImpl trackArticle :: lResponse :: " + response);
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
	private JSONObject retrieveArticleDetails(String articleNumber, JSONObject response)
			throws JSONException {

		String responseCode = WorkflowConstants.SUCCESS;
		String responseMessage = null;

		JSONObject requestJson = new JSONObject();
		requestJson.put(WorkflowConstants.MH_INPUT_PARAM_INTERFACE, WorkflowConstants.MH_INDIAPOST_ARTICLE_TRACKING);
		requestJson.put(CaseFormat.LOWER_CAMEL.to(CaseFormat.UPPER_CAMEL, WorkflowConstants.ARTICLE_NUMBER.toLowerCase()), articleNumber);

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

		response = IndiaPostServiceHelperImpl.setResponseStatus(responseCode, responseMessage, response);
		return response;
	}
	
	@Override
	public JSONObject cancelBooking(String articleNumber) throws JSONException {
		logger.debug("Entering in IndiaPostServiceImpl cancelBooking : " + articleNumber);
		
		JSONObject response = new JSONObject();
		try {
			String validationMessage = IndiaPostServiceHelperImpl.isTrackingIdValid(articleNumber);
			
			if(validationMessage.equals(WorkflowConstants.SUCCESS)) {
				response = cancelArticleBooking(articleNumber, response);
			}else {
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, validationMessage, response);
			}
			
		} catch (Exception e) {
			logger.error("Exception in cancelBooking :: ", e);
			response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, WorkflowConstants.ERR_FAILURE, response);
		}

		logger.debug("Leaving IndiaPostServiceImpl cancelBooking :: lResponse :: " + response);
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
	private JSONObject cancelArticleBooking(String articleNumber, JSONObject response)
			throws JSONException {

		String responseCode = WorkflowConstants.SUCCESS;
		String responseMessage = null;

		JSONObject requestJson = new JSONObject();
		requestJson.put(WorkflowConstants.MH_INPUT_PARAM_INTERFACE, WorkflowConstants.MH_INDIAPOST_CANCELLATION);
		requestJson.put(WorkflowConstants.ARTICLE_ID.toLowerCase(), articleNumber);

		Map<String, Object> responseMap = IndiaPostServiceHelperImpl.retrieveClientResponse(requestJson, responseCode, responseMessage);
		JSONObject responseObject = null;
		if(null != responseMap) {
			responseObject = responseMap.containsKey(WorkflowConstants.RESPONSE) ? (JSONObject) responseMap.get(WorkflowConstants.RESPONSE) : null;
			responseCode = responseMap.containsKey(WorkflowConstants.RESPONSE_CODE) ? (String) responseMap.get(WorkflowConstants.RESPONSE_CODE) : responseCode;
			responseMessage = responseMap.containsKey(WorkflowConstants.RESPONSE_MESSAGE) ? (String) responseMap.get(WorkflowConstants.RESPONSE_MESSAGE) : responseMessage;
		}
		
		int updateStatus = 0;
		if (null != responseObject && responseObject.has(WorkflowConstants.RESULT) && responseObject.getString(WorkflowConstants.RESULT).equalsIgnoreCase("Request Cancelled Successfull")) {
			updateStatus = cancelArticleBooking(articleNumber);
		}
		logger.debug("cancelArticleBooking method updateStatus : " + updateStatus+" "+articleNumber );
		if(updateStatus > 0) {
			response.put(WorkflowConstants.DATA, responseObject.get(WorkflowConstants.RESULT));
		}else {
			responseCode = WorkflowConstants.FAILURE;
			responseMessage = WorkflowConstants.ERR_CANCEL_UNSUCCESSFUL;
		}

		response = IndiaPostServiceHelperImpl.setResponseStatus(responseCode, responseMessage, response);
		return response;
	}
	
	/**
	 * Method to update the database for the particular articleNumber post cancellation of booking.
	 *  
	 * @param articleNumber
	 * @return
	 */
	private int cancelArticleBooking(String articleNumber) {

		TransactionManager lTransactionmanager = new TransactionManager();
		Connection lConnection = null;
		ServiceUtil lServiceUtil = ServiceUtil.getInstance();
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();

		int updateStatus = 0;
		try {
			lTransactionmanager.begin();
			lConnection = lServiceUtil.getConnection();
			String lStrUpdateIndiaPostBooking = QueryHelper.getQueryByName(WorkflowConstants.QUERY_CANCEL_BOOKING);
			List<Object> lQueryParams = new ArrayList<>();
			lQueryParams.add(WorkflowConstants.CANCELLED);
			lQueryParams.add(IndiaPostServiceHelperImpl.getCurrentDate());
			lQueryParams.add(WorkflowConstants.USER);
			lQueryParams.add(IndiaPostServiceHelperImpl.getCurrentDate());
			lQueryParams.add(articleNumber);
			updateStatus = lmDataAccessObject.executeUpdate(lStrUpdateIndiaPostBooking, lQueryParams);
			logger.debug("Update Query cancelArticleBooking : " + lStrUpdateIndiaPostBooking+" lQueryParams"+lQueryParams+" articleNumber"+articleNumber );
		} catch (Exception e) {
			lTransactionmanager.rollback();
			logger.fatal("Exception in cancelArticleBooking :: ", e);
		} finally {
			try {
				lTransactionmanager.commit();
			} catch (Exception e) {
				logger.fatal("Unable to rollback connection in finally block of cancelArticleBooking :: ", e);
			}
			if (lConnection != null) {
				try {
					lConnection.close();
					lmDataAccessObject.setConnection(null);
					lConnection = null;
				} catch (Exception e) {
					logger.fatal("Unable to close connection of cancelArticleBooking :: " + e.getMessage());
				}
			}
		}
		return updateStatus;
	}
	
	@Override
	public JSONObject downloadLabel(String request) throws JSONException {
		logger.debug("Entering in IndiaPostServiceImpl downloadLabel : " + request);
		
		JSONObject response = new JSONObject();
		try {
			JSONObject labelInput = new JSONObject(request);
			String validationMessage = IndiaPostServiceHelperImpl.isLabelDataValid(labelInput);
			
			if(validationMessage.equals(WorkflowConstants.SUCCESS)) {
				response = submitLabelData(labelInput);
			}else {
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, validationMessage, response);
			}
			
		} catch (Exception e) {
			logger.error("Exception in downloadLabel :: ", e);
				response = IndiaPostServiceHelperImpl.setResponseStatus(WorkflowConstants.FAILURE, WorkflowConstants.ERR_FAILURE, response);
		}

		logger.debug("Leaving IndiaPostServiceImpl downloadLabel :: lResponse :: " + response);
		return response;
	}
	
	/**
	 * Method to create request from input parameters - label details and create response based on data
	 * received from India post.
	 * 
	 * @param labelInput
	 * @return
	 * @throws JSONException
	 */
	public JSONObject submitLabelData(JSONObject labelInput) throws JSONException {
		JSONObject response = new JSONObject();
		String responseCode = WorkflowConstants.FAILURE;
		String responseMessage = null;
	
		JSONObject requestJson = new JSONObject();

		requestJson = mapLabelData(labelInput);
		requestJson.put(WorkflowConstants.MH_INPUT_PARAM_INTERFACE, WorkflowConstants.MH_INDIAPOST_LABEL);
		
		Map<String, Object> responseMap = IndiaPostServiceHelperImpl.retrieveClientResponse(requestJson, responseCode, responseMessage);
		
		JSONArray responseJsonArray = null;
		if(null != responseMap) {
			responseJsonArray = responseMap.containsKey(WorkflowConstants.RESPONSE) ? (JSONArray) responseMap.get(WorkflowConstants.RESPONSE) : null;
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
					int updateStatus = updateLabelData(labelData.getString(articleNumber), labelData.getString(WorkflowConstants.URL));
					logger.debug("Label update status for "+ labelData.getString(articleNumber) +" :: "+updateStatus);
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
	private JSONObject mapLabelData(JSONObject labelInput) throws JSONException {
		JSONObject labelData = new JSONObject();
		
		if(null != labelInput) {
			String articleNumber = labelInput.optString(WorkflowConstants.ARTICLE_NUMBER, WorkflowConstants.EMPTY_STRING).trim();
			String service = labelInput.optString(WorkflowConstants.SERVICE, WorkflowConstants.SP).trim();
			String senderName = labelInput.optString(WorkflowConstants.SENDER_NAME, WorkflowConstants.EMPTY_STRING).trim();
			String senderAddressLine1 = labelInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE1, WorkflowConstants.EMPTY_STRING).trim();
			String senderAddressLine2 = labelInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE2, WorkflowConstants.EMPTY_STRING).trim();
			String senderAddressLine3 = labelInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE3, WorkflowConstants.EMPTY_STRING).trim();
			String senderCity = labelInput.optString(WorkflowConstants.SENDER_CITY, WorkflowConstants.EMPTY_STRING).trim();
			int senderPincode = labelInput.optInt(WorkflowConstants.SENDER_PINCODE);
			String senderMobile = labelInput.optString(WorkflowConstants.SENDER_MOBILE, WorkflowConstants.EMPTY_STRING).trim();
			String nameOfReceipient = labelInput.optString(WorkflowConstants.NAME_OF_RECEIPIENT, WorkflowConstants.EMPTY_STRING).trim();
			String receipientAddressLine1 = labelInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LINE1, WorkflowConstants.EMPTY_STRING).trim();
			String receipientAddressLine2 = labelInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LINE2, WorkflowConstants.EMPTY_STRING).trim();
			String receipientAddressLine3 = labelInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LINE3, WorkflowConstants.EMPTY_STRING).trim();
			String receipcientCity = labelInput.optString(WorkflowConstants.RECEIPCIENT_CITY,WorkflowConstants.EMPTY_STRING).trim();
			String receipientState = labelInput.optString(WorkflowConstants.RECEIPIENT_STATE,WorkflowConstants.EMPTY_STRING).trim();
			String receipientCountry = labelInput.optString(WorkflowConstants.RECEIPIENT_COUNTRY,WorkflowConstants.EMPTY_STRING).trim();
			String receipientMobile = labelInput.optString(WorkflowConstants.RECEIPIENT_MOBILE,WorkflowConstants.EMPTY_STRING).trim();
			int receipientPincode = labelInput.optInt(WorkflowConstants.RECEIPIENT_PINCODE);
			String customerId = labelInput.optString(WorkflowConstants.CUSTOMER_ID.toLowerCase(), WorkflowConstants.EMPTY_STRING).trim();
			String weight = labelInput.optString(WorkflowConstants.WEIGHT, WorkflowConstants.EMPTY_STRING).trim();
			String length = labelInput.optString(WorkflowConstants.LENGTH, WorkflowConstants.EMPTY_STRING).trim();
			String breadth = labelInput.optString(WorkflowConstants.BREADTH, WorkflowConstants.EMPTY_STRING).trim();
			String height = labelInput.optString(WorkflowConstants.HEIGHT, WorkflowConstants.EMPTY_STRING).trim();
			
			
			labelData.put(WorkflowConstants.ARTICLE_NUMBER, articleNumber);
			labelData.put(WorkflowConstants.SERVICE, service);
			labelData.put(WorkflowConstants.SENDER_NAME, senderName);
			labelData.put(WorkflowConstants.SENDER_ADDRESS_LINE1, senderAddressLine1);
			labelData.put(WorkflowConstants.SENDER_ADDRESS_LINE2, senderAddressLine2);
			labelData.put(WorkflowConstants.SENDER_ADDRESS_LINE3, senderAddressLine3);
			labelData.put(WorkflowConstants.SENDER_CITY, senderCity);
			labelData.put(WorkflowConstants.SENDER_PINCODE, senderPincode);
			labelData.put(WorkflowConstants.SENDER_MOBILE, senderMobile);
			labelData.put(WorkflowConstants.NAME_OF_RECEIPIENT, nameOfReceipient);
			labelData.put(WorkflowConstants.RECEIPIENT_ADDRESS_LINE1, receipientAddressLine1);
			labelData.put(WorkflowConstants.RECEIPIENT_ADDRESS_LINE2, receipientAddressLine2);
			labelData.put(WorkflowConstants.RECEIPIENT_ADDRESS_LINE3, receipientAddressLine3);
			labelData.put(WorkflowConstants.RECEIPCIENT_CITY, receipcientCity);
			labelData.put(WorkflowConstants.RECEIPIENT_STATE, receipientState);
			labelData.put(WorkflowConstants.RECEIPIENT_PINCODE, receipientPincode);
			labelData.put(WorkflowConstants.RECEIPIENT_COUNTRY, receipientCountry);
			labelData.put(WorkflowConstants.RECEIPIENT_MOBILE, receipientMobile);
			labelData.put(WorkflowConstants.WEIGHT.toLowerCase(), weight);
			labelData.put(WorkflowConstants.LENGTH.toLowerCase(), length);
			labelData.put(WorkflowConstants.BREADTH.toLowerCase(), breadth);
			labelData.put(WorkflowConstants.HEIGHT.toLowerCase(), height);
			labelData.put(WorkflowConstants.CUSTOMER_ID.toLowerCase(), customerId);
			
		}
		return labelData;
	}
	
	/**
	 * Method to update the database for the particular articleNumber with label link post generation of label. 
	 * 
	 * @param articleNumber
	 * @param labelUrl
	 * @return
	 */
	private int updateLabelData(String articleNumber, String labelUrl) {

		TransactionManager lTransactionmanager = new TransactionManager();
		Connection lConnection = null;
		ServiceUtil lServiceUtil = ServiceUtil.getInstance();
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();

		int updateStatus = 0;
		try {
			lTransactionmanager.begin();
			lConnection = lServiceUtil.getConnection();
			String lStrUpdateIndiaPostBooking = QueryHelper.getQueryByName(WorkflowConstants.QUERY_UPDATE_LABEL);
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(labelUrl);
			lQueryParams.add(articleNumber);
			updateStatus = lmDataAccessObject.executeUpdate(lStrUpdateIndiaPostBooking, lQueryParams);
		} catch (Exception e) {
			logger.fatal("Exception in updateLabelData :: ", e);
		} finally {
			try {
				lTransactionmanager.rollback();
			} catch (Exception e) {
				logger.fatal("Unable to rollback connection in finally block of updateLabelData :: ", e);
			}
			if (lConnection != null) {
				try {
					lConnection.close();
					lmDataAccessObject.setConnection(null);
					lConnection = null;
				} catch (Exception e) {
					logger.fatal("Unable to close connection of updateLabelData :: " + e.getMessage());
				}
			}
		}
		return updateStatus;
	}
}