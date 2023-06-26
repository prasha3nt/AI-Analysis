/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.events;

import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.idal.gem.entities.Consignee;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.Shipment;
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
public class ShipmentPaid implements IWorkflowEvent{

	private static final Logger logger = LogManager.getLogger(ShipmentPaid.class.getName());
	@Override
	public void execute(WFEntity pEntity) throws SystemException
	{
		if(logger.isDebugEnabled())
		{
			logger.debug("Enter in Order Paid event :: Wf Entity details " + pEntity);
		}
		
		try
		{
			Shipment lCurrentShipment = (Shipment) pEntity;
			String lOrderNumber = lCurrentShipment.getOrder_number();
			IOrderService lOrderService = new OrderServiceImpl();
			Order lOrder = lOrderService.getOrder(lOrderNumber);
			if(lOrder.getWfStage().equals("OrderCompleted"))
			{
				List<Consignee> lConsigneeList = lOrder.getConsignees();			
				boolean isOrderPaid = true;
				for(Consignee lConsignee : lConsigneeList)
				{
					List<Shipment> lShipmentList = lConsignee.getShipment();
					for(Shipment lShipment : lShipmentList)
					{
						if(!lShipment.getNumber().equals(lCurrentShipment.getNumber()))
						{
							if(!lShipment.getWfStage().equals(WorkflowConstants.GEMSHIPMENT_STAGE_SHIPMENTPAID) )
							{
								isOrderPaid = false;
							}
						}
					}
				}
				if(isOrderPaid)
				{
					lOrder.setWfAction("orderPaid");
					lOrderService.updateAndRoute(lOrder);
				}
			}
		}
		catch(Exception e)
		{
			throw new SystemException("307",e);
		}
	}	
}
