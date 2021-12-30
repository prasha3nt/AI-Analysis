/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.events;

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

import com.idal.gem.entities.OemSubscriptionDetails;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.FileUtility;
import com.idal.gem.tools.StringUtils;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class GenerateOemSubscriptionPaymentReceipt implements IWorkflowEvent {

	private static final Logger logger = LogManager.getLogger(GenerateOemSubscriptionPaymentReceipt.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		this.doGeneratePaymentReceipt(pEntity);
	}

	private void doGeneratePaymentReceipt(WFEntity pWfEntity) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in GenerateOemSubscriptionPaymentReceipt : doGeneratePaymentReceipt : pWfEntity : " + pWfEntity);
		}

		try {
			OemSubscriptionDetails lOemSubscriptionDetails = (OemSubscriptionDetails) pWfEntity;
			String wfAction = lOemSubscriptionDetails.getWfAction();
			if (wfAction != null && wfAction.equalsIgnoreCase("paymentSuccessful")) {
				String lPaymentId = lOemSubscriptionDetails.getPaymentId();
				StringBuilder lPercentageQuery = new StringBuilder();
				lPercentageQuery.append("select AMOUNT,CGST,SGST,IGST,CESS,AMOUNT_WITHOUT_TAX,PERCENTAGE_CHARGE,");
				lPercentageQuery.append("PERCENTAGE_CGST,PERCENTAGE_SGST,PERCENTAGE_IGST,PERCENTAGE_CESS,");
				lPercentageQuery.append("DATE_FORMAT(TRANSACTION_DATE,'%d-%b-%Y') as TRANSACTION_DATE,INVOICE_NUMBER,SELLER_ADDRESS ");
				lPercentageQuery.append("FROM OEM_PAYMENT_TRANSACTION ");
				lPercentageQuery.append("where PAYMENT_ID = ?");
				LMDataAccessObject lAccessObject = new LMDataAccessObject();
				List<String> lQueryParam = new ArrayList<String>();
				lQueryParam.add(lPaymentId);

				List<HashMap<String, Object>> lPercentageQueryResult = lAccessObject.fetchValues(lPercentageQuery.toString(), lQueryParam);

				String lTransactionDate = lPercentageQueryResult.get(0).get("TRANSACTION_DATE").toString();
				String lGemReceiptNumber = lPercentageQueryResult.get(0).get("INVOICE_NUMBER").toString();
				String lStrSellerAddress = lPercentageQueryResult.get(0).get("SELLER_ADDRESS").toString();
				SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd-MMM-yyyy");
				Date lDateTransactionDate = lTransactionDateFormat.parse(lTransactionDate);

				String lInvoiceTemplatePath = ConfigReader.getProperty("PAYMENT_CHARGE_INVOICE_TEMPLATE_PATH");				
				String lPdfstorepath = ConfigReader.getProperty("NAS_PAYMENT_CHARGE_INVOICE_STORAGE_PATH");
				String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
				Calendar calendar = new GregorianCalendar();
				calendar.setTime(lDateTransactionDate);
				String year = String.valueOf(calendar.get(Calendar.YEAR));
			//	int lYear = Calendar.getInstance().get(Calendar.YEAR);
				String lInvoiceStoragePath = basePath+year+lPdfstorepath;

				lInvoiceStoragePath = lInvoiceStoragePath + StringUtils.getDirectoryStructureByDate(lDateTransactionDate);
				BigDecimal lHundread = new BigDecimal(100);
				BigDecimal lPercentageCharge = new BigDecimal(lPercentageQueryResult.get(0).get("PERCENTAGE_CHARGE").toString()).multiply(lHundread).setScale(2);
				BigDecimal lPercentageCGST = new BigDecimal(lPercentageQueryResult.get(0).get("PERCENTAGE_CGST").toString()).multiply(lHundread).setScale(2);
				BigDecimal lPercentageSGST = new BigDecimal(lPercentageQueryResult.get(0).get("PERCENTAGE_SGST").toString()).multiply(lHundread).setScale(2);
				BigDecimal lPercentageIGST = new BigDecimal(lPercentageQueryResult.get(0).get("PERCENTAGE_IGST").toString()).multiply(lHundread).setScale(2);
				BigDecimal lPercentageCESS = new BigDecimal(lPercentageQueryResult.get(0).get("PERCENTAGE_CESS").toString()).multiply(lHundread).setScale(2);
				BigDecimal lTransactionCharge = new BigDecimal(lPercentageQueryResult.get(0).get("AMOUNT_WITHOUT_TAX").toString());
				BigDecimal lCGST = new BigDecimal(lPercentageQueryResult.get(0).get("CGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lSGST = new BigDecimal(lPercentageQueryResult.get(0).get("SGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lIGST = new BigDecimal(lPercentageQueryResult.get(0).get("IGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lCESS = new BigDecimal(lPercentageQueryResult.get(0).get("CESS").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lNetTransactionCharge = new BigDecimal(lPercentageQueryResult.get(0).get("AMOUNT").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);

				JSONObject invoiceTemplateJson = new JSONObject();
				JSONObject billingAddress = new JSONObject();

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
				billingAddress.put("name", lJsonSellerAddress.optString("name", "-"));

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
				invoiceTemplateJson.put("isTdsApplicable", "N");
				invoiceTemplateJson.put("tdsAmount", "0.00");
				invoiceTemplateJson.put("totalTc", lNetTransactionCharge);
				invoiceTemplateJson.put("amc_fy", DateUtility.getFinancialYearWithoutDate());
				Map<String, Object> rootMap = new HashMap<>();
				rootMap.put("invoiceTemplate", invoiceTemplateJson);

				String lTemplateContent = FileUtility.applyTemplate(lInvoiceTemplatePath, "PAYMENT_CHARGES_INVOICE", rootMap);
				FileUtility.generatePDF(lTemplateContent, lInvoiceStoragePath, lPaymentId + ".pdf");
			}
		} catch (Exception e) {
			logger.fatal("Exception in GenerateOemSubscriptionPaymentReceipt : doGeneratePaymentReceipt : ", e);
			throw new SystemException("923", e);
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving GenerateOemSubscriptionPaymentReceipt : doGeneratePaymentReceipt : pWfEntity : " + pWfEntity);
		}
	}
}
