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
import com.idal.gem.constants.WfStageConstants;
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
 * @version 1.0
 * Servlet implementation class ExpireServiceOrder
 */
@WebServlet("/ExpireServiceOrderTemp")
public class ExpireServiceOrder extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger logger = LogManager.getLogger(ExpireServiceOrder.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public ExpireServiceOrder() {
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
		expireServiceOrders(request,response);
	}

	public void expireServiceOrders(HttpServletRequest request, HttpServletResponse response) {
		if (logger.isDebugEnabled())
			logger.debug("Starting Expire Service Order Servlet");

		String transactionCutChargeLimit = ConfigReader.getProperty(LiteralConstants.TRANSACTION_CUT_CHARGE_LIMIT);
		StringBuilder lStrQuery = new StringBuilder();
		lStrQuery.append("select contract_number,wfStage,wfStatus,project from `order` ");
		lStrQuery.append("where wfStage= ? AND wfStatus in (?) AND buying_mode not in (?, ?, ?, ?) AND ");
		lStrQuery.append("`order`.totalValue <= ? AND AND payment_id = '-1' AND CURDATE() >= date(`start_date`) AND `offering_type` = 'services' ");
		lStrQuery.append(" UNION ");
		lStrQuery.append("select contract_number,wfStage,wfStatus,project from `order` ");
		lStrQuery.append("where wfStage= ? AND wfStatus in (?) AND buying_mode not in (?, ?, ?, ?) ");
		lStrQuery.append("AND contract_number not in (select contract_number from order_payment_transaction) ");
		lStrQuery.append("AND totalValue > ? AND CURDATE() >=date(`start_date`) AND `offering_type` = 'services' ");
		List<String> lQueryParam = new ArrayList<String>();
		lQueryParam.add(WfStageConstants.ORDER_PLACED);
		lQueryParam.add(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_CONFIRMATION);
		lQueryParam.add(WorkflowConstants.BID_ORDER);
		lQueryParam.add(WorkflowConstants.DA_ORDER);
		lQueryParam.add(WorkflowConstants.RA_ORDER);
		lQueryParam.add(WorkflowConstants.SOFT_BID_ORDER);
		lQueryParam.add(transactionCutChargeLimit);

		lQueryParam.add(WfStageConstants.ORDER_PLACED);
		lQueryParam.add(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT);
		lQueryParam.add(WorkflowConstants.BID_ORDER);
		lQueryParam.add(WorkflowConstants.DA_ORDER);
		lQueryParam.add(WorkflowConstants.RA_ORDER);
		lQueryParam.add(WorkflowConstants.SOFT_BID_ORDER);
		lQueryParam.add(transactionCutChargeLimit);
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
					lOrder.setRejectionReason("Auto cancelled by system after contract start date of non-acceptance");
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
