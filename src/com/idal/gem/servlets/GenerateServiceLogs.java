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

import com.idal.gem.constants.LiteralConstants;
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
					int lLastBillingCycleId = Integer.parseInt(lBillingMap.get(WorkflowConstants.BILLING_CYCLE_ID).toString());
					String lLastBillingCycleEndDateAsString = lBillingMap.get(WorkflowConstants.BILLING_CYCLE_END_DATE).toString();
					Date lLastBillingCycleEndDate = lDateFormat.parse(lLastBillingCycleEndDateAsString);
					ServiceBillingCycle lServiceBillingCycle = new ServiceBillingCycle();
					Date lContractEndDate = StringUtils
							.getDateFromString(lBillingMap.get(LiteralConstants.CONTRACT_END_DATE).toString(), WorkflowConstants.DATE_FORMAT_1);
					lServiceBillingCycle.setContract_number(String.valueOf(lBillingMap.get(WorkflowConstants.DB_CONTRACT_NUMBER)));
					lServiceBillingCycle.setOrder_item_id(String.valueOf(lBillingMap.get(WorkflowConstants.ORDER_ITEM_ID)));
					lServiceBillingCycle.setConsignee_arx_id(String.valueOf(lBillingMap.get(WorkflowConstants.CONSIGNEE_ARX_ID)));
					lServiceBillingCycle.setConsignee_post_id(String.valueOf(lBillingMap.get(WorkflowConstants.CONSIGNEE_POST_ID)));
					lServiceBillingCycle.setBilling_cycle_number(
							Integer.parseInt(lBillingMap.get(LiteralConstants.BILLING_CYCLE_NUMBER).toString()) + 1);
					Date lBillingCycleStartDate = DateUtility.addOrSubtractDays(lLastBillingCycleEndDate, 2);
					Date lBillingCycleEndDate = DateUtility
							.getEndDateByDuration(lLastBillingCycleEndDate,
									new Duration(String.valueOf(lBillingMap.get(LiteralConstants.BILLING_FREQUENCY_UNIT)),
											Integer.parseInt(lBillingMap.get(LiteralConstants.BILLING_FREQUENCY_VALUE).toString())),
									true);
					boolean isNextCreated = false;
					boolean isNextNeedToCreate = true;
					Date lComparableBillingStartDate = StringUtils
							.getDateFromString(StringUtils.getDateAsString(lBillingCycleStartDate), WorkflowConstants.DATE_FORMAT_1);
					Date lComparableBillingEndDate = StringUtils
							.getDateFromString(StringUtils.getDateAsString(lBillingCycleEndDate), WorkflowConstants.DATE_FORMAT_1);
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
							Integer.parseInt(lBillingMap.get(LiteralConstants.BILLING_FREQUENCY_VALUE).toString()));
					lServiceBillingCycle
							.setBilling_frequency_unit(String.valueOf(lBillingMap.get(LiteralConstants.BILLING_FREQUENCY_UNIT)));
					lServiceBillingCycle.setBilling_status(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_UNBILLED);
					lServiceBillingCycle.setBilling_cycle_seller_data("[]");
					lServiceBillingCycle.setBilling_cycle_approved_data("[]");
					if (isNextCreated) {
						lServiceBillingCycle.setWfStage(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_WAITING_TO_GENERATE_INVOICE);
						lServiceBillingCycle.setWfStatus(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_WAITING_TO_GENERATE_INVOICE);
						lServiceBillingCycle.setWfAction(WorkflowConstants.WFACTION_WAITING);
						lServiceBillingCycle.setStageCaption(WorkflowConstants.WFACTION_WAITING_1);
						lServiceBillingCycle.setStatusCaption(WorkflowConstants.WFACTION_WAITING_1);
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
								&& lCreateBillingResponse.has(WorkflowConstants.BILLING_CYCLE_ID)) {
							lContractAndOrderItemWiseBillingCycleIdMap.put(
									String.valueOf(lBillingMap.get(WorkflowConstants.DB_CONTRACT_NUMBER)) + "##"
											+ String.valueOf(lBillingMap.get(WorkflowConstants.ORDER_ITEM_ID)) + "##"
											+ String.valueOf(lBillingMap.get(WorkflowConstants.CONSIGNEE_ARX_ID)),
									lCreateBillingResponse.getInt(WorkflowConstants.BILLING_CYCLE_ID));

							// update last billing cycle status
							StringBuilder lUpdateLastBillingCycleQuery = new StringBuilder();
							lUpdateLastBillingCycleQuery.append("update service_billing_cycle set ");
							lUpdateLastBillingCycleQuery.append("wf_stage = ?, wf_status = ?, wf_action = ?, ");
							lUpdateLastBillingCycleQuery.append("stage_caption = ?, status_caption = ?, ");
							lUpdateLastBillingCycleQuery.append("isNextCreated = ?");
							lUpdateLastBillingCycleQuery.append(LiteralConstants.BILLING_QUERY_PARAM);
							List lUpdateQueryParams = new ArrayList<>();
							lUpdateQueryParams
									.add(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_WAITING_TO_GENERATE_INVOICE);
							lUpdateQueryParams
									.add(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_WAITING_TO_GENERATE_INVOICE);
							lUpdateQueryParams.add(WorkflowConstants.WFACTION_WAITING);
							lUpdateQueryParams.add(WorkflowConstants.WFACTION_WAITING_1);
							lUpdateQueryParams.add(WorkflowConstants.WFACTION_WAITING_1);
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
						lUpdateLastBillingCycleQuery.append(LiteralConstants.BILLING_QUERY_PARAM);
						List lUpdateQueryParams = new ArrayList<>();
						lUpdateQueryParams
								.add(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_WAITING_TO_GENERATE_INVOICE);
						lUpdateQueryParams
								.add(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_WAITING_TO_GENERATE_INVOICE);
						lUpdateQueryParams.add(WorkflowConstants.WFACTION_WAITING);
						lUpdateQueryParams.add(WorkflowConstants.WFACTION_WAITING_1);
						lUpdateQueryParams.add(WorkflowConstants.WFACTION_WAITING_1);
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
			lAggregateQuery.append("where date(sac.aggregate_cycle_end_date) <= curdate() and sac.isNextCreated = 'N' and is_active = 'Y' ");
			lAggregateQuery.append("and o.wfStage != 'OrderCancelled' limit 100");
			LMDataAccessObject lmDataAccessObjectForAggregate = new LMDataAccessObject();
			List<HashMap<String, Object>> lAggregateQueryResult = lmDataAccessObjectForAggregate
					.fetchValues(lAggregateQuery.toString(), null);
			HashMap<String, Integer> lContractAndOrderItemWiseAggregateCycleIdMap = new HashMap<>();
			if (CollectionUtils.isNotEmpty(lAggregateQueryResult)) {
				for (HashMap<String, Object> lAggregateMap : lAggregateQueryResult) {
					int lLastAggregateCycleId = Integer.parseInt(lAggregateMap.get(WorkflowConstants.AGGREGATE_CYCLE_ID).toString());
					String lCurrentBillingCycleId = lAggregateMap.get(WorkflowConstants.BILLING_CYCLE_ID).toString();
					String lLastAggregateCycleEndDateAsString = lAggregateMap.get("aggregate_cycle_end_date")
							.toString();
					Date lLastAggregateCycleEndDate = lDateFormat.parse(lLastAggregateCycleEndDateAsString);
					Date lContractEndDate = StringUtils
							.getDateFromString(lAggregateMap.get(LiteralConstants.CONTRACT_END_DATE).toString(), WorkflowConstants.DATE_FORMAT_1);
					ServiceAggregateCycle lServiceAggregateCycle = new ServiceAggregateCycle();
					String lContractNumber = String.valueOf(lAggregateMap.get(WorkflowConstants.DB_CONTRACT_NUMBER));
					lServiceAggregateCycle.setContract_number(lContractNumber);
					lServiceAggregateCycle.setOrder_item_id(String.valueOf(lAggregateMap.get(WorkflowConstants.ORDER_ITEM_ID)));
					lServiceAggregateCycle.setConsignee_arx_id(String.valueOf(lAggregateMap.get(WorkflowConstants.CONSIGNEE_ARX_ID)));
					lServiceAggregateCycle.setConsignee_post_id(String.valueOf(lAggregateMap.get(WorkflowConstants.CONSIGNEE_POST_ID)));
					lServiceAggregateCycle.setAggregate_cycle_number(
							Integer.parseInt(lAggregateMap.get("aggregate_cycle_number").toString()) + 1);
					lServiceAggregateCycle.setAggregate_frequency_value(
							Integer.parseInt(lAggregateMap.get(LiteralConstants.AGGREGATE_FREQUENCY_VALUE).toString()));
					lServiceAggregateCycle
							.setAggregate_frequency_unit(String.valueOf(lAggregateMap.get(LiteralConstants.AGGREGATE_FREQUENCY_UNIT)));
					Date lAggregateCycleStartDate = DateUtility.addOrSubtractDays(lLastAggregateCycleEndDate, 2);
					Date lAggregateCycleEndDate = DateUtility.getEndDateByDuration(lLastAggregateCycleEndDate,
							new Duration(String.valueOf(lAggregateMap.get(LiteralConstants.AGGREGATE_FREQUENCY_UNIT)),
									Integer.parseInt(lAggregateMap.get(LiteralConstants.AGGREGATE_FREQUENCY_VALUE).toString())),
							true);
					boolean isNextCreated = false;
					boolean isNextNeedToCreate = true;
					Date lComparableAggregateSatrtDate = StringUtils
							.getDateFromString(StringUtils.getDateAsString(lAggregateCycleStartDate), WorkflowConstants.DATE_FORMAT_1);
					Date lComparableAggregateEndDate = StringUtils
							.getDateFromString(StringUtils.getDateAsString(lAggregateCycleEndDate), WorkflowConstants.DATE_FORMAT_1);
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
					lBillingSelectQuery.append(LiteralConstants.BILLING_QUERY_PARAM);
					List<String> lBillingSelectQueryParams = new ArrayList<>();
					lBillingSelectQueryParams.add(lCurrentBillingCycleId);
					LMDataAccessObject lmDataAccessObjectForBillingEnd = new LMDataAccessObject();
					List<HashMap<String, Object>> lBillingResult = lmDataAccessObjectForBillingEnd
							.fetchValues(lBillingSelectQuery.toString(), lBillingSelectQueryParams);
					if (StringUtils.isNotEmpty(lBillingResult)) {
						HashMap<String, Object> lDataMap = lBillingResult.get(0);
						Date lBillingEndDate = StringUtils
								.getDateFromString(lDataMap.get(WorkflowConstants.BILLING_CYCLE_END_DATE).toString(), WorkflowConstants.DATE_FORMAT_1);
						Date lAggregateStartDate = StringUtils
								.getDateFromString(StringUtils.getDateAsString(lAggregateCycleStartDate), WorkflowConstants.DATE_FORMAT_1);
						Date lAggregateEndDate = StringUtils
								.getDateFromString(StringUtils.getDateAsString(lAggregateCycleEndDate), WorkflowConstants.DATE_FORMAT_1);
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
							lDateWiseBillingQueryParams.add(String.valueOf(lAggregateMap.get(WorkflowConstants.ORDER_ITEM_ID)));
							lDateWiseBillingQueryParams.add(String.valueOf(lAggregateMap.get(WorkflowConstants.CONSIGNEE_ARX_ID)));
							lDateWiseBillingQueryParams.add(StringUtils.getDateAsString(lAggregateCycleStartDate));
							lDateWiseBillingQueryParams.add(StringUtils.getDateAsString(lAggregateEndDate));
							List<HashMap<String, Object>> lDateWiseResult = lmDataAccessObjectForBillingEnd
									.fetchValues(lDateWiseBillingQuery.toString(), lDateWiseBillingQueryParams);
							if (StringUtils.isNotEmpty(lDateWiseResult)) {
								HashMap<String, Object> lDateWiseMap = lDateWiseResult.get(0);
								String lDateWiseBillingCycleId = lDateWiseMap.get(WorkflowConstants.BILLING_CYCLE_ID).toString();
								Date lBillingCycleEndDate = StringUtils.getDateFromString(
										lDateWiseMap.get(WorkflowConstants.BILLING_CYCLE_END_DATE).toString(), WorkflowConstants.DATE_FORMAT_1);
								lServiceAggregateCycle.setBilling_cycle_id(Integer.parseInt(lDateWiseBillingCycleId));
								if (lAggregateEndDate.after(lBillingCycleEndDate)) {
									lServiceAggregateCycle.setAggregate_cycle_end_date(lBillingCycleEndDate);
								}
							} else if (lContractAndOrderItemWiseBillingCycleIdMap
									.get(String.valueOf(lAggregateMap.get(WorkflowConstants.DB_CONTRACT_NUMBER)) + "##"
											+ String.valueOf(lAggregateMap.get(WorkflowConstants.ORDER_ITEM_ID))+ "##"
													+ String.valueOf(lAggregateMap.get(WorkflowConstants.CONSIGNEE_ARX_ID))) != null) {
								lServiceAggregateCycle.setBilling_cycle_id(lContractAndOrderItemWiseBillingCycleIdMap
										.get(String.valueOf(lAggregateMap.get(WorkflowConstants.DB_CONTRACT_NUMBER)) + "##"
												+ String.valueOf(lAggregateMap.get(WorkflowConstants.ORDER_ITEM_ID)) + "##"
												+ String.valueOf(lAggregateMap.get(WorkflowConstants.CONSIGNEE_ARX_ID))));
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
								&& lCreateAggregateResponse.has(WorkflowConstants.AGGREGATE_CYCLE_ID)) {
							lContractAndOrderItemWiseAggregateCycleIdMap.put(
									String.valueOf(lAggregateMap.get(WorkflowConstants.DB_CONTRACT_NUMBER)) + "##"
											+ String.valueOf(lAggregateMap.get(WorkflowConstants.ORDER_ITEM_ID)) + "##"
											+ String.valueOf(lAggregateMap.get(WorkflowConstants.CONSIGNEE_ARX_ID)),
									lCreateAggregateResponse.getInt(WorkflowConstants.AGGREGATE_CYCLE_ID));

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

	
}
