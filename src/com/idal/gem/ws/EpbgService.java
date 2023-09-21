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
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.ResponseBuilder;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.interfaces.IEpbgService;
import com.idal.gem.interfaces.IOrderServiceHelper;
import com.idal.gem.service.EpbgServiceImpl;
import com.idal.gem.service.OrderServiceHelperImpl;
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
@Path("/epbgws")
public class EpbgService {
	private static final Logger LOGGER = LogManager.getLogger(EpbgService.class);

	@POST
	@Path("/requestEpbg")
	public String requestEpbg(String pInputData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in requestEpbg : pInputData : %s", pInputData);
		JSONObject lReponse = new JSONObject();
		try {
			JSONObject lInputJSON = new JSONObject(pInputData);
			if (lInputJSON.has(LiteralConstants.CONTRACT_NUMBER)) {
				String lContractNumber = lInputJSON.getString(LiteralConstants.CONTRACT_NUMBER);
				IEpbgService iEpbgService = new EpbgServiceImpl();
				lReponse = iEpbgService.requestEpbg(lContractNumber);
			} else {
				lReponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lReponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invaild input.");
			}
		} catch (Exception exception) {
			LOGGER.fatal("Exception in requestEpbg : ", exception);
			try {
				lReponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lReponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Unable to request Epbg.");
			} catch (Exception exception2) {
				LOGGER.fatal("exception while parse failure data into json object : requestEpbg : ", exception2);
			}
		}
		return lReponse.toString();
	}

	@POST
	@Path("/checkEpbgStatus")
	public String checkEpbgStatus(String pInputData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in checkEpbgStatus : pInputData : %s", pInputData);

		JSONObject lReponse = new JSONObject();
		try {
			JSONObject lInputJSON = new JSONObject(pInputData);
			if (lInputJSON.has(LiteralConstants.CONTRACT_NUMBER)) {
				String lContractNumber = lInputJSON.getString(LiteralConstants.CONTRACT_NUMBER);
				IEpbgService iEpbgService = new EpbgServiceImpl();
				lReponse = iEpbgService.checkEpbgStatus(lContractNumber);
			}
		} catch (Exception exception) {
			LOGGER.fatal("Exception in checkEpbgStatus : ", exception);
			try {
				lReponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lReponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Enable to check Epbg Status.");
			} catch (Exception exception2) {
				LOGGER.fatal("Exception while parse failure data into json object : checkEpbgStatus : ", exception2);
			}
		}
		return lReponse.toString();
	}

	@POST
	@Path("/getChallanByOrganizationId")
	public String getChallanByOrganizationId(String pInput) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getChallanByOrganizationId with orgId : %s", pInput);
		JSONObject lResponse = new JSONObject();
		try {
			if (pInput != null) {
				EpbgServiceImpl epbgServiceImpl = new EpbgServiceImpl();
				JSONObject inputObject = new JSONObject(pInput);
				String orgId = inputObject.getString(LiteralConstants.ORGANIZATION_ID);
				lResponse = epbgServiceImpl.getChallanByOrgId(orgId);
			}
		} catch (JSONException jsonException1) {
			LOGGER.fatal("Exception in getChallanByOrganizationId : ", jsonException1);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT);
			} catch (JSONException jsonException2) {
				LOGGER.fatal("Exception in getChallanByOrganizationId : while parsing the failure response : ",
						jsonException2);
			}
		}
		return lResponse.toString();
	}

	@POST
	@Path("/getLedgerDetailsOfSeller")
	public String getLedgerDetailsOfSeller(String pInput) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getLedgerDetailsOfSeller with orgId : %s", pInput);
		JSONObject lResponse = new JSONObject();
		try {
			if (pInput != null) {
				EpbgServiceImpl epbgServiceImpl = new EpbgServiceImpl();
				JSONObject inputObject = new JSONObject(pInput);
				String orgId = inputObject.getString(LiteralConstants.ORGANIZATION_ID);
				lResponse = epbgServiceImpl.getLedgerDetailsOfSeller(orgId);
			}
		} catch (JSONException jsonException1) {
			LOGGER.fatal("Exception in getLedgerDetailsOfSeller : ", jsonException1);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT);
			} catch (JSONException jsonException2) {
				LOGGER.fatal("Exception in getLedgerDetailsOfSeller : while parsing the failure response : ",
						jsonException2);
			}
		}
		return lResponse.toString();
	}

	@GET
	@Produces("application/pdf")
	@Path("/epbgpdf/{organizationId}")
	public Response getEpbgPdf(@PathParam(LiteralConstants.ORGANIZATION_ID_1) String pOrganizationId) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getEpbgPdf with value : %s", pOrganizationId);

		try {
			IEpbgService iEpbgService = new EpbgServiceImpl();
			return iEpbgService.getEpbgPdf(pOrganizationId);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getEpbgPdf : ", e);
			ResponseBuilder lResponse = Response.serverError();
			return lResponse.build();
		}
	}

	@GET
	@Produces("application/pdf")
	@Path("/epbgchallanpdf/{challanNumber}")
	public Response getEpbgChallanPdf(@PathParam(LiteralConstants.CHALLAN_NUMBER_1) final String pChallanNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getEpbgChallanPdf : challanNumber : %s", pChallanNumber);

		try {
			IEpbgService iEpbgService = new EpbgServiceImpl();
			return iEpbgService.getEpbgChallanPdf(pChallanNumber);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getEpbgChallanPdf : ", e);
			ResponseBuilder lResponse = Response.serverError();
			return lResponse.build();
		}
	}

	@POST
	@Path("/getTaxPercentageByChallan")
	public String getTaxPercentageByChallan(String pChallanDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getTaxPercentageByChallan : pChallanDetails : : %s", pChallanDetails);

		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pChallanDetails)) {
			try {
				JSONObject lJsonObject = new JSONObject(pChallanDetails);
				String lChallanNumber = lJsonObject.getString(LiteralConstants.CHALLAN_NUMBER);
				String lState = lJsonObject.getString(WorkflowConstants.STATE);
				IEpbgService lEpbgService = new EpbgServiceImpl();
				lResponse = lEpbgService.getTaxPercentageByChallan(lChallanNumber, lState);
			} catch (Exception e1) {
				LOGGER.fatal("Exception in getTaxPercentageByChallan : ", e1);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e1.getMessage());
				} catch (JSONException e2) {
					LOGGER.fatal("JSONException in getTaxPercentageByChallan : ", e2);
				}
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving getTaxPercentageByChallan : lResponse : %s", lResponse);

		return lResponse.toString();
	}

	@POST
	@Path("/initiateChallanPayment")
	public String initiateChallanPayment(String pInputDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in initiateChallanPayment : pInputDetails : %s", pInputDetails);

		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pInputDetails)) {
			try {
				IEpbgService lEpbgService = new EpbgServiceImpl();
				lResponse = lEpbgService.initiateChallanPayment(pInputDetails);
			} catch (Exception e1) {
				LOGGER.fatal("Exception in initiateChallanPayment : ", e1);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e1.getMessage());
				} catch (JSONException e2) {
					LOGGER.fatal("JSONException in initiateChallanPayment : ", e2);
				}
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving initiateChallanPayment : lResponse :  %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/updateChallanPaymentStatusByJsonResponse")
	public String updateChallanPaymentStatusByJsonResponse(String pInputDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateChallanPaymentStatusByJsonResponse : pInputDetails : %s", pInputDetails);

		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pInputDetails)) {
			try {
				IEpbgService lEpbgService = new EpbgServiceImpl();
				lResponse = lEpbgService.updateChallanPaymentStatusByJsonResponse(pInputDetails);
			} catch (Exception e1) {
				LOGGER.fatal("Exception in updateChallanPaymentStatusByJsonResponse : ", e1);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e1.getMessage());
				} catch (JSONException e2) {
					LOGGER.fatal("JSONException in updateChallanPaymentStatusByJsonResponse : ", e2);
				}
			}
		}

		LoggerUtility.printDebugLog(LOGGER,"Leaving updateChallanPaymentStatusByJsonResponse : lResponse : %s", lResponse);

		return lResponse.toString();
	}

	@GET
	@Produces("application/pdf")
	@Path("/epbgchallanpaymentreceipt/{id}")
	public Response getEpbgChallanPaymentReceipt(@PathParam("id") String pChallanNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getEpbgChallanPaymentReceipt with value : %s", pChallanNumber);

		try {
			IEpbgService lIEpbgService = new EpbgServiceImpl();
			return lIEpbgService.getEpbgChallanPaymentReceipt(pChallanNumber);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getEpbgChallanPaymentReceipt : ", e);
			ResponseBuilder lResponse = Response.serverError();
			return lResponse.build();
		}
	}
	
	@POST
	@Path("/getEpbgTdsFy")
	public String getEpbgTdsFy(final String pRequestData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getEpbgTdsFy with value : %s", pRequestData);
		
		final IEpbgService lEpbgService = new EpbgServiceImpl();
		final JSONObject lResponse = lEpbgService.getEpbgTdsFy(pRequestData);
		
		LoggerUtility.printDebugLog(LOGGER, "Leaving getEpbgTdsFy with response : %s", lResponse);
		
		return lResponse.toString();
	}
	
	@POST
	@Path("/getEpbgTdsDetails")
	public String getEpbgTdsDetails(final String pRequestData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getEpbgTdsDetails with value : %s", pRequestData);
		
		final IEpbgService lEpbgService = new EpbgServiceImpl();
		final JSONObject lResponse = lEpbgService.getEpbgTdsDetails(pRequestData);
		LoggerUtility.printDebugLog(LOGGER, "Leaving getEpbgTdsDetails with response : %s", lResponse);
		
		return lResponse.toString();
	}
	
	@GET
	@Produces({ "application/pdf", "image/jpeg", "image/ief", "image/png", "image/jpg" })
	@Path("/epbgTdsCertificate/{challanNumber}")
	public Response getEpbgTdsCertificate(@PathParam(LiteralConstants.CHALLAN_NUMBER_1) final String pChallanNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getEpbgTdsCertificate : %s", pChallanNumber);
		final IEpbgService lEpbgService = new EpbgServiceImpl();
		return lEpbgService.getEpbgTdsCertificate(pChallanNumber);
	}
	
	@POST
	@Path("/epbgDetailsForAdmin")
	public String epbgDetailsForAdmin(final String pRequestData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in class EpbgService method epbgDetailsForAdmin with value : %s", pRequestData);
		final IEpbgService lEpbgService = new EpbgServiceImpl();
		final JSONObject lResponse = lEpbgService.epbgDetailsForAdmin(pRequestData);
		LoggerUtility.printDebugLog(LOGGER, "Leaving class EpbgService method epbgDetailsForAdmin with response : %s", lResponse);
		return lResponse.toString();
	}
	
	//GEMFMT-2746 starts
	@POST
	@Path("/generateEpbgEInvoice")
	public String generateEpbgEInvoice(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in generateEpbgEInvoice :: pRequest :: %s", pRequest);
		JSONObject lResponse = new JSONObject();
		if (pRequest != null) {
			try {
				IEpbgService lEpbgService = new EpbgServiceImpl();
				lResponse = lEpbgService.generateEpbgEInvoice(pRequest);
			} catch (Exception ex) {
				LOGGER.fatal("Exception in generateEpbgEInvoice :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in generateEpbgEInvoice ", e);
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving generateEpbgEInvoice :: lResponse :: %s", lResponse);
		return lResponse.toString();
	}

	@GET
	@Produces("application/pdf")
	@Path("/epbgEinvoiceReceipt/{id}")
	public Response getEpbgEinvoiceReceipt(@PathParam("id") String pChallanNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getEpbgEinvoiceReceipt with value : %s", pChallanNumber);

		try {
			IEpbgService lIEpbgService = new EpbgServiceImpl();
			return lIEpbgService.getEpbgEinvoiceReceipt(pChallanNumber);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getEpbgEinvoiceReceipt : ", e);
			ResponseBuilder lResponse = Response.serverError();
			return lResponse.build();
		}
	}
		
	@POST
	@Path("/getAddressAfterEPBGEinvoice")
	public String getAddressAfterEPBGEinvoice(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getAddressAfterEPBGEinvoice :: pRequest :: %s", pRequest);
		JSONObject lResponse = new JSONObject();
		if (pRequest != null) {
			try {
				IEpbgService lEpbgService = new EpbgServiceImpl();
				lResponse = lEpbgService.getAddressAfterEPBGEinvoice(pRequest);
			} catch (Exception ex) {
				LOGGER.fatal("Exception in getAddressAfterEPBGEinvoice :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in getAddressAfterEPBGEinvoice ", e);
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving getAddressAfterEPBGEinvoice :: lResponse :: %s", lResponse);
		return lResponse.toString();
	}
	
	@POST
	@Path("/epbgEinvoiceDetailsForAdmin")
	public String epbgEinvoiceDetailsForAdmin(final String pRequestData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in class EpbgService method epbgEinvoiceDetailsForAdmin with value : %s", pRequestData);
		final IEpbgService lEpbgService = new EpbgServiceImpl();
		JSONObject lResponse= new JSONObject();;
		try {
			lResponse = lEpbgService.epbgEinvoiceDetailsForAdmin(pRequestData);
		} catch (Exception e) {
			LOGGER.fatal("JSONException in EpbgService epbgEinvoiceDetailsForAdmin " + e.getMessage());
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving class EpbgService method epbgEinvoiceDetailsForAdmin with response : %s", lResponse);
		return lResponse.toString();
	}
		//GEMFMT-2746 ends
}
