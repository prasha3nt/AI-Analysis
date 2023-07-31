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

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.Order;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * Servlet implementation class
 * NonResponsedCancellationRequestByBuyerForServiceOrder
 */
@WebServlet("/NonResponsedCancellationRequestByBuyerForServiceOrderPCM")
public class NonResponsedCancellationRequestByBuyerForServiceOrderPCM extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger logger = LogManager
			.getLogger(NonResponsedCancellationRequestByBuyerForServiceOrderPCM.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public NonResponsedCancellationRequestByBuyerForServiceOrderPCM() {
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
		OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
		LMDataAccessObject accessObject = new LMDataAccessObject();
		String pendingTimePeriod = ConfigReader
				.getProperty("BuyerCancelltionRequestAutoRejectionPeriodInHoursForServiceOrder");
		StringBuilder queryToGetOrders = new StringBuilder();
		queryToGetOrders.append("select contract_number from `order` where wfStage = ? ");
		queryToGetOrders.append("and wfStatus = ? and `offering_type` = 'services' ");
		queryToGetOrders.append(" and date(cancellation_request_by_buyer_date) >= date(`start_date`) ");
		queryToGetOrders.append(" AND ((cancellation_request_by_buyer_date) < DATE_SUB(NOW(), INTERVAL ");
		queryToGetOrders.append(pendingTimePeriod);
		queryToGetOrders.append(" Hour)");
		queryToGetOrders.append(" OR DATE(`end_date`)< Date(NOW()))");
		List<String> queryParams = new ArrayList<>();
		queryParams.add(WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER);
		queryParams.add(WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER);
		try {
			final List<HashMap<String, Object>> orderList = accessObject.fetchValues(queryToGetOrders.toString(),
					queryParams);
			for (HashMap<String, Object> data : orderList) {
				String orderNumber = data.get(WorkflowConstants.DB_CONTRACT_NUMBER).toString();
				Order lDbOrder = orderServiceImpl.getOrder(orderNumber);
				orderServiceImpl.orderCancellationSellerResponse(lDbOrder.getContract().getNumber(), "Y",
						"epbgAndTransactionChargesIsNotApplicable",WorkflowConstants.WFACTION_NON_RESPONSED_CANCELLATION_BY_SYSTEM_FOR_SERVICE);
				MailNotificationUtility.autoAcceptOfBuyerCancellationRequest(lDbOrder);
			}
		} catch (Exception exception) {
			logger.fatal("Exception in scheduler NonResponsedCancellationRequestByBuyerForServiceOrder", exception);

		}
	}

}
