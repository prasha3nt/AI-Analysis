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
import com.idal.gem.entities.Order;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * Servlet implementation class ServiceStartDateReachedReminder
 */
@WebServlet("/ServiceStartDateReachedReminder")
public class ServiceStartDateReachedReminder extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger LOGGER = LogManager.getLogger(ServiceStartDateReachedReminder.class.getName());
       
    /**
     * @see HttpServlet#HttpServlet()
     */
    public ServiceStartDateReachedReminder() {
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
		serviceStartDateReachedReminder();
	}

	private void serviceStartDateReachedReminder() {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in serviceStartDateReachedReminder");

		try {
			StringBuilder lServiceStartDateReachedQuery = new StringBuilder();
			lServiceStartDateReachedQuery.append("select distinct o.contract_number from `order` o ");
			lServiceStartDateReachedQuery.append("inner join orderitem oi on o.contract_number = oi.contract_number ");
			lServiceStartDateReachedQuery.append("inner join consumable_unit_data cud on o.contract_number = cud.contract_number ");
			lServiceStartDateReachedQuery.append("where o.offering_type = ? and date(o.service_start_date) = date(current_timestamp) and ");
			lServiceStartDateReachedQuery.append("oi.version = ? and oi.isServiceStarted = ? and oi.is_fulfilment_required = ? and ");
			lServiceStartDateReachedQuery.append("cud.wfStage = ?");

			List<String> lServiceStartDateReachedQueryParam = new ArrayList<>();
			lServiceStartDateReachedQueryParam.add(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES);
			lServiceStartDateReachedQueryParam.add(WorkflowConstants.VERSION_2_0);
			lServiceStartDateReachedQueryParam.add("N");
			lServiceStartDateReachedQueryParam.add(LiteralConstants.BOOLEAN_TRUE);
			lServiceStartDateReachedQueryParam.add(WorkflowConstants.AUTO_CREATED);

			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			IOrderService lIOrderService = new OrderServiceImpl();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lServiceStartDateReachedQuery.toString(), lServiceStartDateReachedQueryParam);
			if (StringUtils.isNotEmpty(lDataList)) {
				for (HashMap<String, Object> lDataMap : lDataList) {
					Order lOrder = lIOrderService.getOrder(lDataMap.get(WorkflowConstants.DB_CONTRACT_NUMBER).toString());
					MailNotificationUtility.serviceStartDateReachedResourcesNotAssignedReminderMailToSeller(lOrder);
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("exception in serviceStartDateReachedReminder ", e);
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving serviceStartDateReachedReminder");
	}
}
