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

import org.apache.commons.collections.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.Order;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.QueryHelper;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * Servlet implementation class EddOverDueReminder
 */
@WebServlet("/EddOverDueReminder")
public class EddOverDueReminder extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger LOGGER = LogManager.getLogger(EddOverDueReminder.class.getName());
   
	/**
     * @see HttpServlet#HttpServlet()
     */
    public EddOverDueReminder() {
        super();
    }

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse response)
	 */
    @Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		response.getWriter().append("Served at: ").append(request.getContextPath());
		
		LOGGER.debug("Entering in EddOverDueReminder Schedular ::  ");
		try {
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String queryForEddOverDueReminder = QueryHelper.getQueryByName("select_order_for_edd_over_due_reminder");
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add("OrderAccepted");
			List<HashMap<String, Object>> queryResult = accessObject.fetchValues(queryForEddOverDueReminder, lQueryParam);
			if(CollectionUtils.isNotEmpty(queryResult)) {
				for (HashMap<String, Object> eddOverDueReminderMap : queryResult) {
					IOrderService iOrderService = new OrderServiceImpl();
					Order lDbOrder = iOrderService.getOrder(eddOverDueReminderMap.get(LiteralConstants.CONTRACT_NUMBER).toString());
					if (lDbOrder.getWfStage() != null && lDbOrder.getWfStage().equals("OrderAccepted")) {
						MailNotificationUtility.overDueEDDMail(lDbOrder);
						LOGGER.debug("EddOverDueReminder mail successfully sent for: " + lDbOrder.getContract().getNumber());
					}
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Unable to send EddOverDueReminder mails :: " + e);
		}
	}
}
