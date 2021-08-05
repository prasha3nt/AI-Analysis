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

import com.idal.gem.interfaces.IEpbgService;
import com.idal.gem.service.EpbgServiceImpl;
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
	private static final Logger logger = LogManager.getLogger(EpbgService.class);

	@POST
	@Path("/requestEpbg")
	public String requestEpbg(String pInputData) {
		JSONObject lReponse = new JSONObject();
		if (logger.isDebugEnabled())
			logger.debug("Entering in requestEpbg : pInputData : " + pInputData);

		try {
			JSONObject lInputJSON = new JSONObject(pInputData);
			if (lInputJSON.has("contract_number")) {
				String lContractNumber = lInputJSON.getString("contract_number");
				IEpbgService iEpbgService = new EpbgServiceImpl();
				lReponse = iEpbgService.requestEpbg(lContractNumber);
			} else {
				lReponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lReponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invaild input.");
			}
		} catch (Exception exception) {
			logger.fatal("Exception in requestEpbg : ", exception);
			try {
				lReponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lReponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Unable to request Epbg.");
			} catch (Exception exception2) {
				logger.fatal("exception while parse failure data into json object : requestEpbg : ", exception2);
			}
		}
		return lReponse.toString();
	}

	@POST
	@Path("/checkEpbgStatus")
	public String checkEpbgStatus(String pInputData) {
		JSONObject lReponse = new JSONObject();
		if (logger.isDebugEnabled())
			logger.debug("Entering in checkEpbgStatus : pInputData : " + pInputData);

		try {
			JSONObject lInputJSON = new JSONObject(pInputData);
			if (lInputJSON.has("contract_number")) {
				String lContractNumber = lInputJSON.getString("contract_number");
				IEpbgService iEpbgService = new EpbgServiceImpl();
				lReponse = iEpbgService.checkEpbgStatus(lContractNumber);
			}
		} catch (Exception exception) {
			logger.fatal("Exception in checkEpbgStatus : ", exception);
			try {
				lReponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lReponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Enable to check Epbg Status.");
			} catch (Exception exception2) {
				logger.fatal("Exception while parse failure data into json object : checkEpbgStatus : ", exception2);
			}
		}
		return lReponse.toString();
	}

	@POST
	@Path("/getChallanByOrganizationId")
	public String getChallanByOrganizationId(String pInput) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getChallanByOrganizationId with orgId : " + pInput);
		JSONObject lResponse = new JSONObject();
		try {
			if (pInput != null) {
				EpbgServiceImpl epbgServiceImpl = new EpbgServiceImpl();
				JSONObject inputObject = new JSONObject(pInput);
				String orgId = inputObject.getString("organization_id");
				lResponse = epbgServiceImpl.getChallanByOrgId(orgId);
			}
		} catch (JSONException jsonException1) {
			logger.fatal("Exception in getChallanByOrganizationId : ", jsonException1);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input");
			} catch (JSONException jsonException2) {
				logger.fatal("Exception in getChallanByOrganizationId : while parsing the failure response : ",
						jsonException2);
			}
		}
		return lResponse.toString();
	}

	@POST
	@Path("/getLedgerDetailsOfSeller")
	public String getLedgerDetailsOfSeller(String pInput) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getLedgerDetailsOfSeller with orgId : " + pInput);
		JSONObject lResponse = new JSONObject();
		try {
			if (pInput != null) {
				EpbgServiceImpl epbgServiceImpl = new EpbgServiceImpl();
				JSONObject inputObject = new JSONObject(pInput);
				String orgId = inputObject.getString("organization_id");
				lResponse = epbgServiceImpl.getLedgerDetailsOfSeller(orgId);
			}
		} catch (JSONException jsonException1) {
			logger.fatal("Exception in getLedgerDetailsOfSeller : ", jsonException1);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input");
			} catch (JSONException jsonException2) {
				logger.fatal("Exception in getLedgerDetailsOfSeller : while parsing the failure response : ",
						jsonException2);
			}
		}
		return lResponse.toString();
	}

	@GET
	@Produces("application/pdf")
	@Path("/epbgpdf/{organizationId}")
	public Response getEpbgPdf(@PathParam("organizationId") String pOrganizationId) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getEpbgPdf : organizationId : " + pOrganizationId);

		try {
			IEpbgService iEpbgService = new EpbgServiceImpl();
			return iEpbgService.getEpbgPdf(pOrganizationId);
		} catch (Exception e) {
			logger.fatal("Exception in getEpbgPdf : ", e);
			ResponseBuilder lResponse = Response.serverError();
			return lResponse.build();
		}
	}

	@GET
	@Produces("application/pdf")
	@Path("/epbgchallanpdf/{challanNumber}")
	public Response getEpbgChallanPdf(@PathParam("challanNumber") String pChallanNumber) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getEpbgChallanPdf : challanNumber : " + pChallanNumber);

		try {
			IEpbgService iEpbgService = new EpbgServiceImpl();
			return iEpbgService.getEpbgChallanPdf(pChallanNumber);
		} catch (Exception e) {
			logger.fatal("Exception in getEpbgChallanPdf : ", e);
			ResponseBuilder lResponse = Response.serverError();
			return lResponse.build();
		}
	}

	@POST
	@Path("/getTaxPercentageByChallan")
	public String getTaxPercentageByChallan(String pChallanDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getTaxPercentageByChallan : pChallanDetails : " + pChallanDetails);

		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pChallanDetails)) {
			try {
				JSONObject lJsonObject = new JSONObject(pChallanDetails);
				String lChallanNumber = lJsonObject.getString("challan_number");
				String lState = lJsonObject.getString("state");
				IEpbgService lEpbgService = new EpbgServiceImpl();
				lResponse = lEpbgService.getTaxPercentageByChallan(lChallanNumber, lState);
			} catch (Exception e1) {
				logger.fatal("Exception in getTaxPercentageByChallan : ", e1);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e1.getMessage());
				} catch (JSONException e2) {
					logger.fatal("JSONException in getTaxPercentageByChallan : ", e2);
				}
			}
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving getTaxPercentageByChallan : lResponse : " + lResponse);

		return lResponse.toString();
	}

	@POST
	@Path("/initiateChallanPayment")
	public String initiateChallanPayment(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in initiateChallanPayment : pInputDetails : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pInputDetails)) {
			try {
				IEpbgService lEpbgService = new EpbgServiceImpl();
				lResponse = lEpbgService.initiateChallanPayment(pInputDetails);
			} catch (Exception e1) {
				logger.fatal("Exception in initiateChallanPayment : ", e1);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e1.getMessage());
				} catch (JSONException e2) {
					logger.fatal("JSONException in initiateChallanPayment : ", e2);
				}
			}
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving initiateChallanPayment : lResponse : " + lResponse);

		return lResponse.toString();
	}

	@POST
	@Path("/updateChallanPaymentStatusByJsonResponse")
	public String updateChallanPaymentStatusByJsonResponse(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in updateChallanPaymentStatusByJsonResponse : pInputDetails : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pInputDetails)) {
			try {
				IEpbgService lEpbgService = new EpbgServiceImpl();
				lResponse = lEpbgService.updateChallanPaymentStatusByJsonResponse(pInputDetails);
			} catch (Exception e1) {
				logger.fatal("Exception in updateChallanPaymentStatusByJsonResponse : ", e1);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e1.getMessage());
				} catch (JSONException e2) {
					logger.fatal("JSONException in updateChallanPaymentStatusByJsonResponse : ", e2);
				}
			}
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving updateChallanPaymentStatusByJsonResponse : lResponse : " + lResponse);

		return lResponse.toString();
	}

	@GET
	@Produces("application/pdf")
	@Path("/epbgchallanpaymentreceipt/{id}")
	public Response getEpbgChallanPaymentReceipt(@PathParam("id") String pChallanNumber) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getEpbgChallanPaymentReceipt : id : " + pChallanNumber);

		try {
			IEpbgService lIEpbgService = new EpbgServiceImpl();
			return lIEpbgService.getEpbgChallanPaymentReceipt(pChallanNumber);
		} catch (Exception e) {
			logger.fatal("Exception in getEpbgChallanPaymentReceipt : ", e);
			ResponseBuilder lResponse = Response.serverError();
			return lResponse.build();
		}
	}
}
