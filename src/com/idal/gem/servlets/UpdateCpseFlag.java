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
import org.json.JSONObject;

import com.idal.gem.entities.Order;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.TransactionManager;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;
import com.polaris.tools.WebServiceUtil;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
@WebServlet("/UpdateCpseFlag")
public class UpdateCpseFlag extends HttpServlet {
	private static final long serialVersionUID = 1L;
	Logger logger = LogManager.getLogger(CheckBidEpbgStatus.class);

	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		if (logger.isDebugEnabled()) {
			logger.debug("Entering in UpdateCpseFlag :: ");
		}

		try {
			OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
			LMDataAccessObject dataAccessObject = new LMDataAccessObject();
			String CpseLimit = ConfigReader.getProperty("CPSE_LIMIT");
			StringBuilder lQuery = new StringBuilder();
		
			lQuery.append("SELECT O.contract_number as contract_number,B.is_cpse,S.is_cpse, O.createOn FROM `order` O JOIN buyer B ON O.contract_number = B.contract_number JOIN seller S ON O.contract_number =S.contract_number and B.contract_number= S.contract_number WHERE B.is_cpse is ? AND S.is_cpse is ? limit ");
			lQuery.append( CpseLimit);
			List<String> queryParams = new ArrayList<String>();
			queryParams.add(null);
			queryParams.add(null);
			logger.debug("Printing data resultList :: ",lQuery,queryParams);
			List<HashMap<String, Object>> resultList = dataAccessObject.fetchValues(lQuery.toString(), queryParams);
			logger.debug("Printing data resultList :: ",resultList);
	        for (HashMap<String, Object> resultRow : resultList) {

				TransactionManager transactionManager = new TransactionManager();

				JSONObject inputData = new JSONObject();
				String contractNumber = null;
				contractNumber = resultRow.get("contract_number").toString();
				StringBuilder BuyerUpdateQuery = new StringBuilder();
				BuyerUpdateQuery.append("UPDATE `buyer` SET is_cpse = '0' WHERE contract_number = ?");
				StringBuilder SellerUpdateQuery = new StringBuilder();
				SellerUpdateQuery.append("UPDATE `seller` SET is_cpse = '0' WHERE contract_number = ?");
				List<String> UpdatequeryParams = new ArrayList<String>();
				UpdatequeryParams.add(contractNumber);
				logger.debug("Printing data SellerUpdateQuery, BuyerUpdateQuery :: ",SellerUpdateQuery,BuyerUpdateQuery, UpdatequeryParams);
				int Bvalue = dataAccessObject.executeUpdate(BuyerUpdateQuery.toString(), UpdatequeryParams);
				int Svalue = dataAccessObject.executeUpdate(SellerUpdateQuery.toString(), UpdatequeryParams);
				logger.debug("Entering in UpdateCpseFlag :: ", Bvalue, Svalue);
			}
		} catch (Exception exception) {
			logger.fatal("Exception while checking epbg status ", exception);
		}
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
	}
}
