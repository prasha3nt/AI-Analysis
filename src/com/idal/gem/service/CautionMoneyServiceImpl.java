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
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

import javax.ws.rs.core.MediaType;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.ICautionMoneyService;
import com.idal.gem.tools.ArxUtility;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.EncryptionUtility;
import com.idal.gem.tools.JSONUtility;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;
import com.polaris.tools.WebServiceUtil;
import com.sun.jersey.api.client.ClientResponse;
import com.sun.jersey.api.client.ClientResponse.Status;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class CautionMoneyServiceImpl implements ICautionMoneyService {
	private static final Logger logger = LogManager.getLogger(CautionMoneyServiceImpl.class.getName());

	@Override
	public JSONObject getBankList(String pUserDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getBankList : " + pUserDetails);
		}
		JSONObject lResponse = new JSONObject();
		try {
			if (StringUtils.isNotBlank(pUserDetails)) {
				JSONObject lInputJson = new JSONObject(pUserDetails);
				Long lTimeStamp = new Date().getTime();
				JSONObject lRequestJSON = new JSONObject();
				JSONObject lDataJSON = new JSONObject();
				lDataJSON.put("bankName", "");
				lDataJSON.put("requestId", lTimeStamp.toString());
				lRequestJSON.put("data", lDataJSON);
				lRequestJSON.put("EMAILID", lInputJson.getString("seller_email_id"));
				lRequestJSON.put("SELLERNAME", lInputJson.getString("seller_name"));
				lRequestJSON.put("SELLERID", lInputJson.getString("seller_org_id"));
				lRequestJSON.put("CLIENT_ID", "FMT");
				lRequestJSON.put("TIMESTAMP", lTimeStamp.toString());
				lRequestJSON.put("REQUEST_TYPE", "BANKLIST");

				StringBuilder lCheckSumInputString = new StringBuilder();
				lCheckSumInputString.append("BANKLIST");
				lCheckSumInputString.append("FMT");
				lCheckSumInputString.append(ConfigReader.getProperty("paymentSystemInvoicePushcheckSumConstant"));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lInputJson.getString("seller_email_id"));
				lCheckSumInputString.append(lInputJson.getString("seller_org_id"));
				lCheckSumInputString.append(lInputJson.getString("seller_name"));

				String lEncryptedChecksumString = EncryptionUtility.generateSHA256(lCheckSumInputString.toString());
				lRequestJSON.put("CHECKSUM", lEncryptedChecksumString);
				if (logger.isDebugEnabled())
					logger.debug("getBankList : lRequestJSON : " + lRequestJSON.toString());
				ClientResponse response = WebServiceUtil.getClientResponse(
						ConfigReader.getProperty("PAYMENT_CM_BANK_LIST_URL"), lRequestJSON.toString(),
						MediaType.APPLICATION_JSON);
				if (response.getStatus() == Status.OK.getStatusCode()) {
					JSONObject lResponseJSON = new JSONObject(response.getEntity(String.class));
					if (logger.isDebugEnabled())
						logger.debug("getBankList : lResponseJSON : " + lResponseJSON.toString());
					int lResponseCode = lResponseJSON.getInt("responseCode");
					if (lResponseCode == Status.OK.getStatusCode()) {
						lResponse.put("bank_data",
								lResponseJSON.getJSONObject("serviceresponse").getJSONArray("bankData"));
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid getBankList ");
			}
		} catch (Exception e) {
			logger.fatal("Exception in getBankList : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in getBankList : ", e1);
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving getBankList : lResponse : " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject createAccount(String pBankDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in createAccount : " + pBankDetails);
		}
		JSONObject lResponse = new JSONObject();
		try {
			if (StringUtils.isNotBlank(pBankDetails)) {
				JSONObject lInputJson = new JSONObject(pBankDetails);
				Long lTimeStamp = new Date().getTime();
				Date ldate = new Date();
				SimpleDateFormat lDateFor = new SimpleDateFormat("dd-MM-YYYY HH-mm-ss");
				String lcreatedDate = lDateFor.format(ldate);
				JSONObject lRequestJSON = new JSONObject();
				JSONObject lDataJSON = new JSONObject();
				lDataJSON.put("sellerId", lInputJson.getString("seller_org_id"));
				lDataJSON.put("mobileNo", lInputJson.getString("seller_contact_no"));
				// GEMMISC-834 starts
				String lSellerThresholdLimit = ConfigReader.getProperty("CM_NEW_THRESHOLD_BASE_LIMIT");
				logger.debug("createAccount : lSellerThresholdLimit : " + lSellerThresholdLimit);
				// GEMMISC-834 ENDS
				JSONObject lSellerThresholdJson = this
						.getSellerThresholdLimitByArxId(lInputJson.getString("arx_user_id"));
				if (JSONUtility.isSuccessResponse(lSellerThresholdJson) && lSellerThresholdJson.has("threshold_limit")
						&& StringUtils.isNotBlank(lSellerThresholdJson.getString("threshold_limit"))) {
					lSellerThresholdLimit = lSellerThresholdJson.getString("threshold_limit");
					logger.debug("createAccount : lSellerThresholdJson after getting ARX : " + lSellerThresholdLimit);
				}
				lDataJSON.put("sellerThreshHoldLimit", lSellerThresholdLimit);
				lDataJSON.put("createdDate", lcreatedDate);
				lDataJSON.put("requestId", lTimeStamp.toString());

				lRequestJSON.put("MERCHANTID", lInputJson.getString("merchant_id"));
				lRequestJSON.put("data", lDataJSON);
				lRequestJSON.put("BANKNAME", lInputJson.getString("bank_name"));
				lRequestJSON.put("EMAILID", lInputJson.getString("seller_email_id"));
				lRequestJSON.put("SELLERNAME", lInputJson.getString("seller_name"));
				lRequestJSON.put("SELLERID", lInputJson.getString("seller_org_id"));
				lRequestJSON.put("CLIENT_ID", "FMT");
				lRequestJSON.put("TIMESTAMP", lTimeStamp.toString());
				lRequestJSON.put("REQUEST_TYPE", "ACCOUNTCREATION");

				StringBuilder lCheckSumInputString = new StringBuilder();
				lCheckSumInputString.append("ACCOUNTCREATION");
				lCheckSumInputString.append("FMT");
				lCheckSumInputString.append(ConfigReader.getProperty("paymentSystemInvoicePushcheckSumConstant"));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lInputJson.getString("merchant_id"));
				lCheckSumInputString.append(lInputJson.getString("bank_name"));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lInputJson.getString("seller_email_id"));
				lCheckSumInputString.append(lInputJson.getString("seller_org_id"));
				lCheckSumInputString.append(lInputJson.getString("seller_name"));

				String lEncryptedChecksumString = EncryptionUtility.generateSHA256(lCheckSumInputString.toString());
				lRequestJSON.put("CHECKSUM", lEncryptedChecksumString);
				if (logger.isDebugEnabled())
					logger.debug("createAccount : lRequestJSON : " + lRequestJSON.toString());
				ClientResponse response = WebServiceUtil.getClientResponse(
						ConfigReader.getProperty("PAYMENT_CM_CREATE_ACCOUNT_URL"), lRequestJSON.toString(),
						MediaType.APPLICATION_JSON);
				if (response.getStatus() == Status.OK.getStatusCode()) {
					JSONObject lResponseJSON = new JSONObject(response.getEntity(String.class));
					if (logger.isDebugEnabled())
						logger.debug("createAccount : lResponseJSON : " + lResponseJSON.toString());
					int lResponseCode = lResponseJSON.getInt("responseCode");
					if (lResponseCode == Status.OK.getStatusCode()) {
						if (lResponseJSON.getJSONObject("serviceresponse").has("sellerThresholdLimit"))
							lResponse.put("seller_threshold_limit",
									lResponseJSON.getJSONObject("serviceresponse").get("sellerThresholdLimit"));
						if (lResponseJSON.getJSONObject("serviceresponse").has("sellerAccountNo"))
							lResponse.put("seller_account_no",
									lResponseJSON.getJSONObject("serviceresponse").get("sellerAccountNo"));
						if (lResponseJSON.getJSONObject("serviceresponse").has("ifscCode"))
							lResponse.put("ifsc_code", lResponseJSON.getJSONObject("serviceresponse").get("ifscCode"));
						lResponse.put("seller_email_id", lInputJson.getString("seller_email_id"));
						MailNotificationUtility.cmAccountCreationNotification(lResponse);
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
					} else if (lResponseCode == 502) {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
								lResponseJSON.getJSONObject("serviceresponse").getString("errorResponse"));
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid createAccount ");
			}
		} catch (Exception e) {
			logger.fatal("Exception in createAccount : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in createAccount : ", e1);
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving createAccount : lResponse : " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject getAccountManagement(String pAcountDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getAccountManagement : " + pAcountDetails);
		}
		JSONObject lResponse = new JSONObject();
		try {
			if (StringUtils.isNotBlank(pAcountDetails)) {
				JSONObject lInputJson = new JSONObject(pAcountDetails);
				Long lTimeStamp = new Date().getTime();

				JSONObject lRequestJSON = new JSONObject();
				JSONObject lDataJSON = new JSONObject();
				lDataJSON.put("sellerAccountNo", lInputJson.getString("seller_account_no"));
				lDataJSON.put("requestId", lTimeStamp.toString());

				lRequestJSON.put("MERCHANTID", lInputJson.getString("merchant_id"));
				lRequestJSON.put("data", lDataJSON);
				lRequestJSON.put("BANKNAME", lInputJson.getString("bank_name"));
				lRequestJSON.put("EMAILID", lInputJson.getString("seller_email_id"));
				lRequestJSON.put("SELLERNAME", lInputJson.getString("seller_name"));
				lRequestJSON.put("SELLERID", lInputJson.getString("seller_org_id"));
				lRequestJSON.put("CLIENT_ID", "FMT");
				lRequestJSON.put("TIMESTAMP", lTimeStamp.toString());
				lRequestJSON.put("REQUEST_TYPE", "SELLERACCOUNTMGT");

				StringBuilder lCheckSumInputString = new StringBuilder();
				lCheckSumInputString.append("SELLERACCOUNTMGT");
				lCheckSumInputString.append("FMT");
				lCheckSumInputString.append(ConfigReader.getProperty("paymentSystemInvoicePushcheckSumConstant"));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lInputJson.getString("merchant_id"));
				lCheckSumInputString.append(lInputJson.getString("bank_name"));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lInputJson.getString("seller_email_id"));
				lCheckSumInputString.append(lInputJson.getString("seller_org_id"));
				lCheckSumInputString.append(lInputJson.getString("seller_name"));

				String lEncryptedChecksumString = EncryptionUtility.generateSHA256(lCheckSumInputString.toString());
				lRequestJSON.put("CHECKSUM", lEncryptedChecksumString);
				if (logger.isDebugEnabled())
					logger.debug("getAccountManagement : lRequestJSON : " + lRequestJSON.toString());
				ClientResponse response = WebServiceUtil.getClientResponse(
						ConfigReader.getProperty("PAYMENT_CM_SELLER_ACCOUNT_MANAGEMENT_URL"), lRequestJSON.toString(),
						MediaType.APPLICATION_JSON);
				if (response.getStatus() == Status.OK.getStatusCode()) {
					JSONObject lResponseJSON = new JSONObject(response.getEntity(String.class));
					if (logger.isDebugEnabled())
						logger.debug("getAccountManagement : lResponseJSON : " + lResponseJSON.toString());
					int lResponseCode = lResponseJSON.getInt("responseCode");
					if (lResponseCode == Status.OK.getStatusCode()) {
						lResponse.put("redirect_url",
								lResponseJSON.getJSONObject("serviceresponse").get("redirectUrl"));
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid Account Details in getAccountManagement");
			}
		} catch (Exception e) {
			logger.fatal("Exception in getAccountManagement : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in getAccountManagement : ", e1);
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving getAccountManagement : lResponse : " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject getBalanceEnquiry(String pAcountDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getBalanceEnquiry : " + pAcountDetails);
		}
		JSONObject lResponse = new JSONObject();
		try {
			if (StringUtils.isNotBlank(pAcountDetails)) {
				JSONObject lInputJson = new JSONObject(pAcountDetails);
				Long lTimeStamp = new Date().getTime();

				JSONObject lRequestJSON = new JSONObject();
				JSONObject lDataJSON = new JSONObject();
				lDataJSON.put("sellerAccountNo", lInputJson.getString("seller_account_no"));
				lDataJSON.put("requestId", lTimeStamp.toString());
				if (lInputJson.has("threshold_limit")) {
					lDataJSON.put("thresholdlimit", lInputJson.getString("threshold_limit"));
				}

				lRequestJSON.put("MERCHANTID", lInputJson.getString("merchant_id"));
				lRequestJSON.put("data", lDataJSON);
				lRequestJSON.put("BANKNAME", lInputJson.getString("bank_name"));
				lRequestJSON.put("EMAILID", lInputJson.getString("seller_email_id"));
				lRequestJSON.put("SELLERNAME", lInputJson.getString("seller_name"));
				lRequestJSON.put("SELLERID", lInputJson.getString("seller_org_id"));
				lRequestJSON.put("CLIENT_ID", "FMT");
				lRequestJSON.put("TIMESTAMP", lTimeStamp.toString());
				lRequestJSON.put("REQUEST_TYPE", "BALANCEENQUIRY");

				StringBuilder lCheckSumInputString = new StringBuilder();
				lCheckSumInputString.append("BALANCEENQUIRY");
				lCheckSumInputString.append("FMT");
				lCheckSumInputString.append(ConfigReader.getProperty("paymentSystemInvoicePushcheckSumConstant"));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lInputJson.getString("merchant_id"));
				lCheckSumInputString.append(lInputJson.getString("bank_name"));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lInputJson.getString("seller_email_id"));
				lCheckSumInputString.append(lInputJson.getString("seller_org_id"));
				lCheckSumInputString.append(lInputJson.getString("seller_name"));

				String lEncryptedChecksumString = EncryptionUtility.generateSHA256(lCheckSumInputString.toString());
				lRequestJSON.put("CHECKSUM", lEncryptedChecksumString);
				if (logger.isDebugEnabled())
					logger.debug("getBalanceEnquiry : lRequestJSON : " + lRequestJSON.toString());
				ClientResponse response = WebServiceUtil.getClientResponse(
						ConfigReader.getProperty("PAYMENT_CM_SELLER_BALANCE_ENQUIRY_URL"), lRequestJSON.toString(),
						MediaType.APPLICATION_JSON);
				if (response.getStatus() == Status.OK.getStatusCode()) {
					JSONObject lResponseJSON = new JSONObject(response.getEntity(String.class));
					if (logger.isDebugEnabled())
						logger.debug("getBalanceEnquiry : lResponseJSON : " + lResponseJSON.toString());
					int lResponseCode = lResponseJSON.getInt("responseCode");
					if (lResponseCode == Status.OK.getStatusCode()) {
						lResponse.put("seller_account_no",
								lResponseJSON.getJSONObject("serviceresponse").get("sellerAccountNo"));
						lResponse.put("seller_account_balance",
								lResponseJSON.getJSONObject("serviceresponse").get("accountBalance"));
						lResponse.put("request_id", lResponseJSON.getJSONObject("serviceresponse").get("requestId"));
						lResponse.put("status", lResponseJSON.getJSONObject("serviceresponse").get("status"));
						if (lResponseJSON.getJSONObject("serviceresponse").has("thresholdlimit")) {
							lResponse.put("threshold_limit",
									lResponseJSON.getJSONObject("serviceresponse").get("thresholdlimit"));
						}
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid Account Details in getBalanceEnquiry");
			}
		} catch (Exception e) {
			logger.fatal("Exception in getBalanceEnquiry : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in getBalanceEnquiry : ", e1);
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving getBalanceEnquiry : lResponse : " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject getEntity(String pArxUserId) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getEntity : pArxUserId : " + pArxUserId);
		}
		JSONObject lResponse = new JSONObject();
		try {
			if (StringUtils.isNotBlank(pArxUserId)) {
				JSONObject lInputJson = new JSONObject(pArxUserId);
				JSONObject lArxResponseJSON = ArxUtility.getUserDetailsByArxUserId(lInputJson.getString("arx_user_id"));
				if (JSONUtility.isSuccessResponse(lArxResponseJSON)) {
					JSONArray lJsonEntityDetailsArray = lArxResponseJSON.getJSONObject("arx_data")
							.getJSONArray("entityDetails");
					for (int i = 0; i < lJsonEntityDetailsArray.length(); i++) {
						JSONObject lEntityJson = lJsonEntityDetailsArray.getJSONObject(i);
						if (lEntityJson != null && lEntityJson.has("parentId")
								&& StringUtils.isNotBlank(lEntityJson.getString("parentId"))
								&& lEntityJson.getString("parentId").equalsIgnoreCase("SellerOrg")) {
							JSONObject lEntityEnvJson = lEntityJson.getJSONObject("entityEnv");
							if (lEntityEnvJson.has("caution_money") && lEntityEnvJson.get("caution_money") != null
									&& StringUtils.isNotBlank(lEntityEnvJson.getString("caution_money"))) {
								lResponse.put("caution_money",
										new JSONObject(lEntityEnvJson.getString("caution_money")));
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
							} else {
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
							}
							break;
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
						}
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid Arx user id");
			}
		} catch (JSONException e) {
			logger.fatal("Exception in getEntity : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in getEntity : ", e1);
			}
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving getEntity : lResponse : " + lResponse);
		}
		return lResponse;
	}

	private JSONObject getSellerThresholdLimitByArxId(String pArxUserId) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getSellerThresholdLimitByArxId : pArxUserId : " + pArxUserId);
		}
		JSONObject lResponse = new JSONObject();
		double updatedBalance = Double.parseDouble(WorkflowConstants.GEM_ZERO);
		LocalDateTime lAccCreationLocalDate = null;
		boolean isSellerTurnoverPresent = false;
		boolean isExempted = false;
		// GEMPRODSUP-38791 starts
		double lSellerThresholdLimitARX = Double.parseDouble(WorkflowConstants.GEM_ZERO);
		// GEMPRODSUP-38791 ends

		try {
			if (StringUtils.isNotBlank(pArxUserId)) {
				JSONObject lArxResponseJSON = ArxUtility.getUserDetailsByArxUserId(pArxUserId);
				if (JSONUtility.isSuccessResponse(lArxResponseJSON)) {
					JSONArray lJsonEntityDetailsArray = lArxResponseJSON.getJSONObject(LiteralConstants.ARX_DATA)
							.getJSONArray(LiteralConstants.ENTITYDETAILS);
					BigDecimal lSellerTurnOver = new BigDecimal(WorkflowConstants.GEM_ZERO);
					// GEMMISC-834 Starts
					String lSellerAccCreationJson = lArxResponseJSON
							.optString(LiteralConstants.SELLER_ACCOUNT_CREATION_DATE);
					long lSellerAccUnixTimestamp = Long.valueOf(lSellerAccCreationJson);
					logger.debug(
							"getSellerThresholdLimitByArxId : lSellerAccUnixTimestamp : " + lSellerAccUnixTimestamp);
					Instant instant = Instant.ofEpochMilli(lSellerAccUnixTimestamp);
					lAccCreationLocalDate = instant.atZone(ZoneId.systemDefault()).toLocalDateTime();
					logger.debug("getSellerThresholdLimitByArxId : lAccCreationLocalDate : "
							+ lAccCreationLocalDate.toString());
					// GEMMISC-834 ends
					int lAssessmentYear = 0;
					for (int i = 0; i < lJsonEntityDetailsArray.length(); i++) {
						JSONObject lEntityJson = lJsonEntityDetailsArray.getJSONObject(i);
						if (lEntityJson != null && lEntityJson.has(LiteralConstants.PARENTID)
								&& StringUtils.isNotBlank(lEntityJson.getString(LiteralConstants.PARENTID))
								&& lEntityJson.getString(LiteralConstants.PARENTID)
										.equalsIgnoreCase(LiteralConstants.SELLER_ORG)) {
							JSONObject lEntityEnvJson = lEntityJson.getJSONObject(LiteralConstants.ENTITYENV);
							// GEMMISC-834 starts
							if (lEntityEnvJson.has("caution_money") && lEntityEnvJson.get("caution_money") != null
									&& StringUtils.isNotBlank(lEntityEnvJson.getString("caution_money"))) {
								JSONObject lCautionMoneyJson = new JSONObject(
										lEntityEnvJson.getString("caution_money"));
								updatedBalance = Double.parseDouble(lCautionMoneyJson.getString("updatedBalance"));
								logger.debug("getSellerThresholdLimitByArxId : updatedBalance : " + updatedBalance);
								// GEMPRODSUP-38791 starts
								lSellerThresholdLimitARX = Double
										.parseDouble(lCautionMoneyJson.getString("sellerThreshHoldLimit"));
								logger.debug("getSellerThresholdLimitByArxId : lSellerThresholdLimitARX : "
										+ lSellerThresholdLimitARX);
								// GEMPRODSUP-38791 ends
							}
							// GEMMISC-834 ends
							if (lEntityEnvJson != null && lEntityEnvJson.has(LiteralConstants.CONSTITUTION_OF_FIRM)
									&& StringUtils
											.isNotBlank(lEntityEnvJson.getString(LiteralConstants.CONSTITUTION_OF_FIRM))
									&& (lEntityEnvJson.getString(LiteralConstants.CONSTITUTION_OF_FIRM)
											.equalsIgnoreCase(LiteralConstants.NRLM)
											|| lEntityEnvJson.getString(LiteralConstants.CONSTITUTION_OF_FIRM)
													.equalsIgnoreCase(LiteralConstants.GOVERNMENT)
											|| lEntityEnvJson.getString(LiteralConstants.CONSTITUTION_OF_FIRM)
													.equalsIgnoreCase(LiteralConstants.ODOP_NODAL))) {
								isExempted = true;
								lResponse.put(LiteralConstants.THRESHOLD_LIMIT, WorkflowConstants.GEM_ZERO);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
								break;
							} else if (lEntityEnvJson != null && lEntityEnvJson.has(LiteralConstants.REGISTRATION_TYPE)
									&& StringUtils
											.isNotBlank(lEntityEnvJson.getString(LiteralConstants.REGISTRATION_TYPE))
									&& (lEntityEnvJson.getString(LiteralConstants.REGISTRATION_TYPE)
											.equalsIgnoreCase(LiteralConstants.WEAVER)
											|| lEntityEnvJson.getString(LiteralConstants.REGISTRATION_TYPE)
													.equalsIgnoreCase(LiteralConstants.ARTISAN))) {
								isExempted = true;
								lResponse.put(LiteralConstants.THRESHOLD_LIMIT, WorkflowConstants.GEM_ZERO);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
								break;
							} else if (lEntityEnvJson != null && lEntityEnvJson.has(LiteralConstants.SELLER_CLASS)
									&& StringUtils.isNotBlank(lEntityEnvJson.getString(LiteralConstants.SELLER_CLASS))
									&& lEntityEnvJson.getString(LiteralConstants.SELLER_CLASS).contains("fpo")) {
								isExempted = true;
								lResponse.put(LiteralConstants.THRESHOLD_LIMIT, WorkflowConstants.GEM_ZERO);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
								break;
							} else if ((lEntityEnvJson != null && lEntityEnvJson.has(LiteralConstants.IS_MSME_VERIFIED)
									&& StringUtils
											.isNotBlank(lEntityEnvJson.getString(LiteralConstants.IS_MSME_VERIFIED))
									&& lEntityEnvJson.getString(LiteralConstants.IS_MSME_VERIFIED)
											.equalsIgnoreCase(WorkflowConstants.GEM_YES))
									&& (lEntityEnvJson.has(LiteralConstants.MSME_VERIFICATION_DETAILS))) {
								String lStringMsmeVerificationDetails = lEntityEnvJson
										.getString(LiteralConstants.MSME_VERIFICATION_DETAILS);
								JSONObject lMsmeVerificationDetailsJson = new JSONObject(
										lStringMsmeVerificationDetails);
								if (lMsmeVerificationDetailsJson != null
										&& lMsmeVerificationDetailsJson.has(LiteralConstants.GENDER)
										&& StringUtils.isNotBlank(
												lMsmeVerificationDetailsJson.getString(LiteralConstants.GENDER))
										&& lMsmeVerificationDetailsJson.getString(LiteralConstants.GENDER)
												.equalsIgnoreCase(LiteralConstants.FEMALE)) {
									isExempted = true;
									lResponse.put(LiteralConstants.THRESHOLD_LIMIT, WorkflowConstants.GEM_ZERO);
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
									break;
								} else if (lMsmeVerificationDetailsJson != null
										&& lMsmeVerificationDetailsJson.has(LiteralConstants.SOCIAL_CATEGORY)
										&& StringUtils.isNotBlank(lMsmeVerificationDetailsJson
												.getString(LiteralConstants.SOCIAL_CATEGORY))
										&& (lMsmeVerificationDetailsJson.getString(LiteralConstants.SOCIAL_CATEGORY)
												.equalsIgnoreCase(LiteralConstants.SC)
												|| lMsmeVerificationDetailsJson
														.getString(LiteralConstants.SOCIAL_CATEGORY)
														.equalsIgnoreCase(LiteralConstants.ST))) {
									isExempted = true;
									lResponse.put(LiteralConstants.THRESHOLD_LIMIT, WorkflowConstants.GEM_ZERO);
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
									break;
								}
							}
							// GEMMISC-1750 starts
							else if (lEntityEnvJson != null && lEntityEnvJson.has(LiteralConstants.IS_DIVYANG_SELLER)
									&& StringUtils
											.isNotBlank(lEntityEnvJson.getString(LiteralConstants.IS_DIVYANG_SELLER))
									&& lEntityEnvJson.getString(LiteralConstants.IS_DIVYANG_SELLER).contains("Y")) {
								isExempted = true;
								lResponse.put(LiteralConstants.THRESHOLD_LIMIT, WorkflowConstants.GEM_ZERO);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
								break;
							}

							// GEMMISC-1750 ends
							if (lEntityEnvJson.has(LiteralConstants.ASSESSMENT_DETAIL)
									&& lEntityEnvJson.get(LiteralConstants.ASSESSMENT_DETAIL) != null && StringUtils
											.isNotBlank(lEntityEnvJson.getString(LiteralConstants.ASSESSMENT_DETAIL))) {
								JSONArray lAssessmentDetailJsonArray = new JSONArray(
										lEntityEnvJson.getString(LiteralConstants.ASSESSMENT_DETAIL));
								for (int j = 0; j < lAssessmentDetailJsonArray.length(); j++) {
									JSONObject lAssessmentDetailJson = lAssessmentDetailJsonArray.getJSONObject(j);
									if (lAssessmentDetailJson != null
											&& lAssessmentDetailJson.has(LiteralConstants.STATUS)
											&& StringUtils.isNotBlank(
													lAssessmentDetailJson.getString(LiteralConstants.STATUS))
											&& lAssessmentDetailJson.getString(LiteralConstants.STATUS)
													.equalsIgnoreCase(LiteralConstants.ACTIVE)
											&& lAssessmentDetailJson.has(LiteralConstants.VERIFICATION_STATUS)
											&& StringUtils.isNotBlank(lAssessmentDetailJson
													.getString(LiteralConstants.VERIFICATION_STATUS))
											&& lAssessmentDetailJson.getString(LiteralConstants.VERIFICATION_STATUS)
													.equalsIgnoreCase(LiteralConstants.VERIFIED)
											&& lAssessmentDetailJson
													.has(LiteralConstants.SALES_GROSS_RECEIPTS_OF_BUSINESS)
											&& StringUtils.isNotBlank(lAssessmentDetailJson
													.getString(LiteralConstants.SALES_GROSS_RECEIPTS_OF_BUSINESS))
											&& lAssessmentDetailJson.has(LiteralConstants.ASSESSMENT_YEAR)
											&& StringUtils.isNotBlank(lAssessmentDetailJson
													.getString(LiteralConstants.ASSESSMENT_YEAR))) {
										if (lAssessmentYear < Integer.parseInt(
												lAssessmentDetailJson.getString(LiteralConstants.ASSESSMENT_YEAR))) {
											isSellerTurnoverPresent = true;
											lAssessmentYear = Integer.parseInt(
													lAssessmentDetailJson.getString(LiteralConstants.ASSESSMENT_YEAR));
											lSellerTurnOver = new BigDecimal(lAssessmentDetailJson
													.getString(LiteralConstants.SALES_GROSS_RECEIPTS_OF_BUSINESS));
											lResponse.put(LiteralConstants.SELLER_TURNOVER, lSellerTurnOver.toString());
											lResponse.put(LiteralConstants.ASSESSMENT_YEAR, lAssessmentYear);
											lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
											lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
													WorkflowConstants.SUCCESS);
										}
									}
								}
							} else {
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
							}
							break;
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "SellerOrg is not available as parentId");
						}
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid Arx user id");
			}

			if (JSONUtility.isSuccessResponse(lResponse) && lResponse.has("seller_turnover")) {
				String lSellerTurnover = lResponse.getString("seller_turnover");
				// GEMMISC-834 STARTS
				SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
				Date lNewImplementedThresholdDate = simpleDateFormat
						.parse(ConfigReader.getProperty("CM_NEW_IMPLEMENTED_THRESHOLD_DATE_START"));
				LocalDateTime lNewImplementedThresholdLocalDateTime = lNewImplementedThresholdDate.toInstant()
						.atZone(ZoneId.systemDefault()).toLocalDateTime();
				logger.debug("getSellerThresholdLimitByArxId : lNewImplementedThresholdLocalDateTime : "
						+ lNewImplementedThresholdLocalDateTime.toString());
//				String slab_fy = (lAccCreationLocalDate.isAfter(lNewImplementedThresholdLocalDateTime))
//						? LiteralConstants.NEW_FINANCIAL_YEAR_SLAB
//						: ((Double.compare(updatedBalance, 0.0) == 0) ? LiteralConstants.NEW_FINANCIAL_YEAR_SLAB
//								: LiteralConstants.OLD_FINANCIAL_YEAR_SLAB);
				//GEMPRODSUP-38791 starts
				String slab_fy = "";
				if(lAccCreationLocalDate.isAfter(lNewImplementedThresholdLocalDateTime)
						|| (Double.compare(updatedBalance, 0.0) == 0)) {
					slab_fy = LiteralConstants.NEW_FINANCIAL_YEAR_SLAB;
				}else if(Double.compare(lSellerThresholdLimitARX, 2000.0) == 0) {
					slab_fy = LiteralConstants.NEW_FINANCIAL_YEAR_SLAB;
				}else {
					slab_fy = LiteralConstants.OLD_FINANCIAL_YEAR_SLAB;
				}
				//GEMPRODSUP-38791 ends
				logger.debug("getSellerThresholdLimitByArxId : slab_fy : " + slab_fy);
				String lThresholdQuery = "select threshold_limit from cm_turnover_wise_slab_rule where ? >= min_amount and ? < max_amount and is_active = ? and slab_fy = ?";
				List<String> lQueryParam = new ArrayList<>();
				lQueryParam.add(lSellerTurnover);
				lQueryParam.add(lSellerTurnover);
				lQueryParam.add("Y");
				lQueryParam.add(slab_fy);
				// GEMMISC-834 ENDS
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lThresholdQuery, lQueryParam);
				boolean isNotEmptylDataList = StringUtils.isNotEmpty(lDataList);
				logger.debug("getSellerThresholdLimitByArxId : isNotEmptylDataList : " + isNotEmptylDataList);

				if (StringUtils.isNotEmpty(lDataList)) {
					logger.debug("getSellerThresholdLimitByArxId : THRESHOLD_LIMIT : "
							+ lDataList.get(0).get(LiteralConstants.THRESHOLD_LIMIT).toString());
					lResponse.put(LiteralConstants.THRESHOLD_LIMIT,
							lDataList.get(0).get(LiteralConstants.THRESHOLD_LIMIT).toString());
				}
			} else if (updatedBalance == 0.0 && isSellerTurnoverPresent == false && isExempted == false) {
				lResponse.put(LiteralConstants.THRESHOLD_LIMIT, WorkflowConstants.GEM_TWO_THOUSAND);
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
			}
		} catch (Exception e) {
			logger.fatal("Exception in getSellerThresholdLimitByArxId : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in getSellerThresholdLimitByArxId : ", e1);
			}
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving getSellerThresholdLimitByArxId : lResponse : " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject getPaymentInstruction(String pPaymentDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getPaymentInstruction : " + pPaymentDetails);
		}
		JSONObject lResponse = new JSONObject();
		try {
			if (StringUtils.isNotBlank(pPaymentDetails)) {
				JSONObject lInputJson = new JSONObject(pPaymentDetails);
				Long lTimeStamp = new Date().getTime();

				JSONObject lRequestJSON = new JSONObject();
				JSONObject lDataJSON = new JSONObject();

				lDataJSON.put("requestId", lTimeStamp.toString());
				lDataJSON.put("sellerAccountNo", lInputJson.getString("seller_account_no"));
				lDataJSON.put("type", "p");
				lDataJSON.put("amount", "100");
				lDataJSON.put("paymentId", "PT98336");
				lDataJSON.put("reason", "Debit amount");

				lRequestJSON.put("MERCHANTID", lInputJson.getString("merchant_id"));
				lRequestJSON.put("data", lDataJSON);
				lRequestJSON.put("BANKNAME", lInputJson.getString("bank_name"));
				lRequestJSON.put("EMAILID", lInputJson.getString("seller_email_id"));
				lRequestJSON.put("SELLERNAME", lInputJson.getString("seller_name"));
				lRequestJSON.put("SELLERID", lInputJson.getString("seller_org_id"));
				lRequestJSON.put("CLIENT_ID", "FMT");
				lRequestJSON.put("TIMESTAMP", lTimeStamp.toString());
				lRequestJSON.put("REQUEST_TYPE", "PAYMENTINST");

				StringBuilder lCheckSumInputString = new StringBuilder();
				lCheckSumInputString.append("PAYMENTINST");
				lCheckSumInputString.append("FMT");
				lCheckSumInputString.append(ConfigReader.getProperty("paymentSystemInvoicePushcheckSumConstant"));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lInputJson.getString("merchant_id"));
				lCheckSumInputString.append(lInputJson.getString("bank_name"));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lInputJson.getString("seller_email_id"));
				lCheckSumInputString.append(lInputJson.getString("seller_org_id"));
				lCheckSumInputString.append(lInputJson.getString("seller_name"));

				String lEncryptedChecksumString = EncryptionUtility.generateSHA256(lCheckSumInputString.toString());
				lRequestJSON.put("CHECKSUM", lEncryptedChecksumString);
				if (logger.isDebugEnabled())
					logger.debug("getPaymentInstruction : lRequestJSON : " + lRequestJSON.toString());
				ClientResponse response = WebServiceUtil.getClientResponse(
						ConfigReader.getProperty("PAYMENT_CM_SELLER_PAYMENT_INSTRUCTION_URL"), lRequestJSON.toString(),
						MediaType.APPLICATION_JSON);
				if (response.getStatus() == Status.OK.getStatusCode()) {
					JSONObject lResponseJSON = new JSONObject(response.getEntity(String.class));
					if (logger.isDebugEnabled())
						logger.debug("getPaymentInstruction : lResponseJSON : " + lResponseJSON.toString());
					int lResponseCode = lResponseJSON.getInt("responseCode");
					if (lResponseCode == Status.OK.getStatusCode()) {
						lResponse.put("seller_account_no",
								lResponseJSON.getJSONObject("serviceresponse").get("sellerAccountNo"));
						lResponse.put("seller_account_balance",
								lResponseJSON.getJSONObject("serviceresponse").get("accountBalance"));
						lResponse.put("request_id", lResponseJSON.getJSONObject("serviceresponse").get("requestId"));
						lResponse.put("status", lResponseJSON.getJSONObject("serviceresponse").get("status"));
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid Account Details in getPaymentInstruction");
			}
		} catch (Exception e) {
			logger.fatal("Exception in getPaymentInstruction : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in getPaymentInstruction : ", e1);
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving getBalanceEnquiry : lResponse : " + lResponse);
		}
		return lResponse;
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	@Override
	public JSONObject createPenaltyRefundDetails(String pPenaltyRefundDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in createPenaltyRefundDetails : pPenaltyRefundDetails : " + pPenaltyRefundDetails);
		JSONObject lResponse = new JSONObject();
		JSONObject lInputJson = null;
		JSONObject lPenaltyRefundDetail = null;
		String lAuthToken = "";
		List lPenaltyRefundDetailQueryParamList = null;
		try {
			if (StringUtils.isNotBlank(pPenaltyRefundDetails)) {
				String lFmtAuthToken = ConfigReader.getProperty("FMT_AUTH_TOKEN");
				lInputJson = new JSONObject(pPenaltyRefundDetails);
				lAuthToken = lInputJson.getString(LiteralConstants.AUTHTOKEN);
				if (lFmtAuthToken.equals(lAuthToken)) {
					JSONArray lPenaltyRefundDetails = lInputJson.getJSONArray("data");
					List<String> lInputParamsList;
					lPenaltyRefundDetailQueryParamList = new ArrayList<>();
					List<String> lPenaltyRefundQueryParam = null;
					List<HashMap<String, Object>> resultSet = null;
					List<String> lPenaltyRefundUpdateQueryParam = null;
					LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
					String lSelectPenaltyRefundDetailsQuery;
					String lUpdatePenaltyRefundDetailsQuery = QueryHelper
							.getQueryByName("update_cm_seller_penalty_refund_details");
					for (int i = 0; i < lPenaltyRefundDetails.length(); i++) {
						lInputParamsList = new ArrayList<>();
						lPenaltyRefundQueryParam = new ArrayList<>();
						lPenaltyRefundDetail = lPenaltyRefundDetails.getJSONObject(i);
						lPenaltyRefundQueryParam.add(lPenaltyRefundDetail.getString("organization_id"));
						lSelectPenaltyRefundDetailsQuery = QueryHelper
								.getQueryByName("get_cm_seller_penalty_refund_details_by_orgId");
						resultSet = lMDataAccessObject.fetchValues(lSelectPenaltyRefundDetailsQuery,
								lPenaltyRefundQueryParam);
						if (StringUtils.isNotEmpty(resultSet)) {
							for (HashMap<String, Object> resultRow : resultSet) {
								if (resultRow.get("transaction_id").toString()
										.equals(lPenaltyRefundDetail.getString("transaction_id"))) {
									lPenaltyRefundUpdateQueryParam = new ArrayList<>();
									lPenaltyRefundUpdateQueryParam
											.add(lPenaltyRefundDetail.getString("reference_number"));
									lPenaltyRefundUpdateQueryParam.add(lPenaltyRefundDetail.getString("request_date"));
									lPenaltyRefundUpdateQueryParam
											.add(lPenaltyRefundDetail.getString("transaction_id"));
									lPenaltyRefundUpdateQueryParam
											.add(lPenaltyRefundDetail.getString("transaction_date"));
									lPenaltyRefundUpdateQueryParam
											.add(lPenaltyRefundDetail.getString("transaction_type"));
									lPenaltyRefundUpdateQueryParam
											.add(lPenaltyRefundDetail.getString("transaction_status"));
									lPenaltyRefundUpdateQueryParam
											.add(lPenaltyRefundDetail.getString("payment_status"));
									lPenaltyRefundUpdateQueryParam.add(lPenaltyRefundDetail.getString("payment_date"));
									lPenaltyRefundUpdateQueryParam.add(lPenaltyRefundDetail.getString("amount"));
									lPenaltyRefundUpdateQueryParam.add(lPenaltyRefundDetail.getString("reason"));
									lPenaltyRefundUpdateQueryParam.add(lPenaltyRefundDetail.getString("client_id"));
									lPenaltyRefundUpdateQueryParam
											.add(lPenaltyRefundDetail.getString("organization_id"));
									lPenaltyRefundUpdateQueryParam
											.add(lPenaltyRefundDetail.getString("transaction_id"));
									lMDataAccessObject.executeUpdate(lUpdatePenaltyRefundDetailsQuery,
											lPenaltyRefundUpdateQueryParam);
								}
							}
						} else {
							lInputParamsList.add(lPenaltyRefundDetail.getString("organization_id"));
							lInputParamsList.add(lPenaltyRefundDetail.getString("reference_number"));
							lInputParamsList.add(lPenaltyRefundDetail.getString("request_date"));
							lInputParamsList.add(lPenaltyRefundDetail.getString("transaction_id"));
							lInputParamsList.add(lPenaltyRefundDetail.getString("transaction_date"));
							lInputParamsList.add(lPenaltyRefundDetail.getString("transaction_type"));
							lInputParamsList.add(lPenaltyRefundDetail.getString("transaction_status"));
							lInputParamsList.add(lPenaltyRefundDetail.getString("payment_status"));
							lInputParamsList.add(lPenaltyRefundDetail.getString("payment_date"));
							lInputParamsList.add(lPenaltyRefundDetail.getString("amount"));
							lInputParamsList.add(lPenaltyRefundDetail.getString("reason"));
							lInputParamsList.add(lPenaltyRefundDetail.getString("client_id"));
							lPenaltyRefundDetailQueryParamList.add(lInputParamsList);
						}
					}
					String lInsertPenaltyRefundDetailsQuery = QueryHelper
							.getQueryByName("insert_cm_seller_penalty_refund_details");
					int[] lResult = lMDataAccessObject.batchExecution(lInsertPenaltyRefundDetailsQuery,
							lPenaltyRefundDetailQueryParamList);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
					JSONObject lDataJSON = new JSONObject();
					lDataJSON.put(LiteralConstants.AUTHTOKEN, lAuthToken);
					JSONObject lFinalDataJSON = new JSONObject();
					lFinalDataJSON.put("request", lDataJSON);
					lResponse.put("meta", lFinalDataJSON);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid authToken");
					JSONObject lErrorJSON = new JSONObject();
					lErrorJSON.put(LiteralConstants.AUTHTOKEN, lAuthToken);
					JSONObject lFinalErroJSON = new JSONObject();
					lFinalErroJSON.put("request", lErrorJSON);
					lResponse.put("meta", lFinalErroJSON);
				}
			}
		} catch (Exception e) {
			logger.fatal("Exception in createPenaltyRefundDetails : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
				JSONObject lSqlErrorJSON = new JSONObject();
				lSqlErrorJSON.put("transaction_id", lPenaltyRefundDetail.getString("transaction_id"));
				lSqlErrorJSON.put(WorkflowConstants.RESPONSE_CODE, "SQL exception");
				lSqlErrorJSON.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
				JSONArray lSqlErrorJSONArray = new JSONArray();
				lSqlErrorJSONArray.put(lSqlErrorJSON);
				lResponse.put("data", lSqlErrorJSONArray);
				JSONObject lErrorJSON = new JSONObject();
				lErrorJSON.put(LiteralConstants.AUTHTOKEN, lAuthToken);
				JSONObject lFinalErroJSON = new JSONObject();
				lFinalErroJSON.put("request", lErrorJSON);
				lResponse.put("meta", lFinalErroJSON);
			} catch (JSONException e1) {
				logger.fatal("JSONException in createPenaltyRefundDetails : ", e1);
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving createPenaltyRefundDetails : lResponse : " + lResponse);
		}
		return lResponse;
	}

	public JSONObject withdrawalAmount(String pAcountDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in withdrawalAmount : " + pAcountDetails);
		}
		JSONObject lResponse = new JSONObject();

		try {
			if (StringUtils.isNotBlank(pAcountDetails)) {

				JSONObject lInputJson = new JSONObject(pAcountDetails);
				
				if(lInputJson.getBoolean("sellerConsent")) {
					Boolean logCaptured =this.cmSellerConsentLog(lInputJson.getString("sellerId"),lInputJson.getString("userId"));
					if(logCaptured) {
						if (logger.isDebugEnabled()) {
							logger.debug("Log Captured In db : " + logCaptured);
						}
					}
				}
				
				JSONObject restrictionResponse=this.cmSellerRestrict(lInputJson);
				if(restrictionResponse != null && WorkflowConstants.SUCCESS.equals(restrictionResponse.optString(WorkflowConstants.RESPONSE_CODE))) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, restrictionResponse.optString(WorkflowConstants.RESPONSE_MESSAGE) );
				} else {
					Double lAmount = new Double(lInputJson.getString("amount"));
					Long lTimeStamp = new Date().getTime();

					JSONObject lRequestJSON = new JSONObject();
					JSONObject lDataJSON = new JSONObject();
					lDataJSON.put("merchantId", lInputJson.getString("merchantId"));
					lDataJSON.put("requestId", lTimeStamp.toString());
					lDataJSON.put("sellerAccountNo", lInputJson.getString("sellerAccountNo"));
					lDataJSON.put("amount", lAmount);
					lDataJSON.put("paymentId", lTimeStamp.toString());
					lDataJSON.put("beneficiaryAccountNo", lInputJson.getString("beneficiaryAccountNo"));
					lDataJSON.put("beneficiaryIfsc", lInputJson.getString("beneficiaryIfsc"));
					lDataJSON.put("beneficiaryAccountHolderName", lInputJson.getString("beneficiaryAccountHolderName"));

					lRequestJSON.put("data", lDataJSON);
					lRequestJSON.put("MERCHANTID", lInputJson.getString("merchantId"));
					lRequestJSON.put("BANKNAME", lInputJson.getString("bankName"));
					lRequestJSON.put("EMAILID", lInputJson.getString("emailId"));
					lRequestJSON.put("SELLERNAME", lInputJson.getString("sellerName"));
					lRequestJSON.put("SELLERID", lInputJson.getString("sellerId"));
					lRequestJSON.put("CLIENT_ID", "FMT");
					lRequestJSON.put("TIMESTAMP", lTimeStamp.toString());
					lRequestJSON.put("REQUEST_TYPE", "WITHDRAWEXCESSFUND");

					StringBuilder lCheckSumInputString = new StringBuilder();
					lCheckSumInputString.append("WITHDRAWEXCESSFUND");
					lCheckSumInputString.append("FMT");
					lCheckSumInputString.append(ConfigReader.getProperty("paymentSystemInvoicePushcheckSumConstant"));
					lCheckSumInputString.append(lTimeStamp.toString());
					lCheckSumInputString.append(lInputJson.getString("merchantId"));
					lCheckSumInputString.append(lInputJson.getString("bankName"));
					lCheckSumInputString.append(lTimeStamp.toString());
					lCheckSumInputString.append(lAmount);
					lCheckSumInputString.append(lInputJson.getString("emailId"));
					lCheckSumInputString.append(lInputJson.getString("sellerId"));
					lCheckSumInputString.append(lInputJson.getString("sellerName"));

					String lEncryptedChecksumString = EncryptionUtility.generateSHA256(lCheckSumInputString.toString());
					lRequestJSON.put("CHECKSUM", lEncryptedChecksumString);
					if (logger.isDebugEnabled())
						logger.debug("withdrawalAmount : lRequestJSON : " + lRequestJSON.toString());
					ClientResponse response = WebServiceUtil.getClientResponse(
							ConfigReader.getProperty("PAYMENT_CM_SELLER_WITHDRAWAL_AMOUNT_URL"), lRequestJSON.toString(),
							MediaType.APPLICATION_JSON);
					if (response.getStatus() == Status.OK.getStatusCode()) {
						JSONObject lResponseJSON = new JSONObject(response.getEntity(String.class));
						if (logger.isDebugEnabled())
							logger.debug("withdrawalAmount : lResponseJSON : " + lResponseJSON.toString());
						int lResponseCode = lResponseJSON.getInt("responseCode");
						if (lResponseCode == Status.OK.getStatusCode()) {
							lResponse.put("seller_account_no",
									lResponseJSON.getJSONObject("serviceresponse").get("requestId"));
							lResponse.put("seller_account_balance",
									lResponseJSON.getJSONObject("serviceresponse").get("accountBalance"));
							lResponse.put("request_id", lResponseJSON.getJSONObject("serviceresponse").get("requestId"));
							lResponse.put("status", lResponseJSON.getJSONObject("serviceresponse").get("status"));
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									WorkflowConstants.THE_TRANSACTION_HAS_BEEN_SUCCESSFUL);
						} else if (lResponseCode == 906) {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									WorkflowConstants.CONNECTION_TIME_OUT_FROM_BANK);
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									WorkflowConstants.THE_TRANSACTION_HAS_NOT_BEEN_SUCCESSFUL);
						}
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
								WorkflowConstants.THE_TRANSACTION_HAS_NOT_BEEN_SUCCESSFUL);
					}
				}
				
				
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Missing/Invalid Account Details");
			}
		} catch (Exception e) {
			logger.fatal("Exception in withdrawalAmount : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in withdrawalAmount : ", e1);
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving withdrawalAmount : lResponse : " + lResponse);
		}
		return lResponse;
	}
	
	// GEMMISC-3580 Start
	public JSONObject validateAccount(String pAcountDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in validateAccount : " + pAcountDetails);
		}
		JSONObject lResponse = new JSONObject();

		try {
			if (StringUtils.isNotBlank(pAcountDetails)) {

				JSONObject lInputJson = new JSONObject(pAcountDetails);
				
				
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,WorkflowConstants.THE_ACCOUNT_HAS_BEEN_SUCCESSFUL);
				
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Missing/Invalid Account Details");
			}
		} catch (Exception e) {
			logger.fatal("Exception in validateAccount : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in validateAccount : ", e1);
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving validateAccount : lResponse : " + lResponse);
		}
		return lResponse;
	}
	

	
	public JSONObject cmSellerRestrict(JSONObject lInputJson) {
		
		JSONObject lResponse = new JSONObject();
		try {
			List<String> ISellerRestrictQueryParam = null;
			List<HashMap<String, Object>> resultSet = null;
			LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
			String lSelectSellerRestrictDetailsQuery;
			
			
			ISellerRestrictQueryParam = new ArrayList<>();
			ISellerRestrictQueryParam.add(lInputJson.getString("sellerId"));
			
			lSelectSellerRestrictDetailsQuery = QueryHelper.getQueryByName("check_cm_seller_restrict_details");
			resultSet = lMDataAccessObject.fetchValues(lSelectSellerRestrictDetailsQuery,ISellerRestrictQueryParam);
			if (StringUtils.isNotEmpty(resultSet)) {
				String restrictedSellerId = resultSet.get(0).get("seller_id").toString();
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Please ensure that all outstanding transaction charges / annual milestone charges are paid and no outstanding charges are appearing on your seller dashboard. It may be noted that only upon settlement of these charges, you will be able to withdraw your Caution Money Balance.");
						
			}

		}catch (Exception e) {
			logger.fatal("Exception in seller Restriction : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in seller Restriction : ", e1);
			}
		}
		
		return lResponse;
	}
	public boolean cmSellerConsentLog(String sellerId, String userId) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering into cmSellerConsentLog : " + sellerId+" UserId : "+userId);
		}
		try {
			LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
			String lStrCmSellerConsent = QueryHelper.getQueryByName("insert_cm_seller_consent_log_details");
			List lSellerConsentParamList = new ArrayList();
			lSellerConsentParamList.add(sellerId);
			lSellerConsentParamList.add(userId);
			
			int lQueryStatus = lMDataAccessObject.executeUpdate(lStrCmSellerConsent, lSellerConsentParamList);
			if(lQueryStatus >0) {
				return true;
			}
		}catch (Exception e) {
			logger.fatal("Exception in cmSellerConsentLog : ", e);
		}
		return false;
	}
	// GEMMISC-3580 End
	

	public JSONObject recalculateThreshold(String pUserDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in recalculateThreshold : " + pUserDetails);
		}
		JSONObject lResponse = new JSONObject();
		try {
			if (StringUtils.isNotBlank(pUserDetails)) {
				JSONObject lInputJson = new JSONObject(pUserDetails);
				if (lInputJson.has("arx_user_id") && StringUtils.isNotBlank(lInputJson.getString("arx_user_id"))) {
					String lArxUserId = lInputJson.getString("arx_user_id");
					//JSONObject lSellerThresholdJson = this.getSellerThresholdLimitByArxId(lArxUserId);
					
					JSONObject lSellerThresholdJson = new JSONObject();
					lSellerThresholdJson.put(LiteralConstants.THRESHOLD_LIMIT, WorkflowConstants.GEM_ZERO);
					lSellerThresholdJson.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lSellerThresholdJson.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
					
					logger.debug("recalculateThreshold : Json after getSellerThresholdLimitByArxId"
							+ lSellerThresholdJson.toString());
					if (JSONUtility.isSuccessResponse(lSellerThresholdJson)
							&& lSellerThresholdJson.has("threshold_limit")
							&& StringUtils.isNotBlank(lSellerThresholdJson.getString("threshold_limit"))) {
						lInputJson.put("threshold_limit", lSellerThresholdJson.getString("threshold_limit"));
						lResponse = this.getBalanceEnquiry(lInputJson.toString());
					} else {
						lResponse = lSellerThresholdJson;
					}
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			}
		} catch (Exception ex) {
			logger.fatal("Exception in recalculateThreshold : ", ex);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in recalculateThreshold : ", e1);
			}
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving recalculateThreshold : lResponse : " + lResponse);
		}
		return lResponse;
	}

}
