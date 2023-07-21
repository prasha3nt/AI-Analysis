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

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.constants.WfActionConstants;
import com.idal.gem.entities.ChallanMaster;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.FileUtility;
import com.idal.gem.tools.QRCodeUtility;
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
public class GenerateEpbgPaymentReceipt implements IWorkflowEvent {

	private static final Logger logger = LogManager.getLogger(GenerateEpbgPaymentReceipt.class);

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		this.generateEpbgPaymentReceipt(pEntity);
	}

	public boolean generateEpbgPaymentReceipt(WFEntity pWfEntity) throws SystemException {
		if (logger.isDebugEnabled())
			logger.debug("Entering in generateEpbgPaymentReceipt : ");

		boolean isPdfGenerated = false;
		try {
			ChallanMaster lChallanMaster = (ChallanMaster) pWfEntity;
			String wfAction = lChallanMaster.getWfAction();
			if (StringUtils.isNotBlank(wfAction) && wfAction.equalsIgnoreCase(WfActionConstants.paymentSuccessful)) {
				String lPaymentId = lChallanMaster.getPaymentId();
				String lPercentageQuery = "select a.challan_number,a.amount,a.cgst,a.sgst,a.igst,a.cess,a.amount_without_tax,a.percentage_charge,a.percentage_cgst,a.percentage_sgst,a.percentage_igst,a.percentage_cess,date_format(a.transaction_date,'%d-%b-%Y') as transaction_date,a.invoice_number,a.seller_address,a.tan_number, sum(b.tds_amount) as tds_amount,c.`ACK_NO`,DATE_FORMAT(c.`ACK_DATE`,'%d-%b-%Y') as ACK_DATE,c.`IRN_NO`,c.`SIGNED_QR_CODE`  from ot_payment_transaction a left join ot_seller_tds_ledger_master b on b.payment_id = a.challan_number LEFT JOIN `transaction_einvoice` c ON c.payment_id = a.payment_id where a.payment_id = ?";
				LMDataAccessObject lAccessObject = new LMDataAccessObject();
				List<String> lQueryParam = new ArrayList<>();
				lQueryParam.add(lPaymentId);
				List<HashMap<String, Object>> lPercentageQueryResult = lAccessObject.fetchValues(lPercentageQuery, lQueryParam);
				String lChallanNumber = lPercentageQueryResult.get(0).get(LiteralConstants.CHALLAN_NUMBER).toString();
				String lGemChallanNumberQuery = "select gem_challan_number from ot_challan_master where challan_number = ?";
				List<String> lGemChallanNumberQueryParam = new ArrayList<>();
				lGemChallanNumberQueryParam.add(lChallanNumber);
				List<HashMap<String, Object>> lGemChallanNumberDataList = lAccessObject
						.fetchValues(lGemChallanNumberQuery, lGemChallanNumberQueryParam);
				String lGemChallanNumber = "";
				if (StringUtils.isNotEmpty(lGemChallanNumberDataList))
					lGemChallanNumber = lGemChallanNumberDataList.get(0).get(LiteralConstants.GEM_CHALLAN_NUMBER).toString();
				
					//e-INVOICE CHANGES
					//transaction e-invoice changes
					 String lIrnNumber = "";
					 String lAckNumber = "";
					 String lAckDate = "";
					 String lQrCode = "";
					 String lIsEinvoiceApplicable = "N";
						JSONObject invoiceTemplateJson = new JSONObject();
					 if(lPercentageQueryResult.get(0).get(LiteralConstants.IRN_NO) !=null) {
					  lIrnNumber = lPercentageQueryResult.get(0).get(LiteralConstants.IRN_NO).toString();
					  lIsEinvoiceApplicable = "Y";
					 }
					 if(lPercentageQueryResult.get(0).get(LiteralConstants.ACK_NO) !=null)
						 lAckNumber = lPercentageQueryResult.get(0).get(LiteralConstants.ACK_NO).toString();
					 if(lPercentageQueryResult.get(0).get(LiteralConstants.ACK_DATE) !=null)
						 lAckDate = lPercentageQueryResult.get(0).get(LiteralConstants.ACK_DATE).toString();
					 if(lPercentageQueryResult.get(0).get(LiteralConstants.SIGNED_QR_CODE) !=null) {
						 lQrCode = lPercentageQueryResult.get(0).get(LiteralConstants.SIGNED_QR_CODE).toString();
						 String lQRCodeFilePathString = null;
							String lPdfstorepath = ConfigReader.getProperty(LiteralConstants.NAS_QR_CODE_STORAGE_PATH);
							String basePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
							int lYear = Calendar.getInstance().get(Calendar.YEAR);
							String lQRCodeFileStoragePath = basePath+lYear+lPdfstorepath;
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
				
				String lTransactionDate = lPercentageQueryResult.get(0).get(LiteralConstants.TRANSACTION_DATE).toString();
				String lGemReceiptNumber = lPercentageQueryResult.get(0).get(LiteralConstants.INVOICE_NUMBER).toString();
				String lStrSellerAddress = lPercentageQueryResult.get(0).get(LiteralConstants.SELLER_ADDRESS).toString();
				SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat(WorkflowConstants.DATE_PATTERN);
				Date lDateTransactionDate = lTransactionDateFormat.parse(lTransactionDate);
				String lInvoiceTemplatePath = ConfigReader.getProperty(LiteralConstants.PAYMENT_CHARGE_INVOICE_TEMPLATE_PATH);
				String lPdfstorepath = ConfigReader.getProperty(LiteralConstants.NAS_PAYMENT_CHARGE_INVOICE_STORAGE_PATH);
				String basePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
				Calendar calendar = new GregorianCalendar();
				calendar.setTime(lDateTransactionDate);
				String year = String.valueOf(calendar.get(Calendar.YEAR));
				String lInvoiceStoragePath = basePath + year + lPdfstorepath;
				lInvoiceStoragePath = lInvoiceStoragePath
						+ StringUtils.getDirectoryStructureByDate(lDateTransactionDate);
				BigDecimal lHundread = new BigDecimal(100);
				BigDecimal lPercentageCharge = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.PERCENTAGE_CHARGE_1).toString()).multiply(lHundread).setScale(2);
				BigDecimal lPercentageCGST = new BigDecimal(lPercentageQueryResult.get(0).get("percentage_cgst").toString()).multiply(lHundread).setScale(2);
				BigDecimal lPercentageSGST = new BigDecimal(lPercentageQueryResult.get(0).get("percentage_sgst").toString()).multiply(lHundread).setScale(2);
				BigDecimal lPercentageIGST = new BigDecimal(lPercentageQueryResult.get(0).get("percentage_igst").toString()).multiply(lHundread).setScale(2);
				BigDecimal lPercentageCESS = new BigDecimal(lPercentageQueryResult.get(0).get("percentage_cess").toString()).multiply(lHundread).setScale(2);
				BigDecimal lTransactionCharge = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.AMOUNT_WITHOUT_TAX).toString());
				BigDecimal lCGST = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.CGST).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lSGST = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.SGST).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lIGST = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.IGST).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lCESS = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.CESS).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lNetTransactionCharge = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.AMOUNT).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lTdsAmount = lPercentageQueryResult.get(0).get(LiteralConstants.TDS_AMOUNT_1) == null ? new BigDecimal(WorkflowConstants.GEM_ZERO): new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.TDS_AMOUNT_1).toString());
				lTdsAmount = lTdsAmount.setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lGrandTotal = lTransactionCharge.add(lCGST).add(lSGST).add(lIGST);

				JSONObject billingAddress = new JSONObject();
				JSONObject lJsonSellerAddress = new JSONObject(lStrSellerAddress);

				StringBuilder address = new StringBuilder();
				String flatDoorBlock = lJsonSellerAddress.optString(WorkflowConstants.FLAT_DOOR_BLOCK, WorkflowConstants.EMPTY_STRING);
				if(org.apache.commons.lang.StringUtils.isNotBlank(flatDoorBlock)) {
					address.append(flatDoorBlock).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
				}
				String building = lJsonSellerAddress.optString(WorkflowConstants.BUILDING, WorkflowConstants.EMPTY_STRING);
				if(org.apache.commons.lang.StringUtils.isNotBlank(building)) {
					address.append(building).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
				}
				String roadStreetPost = lJsonSellerAddress.optString(WorkflowConstants.ROAD_STREET_POST, WorkflowConstants.EMPTY_STRING);
				if(org.apache.commons.lang.StringUtils.isNotBlank(roadStreetPost)) {
					address.append(roadStreetPost).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
				}
				String areaLocality = lJsonSellerAddress.optString(WorkflowConstants.AREA_LOCALITY, WorkflowConstants.EMPTY_STRING);
				if(org.apache.commons.lang.StringUtils.isNotBlank(areaLocality)) {
					address.append(areaLocality).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
				}
				billingAddress.put(LiteralConstants.ADDRESS, address.toString());
				billingAddress.put(LiteralConstants.CITY, lJsonSellerAddress.optString(WorkflowConstants.TOWN_CITY_DISTRICT, " "));
				billingAddress.put(LiteralConstants.ZIP, lJsonSellerAddress.optString(WorkflowConstants.PINCODE_1, " "));
				billingAddress.put(WorkflowConstants.STATE, lJsonSellerAddress.optString(WorkflowConstants.STATE, " "));
				billingAddress.put(WorkflowConstants.COUNTRY, lJsonSellerAddress.optString(WorkflowConstants.COUNTRY, " "));
				billingAddress.put(WorkflowConstants.MOBILE, lJsonSellerAddress.optString(WorkflowConstants.MOBILE_NO, " "));
				billingAddress.put(WorkflowConstants.EMAIL, lJsonSellerAddress.optString(WorkflowConstants.EMAILID, " "));
				billingAddress.put(WorkflowConstants.GSTIN_LOWERCASE, lJsonSellerAddress.optString(WorkflowConstants.GSTIN_LOWERCASE, "-"));
				billingAddress.put(LiteralConstants.NAME, lJsonSellerAddress.optString(LiteralConstants.ORGANIZATION_NAME, lJsonSellerAddress.optString(LiteralConstants.NAME, "-")));

				invoiceTemplateJson.put(WorkflowConstants.GEM_IMAGE_LOGO_PATH, ConfigReader.getProperty(WorkflowConstants.GEM_LOGO_PATH));
				invoiceTemplateJson.put(WorkflowConstants.AKAM_LOGO_PATH, ConfigReader.getProperty(WorkflowConstants.AKAM_LOGO_PATH_1));
				invoiceTemplateJson.put(LiteralConstants.INVOICE_NUMBER_1, lGemReceiptNumber);
				invoiceTemplateJson.put(WorkflowConstants.CONTRACT_NUMBER, "");
				invoiceTemplateJson.put(LiteralConstants.CHALLAN_NUMBER_1, lGemChallanNumber);
				invoiceTemplateJson.put(LiteralConstants.OEM_SUBSCRIPTION_DETAILS_ID, "");
				invoiceTemplateJson.put(LiteralConstants.ORDER_TOTAL_VALUE, lChallanMaster.getChallanAmount().toString());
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
				invoiceTemplateJson.put(LiteralConstants.IS_TDS_APPLICABLE, lTdsAmount.equals(new BigDecimal(WorkflowConstants.GEM_ZERO))? "N" : "Y");
				invoiceTemplateJson.put(LiteralConstants.TDS_AMOUNT_2, lTdsAmount);
				invoiceTemplateJson.put(LiteralConstants.TOTAL_TC, lGrandTotal);
				invoiceTemplateJson.put(LiteralConstants.AMC_FY, DateUtility.getFinancialYearWithoutDate());
				invoiceTemplateJson.put(LiteralConstants.IS_EINVOICE_APPLICABLE, lIsEinvoiceApplicable);
				invoiceTemplateJson.put(LiteralConstants.ACK_NO_1, lAckNumber);
				invoiceTemplateJson.put(LiteralConstants.IRN_NO_1, lIrnNumber);
				invoiceTemplateJson.put(LiteralConstants.ACK_DATE_1, lAckDate);
				invoiceTemplateJson.put(LiteralConstants.GRAND_TOTAL, lGrandTotal);	
				invoiceTemplateJson.put(LiteralConstants.IS_OEM_INVOICE, Boolean.FALSE.toString());
				invoiceTemplateJson.put("tan_number",
						lPercentageQueryResult.get(0).get("tan_number") != null
								? lPercentageQueryResult.get(0).get("tan_number").toString()
								: "");
				Map<String, Object> rootMap = new HashMap<>();
				rootMap.put(WorkflowConstants.INVOICE_TEMPLATE, invoiceTemplateJson);

				String lTemplateContent = FileUtility.applyTemplate(lInvoiceTemplatePath, LiteralConstants.PAYMENT_CHARGES_INVOICE, rootMap);
				isPdfGenerated = FileUtility.generatePDF(lTemplateContent, lInvoiceStoragePath, lPaymentId + ".pdf");
			}
		} catch (Exception e) {
			throw new SystemException("923", e);
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving generateEpbgPaymentReceipt : ");

		return isPdfGenerated;
	}
}
