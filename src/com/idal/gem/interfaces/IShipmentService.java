/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.interfaces;

import java.math.BigDecimal;
import java.text.ParseException;

import javax.ws.rs.core.Response;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.entities.Shipment;
import com.idal.gem.exception.SystemException;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public interface IShipmentService {
	public JSONObject updateShipment(Shipment pShipment) throws SystemException, JSONException;

	public JSONObject updateAndRoute(Shipment pShipment) throws SystemException, JSONException;

	public Shipment getShipmentByNumber(String pShipmentNumber) throws SystemException, JSONException;

	public JSONObject shipmentDispatch(Shipment pShipment) throws SystemException, JSONException;

	public JSONObject shipmentDelivered(Shipment pShipment) throws SystemException, JSONException;

	public JSONObject shipmentReceived(Shipment pShipment) throws SystemException, JSONException;

	public JSONObject shipmentAccepted(Shipment pShipment) throws SystemException, JSONException;

	public JSONObject shipmentPayment(String pOrderPaymentDetails) throws SystemException, JSONException;

	public JSONObject generateDuplicateInvoice(Shipment pShipment);

	public JSONObject generateShipmentPreview(Shipment pShipment);

	public JSONObject shipmentEdit(Shipment pShipment);

	public JSONObject checkPrcCracByShipment(String pShipmentDetails);

	public Response getSellerTaxInvoice(String pShipmentNumber);

	public Response getSellerDeliveryProof(String pShipmentNumber);

	public JSONObject updateSupplementaryInvoiceDetails(JSONObject pShipmentDetails)
			throws JSONException, SystemException;

	public JSONObject generateServiceShipmentPreview(Shipment pShipment);

	public JSONObject serviceShipmentDispatch(Shipment pShipment) throws SystemException, JSONException;

	public JSONObject getTotalForFulfilment(JSONObject pInput) throws SystemException, JSONException;

	public Response getSellerSupportingDoc(String pShipmentNumber);

	public JSONObject serviceShipmentAccepted(JSONObject pInput) throws SystemException, JSONException;

	public JSONObject serviceShipmentRejected(JSONObject pInput) throws SystemException, JSONException;

	public JSONObject getInvoiceEntity(String pEntityDetails);

	public Response getEwayBillDocument(String pShipmentNumber);

	public JSONObject raisePaymentRequest(String pShipmentNumber);

	public JSONObject paymentReleaseResponse(String pShipmentDetails) throws SystemException, JSONException;;

	public JSONObject generateDuplicateDispatchSlip(String pShipmentNumber);

	public Response getPVCDocument(String pShipmentItemId);

	public JSONObject generateRailwayShipmentPreview(Shipment pShipment);

	public JSONObject shipmentDispatchForRailway(Shipment pShipment) throws SystemException, JSONException;

	public JSONObject updateAndRouteForRailway(Shipment pShipment) throws SystemException, JSONException;

	public JSONObject updateShipmentForRailway(Shipment pShipment) throws SystemException, JSONException;

	public JSONObject shipmentEditForRailway(Shipment pShipment);

	public JSONObject checkShahayOrderInvoiceStatus(String pContractNumber) throws Exception;

	public JSONObject invokeCabServiceInvoicing(JSONObject lInputJson) throws JSONException;
	
	//GEMFMT-2148
	public JSONObject isMaxBaseTotalCostReached(String pOrderNumber,BigDecimal pMaxTotalBaseCost, BigDecimal pTotalBaseCost, String pConsigneeArxId, String pOrderItemId) throws JSONException, SystemException;
	
	//GEMFMT-1787
	public JSONObject isMaxInvoiceAmountReached(String lOrderNumber, BigDecimal lMaxTotalBaseCost,
			BigDecimal lTotalBaseCost, String lConsigneeArxId) throws JSONException, SystemException;
	
	public Response getSVCDocument(String pShipmentItemId);

	//GEMFMT-2432 starts
	public JSONObject getUninvoicedShipmentDetails(String pOrganizationId) throws JSONException;

	public JSONObject getViewShipmentDetails(String lContractNumber, String lOrderItemId, String lConsigneeArxId) throws JSONException;

	public Response getPdfForbulkPayment(String bulkPaymentId);

	public JSONObject updatePendingOrder(String pOrderDetails);

	public JSONArray getPendingCracOrders(String pRequest) throws ParseException;
	//GEMFMT-2432 ends

	
}
