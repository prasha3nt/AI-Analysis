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
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author rishabh.goel
 * @since 1.0
 * @version 1.0 Servlet implementation class OemSubscriptionExpiration
 */
@WebServlet("/OemSubscriptionExpiration")
public class OemSubscriptionExpiration extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger logger = LogManager.getLogger(OemSubscriptionExpiration.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public OemSubscriptionExpiration() {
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
		expireOemSubscription(request, response);
	}

	private void expireOemSubscription(HttpServletRequest request, HttpServletResponse response) {
		if (logger.isDebugEnabled()) {
			logger.debug("Starting OemSubscriptionExpiration Servlet");
		}
		String lOemExpirationQuery = "update oem_subscription_details set isActive=? where date(subscription_end_date) < current_date() and isActive=?";
		List<String> lQueryParam = new ArrayList<>();
		lQueryParam.add("N");
		lQueryParam.add("Y");
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			lmDataAccessObject.executeUpdate(lOemExpirationQuery.toString(), lQueryParam);
		} catch (Exception e) {
			logger.fatal("Exception in OemSubscriptionExpiration : ", e);
		}
	}

}
