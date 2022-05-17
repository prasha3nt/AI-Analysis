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
import javax.ws.rs.QueryParam;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.service.IndiaPostServiceImpl;
import com.idal.gem.tools.WorkflowConstants;

/**
 * @author Intellect Design Arena
 */
@Path("/ipws")
public class IndiaPostService {
	
	/**
	 * Declaring variable for class logger.
	 */
	private static final Logger LOG = LogManager.getLogger(IndiaPostService.class.getName());

	/**
	 * API to retrieve data for pincodes, being searched from India Post.
	 * @param pRequest
	 * @return
	 */
	@POST
	@Path("/searchPincode")
	public String searchPincode(final String pRequest) {
		LOG.info("Entering in IndiaPostService searchPincode");
		JSONObject response = new JSONObject();
		try {
			response = new IndiaPostServiceImpl().searchPincode(pRequest);
		} catch (JSONException ex) {
			LOG.fatal("Exception in IndiaPostService searchPincode :: ", ex);
			try {
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.STATUS_FAIL);
				response.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
			} catch (JSONException e) {
				LOG.fatal("JSONException in IndiaPostService searchPincode :: " + e.getMessage());
			}
		}
		LOG.info("Leaving IndiaPostService searchPincode");
		return response.toString();
	}

	/**
	 * API to return tariff details based on the input dimensions provided.
	 * @param pRequest
	 * @return
	 */
	@POST
	@Path("/retrieveTariff")
	public String retrieveTariff(final String pRequest) {
		LOG.info("Entering in IndiaPostService retrieveTariff");
		
		JSONObject response = new JSONObject();
		try {
			response = new IndiaPostServiceImpl().retrieveTariff(pRequest);
		} catch (JSONException ex) {
			LOG.fatal("Exception in IndiaPostService retrieveTariff :: ", ex);
			try {
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.STATUS_FAIL);
				response.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
			} catch (JSONException e) {
				LOG.fatal("JSONException in IndiaPostService retrieveTariff " + e.getMessage());
			}
		}
		LOG.info("Leaving IndiaPostService retrieveTariff");
		return response.toString();
	}

	/**
	 * API to book - pick/drop a parcel from India post	
	 * @param pRequest
	 * @return
	 */
	@POST
	@Path("/booking")
	public String bookParcel(final String pRequest) {
		LOG.info("Entering in IndiaPostService bookParcel");
		JSONObject response = new JSONObject();
		try {
			response = new IndiaPostServiceImpl().bookParcel(pRequest);
		} catch (JSONException ex) {
			LOG.fatal("Exception in IndiaPostService bookParcel :: ", ex);
			try {
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.STATUS_FAIL);
				response.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
			} catch (JSONException e) {
				LOG.fatal("JSONException in IndiaPostService bookParcel :: " + e.getMessage());
			}
		}
		LOG.info("Leaving IndiaPostService bookParcel");
		return response.toString();
	}

	/**
	 * API to fetch details of parcels booked from India post for respective users.
	 * @param pOrganizationId
	 * @return
	 */
	@GET
	@Path("/fetch/{organizationId}")
	public String fetchDetails(@PathParam("organizationId") final String pOrganizationId) {
		LOG.info("Entering in IndiaPostService fetchDetails");
		JSONObject response = new JSONObject();
		try {
			response = new IndiaPostServiceImpl().fetchDetails(pOrganizationId);
		} catch (JSONException ex) {
			LOG.fatal("Exception in IndiaPostService fetchDetails :: ", ex);
			try {
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.STATUS_FAIL);
				response.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
			} catch (JSONException e) {
				LOG.fatal("JSONException in IndiaPostService fetchDetails :: " + e.getMessage());
			}
		}
		LOG.info("Leaving IndiaPostService fetchDetails");
		return response.toString();
	}

	/**
	 * API to track details of an article booked from India post.
	 * @param pArticleNumber
	 * @return
	 */
	@GET
	@Path("/track/{articleNumber}")
	public String trackArticle(@PathParam("articleNumber") final String pArticleNumber, @QueryParam("status") final String pStatus) {
		LOG.info("Entering in IndiaPostService trackArticle");
		JSONObject response = new JSONObject();
		try {
			response = new IndiaPostServiceImpl().trackArticle(pArticleNumber, pStatus, true);
		} catch (JSONException ex) {
			LOG.fatal("Exception in IndiaPostService trackArticle :: ", ex);
			try {
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.STATUS_FAIL);
				response.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
			} catch (JSONException e) {
				LOG.fatal("JSONException in IndiaPostService trackArticle :: " + e.getMessage());
			}
		}
		LOG.info("Leaving IndiaPostService trackArticle");
		return response.toString();
	}

	/**
	 * API to cancel booking of an article booked from India post.
	 * @param pArticleNumber
	 * @return
	 */
	@GET
	@Path("/cancel/{articleNumber}")
	public String cancelBooking(@PathParam("articleNumber") final String pArticleNumber) {
		LOG.info("Entering in IndiaPostService cancelBooking");
		JSONObject response = new JSONObject();
		try {
			response = new IndiaPostServiceImpl().cancelBooking(pArticleNumber, false);
		} catch (JSONException ex) {
			LOG.fatal("Exception in IndiaPostService cancelBooking :: ", ex);
			try {
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.STATUS_FAIL);
				response.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
			} catch (JSONException e) {
				LOG.fatal("JSONException in IndiaPostService cancelBooking :: " + e.getMessage());
			}
		}
		LOG.info("Leaving IndiaPostService cancelBooking");
		return response.toString();
	}

	/**
	 * API to to generate label for details of booking of an article from India post.
	 * @param pRequest
	 * @return
	 */
	@POST
	@Path("/label")
	public String downloadLabel(final String pRequest) {
		LOG.info("Entering in IndiaPostService downloadLabel");
		JSONObject response = new JSONObject();
		try {
			response = new IndiaPostServiceImpl().downloadLabel(pRequest);
		} catch (JSONException ex) {
			LOG.fatal("Exception in IndiaPostService downloadLabel :: ", ex);
			try {
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				response.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
			} catch (JSONException e) {
				LOG.fatal("JSONException in IndiaPostService downloadLabel :: " + e.getMessage());
			}
		}
		LOG.info("Leaving IndiaPostService downloadLabel");
		return response.toString();
	}
}