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
	public static final String IS_TRANSACTION_STATUS = "is_transaction_status";
	public static final String ORDER_CREATION_DATE= "order_creation_date";
	public static final String MISSING_OR_INVALID_DATE= "Missing/Invalid date";
	public static final String PAYMENT_DATE= "payment_date";
	public static final String ORDER_PAID_AMOUNT= "order_paid_amount";
	public static final String INVOICE_PAID_AMOUNT= "invoice_paid_amount";
	public static final String FINANCIAL_YEAR = "financial_year";
	public static final String CANCELLATION_REASON = "cancellation_reason";
	public static final String INCIDENT_ID = "incident_id";
	public static final String IS_SELLER_REVOKED_BEFORE_BUYER_ACTION = "is_seller_revoked_before_buyer_action";
	public static final String MH_API_URL = "MH_API_URL";
	public static final String MH_INTERFACE_NAME = "interfaceName";
	public static final String MH_INTERFACE_VALUE = "MH_MKP_SELR_PRTIL_ORDR_CLOSR";
	public static final String PAYLOAD = "payload";
	public static final String IS_PARTIAL_CANCELLATION = "is_partial_cancellation";
	public static final String PARTIAL_CANCELLATION_SUCCESS_MSG ="Partial cancellation request received sucessfully";
	public static final String ORDER_CANCELLATION_FAILURE_MSG = "Buyer is not allowed to cancel the order in this stage.";
	public static final String ORDER_CANCELLATION_FAILURE_MSG_1 = "Order already completed or cancelled";
	public static final String ORDER_NOT_FOUND = "Order number not found";
	public static final String REJECTION_REMARK = "rejection_remarks";
	public static final String REJECTED =  "rejected";
	public static final String EPBG_AND_TRANSACTION_CHARGES_IS_NOT_APPLICABLE = "epbgAndTransactionChargesIsNotApplicable";
	public static final String ORDER_CANCELLATIONREQUEST_MSG = "order cancellation request accepted by seller";
	public static final String ORDER_CANCELLATION_REQUEST_NOT_ACCEPTED_MSG = "order cancellation request not accepted by seller";
	public static final String IS_BUYER_REVOKED_BEFORE_SELLER_ACTION = "is_buyer_revoked_before_seller_action";
	public static final String CANCELLATION_REQUEST_REVOKE_MSG ="Cancellation Request Revoke By Buyer";
	public LiteralConstants() {
	    throw new IllegalStateException("LiteralConstants class!!");
	  }

}
