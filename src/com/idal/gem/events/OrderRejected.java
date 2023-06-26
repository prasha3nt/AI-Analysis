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
public class OrderRejected implements IWorkflowEvent{
	
	private static final Logger logger = LogManager.getLogger(OrderRejected.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {

		if (logger.isDebugEnabled()) {
			logger.debug("Entering in OrderRejected execute :: WFEntity Details :: " + pEntity);			
		}
		try{
				Order lOrder = (Order) pEntity;
				JSONObject lJsonInfiRequest=new JSONObject();
				lJsonInfiRequest.put(LiteralConstants.CONTRACT_NUMBER, lOrder.getContract().getNumber());
				lJsonInfiRequest.put(WorkflowConstants.REASON, lOrder.getRejectionReason());
				JSONObject lJsonOrderRejected = new JSONObject();
				String infiAuthToken = ConfigReader.getProperty(WorkflowConstants.INFI_AUTH_TOKEN);
				lJsonOrderRejected.put(LiteralConstants.AUTH_TOKEN, infiAuthToken);
				lJsonOrderRejected.put(WorkflowConstants.PAYLOAD, lJsonInfiRequest);
				
				if(logger.isDebugEnabled())
					logger.debug("Infibeam JSON for order rejection" + lJsonInfiRequest);
				
				String infiOrderRejectedURL = ConfigReader.getProperty(LiteralConstants.INFI_ORDER_REJECTED_URL);
				
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				
				String queryInsertOrderNotification = QueryHelper.getQueryByName(WorkflowConstants.INSERT_ORDER_NOTIFICATION);
				List queryParams = new ArrayList<String>();
				queryParams.add(lOrder.getNumber());
				queryParams.add(infiOrderRejectedURL);
				queryParams.add(lJsonOrderRejected.toString());
				queryParams.add("");
				queryParams.add(WorkflowConstants.NEW);
				queryParams.add("orderReject");
				
				int rowInsert = lmDataAccessObject.executeUpdate(queryInsertOrderNotification, queryParams);
				if(rowInsert != 1){
					throw new SystemException("302",new Throwable());
				}
				
		}catch(Exception e){ 
			throw new SystemException("302",e);
		}

	}

}
