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
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * Servlet implementation class CancelPendingOrderForSellerApproval
 */
@WebServlet("/CancelPendingOrderForSellerApproval")
public class CancelPendingOrderForSellerApproval extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger LOGGER = LogManager.getLogger(OrderServiceImpl.class.getName());
       
    /**
     * @see HttpServlet#HttpServlet()
     */
    public CancelPendingOrderForSellerApproval() {
        super();
        // TODO Auto-generated constructor stub
    }

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse response)
	 */
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		// TODO Auto-generated method stub
		
		if(LOGGER.isDebugEnabled())
		{
			LOGGER.debug("Entering in CancelPendingOrderForSellerApproval ");
		}
		
		String query = "select contract_number from `order` where wfSatge = ? cancellation_request_by_buyer_date < now - interval 2 day";
		List<String> queryParam = new ArrayList<>();
		queryParam.add(WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER);
		OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
		LMDataAccessObject accessObject = new LMDataAccessObject();
		try
		{
			List<HashMap<String, Object>> queryResult = accessObject.fetchValues(query, queryParam);
			for(HashMap<String, Object> resultRow : queryResult)
			{
				String contractNumber = resultRow.get(LiteralConstants.CONTRACT_NUMBER).toString();
				orderServiceImpl.cancelOrder(orderServiceImpl.getOrder(contractNumber));
			}
		}
		catch(Exception exception)
		{
			
		}
		
		response.getWriter().append("Served at: ").append(request.getContextPath());
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse response)
	 */
	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		// TODO Auto-generated method stub
		doGet(request, response);
	}

}
