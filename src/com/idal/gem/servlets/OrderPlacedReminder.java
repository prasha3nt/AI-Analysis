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
import com.idal.gem.constants.WfStageConstants;
import com.idal.gem.entities.Order;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * Servlet implementation class OrderPlacedReminder
 */
@WebServlet("/OrderPlacedReminder")
public class OrderPlacedReminder extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger logger = LogManager.getLogger(ShipmentNotification.class.getName());
    
       
    /**
     * @see HttpServlet#HttpServlet()
     */
    public OrderPlacedReminder() {
        super();
    }

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse response)
	 */
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		response.getWriter().append("Served at: ").append(request.getContextPath());
		doPost(request, response);
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse response)
	 */
	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		logger.debug("Entering in OrderPlacedReminder Schedular ::  ");
		try {
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String queryForReminderSecondDay = QueryHelper.getQueryByName("select_order_for_second_and_fourth_day_reminder");
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(WfStageConstants.ORDER_PLACED);
			lQueryParam.add(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_CONFIRMATION);
			List<HashMap<String , Object>> queryResult = accessObject.fetchValues(queryForReminderSecondDay, lQueryParam);
			if (queryResult != null && queryResult.size() > 0) {
				for (HashMap<String, Object> orderForNotification : queryResult) {
					String timeRemainForOrderCencelled = orderForNotification.get("leftHour").toString();
					String lOrderNumber = orderForNotification.get(LiteralConstants.CONTRACT_NUMBER).toString();
					IOrderService lIOrderService = new OrderServiceImpl();
					Order lDbOrder = lIOrderService.getOrder(lOrderNumber);
					if (lDbOrder.getWfStage() != null && lDbOrder.getWfStage().equals(WfStageConstants.ORDER_PLACED) && 
							lDbOrder.getBuying_mode().equalsIgnoreCase(WorkflowConstants.DIRECT_PURCHASE)) {
						MailNotificationUtility.notifySellerForOrderPlaced(lOrderNumber, WorkflowConstants.ORDER_PLACED_REMINDER_EVENT_ID, timeRemainForOrderCencelled, "OrderPlacedReminderNotification");
						logger.debug("OrderPlacedReminder email notification successfully send to : " + lOrderNumber);
					}
				}
			}
		} catch (Exception e) {
			logger.debug("Unable to send remider notification mails: " + e);			
		}
	}

}
