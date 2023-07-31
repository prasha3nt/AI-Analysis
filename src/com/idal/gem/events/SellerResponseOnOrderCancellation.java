/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.events;

import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class SellerResponseOnOrderCancellation implements IWorkflowEvent{
	
	Logger logger = LogManager.getLogger(SellerResponseOnOrderCancellation.class);

	@Override
	public void execute(WFEntity pEntity) throws SystemException 
	{
		Order pOrder = (Order) pEntity;
		if(logger.isDebugEnabled())
		{
			logger.debug("Entering in SellerResponseOnOrderCancellation ");
		}
		
		if(pEntity.getWfAction().equalsIgnoreCase(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER))
		{
			JSONObject dataToSend = getDataToSend(pOrder.getContract().getNumber(), LiteralConstants.ACCEPTED, pOrder.getSellerResponseOnCancellationRequest());
			putDataInNotificationTable(dataToSend);
		}
		
		if(pEntity.getWfAction().equalsIgnoreCase(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_REJECTED_BY_SELLER))
		{
			JSONObject dataToSend = getDataToSend(pOrder.getContract().getNumber(), LiteralConstants.REJECTED, pOrder.getSellerResponseOnCancellationRequest());
			putDataInNotificationTable(dataToSend);
		}
	}
	
	private JSONObject getDataToSend(String contractNumber, String cancellationResponse, String reason)
	{
		JSONObject lResponse = new JSONObject();
		try
		{
			JSONObject payload = new JSONObject();
			payload.put(WorkflowConstants.DB_CONTRACT_NUMBER, contractNumber);
			payload.put(LiteralConstants.CANCELLATION_RESPONSE, cancellationResponse);
			payload.put(WorkflowConstants.REASON, reason);

			lResponse.put(WorkflowConstants.PAYLOAD, payload);
			lResponse.put(WorkflowConstants.AUTH_TOKEN, ConfigReader.getProperty(WorkflowConstants.INFI_AUTH_TOKEN));
		}
		catch(JSONException jsonException)
		{
			logger.fatal("Exception while preparejson to send in notification");
		}
		return lResponse;
	}
	private void putDataInNotificationTable(JSONObject pNotificationData)
	{
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		String url = ConfigReader.getProperty("infi_url_seller_response_on_order_cancellation");
		try
		{
			String queryInsertOrderNotification = QueryHelper.getQueryByName(WorkflowConstants.INSERT_ORDER_NOTIFICATION);
			List<String> queryParams = new ArrayList<String>();
			queryParams.add(pNotificationData.getString(WorkflowConstants.DB_CONTRACT_NUMBER));
			queryParams.add(url);
			queryParams.add(pNotificationData.toString());
			queryParams.add("");
			queryParams.add(WorkflowConstants.NEW);
			queryParams.add("SellerResponseOnOrderCancellation");
			
			int rowInsert = lmDataAccessObject.executeUpdate(queryInsertOrderNotification, queryParams);
			if(rowInsert > 0)
			{
				logger.fatal("No row is inserted for this notification ");
			}
		}
		catch(JSONException jsonException)
		{
			logger.fatal("Exception while putting data in queryparams for LMD class", jsonException);
		}
		catch(Exception exception)
		{
			logger.fatal("Exception while putting data into ",exception);
		}
		
	}
}