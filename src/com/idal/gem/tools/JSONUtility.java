/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.tools;

import java.math.BigDecimal;
import java.util.Date;
import java.util.Iterator;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * 
 */
public class JSONUtility {
	private static final Logger LOGGER = LogManager.getLogger(JSONUtility.class.getName());

	private JSONUtility() {
		/* Private Constructor will prevent the instantiation of this class directly */
	}

	public static JSONObject getSellerEnteredDataFromLogParams(String pLogParams, String pLogLevel, int pQuantity, Date pDate) throws JSONException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getSellerEnteredDataFromLogParams : pLogParams : " + pLogParams
					+ " : pLogLevel : " + pLogLevel + " : pQuantity : " + pQuantity + " : pDate : " + pDate);

		JSONObject lResponseJsonObject = null;
		if (StringUtils.isNotBlank(pLogParams) && StringUtils.isNotBlank(pLogLevel)) {
			JSONObject lLogParamsJsonObject = new JSONObject(pLogParams);
			lResponseJsonObject = new JSONObject();
			if (lLogParamsJsonObject.has("log_sheet_params") && lLogParamsJsonObject.get("log_sheet_params") != null) {
				JSONObject lLogSheetParamsJsonObject = (JSONObject) lLogParamsJsonObject.get("log_sheet_params");
				getKeyAndDataTypeWiseJson(lLogSheetParamsJsonObject, lResponseJsonObject, pLogLevel, pQuantity, pDate);
			}
			if (lLogParamsJsonObject.has("quantity_params") && lLogParamsJsonObject.get("quantity_params") != null) {
				JSONObject lQuantityParamsJsonObject = (JSONObject) lLogParamsJsonObject.get("quantity_params");
				getKeyAndDataTypeWiseJson(lQuantityParamsJsonObject, lResponseJsonObject, pLogLevel, pQuantity, pDate);
			}
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getSellerEnteredDataFromLogParams : lResponseJsonObject : " + lResponseJsonObject);

		return lResponseJsonObject;
	}

	@SuppressWarnings("unchecked")
	private static JSONObject getKeyAndDataTypeWiseJson(JSONObject pJsonObject, JSONObject lResponseJsonObject, String pLogLevel, int pQuantity, Date pDate)
			throws JSONException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getKeyAndDataTypeWiseJson : pJsonObject : " + pJsonObject
					+ ", lResponseJsonObject : " + lResponseJsonObject + " : pLogLevel : " + pLogLevel
					+ " : pQuantity : " + pQuantity + " : pDate : " + pDate);

		if (pJsonObject != null && StringUtils.isNotBlank(pLogLevel)) {
			Iterator<String> lKeys = pJsonObject.keys();
			while (lKeys.hasNext()) {
				String lKey = lKeys.next();
				if (StringUtils.isNotBlank(lKey) && pJsonObject.get(lKey) != null) {
					JSONObject lChildJsonObject = (JSONObject) pJsonObject.get(lKey);
					if (lKey.equalsIgnoreCase(WorkflowConstants.QUANTITY)) {
						if (pLogLevel.equalsIgnoreCase(WorkflowConstants.AGGREGATE))
							lResponseJsonObject.put(lKey, pQuantity);
						else if (pLogLevel.equalsIgnoreCase(WorkflowConstants.CONSUMABLE_UNIT))
							lResponseJsonObject.put(lKey, 1);
					} else if (lChildJsonObject.has("data_type") && lChildJsonObject.get("data_type") != null) {
						if (lChildJsonObject.getString("data_type").equalsIgnoreCase(WorkflowConstants.DATE_RANGE)
								|| lChildJsonObject.getString("data_type").equalsIgnoreCase(WorkflowConstants.TIME_RANGE)
								|| lChildJsonObject.getString("data_type").equalsIgnoreCase(WorkflowConstants.INT_RANGE)) {
							lResponseJsonObject.put(StringUtils.replaceCharacterFromString(lChildJsonObject.getString(WorkflowConstants.START_VARIABLE_NAME), "$", ""),
									lChildJsonObject.getString(WorkflowConstants.START_VARIABLE_NAME));
							lResponseJsonObject.put(StringUtils.replaceCharacterFromString(lChildJsonObject.getString(WorkflowConstants.END_VARIABLE_NAME), "$", ""),
									lChildJsonObject.getString(WorkflowConstants.END_VARIABLE_NAME));
						} else {
							lResponseJsonObject.put(lKey, getValueByDataType(lChildJsonObject.get("data_type"), pDate));
						}
					}
				}
			}
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getKeyAndDataTypeWiseJson : lResponseJsonObject : " + lResponseJsonObject);

		return lResponseJsonObject;
	}

	private static String getValueByDataType(Object pDataType, Date pDate) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getValueByDataType : pDataType : " + pDataType + " : pDate : " + pDate);

		String lReturnString = null;
		if (pDataType != null) {
			String lDataType = String.valueOf(pDataType);
			if (lDataType.equalsIgnoreCase("boolean"))
				lReturnString = "true";
			else if (lDataType.equalsIgnoreCase("number"))
				lReturnString = "0";
			else if (lDataType.equalsIgnoreCase("string"))
				lReturnString = "";
			else if (lDataType.equalsIgnoreCase("date"))
				lReturnString = StringUtils.getDateAsString(pDate, "dd/MM/YYYY");
			else if (lDataType.equalsIgnoreCase("datetime"))
				lReturnString = StringUtils.getDateAsString(pDate, "dd/MM/YYYY") + " "
						+ StringUtils.getDateAsString(new Date(), "HH:mm:ss");
			else if (lDataType.equalsIgnoreCase("time"))
				lReturnString = StringUtils.getDateAsString(new Date(), "HH:mm:ss");
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getValueByDataType : lReturnString : " + lReturnString);

		return lReturnString;
	}

	public static boolean isSuccessResponse(JSONObject pJsonObject) throws JSONException {
		boolean isSuccess = false;
		if (pJsonObject != null && pJsonObject.has(WorkflowConstants.RESPONSE_CODE)
				&& pJsonObject.getString(WorkflowConstants.RESPONSE_CODE).equalsIgnoreCase(WorkflowConstants.SUCCESS))
			isSuccess = true;
		return isSuccess;
	}
	
	public static JSONObject getConsumableUnitDataWithdefaultValue(JSONArray pConsumableUnitData) {
		JSONObject lConsumableData = new JSONObject();
		try {
			for (int i = 0; i < pConsumableUnitData.length(); i++) {
				JSONObject jsonObject = pConsumableUnitData.getJSONObject(i);
				if (jsonObject.has("code")) {
					lConsumableData.put(jsonObject.getString("code"), "");
				}
			}
		} catch (Exception exception) {
			LOGGER.fatal("Exception while process consumable data :: ", exception);
		}

		return lConsumableData;
	}

	public static void main(String... strings) throws JSONException {
		String pString = "[{\"code\":\"name\",\"display_name\":\"Name\"},{\"code\":\"mobile\",\"display_name\":\"Mobile\"},{\"code\":\"quantity\",\"display_name\":\"Quantity\"}]";
		JSONArray array = new JSONArray(pString);
		getConsumableUnitDataWithdefaultValue(array);
		System.out.println(getSellerEnteredDataFromLogParams(pString, WorkflowConstants.CONSUMABLE_UNIT, 0, new Date()));
	}
	
	@SuppressWarnings("unchecked")
	public static void clear(JSONObject pInputJSON) {
		for(Iterator<String> keys = pInputJSON.keys(); keys.hasNext();) {
			pInputJSON.remove(keys.next());
		}
	}
	
	public static JSONObject getEmptyJSONObject() {
		return new JSONObject();
	}
		
	public static JSONObject convertStringToJson(String pInput) throws JSONException {
		return new JSONObject(pInput);
	}
	
	public static boolean isValueBlank(JSONObject pInput, String pKey) {
		return "".equalsIgnoreCase(pInput.optString(pKey, "")) || pInput.isNull(pKey);
	}
	
	public static JSONObject convertAmountAndCurrencyToJson(BigDecimal pValue, String pCurrency) throws JSONException {
		JSONObject lJsonResult = new JSONObject();
		lJsonResult.put("value", pValue);
		lJsonResult.put("currency", pCurrency);
		
		return lJsonResult;
	}
	
}
