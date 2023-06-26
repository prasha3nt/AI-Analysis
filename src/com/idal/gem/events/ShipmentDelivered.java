/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.events;

import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.Shipment;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.mq.MessageProducerUtility;
import com.idal.gem.tools.AESUtility;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.EncryptionUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class ShipmentDelivered implements IWorkflowEvent {

	private static final Logger logger = LogManager.getLogger(ShipmentDelivered.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in execute :: WFEntity Details :: " + pEntity);
		}
		if (pEntity.getWfAction().equalsIgnoreCase("ShipmentEdit")) {
			this.shipmentEdit(pEntity);
		}
		if (pEntity.getWfAction().equalsIgnoreCase("ShipmentDelivered")) {
			this.shipmentDelivered(pEntity);
		}
	}

	private void shipmentEdit(WFEntity pEntity) throws SystemException {
		Shipment lShipment = (Shipment) pEntity;
		try {
			if (logger.isDebugEnabled()) {
				logger.debug("Enter in Shipment Edit in Shipment Delivered Event Class ");
			}

			LMDataAccessObject accessObject = new LMDataAccessObject();
			JSONObject dataToSend = new JSONObject();

			JSONObject invoice = new JSONObject();
			JSONObject payload = new JSONObject();

			invoice.put(LiteralConstants.URL, ConfigReader.getProperty(WorkflowConstants.SERVER_BASE_URL) + lShipment.getEncryptedShipmentNumber());
			invoice.put(WorkflowConstants.NUMBER, lShipment.getGemInvoiceNo());
			invoice.put(WorkflowConstants.INVOICED_AT, StringUtils.getDateAsString(lShipment.getInvoiceDate()));
			invoice.put(LiteralConstants.DISPATCH_MODE, lShipment.getDispatchMode());
			invoice.put(LiteralConstants.TRACKING_CODE, lShipment.getTracking_code());
			invoice.put(LiteralConstants.TRACKING_URL, lShipment.getTracking_url());
			invoice.put(WorkflowConstants.SELLER_INVOICE_NUMBER, lShipment.getSellerInvoiceNo());
			payload.put(WorkflowConstants.CONSIGNEE_POST_ID, lShipment.getPost_id());
			payload.put(WorkflowConstants.SHIPMENT_ID, lShipment.getNumber());
			payload.put(LiteralConstants.CONTRACT_NUMBER, lShipment.getOrder_number());
			payload.put(WorkflowConstants.ACCOUNT_DETAILS_1, new JSONObject(lShipment.getAccountDetails()));
			payload.put(WorkflowConstants.BILLING_ADDRESS_1, new JSONObject(lShipment.getBillingAddress()));
			payload.put(WorkflowConstants.INVOICE, invoice);

			dataToSend.put(WorkflowConstants.PAYLOAD, payload);
			dataToSend.put(LiteralConstants.AUTH_TOKEN, ConfigReader.getProperty(WorkflowConstants.INFI_AUTH_TOKEN));

			String url = ConfigReader.getProperty("infiShipmentEditUrl");
			String query = "insert into shipmentNotification(shipment_number, url, input,status, action) values (?,?,?,?,?)";
			List queryParams = new ArrayList<>();

			queryParams.add(lShipment.getNumber());
			queryParams.add(url);
			queryParams.add(dataToSend.toString());
			queryParams.add("New");
			queryParams.add("ShipmentEditWhileDelivered");

			int insertedRow = accessObject.executeUpdate(query, queryParams);
			if (insertedRow == 0)
				throw new SystemException("309", "");
			logger.debug("Row added in shipmentNotification " + queryParams);

			ArrayList<Object> message = new ArrayList<>();
			message.add("GenerateInvoice");
			message.add(pEntity);
			MessageProducerUtility.sendMessage(message);
			message = new ArrayList<>();
			message.add("GenerateDispatchSlip");
			message.add(pEntity);
			MessageProducerUtility.sendMessage(message);
		} catch (Exception e) {
			logger.fatal("Exception while update invoice ::  ", e);
		}
	}

	private void shipmentDelivered(WFEntity pEntity) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in ShipmentDelivered Event :: WFEntity Details :: " + pEntity);
		}
		try {
			Shipment lShipment = (Shipment) pEntity;
			JSONObject lJsonInfoRequest = new JSONObject();
			lJsonInfoRequest.put(LiteralConstants.CONTRACT_NUMBER, lShipment.getOrder_number());
			lJsonInfoRequest.put(WorkflowConstants.CONSIGNEE_POST_ID, lShipment.getPost_id());
			lJsonInfoRequest.put(WorkflowConstants.SHIPMENT_ID, lShipment.getNumber());
			lJsonInfoRequest.put("delivered_at", StringUtils.getDateAsString(lShipment.getDeliveryDate()));
			lShipment.setEncryptedShipmentNumber(EncryptionUtility.doBase64Encode(AESUtility
					.doEncrypt(String.valueOf(lShipment.getNumber()), ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY))));
			String lSellerDeliveryProofFilePath = ConfigReader.getProperty(WorkflowConstants.FULFILMENT_BASE_URL)
					+ ConfigReader.getProperty("FMT_SELLER_DELIVERY_PROOF_URL")
					+ lShipment.getEncryptedShipmentNumber();
			lJsonInfoRequest.put("seller_delivery_proof_url", lSellerDeliveryProofFilePath);
			JSONObject lJsonDeliverShipment = new JSONObject();
			String infiAuthToken = ConfigReader.getProperty(WorkflowConstants.INFI_AUTH_TOKEN);
			lJsonDeliverShipment.put(LiteralConstants.AUTH_TOKEN, infiAuthToken);
			lJsonDeliverShipment.put(WorkflowConstants.PAYLOAD, lJsonInfoRequest);
			if (logger.isDebugEnabled()) {
				logger.debug("Infibeam JSON for shipment delivered" + lJsonDeliverShipment);
			}
			String infiShipmentDeliverURL = ConfigReader.getProperty("infiShipmentDeliverURL");

			String queryNofityDispatched = QueryHelper.getQueryByName("insert_shipmentNotification");
			List<String> queryParam = new ArrayList<String>();
			queryParam.add(lShipment.getNumber());
			queryParam.add(infiShipmentDeliverURL);
			queryParam.add(lJsonDeliverShipment.toString());
			queryParam.add("");
			queryParam.add(WorkflowConstants.NEW);
			queryParam.add("ShipmentDelivered");
			queryParam.add("1");

			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			int addedRow = lmDataAccessObject.executeUpdate(queryNofityDispatched, queryParam);
			if (addedRow != 1) {
				throw new SystemException("304", new Throwable());
			}
		} catch (Exception e) {
			logger.fatal("Exception in ShipmentDelivered Event" + e.getMessage());
			throw new SystemException("304", e);
		}
	}
}
