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
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author 
 * @since 1.0
 * @version 1.0 Servlet implementation class OemSubscriptionExpiration
 */
@WebServlet("/OemExpirationMailer")
public class OemExpirationMailer extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger logger = LogManager.getLogger(OemExpirationMailer.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public OemExpirationMailer() {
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
		if (logger.isDebugEnabled()) {
			logger.debug("Starting OemExpirationMailer Servlet");
		}
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			preExpirationReminderMailer(request, response, lmDataAccessObject);
			postExpirationReminderMailer(request, response, lmDataAccessObject);
		} catch (Exception e) {

		}
	}

	private void preExpirationReminderMailer(HttpServletRequest request, HttpServletResponse response,
			LMDataAccessObject pLmDataAccessObject) throws Exception {
		StringBuilder lOemAlreadyRenewQuery = new StringBuilder();
		lOemAlreadyRenewQuery.append("select a.oem_subscription_details_id from oem_subscription_details a ");
		lOemAlreadyRenewQuery.append("inner join oem_subscription_details b ");
		lOemAlreadyRenewQuery.append("on a.arx_seller_id = b.arx_seller_id and ");
		lOemAlreadyRenewQuery.append("a.oem_subscription_details_id <> b.oem_subscription_details_id and ");
		lOemAlreadyRenewQuery.append("a.isActive = b.isActive and a.subscription_end_date < b.subscription_end_date ");
		lOemAlreadyRenewQuery.append("where b.isActive=? and b.wfStage <> ? and a.wfStage = ? and a.wfStatus=?");
		List<String> lQueryParam = new ArrayList<>();
		lQueryParam.add("Y");
		lQueryParam.add("SubscriptionCreated");
		lQueryParam.add(WorkflowConstants.SUBSCRIPTION_PAID);
		lQueryParam.add(WorkflowConstants.SUBSCRIPTION_PAID);
		List<HashMap<String, Object>> lOemData = pLmDataAccessObject.fetchValues(lOemAlreadyRenewQuery.toString(),
				lQueryParam);
		lQueryParam.clear();
		String lPreOrderExpirationInterval = ConfigReader.getProperty("preOemExpirationPeriod");
		StringBuilder lOemNotificationQuery = new StringBuilder();
		lOemNotificationQuery.append("select arx_seller_id, subscription_end_date from oem_subscription_details ");
		lOemNotificationQuery.append("where datediff(subscription_end_date, current_date()) <= ? and isActive = ? ");
		lQueryParam.add(lPreOrderExpirationInterval);
		lQueryParam.add("Y");
		if (StringUtils.isNotEmpty(lOemData)) {
			lOemNotificationQuery.append("and oem_subscription_details_id not in (");
			for (int index = 0; index < lOemData.size(); index++) {
				if (index == lOemData.size() - 1) {
					lOemNotificationQuery.append("?)");
				} else {
					lOemNotificationQuery.append("?,");
				}
				lQueryParam.add(lOemData.get(index).get("oem_subscription_details_id").toString());
			}
		}
		List<HashMap<String, Object>> lOemNotificationList = pLmDataAccessObject
				.fetchValues(lOemNotificationQuery.toString(), lQueryParam);
		if (StringUtils.isNotEmpty(lOemNotificationList)) {
			MailNotificationUtility.oemExpirationNotification(lOemNotificationList,
					WorkflowConstants.GEM_PRE_OEM_SUBSCRIPTION_EXPIRATAION);
		}
	}

	private void postExpirationReminderMailer(HttpServletRequest request, HttpServletResponse response,
			LMDataAccessObject pLmDataAccessObject) throws Exception {
		String lActiveOemSellerQuery = "select distinct arx_seller_id from oem_subscription_details where isActive = ?";
		List<String> lQueryParam = new ArrayList<>();
		lQueryParam.add("Y");
		List<HashMap<String, Object>> lOemData = pLmDataAccessObject.fetchValues(lActiveOemSellerQuery, lQueryParam);
		lQueryParam.clear();
		String lPostOrderExpirationInterval = ConfigReader.getProperty("postOemExpirationPeriod");
		StringBuilder lOemNotificationQuery = new StringBuilder();
		lOemNotificationQuery.append("select distinct ");
		lOemNotificationQuery.append("arx_seller_id, subscription_end_date from oem_subscription_details ");
		lOemNotificationQuery.append("where isActive = ? and datediff(current_date(), subscription_end_date) <= ? ");
		lOemNotificationQuery.append("and datediff(current_date(), subscription_end_date) >= 0 ");
		lOemNotificationQuery.append("and wfStage= ?");
		lQueryParam.add("N");
		lQueryParam.add(lPostOrderExpirationInterval);
		lQueryParam.add(WorkflowConstants.SUBSCRIPTION_PAID);
		if (StringUtils.isNotEmpty(lOemData)) {
			lOemNotificationQuery.append("and arx_seller_id not in (");
			for (int index = 0; index < lOemData.size(); index++) {
				if (index == lOemData.size() - 1) {
					lOemNotificationQuery.append("?)");
				} else {
					lOemNotificationQuery.append("?,");
				}
				lQueryParam.add(lOemData.get(index).get(LiteralConstants.ARX_SELLER_ID).toString());
			}
		}
		List<HashMap<String, Object>> lOemNotificationList = pLmDataAccessObject
				.fetchValues(lOemNotificationQuery.toString(), lQueryParam);
		if (StringUtils.isNotEmpty(lOemNotificationList)) {
			MailNotificationUtility.oemExpirationNotification(lOemNotificationList,
					WorkflowConstants.GEM_POST_OEM_SUBSCRIPTION_EXPIRATAION);
		}
	}
}
