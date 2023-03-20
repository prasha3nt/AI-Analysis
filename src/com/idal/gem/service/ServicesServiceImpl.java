/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.service;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.MathContext;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.ResponseBuilder;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.entities.Amount;
import com.idal.gem.entities.Freight;
import com.idal.gem.entities.MinWage;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.OrderItem;
import com.idal.gem.entities.ProRata;
import com.idal.gem.entities.ServiceAggregateCycle;
import com.idal.gem.entities.ServiceBillingCycle;
import com.idal.gem.entities.ServiceLog;
import com.idal.gem.events.GenerateServiceInvoice;
import com.idal.gem.events.ServiceInvoiceCreation;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IServicesService;
import com.idal.gem.tools.AESUtility;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.EncryptionUtility;
import com.idal.gem.tools.MessageConstants;
import com.idal.gem.tools.QueryHelper;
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
 *
 */
public class ServicesServiceImpl implements IServicesService {
	private static final Logger logger = LogManager.getLogger(ServicesServiceImpl.class.getName());

	@Override
	public ServiceBillingCycle getLogDataByAggregateCycleId(String pAggregationCycleNumber) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in sendAggregateDataToMarket : pAggregationCycleNumber : " + pAggregationCycleNumber);

		ServiceBillingCycle lServiceBillingCycle = null;
		try {
			HashMap<String, ServiceBillingCycle> lServiceBillingCycleMap = new HashMap<>();
			HashMap<String, ServiceAggregateCycle> lServiceAggregateCycleMap = new HashMap<>();
			HashMap<String, ServiceLog> lServiceLogCycleMap = new HashMap<>();
			LMDataAccessObject accessObject = new LMDataAccessObject();
			StringBuilder lAggregateQuery = new StringBuilder();
			lAggregateQuery.append("select * from service_billing_cycle sbc ");
			lAggregateQuery.append("inner join service_aggregate_cycle sac on sac.billing_cycle_id = sbc.billing_cycle_id "); 
			lAggregateQuery.append("inner join service_log sl on sl.aggregate_cycle_id = sac.aggregate_cycle_id ");
			lAggregateQuery.append("where sac.aggregate_cycle_id = ? and sac.is_active = 'Y' and sbc.is_active = 'Y' ");
			List<String> lAggregateInputParam = new ArrayList<>();
			lAggregateInputParam.add(pAggregationCycleNumber);
			List<HashMap<String, Object>> lAggregateData = accessObject.fetchValues(lAggregateQuery.toString(), lAggregateInputParam);
			if (StringUtils.isNotEmpty(lAggregateData)) {
				lServiceBillingCycle = new ServiceBillingCycle();
				for (HashMap<String, Object> lDataMap : lAggregateData) {
					String lBillingCycleId = lDataMap.get("billing_cycle_id").toString();
					if (lServiceBillingCycleMap.get(lBillingCycleId) == null) {
						lServiceBillingCycle.setBilling_cycle_id(Integer.parseInt(lDataMap.get("").toString()));
						lServiceBillingCycle.setBilling_cycle_number(Integer.parseInt(lDataMap.get("").toString()));
						lServiceBillingCycle.setBilling_cycle_start_date(null);
						lServiceBillingCycle.setBilling_cycle_end_date(null);
						lServiceBillingCycle.setContract_number(null);
						lServiceBillingCycle.setOrder_item_id(null);
						lServiceBillingCycle.setConsignee_arx_id(null);
						lServiceBillingCycle.setConsignee_post_id(null);
						lServiceBillingCycle.setBilling_frequency_value(0);
						lServiceBillingCycle.setBilling_frequency_unit(null);
						lServiceBillingCycle.setBilling_status(null);
					} else {
						lServiceBillingCycle = lServiceBillingCycleMap.get(lBillingCycleId);
					}

					ServiceAggregateCycle lServiceAggregateCycle = new ServiceAggregateCycle();
					String lAggregateCycleId = lDataMap.get("aggregate_cycle_id").toString();
					if (lServiceAggregateCycleMap.get(lAggregateCycleId) == null) {
						lServiceAggregateCycle.setAggregate_cycle_id(Integer.parseInt(lDataMap.get("").toString()));
						lServiceAggregateCycle.setContract_number("contract_number");
						lServiceAggregateCycle.setOrder_item_id("order_item_id");
						lServiceAggregateCycle.setConsignee_arx_id("consignee_arx_id");
						lServiceAggregateCycle.setAggregate_cycle_number(Integer.parseInt("aggregate_cycle_number"));
						lServiceAggregateCycle.setAggregate_frequency_value(Integer.parseInt("aggregate_frequency_value"));
						lServiceAggregateCycle.setAggregate_frequency_unit("aggregate_frequency_unit");
						lServiceAggregateCycle.setBilling_cycle_id(Integer.parseInt("billing_cycle_id"));
						lServiceAggregateCycle.setAggregate_cycle_start_date(null);
						
						lServiceBillingCycle.addAggregateCycle(lServiceAggregateCycle);
					} else {
						lServiceAggregateCycle = lServiceAggregateCycleMap.get(lAggregateCycleId);
						lServiceBillingCycle.addAggregateCycle(lServiceAggregateCycle);
					}

					ServiceLog lServiceLog = new ServiceLog();
					String lServiceLogId =  lDataMap.get("service_log_id").toString();
					if (lServiceLogCycleMap.get(lServiceLogId) == null) {
						lServiceLog.setService_log_id(Integer.parseInt(lDataMap.get("service_log_id").toString()));
						lServiceLog.setContract_number("contract_number");
						lServiceLog.setShipment_number("shipment_number");
						lServiceLog.setInvoice_number("invoice_number");
						lServiceLog.setOrder_item_id("order_item_id");
						lServiceLog.setConsignee_arx_id("consignee_arx_id");
						lServiceLog.setStart_date(null);//"start_date");
						lServiceLog.setEnd_date(null);//"end_date");
						lServiceLog.setSeller_entered_data(null);//"seller_entered_data");
						lServiceLog.setConsignee_approved_data(null);//"consignee_approved_data");
						lServiceLog.setSubmittedDate(null);//"submittedDate");
						lServiceLog.setApprovedDate(null);//"approvedDate");
						lServiceLog.setLogTotalValue("logTotalValue");
						lServiceLog.setLogTotalCurrency("logTotalCurrency");
						lServiceLog.setLogging_frequency_value(0);//"logging_frequency_value");
						lServiceLog.setLogging_frequency_unit(null);//"logging_frequency_unit");
						lServiceLog.setAggregate_cycle_id(0);//"aggregate_cycle_id");
						lServiceLog.setConsumable_unit_id("consumable_unit_id");
						lServiceLog.setSlot_id("slot_id");
						lServiceLog.setIs_delivered("is_delivered");
						lServiceLog.setSeller_comments("seller_comments");
						lServiceLog.setConsignee_comments("consignee_comments");
						lServiceLog.setSla_required("sla_required");
						lServiceLog.setSla_clause_id("sla_clause_id");
						lServiceLog.setSla_instance(0);//"sla_instance");
						lServiceLog.setSla_amount(null);//"sla_amount");
						lServiceLog.setCrac_deduction_amount(null);//"crac_deduction_amount");

						lServiceLog.addLogCycleData(lServiceLog);
					}
				}
			}
		} catch (Exception e) {
			logger.fatal("Exception in sendAggregateDataToMarket : ", e);
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving sendAggregateDataToMarket");

		return lServiceBillingCycle;
	}

	@Override
	public JSONObject getServiceInvoiceData(String pOrderDetails) throws JSONException {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getServiceInvoiceData : " + pOrderDetails);

		JSONObject lResponse = new JSONObject();
		if (validateServiceInvoiceDataInput(pOrderDetails)) {
			try {
				JSONObject lInputJson = new JSONObject(pOrderDetails);
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				StringBuilder lTotalValueQuery = new StringBuilder();
				lTotalValueQuery.append("select si.totalValue as totalValue from shipmentitem si ");
				lTotalValueQuery.append("inner join shipment s on si.shipment_number = s.shipment_number ");
				lTotalValueQuery.append("where s.contract_number = ? and s.consignee_arx_id = ? and si.order_item_id = ? ");
				List<String> lTotalValueParamList = new ArrayList<>();
				lTotalValueParamList.add(lInputJson.getString("contract_number"));
				lTotalValueParamList.add(lInputJson.getString("consignee_arx_id"));
				lTotalValueParamList.add(lInputJson.getString("order_item_id"));
				List<HashMap<String, Object>> lTotalValueDataList = lmDataAccessObject.fetchValues(lTotalValueQuery.toString(), lTotalValueParamList);

				StringBuilder lInvoiceDataQuery = new StringBuilder();
				lInvoiceDataQuery.append("select o.start_date as contract_start_date, o.end_date as contract_end_date, ");
				lInvoiceDataQuery.append("sbc.billing_cycle_start_date, sbc.billing_cycle_end_date, ");
				lInvoiceDataQuery.append("oi.product_category_id as product_category_id ");
				lInvoiceDataQuery.append("from `order` o inner join service_billing_cycle sbc on o.contract_number = sbc.contract_number ");
				lInvoiceDataQuery.append("inner join orderitem oi on o.contract_number = oi.contract_number ");
				lInvoiceDataQuery.append("where o.contract_number = ? and sbc.billing_cycle_id = ? and oi.id = ? and sbc.is_active = 'Y'");
				List<String> lInvoiceParamList = new ArrayList<>();
				lInvoiceParamList.add(lInputJson.getString("contract_number"));
				lInvoiceParamList.add(lInputJson.getString("billing_cycle_id"));
				lInvoiceParamList.add(lInputJson.getString("order_item_id"));
				List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lInvoiceDataQuery.toString(), lInvoiceParamList);
				if(StringUtils.isNotEmpty(lTotalValueDataList) && StringUtils.isNotEmpty(lDataList)) {
					HashMap<String, Object> lTotalValueDataMap = lTotalValueDataList.get(0);
					HashMap<String, Object> lDataMap = lDataList.get(0);
					BigDecimal lTotalValue = new BigDecimal(lTotalValueDataMap.get("totalValue").toString());
					Date lContractStartDate = StringUtils.getDateFromString(lDataMap.get("contract_start_date").toString(), "yyyy-MM-dd");
					Date lContractEndDate = StringUtils.getDateFromString(lDataMap.get("contract_end_date").toString(), "yyyy-MM-dd");
					Date lBillingCycleStartDate = StringUtils.getDateFromString(lDataMap.get("billing_cycle_start_date").toString(), "yyyy-MM-dd");
					Date lBillingCycleEndDate = StringUtils.getDateFromString(lDataMap.get("billing_cycle_end_date").toString(), "yyyy-MM-dd");
					long lContractPeriod = DateUtility.getDifferenceDays(lContractStartDate, lContractEndDate) + 1;
					long lBillingPeriod = DateUtility.getDifferenceDays(lBillingCycleStartDate, lBillingCycleEndDate) + 1;
					BigDecimal lProRataAmount = this.getProRataAmount(lTotalValue, lContractPeriod, lBillingPeriod);
					BigDecimal lServiceExtraUsageCappingPercentage = new BigDecimal(WorkflowConstants.GEM_ZERO);
					BigDecimal lExtraUsageCapping = lProRataAmount.multiply(lServiceExtraUsageCappingPercentage).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					boolean isMinWageRequired = false;
					if (lDataMap.get("product_category_id") != null
							&& StringUtils.isNotBlank(lDataMap.get("product_category_id").toString())) {
						String lProductCategoryId = lDataMap.get("product_category_id").toString();
						String lMinWageRequiredProductCategories = ConfigReader.getProperty("MIN_WAGE_REQUIRED_PRODUCT_CATEGORIES");
						if (StringUtils.isNotBlank(lMinWageRequiredProductCategories)) {
							List<String> lMinWageProductCategoryList = StringUtils.getListByStringAndRegex(lMinWageRequiredProductCategories, ",");
							if (StringUtils.isNotEmpty(lMinWageProductCategoryList)) {
								for (String lProductCategory : lMinWageProductCategoryList) {
									if (StringUtils.isNotBlank(lProductCategory)
											&& lProductCategory.equalsIgnoreCase(lProductCategoryId)) {
										isMinWageRequired = true;
										break;
									}
								}
							}
						}
					}
					// Extra Usage amount start
					String lExtraUsageTotalAmount = WorkflowConstants.GEM_ZERO;
					// Extra Usage amount end
					// Non service deduction start
					String lNonServiceDeductionTotalAmount = WorkflowConstants.GEM_ZERO;
					BigDecimal lTempNonServiceDeductionTotalAmount = new BigDecimal(WorkflowConstants.GEM_ZERO);
					if (StringUtils.isNotBlank(lInputJson.getString("billing_cycle_id"))) {
						StringBuilder lExtraUsageQuery = new StringBuilder();
						lExtraUsageQuery.append("select sum(sl.crac_deduction_amount) as crac_deduction_amount ");
						lExtraUsageQuery.append("from service_log sl ");
						lExtraUsageQuery.append("inner join service_aggregate_cycle sac on sl.aggregate_cycle_id = sac.aggregate_cycle_id ");
						lExtraUsageQuery.append("inner join service_billing_cycle sbc on sbc.billing_cycle_id = sac.billing_cycle_id ");
						lExtraUsageQuery.append("where sbc.billing_cycle_id = ? and sbc.is_active = 'Y' and sac.is_active = 'Y' ");
						List<String> lExtraUsaageInputParam = new ArrayList<>();
						lExtraUsaageInputParam.add(lInputJson.getString("billing_cycle_id"));
						List<HashMap<String, Object>> lExtraUsageDataMap = lmDataAccessObject
								.fetchValues(lExtraUsageQuery.toString(), lExtraUsaageInputParam);
						if (StringUtils.isNotEmpty(lExtraUsageDataMap)) {
							HashMap<String, Object> lExtraUsageData = lExtraUsageDataMap.get(0);
							if (lExtraUsageData != null && lExtraUsageData.get("crac_deduction_amount") != null) {
								lTempNonServiceDeductionTotalAmount = new BigDecimal(
										lExtraUsageData.get("crac_deduction_amount").toString());
							}
						}
						StringBuilder lExtraUsageAggregateQuery = new StringBuilder();
						lExtraUsageAggregateQuery
								.append("select sum(sac.crac_deduction_amount) as crac_deduction_amount ");
						lExtraUsageAggregateQuery.append("from service_aggregate_cycle sac ");
						lExtraUsageAggregateQuery.append(
								"inner join service_billing_cycle sbc on sbc.billing_cycle_id = sac.billing_cycle_id ");
						lExtraUsageAggregateQuery.append("where sbc.billing_cycle_id = ? and sbc.is_active = 'Y' and sac.is_active ='Y' ");
						List<String> lAggregateUsaageInputParam = new ArrayList<>();
						lAggregateUsaageInputParam.add(lInputJson.getString("billing_cycle_id"));
						List<HashMap<String, Object>> lAggregateUsageDataMap = lmDataAccessObject
								.fetchValues(lExtraUsageAggregateQuery.toString(), lAggregateUsaageInputParam);
						if (StringUtils.isNotEmpty(lAggregateUsageDataMap)) {
							HashMap<String, Object> lAggregateUsageData = lAggregateUsageDataMap.get(0);
							if (lAggregateUsageData != null
									&& lAggregateUsageData.get("crac_deduction_amount") != null) {
								lTempNonServiceDeductionTotalAmount = lTempNonServiceDeductionTotalAmount.add(
										new BigDecimal(lAggregateUsageData.get("crac_deduction_amount").toString()));
							}
						}
					}
					lNonServiceDeductionTotalAmount = lTempNonServiceDeductionTotalAmount.toString();
					// Non service deduction end

					lResponse.put("pro_rata_amount", lProRataAmount !=null ? lProRataAmount.toString() : null);
					lResponse.put("isMinWageRequired", isMinWageRequired);
					lResponse.put("extra_usage_capping", lExtraUsageCapping !=null ? lExtraUsageCapping.toString() : null);
					lResponse.put("extra_usage_total_amount", lExtraUsageTotalAmount);
					lResponse.put("crac_deduction_total_amount", lNonServiceDeductionTotalAmount);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				}
			} catch (Exception e) {
				logger.fatal("Exception in getServiceInvoiceData : ", e);
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			}
		} else {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input");
		}
		if (logger.isDebugEnabled())
			logger.debug("Leaving getServiceInvoiceData : " + lResponse);

		return lResponse;
	}

	private boolean validateServiceInvoiceDataInput(String pOrderDetails) {
		boolean isValid = false;
		if (StringUtils.isNotBlank(pOrderDetails)) {
			try {
				JSONObject lRequestJSON = new JSONObject(pOrderDetails);
				if(lRequestJSON != null) {
					if(lRequestJSON.has("contract_number") && !lRequestJSON.isNull("contract_number"))
						isValid = true;
					else {
						isValid = false;
						return isValid;
					}
					if(lRequestJSON.has("billing_cycle_id") && !lRequestJSON.isNull("billing_cycle_id"))
						isValid = true;
					else {
						isValid = false;
						return isValid;
					}
					if(lRequestJSON.has("consignee_arx_id") && !lRequestJSON.isNull("consignee_arx_id"))
						isValid = true;
					else {
						isValid = false;
						return isValid;
					}
					if(lRequestJSON.has("order_item_id") && !lRequestJSON.isNull("order_item_id"))
						isValid = true;
					else {
						isValid = false;
						return isValid;
					}
				}
			} catch (JSONException e) {
				logger.fatal("Exception in validateServiceInvoiceDataInput : ", e);
				isValid = false;
			}
		}
		return isValid;	
	}

	@Override
	public BigDecimal getProRataAmount(BigDecimal lTotalAmount, long lContractPeriod, long lBillingPeriod) {
		BigDecimal lProRataAmount = null;
		if (lTotalAmount != null && lContractPeriod != 0 && lBillingPeriod != 0) {
			lProRataAmount = lTotalAmount.divide(new BigDecimal(lContractPeriod), MathContext.DECIMAL128);//(new BigDecimal(lContractPeriod)).setScale(2, BigDecimal.ROUND_HALF_EVEN);
			lProRataAmount = lProRataAmount.multiply(new BigDecimal(lBillingPeriod)).setScale(2, BigDecimal.ROUND_HALF_EVEN);//new BigDecimal(lBillingPeriod)).setScale(2, BigDecimal.ROUND_HALF_EVEN);
		}
		return lProRataAmount;
	}

	@Override
	public JSONObject getBillingData(String pBillingDetails) throws JSONException {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getBillingData : pBillingDetails : " + pBillingDetails);

		JSONObject lResponse = new JSONObject();
		if (validateBillingDataInput(pBillingDetails)) {
			try {
				JSONObject lInputJson = new JSONObject(pBillingDetails);
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				StringBuilder lBillingQuery = new StringBuilder();
				lBillingQuery.append("select billing_cycle_id, contract_number, order_item_id, consignee_arx_id, billing_cycle_number, billing_cycle_start_date, ");
				lBillingQuery.append("billing_cycle_end_date, billing_frequency_value, billing_frequency_unit, pro_rata_amount_value, pro_rata_amount_currency, ");
				lBillingQuery.append("crac_deduction_amount_value, crac_deduction_amount_currency, sla_deduction_amount_value, sla_deduction_amount_currency ");
				lBillingQuery.append("from service_billing_cycle where billing_cycle_id = ? and is_active = 'Y' ");
				List<String> lQueryParam = new ArrayList<>();
				lQueryParam.add(lInputJson.getString("billing_cycle_id"));
				List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lBillingQuery.toString(), lQueryParam);
				if (StringUtils.isNotEmpty(lDataList)) {
					HashMap<String, Object> lDataMap = lDataList.get(0);
					if (lDataMap != null) {
						lResponse.put("billing_cycle_id", lDataMap.get("billing_cycle_id").toString());
						lResponse.put("contract_number", lDataMap.get("contract_number").toString());
						lResponse.put("order_item_id", lDataMap.get("order_item_id").toString());
						lResponse.put("consignee_arx_id", lDataMap.get("consignee_arx_id").toString());
						lResponse.put("billing_cycle_number", lDataMap.get("billing_cycle_number").toString());
						lResponse.put("billing_cycle_start_date", StringUtils.getDateAsString((Date)lDataMap.get("billing_cycle_start_date")));
						lResponse.put("billing_cycle_end_date", StringUtils.getDateAsString((Date)lDataMap.get("billing_cycle_end_date")));
						lResponse.put("billing_frequency_value", lDataMap.get("billing_frequency_value").toString());
						lResponse.put("billing_frequency_unit", lDataMap.get("billing_frequency_unit").toString());
						lResponse.put("pro_rata_amount_value", lDataMap.get("pro_rata_amount_value").toString());
						lResponse.put("pro_rata_amount_currency", lDataMap.get("pro_rata_amount_currency").toString());
						lResponse.put("crac_deduction_amount_value", lDataMap.get("crac_deduction_amount_value").toString());
						lResponse.put("crac_deduction_amount_currency", lDataMap.get("crac_deduction_amount_currency").toString());
						lResponse.put("sla_deduction_amount_value", lDataMap.get("sla_deduction_amount_value").toString());
						lResponse.put("sla_deduction_amount_currency", lDataMap.get("sla_deduction_amount_currency").toString());
						lResponse.put("total_quantity", this.getTotalQuantityByBillingCycle(lDataMap.get("billing_cycle_id").toString()));
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					}
				}
			} catch (Exception e) {
				logger.fatal("Exception in getBillingData : ", e);
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			}
		} else {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input");
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving getBillingData : lResponse : " + lResponse);

		return lResponse;
	}

	private boolean validateBillingDataInput(String pBillingDetails) {
		boolean isValid = false;
		if (StringUtils.isNotBlank(pBillingDetails)) {
			try {
				JSONObject lRequestJSON = new JSONObject(pBillingDetails);
				if(lRequestJSON != null) {
					if(lRequestJSON.has("billing_cycle_id") && !lRequestJSON.isNull("billing_cycle_id"))
						isValid = true;
					else {
						isValid = false;
						return isValid;
					}
				}
			} catch (JSONException e) {
				logger.fatal("Exception in validateBillingDataInput : ", e);
				isValid = false;
			}
		}
		return isValid;	
	}

	@Override
	public FileOutputStream getServiceInvoicePdf(String pBillingCycleId, FileOutputStream pFileOutputStream) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getServiceInviocePdf : pBillingCycleId :  " + pBillingCycleId);

		FileInputStream input = null;
		if (StringUtils.isNotBlank(pBillingCycleId)) {
			try {
				String lServiceInvoiceQuery = "select service_invoice_path from service_billing_cycle where billing_cycle_id = ?";
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<String> lQueryParam = new ArrayList<String>();
				lQueryParam.add(pBillingCycleId);
				List<HashMap<String, Object>> lServiceInvoiceQueryResult = lmDataAccessObject.fetchValues(lServiceInvoiceQuery, lQueryParam);
				if (StringUtils.isNotEmpty(lServiceInvoiceQueryResult)) {
					HashMap<String, Object> lDataMap = lServiceInvoiceQueryResult.get(0);
					if (lDataMap != null && lDataMap.get("service_invoice_path") != null) {
						String lServiceInvoicePath = lDataMap.get("service_invoice_path").toString();
						File pdfFile = new File(lServiceInvoicePath);
						boolean isFileExists = pdfFile.exists();
						if (isFileExists) {
							input = new FileInputStream(pdfFile);
							int line;
							while ((line = input.read()) != -1) {
								pFileOutputStream.write(line);
							}
							if (logger.isDebugEnabled())
								logger.debug("Leaving getServiceInviocePdf successfully");
						} else {
							ServiceBillingCycle lServiceBillingCycle = getBillingCycle(pBillingCycleId);
							OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
							Order lOrder = orderServiceImpl.getOrder(lServiceBillingCycle.getContract_number());
							if (lServiceBillingCycle != null && lOrder != null) {
								GenerateServiceInvoice generateServiceInvoice = new GenerateServiceInvoice();
								generateServiceInvoice.startGeneratePDF(lOrder, lServiceBillingCycle);
								pdfFile = new File(lServiceInvoicePath);
								isFileExists = pdfFile.exists();
								if (isFileExists) {
									input = new FileInputStream(pdfFile);
									int line;
									while ((line = input.read()) != -1) {
										pFileOutputStream.write(line);
									}
									if (logger.isDebugEnabled())
										logger.debug("Leaving getServiceInviocePdf successfully.");
								}
							}
						}
					}
				}
			} catch (SystemException syex) {
				logger.fatal("SystemException in getServiceInviocePdf :: ", syex);
				return null;
			} catch (Exception ex) {
				logger.fatal("Exception in getServiceInviocePdf :: ", ex);
				return null;
			} finally {
				if (input != null) {
					try {
						input.close();
					} catch (IOException e) {
						logger.fatal("Exception in : finally block : getServiceInviocePdf :: ", e);
					}
				}
			}
		}
		return pFileOutputStream;
	}

	@Override
	@SuppressWarnings({ "unchecked", "rawtypes" })
	public JSONObject generateServiceInvoice(ServiceBillingCycle pServiceBillingCycle) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in generate invoice for service ");

		JSONObject lResponse = new JSONObject();
		TransactionManager transactionManager = null;
		try {
			final File lFile = new File(pServiceBillingCycle.getSeller_invoice_document_path());
			if(!lFile.exists()) {
                logger.fatal("ServicesServiceImpl :: generateServiceInvoice:: File not present at :: Contract_number() :: " +
                		pServiceBillingCycle.getContract_number()+ " :: Seller_invoice_document_path :: " + pServiceBillingCycle.getSeller_invoice_document_path());
                lResponse.put("is_file_present", false);
                return lResponse;
            }
			lResponse.put("is_file_present", true);
			
			String queryToUpdateBilling = QueryHelper.getQueryByName("update_service_billing_cycle_by_billing_cycle_id");
			boolean validate = validateServiceInvoiceData(pServiceBillingCycle);			
			if(validate) {
				OrderServiceImpl lOrderServiceImpl = new OrderServiceImpl();
				Order lOrder = lOrderServiceImpl.getOrder(pServiceBillingCycle.getContract_number());
				Date lInvoiceDate = new Date();
				String lGemInvoiceNumber = "GEM-" + String.valueOf(lInvoiceDate.getTime());
				pServiceBillingCycle.setGemInvoiceNumber(lGemInvoiceNumber);
				List lQueryParams = new ArrayList<>();
				lQueryParams.add(pServiceBillingCycle.getParent_shipment_id());
				lQueryParams.add(pServiceBillingCycle.getService_code());
				lQueryParams.add(pServiceBillingCycle.getSeller_invoice_number());
				lQueryParams.add(pServiceBillingCycle.getGemInvoiceNumber());
				lQueryParams.add(pServiceBillingCycle.getInvoice_date());
				lQueryParams.add(pServiceBillingCycle.getAccount_details());
				lQueryParams.add(pServiceBillingCycle.getBilling_address());
				pServiceBillingCycle.setShipment_at(lInvoiceDate);
				lQueryParams.add(pServiceBillingCycle.getShipment_at());
				lQueryParams.add(pServiceBillingCycle.getShipping_address());
				lQueryParams.add(pServiceBillingCycle.getFreight().getTotalValue());
				lQueryParams.add(pServiceBillingCycle.getFreight().getCurrency());
				lQueryParams.add(pServiceBillingCycle.getFreight().getCGST());
				lQueryParams.add(pServiceBillingCycle.getFreight().getCurrency());
				lQueryParams.add(pServiceBillingCycle.getFreight().getSGST());
				lQueryParams.add(pServiceBillingCycle.getFreight().getCurrency());
				lQueryParams.add(pServiceBillingCycle.getFreight().getUTGST());
				lQueryParams.add(pServiceBillingCycle.getFreight().getCurrency());
				lQueryParams.add(pServiceBillingCycle.getFreight().getIGST());
				lQueryParams.add(pServiceBillingCycle.getFreight().getCurrency());
				lQueryParams.add(pServiceBillingCycle.getFreight().getCESS());
				lQueryParams.add(pServiceBillingCycle.getFreight().getCurrency());
				lQueryParams.add(pServiceBillingCycle.getFreight().getGST());
				lQueryParams.add(pServiceBillingCycle.getFreight().getCurrency());
				lQueryParams.add(pServiceBillingCycle.getPro_rata().getValue());
				lQueryParams.add(pServiceBillingCycle.getPro_rata().getCurrency());
				lQueryParams.add(pServiceBillingCycle.getPro_rata().getCGST());
				lQueryParams.add(pServiceBillingCycle.getPro_rata().getCurrency());
				lQueryParams.add(pServiceBillingCycle.getPro_rata().getSGST());
				lQueryParams.add(pServiceBillingCycle.getPro_rata().getCurrency());
				lQueryParams.add(pServiceBillingCycle.getPro_rata().getUTGST());
				lQueryParams.add(pServiceBillingCycle.getPro_rata().getCurrency());
				lQueryParams.add(pServiceBillingCycle.getPro_rata().getIGST());
				lQueryParams.add(pServiceBillingCycle.getPro_rata().getCurrency());
				lQueryParams.add(pServiceBillingCycle.getPro_rata().getGST());
				lQueryParams.add(pServiceBillingCycle.getPro_rata().getCurrency());
				lQueryParams.add(pServiceBillingCycle.getPro_rata().getCESS());
				lQueryParams.add(pServiceBillingCycle.getPro_rata().getCurrency());
				lQueryParams.add(pServiceBillingCycle.getOtherCharges().getValue());
				lQueryParams.add(pServiceBillingCycle.getOtherCharges().getCurrency());
				lQueryParams.add(pServiceBillingCycle.getOtherChargesRemarks());
				lQueryParams.add(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_INVOICE_GENERATED);//WfStage
				lQueryParams.add(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_INVOICE_GENERATED);//WfStatus
				lQueryParams.add("generateInvoice");//WfAction
				lQueryParams.add("Invoice Generated");//StageCaption
				lQueryParams.add("Invoice Generated");//StatusCaption
				pServiceBillingCycle.setEncryptedBillingCycleId(EncryptionUtility
						.doBase64Encode(AESUtility.doEncrypt(String.valueOf(pServiceBillingCycle.getBilling_cycle_id()),
								ConfigReader.getProperty("FMT_SECRET_KEY"))));
				String lInvoicePdfUrl = ConfigReader.getProperty("FulfilmentBaseURL")+"fds?billing_cycle_id="+pServiceBillingCycle.getEncryptedBillingCycleId();
				pServiceBillingCycle.setInvoice_pdf_url(lInvoicePdfUrl);
				lQueryParams.add(lInvoicePdfUrl);
				String lGstin = "";
				JSONObject lBillingAddress = null; 
				if (StringUtils.isNotBlank(pServiceBillingCycle.getBilling_address())) {
					lBillingAddress = new JSONObject(pServiceBillingCycle.getBilling_address());
					if (lBillingAddress != null && lBillingAddress.has("Gstin")
							&& !lBillingAddress.getString("Gstin").equalsIgnoreCase("null")
							&& !lBillingAddress.getString("Gstin").equalsIgnoreCase("")) {
						lGstin = lBillingAddress.getString("Gstin");
					} else if (lOrder.getSeller().getGSTIN() != null
							&& !lOrder.getSeller().getGSTIN().equalsIgnoreCase("")
							&& !lOrder.getSeller().getGSTIN().equalsIgnoreCase("null")) {
						lGstin = lOrder.getSeller().getGSTIN();
					}
				}
				pServiceBillingCycle.setGstin(lGstin);
				lQueryParams.add(lGstin);
				String lMinWageStr = StringUtils.convertEntityToJson(pServiceBillingCycle.getMinWage(), MinWage.class);
				lQueryParams.add(pServiceBillingCycle.isMinWageRequired());
				lQueryParams.add(lMinWageStr);
				lQueryParams.add(pServiceBillingCycle.getCrac_deduction_amount().getValue());
				lQueryParams.add(pServiceBillingCycle.getCrac_deduction_amount().getCurrency());
				JSONObject lAdditionalDetails = new JSONObject();				
				String[] lPlaceOfSupplyStateArray =  pServiceBillingCycle.getPlaceOfSupplyState().split("/");
				String lPlaceOfSupplyStateName = lPlaceOfSupplyStateArray[0].trim();
				String lPlaceOfSupplyStateCode = lPlaceOfSupplyStateArray[1].trim();
				lAdditionalDetails.put("place_of_supply", pServiceBillingCycle.getPlaceOfSupply());
				lAdditionalDetails.put("place_of_supply_state", pServiceBillingCycle.getPlaceOfSupplyState());
				lAdditionalDetails.put("place_of_supply_state_name",lPlaceOfSupplyStateName);
				lAdditionalDetails.put("place_of_supply_state_code",lPlaceOfSupplyStateCode);
				lAdditionalDetails.put("pos_gstin",pServiceBillingCycle.getPosGstin());
				lAdditionalDetails.put("supply_type",pServiceBillingCycle.getSupplyType());
				lAdditionalDetails.put("taxable_amount",pServiceBillingCycle.getPro_rata().getTaxableAmount());
				lAdditionalDetails.put("taxable_rate",pServiceBillingCycle.getPro_rata().getTaxRate());
				lAdditionalDetails.put("cess_rate",pServiceBillingCycle.getPro_rata().getCessRate());
				lAdditionalDetails.put("cess_per_quantum",pServiceBillingCycle.getPro_rata().getCessPerQuantum());
				lAdditionalDetails.put("rounding_off",pServiceBillingCycle.getPro_rata().getRoundingOff());
				lAdditionalDetails.put("sac_code",pServiceBillingCycle.getPro_rata().getSacCode());
				lAdditionalDetails.put("is_esign_done", "N");
				lAdditionalDetails.put("cess_amount", pServiceBillingCycle.getPro_rata().getCessAmount());
				if (StringUtils.isNotBlank(pServiceBillingCycle.getDeclarationType()))
					lAdditionalDetails.put("declaration_type", pServiceBillingCycle.getDeclarationType());
				if (StringUtils.isNotBlank(pServiceBillingCycle.geteInvoiceData())) {
					JSONObject eInvoiceData = new JSONObject(pServiceBillingCycle.geteInvoiceData());
					lAdditionalDetails.put("einvoice_data", eInvoiceData);
				}
				lQueryParams.add(lAdditionalDetails.toString());
				lQueryParams.add(pServiceBillingCycle.getSeller_invoice_document_path());
				lQueryParams.add(pServiceBillingCycle.getSeller_invoice_document_name());
				lQueryParams.add(pServiceBillingCycle.getBilling_cycle_id());
				transactionManager = new TransactionManager();
				transactionManager.begin();
				LMDataAccessObject dataAccessObject = new LMDataAccessObject();
				int updatedRow = dataAccessObject.executeUpdate(queryToUpdateBilling, lQueryParams);
				if (updatedRow == 1) {
					ServiceInvoiceCreation serviceInvoiceCreation = new ServiceInvoiceCreation();
					serviceInvoiceCreation.execute(pServiceBillingCycle);
					GenerateServiceInvoice generateServiceInvoice = new GenerateServiceInvoice();
					generateServiceInvoice.startGeneratePDF(lOrder, pServiceBillingCycle);
					transactionManager.commit();
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invoice Successfully created");
					lResponse.put("BillingCycleId", pServiceBillingCycle.getBilling_cycle_id());
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILED);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid Data");
			}
		} catch (SystemException systemException) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILED);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invoice Not created");
				lResponse.put("BillingCycleId", pServiceBillingCycle.getBilling_cycle_id());
			} catch (JSONException jsonException) {

			}
		} catch (JSONException josnException) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILED);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invoice Not created");
				lResponse.put("BillingCycleId", pServiceBillingCycle.getBilling_cycle_id());
			} catch (JSONException jsonException) {

			}
		} catch (Exception exception) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILED);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invoice Not created");
				lResponse.put("BillingCycleId", pServiceBillingCycle.getBilling_cycle_id());
			} catch (JSONException jsonException) {

			}
		}
		finally {
			transactionManager.rollback();
		}
		return lResponse;
	}

	@Override
	@SuppressWarnings({ "static-access", "resource" })
	public JSONObject serviceInvoicePreview(ServiceBillingCycle pServiceBillingCycle) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in serviceInvoicePreview for billing cycle number:: " + pServiceBillingCycle.getBilling_cycle_id());
		JSONObject lResponse = new JSONObject();
		FileReader reader = null;
		BufferedReader br = null;
		try {
			
			final File lFile = new File(pServiceBillingCycle.getSeller_invoice_document_path());
			if(!lFile.exists()) {
                logger.fatal("ServicesServiceImpl :: serviceInvoicePreview:: File not present at :: Contract_number() :: " +
                		pServiceBillingCycle.getContract_number()+ " :: Seller_invoice_document_path :: " + pServiceBillingCycle.getSeller_invoice_document_path());
                lResponse.put("is_file_present", false);
                return lResponse;
            }
			lResponse.put("is_file_present", true);
			OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
			Order lOrder = orderServiceImpl.getOrder(pServiceBillingCycle.getContract_number());
			GenerateServiceInvoice generateServiceInvoice = new GenerateServiceInvoice();
			pServiceBillingCycle.setGemInvoiceNumber("-");
			Map<String, Object> dataMap = generateServiceInvoice.getJsonForTemplate(pServiceBillingCycle, lOrder);
			String termplatePath = ConfigReader.getProperty("ServiceInvoiceTemplatePath");
			StringBuilder sb = new StringBuilder();
			String tempString = "";
			 reader = new FileReader(termplatePath);
			 br = new BufferedReader(reader);
			while ((tempString = br.readLine()) != null) {
				sb.append(tempString);
			}
			String finalString = sb.toString()
					.replace("<img alt='GEM Logo' src=${invoiceTemplate.gemImageLogoPath}/>","")
					.replace("<span><a href='${invoiceTemplate.sellerTaxInvoiceUrl}'>Click here to download service provider invoice</a></span><br/><br/><br/>","")
					.replace("<img src=${invoiceTemplate.akamLogoPath} alt='Azadi Ka Amrit Mahotsav'>", "");
			String lServiceInvoiceHtml = generateServiceInvoice.applyTemplate(finalString, dataMap);
			byte contentInByte[] = lServiceInvoiceHtml.getBytes("UTF8");
			lServiceInvoiceHtml = new String(new com.sun.jersey.core.util.Base64().encode(contentInByte));
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put("invoice_html", lServiceInvoiceHtml);
		} catch (SystemException systemException) {
			logger.fatal("Exception in getting order :: ", systemException);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Exception while preview");
				lResponse.put("billingCycleId", pServiceBillingCycle.getBilling_cycle_id());
			} catch (JSONException jsonException) {

			}
		} catch (IOException ioException) {
			logger.fatal("Exception while file system  :: ", ioException);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Exception while preview");
				lResponse.put("billingCycleId", pServiceBillingCycle.getBilling_cycle_id());
			} catch (JSONException jsonException) {

			}
		} catch (JSONException jsonException) {
			logger.fatal("Exception while put data in response json :: ", jsonException);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Exception while preview");
				lResponse.put("billingCycleId", pServiceBillingCycle.getBilling_cycle_id());
			} catch (JSONException jsonExcepti) {

			}
		}finally {
			try {
				if (reader != null) {
					reader.close();
				}
				if (br != null) {
					br.close();
				}
			} catch (Exception e) {
				logger.fatal("Exception in serviceInvoicePreview for billing cycle number :: ", e);
			}
		}
		return lResponse;
	}

	private boolean validateServiceInvoiceData(ServiceBillingCycle pServiceBillingCycle) {
		boolean validated = true;

		return validated;
	}
	
	
	public ServiceBillingCycle getBillingCycle(String pBillingCycleId) throws SystemException {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getBillingCycle : BillingCycleID : " + pBillingCycleId);

		ServiceBillingCycle serviceBillingCycle = null;
		Connection lConnection = null;
		PreparedStatement lPreparedStatement = null;
		ResultSet lResultSet = null;
		try {
			String billingCycleQuery = "select * from service_billing_cycle where billing_cycle_id = ? and is_active = 'Y' ";// QueryHelper.getQueryByName("get_billingcycle");
			lConnection = ServiceUtil.getInstance().getConnection();
			lPreparedStatement = lConnection.prepareStatement(billingCycleQuery);
			lPreparedStatement.setString(1, pBillingCycleId);
			lResultSet = lPreparedStatement.executeQuery();
			LocalDate lInvoiceEncryptionCutOffDate = StringUtils.getDateFromString(ConfigReader.getProperty("INVOICE_ENCRYPTION_CUTOFF"))
					.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
			while (lResultSet.next()) {
				serviceBillingCycle = new ServiceBillingCycle();
				serviceBillingCycle.setBilling_cycle_id(lResultSet.getInt("billing_cycle_id"));
				serviceBillingCycle.setContract_number(lResultSet.getString("contract_number"));
				serviceBillingCycle.setOrder_item_id(lResultSet.getString("order_item_id"));
				serviceBillingCycle.setConsignee_arx_id(lResultSet.getString("consignee_arx_id"));
				serviceBillingCycle.setConsignee_post_id(lResultSet.getString("consignee_post_id"));
				serviceBillingCycle.setBilling_cycle_number(lResultSet.getInt("billing_cycle_number"));
				serviceBillingCycle.setBilling_cycle_start_date(lResultSet.getTimestamp("billing_cycle_start_date"));
				serviceBillingCycle.setBilling_cycle_end_date(lResultSet.getTimestamp("billing_cycle_end_date"));
				serviceBillingCycle.setBilling_frequency_value(lResultSet.getInt("billing_frequency_value"));
				serviceBillingCycle.setBilling_frequency_unit(lResultSet.getString("billing_frequency_unit"));
				serviceBillingCycle.setBilling_status(lResultSet.getString("billing_status"));
				serviceBillingCycle.setBilling_cycle_seller_data(lResultSet.getString("billing_cycle_seller_data"));
				serviceBillingCycle.setBilling_cycle_approved_data(lResultSet.getString("billing_cycle_approved_data"));
				if (StringUtils.isNotBlank(lResultSet.getString("wf_stage")) 
						&& (lResultSet.getString("wf_stage").equalsIgnoreCase(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_INVOICE_GENERATED)
						|| lResultSet.getString("wf_stage").equalsIgnoreCase(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_CRAC_GENERATED)
						|| lResultSet.getString("wf_stage").equalsIgnoreCase(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_INVOICE_PAID))) {
					serviceBillingCycle.setParent_shipment_id(lResultSet.getString("parent_shipment_id"));
					serviceBillingCycle.setSeller_invoice_number(lResultSet.getString("seller_invoice_number"));
					serviceBillingCycle.setGemInvoiceNumber(lResultSet.getString("gem_invoice_number"));
					serviceBillingCycle.setInvoice_date(lResultSet.getTimestamp("invoice_date"));
					serviceBillingCycle.setAccount_details(lResultSet.getString("account_details"));
					serviceBillingCycle.setBilling_address(lResultSet.getString("billing_address"));
					serviceBillingCycle.setShipment_at(lResultSet.getTimestamp("shipment_at"));
					serviceBillingCycle.setShipping_address(lResultSet.getString("shipping_address"));
					serviceBillingCycle.setFreight(new Freight());
					serviceBillingCycle.getFreight().setCGST(new BigDecimal(lResultSet.getString("freight_charges_CGST_value")));
					serviceBillingCycle.getFreight().setGST(new BigDecimal(lResultSet.getString("freight_charges_GST_value")));
					serviceBillingCycle.getFreight().setCESS(new BigDecimal(lResultSet.getString("freight_charges_CESS_value")));
					serviceBillingCycle.getFreight().setValue(new BigDecimal(lResultSet.getString("freight_charges_value")));
					serviceBillingCycle.getFreight().setTotalValue(new BigDecimal(lResultSet.getString("freight_charges_value")));
					serviceBillingCycle.getFreight().setCurrency(lResultSet.getString("freight_charges_currency"));
					String lProRataAdditionalDetailsStr = lResultSet.getString("additional_details");
					if (StringUtils.isNotBlank(lProRataAdditionalDetailsStr)) {
						JSONObject lAdditionalDetails = new JSONObject(lProRataAdditionalDetailsStr);
						serviceBillingCycle.setPro_rata(new ProRata(new BigDecimal(lResultSet.getString("pro_rata_amount_value")),
							new BigDecimal(lResultSet.getString("pro_rata_amount_value")),
							new BigDecimal(lResultSet.getString("pro_rata_GST_value")),
							new BigDecimal(lResultSet.getString("pro_rata_CESS_value")),
							new BigDecimal(lResultSet.getString("pro_rata_CGST_value")),
							new BigDecimal(lResultSet.getString("pro_rata_SGST_value")),
							new BigDecimal(WorkflowConstants.GEM_ZERO),
							new BigDecimal(lResultSet.getString("pro_rata_IGST_value")),							
							lResultSet.getString("pro_rata_amount_currency"),
							new BigDecimal(lAdditionalDetails.getString("taxable_amount") != null ? lAdditionalDetails.getString("taxable_amount"):""),
							new BigDecimal(lAdditionalDetails.getString("taxable_rate") != null ? lAdditionalDetails.getString("taxable_rate"):""),
							new BigDecimal(lAdditionalDetails.getString("cess_rate") != null ? lAdditionalDetails.getString("cess_rate"):""),							
							new BigDecimal(lAdditionalDetails.getString("cess_per_quantum") != null ? lAdditionalDetails.getString("cess_per_quantum"):""),
							new BigDecimal(lAdditionalDetails.getString("rounding_off") != null ? lAdditionalDetails.getString("rounding_off"):""),
							lAdditionalDetails.optString("sac_code", ""),
							new BigDecimal(lAdditionalDetails.optString("cess_amount",""))));
						if (StringUtils.isNotBlank(lAdditionalDetails.optString("declaration_type"))) {
							serviceBillingCycle.setDeclarationType(lAdditionalDetails.optString("declaration_type"));
						}
						if (lAdditionalDetails.optJSONObject("einvoice_data") != null) {
							serviceBillingCycle.seteInvoiceData(lAdditionalDetails.optJSONObject("einvoice_data").toString());
						}
						serviceBillingCycle.setPlaceOfSupply(lAdditionalDetails.optString("place_of_supply",""));
						if(lAdditionalDetails.has("place_of_supply_state")) {
							serviceBillingCycle.setPlaceOfSupplyState(lAdditionalDetails.optString("place_of_supply_state",""));							
						} else {
							String lPlaceOfSupplyStateCode = lAdditionalDetails.optString("place_of_supply_state_code","");
							String lPlaceOfSupplyStateName = lAdditionalDetails.optString("place_of_supply_state_name","");
							serviceBillingCycle.setPlaceOfSupplyState(lPlaceOfSupplyStateName + "/" + lPlaceOfSupplyStateCode);														
						}
						serviceBillingCycle.setPosGstin(lAdditionalDetails.optString("pos_gstin",""));
						serviceBillingCycle.setSupplyType(lAdditionalDetails.optString("supply_type",""));
						
					} else {
						serviceBillingCycle.setPro_rata(new ProRata(new BigDecimal(lResultSet.getString("pro_rata_amount_value")),
							new BigDecimal(lResultSet.getString("pro_rata_amount_value")),
							new BigDecimal(lResultSet.getString("pro_rata_GST_value")),
							new BigDecimal(lResultSet.getString("pro_rata_CESS_value")),
							new BigDecimal(lResultSet.getString("pro_rata_CGST_value")),
							new BigDecimal(lResultSet.getString("pro_rata_SGST_value")),
							new BigDecimal(WorkflowConstants.GEM_ZERO),
							new BigDecimal(lResultSet.getString("pro_rata_IGST_value")),
							lResultSet.getString("pro_rata_amount_currency")));
					}
					serviceBillingCycle.setCrac_deduction_amount(new Amount());
					serviceBillingCycle.getCrac_deduction_amount().setValue(new BigDecimal(lResultSet.getString("crac_deduction_amount_value")));
					serviceBillingCycle.getCrac_deduction_amount().setCurrency(lResultSet.getString("crac_deduction_amount_currency"));
					serviceBillingCycle.setSla_deduction_amount(new Amount());
					serviceBillingCycle.getSla_deduction_amount().setValue(new BigDecimal(lResultSet.getString("sla_deduction_amount_value")));
					serviceBillingCycle.getSla_deduction_amount().setCurrency(lResultSet.getString("sla_deduction_amount_currency"));
					if (StringUtils.isNotBlank(lResultSet.getString("bill_amount_value")) && StringUtils.isNotBlank(lResultSet.getString("bill_amount_currency"))) {
						serviceBillingCycle.setBill_amount(new Amount());
						serviceBillingCycle.getBill_amount().setValue(new BigDecimal(lResultSet.getString("bill_amount_value")));
						serviceBillingCycle.getBill_amount().setCurrency(lResultSet.getString("bill_amount_currency"));
					}
					serviceBillingCycle.setOtherCharges(new Amount());
					serviceBillingCycle.getOtherCharges().setValue(new BigDecimal(lResultSet.getString("other_charges_value")));
					serviceBillingCycle.getOtherCharges().setCurrency(lResultSet.getString("other_charges_currency"));
					serviceBillingCycle.setOtherChargesRemarks(lResultSet.getString("other_charges_remark"));
					serviceBillingCycle.setServiceInvoicePath(lResultSet.getString("service_invoice_path"));
					serviceBillingCycle.setInvoice_pdf_url(lResultSet.getString("invoice_pdf_url"));
					serviceBillingCycle.setGstin(lResultSet.getString("gstin"));
					serviceBillingCycle.setService_code(lResultSet.getString("service_code"));
					//isMinWageRequired related changes start
					boolean isMinWageRequired = lResultSet.getBoolean("isMinWageRequired");
					serviceBillingCycle.setMinWageRequired(isMinWageRequired);
					if (isMinWageRequired) {
						String lMinWageStr = lResultSet.getString("min_wage");
						if (StringUtils.isNotBlank(lMinWageStr)) {
							JSONObject lMinWageJson = new JSONObject(lMinWageStr);
							serviceBillingCycle.setMinWage(
									new MinWage(new BigDecimal(lMinWageJson.getString("total_min_wage_per_day")),
											new BigDecimal(lMinWageJson.getString("esi")),
											new BigDecimal(lMinWageJson.getString("epf")),
											new BigDecimal(lMinWageJson.getString("eldi")),
											new BigDecimal(lMinWageJson.getString("pf_admin_charge")),
											new BigDecimal(lMinWageJson.getString("other_allowance")),
											lMinWageJson.getString("other_allowance_remarks"),
											new BigDecimal(lMinWageJson.getString("total_amount")),
											lMinWageJson.getString("currency")));
						}
					}
					//isMinWageRequired related changes end
				}
				serviceBillingCycle.setWfStage(lResultSet.getString("wf_stage"));
				serviceBillingCycle.setWfStatus(lResultSet.getString("wf_status"));
				serviceBillingCycle.setStageCaption(lResultSet.getString("stage_caption"));
				serviceBillingCycle.setStatusCaption(lResultSet.getString("status_caption"));
				if (serviceBillingCycle.getInvoice_date() != null && serviceBillingCycle.getInvoice_date().toInstant()
						.atZone(ZoneId.systemDefault()).toLocalDate().compareTo(lInvoiceEncryptionCutOffDate) >= 0) {
					serviceBillingCycle.setDisplayEncryptedBillingCycleId(Boolean.TRUE);
					serviceBillingCycle.setEncryptedBillingCycleId(EncryptionUtility.doBase64Encode(
							AESUtility.doEncrypt(String.valueOf(serviceBillingCycle.getBilling_cycle_id()),
									ConfigReader.getProperty("FMT_SECRET_KEY"))));
				} else {
					serviceBillingCycle.setDisplayEncryptedBillingCycleId(Boolean.FALSE);
				}
			}
		} catch (Exception e) {
			logger.fatal("Exception in getBillingCycles : ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		} finally {
			try {
				if (lResultSet != null) {
					lResultSet.close();
				}
				if (lPreparedStatement != null) {
					lPreparedStatement.close();
				}
				if (lConnection != null) {
					lConnection.close();
				}
			} catch (Exception e) {
				logger.fatal("Exception in getBillingCycles : finally : ", e);
			}
		}
		return serviceBillingCycle;
	}

	@Override
	public Response getServiceInvoicePdf(String pBillingCycleId) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getServiceInvoicePdf : pBillingCycleId :: " + pBillingCycleId);

		ResponseBuilder lResponse;
		if (StringUtils.isNotBlank(pBillingCycleId)) {
			try {
				String lServiceInvoiceQuery = "select service_invoice_path,invoice_date from service_billing_cycle where billing_cycle_id = ? and is_active = 'Y'";
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<String> lQueryParam = new ArrayList<>();
				lQueryParam.add(pBillingCycleId);
				List<HashMap<String, Object>> lServiceInvoiceQueryResult = lmDataAccessObject
						.fetchValues(lServiceInvoiceQuery, lQueryParam);
				if (StringUtils.isNotEmpty(lServiceInvoiceQueryResult) && lServiceInvoiceQueryResult.get(0) != null) {
					HashMap<String, Object> lDataMap = lServiceInvoiceQueryResult.get(0);
					Date lInvoiceDate = (Date) lDataMap.get("invoice_date");
					LocalDate lInvoiceEncryptionCutOffDate = StringUtils
							.getDateFromString(ConfigReader.getProperty("INVOICE_ENCRYPTION_CUTOFF")).toInstant()
							.atZone(ZoneId.systemDefault()).toLocalDate();
					if (lInvoiceDate != null && lInvoiceDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
							.compareTo(lInvoiceEncryptionCutOffDate) >= 0) {
						lResponse = Response.serverError();
						return lResponse.build();
					}
					lResponse = serviceInvoicePdfGenerator(lServiceInvoiceQueryResult, pBillingCycleId);
					return lResponse.build();
				} else {
					pBillingCycleId = AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(pBillingCycleId),
							ConfigReader.getProperty("FMT_SECRET_KEY"));
					lQueryParam.clear();
					lQueryParam.add(pBillingCycleId);
					lServiceInvoiceQueryResult = lmDataAccessObject.fetchValues(lServiceInvoiceQuery, lQueryParam);
					if (StringUtils.isNotEmpty(lServiceInvoiceQueryResult)
							&& lServiceInvoiceQueryResult.get(0) != null) {
						lResponse = serviceInvoicePdfGenerator(lServiceInvoiceQueryResult, pBillingCycleId);
						return lResponse.build();
					}
				}
			} catch (Exception e) {
				logger.fatal("Exception in getServiceInvoicePdf :: ", e);
				lResponse = Response.serverError();
				return lResponse.build();
			}
		}
		lResponse = Response.status(404);
		return lResponse.build();
	}

	private ResponseBuilder serviceInvoicePdfGenerator(List<HashMap<String, Object>> pServiceInvoiceQueryResult,
			String pBillingCycleId) throws SystemException {
		ResponseBuilder lResponse;
		HashMap<String, Object> lDataMap = pServiceInvoiceQueryResult.get(0);
		Date lInvoiceDate = (Date) lDataMap.get("invoice_date");
		String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
		//int lYear = Calendar.getInstance().get(Calendar.YEAR);
		Calendar calendar = new GregorianCalendar();
		calendar.setTime(lInvoiceDate);
		String year = String.valueOf(calendar.get(Calendar.YEAR));
		String lFilePath = ConfigReader.getProperty("nasServiceInvoiceFilePath");
		String filePath = basePath+year+lFilePath;
		String pdfFilePath = ConfigReader.getProperty("ServiceInvoiceFilePath")
				+ StringUtils.getDirectoryStructureByDate(lInvoiceDate) + pBillingCycleId + ".pdf";
		filePath = filePath + StringUtils.getDirectoryStructureByDate(lInvoiceDate) + pBillingCycleId + ".pdf";
		if (lDataMap.get("service_invoice_path") != null) {
			String lServiceInvoicePath = lDataMap.get("service_invoice_path").toString();
			File lPdfFile = new File(lServiceInvoicePath);
			boolean isFileExists = lPdfFile.exists();
			if (isFileExists) {
				lResponse = Response.ok((Object) lPdfFile);
				lResponse.header("Content-Disposition", "attachment; " + lPdfFile);
				return lResponse;
			} else {
				ServiceBillingCycle lServiceBillingCycle = getBillingCycle(pBillingCycleId);
				OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
				Order lOrder = orderServiceImpl.getOrder(lServiceBillingCycle.getContract_number());
				if (lServiceBillingCycle != null && lOrder != null) {
					GenerateServiceInvoice generateServiceInvoice = new GenerateServiceInvoice();
					generateServiceInvoice.startGeneratePDF(lOrder, lServiceBillingCycle);
					lPdfFile = new File(lServiceInvoicePath);
					isFileExists = lPdfFile.exists();
					if (isFileExists) {
						lResponse = Response.ok((Object) lPdfFile);
						lResponse.header("Content-Disposition", "attachment; " + lPdfFile);
						return lResponse;
					}
				}
			}
		} else {
			ServiceBillingCycle lServiceBillingCycle = getBillingCycle(pBillingCycleId);
			OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
			Order lOrder = orderServiceImpl.getOrder(lServiceBillingCycle.getContract_number());
			if (lServiceBillingCycle != null && lOrder != null) {
				GenerateServiceInvoice generateServiceInvoice = new GenerateServiceInvoice();
				generateServiceInvoice.startGeneratePDF(lOrder, lServiceBillingCycle);
				File lPdfFile = new File(pdfFilePath);
				boolean isFileExists = lPdfFile.exists();
				File lPdfFileNfs = new File(filePath);
				boolean isFileExistsNfs = lPdfFileNfs.exists();
				if (isFileExists) {
					lResponse = Response.ok((Object) lPdfFile);
					lResponse.header("Content-Disposition", "attachment; " + lPdfFile);
					return lResponse;
				}else if (isFileExistsNfs) {
					lResponse = Response.ok((Object) lPdfFileNfs);
					lResponse.header("Content-Disposition", "attachment; " + lPdfFileNfs);
					return lResponse;
				}
			}
		}
		lResponse = Response.serverError();
		return lResponse;
	}

	/**
	 * this method is used to get the sum of quantity parameter in log cycle on the
	 * basis of provided billing_cycle_id
	 * 
	 * @param pBillingCycleId
	 * @return {@code int}
	 */
	private int getTotalQuantityByBillingCycle(String pBillingCycleId) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getTotalQuantityByBillingCycle : pBillingCycleId : " + pBillingCycleId);

		int lTotalQuantity = 0;
		try {
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			StringBuilder lLoggingQuery = new StringBuilder();
			lLoggingQuery.append("select sl.consignee_approved_data as consignee_approved_data ");
			lLoggingQuery.append("from service_billing_cycle sbc ");
			lLoggingQuery.append("inner join service_aggregate_cycle sac on sbc.billing_cycle_id = sac.billing_cycle_id ");
			lLoggingQuery.append("inner join service_log sl on sac.aggregate_cycle_id = sl.aggregate_cycle_id ");
			lLoggingQuery.append("where sbc.billing_cycle_id = ? and sbc.is_active = 'Y' and sac.is_active = 'Y'");
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(pBillingCycleId);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lLoggingQuery.toString(),
					lQueryParam);
			if (StringUtils.isNotEmpty(lDataList)) {
				for (HashMap<String, Object> lDataMap : lDataList) {
					String lConsigneeApprovedData = lDataMap.get("consignee_approved_data").toString();
					JSONObject lConsigneeApprovedDataJson = new JSONObject(lConsigneeApprovedData);
					if (lConsigneeApprovedDataJson.has("quantity")
							&& lConsigneeApprovedDataJson.getInt("quantity") != 0) {
						lTotalQuantity += lConsigneeApprovedDataJson.getInt("quantity");
					}
				}
			}
		} catch (Exception e) {
			logger.fatal("Exception in getTotalQuantityByBillingCycle : ", e);
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving getTotalQuantityByBillingCycle : lTotalQuantity : " + lTotalQuantity);

		return lTotalQuantity;
	}

	@Override
	public BigDecimal getCracCappingAmount(String pContractNumber, String pConsigneeArxId, String pOrderItemId)
			throws SystemException, JSONException {
		BigDecimal lConsigneeTotalPrice = new BigDecimal(WorkflowConstants.GEM_ZERO);
		BigDecimal lCracCappingDecimal = new BigDecimal(WorkflowConstants.GEM_ZERO);
		try {
			IOrderService lOrderService = new OrderServiceImpl();
			Order lDbOrder = lOrderService.getOrder(pContractNumber);
			OrderItem lDbOrderItem = null;
			if (lDbOrder != null && lDbOrder.getOrderItems() != null && lDbOrder.getConsignees() != null) {
				for (OrderItem lOrderItem : lDbOrder.getOrderItems()) {
					if (lOrderItem.getItemId().equals(pOrderItemId)) {
						lDbOrderItem = lOrderItem;
						break;
					}
				}
				for (int i = 0; i < lDbOrder.getConsignees().size(); i++) {
					if (lDbOrder.getConsignees().get(i).getArx_user_id().equals(pConsigneeArxId)) {
						for (int j = 0; j < lDbOrder.getConsignees().get(i).getParentShipment().getShipment_items()
								.size(); j++) {
							if (lDbOrder.getConsignees().get(i).getParentShipment().getShipment_items().get(j)
									.getOrder_item_id().equals(pOrderItemId)) {
								lConsigneeTotalPrice = lDbOrder.getConsignees().get(i).getParentShipment()
										.getShipment_items().get(j).getTotalPrice().getValue();
								Date lContractStartDate = lDbOrder.getContract().getStart_date();
								Date lContractEndDate = lDbOrder.getContract().getEnd_date();
								long lContractPeriod = DateUtility.getDifferenceDays(lContractStartDate,
										lContractEndDate) + 1;
								lCracCappingDecimal = lConsigneeTotalPrice
										.divide(new BigDecimal(lContractPeriod), MathContext.DECIMAL128)
										.setScale(2, BigDecimal.ROUND_HALF_EVEN);
								if (lDbOrderItem != null && StringUtils.isNotBlank(lDbOrderItem.getLog_level())
										&& lDbOrderItem.getLog_level()
												.equalsIgnoreCase(WorkflowConstants.CONSUMABLE_UNIT)) {
									lCracCappingDecimal = lCracCappingDecimal
											.divide(lDbOrder.getConsignees().get(i).getParentShipment()
													.getShipment_items().get(j).getQuantity(), MathContext.DECIMAL128)
											.setScale(2, BigDecimal.ROUND_HALF_EVEN);
									if (StringUtils.isNotBlank(lDbOrderItem.getFrequency().getLogging().getUnit())
											&& lDbOrderItem.getFrequency().getLogging().getValue() != null) {
										int lLoggingFrequency = DateUtility
												.getTotalDays(lDbOrderItem.getFrequency().getLogging(), false);
										lCracCappingDecimal = lCracCappingDecimal
												.multiply(new BigDecimal(lLoggingFrequency))
												.setScale(2, BigDecimal.ROUND_HALF_EVEN);
									}
								}
								lCracCappingDecimal = lCracCappingDecimal.setScale(2, BigDecimal.ROUND_HALF_EVEN);
								break;
							}
						}
						break;
					}
				}
			}

		} catch (Exception e) {
			logger.fatal("Exception in getCracCappingAmount : ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		}

		return lCracCappingDecimal;
	}

	@Override
	public JSONObject getDeductionAmount(String pContractNumber, String pConsigneeArxId, String pOrderItemId) {
		JSONObject deductionAmountJson = new JSONObject();
		try {
			BigDecimal lCracTotalAmount = new BigDecimal(WorkflowConstants.GEM_ZERO);
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			String sla_total_amount = "";
			StringBuilder lAmountQuery = new StringBuilder();
			lAmountQuery.append(
					"select sum(sla_amount) as sla_total_amount, sum(crac_deduction_amount) as crac_deduction_total_amount ");
			lAmountQuery.append(
					"from service_log where contract_number = ? and order_item_id = ? and consignee_arx_id = ?");
			List<String> lAmountInputParam = new ArrayList<>();
			lAmountInputParam.add(pContractNumber);
			lAmountInputParam.add(pOrderItemId);
			lAmountInputParam.add(pConsigneeArxId);
			List<HashMap<String, Object>> lAmountDataMap = lmDataAccessObject.fetchValues(lAmountQuery.toString(),
					lAmountInputParam);
			if (StringUtils.isNotEmpty(lAmountDataMap)) {
				HashMap<String, Object> lAmountData = lAmountDataMap.get(0);
				if (lAmountData != null) {
					if (lAmountData.get("sla_total_amount") != null)
						sla_total_amount = lAmountData.get("sla_total_amount").toString();
					if (lAmountData.get("crac_deduction_total_amount") != null)
						lCracTotalAmount = new BigDecimal(lAmountData.get("crac_deduction_total_amount").toString());
				}
			}
			StringBuilder lAggregateAmountQuery = new StringBuilder();
			lAggregateAmountQuery.append("select sum(crac_deduction_amount) as crac_deduction_total_amount ");
			lAggregateAmountQuery.append(
					"from service_aggregate_cycle where contract_number = ? and order_item_id = ? and consignee_arx_id = ? and is_active = 'Y' ");
			List<String> lAggregateAmountInputParam = new ArrayList<>();
			lAggregateAmountInputParam.add(pContractNumber);
			lAggregateAmountInputParam.add(pOrderItemId);
			lAggregateAmountInputParam.add(pConsigneeArxId);
			List<HashMap<String, Object>> lAggregateAmountDataMap = lmDataAccessObject
					.fetchValues(lAggregateAmountQuery.toString(), lAggregateAmountInputParam);
			if (StringUtils.isNotEmpty(lAggregateAmountDataMap)) {
				String laggregateCracDeductionAmount = null;
				HashMap<String, Object> lAggregateAmountData = lAggregateAmountDataMap.get(0);
				if (lAggregateAmountData != null) {
					if (lAggregateAmountData.get("crac_deduction_total_amount") != null)
						laggregateCracDeductionAmount = lAggregateAmountData.get("crac_deduction_total_amount")
								.toString();
				}
				if (laggregateCracDeductionAmount != null)
					lCracTotalAmount = lCracTotalAmount.add(new BigDecimal(laggregateCracDeductionAmount));

			}
			deductionAmountJson.put("sla_total_amount", sla_total_amount);
			deductionAmountJson.put("crac_deduction_total_amount", lCracTotalAmount.toString());

		} catch (Exception ex) {

		}
		return deductionAmountJson;
	}

	@Override
	public Response getServiceLogSheet(String pServiceAggregateCycleNumber) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getServiceLogSheet : " + pServiceAggregateCycleNumber);
		}
		ResponseBuilder lResponse;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			String lAggregateCycleNumber = AESUtility.doDecrypt(
					EncryptionUtility.doBase64Decode(pServiceAggregateCycleNumber),
					ConfigReader.getProperty("FMT_SECRET_KEY"));
			String llogsheetDocumentQuery = "select service_logsheet_path from service_aggregate_cycle where aggregate_cycle_id= ? and is_active ='Y' ";
			List<String> lLogsheetDocumentQueryParam = new ArrayList<>();
			lLogsheetDocumentQueryParam.add(lAggregateCycleNumber);
			List<HashMap<String, Object>> lLogSheetDocumentDataList = lmDataAccessObject
					.fetchValues(llogsheetDocumentQuery, lLogsheetDocumentQueryParam);
			if (StringUtils.isNotEmpty(lLogSheetDocumentDataList)) {
				HashMap<String, Object> lLogsheetDocumentData = lLogSheetDocumentDataList.get(0);
				if (lLogsheetDocumentData.get("service_logsheet_path") != null) {
					String lLogsheetRequestDocPath = lLogsheetDocumentData.get("service_logsheet_path").toString();
					if (StringUtils.isNotBlank(lLogsheetRequestDocPath)) {
						File lPdfFile = new File(lLogsheetRequestDocPath);
						boolean isFileExists = lPdfFile.exists();
						if (isFileExists) {
							lResponse = Response.ok((Object) lPdfFile);
							lResponse.header("Content-Disposition", "attachment; " + lPdfFile);
							return lResponse.build();
						}
					}
				}
			}
		} catch (Exception e) {
			logger.fatal("Exception in getServiceLogSheet :: ", e);
			lResponse = Response.serverError();
			return lResponse.build();
		}
		lResponse = Response.status(404);
		return lResponse.build();
	}

	@SuppressWarnings({ "unchecked", "rawtypes", "unused" })
	@Override
	public JSONObject uploadLogSheetData(ServiceAggregateCycle pServiceAggregateCycle) throws JSONException {
		if (logger.isDebugEnabled())
			logger.debug("Entering in uploadLogSheetData : " + pServiceAggregateCycle);
		JSONObject lResponse = new JSONObject();
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {

			SystemException systemExceptionObj = new SystemException("500", "");
			if (pServiceAggregateCycle.getAggregate_cycle_id() == 0) {
				SystemException systemExceptionStatus = new SystemException("1231", "Invalid Aggregate Cycle Id");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (pServiceAggregateCycle.getServiceLogsheetPath() == null
					|| pServiceAggregateCycle.getServiceLogsheetPath().equals("")) {
				SystemException systemExceptionStatus = new SystemException("1232", "Invalid LogSheet Document Path");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (pServiceAggregateCycle.getServiceLogsheetName() == null
					|| pServiceAggregateCycle.getServiceLogsheetName().equals("")) {
				SystemException systemExceptionStatus = new SystemException("1233", "Invalid LogSheet Document Name");
				systemExceptionObj.addException(systemExceptionStatus);
			}

			if (systemExceptionObj.getListException() != null) {
				JSONObject lExceptionResponse = new JSONObject();
				lExceptionResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lExceptionResponse.put("errorCodes", SystemException.getListException(systemExceptionObj));
				lExceptionResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Incorrect / incomplete input provided");
				return lExceptionResponse;
			}
			String queryUpdateAggregateCycle = "update service_aggregate_cycle set `service_logsheet_path` = ?, service_logsheet_name = ? where aggregate_cycle_id = ? and is_active = 'Y'";
			List queryParams = new ArrayList<>();

			queryParams.add(pServiceAggregateCycle.getServiceLogsheetPath());
			queryParams.add(pServiceAggregateCycle.getServiceLogsheetName());
			queryParams.add(pServiceAggregateCycle.getAggregate_cycle_id());

			int numberofrowinserted = lmDataAccessObject.executeUpdate(queryUpdateAggregateCycle, queryParams);
			if (numberofrowinserted > 0) {
				String updateAggregationStatus = "update service_aggregate_cycle set wfStatus = ? where aggregate_cycle_id = ? and is_active = 'Y' ";
				List lQueryParams = new ArrayList<>();
				lQueryParams.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_WAITING_FOR_CONSIGNEE_REVIEW);
				lQueryParams.add(pServiceAggregateCycle.getAggregate_cycle_id());
				int rowUpdated = lmDataAccessObject.executeUpdate(updateAggregationStatus, lQueryParams);
				lResponse.put("aggregationCycleId", pServiceAggregateCycle.getAggregate_cycle_id());
				lResponse.put("aggregationCycleStatus",
						WorkflowConstants.AGGRIGATE_CYCLE_STATUS_WAITING_FOR_CONSIGNEE_REVIEW);
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "LogSheet Uploaded Successfully");
			}

		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error while updating delivery date. Please try Again");
		}
		if (logger.isDebugEnabled()) {
			logger.debug("leaving uploadLogSheetData : lResponse : " + lResponse);
		}
		return lResponse;
	}

	@Override
	public Response getServiceSellerTaxInvoice(String pBillingCycleNumber) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getServiceSellerTaxInvoice : " + pBillingCycleNumber);
		}
		ResponseBuilder lResponse;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			String lBillingCycleNumber = AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(pBillingCycleNumber),
					ConfigReader.getProperty("FMT_SECRET_KEY"));
			String lInvoiceDocumentQuery = QueryHelper
					.getQueryByName("select_seller_invoice_document_path_by_billing_cycle_id");
			List<String> lInvoiceDocumentQueryParam = new ArrayList<>();
			lInvoiceDocumentQueryParam.add(lBillingCycleNumber);
			List<HashMap<String, Object>> lInvoiceDocumentDataList = lmDataAccessObject
					.fetchValues(lInvoiceDocumentQuery, lInvoiceDocumentQueryParam);
			if (StringUtils.isNotEmpty(lInvoiceDocumentDataList)) {
				HashMap<String, Object> lInvoiceDocumentData = lInvoiceDocumentDataList.get(0);
				if (lInvoiceDocumentData.get("seller_invoice_document_path") != null) {
					String lInvoiceRequestDocPath = lInvoiceDocumentData.get("seller_invoice_document_path").toString();
					if (StringUtils.isNotBlank(lInvoiceRequestDocPath)) {
						File lPdfFile = new File(lInvoiceRequestDocPath);
						boolean isFileExists = lPdfFile.exists();
						if (isFileExists) {
							lResponse = Response.ok((Object) lPdfFile);
							lResponse.header("Content-Disposition", "attachment; " + lPdfFile);
							return lResponse.build();
						}
					}
				}
			}
		} catch (Exception e) {
			logger.fatal("Exception in getServiceSellerTaxInvoice :: ", e);
			lResponse = Response.serverError();
			return lResponse.build();
		}
		lResponse = Response.status(404);
		return lResponse.build();
	}
}
