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
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.ws.rs.core.MediaType;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.interfaces.IOrderServiceHelper;
import com.idal.gem.interfaces.IRevenueService;
import com.idal.gem.service.OrderServiceHelperImpl;
import com.idal.gem.service.RevenueServiceImpl;
import com.idal.gem.tools.ArxUtility;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;
import com.sun.jersey.api.client.Client;
import com.sun.jersey.api.client.ClientResponse;
import com.sun.jersey.api.client.WebResource;

/**
 * 
 * @author 
 * @since 1.0
 * @version 1.0 
 * 
 */
@WebServlet("/AutoEInvoiceReminder") 
public class AutoEInvoiceReminder extends HttpServlet {

	private static final long serialVersionUID = -1L;
	private static final Logger LOGGER = LogManager.getLogger(GenerateEinvoice.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public AutoEInvoiceReminder() {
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
		autoEInvoiceReminder(request, response);
	}
	
	
	private void autoEInvoiceReminder(HttpServletRequest request, HttpServletResponse response) {
		try {
			JSONObject lAutoEinvoiceDetails = new JSONObject(ConfigReader.getProperty("AUTO_EINVOICE_DETAILS"));
			String lPercentageQuery = "SELECT contract_number,additional_details FROM `order` WHERE (wfStatus = ? OR wfStatus = ?) AND createOn >= ? AND  (DATEDIFF(now(), createOn) = ? OR DATEDIFF(now(), createOn) = ?);";
			LMDataAccessObject lAccessObject = new LMDataAccessObject();
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT);
			lQueryParam.add(WorkflowConstants.ORDER_STATUS_WAITING_FOR_PAYMENT_CONFERMATION);
			lQueryParam.add(ConfigReader.getProperty("EINVOICE_CUT_OFF_DATE"));
			lQueryParam.add(lAutoEinvoiceDetails.optString("PaymentReminderDay1"));
			lQueryParam.add(lAutoEinvoiceDetails.optString("PaymentReminderDay2"));
			List<HashMap<String, Object>> lDataList = lAccessObject.fetchValues(lPercentageQuery, lQueryParam);
			if (lDataList != null && !lDataList.isEmpty()) {
				for (int i = 0; i < lDataList.size(); i++) {
					/* add by nishant */
					String isInvoiceGen=lDataList.get(i).get("additional_details").toString();
					JSONObject jsonObj = new JSONObject(isInvoiceGen);
					String isEinvoiceGenerated = jsonObj.getString("isEinvoiceGenerated");
					if(isEinvoiceGenerated.equals("true")) {
						MailNotificationUtility.reminderMailForAMCTCPayment(lDataList.get(i).get("contract_number").toString());
	                   }				
					}
			}
			
			StringBuilder lAutoEinvoiceReminderQuery = new StringBuilder(QueryHelper.getQueryByName("select_orders_with_pending_einvoice"));
			lAutoEinvoiceReminderQuery.append(" = ? order BY a.createOn");
			List<String> lQueryParams = new ArrayList<>();
			//lQueryParams.add(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT);
			//lQueryParams.add(ConfigReader.getProperty("EINVOICE_CUT_OFF_DATE"));
			lQueryParams.add(lAutoEinvoiceDetails.optString("AutoInvoiceReminderDay"));
			List<HashMap<String, Object>> lData = lAccessObject.fetchValues(lAutoEinvoiceReminderQuery.toString(), lQueryParams);
			if (lData != null && !lData.isEmpty()) {
				for (int i = 0; i < lData.size(); i++) {
					String lContractNumber = lData.get(i).get("contract_number").toString();
					String lPanNumber = lData.get(i).get("pan_number").toString();
					String lFinancialYear = DateUtility
							.getFinancialYearFromDateWithoutDate((Date) lData.get(i).get("createOn"));
					IRevenueService lIRevenueService = new RevenueServiceImpl();
					boolean lIsSellerPaidAmc = lIRevenueService.isSellerPaidAmc(lPanNumber, lFinancialYear);
					Map<String, Object> lResult = lIRevenueService.isTransactionEinvoiceCreated(lPanNumber, lFinancialYear,
							lContractNumber);
					if ((!lIsSellerPaidAmc && !(boolean) lResult.get("result")) || lIsSellerPaidAmc) {
						MailNotificationUtility.reminderMailForAutoEinvoiceGenerated(lContractNumber);
					}
				}
			}
			
		} catch (Exception ex) {
			LOGGER.fatal("Error while autoEInvoiceReminder - ", ex);
		}
	}

}
	