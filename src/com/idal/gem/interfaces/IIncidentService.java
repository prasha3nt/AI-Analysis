package com.idal.gem.interfaces;

import org.json.JSONObject;

public interface IIncidentService {

	public JSONObject getSellerBuyerDetailsAsAdmin(String pRequest);

	public JSONObject getSellerBuyerOrderDetailsByOrgId(String pRequest);

	public JSONObject getSellerBuyerOrderDetailsByBuyerId(String pRequest);
	
	public JSONObject getContractByConsigneeId(String pRequest);
	
	public JSONObject getPrcCracDetailsByInvoiceNumber(String pRequest);

}
