/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.servlets;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;

/**
 * 
 * @author Intellect
 * @since 1.0
 * @version 1.0 Helper for Einvoices
 * 
 */
public class GenerateEinvoiceHelper {
	
	private static final Logger logger = LogManager.getLogger(GenerateEinvoiceHelper.class.getName());

	private GenerateEinvoiceHelper() {
		throw new IllegalStateException("Utility class");
	}

	/**
	 * Changes for E-Invoice functionality - addition of "District name" to address
	 * field 2 - GEMFMT-2653
	 * 
	 * @param pJsonSellerAddress
	 * @param pBuyerDetails
	 * @throws JSONException
	 */
<<<<<<< HEAD
	public static void buyerAddressMapper(JSONObject pJsonSellerAddress, JSONObject pBuyerDetails)
=======
	protected static void buyerAddressMapper(JSONObject pJsonSellerAddress, JSONObject pBuyerDetails)
>>>>>>> preprod.gcc
			throws JSONException {
		/* START changes for E-Invoice functionality - GEMFMT-2301 */
		String lAddress1 = pJsonSellerAddress.optString("flatDoorBlock", " ");
		String lAddress2 = pJsonSellerAddress.optString("areaLocality", " ");

		String lTownCityDistrict = pJsonSellerAddress.optString("townCityDistrict", " ");
		StringBuilder lAddressBui1der1 = new StringBuilder();
		StringBuilder lAddressBui1der2 = new StringBuilder();
		if (StringUtils.isNotBlank(lAddress2.trim())) {
			lAddressBui1der2 = lAddressBui1der2.append(lAddress2);
			if (StringUtils.isNotBlank(lTownCityDistrict.trim())) {
				lAddressBui1der2 = lAddressBui1der2
						.append(WorkflowConstants.COMMA)
						.append(WorkflowConstants.SPACE)
						.append(lTownCityDistrict);
			}
		} else {
			lAddressBui1der2 = lAddressBui1der2.append(lTownCityDistrict);
		}

		if (StringUtils.isNotBlank(lAddress1.trim())) {
			lAddressBui1der1 = lAddressBui1der1.append(lAddress1);
		} else {
			lAddressBui1der1 = lAddressBui1der1.append(lAddressBui1der2);
		}
		
		if(StringUtils.isEmpty(lAddressBui1der2.toString().trim())) {
			lAddressBui1der2 = lAddressBui1der1;
		}

		pBuyerDetails.put("Addr1", StringUtils.subString(lAddressBui1der1.toString(), WorkflowConstants.INTEGER_ZERO,
				WorkflowConstants.INTEGER_ONE_HUNDRED));
		pBuyerDetails.put("Addr2", StringUtils.subString(lAddressBui1der2.toString(), WorkflowConstants.INTEGER_ZERO,
				WorkflowConstants.INTEGER_ONE_HUNDRED));
		/* END changes for E-Invoice functionality - GEMFMT-2301 */
	}
	
	/* START changes for E-Invoice functionality - GEMFMT-2667 */
	protected static String irnFailureType(JSONObject lResponseJson, String lSource) {
		String failureType = LiteralConstants.FAILURE;
		try {
			if (null != lResponseJson && lResponseJson.has(LiteralConstants.ERROR_DETAILS)) {
				JSONArray lErrorDetails = lResponseJson.optJSONArray(LiteralConstants.ERROR_DETAILS);
				if(null != lErrorDetails && lErrorDetails.length() > 0) {
					JSONObject lErrorDetail =  lErrorDetails.getJSONObject(0);
					String lErrorMessage = lErrorDetail.optString(org.apache.commons.lang.StringUtils.capitalize(LiteralConstants.ERROR_MESSAGE), WorkflowConstants.EMPTY_STRING);
					if(lErrorMessage.equals(LiteralConstants.DUPLICATE_IRN)) {
						if(lSource.equals(LiteralConstants.EPBG)) {
							failureType = LiteralConstants.EPBG + WorkflowConstants.UNDERSCORE + LiteralConstants.DUPIRN;
						}else if(lSource.equals(LiteralConstants.OEM)) {
							failureType = LiteralConstants.OEM + WorkflowConstants.UNDERSCORE + LiteralConstants.DUPIRN;
						} else {
							failureType = LiteralConstants.DUPIRN;
						}
					}
				}
			}
		} catch (JSONException e) {
			logger.fatal("Error while retrieving irnFailureType in E-invoice - ", e);
		}
		return failureType;
	}
	/* END changes for E-Invoice functionality - GEMFMT-2667 */
}
