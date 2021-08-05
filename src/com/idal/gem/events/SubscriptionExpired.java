/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.events;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.idal.gem.entities.OemSubscriptionDetails;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IWorkflowEvent;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class SubscriptionExpired implements IWorkflowEvent {
	
	private static final Logger logger = LogManager.getLogger(SubscriptionExpired.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		this.doSubscriptionExpired(pEntity);
	}

	private void doSubscriptionExpired(WFEntity pWfEntity) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in SubscriptionExpired : doSubscriptionExpired : pWfEntity : " + pWfEntity);
		}

		try {
			OemSubscriptionDetails lOemSubscriptionDetails = (OemSubscriptionDetails) pWfEntity;
			lOemSubscriptionDetails.setActive(false);
		} catch(Exception e) {
			logger.fatal("Exception in SubscriptionExpired : doSubscriptionExpired : ", e);
			throw new SystemException("", e);
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving SubscriptionExpired : doSubscriptionExpired : pWfEntity : " + pWfEntity);
		}
	}
}
