/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */

package com.idal.gem.ws;

import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.ErrorMessageConstants;
import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.exception.SystemException;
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
	/**
	 * Logger for class esign service
	 */
	private static final Logger LOGGER = LogManager.getLogger(EsignService.class.getName());

	/**
	 * Method for initiating esign request
	 * @param pRequest
	 * @return redirection url
	 */
	@POST
	@Path("/eSignRequest")
	public String eSignRequest(final String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in eSignRequest :: %s", pRequest);
		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pRequest)) {
			final IEsignService lIEserviceService = new EsignServiceImpl();
			lResponse = lIEserviceService.eSignRequest(pRequest);
		} else {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.INVALID_REQUEST);
			} catch (JSONException e) {
				LOGGER.fatal(String.format("JSONException in EsignService eSignRequest %s", e.getMessage()));
			}

		}
		LoggerUtility.printDebugLog(LOGGER, "leaving EsignService eSignRequest :: response :: %s", lResponse);
		return lResponse.toString();
	}

	/**
	 * Method for capturing esign response from emudra
	 * @param pRequest
	 * @return
	 */
	@POST
	@Path("/getEsignedResponse")
	public String getEsignedResponse(final String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getEsignedResponse :: %s", pRequest);
		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pRequest)) {
			final IEsignService lIEserviceService = new EsignServiceImpl();
			lResponse = lIEserviceService.getEsignedResponse(pRequest);
		} else {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.INVALID_REQUEST);
			} catch (JSONException e) {
				LOGGER.fatal(String.format("JSONException in EsignService getEsignedResponse %s", e.getMessage()));
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving EsignService getEsignedResponse :: response :: %s", lResponse);
		return lResponse.toString();
	}

	/**
	 * Method to get current status of esign transaction
	 * @param pRequest
	 * @return
	 */
	@POST
	@Path("/getStatus")
	public String getEsignedStatus(final String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getEsignedStatus :: %s", pRequest);
		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pRequest)) {
			final IEsignService lIEserviceService = new EsignServiceImpl();
			lResponse = lIEserviceService.getEsignedStatus(pRequest);
		} else {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.INVALID_REQUEST);
			} catch (JSONException e) {
				LOGGER.fatal(String.format("JSONException in EsignService getEsignedStatus %s", e.getMessage()));
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving EsignService getEsignedStatus :: response :: %s", lResponse);
		return lResponse.toString();
	}

	/**
	 * Method to update is_esign_done flag for goods and service new flow
	 * @param pShipmentNumber
	 * @return
	 */
	@POST
	@Path("/updateEsignedStatus")
	public String updateEsignedStatus(final String pShipmentNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateEsignedStatus :: %s", pShipmentNumber);
		final JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pShipmentNumber)) {
			try {
				final IEsignService lIEserviceService = new EsignServiceImpl();
				lIEserviceService.updateEsignFlag(pShipmentNumber, "eOTP", "");
			} catch (SystemException ex) {
				LOGGER.fatal("Exception in getEsignedStatus :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal(
							String.format("JSONException in EsignService updateEsignedStatus  %s", e.getMessage()));
				}
			}
		} else {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.INVALID_REQUEST);
			} catch (JSONException e) {
				LOGGER.fatal(String.format("JSONException in EsignService updateEsignedStatus %s", e.getMessage()));
			}
		}
		
		LoggerUtility.printDebugLog(LOGGER, "leaving EsignService updateEsignedStatus :: response :: %s", lResponse);
		return lResponse.toString();
	}

	/**
	 * Method to update is_esign_done flag for service old flow
	 * @param pShipmentNumber
	 * @return
	 */
	@POST
	@Path("/updateServiceEsignedStatus")
	public String updateServiceEsignedStatus(final String pSrviceBillingCycleNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateServiceEsignedStatus :: %s", pSrviceBillingCycleNumber);
		final JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pSrviceBillingCycleNumber)) {
			try {
				final IEsignService lIEserviceService = new EsignServiceImpl();
				lIEserviceService.updateServiceEsignFlag(pSrviceBillingCycleNumber, "eOTP", "");
			} catch (SystemException ex) {
				LOGGER.fatal("Exception in updateServiceEsignedStatus :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal(String.format("JSONException in EsignService updateServiceEsignedStatus  %s",
							e.getMessage()));
				}
			}
		}  else {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.INVALID_REQUEST);
			} catch (JSONException e) {
				LOGGER.fatal(String.format("JSONException in EsignService updateServiceEsignedStatus %s", e.getMessage()));
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving EsignService updateServiceEsignedStatus :: response :: %s",
				lResponse);
		return lResponse.toString();
	}

	/**
	 * Method to raising a esign request for order acceptance 
	 * (digitally signing a contract)
	 * @param pRequest
	 * @return
	 */
	@POST
	@Path("/eSignRequestOrderAcceptance")
	public String eSignRequestOrderAcceptance(final String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in eSignRequestOrderAcceptance :: %s", pRequest);
		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pRequest)) {
				final IEsignService lIEserviceService = new EsignServiceImpl();
				lResponse = lIEserviceService.eSignRequestOrderAcceptance(pRequest);
		} else {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.INVALID_REQUEST);
			} catch (JSONException e) {
				LOGGER.fatal(String.format("JSONException in EsignService eSignRequestOrderAcceptance  %s",
						e.getMessage()));
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving EsignService :: eSignRequestOrderAcceptance :: response :: %s",
				pRequest);
		return lResponse.toString();
	}

	/**
	 * Method to capturing esign response for 
	 * order acceptance (digitally signing a contract)
	 * @param pRequest
	 * @return
	 */
	@POST
	@Path("/getEsignedOrderAcceptanceResponse")
	public String getEsignedOrderAcceptanceResponse(final String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getEsignedOrderAcceptanceResponse :: %s", pRequest);
		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pRequest)) {
				final IEsignService lIEserviceService = new EsignServiceImpl();
				lResponse = lIEserviceService.getEsignedResponseOrderAcceptance(pRequest);
		} else {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.INVALID_REQUEST);
			} catch (JSONException e) {
				LOGGER.fatal(String.format("JSONException in EsignService getEsignedOrderAcceptanceResponse  %s",
						e.getMessage()));
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving EsignService getEsignedOrderAcceptanceResponse :: response ::  %s",
				pRequest);
		return lResponse.toString();
	}
	
	/**
	 * To send upload PDF file path to Esign system to validate the PDF 
	 * order acceptance (digitally signing a contract)
	 * @param pContractNumber?(To find the corrent PDF)
	 * @return 
	 * @throws JSONException 
	 */
	@POST
	@Path("/validatePdf")
	public String validatePdf(final String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in validatePdf :: %s", pRequest);
		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pRequest)) {
				final IEsignService lIEserviceService = new EsignServiceImpl();
				lResponse = lIEserviceService.validatePdf(pRequest);
		} else {
			try {
				lResponse.put(LiteralConstants.STATUS, false);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.INVALID_REQUEST);
			} catch (JSONException e) {
				LOGGER.fatal(String.format("JSONException in EsignService validatePdf  %s",
						e.getMessage()));
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving EsignService validatePdf :: response ::  %s",
				lResponse);
		return lResponse.toString();
	}
	
	/* START changes for GEMFMT-2204 - Utility to resolve corrupt Invoice pdf cases of E-Sign/DSC */
	/**
	 * To initiate the digital verification of invoices and receive the redirection URL to trigger
	 * the validation and movement of unsigned files to signed folder.  
	 * @param pEsignStatus
	 * @param pSignInput
	 * @return
	 * @throws JSONException
	 */
	@GET
	@Path("/digitalSignRedirection/{esignStatus}/{signInput}")
	@Produces(MediaType.APPLICATION_JSON)
	public Response digitalSignRedirection(@PathParam("esignStatus") String pEsignStatus,
			@PathParam("signInput") String pSignInput) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in digitalSignRedirection :: %s :: %s", pEsignStatus, pSignInput);

		JSONObject lResponse = new JSONObject();
		try {
			if (StringUtils.isNotBlank(pSignInput)) {
				final IEsignService lIEserviceService = new EsignServiceImpl();

				if (pEsignStatus.equals("request")) {
					lResponse = lIEserviceService.digitalSignRequestRedirection(pSignInput);
				} else if (pEsignStatus.equals("response")) {
					lResponse = lIEserviceService.digitalSignResponseRedirection(pSignInput);
				} else {
					throw new SystemException(ErrorMessageConstants.INVALID_REQUEST);
				}
			} else {
				throw new SystemException(ErrorMessageConstants.INVALID_REQUEST);
			}
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.INVALID_REQUEST);
			LOGGER.fatal(String.format("Exception in EsignService digitalSignRedirection %s", e.getMessage()));
		}

		LoggerUtility.printDebugLog(LOGGER, "Exiting digitalSignRedirection");
		return Response.status(200).entity(lResponse.toString()).build();
	}
	/* END changes for GEMFMT-2204 - Utility to resolve corrupt Invoice pdf cases of E-Sign/DSC */
}
