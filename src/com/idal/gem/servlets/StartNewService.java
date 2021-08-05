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
import java.util.Date;
import java.util.HashMap;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.transaction.SystemException;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import com.idal.gem.entities.Consignee;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.OrderItem;
import com.idal.gem.entities.ServiceAggregateCycle;
import com.idal.gem.entities.ServiceBillingCycle;
import com.idal.gem.entities.Shipment;
import com.idal.gem.entities.ShipmentItem;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.TransactionManager;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * Servlet implementation class StartNewService
 * 
 */
@WebServlet("/StartNewService")
public class StartNewService extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger logger = LogManager.getLogger(StartNewService.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public StartNewService() {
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
		doStartNewService(request, response);
	}

	private void doStartNewService(HttpServletRequest request, HttpServletResponse response) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in doStartNewService : ");
		}

		TransactionManager lTransactionManager = null;
		Connection lConnection = null;
		try {
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			IOrderService lOrderService = new OrderServiceImpl();
			StringBuilder lQuery = new StringBuilder();
			lQuery.append("select distinct o.`contract_number` from `order` o ");
			lQuery.append("inner join orderitem oi on o.contract_number = oi.contract_number ");
			lQuery.append("where o.offering_type = ? ");
			lQuery.append("and date(o.service_start_date) <= curdate() ");
			lQuery.append("and oi.version = ? and oi.isServiceStarted = ? and is_fulfilment_required = ? ");
			lQuery.append("and o.wfStage = ? and o.wfStatus = ?");
			List<String> queryParams = new ArrayList<>();
			queryParams.add("services");
			queryParams.add(WorkflowConstants.VERSION_2_0);
			queryParams.add("N");
			queryParams.add("true");
			queryParams.add(WorkflowConstants.GEMORDER_STAGE_ORDER_ACCEPTED);
			queryParams.add(WorkflowConstants.GEMORDER_STAGE_ORDER_ACCEPTED);

			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery.toString(), queryParams);
			if (StringUtils.isNotEmpty(lDataList)) {
				for (HashMap<String, Object> lDataMap : lDataList) {
					Order lOrder = lOrderService.getOrder(lDataMap.get("contract_number").toString());
					List<Consignee> lConsignee = lOrder.getConsignees();
					for (Consignee consigneeRow : lConsignee) {
						Shipment lParentShipment = consigneeRow.getParentShipment();
						List<ShipmentItem> lShipmentItem = lParentShipment.getShipment_items();
						for (ShipmentItem shipmentItemRow : lShipmentItem) {
							OrderItem lOrderItem = null;
							List<OrderItem> lORderItemList = lOrder.getOrderItems();
							for (OrderItem tempOrderItem : lORderItemList) {
								if (tempOrderItem.getItemId().equals(shipmentItemRow.getOrder_item_id())) {
									lOrderItem = tempOrderItem;
									break;
								}
							}
							if (lOrder.getServiceStartDate() != null && lOrder.getContract().getEnd_date() != null) {
								Date lServiceStartDate = StringUtils.getDateFromString(
										StringUtils.getDateAsString(lOrder.getServiceStartDate()), "yyyy-MM-dd");
								Date lContractEndDate = StringUtils.getDateFromString(
										StringUtils.getDateAsString(lOrder.getContract().getEnd_date()), "yyyy-MM-dd");

								if (lServiceStartDate.before(lContractEndDate)
										|| lServiceStartDate.equals(lContractEndDate)) {
									lTransactionManager = new TransactionManager();
									lTransactionManager.begin();
									lConnection = ServiceUtil.getInstance().getConnection();
									lmDataAccessObject.setConnection(lConnection);

									Date lBillingCycleStartDate = lServiceStartDate;
									Date lBillingCycleEndDate = DateUtility.getEndDateByDuration(lServiceStartDate,
											lOrderItem.getFrequency().getBilling(), false);
									boolean isNextBillingCreated = false;
									if (lBillingCycleEndDate != null && lBillingCycleEndDate.after(lContractEndDate)) {
										lBillingCycleEndDate = lContractEndDate;
										isNextBillingCreated = true;
									}
									ServiceBillingCycle lBillingCycle = new ServiceBillingCycle();
									lBillingCycle.setContract_number(lOrder.getContract().getNumber());
									lBillingCycle.setOrder_item_id(shipmentItemRow.getOrder_item_id());
									lBillingCycle.setConsignee_arx_id(consigneeRow.getArx_user_id());
									lBillingCycle.setConsignee_post_id(consigneeRow.getPost_id());
									lBillingCycle.setBilling_cycle_number(1);
									lBillingCycle.setBilling_cycle_start_date(lBillingCycleStartDate);
									lBillingCycle.setBilling_cycle_end_date(lBillingCycleEndDate);
									lBillingCycle.setBilling_frequency_value(
											lOrderItem.getFrequency().getBilling().getValue());
									lBillingCycle.setBilling_frequency_unit(
											lOrderItem.getFrequency().getBilling().getUnit());
									lBillingCycle
											.setBilling_status(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_UNBILLED);
									if (isNextBillingCreated) {
										lBillingCycle.setWfStage(
												WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_WAITING_TO_GENERATE_INVOICE);
										lBillingCycle.setWfStatus(
												WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_WAITING_TO_GENERATE_INVOICE);
										lBillingCycle.setWfAction("waitingToGenerateInvoice");
										lBillingCycle.setStageCaption("Waiting To Generate Invoice");
										lBillingCycle.setStatusCaption("Waiting To Generate Invoice");
									} else {
										lBillingCycle
												.setWfStage(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_CURRENT);
										lBillingCycle
												.setWfStatus(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_CURRENT);
										lBillingCycle.setWfAction("current");
										lBillingCycle.setStageCaption(
												WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_CURRENT);
										lBillingCycle.setStatusCaption(
												WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_CURRENT);
									}
									lBillingCycle.setNextCreated(isNextBillingCreated);

									JSONObject lResponse = lOrderService.createServiceBillingCycle(lBillingCycle);
									int billingCycleId = 0;
									if (lResponse.has("billing_cycle_id")) {
										billingCycleId = lResponse.getInt("billing_cycle_id");
										if (lResponse.has(WorkflowConstants.RESPONSE_CODE)) {
											String responseCode = lResponse.getString(WorkflowConstants.RESPONSE_CODE);
											if (!responseCode.equals(WorkflowConstants.SUCCESS)) {
												throw new SystemException();
											}
										}
									} else {
										throw new SystemException();
									}

									Date lAggregateCycleStartDate = lServiceStartDate;
									Date lAggregateCycleEndDate = DateUtility.getEndDateByDuration(lServiceStartDate,
											lOrderItem.getFrequency().getAggregate(), false);
									boolean isNextAggregateCreated = false;
									if (lAggregateCycleEndDate != null
											&& lAggregateCycleEndDate.after(lContractEndDate)) {
										lAggregateCycleEndDate = lContractEndDate;
										isNextAggregateCreated = true;
									}
									ServiceAggregateCycle aggregateCycle = new ServiceAggregateCycle();
									aggregateCycle.setContract_number(lOrder.getContract().getNumber());
									aggregateCycle.setOrder_item_id(shipmentItemRow.getOrder_item_id());
									aggregateCycle.setConsignee_arx_id(consigneeRow.getArx_user_id());
									aggregateCycle.setConsignee_post_id(consigneeRow.getPost_id());
									aggregateCycle.setAggregate_cycle_number(1);
									aggregateCycle.setAggregate_frequency_value(
											lOrderItem.getFrequency().getAggregate().getValue());
									aggregateCycle.setAggregate_frequency_unit(
											lOrderItem.getFrequency().getAggregate().getUnit());
									aggregateCycle.setBilling_cycle_id(billingCycleId);
									aggregateCycle.setAggregate_cycle_start_date(lAggregateCycleStartDate);
									aggregateCycle.setAggregate_cycle_end_date(lAggregateCycleEndDate);
									if (isNextAggregateCreated)
										aggregateCycle.setWfStatus(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_WAITING_FOR_LOGSHEET_UPLOAD);
									else
										aggregateCycle.setWfStatus(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_DRAFT);
									aggregateCycle.setNextCreated(isNextAggregateCreated);

									JSONObject lResponseAggregate = lOrderService.createAggregateCycle(aggregateCycle);
									int aggregareCycleId = 0;
									if (lResponseAggregate.has("aggregate_cycle_id")) {
										aggregareCycleId = lResponseAggregate.getInt("aggregate_cycle_id");
										if (lResponseAggregate.has(WorkflowConstants.RESPONSE_CODE)) {
											String responseCode = lResponseAggregate
													.getString(WorkflowConstants.RESPONSE_CODE);
											if (!responseCode.equals(WorkflowConstants.SUCCESS)) {
												throw new SystemException();
											}
										}
									} else {
										throw new SystemException();
									}

									/*boolean isSuccess = true;
									Date lLogCycleStartDate = lServiceStartDate;
									Date lLogCycleEndDate = DateUtility.getEndDateByDuration(lServiceStartDate,
											lOrderItem.getFrequency().getLogging(), false);
									boolean isNextLogCreated = false;
									if (lLogCycleEndDate != null && lLogCycleEndDate.after(lContractEndDate)) {
										lLogCycleEndDate = lContractEndDate;
										isNextLogCreated = true;
									}
									if (StringUtils.isNotBlank(lOrderItem.getLog_level()) && lOrderItem.getLog_level()
											.equalsIgnoreCase(WorkflowConstants.CONSUMABLE_UNIT)) {
										String lConsumableUnitQuery = "select consumable_unit_data_id, slot from consumable_unit_data where contract_number = ? and "
												+ "order_item_id = ? and consignee_arx_id = ? and is_active = ?";
										List<String> lConsumableUnitQueryParams = new ArrayList<>();
										lConsumableUnitQueryParams.add(lOrder.getContract().getNumber());
										lConsumableUnitQueryParams.add(lOrderItem.getItemId());
										lConsumableUnitQueryParams.add(consigneeRow.getArx_user_id());
										lConsumableUnitQueryParams.add("true");

										LMDataAccessObject lDataAccessObject = new LMDataAccessObject();
										List<HashMap<String, Object>> lConsumableUnitDataList = lDataAccessObject
												.fetchValues(lConsumableUnitQuery, lConsumableUnitQueryParams);
										if (StringUtils.isNotEmpty(lConsumableUnitDataList)) {
											for (HashMap<String, Object> lConsumableUnitDataMap : lConsumableUnitDataList) {
												ServiceLog serviceLog = new ServiceLog();
												serviceLog.setContract_number(lOrder.getContract().getNumber());
												serviceLog.setOrder_item_id(shipmentItemRow.getOrder_item_id());
												serviceLog.setConsignee_arx_id(consigneeRow.getArx_user_id());
												serviceLog.setStart_date(lLogCycleStartDate);
												serviceLog.setEnd_date(lLogCycleEndDate);
												JsonElement lSellerEnteredData = new JsonParser()
														.parse(JSONUtility
																.getSellerEnteredDataFromLogParams(
																		lOrderItem.getLog_params().toString(),
																		lOrderItem.getLog_level(),
																		lOrderItem.getQuantity(), lLogCycleStartDate)
																.toString());
												serviceLog.setSeller_entered_data(lSellerEnteredData);
												serviceLog.setConsignee_approved_data(lSellerEnteredData);
												serviceLog.setWfStage("New");
												serviceLog.setWfStatus("New");
												serviceLog.setLogging_frequency_value(
														lOrderItem.getFrequency().getLogging().getValue());
												serviceLog.setLogging_frequency_unit(
														lOrderItem.getFrequency().getLogging().getUnit());
												serviceLog.setAggregate_cycle_id(aggregareCycleId);
												serviceLog.setConsumable_unit_id(lConsumableUnitDataMap
														.get("consumable_unit_data_id").toString());
												serviceLog.setSlot_id(lConsumableUnitDataMap.get("slot").toString());
												serviceLog.setNextCreated(isNextLogCreated);

												JSONObject lResponseServiceLogCycle = lOrderService
														.createServiceLog(serviceLog);
												isSuccess = JSONUtility.isSuccessResponse(lResponseServiceLogCycle);
											}
										} else {
											lTransactionManager.rollback();
										}
									} else {
										ServiceLog serviceLog = new ServiceLog();
										serviceLog.setContract_number(lOrder.getContract().getNumber());
										serviceLog.setOrder_item_id(shipmentItemRow.getOrder_item_id());
										serviceLog.setConsignee_arx_id(consigneeRow.getArx_user_id());
										serviceLog.setStart_date(lLogCycleStartDate);
										serviceLog.setEnd_date(lLogCycleEndDate);
										serviceLog.setLogging_frequency_value(
												lOrderItem.getFrequency().getLogging().getValue());
										serviceLog.setLogging_frequency_unit(
												lOrderItem.getFrequency().getLogging().getUnit());
										serviceLog.setAggregate_cycle_id(aggregareCycleId);
										serviceLog.setWfStage("New");
										serviceLog.setWfStatus("New");
										JSONObject lSellerData = JSONUtility.getSellerEnteredDataFromLogParams(
												lOrderItem.getLog_params().toString(), lOrderItem.getLog_level(),
												lOrderItem.getQuantity(), lLogCycleStartDate);
										if (lSellerData != null) {
											JsonElement lSellerEnteredData = new JsonParser()
													.parse(lSellerData.toString());
											serviceLog.setSeller_entered_data(lSellerEnteredData);
											serviceLog.setConsignee_approved_data(lSellerEnteredData);
										}
										serviceLog.setNextCreated(isNextLogCreated);

										JSONObject lResponseServiceLogCycle = lOrderService
												.createServiceLog(serviceLog);
										isSuccess = JSONUtility.isSuccessResponse(lResponseServiceLogCycle);
									}*/

//									if (isSuccess) {
										// update order item
										lOrderItem.setServiceStarted(true);
										lOrderItem.setContractNumber(lOrder.getContract().getNumber());
										lOrderService.updateOrderItem(lOrderItem);
										//commit transaction
										lTransactionManager.commit();
										lConnection.close();
//									}
								}
							}
						}
					}
				}
			}
		} catch (Exception exception) {
			logger.fatal("Exception in StartNewService : doGet : ", exception);
			try {
				lTransactionManager.rollback();
				try {
					lConnection.close();
				} catch (SQLException sqlException) {
					logger.fatal("Exception While closing the connection :: ALERT :: ", sqlException);
				}
			} catch (Exception exc) {
				logger.fatal("Exception while rolling back the transaction :: ALERT :: ", exc);
			}
		} finally {
			if (lTransactionManager != null)
				lTransactionManager.rollback();
			try {
				if (lConnection != null && !lConnection.isClosed()) {
					lConnection.close();
				}
			} catch (SQLException sqlException) {
				logger.fatal("Exception While closing the connection :: ALERT :: ", sqlException);
			}
		}
	}
}
