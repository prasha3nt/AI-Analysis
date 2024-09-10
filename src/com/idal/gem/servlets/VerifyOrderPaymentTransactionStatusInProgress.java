package com.idal.gem.servlets;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

<<<<<<< HEAD
import com.idal.gem.constants.LiteralConstants;
=======
>>>>>>> preprod.gcc
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.StringUtils;
import com.polaris.tools.LMDataAccessObject;

/**
 * @author Rishabh G
 * @since 1.0
 * @version 1.0 Servlet implementation class VerifyOrderPaymentTransactionStatusInProgress
 */
@WebServlet("/VerifyOrderPaymentTransactionStatusInProgress")
public class VerifyOrderPaymentTransactionStatusInProgress extends HttpServlet {
	private static final long serialVersionUID = -9162214897493911476L;
	private static final Logger LOGGER = LogManager.getLogger(VerifyOrderPaymentTransactionStatusInProgress.class.getName());

	/**
     * @see HttpServlet#HttpServlet()
     */
    public VerifyOrderPaymentTransactionStatusInProgress() {
        super();
    }

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse response)
	 */
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		doPost(request, response);
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse response)
	 */
	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		this.verifyPaymentStatusInProgress();
	}

	private void verifyPaymentStatusInProgress() {
		LoggerUtility.printDebugLog(LOGGER, "Starting verify order  transaction status in progress");
		StringBuilder lQuery = new StringBuilder();
<<<<<<< HEAD
		//GEMPRODSUP-17014 start
		//String lTimeFrame = ConfigReader.getProperty("PAYMENT_AUTO_CANCEL_TIME_FRAME");
		//lQuery.append("select PAYMENT_ID,BANK_TRANSACTION_ID,CONTRACT_NUMBER,BILL_NUMBER,PAYMENT_GATEWAY_NAME,AMOUNT,BUYER_ID,REQUEST_DATE,AMOUNT,BUYER_ID,TRANSACTION_DATE,RESPONSE,TRANSACTION_STATUS FROM ORDER_PAYMENT_TRANSACTION WHERE (TRANSACTION_STATUS = ?) AND MODIFIEDON <= now() - INTERVAL 30 MINUTE and REQUEST_DATE >= date(NOW() - INTERVAL ");
		//lQuery.append(lTimeFrame);
		//lQuery.append(")");
		String lLimit = ConfigReader.getProperty("INPROGRESS_CRON_LIMIT");
		lQuery.append("select PAYMENT_ID,BANK_TRANSACTION_ID,CONTRACT_NUMBER,BILL_NUMBER,PAYMENT_GATEWAY_NAME,AMOUNT,BUYER_ID,REQUEST_DATE,AMOUNT,BUYER_ID,TRANSACTION_DATE,RESPONSE,TRANSACTION_STATUS FROM ORDER_PAYMENT_TRANSACTION WHERE (TRANSACTION_STATUS = ?) order by MODIFIEDON desc limit ");
		lQuery.append(lLimit);
		List<String> lQueryParam = new ArrayList<>();
		lQueryParam.add("InProgress");
		//GEMPRODSUP-17014 end
=======
		String lTimeFrame = ConfigReader.getProperty("PAYMENT_AUTO_CANCEL_TIME_FRAME");
		lQuery.append("select PAYMENT_ID,BANK_TRANSACTION_ID,CONTRACT_NUMBER,BILL_NUMBER,PAYMENT_GATEWAY_NAME,AMOUNT,BUYER_ID,REQUEST_DATE,AMOUNT,BUYER_ID,TRANSACTION_DATE,RESPONSE,TRANSACTION_STATUS FROM ORDER_PAYMENT_TRANSACTION WHERE (TRANSACTION_STATUS = ?) AND MODIFIEDON <= now() - INTERVAL 30 MINUTE and REQUEST_DATE >= date(NOW() - INTERVAL ");
		lQuery.append(lTimeFrame);
		lQuery.append(")");
		List<String> lQueryParam = new ArrayList<>();
		lQueryParam.add("InProgress");
>>>>>>> preprod.gcc
		String lClientId = ConfigReader.getProperty("PAYMENT_GATEWAY_CLIENT_ID");
		String lClientToken = ConfigReader.getProperty("PAYMENT_GATEWAY_CLIENT_TOKEN");
		String lUrlPaymentStatus = ConfigReader.getProperty("PAYMENT_GATEWAY_STATUSAPI_URL");
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			lConnection = ServiceUtil.getInstance().getConnection();
			lmDataAccessObject.setConnection(lConnection);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery.toString(), lQueryParam);
			VerifyOrderPaymentTransactionStatus lVerifyOrderPaymentStatus = new VerifyOrderPaymentTransactionStatus();
			if (StringUtils.isNotEmpty(lDataList)) {
				for (HashMap<String, Object> lRow : lDataList) {
					lVerifyOrderPaymentStatus.makeApiCall(lRow, lClientId, lClientToken, lUrlPaymentStatus);
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Error while executing verify order payment transaction status", e);
		} finally {
			if (lConnection != null) {
				try {
					lConnection.close();
				} catch (SQLException e) {
					LOGGER.fatal("Unable to close connection in verify order payment transaction status servlet", e);
				}
				lConnection = null;
				lmDataAccessObject.setConnection(null);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "Finished Verify order payment transaction status");
	}

}
