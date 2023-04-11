package com.idal.gem.servlets;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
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
import org.json.JSONObject;

import com.idal.gem.entities.Order;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * Servlet implementation class
 * AutoCancellationPostContractServiceOrder
 */
@WebServlet("/AutoCancellationPostContractServiceOrder")
public class AutoCancellationPostContractServiceOrder extends HttpServlet {
	private static final long serialVersionUID = -7885754793972750623L;
	private static final Logger LOGGER = LogManager.getLogger(AutoCancellationPostContractServiceOrder.class.getName());
	
	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public AutoCancellationPostContractServiceOrder() {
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
		LoggerUtility.printDebugLog(LOGGER, "Entering in AutoCancellationPostContractServiceOrder Scheduler:");
		//sendReminderMail();
		autoCancellationAfterPostContract();
		LoggerUtility.printDebugLog(LOGGER, "Leaving in AutoCancellationPostContractServiceOrder Scheduler:");
	}
	
	/*private void sendReminderMail() {
		LoggerUtility.printDebugLog(LOGGER, "Entering in sendReminderMail Scheduler Method:");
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
					String orderNumber = data.get("contract_number").toString();
					if (!StringUtils.isEmpty(orderNumber))
						MailNotificationUtility.reminderEmailAfter24HrsFromCancellationRequestInitiated(orderNumber);
				}
			}
		} catch (Exception exception) {
			LOGGER.fatal("Exception in scheduler AutoCancellationPostContractServiceOrder", exception);

		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving in sendReminderMail Scheduler Method:");
	}*/
	
	private void autoCancellationAfterPostContract() {
		LoggerUtility.printDebugLog(LOGGER, "Entering in autoCancellationAfterPostContract Scheduler Method:");
		LMDataAccessObject accessObject = new LMDataAccessObject();
		try {
			String pendingTimePeriod = ConfigReader
					.getProperty("nonResponceAutoRejectionPeriodInDayForServiceOrder");
			StringBuilder queryToGetOrders = new StringBuilder();
			queryToGetOrders.append("SELECT contract_number FROM `order` WHERE wfStatus=? ");
			queryToGetOrders.append("AND offering_type= ? ");
			queryToGetOrders.append("AND cancellation_acceptance_date < DATE_SUB(NOW(), INTERVAL ");	
			queryToGetOrders.append(pendingTimePeriod);
			queryToGetOrders.append(" DAY)");
			List<String> queryParams = new ArrayList<>();
			queryParams.add(WorkflowConstants.WFSTATUS_WATING_FOR_INVOCING_POST_CANCELLATION);
			queryParams.add(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES);

			final List<HashMap<String, Object>> orderList = accessObject.fetchValues(queryToGetOrders.toString(),
					queryParams);
			if (CollectionUtils.isNotEmpty(orderList)) {
				IOrderService iOrderService = new OrderServiceImpl();
				for (HashMap<String, Object> data : orderList) {
					String lOrderNumber = data.get("contract_number").toString();
					if (!StringUtils.isEmpty(lOrderNumber)) {
						Order lDbOrder = iOrderService.getOrder(lOrderNumber);
						String lInvoiceStatus="";
						int lShipmentSize=lDbOrder.getConsignees().get(0).getShipment().size();
						if(lShipmentSize>0) {
							lInvoiceStatus=lDbOrder.getConsignees().get(0).getShipment().get(lDbOrder.getConsignees()
									.get(0).getShipment().size()-1).getInvoiceStatus();
						}
						//lDbOrder.setRejectionReason("Cancelled By System");
						if((lInvoiceStatus==null || !lInvoiceStatus.equalsIgnoreCase("Rejected")) && lShipmentSize>0) {
							lDbOrder.setWfAction(WorkflowConstants.WFACTION_ORDER_PARTIAL_COMPLETED);
							iOrderService.updateAndRoute(lDbOrder);
						}else {
							iOrderService.cancelOrder(lDbOrder);
						}
						
					}

				}
			}
		} catch (Exception exception) {
			LOGGER.fatal("Exception in scheduler AutoCancellationPostContractServiceOrder", exception);

		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving in autoCancellationAfterPostContract Scheduler Method:");
	}

}
