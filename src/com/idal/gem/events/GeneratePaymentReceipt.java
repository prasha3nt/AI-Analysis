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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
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
import com.idal.gem.entities.Order;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.FileUtility;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.QRCodeUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.idal.gem.tools.QueryHelper;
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
			if (wfAction != null && wfAction.equalsIgnoreCase("paymentSuccessful")) {
				String lPaymentId = lOrder.getPaymentId();
				IOrderService orderservie = new OrderServiceImpl();
				Order pOrder = orderservie.getOrder(lOrder.getContract().getNumber());				
				
				//GEMPRODSUP-16978 Start
				String lNewPaymentId = "";
				//GEMPRODSUP-16978 End

				String lPercentageQuery = null;
				// START changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 -->
				if (!lOrder.isEinvoiceGenerated()) {
					lPercentageQuery = "select a.*,b.tds_amount,c.`ACK_NO`,DATE_FORMAT(c.`ACK_DATE`,'%d-%b-%Y') as ACK_DATE,c.`IRN_NO`,c.`SIGNED_QR_CODE` from "
						+ "(select AMOUNT,CGST,SGST,IGST,CESS,AMOUNT_WITHOUT_TAX,PERCENTAGE_CHARGE,PERCENTAGE_CGST,PERCENTAGE_SGST,PERCENTAGE_IGST,PERCENTAGE_CESS,DATE_FORMAT(TRANSACTION_DATE,'%d-%b-%Y') as TRANSACTION_DATE,"
						+ "INVOICE_NUMBER,SELLER_ADDRESS,is_new_payment_structure,is_tc_applicable,is_amc_applicable,is_tds_applicable,tc_details,payment_id, tan_number FROM ORDER_PAYMENT_TRANSACTION where payment_id= ? )"
						+ " a left join ot_seller_tds_ledger_master b on b.payment_id = a.payment_id LEFT JOIN `transaction_einvoice` c ON c.payment_id = a.payment_id ";
				} else {
					lPercentageQuery = "select a.*,b.tds_amount,c.`INVOICE_NUMBER` as EINVOICE_NUMBER, c.CREATION_DATE from "
							+ "(select AMOUNT,CGST,SGST,IGST,CESS,AMOUNT_WITHOUT_TAX,PERCENTAGE_CHARGE,PERCENTAGE_CGST,PERCENTAGE_SGST,PERCENTAGE_IGST,PERCENTAGE_CESS,DATE_FORMAT(TRANSACTION_DATE,'%d-%b-%Y') as TRANSACTION_DATE,"
							+ "INVOICE_NUMBER,SELLER_ADDRESS,is_new_payment_structure,is_tc_applicable,is_amc_applicable,is_tds_applicable,tc_details,payment_id, tan_number, PAYMENT_GATEWAY_NAME, BANK_TRANSACTION_ID FROM ORDER_PAYMENT_TRANSACTION where payment_id= ? )"
							+ " a left join ot_seller_tds_ledger_master b on b.payment_id = a.payment_id LEFT JOIN `transaction_einvoice` c ON c.REFERNCE_PAYMENT_ID = a.payment_id ";
				}
				// END changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 -->
				LMDataAccessObject lAccessObject = new LMDataAccessObject();
				List<String> lQueryParam = new ArrayList<>();
				lQueryParam.add(lPaymentId);
				List<HashMap<String, Object>> lPercentageQueryResult = lAccessObject.fetchValues(lPercentageQuery,
						lQueryParam);
				HashMap<String, Object> lResultRow = lPercentageQueryResult.get(0);
				String lIsNewPaymentStructure = lResultRow.get("is_new_payment_structure").toString().equalsIgnoreCase("Y") ? "Y" : "N";
				String lIsTcApplicable = lResultRow.get("is_tc_applicable").toString().equalsIgnoreCase("Y") ? "Y" : "N";
				String lIsAmcApplicable = lResultRow.get("is_amc_applicable").toString().equalsIgnoreCase("Y") ? "Y" : "N";
				String lStrTcDetails = lResultRow.get("tc_details").toString();
				String lTransactionDate = lResultRow.get("TRANSACTION_DATE").toString();
				String lNewEInvoiceDate = "";
				LocalDateTime invoiceDate = LocalDateTime.parse(LocalDateTime.now().toString());
				DateTimeFormatter IFormateDate = DateTimeFormatter.ofPattern("dd-MMM-yyyy"); 
				lNewEInvoiceDate = invoiceDate.format(IFormateDate).toString();
				LoggerUtility.printDebugLog(LOGGER, "Invoice Date :: lAckDate :: %s", lNewEInvoiceDate);
				
				//GEMPRODSUP-16978 Start
				String lGemReceiptNumber = "";
//				String lGemReceiptNumber = lResultRow.get("INVOICE_NUMBER").toString();
				
				//GEMPRODSUP-16978 End

				String lStrSellerAddress = lResultRow.get("SELLER_ADDRESS").toString();
				String lIsTdsApplicable = lResultRow.get("is_tds_applicable") != null
						? lResultRow.get("is_tds_applicable").toString().equalsIgnoreCase("1") ? "Y": "N"
						: "N";
				//GEMPRODSUP-17014 tan null check start
				//BigDecimal lTdsAmount = lIsTdsApplicable.equalsIgnoreCase("Y") ? new BigDecimal(lResultRow.get("tds_amount").toString()) : null;
				/*
				BigDecimal lTdsAmount = (lIsTdsApplicable.equalsIgnoreCase("Y") && lResultRow.get("tan_number") != null) ? 
						lResultRow.get("tds_amount") != null ?  new BigDecimal(lResultRow.get("tds_amount").toString()) : null : null;
				*/
				BigDecimal lTdsAmount = (lResultRow.get("tan_number") != null && lIsTdsApplicable.equalsIgnoreCase("Y")) ?
						(lResultRow.get("tds_amount") !=null ?
								new BigDecimal(lResultRow.get("tds_amount").toString()): new BigDecimal("-1")): new BigDecimal("-1");
				String lTanNumber = lResultRow.get("tan_number") != null ? lResultRow.get("tan_number").toString() : "";
				//GEMPRODSUP-17014 tan null check end
				//transaction e-invoice changes
				 String lIrnNumber = "";
				 String lAckNumber = "";
				 String lAckDate = "";
				 String lQrCode = "";
				 String lIsEinvoiceApplicable = "N";
				 String lInvoiceTemplatePath = "";
				 JSONObject invoiceTemplateJson = new JSONObject();
				// START changes for invoice_backend GEMPRODSUP-16978 Start
					
				String lEinvoiceFromBackendQuery = QueryHelper.getQueryByName("select_orders_backend_generated");
				LMDataAccessObject lAccessObject2 = new LMDataAccessObject();
				List<String> lQueryParamBackend = new ArrayList<>();
				lQueryParamBackend.add(lOrder.getContract().getNumber());
				List<HashMap<String, Object>> lBackendDataResult = lAccessObject2.fetchValues(lEinvoiceFromBackendQuery.toString(), lQueryParamBackend);
				
				if(lBackendDataResult != null && !lBackendDataResult.isEmpty()) {
					lGemReceiptNumber = lBackendDataResult.get(0).get("invoice_number").toString();
					lNewPaymentId = lBackendDataResult.get(0).get("payment_id").toString();
				} else {
					lGemReceiptNumber = lResultRow.get("INVOICE_NUMBER").toString();
					lNewPaymentId = lOrder.getPaymentId();
				}
				// END changes for invoice_backend GEMPRODSUP-16978 End-->
				 
				
				// START changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 -->
				if (!lOrder.isEinvoiceGenerated()) {
					 if(lResultRow.get("IRN_NO") != null) {
					  lIrnNumber = lResultRow.get("IRN_NO").toString();
					  lIsEinvoiceApplicable = "Y";
					 }
				 
					 if(lResultRow.get("ACK_NO") != null)
						 lAckNumber = lResultRow.get("ACK_NO").toString();
					 if(lResultRow.get("ACK_DATE") != null) {
						 lAckDate = lResultRow.get(LiteralConstants.ACK_DATE).toString();
					 } 
					 if(lResultRow.get("SIGNED_QR_CODE") != null) {
						 lQrCode = lResultRow.get("SIGNED_QR_CODE").toString();
						 String lQRCodeFilePathString = null;
							StringBuilder lQRCodeText = new StringBuilder();
							lQRCodeText.append(lQrCode);
							String lPdfstorepath = ConfigReader.getProperty("NAS_QR_CODE_STORAGE_PATH");
							String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
							int lYear = Calendar.getInstance().get(Calendar.YEAR);
							String lQRCodeFileStoragePath = basePath+lYear+lPdfstorepath;
							String lQRCodeFileName = lNewPaymentId;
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
							QRCodeUtility.createQRImage(lQRCodeFile, lQRCodeText.toString(),250, lQRCodeFileType);
						// QRCode end
						// add QRCode in invoiceTemplate JSON
							invoiceTemplateJson.put("qrCodePath", lQRCodeFilePathString != null ? lQRCodeFilePathString : "");
					 }
				}else {
					invoiceTemplateJson.put("mode_of_payment",
							lResultRow.get("PAYMENT_GATEWAY_NAME") != null
									? lResultRow.get("PAYMENT_GATEWAY_NAME").toString()
									: "");
					invoiceTemplateJson.put("bank_transaction_id",
							lResultRow.get("BANK_TRANSACTION_ID") != null
									? lResultRow.get("BANK_TRANSACTION_ID").toString()
									: "");
					invoiceTemplateJson.put("einvoice_number", lResultRow.get("EINVOICE_NUMBER").toString());
					SimpleDateFormat lParser = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.S");
					Date lCreationDate = lParser.parse(lResultRow.get("CREATION_DATE").toString());
					SimpleDateFormat lFormatter = new SimpleDateFormat(WorkflowConstants.DATE_PATTERN);
					String lEinvoiceFormattedDate = lFormatter.format(lCreationDate);
					
					invoiceTemplateJson.put("einvoice_date", lEinvoiceFormattedDate);
					//lTransactionDate = "2024-03-31 00:00:00";
				}
				// END changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 -->
				 
				SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd-MMM-yyyy");
				Date lDateTransactionDate = lTransactionDateFormat.parse(lTransactionDate);
				Calendar calendar = new GregorianCalendar();
				calendar.setTime(lDateTransactionDate);
				String year = String.valueOf(calendar.get(Calendar.YEAR));
				String month = String.valueOf(calendar.get(Calendar.MONTH) + 1);
				String day = String.valueOf(calendar.get(Calendar.DATE));
				
				LocalDate lOrderCreatedOn = null;
				if(null != lOrder.getCreateOn()) {
					lOrderCreatedOn = lOrder.getCreateOn().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
				}
				LocalDate lEInvoiceCutOffDate = StringUtils
						.getDateFromString(ConfigReader.getProperty("EINVOICE_CUT_OFF_DATE")).toInstant()
						.atZone(ZoneId.systemDefault()).toLocalDate();
				LocalDate lEInvoiceCutOfLivefDate = StringUtils.getDateFromString(ConfigReader.getProperty("EINVOICE_CUT_OFF_LIVE_DATE"))
						.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
				
				if (pOrder.getWfStatus().equals(WorkflowConstants.ORDER_STATUS_WAITING_FOR_PAYMENT_CONFERMATION)) {
					if(lOrderCreatedOn.isBefore(lEInvoiceCutOffDate) 
							|| ( lOrderCreatedOn.isAfter(lEInvoiceCutOffDate) 
									&& lOrderCreatedOn.isBefore(lEInvoiceCutOfLivefDate) ) ) {	
						lInvoiceTemplatePath = ConfigReader.getProperty("PAYMENT_CHARGE_INVOICE_TEMPLATE_PATH");
					} else {
						lInvoiceTemplatePath = ConfigReader.getProperty("PAYMENT_CHARGE_INVOICE_TEMPLATE_PATH_NORMAL_SELLER");
					}
				} else {
						lInvoiceTemplatePath = ConfigReader.getProperty("PAYMENT_CHARGE_INVOICE_TEMPLATE_PATH_NORMAL_SELLER");
				}
					
				
				String lPdfstorepath = ConfigReader.getProperty("NAS_PAYMENT_CHARGE_INVOICE_STORAGE_PATH");
				String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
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
				BigDecimal lNetTransactionCharge = new BigDecimal(lResultRow.get("AMOUNT").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				if (lIsNewPaymentStructure.equalsIgnoreCase("N")) {
					lPercentageCharge = new BigDecimal(lResultRow.get("PERCENTAGE_CHARGE").toString()).multiply(lHundread).setScale(2);
					lPercentageCGST = new BigDecimal(lResultRow.get("PERCENTAGE_CGST").toString()).multiply(lHundread).setScale(2);
					lPercentageSGST= new BigDecimal(lResultRow.get("PERCENTAGE_SGST").toString()).multiply(lHundread).setScale(2);
					lPercentageIGST = new BigDecimal(lResultRow.get("PERCENTAGE_IGST").toString()).multiply(lHundread).setScale(2);
					lPercentageCESS = new BigDecimal(lResultRow.get("PERCENTAGE_CESS").toString()).multiply(lHundread).setScale(2);
					lTransactionCharge = new BigDecimal(lResultRow.get("AMOUNT_WITHOUT_TAX").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lCGST = new BigDecimal(lResultRow.get("CGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lSGST = new BigDecimal(lResultRow.get("SGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lIGST = new BigDecimal(lResultRow.get("IGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lCESS = new BigDecimal(lResultRow.get("CESS").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lTotalTransactionCharge = lNetTransactionCharge;
					lGrandTotal = lTotalTransactionCharge;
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
						if (lIsAmcApplicable.equalsIgnoreCase("Y")) {
							lTotalTransactionCharge = new BigDecimal(
									lOrderTcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
									.setScale(2, BigDecimal.ROUND_HALF_EVEN);
						} else {
							if (lOrderTcDetailsJson.has("TDS_AMOUNT")) {
								lTotalTransactionCharge = new BigDecimal(
										lOrderTcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
										.add(new BigDecimal(lOrderTcDetailsJson.get("TDS_AMOUNT").toString()))
										.setScale(2, BigDecimal.ROUND_HALF_EVEN);
							} else {
								lTotalTransactionCharge = new BigDecimal(
										lOrderTcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
										.setScale(2, BigDecimal.ROUND_HALF_EVEN);
							}
						}
						lGrandTotal = lTotalTransactionCharge;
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
						lGrandTotal = lGrandTotal.add(new BigDecimal(lSellerAmcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
								.setScale(2, BigDecimal.ROUND_HALF_EVEN));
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
					StringBuilder address = new StringBuilder();
					String flatDoorBlock = lJsonSellerAddress.optString("flatDoorBlock", WorkflowConstants.EMPTY_STRING);
					if(org.apache.commons.lang.StringUtils.isNotBlank(flatDoorBlock)) {
						address.append(flatDoorBlock).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
					}
					String building = lJsonSellerAddress.optString("building", WorkflowConstants.EMPTY_STRING);
					if(org.apache.commons.lang.StringUtils.isNotBlank(building)) {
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
				if(lOrder.isEinvoiceGenerated()) {
					invoiceTemplateJson.put("invoiceDate", lNewEInvoiceDate);
				} else {
					invoiceTemplateJson.put("invoiceDate", lTransactionDate);
				}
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
				invoiceTemplateJson.put("grandTotal", lGrandTotal);
				invoiceTemplateJson.put("is_oem_invoice", Boolean.FALSE.toString());
				invoiceTemplateJson.put("tan_number", lTanNumber);
				// START changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 -->
				invoiceTemplateJson.put("isNewEinvoice", String.valueOf(lOrder.isEinvoiceGenerated()));
				// END changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 -->
				LoggerUtility.printDebugLog(LOGGER, "invoiceTemplateJson : %s", invoiceTemplateJson);
				Map<String, Object> rootMap = new HashMap<>();
				rootMap.put("invoiceTemplate", invoiceTemplateJson);

				String lTemplateContent = FileUtility.applyTemplate(lInvoiceTemplatePath, "PAYMENT_CHARGES_INVOICE",
						rootMap);
				FileUtility.generatePDF(lTemplateContent, lInvoiceStoragePath, lNewPaymentId + ".pdf");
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
			if (wfAction != null && wfAction.equalsIgnoreCase("paymentSuccessful")) {
				String lPaymentId = lOrder.getPaymentId();
				String lPercentageQuery = "select a.*,b.tds_amount,c.`ACK_NO`,DATE_FORMAT(c.`ACK_DATE`,'%d-%b-%Y') as ACK_DATE,c.`IRN_NO`,c.`SIGNED_QR_CODE` from "
						+ "(select AMOUNT,CGST,SGST,IGST,CESS,AMOUNT_WITHOUT_TAX,PERCENTAGE_CHARGE,PERCENTAGE_CGST,PERCENTAGE_SGST,PERCENTAGE_IGST,PERCENTAGE_CESS,DATE_FORMAT(TRANSACTION_DATE,'%d-%b-%Y') as TRANSACTION_DATE,"
						+ "INVOICE_NUMBER,SELLER_ADDRESS,is_new_payment_structure,is_tc_applicable,is_amc_applicable,is_tds_applicable,tc_details,payment_id, tan_number FROM ORDER_PAYMENT_TRANSACTION where payment_id= ? )"
						+ " a left join ot_seller_tds_ledger_master b on b.payment_id = a.payment_id LEFT JOIN `transaction_einvoice` c ON c.payment_id = a.payment_id ";
				LMDataAccessObject lAccessObject = new LMDataAccessObject();
				List<String> lQueryParam = new ArrayList<>();
				lQueryParam.add(lPaymentId);
				List<HashMap<String, Object>> lPercentageQueryResult = lAccessObject.fetchValues(lPercentageQuery,
						lQueryParam);
				HashMap<String, Object> lResultRow = lPercentageQueryResult.get(0);
				String lIsNewPaymentStructure = lResultRow.get("is_new_payment_structure").toString().equalsIgnoreCase("Y") ? "Y" : "N";
				String lIsTcApplicable = lResultRow.get("is_tc_applicable").toString().equalsIgnoreCase("Y") ? "Y" : "N";
				String lIsAmcApplicable = lResultRow.get("is_amc_applicable").toString().equalsIgnoreCase("Y") ? "Y" : "N";
				String lStrTcDetails = lResultRow.get("tc_details").toString();
				String lTransactionDate = lResultRow.get("TRANSACTION_DATE").toString();
				String lGemReceiptNumber = lResultRow.get("INVOICE_NUMBER").toString();
				String lStrSellerAddress = lResultRow.get("SELLER_ADDRESS").toString();
				String lIsTdsApplicable = lResultRow.get("is_tds_applicable") != null
						? lResultRow.get("is_tds_applicable").toString().equalsIgnoreCase("1") ? "Y": "N"
						: "N";
				BigDecimal lTdsAmount = lIsTdsApplicable.equalsIgnoreCase("Y") ? new BigDecimal(lResultRow.get("tds_amount").toString()) : null;
				String lTanNumber = lResultRow.get("tan_number") != null ? lResultRow.get("tan_number").toString() : "";
				//transaction e-invoice changes
				 String lIrnNumber = "";
				 String lAckNumber = "";
				 String lAckDate = "";
				 String lQrCode = "";
				 String lIsEinvoiceApplicable = "N";
					JSONObject invoiceTemplateJson = new JSONObject();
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
						StringBuilder lQRCodeText = new StringBuilder();
						lQRCodeText.append(lQrCode);
						String lPdfstorepath = ConfigReader.getProperty("NAS_QR_CODE_STORAGE_PATH");
						String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
						int lYear = Calendar.getInstance().get(Calendar.YEAR);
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
						QRCodeUtility.createQRImage(lQRCodeFile, lQRCodeText.toString(),250, lQRCodeFileType);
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
				BigDecimal lNetTransactionCharge = new BigDecimal(lResultRow.get("AMOUNT").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				if (lIsNewPaymentStructure.equalsIgnoreCase("N")) {
					lPercentageCharge = new BigDecimal(lResultRow.get("PERCENTAGE_CHARGE").toString()).multiply(lHundread).setScale(2);
					lPercentageCGST = new BigDecimal(lResultRow.get("PERCENTAGE_CGST").toString()).multiply(lHundread).setScale(2);
					lPercentageSGST= new BigDecimal(lResultRow.get("PERCENTAGE_SGST").toString()).multiply(lHundread).setScale(2);
					lPercentageIGST = new BigDecimal(lResultRow.get("PERCENTAGE_IGST").toString()).multiply(lHundread).setScale(2);
					lPercentageCESS = new BigDecimal(lResultRow.get("PERCENTAGE_CESS").toString()).multiply(lHundread).setScale(2);
					lTransactionCharge = new BigDecimal(lResultRow.get("AMOUNT_WITHOUT_TAX").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lCGST = new BigDecimal(lResultRow.get("CGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lSGST = new BigDecimal(lResultRow.get("SGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lIGST = new BigDecimal(lResultRow.get("IGST").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lCESS = new BigDecimal(lResultRow.get("CESS").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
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
						if (lIsAmcApplicable.equalsIgnoreCase("Y")) {
							lTotalTransactionCharge = new BigDecimal(
									lOrderTcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
									.setScale(2, BigDecimal.ROUND_HALF_EVEN);
						} else {
							if (lOrderTcDetailsJson.has("TDS_AMOUNT")) {
								lTotalTransactionCharge = new BigDecimal(
										lOrderTcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
										.add(new BigDecimal(lOrderTcDetailsJson.get("TDS_AMOUNT").toString()))
										.setScale(2, BigDecimal.ROUND_HALF_EVEN);
							} else {
								lTotalTransactionCharge = new BigDecimal(
										lOrderTcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
										.setScale(2, BigDecimal.ROUND_HALF_EVEN);
							}
						}
						lGrandTotal = lTotalTransactionCharge;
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
						lGrandTotal = lGrandTotal.add(new BigDecimal(lSellerAmcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
								.setScale(2, BigDecimal.ROUND_HALF_EVEN));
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
					StringBuilder address = new StringBuilder();
					String flatDoorBlock = lJsonSellerAddress.optString("flatDoorBlock", WorkflowConstants.EMPTY_STRING);
					if(org.apache.commons.lang.StringUtils.isNotBlank(flatDoorBlock)) {
						address.append(flatDoorBlock).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
					}
					String building = lJsonSellerAddress.optString("building", WorkflowConstants.EMPTY_STRING);
					if(org.apache.commons.lang.StringUtils.isNotBlank(building)) {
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
				invoiceTemplateJson.put("grandTotal", lGrandTotal);
				invoiceTemplateJson.put("is_oem_invoice", Boolean.FALSE.toString());
				invoiceTemplateJson.put("tan_number", lTanNumber);
				LoggerUtility.printDebugLog(LOGGER, "invoiceTemplateJson : %s", invoiceTemplateJson);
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
>>>>>>> preprod.gcc
