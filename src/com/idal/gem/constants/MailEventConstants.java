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
public class MailEventConstants {
	public static final String AMC_PAYMENT_PENDING_EMAIL_EVENT_ID = "1302";
	public static final String AMC_PAYMENT_SUCCESS_EMAIL_EVENT_ID = "1303";
	public static final String AMC_PAYMENT_FAILURE_EMAIL_EVENT_ID = "1304";
	public static final String CM_ACCOUNT_CREATION_EMAIL_EVENT_ID = "1349";
	public static final String DP_REFIXATION_EMAIL_EVENT_ID = "1370";
	public static final String DP_PERFORMANCE_CUM_EXTENSION_EMAIL_EVENT_ID = "1371";
	public static final String CAB_ORDER_PLACED_EMAIL_EVENT_ID = "1406";
	//GEMFMT-1720 starts
	public static final String BUYER_ACCEPTS_AMENDMENT_DP_REFIXATION_EMAIL_EVENT_ID = "1444";
	public static final String BUYER_REJECTS_AMENDMENT_DP_REFIXATION_EMAIL_EVENT_ID = "1445";
	public static final String BUYER_ACCEPTS_AMENDMENT_DP_PERFORMANCE_CUM_EXTENSION_EMAIL_EVENT_ID = "1446";
	public static final String BUYER_REJECTS_AMENDMENT_DP_PERFORMANCE_CUM_EXTENSION_EMAIL_EVENT_ID = "1447";
	//GEMFMT-1720 ends
	public static final String IRN_GENERATED_FOR_TRANSACTION_CHARGES_EVENT_ID="1464";
	public static final String IRN_GENERATED_FOR_AMC_EVENT_ID="1465";
	//GEMFMT-1985 starts
	public static final String ESIGN_INVOICE_VERIFICATION_SUCCESS_EMAIL_EVENT_ID = "1482";
	public static final String ESIGN_INVOICE_VERIFICATION_FALIURE_EMAIL_EVENT_ID = "1483";
	//GEMFMT-1708
	public static final String UBER_AMC_LIMIT_REACHED_EVENT_ID = "1488";
	public static final String ORDER_LEVEL_SETTELMENT_EVENT_ID = "1532";
	public static final String INVOICE_LEVEL_SETTELMENT_EVENT_ID = "1533";
	
	/* START changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */
	public static final String REMINDER_AUTO_EINVOICE_GENERATED_EVENT_ID = "1562";
	public static final String AUTO_EINVOICE_GENERATED_EVENT_ID = "1563";
	public static final String REMINDER_FOR_PAYMENT_EVENT_ID = "1564";
	public static final String REMINDER_FOR_PAYMENT_EVENT_ID_DAY = "1566";
	/* END changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */
	
	// Start changes for GEMFMT-2861
	public static final String REMINDER_TDS_Upload_Pending_EVENT_ID = "1565";
	// End changes for GEMFMT-2861

	

	
}
