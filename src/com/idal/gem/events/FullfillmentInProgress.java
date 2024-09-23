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
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.constants.WfStatusConstants;
import com.idal.gem.entities.Buyer;
import com.idal.gem.entities.BuyerRating;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.OrderItem;
import com.idal.gem.entities.SellerAmcLedgerMaster;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IEpbgService;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IRevenueService;
import com.idal.gem.interfaces.IUtlityWS;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.service.EpbgServiceImpl;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.service.RevenueServiceImpl;
import com.idal.gem.service.UtilityWsImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.JSONUtility;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.ServiceUtil;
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
public class FullfillmentInProgress implements IWorkflowEvent {

	private static final Logger logger = LogManager.getLogger(FullfillmentInProgress.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		if (pEntity.getWfAction() != null && (pEntity.getWfAction()
				.equalsIgnoreCase(WorkflowConstants.WFACTION_PARTIAL_REQUEST_REJECTED_BY_SELLER))){
			this.orderCancellationRejectBySeller(pEntity);
		}
	}

	public void orderCancellationRejectBySeller(WFEntity pEntity) {
		Order orderFormEntity = (Order) pEntity;
		String contractNumber = orderFormEntity.getContract().getNumber();
		String reason = orderFormEntity.getSellerResponseOnCancellationRequest();
		JSONObject lAdditionalDetails = null;
		String sellerRemark="";
		if (!StringUtils.isEmpty(orderFormEntity.getAdditionalDetails())) {
			try {
				lAdditionalDetails = new JSONObject(orderFormEntity.getAdditionalDetails());
				sellerRemark=lAdditionalDetails.optString("seller_remark");
			} catch (JSONException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
		JSONObject inputJSON = new JSONObject();
		try {
			JSONObject payload = new JSONObject();
			payload.put(WorkflowConstants.DB_CONTRACT_NUMBER, contractNumber);
			payload.put(LiteralConstants.CANCELLATION_RESPONSE, LiteralConstants.REJECTED);
			payload.put(WorkflowConstants.REASON, reason);
			if(!StringUtils.isEmpty(sellerRemark)) {
				payload.put("rejection_remarks", sellerRemark);
			}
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
			queryParams.add("SellerResponseOnPartialCancellation");

			int rowInsert = lmDataAccessObject.executeUpdate(queryInsertOrderNotification, queryParams);
			if (rowInsert < 0) {
				logger.fatal("No row is inserted for this notification ");
			}
		} catch (JSONException jsonException) {
			logger.fatal("Exception while preparejson to send in notification");
		} catch (SystemException systemException) {
			logger.fatal("Exception while getting property from data base :: ", systemException);
		} catch (Exception exception) {
			logger.fatal(
					"Exception while putting data in to order notification table :: HINT:- Data base exception :: ",
					exception);
		}
	}
}
