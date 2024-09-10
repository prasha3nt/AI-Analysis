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
			if (StringUtils.isNotBlank(wfAction) && wfAction.equalsIgnoreCase("paymentSuccessful")) {
				String lPaymentId = lChallanMaster.getPaymentId();
				String lPercentageQuery = "select a.challan_number,a.amount,a.cgst,a.sgst,a.igst,a.cess,a.amount_without_tax,a.percentage_charge,a.percentage_cgst,a.percentage_sgst,a.percentage_igst,a.percentage_cess,date_format(a.transaction_date,'%d-%b-%Y') as transaction_date,a.invoice_number,a.seller_address,a.tan_number, sum(b.tds_amount) as tds_amount,c.`ACK_NO`,DATE_FORMAT(c.`ACK_DATE`,'%d-%b-%Y') as ACK_DATE,c.`IRN_NO`,c.`SIGNED_QR_CODE`  from ot_payment_transaction a left join ot_seller_tds_ledger_master b on b.payment_id = a.challan_number LEFT JOIN `transaction_einvoice` c ON c.payment_id = a.payment_id where a.payment_id = ?";
				LMDataAccessObject lAccessObject = new LMDataAccessObject();
				List<String> lQueryParam = new ArrayList<>();
				lQueryParam.add(lPaymentId);
				List<HashMap<String, Object>> lPercentageQueryResult = lAccessObject.fetchValues(lPercentageQuery,
						lQueryParam);
				String lChallanNumber = lPercentageQueryResult.get(0).get("challan_number").toString();
				String lGemChallanNumberQuery = "select gem_challan_number from ot_challan_master where challan_number = ?";
				List<String> lGemChallanNumberQueryParam = new ArrayList<>();
				lGemChallanNumberQueryParam.add(lChallanNumber);
				List<HashMap<String, Object>> lGemChallanNumberDataList = lAccessObject
						.fetchValues(lGemChallanNumberQuery, lGemChallanNumberQueryParam);
				String lGemChallanNumber = "";
				if (StringUtils.isNotEmpty(lGemChallanNumberDataList))
					lGemChallanNumber = lGemChallanNumberDataList.get(0).get("gem_challan_number").toString();

				// e-INVOICE CHANGES
				// transaction e-invoice changes
				String lIrnNumber = "";
				String lAckNumber = "";
				String lAckDate = "";
				String lQrCode = "";
				String lIsEinvoiceApplicable = "N";
				JSONObject invoiceTemplateJson = new JSONObject();
				if (lPercentageQueryResult.get(0).get("IRN_NO") != null) {
					lIrnNumber = lPercentageQueryResult.get(0).get("IRN_NO").toString();
					lIsEinvoiceApplicable = "Y";
				}
				if (lPercentageQueryResult.get(0).get("ACK_NO") != null)
					lAckNumber = lPercentageQueryResult.get(0).get("ACK_NO").toString();
				if (lPercentageQueryResult.get(0).get("ACK_DATE") != null)
					lAckDate = lPercentageQueryResult.get(0).get("ACK_DATE").toString();
				if (lPercentageQueryResult.get(0).get("SIGNED_QR_CODE") != null) {
					lQrCode = lPercentageQueryResult.get(0).get("SIGNED_QR_CODE").toString();
					String lQRCodeFilePathString = null;
					String lPdfstorepath = ConfigReader.getProperty("NAS_QR_CODE_STORAGE_PATH");
					String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
					/*
					 * Calendar calendar = new GregorianCalendar();
					 * calendar.setTime(pShipment.getInvoiceDate());
					 */
					int lYear = Calendar.getInstance().get(Calendar.YEAR);
					// String year = String.valueOf(calendar.get(Calendar.YEAR));
					String lQRCodeFileStoragePath = basePath + lYear + lPdfstorepath;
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
					QRCodeUtility.createQRImage(lQRCodeFile, lQrCode, 250, lQRCodeFileType);
					// QRCode end
					// add QRCode in invoiceTemplate JSON
					invoiceTemplateJson.put("qrCodePath", lQRCodeFilePathString != null ? lQRCodeFilePathString : "");
				}

				String lTransactionDate = lPercentageQueryResult.get(0).get("transaction_date").toString();
				String lGemReceiptNumber = lPercentageQueryResult.get(0).get("invoice_number").toString();
				String lStrSellerAddress = lPercentageQueryResult.get(0).get("seller_address").toString();
				SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd-MMM-yyyy");
				Date lDateTransactionDate = lTransactionDateFormat.parse(lTransactionDate);
				String lInvoiceTemplatePath = ConfigReader.getProperty("PAYMENT_CHARGE_INVOICE_TEMPLATE_PATH");
				String lPdfstorepath = ConfigReader.getProperty("NAS_PAYMENT_CHARGE_INVOICE_STORAGE_PATH");
				String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
				Calendar calendar = new GregorianCalendar();
				calendar.setTime(lDateTransactionDate);
				String year = String.valueOf(calendar.get(Calendar.YEAR));
				String lInvoiceStoragePath = basePath + year + lPdfstorepath;
				lInvoiceStoragePath = lInvoiceStoragePath
						+ StringUtils.getDirectoryStructureByDate(lDateTransactionDate);
				BigDecimal lHundread = new BigDecimal(100);
				BigDecimal lPercentageCharge = new BigDecimal(
						lPercentageQueryResult.get(0).get("percentage_charge").toString()).multiply(lHundread)
								.setScale(2);
				BigDecimal lPercentageCGST = new BigDecimal(
						lPercentageQueryResult.get(0).get("percentage_cgst").toString()).multiply(lHundread)
								.setScale(2);
				BigDecimal lPercentageSGST = new BigDecimal(
						lPercentageQueryResult.get(0).get("percentage_sgst").toString()).multiply(lHundread)
								.setScale(2);
				BigDecimal lPercentageIGST = new BigDecimal(
						lPercentageQueryResult.get(0).get("percentage_igst").toString()).multiply(lHundread)
								.setScale(2);
				BigDecimal lPercentageCESS = new BigDecimal(
						lPercentageQueryResult.get(0).get("percentage_cess").toString()).multiply(lHundread)
								.setScale(2);
				BigDecimal lTransactionCharge = new BigDecimal(
						lPercentageQueryResult.get(0).get("amount_without_tax").toString());
				BigDecimal lCGST = new BigDecimal(lPercentageQueryResult.get(0).get("cgst").toString()).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lSGST = new BigDecimal(lPercentageQueryResult.get(0).get("sgst").toString()).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lIGST = new BigDecimal(lPercentageQueryResult.get(0).get("igst").toString()).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lCESS = new BigDecimal(lPercentageQueryResult.get(0).get("cess").toString()).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lNetTransactionCharge = new BigDecimal(
						lPercentageQueryResult.get(0).get("amount").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lTdsAmount = lPercentageQueryResult.get(0).get("tds_amount") == null
						? new BigDecimal(WorkflowConstants.GEM_ZERO)
						: new BigDecimal(lPercentageQueryResult.get(0).get("tds_amount").toString());
				lTdsAmount = lTdsAmount.setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lGrandTotal = lTransactionCharge.add(lCGST).add(lSGST).add(lIGST);

				JSONObject billingAddress = new JSONObject();
				JSONObject lJsonSellerAddress = new JSONObject(lStrSellerAddress);

				StringBuilder address = new StringBuilder();
				String flatDoorBlock = lJsonSellerAddress.optString("flatDoorBlock", WorkflowConstants.EMPTY_STRING);
				if (org.apache.commons.lang.StringUtils.isNotBlank(flatDoorBlock)) {
					address.append(flatDoorBlock).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
				}
				String building = lJsonSellerAddress.optString("building", WorkflowConstants.EMPTY_STRING);
				if (org.apache.commons.lang.StringUtils.isNotBlank(building)) {
					address.append(building).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
				}
				String roadStreetPost = lJsonSellerAddress.optString("roadStreetPost", WorkflowConstants.EMPTY_STRING);
				if(org.apache.commons.lang.StringUtils.isNotBlank(roadStreetPost)) {
					address.append(roadStreetPost).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
				}
				String areaLocality = lJsonSellerAddress.optString("areaLocality", WorkflowConstants.EMPTY_STRING);
				if(org.apache.commons.lang.StringUtils.isNotBlank(areaLocality)) {
					address.append(areaLocality).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
				}
				billingAddress.put("address", address.toString());
				billingAddress.put("city", lJsonSellerAddress.optString("townCityDistrict", " "));
				billingAddress.put("zip", lJsonSellerAddress.optString("pinCode", " "));
				billingAddress.put("state", lJsonSellerAddress.optString("state", " "));
				billingAddress.put("country", lJsonSellerAddress.optString("country", " "));
				billingAddress.put("mobile", lJsonSellerAddress.optString("mobileNo", " "));
				billingAddress.put("email", lJsonSellerAddress.optString("emailId", " "));
				billingAddress.put("gstin", lJsonSellerAddress.optString("gstin", "-"));
				billingAddress.put("name",
						lJsonSellerAddress.optString("organizationName", lJsonSellerAddress.optString("name", "-")));

				invoiceTemplateJson.put("gemImageLogoPath", ConfigReader.getProperty("GemLogoPath"));
				invoiceTemplateJson.put("akamLogoPath", ConfigReader.getProperty("AkamLogoPath"));
				invoiceTemplateJson.put("invoiceNumber", lGemReceiptNumber);
				invoiceTemplateJson.put("contractNumber", "");
				invoiceTemplateJson.put("challanNumber", lGemChallanNumber);
				invoiceTemplateJson.put("oemSubscriptionDetailsId", "");
				invoiceTemplateJson.put("orderTotalValue", lChallanMaster.getChallanAmount().toString());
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
				invoiceTemplateJson.put("isTdsApplicable",
						lTdsAmount.equals(new BigDecimal(WorkflowConstants.GEM_ZERO)) ? "N" : "Y");
				invoiceTemplateJson.put("tdsAmount", lTdsAmount);
				invoiceTemplateJson.put("totalTc", lGrandTotal);
				invoiceTemplateJson.put("amc_fy", DateUtility.getFinancialYearWithoutDate());
				invoiceTemplateJson.put("isEinvoiceApplicable", lIsEinvoiceApplicable);
				invoiceTemplateJson.put("ackNo", lAckNumber);
				invoiceTemplateJson.put("irnNo", lIrnNumber);
				invoiceTemplateJson.put("ackDate", lAckDate);
				invoiceTemplateJson.put("grandTotal", lGrandTotal);
				invoiceTemplateJson.put("is_oem_invoice", Boolean.FALSE.toString());
				invoiceTemplateJson.put("tan_number",
						lPercentageQueryResult.get(0).get("tan_number") != null
								? lPercentageQueryResult.get(0).get("tan_number").toString()
								: "");
				Map<String, Object> rootMap = new HashMap<>();
				rootMap.put("invoiceTemplate", invoiceTemplateJson);

				String lTemplateContent = FileUtility.applyTemplate(lInvoiceTemplatePath, "PAYMENT_CHARGES_INVOICE",
						rootMap);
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
			if (StringUtils.isNotBlank(wfAction) && wfAction.equalsIgnoreCase("paymentSuccessful")) {
				String lPaymentId = lChallanMaster.getPaymentId();
				String lPercentageQuery = "select a.challan_number,a.amount,a.cgst,a.sgst,a.igst,a.cess,a.amount_without_tax,a.percentage_charge,a.percentage_cgst,a.percentage_sgst,a.percentage_igst,a.percentage_cess,date_format(a.transaction_date,'%d-%b-%Y') as transaction_date,a.invoice_number,a.seller_address,a.tan_number, sum(b.tds_amount) as tds_amount,c.`ACK_NO`,DATE_FORMAT(c.`ACK_DATE`,'%d-%b-%Y') as ACK_DATE,c.`IRN_NO`,c.`SIGNED_QR_CODE`  from ot_payment_transaction a left join ot_seller_tds_ledger_master b on b.payment_id = a.challan_number LEFT JOIN `transaction_einvoice` c ON c.payment_id = a.payment_id where a.payment_id = ?";
				LMDataAccessObject lAccessObject = new LMDataAccessObject();
				List<String> lQueryParam = new ArrayList<>();
				lQueryParam.add(lPaymentId);
				List<HashMap<String, Object>> lPercentageQueryResult = lAccessObject.fetchValues(lPercentageQuery,
						lQueryParam);
				String lChallanNumber = lPercentageQueryResult.get(0).get("challan_number").toString();
				String lGemChallanNumberQuery = "select gem_challan_number from ot_challan_master where challan_number = ?";
				List<String> lGemChallanNumberQueryParam = new ArrayList<>();
				lGemChallanNumberQueryParam.add(lChallanNumber);
				List<HashMap<String, Object>> lGemChallanNumberDataList = lAccessObject
						.fetchValues(lGemChallanNumberQuery, lGemChallanNumberQueryParam);
				String lGemChallanNumber = "";
				if (StringUtils.isNotEmpty(lGemChallanNumberDataList))
					lGemChallanNumber = lGemChallanNumberDataList.get(0).get("gem_challan_number").toString();

				// e-INVOICE CHANGES
				// transaction e-invoice changes
				String lIrnNumber = "";
				String lAckNumber = "";
				String lAckDate = "";
				String lQrCode = "";
				String lIsEinvoiceApplicable = "N";
				JSONObject invoiceTemplateJson = new JSONObject();
				if (lPercentageQueryResult.get(0).get("IRN_NO") != null) {
					lIrnNumber = lPercentageQueryResult.get(0).get("IRN_NO").toString();
					lIsEinvoiceApplicable = "Y";
				}
				if (lPercentageQueryResult.get(0).get("ACK_NO") != null)
					lAckNumber = lPercentageQueryResult.get(0).get("ACK_NO").toString();
				if (lPercentageQueryResult.get(0).get("ACK_DATE") != null)
					lAckDate = lPercentageQueryResult.get(0).get("ACK_DATE").toString();
				if (lPercentageQueryResult.get(0).get("SIGNED_QR_CODE") != null) {
					lQrCode = lPercentageQueryResult.get(0).get("SIGNED_QR_CODE").toString();
					String lQRCodeFilePathString = null;
					String lPdfstorepath = ConfigReader.getProperty("NAS_QR_CODE_STORAGE_PATH");
					String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
					/*
					 * Calendar calendar = new GregorianCalendar();
					 * calendar.setTime(pShipment.getInvoiceDate());
					 */
					int lYear = Calendar.getInstance().get(Calendar.YEAR);
					// String year = String.valueOf(calendar.get(Calendar.YEAR));
					String lQRCodeFileStoragePath = basePath + lYear + lPdfstorepath;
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
					QRCodeUtility.createQRImage(lQRCodeFile, lQrCode, 250, lQRCodeFileType);
					// QRCode end
					// add QRCode in invoiceTemplate JSON
					invoiceTemplateJson.put("qrCodePath", lQRCodeFilePathString != null ? lQRCodeFilePathString : "");
				}

				String lTransactionDate = lPercentageQueryResult.get(0).get("transaction_date").toString();
				String lGemReceiptNumber = lPercentageQueryResult.get(0).get("invoice_number").toString();
				String lStrSellerAddress = lPercentageQueryResult.get(0).get("seller_address").toString();
				SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd-MMM-yyyy");
				Date lDateTransactionDate = lTransactionDateFormat.parse(lTransactionDate);
				String lInvoiceTemplatePath = ConfigReader.getProperty("PAYMENT_CHARGE_INVOICE_TEMPLATE_PATH");
				String lPdfstorepath = ConfigReader.getProperty("NAS_PAYMENT_CHARGE_INVOICE_STORAGE_PATH");
				String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
				Calendar calendar = new GregorianCalendar();
				calendar.setTime(lDateTransactionDate);
				String year = String.valueOf(calendar.get(Calendar.YEAR));
				String lInvoiceStoragePath = basePath + year + lPdfstorepath;
				lInvoiceStoragePath = lInvoiceStoragePath
						+ StringUtils.getDirectoryStructureByDate(lDateTransactionDate);
				BigDecimal lHundread = new BigDecimal(100);
				BigDecimal lPercentageCharge = new BigDecimal(
						lPercentageQueryResult.get(0).get("percentage_charge").toString()).multiply(lHundread)
								.setScale(2);
				BigDecimal lPercentageCGST = new BigDecimal(
						lPercentageQueryResult.get(0).get("percentage_cgst").toString()).multiply(lHundread)
								.setScale(2);
				BigDecimal lPercentageSGST = new BigDecimal(
						lPercentageQueryResult.get(0).get("percentage_sgst").toString()).multiply(lHundread)
								.setScale(2);
				BigDecimal lPercentageIGST = new BigDecimal(
						lPercentageQueryResult.get(0).get("percentage_igst").toString()).multiply(lHundread)
								.setScale(2);
				BigDecimal lPercentageCESS = new BigDecimal(
						lPercentageQueryResult.get(0).get("percentage_cess").toString()).multiply(lHundread)
								.setScale(2);
				BigDecimal lTransactionCharge = new BigDecimal(
						lPercentageQueryResult.get(0).get("amount_without_tax").toString());
				BigDecimal lCGST = new BigDecimal(lPercentageQueryResult.get(0).get("cgst").toString()).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lSGST = new BigDecimal(lPercentageQueryResult.get(0).get("sgst").toString()).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lIGST = new BigDecimal(lPercentageQueryResult.get(0).get("igst").toString()).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lCESS = new BigDecimal(lPercentageQueryResult.get(0).get("cess").toString()).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lNetTransactionCharge = new BigDecimal(
						lPercentageQueryResult.get(0).get("amount").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lTdsAmount = lPercentageQueryResult.get(0).get("tds_amount") == null
						? new BigDecimal(WorkflowConstants.GEM_ZERO)
						: new BigDecimal(lPercentageQueryResult.get(0).get("tds_amount").toString());
				lTdsAmount = lTdsAmount.setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lGrandTotal = lTransactionCharge.add(lCGST).add(lSGST).add(lIGST);

				JSONObject billingAddress = new JSONObject();
				JSONObject lJsonSellerAddress = new JSONObject(lStrSellerAddress);

				StringBuilder address = new StringBuilder();
				String flatDoorBlock = lJsonSellerAddress.optString("flatDoorBlock", WorkflowConstants.EMPTY_STRING);
				if (org.apache.commons.lang.StringUtils.isNotBlank(flatDoorBlock)) {
					address.append(flatDoorBlock).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
				}
				String building = lJsonSellerAddress.optString("building", WorkflowConstants.EMPTY_STRING);
				if (org.apache.commons.lang.StringUtils.isNotBlank(building)) {
					address.append(building).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
				}
				String roadStreetPost = lJsonSellerAddress.optString("roadStreetPost", WorkflowConstants.EMPTY_STRING);
				if(org.apache.commons.lang.StringUtils.isNotBlank(roadStreetPost)) {
					address.append(roadStreetPost).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
				}
				String areaLocality = lJsonSellerAddress.optString("areaLocality", WorkflowConstants.EMPTY_STRING);
				if(org.apache.commons.lang.StringUtils.isNotBlank(areaLocality)) {
					address.append(areaLocality).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
				}
				billingAddress.put("address", address.toString());
				billingAddress.put("city", lJsonSellerAddress.optString("townCityDistrict", " "));
				billingAddress.put("zip", lJsonSellerAddress.optString("pinCode", " "));
				billingAddress.put("state", lJsonSellerAddress.optString("state", " "));
				billingAddress.put("country", lJsonSellerAddress.optString("country", " "));
				billingAddress.put("mobile", lJsonSellerAddress.optString("mobileNo", " "));
				billingAddress.put("email", lJsonSellerAddress.optString("emailId", " "));
				billingAddress.put("gstin", lJsonSellerAddress.optString("gstin", "-"));
				billingAddress.put("name",
						lJsonSellerAddress.optString("organizationName", lJsonSellerAddress.optString("name", "-")));

				invoiceTemplateJson.put("gemImageLogoPath", ConfigReader.getProperty("GemLogoPath"));
				invoiceTemplateJson.put("akamLogoPath", ConfigReader.getProperty("AkamLogoPath"));
				invoiceTemplateJson.put("invoiceNumber", lGemReceiptNumber);
				invoiceTemplateJson.put("contractNumber", "");
				invoiceTemplateJson.put("challanNumber", lGemChallanNumber);
				invoiceTemplateJson.put("oemSubscriptionDetailsId", "");
				invoiceTemplateJson.put("orderTotalValue", lChallanMaster.getChallanAmount().toString());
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
				invoiceTemplateJson.put("isTdsApplicable",
						lTdsAmount.equals(new BigDecimal(WorkflowConstants.GEM_ZERO)) ? "N" : "Y");
				invoiceTemplateJson.put("tdsAmount", lTdsAmount);
				invoiceTemplateJson.put("totalTc", lGrandTotal);
				invoiceTemplateJson.put("amc_fy", DateUtility.getFinancialYearWithoutDate());
				invoiceTemplateJson.put("isEinvoiceApplicable", lIsEinvoiceApplicable);
				invoiceTemplateJson.put("ackNo", lAckNumber);
				invoiceTemplateJson.put("irnNo", lIrnNumber);
				invoiceTemplateJson.put("ackDate", lAckDate);
				invoiceTemplateJson.put("grandTotal", lGrandTotal);
				invoiceTemplateJson.put("is_oem_invoice", Boolean.FALSE.toString());
				invoiceTemplateJson.put("tan_number",
						lPercentageQueryResult.get(0).get("tan_number") != null
								? lPercentageQueryResult.get(0).get("tan_number").toString()
								: "");
				Map<String, Object> rootMap = new HashMap<>();
				rootMap.put("invoiceTemplate", invoiceTemplateJson);

				String lTemplateContent = FileUtility.applyTemplate(lInvoiceTemplatePath, "PAYMENT_CHARGES_INVOICE",
						rootMap);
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
>>>>>>> preprod.gcc
