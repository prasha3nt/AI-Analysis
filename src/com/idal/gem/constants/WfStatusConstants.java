/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.constants;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class WfStatusConstants {
	public static final String ORDER_PLACED = "OrderPlaced";
	public static final String WAITING_FOR_SELLER_PAYMENT = "WaitingForSellerPayment";
	public static final String WAITING_FOR_PAYMENT_CONFIRMATION = "WaitingForPaymentConfirmation";
	public static final String WAITING_FOR_EPBG_CONFIRMATION = "WaitingForEpbgConfirmation";
	public static final String WAITING_FOR_SELLER_CONFIRMATION = "WaitingForSellerConfirmation";
	public static final String ORDER_ACCEPTED = "OrderAccepted";
	public static final String ORDER_CANCELLED = "OrderCancelled";
	public static final String FULLFILLMENT_IN_PROGRESS = "FullfillmentInProgress";
	public static final String ORDER_COMPLETED = "OrderCompleted";
	public static final String ORDER_PAID = "OrderPaid";
	public static final String CANCELLATION_REQUESTED_BY_BUYER = "CancellationRequestedByBuyer";
	public static final String CONTRACT_CHANGE_REQUESTED = "ContractChangeRequested";
	public static final String SHIPMENT_CREATED = "ShipmentCreated";
	public static final String SHIPMENT_FULLFILLMENT_IN_PROGRESS = "ShipmentFullfillmentInProgress";
	public static final String SHIPMENT_COMPLETED = "ShipmentCompleted";
	public static final String SHIPMENT_PAID = "ShipmentPaid";
	public static final String SHIPMENT_DISPATCHED = "ShipmentDispatched";
	public static final String SHIPMENT_DELIVERED = "ShipmentDelivered";
	public static final String SHIPMENT_RECEIVED = "ShipmentReceived";
	public static final String SHIPMENT_ACCEPTED = "ShipmentAccepted";
	public static final String SUBSCRIPTION_CREATED = "SubscriptionCreated";
	public static final String SUBSCRIPTION_EXPIRED = "SubscriptionExpired";
	public static final String SUBSCRIPTION_PAID = "SubscriptionPaid";
	public static final String SUBSCRIPTION_PAYMENT_CANCELLED = "SubscriptionPaymentCancelled";
	public static final String SUBSCRIPTION_PAYMENT_FAILED = "SubscriptionPaymentFailed";
	
	//changes for GEMPRODSUP-8540 freight intensive order autoaccept
	public static final String Blank = "";
	
}
