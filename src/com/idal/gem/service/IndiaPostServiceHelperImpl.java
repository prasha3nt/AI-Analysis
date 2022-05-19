/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.service;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.ws.rs.core.MediaType;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.WebServiceUtil;
import com.sun.jersey.api.client.ClientResponse;
import com.sun.jersey.api.client.ClientResponse.Status;

/**
 * 
 * @author Intellect Design Arena
 * @since 1.0
 * @version 1.0
 *
 */
public class IndiaPostServiceHelperImpl {

	private static final Logger LOG = LogManager.getLogger();

	/**
	 * Helper method to send client request and receive client response.
	 * @param requestJson
	 * @param responseCode
	 * @param responseMessage
	 * @return
	 * @throws JSONException
	 */
	protected static Map<String, Object> retrieveClientResponse(JSONObject requestJson, String responseCode,
			String responseMessage) throws JSONException {

		String message = responseMessage;
		String code = responseCode;
		
		if (LOG.isDebugEnabled()) {
			LOG.debug("Entering in IndiaPostServiceHelperImpl retrieveClientResponse - Request :: " + requestJson);
		}
		final ClientResponse clientResponse = WebServiceUtil.getClientResponse(
				ConfigReader.getProperty(WorkflowConstants.INDIAPOST_URL), requestJson.toString(),
				MediaType.APPLICATION_JSON);
		if (LOG.isDebugEnabled()) {
			LOG.debug("Entering in IndiaPostServiceHelperImpl retrieveClientResponse - Response :: " + clientResponse);
		}

		Map<String, Object> responseMap = new HashMap<>();
		if (null != clientResponse && clientResponse.getStatus() == Status.OK.getStatusCode()) {
			code = WorkflowConstants.SUCCESS;

			JSONObject responseJson = new JSONObject(clientResponse.getEntity(String.class));

			if (null != responseJson && responseJson.has(WorkflowConstants.MH_RESPONSE)
					&& null != responseJson.get(WorkflowConstants.MH_RESPONSE)) {
				JSONObject responseJsonObject = (JSONObject) responseJson.get(WorkflowConstants.MH_RESPONSE);
				if (responseJsonObject.has(WorkflowConstants.MH_EXT_SYS_RESPONSE)) {
					responseMap.put(WorkflowConstants.RESPONSE, responseJsonObject
							.get(WorkflowConstants.MH_EXT_SYS_RESPONSE));
				}
			}
		} else {
			message = WorkflowConstants.ERR_INCORRECT_INVALID_INPUT;
		}

		responseMap.put(WorkflowConstants.RESPONSE_CODE, code);
		responseMap.put(WorkflowConstants.RESPONSE_MESSAGE, message);
		return responseMap;
	}

	/**
	 * 
	 * 
	 * @param pSrcPincode
	 * @param pDestPincode
	 * @return
	 */
	protected static String checkPincodeValid(final String pSrcPincode, final String pDestPincode) {
		String validationMessage = WorkflowConstants.SUCCESS;
		if (!isValidPinCode(pSrcPincode)) {
			validationMessage = WorkflowConstants.ERR_INCORRECT_INVALID_INPUT;
		}

		if (!isValidPinCode(pDestPincode)) {
			validationMessage = WorkflowConstants.ERR_INCORRECT_INVALID_INPUT;
		}
		return validationMessage;
	}

	protected static String checkTariffDataValid(JSONArray tariffJsonArr) throws JSONException {

		String validationMessage = WorkflowConstants.FAILURE;
		if (null != tariffJsonArr && tariffJsonArr.length() > 0) {
			for (int i = 0; i < tariffJsonArr.length(); i++) {
				JSONObject tariffInput = tariffJsonArr.getJSONObject(i);
				List<String> pincodeDataValidationList = new ArrayList<>();
				String sourcePincode = tariffInput.optString(WorkflowConstants.SOURCE_PINCODE);
				pincodeDataValidationList.add(sourcePincode);

				String destinationPincode = tariffInput.optString(WorkflowConstants.DESTINATION_PINCODE);
				pincodeDataValidationList.add(destinationPincode);

				List<String> decimalDataValidationList = new ArrayList<>();
				String weight = tariffInput.optString(WorkflowConstants.WEIGHT);
				decimalDataValidationList.add(weight);

				String length = tariffInput.optString(WorkflowConstants.LENGTH);
				decimalDataValidationList.add(length);

				String breadth = tariffInput.optString(WorkflowConstants.BREADTH);
				decimalDataValidationList.add(breadth);

				String height = tariffInput.optString(WorkflowConstants.HEIGHT);
				decimalDataValidationList.add(height);

				List<String> stringDataValidationList = new ArrayList<>();
				if (tariffInput.has(WorkflowConstants.POD_ACK) && StringUtils.isNotEmpty(tariffInput.optString(WorkflowConstants.POD_ACK))) {
					String podAck = tariffInput.optString(WorkflowConstants.POD_ACK);
					stringDataValidationList.add(podAck);
				}
				
				if (tariffInput.has(WorkflowConstants.VPP_VALUE) && StringUtils.isNotEmpty(tariffInput.optString(WorkflowConstants.VPP_VALUE))) {
					String vpp = tariffInput.optString(WorkflowConstants.VPP_VALUE);
					decimalDataValidationList.add(vpp);
				}

				if (tariffInput.has(WorkflowConstants.INS_VALUE) && StringUtils.isNotEmpty(tariffInput.optString(WorkflowConstants.INS_VALUE))) {
					String ins = tariffInput.optString(WorkflowConstants.INS_VALUE);
					decimalDataValidationList.add(ins);
				}

				if (tariffInput.has(WorkflowConstants.COD_VALUE) && StringUtils.isNotEmpty(tariffInput.optString(WorkflowConstants.COD_VALUE))) {
					String cod = tariffInput.optString(WorkflowConstants.COD_VALUE);
					decimalDataValidationList.add(cod);
				}

				if (isInputArrayObjectInValid(pincodeDataValidationList, WorkflowConstants.PINCODE)
						|| isInputArrayObjectInValid(decimalDataValidationList, WorkflowConstants.DECIMAL)
						|| isInputArrayObjectInValid(stringDataValidationList, WorkflowConstants.STRING)) {
					return WorkflowConstants.ERR_INCORRECT_INVALID_INPUT;
				}
			}
			validationMessage = WorkflowConstants.SUCCESS;
		}
		return validationMessage;
	}

	protected static String isBookingDataValid(JSONObject bookingInput) throws JSONException {

		String validationMessage = WorkflowConstants.FAILURE;
		if(null != bookingInput) {
			List<String> pincodeDataValidationList = new ArrayList<>();
			List<String> decimalDataValidationList = new ArrayList<>();
			List<String> stringDataValidationList = new ArrayList<>();
			
			if (bookingInput.has(WorkflowConstants.BOX_DETAILS) && bookingInput.getJSONArray(WorkflowConstants.BOX_DETAILS).length() > 0) {
				JSONArray boxDetailsArr = bookingInput.getJSONArray(WorkflowConstants.BOX_DETAILS);
				for (int i = 0; i < boxDetailsArr.length(); i++) {
					JSONObject boxDetails = boxDetailsArr.getJSONObject(i);

					String articleLength = boxDetails.optString(WorkflowConstants.ARTICLE_LENGTH);
					decimalDataValidationList.add(articleLength);

					String articleWidth = boxDetails.optString(WorkflowConstants.ARTICLE_WIDTH);
					decimalDataValidationList.add(articleWidth);

					String articleHeight = boxDetails.optString(WorkflowConstants.ARTICLE_HEIGHT);
					decimalDataValidationList.add(articleHeight);

					String articleWeight = boxDetails.optString(WorkflowConstants.ARTICLE_WEIGHT);
					decimalDataValidationList.add(articleWeight);
				}
			}else {
				return WorkflowConstants.ERR_INCORRECT_INVALID_INPUT;
			}
			
			String bookingType = bookingInput.optString(WorkflowConstants.BOOKING_TYPE);
			stringDataValidationList.add(bookingType);
			
			String senderPincode = bookingInput.optString(WorkflowConstants.SENDER_PINCODE);
			pincodeDataValidationList.add(senderPincode);
			String receipientPincode = bookingInput.optString(WorkflowConstants.RECEIPIENT_PINCODE);
			pincodeDataValidationList.add(receipientPincode);
			
			if (bookingInput.has(WorkflowConstants.CODVALUE) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.CODVALUE))) {
				String codValue = bookingInput.optString(WorkflowConstants.CODVALUE);
				decimalDataValidationList.add(codValue);
			}

			if (bookingInput.has(WorkflowConstants.INSURANCE_VALUE) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.INSURANCE_VALUE))) {
				String insuranceValue = bookingInput.optString(WorkflowConstants.INSURANCE_VALUE);
				decimalDataValidationList.add(insuranceValue);
			}

			String articleType = bookingInput.optString(WorkflowConstants.ARTICLE_TYPE);
			stringDataValidationList.add(articleType);

			String identifier = bookingInput.optString(WorkflowConstants.IDENTIFIER);
			stringDataValidationList.add(identifier);

			if (bookingInput.has(WorkflowConstants.PROOF_OF_DELIVERY_FLAG) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.PROOF_OF_DELIVERY_FLAG))) {
				String proofOfDeliveryFlag = bookingInput.optString(WorkflowConstants.PROOF_OF_DELIVERY_FLAG);
				stringDataValidationList.add(proofOfDeliveryFlag);
			}

			String customerId = bookingInput.optString(WorkflowConstants.CUSTOMER_ID);
			stringDataValidationList.add(customerId);
			
			if (bookingInput.has(WorkflowConstants.CONTRACT_NUMBER) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.CONTRACT_NUMBER))) {
				String contractNumber = bookingInput.optString(WorkflowConstants.CONTRACT_NUMBER);
				stringDataValidationList.add(contractNumber);
			}
			
			String senderName = bookingInput.optString(WorkflowConstants.SENDER_NAME);
			stringDataValidationList.add(senderName);

			String senderAddressLine1 = bookingInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE1);
			stringDataValidationList.add(senderAddressLine1);

			String senderAddressLine2 = bookingInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE2);
			stringDataValidationList.add(senderAddressLine2);
			
			if (bookingInput.has(WorkflowConstants.SENDER_ADDRESS_LINE3) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE3))) {
				String senderAddressLine3 = bookingInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE3);
				stringDataValidationList.add(senderAddressLine3);
			}
			
			String senderCity = bookingInput.optString(WorkflowConstants.SENDER_CITY);
			stringDataValidationList.add(senderCity);
			
			if (bookingInput.has(WorkflowConstants.SENDER_COUNTRY) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.SENDER_COUNTRY))) {
				String senderCountry = bookingInput.optString(WorkflowConstants.SENDER_COUNTRY);
				stringDataValidationList.add(senderCountry);
			}
			
			if (bookingInput.has(WorkflowConstants.SENDER_EMAIL) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.SENDER_EMAIL))) {
				String senderEmail = bookingInput.optString(WorkflowConstants.SENDER_EMAIL);
				stringDataValidationList.add(senderEmail);
			}
			
			if (bookingInput.has(WorkflowConstants.SENDER_MOBILE) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.SENDER_MOBILE))) {
				String senderMobile = bookingInput.optString(WorkflowConstants.SENDER_MOBILE);
				stringDataValidationList.add(senderMobile);
			}

			if (bookingInput.has(WorkflowConstants.SENDER_ADDRESS_LAT) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.SENDER_ADDRESS_LAT))) {
				String senderAddressLat = bookingInput.optString(WorkflowConstants.SENDER_ADDRESS_LAT);
				stringDataValidationList.add(senderAddressLat);
			}

			if (bookingInput.has(WorkflowConstants.SENDER_ADDRESS_LONG) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.SENDER_ADDRESS_LONG))) {
				String senderAddressLong = bookingInput.optString(WorkflowConstants.SENDER_ADDRESS_LONG);
				stringDataValidationList.add(senderAddressLong);
			}

			String nameOfReceipient = bookingInput.optString(WorkflowConstants.NAME_OF_RECEIPIENT);
			stringDataValidationList.add(nameOfReceipient);

			String receipientAddressLine1 = bookingInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LINE1);
			stringDataValidationList.add(receipientAddressLine1);

			String receipientAddressLine2 = bookingInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LINE2);
			stringDataValidationList.add(receipientAddressLine2);
			
			if (bookingInput.has(WorkflowConstants.RECEIPIENT_ADDRESS_LINE3) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LINE3))) {
				String receipientAddressLine3 = bookingInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LINE3);
				stringDataValidationList.add(receipientAddressLine3);
			}
			
			String receipientCity = bookingInput.optString(WorkflowConstants.RECEIPIENT_CITY);
			stringDataValidationList.add(receipientCity);

			if (bookingInput.has(WorkflowConstants.OFC_FACILITY_ID) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.OFC_FACILITY_ID))) {
				String ofcFacilityId = bookingInput.optString(WorkflowConstants.OFC_FACILITY_ID);
				stringDataValidationList.add(ofcFacilityId);
			}
			
			if (bookingInput.has(WorkflowConstants.RECEIPIENT_COUNTRY) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.RECEIPIENT_COUNTRY))) {
				String receipientCountry = bookingInput.optString(WorkflowConstants.RECEIPIENT_COUNTRY);
				stringDataValidationList.add(receipientCountry);
			}
			
			if (bookingInput.has(WorkflowConstants.RECEIPIENT_EMAIL) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.RECEIPIENT_EMAIL))) {
				String receipientEmail = bookingInput.optString(WorkflowConstants.RECEIPIENT_EMAIL);
				stringDataValidationList.add(receipientEmail);
			}
			
			if (bookingInput.has(WorkflowConstants.RECEIPIENT_MOBILE) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.RECEIPIENT_MOBILE))) {
				String receipientMobile = bookingInput.optString(WorkflowConstants.RECEIPIENT_MOBILE);
				stringDataValidationList.add(receipientMobile);
			}
			
			if (bookingInput.has(WorkflowConstants.REF_ID) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.REF_ID))) {
				String refId = bookingInput.optString(WorkflowConstants.REF_ID);
				stringDataValidationList.add(refId);
			}
			
			if (bookingType.equals(WorkflowConstants.PICKUP)) {
				String pickUpName = bookingInput.optString(WorkflowConstants.PICKUP_NAME);
				stringDataValidationList.add(pickUpName);
				
				String pickUpAddressLine1 = bookingInput.optString(WorkflowConstants.PICKUP_ADDRESS_LINE1);
				stringDataValidationList.add(pickUpAddressLine1);
				
				String pickUpAddressLine2 = bookingInput.optString(WorkflowConstants.PICKUP_ADDRESS_LINE2);
				stringDataValidationList.add(pickUpAddressLine2);
				
				if (bookingInput.has(WorkflowConstants.PICKUP_ADDRESS_LINE3) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.PICKUP_ADDRESS_LINE3))) {
					String pickUpAddressLine3 = bookingInput.optString(WorkflowConstants.PICKUP_ADDRESS_LINE3);
					stringDataValidationList.add(pickUpAddressLine3);
				}
				
				String pickUpCity = bookingInput.optString(WorkflowConstants.PICKUP_CITY);
				stringDataValidationList.add(pickUpCity);
				
				String pickUpPincode = bookingInput.optString(WorkflowConstants.PICKUP_PINCODE);
				pincodeDataValidationList.add(pickUpPincode);
				
				if (bookingInput.has(WorkflowConstants.PICKUP_COUNTRY) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.PICKUP_COUNTRY))) {
					String pickUpCountry = bookingInput.optString(WorkflowConstants.PICKUP_COUNTRY);
					stringDataValidationList.add(pickUpCountry);
				}
				
				if (bookingInput.has(WorkflowConstants.PICKUP_ADDRESS_EMAIL) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.PICKUP_ADDRESS_EMAIL))) {
					String pickUpAddressEmail = bookingInput.optString(WorkflowConstants.PICKUP_ADDRESS_EMAIL);
					stringDataValidationList.add(pickUpAddressEmail);
				}
				
				if (bookingInput.has(WorkflowConstants.PICKUP_ADDRESS_MOBILE) && StringUtils.isNotEmpty(bookingInput.optString(WorkflowConstants.PICKUP_ADDRESS_MOBILE))) {
					String pickUpAddressMobile = bookingInput.optString(WorkflowConstants.PICKUP_ADDRESS_MOBILE);
					stringDataValidationList.add(pickUpAddressMobile);
				}
			}
			if (isInputArrayObjectInValid(pincodeDataValidationList, WorkflowConstants.PINCODE)
					|| isInputArrayObjectInValid(decimalDataValidationList, WorkflowConstants.DECIMAL)
					|| isInputArrayObjectInValid(stringDataValidationList, WorkflowConstants.STRING)) {
				return WorkflowConstants.ERR_INCORRECT_INVALID_INPUT;
			}
			validationMessage = WorkflowConstants.SUCCESS;
		}
		return validationMessage;
	}

	private static boolean isInputArrayObjectInValid(List<String> dataValidationList, String validationType) {

		boolean isInputArrayObjectInValid = false;
		if (CollectionUtils.isNotEmpty(dataValidationList)) {
			for (String inputString : dataValidationList) {

				switch (validationType) {
				case WorkflowConstants.PINCODE:
					if (!isValidPinCode(inputString)) {
						return true;
					}
					break;
				case WorkflowConstants.DECIMAL:
					if (!isValidDecimal(inputString)) {
						return true;
					}
					break;
				case WorkflowConstants.STRING:
					if (StringUtils.isBlank(inputString)) {
						return true;
					}
					break;
				default:
					break;
				}
			}
		}
		return isInputArrayObjectInValid;
	}

	protected static String isTrackingIdValid(String articleNumber) {
		String validationMessage = WorkflowConstants.SUCCESS;
		if (!isValidAlphanumeric(articleNumber)) {
			validationMessage = WorkflowConstants.ERR_INCORRECT_INVALID_INPUT;
		}
		return validationMessage;
	}
	
	protected static String isOrganizationIdValid(String articleNumber) {
		String validationMessage = WorkflowConstants.SUCCESS;
		if (!isValidAlphanumeric(articleNumber)) {
			validationMessage = WorkflowConstants.ERR_INCORRECT_INVALID_INPUT;
		}
		return validationMessage;
	}
	
	protected static String isLabelDataValid(JSONObject labelInput) throws JSONException {
		String validationMessage = WorkflowConstants.FAILURE;
		if(null != labelInput) {
			List<String> pincodeDataValidationList = new ArrayList<>();
			List<String> decimalDataValidationList = new ArrayList<>();
			List<String> stringDataValidationList = new ArrayList<>();
			
			String senderPincode = labelInput.optString(WorkflowConstants.SENDER_PINCODE);
			pincodeDataValidationList.add(senderPincode);
			String receipientPincode = labelInput.optString(WorkflowConstants.RECEIPIENT_PINCODE);
			pincodeDataValidationList.add(receipientPincode);
			
			String articleNumber = labelInput.optString(WorkflowConstants.ARTICLE_NUMBER);
			stringDataValidationList.add(articleNumber);
			
			String service = labelInput.optString(WorkflowConstants.SERVICE);
			stringDataValidationList.add(service);
			
			String senderName = labelInput.optString(WorkflowConstants.SENDER_NAME);
			stringDataValidationList.add(senderName);

			String senderAddressLine1 = labelInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE1);
			stringDataValidationList.add(senderAddressLine1);

			String senderAddressLine2 = labelInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE2);
			stringDataValidationList.add(senderAddressLine2);
			
			if (labelInput.has(WorkflowConstants.SENDER_ADDRESS_LINE3) && StringUtils.isNotEmpty(labelInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE3))) {
				String senderAddressLine3 = labelInput.optString(WorkflowConstants.SENDER_ADDRESS_LINE3);
				stringDataValidationList.add(senderAddressLine3);
			}
			
			String senderCity = labelInput.optString(WorkflowConstants.SENDER_CITY);
			stringDataValidationList.add(senderCity);
			
			if (labelInput.has(WorkflowConstants.SENDER_MOBILE) && StringUtils.isNotEmpty(labelInput.optString(WorkflowConstants.SENDER_MOBILE))) {
				String senderMobile = labelInput.optString(WorkflowConstants.SENDER_MOBILE);
				stringDataValidationList.add(senderMobile);
			}
			
			String nameOfReceipient = labelInput.optString(WorkflowConstants.NAME_OF_RECEIPIENT);
			stringDataValidationList.add(nameOfReceipient);

			String receipientAddressLine1 = labelInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LINE1);
			stringDataValidationList.add(receipientAddressLine1);

			String receipientAddressLine2 = labelInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LINE2);
			stringDataValidationList.add(receipientAddressLine2);
			
			if (labelInput.has(WorkflowConstants.RECEIPIENT_ADDRESS_LINE3) && StringUtils.isNotEmpty(labelInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LINE3))) {
				String receipientAddressLine3 = labelInput.optString(WorkflowConstants.RECEIPIENT_ADDRESS_LINE3);
				stringDataValidationList.add(receipientAddressLine3);
			}
			
			String receipcientCity = labelInput.optString(WorkflowConstants.RECEIPCIENT_CITY);
			stringDataValidationList.add(receipcientCity);
			
			if (labelInput.has(WorkflowConstants.RECEIPIENT_STATE)) {
				String receipientState = labelInput.optString(WorkflowConstants.RECEIPIENT_STATE);
				stringDataValidationList.add(receipientState);
			}
			
			if (labelInput.has(WorkflowConstants.RECEIPIENT_COUNTRY)) {
				String receipientCountry = labelInput.optString(WorkflowConstants.RECEIPIENT_COUNTRY);
				stringDataValidationList.add(receipientCountry);
			}
			
			if (labelInput.has(WorkflowConstants.RECEIPIENT_MOBILE) && StringUtils.isNotEmpty(labelInput.optString(WorkflowConstants.RECEIPIENT_MOBILE))) {
				String receipientMobile = labelInput.optString(WorkflowConstants.RECEIPIENT_MOBILE);
				stringDataValidationList.add(receipientMobile);
			}
			
			String weight = labelInput.optString(WorkflowConstants.WEIGHT);
			decimalDataValidationList.add(weight);
			
			if (labelInput.has(WorkflowConstants.LENGTH) && StringUtils.isNotEmpty(labelInput.optString(WorkflowConstants.LENGTH))) {
				String length = labelInput.optString(WorkflowConstants.LENGTH);
				decimalDataValidationList.add(length);
			}
			
			if (labelInput.has(WorkflowConstants.BREADTH) && StringUtils.isNotEmpty(labelInput.optString(WorkflowConstants.BREADTH))) {
				String breadth = labelInput.optString(WorkflowConstants.BREADTH);
				decimalDataValidationList.add(breadth);
			}
			
			if (labelInput.has(WorkflowConstants.HEIGHT) && StringUtils.isNotEmpty(labelInput.optString(WorkflowConstants.HEIGHT))) {
				String height = labelInput.optString(WorkflowConstants.HEIGHT);
				decimalDataValidationList.add(height);
			}
			
			if (labelInput.has(WorkflowConstants.CUSTOMER_ID) && StringUtils.isNotEmpty(labelInput.optString(WorkflowConstants.CUSTOMER_ID))) {
				String customerId = labelInput.optString(WorkflowConstants.CUSTOMER_ID);
				stringDataValidationList.add(customerId);
			}

			if (isInputArrayObjectInValid(pincodeDataValidationList, WorkflowConstants.PINCODE)
					|| isInputArrayObjectInValid(decimalDataValidationList, WorkflowConstants.DECIMAL)
					|| isInputArrayObjectInValid(stringDataValidationList, WorkflowConstants.STRING)) {
				return WorkflowConstants.ERR_INCORRECT_INVALID_INPUT;
			}
			validationMessage = WorkflowConstants.SUCCESS;
		}
		return validationMessage;
	}
	
	protected static boolean isValidPinCode(String pincode) {
		String regex = "^[1-9][0-9]{5}$";
		if (StringUtils.isBlank(pincode)) {
			return false;
		}
		Pattern p = Pattern.compile(regex);
		Matcher m = p.matcher(pincode);
		return m.matches();
	}
	
	protected static boolean isValidAlphanumeric(String input) {
		String regex = "^[a-zA-Z0-9]+$";
		if (StringUtils.isBlank(input)) {
			return false;
		}
		Pattern p = Pattern.compile(regex);
		Matcher m = p.matcher(input);
		return m.matches();
	}

	protected static boolean isValidDecimal(String decimalString) {
		try {
			Double.parseDouble(decimalString.trim());
			return true;
		} catch (NumberFormatException e) {
			return false;
		}
	}

	protected static JSONObject setResponseStatus(String responseCode, String responseMessage, JSONObject response)
			throws JSONException {
		response.put(WorkflowConstants.RESPONSE_CODE, responseCode);
		response.put(WorkflowConstants.RESPONSE_MESSAGE, responseMessage);
		return response;
	}

	public static String getCurrentDate() {
		DateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");
		Date date = new Date();
		return dateFormat.format(date);
	}
	
	public static boolean isJSONArrayNotNull(JSONArray pJsonArray) {
		if (null != pJsonArray && pJsonArray.length() > 0) {
			return true;
		}else {
			return false;
		}
	}
}
