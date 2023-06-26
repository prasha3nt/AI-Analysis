/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.ws;

import java.io.File;
import java.util.Date;

import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.ResponseBuilder;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jboss.resteasy.plugins.providers.multipart.MultipartFormDataInput;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.interfaces.IExcelService;
import com.idal.gem.service.ExcelServiceImpl;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
@Path("/excel")
public class ExcelService {

	private static final Logger logger = LogManager.getLogger(ExcelService.class.getName());

	@GET
	@Path("/downloadConsumableExcelSheet")
	@Produces("application/vnd.ms-excel")
	public Response downloadConsumableExcelSheet(
			@QueryParam("contract_number") String pContractNumber,
			@QueryParam("consignee_arx_id") String pConsigneeArxId,
			@QueryParam("order_item_id") String pOrderItemId) {

		if (logger.isDebugEnabled())
			logger.debug("Entering in downloadConsumableExcelSheet : pContractNumber : " + pContractNumber
					+ " : pConsigneeArxId : " + pConsigneeArxId + " : pOrderItemId : " + pOrderItemId);

		ResponseBuilder lResponse = Response.status(Response.Status.BAD_REQUEST);
		lResponse.expires(new Date());

		if (StringUtils.isNotBlank(pContractNumber) && StringUtils.isNotBlank(pConsigneeArxId)
				&& StringUtils.isNotBlank(pOrderItemId)) {
			JSONObject lConsumableDetailJson = new JSONObject();
			try {
				lConsumableDetailJson.put(LiteralConstants.CONTRACT_NUMBER, pContractNumber);
				lConsumableDetailJson.put(LiteralConstants.CONSIGNEE_ARX_ID, pConsigneeArxId);
				lConsumableDetailJson.put(WorkflowConstants.ORDER_ITEM_ID, pOrderItemId);
			} catch (JSONException e) {
				logger.fatal("Exception in downloadConsumableExcelSheet : ", e);
			}
			IExcelService iExcelService = new ExcelServiceImpl();
			File lFile = iExcelService.downloadConsumableExcelSheet(lConsumableDetailJson);
			if (lFile != null) {
				lResponse = Response.ok((Object) lFile);
				lResponse.header(LiteralConstants.CONTENT_DISPOSITION, "attachment; filename=consumable-excel-sheet.xlsx");
			} else {
				lResponse.status(Response.Status.INTERNAL_SERVER_ERROR);
			}
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving downloadConsumableExcelSheet : lResponse : " + lResponse);

		return lResponse.build();
	}

	@POST
	@Path("/uploadConsumableExcelSheet")
	@Consumes(MediaType.MULTIPART_FORM_DATA)
	@Produces("application/json")
	public Response uploadConsumableExcelSheet(MultipartFormDataInput pMultipartFormDataInput) throws JSONException {
		if (logger.isDebugEnabled())
			logger.debug( "Entering in uploadConsumableExcelSheet : pMultipartFormDataInput  :" + pMultipartFormDataInput);

		ResponseBuilder lResponse = null;
		if (pMultipartFormDataInput != null) {
			IExcelService iExcelService = new ExcelServiceImpl();
			iExcelService.uploadConsumableExcelSheet(pMultipartFormDataInput);
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving uploadConsumableExcelSheet : lResponse  :" + lResponse);

		return null;
	}
}
