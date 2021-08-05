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
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.commons.collections.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import com.idal.gem.entities.Duration;
import com.idal.gem.entities.ServiceAggregateCycle;
import com.idal.gem.entities.ServiceBillingCycle;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.TransactionManager;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0 Servlet implementation class GenerateServiceLogs
 * 
 */
@WebServlet("/GenerateServiceLogs")
public class GenerateServiceLogs extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger logger = LogManager.getLogger(GenerateServiceLogs.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public GenerateServiceLogs() {
		super();
	}

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		response.getWriter().append("Served at: ").append(request.getContextPath());
		doPost(request, response);
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		doGenerateServiceLogs(request, response);
	}

	/**
	 * This method is used to generate billing/aggregate/logging cycles logs
	 * 
	 * @param request
	 * @param response
	 */
	@SuppressWarnings({ "rawtypes", "unchecked" })
	private void doGenerateServiceLogs(HttpServletRequest request, HttpServletResponse response) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in doGenerateServiceLogs : ");
		}

		TransactionManager lTransactionManager = null;
		Connection lConnection = null;
		try {
			lTransactionManager = new TransactionManager();
			lTransactionManager.begin();
			lConnection = ServiceUtil.getInstance().getConnection();
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			lmDataAccessObject.setConnection(lConnection);

			// Generate billing cycles
			StringBuilder lBillingQuery = new StringBuilder();
			lBillingQuery.append("select sbc.*, o.end_date as contract_end_date ");
			lBillingQuery.append("from service_billing_cycle sbc ");
			lBillingQuery.append("inner join `order` o on sbc.contract_number = o.contract_number ");
			// lBillingQuery.append("where date(o.end_date) > date(now()) ");// need to re check
			lBillingQuery.append("where date(sbc.billing_cycle_end_date) <= curdate() and sbc.isNextCreated = 'N' and sbc.is_active = 'Y' ");
			lBillingQuery.append("and o.wfStage != 'OrderCancelled' limit 100");
			IOrderService lOrderService = new OrderServiceImpl();
			LMDataAccessObject lmDataAccessObjectForBilling = new LMDataAccessObject();
			List<HashMap<String, Object>> lBillingQueryResult = lmDataAccessObjectForBilling.fetchValues(lBillingQuery.toString(),
					null);
			HashMap<String, Integer> lContractAndOrderItemWiseBillingCycleIdMap = new HashMap<>();
			SimpleDateFormat lDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
			if (CollectionUtils.isNotEmpty(lBillingQueryResult)) {
				for (HashMap<String, Object> lBillingMap : lBillingQueryResult) {
					int lLastBillingCycleId = Integer.parseInt(lBillingMap.get("billing_cycle_id").toString());
					String lLastBillingCycleEndDateAsString = lBillingMap.get("billing_cycle_end_date").toString();
					Date lLastBillingCycleEndDate = lDateFormat.parse(lLastBillingCycleEndDateAsString);
					ServiceBillingCycle lServiceBillingCycle = new ServiceBillingCycle();
					Date lContractEndDate = StringUtils
							.getDateFromString(lBillingMap.get("contract_end_date").toString(), "yyyy-MM-dd");
					lServiceBillingCycle.setContract_number(String.valueOf(lBillingMap.get("contract_number")));
					lServiceBillingCycle.setOrder_item_id(String.valueOf(lBillingMap.get("order_item_id")));
					lServiceBillingCycle.setConsignee_arx_id(String.valueOf(lBillingMap.get("consignee_arx_id")));
					lServiceBillingCycle.setConsignee_post_id(String.valueOf(lBillingMap.get("consignee_post_id")));
					lServiceBillingCycle.setBilling_cycle_number(
							Integer.parseInt(lBillingMap.get("billing_cycle_number").toString()) + 1);
					Date lBillingCycleStartDate = DateUtility.addOrSubtractDays(lLastBillingCycleEndDate, 2);
					Date lBillingCycleEndDate = DateUtility
							.getEndDateByDuration(lLastBillingCycleEndDate,
									new Duration(String.valueOf(lBillingMap.get("billing_frequency_unit")),
											Integer.parseInt(lBillingMap.get("billing_frequency_value").toString())),
									true);
					boolean isNextCreated = false;
					boolean isNextNeedToCreate = true;
					Date lComparableBillingStartDate = StringUtils
							.getDateFromString(StringUtils.getDateAsString(lBillingCycleStartDate), "yyyy-MM-dd");
					Date lComparableBillingEndDate = StringUtils
							.getDateFromString(StringUtils.getDateAsString(lBillingCycleEndDate), "yyyy-MM-dd");
					if (lComparableBillingEndDate != null && lContractEndDate != null
							&& lComparableBillingEndDate.after(lContractEndDate)) {
						lBillingCycleEndDate = lContractEndDate;
						isNextCreated = true;
					}
					if (lComparableBillingStartDate != null && lContractEndDate != null
							&& lComparableBillingStartDate.after(lContractEndDate)) {
						isNextNeedToCreate = false;
					}
					lServiceBillingCycle.setBilling_cycle_start_date(lBillingCycleStartDate);
					lServiceBillingCycle.setBilling_cycle_end_date(lBillingCycleEndDate);

					lServiceBillingCycle.setBilling_frequency_value(
							Integer.parseInt(lBillingMap.get("billing_frequency_value").toString()));
					lServiceBillingCycle
							.setBilling_frequency_unit(String.valueOf(lBillingMap.get("billing_frequency_unit")));
					lServiceBillingCycle.setBilling_status(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_UNBILLED);
					lServiceBillingCycle.setBilling_cycle_seller_data("[]");
					lServiceBillingCycle.setBilling_cycle_approved_data("[]");
					if (isNextCreated) {
						lServiceBillingCycle.setWfStage(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_WAITING_TO_GENERATE_INVOICE);
						lServiceBillingCycle.setWfStatus(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_WAITING_TO_GENERATE_INVOICE);
						lServiceBillingCycle.setWfAction("waitingToGenerateInvoice");
						lServiceBillingCycle.setStageCaption("Waiting To Generate Invoice");
						lServiceBillingCycle.setStatusCaption("Waiting To Generate Invoice");						
					} else {
						lServiceBillingCycle.setWfStage(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_CURRENT);
						lServiceBillingCycle.setWfStatus(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_CURRENT);
						lServiceBillingCycle.setWfAction("current");
						lServiceBillingCycle.setStageCaption(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_CURRENT);
						lServiceBillingCycle.setStatusCaption(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_CURRENT);
					}
					lServiceBillingCycle.setNextCreated(isNextCreated);

					if (isNextNeedToCreate) {
						JSONObject lCreateBillingResponse = lOrderService.createServiceBillingCycle(lServiceBillingCycle);
						if (lCreateBillingResponse.has(WorkflowConstants.RESPONSE_CODE) && lCreateBillingResponse
								.getString(WorkflowConstants.RESPONSE_CODE).equalsIgnoreCase(WorkflowConstants.SUCCESS)
								&& lCreateBillingResponse.has("billing_cycle_id")) {
							lContractAndOrderItemWiseBillingCycleIdMap.put(
									String.valueOf(lBillingMap.get("contract_number")) + "##"
											+ String.valueOf(lBillingMap.get("order_item_id")) + "##"
											+ String.valueOf(lBillingMap.get("consignee_arx_id")),
									lCreateBillingResponse.getInt("billing_cycle_id"));

							// update last billing cycle status
							StringBuilder lUpdateLastBillingCycleQuery = new StringBuilder();
							lUpdateLastBillingCycleQuery.append("update service_billing_cycle set ");
							lUpdateLastBillingCycleQuery.append("wf_stage = ?, wf_status = ?, wf_action = ?, ");
							lUpdateLastBillingCycleQuery.append("stage_caption = ?, status_caption = ?, ");
							lUpdateLastBillingCycleQuery.append("isNextCreated = ?");
							lUpdateLastBillingCycleQuery.append("where billing_cycle_id = ? and is_active = 'Y' ");
							List lUpdateQueryParams = new ArrayList<>();
							lUpdateQueryParams
									.add(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_WAITING_TO_GENERATE_INVOICE);
							lUpdateQueryParams
									.add(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_WAITING_TO_GENERATE_INVOICE);
							lUpdateQueryParams.add("waitingToGenerateInvoice");
							lUpdateQueryParams.add("Waiting To Generate Invoice");
							lUpdateQueryParams.add("Waiting To Generate Invoice");
							lUpdateQueryParams.add(true);
							lUpdateQueryParams.add(lLastBillingCycleId);
							int numberOfRowUpdated = lmDataAccessObject
									.executeUpdate(lUpdateLastBillingCycleQuery.toString(), lUpdateQueryParams);
							if (numberOfRowUpdated <= 0) {
								logger.fatal("Last billing cycle status is not updated");
								throw new SystemException("",
										"Exception in doGenerateServiceLogs : last billing cycle status is not updated : ");
							}
						} else {
							throw new SystemException("",
									"Exception in doGenerateServiceLogs : billing not created : ");
						}
					} else {
						// update last billing cycle status
						StringBuilder lUpdateLastBillingCycleQuery = new StringBuilder();
						lUpdateLastBillingCycleQuery.append("update service_billing_cycle set ");
						lUpdateLastBillingCycleQuery.append("wf_stage = ?, wf_status = ?, wf_action = ?, ");
						lUpdateLastBillingCycleQuery.append("stage_caption = ?, status_caption = ?, ");
						lUpdateLastBillingCycleQuery.append("isNextCreated = ?");
						lUpdateLastBillingCycleQuery.append("where billing_cycle_id = ? and is_active = 'Y' ");
						List lUpdateQueryParams = new ArrayList<>();
						lUpdateQueryParams
								.add(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_WAITING_TO_GENERATE_INVOICE);
						lUpdateQueryParams
								.add(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_WAITING_TO_GENERATE_INVOICE);
						lUpdateQueryParams.add("waitingToGenerateInvoice");
						lUpdateQueryParams.add("Waiting To Generate Invoice");
						lUpdateQueryParams.add("Waiting To Generate Invoice");
						lUpdateQueryParams.add(true);
						lUpdateQueryParams.add(lLastBillingCycleId);
						int numberOfRowUpdated = lmDataAccessObject
								.executeUpdate(lUpdateLastBillingCycleQuery.toString(), lUpdateQueryParams);
						if (numberOfRowUpdated <= 0) {
							logger.fatal("Last billing cycle status is not updated");
							throw new SystemException("",
									"Exception in doGenerateServiceLogs : last billing cycle status is not updated : ");
						}
					}
				}
			}

			// Generate aggregate cycles
			StringBuilder lAggregateQuery = new StringBuilder();
			lAggregateQuery.append("select sac.*, o.end_date as contract_end_date ");
			lAggregateQuery.append("from service_aggregate_cycle sac ");
			lAggregateQuery.append("inner join `order` o on sac.contract_number = o.contract_number ");
			// lAggregateQuery.append("where date(o.end_date) > date(now()) ");// need to re check
			lAggregateQuery.append("where date(sac.aggregate_cycle_end_date) <= curdate() and sac.isNextCreated = 'N' and is_active = 'Y' ");
			lAggregateQuery.append("and o.wfStage != 'OrderCancelled' limit 100");
			LMDataAccessObject lmDataAccessObjectForAggregate = new LMDataAccessObject();
			List<HashMap<String, Object>> lAggregateQueryResult = lmDataAccessObjectForAggregate
					.fetchValues(lAggregateQuery.toString(), null);
			HashMap<String, Integer> lContractAndOrderItemWiseAggregateCycleIdMap = new HashMap<>();
			if (CollectionUtils.isNotEmpty(lAggregateQueryResult)) {
				for (HashMap<String, Object> lAggregateMap : lAggregateQueryResult) {
					int lLastAggregateCycleId = Integer.parseInt(lAggregateMap.get("aggregate_cycle_id").toString());
					String lCurrentBillingCycleId = lAggregateMap.get("billing_cycle_id").toString();
					String lLastAggregateCycleEndDateAsString = lAggregateMap.get("aggregate_cycle_end_date")
							.toString();
					Date lLastAggregateCycleEndDate = lDateFormat.parse(lLastAggregateCycleEndDateAsString);
					Date lContractEndDate = StringUtils
							.getDateFromString(lAggregateMap.get("contract_end_date").toString(), "yyyy-MM-dd");
					ServiceAggregateCycle lServiceAggregateCycle = new ServiceAggregateCycle();
					String lContractNumber = String.valueOf(lAggregateMap.get("contract_number"));
					lServiceAggregateCycle.setContract_number(lContractNumber);
					lServiceAggregateCycle.setOrder_item_id(String.valueOf(lAggregateMap.get("order_item_id")));
					lServiceAggregateCycle.setConsignee_arx_id(String.valueOf(lAggregateMap.get("consignee_arx_id")));
					lServiceAggregateCycle.setConsignee_post_id(String.valueOf(lAggregateMap.get("consignee_post_id")));
					lServiceAggregateCycle.setAggregate_cycle_number(
							Integer.parseInt(lAggregateMap.get("aggregate_cycle_number").toString()) + 1);
					lServiceAggregateCycle.setAggregate_frequency_value(
							Integer.parseInt(lAggregateMap.get("aggregate_frequency_value").toString()));
					lServiceAggregateCycle
							.setAggregate_frequency_unit(String.valueOf(lAggregateMap.get("aggregate_frequency_unit")));
					Date lAggregateCycleStartDate = DateUtility.addOrSubtractDays(lLastAggregateCycleEndDate, 2);
					Date lAggregateCycleEndDate = DateUtility.getEndDateByDuration(lLastAggregateCycleEndDate,
							new Duration(String.valueOf(lAggregateMap.get("aggregate_frequency_unit")),
									Integer.parseInt(lAggregateMap.get("aggregate_frequency_value").toString())),
							true);
					boolean isNextCreated = false;
					boolean isNextNeedToCreate = true;
					Date lComparableAggregateSatrtDate = StringUtils
							.getDateFromString(StringUtils.getDateAsString(lAggregateCycleStartDate), "yyyy-MM-dd");
					Date lComparableAggregateEndDate = StringUtils
							.getDateFromString(StringUtils.getDateAsString(lAggregateCycleEndDate), "yyyy-MM-dd");
					if (lComparableAggregateEndDate != null && lContractEndDate != null
							&& lComparableAggregateEndDate.after(lContractEndDate)) {
						lAggregateCycleEndDate = lContractEndDate;
						isNextCreated = true;
					}
					if (lComparableAggregateSatrtDate != null && lContractEndDate != null
							&& lComparableAggregateSatrtDate.after(lContractEndDate)) {
						isNextNeedToCreate = false;
					}
					lServiceAggregateCycle.setAggregate_cycle_start_date(lAggregateCycleStartDate);
					lServiceAggregateCycle.setAggregate_cycle_end_date(lAggregateCycleEndDate);
					lServiceAggregateCycle.setAggregate_cycle_seller_data("[]");
					lServiceAggregateCycle.setAggregate_cycle_approved_data("[]");
					if (isNextCreated)
						lServiceAggregateCycle
								.setWfStatus(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_WAITING_FOR_LOGSHEET_UPLOAD);
					else
						lServiceAggregateCycle.setWfStatus(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_DRAFT);
					lServiceAggregateCycle.setNextCreated(isNextCreated);

					StringBuilder lBillingSelectQuery = new StringBuilder();
					lBillingSelectQuery.append("select ");
					lBillingSelectQuery.append("billing_cycle_end_date, isNextCreated ");
					lBillingSelectQuery.append("from service_billing_cycle ");
					lBillingSelectQuery.append("where billing_cycle_id = ? and is_active = 'Y' ");
					List<String> lBillingSelectQueryParams = new ArrayList<>();
					lBillingSelectQueryParams.add(lCurrentBillingCycleId);
					LMDataAccessObject lmDataAccessObjectForBillingEnd = new LMDataAccessObject();
					List<HashMap<String, Object>> lBillingResult = lmDataAccessObjectForBillingEnd
							.fetchValues(lBillingSelectQuery.toString(), lBillingSelectQueryParams);
					if (StringUtils.isNotEmpty(lBillingResult)) {
						HashMap<String, Object> lDataMap = lBillingResult.get(0);
						Date lBillingEndDate = StringUtils
								.getDateFromString(lDataMap.get("billing_cycle_end_date").toString(), "yyyy-MM-dd");
						Date lAggregateStartDate = StringUtils
								.getDateFromString(StringUtils.getDateAsString(lAggregateCycleStartDate), "yyyy-MM-dd");
						Date lAggregateEndDate = StringUtils
								.getDateFromString(StringUtils.getDateAsString(lAggregateCycleEndDate), "yyyy-MM-dd");
						if (lAggregateEndDate.after(lBillingEndDate) && (lBillingEndDate.after(lAggregateStartDate)
								|| lBillingEndDate.equals(lAggregateStartDate))) {
							lServiceAggregateCycle.setAggregate_cycle_end_date(lBillingEndDate);
							lAggregateEndDate = lBillingEndDate;
							lServiceAggregateCycle.setBilling_cycle_id(Integer.parseInt(lCurrentBillingCycleId));
						}
						/*if (lBillingEndDate.after(lAggregateStartDate) && (lBillingEndDate.after(lAggregateEndDate))
								|| lBillingEndDate.equals(lAggregateEndDate)) {
							lServiceAggregateCycle.setBilling_cycle_id(Integer.parseInt(lCurrentBillingCycleId));
						} else {*/
							StringBuilder lDateWiseBillingQuery = new StringBuilder();
							lDateWiseBillingQuery.append("select billing_cycle_id, billing_cycle_end_date ");
							lDateWiseBillingQuery.append("from service_billing_cycle ");
							lDateWiseBillingQuery.append("where contract_number = ? ");
							lDateWiseBillingQuery.append("and order_item_id = ? ");
							lDateWiseBillingQuery.append("and consignee_arx_id = ? ");
							lDateWiseBillingQuery.append("and date(?) >= date(billing_cycle_start_date) ");
							lDateWiseBillingQuery.append("and date(?) <= date(billing_cycle_end_date) and is_active = 'Y' ");
							List<String> lDateWiseBillingQueryParams = new ArrayList<>();
							lDateWiseBillingQueryParams.add(lContractNumber);
							lDateWiseBillingQueryParams.add(String.valueOf(lAggregateMap.get("order_item_id")));
							lDateWiseBillingQueryParams.add(String.valueOf(lAggregateMap.get("consignee_arx_id")));
							lDateWiseBillingQueryParams.add(StringUtils.getDateAsString(lAggregateCycleStartDate));
							lDateWiseBillingQueryParams.add(StringUtils.getDateAsString(lAggregateEndDate));
							List<HashMap<String, Object>> lDateWiseResult = lmDataAccessObjectForBillingEnd
									.fetchValues(lDateWiseBillingQuery.toString(), lDateWiseBillingQueryParams);
							if (StringUtils.isNotEmpty(lDateWiseResult)) {
								HashMap<String, Object> lDateWiseMap = lDateWiseResult.get(0);
								String lDateWiseBillingCycleId = lDateWiseMap.get("billing_cycle_id").toString();
								Date lBillingCycleEndDate = StringUtils.getDateFromString(
										lDateWiseMap.get("billing_cycle_end_date").toString(), "yyyy-MM-dd");
								lServiceAggregateCycle.setBilling_cycle_id(Integer.parseInt(lDateWiseBillingCycleId));
								if (lAggregateEndDate.after(lBillingCycleEndDate)) {
									lServiceAggregateCycle.setAggregate_cycle_end_date(lBillingCycleEndDate);
								}
							} else if (lContractAndOrderItemWiseBillingCycleIdMap
									.get(String.valueOf(lAggregateMap.get("contract_number")) + "##"
											+ String.valueOf(lAggregateMap.get("order_item_id"))+ "##"
													+ String.valueOf(lAggregateMap.get("consignee_arx_id"))) != null) {
								lServiceAggregateCycle.setBilling_cycle_id(lContractAndOrderItemWiseBillingCycleIdMap
										.get(String.valueOf(lAggregateMap.get("contract_number")) + "##"
												+ String.valueOf(lAggregateMap.get("order_item_id")) + "##"
												+ String.valueOf(lAggregateMap.get("consignee_arx_id"))));
							} else {
								lServiceAggregateCycle.setBilling_cycle_id(Integer.parseInt(lCurrentBillingCycleId));
							}
//						}
					}

					if (isNextNeedToCreate) {
						JSONObject lCreateAggregateResponse = lOrderService.createAggregateCycle(lServiceAggregateCycle);
						if (lCreateAggregateResponse.has(WorkflowConstants.RESPONSE_CODE)
								&& lCreateAggregateResponse.getString(WorkflowConstants.RESPONSE_CODE)
										.equalsIgnoreCase(WorkflowConstants.SUCCESS)
								&& lCreateAggregateResponse.has("aggregate_cycle_id")) {
							lContractAndOrderItemWiseAggregateCycleIdMap.put(
									String.valueOf(lAggregateMap.get("contract_number")) + "##"
											+ String.valueOf(lAggregateMap.get("order_item_id")) + "##"
											+ String.valueOf(lAggregateMap.get("consignee_arx_id")),
									lCreateAggregateResponse.getInt("aggregate_cycle_id"));

							// update last aggregate cycle status
							StringBuilder lUpdateAggregateCycleQuery = new StringBuilder();
							lUpdateAggregateCycleQuery.append("update service_aggregate_cycle ");
							lUpdateAggregateCycleQuery.append("set wfStatus = ?, isNextCreated = ? ");
							lUpdateAggregateCycleQuery.append("where aggregate_cycle_id = ? and is_active = 'Y' limit 1");
							List lUpdateQueryParams = new ArrayList<>();
							lUpdateQueryParams
									.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_WAITING_FOR_LOGSHEET_UPLOAD);
							lUpdateQueryParams.add(true);
							lUpdateQueryParams.add(lLastAggregateCycleId);
							int numberOfRowUpdated = lmDataAccessObject
									.executeUpdate(lUpdateAggregateCycleQuery.toString(), lUpdateQueryParams);
							if (numberOfRowUpdated <= 0) {
								logger.fatal("Last aggregate cycle status is not updated");
								throw new SystemException("",
										"Exception in doGenerateServiceLogs : last aggregate cycle status is not updated : ");
							} else if (ConfigReader.getProperty("LOGSHEET_MAIL_REQUIRED")
									.equalsIgnoreCase(WorkflowConstants.GEM_YES)) {
								// send mail to consignee
								StringBuilder lLogVerificationCycle = new StringBuilder();
								lLogVerificationCycle
										.append(lAggregateMap.get("aggregate_cycle_start_date").toString());
								lLogVerificationCycle.append(" - ");
								lLogVerificationCycle.append(lAggregateMap.get("aggregate_cycle_end_date").toString());
								String lDateTime = StringUtils
										.getDateAsString(DateUtility.addOrSubtractDays(new Date(), 4));
								MailNotificationUtility.afterGenerationOfLogSheetMailToConsignee(lContractNumber,
										lLogVerificationCycle.toString(), lDateTime);
							}
						} else {
							throw new SystemException("",
									"Exception in doGenerateServiceLogs : aggregate not created : ");
						}
					} else {
						// update last aggregate cycle status
						StringBuilder lUpdateAggregateCycleQuery = new StringBuilder();
						lUpdateAggregateCycleQuery.append("update service_aggregate_cycle ");
						lUpdateAggregateCycleQuery.append("set wfStatus = ?, isNextCreated = ? ");
						lUpdateAggregateCycleQuery.append("where aggregate_cycle_id = ? and is_active = 'Y' limit 1");
						List lUpdateQueryParams = new ArrayList<>();
						lUpdateQueryParams.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_WAITING_FOR_LOGSHEET_UPLOAD);
						lUpdateQueryParams.add(true);
						lUpdateQueryParams.add(lLastAggregateCycleId);
						int numberOfRowUpdated = lmDataAccessObject.executeUpdate(lUpdateAggregateCycleQuery.toString(),
								lUpdateQueryParams);
						if (numberOfRowUpdated <= 0) {
							logger.fatal("Last aggregate cycle status is not updated");
							throw new SystemException("",
									"Exception in doGenerateServiceLogs : last aggregate cycle status is not updated : ");
						}
					}
				}
			}

			// Generate logging cycles
			/*StringBuilder lLoggingQuery = new StringBuilder();
			lLoggingQuery.append("select sl.*, o.end_date as contract_end_date, ");
			lLoggingQuery.append("oi.log_params as oi_log_params, ");
			lLoggingQuery.append("oi.log_level as oi_log_level, oi.quantity as oi_quantity ");
			lLoggingQuery.append("from service_log sl ");
			lLoggingQuery.append("inner join `order` o on sl.contract_number = o.contract_number ");
			lLoggingQuery.append("inner join orderitem oi on sl.order_item_id = oi.id and sl.contract_number = oi.contract_number ");
			// lLoggingQuery.append("where date(o.end_date) > date(now()) ");// need to re check
			lLoggingQuery.append("where date(sl.end_date) <= date(now()) and sl.isNextCreated = 'N'");
			LMDataAccessObject lmDataAccessObjectForLogging = new LMDataAccessObject();
			List<HashMap<String, Object>> lLoggingQueryResult = lmDataAccessObjectForLogging.fetchValues(lLoggingQuery.toString(),
					null);
			if (CollectionUtils.isNotEmpty(lLoggingQueryResult)) {
				for (HashMap<String, Object> lLoggingMap : lLoggingQueryResult) {
					int lLastLogCycleId = Integer.parseInt(lLoggingMap.get("service_log_id").toString());
					String lCurrentAggregateCycleId = lLoggingMap.get("aggregate_cycle_id").toString();
					String lContractNumber = String.valueOf(lLoggingMap.get("contract_number"));
					Date lContractEndDate = StringUtils
							.getDateFromString(lLoggingMap.get("contract_end_date").toString(), "yyyy-MM-dd");
					ServiceLog lServiceLog = new ServiceLog();
					String lLastLogCycleEndDateAsString = lLoggingMap.get("end_date").toString();
					Date lLastLogCycleEndDate = lDateFormat.parse(lLastLogCycleEndDateAsString);
					if (StringUtils.isNotBlank(lLoggingMap.get("oi_log_level").toString()) && lLoggingMap
							.get("oi_log_level").toString().equalsIgnoreCase(WorkflowConstants.CONSUMABLE_UNIT)) {
						Map<String, String> lConsumableDataMap = this.getConsumableUnitData(lContractNumber,
								lLoggingMap.get("order_item_id").toString(),
								lLoggingMap.get("consignee_arx_id").toString(), lLoggingMap.get("slot_id").toString());
						if (lConsumableDataMap != null && lConsumableDataMap.size() > 0) {
							lServiceLog.setConsumable_unit_id(
									lConsumableDataMap.get(lLoggingMap.get("consignee_arx_id").toString() + "##"
											+ lLoggingMap.get("slot_id").toString()));
							lServiceLog.setSlot_id(lLoggingMap.get("slot_id").toString());
						}
					}
					lServiceLog.setContract_number(lContractNumber);
					lServiceLog.setOrder_item_id(String.valueOf(lLoggingMap.get("order_item_id")));
					lServiceLog.setConsignee_arx_id(lLoggingMap.get("consignee_arx_id").toString());
					Date lLogCycleStartDate = DateUtility.addOrSubtractDays(lLastLogCycleEndDate, 2);
					Date lLogCycleEndDate = DateUtility
							.getEndDateByDuration(lLastLogCycleEndDate,
									new Duration(String.valueOf(lLoggingMap.get("logging_frequency_unit")),
											Integer.parseInt(lLoggingMap.get("logging_frequency_value").toString())),
									true);
					boolean isNextCreated = false;
					Date lComparableLogEndDate = StringUtils
							.getDateFromString(StringUtils.getDateAsString(lLogCycleEndDate), "yyyy-MM-dd");
					if (lComparableLogEndDate != null && lContractEndDate != null
							&& lComparableLogEndDate.after(lContractEndDate)) {
						lLogCycleEndDate = lContractEndDate;
						isNextCreated = true;
					}
					lServiceLog.setStart_date(lLogCycleStartDate);
					lServiceLog.setEnd_date(lLogCycleEndDate);
					JsonElement lSellerEnteredData = new JsonParser().parse(JSONUtility
							.getSellerEnteredDataFromLogParams(String.valueOf(lLoggingMap.get("oi_log_params")),
									String.valueOf(lLoggingMap.get("oi_log_level")),
									Integer.parseInt(lLoggingMap.get("oi_quantity").toString()))
							.toString());
					lServiceLog.setSeller_entered_data(lSellerEnteredData);
					lServiceLog.setConsignee_approved_data(lSellerEnteredData);
					lServiceLog.setLogging_frequency_value(
							Integer.parseInt(lLoggingMap.get("logging_frequency_value").toString()));
					lServiceLog.setLogging_frequency_unit(String.valueOf(lLoggingMap.get("logging_frequency_unit")));
					lServiceLog.setWfStage("New");
					lServiceLog.setWfStatus("New");
					lServiceLog.setNextCreated(isNextCreated);

					StringBuilder lAggregateSelectQuery = new StringBuilder();
					lAggregateSelectQuery.append("select ");
					lAggregateSelectQuery.append("aggregate_cycle_end_date, isNextCreated ");
					lAggregateSelectQuery.append("from service_aggregate_cycle ");
					lAggregateSelectQuery.append("where aggregate_cycle_id = ?");
					List<String> lAggregateSelectQueryParams = new ArrayList<>();
					lAggregateSelectQueryParams.add(lCurrentAggregateCycleId);
					LMDataAccessObject lmDataAccessObjectForAggregateEnd = new LMDataAccessObject();
					List<HashMap<String, Object>> lAggregateResult = lmDataAccessObjectForAggregateEnd
							.fetchValues(lAggregateSelectQuery.toString(), lAggregateSelectQueryParams);
					if (StringUtils.isNotEmpty(lAggregateResult)) {
						HashMap<String, Object> lDataMap = lAggregateResult.get(0);
						Date lAggregateEndDate = StringUtils
								.getDateFromString(lDataMap.get("aggregate_cycle_end_date").toString(), "yyyy-MM-dd");
						Date lLogStartDate = StringUtils
								.getDateFromString(StringUtils.getDateAsString(lLogCycleStartDate), "yyyy-MM-dd");
						Date lLogEndDate = StringUtils.getDateFromString(StringUtils.getDateAsString(lLogCycleEndDate),
								"yyyy-MM-dd");
						if (lAggregateEndDate.after(lLogStartDate) && (lAggregateEndDate.after(lLogEndDate))
								|| lAggregateEndDate.equals(lLogEndDate)) {
							lServiceLog.setAggregate_cycle_id(Integer.parseInt(lCurrentAggregateCycleId));
						} else {
							StringBuilder lDateWiseAggregateQuery = new StringBuilder();
							lDateWiseAggregateQuery.append("select aggregate_cycle_id ");
							lDateWiseAggregateQuery.append("from service_aggregate_cycle ");
							lDateWiseAggregateQuery.append("where contract_number = ? ");
							lDateWiseAggregateQuery.append("and ((date(aggregate_cycle_start_date) > date(?) ");
							lDateWiseAggregateQuery.append("and date(aggregate_cycle_end_date) < date(?)) ");
							lDateWiseAggregateQuery.append("OR (date(aggregate_cycle_start_date) = date(?) ");
							lDateWiseAggregateQuery.append("OR date(aggregate_cycle_end_date) = date(?)))");
							List<String> lDateWiseAggregateQueryParams = new ArrayList<>();
							lDateWiseAggregateQueryParams.add(lContractNumber);
							lDateWiseAggregateQueryParams.add(StringUtils.getDateAsString(lLogCycleStartDate));
							lDateWiseAggregateQueryParams.add(StringUtils.getDateAsString(lLogCycleEndDate));
							lDateWiseAggregateQueryParams.add(StringUtils.getDateAsString(lLogCycleStartDate));
							lDateWiseAggregateQueryParams.add(StringUtils.getDateAsString(lLogCycleEndDate));
							List<HashMap<String, Object>> lDateWiseResult = lmDataAccessObjectForAggregateEnd
									.fetchValues(lDateWiseAggregateQuery.toString(), lDateWiseAggregateQueryParams);
							if (StringUtils.isNotEmpty(lDateWiseResult)) {
								HashMap<String, Object> lDateWiseMap = lDateWiseResult.get(0);
								String lDateWiseAggregateCycleId = lDateWiseMap.get("aggregate_cycle_id").toString();
								lServiceLog.setAggregate_cycle_id(Integer.parseInt(lDateWiseAggregateCycleId));
							} else if (lContractAndOrderItemWiseAggregateCycleIdMap
									.get(String.valueOf(lLoggingMap.get("contract_number")) + "##"
											+ String.valueOf(lLoggingMap.get("order_item_id"))) != null) {
								lServiceLog.setAggregate_cycle_id(lContractAndOrderItemWiseAggregateCycleIdMap
										.get(String.valueOf(lLoggingMap.get("contract_number")) + "##"
												+ String.valueOf(lLoggingMap.get("order_item_id"))));// get from parent
							} else {
								lServiceLog.setAggregate_cycle_id(Integer.parseInt(lCurrentAggregateCycleId));
							}
						}
					}

					boolean isNextLogNeedToCreate = true;
					Date lLastLogEndDate = StringUtils.getDateFromString(lLoggingMap.get("end_date").toString(),
							"yyyy-MM-dd");
					Date lLogStartDate = StringUtils.getDateFromString(StringUtils.getDateAsString(lLogCycleStartDate),
							"yyyy-MM-dd");
					Date lLogEndDate = StringUtils.getDateFromString(StringUtils.getDateAsString(lLogCycleEndDate),
							"yyyy-MM-dd");
					if (lLastLogEndDate.equals(lLogStartDate) || lLastLogEndDate.equals(lLogEndDate)) {
						isNextLogNeedToCreate = false;
					}
					if (isNextLogNeedToCreate) {
						JSONObject lCreateLogResponse = lOrderService.createServiceLog(lServiceLog);
						if (lCreateLogResponse.has(WorkflowConstants.RESPONSE_CODE) && lCreateLogResponse
								.getString(WorkflowConstants.RESPONSE_CODE).equalsIgnoreCase(WorkflowConstants.SUCCESS)
								&& lCreateLogResponse.has("service_log_id")) {
							// update last log cycle status
							StringBuilder lUpdateLogCycleQuery = new StringBuilder();
							lUpdateLogCycleQuery.append("update service_log ");
							lUpdateLogCycleQuery.append("set isNextCreated = ? ");
							lUpdateLogCycleQuery.append("where service_log_id = ? limit 1");
							List lUpdateQueryParams = new ArrayList<>();
							lUpdateQueryParams.add(true);
							lUpdateQueryParams.add(lLastLogCycleId);
							int numberOfRowUpdated = lmDataAccessObject.executeUpdate(lUpdateLogCycleQuery.toString(),
									lUpdateQueryParams);
							if (numberOfRowUpdated <= 0) {
								logger.fatal("Last log cycle status is not updated");
								throw new SystemException("",
										"Exception in doGenerateServiceLogs : last log cycle status is not updated : ");
							}
						} else {
							throw new SystemException("", "Exception in doGenerateServiceLogs : log not created : ");
						}
					}
				}
			}*/
			//commit the transaction
			lTransactionManager.commit();
		} catch (Exception e1) {
			logger.fatal("Exception in doGenerateServiceLogs : ", e1);
			try {
				lTransactionManager.rollback();
				try {
					lConnection.close();
				} catch (SQLException sqlException) {
					logger.fatal("Exception while closing the connection : ", sqlException);
				}
			} catch (Exception e2) {
				logger.fatal("Exception while rolling back the transaction : ", e2);
			}
		} finally {
			lTransactionManager.rollback();
			try {
				if (!lConnection.isClosed()) {
					lConnection.close();
				}
			} catch (SQLException sqlException) {
				logger.fatal("Exception while closing the connection : ", sqlException);
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving from doGenerateServiceLogs : ");
		}
	}

	/*@SuppressWarnings({ "unchecked", "rawtypes" })
	private Map<String, String> getConsumableUnitData(String pContractNumber, String pOrderItemId,
			String pConsigneeArxId, String pSlotId) {
		LMDataAccessObject accessObject = new LMDataAccessObject();
		StringBuilder lConsumableUnitQuery = new StringBuilder();
		lConsumableUnitQuery.append("select consumable_unit_data_id, consignee_arx_id, slot ");
		lConsumableUnitQuery.append("from consumable_unit_data ");
		lConsumableUnitQuery.append("where contract_number = ? and ");
		lConsumableUnitQuery.append("order_item_id = ? and ");
		lConsumableUnitQuery.append("consignee_arx_id = ? and ");
		lConsumableUnitQuery.append("slot = ? and ");
		lConsumableUnitQuery.append("is_active = ? ");
		List lConsumableUnitQueryParams = new ArrayList<>();
		lConsumableUnitQueryParams.add(pContractNumber);
		lConsumableUnitQueryParams.add(pOrderItemId);
		lConsumableUnitQueryParams.add(pConsigneeArxId);
		lConsumableUnitQueryParams.add(pSlotId);
		lConsumableUnitQueryParams.add("true");

		Map<String, String> lReturnMap = new HashMap<>();
		List<HashMap<String, Object>> lConsumableUnitDataList = null;
		try {
			lConsumableUnitDataList = accessObject.fetchValues(lConsumableUnitQuery.toString(),
					lConsumableUnitQueryParams);
			if (StringUtils.isNotEmpty(lConsumableUnitDataList)) {
				for (HashMap<String, Object> lConsumableUnitDataMap : lConsumableUnitDataList) {
					lReturnMap.put(
							lConsumableUnitDataMap.get("consignee_arx_id").toString() + "##"
									+ lConsumableUnitDataMap.get("slot").toString(),
							lConsumableUnitDataMap.get("consumable_unit_data_id").toString());
				}
			}
		} catch (Exception e) {
			logger.fatal("Exception in getConsumableUnitData : ", e);
		}

		return lReturnMap;
	}*/
}
