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
import java.util.Date;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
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
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class ShipmentCompleted implements IWorkflowEvent {

	private static final Logger logger = LogManager.getLogger(ShipmentCompleted.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in execute :: WFEntity Details :: " + pEntity);
		}
		try {
			Shipment lShipment = (Shipment) pEntity;
			String orderNumber = lShipment.getOrder_number();
			IOrderService lOrderService = new OrderServiceImpl();
			Order lOrder = lOrderService.getOrder(orderNumber);
			if(lOrder.getOffering_type().equals(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_GOODS)) {
				String lParentShipmentNumber = lShipment.getParentShipmentNumber();
				List<ShipmentItem> lShipmentItems = lShipment.getShipment_items();
				List<String> lShipmentIds = new ArrayList<String>();
				boolean lOrderCompleted = false;
				BigDecimal lZeroBigDecimal = new BigDecimal(WorkflowConstants.GEM_ZERO);
				BigDecimal lTotalParentQuantity = lZeroBigDecimal;
				BigDecimal lTotalAcceptedQuantity = lZeroBigDecimal;
				BigDecimal lTotalDispatchQuantity = lZeroBigDecimal;
				List<Consignee> lConsigneeList = lOrder.getConsignees();
				Date lSupplementaryInvoiceStart = StringUtils
						.getDateFromString(ConfigReader.getProperty("SUPPLEMENTARY_INVOICE_START_DATE"));
				Boolean isShipmentTimeFrameValid = lOrder.getCreateOn().compareTo(lSupplementaryInvoiceStart) >= 0;
				for (Consignee lConsignee : lConsigneeList) {
					Shipment lParentShipment = lConsignee.getParentShipment();
					if (lParentShipment.getNumber().equals(lParentShipmentNumber)) {
						for (ShipmentItem lShipmentItem : lShipmentItems) {
							lShipmentIds.add(lShipment.getNumber());
							List<ShipmentItem> llShipmentItems = lParentShipment.getShipment_items();
							for (ShipmentItem lllShipmentItem : llShipmentItems) {
								if (lShipmentItem.getOrder_item_id().equalsIgnoreCase(lllShipmentItem.getOrder_item_id())) {
									BigDecimal lAcceptedQuanity = lllShipmentItem.getAcceptedQty();
									BigDecimal lRejectedQuantity = lllShipmentItem.getRejectedQty();
									lAcceptedQuanity = lAcceptedQuanity.add(lShipmentItem.getAcceptedQty());
									lRejectedQuantity = lRejectedQuantity.add(lShipmentItem.getRejectedQty());
									lllShipmentItem.setAcceptedQty(lAcceptedQuanity);
									lllShipmentItem.setRejectedQty(lRejectedQuantity);
									lTotalAcceptedQuantity = lTotalAcceptedQuantity.add(lShipmentItem.getAcceptedQty());
								}
							}
						}
						IShipmentService lShipmentServiceImpl = new ShipmentServiceImpl();
						lShipmentServiceImpl.updateShipment(lParentShipment);
					}
					if (lParentShipment.getParentShipmentNumber().equals("-1")) {
						List<ShipmentItem> parentShipmentItems = lParentShipment.getShipment_items();
						for (ShipmentItem parentShipmentItem : parentShipmentItems) {
							lTotalParentQuantity = lTotalParentQuantity.add(parentShipmentItem.getQuantity());
							if (logger.isDebugEnabled()) {
								logger.debug("Shipment Completed Check" + lParentShipment.getParentShipmentNumber());
								logger.debug("Shipment Completed Check");
								logger.debug(
										parentShipmentItem.getQuantity() + "===" + parentShipmentItem.getDispatchedQty());
							}
						}
					}
	
					List<Shipment> consigneeShipmentList = lConsignee.getShipment();
					for (Shipment shipment : consigneeShipmentList) {
						if (!shipment.getParentShipmentNumber().equalsIgnoreCase("-1")) {
							List<ShipmentItem> lShipmentItemList = shipment.getShipment_items();
							for (ShipmentItem item : lShipmentItemList) {
								if(lShipmentIds.contains(item.getShipmentNumber())) {
									lTotalDispatchQuantity = lTotalDispatchQuantity.add(item.getDispatchedQty());
								}
								if (shipment.getCrac_id() != null && item.getAcceptedQty() != null) {
									lTotalDispatchQuantity = lTotalDispatchQuantity.add(item.getDispatchedQty());
									if (item.getAcknowledgement() != null
											&& item.getAcknowledgement().equalsIgnoreCase("Y")) {
										BigDecimal supplementaryInvoiceQty = item.getRectificationQty()
												.add(item.getReplacementQty());
										if (supplementaryInvoiceQty.compareTo(item.getRejectedQty()) == 0) {
											lTotalAcceptedQuantity = lTotalAcceptedQuantity.add(item.getAcceptedQty());
										} else {
											BigDecimal declinedQty = item.getRejectedQty()
													.subtract(supplementaryInvoiceQty);
											lTotalAcceptedQuantity = lTotalAcceptedQuantity.add(supplementaryInvoiceQty)
													.add(declinedQty);
										}
									} else if (item.getAcknowledgement() != null
											&& item.getAcknowledgement().equalsIgnoreCase("N")) {
										BigDecimal declinedReShippingQty = item.getReceivedQty()
												.subtract(item.getAcceptedQty());
										lTotalAcceptedQuantity = lTotalAcceptedQuantity.add(declinedReShippingQty);
									} else {
										lTotalAcceptedQuantity = lTotalAcceptedQuantity.add(item.getAcceptedQty());
									}
								}
							}
						}
					}
				}
				// TODO - need to modify as per new supplementary flow
				for (ShipmentItem lShipmentItem : lShipmentItems) {
					if (lShipmentItem.getDispatchedQty().compareTo(lZeroBigDecimal) == 1) {
						for (OrderItem lOrderItem : lOrder.getOrderItems()) {
							if (lShipmentItem.getOrder_item_id().equalsIgnoreCase(lOrderItem.getItemId())) {
								BigDecimal lAcceptedQuanity = lOrderItem.getAcceptedQuantity();
								BigDecimal lRejectedQuantity = lOrderItem.getRejectedQuantity();
								lAcceptedQuanity = lAcceptedQuanity.add(lShipmentItem.getAcceptedQty());
								lRejectedQuantity = lRejectedQuantity.add(lShipmentItem.getRejectedQty());
								lOrderItem.setAcceptedQuantity(lAcceptedQuanity);
								lOrderItem.setRejectedQuantity(lRejectedQuantity);
							}
						}
					}
				}
				if (isShipmentTimeFrameValid) {
					lOrderCompleted = lTotalParentQuantity.compareTo(lTotalAcceptedQuantity) == 0;
				} else {
					lOrderCompleted = lTotalParentQuantity.compareTo(lTotalDispatchQuantity) == 0;
				}
				lOrderService.updateOrderItems(lOrder);
				if (lOrder.getWfStage().equals("FullfillmentInProgress") && lOrderCompleted) {
					IOrderService lOrderServiceImpl = new OrderServiceImpl();
					lOrder.setWfAction("orderCompleted");
					lOrderServiceImpl.updateAndRoute(lOrder);
				}
			}
		} catch (Exception e) {
			logger.fatal("Exception in ShipmentCompleted Event" + e.getMessage());
			throw new SystemException("303", e);
		}
	}
}
