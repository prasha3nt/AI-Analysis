package com.idal.gem.ws;

import javax.ws.rs.POST;
import javax.ws.rs.Path;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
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
public class IncidentManagementService {

	/**
	 * logger for class IncidentServiceImpl
	 */
	private static final Logger LOGGER = LogManager.getLogger(IncidentManagementService.class.getName());

	@POST
	@Path("/getSellerBuyerDetailsAsAdmin")
	public String getSellerBuyerDetailsAsAdmin(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerBuyerDetailsAsAdmin pRequest: %s", pRequest);
		IIncidentService lIncidentServiceImpl = new IncidentServiceImpl();
		JSONObject lResponse = lIncidentServiceImpl.getSellerBuyerDetailsAsAdmin(pRequest);
		LoggerUtility.printDebugLog(LOGGER, "leaving getSellerBuyerDetailsAsAdmin with lResponse: %s", lResponse); 
		 
		return lResponse.toString();
	}
	
	@POST
	@Path("/getSellerBuyerCountAsAdmin")
	public String getSellerBuyerCountAsAdmin(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerBuyerCountAsAdmin pRequest: %s", pRequest);
		IIncidentService lIncidentServiceImpl = new IncidentServiceImpl();
		JSONObject lResponse = lIncidentServiceImpl.getSellerBuyerCountAsAdmin(pRequest);
		LoggerUtility.printDebugLog(LOGGER, "leaving getSellerBuyerCountAsAdmin with lResponse: %s", lResponse); 
		 
		return lResponse.toString();
	}
	
	@POST
	@Path("/getSellerBuyerOrderDetailsByOrgId")
	public String getSellerBuyerOrderDetailsByOrgId(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerBuyerOrderDetailsByOrgId pRequest: %s", pRequest);
		IIncidentService lIncidentServiceImpl = new IncidentServiceImpl();
		JSONObject lResponse = lIncidentServiceImpl.getSellerBuyerOrderDetailsByOrgId(pRequest);
		LoggerUtility.printDebugLog(LOGGER, "Leaving getSellerBuyerOrderDetailsByOrgId with lResponse: %s", lResponse); 
		 
		return lResponse.toString();
	}
	
	@POST
	@Path("/getSellerBuyerOrderCountByOrgId")
	public String getSellerBuyerOrderCountByOrgId(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerBuyerOrderCountByOrgId pRequest: %s", pRequest);
		IIncidentService lIncidentServiceImpl = new IncidentServiceImpl();
		JSONObject lResponse = lIncidentServiceImpl.getSellerBuyerOrderCountByOrgId(pRequest);
		LoggerUtility.printDebugLog(LOGGER, "leaving getSellerBuyerOrderCountByOrgId with lResponse: %s", lResponse); 
		 
		return lResponse.toString();
	}
	
	@POST
	@Path("/getSellerBuyerOrderDetailsByBuyerId")
	public String getSellerBuyerOrderDetailsByBuyerId(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerBuyerOrderDetailsByBuyerId pRequest: %s", pRequest);
		IIncidentService lIncidentServiceImpl = new IncidentServiceImpl();
		JSONObject lResponse = lIncidentServiceImpl.getSellerBuyerOrderDetailsByBuyerId(pRequest);
		LoggerUtility.printDebugLog(LOGGER, "leaving getSellerBuyerOrderDetailsByBuyerId with lResponse: %s", lResponse); 
		 
		return lResponse.toString();
	}
	
	@POST
	@Path("/getSellerBuyerOrderCountByBuyerId")
	public String getSellerBuyerOrderCountByBuyerId(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerBuyerOrderCountByBuyerId pRequest: %s", pRequest);
		IIncidentService lIncidentServiceImpl = new IncidentServiceImpl();
		JSONObject lResponse = lIncidentServiceImpl.getSellerBuyerOrderCountByBuyerId(pRequest);
		LoggerUtility.printDebugLog(LOGGER, "leaving getSellerBuyerOrderCountByBuyerId with lResponse: %s", lResponse); 
		 
		return lResponse.toString();
	}
	
	@POST
	@Path("/getContractByConsigneeId")
	public String getContractByConsigneeId(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getContractByConsigneeId pRequest: %s", pRequest);
		IIncidentService lIncidentServiceImpl = new IncidentServiceImpl();
		JSONObject lResponse = lIncidentServiceImpl.getContractByConsigneeId(pRequest);
		LoggerUtility.printDebugLog(LOGGER, "leaving getContractByConsigneeId with lResponse: %s", lResponse); 
		 
		return lResponse.toString();
	}
	
	@POST
	@Path("/contractNumberNotRejected")
	public String contractNumberNotRejected(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in contractNumberNotRejected pRequest: %s", pRequest);
		IIncidentService lIncidentServiceImpl = new IncidentServiceImpl();
		JSONObject lResponse = lIncidentServiceImpl.contractNumberNotRejected(pRequest);
		LoggerUtility.printDebugLog(LOGGER, "leaving contractNumberNotRejected with lResponse: %s", lResponse); 
		return lResponse.toString();
	}
	
	@POST
	@Path("/getPrcCracDetailsByInvoiceNumber")
	public String getCracDetailsByInvoiceNumber(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getPrcCracDetailsByInvoiceNumber pRequest: %s", pRequest);
		IIncidentService lIncidentServiceImpl = new IncidentServiceImpl();
		JSONObject lResponse = lIncidentServiceImpl.getPrcCracDetailsByInvoiceNumber(pRequest);
		LoggerUtility.printDebugLog(LOGGER, "leaving getPrcCracDetailsByInvoiceNumber with lResponse: %s", lResponse); 
		return lResponse.toString();
	}
	
}
