/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.tools;

import java.sql.Connection;
import java.util.Enumeration;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.concurrent.ConcurrentHashMap;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.idal.gem.dms.interfaces.IDMSConnector;
import com.idal.gem.exception.SystemException;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class ServiceUtil {

	private static final ServiceUtil serviceUtil = new ServiceUtil();
	private static final ConcurrentHashMap<String, Class> ClassCache = new ConcurrentHashMap<String, Class>();
	private static ResourceBundle rb = ResourceBundle.getBundle("beans", Locale.US);
	private static final Logger logger = LogManager.getLogger(ServiceUtil.class.getName());

	static {
		buildCache();
	}

	private ServiceUtil() {
	}

	public void clearCache() {
		ClassCache.clear();
		buildCache();
	}

	private static void buildCache() {
		Enumeration<String> lKeys = rb.getKeys();
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in buildCache :: lKeys :: " + lKeys);
		}
		String lClass = "";
		String lClassKey = "";
		Class lClazz;
		while (lKeys.hasMoreElements()) {
			lClassKey = lKeys.nextElement();
			lClass = rb.getString(lClassKey);
			if (lClass != null) {
				try {
					lClazz = Class.forName(lClass);
					ClassCache.put(lClassKey, lClazz);
				} catch (ClassNotFoundException e) {
					logger.fatal("Class Not found for bean : " + lClass, e);
				}
			}
		}
	}

	public static ServiceUtil getInstance() {
		return serviceUtil;
	}

	public Object getBean(String pCode) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getBean :: pCode :: " + pCode);
		}
		Class lClaszz = null;
		Object lObject = null;
		if (null == pCode || ClassCache.get(pCode) == null) {
			logger.fatal("Code is : " + pCode);
			throw new SystemException("110", new Throwable());
		} else {
			lClaszz = ClassCache.get(pCode);
			try {
				lObject = lClaszz.newInstance();
			} catch (InstantiationException e) {
				throw new SystemException("111", new Throwable());
			} catch (IllegalAccessException e) {
				throw new SystemException("112", new Throwable());
			}
		}
		return lObject;
	}

	public Connection getConnection() throws SystemException {
		Connection lConn = null;
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getConnection");
		}
		try {
			CachingServiceLocator lCachingServiceLocator = CachingServiceLocator.getInstance();
			lConn = lCachingServiceLocator.getConnection();
		} catch (Exception e) {
			logger.fatal("Exception in getConnection :: ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		}
		return lConn;
	}

	public Connection getConnectionByDS(String pDataSourceName) throws SystemException {
		Connection lConnection = null;
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getConnectionByDS : " + pDataSourceName);
		}
		try {
			CachingServiceLocator lCachingServiceLocator = CachingServiceLocator.getInstance();
			lConnection = lCachingServiceLocator.getConnectionByDS(pDataSourceName);
		} catch (Exception e) {
			logger.fatal("Exception in getConnectionByDS :: ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		}
		return lConnection;
	}

	public static IDMSConnector getDMSConnector() {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getDMSConnector");
		}
		String DmsImplClass = DmsConfigReader.getProperty("DmsImplClass");
		Object dmsConnector = null;
		if (DmsImplClass != null) {
			try {
				dmsConnector = Class.forName(DmsImplClass).newInstance();
			} catch (Exception e) {
				logger.fatal("Class Not found for bean : " + dmsConnector, e);
			}
		}
		return (IDMSConnector) dmsConnector;
	}
}
