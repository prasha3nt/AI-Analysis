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
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

import javax.ws.rs.core.MediaType;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
//import org.json.JSONObject;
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
				String lSellerThresholdLimit = ConfigReader.getProperty("CM_THRESHOLD_BASE_LIMIT");
				JSONObject lSellerThresholdJson = this
						.getSellerThresholdLimitByArxId(lInputJson.getString("arx_user_id"));
				if (JSONUtility.isSuccessResponse(lSellerThresholdJson) && lSellerThresholdJson.has("threshold_limit")
						&& StringUtils.isNotBlank(lSellerThresholdJson.getString("threshold_limit"))) {
					lSellerThresholdLimit = lSellerThresholdJson.getString("threshold_limit");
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
				if(lInputJson.has("threshold_limit")) {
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
						if(lResponseJSON.getJSONObject("serviceresponse").has("thresholdlimit")) {
							lResponse.put("threshold_limit", lResponseJSON.getJSONObject("serviceresponse").get("thresholdlimit"));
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
		try {
			if (StringUtils.isNotBlank(pArxUserId)) {
				JSONObject lArxResponseJSON = ArxUtility.getUserDetailsByArxUserId(pArxUserId);
				if (JSONUtility.isSuccessResponse(lArxResponseJSON)) {
					JSONArray lJsonEntityDetailsArray = lArxResponseJSON.getJSONObject("arx_data")
							.getJSONArray("entityDetails");
					BigDecimal lSellerTurnOver = new BigDecimal(WorkflowConstants.GEM_ZERO);
					int lAssessmentYear = 0;
					for (int i = 0; i < lJsonEntityDetailsArray.length(); i++) {
						JSONObject lEntityJson = lJsonEntityDetailsArray.getJSONObject(i);
						if (lEntityJson != null && lEntityJson.has("parentId")
								&& StringUtils.isNotBlank(lEntityJson.getString("parentId"))
								&& lEntityJson.getString("parentId").equalsIgnoreCase("SellerOrg")) {
							JSONObject lEntityEnvJson = lEntityJson.getJSONObject("entityEnv");
							if(lEntityEnvJson != null && lEntityEnvJson.has("CONSTITUTION_OF_FIRM") && StringUtils.isNotBlank(lEntityEnvJson.getString("CONSTITUTION_OF_FIRM"))
									&& (lEntityEnvJson.getString("CONSTITUTION_OF_FIRM").equalsIgnoreCase("NRLM") || lEntityEnvJson.getString("CONSTITUTION_OF_FIRM").equalsIgnoreCase("government") || lEntityEnvJson.getString("CONSTITUTION_OF_FIRM").equalsIgnoreCase("odop_nodal"))) {
								lResponse.put("threshold_limit", WorkflowConstants.GEM_ZERO);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										WorkflowConstants.SUCCESS);
							}
							else if((lEntityEnvJson != null && lEntityEnvJson.has("is_msme_verified") && StringUtils.isNotBlank(lEntityEnvJson.getString("is_msme_verified"))
									&& lEntityEnvJson.getString("is_msme_verified").equalsIgnoreCase("Yes")) && (lEntityEnvJson.has("msme_verification_details"))) {
								String lStringMsmeVerificationDetails=lEntityEnvJson.getString("msme_verification_details");
								JSONObject lMsmeVerificationDetailsJson = new JSONObject(lStringMsmeVerificationDetails); 
								if(lMsmeVerificationDetailsJson!=null && lMsmeVerificationDetailsJson.has("gender") && 
										StringUtils.isNotBlank(lMsmeVerificationDetailsJson.getString("gender")) && 
										lMsmeVerificationDetailsJson.getString("gender").equalsIgnoreCase("Female")) {
									lResponse.put("threshold_limit", WorkflowConstants.GEM_ZERO);
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
											WorkflowConstants.SUCCESS);
								}else if(lMsmeVerificationDetailsJson!=null && lMsmeVerificationDetailsJson.has("social_category") && 
										StringUtils.isNotBlank(lMsmeVerificationDetailsJson.getString("social_category")) && 
										(lMsmeVerificationDetailsJson.getString("social_category").equalsIgnoreCase("SC") || lMsmeVerificationDetailsJson.getString("social_category").equalsIgnoreCase("ST"))) {
									lResponse.put("threshold_limit", WorkflowConstants.GEM_ZERO);
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
											WorkflowConstants.SUCCESS);
								}
							}
							else if(lEntityEnvJson != null && lEntityEnvJson.has("registration_type") && 
									StringUtils.isNotBlank(lEntityEnvJson.getString("registration_type"))
									&& (lEntityEnvJson.getString("registration_type").equalsIgnoreCase("weaver") || lEntityEnvJson.getString("registration_type").equalsIgnoreCase("artisan"))) {
								lResponse.put("threshold_limit", WorkflowConstants.GEM_ZERO);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										WorkflowConstants.SUCCESS);
							}
							else if (lEntityEnvJson.has("ASSESSMENT_DETAIL")
									&& lEntityEnvJson.get("ASSESSMENT_DETAIL") != null
									&& StringUtils.isNotBlank(lEntityEnvJson.getString("ASSESSMENT_DETAIL"))) {
								JSONArray lAssessmentDetailJsonArray = new JSONArray(
										lEntityEnvJson.getString("ASSESSMENT_DETAIL"));
								for (int j = 0; j < lAssessmentDetailJsonArray.length(); j++) {
									JSONObject lAssessmentDetailJson = lAssessmentDetailJsonArray.getJSONObject(j);
									if (lAssessmentDetailJson != null && lAssessmentDetailJson.has("status")
											&& StringUtils.isNotBlank(lAssessmentDetailJson.getString("status"))
											&& lAssessmentDetailJson.getString("status").equalsIgnoreCase("active")
											&& lAssessmentDetailJson.has("verification_status")
											&& StringUtils
													.isNotBlank(lAssessmentDetailJson.getString("verification_status"))
											&& lAssessmentDetailJson.getString("verification_status")
													.equalsIgnoreCase("verified")
											&& lAssessmentDetailJson.has("salesGrossReceiptsOFBusiness")
											&& StringUtils.isNotBlank(
													lAssessmentDetailJson.getString("salesGrossReceiptsOFBusiness"))
											&& lAssessmentDetailJson.has("assessmentYear") && StringUtils
													.isNotBlank(lAssessmentDetailJson.getString("assessmentYear"))) {
										if (lAssessmentYear < Integer
												.parseInt(lAssessmentDetailJson.getString("assessmentYear"))) {
											lAssessmentYear = Integer
													.parseInt(lAssessmentDetailJson.getString("assessmentYear"));
											lSellerTurnOver = new BigDecimal(
													lAssessmentDetailJson.getString("salesGrossReceiptsOFBusiness"));
											lResponse.put("seller_turnover", lSellerTurnOver.toString());
											lResponse.put("assessment_year", lAssessmentYear);
											lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
											lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
													WorkflowConstants.SUCCESS);
										}
									}
								}
							} else {
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "ASSESSMENT_DETAIL is not available");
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
				String lThresholdQuery = "select threshold_limit from cm_turnover_wise_slab_rule where ? >= min_amount and ? < max_amount and is_active = ?";
				//and slab_fy = ?";
				List<String> lQueryParam = new ArrayList<>();
				lQueryParam.add(lSellerTurnover);
				lQueryParam.add(lSellerTurnover);
				lQueryParam.add("Y");
				//lQueryParam.add(DateUtility.getFinancialYearWithoutDate());
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lThresholdQuery, lQueryParam);
				if (StringUtils.isNotEmpty(lDataList)) {
					lResponse.put("threshold_limit", lDataList.get(0).get("threshold_limit").toString());
				}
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
				// lCheckSumInputString.append("1000");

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
					if (logger.isDebugEnabled())
						logger.debug(" in createPenaltyRefundDetails row" + lResult);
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
	
	@Override
	public JSONObject penaltyUtility(String pOrgId, String pContractNumber, String pAmount, String pRate,
			String pReason, String pArxSellerId) throws SystemException, JSONException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in penaltyUtility");
		}
		JSONObject lResponseJson = new JSONObject();

		JSONObject lArxJson = new JSONObject();
		lArxJson.put("arx_user_id", pArxSellerId);

		JSONObject lEntity = this.getEntity(lArxJson.toString());
		if (JSONUtility.isSuccessResponse(lEntity)) {
			JSONObject lCautionMoneyEntity = lEntity.optJSONObject("caution_money");
			if (lCautionMoneyEntity != null && lCautionMoneyEntity.optString("accountStatus")
					.equalsIgnoreCase(WorkflowConstants.ACTIVE_STATUS)) {
				try {
					String lPenaltyAmount = this
							.getPenaltyAmount(pAmount, pRate, lCautionMoneyEntity.optString("sellerThreshHoldLimit"))
							.toString();
					JSONObject lRequestJson = this.constructPaymentRequestJson(lPenaltyAmount, pReason, pContractNumber,
							lCautionMoneyEntity, lEntity.optString("emailAddress", ""));
					List<String> lParamList = new ArrayList<>();
					lParamList.add(pOrgId);
					lParamList.add(pContractNumber);
					lParamList.add(lPenaltyAmount);
					lParamList.add(pReason);
					lParamList.add(lRequestJson.toString());
					lParamList.add(WorkflowConstants.PAYMENT_STATUS_PENDING);

					LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();

					int lAutoGeneratedKey = lMDataAccessObject.executeUpdateWithAutoGeneratedKeys(
							QueryHelper.getQueryByName("insert_into_seller_penalty_ledger_master"), lParamList);

					lResponseJson = this.getPaymentInstruction(lRequestJson.toString());

//					if (JSONUtility.isSuccessResponse(lResponseJson)) {
						this.updatepenaltyLedger(lAutoGeneratedKey, lResponseJson, pContractNumber, lMDataAccessObject);
//					}
				} catch (Exception e) {
					logger.fatal("Exception in penaltyUtility : ", e);
					throw new SystemException("786", "Error in penalty utility" + e);
				}

			} else {
				// TODO 1. handling if no account or inactive account
				// 2. if balance is not sufficient
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving penaltyUtility : lResponse : " + lResponseJson);
		}

		return lResponseJson;
	}
	
	private BigDecimal getPenaltyAmount(String pAmount, String pRate, String pCautionMoneyThreshHold) throws Exception {
		if (StringUtils.isNotBlank(pAmount) && StringUtils.isNotBlank(pRate)
				&& StringUtils.isNotBlank(pCautionMoneyThreshHold)) {
			BigDecimal lRate = new BigDecimal(pRate).divide(new BigDecimal("100"));
			BigDecimal lAmount = new BigDecimal(pAmount);
			BigDecimal lCautionMoney = new BigDecimal(pCautionMoneyThreshHold);

			BigDecimal lOrderPenalty = lRate.multiply(lAmount).setScale(2, BigDecimal.ROUND_HALF_EVEN);
			BigDecimal lCautionMoneyPenalty = lRate.multiply(lCautionMoney).setScale(2, BigDecimal.ROUND_HALF_EVEN);

			return lOrderPenalty.compareTo(lCautionMoneyPenalty) == 1 ? lCautionMoneyPenalty : lOrderPenalty;

		} else {
			logger.fatal("Exception while calculating penalty amount");
			throw new Exception("Amount or Rate cannot be null");
		}

	}
	
	public JSONObject constructPaymentRequestJson(String pAmount, String pReason, String pContractNumber,
			JSONObject pCautionMoneyEntity, String pEmailId) throws JSONException {
		JSONObject lRequestJSON = new JSONObject();
		String lTimeStamp = Long.toString(new Date().getTime());
		String lRequestId = "REQ" + lTimeStamp;
		JSONObject lDataJSON = new JSONObject();
		lDataJSON.put("requestId", lRequestId);
		lDataJSON.put("sellerAccountNo", pCautionMoneyEntity.getString("sellerAccountNo"));
		lDataJSON.put("type", "p");
		lDataJSON.put("amount", pAmount);
		lDataJSON.put("paymentId", "PI-" + lTimeStamp);
		lDataJSON.put("reason", pReason);
		lDataJSON.put("reference_number", pContractNumber);

		lRequestJSON.put("data", lDataJSON);

		lRequestJSON.put("MERCHANTID", pCautionMoneyEntity.getString("merchantId"));
		lRequestJSON.put("BANKNAME", pCautionMoneyEntity.getString("bankName"));
		lRequestJSON.put("EMAILID", pEmailId);
		lRequestJSON.put("SELLERNAME", pCautionMoneyEntity.getString("sellerName"));
		lRequestJSON.put("SELLERID", pCautionMoneyEntity.getString("sellerId"));
		lRequestJSON.put("CLIENT_ID", "FMT");
		lRequestJSON.put("TIMESTAMP", lTimeStamp);
		lRequestJSON.put("REQUEST_TYPE", "PAYMENTINST");
		lRequestJSON.put("CHECKSUM", generateCheckSum(pCautionMoneyEntity, lTimeStamp, pEmailId, pAmount, lRequestId));
		return lRequestJSON;
	}
	
	public String generateCheckSum(JSONObject pCautionMoneyEntity, String pTimeStamp, String pEmailAddress,
			String pAmount, String pRequestId) {
		String lEncryptedChecksumString = "";
		try {
			StringBuilder lCheckSumInputString = new StringBuilder();
			lCheckSumInputString.append("PAYMENTINST");
			lCheckSumInputString.append("FMT");
			lCheckSumInputString.append(ConfigReader.getProperty("paymentSystemInvoicePushcheckSumConstant"));
			lCheckSumInputString.append(pTimeStamp);
			lCheckSumInputString.append(pCautionMoneyEntity.getString("merchantId"));
			lCheckSumInputString.append(pCautionMoneyEntity.getString("bankName"));
			lCheckSumInputString.append(pRequestId);
			lCheckSumInputString.append(new BigDecimal(pAmount));
			lCheckSumInputString.append(pEmailAddress);
			lCheckSumInputString.append(pCautionMoneyEntity.getString("sellerId"));
			lCheckSumInputString.append(pCautionMoneyEntity.getString("sellerName"));
			lEncryptedChecksumString = EncryptionUtility.generateSHA256(lCheckSumInputString.toString());
			logger.debug("lCheckSumInputString: " + lCheckSumInputString.toString());
			logger.debug("lEncryptedChecksumString: " + lEncryptedChecksumString);
		} catch (Exception e) {
			logger.fatal("Exception while generating checksum : ", e);
		}
		return lEncryptedChecksumString;
	}
	
	private int updatepenaltyLedger(int pAutoGeneratedKey, JSONObject pResponseJson, String pContractNumber,
			LMDataAccessObject pLMDataAccessObject) {
		int lRecordsUpdatedCount = 0;
		try {
			String lUpdateCautionQuery = QueryHelper.getQueryByName("update_seller_penalty_ledger_master");
			List<Object> lParamList = new ArrayList<>();
			lParamList.add(pResponseJson.toString());
			String lStatus = pResponseJson.optJSONObject("payment_response") != null
					? pResponseJson.optJSONObject("payment_response").optString("status", "F")
					: "F";
			lStatus = lStatus.equalsIgnoreCase("S") ? WorkflowConstants.PAYMENT_STATUS_SUCCESS
					: WorkflowConstants.PAYMENT_STATUS_FAILURE;
			lParamList.add(lStatus);
			if (lStatus.equalsIgnoreCase(WorkflowConstants.PAYMENT_STATUS_FAILURE)
					|| (pResponseJson.optString("paymentStatus") != null
							&& (pResponseJson.optString("paymentStatus").equalsIgnoreCase("400")
									|| pResponseJson.optString("paymentStatus").equalsIgnoreCase("401")
									|| pResponseJson.optString("paymentStatus").equalsIgnoreCase("906")))) {
				lParamList.add("1");
			} else {
				lParamList.add("0");
			}
			lParamList.add(pAutoGeneratedKey);
			lRecordsUpdatedCount = pLMDataAccessObject.executeUpdate(lUpdateCautionQuery, lParamList);
		} catch (Exception e) {
			logger.fatal("Exception while updating penalty ledger : ", e);
		}

		return lRecordsUpdatedCount;
	}
	
	
	public JSONObject withdrawalAmount(String pAcountDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in withdrawalAmount : " + pAcountDetails);
		}
		JSONObject lResponse = new JSONObject();
		
		try {
			if (StringUtils.isNotBlank(pAcountDetails)) {
				 
				JSONObject lInputJson = new JSONObject(pAcountDetails);
				Double lAmount=new Double(lInputJson.getString("amount"));
				Long lTimeStamp = new Date().getTime();
				
				JSONObject lRequestJSON = new JSONObject();
				JSONObject lDataJSON = new JSONObject();
				lDataJSON.put("merchantId", lInputJson.getString("merchantId"));
				lDataJSON.put("requestId", lTimeStamp.toString());
				lDataJSON.put("sellerAccountNo",  lInputJson.getString("sellerAccountNo"));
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
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.THE_TRANSACTION_HAS_BEEN_SUCCESSFUL);
					} else if(lResponseCode ==906) {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.CONNECTION_TIME_OUT_FROM_BANK);
					}else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.THE_TRANSACTION_HAS_NOT_BEEN_SUCCESSFUL);
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.THE_TRANSACTION_HAS_NOT_BEEN_SUCCESSFUL);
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
					JSONObject lSellerThresholdJson = this.recalculateThresholdByArxId(lArxUserId);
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
	
	private JSONObject recalculateThresholdByArxId(String pArxUserId) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in recalculateThresholdByArxId : pArxUserId : " + pArxUserId);
		}
		JSONObject lResponse = new JSONObject();
		try {
			if (StringUtils.isNotBlank(pArxUserId)) {
				JSONObject lArxResponseJSON = ArxUtility.getUserDetailsByArxUserId(pArxUserId);
				if (JSONUtility.isSuccessResponse(lArxResponseJSON)) {
					JSONArray lJsonEntityDetailsArray = lArxResponseJSON.getJSONObject("arx_data")
							.getJSONArray("entityDetails");
					for (int i = 0; i < lJsonEntityDetailsArray.length(); i++) {
						JSONObject lEntityJson = lJsonEntityDetailsArray.getJSONObject(i);
						if (lEntityJson != null && lEntityJson.has("parentId")
								&& StringUtils.isNotBlank(lEntityJson.getString("parentId"))
								&& lEntityJson.getString("parentId").equalsIgnoreCase("SellerOrg")) {
							JSONObject lEntityEnvJson = lEntityJson.getJSONObject("entityEnv");
							if(lEntityEnvJson != null && lEntityEnvJson.has("CONSTITUTION_OF_FIRM") && StringUtils.isNotBlank(lEntityEnvJson.getString("CONSTITUTION_OF_FIRM"))
									&& (lEntityEnvJson.getString("CONSTITUTION_OF_FIRM").equalsIgnoreCase("NRLM") || lEntityEnvJson.getString("CONSTITUTION_OF_FIRM").equalsIgnoreCase("government") || lEntityEnvJson.getString("CONSTITUTION_OF_FIRM").equalsIgnoreCase("odop_nodal"))) {
								lResponse.put("threshold_limit", WorkflowConstants.GEM_ZERO);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										WorkflowConstants.SUCCESS);
							}
							else if((lEntityEnvJson != null && lEntityEnvJson.has("is_msme_verified") && StringUtils.isNotBlank(lEntityEnvJson.getString("is_msme_verified"))
									&& lEntityEnvJson.getString("is_msme_verified").equalsIgnoreCase("Yes")) && (lEntityEnvJson.has("msme_verification_details"))) {
								String lStringMsmeVerificationDetails=lEntityEnvJson.getString("msme_verification_details");
								JSONObject lMsmeVerificationDetailsJson = new JSONObject(lStringMsmeVerificationDetails); 
								if(lMsmeVerificationDetailsJson!=null && lMsmeVerificationDetailsJson.has("gender") && 
										StringUtils.isNotBlank(lMsmeVerificationDetailsJson.getString("gender")) && 
										lMsmeVerificationDetailsJson.getString("gender").equalsIgnoreCase("Female")) {
									lResponse.put("threshold_limit", WorkflowConstants.GEM_ZERO);
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
											WorkflowConstants.SUCCESS);
								}else if(lMsmeVerificationDetailsJson!=null && lMsmeVerificationDetailsJson.has("social_category") && 
										StringUtils.isNotBlank(lMsmeVerificationDetailsJson.getString("social_category")) && 
										(lMsmeVerificationDetailsJson.getString("social_category").equalsIgnoreCase("SC") || lMsmeVerificationDetailsJson.getString("social_category").equalsIgnoreCase("ST"))) {
									lResponse.put("threshold_limit", WorkflowConstants.GEM_ZERO);
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
											WorkflowConstants.SUCCESS);
								}else {
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
								}
							}
							else if(lEntityEnvJson != null && lEntityEnvJson.has("registration_type") && 
									StringUtils.isNotBlank(lEntityEnvJson.getString("registration_type"))
									&& (lEntityEnvJson.getString("registration_type").equalsIgnoreCase("weaver") || lEntityEnvJson.getString("registration_type").equalsIgnoreCase("artisan"))) {
								lResponse.put("threshold_limit", WorkflowConstants.GEM_ZERO);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										WorkflowConstants.SUCCESS);
							}
							else {
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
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
		} catch (Exception e) {
			logger.fatal("Exception in recalculateThresholdByArxId : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in recalculateThresholdByArxId : ", e1);
			}
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving recalculateThresholdByArxId : lResponse : " + lResponse);
		}
		return lResponse;
	}
}
