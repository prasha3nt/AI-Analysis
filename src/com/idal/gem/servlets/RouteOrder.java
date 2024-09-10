package com.idal.gem.servlets;

/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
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

import org.apache.commons.collections4.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.idal.gem.entities.Order;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.ServiceUtil;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0 Servlet implementation class ExpireOrder
 * 
 */
@WebServlet("/RouteOrder")
public class RouteOrder extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger LOGGER = LogManager.getLogger(RouteOrder.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public RouteOrder() {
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
		routeOrders(request, response);
	}

	public void routeOrders(HttpServletRequest request, HttpServletResponse response) {
		LoggerUtility.printDebugLog(LOGGER, "Starting Route Order Servlet");
		String lStrQuery = "SELECT contract_number,wfStage,wfStatus,project FROM `order`  WHERE wfStatus = ? and createOn <= now() - INTERVAL 5 MINUTE order by createOn LIMIT 500";
		List<String> lQueryParam = new ArrayList<>();
		lQueryParam.add("OrderPlaced");
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			lConnection = ServiceUtil.getInstance().getConnection();

			lmDataAccessObject.setConnection(lConnection);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lStrQuery.toString(), lQueryParam);
			IOrderService orderServiceImpl = new OrderServiceImpl();
			Order lOrder = null;			
			if (CollectionUtils.isNotEmpty(lDataList)) {
				String lContractNumber = null;
				LoggerUtility.printDebugLog(LOGGER, "No of orders to be Routed : %d", lDataList.size());
				for (int i = 0; i < lDataList.size(); i++) {
					try {
						lContractNumber = lDataList.get(i).get("contract_number").toString();
						lOrder = orderServiceImpl.getOrder(lContractNumber);
						if(null != lOrder) {
<<<<<<< HEAD
							orderServiceImpl.updateAndRouteOrder(lOrder);	
							
							if(lOrder.getFreightIntesive()=="Y") {
								LOGGER.debug("Entering in Route Order for freight " +lOrder.getContract().getNumber() + "wfaction" + lOrder.getWfAction());
								LOGGER.debug("Entering in Route Order status  " + lOrder.getWfStatus());
							}
=======
							orderServiceImpl.updateAndRouteOrder(lOrder);							
>>>>>>> preprod.gcc
						}else {
							throw new SystemException("UpdateAndRouteOrder scheduler : Received order value as null from getOrder " + lContractNumber);
						}
					}catch(Exception ex) {
						LOGGER.fatal("Error while executing auto UpdateAndRouteOrder scheduler " + lContractNumber , ex.getMessage());
					}
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Error while executing auto UpdateAndRouteOrder scheduler", e);
		} finally {
			if (lConnection != null) {
				try {
					lConnection.close();
				} catch (SQLException e) {
					LOGGER.fatal("Unable to close connection in UpdateAndRouteOrder Servlet");
				}
				lConnection = null;
				lmDataAccessObject.setConnection(null);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "Finished UpdateAndRouteOrder Servlet");
	}
}
