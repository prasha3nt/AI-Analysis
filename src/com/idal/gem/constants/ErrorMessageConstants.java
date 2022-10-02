package com.idal.gem.constants;

public class ErrorMessageConstants {
	public static final String DATA_NOT_FOUND_MSG = "No Data Found!!!";
	public static final String COPY_FILE_ERR_MSG = "Error While copying file";
	public static final String INVALID_AUTH_TOKEN_MSG = "Invalid auth_token";	
	public static final String INVALID_REQUEST = "Invalid Request";
	public static final String ESIGN_TRANSACTION_PENDING = "Transaction will be completed once your E-Mudhra registration is successful. Please check the E-Mudhra portal for further assistance.";
	public static final String ESIGN_CANCEL_BY_USER = "cancel by user";
	public static final String DSC_SESSION_OUT = "Dear User, DSC of your document(s) failed. Kindly retry after some time.";
	
	private ErrorMessageConstants() {
	    throw new IllegalStateException("ErrorMessageConstants class!!");
	  }
}
