package com.idal.gem.servlets;

import java.io.IOException;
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

import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.MailNotificationUtility;
import com.polaris.tools.LMDataAccessObject;

/**
 * Servlet implementation class
 * NonResponsedCancellationRequestByBuyerForServiceOrder
 */
@WebServlet("/AutoCancellationReminderForServiceOrder")
public class AutoCancellationReminderForServiceOrder extends HttpServlet {
	private static final long serialVersionUID = -7885754793972750623L;
	private static final Logger logger = LogManager.getLogger(AutoCancellationReminderForServiceOrder.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public AutoCancellationReminderForServiceOrder() {
		super();
	}

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		doPost(request, response);
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		LMDataAccessObject accessObject = new LMDataAccessObject();
		String pendingTimePeriod = ConfigReader
				.getProperty("BuyerCancelltionRequestAutoRejectionPeriodInHoursForServiceOrder");
		Integer pendingTime = (Integer.valueOf(pendingTimePeriod)) - 2;
		StringBuilder queryToGetOrders = new StringBuilder();
		queryToGetOrders.append("select contract_number from `order` where wfStage = ? ");
		queryToGetOrders.append("and wfStatus = ? and `offering_type` = 'services' ");
		queryToGetOrders.append(" and date(cancellation_request_by_buyer_date) >= date(`start_date`) ");
		queryToGetOrders.append(" and date(cancellation_request_by_buyer_date) < now() - interval ");
		queryToGetOrders.append(pendingTime);
		queryToGetOrders.append(" day");
		List<String> queryParams = new ArrayList<>();
		queryParams.add("CancellationRequestedByBuyer");
		queryParams.add("CancellationRequestedByBuyer");

		try {
			final List<HashMap<String, Object>> orderList = accessObject.fetchValues(queryToGetOrders.toString(),
					queryParams);
			for (HashMap<String, Object> data : orderList) {
				String orderNumber = data.get("contract_number").toString();
				MailNotificationUtility
						.reminderSellerForCancellationRequestedByBuyerForNotEpbgAndTransaction(orderNumber);
			}
		} catch (Exception exception) {
			logger.fatal("Exception in scheduler NonResponsedCancellationRequestByBuyerForServiceOrder", exception);

		}
	}

}
