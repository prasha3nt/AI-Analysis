package com.idal.gem.constants;

public class LiteralConstants {
	public static final String AUTHTOKEN = "authToken";
	public static final String AUTH_TOKEN = "auth_token";
	public static final String ADDITIONAL_DETAILS = "additional_details";
	public static final String START = "start"; 
	public static final String PAGE_SIZE = "pageSize";
	public static final String NO_OF_RECORD = "no_of_records";
	public static final String FILTER = "filter";
	public static final String CONTRACT_NUMBER = "contract_number";
	public static final String BUYER_PARENT_ID = "buyer_parent_id";
	public static final String DSC = "DSC";
	public static final String ESIGN = "eSign";
	public static final String IS_SELLER = "isSeller";
	public static final String REQUESTID = "requestId";
	public static final String IS_ESIGN_DONE = "is_esign_done";
	public static final String RELATIVE_PATH = "relativePath";
	public static final String SIGNATURE_METHOD = "signatureMethod";
	public static final String STATUS = "status";
	public static final String TRANSACTIONID = "transactionId";
	public static final String DOC_TITLE = "docTitle";
	public static final String FILE_NAME = "fileName";
	public static final String WFSTATUS = "wfStatus";
	public static final String WFSTAGE = "wfStage";
	public static final String TRANSACTION_CHARGES = "transaction_charges";
	public static final String SUBSCRIPTION_TYPE = "subscription_type";
	public static final String INVOICE_NUMBER = "invoice_number";
	public static final String TDS_CERTIFICATE_PATH = "tds_certificate_document_path";
	public static final String SUBSCRIPTION_END_DATE = "subscription_end_date";
	public static final String SUBSCRIPTION_START_DATE = "subscription_start_date";
	public static final String SUBSCRIPTION_CATG = "subscription_categories";
	public static final String PAYMENT_ID = "payment_id";
	public static final String ISACTIVE = "isActive";
	public static final String TRANSACTION_CHARGE = "TRANSACTION_CHARGE";
	public static final String OEM_SUBSCRIPTION_ID = "oem_subscription_details_id";
	public static final String TOTAL_TRANSACTION_CHARGE = "TOTAL_TRANSACTION_CHARGE";
	public static final String TRANSACTION_CGST = "TRANSACTION_CGST";
	public static final String TRANSACTION_SGST = "TRANSACTION_SGST";
	public static final String TRANSACTION_IGST = "TRANSACTION_IGST";
	public static final String TRANSACTION_CESS = "TRANSACTION_CESS";
	public static final String TDS_AMOUNT = "TDS_AMOUNT";
	public static final String CONTENT_DISPOSITION = "Content-Disposition";
	public static final String SUBSCRIPTION_AMOUNT = "subscription_amount";
	public static final String PERCENTAGE_CHARGE = "PERCENTAGE_CHARGE";
	public static final String PERCENTAGE_CSGT = "PERCENTAGE_CSGT";
	public static final String PERCENTAGE_SGST = "PERCENTAGE_SGST";
	public static final String PERCENTAGE_IGST = "PERCENTAGE_IGST";
	public static final String PERCENTAGE_CESS = "PERCENTAGE_CESS";
	public static final String PERCENTAGE_TDS = "PERCENTAGE_TDS";
	public static final String FAILURE = "Failure";
	public static final String ERRMSG = "errMsg";
	public static final int ONE = 1;
	public static final String TRANSACTION_ID = "transaction_id";
	public static final String REQUEST_ID = "request_id";
	public static final String SORTBY = "sortBy";
	public static final String TDS_FY = "tds_fy";
	public static final int TWO = 2;
	public static final String CONSIGNEE_ARX_ID = "consignee_arx_id";
	public static final String DATA = "data";	
	public static final String REQUEST_DATE = "REQUEST_DATE";
	public static final String ARX_SELLER_ID = "arx_seller_id";
	public static final String IS_DATA_ALREADY_EXIST = "isDataAlreadyExist";
	public static final String SUCCESS = "Success";
	public static final String RESULT = "result";
	public static final String RECORD_COUNT = "record_count";
	public static final String ORGANIZATION_ID = "organization_id";
	public static final String PAN_NUMBER = "pan_number";
	public static final String IS_ACTIVE = "is_active";
	public static final String MESSAGE = "message";
	public static final String INPROGRESS = "InProgress";
	public static final String CHALLAN_NUMBER = "challan_number";
	public static final String VERIFYORDERPAYMENTTRANSACTIONSTATUS = "VerifyOrderPaymentTransactionStatus";
	public static final String STR_ONE = "1";
	public static final String STR_ZERO = "0";
	/* START changes for GEMFMT-2204 - Utility to resolve corrupt Invoice pdf cases of E-Sign/DSC */
	public static final String INITIATOR = "initiator";
	public static final String MANUAL = "manual";
	/* END changes for GEMFMT-2204 - Utility to resolve corrupt Invoice pdf cases of E-Sign/DSC */
	//esign start
	public static final String ESIGN_CANCEL_ERROR_MSG = "Cancelled by the user";
	public static final String CANCELLED = "Cancelled";
	public static final String ABANDON = "Abandon";
	public static final String PENDING = "Pending";
	public static final String REGENRATED = "Regenerated";
	public static final String THREE = "3";
	public static final String FOUR = "4";
	public static final String  ERRORMESSAGE= "errorMessage";
	//esign end
	public static final String STARTDATE = "startDate";
	public static final String ENDDATE = "endDate";
	public static final String PAYMENT_STATUS= "payment_status";
	//GEMFMT-2432
	public static final String ORDER_NO= "ORDER_NO";
	//GEMFMT-2627
	public static final String NA = "NA";
	public static final String TD_CLOSING_TAG = "</td>";
	public static final String BILLING_QUERY_PARAM = "where billing_cycle_id = ? and is_active = 'Y' ";
	public static final String DATA_MOVEMENT_FAILED = "Fail To move Data To History Table ";
	public static final String TR_CLOSING_TAG = "</tr>";
	public static final String UPDATE_ORDER_PAYMENT_STATUS_EXCEPTION = "Exception while updating order payment transaction status";
	public static final String APRIL_1ST = "-04-01";
	public static final String FAILURE_RESPONSE_PARSE_EXCEPTION = "Exception while parsing the failure response ::";
	public static final String GENERIC_EXCEPTION_IN_ORDER_SERVICE = "Exception in OrderService:fetchStateCode : ";
	public static final String JSON_EXCEPTION_IN_ORDER_SERVICE = "JSONException in OrderService:fetchStateCode : ";
	public static final String JSON_EXCEPTION_IN_SHIPMENT_DISPATCH = "JSONException in ShipmentService shipmentDispatch ";
	public static final String JSON_EXCEPTION = "JSONException : ";
	public static final String ERROR_IN_ROUTING = "Error in rounting ";
	public static final String IS_TRANSACTION_STATUS = "is_transaction_status";
	public static final String ORDER_CREATION_DATE= "order_creation_date";
	public static final String MISSING_OR_INVALID_DATE= "Missing/Invalid date";
	public static final String PAYMENT_DATE= "payment_date";
	public static final String ORDER_PAID_AMOUNT= "order_paid_amount";
	public static final String INVOICE_PAID_AMOUNT= "invoice_paid_amount";
	
	private LiteralConstants() {

	}

}
