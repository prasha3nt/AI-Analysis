/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.polaris.tools;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import javax.ejb.EJBContext;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * 
 */
public class DBResourceUtil {
	private static final Logger logger = LogManager.getLogger(DBResourceUtil.class.getName());

	public static final void closeResource(Object pObj) {
		if (pObj == null) {
			return;
		}
		try {
			if (pObj instanceof java.sql.Connection) {
				if (!((java.sql.Connection) pObj).isClosed())
					((java.sql.Connection) pObj).close();
				// if(mLog.isDebugEnabled()) mLog.debug("Connection Closed " + pObj);
			} else if (pObj instanceof java.sql.Statement) {
				/* PrepareStatement is subtype of statement */
				((java.sql.Statement) pObj).close();
				// if(mLog.isDebugEnabled()) mLog.debug("Statement Closed " + pObj);
			} else if (pObj instanceof java.sql.ResultSet) {
				((java.sql.ResultSet) pObj).close();
				// if(mLog.isDebugEnabled()) mLog.debug("ResultSet Closed " + pObj);
			}
		} catch (Exception e) {
			logger.fatal("Exception while closing resource in DBResourceUtil", e);
		}
	}

	public static String logPreparedStatement(String pSQLStmt, Object pValues[]) {
		String lTempStr = null;
		StringBuffer lLogStmt = new StringBuffer();
		int j = 0;
		int lIndex = 0;
		for (int i = 0; i < pValues.length; i++) {
			lIndex = pSQLStmt.indexOf("?", j);
			if (lIndex == -1)
				break;
			lTempStr = pSQLStmt.substring(j, lIndex);
			lLogStmt.append(lTempStr).append(pValues[i].toString());
			j = lIndex + 1;
		}
		lIndex = pSQLStmt.lastIndexOf("?");
		lTempStr = pSQLStmt.substring(lIndex + 1);
		lLogStmt.append(lTempStr);
		return lLogStmt.toString();
	}

	public static String logPreparedStatement(String pSQLStmt, String pValues[]) {
		String lTempStr = null;
		StringBuffer lLogStmt = new StringBuffer();
		int j = 0;
		int lIndex = 0;
		for (int i = 0; i < pValues.length; i++) {
			lIndex = pSQLStmt.indexOf("?", j);
			if (lIndex == -1)
				break;
			lTempStr = pSQLStmt.substring(j, lIndex);
			lLogStmt.append(lTempStr).append(pValues[i]);
			j = lIndex + 1;
		}

		lIndex = pSQLStmt.lastIndexOf("?");
		lTempStr = pSQLStmt.substring(lIndex + 1);
		lLogStmt.append(lTempStr);
		return lLogStmt.toString();
	}
	// 1.1 Begin
	/*
	 * public static final void closeResource(Object pObj, boolean pStatus) {
	 * if(pObj == null){ return; } try{
	 * 
	 * if(PropertiesReader.getProperty(OWConstants.EJB_ENABLE).equalsIgnoreCase("N")
	 * ) { if( pStatus == true ) ((Connection)pObj).commit(); else
	 * ((Connection)pObj).rollback(); }
	 * 
	 * ((Connection)pObj).close(); } catch(Exception e){
	 * mLog.fatal("Exception while closing resource in DBResourceUtil",e); } }
	 */
	/*
	 * public static final void closeResource(Object pObj, boolean pError, boolean
	 * pEjb) { mLog.debug("Inside closeResource pError = "+ pError + " pEjb = "+
	 * pEjb); if(pObj == null){ return; } try{ if(!pEjb ) { if(pError)
	 * ((Connection)pObj).rollback(); else ((Connection)pObj).commit();
	 * 
	 * } ((Connection)pObj).close(); } catch(Exception e){
	 * mLog.fatal("Exception while closing resource in DBResourceUtil",e); } }
	 */

	public static final void setTransactionStatus(Connection pCon, EJBContext pSessionContext, boolean isError) {
		logger.debug("pSessionContext = " + pSessionContext + "  isError = " + isError + " pCon =" + pCon);

		try {
			if (pCon == null || pCon.isClosed()) {
				return;
			}
		} catch (SQLException se) {
			logger.fatal("SQLException: ", se);
		}
		if (pSessionContext == null) {
			logger.debug("Non EJB Call ");
			try {
				if (isError)
					pCon.rollback();
				else
					pCon.commit();
			} catch (Exception e) {
				logger.fatal("Exception while setting transaction status in DBResourceUtil", e);
			}
		} else {
			logger.debug("EJB Call");
			if (isError) {
				try {
					if (pSessionContext != null) {
						pSessionContext.setRollbackOnly();
					}
				} catch (Exception e) {
					logger.fatal("Exception while setting transaction status in DBResourceUtil", e);
				}
			}
		}
	}

	public static BigDecimal getNextSequenceId(Connection connection, String sequenceName)
			throws SQLException, Exception {
		StringBuffer lReqIdBuff;
		ResultSet lRst = null;
		Statement stmt = null;
		BigDecimal lSeqId = null;
		try {
			lReqIdBuff = new StringBuffer();
			lReqIdBuff = lReqIdBuff.append("select ");
			lReqIdBuff = lReqIdBuff.append(sequenceName);
			lReqIdBuff = lReqIdBuff.append(".nextval from dual");

			stmt = connection.createStatement();
			logger.debug("Query for sequence id: " + lReqIdBuff.toString());
			lRst = stmt.executeQuery(lReqIdBuff.toString());

			if (lRst.next()) {
				lSeqId = lRst.getBigDecimal(1);
			}
			logger.debug("lSeqId: " + lSeqId);
		} catch (SQLException e) {
			throw e;
		} catch (Exception e) {
			throw e;
		} finally {
			try {
				closeResource(lRst);
				closeResource(stmt);
			} catch (Exception e) {
			}
		}
		return lSeqId;
	}

	public static BigDecimal getRefNoAsJulianDate(Connection connection, String sequenceName)
			throws SQLException, Exception {
		StringBuffer lReqIdBuff;
		ResultSet lRst = null;
		Statement stmt = null;
		BigDecimal lSeqId = null;
		try {
			lReqIdBuff = new StringBuffer();
			lReqIdBuff = lReqIdBuff.append("SELECT '11' ");
			lReqIdBuff = lReqIdBuff.append("|| TO_CHAR(TO_DATE(SYSDATE,'dd/mm/yyyy'),'YY') ");
			lReqIdBuff = lReqIdBuff.append("|| TO_CHAR(TO_DATE(SYSDATE,'dd/mm/yyyy'),'DDD') ");
			lReqIdBuff = lReqIdBuff.append("|| TO_CHAR(").append(sequenceName).append(".NEXTVAL,'FM0999999999999') ");
			lReqIdBuff = lReqIdBuff.append("FROM DUAL");

			stmt = connection.createStatement();
			logger.debug("Query for getRefNoAsJulianDate: " + lReqIdBuff.toString());
			lRst = stmt.executeQuery(lReqIdBuff.toString());

			if (lRst.next()) {
				lSeqId = lRst.getBigDecimal(1);
			}
			logger.debug("getRefNoAsJulianDate ref id: " + lSeqId);
		} catch (SQLException e) {
			throw e;
		} catch (Exception e) {
			throw e;
		} finally {
			try {
				DBResourceUtil.closeResource(lRst);
				DBResourceUtil.closeResource(stmt);
			} catch (Exception e) {
			}
		}
		return lSeqId;
	}
}