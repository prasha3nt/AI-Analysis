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
public class WaitingForEpbgConfirmation implements IWorkflowEvent {

	private static final Logger LOGGER = LogManager.getLogger(WaitingForEpbgConfirmation.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in WaitingForEpbgConfirmation event : pEntity : " + pEntity);

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving WaitingForEpbgConfirmation event");
	}

}
