/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.interfaces;

import java.io.FileOutputStream;
import java.math.BigDecimal;

import javax.ws.rs.core.Response;

import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.entities.ServiceAggregateCycle;
import com.idal.gem.entities.ServiceBillingCycle;
import com.idal.gem.exception.SystemException;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public interface IServicesService {
	public ServiceBillingCycle getLogDataByAggregateCycleId(String pAggregationCycleNumber);

	public JSONObject getServiceInvoiceData(String pOrderDetails) throws JSONException;

	public JSONObject generateServiceInvoice(ServiceBillingCycle pServiceBillingCycle);

	public JSONObject getBillingData(String pBillingDetails) throws JSONException;

	public FileOutputStream getServiceInvoicePdf(String pBillingCycleId, FileOutputStream pFileOutputStream);

	public JSONObject serviceInvoicePreview(ServiceBillingCycle pServiceBillingCycle);

	public Response getServiceInvoicePdf(String pBillingCycleId);

	public BigDecimal getProRataAmount(BigDecimal lTotalAmount, long lContractPeriod, long lBillingPeriod);

	public BigDecimal getCracCappingAmount(String pContractNumber, String pConsigneeArxId, String pOrderItemId)
			throws SystemException, JSONException;

	public JSONObject getDeductionAmount(String pContractNumber, String pConsigneeArxId, String pOrderItemId);

	public Response getServiceLogSheet(String pServiceAggregateCycleNumber);

	public JSONObject uploadLogSheetData(ServiceAggregateCycle pServiceAggregateCycle) throws JSONException;

	public Response getServiceSellerTaxInvoice(String pBillingCycleNumber);
}
