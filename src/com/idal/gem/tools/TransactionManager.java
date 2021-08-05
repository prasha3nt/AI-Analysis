/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved. 
 * 
 * These materials are confidential and proprietary to Intellect Design Arena 
 * Limited and no part of these materials should be reproduced, published, transmitted
 * or distributed in any form or by any means, electronic, mechanical, photocopying, 
 * recording or otherwise, or stored in any information storage or retrieval system 
 * of any nature nor should the materials be disclosed to third parties or used in any 
 * other manner for which this is not authorized, without the prior express written 
 * authorization of Intellect Design Arena Limited.
 * 
 */
package com.idal.gem.tools;

import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.transaction.Status;
import javax.transaction.UserTransaction;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.idal.gem.exception.SystemException;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * 
 *          This class provides a simple abstraction over the use of
 *          UserTrasnaction with a simple exception handling that will help
 *          create a cleaner code
 * 
 */
public class TransactionManager {
	private UserTransaction mTransaction;
	private boolean committed = false;
	private boolean isSubTransaction = false;

	/**
	 * Logger for this class
	 */
	private static final Logger logger = LogManager.getLogger(TransactionManager.class.getName());

	/**
	 * Begin a transaction
	 * 
	 * @throws DatabaseException
	 */
	public void begin() throws SystemException {
		if (mTransaction == null) {
			mTransaction = getTransaction();
		}
		try {
			if (Status.STATUS_NO_TRANSACTION == mTransaction.getStatus())
				mTransaction.begin();
			else
				isSubTransaction = true;
		} catch (Exception ex) {
			throw new SystemException("101", ex);
		}
		committed = false;
	}

	/**
	 * Commit the transaction.
	 * 
	 * @throws DatabaseException
	 */
	public void commit() throws SystemException {
		try {
			if (isSubTransaction) {
				// Sub transactions shouldn't commit the main transaction. So return.
				return;
			}
			if (mTransaction != null && !committed) {
				mTransaction.commit();
				committed = true;
			}
		} catch (Exception e) {
			throw new SystemException("101", e);
		}
	}

	/**
	 * Rollback the transaction. If the transaction is already committed, then this
	 * does not do anything.
	 */
	public void rollback() {
		try {
			if (isSubTransaction) {
				// Sub transactions shouldn't rollback the main transaction. So return.
				return;
			}
			if (mTransaction != null && !committed) {
				mTransaction.rollback();
			}
		} catch (Exception e) {
			logger.debug("Exception occured while rollback in transaction" + e.getMessage());
		}
	}

	/**
	 * Refactored method getUserTransaction and getRemoteTransaction into
	 * getTransaction(transactionType) transactionType should be as defined in the
	 * orbionedirect.properties, The earlier version (weblogic) of this code
	 * retrieve the usertxn directly by creating a InitialCOntext() without setting
	 * anyproperties this has been changed to create create the user transaction
	 * based on the jndiurl,provider,jndiname as defined in the
	 * orbionedirect.properties by doing this this method can be used in any app
	 * server just by changing the config.
	 * 
	 * @return UserTransaction, a valid usertransaction for the transactionType or
	 *         null, if any exception occurs
	 */
	private UserTransaction getTransaction() throws SystemException {
		UserTransaction userTxn = null;
		String cmName = "DataManager:getTransaction";

		try {
			// ConfigurationManager confMngr = ConfigurationManager.getInstance();
			// DBConfigurationDescriptor dbDesc = confMngr.getDBDescriptor();
			String jndiName = "java:comp/UserTransaction";

			InitialContext ic = new InitialContext();
			userTxn = (UserTransaction) ic.lookup(jndiName);

		} catch (NamingException e) {
			throw new SystemException("101", e);
		}
		return userTxn;
	}
}
