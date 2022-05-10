package com.idal.gem.tools;

import org.apache.logging.log4j.Logger;

public class LoggerUtility {

	public static void printDebugLog(Logger pLogger, String pMessage, Object... pArgs) {
		if (pLogger.isDebugEnabled()) {
			pLogger.debug(String.format("Entering in getSellerBuyerDetailsAsAdmin pRequest: %s", pArgs));
		}
	}

}
