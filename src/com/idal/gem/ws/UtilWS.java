/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.ws;

import java.net.UnknownHostException;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Set;

import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.database.DatabaseRequest;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IUtlityWS;
import com.idal.gem.service.UtilityWsImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
@Path("/utilWS")
public class UtilWS {

	private static final Logger logger = LogManager.getLogger(UtilWS.class.getName());

	@POST
	@Path("/updateHSN")
	public String updateHSN(String pInput) {

		logger.debug("Entering in updateHSN :: " + pInput);
		JSONObject response = new JSONObject();
		try {
			JSONObject lJsonObject = new JSONObject(pInput);
			IUtlityWS utilWsImpl = new UtilityWsImpl();
			response = utilWsImpl.updateHSN(lJsonObject);
		} catch (Exception e) {
			try {

				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				response.put(WorkflowConstants.RESPONSE_MESSAGE, "Unable to update HSN code");
			} catch (Exception a) {

			}
		}
		return response.toString();
	}

	@POST
	@Path("/generateOTP")
	public String generateOTP(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in generateOTP : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		IUtlityWS iUtlityWS = new UtilityWsImpl();
		try {
			lResponse = iUtlityWS.generateOTP(pInputDetails);
		} catch (UnknownHostException e) {
			logger.fatal("UnknownHostException : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException : ", e1);
			}
		} catch (SystemException e) {
			logger.fatal("SystemException : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException : ", e1);
			}
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving generateOTP : " + lResponse.toString());

		return lResponse.toString();
	}

	@POST
	@Path("/validateOTP")
	public String validateOTP(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in validateOTP : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		IUtlityWS iUtlityWS = new UtilityWsImpl();
		try {
			lResponse = iUtlityWS.validateOTP(pInputDetails);
		} catch (UnknownHostException e) {
			logger.fatal("UnknownHostException : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException : ", e1);
			}
		} catch (SystemException e) {
			logger.fatal("SystemException : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException : ", e1);
			}
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving validateOTP : " + lResponse.toString());

		return lResponse.toString();
	}

	@POST
	@Path("/generatePaymentReceipt")
	public String generatePaymentReceipt(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in generatePaymentReceipt : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		IUtlityWS iUtlityWS = new UtilityWsImpl();
		lResponse = iUtlityWS.generatePaymentReceipt(pInputDetails);

		if (logger.isDebugEnabled())
			logger.debug("Leaving generatePaymentReceipt : lResponse : " + lResponse);

		return lResponse.toString();
	}

	@POST
	@Path("/getBuyerRatingData")
	public String getBuyerRatingData(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getBuyerRatingData : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		IUtlityWS iUtlityWS = new UtilityWsImpl();
		lResponse = iUtlityWS.getBuyerRatingData(pInputDetails);

		if (logger.isDebugEnabled())
			logger.debug("Leaving getBuyerRatingData : lResponse : " + lResponse);

		return lResponse.toString();
	}

	@POST
	@Path("/doStartupRunway")
	public String doStartupRunway(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in doStartupRunway : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		try {
			IUtlityWS iUtlityWS = new UtilityWsImpl();
			lResponse = iUtlityWS.doStartupRunway(pInputDetails);
		} catch (Exception e) {
			logger.fatal("Exception in doStartupRunway : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Unable to get the data");
			} catch (JSONException j) {
				logger.fatal("JSONException : ", j);
			}
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving doStartupRunway : lResponse : " + lResponse);

		return lResponse.toString();
	}

	@POST
	@Path("/getEntityDetailsById")
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	public String getEntityDetailsById(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getEntityDetailsById : pInputDetails : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		try {
			IUtlityWS iUtlityWS = new UtilityWsImpl();
			lResponse = iUtlityWS.getEntityDetailsById(pInputDetails);
		} catch (Exception exception) {
			logger.fatal("Exception in getEntityDetailsById : ", exception);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/dashboardNotificationAPI")
	public String dashboardNotificationAPI(String pInputObject) {
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lIuputJson = new JSONObject(pInputObject);
			IUtlityWS iUtlityWS = new UtilityWsImpl();
			lResponse = iUtlityWS.dashboardNotificationAPI(lIuputJson);
		} catch (Exception exception) {
			logger.fatal("Exception while serving the request 'dashboardNotificationAPI' ", exception);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Exception in parcing input json. Err-10002");
			} catch (Exception exception2) {

			}
		}
		return lResponse.toString();
	}

	@POST
	@Path("/updateGemInvoiceNumber")
	@Produces("application/json")
	public String updateGemInvoiceNumber(String input) {
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject inputJson = new JSONObject(input);
			IUtlityWS iUtlityWS = new UtilityWsImpl();
			lResponse = iUtlityWS.updateGemInvoiceNumber(inputJson);
		} catch (Exception exception) {
			// logger.fatal("Exception in input in ");
			try {
				lResponse.put("Exception in Service class", exception);
			} catch (JSONException jsonException2) {

			}
		}
		return lResponse.toString();
	}

	@POST
	@Path("/updateApprovedFlagByStartup")
	public String updateApprovedFlagByStartup(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in updateApprovedFlagByStartup : pInputDetails : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		try {
			JSONObject inputJson = new JSONObject(pInputDetails);
			if (inputJson != null && inputJson.has("auth_token")
					&& StringUtils.isNotBlank(inputJson.getString("auth_token"))
					&& inputJson.getString("auth_token").equalsIgnoreCase(ConfigReader.getProperty("FMT_AUTH_TOKEN"))) {
				IUtlityWS iUtlityWS = new UtilityWsImpl();
				lResponse = iUtlityWS.updateApprovedFlagByStartup(inputJson);
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid Request or Invalid auth token");
				return lResponse.toString();
			}
		} catch (JSONException e) {
			logger.fatal("Exception in updateApprovedFlagByStartup : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException jsonException) {
				logger.fatal("Exception in updateApprovedFlagByStartup :: ", jsonException);
			}
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving updateApprovedFlagByStartup");

		return lResponse.toString();
	}

	@POST
	@Path("/getTransactionDueDetails")
	public String getTransactionDueDetails(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getTransactionDueDetails :: pInputDetails :: " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		if (pInputDetails != null) {
			try {
				IUtlityWS iUtlityWS = new UtilityWsImpl();
				lResponse = iUtlityWS.getTransactionDueDetails(pInputDetails);
			} catch (Exception ex) {
				logger.fatal("Exception in getTransactionDueDetails : ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					logger.fatal("JSONException in getTransactionDueDetails : ", e);
				}
			}
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving getTransactionDueDetails");

		return lResponse.toString();
	}

	@POST
	@Path("/getSoftBidStatus")
	public String getSoftrBidStatus(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getSoftBidStatus :: pInputDetails :: " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lInputJSON = new JSONObject(pInputDetails);
			IUtlityWS iUtlityWS = new UtilityWsImpl();
			lResponse = iUtlityWS.getSoftBidStatus(lInputJSON);
		} catch (Exception exception) {
			logger.fatal("Exception in getSoftBidStatus : ", exception);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Unable to request bid status.");
			} catch (JSONException exception2) {
				logger.fatal("exception while parse failure data into json object : getSoftBidStatus : ", exception2);
			}
		}
		return lResponse.toString();
	}

	@POST
	@Path("/getBuyerFeedbacksForStartup")
	public String getBuyerFeedbacksForStartup(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getBuyerFeedbacksForStartup : pInputDetails : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		try {
			IUtlityWS iUtlityWS = new UtilityWsImpl();
			lResponse = iUtlityWS.getBuyerFeedbacksForStartup(pInputDetails);
		} catch (Exception exception) {
			logger.fatal("Exception in getBuyerFeedbacksForStartup : ", exception);
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving getBuyerFeedbacksForStartup : lResponse : " + lResponse.toString());

		return lResponse.toString();
	}

	@POST
	@Path("/doCreateServiceLogs")
	public String doCreateServiceLogs(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in doCreateServiceLogs : pInputDetails : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		try {
			IUtlityWS iUtlityWS = new UtilityWsImpl();
			lResponse = iUtlityWS.doCreateServiceLogs(pInputDetails);
		} catch (Exception exception) {
			logger.fatal("Exception in doCreateServiceLogs : ", exception);
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving doCreateServiceLogs : lResponse : " + lResponse.toString());

		return lResponse.toString();
	}
	
	@POST
	  @Path("/getOrderDetailsByOrderNumber")
	  public String getOrderDetailsByOrderNumber(String pInputDetails)
	  {
	    if (logger.isDebugEnabled()) {
	      logger.debug("Entering in getOrderDetailsByOrderNumber : " + pInputDetails);
	    }
	    JSONObject lResponse = new JSONObject();
	    try
	    {
	      JSONObject lRequest = new JSONObject(pInputDetails);
	      String lQuery = lRequest.getString("contract_number");
	      String lAction = lRequest.getString("wfAction");
	      String lAuthToken = lRequest.getString("auth_token");
	      String lDSName = lRequest.getString("ds_name");
	      String lSecretKey = StringUtils.getDateAsString(new Date(), "dd-MM-yyyy") + "&&&&&" + ConfigReader.getProperty("FMT_SECRET_KEY");
	      if ((StringUtils.isNotBlank(lQuery)) && (StringUtils.isNotBlank(lAction)) && (StringUtils.isNotBlank(lAuthToken)) &&
	        (lAuthToken.equals(lSecretKey)) && (StringUtils.isNotBlank(lDSName)))
	      {
	        if (lAction.contains("select"))
	        {
	          DatabaseRequest lDatabaseRequest = new DatabaseRequest();
	          lDatabaseRequest.setDataSource(ConfigReader.getProperty(lDSName));
	          List<HashMap<String, Object>> lDataList = lDatabaseRequest.fetchValues(lQuery, null);
	          if (StringUtils.isNotEmpty(lDataList))
	          {
	            JSONArray lJSONArray = new JSONArray();
	            HashMap<String, Object> lDataMap = (HashMap)lDataList.get(0);
	            Set<String> lKeys = lDataMap.keySet();
	            for (HashMap<String, Object> dataMap : lDataList)
	            {
	              JSONObject lJsonObject = new JSONObject();
	              for (String key : lKeys) {
	                lJsonObject.put(key, dataMap.get(key));
	              }
	              lJSONArray.put(lJsonObject);
	            }
	            lResponse.put("data", lJSONArray);
	            lResponse.put("responseCode", "SUCCESS");
	          }
	        }
	        else if ((lAction.contains("insert")) || (lAction.contains("update")) || (lAction.contains("delete")))
	        {
	          String lToken = lRequest.getString("token");
	          if (lToken.equals(lSecretKey))
	          {
	            DatabaseRequest lDatabaseRequest = new DatabaseRequest();
	            lDatabaseRequest.setDataSource(ConfigReader.getProperty(lDSName));
	            int lNoOfRows = lDatabaseRequest.executeUpdate(lQuery, null);
	            if (lNoOfRows > 0)
	            {
	              lResponse.put("data", lNoOfRows);
	              lResponse.put("responseCode", "SUCCESS");
	            }
	          }
	          else
	          {
	            lResponse.put("responseCode", "FAIL");
	            lResponse.put("message", "Please check requested payload");
	          }
	        }
	      }
	      else
	      {
	        lResponse.put("responseCode", "FAIL");
	        lResponse.put("message", "Please check requested payload");
	      }
	    }
	    catch (Exception e)
	    {
	      logger.fatal("Exception in getOrderDetailsByOrderNumber : ", e);
	      try
	      {
	        lResponse.put("responseCode", "FAIL");
	        lResponse.put("message", "Unable to get the data");
	      }
	      catch (JSONException j)
	      {
	        logger.fatal("JSONException : ", j);
	      }
	    }
	    return lResponse.toString();
	  }
	
	@POST
	@Path("/activeDashboardNotifications")
	public String activeDashboardNotifications(String pNotificationDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in activeDashboardNotifications : " + pNotificationDetails);
		}
		JSONObject lResponse = new JSONObject();
		IUtlityWS iUtlityWS = new UtilityWsImpl();
		try {
			JSONObject inputJson = new JSONObject(pNotificationDetails);
			lResponse = iUtlityWS.activeDashboardNotifications(inputJson);
		} catch (Exception e) {
			logger.fatal("Exception in activeDashboardNotifications : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Unable to Select Dashboard Notification");
			} catch (JSONException e1) {
				logger.fatal("JSONException in activeDashboardNotifications : ", e1);
			}
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Exiting in activeDashboardNotifications : " + lResponse);
		}
		return lResponse.toString();
	}
}
