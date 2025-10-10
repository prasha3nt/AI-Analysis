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

import javax.ws.rs.core.Response;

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
	
	public Response generateInvoicePdf(String pShipmentNumber);

	public JSONObject generateDuplicateInvoice(Shipment pShipment);

	public JSONObject generateShipmentPreview(Shipment pShipment);

	public JSONObject shipmentEdit(Shipment pShipment);

	public JSONObject checkPrcCracByShipment(String pShipmentDetails);

	public Response getSellerTaxInvoice(String pShipmentNumber);
	
	public Response generateDispatchSlipPdf(String pShipmentNumber);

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
	
	public Response getSVCDocument(String pShipmentItemId);
	
	//excessSettlement
	public Response getExcessDocument(String pShipmentItemId);
	
	public Response getEpfoDocument(String pShipmentItemId);

	public JSONObject checkShahayOrderInvoiceStatus(String pContractNumber) throws JSONException;
	
	//excessSettlement
	//GEMFMT-2836
	public JSONObject isMaxExcessSettlementReached(String pInputJson) throws JSONException, SystemException;
	
	//GEMFMT-2148
	public JSONObject isMaxBaseTotalCostReached(String pInputJson) throws JSONException, SystemException;

	// GEMFMT-1787
	public JSONObject isMaxInvoiceAmountReached(String pInputJson) throws JSONException, SystemException;
	
	public JSONObject pushEbillStatus(String pRequest) throws JSONException;
}
