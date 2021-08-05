/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.tools;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.idal.gem.ws.WorkflowService;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * 
 */
public class ConfigReader {
	private static final Logger logger = LogManager.getLogger(ConfigReader.class.getName());

	public static String getProperty(String pParam) {
		String lValue = null;
		try {
			lValue = WorkflowService.getInstance().getDBPropery(pParam);
		} catch (Exception e) {
			logger.info("could not find prop with key :  " + pParam);
		}
		return lValue;
	}

	public static String getQueryDetailsProperty(String pParam) {
		String lValue = null;
		try {
			lValue = WorkflowService.getInstance().getQueryDetailsProperty(pParam);
		} catch (Exception e) {
			logger.info("Exception in getQueryDetailsProperty : " + pParam);
		}
		return lValue;
	}

	public static String getDataSource() {
		return "java:/ofds";
	}
}