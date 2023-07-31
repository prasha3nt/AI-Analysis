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

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

@WebServlet("/AutoCancelOrderPaymentTransaction")
public class AutoCancelOrderPaymentTransaction extends HttpServlet{
	private static final long serialVersionUID = -263521245493911476L;
	private static final Logger LOGGER = LogManager.getLogger(AutoCancelOrderPaymentTransaction.class.getName());
	
	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public AutoCancelOrderPaymentTransaction() {
		super();
	}
	
	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		doPost(request, response);
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		autoCancelPaymentStatus();
	}

	public void autoCancelPaymentStatus() {
		LoggerUtility.printDebugLog(LOGGER, "Starting Auto Cancellation for payment transactions older than 7 days");
		StringBuilder lQuery = new StringBuilder();
		String lTimeFrame = ConfigReader.getProperty("PAYMENT_AUTO_CANCEL_TIME_FRAME");
		lQuery.append("select PAYMENT_ID,BANK_TRANSACTION_ID,CONTRACT_NUMBER,BILL_NUMBER,PAYMENT_GATEWAY_NAME,AMOUNT,BUYER_ID,REQUEST_DATE,AMOUNT,BUYER_ID,TRANSACTION_DATE,RESPONSE,TRANSACTION_STATUS FROM ORDER_PAYMENT_TRANSACTION WHERE (TRANSACTION_STATUS = ? OR TRANSACTION_STATUS = ?) and REQUEST_DATE < date(NOW() - INTERVAL ");
		lQuery.append(lTimeFrame);
	    lQuery.append(")");
	    List<String> lQueryParam = new ArrayList<>();
		lQueryParam.add(LiteralConstants.PENDING);
		lQueryParam.add("InProgress");
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			lConnection = ServiceUtil.getInstance().getConnection();
			lmDataAccessObject.setConnection(lConnection);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery.toString(), lQueryParam);
			String lContractNumber = null;
			IOrderService lOrderService = new OrderServiceImpl();
			if (StringUtils.isNotEmpty(lDataList)) {
				for(final HashMap<String, Object> lResultRow : lDataList) {
					if(lResultRow.containsKey(WorkflowConstants.DB_CONTACT_NUMBER_1) && lResultRow.get(WorkflowConstants.DB_CONTACT_NUMBER_1) != null) {
						lContractNumber = lResultRow.get(WorkflowConstants.DB_CONTACT_NUMBER_1).toString();
						lOrderService.cancelOrderPayment(lContractNumber,true);
					}
				}
			}
			
		}
		catch(Exception e ) {
			LOGGER.fatal("Error while executing auto cancel order payment transaction", e);
		}
		
		finally {
			if (lConnection != null) {
				try {
					lConnection.close();
				} catch (SQLException e) {
					LOGGER.fatal("Unable to close connection in auto cancel order payment transaction servlet", e);
				}
				lConnection = null;
				lmDataAccessObject.setConnection(null);
			}
		}
	}
}
