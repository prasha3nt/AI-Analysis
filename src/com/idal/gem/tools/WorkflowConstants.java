/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.tools;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * 
 */
public class WorkflowConstants {

	public static final String AUTO_REJECTION_OF_BUYER_CANCELLATION_REQUEST = "autoRejectionOfBuyerCancellationRequest";
	public static final String CHALLAN_STATUS_DRAFT = "draft";
	public static final String BUYER_CANCELLATION_REQUEST = "buyerCancellationRequest";
	public static final String ACCEPTANCE_OF_BUYER_CANCELLATION_REQUEST = "acceptanceOfBuyerCancellationRequest";
	public static final String ORDER_CANCELLATION_BY_BUYER = "orderCancellationByBuyer";
	public static final String AGGRIGATE_CYCLE_STATUS_DRAFT = "DRAFT";
	public static final String AGGRIGATE_CYCLE_STATUS_WAITING_FOR_LOGSHEET_UPLOAD = "WAITING_FOR_LOGSHEET_UPLOAD";
	public static final String AGGRIGATE_CYCLE_STATUS_WAITING_FOR_CONSIGNEE_REVIEW = "WAITING_FOR_CONSIGNEE_REVIEW";
	public static final String AGGRIGATE_CYCLE_STATUS_CONSIGNEE_REVIEWED = "CONSIGNEE_REVIEWED";
	public static final String AGGRIGATE_CYCLE_STATUS_SELLER_REVIEWED = "SELLER_REVIEWED";
	public static final String AGGRIGATE_CYCLE_STATUS_CONSIGNEE_APPROVED = "CONSIGNEE_APPROVED";
	public static final String ORDER_STATUS = "order_status";
	public static final String STATUS_PENDING = "PENDING";
	public static final String STATUS_FAIL = "FAIL";
	public static final String STATUS_SUCCESS = "SUCCESS";
	public static final String BID_ORDER = "Tender";
	public static final String RA_ORDER = "RA";
	public static final String DIRECT_PURCHASE = "Direct";
	public static final String DA_ORDER = "DA";
	public static final String SOFT_BID_ORDER = "SoftBid";

	public static final String ORDER_ITEM_OFFERING_TYPE_SERVICES = "services";
	public static final String ORDER_ITEM_OFFERING_TYPE_GOODS = "goods";
	public static final String ORDER_OFFERING_TYPE_GOODS = "goods";
	public static final String ORDER_OFFERING_TYPE_SERVICES = "services";
	public static final String ORDER_OFFERING_TYPE_MIXED = "mixed";
	public static final String AMENDMENT_TYPE_DELIVERY_DATE_EXTENSION = "DeliveryDateExtension";
	public static final String AMENDMENT_TYPE_QUANTITY_INCREASE = "QuantityIncrease";
	public static final String AMENDMENT_TYPE_SERVICE_QUANTITY_INCREASE = "ServiceQuantityIncrease";

	public static final String GEMORDER_STAGE_ORDER_PLACED = "OrderPlaced";
	public static final String GEMORDER_STAGE_ORDER_ACCEPTED = "OrderAccepted";
	public static final String GEMORDER_STAGE_ORDER_REJECTED = "OrderRejected";
	public static final String GEMORDER_STAGE_ORDER_CANCELLED = "OrderCancelled";
	public static final String GEMORDER_STAGE_ORDER_COMPLETED = "OrderCompleted";
	public static final String GEMORDER_STAGE_ORDER_PAID = "OrderPaid";
	public static final String GEMORDER_STAGE_ORDER_FULFILLMENTINPROGRESS = "FullfillmentInProgress";
	public static final String ORDER_STATUS_WAITING_FOR_SELLER_CONFIRMATION = "WaitingForSellerConfirmation";
	public static final String ORDER_STAGE_CONTRACT_CHANGE_REQUESTED = "ContractChangeRequested";
	public static final String ORDER_STATUS_CONTRACT_CHANGE_REQUESTED = "ContractChangeRequested";
	public static final String ORDER_ACTION_CONTRACT_CHANGE_REQUESTED = "contractChangeRequested";
	public static final String ORDER_ACTION_CONTRACT_CHANGE_REQUEST_ACCEPTED = "contractChangeRequestAccepted";
	public static final String ORDER_ACTION_CONTRACT_CHANGE_REQUEST_REJECTED = "contractChangeRequestRejected";

	public static final String GEMSHIPMENT_STAGE_SHIPMENTDISPATCHED = "ShipmentDispatched";
	public static final String GEMSHIPMENT_STAGE_SHIPMENTDELIVERED = "ShipmentDelivered";
	public static final String GEMSHIPMENT_STAGE_SHIPMENTRECEIVED = "ShipmentReceived";
	public static final String GEMSHIPMENT_STAGE_SHIPMENTACCEPTED = "ShipmentAccepted";
	public static final String GEMSHIPMENT_STAGE_SHIPMENTPAID = "ShipmentPaid";
	public static final String GEMSHIPMENT_STAGE_SHIPMENTCOMPLETED = "ShipmentCompleted";

	public static final String GEM_ORDER_PROCESS = "GEMOrder";
	public static final String GEM_SHIPMENT_PROCESS = "GEMShipment";
	public static final String GEM_OEM_SUBSCRIPTION_PROCESS = "GEMOemSubscription";
	public static final String GEM_EPBG_CHALLAN_PROCESS = "GEMEpbgChallan";
	public static final String GEM_PRE_OEM_SUBSCRIPTION_EXPIRATAION = "preOemExpiration";
	public static final String GEM_POST_OEM_SUBSCRIPTION_EXPIRATAION = "postOemExpiration";

	public static final String FAILURE = "FAIL";
	public static final String SUCCESS = "SUCCESS";
	public static final String PENDING = "PENDING";
	public static final String RESPONSE_CODE = "responseCode";
	public static final String RESPONSE_STATUS = "responseStatus";
	public static final String RESPONSE_MESSAGE = "message";
	public static final String DATE_FORMAT = "yyyy-MM-dd'T'HH:mm:ss";
	public static final String ACTIVE_STATUS = "ACTIVE";

	public static final String PAYMENT_TYPE_CHEQUE = "CHEQUE";
	public static final String PAYMENT_TYPE_DEMANDDRAFT = "DEMANDDRAFT";
	public static final String PAYMENT_TYPE_INTERNETBANKING = "INTERNETBANKING";
	public static final String PAYMENT_TYPE_RTGS = "RTGS";
	public static final String PAYMENT_TYPE_NEFT = "NEFT";
	public static final String PAYMENT_TYPE_PFMS = "PFMS";
	public static final String PAYMENT_TYPE_OTHER = "OTHER";

	public static final String CONTENT_TYPE_APPLICATION_JSON = "application/json";
	public static final String SELLER_PARENT_ID = "SellerOrg";
	public static final String TYPE_OF_SELLER_ADDRESS_REGISTERED = "Registered";
	public static final String TYPE_OF_SELLER_ADDRESS_BILLING = "Billing";

	public static final String SELLER = "Seller";
	public static final String BUYER = "Buyer";
	public static final String REQUEST_TYPE_POST = "POST";
	public static final String REQUEST_TYPE_GET = "GET";
	public static final String CONTENT_TYPE_TEXT_FOR_REQUEST = "application/text";

	public static final String QUANTITY = "quantity";
	public static final String AGGREGATE = "aggregate";
	public static final String CONSUMABLE_UNIT = "consumable_unit";

	public static final String VERSION_1_0 = "1.0";
	public static final String VERSION_2_0 = "2.0";

	public static final String PAYMENT_STATUS_SUCCESS = "SUCCESS";
	public static final String PAYMENT_STATUS_FAILURE = "FAILURE";
	public static final String PAYMENT_STATUS_PENDING = "PENDING";

	public static final String GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER = "CancellationRequestedByBuyer";
	public static final String GEMORDER_ACTION_CANCELLATION_REQUEST_BY_BUYER = "buyerCancelRequest";
	public static final String GEMORDER_ACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER = "cancellationRequestAcceptedBySeller";
	public static final String GEMORDER_ACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER_PCM = "pcmCancellationRequestAcceptedBySeller";
	public static final String GEMORDER_ACTION_CANCELLATION_REQUEST_REJECTED_BY_SELLER = "cancellationRequestRejectedBySeller";
	public static final String GEMORDER_ACTION_CANCELLATION_REQUEST_REJECTED_BY_SELLER_FULFILMENT_IN_PROGRESS = "cancellationRequestRejectedBySellerFulfilmentInprogress";
	public static final String GEMORDER_ACTION_PAYMENT_PENDING = "paymentPending";
	public static final String GEMORDER_ACTION_PAYMENT_NOT_INITIATED = "paymentNotInitiate";
	public static final String GEMORDER_ACTION_PAYMENT_SUCCESS_ORDER_NOT_ACCEPTED = "paymentSuccessOrderNotAccpted";
	public static final String GEMORDER_ACTION_PAYMENT_SUCCESS_ORDER_ACCEPTED = "paymentSuccessAndOrderAccpted";
	public static final String ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT = "WaitingForSellerPayment";
	public static final String ORDER_AUTO_CANCELLATION_REASON_FOR_SELLER_NOT_RESPONDED = "order cancelled seller not responded";

	public static final String DATE_RANGE = "daterange";
	public static final String TIME_RANGE = "timerange";
	public static final String INT_RANGE = "intrange";

	public static final String START_VARIABLE_NAME = "start_variable_name";
	public static final String END_VARIABLE_NAME = "end_variable_name";

	public static final String AUTO_CREATED = "AutoCreated";
	public static final String WAITING_FOR_CONSIGNEE_REVIEW = "WaitingForConsigneeReview";
	public static final String WAITING_FOR_SELLER_REVIEW = "WaitingForSellerReview";

	public static final String EPBG_INITIATED = "initiated";
	public static final String EPBG_PENDING = "pending";
	public static final String EPBG_SUCCESS = "success";
	public static final String EPBG_FAIL = "fail";
	public static final String EPBG_PARTIAL_MATCH = "partial_match";
	public static final String EPBG_EXPIRED = "expired";

	public static final String BID_EPBG_VERIFIED_STATUS = "verified";
	public static final String BID_EPBG_PARTIAL_VERIFIED_STATUS = "partial_match";
	public static final String BID_EPBG_PENDING_STATUS = "pending";
	public static final String BID_EPBG_FAILED_STATUS = "fail";
	public static final String BID_EPBG_INITIATED_STATUS = "initiated";

	public static final String BID_PLUS_RESPONSE_SUCCESS = "Success";
	public static final String ORDER_ACTION_BID_EPBG_INITIATED = "bidEpbgInitiated";
	public static final String ORDER_ACTION_BID_EPBG_CONFIRMATION_FAIL = "bidEpbgConfirmationFail";
	public static final String ORDER_ACTION_BID_EPBG_CONFIRMATION_SUCCESS = "bidEpbgConfirmationSuccess";

	public static final String FAILED = "failed";

	public static final String SERVICE_BILLING_CYCLE_STAUTS_CURRENT = "Current";
	public static final String SERVICE_BILLING_CYCLE_STAUTS_WAITING_TO_GENERATE_INVOICE = "WaitingToGenerateInvoice";
	public static final String SERVICE_BILLING_CYCLE_STAUTS_INVOICE_GENERATED = "InvoiceGenerated";
	public static final String SERVICE_BILLING_CYCLE_STAUTS_CRAC_GENERATED = "CracGenerated";
	public static final String SERVICE_BILLING_CYCLE_STAUTS_INVOICE_PAID = "InvoicePaid";
	public static final String SERVICE_BILLING_CYCLE_STAUTS_UNBILLED = "Unbilled";
	public static final String SERVICE_BILLING_CYCLE_STAUTS_BILLED = "Billed";

	public static final String contractChangeRequestRejected = "requestRejected";
	public static final String contractChangeRequestAccepted = "requestAccepted";

	public static final String GEM_CHALLAN_STAGE_CHALLAN_CREATED = "ChallanCreated";
	public static final String GEM_CHALLAN_STAGE_CHALLAN_GENERATED = "ChallanGenerated";
	public static final String GEM_CHALLAN_STAGE_CHALLAN_PAID = "ChallanPaid";
	public static final String GEM_CHALLAN_STATUS_CHALLAN_CREATED = "ChallanCreated";
	public static final String GEM_CHALLAN_STATUS_WAITING_FOR_SELLER_PAYMENT = "WaitingForSellerPayment";
	public static final String GEM_CHALLAN_STATUS_WAITING_FOR_PAYMENT_CONFIRMATION = "WaitingForPaymentConfirmation";
	public static final String GEM_CHALLAN_STATUS_CHALLAN_PAID = "ChallanPaid";

	public static final String GEM_HUNDRED = "100.00";
	public static final String GEM_ZERO = "0.00";
	public static final String GEM_YES = "Yes";
	public static final String GEM_No = "No";

	public static final String GEMC_ORDER_ACTION_ACCEPT_ORDER = "acceptOrder";
	public static final String GEMC_ORDER_ACTION_ACCEPT_ORDER_WITH_EPBG = "acceptOrderWithEpbg";
	public static final String GEM_ORDER_STAGE_WAITING_FOR_EPBG_CONFIRMATION = "WaitingForEpbgConfirmation";

	public static final String PRE_DISPATCH = "Pre Dispatch";
	public static final String POST_DISPATCH = "Post dispatch";
	public static final String STAGE_WISE = "Stage-wise Inspection";
	
	public static final String GEM_SELLER_INVOICE_REGEX = "^[a-zA-Z0-9/-]+$";

	public static final String REPLACEMENT = "REPLACEMENT";
	public static final String RECTIFICATION = "RECTIFICATION";
	public static final String NEW = "NEW";

	public static final String TDS_PAYMENT_STATUS_PENDING = "Pending";
	public static final String TDS_PAYMENT_STATUS_FAILURE = "Failure";
	public static final String TDS_PAYMENT_STATUS_SUCCESS = "Success";
	
	public static final String RAIL = "RAIL";
	
	public static final String CONNECTION_TIME_OUT_FROM_BANK = "Connection timeout received from Bank. Please try again after sometime";
	public static final String THE_TRANSACTION_HAS_NOT_BEEN_SUCCESSFUL = "The transaction has not been successful. Please try again";
	public static final String THE_TRANSACTION_HAS_BEEN_SUCCESSFUL = "The transaction has been successfully executed";
	// Email Templates event id
	public static final String SERVICE_START_DATE_REMINDER_EVENT_ID = "1168";
	public static final String SERVICE_START_DATE_REACHED_RESOURCE_NOT_ASSIGNED_EVENT_ID = "1169";
	public static final String SERVICE_RESOURCE_PROVIDED_BY_SELLER_EVENT_ID = "1170";
	public static final String SERVICE_RESOURCE_REJECTED_BY_CONSIGNEE_EVENT_ID = "1171";
	public static final String SERVICE_AFTER_GENERATION_OF_LOG_SHEET_EVENT_ID = "1172";
	public static final String SERVICE_AFTER_VERIFICATION_AND_SUBMISSION_OF_LOG_SHEET_EVENT_ID = "1173";
	public static final String SERVICE_VIOLATIONS_RECORDER_BY_CONSIGNEE_EVENT_ID = "1174";
	public static final String PAYMENT_SUCCESS_EMAIL_EVENT_ID = "1154";
	public static final String PAYMENT_FAILURE_EMAIL_EVENT_ID = "1155";
	public static final String PAYMENT_PENDING_EMAIL_EVENT_ID = "1153";
	public static final String CANCEL_ORDER_EVENT_ID = "1065";
	public static final String ORDER_PLACED_EVENT_ID = "1091";
	public static final String ORDER_PLACED_REMINDER_EVENT_ID = "1119";
	public static final String OVER_DUE_EDD_EVENT_ID = "1039";
	public static final String EVERY_THIRD_DAY_OF_DUE_EDD_EVENT_ID = "1040";
	public static final String GENERATION_OF_CRAC_EVENT_ID = "1047";
	public static final String CANCEL_ORDER_BUYER_EVENT_ID = "1102";
	public static final String BID_EPBG_ENABLE_MAIL_TO_SELLER = "1146";
	public static final String BLIND_MAIL_EVENT_ID = "10001";
	public static final String ORDER_CANCELLATION_REQUEST_BY_BUYER_EMAIL_EVENT_ID = "1160";
	public static final String AUTO_REJECTION_OF_BUYER_CANCELLATION_REQUEST_EMAIL_EVENT_ID = "1164";
	public static final String ORDER_CANCELLATION_BY_BUYER_WITHOUT_SELLER_CONFIRMATION_EMAIL_EVENT_ID = "1162";
	public static final String AMENDMENT_CONTRACT_CREATION_EMAIL_TEMPLATE = "1198";
	public static final String STARTUP_EVENT_ID = "1212";
	public static final String OEM_PAYMENT_PENDING_EMAIL_EVENT_ID = "1214";
	public static final String OEM_PAYMENT_FAILURE_EMAIL_EVENT_ID = "1215";
	public static final String OEM_PAYMENT_SUCCESS_EMAIL_EVENT_ID = "1216";
	public static final String EPBG_CHALLAN_PAYMENT_PENDING_EMAIL_EVENT_ID = "1227";
	public static final String EPBG_CHALLAN_PAYMENT_FAILURE_EMAIL_EVENT_ID = "1228";
	public static final String EPBG_CHALLAN_PAYMENT_SUCCESS_EMAIL_EVENT_ID = "1229";
	public static final String EPBG_GENERATE_CHALLAN_EMAIL_EVENT_ID = "1230";
	public static final String SELLER_CANCELLED_ORDER_EMAIL_TO_BUYER_EVENT_ID = "1243";
	public static final String SELLER_CANCELLED_ORDER_EMAIL_TO_SELLER_EVENT_ID = "1244";
	public static final String ORDER_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER_EMAIL_TO_BUYER_EVENT_ID = "1245";
	public static final String ORDER_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER_EMAIL_TO_SELLER_EVENT_ID = "1246";
	public static final String QUANTITY_INCRESING_AMENDMENT_CONTRACT_CREATION_EVENT_ID = "1278";
	public static final String PRE_OEM_SUBSCRIPTION_EXPIRATION_EVENT_ID = "1286";
	public static final String POST_OEM_SUBSCRIPTION_EXPIRATION_EVENT_ID = "1287";
	public static final String CANCELLATION_REQUEST_BY_BUYER_EVENT_ID ="1289";
	public static final String CANCELLATION_REQUEST_BY_BUYER_NOT_EPBG_OR_TRANSACTION_EVENT_ID ="1290";
	public static final String SELLER_REMINDER_FOR_CANCELLATION_REQUEST_BY_BUYER_EVENT_ID ="1293";
	public static final String NOTIFICATION_FOR_PENDING_TRANSACTION_EVENT_ID ="1297";
	public static final String SERVICE_QUANTITY_INCRESING_EVENT_ID ="1298";
	public static final String SERVICE_AFTER_GENERATION_LOG_SHEET_EVENT_ID = "1130";
	public static final String SERVICE_AFTER_VERIFICATION_AND_SUBMISSION_OF_CONSIGNEE_LOG_SHEET_EVENT_ID = "1331";
	public static final String SERVICE_AFTER_VERIFICATION_AND_SUBMISSION_OF_SELLER_LOG_SHEET_EVENT_ID = "1332";
	public static final String SERVICE_AFTER_APPROVED_AND_SUBMISSION_LOG_SHEET_EVENT_ID = "1333";
	public static final String SERVICE_AFTER_NOT_SUBMISSION_LOG_SHEET_EVENT_ID = "1334";
	public static final String SERVICE_STATUS_REJECTED = "Rejected";
	

	private WorkflowConstants() {

	}
}