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

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.service.IndiaPostServiceImpl;
import com.idal.gem.tools.WorkflowConstants;

/**
 * 
 * @author Intellect Design Arena
 * @since 1.0
 * @version 1.0
 *
 */
@Path("/ipws")
public class IndiaPostService {
	private static final Logger logger = LogManager.getLogger(IndiaPostService.class.getName());

	@POST
	@Path("/searchPincode")
	public String searchPincode(String request) {
		logger.info("Entering in IndiaPostService searchPincode");
		JSONObject response = new JSONObject();
		try {
			response = new IndiaPostServiceImpl().searchPincode(request);
		} catch (Exception ex) {
			logger.fatal("Exception in IndiaPostService searchPincode :: ", ex);
			try {
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.STATUS_FAIL);
				response.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
			} catch (JSONException e) {
				logger.fatal("JSONException in IndiaPostService searchPincode :: " + e.getMessage());
			}
		}
		logger.info("Leaving IndiaPostService searchPincode");
		return response.toString();
	}

	@POST
	@Path("/retrieveTariff")
	public String retrieveTariff(String request) {
		logger.info("Entering in IndiaPostService retrieveTariff");
		JSONObject response = new JSONObject();
		try {
			response = new IndiaPostServiceImpl().retrieveTariff(request);
		} catch (Exception ex) {
			logger.fatal("Exception in IndiaPostService retrieveTariff :: ", ex);
			try {
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.STATUS_FAIL);
				response.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
			} catch (JSONException e) {
				logger.fatal("JSONException in IndiaPostService retrieveTariff " + e.getMessage());
			}
		}
		logger.info("Leaving IndiaPostService retrieveTariff");
		return response.toString();
	}

	@POST
	@Path("/booking")
	public String bookParcel(String request) {
		logger.info("Entering in IndiaPostService bookParcel");
		JSONObject response = new JSONObject();
		try {
			response = new IndiaPostServiceImpl().bookParcel(request);
		} catch (Exception ex) {
			logger.fatal("Exception in IndiaPostService bookParcel :: ", ex);
			try {
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.STATUS_FAIL);
				response.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
			} catch (JSONException e) {
				logger.fatal("JSONException in IndiaPostService bookParcel :: " + e.getMessage());
			}
		}
		logger.info("Leaving IndiaPostService bookParcel");
		return response.toString();
	}

	@GET
	@Path("/fetch/{organizationId}")
	public String fetchDetails(@PathParam("organizationId") String organizationId) {
		logger.info("Entering in IndiaPostService fetchDetails");
		JSONObject response = new JSONObject();
		try {
			response = new IndiaPostServiceImpl().fetchDetails(organizationId);
		} catch (Exception ex) {
			logger.fatal("Exception in IndiaPostService fetchDetails :: ", ex);
			try {
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.STATUS_FAIL);
				response.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
			} catch (JSONException e) {
				logger.fatal("JSONException in IndiaPostService fetchDetails :: " + e.getMessage());
			}
		}
		logger.info("Leaving IndiaPostService fetchDetails");
		return response.toString();
	}

	@GET
	@Path("/track/{articleNumber}")
	public String trackArticle(@PathParam("articleNumber") String articleNumber) {
		logger.info("Entering in IndiaPostService trackArticle");
		JSONObject response = new JSONObject();
		try {
			response = new IndiaPostServiceImpl().trackArticle(articleNumber);
		} catch (Exception ex) {
			logger.fatal("Exception in IndiaPostService trackArticle :: ", ex);
			try {
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.STATUS_FAIL);
				response.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
			} catch (JSONException e) {
				logger.fatal("JSONException in IndiaPostService trackArticle :: " + e.getMessage());
			}
		}
		logger.info("Leaving IndiaPostService trackArticle");
		return response.toString();
	}

	@GET
	@Path("/cancel/{articleNumber}")
	public String cancelBooking(@PathParam("articleNumber") String articleNumber) {
		logger.info("Entering in IndiaPostService cancelBooking");
		JSONObject response = new JSONObject();
		try {
			response = new IndiaPostServiceImpl().cancelBooking(articleNumber);
		} catch (Exception ex) {
			logger.fatal("Exception in IndiaPostService cancelBooking :: ", ex);
			try {
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.STATUS_FAIL);
				response.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
			} catch (JSONException e) {
				logger.fatal("JSONException in IndiaPostService cancelBooking :: " + e.getMessage());
			}
		}
		logger.info("Leaving IndiaPostService cancelBooking");
		return response.toString();
	}

	@POST
	@Path("/label")
	public String downloadLabel(String request) {
		logger.info("Entering in IndiaPostService downloadLabel");
		JSONObject response = new JSONObject();
		try {
			response = new IndiaPostServiceImpl().downloadLabel(request);
		} catch (Exception ex) {
			logger.fatal("Exception in IndiaPostService downloadLabel :: ", ex);
			try {
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				response.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
			} catch (JSONException e) {
				logger.fatal("JSONException in IndiaPostService downloadLabel :: " + e.getMessage());
			}
		}
		logger.info("Leaving IndiaPostService downloadLabel");
		return response.toString();
	}
}