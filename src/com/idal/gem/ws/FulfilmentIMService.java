package com.idal.gem.ws;

import javax.ws.rs.POST;
import javax.ws.rs.Path;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.interfaces.IIncidentService;
import com.idal.gem.service.IncidentServiceImpl;
import com.idal.gem.tools.LoggerUtility;

/**
 * 
 * @author Rishabh
 *
 */
@Path("/incidentws")
public class FulfilmentIMService {

	/**
	 * logger for class IncidentServiceImpl
	 */
	private static final Logger LOGGER = LogManager.getLogger(FulfilmentIMService.class.getName());

	@POST
	@Path("/getSellerBuyerDetailsAsAdmin")
	public String getSellerBuyerDetailsAsAdmin(String pRequest) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerBuyerDetailsAsAdmin pRequest: %s", pRequest);
		IIncidentService lIncidentServiceImpl = new IncidentServiceImpl();
		JSONObject lResponse = lIncidentServiceImpl.getSellerBuyerDetailsAsAdmin(pRequest);
		LoggerUtility.printDebugLog(LOGGER, "leaving getSellerBuyerDetailsAsAdmin with lResponse: %s", lResponse); 
		return lResponse.toString();
	}
	
	@POST
	@Path("/getSellerBuyerOrderDetailsByOrgId")
	public String getSellerBuyerOrderDetailsByOrgId(String pRequest) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerBuyerOrderDetailsByOrgId pRequest: %s", pRequest);
		IIncidentService lIncidentServiceImpl = new IncidentServiceImpl();
		JSONObject lResponse = lIncidentServiceImpl.getSellerBuyerOrderDetailsByOrgId(pRequest);
		LoggerUtility.printDebugLog(LOGGER, "Leaving getSellerBuyerOrderDetailsByOrgId with lResponse: %s", lResponse); 
		return lResponse.toString();
	}
	
	@POST
	@Path("/getSellerBuyerOrderDetailsByBuyerId")
	public String getSellerBuyerOrderDetailsByBuyerId(String pRequest) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerBuyerOrderDetailsByBuyerId pRequest: %s", pRequest);
		IIncidentService lIncidentServiceImpl = new IncidentServiceImpl();
		JSONObject lResponse = lIncidentServiceImpl.getSellerBuyerOrderDetailsByBuyerId(pRequest);
		LoggerUtility.printDebugLog(LOGGER, "leaving getSellerBuyerOrderDetailsByBuyerId with lResponse: %s", lResponse); 
		return lResponse.toString();
	}
	
	@POST
	@Path("/getContractByConsigneeId")
	public String getContractByConsigneeId(String pRequest) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getContractByConsigneeId pRequest: %s", pRequest);
		IIncidentService lIncidentServiceImpl = new IncidentServiceImpl();
		JSONObject lResponse = lIncidentServiceImpl.getContractByConsigneeId(pRequest);
		LoggerUtility.printDebugLog(LOGGER, "leaving getContractByConsigneeId with lResponse: %s", lResponse); 
		 
		return lResponse.toString();
	}
	
	@POST
	@Path("/contractNumberNotRejected")
	public String contractNumberNotRejected(String pRequest) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in contractNumberNotRejected pRequest: %s", pRequest);
		IIncidentService lIncidentServiceImpl = new IncidentServiceImpl();
		JSONObject lResponse = lIncidentServiceImpl.contractNumberNotRejected(pRequest);
		LoggerUtility.printDebugLog(LOGGER, "leaving contractNumberNotRejected with lResponse: %s", lResponse); 
		return lResponse.toString();
	}
	
	@POST
	@Path("/getPrcCracDetailsByInvoiceNumber")
	public String getCracDetailsByInvoiceNumber(String pRequest) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getPrcCracDetailsByInvoiceNumber pRequest: %s", pRequest);
		IIncidentService lIncidentServiceImpl = new IncidentServiceImpl();
		JSONObject lResponse = lIncidentServiceImpl.getPrcCracDetailsByInvoiceNumber(pRequest);
		LoggerUtility.printDebugLog(LOGGER, "leaving getPrcCracDetailsByInvoiceNumber with lResponse: %s", lResponse); 
		return lResponse.toString();
	}
	
}
