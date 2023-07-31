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
public class WaitingForPaymentConfirmation implements IWorkflowEvent {

	private static final Logger logger = LogManager.getLogger(WaitingForPaymentConfirmation.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		if (StringUtils.isNotBlank(pEntity.getWfStage())
				&& pEntity.getWfStage()
						.equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER)
				&& StringUtils.isNotBlank(pEntity.getWfAction())
				&& pEntity.getWfAction().equalsIgnoreCase(WorkflowConstants.GEMORDER_ACTION_PAYMENT_PENDING)) {
			this.orderCancellationRejectBySeller(pEntity);
		}
	}

	public void orderCancellationRejectBySeller(WFEntity pEntity) {
		Order lOrderEntity = (Order) pEntity;
		String lContractNumber = lOrderEntity.getContract().getNumber();
		String lReason = lOrderEntity.getSellerResponseOnCancellationRequest();
		JSONObject lInputJSON = new JSONObject();
		try {
			JSONObject lPayload = new JSONObject();
			lPayload.put(WorkflowConstants.DB_CONTRACT_NUMBER, lContractNumber);
			lPayload.put(LiteralConstants.CANCELLATION_RESPONSE, LiteralConstants.REJECTED);
			lPayload.put(WorkflowConstants.REASON, lReason);

			lInputJSON.put(WorkflowConstants.PAYLOAD, lPayload);
			lInputJSON.put(WorkflowConstants.AUTH_TOKEN, ConfigReader.getProperty(WorkflowConstants.INFI_AUTH_TOKEN));

			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			String url = ConfigReader.getProperty("infi_url_seller_response_on_order_cancellation");

			String queryInsertOrderNotification = QueryHelper.getQueryByName(WorkflowConstants.INSERT_ORDER_NOTIFICATION);
			List<String> queryParams = new ArrayList<String>();
			queryParams.add(lInputJSON.getJSONObject(WorkflowConstants.PAYLOAD).getString(WorkflowConstants.DB_CONTRACT_NUMBER));
			queryParams.add(url);
			queryParams.add(lInputJSON.toString());
			queryParams.add("");
			queryParams.add(WorkflowConstants.NEW);
			queryParams.add("SellerResponseOnOrderCancellation");

			int rowInsert = lmDataAccessObject.executeUpdate(queryInsertOrderNotification, queryParams);
			if (rowInsert < 0) {
				logger.fatal("No row is inserted for this notification ");
			}
		} catch (JSONException jsonException) {
			logger.fatal("Exception while prepare json to send in notification : ", jsonException);
		} catch (SystemException systemException) {
			logger.fatal("Exception while getting property from data base : ", systemException);
		} catch (Exception exception) {
			logger.fatal("Exception while putting data in to order notification table : ", exception);
		}
	}
}
