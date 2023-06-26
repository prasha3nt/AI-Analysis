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

import org.apache.commons.collections4.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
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
			try {
			String lCancellationRequestInitiatedQuery = QueryHelper
					.getQueryByName("select_cancellation_request_initiated");
			List<String> queryParams = new ArrayList<>();
			queryParams.add(WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER);
			queryParams.add(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_BY_BUYER);
			queryParams.add(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES);

			final List<HashMap<String, Object>> orderList = accessObject
					.fetchValues(lCancellationRequestInitiatedQuery.toString(), queryParams);
			if (CollectionUtils.isNotEmpty(orderList)) {
				for (HashMap<String, Object> data : orderList) {
					String orderNumber = data.get(LiteralConstants.CONTRACT_NUMBER).toString();
					if (!StringUtils.isEmpty(orderNumber))
						MailNotificationUtility.reminderEmailAfter24HrsFromCancellationRequestInitiated(orderNumber);
				}
			}
		} catch (Exception exception) {
			logger.fatal("Exception in scheduler NonResponsedCancellationRequestByBuyerForServiceOrder", exception);

		}
	}

}
