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
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.allcolor.yahp.converter.IHtmlToPdfTransformer.CConvertException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.entities.OemSubscriptionDetails;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.FileUtility;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.QRCodeUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class GenerateOemSubscriptionPaymentReceipt implements IWorkflowEvent {

	private static final Logger LOGGER = LogManager.getLogger(GenerateOemSubscriptionPaymentReceipt.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		this.doGeneratePaymentReceipt(pEntity);
	}

	private void doGeneratePaymentReceipt(final WFEntity pWfEntity) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in GenerateOemSubscriptionPaymentReceipt : doGeneratePaymentReceipt : pWfEntity : %s", pWfEntity.toString());
		try {
			final OemSubscriptionDetails lOemSubscriptionDetails = (OemSubscriptionDetails) pWfEntity;
			final String wfAction = lOemSubscriptionDetails.getWfAction();
			if (wfAction != null && "paymentSuccessful".equalsIgnoreCase(wfAction)) {
				final String lPaymentId = lOemSubscriptionDetails.getPaymentId();
				final String lPercentageQuery = QueryHelper.getQueryByName("get_oem_payment_recipt_details");
				final LMDataAccessObject lAccessObject = new LMDataAccessObject();
				final List<HashMap<String, Object>> lQueryResult = lAccessObject.fetchValues(lPercentageQuery, Collections.singletonList(lPaymentId));
				final HashMap<String, Object> lResultRow = lQueryResult.get(0);
				final String lTransactionDate = lResultRow.get("TRANSACTION_DATE").toString();
				final String lGemReceiptNumber = lResultRow.get("INVOICE_NUMBER").toString();
				final SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd-MMM-yyyy");
				final Date lDateTransactionDate = lTransactionDateFormat.parse(lTransactionDate);

				final String lTemplatePath = ConfigReader.getProperty("PAYMENT_CHARGE_INVOICE_TEMPLATE_PATH");				
				final String lPdfstorepath = ConfigReader.getProperty("NAS_PAYMENT_CHARGE_INVOICE_STORAGE_PATH");
				final String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
				final Calendar calendar = new GregorianCalendar();
				calendar.setTime(lDateTransactionDate);
				final String year = String.valueOf(calendar.get(Calendar.YEAR));
				final StringBuilder lInvoiceStorePath = new StringBuilder(basePath);
				lInvoiceStorePath.append(year).append(lPdfstorepath).append(StringUtils.getDirectoryStructureByDate(lDateTransactionDate));

				final BigDecimal lHundread = new BigDecimal(100);
				final BigDecimal lPercentageCharge = new BigDecimal(lResultRow.get("PERCENTAGE_CHARGE").toString()).multiply(lHundread).setScale(2);
				final BigDecimal lPercentageCGST = new BigDecimal(lResultRow.get("PERCENTAGE_CGST").toString()).multiply(lHundread).setScale(2);
				final BigDecimal lPercentageSGST = new BigDecimal(lResultRow.get("PERCENTAGE_SGST").toString()).multiply(lHundread).setScale(2);
				final BigDecimal lPercentageIGST = new BigDecimal(lResultRow.get("PERCENTAGE_IGST").toString()).multiply(lHundread).setScale(2);
				final BigDecimal lPercentageCESS = new BigDecimal(lResultRow.get("PERCENTAGE_CESS").toString()).multiply(lHundread).setScale(2);
				final BigDecimal lTransactionCharge = new BigDecimal(lResultRow.get("AMOUNT_WITHOUT_TAX").toString());
				final BigDecimal lCGST = new BigDecimal(lResultRow.get("CGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				final BigDecimal lSGST = new BigDecimal(lResultRow.get("SGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				final BigDecimal lIGST = new BigDecimal(lResultRow.get("IGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				final BigDecimal lCESS = new BigDecimal(lResultRow.get("CESS").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				final BigDecimal lNetTransactionCharge = new BigDecimal(lResultRow.get("AMOUNT").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				final BigDecimal lTdsAmount = new BigDecimal(lResultRow.get("tds_amount").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lGrandTotal = lTransactionCharge.add(lCGST).add(lSGST).add(lIGST);
				String lTanNumber = lResultRow.get("tan_number") != null ? lResultRow.get("tan_number").toString() : "";
				
				final String lStrSellerAddress = lResultRow.get("SELLER_ADDRESS").toString();
				final JSONObject billingAddress = generateBillingAddressJSON(lStrSellerAddress);
				
				final JSONObject invoiceTemplateJson = new JSONObject();
				
				//e-INVOICE CHANGES
				//transaction e-invoice changes
				 String lIrnNumber = "";
				 String lAckNumber = "";
				 String lAckDate = "";
				 String lQrCode = "";
				 String lIsEinvoiceApplicable = "N";
				 if(lResultRow.get("IRN_NO") !=null) {
				  lIrnNumber = lResultRow.get("IRN_NO").toString();
				  lIsEinvoiceApplicable = "Y";
				 }
				 if(lResultRow.get("ACK_NO") !=null)
					 lAckNumber = lResultRow.get("ACK_NO").toString();
				 if(lResultRow.get("ACK_DATE") !=null)
					 lAckDate = lResultRow.get("ACK_DATE").toString();
				 if(lResultRow.get("SIGNED_QR_CODE") !=null) {
					 lQrCode = lResultRow.get("SIGNED_QR_CODE").toString();
					 String lQRCodeFilePathString = null;
						String lPdfQrstorepath = ConfigReader.getProperty("NAS_QR_CODE_STORAGE_PATH");
						int lYear = Calendar.getInstance().get(Calendar.YEAR);
						String lQRCodeFileStoragePath = basePath+lYear+lPdfQrstorepath;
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
							QRCodeUtility.createQRImage(lQRCodeFile, lQrCode,250, lQRCodeFileType);

					// QRCode end
					// add QRCode in invoiceTemplate JSON
						invoiceTemplateJson.put("qrCodePath", lQRCodeFilePathString != null ? lQRCodeFilePathString : "");
				 }
								
				invoiceTemplateJson.put("gemImageLogoPath", ConfigReader.getProperty("GemLogoPath"));
				invoiceTemplateJson.put("akamLogoPath", ConfigReader.getProperty("AkamLogoPath"));
				invoiceTemplateJson.put("invoiceNumber", lGemReceiptNumber);
				invoiceTemplateJson.put("contractNumber", "");
				invoiceTemplateJson.put("challanNumber", "");
				invoiceTemplateJson.put("oemSubscriptionDetailsId", lOemSubscriptionDetails.getOemSubscriptionDetailsId());
				invoiceTemplateJson.put("orderTotalValue", lOemSubscriptionDetails.getSubscriptionAmount().toString());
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
				invoiceTemplateJson.put("totalAmount", lNetTransactionCharge);
				invoiceTemplateJson.put("isNewPaymentStructure", "N");
				invoiceTemplateJson.put("isTcApplicable", "Y");
				invoiceTemplateJson.put("isAmcApplicable", "N");
				invoiceTemplateJson.put("isTdsApplicable", lTdsAmount.compareTo(BigDecimal.ZERO) == 0 ? "N" : "Y");
				invoiceTemplateJson.put("tdsAmount", lTdsAmount);
				invoiceTemplateJson.put("totalTc", lNetTransactionCharge);
				invoiceTemplateJson.put("amc_fy", DateUtility.getFinancialYearWithoutDate());
				invoiceTemplateJson.put("isEinvoiceApplicable", lIsEinvoiceApplicable);
				invoiceTemplateJson.put("ackNo", lAckNumber);
				invoiceTemplateJson.put("irnNo", lIrnNumber);
				invoiceTemplateJson.put("ackDate", lAckDate);
				invoiceTemplateJson.put("grandTotal", lGrandTotal);
				invoiceTemplateJson.put("is_oem_invoice", Boolean.TRUE.toString());
				invoiceTemplateJson.put("tan_number", lTanNumber);
				
				final Map<String, Object> rootMap = new HashMap<>();
				rootMap.put("invoiceTemplate", invoiceTemplateJson);

				final String lTemplateContent = FileUtility.applyTemplate(lTemplatePath, "PAYMENT_CHARGES_INVOICE", rootMap);
				FileUtility.generatePDF(lTemplateContent, lInvoiceStorePath.toString(), lPaymentId + ".pdf");
			}
		} catch (JSONException | CConvertException | ParseException e) {
			LOGGER.fatal("Exception in GenerateOemSubscriptionPaymentReceipt : doGeneratePaymentReceipt : ", e);
			throw new SystemException("923", e);
		}catch (Exception e) {
			throw new SystemException("923", e);
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving GenerateOemSubscriptionPaymentReceipt : doGeneratePaymentReceipt : pWfEntity : %s", pWfEntity.toString());
	}

	private JSONObject generateBillingAddressJSON(final String pStrSellerAddress) throws JSONException {
		final JSONObject lSellerAddress = new JSONObject(pStrSellerAddress);
		final StringBuilder lAddress = new StringBuilder(100);
		
		String flatDoorBlock = lSellerAddress.optString("flatDoorBlock", WorkflowConstants.EMPTY_STRING);
		if(org.apache.commons.lang.StringUtils.isNotBlank(flatDoorBlock)) {
			lAddress.append(flatDoorBlock).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
		}
		String building = lSellerAddress.optString("building", WorkflowConstants.EMPTY_STRING);
		if(org.apache.commons.lang.StringUtils.isNotBlank(building)) {
			lAddress.append(building).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
		}
		String roadStreetPost = lSellerAddress.optString("roadStreetPost", WorkflowConstants.EMPTY_STRING);
		if(org.apache.commons.lang.StringUtils.isNotBlank(roadStreetPost)) {
			lAddress.append(roadStreetPost).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
		}
		String areaLocality = lSellerAddress.optString("areaLocality", WorkflowConstants.EMPTY_STRING);
		if(org.apache.commons.lang.StringUtils.isNotBlank(areaLocality)) {
			lAddress.append(areaLocality).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
		}
		
		final JSONObject billingAddress = new JSONObject();
		billingAddress.put("address", lAddress.toString());
		billingAddress.put("city", lSellerAddress.optString("townCityDistrict", " "));
		billingAddress.put("zip", lSellerAddress.optString("pinCode", " "));
		billingAddress.put("state", lSellerAddress.optString("state", " "));
		billingAddress.put("country", lSellerAddress.optString("country", " "));
		billingAddress.put("mobile", lSellerAddress.optString("mobileNo", " "));
		billingAddress.put("email", lSellerAddress.optString("emailId", " "));
		billingAddress.put("gstin", lSellerAddress.optString("gstin", "-"));
		billingAddress.put("name", lSellerAddress.optString("name", "-"));
		return billingAddress;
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
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.allcolor.yahp.converter.IHtmlToPdfTransformer.CConvertException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.entities.OemSubscriptionDetails;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.FileUtility;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.QRCodeUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class GenerateOemSubscriptionPaymentReceipt implements IWorkflowEvent {

	private static final Logger LOGGER = LogManager.getLogger(GenerateOemSubscriptionPaymentReceipt.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		this.doGeneratePaymentReceipt(pEntity);
	}

	private void doGeneratePaymentReceipt(final WFEntity pWfEntity) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in GenerateOemSubscriptionPaymentReceipt : doGeneratePaymentReceipt : pWfEntity : %s", pWfEntity.toString());
		try {
			final OemSubscriptionDetails lOemSubscriptionDetails = (OemSubscriptionDetails) pWfEntity;
			final String wfAction = lOemSubscriptionDetails.getWfAction();
			if (wfAction != null && "paymentSuccessful".equalsIgnoreCase(wfAction)) {
				final String lPaymentId = lOemSubscriptionDetails.getPaymentId();
				final String lPercentageQuery = QueryHelper.getQueryByName("get_oem_payment_recipt_details");
				final LMDataAccessObject lAccessObject = new LMDataAccessObject();
				final List<HashMap<String, Object>> lQueryResult = lAccessObject.fetchValues(lPercentageQuery, Collections.singletonList(lPaymentId));
				final HashMap<String, Object> lResultRow = lQueryResult.get(0);
				final String lTransactionDate = lResultRow.get("TRANSACTION_DATE").toString();
				final String lGemReceiptNumber = lResultRow.get("INVOICE_NUMBER").toString();
				final SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd-MMM-yyyy");
				final Date lDateTransactionDate = lTransactionDateFormat.parse(lTransactionDate);

				final String lTemplatePath = ConfigReader.getProperty("PAYMENT_CHARGE_INVOICE_TEMPLATE_PATH");				
				final String lPdfstorepath = ConfigReader.getProperty("NAS_PAYMENT_CHARGE_INVOICE_STORAGE_PATH");
				final String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
				final Calendar calendar = new GregorianCalendar();
				calendar.setTime(lDateTransactionDate);
				final String year = String.valueOf(calendar.get(Calendar.YEAR));
				final StringBuilder lInvoiceStorePath = new StringBuilder(basePath);
				lInvoiceStorePath.append(year).append(lPdfstorepath).append(StringUtils.getDirectoryStructureByDate(lDateTransactionDate));

				final BigDecimal lHundread = new BigDecimal(100);
				final BigDecimal lPercentageCharge = new BigDecimal(lResultRow.get("PERCENTAGE_CHARGE").toString()).multiply(lHundread).setScale(2);
				final BigDecimal lPercentageCGST = new BigDecimal(lResultRow.get("PERCENTAGE_CGST").toString()).multiply(lHundread).setScale(2);
				final BigDecimal lPercentageSGST = new BigDecimal(lResultRow.get("PERCENTAGE_SGST").toString()).multiply(lHundread).setScale(2);
				final BigDecimal lPercentageIGST = new BigDecimal(lResultRow.get("PERCENTAGE_IGST").toString()).multiply(lHundread).setScale(2);
				final BigDecimal lPercentageCESS = new BigDecimal(lResultRow.get("PERCENTAGE_CESS").toString()).multiply(lHundread).setScale(2);
				final BigDecimal lTransactionCharge = new BigDecimal(lResultRow.get("AMOUNT_WITHOUT_TAX").toString());
				final BigDecimal lCGST = new BigDecimal(lResultRow.get("CGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				final BigDecimal lSGST = new BigDecimal(lResultRow.get("SGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				final BigDecimal lIGST = new BigDecimal(lResultRow.get("IGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				final BigDecimal lCESS = new BigDecimal(lResultRow.get("CESS").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				final BigDecimal lNetTransactionCharge = new BigDecimal(lResultRow.get("AMOUNT").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				final BigDecimal lTdsAmount = new BigDecimal(lResultRow.get("tds_amount").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lGrandTotal = lTransactionCharge.add(lCGST).add(lSGST).add(lIGST);
				String lTanNumber = lResultRow.get("tan_number") != null ? lResultRow.get("tan_number").toString() : "";
				
				final String lStrSellerAddress = lResultRow.get("SELLER_ADDRESS").toString();
				final JSONObject billingAddress = generateBillingAddressJSON(lStrSellerAddress);
				
				final JSONObject invoiceTemplateJson = new JSONObject();
				
				//e-INVOICE CHANGES
				//transaction e-invoice changes
				 String lIrnNumber = "";
				 String lAckNumber = "";
				 String lAckDate = "";
				 String lQrCode = "";
				 String lIsEinvoiceApplicable = "N";
				 if(lResultRow.get("IRN_NO") !=null) {
				  lIrnNumber = lResultRow.get("IRN_NO").toString();
				  lIsEinvoiceApplicable = "Y";
				 }
				 if(lResultRow.get("ACK_NO") !=null)
					 lAckNumber = lResultRow.get("ACK_NO").toString();
				 if(lResultRow.get("ACK_DATE") !=null)
					 lAckDate = lResultRow.get("ACK_DATE").toString();
				 if(lResultRow.get("SIGNED_QR_CODE") !=null) {
					 lQrCode = lResultRow.get("SIGNED_QR_CODE").toString();
					 String lQRCodeFilePathString = null;
						String lPdfQrstorepath = ConfigReader.getProperty("NAS_QR_CODE_STORAGE_PATH");
						int lYear = Calendar.getInstance().get(Calendar.YEAR);
						String lQRCodeFileStoragePath = basePath+lYear+lPdfQrstorepath;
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
							QRCodeUtility.createQRImage(lQRCodeFile, lQrCode,250, lQRCodeFileType);

					// QRCode end
					// add QRCode in invoiceTemplate JSON
						invoiceTemplateJson.put("qrCodePath", lQRCodeFilePathString != null ? lQRCodeFilePathString : "");
				 }
								
				invoiceTemplateJson.put("gemImageLogoPath", ConfigReader.getProperty("GemLogoPath"));
				invoiceTemplateJson.put("akamLogoPath", ConfigReader.getProperty("AkamLogoPath"));
				invoiceTemplateJson.put("invoiceNumber", lGemReceiptNumber);
				invoiceTemplateJson.put("contractNumber", "");
				invoiceTemplateJson.put("challanNumber", "");
				invoiceTemplateJson.put("oemSubscriptionDetailsId", lOemSubscriptionDetails.getOemSubscriptionDetailsId());
				invoiceTemplateJson.put("orderTotalValue", lOemSubscriptionDetails.getSubscriptionAmount().toString());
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
				invoiceTemplateJson.put("totalAmount", lNetTransactionCharge);
				invoiceTemplateJson.put("isNewPaymentStructure", "N");
				invoiceTemplateJson.put("isTcApplicable", "Y");
				invoiceTemplateJson.put("isAmcApplicable", "N");
				invoiceTemplateJson.put("isTdsApplicable", lTdsAmount.compareTo(BigDecimal.ZERO) == 0 ? "N" : "Y");
				invoiceTemplateJson.put("tdsAmount", lTdsAmount);
				invoiceTemplateJson.put("totalTc", lNetTransactionCharge);
				invoiceTemplateJson.put("amc_fy", DateUtility.getFinancialYearWithoutDate());
				invoiceTemplateJson.put("isEinvoiceApplicable", lIsEinvoiceApplicable);
				invoiceTemplateJson.put("ackNo", lAckNumber);
				invoiceTemplateJson.put("irnNo", lIrnNumber);
				invoiceTemplateJson.put("ackDate", lAckDate);
				invoiceTemplateJson.put("grandTotal", lGrandTotal);
				invoiceTemplateJson.put("is_oem_invoice", Boolean.TRUE.toString());
				invoiceTemplateJson.put("tan_number", lTanNumber);
				
				final Map<String, Object> rootMap = new HashMap<>();
				rootMap.put("invoiceTemplate", invoiceTemplateJson);

				final String lTemplateContent = FileUtility.applyTemplate(lTemplatePath, "PAYMENT_CHARGES_INVOICE", rootMap);
				FileUtility.generatePDF(lTemplateContent, lInvoiceStorePath.toString(), lPaymentId + ".pdf");
			}
		} catch (JSONException | CConvertException | ParseException e) {
			LOGGER.fatal("Exception in GenerateOemSubscriptionPaymentReceipt : doGeneratePaymentReceipt : ", e);
			throw new SystemException("923", e);
		}catch (Exception e) {
			throw new SystemException("923", e);
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving GenerateOemSubscriptionPaymentReceipt : doGeneratePaymentReceipt : pWfEntity : %s", pWfEntity.toString());
	}

	private JSONObject generateBillingAddressJSON(final String pStrSellerAddress) throws JSONException {
		final JSONObject lSellerAddress = new JSONObject(pStrSellerAddress);
		final StringBuilder lAddress = new StringBuilder(100);
		
		String flatDoorBlock = lSellerAddress.optString("flatDoorBlock", WorkflowConstants.EMPTY_STRING);
		if(org.apache.commons.lang.StringUtils.isNotBlank(flatDoorBlock)) {
			lAddress.append(flatDoorBlock).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
		}
		String building = lSellerAddress.optString("building", WorkflowConstants.EMPTY_STRING);
		if(org.apache.commons.lang.StringUtils.isNotBlank(building)) {
			lAddress.append(building).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
		}
		String roadStreetPost = lSellerAddress.optString("roadStreetPost", WorkflowConstants.EMPTY_STRING);
		if(org.apache.commons.lang.StringUtils.isNotBlank(roadStreetPost)) {
			lAddress.append(roadStreetPost).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
		}
		String areaLocality = lSellerAddress.optString("areaLocality", WorkflowConstants.EMPTY_STRING);
		if(org.apache.commons.lang.StringUtils.isNotBlank(areaLocality)) {
			lAddress.append(areaLocality).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
		}
		
		final JSONObject billingAddress = new JSONObject();
		billingAddress.put("address", lAddress.toString());
		billingAddress.put("city", lSellerAddress.optString("townCityDistrict", " "));
		billingAddress.put("zip", lSellerAddress.optString("pinCode", " "));
		billingAddress.put("state", lSellerAddress.optString("state", " "));
		billingAddress.put("country", lSellerAddress.optString("country", " "));
		billingAddress.put("mobile", lSellerAddress.optString("mobileNo", " "));
		billingAddress.put("email", lSellerAddress.optString("emailId", " "));
		billingAddress.put("gstin", lSellerAddress.optString("gstin", "-"));
		billingAddress.put("name", lSellerAddress.optString("name", "-"));
		return billingAddress;
	}
}
>>>>>>> preprod.gcc
