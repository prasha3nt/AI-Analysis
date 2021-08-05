/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.tools;

import java.util.Locale;
import java.util.ResourceBundle;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class DmsConfigReader {


	private static ResourceBundle rb = ResourceBundle.getBundle("DmsConnector", Locale.US);
	private static final Logger logger = LogManager.getLogger(ConfigReader.class.getName());

	public static String getProperty(String pParam) {
		String lValue = null;
		try {
			lValue = rb.getString(pParam);
		} catch (Exception e) {
			logger.info("could not find prop with key :  " + pParam);
		}
		return lValue;
	}


}
