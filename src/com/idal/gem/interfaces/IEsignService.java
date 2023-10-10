/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.interfaces;

import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.exception.SystemException;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public interface IEsignService {

	public JSONObject eSignRequest(String pRequest);

	public JSONObject getEsignedResponse(String pRequest);

	public JSONObject getEsignedStatus(String pRequest);

	public void updateEsignFlag(String pShipmentNumber, String pRefreance, String pFileName) throws SystemException;

	public void updateServiceEsignFlag(String pBillingCycleNumber, String pRefreance, String pFileName) throws SystemException;

	public JSONObject eSignRequestOrderAcceptance(String pRequest);

	public JSONObject getEsignedResponseOrderAcceptance(String pRequest);
	
	public JSONObject validatePdf(String pRequest);
	
	/* START changes for GEMFMT-2204 - Utility to resolve corrupt Invoice pdf cases of E-Sign/DSC */
	public JSONObject digitalSignRequestRedirection(String pRequest) throws JSONException, SystemException;
	
	public JSONObject digitalSignResponseRedirection(String pRequest) throws JSONException, SystemException;
	/* END changes for GEMFMT-2204 - Utility to resolve corrupt Invoice pdf cases of E-Sign/DSC */
}
