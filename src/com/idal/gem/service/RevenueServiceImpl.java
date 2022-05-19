/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.entities.Order;
import com.idal.gem.entities.OrderItem;
import com.idal.gem.entities.SellerAmcDetails;
import com.idal.gem.entities.SellerAmcLedgerMaster;
import com.idal.gem.entities.SellerTdsDetails;
import com.idal.gem.entities.SellerTdsDetails.SellerTdsDetailsBuilder;
import com.idal.gem.entities.SellerTdsLedgerMaster;
import com.idal.gem.entities.SellerTdsLedgerMaster.SellerTdsLedgerMasterBuilder;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IRevenueService;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class RevenueServiceImpl implements IRevenueService {
	private static final Logger logger = LogManager.getLogger(RevenueServiceImpl.class.getName());

	@Override
	public boolean isSellerPaidAmc(String pPanNumber, String pFinancialYear) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in isSellerPaidAmc : pPanNumber : " + pPanNumber + " : pFinancialYear : " + pFinancialYear);
		}
		boolean isSellerPaidAmc = false;
		try {
			isSellerPaidAmc = (Boolean) this.isRecordPresent(pPanNumber, pFinancialYear ,"Success").get("result");
		} catch (Exception e) {
			logger.fatal("Exception in isSellerPaidAmc : ", e);
			throw new SystemException("101","Exception in isSellerPaidAmc : " + e.getMessage());
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving isSellerPaidAmc : isSellerPaidAmc : " + isSellerPaidAmc);
		}
		return isSellerPaidAmc;
	}
	
	private Map<String, Object> isRecordPresent(String pPanNumber, String pFinancialYear, String pStatus) throws Exception {
		Map<String, Object> lResult= new HashMap<String, Object>();
		lResult.put("result", false);
		String lAmcDetailsQuery = "select b.contract_number from ot_seller_amc_details a inner join order_payment_transaction b on b.PAYMENT_ID = a.PAYMENT_ID"
				+ " where a.pan_number = ? and a.amc_fy = ? and a.is_active = ? and a.transaction_status = ?";
		List<String> lQueryParams = new ArrayList<>();
		lQueryParams.add(pPanNumber);
		lQueryParams.add(pFinancialYear);
		lQueryParams.add("Y");
		lQueryParams.add(pStatus);
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lAmcDetailsQuery, lQueryParams);
		if (lDataList != null && StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null) {
			lResult.put("contract_number",lDataList.get(0).get("contract_number"));
			lResult.put("result",true);			
		}

		return lResult;
	}
	
	@Override
	public Map<String, Object> isSellerAmcPending(String pPanNumber, String pFinancialYear) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in isSellerAmcPending : pPanNumber : " + pPanNumber + " : pFinancialYear : " + pFinancialYear);
		}
		Map<String, Object>  isSellerAmcPendingDetails = new HashMap<String, Object>();
		isSellerAmcPendingDetails.put("result", false);
		try {
			isSellerAmcPendingDetails = this.isRecordPresent(pPanNumber, pFinancialYear, "Pending");
		} catch (Exception e) {
			logger.fatal("Exception in isSellerAmcPending : ", e);
			throw new SystemException("101","Exception in isSellerAmcPending : " + e.getMessage());
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving isSellerAmcPending : isSellerAmcPendingDetails : " + isSellerAmcPendingDetails);
		}
		return isSellerAmcPendingDetails;
	}

	@Override
	public String getOrderTotalForCurrentFinancialYear(String pPanNumber, String pAmcFy) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getOrderTotalForCurrentFinancialYear : pPanNumber : " + pPanNumber
					+ " : pAmcFy : " + pAmcFy);
		}
		String lTotalValueQuery = "select sum(total_value) as totalAmount from `ot_seller_amc_ledger_master` where pan_number = ? and amc_fy = ? and is_active = ?";
		List<String> lQueryParams = new ArrayList<>();
		lQueryParams.add(pPanNumber);
		lQueryParams.add(pAmcFy);
		lQueryParams.add("Y");
		String lTotalAmount = WorkflowConstants.GEM_ZERO;
		try {
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lTotalValueQuery, lQueryParams);
			if (lDataList != null && StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null
					&& lDataList.get(0).get("totalAmount") != null) {
				lTotalAmount = lDataList.get(0).get("totalAmount").toString();
			}
		} catch (Exception e) {
			logger.fatal("Exception in getOrderTotalForCurrentFinancialYear : ", e);
			throw new SystemException("101","Exception in getOrderTotalForCurrentFinancialYear : "+ e.getMessage());
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving getOrderTotalForCurrentFinancialYear : lTotalAmount : " + lTotalAmount);
		}
		return lTotalAmount;
	}

	@Override
	public JSONObject createSellerAmcDetails(SellerAmcDetails pSellerAmcDetails) throws JSONException, SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in createSellerAmcDetails : pSellerAmcDetails : " + pSellerAmcDetails);
		}
		JSONObject lResponse = new JSONObject();
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		try {
			String lSellerAmcLedgerQuery = QueryHelper.getQueryByName("insert_ot_seller_amc_details");
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(pSellerAmcDetails.getOrgId());
			lQueryParams.add(pSellerAmcDetails.getPaymentId());
			lQueryParams.add(pSellerAmcDetails.getTransactionStatus());
			lQueryParams.add(pSellerAmcDetails.getAmcFinancialYear());
			lQueryParams.add(pSellerAmcDetails.getIsActive());
			lQueryParams.add(pSellerAmcDetails.getPanNumber());

			int lResult = lMDataAccessObject.executeUpdate(lSellerAmcLedgerQuery, lQueryParams);
			if(lResult == 0) {
				throw new SystemException("101","Exception while creating amc details");
			}
			
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put("record_count", lResult);
			
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error occured " + e.getMessage());
			logger.fatal("Exception in createSellerAmcDetails : ", e);
			throw new SystemException("Exception while creating amc detail: ", e.getMessage());
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving createSellerAmcDetails : lResponse : " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject updateSellerAmcDetails(SellerAmcDetails pSellerAmcDetails) throws SystemException, JSONException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in updateSellerAmcDetails : pSellerAmcDetails : " + pSellerAmcDetails);
		}
		JSONObject lResponse = new JSONObject();
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		try {
			String lSellerAmcLedgerQuery = QueryHelper.getQueryByName("update_ot_seller_amc_details");
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(pSellerAmcDetails.getIsActive());
			lQueryParams.add(pSellerAmcDetails.getTransactionStatus());
			lQueryParams.add(pSellerAmcDetails.getPanNumber());
			lQueryParams.add(pSellerAmcDetails.getPaymentId());

			int lResult = lMDataAccessObject.executeUpdate(lSellerAmcLedgerQuery, lQueryParams);
			if(lResult == 0) {
				throw new SystemException("101","Exception while updating amc details");
			}
			
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put("record_count", lResult);
			
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error occured " + e.getMessage());
			logger.fatal("Exception in updateSellerAmcDetails : ", e);
			throw new SystemException("Error occured updateSellerAmcDetails" ,e.getMessage());
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving updateSellerAmcDetails : lResponse : " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject createSellerAmcLedgerMaster(SellerAmcLedgerMaster pSellerAmcLedgerMaster) throws JSONException, SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug(
					"Entering in createSellerAmcLedgerMaster : pSellerAmcLedgerMaster : " + pSellerAmcLedgerMaster);
		}
		JSONObject lResponse = new JSONObject();
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		try {
			String lSellerAmcLedgerQuery = QueryHelper.getQueryByName("insert_ot_seller_amc_ledger_master");
			List<Object> lQueryParams = new ArrayList<>();
			lQueryParams.add(pSellerAmcLedgerMaster.getOrgId());
			lQueryParams.add(pSellerAmcLedgerMaster.getContractNumber());
			lQueryParams.add(pSellerAmcLedgerMaster.getTotalValue());
			lQueryParams.add(pSellerAmcLedgerMaster.getAmcFinancialYear());
			lQueryParams.add(pSellerAmcLedgerMaster.getIsActive());
			lQueryParams.add(pSellerAmcLedgerMaster.getPanNumber());

			int lResult = lMDataAccessObject.executeUpdate(lSellerAmcLedgerQuery, lQueryParams);
			if(lResult == 0) {
				throw new SystemException("101","Error while creating seller amc ledger");
			}
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put("record_count", lResult);
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error occured " + e.getMessage());
			logger.fatal("Exception in createSellerAmcLedgerMaster : ", e);
			throw new SystemException("Exception while creating amc ledger detail: ", e.getMessage());
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving createSellerAmcLedgerMaster : lResponse : " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject updateSellerAmcLedgerMaster(SellerAmcLedgerMaster pSellerAmcLedgerMaster) throws JSONException, SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug(
					"Entering in updateSellerAmcLedgerMaster : pSellerAmcLedgerMaster : " + pSellerAmcLedgerMaster);
		}
		JSONObject lResponse = new JSONObject();
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		
		try {
			String lSellerAmcLedgerCountQuery = QueryHelper.getQueryByName("select_ot_seller_amc_ledger_master_count");
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(pSellerAmcLedgerMaster.getContractNumber());
			List<HashMap<String, Object>> lDataList = lMDataAccessObject.fetchValues(lSellerAmcLedgerCountQuery, lQueryParams);
			if(lDataList != null && StringUtils.isNotEmpty(lDataList)) {
				if((Integer.valueOf(lDataList.get(0).get("recordCount").toString())) != 0) {
					String lSellerAmcLedgerQuery = QueryHelper.getQueryByName("update_ot_seller_amc_ledger_master");
					lQueryParams.clear();
					lQueryParams.add(pSellerAmcLedgerMaster.getIsActive());
					lQueryParams.add(pSellerAmcLedgerMaster.getContractNumber());
					int lResult = lMDataAccessObject.executeUpdate(lSellerAmcLedgerQuery, lQueryParams);
					if(lResult == 0) {
						throw new SystemException("Error occured updateSellerAmcLedgerMaster" ,"Unable to update");
					}
					lResponse.put("record_count", lResult);
				}	
			}	
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error occured " + e.getMessage());
			logger.fatal("Exception in updateSellerAmcLedgerMaster : ", e);
			throw new SystemException("Error occured updateSellerAmcLedgerMaster" ,e.getMessage());
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving updateSellerAmcLedgerMaster : lResponse : " + lResponse);
		}
		return lResponse;
	}

	@Override
	public boolean isExemptedFromTc(Order pOrder) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in isExemptedFromTc : pOrder : " + pOrder);
		}
		boolean isExemptedFromTc = false;
		String[] lTcExemptedCategories = ConfigReader.getProperty("tcExemptedCategories").split(",");
		for (OrderItem lOrderItem : pOrder.getOrder_items()) {
			for (int i = 0; i < lTcExemptedCategories.length; i++) {
				if (lOrderItem.getProductCategoryId() != null
						&& lOrderItem.getProductCategoryId().equalsIgnoreCase(lTcExemptedCategories[i])) {
					isExemptedFromTc = true;
					break;
				}
			}
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving isExemptedFromTc : " + isExemptedFromTc);
		}
		return isExemptedFromTc;
	}

	@Override
	public JSONObject getAmcAndTransactionChargeDetails(Map<String, Object> pRequestMap) throws JSONException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getAmcAndTransactionChargeDetails : pRequestMap : " + pRequestMap);
		}
		JSONObject lResponse = new JSONObject();
		Boolean lIsAmcRequired = (Boolean) pRequestMap.get("isAmcRequired");
		Boolean lIsTcRequired = (Boolean) pRequestMap.get("isTcRequired");
		String lOfferingType = pRequestMap.get("offeringType").toString();
		String lRuleType = pRequestMap.get("ruleType").toString();
		String lFinancialYear = pRequestMap.containsKey("financial_year") ? pRequestMap.get("financial_year").toString() : null;
		BigDecimal lAmcAmount, lTransactionChargeAmount;
		lAmcAmount = lTransactionChargeAmount = new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2, BigDecimal.ROUND_HALF_EVEN);
		try {
			JSONArray lSlabWiseTransactionDetails = new JSONArray();
			List<HashMap<String, Object>> lTransactionChargeRules = getTransactionChargeRules(lOfferingType, lRuleType, lFinancialYear);

			JSONArray lTransactionCharges = new JSONArray();
			JSONObject lAmcDetails = new JSONObject();
			JSONObject lNetTransactionDetails = new JSONObject();
			JSONObject lSellerAmcTransactionDetails = new JSONObject();
			if (lIsAmcRequired) {
				lAmcAmount = new BigDecimal(pRequestMap.get("amcAmount").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				lAmcDetails = constructTransactionObject(lTransactionChargeRules.get(0), lAmcAmount, BigDecimal.ZERO,
						lAmcAmount);
				lSellerAmcTransactionDetails = lAmcDetails;
				lAmcDetails.put("IS_AMC", lIsAmcRequired);
				lSlabWiseTransactionDetails.put(lAmcDetails);
			}
			if (lIsTcRequired) {
				lTransactionChargeAmount = new BigDecimal(pRequestMap.get("tcAmount").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				lTransactionCharges = getTrasactionCharges(lTransactionChargeAmount, lOfferingType, lRuleType,
						lTransactionChargeRules);
				for (int index = 0; index < lTransactionCharges.length(); index++) {
					lSlabWiseTransactionDetails.put(lTransactionCharges.getJSONObject(index));
				}
			}

			JSONObject lOrderWiseTransactionDetails = new JSONObject();
			if (lIsTcRequired) {
				JSONObject lTc = lTransactionCharges.getJSONObject(0);
				JSONObject lOrderTransactionDetails = new JSONObject();
				lOrderTransactionDetails.put("PERCENTAGE_CESS", lTc.opt("PERCENTAGE_CESS"));
				lOrderTransactionDetails.put("PERCENTAGE_CSGT", lTc.opt("PERCENTAGE_CSGT"));
				lOrderTransactionDetails.put("PERCENTAGE_IGST", lTc.opt("PERCENTAGE_IGST"));
				lOrderTransactionDetails.put("PERCENTAGE_SGST", lTc.opt("PERCENTAGE_SGST"));
				lOrderTransactionDetails.put("PERCENTAGE_CHARGE", lTc.opt("PERCENTAGE_CHARGE"));
				lOrderTransactionDetails.put("MIN_AMOUNT", BigDecimal.ZERO);
				lOrderTransactionDetails.put("MAX_AMOUNT", lTransactionChargeAmount);

				BigDecimal lSgst = ((BigDecimal) lTc.get("TRANSACTION_SGST")).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lCgst = ((BigDecimal) lTc.get("TRANSACTION_CGST")).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lCess = ((BigDecimal) lTc.get("TRANSACTION_CESS")).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lIgst = ((BigDecimal) lTc.get("TRANSACTION_IGST")).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lTransactionCharge = ((BigDecimal) lTc.get("TRANSACTION_CHARGE")).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lTotalTc = ((BigDecimal) lTc.get("TOTAL_TRANSACTION_CHARGE")).setScale(2, BigDecimal.ROUND_HALF_EVEN);

				for (int i = 1; i < lTransactionCharges.length(); i++) {
					lSgst = lSgst.add((BigDecimal) lTransactionCharges.getJSONObject(i).get("TRANSACTION_SGST")).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lCgst = lCgst.add((BigDecimal) lTransactionCharges.getJSONObject(i).get("TRANSACTION_CGST")).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lCess = lCess.add((BigDecimal) lTransactionCharges.getJSONObject(i).get("TRANSACTION_CESS")).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lIgst = lIgst.add((BigDecimal) lTransactionCharges.getJSONObject(i).get("TRANSACTION_IGST")).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lTransactionCharge = lTransactionCharge
							.add((BigDecimal) lTransactionCharges.getJSONObject(i).get("TRANSACTION_CHARGE")).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lTotalTc = lTotalTc
							.add((BigDecimal) lTransactionCharges.getJSONObject(i).get("TOTAL_TRANSACTION_CHARGE")).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				}

				lOrderTransactionDetails.put("TRANSACTION_SGST", lSgst);
				lOrderTransactionDetails.put("TRANSACTION_CGST", lCgst);
				lOrderTransactionDetails.put("TRANSACTION_CESS", lCess);
				lOrderTransactionDetails.put("TRANSACTION_IGST", lIgst);
				lOrderTransactionDetails.put("TRANSACTION_CHARGE", lTransactionCharge);
				lOrderTransactionDetails.put("TOTAL_TRANSACTION_CHARGE", lTotalTc);

				lNetTransactionDetails = lIsAmcRequired
						? getNetTransactionDetails(lOrderTransactionDetails, lAmcDetails)
						: lOrderTransactionDetails;
				lNetTransactionDetails.put("MAX_AMOUNT", lAmcAmount.add(lTransactionChargeAmount));
				lOrderWiseTransactionDetails.put("net_transaction_details", lNetTransactionDetails);
				lOrderWiseTransactionDetails.put("order_transaction_details", lOrderTransactionDetails);
			}

			if (lIsAmcRequired) {
				lOrderWiseTransactionDetails.put("seller_amc_transaction_details", lSellerAmcTransactionDetails);
				if (!lIsTcRequired) {
					lSellerAmcTransactionDetails.put("MAX_AMOUNT", lAmcAmount.add(lTransactionChargeAmount));
					lOrderWiseTransactionDetails.put("net_transaction_details", lSellerAmcTransactionDetails);
				}
			}
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put("slab_wise_transaction_details", lSlabWiseTransactionDetails);
			lResponse.put("order_wise_transaction_details", lOrderWiseTransactionDetails);
			lResponse.put("is_amc_applicable", lIsAmcRequired);
			lResponse.put("is_tc_applicable", lIsTcRequired);
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Exception while calculating transaction charges");
			logger.fatal("Exception in getAmcAndTransactionChargeDetails : ", e);
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving getAmcAndTransactionChargeDetails : lResponse : " + lResponse);
		}

		return lResponse;
	}

	private JSONObject getNetTransactionDetails(JSONObject pTransactionDetails, JSONObject pAmcDetails)
			throws JSONException {
		JSONObject lNetTransactionDetails = new JSONObject();
		lNetTransactionDetails.put("PERCENTAGE_CESS", pTransactionDetails.opt("PERCENTAGE_CESS"));
		lNetTransactionDetails.put("PERCENTAGE_CSGT", pTransactionDetails.opt("PERCENTAGE_CSGT"));
		lNetTransactionDetails.put("PERCENTAGE_IGST", pTransactionDetails.opt("PERCENTAGE_IGST"));
		lNetTransactionDetails.put("PERCENTAGE_SGST", pTransactionDetails.opt("PERCENTAGE_SGST"));
		lNetTransactionDetails.put("PERCENTAGE_CHARGE", pTransactionDetails.opt("PERCENTAGE_CHARGE"));

		lNetTransactionDetails.put("MIN_AMOUNT", BigDecimal.ZERO);

		BigDecimal lSgst = ((BigDecimal) pTransactionDetails.get("TRANSACTION_SGST"))
				.add((BigDecimal) pAmcDetails.get("TRANSACTION_SGST"));
		BigDecimal lCgst = ((BigDecimal) pTransactionDetails.get("TRANSACTION_CGST"))
				.add((BigDecimal) pAmcDetails.get("TRANSACTION_CGST"));
		BigDecimal lCess = ((BigDecimal) pTransactionDetails.get("TRANSACTION_CESS"))
				.add((BigDecimal) pAmcDetails.get("TRANSACTION_CESS"));
		BigDecimal lIgst = ((BigDecimal) pTransactionDetails.get("TRANSACTION_IGST"))
				.add((BigDecimal) pAmcDetails.get("TRANSACTION_IGST"));
		BigDecimal lTransactionCharge = ((BigDecimal) pTransactionDetails.get("TRANSACTION_CHARGE"))
				.add((BigDecimal) pAmcDetails.get("TRANSACTION_CHARGE"));
		BigDecimal lTotalTc = ((BigDecimal) pTransactionDetails.get("TOTAL_TRANSACTION_CHARGE"))
				.add((BigDecimal) pAmcDetails.get("TOTAL_TRANSACTION_CHARGE"));

		lNetTransactionDetails.put("TRANSACTION_SGST", lSgst);
		lNetTransactionDetails.put("TRANSACTION_CGST", lCgst);
		lNetTransactionDetails.put("TRANSACTION_CESS", lCess);
		lNetTransactionDetails.put("TRANSACTION_IGST", lIgst);
		lNetTransactionDetails.put("TRANSACTION_CHARGE", lTransactionCharge);
		lNetTransactionDetails.put("TOTAL_TRANSACTION_CHARGE", lTotalTc);

		return lNetTransactionDetails;
	}

	private List<HashMap<String, Object>> getTransactionChargeRules(String pOfferingType, String pRuleType, String pFinancialYear)
			throws Exception {
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		StringBuilder lPercentageQuery = new StringBuilder();
		lPercentageQuery.append("SELECT RULE_ID,MIN_AMOUNT,MAX_AMOUNT,TRANSACTION_CHARGES_PERCENTAGE,CGST,SGST,IGST,CESS,OFFERING_TYPE FROM ORDER_PAYMENT_TRANSACTION_CHARGES_RULE WHERE OFFERING_TYPE = ? AND RULE_TYPE = ? AND IS_NEW_RULE = ?");
		List<String> lQueryParam = new ArrayList<>();
		lQueryParam.add(pOfferingType);
		lQueryParam.add(pRuleType);
		lQueryParam.add("Y");
		if(pFinancialYear != null) {
			lPercentageQuery.append(" AND amc_fy = ?");
			lQueryParam.add(pFinancialYear);
		}
		lPercentageQuery.append(" ORDER BY RULE_ID");
		return lmDataAccessObject.fetchValues(lPercentageQuery.toString(), lQueryParam);
	}

	private JSONArray getTrasactionCharges(BigDecimal pAmount, String pOfferingType, String pRuleType,
			List<HashMap<String, Object>> pTransactionChargeRules) throws JSONException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getTrasactionCharges : pAmount : " + pAmount + " : pOfferingType : "
					+ pOfferingType + " : pRuleType : " + pRuleType);
		}

		BigDecimal lBalanceAmount = pAmount;
		BigDecimal lTotalTransactionCharge = BigDecimal.ZERO;
		JSONArray lTransactionChargeDetails = new JSONArray();

		HashMap<String, Object> lResultRow = new HashMap<>();
		BigDecimal lMinAmount, lMaxAmount, lDifference;
		lMinAmount = lMaxAmount = lDifference = BigDecimal.ZERO;
		String lTransactionCharge = "";
		for (int i = 0; i < pTransactionChargeRules.size(); i++) {
			lResultRow = pTransactionChargeRules.get(i);
			lMinAmount = new BigDecimal(lResultRow.get("MIN_AMOUNT").toString());
			lMaxAmount = new BigDecimal(lResultRow.get("MAX_AMOUNT").toString());
			if ((lMinAmount.compareTo(pAmount) < 0 || lMinAmount.compareTo(pAmount) == 0)
					&& (lMaxAmount.compareTo(pAmount) > 0 || lMaxAmount.compareTo(pAmount) == 0)) {
				JSONObject lTransactionJson = constructTransactionObject(lResultRow, lBalanceAmount, lMinAmount,
						pAmount);
				lTransactionChargeDetails.put(lTransactionJson);
				lBalanceAmount = lBalanceAmount.subtract(pAmount).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				lTransactionCharge = lTransactionJson.get("TOTAL_TRANSACTION_CHARGE").toString();
				lTotalTransactionCharge = lTotalTransactionCharge.add(new BigDecimal(lTransactionCharge)).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				break;
			} else {
				lDifference = lMaxAmount.subtract(lMinAmount).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				JSONObject lTransactionJson = constructTransactionObject(lResultRow, lDifference, lMinAmount,
						lMaxAmount);
				lTransactionChargeDetails.put(lTransactionJson);
				lBalanceAmount = lBalanceAmount.subtract(lDifference).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				lTransactionCharge = lTransactionJson.get("TOTAL_TRANSACTION_CHARGE").toString();
				lTotalTransactionCharge = lTotalTransactionCharge.add(new BigDecimal(lTransactionCharge)).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving getTrasactionCharges : lTransactionChargeDetails : " + lTransactionChargeDetails);
		}

		return lTransactionChargeDetails;
	}

	private JSONObject constructTransactionObject(HashMap<String, Object> pResultRow, BigDecimal pBalanceAmount,
			BigDecimal pMinAmount, BigDecimal pMaxAmount) throws JSONException {
		BigDecimal lPercentageCharge = new BigDecimal(pResultRow.get("TRANSACTION_CHARGES_PERCENTAGE").toString());
		BigDecimal lTransactionCharge = pBalanceAmount.multiply(lPercentageCharge).setScale(2,
				BigDecimal.ROUND_HALF_EVEN);

		BigDecimal lPercentageCGST = new BigDecimal(pResultRow.get("CGST").toString());
		BigDecimal lPercentageSGST = new BigDecimal(pResultRow.get("SGST").toString());
		BigDecimal lPercentageIGST = new BigDecimal(pResultRow.get("IGST").toString());
		BigDecimal lPercentageCESS = new BigDecimal(pResultRow.get("CESS").toString());
		BigDecimal lCGST = lTransactionCharge.multiply(lPercentageCGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
		BigDecimal lSGST = lTransactionCharge.multiply(lPercentageSGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
		BigDecimal lIGST = lTransactionCharge.multiply(lPercentageIGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
		BigDecimal lCESS = lTransactionCharge.multiply(lPercentageCESS).setScale(2, BigDecimal.ROUND_HALF_EVEN);
		BigDecimal lNetTransactionCharge = lTransactionCharge.add(lCGST).add(lSGST).add(lIGST).add(lCESS).setScale(2,
				BigDecimal.ROUND_HALF_EVEN);

		JSONObject lResponse = new JSONObject();
		lResponse.put("PERCENTAGE_CHARGE", lPercentageCharge);
		lResponse.put("PERCENTAGE_CSGT", lPercentageCGST);
		lResponse.put("PERCENTAGE_SGST", lPercentageSGST);
		lResponse.put("PERCENTAGE_IGST", lPercentageIGST);
		lResponse.put("PERCENTAGE_CESS", lPercentageCESS);
		lResponse.put("TRANSACTION_CHARGE", lTransactionCharge);
		lResponse.put("TOTAL_TRANSACTION_CHARGE", lNetTransactionCharge);
		lResponse.put("TRANSACTION_CGST", lCGST);
		lResponse.put("TRANSACTION_SGST", lSGST);
		lResponse.put("TRANSACTION_IGST", lIGST);
		lResponse.put("TRANSACTION_CESS", lCESS);
		lResponse.put("MIN_AMOUNT", pMinAmount);
		lResponse.put("MAX_AMOUNT", pMaxAmount);

		return lResponse;
	}

	@Override
	public void sendAmcAndTcNotificationToSeller(JSONObject pMailDetailJson, String pPaymentStatus, String pFinancialYear) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in sendAmcAndTcNotificationToSeller : pMailDetailJson : " + pMailDetailJson
					+ " : pPaymentStatus : " + pPaymentStatus);
		}
		try {
			String lPaymentQuery = "select is_new_payment_structure,is_amc_applicable,is_tc_applicable,tc_details from order_payment_transaction where PAYMENT_ID = ?";
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(pMailDetailJson.getString("gem_reference_number"));
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lPaymentQuery, lQueryParams);
			if (lDataList != null && StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null) {
				HashMap<String, Object> lDataMap = lDataList.get(0);
				String lIsNewPaymentStructure = lDataMap.get("is_new_payment_structure").toString();
				String lIsAmcApplicable = lDataMap.get("is_amc_applicable").toString();
				String lIsTcApplicable = lDataMap.get("is_tc_applicable").toString();
				// lPaymentDetailJson.put("payment_date",
				// pInputParams.getString("payment_date"));
				if (!StringUtils.isNotBlank(pMailDetailJson.getString("payment_date")))
					pMailDetailJson.put("payment_date", StringUtils.getDateAsString(new Date(), "dd-MM-YYYY"));
				if (lIsNewPaymentStructure.equalsIgnoreCase("N")) {
					MailNotificationUtility.paymentStatusNotification(pMailDetailJson, pPaymentStatus,
							"Order-TransactionCharge-Payment");
				} else if (lIsNewPaymentStructure.equalsIgnoreCase("Y")) {
					JSONObject lTcDetailsJson = new JSONObject(lDataMap.get("tc_details").toString());
					if (lIsAmcApplicable.equalsIgnoreCase("Y")) {
						pMailDetailJson.put("amount_in_inr",
								lTcDetailsJson.getJSONObject("seller_amc_transaction_details")
										.get("TOTAL_TRANSACTION_CHARGE").toString());
						pMailDetailJson.put("amcFY", pFinancialYear);
						MailNotificationUtility.amcPaymentStatusNotification(pMailDetailJson, pPaymentStatus,
								"Order-AMC-Payment");
					}
					if (lIsTcApplicable.equalsIgnoreCase("Y")) {
						pMailDetailJson.put("amount_in_inr", lTcDetailsJson.getJSONObject("order_transaction_details")
								.get("TOTAL_TRANSACTION_CHARGE").toString());
						MailNotificationUtility.paymentStatusNotification(pMailDetailJson, pPaymentStatus,
								"Order-TransactionCharge-Payment");
					}
				}
			}
		} catch (Exception e) {
			logger.fatal("Exception in sendAmcAndTcNotificationToSeller : ", e);
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving sendAmcAndTcNotificationToSeller : ");
		}
	}

	@Override
	public SellerTdsLedgerMaster sellerTdsLedgerMaster(String pOrgId, String pReferenceNumber, BigDecimal pBaseAmount,
			String pPanNumber, boolean pPerformInsertion, String pPaymentId, String pFinancialYear, boolean pIsEpbgTransaction) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in sellerTdsLedgerMaster : pOrgId : " + pOrgId + " : pReferenceNumber : "
					+ pReferenceNumber + " : pBaseAmount : " + pBaseAmount + ": pPanNumber : " + pPanNumber);
		}
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		BigDecimal lTdsThresholdLimit = new BigDecimal(ConfigReader.getProperty("TDS_THRESHOLD_LIMIT")).setScale(2,
				BigDecimal.ROUND_HALF_EVEN);
		BigDecimal lTdsPercentage = new BigDecimal(ConfigReader.getProperty("TDS_PERCENTAGE")).setScale(2,
				BigDecimal.ROUND_HALF_EVEN);
		BigDecimal lZeroDecimal = new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2, BigDecimal.ROUND_HALF_EVEN);

		SellerTdsLedgerMasterBuilder lSellerTdsLedgerMasterBuilder = SellerTdsLedgerMaster.builder().orgId(pOrgId)
				.panNumber(pPanNumber).referenceNumber(pReferenceNumber).baseTransactionAmount(pBaseAmount)
				.tdsFinancialYear(pFinancialYear).transactionStatus(WorkflowConstants.TDS_PAYMENT_STATUS_PENDING)
				.isActive("1");

		try {
			SellerTdsDetails lSellerTdsDetails = this.isTdsLimitReached(pOrgId, pFinancialYear, lmDataAccessObject,
					pPanNumber);
			SellerTdsDetails lTdsDetails = null;
			if (!lSellerTdsDetails.getIsTdsLimitReached()) {
				BigDecimal lAccumulatedAmount = this.getAccumulatedAmount(lmDataAccessObject, pPanNumber,
						pFinancialYear, WorkflowConstants.TDS_PAYMENT_STATUS_PENDING,
						WorkflowConstants.TDS_PAYMENT_STATUS_SUCCESS, "1");
				lAccumulatedAmount = lAccumulatedAmount.add(pBaseAmount).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				if (lSellerTdsDetails.getId() == null) {
					lSellerTdsLedgerMasterBuilder.accumulatedTransactionCharge(lAccumulatedAmount)
							.isThresholdTransaction("1");
					if (lAccumulatedAmount.compareTo(lTdsThresholdLimit) == 0
							|| lAccumulatedAmount.compareTo(lTdsThresholdLimit) > 0) {
						lSellerTdsLedgerMasterBuilder.isTdsApplicable("1")
								.tdsAmount(lAccumulatedAmount.multiply(lTdsPercentage).setScale(2, BigDecimal.ROUND_HALF_EVEN));

						lTdsDetails = SellerTdsDetails.builder().orgId(pOrgId).panNumber(pPanNumber)
								.currentAccumulatedTransactionCharge(lAccumulatedAmount)
								.lastAccumulatedTransactionCharge(lAccumulatedAmount).isThresholdPassed("1")
								.isActive("1").tdsFinancialYear(pFinancialYear).build();
					} else {
						lSellerTdsLedgerMasterBuilder.isTdsApplicable("0").tdsAmount(lZeroDecimal);
					}
				} else {
					BigDecimal lCurrentAccumulationAmount = lSellerTdsDetails.getCurrentAccumulatedTransactionCharge().setScale(2, BigDecimal.ROUND_HALF_EVEN);
					BigDecimal lLastAccumulationAmount = lSellerTdsDetails.getLastAccumulatedTransactionCharge()
							.setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lCurrentAccumulationAmount = lCurrentAccumulationAmount.add(pBaseAmount).setScale(2,
							BigDecimal.ROUND_HALF_EVEN);
					if (lCurrentAccumulationAmount.compareTo(lLastAccumulationAmount) == 0
							|| lCurrentAccumulationAmount.compareTo(lLastAccumulationAmount) > 0) {
						lSellerTdsDetails.setCurrentAccumulatedTransactionCharge(lCurrentAccumulationAmount);
						if (lCurrentAccumulationAmount.compareTo(lTdsThresholdLimit) == 0
								|| lCurrentAccumulationAmount.compareTo(lTdsThresholdLimit) > 0) {
							lSellerTdsDetails.setLastAccumulatedTransactionCharge(lCurrentAccumulationAmount);
							lSellerTdsDetails.setIsThresholdPassed("1");
							lSellerTdsLedgerMasterBuilder.tdsAmount(lCurrentAccumulationAmount.subtract(lLastAccumulationAmount)
									.multiply(lTdsPercentage)).isTdsApplicable("1");
						} else {
							lSellerTdsLedgerMasterBuilder.tdsAmount(lZeroDecimal).isTdsApplicable("0");
						}

						lSellerTdsLedgerMasterBuilder.accumulatedTransactionCharge(lCurrentAccumulationAmount).isThresholdTransaction("1");
						
						if (pPerformInsertion) {
							this.updateCurrentAndLastAccumulatedAmount(pPanNumber, pFinancialYear, lSellerTdsDetails,
									lmDataAccessObject);
						}

					} else {
						lSellerTdsLedgerMasterBuilder.isTdsApplicable("1")
								.accumulatedTransactionCharge(pBaseAmount.setScale(2, BigDecimal.ROUND_HALF_EVEN))
								.tdsAmount(pBaseAmount.multiply(lTdsPercentage).setScale(2, BigDecimal.ROUND_HALF_EVEN))
								.isThresholdTransaction("0");
					}
				}
			} else {
				lSellerTdsLedgerMasterBuilder.isTdsApplicable("1")
						.accumulatedTransactionCharge(pBaseAmount.setScale(2, BigDecimal.ROUND_HALF_EVEN))
						.tdsAmount(pBaseAmount.multiply(lTdsPercentage).setScale(2, BigDecimal.ROUND_HALF_EVEN))
						.isThresholdTransaction("0");
			}

			if (pPerformInsertion) {
				lSellerTdsLedgerMasterBuilder.paymentId(pPaymentId);
				if(pIsEpbgTransaction) {
					lSellerTdsLedgerMasterBuilder.transactionStatus(WorkflowConstants.TDS_PAYMENT_STATUS_SUCCESS);
				}
				this.createSellerTdsLedgerMaster(lSellerTdsLedgerMasterBuilder.build(), lmDataAccessObject);
				if (lTdsDetails != null) {
					this.createSellerTdsDetail(lTdsDetails, lmDataAccessObject);
				}
			}

		} catch (Exception e) {
			logger.debug("Exception in sellerTdsLedgerMaster : " + e);
			throw new SystemException("Exception in sellerTdsLedgerMaster : ", e);
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving sellerTdsLedgerMaster : pOrgId : " + pOrgId + " : pReferenceNumber : "
					+ pReferenceNumber + " : pBaseAmount : " + pBaseAmount);
		}

		return lSellerTdsLedgerMasterBuilder.build();
	}

	private boolean updateCurrentAndLastAccumulatedAmount(String pPanNumber, String pFinancialYear,
			SellerTdsDetails pSellerTdsDetails, LMDataAccessObject pLMDataAccessObject) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering updateCurrentAndLastAccumulatedAmount : pPanNumber : " + pPanNumber
					+ " : pFinancialYear : " + pFinancialYear + " : pSellerTdsDetails : " + pSellerTdsDetails);
		}
		try {
			String sellerTdsDetailsForUpdate = QueryHelper.getQueryByName("select_ot_seller_tds_details_for_update");
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(pPanNumber);
			lQueryParams.add(pFinancialYear);
			lQueryParams.add("1");
			pLMDataAccessObject.fetchValues(sellerTdsDetailsForUpdate, lQueryParams);

			return this.updateSellerTdsDetails(pSellerTdsDetails, pLMDataAccessObject);

		} catch (Exception e) {
			throw new SystemException("Exception while updating current accumulated amount", e);
		}
	}

	private BigDecimal getAccumulatedAmount(LMDataAccessObject pLMDataAccessObject, String pPanNumber,
			String pFinancialYear, String pPaymentStatusPending, String pPaymentStatusSuccess, String pActiveStatus) throws Exception {
		String lAccumulatedSellerTdsLedgerQuery = QueryHelper
				.getQueryByName("select_accumulated_tc_ot_seller_tds_ledger_master");
		List<Object> lQueryParams = new ArrayList<>();
		lQueryParams.add(pPanNumber);
		lQueryParams.add(pFinancialYear);
		lQueryParams.add(pActiveStatus);
		lQueryParams.add(pPaymentStatusPending);
		lQueryParams.add(pPaymentStatusSuccess);
		lQueryParams.add("1");

		List<HashMap<String, Object>> lDataList = pLMDataAccessObject.fetchValues(lAccumulatedSellerTdsLedgerQuery,
				lQueryParams);

		if (lDataList != null && StringUtils.isNotEmpty(lDataList)) {
			HashMap<String, Object> lResultRow = lDataList.get(0);
			if (lResultRow.get("accumulatedTcAmount") != null) {
				String accumulatedAmount = lResultRow.get("accumulatedTcAmount").toString();
				return new BigDecimal(accumulatedAmount).setScale(2, BigDecimal.ROUND_HALF_EVEN);
			}
			lDataList = null;
		}
		return new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2, BigDecimal.ROUND_HALF_EVEN);
	}

	public boolean createSellerTdsLedgerMaster(SellerTdsLedgerMaster pSellerTdsLedgerMaster,
			LMDataAccessObject pLMDataAccessObject) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug(
					"Entering in createSellerTdsLedgerMaster : pSellerTdsLedgerMaster : " + pSellerTdsLedgerMaster);
		}
		boolean isSellerTdsLedgerMasterCreated = false;

		try {
			String lSellerTdsLedgerQuery = QueryHelper.getQueryByName("insert_ot_seller_tds_ledger_master");
			List<Object> lQueryParams = new ArrayList<>();
			lQueryParams.add(pSellerTdsLedgerMaster.getOrgId());
			lQueryParams.add(pSellerTdsLedgerMaster.getPanNumber());
			lQueryParams.add(pSellerTdsLedgerMaster.getReferenceNumber());
			lQueryParams.add(pSellerTdsLedgerMaster.getBaseTransactionAmount());
			lQueryParams.add(pSellerTdsLedgerMaster.getAccumulatedTransactionCharge());
			lQueryParams.add(pSellerTdsLedgerMaster.getTdsAmount());
			lQueryParams.add(pSellerTdsLedgerMaster.getIsThresholdTransaction());
			lQueryParams.add(pSellerTdsLedgerMaster.getPaymentId());
			lQueryParams.add(pSellerTdsLedgerMaster.getIsTdsApplicable());
			lQueryParams.add(pSellerTdsLedgerMaster.getTransactionStatus());
			lQueryParams.add(pSellerTdsLedgerMaster.getTdsFinancialYear());
			lQueryParams.add(pSellerTdsLedgerMaster.getIsActive());

			int lResult = pLMDataAccessObject.executeUpdate(lSellerTdsLedgerQuery, lQueryParams);
			if(lResult == 0) {
				throw new Exception("Unable to create seller tds ledger pSellerTdsLedgerMaster: " + pSellerTdsLedgerMaster);
			}
			isSellerTdsLedgerMasterCreated = (lResult != 0);
		} catch (Exception e) {
			logger.fatal("Exception in createSellerTdsLedgerMaster : ", e);
			throw new SystemException("Error while creating seller ledger details", e);
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving createSellerTdsLedgerMaster : isSellerTdsLedgerMasterCreated : "
					+ isSellerTdsLedgerMasterCreated);
		}

		if (!isSellerTdsLedgerMasterCreated) {
			throw new SystemException("", "Error while creating seller ledger details");
		}

		return isSellerTdsLedgerMasterCreated;
	}

	public SellerTdsDetails isTdsLimitReached(String pOrgId, String pFinancialYear,
			LMDataAccessObject pLMDataAccessObject, String pPanNumber) throws Exception {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in  isTdsLimitReached: pOrgId : " + pOrgId + " :pFinancialYear: " + pFinancialYear
					+ " :pPanNumber: " + pPanNumber);
		}
		String lSellerTdsDetailsQuery = QueryHelper.getQueryByName("select_ot_seller_tds_details");
		List<String> lQueryParams = new ArrayList<>();
		lQueryParams.add(pPanNumber);
		lQueryParams.add(pFinancialYear);
		lQueryParams.add("1");
		List<HashMap<String, Object>> lDataList = pLMDataAccessObject.fetchValues(lSellerTdsDetailsQuery, lQueryParams);
		if (lDataList != null && StringUtils.isNotEmpty(lDataList)) {
			HashMap<String, Object> lResultRow = lDataList.get(0);
			if (lResultRow.get("is_threshold_passed") != null
					&& "1".equalsIgnoreCase(lResultRow.get("is_threshold_passed").toString())) {
				SellerTdsDetailsBuilder lSellerTdsDetailsBuilder = getSellerTdsDetails(lResultRow);
				return lSellerTdsDetailsBuilder.orgId(pOrgId).panNumber(pPanNumber).isTdsLimitReached(true)
						.tdsFinancialYear(pFinancialYear).isActive("1").build();
			} else if (lResultRow.get("is_threshold_passed") != null
					&& "0".equalsIgnoreCase(lResultRow.get("is_threshold_passed").toString())) {
				SellerTdsDetailsBuilder lSellerTdsDetailsBuilder = getSellerTdsDetails(lResultRow);
				return lSellerTdsDetailsBuilder.orgId(pOrgId).panNumber(pPanNumber).isTdsLimitReached(false)
						.tdsFinancialYear(pFinancialYear).isActive("1").build();
			}
			lDataList = null;
		}

		return SellerTdsDetails.builder().isTdsLimitReached(false).build();
	}

	public boolean createSellerTdsDetail(SellerTdsDetails pSellerTdsDetails, LMDataAccessObject pLMDataAccessObject)
			throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in createSellerTdsDetail : pSellerTdsDetails : " + pSellerTdsDetails);
		}
		boolean isSellerTdsDetailsCreated = false;
		try {
			String lSellerTdsDetailQuery = QueryHelper.getQueryByName("insert_ot_seller_tds_details");
			List<Object> lQueryParams = new ArrayList<>();
			lQueryParams.add(pSellerTdsDetails.getOrgId());
			lQueryParams.add(pSellerTdsDetails.getPanNumber());
			lQueryParams.add(pSellerTdsDetails.getCurrentAccumulatedTransactionCharge());
			lQueryParams.add(pSellerTdsDetails.getLastAccumulatedTransactionCharge());
			lQueryParams.add(pSellerTdsDetails.getIsThresholdPassed());
			lQueryParams.add(pSellerTdsDetails.getTdsFinancialYear());
			lQueryParams.add(pSellerTdsDetails.getIsActive());

			int lResult = pLMDataAccessObject.executeUpdate(lSellerTdsDetailQuery, lQueryParams);
			if(lResult == 0) {
				throw new Exception("Unable to create seller tds details pSellerTdsDetails: " + pSellerTdsDetails);
			}
			isSellerTdsDetailsCreated = (lResult != 0);
		} catch (Exception e) {
			logger.fatal("Exception in createSellerTdsDetail : ", e);
			throw new SystemException("Exception while creating seller tds detail: ", e);
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving createSellerTdsDetail : isSellerTdsDetailsCreated : " + isSellerTdsDetailsCreated);
		}
		return isSellerTdsDetailsCreated;
	}

	public boolean updateSellerTdsLedgerMaster(SellerTdsLedgerMaster pSellerTdsLedgerMaster,
			LMDataAccessObject pLMDataAccessObject) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in updateSellerTdsLedgerMaster: pSellerTdsLedgerMaster : " + pSellerTdsLedgerMaster);
		}
		int lResult = 0;
		try {
			String lSellerTdsLedgerQuery = QueryHelper.getQueryByName("update_ot_seller_tds_ledger_master");
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(pSellerTdsLedgerMaster.getOrgId());
			lQueryParams.add(pSellerTdsLedgerMaster.getPanNumber());
			lQueryParams.add(pSellerTdsLedgerMaster.getReferenceNumber());
			lQueryParams.add(pSellerTdsLedgerMaster.getBaseTransactionAmount().toString());
			lQueryParams.add(pSellerTdsLedgerMaster.getAccumulatedTransactionCharge().toString());
			lQueryParams.add(pSellerTdsLedgerMaster.getTdsAmount().toString());
			lQueryParams.add(pSellerTdsLedgerMaster.getIsThresholdTransaction());
			lQueryParams.add(pSellerTdsLedgerMaster.getPaymentId());
			lQueryParams.add(pSellerTdsLedgerMaster.getIsTdsApplicable());
			lQueryParams.add(pSellerTdsLedgerMaster.getTransactionStatus());
			lQueryParams.add(pSellerTdsLedgerMaster.getTdsFinancialYear());
			lQueryParams.add(pSellerTdsLedgerMaster.getIsActive());
			lQueryParams.add(pSellerTdsLedgerMaster.getId().toString());
			lResult = pLMDataAccessObject.executeUpdate(lSellerTdsLedgerQuery, lQueryParams);
			if(lResult == 0) {
				throw new Exception("Exception while updating seller tds ledger pSellerTdsLedgerMaster: " + pSellerTdsLedgerMaster);
			}
		} catch (Exception e) {
			logger.fatal("Exception in updateSellerTdsLedgerMaster : ", e);
			throw new SystemException("Exception while updating seller tds ledger", e);
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving updateSellerTdsLedgerMaster : lResponse : " + lResult);
		}
		return !(lResult == 0);
	}

	public boolean updateSellerTdsDetails(SellerTdsDetails pSellerTdsDetails, LMDataAccessObject pLMDataAccessObject)
			throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in updateSellerTdsDetails : pSellerTdsDetails : " + pSellerTdsDetails);
		}
		int lResult = 0;
		try {
			String lSellerTdsLedgerQuery = QueryHelper.getQueryByName("update_ot_seller_tds_details");
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(pSellerTdsDetails.getOrgId());
			lQueryParams.add(pSellerTdsDetails.getPanNumber());
			lQueryParams.add(pSellerTdsDetails.getCurrentAccumulatedTransactionCharge().toString());
			lQueryParams.add(pSellerTdsDetails.getLastAccumulatedTransactionCharge().toString());
			lQueryParams.add(pSellerTdsDetails.getIsThresholdPassed());
			lQueryParams.add(pSellerTdsDetails.getTdsFinancialYear());
			lQueryParams.add(pSellerTdsDetails.getIsActive());
			lQueryParams.add(pSellerTdsDetails.getId().toString());

			lResult = pLMDataAccessObject.executeUpdate(lSellerTdsLedgerQuery, lQueryParams);
			
			if(lResult == 0) {
				throw new Exception("Exception while updating seller tds details pSellerTdsDetails:  " + pSellerTdsDetails);
			}
			
		} catch (Exception e) {
			logger.fatal("Exception in updateSellerAmcDetails : ", e);
			throw new SystemException("Exception while updating seller tds details", e);
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving updateSellerAmcDetails : lResult : " + lResult);
		}
		return !(lResult == 0);
	}

	@Override
	public boolean sellerTdsTransactionStatusHandler(String pOrgId, String pReferenceNumber, String pStatus,
			String pPaymentId, String pPanNumber, String pFinancialYear) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in  sellerTdsTransactionStatusHandler: pOrgId : " + pOrgId + " : pReferenceNumber: "
					+ pReferenceNumber + " : pStatus : " + pStatus + " : pPaymentId : " + pPaymentId);
		}
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		try {
			String lSelectTdsLedgerMasterForUpdate = QueryHelper
					.getQueryByName("select_ot_seller_tds_ledger_master_for_update");
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add("1");
			lQueryParams.add(pPaymentId);
			List<HashMap<String, Object>> lDataList = lMDataAccessObject.fetchValues(lSelectTdsLedgerMasterForUpdate,
					lQueryParams);
			if (lDataList != null && !lDataList.isEmpty()) {
				BigDecimal lTdsPercentage = new BigDecimal(ConfigReader.getProperty("TDS_PERCENTAGE")).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				for (HashMap<String, Object> lResultRow : lDataList) {
					SellerTdsLedgerMasterBuilder lSellerTdsLedgerMasterBuilder = getSellerTdsLedger(lResultRow);
					lSellerTdsLedgerMasterBuilder.transactionStatus(pStatus);
					SellerTdsLedgerMaster lSellerTdsLedgerMaster = lSellerTdsLedgerMasterBuilder.build();
					if (pStatus.equalsIgnoreCase(WorkflowConstants.TDS_PAYMENT_STATUS_FAILURE)
							&& lSellerTdsLedgerMaster.getIsThresholdTransaction().equalsIgnoreCase("1")) {
						lQueryParams.clear();
						String lSelectTdsDetailsForUpdate = QueryHelper
								.getQueryByName("select_ot_seller_tds_details_for_update");
						lQueryParams.add(pPanNumber);
						lQueryParams.add(pFinancialYear);
						lQueryParams.add("1");
						List<HashMap<String, Object>> lDetailsDataList = lMDataAccessObject
								.fetchValues(lSelectTdsDetailsForUpdate, lQueryParams);
						if (lDetailsDataList != null) {
							for (HashMap<String, Object> lDetailsResultRow : lDetailsDataList) {
								SellerTdsDetails lSellerTdsDetails = getSellerTdsDetails(lDetailsResultRow).build();
								if(lSellerTdsLedgerMaster.getIsTdsApplicable().equalsIgnoreCase("1")) {
									BigDecimal lLastAccumulation = lSellerTdsDetails.getLastAccumulatedTransactionCharge();
									BigDecimal lTdsAmount = lSellerTdsLedgerMaster.getTdsAmount();
									BigDecimal lActualAmount = lTdsAmount.divide(lTdsPercentage).setScale(2, BigDecimal.ROUND_HALF_EVEN);
									lSellerTdsDetails.setLastAccumulatedTransactionCharge(lLastAccumulation.subtract(lActualAmount).setScale(2, BigDecimal.ROUND_HALF_EVEN));
								}
								BigDecimal lCurrentTranasactionAmountAccumulation = lSellerTdsDetails
										.getCurrentAccumulatedTransactionCharge()
										.subtract(lSellerTdsLedgerMaster.getBaseTransactionAmount()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
								lSellerTdsDetails
								.setCurrentAccumulatedTransactionCharge(lCurrentTranasactionAmountAccumulation);
								lSellerTdsDetails.setIsThresholdPassed("0");									
								this.updateSellerTdsDetails(lSellerTdsDetails, lMDataAccessObject);

							}
						}
					}
					
					if(pStatus.equalsIgnoreCase(WorkflowConstants.TDS_PAYMENT_STATUS_FAILURE)) {
						lSellerTdsLedgerMaster.setIsActive("0");						
					}

					boolean result = this.updateSellerTdsLedgerMaster(lSellerTdsLedgerMaster, lMDataAccessObject);

					if (logger.isDebugEnabled()) {
						logger.debug("Leaving  sellerTdsTransactionStatusHandler: lSellerTdsLedgerMaster: "
								+ lSellerTdsLedgerMaster);
					}
					return result;
				}
			} else {
				throw new Exception("Record not found for reference number " + pReferenceNumber);
			}
		} catch (Exception e) {
			logger.debug("Exception in  sellerTdsTransactionStatusHandler: " + e);
			throw new SystemException("Error in sellerTdsTransactionStatusHandler while updating status", e);
		}

		return false;
	}

	private SellerTdsLedgerMasterBuilder getSellerTdsLedger(HashMap<String, Object> pInputRow) {
		BigDecimal lZeroDecimal = new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2, BigDecimal.ROUND_HALF_EVEN);
		return SellerTdsLedgerMaster.builder()
				.id(pInputRow.get("id") != null ? new Integer(pInputRow.get("id").toString()) : null)
				.orgId(pInputRow.get("organization_id") != null ? pInputRow.get("organization_id").toString() : null)
				.panNumber(pInputRow.get("pan_number") != null ? pInputRow.get("pan_number").toString() : null)
				.referenceNumber(
						pInputRow.get("reference_number") != null ? pInputRow.get("reference_number").toString() : null)
				.baseTransactionAmount(pInputRow.get("base_tc_amount") != null
						? new BigDecimal(pInputRow.get("base_tc_amount").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN)
						: lZeroDecimal)
				.accumulatedTransactionCharge(pInputRow.get("tc_accumulation") != null
						? new BigDecimal(pInputRow.get("tc_accumulation").toString())
						: lZeroDecimal)
				.tdsAmount(pInputRow.get("tds_amount") != null ? new BigDecimal(pInputRow.get("tds_amount").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN)
						: lZeroDecimal)
				.isThresholdTransaction(pInputRow.get("is_threshold_transaction") != null
						? pInputRow.get("is_threshold_transaction").toString()
						: null)
				.paymentId(pInputRow.get("payment_id") != null ? pInputRow.get("payment_id").toString() : null)
				.isTdsApplicable(
						pInputRow.get("is_tds_applicable") != null ? pInputRow.get("is_tds_applicable").toString()
								: null)
				.transactionStatus(
						pInputRow.get("transaction_status") != null ? pInputRow.get("transaction_status").toString()
								: null)
				.tdsFinancialYear(pInputRow.get("tds_fy") != null ? pInputRow.get("tds_fy").toString() : null)
				.isActive(pInputRow.get("is_active") != null ? pInputRow.get("is_active").toString() : null);
	}

	private SellerTdsDetailsBuilder getSellerTdsDetails(HashMap<String, Object> pInputRow) {
		return SellerTdsDetails.builder()
				.id(pInputRow.get("id") != null ? new Integer(pInputRow.get("id").toString()) : null)
				.orgId(pInputRow.get("organization_id") != null ? pInputRow.get("organization_id").toString() : null)
				.panNumber(pInputRow.get("pan_number") != null ? pInputRow.get("pan_number").toString() : null)
				.currentAccumulatedTransactionCharge(pInputRow.get("current_tc_accumulation") != null
						? new BigDecimal(pInputRow.get("current_tc_accumulation").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN)
						: new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2, BigDecimal.ROUND_HALF_EVEN))
				.lastAccumulatedTransactionCharge(pInputRow.get("last_tc_accumulation") != null
						? new BigDecimal(pInputRow.get("last_tc_accumulation").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN)
						: new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2, BigDecimal.ROUND_HALF_EVEN))
				.isThresholdPassed(
						pInputRow.get("is_threshold_passed") != null ? pInputRow.get("is_threshold_passed").toString()
								: null)
				.tdsFinancialYear(pInputRow.get("tds_fy") != null ? pInputRow.get("tds_fy").toString() : null)
				.isActive(pInputRow.get("is_active") != null ? pInputRow.get("is_active").toString() : null);
	}
	
	@Override
	public boolean isTdsUploadPending(String pOrganizationId) throws Exception {
		LocalDate lCurrentDate = LocalDate.now();
		lCurrentDate = lCurrentDate.minusMonths(6);
		String lFinancialYear = DateUtility.getFinancialYearFromDateWithoutDate(Date.from(lCurrentDate.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()));
		try {
			String lQuery = QueryHelper.getQueryByName("tds_document_upload_row_count_check");
			List<String> lQueryParam = new ArrayList<String>();
			lQueryParam.add(pOrganizationId);
			lQueryParam.add("1");
			lQueryParam.add("1");
			lQueryParam.add("Success");
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery, lQueryParam);
			if(lDataList != null && !lDataList.isEmpty()) {
				return Integer.valueOf(lDataList.get(0).get("rowCount").toString()) != 0;
			}
		} catch (Exception e) {
			throw new Exception("Error while fetching tds details");
		}
		
		return false;
	}
	
	@Override
	public Map<String,BigDecimal> cumulativeTranscationAndTdsCharges(String pPanNumber, String pFinancialYear) throws SystemException {
		Map<String,BigDecimal> lResult = new HashMap<String, BigDecimal>();
		try {
			String lQuery = QueryHelper.getQueryByName("select_tc_tds_cumulation");
			List<String> lQueryParam = new ArrayList<String>();
			lQueryParam.add(pPanNumber);
			lQueryParam.add(pFinancialYear);
			lQueryParam.add(WorkflowConstants.TDS_PAYMENT_STATUS_SUCCESS);
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery, lQueryParam);
			if(lDataList != null && !lDataList.isEmpty()) {
				BigDecimal lZeroDecimal = new BigDecimal(WorkflowConstants.GEM_ZERO);
				lResult.put("tc_amount", lDataList.get(0).get("tc_amount") != null ? new BigDecimal(lDataList.get(0).get("tc_amount").toString()) : lZeroDecimal);
				lResult.put("tds_amount", lDataList.get(0).get("tds_amount") != null ? new BigDecimal(lDataList.get(0).get("tds_amount").toString()) : lZeroDecimal);
			} else {
				BigDecimal lZeroDecimal = new BigDecimal(WorkflowConstants.GEM_ZERO);
				lResult.put("tc_amount", lZeroDecimal);
				lResult.put("tds_amount", lZeroDecimal);
			}
		} catch (Exception e) {
			throw new SystemException("Error while fetching cumulative tds and tc amount", e);
		}
		return lResult;
	}

	@Override
	public boolean isTransactionInitiated(String pContractNumber) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in isTransactionInitiated : pContractNumber : " + pContractNumber );
		}
		boolean lResult = false;
		try {
			String lQuery = QueryHelper.getQueryByName("select_pending_transaction_count");
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<String> lQueryParam = new ArrayList<String>();
			lQueryParam.add(pContractNumber);
			lQueryParam.add(WorkflowConstants.TDS_PAYMENT_STATUS_PENDING);
			List<HashMap<String, Object>> lResultList = lmDataAccessObject.fetchValues(lQuery, lQueryParam);
			if(StringUtils.isNotEmpty(lResultList)) {
				lResult  = Integer.valueOf(lResultList.get(0).get("pendingRecordCount").toString()) != 0;
			} else {
				throw new Exception("Error while fetching trnasction details");
			}
		} catch (Exception e) {
			logger.debug("Exception in  isTransactionInitiated: " + e);
			throw new SystemException("Error in isTransactionInitiated while fetching data", e);
		}
		
		if (logger.isDebugEnabled()) {
			logger.debug("leaving isTransactionInitiated : pContractNumber : " + pContractNumber + " lResult: " + lResult);
		}
		
		return lResult;
	}
	@Override
	public boolean isCabOrderAutoAcceptedTc(Order pOrder) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in isCabOrderAutoAcceptedTc : pOrder : " + pOrder);
		}
		boolean cabOrderAutoAcceptedCategories = false;
		String[] lcabOrderAutoAcceptedCategories = ConfigReader.getProperty("cabOrderAutoAcceptedCategories").split(",");
		if(lcabOrderAutoAcceptedCategories !=null){
		for (OrderItem lOrderItem : pOrder.getOrder_items()) {
			for (int i = 0; i < lcabOrderAutoAcceptedCategories.length; i++) {
				if (lOrderItem.getProductCategoryId() != null
						&& lOrderItem.getProductCategoryId().equalsIgnoreCase(lcabOrderAutoAcceptedCategories[i])) {
					cabOrderAutoAcceptedCategories = true;
					break;
				}
			}
		 }
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving isCabOrderAutoAcceptedTc : " + cabOrderAutoAcceptedCategories);
		}
		return cabOrderAutoAcceptedCategories;
	}

	@Override
	public JSONObject insertTransactionEinvoiceData(Order pOrder, LMDataAccessObject pLMDataAccessObject) throws JSONException, SystemException {
	if (logger.isDebugEnabled()) {
		logger.debug("Entering in insertTransactionEinvoiceData : pOrder : " + pOrder);
	}
	JSONObject lResponse = new JSONObject();
	try {
		String lTransactionEinvoiceQuery = QueryHelper.getQueryByName("insert_einvoice");
		String lSellerDetails = ConfigReader.getProperty("invoice_seller_details");
		List<Object> lQueryParams = new ArrayList<>();
		lQueryParams.add(pOrder.getPaymentId());
		lQueryParams.add(pOrder.getNumber());
		lQueryParams.add(new Date());
		lQueryParams.add(lSellerDetails);
		lQueryParams.add("NEW");		
		int lResult = pLMDataAccessObject.executeUpdate(lTransactionEinvoiceQuery, lQueryParams);
		if(lResult == 0) {
			throw new Exception("Unable to insert Transaction E-invoice details : " + pOrder);
		}
		lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
	} catch (Exception e) {
		logger.fatal("Exception in insertTransactionEinvoiceData : ", e);
		lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
		throw new SystemException("Exception while insertTransactionEinvoiceData : ", e);
	}
	if (logger.isDebugEnabled()) {
		logger.debug("Leaving insertTransactionEinvoiceData : insertTransactionEinvoiceData : " + pOrder);
	}
	return lResponse;
  }
	
}
