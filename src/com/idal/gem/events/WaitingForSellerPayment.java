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
import java.util.Date;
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
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author AshishD
 * @since 1.0
 * @version 1.0
 *
 */
public class WaitingForSellerPayment implements IWorkflowEvent {

	private static final Logger logger = LogManager.getLogger(WaitingForSellerPayment.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		if (StringUtils.isNotBlank(pEntity.getWfAction())
				&& pEntity.getWfAction().equalsIgnoreCase(WorkflowConstants.GEMORDER_ACTION_PAYMENT_NOT_INITIATED)) {
			this.orderCancellationRejectBySeller(pEntity);
		}else if(pEntity.getStageCaption().equalsIgnoreCase("Order Accepted") && StringUtils.isEmpty(pEntity.getWfAction())){
			this.OrderAccepted(pEntity);
		}
	}

	public void orderCancellationRejectBySeller(WFEntity pEntity) {
		Order orderFormEntity = (Order) pEntity;
		String contractNumber = orderFormEntity.getContract().getNumber();
		String reason = orderFormEntity.getSellerResponseOnCancellationRequest();
		JSONObject inputJSON = new JSONObject();
		try {
			JSONObject payload = new JSONObject();
			payload.put(WorkflowConstants.DB_CONTRACT_NUMBER, contractNumber);
			payload.put(LiteralConstants.CANCELLATION_RESPONSE, LiteralConstants.REJECTED);
			payload.put(WorkflowConstants.REASON, reason);

			inputJSON.put(WorkflowConstants.PAYLOAD, payload);
			inputJSON.put(WorkflowConstants.AUTH_TOKEN, ConfigReader.getProperty(WorkflowConstants.INFI_AUTH_TOKEN));

			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			String url = ConfigReader.getProperty("infi_url_seller_response_on_order_cancellation");

			String queryInsertOrderNotification = QueryHelper.getQueryByName(WorkflowConstants.INSERT_ORDER_NOTIFICATION);
			List<String> queryParams = new ArrayList<String>();
			queryParams.add(inputJSON.getJSONObject(WorkflowConstants.PAYLOAD).getString(WorkflowConstants.DB_CONTRACT_NUMBER));
			queryParams.add(url);
			queryParams.add(inputJSON.toString());
			queryParams.add("");
			queryParams.add(WorkflowConstants.NEW);
			queryParams.add("SellerResponseOnOrderCancellation");

			int rowInsert = lmDataAccessObject.executeUpdate(queryInsertOrderNotification, queryParams);
			if (rowInsert < 0) {
				logger.fatal("No row is inserted for this notification ");
			}
		} catch (JSONException jsonException) {
			logger.fatal("Exception while preparejson to send in notification", jsonException);
		} catch (SystemException systemException) {
			logger.fatal("Exception while getting property from data base :: ", systemException);
		} catch (Exception exception) {
			logger.fatal(
					"Exception while putting data in to order notification table :: HINT:- Data base exception :: ",
					exception);
		}
	}
	
	public void OrderAccepted(WFEntity pEntity) {
		Order lOrder = (Order) pEntity;
		try {
			JSONObject lJsonInfiRequest = new JSONObject();
			lJsonInfiRequest.put(WorkflowConstants.DB_CONTRACT_NUMBER, lOrder.getContract().getNumber());
			lJsonInfiRequest.put(LiteralConstants.ACCEPTANCE_DATE, StringUtils.getDateAsString(new Date()));
			JSONObject lJsonOrderAcceptance = new JSONObject();
			String infiAuthToken = ConfigReader.getProperty(WorkflowConstants.INFI_AUTH_TOKEN);
			lJsonOrderAcceptance.put(WorkflowConstants.AUTH_TOKEN, infiAuthToken);
			lJsonOrderAcceptance.put(WorkflowConstants.PAYLOAD, lJsonInfiRequest);
			String infiOrderAcceptedURL = ConfigReader.getProperty(LiteralConstants.INFI_ORDER_ACCEPTED_URL);
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			
			String queryInsertOrderNotification = QueryHelper.getQueryByName(WorkflowConstants.INSERT_ORDER_NOTIFICATION);
			List<String> queryParams = new ArrayList<>();
			queryParams.add(lOrder.getNumber());
			queryParams.add(infiOrderAcceptedURL);
			queryParams.add(lJsonOrderAcceptance.toString());
			queryParams.add("");
			queryParams.add(WorkflowConstants.NEW);
			queryParams.add("orderAccept");
			int rowInsert = lmDataAccessObject.executeUpdate(queryInsertOrderNotification, queryParams);
			if (rowInsert != 1)
				throw new SystemException("301", new Throwable());
		} catch (JSONException jsonException) {
			logger.fatal("Exception while preparejson to send in notification", jsonException);
		} catch (SystemException systemException) {
			logger.fatal("Exception while getting property from data base :: ", systemException);
		} catch (Exception exception) {
			logger.fatal(
					"Exception while putting data in to order notification table :: HINT:- Data base exception :: ",
					exception);
		}
	}
}
