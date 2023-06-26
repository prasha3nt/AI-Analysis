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
import com.idal.gem.entities.Order;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.FileUtility;
import com.idal.gem.tools.LoggerUtility;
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
public class GeneratePaymentReceipt implements IWorkflowEvent {
	private static final Logger LOGGER = LogManager.getLogger(GeneratePaymentReceipt.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER,"Entering in GeneratePaymentReceipt execute :: WFEntity Details :: %s", pEntity.getWfAction());
		try {
			Order lOrder = (Order) pEntity;
			String wfAction = lOrder.getWfAction();
			if (wfAction != null && wfAction.equalsIgnoreCase(WfActionConstants.paymentSuccessful)) {
				String lPaymentId = lOrder.getPaymentId();
				String lPercentageQuery = "select a.*,b.tds_amount,c.`ACK_NO`,DATE_FORMAT(c.`ACK_DATE`,'%d-%b-%Y') as ACK_DATE,c.`IRN_NO`,c.`SIGNED_QR_CODE`  from (select AMOUNT,CGST,SGST,IGST,CESS,AMOUNT_WITHOUT_TAX,PERCENTAGE_CHARGE,PERCENTAGE_CGST,PERCENTAGE_SGST,PERCENTAGE_IGST,PERCENTAGE_CESS,DATE_FORMAT(TRANSACTION_DATE,'%d-%b-%Y') as TRANSACTION_DATE,INVOICE_NUMBER,SELLER_ADDRESS,is_new_payment_structure,is_tc_applicable,is_amc_applicable,is_tds_applicable,tc_details,payment_id FROM ORDER_PAYMENT_TRANSACTION where payment_id= ? )"
						+ " a left join ot_seller_tds_ledger_master b on b.payment_id = a.payment_id LEFT JOIN `transaction_einvoice` c ON c.payment_id = a.payment_id ";
				LMDataAccessObject lAccessObject = new LMDataAccessObject();
				List<String> lQueryParam = new ArrayList<String>();
				lQueryParam.add(lPaymentId);
				List<HashMap<String, Object>> lPercentageQueryResult = lAccessObject.fetchValues(lPercentageQuery,
						lQueryParam);
				String lIsNewPaymentStructure = lPercentageQueryResult.get(0).get(LiteralConstants.IS_NEW_PAYMENT_STRUCTURE_1).toString().equalsIgnoreCase("Y") ? "Y" : "N";
				String lIsTcApplicable = lPercentageQueryResult.get(0).get(LiteralConstants.IS_TC_APPLICABLE_1).toString().equalsIgnoreCase("Y") ? "Y" : "N";
				String lIsAmcApplicable = lPercentageQueryResult.get(0).get(LiteralConstants.IS_AMC_APPLICABLE_1).toString().equalsIgnoreCase("Y") ? "Y" : "N";
				String lStrTcDetails = lPercentageQueryResult.get(0).get(LiteralConstants.TC_DETAILS).toString();
				String lTransactionDate = lPercentageQueryResult.get(0).get(LiteralConstants.TRANSACTION_DATE_1).toString();
				String lGemReceiptNumber = lPercentageQueryResult.get(0).get(LiteralConstants.INVOICE_NUMBER_2).toString();
				String lStrSellerAddress = lPercentageQueryResult.get(0).get(LiteralConstants.SELLER_ADDRESS_1).toString();
				String lIsTdsApplicable = lPercentageQueryResult.get(0).get(LiteralConstants.IS_TDS_APPLICABLE_1) != null
						? lPercentageQueryResult.get(0).get(LiteralConstants.IS_TDS_APPLICABLE_1).toString().equalsIgnoreCase("1") ? "Y": "N"
						: "N";
				BigDecimal lTdsAmount = lIsTdsApplicable.equalsIgnoreCase("Y") ? new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.TDS_AMOUNT_1).toString()) : null;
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
						StringBuilder lQRCodeText = new StringBuilder();
						lQRCodeText.append(lQrCode);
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
						QRCodeUtility.createQRImage(lQRCodeFile, lQRCodeText.toString(),250, lQRCodeFileType);
					// QRCode end
					// add QRCode in invoiceTemplate JSON
						invoiceTemplateJson.put(LiteralConstants.QR_CODE_PATH, lQRCodeFilePathString != null ? lQRCodeFilePathString : "");
				 }
				 
				SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat(WorkflowConstants.DATE_PATTERN);
				Date lDateTransactionDate = lTransactionDateFormat.parse(lTransactionDate);
				Calendar calendar = new GregorianCalendar();
				calendar.setTime(lDateTransactionDate);
				String year = String.valueOf(calendar.get(Calendar.YEAR));
				String month = String.valueOf(calendar.get(Calendar.MONTH) + 1);
				String day = String.valueOf(calendar.get(Calendar.DATE));
				String lInvoiceTemplatePath = ConfigReader.getProperty(LiteralConstants.PAYMENT_CHARGE_INVOICE_TEMPLATE_PATH);
				String lPdfstorepath = ConfigReader.getProperty(LiteralConstants.NAS_PAYMENT_CHARGE_INVOICE_STORAGE_PATH);
				String basePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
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
				BigDecimal lGrandTotal = new BigDecimal("0.00");
				BigDecimal lNetTransactionCharge = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.AMOUNT_UPPERCASE).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				if (lIsNewPaymentStructure.equalsIgnoreCase("N")) {
					lPercentageCharge = new BigDecimal(lPercentageQueryResult.get(0).get(WorkflowConstants.PERCENTAGE_CHARGE).toString()).multiply(lHundread).setScale(2);
					lPercentageCGST = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.PERCENTAGE_CGST_1).toString()).multiply(lHundread).setScale(2);
					lPercentageSGST= new BigDecimal(lPercentageQueryResult.get(0).get(WorkflowConstants.PERCENTAGE_SGST).toString()).multiply(lHundread).setScale(2);
					lPercentageIGST = new BigDecimal(lPercentageQueryResult.get(0).get(WorkflowConstants.PERCENTAGE_IGST).toString()).multiply(lHundread).setScale(2);
					lPercentageCESS = new BigDecimal(lPercentageQueryResult.get(0).get(WorkflowConstants.PERCENTAGE_CESS).toString()).multiply(lHundread).setScale(2);
					lTransactionCharge = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.AMOUNT_WITHOUT_TAX_2).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lCGST = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.CGST_1).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lSGST = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.SGST_1).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lIGST = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.IGST_1).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lCESS = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.CESS_1).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lTotalTransactionCharge = lNetTransactionCharge;
				} else if (lIsNewPaymentStructure.equalsIgnoreCase("Y")) {
					if (lIsTcApplicable.equalsIgnoreCase("Y")) {
						JSONObject lOrderTcDetailsJson = lTcDetailsJson.getJSONObject(LiteralConstants.ORDER_TRANSACTION_DETAILS);
						lPercentageCharge = new BigDecimal(lOrderTcDetailsJson.get(WorkflowConstants.PERCENTAGE_CHARGE).toString()).multiply(lHundread).setScale(2);
						lPercentageCGST = new BigDecimal(lOrderTcDetailsJson.get(LiteralConstants.PERCENTAGE_CSGT).toString()).multiply(lHundread).setScale(2);
						lPercentageSGST= new BigDecimal(lOrderTcDetailsJson.get(WorkflowConstants.PERCENTAGE_SGST).toString()).multiply(lHundread).setScale(2);
						lPercentageIGST = new BigDecimal(lOrderTcDetailsJson.get(WorkflowConstants.PERCENTAGE_IGST).toString()).multiply(lHundread).setScale(2);
						lPercentageCESS = new BigDecimal(lOrderTcDetailsJson.get(WorkflowConstants.PERCENTAGE_CESS).toString()).multiply(lHundread).setScale(2);
						lTransactionCharge = new BigDecimal(lOrderTcDetailsJson.get(LiteralConstants.TRANSACTION_CHARGE).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
						lCGST = new BigDecimal(lOrderTcDetailsJson.get(LiteralConstants.TRANSACTION_CGST).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
						lSGST = new BigDecimal(lOrderTcDetailsJson.get(LiteralConstants.TRANSACTION_SGST).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
						lIGST = new BigDecimal(lOrderTcDetailsJson.get(LiteralConstants.TRANSACTION_IGST).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
						lCESS = new BigDecimal(lOrderTcDetailsJson.get(LiteralConstants.TRANSACTION_CESS).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
						if (lIsAmcApplicable.equalsIgnoreCase("Y")) {
							lTotalTransactionCharge = new BigDecimal(
									lOrderTcDetailsJson.get(WorkflowConstants.TOTAL_TRANSACTION_CHARGE).toString()).setScale(2,BigDecimal.ROUND_HALF_EVEN);
							}
						else {
							if(lOrderTcDetailsJson.has(LiteralConstants.TDS_AMOUNT))
								lTotalTransactionCharge = new BigDecimal(
									lOrderTcDetailsJson.get(WorkflowConstants.TOTAL_TRANSACTION_CHARGE).toString()).add(new BigDecimal(lOrderTcDetailsJson.get(LiteralConstants.TDS_AMOUNT).toString())).setScale(2,
											BigDecimal.ROUND_HALF_EVEN);
							else
								lTotalTransactionCharge = new BigDecimal(
										lOrderTcDetailsJson.get(WorkflowConstants.TOTAL_TRANSACTION_CHARGE).toString()).setScale(2,BigDecimal.ROUND_HALF_EVEN);
						}
						lGrandTotal = lTotalTransactionCharge;
					}
					
					if (lIsAmcApplicable.equalsIgnoreCase("Y")) {
						JSONObject lSellerAmcDetailsJson = lTcDetailsJson.getJSONObject(LiteralConstants.SELLER_AMC_TRANSACTION_DETAILS);
						JSONObject lSellerAmcTc = new JSONObject();
						lSellerAmcTc.put(LiteralConstants.PERCENTAGE_CGST, new BigDecimal(lSellerAmcDetailsJson.get(LiteralConstants.PERCENTAGE_CSGT).toString()).multiply(lHundread).setScale(2));
						lSellerAmcTc.put(LiteralConstants.PERCENTAGE_SGST_1, new BigDecimal(lSellerAmcDetailsJson.get(WorkflowConstants.PERCENTAGE_SGST).toString()).multiply(lHundread).setScale(2));
						lSellerAmcTc.put(LiteralConstants.PERCENTAGE_IGST_1, new BigDecimal(lSellerAmcDetailsJson.get(WorkflowConstants.PERCENTAGE_IGST).toString()).multiply(lHundread).setScale(2));
						lSellerAmcTc.put(LiteralConstants.PERCENTAGE_CESS_1, new BigDecimal(lSellerAmcDetailsJson.get(WorkflowConstants.PERCENTAGE_CESS).toString()).multiply(lHundread).setScale(2));
						lSellerAmcTc.put(LiteralConstants.CGST_1, new BigDecimal(lSellerAmcDetailsJson.get(LiteralConstants.TRANSACTION_CGST).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN));
						lSellerAmcTc.put(LiteralConstants.SGST_1, new BigDecimal(lSellerAmcDetailsJson.get(LiteralConstants.TRANSACTION_SGST).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN));
						lSellerAmcTc.put(LiteralConstants.IGST_1, new BigDecimal(lSellerAmcDetailsJson.get(LiteralConstants.TRANSACTION_IGST).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN));
						lSellerAmcTc.put(LiteralConstants.CESS_1, new BigDecimal(lSellerAmcDetailsJson.get(LiteralConstants.TRANSACTION_CESS).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN));
						lSellerAmcTc.put(LiteralConstants.PERCENTAGE_CHARGE_2, new BigDecimal(lSellerAmcDetailsJson.get(WorkflowConstants.PERCENTAGE_CHARGE).toString()).multiply(lHundread).setScale(2));
						lSellerAmcTc.put(LiteralConstants.AMOUNT_WITHOUT_TAX_1, new BigDecimal(lSellerAmcDetailsJson.get(LiteralConstants.TRANSACTION_CHARGE).toString()).setScale(2));
						lSellerAmcTc.put(LiteralConstants.TOTAL_TC, new BigDecimal(lSellerAmcDetailsJson.get(WorkflowConstants.TOTAL_TRANSACTION_CHARGE).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN));
						invoiceTemplateJson.put("sellerAmcTc", lSellerAmcTc);
						lGrandTotal = lGrandTotal.add(new BigDecimal(lSellerAmcDetailsJson.get(WorkflowConstants.TOTAL_TRANSACTION_CHARGE).toString())
								.setScale(2, BigDecimal.ROUND_HALF_EVEN));
					}
				}
				JSONObject billingAddress = new JSONObject();
				if (lStrSellerAddress != null && lStrSellerAddress.equalsIgnoreCase("-1")) {
					billingAddress.put(LiteralConstants.ADDRESS, lOrder.getSeller().getAddress());
					billingAddress.put(LiteralConstants.CITY, lOrder.getSeller().getCity());
					billingAddress.put(LiteralConstants.ZIP, lOrder.getSeller().getZip());
					billingAddress.put(WorkflowConstants.STATE, lOrder.getSeller().getState());
					billingAddress.put(WorkflowConstants.COUNTRY, lOrder.getSeller().getCountry());
					billingAddress.put(WorkflowConstants.MOBILE, lOrder.getSeller().getMobile());
					billingAddress.put(WorkflowConstants.EMAIL, lOrder.getSeller().getEmail());
					billingAddress.put(WorkflowConstants.GSTIN_LOWERCASE, lOrder.getSeller().getGSTIN());
					billingAddress.put(LiteralConstants.NAME, lOrder.getSeller().getOrganizationName());
				} else {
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
					billingAddress.put(LiteralConstants.ADDRESS, address);
					billingAddress.put(LiteralConstants.CITY, lJsonSellerAddress.optString(WorkflowConstants.TOWN_CITY_DISTRICT, " "));
					billingAddress.put(LiteralConstants.ZIP, lJsonSellerAddress.optString(WorkflowConstants.PINCODE_1, " "));
					billingAddress.put(WorkflowConstants.STATE, lJsonSellerAddress.optString(WorkflowConstants.STATE, " "));
					billingAddress.put(WorkflowConstants.COUNTRY, lJsonSellerAddress.optString(WorkflowConstants.COUNTRY, " "));
					billingAddress.put(WorkflowConstants.MOBILE, lJsonSellerAddress.optString(WorkflowConstants.MOBILE_NO, " "));
					billingAddress.put(WorkflowConstants.EMAIL, lJsonSellerAddress.optString(WorkflowConstants.EMAILID, " "));
					billingAddress.put(WorkflowConstants.GSTIN_LOWERCASE, lJsonSellerAddress.optString(WorkflowConstants.GSTIN_LOWERCASE, "-"));
					billingAddress.put(LiteralConstants.NAME, lOrder.getSeller().getOrganizationName());
				}

				invoiceTemplateJson.put(LiteralConstants.IS_NEW_PAYMENT_STRUCTURE, lIsNewPaymentStructure);
				invoiceTemplateJson.put(LiteralConstants.IS_TC_APPLICABLE, lIsTcApplicable);
				invoiceTemplateJson.put(LiteralConstants.IS_AMC_APPLICABLE, lIsAmcApplicable);
				invoiceTemplateJson.put(LiteralConstants.IS_TDS_APPLICABLE, lIsTdsApplicable);
				invoiceTemplateJson.put(LiteralConstants.TDS_AMOUNT_2, lTdsAmount);
				invoiceTemplateJson.put(WorkflowConstants.GEM_IMAGE_LOGO_PATH, ConfigReader.getProperty(WorkflowConstants.GEM_LOGO_PATH));
				invoiceTemplateJson.put(WorkflowConstants.AKAM_LOGO_PATH, ConfigReader.getProperty(WorkflowConstants.AKAM_LOGO_PATH_1));
				invoiceTemplateJson.put(LiteralConstants.INVOICE_NUMBER_1, lGemReceiptNumber);
				invoiceTemplateJson.put(WorkflowConstants.CONTRACT_NUMBER, lOrder.getContract().getNumber());
				invoiceTemplateJson.put(LiteralConstants.CHALLAN_NUMBER_1, "");
				invoiceTemplateJson.put(LiteralConstants.OEM_SUBSCRIPTION_DETAILS_ID, "");
				invoiceTemplateJson.put(LiteralConstants.ORDER_TOTAL_VALUE, lOrder.getTotal().getValue());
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
				invoiceTemplateJson.put(LiteralConstants.TOTAL_TC, lTotalTransactionCharge);
				invoiceTemplateJson.put(LiteralConstants.TOTAL_AMOUNT, lNetTransactionCharge);
				invoiceTemplateJson.put(LiteralConstants.AMC_FY, DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn()));
				invoiceTemplateJson.put(LiteralConstants.IS_EINVOICE_APPLICABLE, lIsEinvoiceApplicable);
				invoiceTemplateJson.put(LiteralConstants.ACK_NO_1, lAckNumber);
				invoiceTemplateJson.put(LiteralConstants.IRN_NO_1, lIrnNumber);
				invoiceTemplateJson.put(LiteralConstants.ACK_DATE_1, lAckDate);
				invoiceTemplateJson.put(LiteralConstants.GRAND_TOTAL, lGrandTotal);
				invoiceTemplateJson.put(LiteralConstants.IS_OEM_INVOICE, Boolean.FALSE.toString());
				LoggerUtility.printDebugLog(LOGGER, "invoiceTemplateJson : %s", invoiceTemplateJson);
				Map<String, Object> rootMap = new HashMap<>();
				rootMap.put(WorkflowConstants.INVOICE_TEMPLATE, invoiceTemplateJson);

				String lTemplateContent = FileUtility.applyTemplate(lInvoiceTemplatePath, LiteralConstants.PAYMENT_CHARGES_INVOICE,
						rootMap);
				FileUtility.generatePDF(lTemplateContent, lInvoiceStoragePath, lPaymentId + ".pdf");
			}
		} catch (Exception e) {
			throw new SystemException("923", e);
		}
	}
}
