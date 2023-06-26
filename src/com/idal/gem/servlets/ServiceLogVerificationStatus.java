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

import com.idal.gem.exception.SystemException;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * Servlet implementation class ServiceLogVerificationStatus
 *
 */
@WebServlet("/ServiceLogVerificationStatus")
public class ServiceLogVerificationStatus extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger logger = LogManager.getLogger(ServiceLogVerificationStatus.class.getName());

    /**
     * @see HttpServlet#HttpServlet()
     */
    public ServiceLogVerificationStatus() {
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
		verifyServiceLogStatus();
	}

	private void verifyServiceLogStatus() {
		if(logger.isDebugEnabled())
			logger.debug("Entering in verifyServiceLogStatus");
		try {
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			String lWaitingForConsigneeReviewQuery = "select aggregate_cycle_id from service_aggregate_cycle where wfStatus = ? and last_updated_on <= (now() - INTERVAL 72 HOUR) and is_active = 'Y'";
			List<String> lWaitingForConsigneeReviewInputParam = new ArrayList<>();
			lWaitingForConsigneeReviewInputParam.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_WAITING_FOR_CONSIGNEE_REVIEW);
			List<HashMap<String, Object>> lWaitingForConsigneeReviewData = lmDataAccessObject.fetchValues(lWaitingForConsigneeReviewQuery, lWaitingForConsigneeReviewInputParam);
			if (StringUtils.isNotEmpty(lWaitingForConsigneeReviewData)) {
				for(HashMap<String, Object> lDataRow : lWaitingForConsigneeReviewData) {
					String lAggregateCycleId = lDataRow.get(WorkflowConstants.AGGREGATE_CYCLE_ID).toString();
					String lUpdateAggregateQuery = "update service_aggregate_cycle set wfStatus = ? where aggregate_cycle_id = ? and is_active = 'Y'";
					List<String> lUpdateAggregateInputParam = new ArrayList<>();
					lUpdateAggregateInputParam.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_CONSIGNEE_REVIEWED);
					lUpdateAggregateInputParam.add(lAggregateCycleId);
					int lSaveData = lmDataAccessObject.executeUpdate(lUpdateAggregateQuery, lUpdateAggregateInputParam);
					if (lSaveData <= 0)
						throw new SystemException("927", "");
				}
			}

			String lConsigneeReviewedQuery = "select aggregate_cycle_id from service_aggregate_cycle where wfStatus = ? and last_updated_on <= (now() - INTERVAL 72 HOUR) and is_active = 'Y'";
			List<String> lConsigneeReviewedInputParam = new ArrayList<>();
			lConsigneeReviewedInputParam.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_CONSIGNEE_REVIEWED);
			List<HashMap<String, Object>> lConsigneeReviewedData = lmDataAccessObject.fetchValues(lConsigneeReviewedQuery, lConsigneeReviewedInputParam);
			if (StringUtils.isNotEmpty(lConsigneeReviewedData)) {
				for (HashMap<String, Object> lDataRow : lConsigneeReviewedData) {
					String lAggregateCycleId = lDataRow.get(WorkflowConstants.AGGREGATE_CYCLE_ID).toString();
					String lUpdateAggregateQuery = "update service_aggregate_cycle set wfStatus = ? where aggregate_cycle_id = ?";
					List<String> lUpdateAggregateInputParam = new ArrayList<>();
					lUpdateAggregateInputParam.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_SELLER_REVIEWED);
					lUpdateAggregateInputParam.add(lAggregateCycleId);
					int lSaveData = lmDataAccessObject.executeUpdate(lUpdateAggregateQuery, lUpdateAggregateInputParam);
					if (lSaveData <= 0)
						throw new SystemException("927", "");
				}
			}

			String lSellerReviewedQuery = "select aggregate_cycle_id, wfStatus, last_updated_on from service_aggregate_cycle where wfStatus = ? and create_date <= (now() - INTERVAL 144 HOUR) is_active = 'Y' ";
			List<String> lSellerReviewedInputParam = new ArrayList<>();
			lSellerReviewedInputParam.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_SELLER_REVIEWED);
			List<HashMap<String, Object>> lSellerReviewedData = lmDataAccessObject.fetchValues(lSellerReviewedQuery, lSellerReviewedInputParam);
			if (StringUtils.isNotEmpty(lSellerReviewedData)) {
				for (HashMap<String, Object> lDataRow : lSellerReviewedData) {
					String lAggregateCycleId = lDataRow.get(WorkflowConstants.AGGREGATE_CYCLE_ID).toString();
					String lUpdateAggregateQuery = "update service_aggregate_cycle set wfStatus = ? where aggregate_cycle_id = ? and is_active = 'Y' ";
					List<String> lUpdateAggregateInputParam = new ArrayList<>();
					lUpdateAggregateInputParam.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_CONSIGNEE_APPROVED);
					lUpdateAggregateInputParam.add(lAggregateCycleId);
					int lSaveData = lmDataAccessObject.executeUpdate(lUpdateAggregateQuery, lUpdateAggregateInputParam);
					if (lSaveData <= 0)
						throw new SystemException("927", "");
				}
			}

			String lCurrentBillingQuery = "select billing_cycle_id from service_billing_cycle where isNextCreated = ? and wf_stage = ? and date(billing_cycle_end_date) < date(now()) and is_active = 'Y' ";
			List<String> lCurrentBillingInputParam = new ArrayList<>();
			lCurrentBillingInputParam.add("Y");
			lCurrentBillingInputParam.add(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_CURRENT);
			List<HashMap<String, Object>> lCurrentBillingData = lmDataAccessObject.fetchValues(lCurrentBillingQuery, lCurrentBillingInputParam);
			if (StringUtils.isNotEmpty(lCurrentBillingData)) {
				for (HashMap<String, Object> lDataRow : lCurrentBillingData) {
					String lBillingCycleId = lDataRow.get(WorkflowConstants.BILLING_CYCLE_ID).toString();
					String lUpdateBillingQuery = "update service_billing_cycle set wf_stage = ?, wf_status = ?, wf_action = ?, stage_caption = ?, status_caption = ? where billing_cycle_id = ?";
					List<String> lUpdateBillingInputParam = new ArrayList<>();
					lUpdateBillingInputParam.add(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_WAITING_TO_GENERATE_INVOICE);
					lUpdateBillingInputParam.add(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_WAITING_TO_GENERATE_INVOICE);
					lUpdateBillingInputParam.add("waitingToGenerateInvoice");
					lUpdateBillingInputParam.add("Waiting To Generate Invoice");
					lUpdateBillingInputParam.add("Waiting To Generate Invoice");
					lUpdateBillingInputParam.add(lBillingCycleId);
					int lSaveData = lmDataAccessObject.executeUpdate(lUpdateBillingQuery, lUpdateBillingInputParam);
					if (lSaveData <= 0)
						throw new SystemException("928", "");
				}
			}

			if(logger.isDebugEnabled())
				logger.debug("Leaving verifyServiceLogStatus");
		} catch (Exception e) {
			logger.fatal("Exception in verifyServiceLogStatus : ", e);
		}
	}
}
