/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.interfaces;

import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public interface IWorkflowEvent {
	
	public void execute(WFEntity pEntity) throws SystemException;

}
