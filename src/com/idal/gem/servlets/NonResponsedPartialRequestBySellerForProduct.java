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

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.Consignee;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.Shipment;
import com.idal.gem.entities.ShipmentItem;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * Servlet implementation class
 * NonResponsedPartialRequestBySellerForProduct
 */
@WebServlet("/NonResponsedPartialRequestBySellerForProduct")
public class NonResponsedPartialRequestBySellerForProduct extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger logger = LogManager
			.getLogger(NonResponsedPartialRequestBySellerForProduct.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public NonResponsedPartialRequestBySellerForProduct() {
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
				.getProperty("AutoCompletePartialRequestInDays");
		StringBuilder queryToGetOrders = new StringBuilder();
		queryToGetOrders.append("select contract_number from `order` where wfStage = ? ");
		queryToGetOrders.append("and wfStatus = ? and `offering_type` = 'goods' ");
		queryToGetOrders.append(" and partial_cancellation_request_by_seller_date < DATE_SUB(NOW(), INTERVAL ");
		queryToGetOrders.append(pendingTimePeriod);
		queryToGetOrders.append(" Day)");
		List<String> queryParams = new ArrayList<>();
		queryParams.add(WorkflowConstants.WFSTATUS_WAITING_FOR_PARTIAL_CLOSURE);
		queryParams.add(WorkflowConstants.WFSTATUS_WAITING_FOR_BUYER_ACTION);
		try {
			final List<HashMap<String, Object>> orderList = accessObject.fetchValues(queryToGetOrders.toString(),
					queryParams);
			for (HashMap<String, Object> data : orderList) {
				String orderNumber = data.get(WorkflowConstants.DB_CONTRACT_NUMBER).toString();
				Order lDbOrder = orderServiceImpl.getOrder(orderNumber);
				List<Consignee> consigneesList = lDbOrder.getConsignees();
				Date lMaxDeliveryDate = null;
				for (Consignee consignee : consigneesList) {
					Shipment parentShipment = consignee.getParentShipment();
					List<ShipmentItem> parentShipmentItemList = parentShipment.getShipment_items();
					for (ShipmentItem parentShipmentItem : parentShipmentItemList) {
						Long itemExpectedDeliveryDate = parentShipmentItem.getExpected_delivery_date()
								.getTime();
						Long currentDateTime = new Date().getTime();
						if (currentDateTime > itemExpectedDeliveryDate) {
							JSONObject inputParams = new JSONObject();
							inputParams.putOpt("cancellation_reason", "AUTO REVOKE REQUEST BY SYTEM");
							inputParams.putOpt("contract_number", orderNumber);
							inputParams.putOpt("incident_id", "");
							inputParams.putOpt("is_seller_revoked_before_buyer_action", true);

							orderServiceImpl.initiatedPartialCancellation(inputParams.toString());
						}

						}
				}
			}
		} catch (Exception exception) {
			logger.fatal("Exception in scheduler NonResponsedPartialRequestByBuyerForProduct", exception);

		}
	}

}
