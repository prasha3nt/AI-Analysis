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
import java.util.HashMap;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;
import com.polaris.tools.WebServiceUtil;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0 Servlet implementation class ExpireOrder
 */
@WebServlet("/RegenerateInvoice")
public class RegenerateInvoice extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger logger = LogManager.getLogger(RegenerateInvoice.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public RegenerateInvoice() {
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
		// String lStrQuery = "select distinct organization_id as organization_id from
		// sellernotificationtobesent";
		String lStrQuery = "select shipment_number from regenrateinvoice where `status` = 'New'";
		List<String> lQueryParam = new ArrayList<String>();
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			lConnection = ServiceUtil.getInstance().getConnection();

			lmDataAccessObject.setConnection(lConnection);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lStrQuery, lQueryParam);

			if (lDataList != null && !lDataList.isEmpty()) {
				if (logger.isDebugEnabled())
					logger.debug("No Of Expired Orders : " + lDataList.size());
				for (int i = 0; i < lDataList.size(); i++) {
					String shipmentNumber = lDataList.get(i).get("shipment_number").toString();
					String input = "{\"number\":" + shipmentNumber + "}";
					String lStrResponse = WebServiceUtil.getResponse(
							"http://100.114.2.75:8280/GEMWS/rest/shipmentws/generateDuplicateInvoice", input,
							WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON, WorkflowConstants.REQUEST_TYPE_POST);

					String updateSellerData = "update regenrateinvoice set status = ? where shipment_number = ?";

					List lShipmentData = new ArrayList();
					lShipmentData.add(lStrResponse);
					lShipmentData.add(shipmentNumber);
					lmDataAccessObject.executeUpdate(updateSellerData, lShipmentData);
				}
			}
		} catch (Exception e) {
			logger.fatal(e);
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
