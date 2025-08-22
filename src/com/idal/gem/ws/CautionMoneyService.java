/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.ws;

import javax.ws.rs.POST;
import javax.ws.rs.Path;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.interfaces.ICautionMoneyService;
import com.idal.gem.service.CautionMoneyServiceImpl;
import com.idal.gem.tools.WorkflowConstants;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
@Path("/cautionmoneyws")
public class CautionMoneyService {
	private static final Logger logger = LogManager.getLogger(CautionMoneyService.class.getName());

	@POST
	@Path("/getBankList")
	public String getBankList(String pUserDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getBankList :: " + pUserDetails);
		}
		JSONObject lResponse = new JSONObject();
		if (pUserDetails != null) {
			try {
				ICautionMoneyService lICautionMoneyService = new CautionMoneyServiceImpl();
				lResponse = lICautionMoneyService.getBankList(pUserDetails);
			} catch (Exception ex) {
				logger.fatal("Exception in getbankList :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					logger.fatal("JSONException in CautionMoneyService getbankList " + e.getMessage());
				}
			}
		}
		if (logger.isDebugEnabled()) {
			logger.debug("leaving getbankList :: response :: " + lResponse);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/createAccount")
	public String createAccount(String pBankDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in createAccount :: " + pBankDetails);
		}
		JSONObject lResponse = new JSONObject();
		if (pBankDetails != null) {
			try {
				ICautionMoneyService lICautionMoneyService = new CautionMoneyServiceImpl();
				lResponse = lICautionMoneyService.createAccount(pBankDetails);
			} catch (Exception ex) {
				logger.fatal("Exception in createAccount :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					logger.fatal("JSONException in CautionMoneyService createAccount " + e.getMessage());
				}
			}
		}
		if (logger.isDebugEnabled()) {
			logger.debug("leaving createAccount :: response :: " + lResponse);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/accountManagement")
	public String accountManagement(String pAcountDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in accountManagement :: " + pAcountDetails);
		}
		JSONObject lResponse = new JSONObject();
		if (pAcountDetails != null) {
			try {
				ICautionMoneyService lICautionMoneyService = new CautionMoneyServiceImpl();
				lResponse = lICautionMoneyService.getAccountManagement(pAcountDetails);
			} catch (Exception ex) {
				logger.fatal("Exception in accountManagement :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					logger.fatal("JSONException in accountManagement ", e);
				}
			}
		}
		if (logger.isDebugEnabled()) {
			logger.debug("leaving accountManagement :: response :: " + lResponse);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/balanceEnquiry")
	public String getBalanceEnquiry(String pAcountDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getBalanceEnquiry :: " + pAcountDetails);
		}
		JSONObject lResponse = new JSONObject();
		if (pAcountDetails != null) {
			try {
				ICautionMoneyService lICautionMoneyService = new CautionMoneyServiceImpl();
				lResponse = lICautionMoneyService.getBalanceEnquiry(pAcountDetails);
			} catch (Exception ex) {
				logger.fatal("Exception in getBalanceEnquiry :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					logger.fatal("JSONException in getBalanceEnquiry ", e);
				}
			}
		}
		if (logger.isDebugEnabled()) {
			logger.debug("leaving getBalanceEnquiry :: response :: " + lResponse);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/getEntity")
	public String getEntity(String pEntityDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getEntity :: " + pEntityDetails);
		}
		JSONObject lResponse = new JSONObject();
		if (pEntityDetails != null) {
			try {
				ICautionMoneyService lICautionMoneyService = new CautionMoneyServiceImpl();
				lResponse = lICautionMoneyService.getEntity(pEntityDetails);
			} catch (Exception ex) {
				logger.fatal("Exception in getEntity :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					logger.fatal("JSONException in getEntity ", e);
				}
			}
		}
		if (logger.isDebugEnabled()) {
			logger.debug("leaving getEntity :: response :: " + lResponse);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/getPaymentInstruction")
	public String getPaymentInstruction(String pEntityDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getPaymentInstruction :: " + pEntityDetails);
		}
		JSONObject lResponse = new JSONObject();
		if (pEntityDetails != null) {
			try {
				ICautionMoneyService lICautionMoneyService = new CautionMoneyServiceImpl();
				lResponse = lICautionMoneyService.getPaymentInstruction(pEntityDetails);
			} catch (Exception ex) {
				logger.fatal("Exception in getPaymentInstruction :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					logger.fatal("JSONException in getPaymentInstruction ", e);
				}
			}
		}
		if (logger.isDebugEnabled()) {
			logger.debug("leaving getPaymentInstruction :: response :: " + lResponse);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/createPenaltyRefundDetails")
	public String createPenaltyRefundDetails(String pPenaltyRefundDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in createPenaltyRefundDetails :: " + pPenaltyRefundDetails);
		}
		JSONObject lResponse = new JSONObject();
		if (pPenaltyRefundDetails != null) {
			try {
				ICautionMoneyService lICautionMoneyService = new CautionMoneyServiceImpl();
				lResponse = lICautionMoneyService.createPenaltyRefundDetails(pPenaltyRefundDetails);
			} catch (Exception ex) {
				logger.fatal("Exception in createAccount :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					logger.fatal("JSONException in createAccount ", e);
				}
			}
		}
		if (logger.isDebugEnabled()) {
			logger.debug("leaving createAccount :: response :: " + lResponse);
		}
		return lResponse.toString();
	}
	
	@POST
	@Path("/withdrawalAmount")
	public String withdrawalAmount(String pAcountDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in withdrawalAmount :: " + pAcountDetails);
		}
		JSONObject lResponse = new JSONObject();
		if (pAcountDetails != null) {
			try {
				ICautionMoneyService lICautionMoneyService = new CautionMoneyServiceImpl();
				lResponse = lICautionMoneyService.withdrawalAmount(pAcountDetails);
			} catch (Exception ex) {
				logger.fatal("Exception in withdrawalAmount :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					logger.fatal("JSONException in CautionMoneyService withdrawalAmount " + e.getMessage());
				}
			}
		}
		if (logger.isDebugEnabled()) {
			logger.debug("leaving withdrawalAmount :: response :: " + lResponse);
		}
		return lResponse.toString();
	}
	
	@POST
	@Path("/recalculateThreshold")
	public String recalculateThreshold(String pUserDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in recalculateThreshold :: " + pUserDetails);
		}
		JSONObject lResponse = new JSONObject();
		if (pUserDetails != null) {
			try {
				ICautionMoneyService lICautionMoneyService = new CautionMoneyServiceImpl();
				lResponse = lICautionMoneyService.recalculateThreshold(pUserDetails);
			} catch (Exception ex) {
				logger.fatal("Exception in recalculateThreshold :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					logger.fatal("JSONException in CautionMoneyService recalculateThreshold " + e.getMessage());
				}
			}
		}
		if (logger.isDebugEnabled()) {
			logger.debug("leaving recalculateThreshold :: response :: " + lResponse);
		}
		return lResponse.toString();
	}
	@POST
	@Path("/validateAccount")
	public String validateAccount(String pAcountDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in validateAccount :: " + pAcountDetails);
		}
		JSONObject lResponse = new JSONObject();
		if (pAcountDetails != null) {
			try {
				ICautionMoneyService lICautionMoneyService = new CautionMoneyServiceImpl();
				lResponse = lICautionMoneyService.validateAccount(pAcountDetails);
			} catch (Exception ex) {
				logger.fatal("Exception in validateAccount :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					logger.fatal("JSONException in CautionMoneyService validateAccount " + e.getMessage());
				}
			}
		}
		if (logger.isDebugEnabled()) {
			logger.debug("leaving validateAccount :: response :: " + lResponse);
		}
		return lResponse.toString();
	}
}
