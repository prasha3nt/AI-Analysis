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
import java.util.Date;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.entities.Buyer;
import com.idal.gem.entities.ConsumableUnitData;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.OrderItem;
import com.idal.gem.entities.ServiceAggregateCycle;
import com.idal.gem.entities.ServiceBillingCycle;
import com.idal.gem.entities.ServiceLog;
import com.idal.gem.exception.SystemException;
import java.util.HashMap;
import java.sql.SQLException;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public interface IOrderService {
	public JSONObject createOrder(Order pOrder, String pJsonOrder) throws SystemException, JSONException;

	public JSONObject updateOrder(Order pOrder) throws SystemException, JSONException;

	public Order getOrder(String pOrderDetails) throws SystemException, JSONException;

	public JSONObject getOrderJson(String pOrderDetails) throws SystemException, JSONException;
	
	//Start changes for GEMMISC-3543 
	public JSONObject getInvoiceAmountPerOrder(String contractNumber) throws   SystemException, JSONException;
	//END changes for GEMMISC-3543 
	public JSONObject updateAndRoute(Order lOrder) throws SystemException, JSONException;

	public JSONObject getOrders(String pOrderDetails) throws SystemException, JSONException;

	public JSONObject expireOrder(Order pOrder) throws SystemException, JSONException;

	public JSONObject rejectOrder(Order pOrder) throws SystemException, JSONException;

	public JSONObject acceptOrder(Order pOrder) throws SystemException, JSONException;

	public void updateOrderItems(Order pOrder) throws SystemException, JSONException;

	public JSONObject cancelOrder(Order pOrder);

	public JSONObject adhocRoute(Order pOrderDetails);
	
	public Order getOrderOrNull(String pOrderNumber);

	public JSONObject createServiceLog(ServiceLog pSericeLog);

	public JSONArray getBillingCycles(String pOrderItemId, String pConsigneeArxId) throws SystemException;

	public JSONArray getAggregateCycles(String pBillingCycleId, String pConsumer) throws SystemException;

	public JSONObject getLogCycles(String pLogCycleDetails) throws SystemException, JSONException;

	public JSONObject getTpParams(String pOrderItemId);

	public JSONObject createServiceBillingCycle(ServiceBillingCycle pServiceBillingCycle);

	public JSONObject updateServiceLogSellerData(List<ServiceLog> pServiceLogList);

	public JSONObject updateServiceLogConsigneeData(List<ServiceLog> pServiceLogList) throws SystemException;

	public JSONObject updateAggregateCycleSellerData(ServiceAggregateCycle pServiceAggregateCycle);

	public JSONObject updateAggregateCycleConsigneeData(ServiceAggregateCycle pServiceAggregateCycle);

	public JSONObject createConsumableUnitData(ConsumableUnitData lConsumableUnitData);

	public JSONObject createAggregateCycle(ServiceAggregateCycle pServiceAggregateCycle);

	public JSONObject getConsumableUnitData(JSONObject pOrderItemId);

	public JSONObject getLogDetails(JSONObject pJsonObject) throws SystemException, JSONException;

	public JSONObject viewLogDiary(JSONObject pInputJson);

	public JSONObject updateConsumableUnitIFields(List<ConsumableUnitData> pConsumableUnitData, String pContractNumber,
			String pOrderItemId, String pConsigneeArxId);

	public JSONObject getTaxPercentage(String pContractNumber, String pState, boolean isTdsApplicable) throws Exception;

	public JSONObject updateOrderPaymentStatus(Order pOrder) throws SystemException, JSONException;

	public JSONObject initiateOrderPayment(String pContractNumber, JSONObject pAddress, String pTanNumber);

	public JSONObject updateOrderPaymentStatus(String pPaymentResponse);

	public void updateOrderItem(OrderItem pOrderItem) throws Exception;

	public FileOutputStream getOrderPaymentPdf(String contractNumber, FileOutputStream fileOutputStream);

	public int getOrderPaymentReceiptNumber() throws Exception;

	public JSONObject orderCancellationBuyerRequest(String pOrderNumber, String pRejectionReason,
			String pNewContractEndDate, String pInputDetails);

	public JSONObject orderCancellationSellerResponse(String orderNumber, String response, String reason, String sellerRemark);

	public JSONObject approveOrRejectConsumableDataByConsignee(String pContractNumber, String pOrderItemId,
			String pConsigneeArxId, JSONArray pConsumableData);

	public JSONObject submitSellerAggregateCycle(String pAggregationCycleNumber);

	public JSONObject submitConsigneeAggregateCycle(String pAggregationCycleNumber);

	public JSONObject getOrderStatsForSeller(String pOrganizationId);

	public JSONObject getTransactionPaymentDetails(String pInputDetails) throws SystemException;

	public JSONObject regeneratePaymentReceipt(String pContractNumber) throws SystemException;

	public JSONObject cancelOrderPayment(String pContractNumber, boolean pIsAutoCancelInitiated);

	public JSONObject updateServiceStartDate(String pServiceStartDate, String contractNumber);

	public void updateBuyerRating(Buyer pBuyer) throws Exception;

	public JSONObject getOrderMeta(String contractNumber);

	public String getLeftTimeByDate(Date pCreateOnDate);

	public BigDecimal getTotalInvoiceTypeQtyShipped(String parentShipmentNumber, String orderItemId, String invoiceType)
			throws SystemException;

	public JSONObject getContractPreview(String pOrderNumber);
	
	public JSONObject updateAndRouteOrder(Order pOrder) throws SystemException, JSONException;
	
	public JSONObject initiatedPartialCancellation(String pRequest) throws JSONException;

	public JSONObject responsePartialCancellationByBuyer(String pRequest) throws JSONException;
	
	public JSONObject gstData(String pContractNumber, double GSTvalue) throws SystemException, JSONException, SQLException;
	
	public JSONObject getGSTData(String contractNumber) throws SystemException, JSONException, SQLException;
	
	/* START changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */
	public String getOrderPaymentReceiptNumberforAutoEinvoice() throws Exception;
	/* END changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */
	
	/* START changes for Cancel Button Functionality-GEMFMT-2818 */
	public JSONObject cancelOrderPaymentByUser(String pContractNumber) throws SystemException, JSONException, SQLException;
	/* END changes for Cancel Button Functionality-GEMFMT-2818 */
	
	/* START changes for Cancel Button Functionality-GEMFMT-2853 */
	public BigDecimal getTcCutoffLimit (Order pOrder) throws Exception;
	/* END changes for Cancel Button Functionality-GEMFMT-2853 */


}
