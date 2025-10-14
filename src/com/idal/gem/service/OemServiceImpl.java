/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.service;

import java.io.File;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.LocalDate;
import java.time.Month;
import java.time.ZoneId;
import java.time.temporal.IsoFields;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.ResponseBuilder;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.ErrorMessageConstants;
import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.OemSubscriptionDetails;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOemService;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.tools.AESUtility;
import com.idal.gem.tools.ArxUtility;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.EncryptionUtility;
import com.idal.gem.tools.JSONUtility;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.MessageConstants;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.TransactionManager;
import com.idal.gem.tools.WorkflowConstants;
import com.idal.gem.ws.WorkflowService;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class OemServiceImpl implements IOemService {

	private static final Logger LOGGER = LogManager.getLogger(OemServiceImpl.class.getName());
	private static final String FMT_SECRET_KEY = ConfigReader.getProperty("FMT_SECRET_KEY");
	private static final String FMT_AUTH_TOKEN = ConfigReader.getProperty("FMT_AUTH_TOKEN");
	// GEMFMT-1949
	private static final String OEM_TDS_CUTOFF = ConfigReader.getProperty("NEW_OEM_DASHBOARD_TDS_CUTOFF").split("T")[0];
	private static final String ARX_SELLER_ID = LiteralConstants.ARX_SELLER_ID;
	private static final String IS_DATA_ALREADY_EXIST = LiteralConstants.IS_DATA_ALREADY_EXIST;

	public static enum Subscriptions {
		BASIC("BASIC", ConfigReader.getProperty("OEM_BASIC_PLAN_VALUE")),
		ADVANCED("ADVANCED", ConfigReader.getProperty("OEM_ADVANCED_PLAN_VALUE")),
		PREMIUM("PREMIUM", ConfigReader.getProperty("OEM_PREMIUM_PLAN_VALUE"));

		private String subscriptionName;
		private String subscriptionValue;

		private Subscriptions(String pSubscriptionName, String pSubscriptionValue) {
			this.subscriptionName = pSubscriptionName;
			this.subscriptionValue = pSubscriptionValue;
		}
	}

	private Subscriptions getSubscriptionFor(String pSubscriptionName) throws SystemException {
		try {
			return Subscriptions.valueOf(pSubscriptionName);
		} catch (IllegalArgumentException e) {
			throw new SystemException("The parameter provided '" + pSubscriptionName
					+ "' is not a valid subscription supported by Fulfilment", e);
		}
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	@Override
	public JSONObject getOemSubscriptionDetails(String pInputDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getOemSubscriptionDetails : %s", pInputDetails);
		JSONObject lResponse = new JSONObject();
		try {

			final JSONObject lValidatedJson = this.validateGetOemSubscriptionDetailsJson(pInputDetails);
			boolean lIsTdsCertificateUploaded = true;
			boolean lUploadTdsAlert = false;
			boolean lOemSuspensionAlert = false;
			LocalDate lOemSuspensionStartDate = null;
			final int lTdsAlertCutOff = Integer.parseInt(ConfigReader.getProperty("TDS_ALERT_CUTOFF"));
			final int lTdsSuspensionCutOff = Integer.parseInt(ConfigReader.getProperty("TDS_SUSPENSION_CUTOFF"));
			if (JSONUtility.isSuccessResponse(lValidatedJson)) {
				// GEMFMT-1943
				JSONObject lRequestJson = lValidatedJson.getJSONObject("meta").getJSONObject("request");
				final String lArxSellerId = lRequestJson.optString(ARX_SELLER_ID);

				if (StringUtils.isNotBlank(lArxSellerId)) {
					final String lSelectInvoiceNum = QueryHelper.getQueryByName("tds_document_upload_check_for_oem");
					final List<String> lInputParam = new ArrayList<>();
					lInputParam.add(lArxSellerId);
					lInputParam.add(LiteralConstants.SUCCESS);
					lInputParam.add("Y");
					final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
					final List<HashMap<String, Object>> lResultList = lmDataAccessObject.fetchValues(lSelectInvoiceNum,
							lInputParam);
					lIsTdsCertificateUploaded = !(StringUtils.isNotEmpty(lResultList) && lResultList.get(0) != null);
					lResponse = this.fetchOemDetailsByArxSellerId(lArxSellerId, lmDataAccessObject);
					//START Changes for GEMFMT-2118
					if (!lIsTdsCertificateUploaded) {
						final LocalDate currentDate = LocalDate.now();
						final String lSubsciptionStartDateStr = lResponse.getJSONObject(LiteralConstants.DATA)
								.optString(LiteralConstants.SUBSCRIPTION_START_DATE);
						if (lSubsciptionStartDateStr != null && !lSubsciptionStartDateStr.isEmpty()) {
							final int indexOfT = lSubsciptionStartDateStr.indexOf("T");
							final LocalDate lSubsciptionStartDate = LocalDate
									.parse(lSubsciptionStartDateStr.substring(0, indexOfT));
							final int lQuarter = lSubsciptionStartDate.get(IsoFields.QUARTER_OF_YEAR);
							//START Changes for GEMMISC-1385
							//final Month lMonth = Month.of((lQuarter + 1) * 3);
							final Month lMonth = ((lQuarter * 3) < 10) ? Month.of((lQuarter + 1) * 3) : Month.JANUARY;
							final Month lFirstMonthOfQtr = lMonth.firstMonthOfQuarter();
							int lAlertYear = ((lQuarter * 3) < 10) ? lSubsciptionStartDate.getYear() : lSubsciptionStartDate.getYear()+1;
 							final LocalDate lTdsAlertStartDate = LocalDate
									.of(lAlertYear, lFirstMonthOfQtr, 1).plusDays(lTdsAlertCutOff); // Changes to 14 from 44 for testing purposes.
							lOemSuspensionStartDate = LocalDate.of(lAlertYear, lFirstMonthOfQtr, 1).plusDays(lTdsSuspensionCutOff);
							//final LocalDate lTdsAlertStartDate = LocalDate
							//		.of(lSubsciptionStartDate.getYear(), lFirstMonthOfQtr, 1).plusDays(lTdsAlertCutOff); // Changes to 14 from 44 for testing purposes.
							//lOemSuspensionStartDate = LocalDate.of(lSubsciptionStartDate.getYear(), lFirstMonthOfQtr, 1)
							//		.plusDays(lTdsSuspensionCutOff);
							//END Changes for GEMMISC-1385

							if (currentDate.compareTo(lOemSuspensionStartDate) >= 0) {
								lOemSuspensionAlert = true;
							}
							else if (currentDate.compareTo(lTdsAlertStartDate) >= 0) {
								lUploadTdsAlert = true;
							}
						}
					}
					//END Changes for GEMFMT-2118
					lResponse.put("meta", lValidatedJson.getJSONObject("meta"));

				}
			} else {
				lResponse = lValidatedJson;
			}
			lResponse.put("prevoius_tds_certificate_uploaded", lIsTdsCertificateUploaded);
			lResponse.getJSONObject(LiteralConstants.DATA).put("isOemDataFetched", true);
			lResponse.getJSONObject(LiteralConstants.DATA).put("upload_tds_alert", lUploadTdsAlert);
			lResponse.getJSONObject(LiteralConstants.DATA).put("oem_suspension_alert", lOemSuspensionAlert);
			if(lOemSuspensionStartDate != null)
				lResponse.getJSONObject(LiteralConstants.DATA).put("oem_suspension_date", lOemSuspensionStartDate.toString());
		} catch (JSONException | SystemException e) {
			LOGGER.fatal("Exception in getOemSubscriptionDetails : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getOemSubscriptionDetails : ", e1);
			}
		}

		return lResponse;
	}

	private JSONObject fetchOemDetailsByArxSellerId(String lArxSellerId, LMDataAccessObject pDataAccessObj)
			throws SystemException, JSONException {
		JSONObject lResponse = new JSONObject();
		final String lOemSubscriptionDetails = QueryHelper.getQueryByName("get_oem_subscription_details");
		List<String> lInputParam = new ArrayList<>();
		lInputParam.add(lArxSellerId);
		lInputParam.add("Y");
		final List<HashMap<String, Object>> lDataList = pDataAccessObj.fetchValues(lOemSubscriptionDetails,
				lInputParam);
		boolean isDataAlreadyExist = false;
		boolean lUploadTdsCertificatePopup = true;
		LocalDate lRequestDate;
		LocalDate lNewRequestDate;
		JSONObject lDataJson = new JSONObject();
		if (StringUtils.isNotEmpty(lDataList)) {
			isDataAlreadyExist = true;
			HashMap<String, Object> lDataMap;
			final LocalDate currentDate = LocalDate.now();
			JSONObject lRenewDataJson = new JSONObject();
			for (int index = 0; index < lDataList.size(); index++) {
				lDataMap = lDataList.get(index);
				if (index == 0) {
					lDataJson = this.constructOemSubscriptionResponse(lDataMap);
					final String subscriptionEndDate = StringUtils
							.getDateAsString((Date) lDataMap.get(LiteralConstants.SUBSCRIPTION_END_DATE));

					lDataJson.put(IS_DATA_ALREADY_EXIST, isDataAlreadyExist);
					int indexOfT = subscriptionEndDate.indexOf("T");
					LocalDate expiryDate = LocalDate.parse(subscriptionEndDate.substring(0, indexOfT));
					Duration diff = Duration.between(currentDate.atStartOfDay(), expiryDate.atStartOfDay());
					long diffDays = diff.toDays();
					lDataJson.put("renew", String.valueOf(diffDays <= 30));
					lDataJson.put("renew_data", lRenewDataJson);
				}
				if (index == 1) {
					if (("SubscriptionPaid").equalsIgnoreCase(lDataMap.get(LiteralConstants.WFSTAGE).toString())
							&& ("SubscriptionPaid")
									.equalsIgnoreCase(lDataMap.get(LiteralConstants.WFSTATUS).toString())) {
						lDataJson.put("renew", "false");
					}
					lRenewDataJson = this.constructOemSubscriptionResponse(lDataMap);
					lRenewDataJson.put(IS_DATA_ALREADY_EXIST, isDataAlreadyExist);
					lDataJson.put("renew_data", lRenewDataJson);
				}
				// GEMFMT-1949
				lRequestDate = ((Date) lDataMap.get(LiteralConstants.REQUEST_DATE)).toInstant()
						.atZone(ZoneId.systemDefault()).toLocalDate();
				lNewRequestDate = lRequestDate.plusMonths(1);
				lUploadTdsCertificatePopup = !(lRequestDate.isAfter(LocalDate.parse(OEM_TDS_CUTOFF))
						&& (currentDate.isAfter(lNewRequestDate) || currentDate.isEqual(lNewRequestDate))
						&& (lDataMap.get(LiteralConstants.TDS_CERTIFICATE_PATH)) == null);
				lDataJson.put("upload_tds_popup", lUploadTdsCertificatePopup);
			}
			
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
		} else {
			lDataJson.put(IS_DATA_ALREADY_EXIST, isDataAlreadyExist);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No data exist");
		}
		lResponse.put(LiteralConstants.DATA, lDataJson);
		lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
		return lResponse;
	}

	private JSONObject constructOemSubscriptionResponse(final HashMap<String, Object> pDataMap) throws JSONException {
		final JSONObject lResponseJson = new JSONObject();

		lResponseJson.put(LiteralConstants.SUBSCRIPTION_TYPE, pDataMap.get(LiteralConstants.SUBSCRIPTION_TYPE));
		lResponseJson.put(LiteralConstants.SUBSCRIPTION_CATG, pDataMap.get(LiteralConstants.SUBSCRIPTION_CATG));
		lResponseJson.put(LiteralConstants.SUBSCRIPTION_AMOUNT, pDataMap.get(LiteralConstants.SUBSCRIPTION_AMOUNT));
		lResponseJson.put(LiteralConstants.SUBSCRIPTION_START_DATE,
				StringUtils.getDateAsString((Date) pDataMap.get(LiteralConstants.SUBSCRIPTION_START_DATE)));
		lResponseJson.put(LiteralConstants.SUBSCRIPTION_END_DATE,
				StringUtils.getDateAsString((Date) pDataMap.get(LiteralConstants.SUBSCRIPTION_END_DATE)));
		lResponseJson.put(LiteralConstants.ISACTIVE, pDataMap.get(LiteralConstants.ISACTIVE));
		lResponseJson.put(LiteralConstants.PAYMENT_ID, pDataMap.get(LiteralConstants.PAYMENT_ID));
		lResponseJson.put(LiteralConstants.TRANSACTION_CHARGES, pDataMap.get(LiteralConstants.TRANSACTION_CHARGES));
		lResponseJson.put(LiteralConstants.WFSTAGE, pDataMap.get(LiteralConstants.WFSTAGE));
		lResponseJson.put(LiteralConstants.WFSTATUS, pDataMap.get(LiteralConstants.WFSTATUS));

		return lResponseJson;
	}

	private JSONObject validateGetOemSubscriptionDetailsJson(String pInputDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in validateGetOemSubscriptionDetailsJson : %s", pInputDetails);

		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lRequestJson = new JSONObject(pInputDetails);
			if (lRequestJson != null && lRequestJson.has("auth_token")) {
				if (StringUtils.isNotBlank(lRequestJson.getString("auth_token"))
						&& lRequestJson.getString("auth_token").equalsIgnoreCase(FMT_AUTH_TOKEN)) {
					if (lRequestJson.has(ARX_SELLER_ID)
							&& StringUtils.isNotBlank(lRequestJson.getString(ARX_SELLER_ID))) {
						JSONObject lDataJsonArray = new JSONObject();
						JSONObject lMetaJson = new JSONObject();
						lMetaJson.put("request", lRequestJson);
						lResponse.put("data", lDataJsonArray);
						lResponse.put("meta", lMetaJson);
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid arx_seller_id");
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.INVALID_AUTH_TOKEN_MSG);
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "auth_token not found");
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in validateGetOemSubscriptionDetailsJson : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException j) {
				LOGGER.fatal("JSONException in validateGetOemSubscriptionDetailsJson : ", j);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving validateGetOemSubscriptionDetailsJson : lResponse : %s",
				lResponse);

		return lResponse;
	}

	@Override
	public JSONObject getTaxPercentageBySubscription(String pInputDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getTaxPercentageBySubscription : pInputDetails : %s",
				pInputDetails);
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lValidatedJson = this.validateGetTaxPercentageBySubscriptionJson(pInputDetails);
			BigDecimal lTdsPercentage = new BigDecimal(ConfigReader.getProperty("TDS_PERCENTAGE"));
			if (JSONUtility.isSuccessResponse(lValidatedJson)) {
				JSONObject lRequestJson = lValidatedJson.getJSONObject("meta").getJSONObject("request");
				JSONObject lOemDetails = this.getOemSubscriptionDetails(pInputDetails);
				String lTanNumber = lRequestJson.optString("tanNo", null);
				if (JSONUtility.isSuccessResponse(lOemDetails)) {
					if (!lOemDetails.getJSONObject("data").getBoolean(IS_DATA_ALREADY_EXIST)
							|| lOemDetails.getJSONObject("data").optBoolean("renew")) {
						String lOfferingType = WorkflowConstants.ORDER_OFFERING_TYPE_GOODS;
						String lRuleType = "INTERSTATE";
						String lState = lRequestJson.getString("state");
						String lSubscriptionType = lRequestJson.getString(LiteralConstants.SUBSCRIPTION_TYPE);
						Subscriptions lSubscriptions = this.getSubscriptionFor(lSubscriptionType.toUpperCase());
						String lSubscriptionValueStr = lSubscriptions.subscriptionValue;
						String lSubscriptionsName = lSubscriptions.subscriptionName;
						BigDecimal lAmount = new BigDecimal(lSubscriptionValueStr);
						BigDecimal lTdsAmount;
						if(StringUtils.isNotBlank(lTanNumber)) {
							lTdsAmount = lAmount.multiply(lTdsPercentage).setScale(2,
									BigDecimal.ROUND_HALF_EVEN);
						} else {
							lTdsAmount = new BigDecimal(WorkflowConstants.GEM_ZERO);
						}
						
						if (StringUtils.isNotBlank(lState)
								&& (lState.equalsIgnoreCase("Delhi") || lState.equalsIgnoreCase("New Delhi"))) {
							lRuleType = "INTRASTATE";
						}
						StringBuilder lPercentageQuery = new StringBuilder();
						lPercentageQuery.append("SELECT RULE_ID,MIN_AMOUNT,MAX_AMOUNT,TRANSACTION_CHARGES_PERCENTAGE,CGST,SGST,IGST,CESS,OFFERING_TYPE ");
						lPercentageQuery.append("FROM ORDER_PAYMENT_TRANSACTION_CHARGES_RULE ");
						lPercentageQuery.append("WHERE OFFERING_TYPE = ? AND ? >=  MIN_AMOUNT AND ? <= MAX_AMOUNT AND RULE_TYPE = ? AND IS_NEW_RULE = ?");

						LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
						List<String> lQueryParam = new ArrayList<>();
						lQueryParam.add(lOfferingType);
						lQueryParam.add(lAmount.toString());
						lQueryParam.add(lAmount.toString());
						lQueryParam.add(lRuleType);
						lQueryParam.add("N");
						List<HashMap<String, Object>> lPercentageQueryResult = lmDataAccessObject
								.fetchValues(lPercentageQuery.toString(), lQueryParam);

						BigDecimal lPercentageCharge = new BigDecimal(lPercentageQueryResult.get(0).get("TRANSACTION_CHARGES_PERCENTAGE").toString());
						BigDecimal lPercentageCGST = new BigDecimal(lPercentageQueryResult.get(0).get("CGST").toString());
						BigDecimal lPercentageSGST = new BigDecimal(lPercentageQueryResult.get(0).get("SGST").toString());
						BigDecimal lPercentageIGST = new BigDecimal(lPercentageQueryResult.get(0).get("IGST").toString());
						BigDecimal lPercentageCESS = new BigDecimal(lPercentageQueryResult.get(0).get("CESS").toString());

						BigDecimal lCGST = lAmount.multiply(lPercentageCGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
						BigDecimal lSGST = lAmount.multiply(lPercentageSGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
						BigDecimal lIGST = lAmount.multiply(lPercentageIGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
						BigDecimal lCESS = lAmount.multiply(lPercentageCESS).setScale(2, BigDecimal.ROUND_HALF_EVEN);

						BigDecimal lNetTransactionCharge = lAmount.add(lCGST).add(lSGST).add(lIGST).add(lCESS)
								.subtract(lTdsAmount).setScale(2, BigDecimal.ROUND_HALF_EVEN);

						lResponse.put(LiteralConstants.PERCENTAGE_CHARGE, lPercentageCharge);
						lResponse.put(LiteralConstants.PERCENTAGE_CSGT, lPercentageCGST);
						lResponse.put(LiteralConstants.PERCENTAGE_SGST, lPercentageSGST);
						lResponse.put(LiteralConstants.PERCENTAGE_IGST, lPercentageIGST);
						lResponse.put(LiteralConstants.PERCENTAGE_CESS, lPercentageCESS);
						lResponse.put("PERCENTAGE_TDS", lTdsPercentage);

						lResponse.put(LiteralConstants.TRANSACTION_CHARGE, lAmount);
						lResponse.put(LiteralConstants.TOTAL_TRANSACTION_CHARGE, lNetTransactionCharge);
						lResponse.put(LiteralConstants.TRANSACTION_CGST, lCGST);
						lResponse.put(LiteralConstants.TRANSACTION_SGST, lSGST);
						lResponse.put(LiteralConstants.TRANSACTION_IGST, lIGST);
						lResponse.put(LiteralConstants.TRANSACTION_CESS, lCESS);
						lResponse.put(LiteralConstants.TDS_AMOUNT, lTdsAmount);
					} else {
						String lPaymentId = lOemDetails.getJSONObject("data").getString(LiteralConstants.PAYMENT_ID);
						StringBuilder lPercentageQuery = new StringBuilder();
						lPercentageQuery.append(
								"select BANK_TRANSACTION_ID,AMOUNT,CGST,SGST,IGST,CESS,AMOUNT_WITHOUT_TAX,PERCENTAGE_CHARGE,");
						lPercentageQuery
								.append("PERCENTAGE_CGST,PERCENTAGE_SGST,PERCENTAGE_IGST,PERCENTAGE_CESS, TDS_AMOUNT ");
						lPercentageQuery.append("FROM OEM_PAYMENT_TRANSACTION where PAYMENT_ID = ?");

						LMDataAccessObject lAccessObject = new LMDataAccessObject();
						List<String> lQueryParam = new ArrayList<>();
						lQueryParam.add(lPaymentId);

						List<HashMap<String, Object>> lPercentageQueryResult = lAccessObject
								.fetchValues(lPercentageQuery.toString(), lQueryParam);

						BigDecimal lPercentageCharge = new BigDecimal(
								lPercentageQueryResult.get(0).get(LiteralConstants.PERCENTAGE_CHARGE).toString());
						BigDecimal lPercentageCGST = new BigDecimal(
								lPercentageQueryResult.get(0).get("PERCENTAGE_CGST").toString());
						BigDecimal lPercentageSGST = new BigDecimal(
								lPercentageQueryResult.get(0).get(LiteralConstants.PERCENTAGE_SGST).toString());
						BigDecimal lPercentageIGST = new BigDecimal(
								lPercentageQueryResult.get(0).get(LiteralConstants.PERCENTAGE_IGST).toString());
						BigDecimal lPercentageCESS = new BigDecimal(
								lPercentageQueryResult.get(0).get(LiteralConstants.PERCENTAGE_CESS).toString());
						BigDecimal lTransactionCharge = new BigDecimal(
								lPercentageQueryResult.get(0).get("AMOUNT_WITHOUT_TAX").toString());
						BigDecimal lCGST = new BigDecimal(lPercentageQueryResult.get(0).get("CGST").toString())
								.setScale(2, BigDecimal.ROUND_HALF_EVEN);
						BigDecimal lSGST = new BigDecimal(lPercentageQueryResult.get(0).get("SGST").toString())
								.setScale(2, BigDecimal.ROUND_HALF_EVEN);
						BigDecimal lIGST = new BigDecimal(lPercentageQueryResult.get(0).get("IGST").toString())
								.setScale(2, BigDecimal.ROUND_HALF_EVEN);
						BigDecimal lCESS = new BigDecimal(lPercentageQueryResult.get(0).get("CESS").toString())
								.setScale(2, BigDecimal.ROUND_HALF_EVEN);
						BigDecimal lTdsAmount = new BigDecimal(
								lPercentageQueryResult.get(0).get(LiteralConstants.TDS_AMOUNT).toString()).setScale(2,
										BigDecimal.ROUND_HALF_EVEN);
						BigDecimal lNetTransactionCharge = new BigDecimal(
								lPercentageQueryResult.get(0).get("AMOUNT").toString()).setScale(2,
										BigDecimal.ROUND_HALF_EVEN);
						String lBankTransactionId = "";
						if (lPercentageQueryResult.get(0).get("BANK_TRANSACTION_ID") != null)
							lBankTransactionId = lPercentageQueryResult.get(0).get("BANK_TRANSACTION_ID").toString();

						lResponse.put("BANK_TRANSACTION_ID", lBankTransactionId);
						lResponse.put(LiteralConstants.PERCENTAGE_CHARGE, lPercentageCharge);
						lResponse.put(LiteralConstants.PERCENTAGE_CSGT, lPercentageCGST);
						lResponse.put(LiteralConstants.PERCENTAGE_SGST, lPercentageSGST);
						lResponse.put(LiteralConstants.PERCENTAGE_IGST, lPercentageIGST);
						lResponse.put(LiteralConstants.PERCENTAGE_CESS, lPercentageCESS);

						lResponse.put(LiteralConstants.TRANSACTION_CHARGE, lTransactionCharge);
						lResponse.put(LiteralConstants.TOTAL_TRANSACTION_CHARGE, lNetTransactionCharge);
						lResponse.put(LiteralConstants.TRANSACTION_CGST, lCGST);
						lResponse.put(LiteralConstants.TRANSACTION_SGST, lSGST);
						lResponse.put(LiteralConstants.TRANSACTION_IGST, lIGST);
						lResponse.put(LiteralConstants.TRANSACTION_CESS, lCESS);
						lResponse.put(LiteralConstants.TDS_AMOUNT, lTdsAmount);
						lResponse.put("PERCENTAGE_TDS", lTdsPercentage);
						lResponse.put("tanNo", lTanNumber);
					}
				} else {
					lResponse = lOemDetails;
				}
			} else {
				lResponse = lValidatedJson;
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getTaxPercentageBySubscription : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getTaxPercentageBySubscription : ", e1);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving getTaxPercentageBySubscription : lResponse : %s", lResponse);

		return lResponse;
	}

	private JSONObject validateGetTaxPercentageBySubscriptionJson(String pInputDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in validateGetTaxPercentageBySubscriptionJson : %s",
				pInputDetails);
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lRequestJson = new JSONObject(pInputDetails);
			if (lRequestJson != null && lRequestJson.has("auth_token")) {
				if (StringUtils.isNotBlank(lRequestJson.getString("auth_token"))
						&& lRequestJson.getString("auth_token").equalsIgnoreCase(FMT_AUTH_TOKEN)) {
					if (lRequestJson.has(ARX_SELLER_ID)
							&& StringUtils.isNotBlank(lRequestJson.getString(ARX_SELLER_ID))) {
						if (lRequestJson.has("state") && StringUtils.isNotBlank(lRequestJson.getString("state"))) {
							if (lRequestJson.has(LiteralConstants.SUBSCRIPTION_TYPE) && StringUtils
									.isNotBlank(lRequestJson.getString(LiteralConstants.SUBSCRIPTION_TYPE))) {
								JSONObject lDataJsonArray = new JSONObject();
								JSONObject lMetaJson = new JSONObject();
								lMetaJson.put("request", lRequestJson);
								lResponse.put("data", lDataJsonArray);
								lResponse.put("meta", lMetaJson);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
							} else {
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid subscription_type");
							}
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid state");
						}
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid arx_seller_id");
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.INVALID_AUTH_TOKEN_MSG);
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "auth_token not found");
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in validateGetTaxPercentageBySubscriptionJson : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException j) {
				LOGGER.fatal("JSONException in validateGetTaxPercentageBySubscriptionJson : ", j);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving validateGetTaxPercentageBySubscriptionJson : lResponse : %s",
				lResponse);

		return lResponse;
	}

	@Override
	public OemSubscriptionDetails getOemSubscriptionDetailsById(String pOemSubscriptionDetailsId)
			throws SystemException {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering in getOemSubscriptionDetailsById : pOemSubscriptionDetailsId : %s",
				pOemSubscriptionDetailsId);

		if (StringUtils.isNotBlank(pOemSubscriptionDetailsId))
			return this.fetchOemSubscriptionDetailsFromDB(pOemSubscriptionDetailsId);
		else
			return null;
	}

	private OemSubscriptionDetails fetchOemSubscriptionDetailsFromDB(String pOemSubscriptionDetailsId)
			throws SystemException {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering in fetchOemSubscriptionDetailsFromDB : pOemSubscriptionDetailsId : %s",
				pOemSubscriptionDetailsId);

		OemSubscriptionDetails lOemSubscriptionDetails = null;
		try {
			StringBuilder lOemSubscriptionDetailsQuery = new StringBuilder();
			lOemSubscriptionDetailsQuery.append("select * ");
			lOemSubscriptionDetailsQuery.append("from oem_subscription_details ");
			lOemSubscriptionDetailsQuery.append("where oem_subscription_details_id = ?");
			List<String> lOemSubscriptionDetailsQueryParam = new ArrayList<>();
			lOemSubscriptionDetailsQueryParam.add(pOemSubscriptionDetailsId);
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject
					.fetchValues(lOemSubscriptionDetailsQuery.toString(), lOemSubscriptionDetailsQueryParam);
			if (StringUtils.isNotEmpty(lDataList)) {
				Map<String, OemSubscriptionDetails> lOemSubscriptionDetailsMap = new HashMap<>();
				lOemSubscriptionDetails = new OemSubscriptionDetails();
				for (HashMap<String, Object> lDataMap : lDataList) {
					String lOemSubscriptionDetailsId = lDataMap.get(LiteralConstants.OEM_SUBSCRIPTION_ID).toString();
					if (lOemSubscriptionDetailsMap.get(lOemSubscriptionDetailsId) == null) {
						lOemSubscriptionDetails.setOemSubscriptionDetailsId(lOemSubscriptionDetailsId);
						if (lDataMap.get(ARX_SELLER_ID) != null)
							lOemSubscriptionDetails.setArxSellerId(lDataMap.get(ARX_SELLER_ID).toString());
						if (lDataMap.get(LiteralConstants.SUBSCRIPTION_TYPE) != null)
							lOemSubscriptionDetails
									.setSubscriptionType(lDataMap.get(LiteralConstants.SUBSCRIPTION_TYPE).toString());
						if (lDataMap.get(LiteralConstants.SUBSCRIPTION_CATG) != null)
							lOemSubscriptionDetails.setSubscriptionCategories(
									lDataMap.get(LiteralConstants.SUBSCRIPTION_CATG).toString());
						if (lDataMap.get(LiteralConstants.SUBSCRIPTION_AMOUNT) != null)
							lOemSubscriptionDetails.setSubscriptionAmount(
									new BigDecimal(lDataMap.get(LiteralConstants.SUBSCRIPTION_AMOUNT).toString()));
						if (lDataMap.get(LiteralConstants.SUBSCRIPTION_START_DATE) != null)
							lOemSubscriptionDetails.setSubscriptionStartDate(
									(Date) lDataMap.get(LiteralConstants.SUBSCRIPTION_START_DATE));
						if (lDataMap.get(LiteralConstants.SUBSCRIPTION_END_DATE) != null)
							lOemSubscriptionDetails.setSubscriptionEndDate(
									(Date) lDataMap.get(LiteralConstants.SUBSCRIPTION_END_DATE));
						if (lDataMap.get(LiteralConstants.ISACTIVE) != null) {
							if (lDataMap.get(LiteralConstants.ISACTIVE).toString().equalsIgnoreCase("Y")) {
								lOemSubscriptionDetails.setActive(true);
							} else if (lDataMap.get(LiteralConstants.ISACTIVE).toString().equalsIgnoreCase("N")) {
								lOemSubscriptionDetails.setActive(false);
							}
						}
						if (lDataMap.get(LiteralConstants.PAYMENT_ID) != null)
							lOemSubscriptionDetails.setPaymentId(lDataMap.get(LiteralConstants.PAYMENT_ID).toString());
						if (lDataMap.get(LiteralConstants.TRANSACTION_CHARGES) != null)
							lOemSubscriptionDetails.setTransactionCharges(
									new BigDecimal(lDataMap.get(LiteralConstants.TRANSACTION_CHARGES).toString()));
						if (lDataMap.get(LiteralConstants.WFSTAGE) != null)
							lOemSubscriptionDetails.setWfStage(lDataMap.get(LiteralConstants.WFSTAGE).toString());
						if (lDataMap.get(LiteralConstants.WFSTATUS) != null)
							lOemSubscriptionDetails.setWfStatus(lDataMap.get(LiteralConstants.WFSTATUS).toString());
						if (lDataMap.get("wfAction") != null)
							lOemSubscriptionDetails.setWfAction(lDataMap.get("wfAction").toString());
						if (lDataMap.get("stageCaption") != null)
							lOemSubscriptionDetails.setStageCaption(lDataMap.get("stageCaption").toString());
						if (lDataMap.get("statusCaption") != null)
							lOemSubscriptionDetails.setStatusCaption(lDataMap.get("statusCaption").toString());
						if (lDataMap.get("project") != null)
							lOemSubscriptionDetails.setProject(lDataMap.get("project").toString());
						if (lDataMap.get("comments") != null)
							lOemSubscriptionDetails.setComments(lDataMap.get("comments").toString());
						if (lDataMap.get("createOn") != null)
							lOemSubscriptionDetails.setCreateOn((Date) lDataMap.get("createOn"));
						if (lDataMap.get("lastUpdatedOn") != null)
							lOemSubscriptionDetails.setLastUpdatedOn((Date) lDataMap.get("lastUpdatedOn"));
						if (lDataMap.get("makerId") != null)
							lOemSubscriptionDetails.setMakerId(lDataMap.get("makerId").toString());
						if (lDataMap.get("checkerId") != null)
							lOemSubscriptionDetails.setCheckerId(lDataMap.get("checkerId").toString());
					} else
						lOemSubscriptionDetails = lOemSubscriptionDetailsMap.get(lOemSubscriptionDetailsId);
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in fetchOemSubscriptionDetailsFromDB : ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		}
		return lOemSubscriptionDetails;
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	@Override
	public JSONObject initiateSubscriptionPayment(String pInputDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in initiateSubscriptionPayment : pInputDetails : %s",
				pInputDetails);

		JSONObject lResponse = new JSONObject();
		TransactionManager lTransactionManager = new TransactionManager();
		try {
			JSONObject lValidatedJson = this.validateInitiateSubscriptionPaymentJson(pInputDetails);
			if (JSONUtility.isSuccessResponse(lValidatedJson)) {
				JSONObject lRequestedJson = lValidatedJson.getJSONObject("meta").getJSONObject("request");
				JSONObject lRequestData = new JSONObject();
				JSONObject lAddressJson = lRequestedJson.getJSONObject("address");
				JSONObject lTransactionChargeDetails = this.getTaxPercentageBySubscription(pInputDetails);
				String lTanNumber = lRequestedJson.optString("tanNo", null);
				String lClientId = ConfigReader.getProperty("OEM_PAYMENT_GATEWAY_CLIENT_ID");
				String lClientToken = ConfigReader.getProperty("OEM_PAYMENT_GATEWAY_CLIENT_TOKEN");
				String lBankIfscCode = ConfigReader.getProperty("GEM_BANK_ACCOUNT_IFSC");
				String lBankAccountNumber = ConfigReader.getProperty("GEM_BANK_ACCOUNT_NUMBER");
				String lBankAccountHolderName = ConfigReader.getProperty("GEM_BANK_ACCOUNT_NAME");
				String lRedirectURL = ConfigReader.getProperty("OEM_PAYMENT_GATEWAY_REDIRECT_URL");
				String lPaymentGatewayURL = ConfigReader.getProperty("PAYMENT_GATEWAY_URL");

				Date lDateRequest = new Date();
				Long lCurrentTimeInMillSeconds = lDateRequest.getTime();

				String lRequestDate = lCurrentTimeInMillSeconds.toString();
				String lBillNumber = lCurrentTimeInMillSeconds.toString();
				String lPaymentId = lCurrentTimeInMillSeconds.toString();

				BigDecimal lBigDecimalTransactionCharge = new BigDecimal(
						lTransactionChargeDetails.get(LiteralConstants.TOTAL_TRANSACTION_CHARGE).toString());
				String lTransactionCharge = lBigDecimalTransactionCharge.toString();

				lTransactionManager.begin();
				LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();

				StringBuilder lInsertOemSubDetailQuery = new StringBuilder("insert into oem_subscription_details(");
				lInsertOemSubDetailQuery.append("arx_seller_id, subscription_type, subscription_categories, subscription_amount, ");
				lInsertOemSubDetailQuery.append("subscription_start_date, subscription_end_date, isActive, wfStage, wfStatus, wfAction, ");
				lInsertOemSubDetailQuery.append("stageCaption, statusCaption, project) values (?,?,?,?,?,?,?,?,?,?,?,?,?)");
				List lOemSubDetailQueryParamList = new ArrayList();
				String lArxId = lRequestedJson.getString(ARX_SELLER_ID);
				lOemSubDetailQueryParamList.add(lArxId);
				lOemSubDetailQueryParamList.add(lRequestedJson.getString(LiteralConstants.SUBSCRIPTION_TYPE));
				lOemSubDetailQueryParamList.add(lRequestedJson.getString(LiteralConstants.SUBSCRIPTION_CATG));
				String lSubscriptionType = lRequestedJson.getString(LiteralConstants.SUBSCRIPTION_TYPE);
				Subscriptions lSubscriptions = this.getSubscriptionFor(lSubscriptionType.toUpperCase());
				lOemSubDetailQueryParamList.add(lSubscriptions.subscriptionValue);
				lOemSubDetailQueryParamList.add(lRequestedJson.getString(LiteralConstants.SUBSCRIPTION_START_DATE));
				lOemSubDetailQueryParamList.add(lRequestedJson.getString(LiteralConstants.SUBSCRIPTION_END_DATE));
				lOemSubDetailQueryParamList.add(true);
				lOemSubDetailQueryParamList.add("SubscriptionCreated");
				lOemSubDetailQueryParamList.add("SubscriptionCreated");
				lOemSubDetailQueryParamList.add("created");
				lOemSubDetailQueryParamList.add("Subscription Created");
				lOemSubDetailQueryParamList.add("Subscription Created");
				lOemSubDetailQueryParamList.add("GEMOemSubscription");

				int lInsertOemSubDetailQueryStatus = lMDataAccessObject.executeUpdateWithAutoGeneratedKeys(
						lInsertOemSubDetailQuery.toString(), lOemSubDetailQueryParamList);
				if (lInsertOemSubDetailQueryStatus <= 0) {
					throw new SystemException("1000", "Unable to insert in oem_subscription_details");
				} else if (lInsertOemSubDetailQueryStatus > 0) {
					String lOemSubscriptionDetailsId = String.valueOf(lInsertOemSubDetailQueryStatus);

					String lAuthenticationData = "";

					if (ConfigReader.getProperty("PAYMENT_NEW_CHECKSUM_ENABLED") != null
							&& ConfigReader.getProperty("PAYMENT_NEW_CHECKSUM_ENABLED").equalsIgnoreCase("No")) {
						// Old authenticationtoken
						lAuthenticationData = lPaymentId + ":" + lClientId + ":" + lRequestDate + ":" + lBillNumber
								+ ":" + lTransactionCharge + ":" + lClientToken + ":" + lRedirectURL;
					} else {
						// New authenticationtoken
						lAuthenticationData = lPaymentId + ":" + lClientId + ":" + lRequestDate + ":" + lBillNumber
								+ ":" + lTransactionCharge + ":" + lClientToken + ":" + lRedirectURL + ":"
								+ lBankIfscCode + ":" + lBankAccountNumber + ":" + lBankAccountHolderName + ":"
								+ lOemSubscriptionDetailsId;
					}
					// paymentid:clientid:request_date:token_no:amount:client_token:redirect_url:bank_ifsc_code:sbank_acc_no:sbank_acc_name:orderid

					String lAuthenticationToken = EncryptionUtility.generateMD5(lAuthenticationData);

					lRequestData.put("client_id", lClientId);
					lRequestData.put(LiteralConstants.PAYMENT_ID, lPaymentId);
					lRequestData.put("redirect_url", lRedirectURL);
					lRequestData.put("request_date", lRequestDate);
					lRequestData.put("authentication", lAuthenticationToken);
					lRequestData.put("category", "Fulfilment-Oem-Transaction");

					JSONObject lPayload = new JSONObject();
					lPayload.put("bill_number", lBillNumber);
					lPayload.put("bank_ifsc_code", lBankIfscCode);
					lPayload.put("bank_acc_number", lBankAccountNumber);
					lPayload.put("bank_acc_name", lBankAccountHolderName);
					lPayload.put("amount", lTransactionCharge);
					lPayload.put("order_id", lOemSubscriptionDetailsId);
					lPayload.put("buyer_id", lArxId);
					// CCAvenue
					lPayload.put("billing_name", lAddressJson.optString("name", ""));//lOrder.getSeller().getOrganizationName());//need to discuss //TODO
					lPayload.put("billing_address", lAddressJson.optString("flatDoorBlock", "") + lAddressJson.optString("building", "")
							+ lAddressJson.optString("roadStreetPost", "") + lAddressJson.optString("areaLocality", ""));
					lPayload.put("billing_city", lAddressJson.optString("townCityDistrict", ""));
					lPayload.put("billing_state", lAddressJson.optString("state", ""));
					lPayload.put("billing_zip", lAddressJson.optString("pinCode", ""));
					lPayload.put("billing_country", lAddressJson.optString("country", ""));
					lPayload.put("billing_tel", lAddressJson.optString("mobileNo", ""));
					lPayload.put("billing_email", lAddressJson.optString("emailId", ""));
					// CCAvenue
					// lPayload.put("request_type","OF");
					// lPayload.put("seller_name",lOrder.getSeller().getOrganizationName());
				//	 lPayload.put("seller_name",lAddressJson.optString("name", ""));
					// lPayload.put("request_ip","-");
					lRequestData.put("payload", lPayload);
					String lInsertPaymentTransactionQuery = QueryHelper.getQueryByName("insert_oem_payment_transaction");
					List lPaymentTransactionParamList = new ArrayList();
					lPaymentTransactionParamList.add(lPaymentId);
					lPaymentTransactionParamList.add(lBillNumber);
					lPaymentTransactionParamList.add(lOemSubscriptionDetailsId);
					lPaymentTransactionParamList.add(StringUtils.getDateAsString(lDateRequest));
					lPaymentTransactionParamList.add(lBigDecimalTransactionCharge);
					lPaymentTransactionParamList.add(lArxId);
					lPaymentTransactionParamList
							.add(lTransactionChargeDetails.get(LiteralConstants.TRANSACTION_CGST).toString());
					lPaymentTransactionParamList
							.add(lTransactionChargeDetails.get(LiteralConstants.TRANSACTION_SGST).toString());
					lPaymentTransactionParamList
							.add(lTransactionChargeDetails.get(LiteralConstants.TRANSACTION_IGST).toString());
					lPaymentTransactionParamList
							.add(lTransactionChargeDetails.get(LiteralConstants.TRANSACTION_CESS).toString());
					lPaymentTransactionParamList
							.add(lTransactionChargeDetails.get(LiteralConstants.TRANSACTION_CHARGE).toString());
					lPaymentTransactionParamList
							.add(lTransactionChargeDetails.get(LiteralConstants.PERCENTAGE_CHARGE).toString());
					lPaymentTransactionParamList
							.add(lTransactionChargeDetails.get(LiteralConstants.PERCENTAGE_CSGT).toString());
					lPaymentTransactionParamList
							.add(lTransactionChargeDetails.get(LiteralConstants.PERCENTAGE_SGST).toString());
					lPaymentTransactionParamList
							.add(lTransactionChargeDetails.get(LiteralConstants.PERCENTAGE_IGST).toString());
					lPaymentTransactionParamList
							.add(lTransactionChargeDetails.get(LiteralConstants.PERCENTAGE_CESS).toString());
					lPaymentTransactionParamList.add("Pending");
					lPaymentTransactionParamList.add(lRequestData.toString());
					lPaymentTransactionParamList.add(lAddressJson.toString());
					lPaymentTransactionParamList
							.add(lTransactionChargeDetails.get(LiteralConstants.TDS_AMOUNT).toString());
					lPaymentTransactionParamList.add(DateUtility.getFinancialYearFromDateWithoutDate(lDateRequest));
					lPaymentTransactionParamList.add(lTanNumber);

					int lQueryStatus = lMDataAccessObject.executeUpdate(lInsertPaymentTransactionQuery, lPaymentTransactionParamList);
					if (lQueryStatus != 1)
						throw new SystemException("1000", "Unable to intitiate oem payment transaction");
					else if (lQueryStatus == 1) {
						OemSubscriptionDetails lOemSubscriptionDetails = this
								.fetchOemSubscriptionDetailsFromDB(lOemSubscriptionDetailsId);
						lOemSubscriptionDetails.setWfAction("paymentPending");
						lOemSubscriptionDetails.setPaymentId(lPaymentId);
						lOemSubscriptionDetails.setTransactionCharges(lBigDecimalTransactionCharge);
						this.updateSubscriptionPaymentStatusBySubscription(lOemSubscriptionDetails);

						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put("data", lRequestData);
						lResponse.put("payment_gateway_url", lPaymentGatewayURL);
						lTransactionManager.commit();
					}
				}
			} else {
				lResponse = lValidatedJson;
			}
		} catch (SystemException e) {
			LOGGER.fatal("Error while inititating payment for subscription : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {

			}
		} catch (Exception e) {
			LOGGER.fatal("Error while inititating payment for subscription : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {

			}
		} finally {
			lTransactionManager.rollback();
		}
		return lResponse;
	}

	private JSONObject validateInitiateSubscriptionPaymentJson(String pInputDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in validateInitiateSubscriptionPaymentJson : %s", pInputDetails);

		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lRequestJson = new JSONObject(pInputDetails);
			if (lRequestJson != null && lRequestJson.has("auth_token")) {
				if (StringUtils.isNotBlank(lRequestJson.getString("auth_token"))
						&& lRequestJson.getString("auth_token").equalsIgnoreCase(FMT_AUTH_TOKEN)) {
					if (lRequestJson.has(ARX_SELLER_ID)
							&& StringUtils.isNotBlank(lRequestJson.getString(ARX_SELLER_ID))) {
						if (lRequestJson.has("state") && StringUtils.isNotBlank(lRequestJson.getString("state"))) {
							if (lRequestJson.has(LiteralConstants.SUBSCRIPTION_TYPE) && StringUtils
									.isNotBlank(lRequestJson.getString(LiteralConstants.SUBSCRIPTION_TYPE))) {
								if (lRequestJson.has(LiteralConstants.SUBSCRIPTION_CATG) && StringUtils
										.isNotBlank(lRequestJson.getString(LiteralConstants.SUBSCRIPTION_CATG))) {
									if (lRequestJson.has(LiteralConstants.SUBSCRIPTION_START_DATE)
											&& StringUtils.isNotBlank(
													lRequestJson.getString(LiteralConstants.SUBSCRIPTION_START_DATE))) {
										if (lRequestJson.has(LiteralConstants.SUBSCRIPTION_END_DATE)
												&& StringUtils.isNotBlank(lRequestJson
														.getString(LiteralConstants.SUBSCRIPTION_END_DATE))) {
											JSONObject lDataJsonArray = new JSONObject();
											JSONObject lMetaJson = new JSONObject();
											lMetaJson.put("request", lRequestJson);
											lResponse.put("data", lDataJsonArray);
											lResponse.put("meta", lMetaJson);
											lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
											lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
													WorkflowConstants.SUCCESS);
										} else {
											lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
											lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
													"Invalid subscription_end_date");
										}
									} else {
										lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
										lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
												"Invalid subscription_start_date");
									}
								} else {
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
											"Invalid subscription_categories");
								}
							} else {
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid subscription_type");
							}
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid state");
						}
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid arx_seller_id");
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.INVALID_AUTH_TOKEN_MSG);
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "auth_token not found");
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in validateInitiateSubscriptionPaymentJson : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException j) {
				LOGGER.fatal("JSONException in validateInitiateSubscriptionPaymentJson : ", j);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving validateInitiateSubscriptionPaymentJson : lResponse : %s",
				lResponse);

		return lResponse;
	}

	@Override
	public JSONObject updateSubscriptionPaymentStatusBySubscription(OemSubscriptionDetails pOemSubscriptionDetails)
			throws SystemException, JSONException {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering in updateSubscriptionPaymentStatusBySubscription : pOemSubscriptionDetails : %s",
				pOemSubscriptionDetails);
		TransactionManager lTransactionManager = new TransactionManager();
		JSONObject lResponse = new JSONObject();
		try {
			lTransactionManager.begin();
			OemSubscriptionDetails lDBOemSubscriptionDetails = this
					.fetchOemSubscriptionDetailsFromDB(pOemSubscriptionDetails.getOemSubscriptionDetailsId());
			//GEMFMT-2131 start
			if(pOemSubscriptionDetails.getWfAction() == "paymentSuccessful") {
			Calendar currentDate = Calendar.getInstance();
			final String lPreviousSubscriptionQuery = QueryHelper.getQueryByName("select_previous_subscription_end_date");
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(lDBOemSubscriptionDetails.getArxSellerId());
			lQueryParam.add("Y");
			List<HashMap<String, Object>> lQueryResult = lmDataAccessObject.fetchValues(lPreviousSubscriptionQuery, lQueryParam);
			if(!lQueryResult.isEmpty() && lQueryResult.size() == 2) {
			Date lPreviousSubscriptionEndDate = (Date) lQueryResult.get(0).get("subscription_end_date");
			currentDate.setTime(lPreviousSubscriptionEndDate);
			currentDate.add(Calendar.DATE, 1);
			lDBOemSubscriptionDetails.setSubscriptionStartDate(currentDate.getTime());
			currentDate.add(Calendar.YEAR, 1);
			lDBOemSubscriptionDetails.setSubscriptionEndDate(currentDate.getTime());
			} else {
				lDBOemSubscriptionDetails.setSubscriptionStartDate(currentDate.getTime());
				currentDate.add(Calendar.YEAR, 1);
				lDBOemSubscriptionDetails.setSubscriptionEndDate(currentDate.getTime());
			}
			}
			//GEMFMT-2131 end
			lDBOemSubscriptionDetails.setWfAction(pOemSubscriptionDetails.getWfAction());
			lDBOemSubscriptionDetails.setPaymentId(pOemSubscriptionDetails.getPaymentId());
			lDBOemSubscriptionDetails.setTransactionCharges(pOemSubscriptionDetails.getTransactionCharges());
			lResponse = updateAndRoute(lDBOemSubscriptionDetails);
			lTransactionManager.commit();
		} catch (Exception e) {
			LOGGER.fatal("Exception in updateSubscriptionPaymentStatusBySubscription : ", e);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error while updating oem subscription payment status");
		} finally {
			try {
				lTransactionManager.rollback();
			} catch (Exception e) {
				LOGGER.fatal("Failed to rollback transaction", e);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving updateSubscriptionPaymentStatusBySubscription : lResponse : %s",
				lResponse);
		return lResponse;
	}

	private JSONObject updateAndRoute(OemSubscriptionDetails pOemSubscriptionDetails)
			throws SystemException, JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateAndRoute : pOemSubscriptionDetails : %s",
				pOemSubscriptionDetails);

		JSONObject response = new JSONObject();
		OemSubscriptionDetails lDBOemSubscriptionDetails = null;
		try {
			lDBOemSubscriptionDetails = this.fetchOemSubscriptionDetailsFromDB(pOemSubscriptionDetails.getOemSubscriptionDetailsId());
			pOemSubscriptionDetails.setWfStage(lDBOemSubscriptionDetails.getWfStage());
			pOemSubscriptionDetails.setWfStatus(lDBOemSubscriptionDetails.getWfStatus());
			pOemSubscriptionDetails.setProject(lDBOemSubscriptionDetails.getProject());

			WorkflowService lWFservice = WorkflowService.getInstance();
			lWFservice.route(pOemSubscriptionDetails);
			response = updateOemSubscriptionDetails(pOemSubscriptionDetails);
			response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			response.put(WorkflowConstants.RESPONSE_MESSAGE, "OemSubscriptionDetails modified successfully");
			response.put("oemSubscriptionDetailsId", pOemSubscriptionDetails.getOemSubscriptionDetailsId());
		} catch (Exception e) {
			response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			response.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("Exception in updateAndRoute : ", e);
			throw new SystemException("100", e);
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving updateAndRoute : response : %s", response);

		return response;
	}

	@Override
	public JSONObject updateOemSubscriptionDetails(OemSubscriptionDetails pOemSubscriptionDetails)
			throws SystemException {
		JSONObject lResponse = new JSONObject();
		Connection lConnection = null;
		try {
			ServiceUtil lServiceUtil = ServiceUtil.getInstance();
			lConnection = lServiceUtil.getConnection();
			lResponse = this.updateOemSubscriptionDetails(pOemSubscriptionDetails, lConnection);
		} catch (Exception e) {
			throw new SystemException("100", e);
		} finally {
			try {
				if (lConnection != null) {
					lConnection.close();
					lConnection = null;
				}
			} catch (Exception e) {
				LOGGER.fatal("Exception in updateOemSubscriptionDetails while closing connection ", e);
			}
		}
		return lResponse;
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private JSONObject updateOemSubscriptionDetails(OemSubscriptionDetails pOemSubscriptionDetails,
			Connection pConnnection) throws SystemException, JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateOemSubscriptionDetails : pOemSubscriptionDetails : %s",
				pOemSubscriptionDetails);

		JSONObject lResponse = new JSONObject();
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		lmDataAccessObject.setConnection(pConnnection);
		try {
			StringBuilder lUpdateOemSubDetailQuery = new StringBuilder("update oem_subscription_details set ");
			lUpdateOemSubDetailQuery.append(
					"arx_seller_id=?, subscription_type=?, subscription_categories = ?, subscription_amount=?, ");
			lUpdateOemSubDetailQuery.append(
					"subscription_start_date=?, subscription_end_date=?, isActive=?, payment_id=?, transaction_charges=?, ");
			lUpdateOemSubDetailQuery.append(
					"wfStage=?, wfStatus = ?, wfAction=?, stageCaption=?, statusCaption=?, project=?, comments=? ");
			lUpdateOemSubDetailQuery.append("where oem_subscription_details_id=?");
			List lUpdatePram = new ArrayList();
			lUpdatePram.add(pOemSubscriptionDetails.getArxSellerId());
			lUpdatePram.add(pOemSubscriptionDetails.getSubscriptionType());
			lUpdatePram.add(pOemSubscriptionDetails.getSubscriptionCategories());
			lUpdatePram.add(pOemSubscriptionDetails.getSubscriptionAmount());
			lUpdatePram.add(StringUtils.getDateAsString(pOemSubscriptionDetails.getSubscriptionStartDate()));
			lUpdatePram.add(StringUtils.getDateAsString(pOemSubscriptionDetails.getSubscriptionEndDate()));
			lUpdatePram.add(pOemSubscriptionDetails.isActive());
			lUpdatePram.add(pOemSubscriptionDetails.getPaymentId());
			lUpdatePram.add(pOemSubscriptionDetails.getTransactionCharges());
			lUpdatePram.add(pOemSubscriptionDetails.getWfStage());
			lUpdatePram.add(pOemSubscriptionDetails.getWfStatus());
			lUpdatePram.add(pOemSubscriptionDetails.getWfAction());
			lUpdatePram.add(pOemSubscriptionDetails.getStageCaption());
			lUpdatePram.add(pOemSubscriptionDetails.getStatusCaption());
			lUpdatePram.add(pOemSubscriptionDetails.getProject());
			lUpdatePram.add(pOemSubscriptionDetails.getComments());
			lUpdatePram.add(pOemSubscriptionDetails.getOemSubscriptionDetailsId());

			int lQueryStatus = lmDataAccessObject.executeUpdate(lUpdateOemSubDetailQuery.toString(), lUpdatePram);
			if (lQueryStatus == 0) {
				throw new SystemException("1206", "");
			}
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "OemSubscriptionDetails saved successfully");
			lResponse.put("oemSubscriptionDetailsId", pOemSubscriptionDetails.getOemSubscriptionDetailsId());
		} catch (SQLException e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("SQLException in updateOemSubscriptionDetails :: ", e);
			throw new SystemException(MessageConstants.SYS_SQL_EXCEPTION, e);
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("Exception in updateOemSubscriptionDetails :: ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving updateOemSubscriptionDetails :: lResponse :: %s", lResponse);

		return lResponse;
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	@Override
	public JSONObject updateSubscriptionPaymentStatusByJsonResponse(String pInputDetails) {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering in updateSubscriptionPaymentStatusByJsonResponse : pInputDetails : %s", pInputDetails);
		JSONObject lResponse = new JSONObject();
		TransactionManager lTransactionManager = new TransactionManager();
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		try {
			lTransactionManager.begin();
			JSONObject lJsonResponseData = new JSONObject(pInputDetails);
			//START changes for GEMFMT-2118
			boolean lIsTdsApplicableOnInvoice = false;
			//END changes for GEMFMT-2118
			String lResponseCode = "";
			String lResponseStatus = "";
			String lResponseMessage = "";
			String lClientToken = ConfigReader.getProperty("OEM_PAYMENT_GATEWAY_CLIENT_TOKEN");
			if (lJsonResponseData.has("response_code")) {
				lResponseCode = lJsonResponseData.getString("response_code");
				if (lJsonResponseData.has("response_status"))
					lResponseStatus = lJsonResponseData.getString("response_status");
				if (lJsonResponseData.has("response_message"))
					lResponseMessage = lJsonResponseData.getString("response_message");
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put("data", "Error while processing payment. Kindly try again.");
			} else if (lJsonResponseData.has("payload")) {
				String lStrTransactionDate = "";
				Date lDateTransactionDate = null;
				String lBankReferenceId = "";
				String lAmountPaid = "";
				String lBillNumber = "";
				String lPaymentStatus = "";
				String lPaymentGatewayName = "";
				String lOrderId = "";
				String lResponseAuthenticationToken = "";
				String lGemReceiptNumber = "";
				if (lJsonResponseData.has("trans_date")) {
					try {
						lStrTransactionDate = lJsonResponseData.getString("trans_date");
						SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
						lDateTransactionDate = lTransactionDateFormat.parse(lStrTransactionDate);
					} catch (Exception e) {
						LOGGER.fatal("OemSubscriptionTransactionDataParseIssue", e);
						lDateTransactionDate = new Date();
					}
				}
				if (lJsonResponseData.has("authentication"))
					lResponseAuthenticationToken = lJsonResponseData.getString("authentication");
				JSONObject lPayloadData = lJsonResponseData.getJSONObject("payload");
				if (lPayloadData.has("bank_reference_id"))
					lBankReferenceId = lPayloadData.getString("bank_reference_id");
				if (lPayloadData.has("amount_paid"))
					lAmountPaid = lPayloadData.getString("amount_paid");
				if (lPayloadData.has("bill_number"))
					lBillNumber = lPayloadData.getString("bill_number");
				if (lPayloadData.has("payment_status"))
					lPaymentStatus = lPayloadData.getString("payment_status");
				if (lPayloadData.has("paymentgateway_name"))
					lPaymentGatewayName = lPayloadData.getString("paymentgateway_name");
				if (lPayloadData.has("order_id"))
					lOrderId = lPayloadData.getString("order_id");

				StringBuilder lAuthenticationTokenData = new StringBuilder();
				lAuthenticationTokenData.append(lBankReferenceId);
				lAuthenticationTokenData.append(":");
				lAuthenticationTokenData.append(lAmountPaid);
				lAuthenticationTokenData.append(":");
				lAuthenticationTokenData.append(lBillNumber);
				lAuthenticationTokenData.append(":");
				lAuthenticationTokenData.append(lClientToken);

				String lAuthenticationToken = EncryptionUtility.generateMD5(lAuthenticationTokenData.toString());

				if (!lAuthenticationToken.equals(lResponseAuthenticationToken)) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
							"Error while processing payment. Kindly try again.");
				}

				if (lPaymentStatus.equalsIgnoreCase(LiteralConstants.SUCCESS)) {
					int lReceiptNumber = this.getOemSubscriptionInvoiceNumber();
					Calendar now = Calendar.getInstance();
					int year = now.get(Calendar.YEAR);
					String yearInString = String.valueOf(year);
					lGemReceiptNumber = "GEM-OEM-" + yearInString + "-" + lReceiptNumber;
				}

				String lInsertOemPaymentTransactionQuery = "update oem_payment_transaction set bank_transaction_id = ?, payment_gateway_name = ?, transaction_date = ?, response = ?, TRANSACTION_STATUS = ?, invoice_number = ? where payment_id = ?";
				List lOemPaymentTransactionParamList = new ArrayList();
				lOemPaymentTransactionParamList.add(lBankReferenceId);
				lOemPaymentTransactionParamList.add(lPaymentGatewayName);
				lOemPaymentTransactionParamList.add(StringUtils.getDateAsString(lDateTransactionDate));
				lOemPaymentTransactionParamList.add(lJsonResponseData.toString());
				lOemPaymentTransactionParamList.add(lPaymentStatus);
				lOemPaymentTransactionParamList.add(lGemReceiptNumber);
				lOemPaymentTransactionParamList.add(lBillNumber);

				int lQueryStatus = lMDataAccessObject.executeUpdate(lInsertOemPaymentTransactionQuery,
						lOemPaymentTransactionParamList);
				if (lQueryStatus != 1)
					throw new SystemException("1000", "Unable to update payment transaction");

				if (lPaymentStatus.equalsIgnoreCase(LiteralConstants.SUCCESS)) {
					OemSubscriptionDetails lOemSubscriptionDetails = this.fetchOemSubscriptionDetailsFromDB(lOrderId);
					lOemSubscriptionDetails.setWfAction("paymentSuccessful");
					lOemSubscriptionDetails.setPaymentId(lBillNumber);
					lOemSubscriptionDetails.setTransactionCharges(new BigDecimal(lAmountPaid));
					this.updateSubscriptionPaymentStatusBySubscription(lOemSubscriptionDetails);
					this.insertOemEinvoiceData(lOemSubscriptionDetails);
					//Changes for GEMFMT-2118 START
					final String lSelectInvoiceNum = QueryHelper.getQueryByName("tds_applicable_on_invoice_check");
					final List<String> lInputParam = new ArrayList<>();
					lInputParam.add(lOrderId);
					lInputParam.add(LiteralConstants.SUCCESS);
					final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
					final List<HashMap<String, Object>> lResultList = lmDataAccessObject.fetchValues(lSelectInvoiceNum,
							lInputParam);
					lIsTdsApplicableOnInvoice = (StringUtils.isNotEmpty(lResultList) && lResultList.get(0) != null);
					//Changes for GEMFMT-2118 end.
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				} else if (lPaymentStatus.equalsIgnoreCase("Pending") || lPaymentStatus.equalsIgnoreCase("Awaited")) {

					lResponse.put(WorkflowConstants.RESPONSE_CODE, "PENDING");
				} else if (lPaymentStatus.equalsIgnoreCase("Failure") || lPaymentStatus.equalsIgnoreCase("Aborted")
						|| lPaymentStatus.equalsIgnoreCase("Cancelled") || lPaymentStatus.equalsIgnoreCase("Invalid")
						|| lPaymentStatus.equalsIgnoreCase("Unsuccessful")
						|| lPaymentStatus.equalsIgnoreCase("Fraud")) {
					OemSubscriptionDetails lOemSubscriptionDetails = this.fetchOemSubscriptionDetailsFromDB(lOrderId);
					lOemSubscriptionDetails.setWfAction("paymentFailed");
					this.updateSubscriptionPaymentStatusBySubscription(lOemSubscriptionDetails);
					if (lPayloadData.has("payment_remarks"))
						lResponseMessage = lPayloadData.getString("payment_remarks");
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				}

				lResponse.put("data", lPayloadData);
				lTransactionManager.commit();

				JSONObject lMailDetailJson = new JSONObject();
				lMailDetailJson.put(LiteralConstants.OEM_SUBSCRIPTION_ID, lOrderId);
				lMailDetailJson.put("reference_number", lBankReferenceId);
				lMailDetailJson.put("gem_reference_number", lBillNumber);
				lMailDetailJson.put("payment_date", lStrTransactionDate);
				lMailDetailJson.put("amount_in_inr", lAmountPaid);
				lMailDetailJson.put("is_tds_applicable_on_invoice", lIsTdsApplicableOnInvoice);
				MailNotificationUtility.oemSubscriptionPaymentStatusNotification(lMailDetailJson, lPaymentStatus,
						"OEM-Subscription-Payment");
				
			}
		} catch (SystemException e) {
			LOGGER.fatal("SystemException in updateSubscriptionPaymentStatusByJsonResponse : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {

			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in updateSubscriptionPaymentStatusByJsonResponse : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {

			}
		} finally {
			lTransactionManager.rollback();
		}
		return lResponse;
	}

	@Override
	public Response getOemSubscriptionPaymentReceipt(String pOemSubscriptionDetailsId) {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering in getOemSubscriptionPaymentReceipt : pOemSubscriptionDetailsId : %s",
				pOemSubscriptionDetailsId);

		ResponseBuilder lResponse;
		try {
			String lDecryptedOemSubscriptionDetailsId = AESUtility
					.doDecrypt(EncryptionUtility.doBase64Decode(pOemSubscriptionDetailsId), FMT_SECRET_KEY);
			if (StringUtils.isNotBlank(lDecryptedOemSubscriptionDetailsId)) {
				OemSubscriptionDetails lOemSubscriptionDetails = this
						.getOemSubscriptionDetailsById(lDecryptedOemSubscriptionDetailsId);
				String lPdfStorePath = ConfigReader.getProperty("PAYMENT_CHARGE_INVOICE_STORAGE_PATH");
				String lPdfstorepath = ConfigReader.getProperty("NAS_PAYMENT_CHARGE_INVOICE_STORAGE_PATH");
				String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
				String lPaymentId = lOemSubscriptionDetails.getPaymentId();

				String lQuery = "select AMOUNT,CGST,SGST,IGST,CESS,AMOUNT_WITHOUT_TAX,PERCENTAGE_CHARGE,PERCENTAGE_CGST,PERCENTAGE_SGST,PERCENTAGE_IGST,PERCENTAGE_CESS,DATE_FORMAT(TRANSACTION_DATE,'%d-%b-%Y') as TRANSACTION_DATE FROM OEM_PAYMENT_TRANSACTION where PAYMENT_ID = ?";

				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<String> lQueryParam = new ArrayList<String>();
				lQueryParam.add(lPaymentId);

				List<HashMap<String, Object>> lQueryResult = lmDataAccessObject.fetchValues(lQuery, lQueryParam);

				String lTransactionDate = lQueryResult.get(0).get("TRANSACTION_DATE").toString();
				SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd-MMM-yyyy");
				Date lDateTransactionDate = lTransactionDateFormat.parse(lTransactionDate);
				Calendar calendar = new GregorianCalendar();
				calendar.setTime(lDateTransactionDate);
				String year = String.valueOf(calendar.get(Calendar.YEAR));
				String lInvoiceStoragePath = basePath + year + lPdfstorepath;
				String lPdfFilePath = lPdfStorePath + StringUtils.getDirectoryStructureByDate(lDateTransactionDate)
						+ lPaymentId + ".pdf";
				File lPdfFile = new File(lPdfFilePath);
				boolean isFileExists = lPdfFile.exists();

				String lPdfFilePathNas = lInvoiceStoragePath
						+ StringUtils.getDirectoryStructureByDate(lDateTransactionDate) + lPaymentId + ".pdf";
				File lPdfFileNas = new File(lPdfFilePathNas);
				boolean isFileExistsNas = lPdfFileNas.exists();
				if (isFileExists) {
					lResponse = Response.ok((Object) lPdfFile);
					lResponse.header(LiteralConstants.CONTENT_DISPOSITION, "attachment; " + lPdfFile);
					return lResponse.build();
				} else if (isFileExistsNas) {
					lResponse = Response.ok((Object) lPdfFileNas);
					lResponse.header(LiteralConstants.CONTENT_DISPOSITION, "attachment; " + lPdfFileNas);
					return lResponse.build();
				} else {
					IWorkflowEvent lWorkflowEvent = (IWorkflowEvent) ServiceUtil.getInstance()
							.getBean("GenerateOemSubscriptionPaymentReceipt");
					lWorkflowEvent.execute(lOemSubscriptionDetails);
					lPdfFile = new File(lPdfFilePathNas);
					isFileExists = lPdfFile.exists();
					if (isFileExists) {
						lResponse = Response.ok((Object) lPdfFile);
						lResponse.header(LiteralConstants.CONTENT_DISPOSITION, "attachment; " + lPdfFile);
						return lResponse.build();
					} else {
						return null;
					}
				}

			}
		} catch (SystemException syex) {
			LOGGER.fatal("SystemException in getOemSubscriptionPaymentReceipt : ", syex);
			lResponse = Response.serverError();
			return lResponse.build();
		} catch (Exception ex) {
			LOGGER.fatal("Exception in getOemSubscriptionPaymentReceipt : ", ex);
			lResponse = Response.serverError();
			return lResponse.build();
		}

		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving in getOemSubscriptionPaymentReceipt : ");
		}

		lResponse = Response.status(404);
		return lResponse.build();
	}

	@Override
	public int getOemSubscriptionInvoiceNumber() throws Exception {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getOemSubscriptionInvoiceNumber");

		int lOemSubscriptionInvoiceNumber = 0;
		String lSelectForUpdateQuery = "select `value` from configproperties where `key` = ? FOR UPDATE";
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		List<String> lInputParamList = new ArrayList<>();
		lInputParamList.add("GEM_OEM_SUBSCRIPTION_INVOICE_NUMBER");
		List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lSelectForUpdateQuery,
				lInputParamList);
		if (StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null && lDataList.get(0).get("value") != null) {
			lOemSubscriptionInvoiceNumber = Integer.parseInt(lDataList.get(0).get("value").toString());
			LoggerUtility.printDebugLog(LOGGER, "lOemSubscriptionInvoiceNumber : %s", lOemSubscriptionInvoiceNumber);
			String lUpdateReceiptNumberQuery = "update configproperties set `value` = ? where `key` = ? limit 1";
			List<String> lInputParamReceiptNumbeList = new ArrayList<>();
			lOemSubscriptionInvoiceNumber += 1;
			lInputParamReceiptNumbeList.add("" + lOemSubscriptionInvoiceNumber);
			lInputParamReceiptNumbeList.add("GEM_OEM_SUBSCRIPTION_INVOICE_NUMBER");
			LMDataAccessObject lAccessObject = new LMDataAccessObject();
			int lResult = lAccessObject.executeUpdate(lUpdateReceiptNumberQuery, lInputParamReceiptNumbeList);
			if (lResult != 1)
				throw new SystemException("925", "");
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving getOemSubscriptionInvoiceNumber : lReceiptNumber : %s",
				lOemSubscriptionInvoiceNumber);
		return lOemSubscriptionInvoiceNumber;
	}

	@Override
	public JSONObject getOemSubscriptionDetailsByArxId(String pOemSubscriptionDetailsId) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering in getOemSubscriptionDetailsByArxId : pOemSubscriptionDetailsId : %s",
				pOemSubscriptionDetailsId);

		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pOemSubscriptionDetailsId)) {
			try {
				JSONArray lOemSubscriptionDetails = this
						.fetchOemSubscriptionDetailsByArxIdFromDB(pOemSubscriptionDetailsId);
				if (lOemSubscriptionDetails != null) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
					lResponse.put("data", lOemSubscriptionDetails);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No Data Found for the seller");
					lResponse.put("data", new JSONArray());
				}
			} catch (SystemException e) {
				LOGGER.fatal("Exception while fetching oem subscription details");
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error while fetching oem subscription details");
			}
		} else {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid oem subscription details id");
		}
		return lResponse;
	}

	private JSONArray fetchOemSubscriptionDetailsByArxIdFromDB(String pSellerArxId) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering in fetchOemSubscriptionDetailsByArxIdFromDB : pOemSubscriptionDetailsId : %s", pSellerArxId);

		JSONArray lOemSubscriptionDetailsArray = null;
		try {

			String lOemSubscriptionDetailsQuery = QueryHelper.getQueryByName("select_oem_subscription_details_by_arx_id");
			List<String> lOemSubscriptionDetailsQueryParam = new ArrayList<>();
			lOemSubscriptionDetailsQueryParam.add(LiteralConstants.SUCCESS);
			lOemSubscriptionDetailsQueryParam.add(pSellerArxId);
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lOemSubscriptionDetailsQuery,
					lOemSubscriptionDetailsQueryParam);

			if (StringUtils.isNotEmpty(lDataList)) {
				lOemSubscriptionDetailsArray = new JSONArray();
				JSONObject lOemSubscriptionDetails = null;
				for (HashMap<String, Object> lResultRow : lDataList) {
					lOemSubscriptionDetails = new JSONObject();
					if (lResultRow.get(LiteralConstants.OEM_SUBSCRIPTION_ID) != null)
						lOemSubscriptionDetails.put(LiteralConstants.OEM_SUBSCRIPTION_ID,
								EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(
										lResultRow.get(LiteralConstants.OEM_SUBSCRIPTION_ID).toString(),
										FMT_SECRET_KEY)));
					if (lResultRow.get(LiteralConstants.SUBSCRIPTION_TYPE) != null)
						lOemSubscriptionDetails.put(LiteralConstants.SUBSCRIPTION_TYPE,
								lResultRow.get(LiteralConstants.SUBSCRIPTION_TYPE).toString());

					if (lResultRow.get("amount") != null)
						lOemSubscriptionDetails.put("subscription_amount_paid",
								new BigDecimal(lResultRow.get("amount").toString())
										.setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());

					if (lResultRow.get(LiteralConstants.SUBSCRIPTION_START_DATE) != null)
						lOemSubscriptionDetails.put(LiteralConstants.SUBSCRIPTION_START_DATE,
								(Date) lResultRow.get(LiteralConstants.SUBSCRIPTION_START_DATE));

					if (lResultRow.get(LiteralConstants.SUBSCRIPTION_END_DATE) != null)
						lOemSubscriptionDetails.put(LiteralConstants.SUBSCRIPTION_END_DATE,
								(Date) lResultRow.get(LiteralConstants.SUBSCRIPTION_END_DATE));

					if (lResultRow.get(LiteralConstants.INVOICE_NUMBER) != null)
						lOemSubscriptionDetails.put(LiteralConstants.INVOICE_NUMBER,
								lResultRow.get(LiteralConstants.INVOICE_NUMBER).toString());

					lOemSubscriptionDetailsArray.put(lOemSubscriptionDetails);
				}

			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in fetchOemSubscriptionDetailsFromDB : ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		}

		return lOemSubscriptionDetailsArray;
	}

	// GEMFMT-1878
	@Override
	public JSONObject getOemTdsFy(String pRequestData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getOemTdsFy pRequestData : %s", pRequestData);
		JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequestData);
			final String lArxSellerId = lRequest.optString(ARX_SELLER_ID);
			if (StringUtils.isNotBlank(lArxSellerId)) {
				final String lSelectOrderQuery = QueryHelper.getQueryByName("select_tds_fy_oem_seller_dashboard_tds");
				final List<String> lInputParam = new ArrayList<>();
				lInputParam.add(lArxSellerId);
				lInputParam.add(LiteralConstants.SUCCESS);
				lInputParam.add(OEM_TDS_CUTOFF);
				final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				final List<HashMap<String, Object>> lSelectQueryResult = lmDataAccessObject
						.fetchValues(lSelectOrderQuery, lInputParam);
				if (lSelectQueryResult != null) {
					final List<String> oemTdsFyList = new ArrayList<>();
					for (final HashMap<String, Object> lMap : lSelectQueryResult) {
						oemTdsFyList.add(lMap.get("financial_year").toString());
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put("tds_fy", oemTdsFyList);
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put("tds_fy",
							Collections.singletonList(DateUtility.getFinancialYearFromDateWithoutDate(new Date())));
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid/Missing arx seller id");
			}

		} catch (Exception e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getOemTdsFy ::  ", e1);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving in getOemTdsFy pRequestData : %s", pRequestData);

		return lResponse;
	}

	@Override
	public Response getOemTdsCertificate(String pOemSubscriptionId) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getOemTdsCertificate : %s", pOemSubscriptionId);
		ResponseBuilder lResponse;
		final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			final String lOemSubscriptionId = AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(pOemSubscriptionId),
					FMT_SECRET_KEY);
			final String lTdsDocumentQuery = QueryHelper
					.getQueryByName("select_tds_certificate_document_path_by_oem_subscription_details_id");
			final List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(lOemSubscriptionId);
			final List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lTdsDocumentQuery,
					lQueryParam);
			if (StringUtils.isNotEmpty(lDataList)) {
				final HashMap<String, Object> lResultRow = lDataList.get(0);
				if (lResultRow.get(LiteralConstants.TDS_CERTIFICATE_PATH) != null) {
					final String lTDSRequestDocPath = lResultRow.get(LiteralConstants.TDS_CERTIFICATE_PATH).toString();
					if (StringUtils.isNotBlank(lTDSRequestDocPath)) {
						final File lPdfFile = new File(lTDSRequestDocPath);
						final boolean isFileExists = lPdfFile.exists();
						if (isFileExists) {
							lResponse = Response.ok((Object) lPdfFile);
							lResponse.header(LiteralConstants.CONTENT_DISPOSITION, "attachment; " + lPdfFile);
							return lResponse.build();
						}
					}
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getOemTdsCertificate :: ", e);
			lResponse = Response.serverError();
			return lResponse.build();
		}
		lResponse = Response.status(404);
		return lResponse.build();
	}

	@Override
	public JSONObject getOemFyTdsDetails(String pRequestData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getOemFyTdsDetails pRequestData : %s", pRequestData);
		System.out.printf("Entering in getOemFyTdsDetails pRequestData : %s", pRequestData);
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequestData);
			final String lArxSellerId = lRequest.optString(ARX_SELLER_ID);
			final String lOemFY = lRequest.optString("financial_year");
			if (StringUtils.isNotBlank(lArxSellerId) || StringUtils.isNotBlank(lOemFY)) {
				final String lSelectOrderQuery = QueryHelper
						.getQueryByName("select_invoice_number_and_subscription_type_for_oem_tds");
				final List<String> lInputParam = new ArrayList<>();
				lInputParam.add(lArxSellerId);
				lInputParam.add(LiteralConstants.SUCCESS);
				lInputParam.add(OEM_TDS_CUTOFF);
				lInputParam.add(lOemFY);
				final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				final List<HashMap<String, Object>> lSelectQueryResult = lmDataAccessObject
						.fetchValues(lSelectOrderQuery, lInputParam);
				System.out.printf("TDS OEM Query result",lSelectQueryResult);
				if (lSelectQueryResult != null) {
					JSONObject lDataJson;
					final JSONArray lData = new JSONArray();
					for (final HashMap<String, Object> lMap : lSelectQueryResult) {
						lDataJson = new JSONObject();
						lDataJson.put(LiteralConstants.INVOICE_NUMBER, lMap.get(LiteralConstants.INVOICE_NUMBER));
						lDataJson.put(LiteralConstants.SUBSCRIPTION_TYPE, lMap.get(LiteralConstants.SUBSCRIPTION_TYPE));
						lDataJson.put("upload_status",
								lMap.get(LiteralConstants.TDS_CERTIFICATE_PATH) != null ? "uploaded" : "not_uploaded");
						lDataJson.put("oem_subscription_id", lMap.get(LiteralConstants.OEM_SUBSCRIPTION_ID));
						final String lOemSubscriptionId = EncryptionUtility.doBase64Encode(AESUtility
								.doEncrypt(lMap.get(LiteralConstants.OEM_SUBSCRIPTION_ID).toString(), FMT_SECRET_KEY));
						lDataJson.put("oem_subscription_id_encrypt", lOemSubscriptionId);
						lData.put(lDataJson);
						System.out.printf("TDS OEM Query response lData",lData);

					}
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put("data", lData);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No Data Found for financial year " + lOemFY);
				}

			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid/Missing arx seller id or financial year");
			}

		} catch (Exception e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getOemFyTdsDetails ::  ", e1);
			}
		}
		
		return lResponse;
	}

	@Override
	public JSONObject insertOemEinvoiceData(OemSubscriptionDetails pOemSubscriptionDetails)
			throws JSONException, SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in insertOemEinvoiceData : pOrder : %s", pOemSubscriptionDetails);
		JSONObject lResponse = new JSONObject();
		final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			String lTransactionEinvoiceQuery = QueryHelper.getQueryByName("insert_oem_einvoice");
			String lSellerDetails = ConfigReader.getProperty("invoice_seller_details");
			List<Object> lQueryParams = new ArrayList<>();
			lQueryParams.add(pOemSubscriptionDetails.getPaymentId());
			lQueryParams.add(pOemSubscriptionDetails.getOemSubscriptionDetailsId());
			lQueryParams.add(new Date());
			lQueryParams.add(lSellerDetails);
			lQueryParams.add("NEW");
			int lResult = lmDataAccessObject.executeUpdate(lTransactionEinvoiceQuery, lQueryParams);
			if (lResult == 0) {
				throw new Exception("Unable to insert OEM E-invoice details : " + pOemSubscriptionDetails);
			}
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
		} catch (Exception e) {
			LOGGER.fatal("Exception in insertTransactionEinvoiceData : ", e);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			throw new SystemException("Exception while insertOemEinvoiceData : ", e);
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving insertOemEinvoiceData : insertOemEinvoiceData : %s", pOemSubscriptionDetails);
		return lResponse;
	}

	@Override
	public JSONObject getOemSubscriptionPaymentDetails(final String pInputDetails)
			throws SystemException, JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getOemSubscriptionPaymentDetails pRequest: %s", pInputDetails);

		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pInputDetails);
			final int lStart = lRequest.optInt(LiteralConstants.START);
			final int lNoOfRecords = lRequest.optInt(LiteralConstants.NO_OF_RECORD);
			if (lNoOfRecords == 0 || lStart == 0) {
				throw new SystemException("Invalid/Missing query parameters");
			}
			final List<String> lQueryParam = new ArrayList<>();
			final StringBuilder lFilterQuery = new StringBuilder("");
			final String lFilterString = lRequest.optString(LiteralConstants.FILTER);
			final JSONArray lFilterArray = new JSONArray(lFilterString);
			if (StringUtils.isNotBlank(lFilterString)) {
				lFilterQuery.append(StringUtils.addLeftAndRightPadding("where", 1, 1, " "));
				lFilterQuery.append(QueryHelper.getFilterMap(lFilterArray, lQueryParam));
			}
			final StringBuilder lfetchDetailsQuery = new StringBuilder(50);
			lfetchDetailsQuery.append(QueryHelper.getQueryByName("oem_subscription_payment_details"));
			lfetchDetailsQuery.append(lFilterQuery).append(" limit ").append(lStart - 1).append(",").append(lNoOfRecords);
			final LMDataAccessObject lAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lAccessObject.fetchValues(lfetchDetailsQuery.toString(),
					lQueryParam);
			if (StringUtils.isNotEmpty(lDataList)) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(LiteralConstants.DATA, this.constructOemSubscriptionResponse(lDataList));
				lResponse.put(LiteralConstants.NO_OF_RECORD, lDataList.size());
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.DATA_NOT_FOUND_MSG);
				lResponse.put(LiteralConstants.NO_OF_RECORD, lDataList.size());
			}
		} catch (Exception e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error while fetching the details");
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getSellerBuyerDetailsAsAdmin :: ", e1);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving getOemSubscriptionPaymentDetails lResponse : %s", lResponse);
		return lResponse;
	}

	@SuppressWarnings("unused")
	private JSONArray constructOemSubscriptionResponse(final List<HashMap<String, Object>> lDataList) throws Exception {
		final JSONArray lJsonArray = new JSONArray();
		JSONObject lResponseJson;

		for (final HashMap<String, Object> lResultRow : lDataList) {
			lResponseJson = JSONUtility.getEmptyJSONObject();
			String lPaymentId;
			String lRequestDate;
			String lBankTransactionId;
			String lSubscriptionID = lResultRow.get("oem_subscription_details_id").toString();
			String lAmount;
			String lTransactionDate;
			String lCgst;
			String lSgst;
			String lIgst;
			String lInvoiceNumber;
			String lTdsCertificateDocumentUrl;
			JSONObject lSellerAddress = new JSONObject(lResultRow.get("SELLER_ADDRESS").toString());
			String lState;
			String lGstin;
			String lOemName;
			String lArxSellerId;
			String lIrnNo;
			String lAckNo;
			String lAckDate;
			String lSubscriptionStartDate;
			String lSubscriptionEndDate;
			String lInvoiceDownloadUrl;
			String lTdsAmount;
			String lCompId;
			String lTanNumber;

			String lFulfilmentBaseUrl = ConfigReader.getProperty("FulfilmentBaseURL");

			String lEncryptedOemId = EncryptionUtility
					.doBase64Encode(AESUtility.doEncrypt(lSubscriptionID, ConfigReader.getProperty("FMT_SECRET_KEY")));

			if (lResultRow.get("PAYMENT_ID") != null) {
				lPaymentId = lResultRow.get("PAYMENT_ID").toString();
				lResponseJson.put("PAYMENT_ID", lPaymentId);
			}
			lRequestDate = lResultRow.get("REQUEST_DATE").toString();
			lResponseJson.put("REQUEST_DATE", lRequestDate);
			if (lResultRow.get("BANK_TRANSACTION_ID") != null) {
				lBankTransactionId = lResultRow.get("BANK_TRANSACTION_ID").toString();
				lResponseJson.put("BANK_TRANSACTION_ID", lBankTransactionId);
			}
			lAmount = lResultRow.get("AMOUNT").toString();
			lResponseJson.put("AMOUNT", lAmount);
			lTransactionDate = lResultRow.get("TRANSACTION_DATE").toString();
			lResponseJson.put("TRANSACTION_DATE", lTransactionDate);
			if (lResultRow.get("CGST") != null) {
				lCgst = lResultRow.get("CGST").toString();
				lResponseJson.put("CGST", lCgst);
			}
			if (lResultRow.get("SGST") != null) {
				lSgst = lResultRow.get("SGST").toString();
				lResponseJson.put("SGST", lSgst);
			}
			if (lResultRow.get("IGST") != null) {
				lIgst = lResultRow.get("IGST").toString();
				lResponseJson.put("IGST", lIgst);
			}
			if (lResultRow.get("invoice_number") != null) {
				lInvoiceNumber = lResultRow.get("invoice_number").toString();
				lResponseJson.put("invoice_number", lInvoiceNumber);
			}
			lState = lSellerAddress.getString("state");
			lResponseJson.put("state", lState);
			lGstin = lSellerAddress.getString("gstin");
			lResponseJson.put("gstin", lGstin);
			lOemName = lSellerAddress.getString("name");
			lResponseJson.put("name", lOemName);
			lArxSellerId = lResultRow.get("arx_seller_id").toString();
			lResponseJson.put("arx_seller_id", lArxSellerId);
			if (lResultRow.get("IRN_NO") != null) {
				lIrnNo = lResultRow.get("IRN_NO").toString();
				lResponseJson.put("IRN_NO", lIrnNo);
			}
			if (lResultRow.get("ACK_NO") != null) {
				lAckNo = lResultRow.get("ACK_NO").toString();
				lResponseJson.put("ACK_NO", lAckNo);
			}
			if (lResultRow.get("ACK_DATE") != null) {
				lAckDate = lResultRow.get("ACK_DATE").toString();
				lResponseJson.put("ACK_DATE", lAckDate);
			}
			if (lResultRow.get("subscription_start_date") != null) {
				lSubscriptionStartDate = lResultRow.get("subscription_start_date").toString();
				lResponseJson.put("subscription_start_date", lSubscriptionStartDate);
			}
			if (lResultRow.get("subscription_end_date") != null) {
				lSubscriptionEndDate = lResultRow.get("subscription_end_date").toString();
				lResponseJson.put("subscription_end_date", lSubscriptionEndDate);
			}
			lInvoiceDownloadUrl = lFulfilmentBaseUrl + "fds?OEMSubscriptionNumber=" + lEncryptedOemId;
			lResponseJson.put("oem_invoice_download_url", lInvoiceDownloadUrl);

			if (lResultRow.get("tds_certificate_document_path") != null) {
				lTdsCertificateDocumentUrl = lFulfilmentBaseUrl + "fds?OemTDSCertificate=" + lEncryptedOemId;
				lResponseJson.put("tds_certificate_download_url", lTdsCertificateDocumentUrl);
			}
			if (lResultRow.get("tds_amount") != null) {
				lTdsAmount = lResultRow.get("tds_amount").toString();
				lResponseJson.put("tds_amount", lTdsAmount);
			}
			if (lResultRow.get("tan_number") != null) {
				lTanNumber = lResultRow.get("tan_number").toString();
				lResponseJson.put("tan_number", lTanNumber);
			}
			if (!lSubscriptionID.isEmpty()) {
				lResponseJson.put("business_cockpit_subscription_no", lSubscriptionID);
			}
			JSONObject lArxResponse = ArxUtility.getUserDetailsByArxUserId(lArxSellerId);
			if (JSONUtility.isSuccessResponse(lArxResponse)) {
				JSONObject lArxData = lArxResponse.optJSONObject("arx_data");
				if (lArxData != null) {
					JSONArray lJsonEntityDetailsArray = lArxData.optJSONArray("entityDetails");
					if (lJsonEntityDetailsArray != null) {
						for (int i = 0; i < lJsonEntityDetailsArray.length(); i++) {
							JSONObject lEntityJson = lJsonEntityDetailsArray.optJSONObject(i);
							if ("SellerOrg".equals(lEntityJson.optString("parentId"))) {
								lCompId = lEntityJson.optString("entity");
								lResponseJson.put("comp_id", lCompId);
								if (lEntityJson.has("entityEnv")
										&& !JSONUtility.isValueBlank(lEntityJson, "entityEnv")) {
									JSONObject lEntityEnv = lEntityJson.getJSONObject("entityEnv");
									if (lEntityEnv.has("gem_seller_id")) {
										lResponseJson.put("gem_seller_id", lEntityEnv.optString("gem_seller_id"));
									}
								}
							}
						}
					}
				}
			}
			lJsonArray.put(lResponseJson);
		}
		return lJsonArray;
	}
	
	
	@Override
	public JSONObject hasNoOemSubscription(String pInputDetails) throws SystemException,JSONException {
		LoggerUtility.printDebugLog(LOGGER,	"Entering in hasNoOemSubscription : pInputDetails  : %s",pInputDetails);
		JSONObject isNotSuscribed = new JSONObject();
		JSONObject lRequestJson = new JSONObject(pInputDetails);
		final LMDataAccessObject pDataAccessObj = new LMDataAccessObject();
//		if (lRequestJson != null && lRequestJson.has("auth_token")) {
			if (lRequestJson != null) {

			/*
			 * if (StringUtils.isNotBlank(lRequestJson.getString("auth_token")) &&
			 * lRequestJson.getString("auth_token").equalsIgnoreCase(FMT_AUTH_TOKEN)) {
			 */
				if (lRequestJson != null && lRequestJson.has("arx_seller_id")) {
					String lArxSellerId =lRequestJson.getString("arx_seller_id");
					try {
						JSONObject lResponse = new JSONObject();
						final String lOemSubscriptionDetails = QueryHelper.getQueryByName("get_oem_subscription_details");
						List<String> lInputParam = new ArrayList<>();
						lInputParam.add(lArxSellerId);
						lInputParam.add("Y");
						final List<HashMap<String, Object>> lDataList = pDataAccessObj.fetchValues(lOemSubscriptionDetails,lInputParam);
						if ( lDataList == null || lDataList.isEmpty()) {
							isNotSuscribed.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							isNotSuscribed.put("isNotSuscribedFlag",true);
						}
						else {
							isNotSuscribed.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							isNotSuscribed.put("isNotSuscribedFlag",false);
						}
					} catch (Exception e) {
						isNotSuscribed.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						isNotSuscribed.put("isNotSuscribedFlag",false); 
						LOGGER.fatal("Exception in hasNoOemSubscription : ", e);
						throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
					}
				}
				
			//}
		}
		return isNotSuscribed;
	}
}
