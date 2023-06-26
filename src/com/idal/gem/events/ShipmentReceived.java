/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.events;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.Consignee;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.OrderItem;
import com.idal.gem.entities.Shipment;
import com.idal.gem.entities.ShipmentItem;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IShipmentService;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.service.ShipmentServiceImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class ShipmentReceived implements IWorkflowEvent {

	private static final Logger logger = LogManager.getLogger(ShipmentReceived.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {

		if (pEntity.getWfAction().equalsIgnoreCase("ShipmentEdit")) {
			this.ShipmentEdit(pEntity);
		} else if (pEntity.getWfAction().equalsIgnoreCase("ShipmentReceived")) {
			this.ShipmentReceived(pEntity);
		}
	}

	private void ShipmentEdit(WFEntity pEntity) {
		Shipment lShipment = (Shipment) pEntity;
		try {
			if (logger.isDebugEnabled()) {
				logger.debug("Enter in Shipment Edit in Shipment Received Event Class ");
			}
			try {
				LMDataAccessObject accessObject = new LMDataAccessObject();
				JSONObject dataToSend = new JSONObject();
				dataToSend.put(WorkflowConstants.SHIPMENT_NUMBER, lShipment.getNumber());
				dataToSend.put(WorkflowConstants.SELLER_INVOICE_NUMBER, lShipment.getSellerInvoiceNo());
				dataToSend.put(LiteralConstants.DISPATCH_MODE, lShipment.getDispatchMode());
				dataToSend.put(WorkflowConstants.BILLING_ADDRESS_1, lShipment.getBillingAddress());
				dataToSend.put(WorkflowConstants.ACCOUNT_DETAILS_1, lShipment.getAccountDetails());
				String url = ConfigReader.getProperty("ShipmentUpdateUrl");
				String query = "insert into shipmentNotification(shipment_number, url, input,status, action) values (?,?,?,?,?)";
				List<String> queryParams = new ArrayList<>();
				queryParams.add(lShipment.getNumber());
				queryParams.add(url);
				queryParams.add(dataToSend.toString());
				queryParams.add(WorkflowConstants.NEW);
				queryParams.add("ShipmentEditWhileReceived");
				int insertedRow = accessObject.executeUpdate(query, queryParams);

				logger.debug("Row added in shipmentNotification insertedRow : " + insertedRow + " : " + queryParams);
			} catch (Exception exception) {
				logger.fatal("Exception while insert row in shipmentNotification Table ");
			}
		} catch (Exception e) {
			logger.fatal("Exception while update invoice ::  ", e);
		}
	}

	private void ShipmentReceived(WFEntity pEntity) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in execute :: WFEntity Details :: " + pEntity);
		}
		try {
			Shipment lShipment = (Shipment) pEntity;
			String orderNumber = lShipment.getOrder_number();
			IOrderService lOrderService = new OrderServiceImpl();
			Order lOrder = lOrderService.getOrder(orderNumber);
			String lParentShipmentNumber = lShipment.getParentShipmentNumber();
			List<ShipmentItem> lShipmentItems = lShipment.getShipment_items();
			List<Consignee> lConsigneeList = lOrder.getConsignees();
			for (Consignee lConsignee : lConsigneeList) {
				Shipment llShipment = lConsignee.getParentShipment();
				if (llShipment.getNumber().equals(lParentShipmentNumber)) {
					for (ShipmentItem lShipmentItem : lShipmentItems) {
						List<ShipmentItem> llShipmentItems = llShipment.getShipment_items();
						for (ShipmentItem lllShipmentItem : llShipmentItems) {
							if (lShipmentItem.getOrder_item_id().equalsIgnoreCase(lllShipmentItem.getOrder_item_id())) {
								BigDecimal lReceivedQuanity = lllShipmentItem.getReceivedQty();
								lReceivedQuanity = lReceivedQuanity.add(lShipmentItem.getReceivedQty());
								lllShipmentItem.setReceivedQty(lReceivedQuanity);
							}
						}
					}
					IShipmentService lShipmentServiceImpl = new ShipmentServiceImpl();
					lShipmentServiceImpl.updateShipment(llShipment);
				}
			}
			for (ShipmentItem lShipmentItem : lShipmentItems) {
				if (lShipmentItem.getReceivedQty().compareTo(new BigDecimal(WorkflowConstants.GEM_ZERO)) == 1) {
					for (OrderItem lOrderItem : lOrder.getOrderItems()) {
						if (lShipmentItem.getOrder_item_id().equalsIgnoreCase(lOrderItem.getItemId())) {
							BigDecimal lReceivedQuantity = lOrderItem.getReceivedQuantity();
							lReceivedQuantity = lReceivedQuantity.add(lShipmentItem.getReceivedQty());
							lOrderItem.setReceivedQuantity(lReceivedQuantity);
						}
					}
				}
			}
			IOrderService lOrderServiceImpl = new OrderServiceImpl();
			lOrderServiceImpl.updateOrderItems(lOrder);
		} catch (Exception e) {
			logger.fatal("Exception in ShipmentReceived Event" + e.getMessage());
			throw new SystemException("306", e);
		}
	}
}
