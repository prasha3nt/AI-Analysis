package com.idal.gem.tools;

import org.apache.logging.log4j.Logger;

public class LoggerUtility {
	
	private LoggerUtility() {
	    throw new IllegalStateException("Logger Utility class");
	  }


	public static void printDebugLog(Logger pLogger, String pMessage, Object... pArgs) {
		if (pLogger.isDebugEnabled()) {
			pLogger.debug(String.format(pMessage, pArgs));
		}
	}

}
