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
	public static final String  CANCELLATION_REQUEST_REVOKED_BY_BUYER= "cancellationRequestRevokedByBuyer";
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
	public static final String STATUS = "status";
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
	public static final String AMENDMENT_TYPE_CONTRACT_EXTENSION = "ContractExtension";

	public static final String GEMORDER_STAGE_ORDER_PLACED = "OrderPlaced";
	public static final String GEMORDER_STAGE_ORDER_ACCEPTED = "OrderAccepted";
	public static final String GEMORDER_STAGE_ORDER_REJECTED = "OrderRejected";
	public static final String GEMORDER_STAGE_ORDER_CANCELLED = "OrderCancelled";
	public static final String GEMORDER_STAGE_ORDER_COMPLETED = "OrderCompleted";
	public static final String GEMORDER_STAGE_ORDER_PAID = "OrderPaid";
	public static final String GEMORDER_STAGE_ORDER_FULFILLMENTINPROGRESS = "FullfillmentInProgress";
	public static final String GEMORDER_STAGE_ORDER_WaitingForEpbgConfirmation = "WaitingForEpbgConfirmation";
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
	public static final String FAILURE_1 = "failure";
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
	public static final String BUYER_OFFICE = "buyer_office";
	public static final String BUYER_ORG = "buyer_org";
	public static final String BUYER_LOWERCASE = "buyer";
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
	public static final String SUCCESS_1 = "Success";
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
	public static final String CONTRACT_CHANGE_REQUEST_REJECTED = "requestRejected";
	public static final String CONTRACT_CHANGE_REQUEST_ACCEPTED = "requestAccepted";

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
	public static final String GEM_NO = "No";

	public static final String GEMC_ORDER_ACTION_ACCEPT_ORDER = "acceptOrder";
	public static final String GEMC_ORDER_ACTION_ACCEPT_ORDER_WITH_EPBG = "acceptOrderWithEpbg";
	public static final String GEM_ORDER_STAGE_WAITING_FOR_EPBG_CONFIRMATION = "WaitingForEpbgConfirmation";

	public static final String PRE_DISPATCH = "Pre Dispatch";
	public static final String POST_DISPATCH = "Post dispatch";
	public static final String STAGE_WISE = "Stage-wise Inspection";
	
	public static final String GEM_SELLER_INVOICE_REGEX = "^[a-zA-Z0-9/-]+$";
	public static final String GEM_SELLER_INVOICE_ASCII = "\\A\\p{ASCII}*\\z";

	public static final String REPLACEMENT = "REPLACEMENT";
	public static final String RECTIFICATION = "RECTIFICATION";
	public static final String NEW = "NEW";

	public static final String PENDING_1 = "Pending";
	public static final String FAILURE_2 = "Failure";
	public static final String TDS_PAYMENT_STATUS_PENDING = "Pending";
	public static final String TDS_PAYMENT_STATUS_FAILURE = "Failure";
	public static final String TDS_PAYMENT_STATUS_SUCCESS = "Success";
	
	public static final String RAIL = "RAIL";
	
	public static final String CONNECTION_TIME_OUT_FROM_BANK = "Connection timeout received from Bank. Please try again after sometime";
	public static final String THE_TRANSACTION_HAS_NOT_BEEN_SUCCESSFUL = "The transaction has not been successful. Please try again";
	public static final String THE_TRANSACTION_HAS_BEEN_SUCCESSFUL = "The transaction has been successfully executed";
	// GEMMISC-3580
	public static final String THE_ACCOUNT_HAS_BEEN_SUCCESSFUL = "The Account has been successfully validated";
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
	public static final String ORDER_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER_EMAIL_TO_SELLER_FOR_SERVICE_EVENT_ID = "1494";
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
	public static final String ORDER_FORCE_CANCELLATION_BY_BUYER_WITHOUT_SELLER_CONFIRMATION_EMAIL_EVENT_ID = "1495";
	public static final String SELLER_REMINDER_FOR_CANCELLATION_REQUEST_BY_BUYER_AFTER_24hr_EVENT_ID = "1496";
	public static final String SELLER_REMINDER_FOR_CANCELLATION_REQUEST_BY_BUYER_AFTER_24_HR_EVENT_ID = "1496";
	public static final String ORDER_CANCELLATION_REQUEST_BY_BUYER_EMAIL_FOR_SERVICE_EVENT_ID = "1491";
	public static final String ORDER_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER_EMAIL_TO_BUYER_FOR_SERVICE_EVENT_ID = "1493";
	public static final String ORDER_CANCELLATION_REQUEST_AUTO_ACCEPTED_BY_SELLER_EMAIL_FOR_SERVICE_EVENT_ID = "1512";
	/* START Changes for GEMFMT-2118 */
	public static final String TDS_APPLICABLE_OEM_PAYMENT_SUCCESS_EMAIL_EVENT_ID = "1524";
	/* END Changes for GEMFMT-2118 */
	
	/* START changes for GEMFMT-1804 - Integration with India Post */ 
	public static final String EMPTY_STRING = "";
	public static final String MH_RESPONSE = "MH_RESPONSE";
	public static final String MH_EXT_SYS_RESPONSE = "MH_EXT_SYS_RESPONSE";
	public static final String VALIDATION_STATUS = "Validation Status";
	public static final String VALID_PINCODE = "Valid Pincode";
	public static final String DELIVERY_NON_DELIVERY_OFFICE = "Delivery/Non-Delivery Office";
	public static final String DELIVERY = "Delivery";
	public static final String MH_INPUT_PARAM_INTERFACE = "interface";
	
	public static final String MH_INDIAPOST_PINCODE_SEARCH = "MH_INDIAPOST_PINCODE_SEARCH";
	public static final String MH_INDIAPOST_TARIFF = "MH_INDIAPOST_TARIFF";
	public static final String MH_INDIAPOST_BOOKING_DROP = "MH_INDIAPOST_BOOKING_DROP";
	public static final String MH_INDIAPOST_BOOKING_PICKUP = "MH_INDIAPOST_BOOKING_PICKUP";
	public static final String MH_INDIAPOST_ARTICLE_TRACKING = "MH_INDIAPOST_ARTICLE_TRACKING";
	public static final String MH_INDIAPOST_CANCELLATION = "MH_INDIAPOST_CANCELLATION";
	public static final String MH_INDIAPOST_LABEL = "MH_INDIAPOST_LABEL";
	
	public static final String MH_INPUT_PARAM_INPUT_PINCODE = "Input_Pincode";
	public static final String ARTICLE_NUMBER = "articleNumber";
	public static final String ARTICLE_ID = "articleId";
	public static final String INDIAPOST_URL = "INDIAPOST_URL";
	public static final String SOURCE_PINCODE = "sourcePincode";
	public static final String DESTINATION_PINCODE = "destinationPincode";
	public static final String SOURCE_PINCODES = "sourcePincodes";
	public static final String DESTINATION_PINCODES = "destinationPincodes";
	public static final String SOURCE_INDIA_POST = "source";
	public static final String DESTINATION_INDIA_POST = "destination";
	public static final String ERR_NO_VALID_PINCODE = "No valid pincode available for the selection.";
	public static final String ERR_INCORRECT_INVALID_INPUT = "Incorrect/Invalid input provided.";
	public static final String ERR_FAILURE = "We were not able to complete your request due to a system error. Please try again later.";
	public static final String ERR_NO_DATA_AVAILABLE = "No data available.";
	public static final String ERR_BOOKING_UNSUCCESSFUL = "Booking Unsuccessful.";
	public static final String ERR_CANCEL_UNSUCCESSFUL = "Unable to cancel booking.";
	public static final String RESPONSE = "response";
	public static final String RESULT = "result";
	public static final String WEIGHT = "weight";
	public static final String LENGTH = "length";
	public static final String BREADTH = "breadth";
	public static final String HEIGHT = "height";
	
	public static final String DROP = "drop";
	public static final String PICKUP = "pickup";
	
	public static final String PINCODE = "PINCODE";
	public static final String DECIMAL = "DECIMAL";
	public static final String STRING = "STRING";
	
	public static final String SERVICE = "service";
	public static final String SOURCE_PIN = "sourcepin";
	public static final String DESTINATION_PIN = "destinationpin";
	public static final String POD_ACK_FLAG = "POD_ACK_Flag";
	public static final String POD_ACK = "podAck";
	public static final String VPP_VALUE = "VPP_Value";
	public static final String VPP = "vpp";
	public static final String INS_VALUE = "INS_Value";
	public static final String INS = "ins";
	public static final String COD_VALUE = "COD_Value";
	public static final String COD = "cod";
	public static final String SERVICE_SP = "SP"; // Changes for GEMFMT-2440
	public static final String NO = "NO";
	public static final String DATA = "data";
	
	public static final String SPACE = " ";
	public static final String UNDERSCORE = "_";
	public static final String DASH = "-";
	public static final String FORWARD_SLASH = "/";
	
	/* START changes for E-Invoice functionality - addition of "District name" to address field 2 - GEMFMT-2653 */
	public static final String COMMA = ",";
	/* END changes for E-Invoice functionality - addition of "District name" to address field 2 - GEMFMT-2653 */
	
	public static final String SP = "SP";
	public static final String GEM = "GEM";
	public static final String BOOKING_TYPE = "bookingType";
	public static final String ARTICLE_TYPE = "articleType";
	public static final String IDENTIFIER = "identifier";
	public static final String ARTICLE_LENGTH = "articleLength";
	public static final String ARTICLE_WIDTH = "articleWidth";
	public static final String ARTICLE_HEIGHT = "articleHeight";
	public static final String ARTICLE_WEIGHT = "articleWeight";
	public static final String CODVALUE = "codValue";
	public static final String INSURANCE_VALUE = "insuranceValue";
	public static final String PROOF_OF_DELIVERY_FLAG = "proofOfDeliveryFlag";
	public static final String CUSTOMER_ID = "customerId";
	public static final String CONTRACT_NUMBER= "contractNumber";
	public static final String SENDER_NAME= "senderName";
	public static final String SENDER_ADDRESS_LINE1= "senderAddressLine1";
	public static final String SENDER_ADDRESS_LINE2= "senderAddressLine2";
	public static final String SENDER_ADDRESS_LINE3="senderAddressLine3";
	public static final String SENDER_CITY= "senderCity";
	public static final String SENDER_PINCODE= "senderPincode";
	public static final String SENDER_COUNTRY= "senderCountry";
	public static final String SENDER_EMAIL= "senderEmail";
	public static final String SENDER_MOBILE= "senderMobile";
	public static final String SENDER_ADDRESS_LAT= "senderAddressLat";
	public static final String SENDER_ADDRESS_LONG= "senderAddressLong";
	public static final String NAME_OF_RECEIPIENT= "nameOfReceipient";
	public static final String RECEIPIENT_ADDRESS_LINE1= "receipientAddressLine1";
	public static final String RECEIPIENT_ADDRESS_LINE2= "receipientAddressLine2";
	public static final String RECEIPIENT_ADDRESS_LINE3= "receipientAddressLine3";
	public static final String RECEIPIENT_ADDRESS_LAT= "receipientAddressLat";
	public static final String RECEIPIENT_ADDRESS_LONG= "receipientAddressLong";
	public static final String RECEIPIENT_COUNTRY= "receipientCountry";
	public static final String RECEIPIENT_EMAIL= "receipientEmail";
	public static final String RECEIPIENT_MOBILE= "receipientMobile";
	public static final String RECEIPIENT_CITY= "receipientCity";
	public static final String RECEIPIENT_PINCODE= "receipientPincode";
	public static final String OFC_FACILITY_ID= "ofcFacilityId";
	public static final String REF_ID= "refId";
	public static final boolean FALSE = false;
	public static final String PICKUP_NAME= "pickUpName";
	public static final String PICKUP_ADDRESS_LINE1= "pickUpAddressLine1";
	public static final String PICKUP_ADDRESS_LINE2= "pickUpAddressLine2";
	public static final String PICKUP_ADDRESS_LINE3= "pickUpAddressLine3";
	public static final String PICKUP_PINCODE= "pickUpPincode";
	public static final String PICKUP_ADDRESS_PINCODE= "pickUpAddressPincode";
	public static final String PICKUP_CITY= "pickUpCity";
	public static final String PICKUP_COUNTRY= "pickUpCountry";
	public static final String PICKUP_ADDRESS_EMAIL= "pickUpAddressEmail";
	public static final String PICKUP_ADDRESS_MOBILE= "pickUpAddressMobile";
	public static final String BOX_DETAILS = "boxDetails";
	public static final String IS_BOOKING_BYPASSED = "isBookingBypassed";
	public static final String IS_BOOKING_INPUT_REQUIRED = "isBookingInputRequired";
	public static final String INPUT_DATA = "inputData";
	public static final String CANCELLED = "Cancelled";
	public static final String IN_PROGRESS = "In Progress";
	public static final String USER = "USER";
	public static final String SYSTEM = "SYSTEM";
	public static final String DB_CONTRACT_NUMBER = "contract_number";
	public static final String DB_CONTACT_NUMBER_1 = "CONTRACT_NUMBER";
	public static final String DB_INVOICE_NUMBERS = "invoiceNumbers";
	public static final String DB_GEM_INVOICE_NO = "gemInvoiceNo";
	public static final String DB_TRACKING_DETAILS = "tracking_details";
	public static final String RECEIPCIENT_CITY= "receipcientCity";
	public static final String RECEIPIENT_STATE= "receipcientState";
	public static final String URL= "URL";

	public static final String QUERY_SELECT_BOOKING = "select_india_post_booking";
	public static final String QUERY_UPDATE_LABEL = "update_india_post_label";
	public static final String QUERY_UPDATE_INDIAPOST_DATA = "update_india_post_data";
	public static final String QUERY_CANCEL_BOOKING = "cancel_india_post_booking";
	public static final String QUERY_SELECT_BOOKING_AUTO_CANCELLATION = "select_india_post_booking_for_auto_cancellation";
	public static final String CONSIGNMENT_TRACKING_DETAILS = "Consignment_Tracking_Details";
	public static final String DT_DETAILS = "dt_Details";
	public static final String DT_RESPONSE = "dt_Response";
	public static final String IP_DATE_TIME_FORMAT = "yyyy/MM/dd HH:mm:ss";
	/* END changes for GEMFMT-1804 - Integration with India Post */ 
	public static final String IRN_GENERATED_FOR_TRANSACTION_CHARGES_NOTIFICATION_ACTION = "EInvoiceTransactionNotification";
	public static final String IRN_GENERATED_FOR_AMC_CHARGES_NOTIFICATION_ACTION = "EInvoiceAMCNotification";
	
	/* START GEMFMT-2049/2167*/
	public static final String QUERY_INSERT_INDIAPOST_TRACKING = "insert_india_post_tracking_data";

	/* START changes for E-Invoice functionality - GEMFMT-2264 */
	public static final String SUCCESS_GSTIN_NA = "Success_GSTIN_NA";
	/* END changes for E-Invoice functionality - GEMFMT-2264 */
	
	//GEMFMT-1985 starts
	public static final String ESIGN_INVOICE_VERIFICATION_SUCCESS = "EsignInvoiceVerified";
	public static final String ESIGN_INVOICE_VERIFICATION_FAILURE = "EsignInvoiceFailed";
	//GEMFMT-1985 ends
	
	/* START changes for E-Invoice functionality - GEMFMT-2301 */
	public static final int INTEGER_ZERO = 0;
	public static final int INTEGER_ONE_HUNDRED = 100;
	
	public static final String BILLING_ADDRESS_STATE = "billingAddressStates";
	/* END changes for E-Invoice functionality - GEMFMT-2301 */
	
	/*START changes for GEMFMT-2279*/
	public static final String SPEC_DATA = "spec_data";
	public static final String ADDON = "addon";
	/*END changes for GEMFMT-2279*/
	public static final String WFACTION_FULFILMENT_IN_PROGRESS = "fullfillmentInProgress";
	public static final String WFSTATUS_WATING_FOR_INVOCING_POST_CANCELLATION = "WaitingForInvoicingPostCancellation";
	public static final String WFACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER_FOR_SERVICE = "cancellationRequestAcceptedBySellerForService";
	public static final String WFACTION_FORCE_CANCELLATION_REQUEST_BY_BUYER_FOR_SERVICE = "forceCancellationRequestByBuyerForService";
	public static final String WFACTION_NON_RESPONSED_CANCELLATION_BY_SYSTEM_FOR_SERVICE = "nonResponsedCancellationRequestBySystemForService";
	public static final String WFACTION_ORDER_PARTIAL_COMPLETED = "OrderPartialCompleted";
	public static final String NAS_FILE_STORE_BASE_PATH = "NAS_FILE_STORE_BASE_PATH";
	public static final String GSTIN = "GSTIN";
	public static final String GSTIN_1 = "Gstin";
	public static final String GSTIN_LOWERCASE = "gstin";
	public static final String IS_COMPOSITION_SCHEME = "isCompositionScheme";
	public static final String IS_UNREGISTERED_SELLER = "isUnregisteredSeller";
	public static final String IS_NORMAL_TAX_PAYER = "isNormalTaxPayer";
	public static final String TURNOVER = "turnover";
	public static final String TURNOVER_AMOUNT = "turnoverAmount";
	public static final String DECLARATION_TYPE = "declarationType";
	public static final String GEM_IMAGE_LOGO_PATH = "gemImageLogoPath";
	public static final String GEM_LOGO_PATH = "GemLogoPath";
	public static final String AKAM_LOGO_PATH = "akamLogoPath";
	public static final String AKAM_LOGO_PATH_1 = "AkamLogoPath";
	public static final String SELLER_LOWERCASE = "seller";
	public static final String BUILDING = "building";
	public static final String FLAT_DOOR_BLOCK = "flatDoorBlock";
	public static final String ROAD_STREET_POST = "roadStreetPost";
	public static final String AREA_LOCALITY = "areaLocality";
	public static final String TOWN_CITY_DISTRICT = "townCityDistrict";
	public static final String STATE = "state";
	public static final String COUNTRY = "country";
	public static final String PINCODE_1 = "pinCode";
	public static final String EMAIL = "email";
	public static final String EMAILID = "emailId";
	public static final String MOBILE = "mobile";
	public static final String MOBILE_NO = "mobileNo";
	public static final String MOBILE_NUMBER = "mobileNumber";
	public static final String BILLING_ADDRESS = "billingAddress";
	public static final String ACCOUNT_NO = "accountNo";
	public static final String IFSC_CODE = "ifscCode";
	public static final String ACCOUNT_DETAILS = "accountDetails";
	public static final String SHIPMENT = "shipment";
	public static final String ORDER = "order";
	public static final String ORDER_NUMBER = "order_number";
	public static final String CONSIGNEE = "consignee";
	public static final String ORDER_DATE = "orderDate";
	public static final String ORDER_DATE_1 = "order_date";
	public static final String ORDER_CREATE_DATE = "order_create_date";
	public static final String INVOICE_DATE = "invoiceDate";
	public static final String DISPATCH_DATE = "dispatchDate";
	public static final String GEM_INVOICE_DATE = "gemInvoiceDate";
	public static final String DISPLAY_LOT_NO = "displayLotNo";
	public static final String PARENT_GEM_INVOICE_NO = "parentGemInvoiceNo";
	public static final String SELLER_REG_MOBILE_NO = "sellerRegMobileNo";
	public static final String FULFILMENT_BASE_URL = "FulfilmentBaseURL";
	public static final String FMT_SELLER_TAX_INVOICE_URL = "FMT_SELLER_TAX_INVOICE_URL";
	public static final String SELLER_TAX_INVOICE_URL = "sellerTaxInvoiceUrl";
	public static final String IS_ICT_VARIANT = "is_ict_variant";
	public static final String DESCRIPTION = "description";
	public static final String SLOT_ID = "slotId";
	public static final String HSN_CODE = "hsnCode";
	public static final String EXPECTED_DELIVERY_DATE = "expectedDeliveryDate";
	public static final String TOTAL_PRICE = "totalPrice";
	public static final String ITEM_CGST = "itemCGST";
	public static final String ITEM_SGST = "itemSGST";
	public static final String ITEM_IGST = "itemIGST";
	public static final String ITEM_UTGST = "itemUTGST";
	public static final String ITEM_SGST_IGST_UTGST = "itemSGST_IGST_UTGST";
	public static final String ITEM_CESS = "itemCESS";
	public static final String ITEM_UOM = "itemUom";
	public static final String GST_UQ_NAME = "gst_uq_name";
	public static final String ITEM_UQC_CODE = "itemUQCCode";
	public static final String TAXABLE_AMOUNT = "taxable_amount";
	public static final String ITEM_TAXABLE_AMOUNT = "itemTaxableAmount";
	public static final String TAX_RATE = "tax_rate";
	public static final String ITEM_TAX_RATE = "itemTaxRate";
	public static final String CESS_RATE = "cess_rate";
	public static final String ITEM_CESS_RATE = "itemCessRate";
	public static final String CESS_IN_QUANTUM = "cess_in_quantum";
	public static final String ITEM_CESS_IN_QUANTUM = "itemCessInQuantum";
	public static final String CESS_AMOUNT = "cess_amount";
	public static final String CESS_PER_QUANTUM = "cess_per_quantum";
	public static final String ITEM_CESS_AMOUNT = "itemCessAmount";
	public static final String ROUNDING_OFF = "rounding_off";
	public static final String ROUNDING_OFF_1 = "roundingOff";
	public static final String SVC_DETAILS = "svc_details";
	public static final String GST_INVOICE_OWNER = "gstInvoiceOwner";
	public static final String INVOICE_TEMPLATE = "invoiceTemplate";
	public static final String ITEM_LIST = "itemList";
	public static final String SAC_CODE = "sac_code";
	public static final String ITEM_SAC_CODE = "itemSACCode";
	public static final String TOTAL_PRICE_VALUE = "totalPrice_value";
	public static final String UNCONDITIONAL_DISCOUNT = "unconditional_discount";
	public static final String PACKING_CHARGES = "packing_charges";
	public static final String EXCISE_DUTY_RATE = "excise_duty_rate";
	public static final String FORWARDING_CHARGES = "forwarding_charges";
	public static final String FREIGHT = "freight";
	public static final String SALES_TAX_RATE = "sales_tax_rate";
	public static final String GST_RATE = "gst_rate";
	public static final String OTHER_CHARGES_I = "other_charges_I";
	public static final String OTHER_CHARGES_II = "other_charges_II";
	public static final String DATE_PATTERN = "dd-MMM-yyyy";
	public static final String DATE_FORMAT_1 = "yyyy-MM-dd";
	public static final String CANCELLATION_DATE = "cancellation_date";
	public static final String REASON = "reason";
	public static final String TIME_LEFT = "time_left";
	public static final String PRODUCT_TITLE = "product_title";
	public static final String PRODUCTS = "products";
	public static final String PRODUCT_NAME_1 = "product_name1";
	public static final String REMAINING_PRODUCT_COUNT_OTHERS = "remaning_product_count_others";
	public static final String OTHERS = " others";
	public static final String FIRST_NAME = "firstName";
	public static final String LAST_NAME = "lastName";
	public static final String REFERENCE_NUMBER = "reference_number";
	public static final String PAYMENT_DATE = "payment_date";
	public static final String AMOUNT_IN_INR = "amount_in_inr";
	public static final String CONSIGNEE_NAME_LOCATION = "consignee_name_location";
	public static final String CHALLAN_NUMBER = "challan_number";
	public static final String AMCFY = "amcFY";
	public static final String FULFILMENT = "fulfilment";
	public static final String FAILED_TO_SEND_NOTIFICATION_SELLER = "Failed to send notification Seller";
	public static final String DP_REFIXATION = "DPRefixation";
	public static final String DP_PERFORMANCE_CUM_EXTENSION = "DPPerformanceCumExtension";
	public static final String BILLING_CYCLE_END_DATE = "billing_cycle_end_date";
	public static final String TOTAL_NO_OF_RECORDS = "totalNoOfRecords";
	public static final String BILLING_START_DATE = "billing_start_date";
	public static final String BILLING_END_DATE = "billing_end_date";
	public static final String SERVICE_PROVIDER_REMARKS = "service_provider_remarks";
	public static final String PERCENTAGE_CESS = "PERCENTAGE_CESS";
	public static final String PERCENTAGE_SGST = "PERCENTAGE_SGST";
	public static final String PERCENTAGE_IGST = "PERCENTAGE_IGST";
	public static final String PERCENTAGE_CHARGE = "PERCENTAGE_CHARGE";
	public static final String TOTAL_TRANSACTION_CHARGE = "TOTAL_TRANSACTION_CHARGE";
	public static final String INFI_AUTH_TOKEN = "INFI_AUTH_TOKEN";
	public static final String AUTH_TOKEN = "auth_token";
	public static final String PAYLOAD = "payload";
	public static final String INSERT_ORDER_NOTIFICATION = "insert_ordernotification";
	public static final String VALUE = "value";
	public static final String CURRENCY = "currency";
	public static final String SERVER_BASE_URL = "serverBaseURL";
	public static final String NUMBER = "number";
	public static final String INVOICED_AT = "invoiced_at";
	public static final String SELLER_INVOICE_NUMBER = "seller_invoice_number";
	public static final String EINVOICE_DATA = "einvoice_data";
	public static final String CONSIGNEE_POST_ID = "consignee_post_id";
	public static final String SHIPMENT_ID = "shipment_id";
	public static final String ACCOUNT_DETAILS_1 = "account_details";
	public static final String BILLING_ADDRESS_1 = "billing_address";
	public static final String VENDOR_GSTIN_STATUS = "vendor_gstin_status";
	public static final String INVOICE = "invoice";
	public static final String FMT_SECRET_KEY = "FMT_SECRET_KEY";
	public static final String INVOICE_TYPE = "invoice_type";
	public static final String GST_UQ_CODE = "gst_uq_code";
	public static final String JMS_EXCEPTION = "JMS Exception in MessageListenerMDB ";
	public static final String IS_CACHED = "isCached";
	public static final String IS_ACTIVE = "isActive";
	public static final String OI_LOG_LEVEL = "oi_log_level";
	public static final String ORDER_ITEM_ID = "order_item_id";
	public static final String CONSIGNEE_ARX_ID = "consignee_arx_id";
	public static final String SLOT_ID_1 = "slot_id";
	public static final String TRANSACTION_CHARGE = "TRANSACTION_CHARGE";
	public static final String TRANSACTION_CGST = "TRANSACTION_CGST";
	public static final String TRANSACTION_SGST = "TRANSACTION_SGST";
	public static final String TRANSACTION_IGST = "TRANSACTION_IGST";
	public static final String BILLING_CYCLE_ID = "billing_cycle_id";
	public static final String WFACTION_WAITING = "waitingToGenerateInvoice";
	public static final String WFACTION_WAITING_1 = "Waiting To Generate Invoice";
	public static final String AGGREGATE_CYCLE_ID = "aggregate_cycle_id";
	public static final String TYPE_OF_ADDRESS = "typeOfAddress";
	public static final String USER_DETAIL_LIST = "userDetailList";
	public static final String EMAIL_ADDRESS = "emailAddress";
	public static final String ADMIN_USER = "adminUser";
	public static final String OPERATION = "operation";
	public static final String ACTION_HISTORY = "actionHistory";
	public static final String NUMBER_HISTORY = "numberHistory";
	public static final String INVOICE_HISTORY = "invoiceHistory";
	public static final String URL_HISTORY = "urlHistory";
	public static final String NOTIFICATION_STATUS = "notificationStatus";
	public static final String INPUT_HISTORY = "inputHistory";
	public static final String NOTIFICATION_TYPE = "notificationType";
	public static final String SHIPMENT_NUMBER = "shipment_number";
	public static final String SHIPMENT_NUMBER_1 = "shipmentNumber";
	public static final String SHIPMENT_NOTIFICATION = "shipmentNotification";
	public static final String ORDER_NOTIFICATION_HISTORY = "orderNotificationHistory";
	public static final String ORDER_NOTIFICATION = "orderNotification";
	public static final String ACTION = "action";
	public static final String INPUT = "input";
	public static final String OUTPUT = "output";
	public static final String COLUMN_VALUE = "column_value";
	public static final String COLUMN_NAME = "column_name";
	public static final String OPERATOR = "operator";
	public static final String SUBSCRIPTION_PAID = "SubscriptionPaid";
	public static final String FETCH = "fetch";
	public static final String ORDER_BILL_NUMBER = "order_bill_number";
	public static final String EPBG_CHALLAN_PAYMENT = "EPBG-Challan-Payment";
	public static final String EPBG_TRANSACTION_STATUS = "epbg_transaction_status";
	public static final String PAN_NUMBER = "pan_number";
	public static final String PAYMNET_ID = "PAYMENT_ID";
	public static final String TRANSACTION_STATUS = "TRANSACTION_STATUS";
	public static final String WF_STAGE = "WFStage";
	public static final String WF_STAGE_1 = "wfStage";
	public static final String WF_STATUS = "WFStatus";
	public static final String WF_STATUS_1 = "wfStatus";
	public static final String WF_PROJECT = "Project";
	public static final String WF_PROJECT_1 = "project";
	public static final String AES_CIPHER = "AES/ECB/PKCS5Padding";
	public static final String UTF8_ENCODING = "UTF-8";
	public static final String USER_ID = "userId";
	public static final String LOG_SHEET_PARAMS = "log_sheet_params";
	public static final String QUANTITY_PARAMS = "quantity_params";
	public static final String DATA_TYPE = "data_type";
	public static final String COLUMN_LIST = "column_list";
	public static final String ORDER_BY_COLUMN = "order_by_column";
	public static final String ORDER_BY = "order_by";
	public static final String START = "start";
	public static final String NO_OF_RECORDS = "no_of_records";
	public static final String CONNECTOR = "connector";
	public static final String NEW_CONTRACT_END_DATE = "new_contract_end_date";
	public static final String INVALID_INPUT = "Invalid input";
	public static final String SERVICE_START_DATE = "service_start_date";
	public static final String INVALID_INPUT_PARAMETER = "Invalid input parameter";
	public static final String WFACTION_REQUEST_FOR_PARTIAL_CLOSURE = "requestForPartialClosureBySeller";
	public static final String WFACTION_REQUEST_FOR_PARTIAL_CLOSURE_BY_SELLER = "requestForPartialClosureBySeller";
	public static final String WFACTION_REQUEST_FOR_PARTIAL_CLOSURE_BY_BUYER = "requestForPartialClosureByBuyer";
	public static final String WFSTATUS_WAITING_FOR_PARTIAL_CLOSURE= "WaitingForPartialClosure";
	public static final String WFACTION_PARTIAL_REQUEST_ACCEPTED_BY_SELLER = "partialRequestAcceptedBySeller";
	public static final String WFACTION_PARTIAL_REQUEST_REJECTED_BY_SELLER = "partialRequestRejectedBySeller";
	public static final String WFSTATUS_WAITING_FOR_SELLER_ACTION = "WaitingForSellerAction";
	
	public static final String WFSTATUS_WAITING_FOR_BUYER_ACTION = "WaitingForBuyerAction";
	public static final	String ORDER_STATUS_WAITING_FOR_PAYMENT_CONFERMATION = "WaitingForPaymentConfirmation";
	
	public static final String ARX_USER_ID = "arx_seller_id";
	
	//GEMMISC-834
	public static final String GEM_TWO_THOUSAND = "2000";
	
	//GEMMISC-2807
	public static final String Status_ALREADY_PENDING = "ALREADY_PENDING";
	public static final String Status_CANCELLATION_ALREADY_ACTIONED ="CANCELLATION_ALREADY_ACTIONED";
	
	private WorkflowConstants() {

	}
}