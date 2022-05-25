<<<<<<< HEAD
/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.events;

import java.io.File;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import com.idal.gem.entities.Order;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.FileUtility;
import com.idal.gem.tools.QRCodeUtility;
import com.idal.gem.tools.StringUtils;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class GeneratePaymentReceipt implements IWorkflowEvent {
	private static final Logger logger = LogManager.getLogger(GeneratePaymentReceipt.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in GeneratePaymentReceipt execute :: WFEntity Details :: " + pEntity.getWfAction());
		}
		try {
			Order lOrder = (Order) pEntity;
			String wfAction = lOrder.getWfAction();
			if (wfAction != null && wfAction.equalsIgnoreCase("paymentSuccessful")) {
				String lPaymentId = lOrder.getPaymentId();
				String lPercentageQuery = "select a.*,b.tds_amount,c.`ACK_NO`,c.`ACK_DATE`,c.`IRN_NO`,c.`SIGNED_QR_CODE`  from (select AMOUNT,CGST,SGST,IGST,CESS,AMOUNT_WITHOUT_TAX,PERCENTAGE_CHARGE,PERCENTAGE_CGST,PERCENTAGE_SGST,PERCENTAGE_IGST,PERCENTAGE_CESS,DATE_FORMAT(TRANSACTION_DATE,'%d-%b-%Y') as TRANSACTION_DATE,INVOICE_NUMBER,SELLER_ADDRESS,is_new_payment_structure,is_tc_applicable,is_amc_applicable,is_tds_applicable,tc_details,payment_id FROM ORDER_PAYMENT_TRANSACTION where payment_id= ? )"
						+ " a left join ot_seller_tds_ledger_master b on b.payment_id = a.payment_id LEFT JOIN `transaction_einvoice` c ON c.payment_id = a.payment_id ";
				LMDataAccessObject lAccessObject = new LMDataAccessObject();
				List<String> lQueryParam = new ArrayList<String>();
				lQueryParam.add(lPaymentId);
				List<HashMap<String, Object>> lPercentageQueryResult = lAccessObject.fetchValues(lPercentageQuery,
						lQueryParam);
				String lIsNewPaymentStructure = lPercentageQueryResult.get(0).get("is_new_payment_structure").toString().equalsIgnoreCase("Y") ? "Y" : "N";
				String lIsTcApplicable = lPercentageQueryResult.get(0).get("is_tc_applicable").toString().equalsIgnoreCase("Y") ? "Y" : "N";
				String lIsAmcApplicable = lPercentageQueryResult.get(0).get("is_amc_applicable").toString().equalsIgnoreCase("Y") ? "Y" : "N";
				String lStrTcDetails = lPercentageQueryResult.get(0).get("tc_details").toString();
				String lTransactionDate = lPercentageQueryResult.get(0).get("TRANSACTION_DATE").toString();
				String lGemReceiptNumber = lPercentageQueryResult.get(0).get("INVOICE_NUMBER").toString();
				String lStrSellerAddress = lPercentageQueryResult.get(0).get("SELLER_ADDRESS").toString();
				String lIsTdsApplicable = lPercentageQueryResult.get(0).get("is_tds_applicable") != null
						? lPercentageQueryResult.get(0).get("is_tds_applicable").toString().equalsIgnoreCase("1") ? "Y": "N"
						: "N";
				BigDecimal lTdsAmount = lIsTdsApplicable.equalsIgnoreCase("Y") ? new BigDecimal(lPercentageQueryResult.get(0).get("tds_amount").toString()) : null;
				//transaction e-invoice changes
				 String lIrnNumber = "";
				 String lAckNumber = "";
				 String lAckDate = "";
				 String lQrCode = "";
				 String lIsEinvoiceApplicable = "N";
					JSONObject invoiceTemplateJson = new JSONObject();
				 if(lPercentageQueryResult.get(0).get("IRN_NO") !=null) {
				  lIrnNumber = lPercentageQueryResult.get(0).get("IRN_NO").toString();
				  lIsEinvoiceApplicable = "Y";
				 }
				 if(lPercentageQueryResult.get(0).get("ACK_NO") !=null)
					 lAckNumber = lPercentageQueryResult.get(0).get("ACK_NO").toString();
				 if(lPercentageQueryResult.get(0).get("ACK_DATE") !=null)
					 lAckDate = lPercentageQueryResult.get(0).get("ACK_DATE").toString();
				 if(lPercentageQueryResult.get(0).get("SIGNED_QR_CODE") !=null) {
					 lQrCode = lPercentageQueryResult.get(0).get("SIGNED_QR_CODE").toString();
					 String lQRCodeFilePathString = null;
						StringBuilder lQRCodeText = new StringBuilder();
						lQRCodeText.append(lQrCode);
						String lPdfstorepath = ConfigReader.getProperty("NAS_QR_CODE_STORAGE_PATH");
						String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
					/*
					 * Calendar calendar = new GregorianCalendar();
					 * calendar.setTime(pShipment.getInvoiceDate());
					 */
						int lYear = Calendar.getInstance().get(Calendar.YEAR);
						//String year = String.valueOf(calendar.get(Calendar.YEAR));
						String lQRCodeFileStoragePath = basePath+lYear+lPdfstorepath;
						String lQRCodeFileName = lPaymentId;
						String lQRCodeFileType = "png";
						StringBuilder lQRCodeFilePath = new StringBuilder();
						lQRCodeFilePath.append(lQRCodeFileStoragePath);
						lQRCodeFilePath.append(lYear);
						lQRCodeFilePath.append(File.separator);
						lQRCodeFilePath.append("einvoice");
						lQRCodeFilePath.append(File.separator);						
						lQRCodeFilePath.append(lQRCodeFileName);
						lQRCodeFilePath.append(File.separator);
						File lQRCodeDirPath = new File(lQRCodeFilePath.toString());
						if (!lQRCodeDirPath.exists())
							lQRCodeDirPath.mkdirs();
						lQRCodeFilePath.append(lQRCodeFileName);
						lQRCodeFilePath.append(".");
						lQRCodeFilePath.append(lQRCodeFileType);
						lQRCodeFilePathString = "file:" + File.separator + File.separator + lQRCodeFilePath.toString();
						File lQRCodeFile = new File(lQRCodeFilePath.toString());
						QRCodeUtility.createQRImage(lQRCodeFile, lQRCodeText.toString(), 125, lQRCodeFileType);
					// QRCode end
					// add QRCode in invoiceTemplate JSON
						invoiceTemplateJson.put("qrCodePath", lQRCodeFilePathString != null ? lQRCodeFilePathString : "");
				 }
				 
				SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd-MMM-yyyy");
				Date lDateTransactionDate = lTransactionDateFormat.parse(lTransactionDate);
				Calendar calendar = new GregorianCalendar();
				calendar.setTime(lDateTransactionDate);
				String year = String.valueOf(calendar.get(Calendar.YEAR));
				String month = String.valueOf(calendar.get(Calendar.MONTH) + 1);
				String day = String.valueOf(calendar.get(Calendar.DATE));
				String lInvoiceTemplatePath = ConfigReader.getProperty("PAYMENT_CHARGE_INVOICE_TEMPLATE_PATH");
				String lPdfstorepath = ConfigReader.getProperty("NAS_PAYMENT_CHARGE_INVOICE_STORAGE_PATH");
				String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
			//	int lYear = Calendar.getInstance().get(Calendar.YEAR);
				String lInvoiceStoragePath = basePath+year+lPdfstorepath;				
				lInvoiceStoragePath = lInvoiceStoragePath + year + File.separator + month + File.separator + day
						+ File.separator;
				BigDecimal lHundread = new BigDecimal(100);
				JSONObject lTcDetailsJson = new JSONObject();
				if (StringUtils.isNotBlank(lStrTcDetails) && !lStrTcDetails.equalsIgnoreCase("-1")) {
					lTcDetailsJson = new JSONObject(lStrTcDetails);
				}
				BigDecimal lPercentageCharge = null;
				BigDecimal lPercentageCGST = null;
				BigDecimal lPercentageSGST= null;
				BigDecimal lPercentageIGST = null;
				BigDecimal lPercentageCESS = null;
				BigDecimal lCGST = null;
				BigDecimal lSGST = null;
				BigDecimal lIGST = null;
				BigDecimal lCESS = null;
				BigDecimal lTransactionCharge = null;
				BigDecimal lTotalTransactionCharge = null;
				BigDecimal lNetTransactionCharge = new BigDecimal(lPercentageQueryResult.get(0).get("AMOUNT").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				if (lIsNewPaymentStructure.equalsIgnoreCase("N")) {
					lPercentageCharge = new BigDecimal(lPercentageQueryResult.get(0).get("PERCENTAGE_CHARGE").toString()).multiply(lHundread).setScale(2);
					lPercentageCGST = new BigDecimal(lPercentageQueryResult.get(0).get("PERCENTAGE_CGST").toString()).multiply(lHundread).setScale(2);
					lPercentageSGST= new BigDecimal(lPercentageQueryResult.get(0).get("PERCENTAGE_SGST").toString()).multiply(lHundread).setScale(2);
					lPercentageIGST = new BigDecimal(lPercentageQueryResult.get(0).get("PERCENTAGE_IGST").toString()).multiply(lHundread).setScale(2);
					lPercentageCESS = new BigDecimal(lPercentageQueryResult.get(0).get("PERCENTAGE_CESS").toString()).multiply(lHundread).setScale(2);
					lTransactionCharge = new BigDecimal(lPercentageQueryResult.get(0).get("AMOUNT_WITHOUT_TAX").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lCGST = new BigDecimal(lPercentageQueryResult.get(0).get("CGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lSGST = new BigDecimal(lPercentageQueryResult.get(0).get("SGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lIGST = new BigDecimal(lPercentageQueryResult.get(0).get("IGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lCESS = new BigDecimal(lPercentageQueryResult.get(0).get("CESS").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lTotalTransactionCharge = lNetTransactionCharge;
				} else if (lIsNewPaymentStructure.equalsIgnoreCase("Y")) {
					if (lIsTcApplicable.equalsIgnoreCase("Y")) {
						JSONObject lOrderTcDetailsJson = lTcDetailsJson.getJSONObject("order_transaction_details");
						lPercentageCharge = new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_CHARGE").toString()).multiply(lHundread).setScale(2);
						lPercentageCGST = new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_CSGT").toString()).multiply(lHundread).setScale(2);
						lPercentageSGST= new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_SGST").toString()).multiply(lHundread).setScale(2);
						lPercentageIGST = new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_IGST").toString()).multiply(lHundread).setScale(2);
						lPercentageCESS = new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_CESS").toString()).multiply(lHundread).setScale(2);
						lTransactionCharge = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_CHARGE").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
						lCGST = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_CGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
						lSGST = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_SGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
						lIGST = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_IGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
						lCESS = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_CESS").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
						lTotalTransactionCharge = new BigDecimal(lOrderTcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);	
					}
					if (lIsAmcApplicable.equalsIgnoreCase("Y")) {
						JSONObject lSellerAmcDetailsJson = lTcDetailsJson.getJSONObject("seller_amc_transaction_details");
						JSONObject lSellerAmcTc = new JSONObject();
						lSellerAmcTc.put("percentageCGST", new BigDecimal(lSellerAmcDetailsJson.get("PERCENTAGE_CSGT").toString()).multiply(lHundread).setScale(2));
						lSellerAmcTc.put("percentageSGST", new BigDecimal(lSellerAmcDetailsJson.get("PERCENTAGE_SGST").toString()).multiply(lHundread).setScale(2));
						lSellerAmcTc.put("percentageIGST", new BigDecimal(lSellerAmcDetailsJson.get("PERCENTAGE_IGST").toString()).multiply(lHundread).setScale(2));
						lSellerAmcTc.put("percentageCESS", new BigDecimal(lSellerAmcDetailsJson.get("PERCENTAGE_CESS").toString()).multiply(lHundread).setScale(2));
						lSellerAmcTc.put("CGST", new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_CGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN));
						lSellerAmcTc.put("SGST", new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_SGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN));
						lSellerAmcTc.put("IGST", new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_IGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN));
						lSellerAmcTc.put("CESS", new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_CESS").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN));
						lSellerAmcTc.put("percentageCharge", new BigDecimal(lSellerAmcDetailsJson.get("PERCENTAGE_CHARGE").toString()).multiply(lHundread).setScale(2));
						lSellerAmcTc.put("amountWithoutTax", new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_CHARGE").toString()).setScale(2));
						lSellerAmcTc.put("totalTc", new BigDecimal(lSellerAmcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN));
						invoiceTemplateJson.put("sellerAmcTc", lSellerAmcTc);
					}
				}
				JSONObject billingAddress = new JSONObject();
				if (lStrSellerAddress != null && lStrSellerAddress.equalsIgnoreCase("-1")) {
					billingAddress.put("address", lOrder.getSeller().getAddress());
					billingAddress.put("city", lOrder.getSeller().getCity());
					billingAddress.put("zip", lOrder.getSeller().getZip());
					billingAddress.put("state", lOrder.getSeller().getState());
					billingAddress.put("country", lOrder.getSeller().getCountry());
					billingAddress.put("mobile", lOrder.getSeller().getMobile());
					billingAddress.put("email", lOrder.getSeller().getEmail());
					billingAddress.put("gstin", lOrder.getSeller().getGSTIN());
					billingAddress.put("name", lOrder.getSeller().getOrganizationName());
				} else {
					JSONObject lJsonSellerAddress = new JSONObject(lStrSellerAddress);
					String address = lJsonSellerAddress.optString("flatDoorBlock", " ")
							+ lJsonSellerAddress.optString("building", " ")
							+ lJsonSellerAddress.optString("roadStreetPost", " ")
							+ lJsonSellerAddress.optString("areaLocality", " ");
					billingAddress.put("address", address);
					billingAddress.put("city", lJsonSellerAddress.optString("townCityDistrict", " "));
					billingAddress.put("zip", lJsonSellerAddress.optString("pinCode", " "));
					billingAddress.put("state", lJsonSellerAddress.optString("state", " "));
					billingAddress.put("country", lJsonSellerAddress.optString("country", " "));
					billingAddress.put("mobile", lJsonSellerAddress.optString("mobileNo", " "));
					billingAddress.put("email", lJsonSellerAddress.optString("emailId", " "));
					billingAddress.put("gstin", lJsonSellerAddress.optString("gstin", "-"));
					billingAddress.put("name", lOrder.getSeller().getOrganizationName());
				}

				invoiceTemplateJson.put("isNewPaymentStructure", lIsNewPaymentStructure);
				invoiceTemplateJson.put("isTcApplicable", lIsTcApplicable);
				invoiceTemplateJson.put("isAmcApplicable", lIsAmcApplicable);
				invoiceTemplateJson.put("isTdsApplicable", lIsTdsApplicable);
				invoiceTemplateJson.put("tdsAmount", lTdsAmount);
				invoiceTemplateJson.put("gemImageLogoPath", ConfigReader.getProperty("GemLogoPath"));
				invoiceTemplateJson.put("akamLogoPath", ConfigReader.getProperty("AkamLogoPath"));
				invoiceTemplateJson.put("invoiceNumber", lGemReceiptNumber);
				invoiceTemplateJson.put("contractNumber", lOrder.getContract().getNumber());
				invoiceTemplateJson.put("challanNumber", "");
				invoiceTemplateJson.put("oemSubscriptionDetailsId", "");
				invoiceTemplateJson.put("orderTotalValue", lOrder.getTotal().getValue());
				invoiceTemplateJson.put("invoiceDate", lTransactionDate);
				invoiceTemplateJson.put("billingAddress", billingAddress);
				invoiceTemplateJson.put("amountWithoutTax", lTransactionCharge);
				invoiceTemplateJson.put("percentageCharge", lPercentageCharge);
				invoiceTemplateJson.put("percentageCGST", lPercentageCGST);
				invoiceTemplateJson.put("percentageIGST", lPercentageIGST);
				invoiceTemplateJson.put("percentageSGST", lPercentageSGST);
				invoiceTemplateJson.put("percentageCESS", lPercentageCESS);
				invoiceTemplateJson.put("CGST", lCGST);
				invoiceTemplateJson.put("IGST", lIGST);
				invoiceTemplateJson.put("SGST", lSGST);
				invoiceTemplateJson.put("CESS", lCESS);
				invoiceTemplateJson.put("totalTc", lTotalTransactionCharge);
				invoiceTemplateJson.put("totalAmount", lNetTransactionCharge);
				invoiceTemplateJson.put("amc_fy", DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn()));
				invoiceTemplateJson.put("isEinvoiceApplicable", lIsEinvoiceApplicable);
				invoiceTemplateJson.put("ackNo", lAckNumber);
				invoiceTemplateJson.put("irnNo", lIrnNumber);
				invoiceTemplateJson.put("ackDate", lAckDate);
				if (logger.isDebugEnabled())
					logger.debug("invoiceTemplateJson : " + invoiceTemplateJson.toString());
				Map<String, Object> rootMap = new HashMap<>();
				rootMap.put("invoiceTemplate", invoiceTemplateJson);

				String lTemplateContent = FileUtility.applyTemplate(lInvoiceTemplatePath, "PAYMENT_CHARGES_INVOICE",
						rootMap);
				FileUtility.generatePDF(lTemplateContent, lInvoiceStoragePath, lPaymentId + ".pdf");
			}
		} catch (Exception e) {
			throw new SystemException("923", e);
		}
	}
}
=======
/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.events;

import java.io.File;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import com.idal.gem.entities.Order;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.FileUtility;
import com.idal.gem.tools.QRCodeUtility;
import com.idal.gem.tools.StringUtils;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class GeneratePaymentReceipt implements IWorkflowEvent {
	private static final Logger logger = LogManager.getLogger(GeneratePaymentReceipt.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in GeneratePaymentReceipt execute :: WFEntity Details :: " + pEntity.getWfAction());
		}
		try {
			Order lOrder = (Order) pEntity;
			String wfAction = lOrder.getWfAction();
			if (wfAction != null && wfAction.equalsIgnoreCase("paymentSuccessful")) {
				String lPaymentId = lOrder.getPaymentId();
				String lPercentageQuery = "select a.*,b.tds_amount,c.`ACK_NO`,DATE_FORMAT(c.`ACK_DATE`,'%d-%b-%Y') as ACK_DATE,c.`IRN_NO`,c.`SIGNED_QR_CODE`  from (select AMOUNT,CGST,SGST,IGST,CESS,AMOUNT_WITHOUT_TAX,PERCENTAGE_CHARGE,PERCENTAGE_CGST,PERCENTAGE_SGST,PERCENTAGE_IGST,PERCENTAGE_CESS,DATE_FORMAT(TRANSACTION_DATE,'%d-%b-%Y') as TRANSACTION_DATE,INVOICE_NUMBER,SELLER_ADDRESS,is_new_payment_structure,is_tc_applicable,is_amc_applicable,is_tds_applicable,tc_details,payment_id FROM ORDER_PAYMENT_TRANSACTION where payment_id= ? )"
						+ " a left join ot_seller_tds_ledger_master b on b.payment_id = a.payment_id LEFT JOIN `transaction_einvoice` c ON c.payment_id = a.payment_id ";
				LMDataAccessObject lAccessObject = new LMDataAccessObject();
				List<String> lQueryParam = new ArrayList<String>();
				lQueryParam.add(lPaymentId);
				List<HashMap<String, Object>> lPercentageQueryResult = lAccessObject.fetchValues(lPercentageQuery,
						lQueryParam);
				String lIsNewPaymentStructure = lPercentageQueryResult.get(0).get("is_new_payment_structure").toString().equalsIgnoreCase("Y") ? "Y" : "N";
				String lIsTcApplicable = lPercentageQueryResult.get(0).get("is_tc_applicable").toString().equalsIgnoreCase("Y") ? "Y" : "N";
				String lIsAmcApplicable = lPercentageQueryResult.get(0).get("is_amc_applicable").toString().equalsIgnoreCase("Y") ? "Y" : "N";
				String lStrTcDetails = lPercentageQueryResult.get(0).get("tc_details").toString();
				String lTransactionDate = lPercentageQueryResult.get(0).get("TRANSACTION_DATE").toString();
				String lGemReceiptNumber = lPercentageQueryResult.get(0).get("INVOICE_NUMBER").toString();
				String lStrSellerAddress = lPercentageQueryResult.get(0).get("SELLER_ADDRESS").toString();
				String lIsTdsApplicable = lPercentageQueryResult.get(0).get("is_tds_applicable") != null
						? lPercentageQueryResult.get(0).get("is_tds_applicable").toString().equalsIgnoreCase("1") ? "Y": "N"
						: "N";
				BigDecimal lTdsAmount = lIsTdsApplicable.equalsIgnoreCase("Y") ? new BigDecimal(lPercentageQueryResult.get(0).get("tds_amount").toString()) : null;
				//transaction e-invoice changes
				 String lIrnNumber = "";
				 String lAckNumber = "";
				 String lAckDate = "";
				 String lQrCode = "";
				 String lIsEinvoiceApplicable = "N";
					JSONObject invoiceTemplateJson = new JSONObject();
				 if(lPercentageQueryResult.get(0).get("IRN_NO") !=null) {
				  lIrnNumber = lPercentageQueryResult.get(0).get("IRN_NO").toString();
				  lIsEinvoiceApplicable = "Y";
				 }
				 if(lPercentageQueryResult.get(0).get("ACK_NO") !=null)
					 lAckNumber = lPercentageQueryResult.get(0).get("ACK_NO").toString();
				 if(lPercentageQueryResult.get(0).get("ACK_DATE") !=null)
					 lAckDate = lPercentageQueryResult.get(0).get("ACK_DATE").toString();
				 if(lPercentageQueryResult.get(0).get("SIGNED_QR_CODE") !=null) {
					 lQrCode = lPercentageQueryResult.get(0).get("SIGNED_QR_CODE").toString();
					 String lQRCodeFilePathString = null;
						StringBuilder lQRCodeText = new StringBuilder();
						lQRCodeText.append(lQrCode);
						String lPdfstorepath = ConfigReader.getProperty("NAS_QR_CODE_STORAGE_PATH");
						String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
					/*
					 * Calendar calendar = new GregorianCalendar();
					 * calendar.setTime(pShipment.getInvoiceDate());
					 */
						int lYear = Calendar.getInstance().get(Calendar.YEAR);
						//String year = String.valueOf(calendar.get(Calendar.YEAR));
						String lQRCodeFileStoragePath = basePath+lYear+lPdfstorepath;
						String lQRCodeFileName = lPaymentId;
						String lQRCodeFileType = "png";
						StringBuilder lQRCodeFilePath = new StringBuilder();
						lQRCodeFilePath.append(lQRCodeFileStoragePath);
						lQRCodeFilePath.append(lYear);
						lQRCodeFilePath.append(File.separator);
						lQRCodeFilePath.append("einvoice");
						lQRCodeFilePath.append(File.separator);						
						lQRCodeFilePath.append(lQRCodeFileName);
						lQRCodeFilePath.append(File.separator);
						File lQRCodeDirPath = new File(lQRCodeFilePath.toString());
						if (!lQRCodeDirPath.exists())
							lQRCodeDirPath.mkdirs();
						lQRCodeFilePath.append(lQRCodeFileName);
						lQRCodeFilePath.append(".");
						lQRCodeFilePath.append(lQRCodeFileType);
						lQRCodeFilePathString = "file:" + File.separator + File.separator + lQRCodeFilePath.toString();
						File lQRCodeFile = new File(lQRCodeFilePath.toString());
						QRCodeUtility.createQRImage(lQRCodeFile, lQRCodeText.toString(), 125, lQRCodeFileType);
					// QRCode end
					// add QRCode in invoiceTemplate JSON
						invoiceTemplateJson.put("qrCodePath", lQRCodeFilePathString != null ? lQRCodeFilePathString : "");
				 }
				 
				SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd-MMM-yyyy");
				Date lDateTransactionDate = lTransactionDateFormat.parse(lTransactionDate);
				Calendar calendar = new GregorianCalendar();
				calendar.setTime(lDateTransactionDate);
				String year = String.valueOf(calendar.get(Calendar.YEAR));
				String month = String.valueOf(calendar.get(Calendar.MONTH) + 1);
				String day = String.valueOf(calendar.get(Calendar.DATE));
				String lInvoiceTemplatePath = ConfigReader.getProperty("PAYMENT_CHARGE_INVOICE_TEMPLATE_PATH");
				String lPdfstorepath = ConfigReader.getProperty("NAS_PAYMENT_CHARGE_INVOICE_STORAGE_PATH");
				String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
			//	int lYear = Calendar.getInstance().get(Calendar.YEAR);
				String lInvoiceStoragePath = basePath+year+lPdfstorepath;				
				lInvoiceStoragePath = lInvoiceStoragePath + year + File.separator + month + File.separator + day
						+ File.separator;
				BigDecimal lHundread = new BigDecimal(100);
				JSONObject lTcDetailsJson = new JSONObject();
				if (StringUtils.isNotBlank(lStrTcDetails) && !lStrTcDetails.equalsIgnoreCase("-1")) {
					lTcDetailsJson = new JSONObject(lStrTcDetails);
				}
				BigDecimal lPercentageCharge = null;
				BigDecimal lPercentageCGST = null;
				BigDecimal lPercentageSGST= null;
				BigDecimal lPercentageIGST = null;
				BigDecimal lPercentageCESS = null;
				BigDecimal lCGST = null;
				BigDecimal lSGST = null;
				BigDecimal lIGST = null;
				BigDecimal lCESS = null;
				BigDecimal lTransactionCharge = null;
				BigDecimal lTotalTransactionCharge = null;
				BigDecimal lNetTransactionCharge = new BigDecimal(lPercentageQueryResult.get(0).get("AMOUNT").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				if (lIsNewPaymentStructure.equalsIgnoreCase("N")) {
					lPercentageCharge = new BigDecimal(lPercentageQueryResult.get(0).get("PERCENTAGE_CHARGE").toString()).multiply(lHundread).setScale(2);
					lPercentageCGST = new BigDecimal(lPercentageQueryResult.get(0).get("PERCENTAGE_CGST").toString()).multiply(lHundread).setScale(2);
					lPercentageSGST= new BigDecimal(lPercentageQueryResult.get(0).get("PERCENTAGE_SGST").toString()).multiply(lHundread).setScale(2);
					lPercentageIGST = new BigDecimal(lPercentageQueryResult.get(0).get("PERCENTAGE_IGST").toString()).multiply(lHundread).setScale(2);
					lPercentageCESS = new BigDecimal(lPercentageQueryResult.get(0).get("PERCENTAGE_CESS").toString()).multiply(lHundread).setScale(2);
					lTransactionCharge = new BigDecimal(lPercentageQueryResult.get(0).get("AMOUNT_WITHOUT_TAX").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lCGST = new BigDecimal(lPercentageQueryResult.get(0).get("CGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lSGST = new BigDecimal(lPercentageQueryResult.get(0).get("SGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lIGST = new BigDecimal(lPercentageQueryResult.get(0).get("IGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lCESS = new BigDecimal(lPercentageQueryResult.get(0).get("CESS").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lTotalTransactionCharge = lNetTransactionCharge;
				} else if (lIsNewPaymentStructure.equalsIgnoreCase("Y")) {
					if (lIsTcApplicable.equalsIgnoreCase("Y")) {
						JSONObject lOrderTcDetailsJson = lTcDetailsJson.getJSONObject("order_transaction_details");
						lPercentageCharge = new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_CHARGE").toString()).multiply(lHundread).setScale(2);
						lPercentageCGST = new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_CSGT").toString()).multiply(lHundread).setScale(2);
						lPercentageSGST= new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_SGST").toString()).multiply(lHundread).setScale(2);
						lPercentageIGST = new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_IGST").toString()).multiply(lHundread).setScale(2);
						lPercentageCESS = new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_CESS").toString()).multiply(lHundread).setScale(2);
						lTransactionCharge = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_CHARGE").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
						lCGST = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_CGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
						lSGST = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_SGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
						lIGST = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_IGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
						lCESS = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_CESS").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
						lTotalTransactionCharge = new BigDecimal(lOrderTcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);	
					}
					if (lIsAmcApplicable.equalsIgnoreCase("Y")) {
						JSONObject lSellerAmcDetailsJson = lTcDetailsJson.getJSONObject("seller_amc_transaction_details");
						JSONObject lSellerAmcTc = new JSONObject();
						lSellerAmcTc.put("percentageCGST", new BigDecimal(lSellerAmcDetailsJson.get("PERCENTAGE_CSGT").toString()).multiply(lHundread).setScale(2));
						lSellerAmcTc.put("percentageSGST", new BigDecimal(lSellerAmcDetailsJson.get("PERCENTAGE_SGST").toString()).multiply(lHundread).setScale(2));
						lSellerAmcTc.put("percentageIGST", new BigDecimal(lSellerAmcDetailsJson.get("PERCENTAGE_IGST").toString()).multiply(lHundread).setScale(2));
						lSellerAmcTc.put("percentageCESS", new BigDecimal(lSellerAmcDetailsJson.get("PERCENTAGE_CESS").toString()).multiply(lHundread).setScale(2));
						lSellerAmcTc.put("CGST", new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_CGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN));
						lSellerAmcTc.put("SGST", new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_SGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN));
						lSellerAmcTc.put("IGST", new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_IGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN));
						lSellerAmcTc.put("CESS", new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_CESS").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN));
						lSellerAmcTc.put("percentageCharge", new BigDecimal(lSellerAmcDetailsJson.get("PERCENTAGE_CHARGE").toString()).multiply(lHundread).setScale(2));
						lSellerAmcTc.put("amountWithoutTax", new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_CHARGE").toString()).setScale(2));
						lSellerAmcTc.put("totalTc", new BigDecimal(lSellerAmcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN));
						invoiceTemplateJson.put("sellerAmcTc", lSellerAmcTc);
					}
				}
				JSONObject billingAddress = new JSONObject();
				if (lStrSellerAddress != null && lStrSellerAddress.equalsIgnoreCase("-1")) {
					billingAddress.put("address", lOrder.getSeller().getAddress());
					billingAddress.put("city", lOrder.getSeller().getCity());
					billingAddress.put("zip", lOrder.getSeller().getZip());
					billingAddress.put("state", lOrder.getSeller().getState());
					billingAddress.put("country", lOrder.getSeller().getCountry());
					billingAddress.put("mobile", lOrder.getSeller().getMobile());
					billingAddress.put("email", lOrder.getSeller().getEmail());
					billingAddress.put("gstin", lOrder.getSeller().getGSTIN());
					billingAddress.put("name", lOrder.getSeller().getOrganizationName());
				} else {
					JSONObject lJsonSellerAddress = new JSONObject(lStrSellerAddress);
					String address = lJsonSellerAddress.optString("flatDoorBlock", " ")
							+ lJsonSellerAddress.optString("building", " ")
							+ lJsonSellerAddress.optString("roadStreetPost", " ")
							+ lJsonSellerAddress.optString("areaLocality", " ");
					billingAddress.put("address", address);
					billingAddress.put("city", lJsonSellerAddress.optString("townCityDistrict", " "));
					billingAddress.put("zip", lJsonSellerAddress.optString("pinCode", " "));
					billingAddress.put("state", lJsonSellerAddress.optString("state", " "));
					billingAddress.put("country", lJsonSellerAddress.optString("country", " "));
					billingAddress.put("mobile", lJsonSellerAddress.optString("mobileNo", " "));
					billingAddress.put("email", lJsonSellerAddress.optString("emailId", " "));
					billingAddress.put("gstin", lJsonSellerAddress.optString("gstin", "-"));
					billingAddress.put("name", lOrder.getSeller().getOrganizationName());
				}

				invoiceTemplateJson.put("isNewPaymentStructure", lIsNewPaymentStructure);
				invoiceTemplateJson.put("isTcApplicable", lIsTcApplicable);
				invoiceTemplateJson.put("isAmcApplicable", lIsAmcApplicable);
				invoiceTemplateJson.put("isTdsApplicable", lIsTdsApplicable);
				invoiceTemplateJson.put("tdsAmount", lTdsAmount);
				invoiceTemplateJson.put("gemImageLogoPath", ConfigReader.getProperty("GemLogoPath"));
				invoiceTemplateJson.put("akamLogoPath", ConfigReader.getProperty("AkamLogoPath"));
				invoiceTemplateJson.put("invoiceNumber", lGemReceiptNumber);
				invoiceTemplateJson.put("contractNumber", lOrder.getContract().getNumber());
				invoiceTemplateJson.put("challanNumber", "");
				invoiceTemplateJson.put("oemSubscriptionDetailsId", "");
				invoiceTemplateJson.put("orderTotalValue", lOrder.getTotal().getValue());
				invoiceTemplateJson.put("invoiceDate", lTransactionDate);
				invoiceTemplateJson.put("billingAddress", billingAddress);
				invoiceTemplateJson.put("amountWithoutTax", lTransactionCharge);
				invoiceTemplateJson.put("percentageCharge", lPercentageCharge);
				invoiceTemplateJson.put("percentageCGST", lPercentageCGST);
				invoiceTemplateJson.put("percentageIGST", lPercentageIGST);
				invoiceTemplateJson.put("percentageSGST", lPercentageSGST);
				invoiceTemplateJson.put("percentageCESS", lPercentageCESS);
				invoiceTemplateJson.put("CGST", lCGST);
				invoiceTemplateJson.put("IGST", lIGST);
				invoiceTemplateJson.put("SGST", lSGST);
				invoiceTemplateJson.put("CESS", lCESS);
				invoiceTemplateJson.put("totalTc", lTotalTransactionCharge);
				invoiceTemplateJson.put("totalAmount", lNetTransactionCharge);
				invoiceTemplateJson.put("amc_fy", DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn()));
				invoiceTemplateJson.put("isEinvoiceApplicable", lIsEinvoiceApplicable);
				invoiceTemplateJson.put("ackNo", lAckNumber);
				invoiceTemplateJson.put("irnNo", lIrnNumber);
				invoiceTemplateJson.put("ackDate", lAckDate);
				if (logger.isDebugEnabled())
					logger.debug("invoiceTemplateJson : " + invoiceTemplateJson.toString());
				Map<String, Object> rootMap = new HashMap<>();
				rootMap.put("invoiceTemplate", invoiceTemplateJson);

				String lTemplateContent = FileUtility.applyTemplate(lInvoiceTemplatePath, "PAYMENT_CHARGES_INVOICE",
						rootMap);
				FileUtility.generatePDF(lTemplateContent, lInvoiceStoragePath, lPaymentId + ".pdf");
			}
		} catch (Exception e) {
			throw new SystemException("923", e);
		}
	}
}
>>>>>>> branch 'sit.gcc' of https://openforge.gov.in/plugins/git/gem/gem-fulfillment-api.git
