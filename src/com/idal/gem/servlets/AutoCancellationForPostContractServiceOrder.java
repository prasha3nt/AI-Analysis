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
import org.json.JSONObject;

import com.idal.gem.entities.Order;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * Servlet implementation class
 * NonResponsedCancellationRequestByBuyerForServiceOrder
 */
@WebServlet("/AutoCancellationForPostContractServiceOrder")
public class AutoCancellationForPostContractServiceOrder extends HttpServlet {
	private static final long serialVersionUID = -7885754793972750623L;
	private static final Logger logger = LogManager.getLogger(AutoCancellationForPostContractServiceOrder.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public AutoCancellationForPostContractServiceOrder() {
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
		
		sendReminderMail();
		autoCancellationAfterPostContract();
		
	}
	
	private void sendReminderMail() {
		LMDataAccessObject accessObject = new LMDataAccessObject();
		try {
		String lCancellationRequestInitiatedQuery = QueryHelper.getQueryByName("select_cancellation_request_initiated");
		List<String> queryParams = new ArrayList<>();
		queryParams.add(WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER);
		queryParams.add(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_BY_BUYER);
		queryParams.add(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES);

		
			final List<HashMap<String, Object>> orderList = accessObject.fetchValues(lCancellationRequestInitiatedQuery.toString(),
					queryParams);
			if(orderList!=null && !orderList.isEmpty()) {
				for (HashMap<String, Object> data : orderList) {
					String orderNumber = data.get("contract_number").toString();
					MailNotificationUtility
							.reminderEmailAfter24HrsFromCancellationRequestInitiated(orderNumber);
				}
			}
		} catch (Exception exception) {
			logger.fatal("Exception in scheduler AutoCancellationForPostContractServiceOrder", exception);

		}
	}
	
	private void autoCancellationAfterPostContract() {
		LMDataAccessObject accessObject = new LMDataAccessObject();
		try {
		String lCancellationRequestInitiatedQuery = QueryHelper.getQueryByName("select_cancellation_request_cancelled_service_order");
		List<String> queryParams = new ArrayList<>();
		queryParams.add(WorkflowConstants.WFSTATUS_WATING_FOR_INVOCING_POST_CANCELLATION);
		queryParams.add(WorkflowConstants.WFACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER_FOR_SERVICE);
		queryParams.add(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES);

		
			final List<HashMap<String, Object>> orderList = accessObject.fetchValues(lCancellationRequestInitiatedQuery.toString(),
					queryParams);
			if(orderList!=null && !orderList.isEmpty()) {
				IOrderService iOrderService = new OrderServiceImpl();
				for (HashMap<String, Object> data : orderList) {
					String lOrderNumber = data.get("contract_number").toString();
					Order lDbOrder = iOrderService.getOrder(lOrderNumber);
					iOrderService.cancelOrder(lDbOrder);
					
				}
			}
		} catch (Exception exception) {
			logger.fatal("Exception in scheduler AutoCancellationForPostContractServiceOrder", exception);

		}
	}

}
