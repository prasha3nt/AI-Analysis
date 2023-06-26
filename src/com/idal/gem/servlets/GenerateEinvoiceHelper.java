/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.servlets;

import org.json.JSONException;
import org.json.JSONObject;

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
	protected static void buyerAddressMapper(JSONObject pJsonSellerAddress, JSONObject pBuyerDetails)
			throws JSONException {
		/* START changes for E-Invoice functionality - GEMFMT-2301 */
		String lAddress1 = pJsonSellerAddress.optString(WorkflowConstants.FLAT_DOOR_BLOCK, " ");
		String lAddress2 = pJsonSellerAddress.optString(WorkflowConstants.AREA_LOCALITY, " ");

		String lTownCityDistrict = pJsonSellerAddress.optString(WorkflowConstants.TOWN_CITY_DISTRICT, " ");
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
}
