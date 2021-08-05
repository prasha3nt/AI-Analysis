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
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.OrderItem;
import com.idal.gem.entities.Shipment;
import com.idal.gem.entities.ShipmentItem;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.WorkflowConstants;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class ShipmentPartiallyRejected implements IWorkflowEvent {
	private static final Logger logger = LogManager.getLogger(ShipmentPartiallyRejected.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in execute :: WFEntity Details :: " + pEntity);
		}
		try {
			Shipment lShipment = (Shipment) pEntity;
			if (lShipment.getParentShipmentNumber().equals("-1")) {
				String orderNumber = lShipment.getOrder_number();
				IOrderService lOrderService = new OrderServiceImpl();
				Order lOrder = lOrderService.getOrder(orderNumber);
				List<OrderItem> lOrderItems = lOrder.getOrderItems();
				List<ShipmentItem> lShipmentItems = lShipment.getShipment_items();
				for (ShipmentItem lShipmentItem : lShipmentItems) {
					if (lShipmentItem.getRejectedQty().compareTo(new BigDecimal(WorkflowConstants.GEM_ZERO)) == 1) {
						for (OrderItem lOrderItem : lOrderItems) {
							if (lShipmentItem.getOrder_item_id().equalsIgnoreCase(lOrderItem.getItemId())) {
								BigDecimal lRejectedQuantity = lOrderItem.getRejectedQuantity();
								lRejectedQuantity = lRejectedQuantity.add(lShipmentItem.getRejectedQty());
								lOrderItem.setRejectedQuantity(lRejectedQuantity);
								if (lShipmentItem.getAcceptedQty()
										.compareTo(new BigDecimal(WorkflowConstants.GEM_ZERO)) == 1) {
									BigDecimal lAcceptedQuantity = lOrderItem.getAcceptedQuantity();
									lAcceptedQuantity = lAcceptedQuantity.add(lShipmentItem.getAcceptedQty());
									lOrderItem.setAcceptedQuantity(lAcceptedQuantity);
								}

							}
						}
					}
				}
				IOrderService lOrderServiceImpl = new OrderServiceImpl();
				lOrderServiceImpl.updateOrder(lOrder);
			} else {

			}
		} catch (Exception e) {
			logger.fatal("Error in executing Shipment Partally Rejected bean:" + e.getMessage());
		}
		if (logger.isDebugEnabled()) {
			logger.debug("--------------------------------------------------------------");
			logger.debug("-------------------Shipment Partially Rejected----------------");
			logger.debug("--------------------------------------------------------------");
			logger.debug("Leaving execute");
		}
	}
}
