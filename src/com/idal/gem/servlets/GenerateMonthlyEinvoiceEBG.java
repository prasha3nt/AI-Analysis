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

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.idal.gem.interfaces.IEpbgService;
import com.idal.gem.service.EpbgServiceImpl;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * Servlet implementation class GenerateEpbgChallan
 *
 */
@WebServlet("/GenerateMonthlyEinvoiceEBG")
public class GenerateMonthlyEinvoiceEBG extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger LOGGER = LogManager.getLogger(GenerateEpbgChallan.class);

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public GenerateMonthlyEinvoiceEBG() {
		super();
	}

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		LoggerUtility.printDebugLog(LOGGER, "Starting GenerateMonthlyEinvoiceEBG");
		StringBuilder lChallanQuery = new StringBuilder();
		lChallanQuery.append("select distinct otcm.challan_number, otcm.challan_status from ot_challan_master otcm ");
		lChallanQuery.append("inner join ot_ledger_master otlm ");
		lChallanQuery.append("on otcm.challan_number = otlm.challan_number ");
		lChallanQuery.append("where otcm.challan_status = ?");
		List<String> lChallanQueryParam = new ArrayList<>();
		lChallanQueryParam.add(WorkflowConstants.CHALLAN_STATUS_DRAFT);
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			List<HashMap<String, Object>> lChallanDataList = lmDataAccessObject.fetchValues(lChallanQuery.toString(),
					lChallanQueryParam);
			if (StringUtils.isNotEmpty(lChallanDataList)) {
				IEpbgService lEpbgService = new EpbgServiceImpl();
				for (HashMap<String, Object> lDataMap : lChallanDataList) {
					String lChallanNumber = lDataMap.get("challan_number").toString();
					boolean isEpbgChallanGenerated = lEpbgService.generateEpbgChallanPdf(lChallanNumber,
							null, new Date(), true);
					LOGGER.debug("isEpbgChallanGeneratedError while executing auto cancel order payment transaction", isEpbgChallanGenerated);

				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Excepttion in GenerateEpbgChallan : ", e);
		}
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		doGet(request, response);
	}

}
