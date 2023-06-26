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
				lDataJSON.put(LiteralConstants.BANK_NAME, "");
				lDataJSON.put(LiteralConstants.REQUESTID, lTimeStamp.toString());
				lRequestJSON.put(LiteralConstants.DATA, lDataJSON);
				lRequestJSON.put(LiteralConstants.EMAILID, lInputJson.getString(LiteralConstants.SELLER_EMAIL_ID));
				lRequestJSON.put(LiteralConstants.SELLERNAME, lInputJson.getString(LiteralConstants.SELLER_NAME));
				lRequestJSON.put(LiteralConstants.SELLERID, lInputJson.getString(LiteralConstants.SELLER_ORG_ID));
				lRequestJSON.put(LiteralConstants.CLIENT_ID, LiteralConstants.FMT);
				lRequestJSON.put(LiteralConstants.TIMESTAMP, lTimeStamp.toString());
				lRequestJSON.put(LiteralConstants.REQUEST_TYPE, "BANKLIST");

				StringBuilder lCheckSumInputString = new StringBuilder();
				lCheckSumInputString.append("BANKLIST");
				lCheckSumInputString.append(LiteralConstants.FMT);
				lCheckSumInputString.append(ConfigReader.getProperty(LiteralConstants.PAYMENT_SYSTEM_INVOICE_PUSH_CHECKSUM_CONSTANT));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.SELLER_EMAIL_ID));
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.SELLER_ORG_ID));
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.SELLER_NAME));

				String lEncryptedChecksumString = EncryptionUtility.generateSHA256(lCheckSumInputString.toString());
				lRequestJSON.put(LiteralConstants.CHECKSUM, lEncryptedChecksumString);
				if (logger.isDebugEnabled())
					logger.debug("getBankList : lRequestJSON : " + lRequestJSON.toString());
				ClientResponse response = WebServiceUtil.getClientResponse(
						ConfigReader.getProperty("PAYMENT_CM_BANK_LIST_URL"), lRequestJSON.toString(),
						MediaType.APPLICATION_JSON);
				if (response.getStatus() == Status.OK.getStatusCode()) {
					JSONObject lResponseJSON = new JSONObject(response.getEntity(String.class));
					if (logger.isDebugEnabled())
						logger.debug("getBankList : lResponseJSON : " + lResponseJSON.toString());
					int lResponseCode = lResponseJSON.getInt(WorkflowConstants.RESPONSE_CODE);
					if (lResponseCode == Status.OK.getStatusCode()) {
						lResponse.put("bank_data",
								lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).getJSONArray("bankData"));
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
				lDataJSON.put(LiteralConstants.SELLERID_LOWERCASE, lInputJson.getString(LiteralConstants.SELLER_ORG_ID));
				lDataJSON.put(WorkflowConstants.MOBILE_NO, lInputJson.getString("seller_contact_no"));
				String lSellerThresholdLimit = ConfigReader.getProperty("CM_THRESHOLD_BASE_LIMIT");
				JSONObject lSellerThresholdJson = this
						.getSellerThresholdLimitByArxId(lInputJson.getString(LiteralConstants.ARX_USER_ID));
				if (JSONUtility.isSuccessResponse(lSellerThresholdJson) && lSellerThresholdJson.has(LiteralConstants.THRESHOLD_LIMIT)
						&& StringUtils.isNotBlank(lSellerThresholdJson.getString(LiteralConstants.THRESHOLD_LIMIT))) {
					lSellerThresholdLimit = lSellerThresholdJson.getString(LiteralConstants.THRESHOLD_LIMIT);
				}
				
				lDataJSON.put("sellerThreshHoldLimit", lSellerThresholdLimit);
				lDataJSON.put("createdDate", lcreatedDate);
				lDataJSON.put(LiteralConstants.REQUESTID, lTimeStamp.toString());

				lRequestJSON.put(LiteralConstants.MERCHANTID, lInputJson.getString(LiteralConstants.MERCHANT_ID));
				lRequestJSON.put(LiteralConstants.DATA, lDataJSON);
				lRequestJSON.put(LiteralConstants.BANKNAME, lInputJson.getString(LiteralConstants.BANK_NAME_1));
				lRequestJSON.put(LiteralConstants.EMAILID, lInputJson.getString(LiteralConstants.SELLER_EMAIL_ID));
				lRequestJSON.put(LiteralConstants.SELLERNAME, lInputJson.getString(LiteralConstants.SELLER_NAME));
				lRequestJSON.put(LiteralConstants.SELLERID, lInputJson.getString(LiteralConstants.SELLER_ORG_ID));
				lRequestJSON.put(LiteralConstants.CLIENT_ID, LiteralConstants.FMT);
				lRequestJSON.put(LiteralConstants.TIMESTAMP, lTimeStamp.toString());
				lRequestJSON.put(LiteralConstants.REQUEST_TYPE, "ACCOUNTCREATION");

				StringBuilder lCheckSumInputString = new StringBuilder();
				lCheckSumInputString.append("ACCOUNTCREATION");
				lCheckSumInputString.append(LiteralConstants.FMT);
				lCheckSumInputString.append(ConfigReader.getProperty(LiteralConstants.PAYMENT_SYSTEM_INVOICE_PUSH_CHECKSUM_CONSTANT));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.MERCHANT_ID));
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.BANK_NAME_1));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.SELLER_EMAIL_ID));
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.SELLER_ORG_ID));
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.SELLER_NAME));

				String lEncryptedChecksumString = EncryptionUtility.generateSHA256(lCheckSumInputString.toString());
				lRequestJSON.put(LiteralConstants.CHECKSUM, lEncryptedChecksumString);
				if (logger.isDebugEnabled())
					logger.debug("createAccount : lRequestJSON : " + lRequestJSON.toString());
				ClientResponse response = WebServiceUtil.getClientResponse(
						ConfigReader.getProperty("PAYMENT_CM_CREATE_ACCOUNT_URL"), lRequestJSON.toString(),
						MediaType.APPLICATION_JSON);
				if (response.getStatus() == Status.OK.getStatusCode()) {
					JSONObject lResponseJSON = new JSONObject(response.getEntity(String.class));
					if (logger.isDebugEnabled())
						logger.debug("createAccount : lResponseJSON : " + lResponseJSON.toString());
					int lResponseCode = lResponseJSON.getInt(WorkflowConstants.RESPONSE_CODE);
					if (lResponseCode == Status.OK.getStatusCode()) {
						if (lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).has("sellerThresholdLimit"))
							lResponse.put("seller_threshold_limit",
									lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).get("sellerThresholdLimit"));
						if (lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).has(LiteralConstants.SELLER_ACCOUNT_NO))
							lResponse.put(LiteralConstants.SELLER_ACCOUNT_NO_LOWERCASE,
									lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).get(LiteralConstants.SELLER_ACCOUNT_NO));
						if (lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).has(WorkflowConstants.IFSC_CODE))
							lResponse.put("ifsc_code", lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).get(WorkflowConstants.IFSC_CODE));
						lResponse.put(LiteralConstants.SELLER_EMAIL_ID, lInputJson.getString(LiteralConstants.SELLER_EMAIL_ID));
						MailNotificationUtility.cmAccountCreationNotification(lResponse);
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
					} else if (lResponseCode == 502) {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
								lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).getString("errorResponse"));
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
				lDataJSON.put(LiteralConstants.SELLER_ACCOUNT_NO, lInputJson.getString(LiteralConstants.SELLER_ACCOUNT_NO_LOWERCASE));
				lDataJSON.put(LiteralConstants.REQUESTID, lTimeStamp.toString());

				lRequestJSON.put(LiteralConstants.MERCHANTID, lInputJson.getString(LiteralConstants.MERCHANT_ID));
				lRequestJSON.put(LiteralConstants.DATA, lDataJSON);
				lRequestJSON.put(LiteralConstants.BANKNAME, lInputJson.getString(LiteralConstants.BANK_NAME_1));
				lRequestJSON.put(LiteralConstants.EMAILID, lInputJson.getString(LiteralConstants.SELLER_EMAIL_ID));
				lRequestJSON.put(LiteralConstants.SELLERNAME, lInputJson.getString(LiteralConstants.SELLER_NAME));
				lRequestJSON.put(LiteralConstants.SELLERID, lInputJson.getString(LiteralConstants.SELLER_ORG_ID));
				lRequestJSON.put(LiteralConstants.CLIENT_ID, LiteralConstants.FMT);
				lRequestJSON.put(LiteralConstants.TIMESTAMP, lTimeStamp.toString());
				lRequestJSON.put(LiteralConstants.REQUEST_TYPE, "SELLERACCOUNTMGT");

				StringBuilder lCheckSumInputString = new StringBuilder();
				lCheckSumInputString.append("SELLERACCOUNTMGT");
				lCheckSumInputString.append(LiteralConstants.FMT);
				lCheckSumInputString.append(ConfigReader.getProperty(LiteralConstants.PAYMENT_SYSTEM_INVOICE_PUSH_CHECKSUM_CONSTANT));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.MERCHANT_ID));
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.BANK_NAME_1));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.SELLER_EMAIL_ID));
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.SELLER_ORG_ID));
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.SELLER_NAME));

				String lEncryptedChecksumString = EncryptionUtility.generateSHA256(lCheckSumInputString.toString());
				lRequestJSON.put(LiteralConstants.CHECKSUM, lEncryptedChecksumString);
				if (logger.isDebugEnabled())
					logger.debug("getAccountManagement : lRequestJSON : " + lRequestJSON.toString());
				ClientResponse response = WebServiceUtil.getClientResponse(
						ConfigReader.getProperty("PAYMENT_CM_SELLER_ACCOUNT_MANAGEMENT_URL"), lRequestJSON.toString(),
						MediaType.APPLICATION_JSON);
				if (response.getStatus() == Status.OK.getStatusCode()) {
					JSONObject lResponseJSON = new JSONObject(response.getEntity(String.class));
					if (logger.isDebugEnabled())
						logger.debug("getAccountManagement : lResponseJSON : " + lResponseJSON.toString());
					int lResponseCode = lResponseJSON.getInt(WorkflowConstants.RESPONSE_CODE);
					if (lResponseCode == Status.OK.getStatusCode()) {
						lResponse.put(LiteralConstants.REDIRECT_URL,
								lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).get("redirectUrl"));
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
				lDataJSON.put(LiteralConstants.SELLER_ACCOUNT_NO, lInputJson.getString(LiteralConstants.SELLER_ACCOUNT_NO_LOWERCASE));
				lDataJSON.put(LiteralConstants.REQUESTID, lTimeStamp.toString());
				if(lInputJson.has(LiteralConstants.THRESHOLD_LIMIT)) {
					lDataJSON.put(LiteralConstants.THRESHOLD_LIMIT_1, lInputJson.getString(LiteralConstants.THRESHOLD_LIMIT));
				}

				lRequestJSON.put(LiteralConstants.MERCHANTID, lInputJson.getString(LiteralConstants.MERCHANT_ID));
				lRequestJSON.put(LiteralConstants.DATA, lDataJSON);
				lRequestJSON.put(LiteralConstants.BANKNAME, lInputJson.getString(LiteralConstants.BANK_NAME_1));
				lRequestJSON.put(LiteralConstants.EMAILID, lInputJson.getString(LiteralConstants.SELLER_EMAIL_ID));
				lRequestJSON.put(LiteralConstants.SELLERNAME, lInputJson.getString(LiteralConstants.SELLER_NAME));
				lRequestJSON.put(LiteralConstants.SELLERID, lInputJson.getString(LiteralConstants.SELLER_ORG_ID));
				lRequestJSON.put(LiteralConstants.CLIENT_ID, LiteralConstants.FMT);
				lRequestJSON.put(LiteralConstants.TIMESTAMP, lTimeStamp.toString());
				lRequestJSON.put(LiteralConstants.REQUEST_TYPE, "BALANCEENQUIRY");

				StringBuilder lCheckSumInputString = new StringBuilder();
				lCheckSumInputString.append("BALANCEENQUIRY");
				lCheckSumInputString.append(LiteralConstants.FMT);
				lCheckSumInputString.append(ConfigReader.getProperty(LiteralConstants.PAYMENT_SYSTEM_INVOICE_PUSH_CHECKSUM_CONSTANT));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.MERCHANT_ID));
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.BANK_NAME_1));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.SELLER_EMAIL_ID));
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.SELLER_ORG_ID));
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.SELLER_NAME));

				String lEncryptedChecksumString = EncryptionUtility.generateSHA256(lCheckSumInputString.toString());
				lRequestJSON.put(LiteralConstants.CHECKSUM, lEncryptedChecksumString);
				if (logger.isDebugEnabled())
					logger.debug("getBalanceEnquiry : lRequestJSON : " + lRequestJSON.toString());
				ClientResponse response = WebServiceUtil.getClientResponse(
						ConfigReader.getProperty("PAYMENT_CM_SELLER_BALANCE_ENQUIRY_URL"), lRequestJSON.toString(),
						MediaType.APPLICATION_JSON);
				if (response.getStatus() == Status.OK.getStatusCode()) {
					JSONObject lResponseJSON = new JSONObject(response.getEntity(String.class));
					if (logger.isDebugEnabled())
						logger.debug("getBalanceEnquiry : lResponseJSON : " + lResponseJSON.toString());
					int lResponseCode = lResponseJSON.getInt(WorkflowConstants.RESPONSE_CODE);
					if (lResponseCode == Status.OK.getStatusCode()) {
						lResponse.put(LiteralConstants.SELLER_ACCOUNT_NO_LOWERCASE,
								lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).get(LiteralConstants.SELLER_ACCOUNT_NO));
						lResponse.put(LiteralConstants.SELLER_ACCOUNT_BALANCE,
								lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).get(LiteralConstants.ACCOUNT_BALANCE));
						lResponse.put(LiteralConstants.REQUEST_ID, lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).get(LiteralConstants.REQUESTID));
						lResponse.put(LiteralConstants.STATUS, lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).get(LiteralConstants.STATUS));
						if(lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).has(LiteralConstants.THRESHOLD_LIMIT_1)) {
							lResponse.put(LiteralConstants.THRESHOLD_LIMIT, lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).get(LiteralConstants.THRESHOLD_LIMIT_1));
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
				JSONObject lArxResponseJSON = ArxUtility.getUserDetailsByArxUserId(lInputJson.getString(LiteralConstants.ARX_USER_ID));
				if (JSONUtility.isSuccessResponse(lArxResponseJSON)) {
					JSONArray lJsonEntityDetailsArray = lArxResponseJSON.getJSONObject(LiteralConstants.ARX_DATA)
							.getJSONArray(LiteralConstants.ENTITYDETAILS);
					for (int i = 0; i < lJsonEntityDetailsArray.length(); i++) {
						JSONObject lEntityJson = lJsonEntityDetailsArray.getJSONObject(i);
						if (lEntityJson != null && lEntityJson.has(LiteralConstants.PARENTID)
								&& StringUtils.isNotBlank(lEntityJson.getString(LiteralConstants.PARENTID))
								&& lEntityJson.getString(LiteralConstants.PARENTID).equalsIgnoreCase(WorkflowConstants.SELLER_PARENT_ID)) {
							JSONObject lEntityEnvJson = lEntityJson.getJSONObject(LiteralConstants.ENTITYENV);
							if (lEntityEnvJson.has(LiteralConstants.CAUTION_MONEY) && lEntityEnvJson.get(LiteralConstants.CAUTION_MONEY) != null
									&& StringUtils.isNotBlank(lEntityEnvJson.getString(LiteralConstants.CAUTION_MONEY))) {
								lResponse.put(LiteralConstants.CAUTION_MONEY,
										new JSONObject(lEntityEnvJson.getString(LiteralConstants.CAUTION_MONEY)));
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
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.INVALID_ARX_USER_ID);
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
					JSONArray lJsonEntityDetailsArray = lArxResponseJSON.getJSONObject(LiteralConstants.ARX_DATA)
							.getJSONArray(LiteralConstants.ENTITYDETAILS);
					BigDecimal lSellerTurnOver = new BigDecimal(WorkflowConstants.GEM_ZERO);
					int lAssessmentYear = 0;
					for (int i = 0; i < lJsonEntityDetailsArray.length(); i++) {
						JSONObject lEntityJson = lJsonEntityDetailsArray.getJSONObject(i);
						if (lEntityJson != null && lEntityJson.has(LiteralConstants.PARENTID)
								&& StringUtils.isNotBlank(lEntityJson.getString(LiteralConstants.PARENTID))
								&& lEntityJson.getString(LiteralConstants.PARENTID).equalsIgnoreCase(WorkflowConstants.SELLER_PARENT_ID)) {
							JSONObject lEntityEnvJson = lEntityJson.getJSONObject(LiteralConstants.ENTITYENV);
							if(lEntityEnvJson != null && lEntityEnvJson.has(LiteralConstants.CONSTITUTION_OF_FIRM) && StringUtils.isNotBlank(lEntityEnvJson.getString(LiteralConstants.CONSTITUTION_OF_FIRM))
									&& (lEntityEnvJson.getString(LiteralConstants.CONSTITUTION_OF_FIRM).equalsIgnoreCase("NRLM") || lEntityEnvJson.getString(LiteralConstants.CONSTITUTION_OF_FIRM).equalsIgnoreCase("government") || lEntityEnvJson.getString(LiteralConstants.CONSTITUTION_OF_FIRM).equalsIgnoreCase("odop_nodal"))) {
								lResponse.put(LiteralConstants.THRESHOLD_LIMIT, WorkflowConstants.GEM_ZERO);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										WorkflowConstants.SUCCESS);
							}
							else if((lEntityEnvJson != null && lEntityEnvJson.has(LiteralConstants.IS_NAME_VERIFIED) && StringUtils.isNotBlank(lEntityEnvJson.getString(LiteralConstants.IS_NAME_VERIFIED))
									&& lEntityEnvJson.getString(LiteralConstants.IS_NAME_VERIFIED).equalsIgnoreCase(WorkflowConstants.GEM_YES)) && (lEntityEnvJson.has(LiteralConstants.MSME_VERIFICATION_DETAILS))) {
								String lStringMsmeVerificationDetails=lEntityEnvJson.getString(LiteralConstants.MSME_VERIFICATION_DETAILS);
								JSONObject lMsmeVerificationDetailsJson = new JSONObject(lStringMsmeVerificationDetails); 
								if(lMsmeVerificationDetailsJson!=null && lMsmeVerificationDetailsJson.has(LiteralConstants.GENDER) && 
										StringUtils.isNotBlank(lMsmeVerificationDetailsJson.getString(LiteralConstants.GENDER)) && 
										lMsmeVerificationDetailsJson.getString(LiteralConstants.GENDER).equalsIgnoreCase("Female")) {
									lResponse.put(LiteralConstants.THRESHOLD_LIMIT, WorkflowConstants.GEM_ZERO);
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
											WorkflowConstants.SUCCESS);
								}else if(lMsmeVerificationDetailsJson!=null && lMsmeVerificationDetailsJson.has(LiteralConstants.SOCIAL_CATEGORY) && 
										StringUtils.isNotBlank(lMsmeVerificationDetailsJson.getString(LiteralConstants.SOCIAL_CATEGORY)) && 
										(lMsmeVerificationDetailsJson.getString(LiteralConstants.SOCIAL_CATEGORY).equalsIgnoreCase("SC") || lMsmeVerificationDetailsJson.getString(LiteralConstants.SOCIAL_CATEGORY).equalsIgnoreCase("ST"))) {
									lResponse.put(LiteralConstants.THRESHOLD_LIMIT, WorkflowConstants.GEM_ZERO);
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
											WorkflowConstants.SUCCESS);
								}
							}
							else if(lEntityEnvJson != null && lEntityEnvJson.has(LiteralConstants.REGISTRATION_TYPE) && 
									StringUtils.isNotBlank(lEntityEnvJson.getString(LiteralConstants.REGISTRATION_TYPE))
									&& (lEntityEnvJson.getString(LiteralConstants.REGISTRATION_TYPE).equalsIgnoreCase("weaver") || lEntityEnvJson.getString(LiteralConstants.REGISTRATION_TYPE).equalsIgnoreCase("artisan"))) {
								lResponse.put(LiteralConstants.THRESHOLD_LIMIT, WorkflowConstants.GEM_ZERO);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										WorkflowConstants.SUCCESS);
							}
							else if (lEntityEnvJson.has(LiteralConstants.ASSESSMENT_DETAIL)
									&& lEntityEnvJson.get(LiteralConstants.ASSESSMENT_DETAIL) != null
									&& StringUtils.isNotBlank(lEntityEnvJson.getString(LiteralConstants.ASSESSMENT_DETAIL))) {
								JSONArray lAssessmentDetailJsonArray = new JSONArray(
										lEntityEnvJson.getString(LiteralConstants.ASSESSMENT_DETAIL));
								for (int j = 0; j < lAssessmentDetailJsonArray.length(); j++) {
									JSONObject lAssessmentDetailJson = lAssessmentDetailJsonArray.getJSONObject(j);
									if (lAssessmentDetailJson != null && lAssessmentDetailJson.has(LiteralConstants.STATUS)
											&& StringUtils.isNotBlank(lAssessmentDetailJson.getString(LiteralConstants.STATUS))
											&& lAssessmentDetailJson.getString(LiteralConstants.STATUS).equalsIgnoreCase("active")
											&& lAssessmentDetailJson.has(LiteralConstants.VERIFICATION_STATUS)
											&& StringUtils
													.isNotBlank(lAssessmentDetailJson.getString(LiteralConstants.VERIFICATION_STATUS))
											&& lAssessmentDetailJson.getString(LiteralConstants.VERIFICATION_STATUS)
													.equalsIgnoreCase("verified")
											&& lAssessmentDetailJson.has(LiteralConstants.SALES_GROSS_RECEIPT_OF_BUSINESS)
											&& StringUtils.isNotBlank(
													lAssessmentDetailJson.getString(LiteralConstants.SALES_GROSS_RECEIPT_OF_BUSINESS))
											&& lAssessmentDetailJson.has(LiteralConstants.ASSESSMENT_YEAR) && StringUtils
													.isNotBlank(lAssessmentDetailJson.getString(LiteralConstants.ASSESSMENT_YEAR))) {
										if (lAssessmentYear < Integer
												.parseInt(lAssessmentDetailJson.getString(LiteralConstants.ASSESSMENT_YEAR))) {
											lAssessmentYear = Integer
													.parseInt(lAssessmentDetailJson.getString(LiteralConstants.ASSESSMENT_YEAR));
											lSellerTurnOver = new BigDecimal(
													lAssessmentDetailJson.getString(LiteralConstants.SALES_GROSS_RECEIPT_OF_BUSINESS));
											lResponse.put(LiteralConstants.SELLER_TURNOVER, lSellerTurnOver.toString());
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
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.INVALID_ARX_USER_ID);
			}
			if (JSONUtility.isSuccessResponse(lResponse) && lResponse.has(LiteralConstants.SELLER_TURNOVER)) {
				String lSellerTurnover = lResponse.getString(LiteralConstants.SELLER_TURNOVER);
				String lThresholdQuery = "select threshold_limit from cm_turnover_wise_slab_rule where ? >= min_amount and ? < max_amount and is_active = ?";
				//and slab_fy = ?";
				List<String> lQueryParam = new ArrayList<>();
				lQueryParam.add(lSellerTurnover);
				lQueryParam.add(lSellerTurnover);
				lQueryParam.add("Y");
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lThresholdQuery, lQueryParam);
				if (StringUtils.isNotEmpty(lDataList)) {
					lResponse.put(LiteralConstants.THRESHOLD_LIMIT, lDataList.get(0).get(LiteralConstants.THRESHOLD_LIMIT).toString());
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

				lDataJSON.put(LiteralConstants.REQUESTID, lTimeStamp.toString());
				lDataJSON.put(LiteralConstants.SELLER_ACCOUNT_NO, lInputJson.getString(LiteralConstants.SELLER_ACCOUNT_NO_LOWERCASE));
				lDataJSON.put(LiteralConstants.TYPE, "p");
				lDataJSON.put(LiteralConstants.AMOUNT, "100");
				lDataJSON.put(LiteralConstants.PAYMENT_ID_1, "PT98336");
				lDataJSON.put(WorkflowConstants.REASON, "Debit amount");

				lRequestJSON.put(LiteralConstants.MERCHANTID, lInputJson.getString(LiteralConstants.MERCHANT_ID));
				lRequestJSON.put(LiteralConstants.DATA, lDataJSON);
				lRequestJSON.put(LiteralConstants.BANKNAME, lInputJson.getString(LiteralConstants.BANK_NAME_1));
				lRequestJSON.put(LiteralConstants.EMAILID, lInputJson.getString(LiteralConstants.SELLER_EMAIL_ID));
				lRequestJSON.put(LiteralConstants.SELLERNAME, lInputJson.getString(LiteralConstants.SELLER_NAME));
				lRequestJSON.put(LiteralConstants.SELLERID, lInputJson.getString(LiteralConstants.SELLER_ORG_ID));
				lRequestJSON.put(LiteralConstants.CLIENT_ID, LiteralConstants.FMT);
				lRequestJSON.put(LiteralConstants.TIMESTAMP, lTimeStamp.toString());
				lRequestJSON.put(LiteralConstants.REQUEST_TYPE, LiteralConstants.PAYMENT_INST);

				StringBuilder lCheckSumInputString = new StringBuilder();
				lCheckSumInputString.append(LiteralConstants.PAYMENT_INST);
				lCheckSumInputString.append(LiteralConstants.FMT);
				lCheckSumInputString.append(ConfigReader.getProperty(LiteralConstants.PAYMENT_SYSTEM_INVOICE_PUSH_CHECKSUM_CONSTANT));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.MERCHANT_ID));
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.BANK_NAME_1));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.SELLER_EMAIL_ID));
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.SELLER_ORG_ID));
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.SELLER_NAME));

				String lEncryptedChecksumString = EncryptionUtility.generateSHA256(lCheckSumInputString.toString());
				lRequestJSON.put(LiteralConstants.CHECKSUM, lEncryptedChecksumString);
				if (logger.isDebugEnabled())
					logger.debug("getPaymentInstruction : lRequestJSON : " + lRequestJSON.toString());
				ClientResponse response = WebServiceUtil.getClientResponse(
						ConfigReader.getProperty("PAYMENT_CM_SELLER_PAYMENT_INSTRUCTION_URL"), lRequestJSON.toString(),
						MediaType.APPLICATION_JSON);
				if (response.getStatus() == Status.OK.getStatusCode()) {
					JSONObject lResponseJSON = new JSONObject(response.getEntity(String.class));
					if (logger.isDebugEnabled())
						logger.debug("getPaymentInstruction : lResponseJSON : " + lResponseJSON.toString());
					int lResponseCode = lResponseJSON.getInt(WorkflowConstants.RESPONSE_CODE);
					if (lResponseCode == Status.OK.getStatusCode()) {
						lResponse.put(LiteralConstants.SELLER_ACCOUNT_NO_LOWERCASE,
								lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).get(LiteralConstants.SELLER_ACCOUNT_NO));
						lResponse.put(LiteralConstants.SELLER_ACCOUNT_BALANCE,
								lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).get(LiteralConstants.ACCOUNT_BALANCE));
						lResponse.put(LiteralConstants.REQUEST_ID, lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).get(LiteralConstants.REQUESTID));
						lResponse.put(LiteralConstants.STATUS, lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).get(LiteralConstants.STATUS));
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
				String lFmtAuthToken = ConfigReader.getProperty(LiteralConstants.FMT_AUTH_TOKEN);
				lInputJson = new JSONObject(pPenaltyRefundDetails);
				lAuthToken = lInputJson.getString(LiteralConstants.AUTHTOKEN);
				if (lFmtAuthToken.equals(lAuthToken)) {
					JSONArray lPenaltyRefundDetails = lInputJson.getJSONArray(LiteralConstants.DATA);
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
						lPenaltyRefundQueryParam.add(lPenaltyRefundDetail.getString(LiteralConstants.ORGANIZATION_ID));
						lSelectPenaltyRefundDetailsQuery = QueryHelper
								.getQueryByName("get_cm_seller_penalty_refund_details_by_orgId");
						resultSet = lMDataAccessObject.fetchValues(lSelectPenaltyRefundDetailsQuery,
								lPenaltyRefundQueryParam);
						if (StringUtils.isNotEmpty(resultSet)) {
							for (HashMap<String, Object> resultRow : resultSet) {
								if (resultRow.get(LiteralConstants.TRANSACTION_ID).toString()
										.equals(lPenaltyRefundDetail.getString(LiteralConstants.TRANSACTION_ID))) {
									lPenaltyRefundUpdateQueryParam = new ArrayList<>();
									lPenaltyRefundUpdateQueryParam
											.add(lPenaltyRefundDetail.getString(WorkflowConstants.REFERENCE_NUMBER));
									lPenaltyRefundUpdateQueryParam.add(lPenaltyRefundDetail.getString(LiteralConstants.REQUEST_DATE_1));
									lPenaltyRefundUpdateQueryParam
											.add(lPenaltyRefundDetail.getString(LiteralConstants.TRANSACTION_ID));
									lPenaltyRefundUpdateQueryParam
											.add(lPenaltyRefundDetail.getString(LiteralConstants.TRANSACTION_DATE));
									lPenaltyRefundUpdateQueryParam
											.add(lPenaltyRefundDetail.getString(LiteralConstants.TRANSACTION_TYPE));
									lPenaltyRefundUpdateQueryParam
											.add(lPenaltyRefundDetail.getString(LiteralConstants.TRANSACTION_STATUS));
									lPenaltyRefundUpdateQueryParam
											.add(lPenaltyRefundDetail.getString(LiteralConstants.PAYMENT_STATUS));
									lPenaltyRefundUpdateQueryParam.add(lPenaltyRefundDetail.getString(LiteralConstants.PAYMENT_DATE));
									lPenaltyRefundUpdateQueryParam.add(lPenaltyRefundDetail.getString(LiteralConstants.AMOUNT));
									lPenaltyRefundUpdateQueryParam.add(lPenaltyRefundDetail.getString(WorkflowConstants.REASON));
									lPenaltyRefundUpdateQueryParam.add(lPenaltyRefundDetail.getString(LiteralConstants.CLIENT_ID_1));
									lPenaltyRefundUpdateQueryParam
											.add(lPenaltyRefundDetail.getString(LiteralConstants.ORGANIZATION_ID));
									lPenaltyRefundUpdateQueryParam
											.add(lPenaltyRefundDetail.getString(LiteralConstants.TRANSACTION_ID));
									lMDataAccessObject.executeUpdate(lUpdatePenaltyRefundDetailsQuery,
											lPenaltyRefundUpdateQueryParam);
								}
							}
						} else {
							lInputParamsList.add(lPenaltyRefundDetail.getString(LiteralConstants.ORGANIZATION_ID));
							lInputParamsList.add(lPenaltyRefundDetail.getString(WorkflowConstants.REFERENCE_NUMBER));
							lInputParamsList.add(lPenaltyRefundDetail.getString(LiteralConstants.REQUEST_DATE_1));
							lInputParamsList.add(lPenaltyRefundDetail.getString(LiteralConstants.TRANSACTION_ID));
							lInputParamsList.add(lPenaltyRefundDetail.getString(LiteralConstants.TRANSACTION_DATE));
							lInputParamsList.add(lPenaltyRefundDetail.getString(LiteralConstants.TRANSACTION_TYPE));
							lInputParamsList.add(lPenaltyRefundDetail.getString(LiteralConstants.TRANSACTION_STATUS));
							lInputParamsList.add(lPenaltyRefundDetail.getString(LiteralConstants.PAYMENT_STATUS));
							lInputParamsList.add(lPenaltyRefundDetail.getString(LiteralConstants.PAYMENT_DATE));
							lInputParamsList.add(lPenaltyRefundDetail.getString(LiteralConstants.AMOUNT));
							lInputParamsList.add(lPenaltyRefundDetail.getString(WorkflowConstants.REASON));
							lInputParamsList.add(lPenaltyRefundDetail.getString(LiteralConstants.CLIENT_ID_1));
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
					lFinalDataJSON.put(LiteralConstants.REQUEST, lDataJSON);
					lResponse.put(LiteralConstants.META, lFinalDataJSON);
					if (logger.isDebugEnabled())
						logger.debug(" in createPenaltyRefundDetails row" + lResult);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid authToken");
					JSONObject lErrorJSON = new JSONObject();
					lErrorJSON.put(LiteralConstants.AUTHTOKEN, lAuthToken);
					JSONObject lFinalErroJSON = new JSONObject();
					lFinalErroJSON.put(LiteralConstants.REQUEST, lErrorJSON);
					lResponse.put(LiteralConstants.META, lFinalErroJSON);
				}
			}
		} catch (Exception e) {
			logger.fatal("Exception in createPenaltyRefundDetails : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
				JSONObject lSqlErrorJSON = new JSONObject();
				lSqlErrorJSON.put(LiteralConstants.TRANSACTION_ID, lPenaltyRefundDetail.getString(LiteralConstants.TRANSACTION_ID));
				lSqlErrorJSON.put(WorkflowConstants.RESPONSE_CODE, "SQL exception");
				lSqlErrorJSON.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
				JSONArray lSqlErrorJSONArray = new JSONArray();
				lSqlErrorJSONArray.put(lSqlErrorJSON);
				lResponse.put(LiteralConstants.DATA, lSqlErrorJSONArray);
				JSONObject lErrorJSON = new JSONObject();
				lErrorJSON.put(LiteralConstants.AUTHTOKEN, lAuthToken);
				JSONObject lFinalErroJSON = new JSONObject();
				lFinalErroJSON.put(LiteralConstants.REQUEST, lErrorJSON);
				lResponse.put(LiteralConstants.META, lFinalErroJSON);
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
		lArxJson.put(LiteralConstants.ARX_USER_ID, pArxSellerId);

		JSONObject lEntity = this.getEntity(lArxJson.toString());
		if (JSONUtility.isSuccessResponse(lEntity)) {
			JSONObject lCautionMoneyEntity = lEntity.optJSONObject(LiteralConstants.CAUTION_MONEY);
			if (lCautionMoneyEntity != null && lCautionMoneyEntity.optString("accountStatus")
					.equalsIgnoreCase(WorkflowConstants.ACTIVE_STATUS)) {
				try {
					String lPenaltyAmount = this
							.getPenaltyAmount(pAmount, pRate, lCautionMoneyEntity.optString("sellerThreshHoldLimit"))
							.toString();
					JSONObject lRequestJson = this.constructPaymentRequestJson(lPenaltyAmount, pReason, pContractNumber,
							lCautionMoneyEntity, lEntity.optString(WorkflowConstants.EMAIL_ADDRESS, ""));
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

						this.updatepenaltyLedger(lAutoGeneratedKey, lResponseJson, pContractNumber, lMDataAccessObject);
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

			return lOrderPenalty.compareTo(lCautionMoneyPenalty) > 0 ? lCautionMoneyPenalty : lOrderPenalty;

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
		lDataJSON.put(LiteralConstants.REQUESTID, lRequestId);
		lDataJSON.put(LiteralConstants.SELLER_ACCOUNT_NO, pCautionMoneyEntity.getString(LiteralConstants.SELLER_ACCOUNT_NO));
		lDataJSON.put(LiteralConstants.TYPE, "p");
		lDataJSON.put(LiteralConstants.AMOUNT, pAmount);
		lDataJSON.put(LiteralConstants.PAYMENT_ID_1, "PI-" + lTimeStamp);
		lDataJSON.put(WorkflowConstants.REASON, pReason);
		lDataJSON.put(WorkflowConstants.REFERENCE_NUMBER, pContractNumber);

		lRequestJSON.put(LiteralConstants.DATA, lDataJSON);

		lRequestJSON.put(LiteralConstants.MERCHANTID, pCautionMoneyEntity.getString(LiteralConstants.MERCHANT_ID_1));
		lRequestJSON.put(LiteralConstants.BANKNAME, pCautionMoneyEntity.getString(LiteralConstants.BANK_NAME));
		lRequestJSON.put(LiteralConstants.EMAILID, pEmailId);
		lRequestJSON.put(LiteralConstants.SELLERNAME, pCautionMoneyEntity.getString(LiteralConstants.SELLER_NAME_1));
		lRequestJSON.put(LiteralConstants.SELLERID, pCautionMoneyEntity.getString(LiteralConstants.SELLERID_LOWERCASE));
		lRequestJSON.put(LiteralConstants.CLIENT_ID, LiteralConstants.FMT);
		lRequestJSON.put(LiteralConstants.TIMESTAMP, lTimeStamp);
		lRequestJSON.put(LiteralConstants.REQUEST_TYPE, LiteralConstants.PAYMENT_INST);
		lRequestJSON.put(LiteralConstants.CHECKSUM, generateCheckSum(pCautionMoneyEntity, lTimeStamp, pEmailId, pAmount, lRequestId));
		return lRequestJSON;
	}
	
	public String generateCheckSum(JSONObject pCautionMoneyEntity, String pTimeStamp, String pEmailAddress,
			String pAmount, String pRequestId) {
		String lEncryptedChecksumString = "";
		try {
			StringBuilder lCheckSumInputString = new StringBuilder();
			lCheckSumInputString.append(LiteralConstants.PAYMENT_INST);
			lCheckSumInputString.append(LiteralConstants.FMT);
			lCheckSumInputString.append(ConfigReader.getProperty(LiteralConstants.PAYMENT_SYSTEM_INVOICE_PUSH_CHECKSUM_CONSTANT));
			lCheckSumInputString.append(pTimeStamp);
			lCheckSumInputString.append(pCautionMoneyEntity.getString(LiteralConstants.MERCHANT_ID_1));
			lCheckSumInputString.append(pCautionMoneyEntity.getString(LiteralConstants.BANK_NAME));
			lCheckSumInputString.append(pRequestId);
			lCheckSumInputString.append(new BigDecimal(pAmount));
			lCheckSumInputString.append(pEmailAddress);
			lCheckSumInputString.append(pCautionMoneyEntity.getString(LiteralConstants.SELLERID_LOWERCASE));
			lCheckSumInputString.append(pCautionMoneyEntity.getString(LiteralConstants.SELLER_NAME_1));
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
					? pResponseJson.optJSONObject("payment_response").optString(LiteralConstants.STATUS, "F")
					: "F";
			lStatus = lStatus.equalsIgnoreCase("S") ? WorkflowConstants.PAYMENT_STATUS_SUCCESS
					: WorkflowConstants.PAYMENT_STATUS_FAILURE;
			lParamList.add(lStatus);
			if (lStatus.equalsIgnoreCase(WorkflowConstants.PAYMENT_STATUS_FAILURE)
					|| (pResponseJson.optString(LiteralConstants.PAYMENT_STATUS_1) != null
							&& (pResponseJson.optString(LiteralConstants.PAYMENT_STATUS_1).equalsIgnoreCase("400")
									|| pResponseJson.optString(LiteralConstants.PAYMENT_STATUS_1).equalsIgnoreCase("401")
									|| pResponseJson.optString(LiteralConstants.PAYMENT_STATUS_1).equalsIgnoreCase("906")))) {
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
				Double lAmount=new Double(lInputJson.getString(LiteralConstants.AMOUNT));
				Long lTimeStamp = new Date().getTime();
				
				JSONObject lRequestJSON = new JSONObject();
				JSONObject lDataJSON = new JSONObject();
				lDataJSON.put(LiteralConstants.MERCHANT_ID_1, lInputJson.getString(LiteralConstants.MERCHANT_ID_1));
				lDataJSON.put(LiteralConstants.REQUESTID, lTimeStamp.toString());
				lDataJSON.put(LiteralConstants.SELLER_ACCOUNT_NO,  lInputJson.getString(LiteralConstants.SELLER_ACCOUNT_NO));
				lDataJSON.put(LiteralConstants.AMOUNT, lAmount);
				lDataJSON.put(LiteralConstants.PAYMENT_ID_1, lTimeStamp.toString());
				lDataJSON.put("beneficiaryAccountNo", lInputJson.getString("beneficiaryAccountNo"));
				lDataJSON.put("beneficiaryIfsc", lInputJson.getString("beneficiaryIfsc"));
				lDataJSON.put("beneficiaryAccountHolderName", lInputJson.getString("beneficiaryAccountHolderName"));

				lRequestJSON.put(LiteralConstants.DATA, lDataJSON);
				lRequestJSON.put(LiteralConstants.MERCHANTID, lInputJson.getString(LiteralConstants.MERCHANT_ID_1));
				lRequestJSON.put(LiteralConstants.BANKNAME, lInputJson.getString(LiteralConstants.BANK_NAME));
				lRequestJSON.put(LiteralConstants.EMAILID, lInputJson.getString(WorkflowConstants.EMAILID));
				lRequestJSON.put(LiteralConstants.SELLERNAME, lInputJson.getString(LiteralConstants.SELLER_NAME_1));
				lRequestJSON.put(LiteralConstants.SELLERID, lInputJson.getString(LiteralConstants.SELLERID_LOWERCASE));
				lRequestJSON.put(LiteralConstants.CLIENT_ID, LiteralConstants.FMT);
				lRequestJSON.put(LiteralConstants.TIMESTAMP, lTimeStamp.toString());
				lRequestJSON.put(LiteralConstants.REQUEST_TYPE, "WITHDRAWEXCESSFUND");

				StringBuilder lCheckSumInputString = new StringBuilder();
				lCheckSumInputString.append("WITHDRAWEXCESSFUND");
				lCheckSumInputString.append(LiteralConstants.FMT);
				lCheckSumInputString.append(ConfigReader.getProperty(LiteralConstants.PAYMENT_SYSTEM_INVOICE_PUSH_CHECKSUM_CONSTANT));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.MERCHANT_ID_1));
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.BANK_NAME));
				lCheckSumInputString.append(lTimeStamp.toString());
				lCheckSumInputString.append(lAmount);
				lCheckSumInputString.append(lInputJson.getString(WorkflowConstants.EMAILID));
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.SELLERID_LOWERCASE));
				lCheckSumInputString.append(lInputJson.getString(LiteralConstants.SELLER_NAME_1));

				String lEncryptedChecksumString = EncryptionUtility.generateSHA256(lCheckSumInputString.toString());
				lRequestJSON.put(LiteralConstants.CHECKSUM, lEncryptedChecksumString);
				if (logger.isDebugEnabled())
					logger.debug("withdrawalAmount : lRequestJSON : " + lRequestJSON.toString());
				ClientResponse response = WebServiceUtil.getClientResponse(
						ConfigReader.getProperty("PAYMENT_CM_SELLER_WITHDRAWAL_AMOUNT_URL"), lRequestJSON.toString(),
						MediaType.APPLICATION_JSON);
				if (response.getStatus() == Status.OK.getStatusCode()) {
					JSONObject lResponseJSON = new JSONObject(response.getEntity(String.class));
					if (logger.isDebugEnabled())
						logger.debug("withdrawalAmount : lResponseJSON : " + lResponseJSON.toString());
					int lResponseCode = lResponseJSON.getInt(WorkflowConstants.RESPONSE_CODE);
					if (lResponseCode == Status.OK.getStatusCode()) {
						lResponse.put(LiteralConstants.SELLER_ACCOUNT_NO_LOWERCASE,
								lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).get(LiteralConstants.REQUESTID));
						lResponse.put(LiteralConstants.SELLER_ACCOUNT_BALANCE,
								lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).get(LiteralConstants.ACCOUNT_BALANCE));
						lResponse.put(LiteralConstants.REQUEST_ID, lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).get(LiteralConstants.REQUESTID));
						lResponse.put(LiteralConstants.STATUS, lResponseJSON.getJSONObject(LiteralConstants.SERVICE_RESPONSE).get(LiteralConstants.STATUS));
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
				if (lInputJson.has(LiteralConstants.ARX_USER_ID) && StringUtils.isNotBlank(lInputJson.getString(LiteralConstants.ARX_USER_ID))) {
					String lArxUserId = lInputJson.getString(LiteralConstants.ARX_USER_ID);
					JSONObject lSellerThresholdJson = this.recalculateThresholdByArxId(lArxUserId);
					if (JSONUtility.isSuccessResponse(lSellerThresholdJson)
							&& lSellerThresholdJson.has(LiteralConstants.THRESHOLD_LIMIT)
							&& StringUtils.isNotBlank(lSellerThresholdJson.getString(LiteralConstants.THRESHOLD_LIMIT))) {
						lInputJson.put(LiteralConstants.THRESHOLD_LIMIT, lSellerThresholdJson.getString(LiteralConstants.THRESHOLD_LIMIT));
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
					JSONArray lJsonEntityDetailsArray = lArxResponseJSON.getJSONObject(LiteralConstants.ARX_DATA)
							.getJSONArray(LiteralConstants.ENTITYDETAILS);
					for (int i = 0; i < lJsonEntityDetailsArray.length(); i++) {
						JSONObject lEntityJson = lJsonEntityDetailsArray.getJSONObject(i);
						if (lEntityJson != null && lEntityJson.has(LiteralConstants.PARENTID)
								&& StringUtils.isNotBlank(lEntityJson.getString(LiteralConstants.PARENTID))
								&& lEntityJson.getString(LiteralConstants.PARENTID).equalsIgnoreCase(WorkflowConstants.SELLER_PARENT_ID)) {
							JSONObject lEntityEnvJson = lEntityJson.getJSONObject(LiteralConstants.ENTITYENV);
							if(lEntityEnvJson != null && lEntityEnvJson.has(LiteralConstants.CONSTITUTION_OF_FIRM) && StringUtils.isNotBlank(lEntityEnvJson.getString(LiteralConstants.CONSTITUTION_OF_FIRM))
									&& (lEntityEnvJson.getString(LiteralConstants.CONSTITUTION_OF_FIRM).equalsIgnoreCase("NRLM") || lEntityEnvJson.getString(LiteralConstants.CONSTITUTION_OF_FIRM).equalsIgnoreCase("government") || lEntityEnvJson.getString(LiteralConstants.CONSTITUTION_OF_FIRM).equalsIgnoreCase("odop_nodal"))) {
								lResponse.put(LiteralConstants.THRESHOLD_LIMIT, WorkflowConstants.GEM_ZERO);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										WorkflowConstants.SUCCESS);
							}
							else if((lEntityEnvJson != null && lEntityEnvJson.has(LiteralConstants.IS_NAME_VERIFIED) && StringUtils.isNotBlank(lEntityEnvJson.getString(LiteralConstants.IS_NAME_VERIFIED))
									&& lEntityEnvJson.getString(LiteralConstants.IS_NAME_VERIFIED).equalsIgnoreCase(WorkflowConstants.GEM_YES)) && (lEntityEnvJson.has(LiteralConstants.MSME_VERIFICATION_DETAILS))) {
								String lStringMsmeVerificationDetails=lEntityEnvJson.getString(LiteralConstants.MSME_VERIFICATION_DETAILS);
								JSONObject lMsmeVerificationDetailsJson = new JSONObject(lStringMsmeVerificationDetails); 
								if(lMsmeVerificationDetailsJson!=null && lMsmeVerificationDetailsJson.has(LiteralConstants.GENDER) && 
										StringUtils.isNotBlank(lMsmeVerificationDetailsJson.getString(LiteralConstants.GENDER)) && 
										lMsmeVerificationDetailsJson.getString(LiteralConstants.GENDER).equalsIgnoreCase("Female")) {
									lResponse.put(LiteralConstants.THRESHOLD_LIMIT, WorkflowConstants.GEM_ZERO);
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
											WorkflowConstants.SUCCESS);
								}else if(lMsmeVerificationDetailsJson!=null && lMsmeVerificationDetailsJson.has(LiteralConstants.SOCIAL_CATEGORY) && 
										StringUtils.isNotBlank(lMsmeVerificationDetailsJson.getString(LiteralConstants.SOCIAL_CATEGORY)) && 
										(lMsmeVerificationDetailsJson.getString(LiteralConstants.SOCIAL_CATEGORY).equalsIgnoreCase("SC") || lMsmeVerificationDetailsJson.getString(LiteralConstants.SOCIAL_CATEGORY).equalsIgnoreCase("ST"))) {
									lResponse.put(LiteralConstants.THRESHOLD_LIMIT, WorkflowConstants.GEM_ZERO);
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
											WorkflowConstants.SUCCESS);
								}else {
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
								}
							}
							else if(lEntityEnvJson != null && lEntityEnvJson.has(LiteralConstants.REGISTRATION_TYPE) && 
									StringUtils.isNotBlank(lEntityEnvJson.getString(LiteralConstants.REGISTRATION_TYPE))
									&& (lEntityEnvJson.getString(LiteralConstants.REGISTRATION_TYPE).equalsIgnoreCase("weaver") || lEntityEnvJson.getString(LiteralConstants.REGISTRATION_TYPE).equalsIgnoreCase("artisan"))) {
								lResponse.put(LiteralConstants.THRESHOLD_LIMIT, WorkflowConstants.GEM_ZERO);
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
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.INVALID_ARX_USER_ID);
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
