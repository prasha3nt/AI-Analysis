/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.events;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.constants.WfStatusConstants;
import com.idal.gem.entities.Buyer;
import com.idal.gem.entities.BuyerRating;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.SellerAmcLedgerMaster;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IOrderServiceHelper;
import com.idal.gem.interfaces.IRevenueService;
import com.idal.gem.interfaces.IUtlityWS;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.service.OrderServiceHelperImpl;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.service.RevenueServiceImpl;
import com.idal.gem.service.UtilityWsImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.JSONUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class OrderPartialCompleted implements IWorkflowEvent {

	private static final Logger logger = LogManager.getLogger(OrderPartialCompleted.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		if (pEntity.getWfAction()
				.equalsIgnoreCase(WorkflowConstants.WFACTION_ORDER_PARTIAL_COMPLETED)) {
			this.orderPartialCompleted(pEntity);
		}else if(pEntity.getWfAction()
				.equalsIgnoreCase(WorkflowConstants.WFACTION_PARTIAL_REQUEST_ACCEPTED_BY_SELLER)) {
			this.orderPartialCompletedForProduct(pEntity);
		}
	}

	private void orderPartialCompleted(WFEntity pEntity) {
		Order orderFormEntity = (Order) pEntity;
		String contractNumber = orderFormEntity.getContract().getNumber();
		String reason = orderFormEntity.getSellerResponseOnCancellationRequest();
		JSONObject inputJSON = new JSONObject();
		try {
			JSONObject payload = new JSONObject();
			payload.put(WorkflowConstants.DB_CONTRACT_NUMBER, contractNumber);
			payload.put(WorkflowConstants.REASON, reason);
			payload.put("order_status", "partially_fulfilled");
			inputJSON.put(WorkflowConstants.PAYLOAD, payload);
			inputJSON.put(WorkflowConstants.AUTH_TOKEN, ConfigReader.getProperty(WorkflowConstants.INFI_AUTH_TOKEN));

			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			String url = ConfigReader.getProperty("infi_url_seller_response_on_order_partial_compelte");

			String queryInsertOrderNotification = QueryHelper.getQueryByName(WorkflowConstants.INSERT_ORDER_NOTIFICATION);
			List<String> queryParams = new ArrayList<String>();
			queryParams.add(inputJSON.getJSONObject(WorkflowConstants.PAYLOAD).getString(WorkflowConstants.DB_CONTRACT_NUMBER));
			queryParams.add(url);
			queryParams.add(inputJSON.toString());
			queryParams.add("");
			queryParams.add(WorkflowConstants.NEW);
			queryParams.add(WorkflowConstants.WFACTION_ORDER_PARTIAL_COMPLETED);

			int rowInsert = lmDataAccessObject.executeUpdate(queryInsertOrderNotification, queryParams);
			if (rowInsert < 0) {
				logger.fatal("No row is inserted for this notification ", queryInsertOrderNotification, queryParams);
			}
		} catch (JSONException jsonException) {
			logger.fatal("Exception while preparejson to send in notification", jsonException);
		} catch (SystemException systemException) {
			logger.fatal("Exception while getting property from data base :: ", systemException);
		} catch (Exception exception) {
			logger.fatal("Exception while putting data in to ordernotification table : ", exception);
		}
	}
	
	private void orderPartialCompletedForProduct(WFEntity pEntity) {
		Order orderFormEntity = (Order) pEntity;
		String contractNumber = orderFormEntity.getContract().getNumber();
		String reason = orderFormEntity.getSellerResponseOnCancellationRequest();
		JSONObject inputJSON = new JSONObject();
		try {
			JSONObject payload = new JSONObject();
			payload.put(WorkflowConstants.DB_CONTRACT_NUMBER, contractNumber);
			payload.put(WorkflowConstants.REASON, reason);
			payload.put("order_status", "partially_fulfilled");
			payload.put(LiteralConstants.CANCELLATION_RESPONSE, LiteralConstants.ACCEPTED);
			inputJSON.put(WorkflowConstants.PAYLOAD, payload);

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
			queryParams.add("SellerResponseOnOrderPartialClouser");

			int rowInsert = lmDataAccessObject.executeUpdate(queryInsertOrderNotification, queryParams);
			if (rowInsert < 0) {
				logger.fatal("No row is inserted for this notification ", queryInsertOrderNotification, queryParams);
			}
		} catch (JSONException jsonException) {
			logger.fatal("Exception while preparejson to send in notification", jsonException);
		} catch (SystemException systemException) {
			logger.fatal("Exception while getting property from data base :: ", systemException);
		} catch (Exception exception) {
			logger.fatal("Exception while putting data in to ordernotification table : ", exception);
		}
	}
}
