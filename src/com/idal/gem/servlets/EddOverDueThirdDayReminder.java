/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */package com.idal.gem.servlets;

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
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.MailNotificationUtility;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * EddOverDueThirdDayReminder servlet implementation class 
 */
@WebServlet("EddOverDueThirdDayReminder")
public class EddOverDueThirdDayReminder extends HttpServlet {

	private static final long serialVersionUID = 8608352689835589546L;
	private static final Logger LOGGER = LogManager.getLogger(EddOverDueThirdDayReminder.class.getName());
	
	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		response.getWriter().append("Served at: ").append(request.getContextPath());
		LOGGER.debug("Entering in EddOverDueThirdDayReminder scheduler: ");
		try {
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String queryForEveryThirdDayEddOverDueReminder = "select distinct `order`.contract_number, "
					+ "shipmentitem.expected_delivery_date, "
					+ "datediff(now(), shipmentitem.expected_delivery_date) as date_diffarnce "
					+ "from `order` "
					+ "inner join shipment "
					+ "on `order`.contract_number = shipment.contract_number "
					+ "and `order`.wfStage = ? "
					+ "inner join shipmentitem "
					+ "on shipment.shipment_number = shipmentitem.shipment_number "
					+ "and shipmentitem.expected_delivery_date < now();";
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add("OrderAccepted");
			
			List<HashMap<String, Object>> queryResult = accessObject.fetchValues(queryForEveryThirdDayEddOverDueReminder, lQueryParam);
			IOrderService lIOrderService = new OrderServiceImpl();
			
			for(HashMap<String, Object> lQueryResultItem : queryResult)
			{		
				int date_diff = Integer.parseInt(lQueryResultItem.get("date_diffarnce").toString());
				if(date_diff % 3 == 0)
				{
					Order lDbOrder = lIOrderService.getOrder(lQueryResultItem.get(LiteralConstants.CONTRACT_NUMBER).toString());
					if (lDbOrder.getWfStage() != null && lDbOrder.getWfStage().equals("OrderAccepted")) {
						MailNotificationUtility.everyThirdDayOfDueEDDMail(lDbOrder);
						LOGGER.debug("EddOverDueThirdDayReminder mail successfully sent for: " + lDbOrder.getContract().getNumber());
					}
				}
			}
			
		} catch (Exception e) {
			LOGGER.fatal("Unable to send EddOverDueThirdDayReminder mails: ", e);
		}
	}
}
