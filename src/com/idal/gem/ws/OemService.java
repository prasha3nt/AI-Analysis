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

import com.idal.gem.entities.OemSubscriptionDetails;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOemService;
import com.idal.gem.interfaces.IOrderServiceHelper;
import com.idal.gem.service.OemServiceImpl;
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
@Path("/oemws")
public class OemService {

	private static final Logger LOGGER = LogManager.getLogger(OemService.class.getName());

	@POST
	@Path("/getOemSubscriptionDetails")
	public String getOemSubscriptionDetails(String pInputDetails) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getOemSubscriptionDetails : pInputDetails : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		IOemService lIOemService = new OemServiceImpl();
		lResponse = lIOemService.getOemSubscriptionDetails(pInputDetails);

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getOemSubscriptionDetails : lResponse : " + lResponse);

		return lResponse.toString();
	}

	@POST
	@Path("/getTaxPercentageBySubscription")
	public String getTaxPercentageBySubscription(String pInputDetails) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getTaxPercentageBySubscription : pInputDetails : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pInputDetails)) {
			try {
				IOemService lIOemService = new OemServiceImpl();
				lResponse = lIOemService.getTaxPercentageBySubscription(pInputDetails);
			} catch (Exception e1) {
				LOGGER.fatal("Exception in getTaxPercentageBySubscription : ", e1);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e1.getMessage());
				} catch (JSONException e2) {
					LOGGER.fatal("JSONException in getTaxPercentageBySubscription : ", e2);
				}
			}
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getTaxPercentageBySubscription : lResponse : " + lResponse);

		return lResponse.toString();
	}

	@POST
	@Path("/initiateSubscriptionPayment")
	public String initiateSubscriptionPayment(String pInputDetails) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in initiateSubscriptionPayment : pInputDetails : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pInputDetails)) {
			try {
				IOemService lIOemService = new OemServiceImpl();
				lResponse = lIOemService.initiateSubscriptionPayment(pInputDetails);
			} catch (Exception e1) {
				LOGGER.fatal("Exception in initiateSubscriptionPayment : ", e1);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e1.getMessage());
				} catch (JSONException e2) {
					LOGGER.fatal("JSONException in initiateSubscriptionPayment : ", e2);
				}
			}
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving initiateSubscriptionPayment : lResponse : " + lResponse);

		return lResponse.toString();
	}

	@POST
	@Path("/updateSubscriptionPaymentStatusByJsonResponse")
	public String updateSubscriptionPaymentStatusByJsonResponse(String pInputDetails) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug(
					"Entering in updateSubscriptionPaymentStatusByJsonResponse : pInputDetails : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pInputDetails)) {
			try {
				IOemService lIOemService = new OemServiceImpl();
				lResponse = lIOemService.updateSubscriptionPaymentStatusByJsonResponse(pInputDetails);
			} catch (Exception e1) {
				LOGGER.fatal("Exception in updateSubscriptionPaymentStatusByJsonResponse : ", e1);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e1.getMessage());
				} catch (JSONException e2) {
					LOGGER.fatal("JSONException in updateSubscriptionPaymentStatusByJsonResponse : ", e2);
				}
			}
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving updateSubscriptionPaymentStatusByJsonResponse : lResponse : " + lResponse);

		return lResponse.toString();
	}

	@POST
	@Path("/getOemSubscriptionDetailsById")
	public String getOemSubscriptionDetailsById(String pOemSubscriptionDetails) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getOemSubscriptionDetailsById :: pOemSubscriptionDetails :: "
					+ pOemSubscriptionDetails);
		}
		JSONObject lResponse = new JSONObject();
		if (pOemSubscriptionDetails != null) {
			try {
				IOemService lIOemService = new OemServiceImpl();
				JSONObject lJsonObject = new JSONObject(pOemSubscriptionDetails);
				String lOemSubscriptionDetailsId = lJsonObject.getString("oem_subscription_details_id");
				OemSubscriptionDetails lOemSubscriptionDetails = null;
				if (lOemSubscriptionDetailsId != null) {
					lOemSubscriptionDetails = lIOemService.getOemSubscriptionDetailsById(lOemSubscriptionDetailsId);
				}
				if (lOemSubscriptionDetails != null) {
					String lStrOemSubscriptionDetails = StringUtils.convertEntityToJson(lOemSubscriptionDetails,
							OemSubscriptionDetails.class);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put("data", lStrOemSubscriptionDetails);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "oem_subscription_details_id not found");
				}
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in getOemSubscriptionDetailsById : ", syex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in getOemSubscriptionDetailsById : ", e);
				}
			} catch (Exception ex) {
				LOGGER.fatal("Exception in getOemSubscriptionDetailsById : ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in getOemSubscriptionDetailsById : ", e);
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving getOemSubscriptionDetailsById : response : " + lResponse.toString());
		}
		return lResponse.toString();
	}

	@GET
	@Produces("application/pdf")
	@Path("/oemsubscriptionpaymentreceipt/{id}")
	public Response getOemSubscriptionPaymentReceipt(@PathParam("id") String pOemSubscriptionDetailsId) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getOemSubscriptionPaymentReceipt : id : " + pOemSubscriptionDetailsId);

		try {
			IOemService lIOemService = new OemServiceImpl();
			return lIOemService.getOemSubscriptionPaymentReceipt(pOemSubscriptionDetailsId);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getOemSubscriptionPaymentReceipt : ", e);
			ResponseBuilder lResponse = Response.serverError();
			return lResponse.build();
		}
	}

	@POST
	@Path("/getOemSubscriptionDetailsByArxId")
	public String getOemSubscriptionDetailsByArxId(String pOemSubscriptionDetails) throws JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getOemSubscriptionDetailsByArxId :: pOemSubscriptionDetails :: "
					+ pOemSubscriptionDetails);
		}
		JSONObject lResponse = new JSONObject();
		if (pOemSubscriptionDetails != null) {
			IOemService lIOemService = new OemServiceImpl();
			JSONObject lJsonObject = new JSONObject(pOemSubscriptionDetails);
			String lArxSellerId = lJsonObject.getString("arx_seller_id");
			if (StringUtils.isNotBlank(lArxSellerId)) {
				lResponse = lIOemService.getOemSubscriptionDetailsByArxId(lArxSellerId);
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid seller id");
			}
		}

		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving getOemSubscriptionDetailsByArxId : response : " + lResponse.toString());
		}
		return lResponse.toString();
	}

	@POST
	@Path("/getOemTdsFy")
	public String getOemTdsFy(String pRequestData) {

		LoggerUtility.printDebugLog(LOGGER, "Entering in getOemTdsFy with value %s", pRequestData);

		JSONObject lResponse = new JSONObject();
		IOemService lIOemService = new OemServiceImpl();
		lResponse = lIOemService.getOemTdsFy(pRequestData);

		LoggerUtility.printDebugLog(LOGGER, "leaving getOemTdsFy with response: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/getOemFyTdsdetails")
	public String getOemFyTdsdetails(String pRequestData) {

		LoggerUtility.printDebugLog(LOGGER, "Entering in getOemFyTdsdetails with value %s", pRequestData);

		JSONObject lResponse = new JSONObject();
		IOemService lIOemService = new OemServiceImpl();
		lResponse = lIOemService.getOemFyTdsDetails(pRequestData);

		LoggerUtility.printDebugLog(LOGGER, "leaving getOemUploadTdsdetails with resposen: %s", lResponse);
		return lResponse.toString();
	}

	/* GEMFMT-1878 */
	@GET
	@Produces({ "application/pdf", "image/jpeg", "image/ief", "image/png", "image/jpg" })
	@Path("/oemTdsCertificate/{oemSubscriptionId}")
	public Response getOemTdsCertificate(@PathParam("oemSubscriptionId") String pOemSubscriptionId) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getOemTdsCertificate : %s", pOemSubscriptionId);
		try {
			IOemService lOIOemService = new OemServiceImpl();
			return lOIOemService.getOemTdsCertificate(pOemSubscriptionId);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getOemTdsCertificate : ", e);
			ResponseBuilder lResponse = Response.noContent();
			return lResponse.build();
		}
	}

	/* OEM Automation GEMFMT-1945 */
	@POST
	@Path("/getOemSubscriptionDetailsForAdmin")
	public String getOemSubscriptionDetailsForAdmin(String pRequestData) throws SystemException, JSONException {

		LoggerUtility.printDebugLog(LOGGER, "Entering in getOemSubscriptionPaymentDetails %s", pRequestData);

		IOemService lIOemService = new OemServiceImpl();
		JSONObject lResponse = lIOemService.getOemSubscriptionPaymentDetails(pRequestData);

		LoggerUtility.printDebugLog(LOGGER, "leaving getOemSubscriptionPaymentDetails with response: %s", lResponse);
		return lResponse.toString();
	}
	/* OEM Automation GEMFMT-1945 */

}