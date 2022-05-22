/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */

package com.idal.gem.ws;

import javax.ws.rs.POST;
import javax.ws.rs.Path;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.interfaces.IEsignService;
import com.idal.gem.service.EsignServiceImpl;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
@Path("/esignws")
public class EsignService {
	private static final Logger LOGGER = LogManager.getLogger(EsignService.class.getName());

	@POST
	@Path("/eSignRequest")
	public String eSignRequest(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in eSignRequest :: %s", pRequest);
		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pRequest)) {
			try {
				IEsignService lIEserviceService = new EsignServiceImpl();
				lResponse = lIEserviceService.eSignRequest(pRequest);
			} catch (Exception ex) {
				LOGGER.fatal("Exception in EsignService :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in EsignService eSignRequest " + e.getMessage());
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving EsignService :: response :: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/getEsignedResponse")
	public String getEsignedResponse(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getEsignedResponse :: %s", pRequest);
		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pRequest)) {
			try {
				IEsignService lIEserviceService = new EsignServiceImpl();
				lResponse = lIEserviceService.getEsignedResponse(pRequest);
			} catch (Exception ex) {
				LOGGER.fatal("Exception in getEsignedResponse :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in EsignService getEsignedResponse " + e.getMessage());
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving EsignService :: response :: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/getStatus")
	public String getEsignedStatus(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getEsignedStatus :: %s", pRequest);
		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pRequest)) {
			try {
				IEsignService lIEserviceService = new EsignServiceImpl();
				lResponse = lIEserviceService.getEsignedStatus(pRequest);
			} catch (Exception ex) {
				LOGGER.fatal("Exception in getEsignedStatus :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in EsignService getEsignedStatus " + e.getMessage());
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving EsignService :: response :: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/updateEsignedStatus")
	public String updateEsignedStatus(String pShipmentNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateEsignedStatus :: %s", pShipmentNumber);
		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pShipmentNumber)) {
			try {
				IEsignService lIEserviceService = new EsignServiceImpl();
				lIEserviceService.updateEsignFlag(pShipmentNumber, "eOTP", "");
			} catch (Exception ex) {
				LOGGER.fatal("Exception in getEsignedStatus :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in EsignService updateEsignedStatus " + e.getMessage());
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving EsignService updateEsignedStatus :: response :: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/updateServiceEsignedStatus")
	public String updateServiceEsignedStatus(String pSrviceBillingCycleNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateServiceEsignedStatus :: %s", pSrviceBillingCycleNumber);
		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pSrviceBillingCycleNumber)) {
			try {
				IEsignService lIEserviceService = new EsignServiceImpl();
				lIEserviceService.updateServiceEsignFlag(pSrviceBillingCycleNumber, "eOTP", "");
			} catch (Exception ex) {
				LOGGER.fatal("Exception in updateServiceEsignedStatus :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in EsignService updateServiceEsignedStatus " + e.getMessage());
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving EsignService updateServiceEsignedStatus :: response :: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/eSignRequestOrderAcceptance")
	public String eSignRequestOrderAcceptance(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in eSignRequestOrderAcceptance :: %s", pRequest);
		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pRequest)) {
			try {
				IEsignService lIEserviceService = new EsignServiceImpl();
				lResponse = lIEserviceService.eSignRequestOrderAcceptance(pRequest);
			} catch (Exception ex) {
				LOGGER.fatal("Exception in eSignRequestOrderAcceptance :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in EsignService eSignRequestOrderAcceptance " + e.getMessage());
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving EsignService :: eSignRequestOrderAcceptance :: response :: %s", pRequest);
		return lResponse.toString();
	}

	@POST
	@Path("/getEsignedOrderAcceptanceResponse")
	public String getEsignedOrderAcceptanceResponse(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getEsignedOrderAcceptanceResponse :: %s", pRequest);
		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pRequest)) {
			try {
				IEsignService lIEserviceService = new EsignServiceImpl();
				lResponse = lIEserviceService.getEsignedResponseOrderAcceptance(pRequest);
			} catch (Exception ex) {
				LOGGER.fatal("Exception in getEsignedOrderAcceptanceResponse :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in EsignService getEsignedOrderAcceptanceResponse " + e.getMessage());
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving EsignService :: response ::  %s", pRequest);
		return lResponse.toString();
	}
}
