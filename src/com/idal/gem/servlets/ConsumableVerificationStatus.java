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
import com.idal.gem.exception.SystemException;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * Servlet implementation class ConsumableVerificationStatus
 */
@WebServlet("/ConsumableVerificationStatus")
public class ConsumableVerificationStatus extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger logger = LogManager.getLogger(ConsumableVerificationStatus.class.getName());

    /**
     * @see HttpServlet#HttpServlet()
     */
    public ConsumableVerificationStatus() {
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
		verifyConsumableStatus();
	}

	private void verifyConsumableStatus() {
		if(logger.isDebugEnabled())
			logger.debug("Entering in verifyConsumableStatus");
		try {
			String lConsumableQuery = "select contract_number from consumable_unit_data where wfStage = ? and created_date <= (now() - INTERVAL 48 HOUR) group by contract_number";
			List<String> lConsumableInputParam = new ArrayList<>();
			lConsumableInputParam.add(WorkflowConstants.WAITING_FOR_CONSIGNEE_REVIEW);
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lConsumableData = lmDataAccessObject.fetchValues(lConsumableQuery, lConsumableInputParam);
			if (StringUtils.isNotEmpty(lConsumableData)) {
				for(HashMap<String, Object> lDataRow : lConsumableData) {
					String lContractNumber = lDataRow.get(LiteralConstants.CONTRACT_NUMBER).toString();
					String lUpdateConsumableQuery = "update consumable_unit_data set wfStage = ?, wfStatus = ? where contract_number = ?";
					List<String> lUpdateConsumableInputParam = new ArrayList<>();
					lUpdateConsumableInputParam.add(WorkflowConstants.WAITING_FOR_SELLER_REVIEW);
					lUpdateConsumableInputParam.add(WorkflowConstants.WAITING_FOR_SELLER_REVIEW);
					lUpdateConsumableInputParam.add(lContractNumber);
					int lSaveData = lmDataAccessObject.executeUpdate(lUpdateConsumableQuery, lUpdateConsumableInputParam);
					if (lSaveData <= 0)
						throw new SystemException("926", "");
				}
			}
			if(logger.isDebugEnabled())
				logger.debug("Leaving verifyConsumableStatus");
		} catch (Exception e) {
			logger.fatal("Exception in verifyConsumableStatus : ", e);
		}
	}
}
