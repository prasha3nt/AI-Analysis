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
import java.sql.SQLException;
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

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.OrderItem;
import com.idal.gem.entities.SellerAmcDetails;
import com.idal.gem.entities.SellerAmcLedgerMaster;
import com.idal.gem.entities.SellerTdsDetails;
import com.idal.gem.entities.SellerTdsDetails.SellerTdsDetailsBuilder;
import com.idal.gem.entities.SellerTdsLedgerMaster;
import com.idal.gem.entities.SellerTdsLedgerMaster.SellerTdsLedgerMasterBuilder;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IOrderServiceHelper;
import com.idal.gem.interfaces.IRevenueService;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.LoggerUtility;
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
	private static final Logger LOGGER = LogManager.getLogger(RevenueServiceImpl.class.getName());
	private static final String TDS_AMOUNT = LiteralConstants.TDS_AMOUNT.toLowerCase();
	private static final String TC_AMOUNT = "tc_amount";

	@Override
	public boolean isSellerPaidAmc(final String pPanNumber, final String pFinancialYear) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in isSellerPaidAmc : pPanNumber : %s : pFinancialYear : %s", pPanNumber, pFinancialYear);
		boolean isSellerPaidAmc = false;
		try {
			isSellerPaidAmc = (boolean) this.isRecordPresent(pPanNumber, pFinancialYear , LiteralConstants.SUCCESS).get(LiteralConstants.RESULT);
		} catch (SystemException e) {
			LOGGER.fatal("Exception in isSellerPaidAmc : ", e);
			throw new SystemException("101","Exception in isSellerPaidAmc : " + e.getMessage());
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving isSellerPaidAmc : isSellerPaidAmc : %s", isSellerPaidAmc);
		return isSellerPaidAmc;
	}
	
	private Map<String, Object> isRecordPresent(final String pPanNumber, final String pFinancialYear, final String pStatus) throws SystemException {
		final Map<String, Object> lResult = new HashMap<>();
		lResult.put(LiteralConstants.RESULT, false);
		final String lAmcDetailsQuery = QueryHelper.getQueryByName("select_contract_number_challan_number_for_amc");
		final List<String> lQueryParams = new ArrayList<>();
		lQueryParams.add(pPanNumber);
		lQueryParams.add(pFinancialYear);
		lQueryParams.add("Y");
		lQueryParams.add(pStatus);
		final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		final List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lAmcDetailsQuery, lQueryParams);
		if (lDataList != null && StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null) {
			if(lDataList.get(0).get(LiteralConstants.CONTRACT_NUMBER) != null) {
				lResult.put(LiteralConstants.CONTRACT_NUMBER, lDataList.get(0).get(LiteralConstants.CONTRACT_NUMBER));
			}
			if(lDataList.get(0).get(LiteralConstants.CHALLAN_NUMBER) != null) {
				lResult.put(LiteralConstants.CHALLAN_NUMBER, lDataList.get(0).get(LiteralConstants.CHALLAN_NUMBER));
			}
			lResult.put(LiteralConstants.RESULT,true);			
		}
		return lResult;
	}
	
	@Override
	public Map<String, Object> isSellerAmcPending(final String pPanNumber, final String pFinancialYear) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in isSellerAmcPending : pPanNumber : %s : pFinancialYear : %s", pPanNumber, pFinancialYear);
		Map<String, Object>  isSellerAmcPendingDetails = new HashMap<>();
		isSellerAmcPendingDetails.put(LiteralConstants.RESULT, false);
		try {
			isSellerAmcPendingDetails = this.isRecordPresent(pPanNumber, pFinancialYear, "Pending");
		} catch (SystemException e) {
			LOGGER.fatal("Exception in isSellerAmcPending : ", e);
			throw new SystemException("101","Exception in isSellerAmcPending : " + e.getMessage());
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving isSellerAmcPending : isSellerAmcPendingDetails : %s", isSellerAmcPendingDetails);
		return isSellerAmcPendingDetails;
	}

	@Override
	public String getOrderTotalForCurrentFinancialYear(final String pPanNumber, final String pAmcFy) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getOrderTotalForCurrentFinancialYear : pPanNumber : %s : pAmcFy : %s", pPanNumber, pAmcFy);
		final String lTotalValueQuery = QueryHelper.getQueryByName("select_order_total_for_currentFinancialYear");
		final List<String> lQueryParams = new ArrayList<>();
		lQueryParams.add(pPanNumber);
		lQueryParams.add(pAmcFy);
		lQueryParams.add("Y");
		String lTotalAmount = WorkflowConstants.GEM_ZERO;
		try {
			final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			final List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lTotalValueQuery, lQueryParams);
			if (lDataList != null && StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null
					&& lDataList.get(0).get("totalAmount") != null) {
				lTotalAmount = lDataList.get(0).get("totalAmount").toString();
			}
		} catch (SystemException e) {
			LOGGER.fatal("Exception in getOrderTotalForCurrentFinancialYear : ", e);
			throw new SystemException("101","Exception in getOrderTotalForCurrentFinancialYear : "+ e.getMessage());
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving getOrderTotalForCurrentFinancialYear : lTotalAmount : %s", lTotalAmount);
		return lTotalAmount;
	}

	@Override
	public JSONObject createSellerAmcDetails(final SellerAmcDetails pSellerAmcDetails) throws JSONException, SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in createSellerAmcDetails : pSellerAmcDetails : %s", pSellerAmcDetails);
		final JSONObject lResponse = new JSONObject();
		try {
			final String lSellerAmcLedgerQuery = QueryHelper.getQueryByName("insert_ot_seller_amc_details");
			final List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(pSellerAmcDetails.getOrgId());
			lQueryParams.add(pSellerAmcDetails.getPaymentId());
			lQueryParams.add(pSellerAmcDetails.getTransactionStatus());
			lQueryParams.add(pSellerAmcDetails.getAmcFinancialYear());
			lQueryParams.add(pSellerAmcDetails.getIsActive());
			lQueryParams.add(pSellerAmcDetails.getPanNumber());

			final LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
			final int lResult = lMDataAccessObject.executeUpdate(lSellerAmcLedgerQuery, lQueryParams);
			
			if(lResult == 0) {
				throw new SystemException("101","Exception while creating amc details");
			}
			
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(LiteralConstants.RECORD_COUNT, lResult);
			
		} catch (SystemException | SQLException e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error occured " + e.getMessage());
			LOGGER.fatal("Exception in createSellerAmcDetails : ", e);
			throw new SystemException("Exception while creating amc detail: ", e.getMessage());
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving createSellerAmcDetails : lResponse : %s", lResponse);
		return lResponse;
	}

	@Override
	public JSONObject updateSellerAmcDetails(final SellerAmcDetails pSellerAmcDetails) throws SystemException, JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateSellerAmcDetails : pSellerAmcDetails : %s", pSellerAmcDetails);
		final JSONObject lResponse = new JSONObject();
		try {
			final String lSellerAmcLedgerQuery = QueryHelper.getQueryByName("update_ot_seller_amc_details");
			final List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(pSellerAmcDetails.getIsActive());
			lQueryParams.add(pSellerAmcDetails.getTransactionStatus());
			lQueryParams.add(pSellerAmcDetails.getPanNumber());
			lQueryParams.add(pSellerAmcDetails.getPaymentId());

			final LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
			final int lResult = lMDataAccessObject.executeUpdate(lSellerAmcLedgerQuery, lQueryParams);
			if(lResult == 0) {
				throw new SystemException("101","Exception while updating amc details");
			}
			
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(LiteralConstants.RECORD_COUNT, lResult);
			
		} catch (SystemException | SQLException e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error occured " + e.getMessage());
			LOGGER.fatal("Exception in updateSellerAmcDetails : ", e);
			throw new SystemException("Error occured updateSellerAmcDetails" ,e.getMessage());
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving updateSellerAmcDetails : lResponse : %s", lResponse);
		return lResponse;
	}

	@Override
	public JSONObject createSellerAmcLedgerMaster(final SellerAmcLedgerMaster pSellerAmcLedgerMaster) throws JSONException, SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in createSellerAmcLedgerMaster : pSellerAmcLedgerMaster : %s", pSellerAmcLedgerMaster);
		final JSONObject lResponse = new JSONObject();
		try {
			final String lSellerAmcLedgerQuery = QueryHelper.getQueryByName("insert_ot_seller_amc_ledger_master");
			final List<Object> lQueryParams = new ArrayList<>();
			lQueryParams.add(pSellerAmcLedgerMaster.getOrgId());
			lQueryParams.add(pSellerAmcLedgerMaster.getContractNumber());
			lQueryParams.add(pSellerAmcLedgerMaster.getTotalValue());
			lQueryParams.add(pSellerAmcLedgerMaster.getAmcFinancialYear());
			lQueryParams.add(pSellerAmcLedgerMaster.getIsActive());
			lQueryParams.add(pSellerAmcLedgerMaster.getPanNumber());

			final LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
			final int lResult = lMDataAccessObject.executeUpdate(lSellerAmcLedgerQuery, lQueryParams);
			if(lResult == 0) {
				throw new SystemException("101","Error while creating seller amc ledger");
			}
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(LiteralConstants.RECORD_COUNT, lResult);
		} catch (SystemException | SQLException e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error occured " + e.getMessage());
			LOGGER.fatal("Exception in createSellerAmcLedgerMaster : ", e);
			throw new SystemException("Exception while creating amc ledger detail: ", e.getMessage());
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving createSellerAmcLedgerMaster : lResponse : %s", lResponse);
		return lResponse;
	}

	@Override
	public JSONObject updateSellerAmcLedgerMaster(final SellerAmcLedgerMaster pSellerAmcLedgerMaster) throws JSONException, SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateSellerAmcLedgerMaster : pSellerAmcLedgerMaster : %s", pSellerAmcLedgerMaster);
		final JSONObject lResponse = new JSONObject();
		try {
			final String lSellerAmcLedgerCountQuery = QueryHelper.getQueryByName("select_ot_seller_amc_ledger_master_count");
			final List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(pSellerAmcLedgerMaster.getContractNumber());
			final LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
			final List<HashMap<String, Object>> lDataList = lMDataAccessObject.fetchValues(lSellerAmcLedgerCountQuery, lQueryParams);
			if(StringUtils.isNotEmpty(lDataList) && Integer.valueOf(lDataList.get(0).get("recordCount").toString()) != 0) {
					final String lSellerAmcLedgerQuery = QueryHelper.getQueryByName("update_ot_seller_amc_ledger_master");
					lQueryParams.clear();
					lQueryParams.add(pSellerAmcLedgerMaster.getIsActive());
					lQueryParams.add(pSellerAmcLedgerMaster.getContractNumber());
					final int lResult = lMDataAccessObject.executeUpdate(lSellerAmcLedgerQuery, lQueryParams);
					if(lResult == 0) {
						throw new SystemException("Error occured updateSellerAmcLedgerMaster" ,"Unable to update");
					}
					lResponse.put(LiteralConstants.RECORD_COUNT, lResult);
				}	
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			
		} catch (SystemException | SQLException e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error occured " + e.getMessage());
			LOGGER.fatal("Exception in updateSellerAmcLedgerMaster : ", e);
			throw new SystemException("Error occured updateSellerAmcLedgerMaster" ,e.getMessage());
		}
		
		LoggerUtility.printDebugLog(LOGGER, "Leaving updateSellerAmcLedgerMaster : lResponse : %s", lResponse);
		return lResponse;
	}

	@Override
	public boolean isExemptedFromTc(final Order pOrder) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in isExemptedFromTc : pOrder : %s", pOrder);
		boolean isExemptedFromTc = false;
		final String[] lTcExemptedCategories = ConfigReader.getProperty("tcExemptedCategories").split(",");
		for (final OrderItem lOrderItem : pOrder.getOrder_items()) {
			for(final String lExemptedCatg : lTcExemptedCategories) {
				if (lOrderItem.getProductCategoryId() != null
						&& lOrderItem.getProductCategoryId().equalsIgnoreCase(lExemptedCatg)) {
					isExemptedFromTc = true;
					break;
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving isExemptedFromTc :  %s", isExemptedFromTc);
		return isExemptedFromTc;
	}

	@Override
	public JSONObject getAmcAndTransactionChargeDetails(final Map<String, Object> pRequestMap) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getAmcAndTransactionChargeDetails : pRequestMap : %s", pRequestMap);
		final JSONObject lResponse = new JSONObject();
		final boolean lIsAmcRequired = (boolean) pRequestMap.get("isAmcRequired");
		final boolean lIsTcRequired = (boolean) pRequestMap.get("isTcRequired");
		final String lOfferingType = pRequestMap.get("offeringType").toString();
		final String lRuleType = pRequestMap.get("ruleType").toString();
		final String lFinancialYear = pRequestMap.containsKey("financial_year") ? pRequestMap.get("financial_year").toString() : null;
		BigDecimal lAmcAmount;
		BigDecimal lTransactionChargeAmount;
		lAmcAmount = lTransactionChargeAmount = new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2, BigDecimal.ROUND_HALF_EVEN);
		try {
			final JSONArray lSlabWiseTransactionDetails = new JSONArray();
			final List<HashMap<String, Object>> lTransactionChargeRules = getTransactionChargeRules(lOfferingType, lRuleType, lFinancialYear);
			JSONArray lTransactionCharges = new JSONArray();
			JSONObject lAmcDetails = new JSONObject();
			JSONObject lSellerAmcTransactionDetails = new JSONObject();
			if (lIsAmcRequired) {
				lAmcAmount = new BigDecimal(pRequestMap.get("amcAmount").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				lAmcDetails = constructTransactionObject(lTransactionChargeRules.get(0), lAmcAmount, BigDecimal.ZERO,
						lAmcAmount, lIsAmcRequired);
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

			final JSONObject lOrderWiseTransactionDetails = new JSONObject();
			if (lIsTcRequired) {
				final JSONObject lTc = lTransactionCharges.getJSONObject(0);
				final JSONObject lOrderTransactionDetails = new JSONObject();
				lOrderTransactionDetails.put(LiteralConstants.PERCENTAGE_CESS, lTc.opt(LiteralConstants.PERCENTAGE_CESS));
				lOrderTransactionDetails.put(LiteralConstants.PERCENTAGE_CSGT, lTc.opt(LiteralConstants.PERCENTAGE_CSGT));
				lOrderTransactionDetails.put(LiteralConstants.PERCENTAGE_IGST, lTc.opt(LiteralConstants.PERCENTAGE_IGST));
				lOrderTransactionDetails.put(LiteralConstants.PERCENTAGE_SGST, lTc.opt(LiteralConstants.PERCENTAGE_SGST));
				lOrderTransactionDetails.put(LiteralConstants.PERCENTAGE_CHARGE, lTc.opt(LiteralConstants.PERCENTAGE_CHARGE));
				lOrderTransactionDetails.put("MIN_AMOUNT", BigDecimal.ZERO);
				lOrderTransactionDetails.put("MAX_AMOUNT", lTransactionChargeAmount);
				
				BigDecimal lSgst = ((BigDecimal) lTc.get(LiteralConstants.TRANSACTION_SGST)).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lCgst = ((BigDecimal) lTc.get(LiteralConstants.TRANSACTION_CGST)).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lCess = ((BigDecimal) lTc.get(LiteralConstants.TRANSACTION_CESS)).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lIgst = ((BigDecimal) lTc.get(LiteralConstants.TRANSACTION_IGST)).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lTransactionCharge = ((BigDecimal) lTc.get("TRANSACTION_CHARGE")).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lTotalTc = ((BigDecimal) lTc.get(LiteralConstants.TOTAL_TRANSACTION_CHARGE)).setScale(2, BigDecimal.ROUND_HALF_EVEN);

				for (int i = 1; i < lTransactionCharges.length(); i++) {
					lSgst = lSgst.add((BigDecimal) lTransactionCharges.getJSONObject(i).get(LiteralConstants.TRANSACTION_SGST)).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lCgst = lCgst.add((BigDecimal) lTransactionCharges.getJSONObject(i).get(LiteralConstants.TRANSACTION_CGST)).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lCess = lCess.add((BigDecimal) lTransactionCharges.getJSONObject(i).get(LiteralConstants.TRANSACTION_CESS)).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lIgst = lIgst.add((BigDecimal) lTransactionCharges.getJSONObject(i).get(LiteralConstants.TRANSACTION_IGST)).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lTransactionCharge = lTransactionCharge
							.add((BigDecimal) lTransactionCharges.getJSONObject(i).get("TRANSACTION_CHARGE")).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lTotalTc = lTotalTc
							.add((BigDecimal) lTransactionCharges.getJSONObject(i).get(LiteralConstants.TOTAL_TRANSACTION_CHARGE)).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				}

				lOrderTransactionDetails.put(LiteralConstants.TRANSACTION_SGST, lSgst);
				lOrderTransactionDetails.put(LiteralConstants.TRANSACTION_CGST, lCgst);
				lOrderTransactionDetails.put(LiteralConstants.TRANSACTION_CESS, lCess);
				lOrderTransactionDetails.put(LiteralConstants.TRANSACTION_IGST, lIgst);
				lOrderTransactionDetails.put("TRANSACTION_CHARGE", lTransactionCharge);
				lOrderTransactionDetails.put(LiteralConstants.TOTAL_TRANSACTION_CHARGE, lTotalTc);

				JSONObject lNetTransactionDetails = lIsAmcRequired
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
		} catch (SystemException e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Exception while calculating transaction charges");
			LOGGER.fatal("Exception in getAmcAndTransactionChargeDetails : ", e);
		}
		
		LoggerUtility.printDebugLog(LOGGER, "Leaving getAmcAndTransactionChargeDetails : lResponse : %s", lResponse);

		return lResponse;
	}

	private JSONObject getNetTransactionDetails(final JSONObject pTransactionDetails, final JSONObject pAmcDetails)
			throws JSONException {
		final JSONObject lNetTransactionDetails = new JSONObject();
		lNetTransactionDetails.put(LiteralConstants.PERCENTAGE_CESS, pTransactionDetails.opt(LiteralConstants.PERCENTAGE_CESS));
		lNetTransactionDetails.put(LiteralConstants.PERCENTAGE_CSGT, pTransactionDetails.opt(LiteralConstants.PERCENTAGE_CSGT));
		lNetTransactionDetails.put(LiteralConstants.PERCENTAGE_IGST, pTransactionDetails.opt(LiteralConstants.PERCENTAGE_IGST));
		lNetTransactionDetails.put(LiteralConstants.PERCENTAGE_SGST, pTransactionDetails.opt(LiteralConstants.PERCENTAGE_SGST));
		lNetTransactionDetails.put(LiteralConstants.PERCENTAGE_CHARGE, pTransactionDetails.opt(LiteralConstants.PERCENTAGE_CHARGE));

		lNetTransactionDetails.put("MIN_AMOUNT", BigDecimal.ZERO);

		final BigDecimal lSgst = ((BigDecimal) pTransactionDetails.get(LiteralConstants.TRANSACTION_SGST))
				.add((BigDecimal) pAmcDetails.get(LiteralConstants.TRANSACTION_SGST));
		final BigDecimal lCgst = ((BigDecimal) pTransactionDetails.get(LiteralConstants.TRANSACTION_CGST))
				.add((BigDecimal) pAmcDetails.get(LiteralConstants.TRANSACTION_CGST));
		final BigDecimal lCess = ((BigDecimal) pTransactionDetails.get(LiteralConstants.TRANSACTION_CESS))
				.add((BigDecimal) pAmcDetails.get(LiteralConstants.TRANSACTION_CESS));
		final BigDecimal lIgst = ((BigDecimal) pTransactionDetails.get(LiteralConstants.TRANSACTION_IGST))
				.add((BigDecimal) pAmcDetails.get(LiteralConstants.TRANSACTION_IGST));
		final BigDecimal lTransactionCharge = ((BigDecimal) pTransactionDetails.get("TRANSACTION_CHARGE"))
				.add((BigDecimal) pAmcDetails.get("TRANSACTION_CHARGE"));
		final BigDecimal lTotalTc = ((BigDecimal) pTransactionDetails.get(LiteralConstants.TOTAL_TRANSACTION_CHARGE))
				.add((BigDecimal) pAmcDetails.get(LiteralConstants.TOTAL_TRANSACTION_CHARGE));

		lNetTransactionDetails.put(LiteralConstants.TRANSACTION_SGST, lSgst);
		lNetTransactionDetails.put(LiteralConstants.TRANSACTION_CGST, lCgst);
		lNetTransactionDetails.put(LiteralConstants.TRANSACTION_CESS, lCess);
		lNetTransactionDetails.put(LiteralConstants.TRANSACTION_IGST, lIgst);
		lNetTransactionDetails.put("TRANSACTION_CHARGE", lTransactionCharge);
		lNetTransactionDetails.put(LiteralConstants.TOTAL_TRANSACTION_CHARGE, lTotalTc);

		return lNetTransactionDetails;
	}

	private List<HashMap<String, Object>> getTransactionChargeRules(final String pOfferingType, final String pRuleType, final String pFinancialYear) throws SystemException {
		final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		final StringBuilder lPercentageQuery = new StringBuilder("SELECT RULE_ID,MIN_AMOUNT,MAX_AMOUNT,TRANSACTION_CHARGES_PERCENTAGE,CGST,SGST,IGST,CESS,OFFERING_TYPE FROM ORDER_PAYMENT_TRANSACTION_CHARGES_RULE WHERE OFFERING_TYPE = ? AND RULE_TYPE = ? AND IS_NEW_RULE = ?");
		final List<String> lQueryParam = new ArrayList<>();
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

	private JSONArray getTrasactionCharges(final BigDecimal pAmount, final String pOfferingType, final String pRuleType,
			final List<HashMap<String, Object>> pTransactionChargeRules) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getTrasactionCharges : pAmount : %s : pOfferingType : %s : pRuleType :%s", pAmount, pOfferingType, pRuleType);
		BigDecimal lBalanceAmount = pAmount;
		BigDecimal lTotalTransactionCharge = BigDecimal.ZERO;
		final JSONArray lTransactionChargeDetails = new JSONArray();

		BigDecimal lMinAmount = BigDecimal.ZERO;
		BigDecimal lMaxAmount = BigDecimal.ZERO;
		BigDecimal lDifference = BigDecimal.ZERO;
		String lTransactionCharge = "";
		for(final HashMap<String, Object> lResultRow: pTransactionChargeRules) {
			lMinAmount = new BigDecimal(lResultRow.get("MIN_AMOUNT").toString());
			lMaxAmount = new BigDecimal(lResultRow.get("MAX_AMOUNT").toString());
			if ((lMinAmount.compareTo(pAmount) < 0 || lMinAmount.compareTo(pAmount) == 0)
					&& (lMaxAmount.compareTo(pAmount) > 0 || lMaxAmount.compareTo(pAmount) == 0)) {
				final JSONObject lTransactionJson = constructTransactionObject(lResultRow, lBalanceAmount, lMinAmount,
						pAmount, false);
				lTransactionChargeDetails.put(lTransactionJson);
				lBalanceAmount = lBalanceAmount.subtract(pAmount).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				lTransactionCharge = lTransactionJson.get(LiteralConstants.TOTAL_TRANSACTION_CHARGE).toString();
				lTotalTransactionCharge = lTotalTransactionCharge.add(new BigDecimal(lTransactionCharge)).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				break;
			} else {
				lDifference = lMaxAmount.subtract(lMinAmount).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				final JSONObject lTransactionJson = constructTransactionObject(lResultRow, lDifference, lMinAmount,
						lMaxAmount, false);
				lTransactionChargeDetails.put(lTransactionJson);
				lBalanceAmount = lBalanceAmount.subtract(lDifference).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				lTransactionCharge = lTransactionJson.get(LiteralConstants.TOTAL_TRANSACTION_CHARGE).toString();
				lTotalTransactionCharge = lTotalTransactionCharge.add(new BigDecimal(lTransactionCharge)).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving getTrasactionCharges : lTransactionChargeDetails : %s", lTransactionChargeDetails);

		return lTransactionChargeDetails;
	}

	private JSONObject constructTransactionObject(final Map<String, Object> pResultRow, final BigDecimal pBalanceAmount,
			final BigDecimal pMinAmount, final BigDecimal pMaxAmount, boolean isAmcApplicable) throws JSONException {
		BigDecimal lRoundOffdiff = null;
		BigDecimal lPercentageCharge = new BigDecimal(pResultRow.get("TRANSACTION_CHARGES_PERCENTAGE").toString());
		if(isAmcApplicable) {
			lPercentageCharge = new BigDecimal(ConfigReader.getProperty("AMC_CHARGES_PERCENTAGE"));
		}
		 BigDecimal lTransactionCharge = pBalanceAmount.multiply(lPercentageCharge).setScale(2,
				BigDecimal.ROUND_HALF_EVEN);
		
		final BigDecimal lPercentageCGST = new BigDecimal(pResultRow.get("CGST").toString());
		final BigDecimal lPercentageSGST = new BigDecimal(pResultRow.get("SGST").toString());
		final BigDecimal lPercentageIGST = new BigDecimal(pResultRow.get("IGST").toString());
		final BigDecimal lPercentageCESS = new BigDecimal(pResultRow.get("CESS").toString());
		final BigDecimal lCGST = lTransactionCharge.multiply(lPercentageCGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
		final BigDecimal lSGST = lTransactionCharge.multiply(lPercentageSGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
		final BigDecimal lIGST = lTransactionCharge.multiply(lPercentageIGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
		final BigDecimal lCESS = lTransactionCharge.multiply(lPercentageCESS).setScale(2, BigDecimal.ROUND_HALF_EVEN);
		BigDecimal lNetTransactionCharge = lTransactionCharge.add(lCGST).add(lSGST).add(lIGST).add(lCESS).setScale(2,
				BigDecimal.ROUND_HALF_EVEN);
		
		
		if(lNetTransactionCharge.compareTo(BigDecimal.ONE) < 0 && lNetTransactionCharge.compareTo(BigDecimal.ZERO) != 0)  {
			lRoundOffdiff = BigDecimal.ONE.setScale(2, BigDecimal.ROUND_HALF_EVEN).subtract(lNetTransactionCharge);
			lNetTransactionCharge = BigDecimal.ONE.setScale(2, BigDecimal.ROUND_HALF_EVEN);
		}


		final JSONObject lResponse = new JSONObject();
		lResponse.put(LiteralConstants.PERCENTAGE_CHARGE, lPercentageCharge);
		lResponse.put(LiteralConstants.PERCENTAGE_CSGT, lPercentageCGST);
		lResponse.put(LiteralConstants.PERCENTAGE_SGST, lPercentageSGST);
		lResponse.put(LiteralConstants.PERCENTAGE_IGST, lPercentageIGST);
		lResponse.put(LiteralConstants.PERCENTAGE_CESS, lPercentageCESS);
		lResponse.put("TRANSACTION_CHARGE", lTransactionCharge);
		lResponse.put("ROUNDOFF_DiFF", lRoundOffdiff);

		lResponse.put(LiteralConstants.TOTAL_TRANSACTION_CHARGE, lNetTransactionCharge);
		//GEMMISC-2962 ends
		lResponse.put(LiteralConstants.TRANSACTION_CGST, lCGST);
		lResponse.put(LiteralConstants.TRANSACTION_SGST, lSGST);
		lResponse.put(LiteralConstants.TRANSACTION_IGST, lIGST);
		lResponse.put(LiteralConstants.TRANSACTION_CESS, lCESS);
		lResponse.put("MIN_AMOUNT", pMinAmount);
		lResponse.put("MAX_AMOUNT", pMaxAmount);

		return lResponse;
	}

	@Override
	public void sendAmcAndTcNotificationToSeller(final JSONObject pMailDetailJson, final String pPaymentStatus, final String pFinancialYear) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in sendAmcAndTcNotificationToSeller : pMailDetailJson : %s : pPaymentStatus : %s", pMailDetailJson, pPaymentStatus);
		try {
			String lPaymentQuery = "select is_new_payment_structure,is_amc_applicable,is_tc_applicable,tc_details from order_payment_transaction where PAYMENT_ID = ?";
			final List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(pMailDetailJson.getString("gem_reference_number"));
			final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			final List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lPaymentQuery, lQueryParams);
			if (StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null) {
				final HashMap<String, Object> lDataMap = lDataList.get(0);
				final String lIsNewPaymentStructure = lDataMap.get("is_new_payment_structure").toString();
				final String lIsAmcApplicable = lDataMap.get("is_amc_applicable").toString();
				final String lIsTcApplicable = lDataMap.get("is_tc_applicable").toString();
				if (!StringUtils.isNotBlank(pMailDetailJson.getString("payment_date")))
					pMailDetailJson.put("payment_date", StringUtils.getDateAsString(new Date(), "dd-MM-YYYY"));
				if ("N".equalsIgnoreCase(lIsNewPaymentStructure)) {
					MailNotificationUtility.paymentStatusNotification(pMailDetailJson, pPaymentStatus,
							"Order-TransactionCharge-Payment");
				} else if ("Y".equalsIgnoreCase(lIsNewPaymentStructure)) {
					final JSONObject lTcDetailsJson = new JSONObject(lDataMap.get("tc_details").toString());
					if ("Y".equalsIgnoreCase(lIsAmcApplicable)) {
						pMailDetailJson.put("amount_in_inr",
								lTcDetailsJson.getJSONObject("seller_amc_transaction_details")
										.get(LiteralConstants.TOTAL_TRANSACTION_CHARGE).toString());
						pMailDetailJson.put("amcFY", pFinancialYear);
						MailNotificationUtility.amcPaymentStatusNotification(pMailDetailJson, pPaymentStatus,
								"Order-AMC-Payment");
					}
					if ("Y".equalsIgnoreCase(lIsTcApplicable)) {
						pMailDetailJson.put("amount_in_inr", lTcDetailsJson.getJSONObject("order_transaction_details")
								.get(LiteralConstants.TOTAL_TRANSACTION_CHARGE).toString());
						MailNotificationUtility.paymentStatusNotification(pMailDetailJson, pPaymentStatus,
								"Order-TransactionCharge-Payment");
					}
				}
			}
		} catch (JSONException | SystemException e) {
			LOGGER.fatal("Exception in sendAmcAndTcNotificationToSeller : ", e);
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving sendAmcAndTcNotificationToSeller : ");
		}
	}
	
	
	@Override
	public SellerTdsLedgerMaster sellerTdsLedgerMaster(final String pOrgId, final String pReferenceNumber, final BigDecimal pBaseAmount,
			final String pPanNumber, final boolean pPerformInsertion, final String pPaymentId, final String pFinancialYear, final boolean pIsEpbgTransaction) throws SystemException, JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in sellerTdsLedgerMaster : pOrgId : %s  : pReferenceNumber : %s  : pBaseAmount : %s : pPanNumber : %s",  pOrgId, pReferenceNumber, pBaseAmount, pPanNumber);
		final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		final BigDecimal lTdsThresholdLimit = new BigDecimal(ConfigReader.getProperty("TDS_THRESHOLD_LIMIT")).setScale(2,
				BigDecimal.ROUND_HALF_EVEN);
		final BigDecimal lTdsPercentage = new BigDecimal(ConfigReader.getProperty("TDS_PERCENTAGE")).setScale(2,
				BigDecimal.ROUND_HALF_EVEN);
		final BigDecimal lZeroDecimal = new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2, BigDecimal.ROUND_HALF_EVEN);

		final SellerTdsLedgerMasterBuilder lSellerTdsLedgerMasterBuilder = SellerTdsLedgerMaster.builder().orgId(pOrgId)
				.panNumber(pPanNumber).referenceNumber(pReferenceNumber).baseTransactionAmount(pBaseAmount)
				.tdsFinancialYear(pFinancialYear).transactionStatus(WorkflowConstants.TDS_PAYMENT_STATUS_PENDING)
				.isActive("1");

		try {
			IOrderService lOrderService = new OrderServiceImpl();
			OrderServiceHelperImpl lOrderServiceHelperImpl = new OrderServiceHelperImpl();
			Order lOrder = lOrderService.getOrder(pReferenceNumber);
			final RevenueServiceImpl lRevenueServiceImpl = new RevenueServiceImpl();
			Boolean isTDSThresholdreached = lRevenueServiceImpl.isTDSThresholdreached(lOrder.getPanNumber(), pFinancialYear);
			JSONObject einvoiceAdditionalDetails = lOrderServiceHelperImpl.getEinvoiceAdditionalDetails(pReferenceNumber);
			Boolean isTdsLimitReached = false;
			if(einvoiceAdditionalDetails.has("is_tds_considered")) {
				isTdsLimitReached = einvoiceAdditionalDetails.optBoolean("is_tds_considered", false);
			}
			
			final SellerTdsDetails lSellerTdsDetails = this.isTdsLimitReached(pOrgId, pFinancialYear, lmDataAccessObject,
					pPanNumber);
			
			SellerTdsDetails lTdsDetails = null;
			
			//start changes for GEMMISC-2905
			BigDecimal lAccumulatedTCAmount = new BigDecimal(WorkflowConstants.GEM_ZERO);
			JSONObject isTdsConsideredFalseEinvoiceAdditionalDetails = lOrderServiceHelperImpl.getEinvoiceAdditionalDetailsByPanNumber(lOrder.getPanNumber(), pFinancialYear);
			Boolean isTdsConsideredTrueReached = lRevenueServiceImpl.isTDSThresholdreached(lOrder.getPanNumber(), pFinancialYear);
			
			if(isTdsConsideredFalseEinvoiceAdditionalDetails.has("is_tds_considered") && !isTdsConsideredTrueReached ) {
				lAccumulatedTCAmount = new BigDecimal(isTdsConsideredFalseEinvoiceAdditionalDetails.optString("tc_accumulation", "0.00"));
				if(!pPerformInsertion) {
					lAccumulatedTCAmount = lAccumulatedTCAmount.add(pBaseAmount).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				} else {
					lAccumulatedTCAmount = new BigDecimal(einvoiceAdditionalDetails.optString("tc_accumulation", "0.00"));
				}
				
				lSellerTdsLedgerMasterBuilder.isThresholdTransaction("1")
				.accumulatedTransactionCharge(lAccumulatedTCAmount.setScale(2, BigDecimal.ROUND_HALF_EVEN));
				
				if (lAccumulatedTCAmount.compareTo(lTdsThresholdLimit) == 0
						|| lAccumulatedTCAmount.compareTo(lTdsThresholdLimit) > 0) {
					
					lSellerTdsLedgerMasterBuilder.isTdsApplicable("1")
					.tdsAmount(lAccumulatedTCAmount.multiply(lTdsPercentage).setScale(2, BigDecimal.ROUND_HALF_EVEN));

					lTdsDetails = SellerTdsDetails.builder().orgId(pOrgId).panNumber(pPanNumber)
					.currentAccumulatedTransactionCharge(lAccumulatedTCAmount)
					.lastAccumulatedTransactionCharge(lAccumulatedTCAmount).isThresholdPassed("1")
					.isActive("1").tdsFinancialYear(pFinancialYear).build();
					
				}else {
					lSellerTdsLedgerMasterBuilder.isTdsApplicable("0").tdsAmount(lZeroDecimal);
				}
			} else if (isTdsConsideredFalseEinvoiceAdditionalDetails.has("is_tds_considered") && isTdsConsideredTrueReached){
				
				if(!pPerformInsertion) {
					lSellerTdsLedgerMasterBuilder.isTdsApplicable("1")
					.accumulatedTransactionCharge(pBaseAmount.setScale(2, BigDecimal.ROUND_HALF_EVEN))
					.tdsAmount(pBaseAmount.multiply(lTdsPercentage).setScale(2, BigDecimal.ROUND_HALF_EVEN))
					.isThresholdTransaction("0");
				} else {
					lAccumulatedTCAmount = new BigDecimal(einvoiceAdditionalDetails.optString("tc_accumulation", "0.00"));
					Boolean isTDSApplicable = new Boolean (einvoiceAdditionalDetails.getBoolean("is_tds_considered")) ;
					Boolean is_tds_threshold_passed = new Boolean (einvoiceAdditionalDetails.getBoolean("is_tds_threshold_passed")) ;
					
					lSellerTdsLedgerMasterBuilder.accumulatedTransactionCharge(lAccumulatedTCAmount.setScale(2, BigDecimal.ROUND_HALF_EVEN));
					
					if(!isTDSApplicable) {
						lSellerTdsLedgerMasterBuilder.isTdsApplicable("0").isThresholdTransaction("1").tdsAmount(lZeroDecimal);
						
					} else if(isTDSApplicable) {
						lSellerTdsLedgerMasterBuilder.isTdsApplicable("1").isThresholdTransaction("0").tdsAmount(lZeroDecimal)
													 .tdsAmount(lAccumulatedTCAmount.multiply(lTdsPercentage).setScale(2, BigDecimal.ROUND_HALF_EVEN));
						if(is_tds_threshold_passed){
							lSellerTdsLedgerMasterBuilder.isThresholdTransaction("1");
							
							lTdsDetails = SellerTdsDetails.builder().orgId(pOrgId).panNumber(pPanNumber)
									.currentAccumulatedTransactionCharge(lAccumulatedTCAmount)
									.lastAccumulatedTransactionCharge(lAccumulatedTCAmount).isThresholdPassed("1")
									.isActive("1").tdsFinancialYear(pFinancialYear).build();
							
						}						
					}					
				}
				
				lSellerTdsLedgerMasterBuilder.isTdsApplicable("1")
				.accumulatedTransactionCharge(pBaseAmount.setScale(2, BigDecimal.ROUND_HALF_EVEN))
				.tdsAmount(pBaseAmount.multiply(lTdsPercentage).setScale(2, BigDecimal.ROUND_HALF_EVEN))
				.isThresholdTransaction("0");
			} else 
			
			//END changes for GEMMISC-2905
			
			
			if (!(boolean)lSellerTdsDetails.getIsTdsLimitReached() && 
					(einvoiceAdditionalDetails.has("is_tds_threshold_passed") || !isTdsConsideredTrueReached)) {
				
				BigDecimal lAccumulatedAmount = this.getAccumulatedAmount(lmDataAccessObject, pPanNumber,
						pFinancialYear, WorkflowConstants.TDS_PAYMENT_STATUS_PENDING,
						WorkflowConstants.TDS_PAYMENT_STATUS_SUCCESS, "1");
				lAccumulatedAmount = lAccumulatedAmount.add(pBaseAmount).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				
				if(pPerformInsertion) {
					lAccumulatedAmount = new BigDecimal(einvoiceAdditionalDetails.optString("tc_accumulation", "0.00"));
					
				} 
			
				
				
				if (lSellerTdsDetails.getId() == null ) {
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
					final BigDecimal lLastAccumulationAmount = lSellerTdsDetails.getLastAccumulatedTransactionCharge()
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

		} catch (SystemException e) {
			LOGGER.fatal(String.format("Exception in sellerTdsLedgerMaster : %s", e));
			throw new SystemException("Exception in sellerTdsLedgerMaster : ", e);
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving sellerTdsLedgerMaster : pOrgId : %s : pReferenceNumber : %s : pBaseAmount : %s", pOrgId, pReferenceNumber, pBaseAmount);

		return lSellerTdsLedgerMasterBuilder.build();
	}


	
	private boolean updateCurrentAndLastAccumulatedAmount(final String pPanNumber, final String pFinancialYear, final SellerTdsDetails pSellerTdsDetails, final LMDataAccessObject pLMDataAccessObject) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering updateCurrentAndLastAccumulatedAmount : pPanNumber : %s  : pFinancialYear : %s  : pSellerTdsDetails : %s",  pPanNumber, pFinancialYear, pSellerTdsDetails);
		try {
			final String sellerTdsDetailsForUpdate = QueryHelper.getQueryByName("select_ot_seller_tds_details_for_update");
			final List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(pPanNumber);
			lQueryParams.add(pFinancialYear);
			lQueryParams.add("1");
			pLMDataAccessObject.fetchValues(sellerTdsDetailsForUpdate, lQueryParams);

			return this.updateSellerTdsDetails(pSellerTdsDetails, pLMDataAccessObject);

		} catch (SystemException e) {
			throw new SystemException("Exception while updating current accumulated amount", e);
		}
	}

	BigDecimal getAccumulatedAmount(final LMDataAccessObject pLMDataAccessObject, final String pPanNumber,
			final String pFinancialYear, final String pPaymentStatusPending, final String pPaymentStatusSuccess, final String pActiveStatus) throws SystemException {
		final String lAccumulatedSellerTdsLedgerQuery = QueryHelper
				.getQueryByName("select_accumulated_tc_ot_seller_tds_ledger_master");
		final List<Object> lQueryParams = new ArrayList<>();
		lQueryParams.add(pPanNumber);
		lQueryParams.add(pFinancialYear);
		lQueryParams.add(pActiveStatus);
		lQueryParams.add(pPaymentStatusPending);
		lQueryParams.add(pPaymentStatusSuccess);
		lQueryParams.add("1");

		List<HashMap<String, Object>> lDataList = pLMDataAccessObject.fetchValues(lAccumulatedSellerTdsLedgerQuery,
				lQueryParams);
		BigDecimal lAccumulatedAmount = new BigDecimal(WorkflowConstants.GEM_ZERO);
		if (StringUtils.isNotEmpty(lDataList)) {
			final HashMap<String, Object> lResultRow = lDataList.get(0);
			if (lResultRow.get("accumulatedTcAmount") != null) {
				final String accumulatedAmount = lResultRow.get("accumulatedTcAmount").toString();
				lAccumulatedAmount = new BigDecimal(accumulatedAmount).setScale(2, BigDecimal.ROUND_HALF_EVEN);
			}
			lDataList = null;
		}
		return lAccumulatedAmount.setScale(2, BigDecimal.ROUND_HALF_EVEN);
	}

	public boolean createSellerTdsLedgerMaster(final SellerTdsLedgerMaster pSellerTdsLedgerMaster,
			final LMDataAccessObject pLMDataAccessObject) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in createSellerTdsLedgerMaster : pSellerTdsLedgerMaster : %s", pSellerTdsLedgerMaster);
		boolean isSellerTdsLedgerMasterCreated = false;

		try {
			final String lSellerTdsLedgerQuery = QueryHelper.getQueryByName("insert_ot_seller_tds_ledger_master");
			final List<Object> lQueryParams = new ArrayList<>();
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

			final int lResult = pLMDataAccessObject.executeUpdate(lSellerTdsLedgerQuery, lQueryParams);
			if(lResult == 0) {
				throw new SystemException("Unable to create seller tds ledger pSellerTdsLedgerMaster: " + pSellerTdsLedgerMaster);
			}
			isSellerTdsLedgerMasterCreated = (lResult != 0);
		} catch (SystemException | SQLException e) {
			LOGGER.fatal("Exception in createSellerTdsLedgerMaster : ", e);
			throw new SystemException("Error while creating seller ledger details", e);
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving createSellerTdsLedgerMaster : isSellerTdsLedgerMasterCreated : %s", isSellerTdsLedgerMasterCreated);
		if (!isSellerTdsLedgerMasterCreated) {
			throw new SystemException("Error while creating seller ledger details");
		}

		return isSellerTdsLedgerMasterCreated;
	}

	SellerTdsDetails isTdsLimitReached(final String pOrgId, final String pFinancialYear,
			final LMDataAccessObject pLMDataAccessObject, final String pPanNumber) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in  isTdsLimitReached: pOrgId : %s :pFinancialYear: %s :pPanNumber: %s", pOrgId, pFinancialYear, pPanNumber);
		final String lSellerTdsDetailsQuery = QueryHelper.getQueryByName("select_ot_seller_tds_details");
		final List<String> lQueryParams = new ArrayList<>();
		lQueryParams.add(pPanNumber);
		lQueryParams.add(pFinancialYear);
		lQueryParams.add("1");
		List<HashMap<String, Object>> lDataList = pLMDataAccessObject.fetchValues(lSellerTdsDetailsQuery, lQueryParams);
		if (StringUtils.isNotEmpty(lDataList)) {
			final HashMap<String, Object> lResultRow = lDataList.get(0);
			if (lResultRow.get("is_threshold_passed") != null
					&& "1".equalsIgnoreCase(lResultRow.get("is_threshold_passed").toString())) {
				final SellerTdsDetailsBuilder lSellerTdsDetailsBuilder = getSellerTdsDetails(lResultRow);
				return lSellerTdsDetailsBuilder.orgId(pOrgId).panNumber(pPanNumber).isTdsLimitReached(true)
						.tdsFinancialYear(pFinancialYear).isActive("1").build();
			} else if (lResultRow.get("is_threshold_passed") != null
					&& "0".equalsIgnoreCase(lResultRow.get("is_threshold_passed").toString())) {
				final SellerTdsDetailsBuilder lSellerTdsDetailsBuilder = getSellerTdsDetails(lResultRow);
				return lSellerTdsDetailsBuilder.orgId(pOrgId).panNumber(pPanNumber).isTdsLimitReached(false)
						.tdsFinancialYear(pFinancialYear).isActive("1").build();
			}
			lDataList = null;
		}

		return SellerTdsDetails.builder().isTdsLimitReached(false).build();
	}

	public boolean createSellerTdsDetail(final SellerTdsDetails pSellerTdsDetails, final LMDataAccessObject pLMDataAccessObject)
			throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in createSellerTdsDetail : pSellerTdsDetails : %s", pSellerTdsDetails);
		boolean isSellerTdsDetailsCreated = false;
		try {
			final String lSellerTdsDetailQuery = QueryHelper.getQueryByName("insert_ot_seller_tds_details");
			final List<Object> lQueryParams = new ArrayList<>();
			lQueryParams.add(pSellerTdsDetails.getOrgId());
			lQueryParams.add(pSellerTdsDetails.getPanNumber());
			lQueryParams.add(pSellerTdsDetails.getCurrentAccumulatedTransactionCharge());
			lQueryParams.add(pSellerTdsDetails.getLastAccumulatedTransactionCharge());
			lQueryParams.add(pSellerTdsDetails.getIsThresholdPassed());
			lQueryParams.add(pSellerTdsDetails.getTdsFinancialYear());
			lQueryParams.add(pSellerTdsDetails.getIsActive());

			final int lResult = pLMDataAccessObject.executeUpdate(lSellerTdsDetailQuery, lQueryParams);
			if(lResult == 0) {
				throw new SystemException("Unable to create seller tds details pSellerTdsDetails: " + pSellerTdsDetails);
			}
			isSellerTdsDetailsCreated = lResult != 0;
		} catch (SystemException | SQLException e) {
			LOGGER.fatal("Exception in createSellerTdsDetail : ", e);
			throw new SystemException("Exception while creating seller tds detail: ", e);
		}
		LoggerUtility.printDebugLog(LOGGER,"Leaving createSellerTdsDetail : isSellerTdsDetailsCreated : %s", isSellerTdsDetailsCreated);
		return isSellerTdsDetailsCreated;
	}

	public boolean updateSellerTdsLedgerMaster(final SellerTdsLedgerMaster pSellerTdsLedgerMaster,
			final LMDataAccessObject pLMDataAccessObject) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateSellerTdsLedgerMaster: pSellerTdsLedgerMaster : %s", pSellerTdsLedgerMaster);
		int lResult = 0;
		try {
			final String lSellerTdsLedgerQuery = QueryHelper.getQueryByName("update_ot_seller_tds_ledger_master");
			final List<String> lQueryParams = new ArrayList<>();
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
				throw new SystemException("Exception while updating seller tds ledger pSellerTdsLedgerMaster: " + pSellerTdsLedgerMaster);
			}
		} catch (SystemException | SQLException e) {
			LOGGER.fatal("Exception in updateSellerTdsLedgerMaster : ", e);
			throw new SystemException("Exception while updating seller tds ledger", e);
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving updateSellerTdsLedgerMaster : lResponse : %s", lResult);
		return lResult != 0;
	}

	public boolean updateSellerTdsDetails(final SellerTdsDetails pSellerTdsDetails, final LMDataAccessObject pLMDataAccessObject)
			throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateSellerTdsDetails : pSellerTdsDetails : %s", pSellerTdsDetails);
		int lResult = 0;
		try {
			final String lSellerTdsLedgerQuery = QueryHelper.getQueryByName("update_ot_seller_tds_details");
			final List<String> lQueryParams = new ArrayList<>();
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
				throw new SystemException(String.format("Exception while updating seller tds details pSellerTdsDetails:  %s", pSellerTdsDetails));
			}
			
		} catch (SystemException | SQLException e) {
			LOGGER.fatal("Exception in updateSellerAmcDetails : ", e);
			throw new SystemException("Exception while updating seller tds details", e);
		}
		
		LoggerUtility.printDebugLog(LOGGER, "Leaving updateSellerAmcDetails : lResult : %s", lResult);
		
		return lResult != 0;
	}

	@Override
	public boolean sellerTdsTransactionStatusHandler(final String pOrgId, final String pReferenceNumber, final String pStatus,
			final String pPaymentId, final String pPanNumber, final String pFinancialYear) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering in  sellerTdsTransactionStatusHandler: pOrgId : %s : pReferenceNumber: %s : pStatus : %s : pPaymentId : %s",
				pOrgId, pReferenceNumber, pStatus, pPaymentId);
		final LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		boolean result = false;
		try {
			final String lSelectTdsLedgerMasterForUpdate = QueryHelper
					.getQueryByName("select_ot_seller_tds_ledger_master_for_update");
			final List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add("1");
			lQueryParams.add(pPaymentId);
			final List<HashMap<String, Object>> lDataList = lMDataAccessObject.fetchValues(lSelectTdsLedgerMasterForUpdate,
					lQueryParams);
			if (StringUtils.isNotEmpty(lDataList)) {
				final BigDecimal lTdsPercentage = new BigDecimal(ConfigReader.getProperty("TDS_PERCENTAGE")).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				for (final HashMap<String, Object> lResultRow : lDataList) {
					final SellerTdsLedgerMasterBuilder lSellerTdsLedgerMasterBuilder = getSellerTdsLedger(lResultRow);
					lSellerTdsLedgerMasterBuilder.transactionStatus(pStatus);
					final SellerTdsLedgerMaster lSellerTdsLedgerMaster = lSellerTdsLedgerMasterBuilder.build();
					if (pStatus.equalsIgnoreCase(WorkflowConstants.TDS_PAYMENT_STATUS_FAILURE)
							&& lSellerTdsLedgerMaster.getIsThresholdTransaction().equalsIgnoreCase("1")) {
						lQueryParams.clear();
						final String lSelectTdsDetailsForUpdate = QueryHelper
								.getQueryByName("select_ot_seller_tds_details_for_update");
						lQueryParams.add(pPanNumber);
						lQueryParams.add(pFinancialYear);
						lQueryParams.add("1");
						final List<HashMap<String, Object>> lDetailsDataList = lMDataAccessObject
								.fetchValues(lSelectTdsDetailsForUpdate, lQueryParams);
						if (StringUtils.isNotEmpty(lDetailsDataList)) {
							for (final Map<String, Object> lDetailsResultRow : lDetailsDataList) {
								final SellerTdsDetails lSellerTdsDetails = getSellerTdsDetails(lDetailsResultRow).build();
								if(String.valueOf(LiteralConstants.ONE).equalsIgnoreCase(lSellerTdsLedgerMaster.getIsTdsApplicable())) {
									final BigDecimal lLastAccumulation = lSellerTdsDetails.getLastAccumulatedTransactionCharge();
									final BigDecimal lTdsAmount = lSellerTdsLedgerMaster.getTdsAmount();
									final BigDecimal lActualAmount = lTdsAmount.divide(lTdsPercentage).setScale(2, BigDecimal.ROUND_HALF_EVEN);
									lSellerTdsDetails.setLastAccumulatedTransactionCharge(lLastAccumulation.subtract(lActualAmount).setScale(2, BigDecimal.ROUND_HALF_EVEN));
								}
								final BigDecimal lCurrentTranasactionAmountAccumulation = lSellerTdsDetails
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

					result = this.updateSellerTdsLedgerMaster(lSellerTdsLedgerMaster, lMDataAccessObject);

					LoggerUtility.printDebugLog(LOGGER, "Leaving  sellerTdsTransactionStatusHandler: lSellerTdsLedgerMaster: %s", lSellerTdsLedgerMaster);
				}
			} else {
				throw new SystemException(String.format("Record not found for reference number %s", pReferenceNumber));
			}
		} catch (SystemException e) {
			LOGGER.fatal(String.format("Exception in  sellerTdsTransactionStatusHandler: %s", e));
			throw new SystemException("Error in sellerTdsTransactionStatusHandler while updating status", e);
		}

		return result;
	}

	private SellerTdsLedgerMasterBuilder getSellerTdsLedger(final Map<String, Object> pInputRow) {
		final BigDecimal lZeroDecimal = new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2, BigDecimal.ROUND_HALF_EVEN);
		return SellerTdsLedgerMaster.builder()
				.id(pInputRow.get("id") != null ? Integer.valueOf(pInputRow.get("id").toString()) : null)
				.orgId(pInputRow.get(LiteralConstants.ORGANIZATION_ID) != null ? pInputRow.get(LiteralConstants.ORGANIZATION_ID).toString() : null)
				.panNumber(pInputRow.get(LiteralConstants.PAN_NUMBER) != null ? pInputRow.get(LiteralConstants.PAN_NUMBER).toString() : null)
				.referenceNumber(
						pInputRow.get("reference_number") != null ? pInputRow.get("reference_number").toString() : null)
				.baseTransactionAmount(pInputRow.get("base_tc_amount") != null
						? new BigDecimal(pInputRow.get("base_tc_amount").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN)
						: lZeroDecimal)
				.accumulatedTransactionCharge(pInputRow.get("tc_accumulation") != null
						? new BigDecimal(pInputRow.get("tc_accumulation").toString())
						: lZeroDecimal)
				.tdsAmount(pInputRow.get(TDS_AMOUNT) != null ? new BigDecimal(pInputRow.get(TDS_AMOUNT).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN)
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
				.tdsFinancialYear(pInputRow.get(LiteralConstants.TDS_FY) != null ? pInputRow.get(LiteralConstants.TDS_FY).toString() : null)
				.isActive(pInputRow.get(LiteralConstants.IS_ACTIVE) != null ? pInputRow.get(LiteralConstants.IS_ACTIVE).toString() : null);
	}

	private SellerTdsDetailsBuilder getSellerTdsDetails(final Map<String, Object> pInputRow) {
		return SellerTdsDetails.builder()
				.id(pInputRow.get("id") != null ? Integer.valueOf(pInputRow.get("id").toString()) : null)
				.orgId(pInputRow.get(LiteralConstants.ORGANIZATION_ID) != null ? pInputRow.get(LiteralConstants.ORGANIZATION_ID).toString() : null)
				.panNumber(pInputRow.get(LiteralConstants.PAN_NUMBER) != null ? pInputRow.get(LiteralConstants.PAN_NUMBER).toString() : null)
				.currentAccumulatedTransactionCharge(pInputRow.get("current_tc_accumulation") != null
						? new BigDecimal(pInputRow.get("current_tc_accumulation").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN)
						: new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2, BigDecimal.ROUND_HALF_EVEN))
				.lastAccumulatedTransactionCharge(pInputRow.get("last_tc_accumulation") != null
						? new BigDecimal(pInputRow.get("last_tc_accumulation").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN)
						: new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2, BigDecimal.ROUND_HALF_EVEN))
				.isThresholdPassed(
						pInputRow.get("is_threshold_passed") != null ? pInputRow.get("is_threshold_passed").toString()
								: null)
				.tdsFinancialYear(pInputRow.get(LiteralConstants.TDS_FY) != null ? pInputRow.get(LiteralConstants.TDS_FY).toString() : null)
				.isActive(pInputRow.get(LiteralConstants.IS_ACTIVE) != null ? pInputRow.get(LiteralConstants.IS_ACTIVE).toString() : null);
	}
	
	@Override
	public boolean isTdsUploadPending(final String pOrganizationId) throws SystemException {
		boolean lResult = false;
		try {
			final String lQuery = QueryHelper.getQueryByName("tds_document_upload_row_count_check");
			final List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(pOrganizationId);
			lQueryParam.add("1");
			lQueryParam.add("1");
			lQueryParam.add("Success");
			final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			final List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery, lQueryParam);
			if(lDataList != null && !lDataList.isEmpty()) {
				lResult =  Integer.valueOf(lDataList.get(0).get("rowCount").toString()) != 0;
			}
		} catch (SystemException e) {
			throw new SystemException("Error while fetching tds details");
		}
		
		return lResult;
	}
	
	@Override
	public Map<String,BigDecimal> cumulativeTransactionAndTdsCharges(final String pPanNumber, final String pFinancialYear) throws SystemException {
		final Map<String,BigDecimal> lResult = new HashMap<>();
		try {
			final String lQuery = QueryHelper.getQueryByName("select_tc_tds_cumulation");
			final List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(pPanNumber);
			String[] lFinancialYearDate = pFinancialYear.split("#");
			lQueryParam.add(lFinancialYearDate[0] + " 00:00:00");
			lQueryParam.add(lFinancialYearDate[1] + " 23:59:59");
			lQueryParam.add(WorkflowConstants.TDS_PAYMENT_STATUS_SUCCESS);
			final LMDataAccessObject lmDataObj = new LMDataAccessObject();
			final List<HashMap<String, Object>> lDataList = lmDataObj.fetchValues(lQuery, lQueryParam);
			final BigDecimal lZeroDecimal = new BigDecimal(WorkflowConstants.GEM_ZERO);
			if(lDataList != null && !lDataList.isEmpty()) {
				lResult.put(TC_AMOUNT, lDataList.get(0).get(TC_AMOUNT) != null ? new BigDecimal(lDataList.get(0).get(TC_AMOUNT).toString()) : lZeroDecimal);
				lResult.put(TDS_AMOUNT, lDataList.get(0).get(TDS_AMOUNT) != null ? new BigDecimal(lDataList.get(0).get(TDS_AMOUNT).toString()) : lZeroDecimal);
			} else {
				lResult.put(TC_AMOUNT, lZeroDecimal);
				lResult.put(TDS_AMOUNT, lZeroDecimal);
			}
		} catch (SystemException e) {
			throw new SystemException("Error while fetching cumulative tds and tc amount", e);
		}
		return lResult;
	}

	@Override
	public boolean isCabOrderAutoAcceptedTc(final Order pOrder) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in isCabOrderAutoAcceptedTc : pOrder : %s", pOrder);
		boolean cabOrderAutoAcceptedCategories = false;
			for (final OrderItem lOrderItem : pOrder.getOrder_items()) {
					if (lOrderItem.isSpotHiringItem()){
						cabOrderAutoAcceptedCategories = true;
						break;
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving isCabOrderAutoAcceptedTc : %s", cabOrderAutoAcceptedCategories);
		return cabOrderAutoAcceptedCategories;
	}

	@Override
	public JSONObject insertTransactionEinvoiceData(final Order pOrder, final LMDataAccessObject pLMDataAccessObject)
			throws JSONException, SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in insertTransactionEinvoiceData : pOrder : %s", pOrder);
		final JSONObject lResponse = new JSONObject();
		try {
			final String dataFromEinvoiceQuery = QueryHelper.getQueryByName("select_einvoice_transaction_details");
			final List<Object> lQueryParamEinvoice = new ArrayList<>();
			final LMDataAccessObject lmDataObj = new LMDataAccessObject();
			lQueryParamEinvoice.add(pOrder.getNumber());
			final List<HashMap<String, Object>> EinvoiceDataList = lmDataObj.fetchValues(dataFromEinvoiceQuery, lQueryParamEinvoice);


			if(EinvoiceDataList == null || EinvoiceDataList.isEmpty()) {
			final String lTransactionEinvoiceQuery = QueryHelper.getQueryByName("insert_einvoice");
			final String lSellerDetails = ConfigReader.getProperty("invoice_seller_details");
			final List<Object> lQueryParams = new ArrayList<>();
			lQueryParams.add(pOrder.getPaymentId());
			lQueryParams.add(pOrder.getNumber());
			lQueryParams.add(new Date());
			lQueryParams.add(lSellerDetails);
			lQueryParams.add("NEW");
			final int lResult = pLMDataAccessObject.executeUpdate(lTransactionEinvoiceQuery, lQueryParams);
			if (lResult == 0) {
				throw new SystemException("Unable to insert Transaction E-invoice details : " + pOrder);
			}
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			}
		} catch (SystemException | SQLException e) {
			LOGGER.fatal("Exception in insertTransactionEinvoiceData : ", e);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			throw new SystemException("Exception while insertTransactionEinvoiceData : ", e);
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving insertTransactionEinvoiceData : insertTransactionEinvoiceData : %s", pOrder);
		return lResponse;
	}
	
	@Override
	public boolean isPendingTransactionPresent(String pContractNumber) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in isPendingTransactionPresent : pContractNumber : %s", pContractNumber);
		boolean lResult = false;
		try {
			final String lQuery = QueryHelper.getQueryByName("select_pending_order_payment_transaction");
			final LMDataAccessObject lmDataObj = new LMDataAccessObject();
			final List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(LiteralConstants.PENDING);
			lQueryParams.add(LiteralConstants.INPROGRESS);
			lQueryParams.add(LiteralConstants.SUCCESS);
			lQueryParams.add(pContractNumber);
			final List<HashMap<String, Object>> lDataList = lmDataObj.fetchValues(lQuery, lQueryParams);
			if(lDataList != null && !lDataList.isEmpty()) {
				for(HashMap<String, Object> lRow: lDataList) {
					String lPaymentId = (String) lRow.get("payment_id");
					if(lPaymentId != null && !lPaymentId.isEmpty()) {
						lResult = true;
						break;
					}
				}
			}
		} catch (SystemException e) {
			LOGGER.fatal("Exception in isPendingTransactionPresent : ", e);
			throw new SystemException("Exception in isPendingTransactionPresent: " + e.getMessage());
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving isPendingTransactionPresent : lResult : %s", String.valueOf(lResult));
		return lResult;
	}
	
	/* START changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */
	public Map<String, Object> isEinvoiceCreatedForAmc(final String pPanNumber, final String pFinancialYear, final String pContractNumber) throws SystemException {
		final Map<String, Object> lResult = new HashMap<>();
		lResult.put(LiteralConstants.RESULT, false);
		LoggerUtility.printDebugLog(LOGGER, "Entering in isEinvoiceCreatedForAmc : pPanNumber : %s : pFinancialYear : %s : pContractNumber : %s", pPanNumber, pFinancialYear, pContractNumber);
		final String lAmcEinvoiceQuery = QueryHelper.getQueryByName("select_contract_number_amc_einvoice_generated");
		final List<String> lQueryParams = new ArrayList<>();
		lQueryParams.add(pPanNumber);
		lQueryParams.add(pFinancialYear);
		final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		final List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lAmcEinvoiceQuery, lQueryParams);
		if (lDataList != null && StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null
				&& lDataList.get(0).get(LiteralConstants.CONTRACT_NUMBER) != null && !pContractNumber.equals(lDataList.get(0).get(LiteralConstants.CONTRACT_NUMBER))) {
					lResult.put(LiteralConstants.CONTRACT_NUMBER, lDataList.get(0).get(LiteralConstants.CONTRACT_NUMBER));
					lResult.put(LiteralConstants.RESULT,true);	
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving isEinvoiceCreatedForAmc : isEinvoiceCreatedForAmc : %s", lResult);
		return lResult;
	}
	
	public Map<String, Object> isTransactionEinvoiceCreated(final String pPanNumber, final String pFinancialYear, final String pContractNumber) throws SystemException {
		final Map<String, Object> lResult = new HashMap<>();
		lResult.put(LiteralConstants.RESULT, false);
		LoggerUtility.printDebugLog(LOGGER, "Entering in isTransactionEinvoiceCreated : pPanNumber : %s : pFinancialYear : %s : pContractNumber : %s", pPanNumber, pFinancialYear, pContractNumber);
		final String lAmcEinvoiceQuery = QueryHelper.getQueryByName("select_contract_number_transaction_einvoice_generated");
		final List<String> lQueryParams = new ArrayList<>();
		lQueryParams.add(pPanNumber);
		lQueryParams.add(pFinancialYear);
		lQueryParams.add(pContractNumber);
		final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		final List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lAmcEinvoiceQuery, lQueryParams);
		if (lDataList != null && StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null
				&& lDataList.get(0).get(LiteralConstants.CONTRACT_NUMBER) != null && !pContractNumber.equals(lDataList.get(0).get(LiteralConstants.CONTRACT_NUMBER))) {
					lResult.put(LiteralConstants.CONTRACT_NUMBER, lDataList.get(0).get(LiteralConstants.CONTRACT_NUMBER));
					lResult.put(LiteralConstants.RESULT,true);	
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving isTransactionEinvoiceCreated : isEinvoiceCreatedForAmc : %s", lResult);
		return lResult;
	}
	/* END changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */
	
	public boolean isNewEinvoiceApplicable(final String pContractNumber, final String pCutoffDate) throws SystemException {
		boolean lResult = true;
		final String lIsNewEinvoiceQuery = QueryHelper.getQueryByName("select_orders_with_pending_payment");
		final List<String> lQueryParams = new ArrayList<>();
		lQueryParams.add(pContractNumber);
		lQueryParams.add(pCutoffDate);
		lQueryParams.add(LiteralConstants.PENDING);
		final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		final List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lIsNewEinvoiceQuery, lQueryParams);
		if(lDataList != null && StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null) {
			lResult = false;
		}
		
		return lResult;
	}
	
	/* END changes for GEMPRODSUP-RP */
	public JSONObject getTaxPercentageAfterEinvoice(final String pContractNumber)
			throws SystemException, JSONException {
		JSONObject lResult = new JSONObject();
		final String lEinvoiceTransactionCharge = QueryHelper.getQueryByName("select_einvoice_transaction_details");
		final List<String> lQueryParams = new ArrayList<>();
		lQueryParams.add(pContractNumber);
		final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		final List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lEinvoiceTransactionCharge,
				lQueryParams);
		if (lDataList != null && StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null) {
			lResult.put("TRANSACTION_DETAILS", lDataList.get(0).get("TRANSACTION_DETAILS").toString());
			lResult.put("INVOICE_NUMBER", lDataList.get(0).get("INVOICE_NUMBER").toString());
		}
		return lResult;
	}
	/* END changes for GEMPRODSUP-RP */
	//start changes for GEMMISC-2905
	//isconsidered pan fy tc accumulation
	
	public BigDecimal getTDSAccumulatedAmount(final String panNumber, final String pFinancialYear)
			throws SystemException, JSONException {
		final String lAccumulatedEinvoiceTransactionCharge = QueryHelper
				.getQueryByName("select_einvoice_cumulative_tds");
		final List<String> lQueryParams = new ArrayList<>();
		lQueryParams.add(panNumber);
		lQueryParams.add(pFinancialYear);
		final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lAccumulatedEinvoiceTransactionCharge,
				lQueryParams);
		BigDecimal lAccumulatedAmount = new BigDecimal(WorkflowConstants.GEM_ZERO);
		if (StringUtils.isNotEmpty(lDataList)) {
			final HashMap<String, Object> lResultRow = lDataList.get(0);
			if (lResultRow.get("accumulatedTcAmount") != null) {
				final String accumulatedAmount = lResultRow.get("accumulatedTcAmount").toString();
				lAccumulatedAmount = new BigDecimal(accumulatedAmount).setScale(2, BigDecimal.ROUND_HALF_EVEN);
			}
			lDataList = null;
		}
		return lAccumulatedAmount.setScale(2, BigDecimal.ROUND_HALF_EVEN);
	}
	
	public BigDecimal getcumulativeTDS(final String panNumber, final String pFinancialYear)
			throws SystemException, JSONException {
		final String lAccumulatedEinvoiceTransactionCharge = QueryHelper
				.getQueryByName("select_transaction_einvoice_tds_cumulation");
		final List<String> lQueryParams = new ArrayList<>();
		lQueryParams.add(panNumber);
		lQueryParams.add(pFinancialYear);
		final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lAccumulatedEinvoiceTransactionCharge,
				lQueryParams);
		BigDecimal lAccumulatedAmount = new BigDecimal(WorkflowConstants.GEM_ZERO);
		if (StringUtils.isNotEmpty(lDataList)) {
			final HashMap<String, Object> lResultRow = lDataList.get(0);
			if (lResultRow.get("accumulatedTdsAmount") != null) {
				final String accumulatedTdsAmount = lResultRow.get("accumulatedTdsAmount").toString();
				lAccumulatedAmount = new BigDecimal(accumulatedTdsAmount).setScale(2, BigDecimal.ROUND_HALF_EVEN);
			}
			lDataList = null;
		}
		return lAccumulatedAmount.setScale(2, BigDecimal.ROUND_HALF_EVEN);
	}
	
	public void updateTDSAccumulatedContracts(final String panNumber, final String pFinancialYear)
			throws SystemException, JSONException {
		final String lAccumulatedEinvoiceTransactionCharge = QueryHelper
				.getQueryByName("select_einvoice_cumulative_tds_contracts");
		final List<String> lQueryParams = new ArrayList<>();
		lQueryParams.add(panNumber);
		lQueryParams.add(pFinancialYear);
		final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		List<HashMap<String, Object>> nDataList = lmDataAccessObject.fetchValues(lAccumulatedEinvoiceTransactionCharge,
				lQueryParams);
		OrderServiceHelperImpl ohmpl = new OrderServiceHelperImpl();
		if (nDataList != null && !nDataList.isEmpty()) {
			LOGGER.debug("list for updateTDSAccumulatedContracts  :: nDataList :: " + nDataList);
			for (int i = 0; i < nDataList.size(); i++) {
				ohmpl.updateTransactionEinvoiceAdditionalDetails(nDataList.get(i).get("CONTRACT_NUMBER").toString(),
						"is_tds_considered", true);
			}
		}
	}
	
	public boolean isTDSThresholdreached(final String panNumber, final String pFinancialYear)
			throws SystemException, JSONException {
		final String lAccumulatedEinvoiceTransactionCharge = QueryHelper
				.getQueryByName("select_countthreshold");
		final List<String> lQueryParams = new ArrayList<>();
		lQueryParams.add(panNumber);
		lQueryParams.add(pFinancialYear);
		final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lAccumulatedEinvoiceTransactionCharge,
				lQueryParams);
		
		if (StringUtils.isNotEmpty(lDataList)) {
			final HashMap<String, Object> lResultRow = lDataList.get(0);
			if (lResultRow.get("count") != null) {
				final int count =Integer.parseInt(lResultRow.get("count").toString());
				if(count>=1) {
					return true;
				}
			}
			lDataList = null;
		}
		return false;
	}

	//end changes for GEMMISC-2905
	
}
