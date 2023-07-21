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

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.constants.WfActionConstants;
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
			if (wfAction != null && WfActionConstants.paymentSuccessful.equalsIgnoreCase(wfAction)) {
				final String lPaymentId = lOemSubscriptionDetails.getPaymentId();
				final String lPercentageQuery = QueryHelper.getQueryByName("get_oem_payment_recipt_details");
				final LMDataAccessObject lAccessObject = new LMDataAccessObject();
				final List<HashMap<String, Object>> lQueryResult = lAccessObject.fetchValues(lPercentageQuery, Collections.singletonList(lPaymentId));
                final HashMap<String, Object> lResultRow = lQueryResult.get(0);
				final String lTransactionDate = lQueryResult.get(0).get(LiteralConstants.TRANSACTION_DATE_1).toString();
				final String lGemReceiptNumber = lQueryResult.get(0).get(LiteralConstants.INVOICE_NUMBER_2).toString();
				final SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat(WorkflowConstants.DATE_PATTERN);
				final Date lDateTransactionDate = lTransactionDateFormat.parse(lTransactionDate);

				final String lTemplatePath = ConfigReader.getProperty(LiteralConstants.PAYMENT_CHARGE_INVOICE_TEMPLATE_PATH);				
				final String lPdfstorepath = ConfigReader.getProperty(LiteralConstants.NAS_PAYMENT_CHARGE_INVOICE_STORAGE_PATH);
				final String basePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
				final Calendar calendar = new GregorianCalendar();
				calendar.setTime(lDateTransactionDate);
				final String year = String.valueOf(calendar.get(Calendar.YEAR));
				final StringBuilder lInvoiceStorePath = new StringBuilder(basePath);
				lInvoiceStorePath.append(year).append(lPdfstorepath).append(StringUtils.getDirectoryStructureByDate(lDateTransactionDate));

				final BigDecimal lHundread = new BigDecimal(100);
				final BigDecimal lPercentageCharge = new BigDecimal(lQueryResult.get(0).get(LiteralConstants.PERCENTAGE_CHARGE).toString()).multiply(lHundread).setScale(2);
				final BigDecimal lPercentageCGST = new BigDecimal(lQueryResult.get(0).get(LiteralConstants.PERCENTAGE_CGST_1).toString()).multiply(lHundread).setScale(2);
				final BigDecimal lPercentageSGST = new BigDecimal(lQueryResult.get(0).get(LiteralConstants.PERCENTAGE_SGST).toString()).multiply(lHundread).setScale(2);
				final BigDecimal lPercentageIGST = new BigDecimal(lQueryResult.get(0).get(LiteralConstants.PERCENTAGE_IGST).toString()).multiply(lHundread).setScale(2);
				final BigDecimal lPercentageCESS = new BigDecimal(lQueryResult.get(0).get(LiteralConstants.PERCENTAGE_CESS).toString()).multiply(lHundread).setScale(2);
				final BigDecimal lTransactionCharge = new BigDecimal(lQueryResult.get(0).get(LiteralConstants.AMOUNT_WITHOUT_TAX_2).toString());
				final BigDecimal lCGST = new BigDecimal(lQueryResult.get(0).get(LiteralConstants.CGST_1).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				final BigDecimal lSGST = new BigDecimal(lQueryResult.get(0).get(LiteralConstants.SGST_1).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				final BigDecimal lIGST = new BigDecimal(lQueryResult.get(0).get(LiteralConstants.IGST_1).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				final BigDecimal lCESS = new BigDecimal(lQueryResult.get(0).get(LiteralConstants.CESS_1).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				final BigDecimal lNetTransactionCharge = new BigDecimal(lQueryResult.get(0).get(LiteralConstants.AMOUNT_UPPERCASE).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				final BigDecimal lTdsAmount = new BigDecimal(lQueryResult.get(0).get(LiteralConstants.TDS_AMOUNT_1).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lGrandTotal = lTransactionCharge.add(lCGST).add(lSGST).add(lIGST);
                String lTanNumber = lResultRow.get("tan_number") != null ? lResultRow.get("tan_number").toString() : "";
				final String lStrSellerAddress = lQueryResult.get(0).get(LiteralConstants.SELLER_ADDRESS_1).toString();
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
						String lPdfQrstorepath = ConfigReader.getProperty(LiteralConstants.NAS_QR_CODE_STORAGE_PATH);
						int lYear = Calendar.getInstance().get(Calendar.YEAR);
						String lQRCodeFileStoragePath = basePath+lYear+lPdfQrstorepath;
						String lQRCodeFileName = lPaymentId;
						String lQRCodeFileType = LiteralConstants.FILE_TYPE_PNG;
						StringBuilder lQRCodeFilePath = new StringBuilder();
						lQRCodeFilePath.append(lQRCodeFileStoragePath);
						lQRCodeFilePath.append(lYear);
						lQRCodeFilePath.append(File.separator);
						lQRCodeFilePath.append(LiteralConstants.EINVOICE);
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
						invoiceTemplateJson.put(LiteralConstants.QR_CODE_PATH, lQRCodeFilePathString != null ? lQRCodeFilePathString : "");
				 }
								
				invoiceTemplateJson.put(WorkflowConstants.GEM_IMAGE_LOGO_PATH, ConfigReader.getProperty(WorkflowConstants.GEM_LOGO_PATH));
				invoiceTemplateJson.put(WorkflowConstants.AKAM_LOGO_PATH, ConfigReader.getProperty(WorkflowConstants.AKAM_LOGO_PATH_1));
				invoiceTemplateJson.put(LiteralConstants.INVOICE_NUMBER_1, lGemReceiptNumber);
				invoiceTemplateJson.put(WorkflowConstants.CONTRACT_NUMBER, "");
				invoiceTemplateJson.put(LiteralConstants.CHALLAN_NUMBER_1, "");
				invoiceTemplateJson.put(LiteralConstants.OEM_SUBSCRIPTION_DETAILS_ID, lOemSubscriptionDetails.getOemSubscriptionDetailsId());
				invoiceTemplateJson.put(LiteralConstants.ORDER_TOTAL_VALUE, lOemSubscriptionDetails.getSubscriptionAmount().toString());
				invoiceTemplateJson.put(WorkflowConstants.INVOICE_DATE, lTransactionDate);
				invoiceTemplateJson.put(WorkflowConstants.BILLING_ADDRESS, billingAddress);
				invoiceTemplateJson.put(LiteralConstants.AMOUNT_WITHOUT_TAX_1, lTransactionCharge);
				invoiceTemplateJson.put(LiteralConstants.PERCENTAGE_CHARGE_2, lPercentageCharge);
				invoiceTemplateJson.put(LiteralConstants.PERCENTAGE_CGST, lPercentageCGST);
				invoiceTemplateJson.put(LiteralConstants.PERCENTAGE_IGST_1, lPercentageIGST);
				invoiceTemplateJson.put(LiteralConstants.PERCENTAGE_SGST_1, lPercentageSGST);
				invoiceTemplateJson.put(LiteralConstants.PERCENTAGE_CESS_1, lPercentageCESS);
				invoiceTemplateJson.put(LiteralConstants.CGST_1, lCGST);
				invoiceTemplateJson.put(LiteralConstants.IGST_1, lIGST);
				invoiceTemplateJson.put(LiteralConstants.SGST_1, lSGST);
				invoiceTemplateJson.put(LiteralConstants.CESS_1, lCESS);
				invoiceTemplateJson.put(LiteralConstants.TOTAL_AMOUNT, lNetTransactionCharge);
				invoiceTemplateJson.put(LiteralConstants.IS_NEW_PAYMENT_STRUCTURE, "N");
				invoiceTemplateJson.put(LiteralConstants.IS_TC_APPLICABLE, "Y");
				invoiceTemplateJson.put(LiteralConstants.IS_AMC_APPLICABLE, "N");
				invoiceTemplateJson.put(LiteralConstants.IS_TDS_APPLICABLE, lTdsAmount.compareTo(BigDecimal.ZERO) == 0 ? "N" : "Y");
				invoiceTemplateJson.put(LiteralConstants.TDS_AMOUNT_2, lTdsAmount);
				invoiceTemplateJson.put(LiteralConstants.TOTAL_TC, lNetTransactionCharge);
				invoiceTemplateJson.put(LiteralConstants.AMC_FY, DateUtility.getFinancialYearWithoutDate());
				invoiceTemplateJson.put(LiteralConstants.IS_EINVOICE_APPLICABLE, lIsEinvoiceApplicable);
				invoiceTemplateJson.put(LiteralConstants.ACK_NO_1, lAckNumber);
				invoiceTemplateJson.put(LiteralConstants.IRN_NO_1, lIrnNumber);
				invoiceTemplateJson.put(LiteralConstants.ACK_DATE_1, lAckDate);
				invoiceTemplateJson.put(LiteralConstants.GRAND_TOTAL, lGrandTotal);
				invoiceTemplateJson.put(LiteralConstants.IS_OEM_INVOICE, Boolean.TRUE.toString());
				invoiceTemplateJson.put("tan_number", lTanNumber);
				final Map<String, Object> rootMap = new HashMap<>();
				rootMap.put(WorkflowConstants.INVOICE_TEMPLATE, invoiceTemplateJson);

				final String lTemplateContent = FileUtility.applyTemplate(lTemplatePath, LiteralConstants.PAYMENT_CHARGES_INVOICE, rootMap);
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
		
		String flatDoorBlock = lSellerAddress.optString(WorkflowConstants.FLAT_DOOR_BLOCK, WorkflowConstants.EMPTY_STRING);
		if(org.apache.commons.lang.StringUtils.isNotBlank(flatDoorBlock)) {
			lAddress.append(flatDoorBlock).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
		}
		String building = lSellerAddress.optString(WorkflowConstants.BUILDING, WorkflowConstants.EMPTY_STRING);
		if(org.apache.commons.lang.StringUtils.isNotBlank(building)) {
			lAddress.append(building).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
		}
		String roadStreetPost = lSellerAddress.optString(WorkflowConstants.ROAD_STREET_POST, WorkflowConstants.EMPTY_STRING);
		if(org.apache.commons.lang.StringUtils.isNotBlank(roadStreetPost)) {
			lAddress.append(roadStreetPost).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
		}
		String areaLocality = lSellerAddress.optString(WorkflowConstants.AREA_LOCALITY, WorkflowConstants.EMPTY_STRING);
		if(org.apache.commons.lang.StringUtils.isNotBlank(areaLocality)) {
			lAddress.append(areaLocality).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
		}
		
		final JSONObject billingAddress = new JSONObject();
		billingAddress.put(LiteralConstants.ADDRESS, lAddress.toString());
		billingAddress.put(LiteralConstants.CITY, lSellerAddress.optString(WorkflowConstants.TOWN_CITY_DISTRICT, " "));
		billingAddress.put(LiteralConstants.ZIP, lSellerAddress.optString(WorkflowConstants.PINCODE_1, " "));
		billingAddress.put(WorkflowConstants.STATE, lSellerAddress.optString(WorkflowConstants.STATE, " "));
		billingAddress.put(WorkflowConstants.COUNTRY, lSellerAddress.optString(WorkflowConstants.COUNTRY, " "));
		billingAddress.put(WorkflowConstants.MOBILE, lSellerAddress.optString(WorkflowConstants.MOBILE_NO, " "));
		billingAddress.put(WorkflowConstants.EMAIL, lSellerAddress.optString(WorkflowConstants.EMAILID, " "));
		billingAddress.put(WorkflowConstants.GSTIN_LOWERCASE, lSellerAddress.optString(WorkflowConstants.GSTIN_LOWERCASE, "-"));
		billingAddress.put(LiteralConstants.NAME, lSellerAddress.optString(LiteralConstants.NAME, "-"));
		return billingAddress;
	}
}
