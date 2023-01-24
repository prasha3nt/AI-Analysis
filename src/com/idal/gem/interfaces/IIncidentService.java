package com.idal.gem.interfaces;

import org.json.JSONException;
import org.json.JSONObject;

public interface IIncidentService {

	public JSONObject getContractByConsigneeId(String pRequest) throws JSONException;
	
	public JSONObject contractNumberNotRejected(String pRequest) throws JSONException;

	public JSONObject getPrcCracDetailsByInvoiceNumber(String pRequest) throws JSONException;

}
