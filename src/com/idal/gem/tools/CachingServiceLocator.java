/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.tools;

import java.net.URL;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

import com.idal.gem.exception.SystemException;
import com.polaris.tools.HtConstants;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class CachingServiceLocator {
	private InitialContext ic;
	private Map<String, Object> cache;
	private static final String DEFAULT_DS_NAME = "java:/ofds";
	private static CachingServiceLocator me;

	static {
		try {
			me = new CachingServiceLocator();
		} catch (NamingException se) {
			throw new RuntimeException(se);
		}
	}

	private CachingServiceLocator() throws NamingException {
		ic = new InitialContext();
		cache = Collections.synchronizedMap(new HashMap<String, Object>());
	}

	public static CachingServiceLocator getInstance() {
		return me;
	}

	public Object lookup(String jndiName) throws NamingException, Exception {
		Object cachedObj = cache.get(jndiName);
		if (cachedObj == null) {
			try {
				if (ConfigReader.getProperty(HtConstants.INITIAL_CONTEXT) != null) {
					ic.addToEnvironment(Context.INITIAL_CONTEXT_FACTORY,
							ConfigReader.getProperty(HtConstants.INITIAL_CONTEXT));
				}
				if (ConfigReader.getProperty(HtConstants.PROVIDER_URL) != null) {
					ic.addToEnvironment(Context.PROVIDER_URL, ConfigReader.getProperty(HtConstants.PROVIDER_URL));
				}
				cachedObj = ic.lookup(jndiName);
			} catch (NamingException ne) {
				throw ne;
			} catch (Exception e) {
				throw e;
			}
			cache.put(jndiName, cachedObj);
		}
		return cachedObj;
	}

	/**
	 * This method obtains the datasource
	 * 
	 * @return the DataSource corresponding to the name parameter
	 */
	public DataSource getDataSource(String dataSourceName) throws NamingException, Exception {
		return (DataSource) lookup(dataSourceName);
	}

	public Connection getConnection() throws SystemException {
		Connection conn = null;
		String strDSName = ConfigReader.getDataSource();
		if (strDSName == null) {
			strDSName = DEFAULT_DS_NAME;
		}
		try {
			DataSource dataSource = getDataSource(strDSName);
			try {
				conn = dataSource.getConnection();
			} catch (SQLException e) {
				Object[] objects = new Object[1];
				objects[0] = e.getMessage();
				throw new SystemException("101", e);
			}
		} catch (SystemException lse) {
			throw lse;
		} catch (Exception e) {
			throw new SystemException("100", e);
		}
		return conn;
	}

	public Connection getConnectionByDS(String pDataSourceName) throws SystemException {
		Connection lConnection = null;
		if (!StringUtils.isNotBlank(pDataSourceName)) {
			pDataSourceName = DEFAULT_DS_NAME;
		}
		try {
			DataSource lDataSource = getDataSource(pDataSourceName);
			try {
				lConnection = lDataSource.getConnection();
			} catch (SQLException e) {
				Object[] objects = new Object[1];
				objects[0] = e.getMessage();
				throw new SystemException("101", e);
			}
		} catch (SystemException lse) {
			throw lse;
		} catch (Exception e) {
			throw new SystemException("100", e);
		}
		return lConnection;
	}

	/**
	 * This method obtains the URL
	 * 
	 * @return the URL value corresponding to the env entry name.
	 */
	public URL getUrl(String envName) throws NamingException, Exception {
		return (URL) lookup(envName);
	}

	/**
	 * This method obtains the boolean
	 * 
	 * @return the boolean value corresponding to the env entry such as
	 *         SEND_CONFIRMATION_MAIL property.
	 */
	public boolean getBoolean(String envName) throws NamingException, Exception {
		Boolean bool = (Boolean) lookup(envName);
		return bool.booleanValue();
	}

	/**
	 * This method obtains the String
	 * 
	 * @return the String value corresponding to the env entry name.
	 */
	public String getString(String envName) throws NamingException, Exception {
		return (String) lookup(envName);
	}
}
