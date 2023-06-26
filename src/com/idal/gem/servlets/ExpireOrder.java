/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.servlets;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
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

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.Order;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0 Servlet implementation class ExpireOrder
 * 
 */
@WebServlet("/ExpireOrderTemp")
public class ExpireOrder extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger logger = LogManager.getLogger(ExpireOrder.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public ExpireOrder() {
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
		expireOrders(request, response);
	}

	public void expireOrders(HttpServletRequest request, HttpServletResponse response) {
		if (logger.isDebugEnabled())
			logger.debug("Starting Expire Order Servlet");
		String lOrderExpireDuration = ConfigReader.getProperty("orderExpirePeriod");
		String lOrderExpireDurationAfterSpecificDate = ConfigReader.getProperty("orderExpirePeriodAfterSpecificDate");
		String lCancelOrderDate = ConfigReader.getProperty("cancelOrderDate");
		String lOrderExpireDucationForTransactionChargeEnableOrders = ConfigReader.getProperty("orderExpirePeriodForTransactionChargeEnableOrders");
		String lTransactionCutChargeLimit = ConfigReader.getProperty(LiteralConstants.TRANSACTION_CUT_CHARGE_LIMIT);
		final String selectFromOrder = "select contract_number,wfStage,wfStatus,project from `order` ";
		StringBuilder lStrQuery = new StringBuilder();
		lStrQuery.append(selectFromOrder);
		lStrQuery.append("where wfStage= ? AND wfStatus in (?) AND buying_mode not in (?, ?, ?, ?) AND `order`.totalValue <= ? ");
		lStrQuery.append("AND payment_id = '-1' AND date(createOn) < ? AND createOn <= now() - INTERVAL ");
		lStrQuery.append(lOrderExpireDuration);
		lStrQuery.append(" UNION ");
		lStrQuery.append(selectFromOrder);
		lStrQuery.append("where wfStage= ? AND wfStatus in (?) AND buying_mode not in (?, ?, ?, ?) AND `order`.totalValue <= ? ");
		lStrQuery.append("AND payment_id = '-1' AND date(createOn) >= ? AND createOn <= now() - INTERVAL ");
		lStrQuery.append(lOrderExpireDurationAfterSpecificDate);
		lStrQuery.append(" UNION ");
		lStrQuery.append(selectFromOrder);
		lStrQuery.append("where wfStage= ? AND wfStatus in (?) AND buying_mode not in (?, ?, ?, ?) ");
		lStrQuery.append("AND contract_number not in (select contract_number from order_payment_transaction) ");
		lStrQuery.append("AND totalValue > ? AND createOn <= now() - INTERVAL ");
		lStrQuery.append(lOrderExpireDucationForTransactionChargeEnableOrders);
		List<String> lQueryParam = new ArrayList<String>();
		lQueryParam.add(WorkflowConstants.GEMORDER_STAGE_ORDER_PLACED);
		lQueryParam.add(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_CONFIRMATION);
		lQueryParam.add(WorkflowConstants.BID_ORDER);
		lQueryParam.add(WorkflowConstants.DA_ORDER);
		lQueryParam.add(WorkflowConstants.RA_ORDER);
		lQueryParam.add(WorkflowConstants.SOFT_BID_ORDER);
		lQueryParam.add(lTransactionCutChargeLimit);
		lQueryParam.add(lCancelOrderDate);

		lQueryParam.add(WorkflowConstants.GEMORDER_STAGE_ORDER_PLACED);
		lQueryParam.add(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_CONFIRMATION);
		lQueryParam.add(WorkflowConstants.BID_ORDER);
		lQueryParam.add(WorkflowConstants.DA_ORDER);
		lQueryParam.add(WorkflowConstants.RA_ORDER);
		lQueryParam.add(WorkflowConstants.SOFT_BID_ORDER);
		lQueryParam.add(lTransactionCutChargeLimit);
		lQueryParam.add(lCancelOrderDate);

		lQueryParam.add(WorkflowConstants.GEMORDER_STAGE_ORDER_PLACED);
		lQueryParam.add(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT);
		lQueryParam.add(WorkflowConstants.BID_ORDER);
		lQueryParam.add(WorkflowConstants.DA_ORDER);
		lQueryParam.add(WorkflowConstants.RA_ORDER);
		lQueryParam.add(WorkflowConstants.SOFT_BID_ORDER);
		lQueryParam.add(lTransactionCutChargeLimit);
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			lConnection = ServiceUtil.getInstance().getConnection();

			lmDataAccessObject.setConnection(lConnection);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lStrQuery.toString(), lQueryParam);
			IOrderService orderServiceImpl = new OrderServiceImpl();
			Order lOrder = null;
			if (lDataList != null && lDataList.size() > 0) {
				if (logger.isDebugEnabled())
					logger.debug("No Of Expired Orders : " + lDataList.size());
				for (int i = 0; i < lDataList.size(); i++) {
					lOrder = new Order();
					lOrder.setNumber(lDataList.get(i).get(LiteralConstants.CONTRACT_NUMBER).toString());
					lOrder.setRejectionDate(new Date());
					lOrder.setRejectionReason("Auto cancelled by system after " + lOrderExpireDurationAfterSpecificDate + " of non-acceptance");
					orderServiceImpl.cancelOrder(lOrder);
				}
			}
		} catch (Exception e) {
			logger.fatal("Error while executing auto cancellation scheduler", e);
		} finally {
			if (lConnection != null) {
				try {
					lConnection.close();
				} catch (SQLException e) {
					logger.fatal("Unable to close connection in Expire Order Servlet");
				}
				lConnection = null;
				lmDataAccessObject.setConnection(null);
			}
		}
		if (logger.isDebugEnabled())
			logger.debug("Finished Expire Order Servlet");
	}
}
