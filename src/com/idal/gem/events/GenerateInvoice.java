/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.events;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.OutputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.Writer;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.allcolor.yahp.converter.CYaHPConverter;
import org.allcolor.yahp.converter.IHtmlToPdfTransformer;
import org.allcolor.yahp.converter.IHtmlToPdfTransformer.CConvertException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.entities.Buyer;
import com.idal.gem.entities.Consignee;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.OrderDeliverySlotDetails;
import com.idal.gem.entities.OrderItem;
import com.idal.gem.entities.Seller;
import com.idal.gem.entities.Shipment;
import com.idal.gem.entities.ShipmentItem;
import com.idal.gem.entities.Specification;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.service.OemServiceImpl;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.QRCodeUtility;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;

import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateException;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class GenerateInvoice implements IWorkflowEvent {

	private static final Logger logger = LogManager.getLogger(GenerateInvoice.class.getName());
	private static final Logger LOGGER = LogManager.getLogger(GenerateInvoice.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in execute :: WFEntity Details :: " + pEntity);
		}
		try {
			Shipment lShipment = (Shipment) pEntity;
			String orderNumber = lShipment.getOrder_number();
			IOrderService lOrderService = new OrderServiceImpl();
			Order lOrder = lOrderService.getOrder(orderNumber);
			String invoiceTemplatePath = ConfigReader.getProperty("INVOICE_TEMPLATE_PATH");
			//String pdfstorepath = ConfigReader.getProperty("pdfstorepath");
			String lPdfstorepath = ConfigReader.getProperty("naspdfstorepath");
			String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
			//int lYear = Calendar.getInstance().get(Calendar.YEAR);
			Calendar calendar = new GregorianCalendar();
			calendar.setTime(lShipment.getInvoiceDate());
			String year = String.valueOf(calendar.get(Calendar.YEAR));
			String pdfstorepath = basePath+year+lPdfstorepath;
			String fileName = lShipment.getNumber() + ".pdf";

			// call generateInvoice method to generate the invoice
			if (lOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)) {
				invoiceTemplatePath = ConfigReader.getProperty("SERVICE_INVOICE_TEMPLATE_PATH");
				generateServiceInvoice(lShipment, lOrder, invoiceTemplatePath, pdfstorepath, fileName);
			} else if (lOrder.getAud() != null && lOrder.getAud().equalsIgnoreCase(WorkflowConstants.RAIL) && lOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_GOODS)) {
				invoiceTemplatePath = ConfigReader.getProperty("RAIL_INVOICE_TEMPLATE_PATH");
				generateRailwayInvoice(lShipment, lOrder, invoiceTemplatePath, pdfstorepath, fileName);
			} else {
				generateInvoice(lShipment, lOrder, invoiceTemplatePath, pdfstorepath, fileName);
			}
		} catch (Exception e) {
			logger.fatal("Exception in GenereateInvoice Event", e);
			throw new SystemException("300", e);
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving execute from GenerateInvoice execute: ");
		}
	}
	
	/**
	 * This method is used to generate the invoice
	 * @param pShipment
	 * @param pOrder
	 * @param templateFile
	 * @param folderPath
	 * @param fileName
	 * @throws SystemException
	 * @throws JSONException
	 * @throws CConvertException
	 */
	public static void generateInvoice(Shipment pShipment, Order pOrder, String invoiceTemplatePath, String folderPath,
			String fileName) throws SystemException, JSONException, CConvertException {
		if (logger.isDebugEnabled())
			logger.debug("Entering generateInvoice: " + pShipment.getNumber());
		File invoiceTemplateFile = new File(invoiceTemplatePath);
		String tempString = "";
		StringBuilder sb = new StringBuilder();
		try (FileReader reader = new FileReader(invoiceTemplateFile)) {
			BufferedReader br = new BufferedReader(reader);
			while ((tempString = br.readLine()) != null) {
				sb.append(tempString);
			}
			br.close();
			// call generatePDF method to generate the invoice PDF
			generatePDF(applyTemplate(sb.toString(), getJSONForTemplate(pShipment, pOrder, false)), folderPath, fileName,
					pShipment.getInvoiceDate());
			if (logger.isDebugEnabled())
				logger.debug("Leaving generateInvoice: " + pShipment.getNumber());
		} catch (IOException e) {
			logger.fatal("Exception in generateInvoice: ", e);
			throw new SystemException("300", e);
		}
	}

	/**
	 * This method is used to prepare the JSON data to process the template
	 * @param pShipment
	 * @param pOrder
	 * @return {@code Map}
	 * @throws SystemException
	 */
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public static Map getJSONForTemplate(Shipment pShipment, Order pOrder, boolean isPreview) throws SystemException {
		if (logger.isDebugEnabled())
			logger.debug("Entering getJSONForTemplate: " + pShipment.getNumber());

		HashMap<String, OrderDeliverySlotDetails> lDeliverySlotDetails = new HashMap<>();
		for (OrderItem item : pOrder.getOrderItems()) {
			for (OrderDeliverySlotDetails slot : item.getDeliverySlots()) {
				if (slot != null) {
					lDeliverySlotDetails.put(slot.getId(), slot);
				}
			}
		}
		for (ShipmentItem item : pShipment.getShipment_items()) {
			if (item.getDeliverySlotId() != null) {
				OrderDeliverySlotDetails lSlot = lDeliverySlotDetails.get(item.getDeliverySlotId());
				if (lSlot != null) {
					item.setMarketSlotId(lSlot.getSlotId());
				} else {
					item.setMarketSlotId("-");
				}
			}
		}
		Map<String, Object> rootMap = new HashMap<>();
		JSONObject invoiceTemplateJson = new JSONObject();
		String pattern = "dd-MMM-yyyy";
		JSONObject lBillingAddress = null;
		JSONObject lAccountDetails = null;
		JSONObject lAdditionalDetails = null;
		try {
			lBillingAddress = new JSONObject(pShipment.getBillingAddress());
			lAccountDetails = new JSONObject(pShipment.getAccountDetails());
		} catch (JSONException e1) {
			throw new SystemException("300", new Throwable());
		}
		SimpleDateFormat simpleDateFormat = new SimpleDateFormat(pattern);
		try {
			BigDecimal totalFreightFee = new BigDecimal(0.0);
			BigDecimal totalCESS = new BigDecimal(0.0);
			BigDecimal totalCGST = new BigDecimal(0.0);
			BigDecimal totalSGST = new BigDecimal(0.0);

			Buyer lBuyer = pOrder.getBuyer();
			Seller lSeller = pOrder.getSeller();
			List<Consignee> lListConsignee = pOrder.getConsignees();

			Consignee lConsignee = null;
			for (Consignee llConsignee : lListConsignee) {
				if (pShipment.getConsignee_arx_id().equals(llConsignee.getArx_user_id())) {
					lConsignee = llConsignee;
					break;
				}
				if (lConsignee != null)
					break;
			}
			invoiceTemplateJson.put("isCompositionScheme",
					pShipment.getIsCompositionScheme() != null ? pShipment.getIsCompositionScheme() : false);
			invoiceTemplateJson.put("isUnregisteredSeller",
					pShipment.getIsUnregisteredSeller() != null ? pShipment.getIsUnregisteredSeller() : false);
			invoiceTemplateJson.put("isNormalTaxPayer",
					pShipment.getIsNormalTaxPayer() != null ? pShipment.getIsNormalTaxPayer() : false);
			if (StringUtils.isNotBlank(pShipment.geteInvoiceData())) {
				JSONObject eInvoiceData = new JSONObject(pShipment.geteInvoiceData());
				String lTurnOverAmount = eInvoiceData.optString("turnover", "0.0");
				invoiceTemplateJson.put("turnoverAmount", lTurnOverAmount);
			} else {
				invoiceTemplateJson.put("turnoverAmount", "0.0");
			}
			invoiceTemplateJson.put("declarationType",
					StringUtils.isNotBlank(pShipment.getDeclarationType()) ? pShipment.getDeclarationType() : "");
			// add gem logo path in invoiceTemplateJson
			invoiceTemplateJson.put("gemImageLogoPath", ConfigReader.getProperty("GemLogoPath"));
			// add akam logo path in invoiceTemplateJson
			invoiceTemplateJson.put("akamLogoPath", ConfigReader.getProperty("AkamLogoPath"));
			// add seller details in invoiceTemplateJson
			invoiceTemplateJson.put("seller", lSeller);
			// check billing address details and add into billing address JSON accordingly
			if (!lBillingAddress.has("building"))
				lBillingAddress.put("building", "");
			if (!lBillingAddress.has("flatDoorBlock"))
				lBillingAddress.put("flatDoorBlock", "");
			if (!lBillingAddress.has("roadStreetPost"))
				lBillingAddress.put("roadStreetPost", "");
			if (!lBillingAddress.has("areaLocality"))
				lBillingAddress.put("areaLocality", "");
			if (!lBillingAddress.has("townCityDistrict"))
				lBillingAddress.put("townCityDistrict", "");
			if (!lBillingAddress.has("state"))
				lBillingAddress.put("state", "");
			if (!lBillingAddress.has("pinCode"))
				lBillingAddress.put("pinCode", "");
			if (!lBillingAddress.has("emailId"))
				lBillingAddress.put("emailId", "");
			if (!lBillingAddress.has("mobileNo"))
				lBillingAddress.put("mobileNo", "");
			if (lBillingAddress.has("Gstin"))
				lBillingAddress.put("Gstin", lBillingAddress.get("Gstin"));
			else if (lBillingAddress.has("gstin"))
				lBillingAddress.put("Gstin", lBillingAddress.get("gstin"));
			else if (lBillingAddress.has("GSTIN"))
				lBillingAddress.put("Gstin", lBillingAddress.get("GSTIN"));
			else
				lBillingAddress.put("Gstin", "");
			
			// add billing address details in invoiceTemplateJson
			invoiceTemplateJson.put("billingAddress", lBillingAddress);
			// check account details and add into invoice template JSON accordingly
			if (!lAccountDetails.has("accountNo"))
				lAccountDetails.put("accountNo", "");
			if (!lAccountDetails.has("ifscCode"))
				lAccountDetails.put("ifscCode", "");
			// add account details in invoiceTemplateJson
			invoiceTemplateJson.put("accountDetails", lAccountDetails);
			// add shipment details in invoiceTemplateJson
			invoiceTemplateJson.put("shipment", pShipment);
			// add order details in invoiceTemplateJson
			invoiceTemplateJson.put("order", pOrder);
			// add buyer details in invoiceTemplateJson
			invoiceTemplateJson.put("buyer", lBuyer);
			// add consignee details in invoiceTemplateJson
			invoiceTemplateJson.put("consignee", lConsignee);
			// add formatted date in invoiceTemplateJson
			invoiceTemplateJson.put("orderDate", simpleDateFormat.format(pOrder.getConfirmedAt()));
			invoiceTemplateJson.put("invoiceDate", simpleDateFormat.format(pShipment.getInvoiceDate()));
			invoiceTemplateJson.put("dispatchDate", simpleDateFormat.format(pShipment.getShipped_at()));
			invoiceTemplateJson.put("gemInvoiceDate", simpleDateFormat.format(pShipment.getCreateOn()));
			if (pShipment.getDisplayLotNo() != null) {
				invoiceTemplateJson.put("displayLotNo", pShipment.getDisplayLotNo().toString());
			} else {
				invoiceTemplateJson.put("displayLotNo", false);
			}
			String lParentGemInvoiceNo = "";
			if (StringUtils.isNotBlank(pShipment.getParentGemInvoiceNo()))
				lParentGemInvoiceNo = pShipment.getParentGemInvoiceNo();
			invoiceTemplateJson.put("parentGemInvoiceNo", lParentGemInvoiceNo);
			// add seller registered address's mobile number
			String lSellerRegMobileNo = "";
			if (StringUtils.isNotBlank(pShipment.getSellerRegMobileNo()))
				lSellerRegMobileNo = pShipment.getSellerRegMobileNo();
			invoiceTemplateJson.put("sellerRegMobileNo", lSellerRegMobileNo);
			String sellerTaxInvoiceUrl = ConfigReader.getProperty("FulfilmentBaseURL")
					+ ConfigReader.getProperty("FMT_SELLER_TAX_INVOICE_URL") + pShipment.getEncryptedShipmentNumber();
			invoiceTemplateJson.put("sellerTaxInvoiceUrl", sellerTaxInvoiceUrl);

			List itemList = new ArrayList<>();
			JSONObject itemJson = null;
			BigDecimal totalPrice = new BigDecimal(WorkflowConstants.GEM_ZERO);
			for (int i = 0; i < pShipment.getShipment_items().size(); i++) {
				itemJson = new JSONObject();
				ShipmentItem lShipmentItem = pShipment.getShipment_items().get(i);
				List<OrderItem> lOrderItems = pOrder.getOrderItems();
				OrderItem lOrderItem = null;
				boolean freightIntensive = false;
				for (OrderItem llOrderItem : lOrderItems) {
					if (lShipmentItem.getOrder_item_id().equals(llOrderItem.getItemId())) {
						lOrderItem = llOrderItem;
						if (lOrderItem.isFrieght_intensive()) {
							freightIntensive = true;
						}
						itemJson.put("is_ict_variant", llOrderItem.isIctVariant());
						break;
					}
				}
				BigDecimal itemTotalPriceWithoutFreight = new BigDecimal(0);
				BigDecimal itemTotalPrice = new BigDecimal(0);
				BigDecimal itemFreightTotalFee = lShipmentItem.getFreight().getTotalValue().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemfreightValue = lShipmentItem.getFreight().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemfreightCGST = lShipmentItem.getFreight().getCGST().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemfreightSGST_UGST_IGST = lShipmentItem.getFreight().getSGST_UGST_IGST().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemFreightSGST = lShipmentItem.getFreight().getSGST().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemFreightIGST = lShipmentItem.getFreight().getIGST().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemFreightUTGST = lShipmentItem.getFreight().getUTGST().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemfreightCESS = lShipmentItem.getFreight().getCESS().setScale(2, BigDecimal.ROUND_HALF_EVEN);

				BigDecimal itemPricePerUnit = lOrderItem.getUnitPrice().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				if (StringUtils.isNotBlank(lShipmentItem.getPvcDocumentPath())) {
					itemPricePerUnit = lShipmentItem.getUnitPrice().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN);
					itemJson.put("description", lOrderItem.getTitle() + " (PVC applicable)");
				} else {
					itemJson.put("description", lOrderItem.getTitle());
				}
				BigDecimal itemCGST = lShipmentItem.getCGST().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemSGST_IGST_UTGST = lShipmentItem.getSGST().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemSGST = lShipmentItem.getB_sgst().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemIGST = lShipmentItem.getB_igst().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemUTGST = lShipmentItem.getB_utgst().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemCESS = lShipmentItem.getCESS().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				//BigDecimal lQuantity = lShipmentItem.getDispatchedQty().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lQuantity = lShipmentItem.getDispatchedQty();//GEMFMT-2371
				totalCESS = totalCESS.add(itemCESS).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				totalCGST = totalCGST.add(itemCGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				totalSGST = totalSGST.add(itemSGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				totalFreightFee = totalFreightFee.add(itemFreightTotalFee).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				itemTotalPriceWithoutFreight = itemPricePerUnit.multiply(lQuantity).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				itemTotalPrice = itemTotalPriceWithoutFreight.add(itemFreightTotalFee).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				totalPrice = totalPrice.add(itemTotalPrice).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				
				// add item details in itemJson
				if (lShipmentItem.getDisplayStaggeredDelivery() != null
						&& lShipmentItem.getDisplayStaggeredDelivery()) {
					itemJson.put("slotId", lShipmentItem.getMarketSlotId());
					invoiceTemplateJson.put("displayLotNo", true);
				} else {
					itemJson.put("slotId", "-");
				}
				if (lShipmentItem.getHSNCode() != null && !lShipmentItem.getHSNCode().equalsIgnoreCase("null")) {
					itemJson.put("hsnCode", lShipmentItem.getHSNCode());
				} else {
					itemJson.put("hsnCode", "-");
				}
				if (lShipmentItem.getExpected_delivery_date() != null)
					itemJson.put("expectedDeliveryDate",
							simpleDateFormat.format(lShipmentItem.getExpected_delivery_date()));
				else
					itemJson.put("expectedDeliveryDate", "");
				itemJson.put("suppliedQty", lShipmentItem.getDispatchedQty());
				itemJson.put("unitPrice", itemPricePerUnit + "");
				itemJson.put("totalPrice", itemTotalPriceWithoutFreight + "");
				// add item wise GST related details in itemJson
				itemJson.put("itemCGST", itemCGST + "");
				itemJson.put("itemSGST", itemSGST + "");
				itemJson.put("itemIGST", itemIGST + "");
				itemJson.put("itemUTGST", itemUTGST + "");
				itemJson.put("itemSGST_IGST_UTGST", itemSGST_IGST_UTGST + "");
				itemJson.put("itemCESS", itemCESS + "");
				// add item wise freight values in itemJson
				itemJson.put("directFreightIntensive", lShipmentItem.isDirectFreightIntensive());
				itemJson.put("freightIntensive", freightIntensive);
				itemJson.put("itemfreightValue", itemfreightValue + "");
				itemJson.put("itemfreightSGST", itemFreightSGST);
				itemJson.put("itemfreightIGST", itemFreightIGST);
				itemJson.put("itemfreightUTGST", itemFreightUTGST);
				itemJson.put("itemfreightCGST", itemfreightCGST + "");
				itemJson.put("itemfreightSGST_UGST_IGST", itemfreightSGST_UGST_IGST + "");
				itemJson.put("itemfreightCESS", itemfreightCESS + "");
				itemJson.put("itemFreightTotalFee", itemFreightTotalFee + "");
				itemJson.put("itemUom", lOrderItem.getUom());
				if (StringUtils.isNotBlank(lShipmentItem.getAdditionalDetails())) {
					lAdditionalDetails = new JSONObject(lShipmentItem.getAdditionalDetails());
					if (lAdditionalDetails != null && lAdditionalDetails.has("gst_uq_name")
							&& !lAdditionalDetails.getString("gst_uq_name").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("gst_uq_name").equalsIgnoreCase("")) {
						itemJson.put("itemUQCCode", lAdditionalDetails.getString("gst_uq_name") + "");
					} else {
						itemJson.put("itemUQCCode", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("taxable_amount")
							&& !lAdditionalDetails.getString("taxable_amount").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("taxable_amount").equalsIgnoreCase("")) {
						itemJson.put("itemTaxableAmount", lAdditionalDetails.getString("taxable_amount") + "");
					} else {
						itemJson.put("itemTaxableAmount", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("tax_rate")
							&& !lAdditionalDetails.getString("tax_rate").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("tax_rate").equalsIgnoreCase("")) {
						itemJson.put("itemTaxRate", lAdditionalDetails.getString("tax_rate") + "");
					} else {
						itemJson.put("itemTaxRate", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("cess_rate")
							&& !lAdditionalDetails.getString("cess_rate").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("cess_rate").equalsIgnoreCase("")) {
						itemJson.put("itemCessRate", lAdditionalDetails.getString("cess_rate") + "");
					} else {
						itemJson.put("itemCessRate", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("cess_in_quantum")
							&& !lAdditionalDetails.getString("cess_in_quantum").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("cess_in_quantum").equalsIgnoreCase("")) {
						itemJson.put("itemCessInQuantum", lAdditionalDetails.getString("cess_in_quantum") + "");
					} else {
						itemJson.put("itemCessInQuantum", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("cess_amount")
							&& !lAdditionalDetails.getString("cess_amount").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("cess_amount").equalsIgnoreCase("")) {
						itemJson.put("itemCessAmount", lAdditionalDetails.getString("cess_amount") + "");
					} else {
						itemJson.put("itemCessAmount", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("rounding_off")
							&& !lAdditionalDetails.getString("rounding_off").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("rounding_off").equalsIgnoreCase("")) {
						itemJson.put("roundingOff", lAdditionalDetails.getString("rounding_off") + "");
					} else {
						itemJson.put("roundingOff", "");
					}
				} else {
					itemJson.put("itemUQCCode", "");
					itemJson.put("itemTaxableAmount", "");
					itemJson.put("itemTaxRate", "");
					itemJson.put("itemCessRate", "");
					itemJson.put("itemCessInQuantum", "");
					itemJson.put("itemCessAmount", "");
					itemJson.put("roundingOff", "");
				}
				// add itemJson in itemList
				itemList.add(itemJson);
			}
			// add totalPrice in invoiceTemplate JSON
			invoiceTemplateJson.put("totalPrice", totalPrice + "");
			// QRCode start
			String lQRCodeFilePathString = null;
			if (!isPreview) {
				StringBuilder lQRCodeText = new StringBuilder();
				lQRCodeText.append("GeM Order Number: ");
				lQRCodeText.append(pOrder.getNumber());
				lQRCodeText.append("\n");
				lQRCodeText.append("GeM Invoice Number: ");
				lQRCodeText.append(pShipment.getGemInvoiceNo());
				lQRCodeText.append("\n");
				lQRCodeText.append("Please login to GeM portal for further action ");
				lQRCodeText.append(ConfigReader.getProperty("LOGISTICS_QR_CODE_URL"));
				JSONObject lDataJson = new JSONObject();
				lDataJson.put("contract_number", pOrder.getNumber());
				lDataJson.put("shipment_number", pShipment.getNumber());
				String lPdfstorepath = ConfigReader.getProperty("NAS_QR_CODE_STORAGE_PATH");
				String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
				Calendar calendar = new GregorianCalendar();
				calendar.setTime(pShipment.getInvoiceDate());
				String year = String.valueOf(calendar.get(Calendar.YEAR));
			//	int lYear = Calendar.getInstance().get(Calendar.YEAR);
				String lQRCodeFileStoragePath = basePath+year+lPdfstorepath;
			//	String lQRCodeFileStoragePath = ConfigReader.getProperty("QR_CODE_STORAGE_PATH");
				String lQRCodeFileName = pShipment.getNumber();
				String lQRCodeFileType = "png";
				StringBuilder lQRCodeFilePath = new StringBuilder();
				lQRCodeFilePath.append(lQRCodeFileStoragePath);
				lQRCodeFilePath.append(StringUtils.getDirectoryStructureByDate(pShipment.getInvoiceDate()));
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
				// QRCode for Dispatch Slip start
				StringBuilder lQRCodeForDispatchSlipFilePath = new StringBuilder();
				lQRCodeForDispatchSlipFilePath.append(lQRCodeFileStoragePath);
				lQRCodeForDispatchSlipFilePath
						.append(StringUtils.getDirectoryStructureByDate(pShipment.getInvoiceDate()));
				lQRCodeForDispatchSlipFilePath.append(lQRCodeFileName);
				lQRCodeForDispatchSlipFilePath.append(File.separator);
				lQRCodeForDispatchSlipFilePath.append(lQRCodeFileName);
				lQRCodeForDispatchSlipFilePath.append("_dispatchslip");
				lQRCodeForDispatchSlipFilePath.append(".");
				lQRCodeForDispatchSlipFilePath.append(lQRCodeFileType);
				File lQRCodeForDispatchSlipFile = new File(lQRCodeForDispatchSlipFilePath.toString());
				QRCodeUtility.createQRImage(lQRCodeForDispatchSlipFile, lQRCodeText.toString(), 250, lQRCodeFileType);
				// QRCode for Dispatch Slip end
			}
			// QRCode end
			// add QRCode in invoiceTemplate JSON
			invoiceTemplateJson.put("qrCodePath", lQRCodeFilePathString != null ? lQRCodeFilePathString : "");
			// add invoiceTemplateJson in rootMap
			/* START changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */
			String gstInvoiceOwner = "Buyer";
			if(null != pOrder && null != pOrder.getOtherDetails()) {
				gstInvoiceOwner = pOrder.getOtherDetails().getGstInvoiceOwner();
			}
			invoiceTemplateJson.put("gstInvoiceOwner", gstInvoiceOwner);
			/* END changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */
			rootMap.put("invoiceTemplate", invoiceTemplateJson);
			// add itemList in rootMap
			rootMap.put("itemList", itemList);
		} catch (Exception e) {
			logger.fatal("Exception in getJSONForTemplate: ", e);
			throw new SystemException("300", e);
		}
		if (logger.isDebugEnabled())
			logger.debug("Leavenig getJSONForTemplate: invoice root map: " + rootMap);
		return rootMap;
	}

	/**
	 * This method is used to process provided data into template
	 * @param templateContent
	 * @param rootMap
	 * @return {@code String}
	 * @throws JSONException
	 * @throws SystemException
	 */
	@SuppressWarnings("rawtypes")
	public static String applyTemplate(String templateContent, Map rootMap) throws JSONException, SystemException {
		if (logger.isDebugEnabled())
			logger.debug("Entering applyTemplate: ");
		if (StringUtils.isEmpty(templateContent) || rootMap == null)
			return null;
		String updatedTemplateContent = null;
		try {
			Configuration config = new Configuration(Configuration.VERSION_2_3_23);
			Template template = new Template("INVOICE_TEMPLATE", new StringReader(templateContent), config);
			Writer out = new StringWriter();
			template.process(rootMap, out);
			updatedTemplateContent = out.toString();
			if (logger.isDebugEnabled())
				logger.debug("Leaving applyTemplate: ");
		} catch (IOException | TemplateException e) {
			logger.fatal("Exception in applyTemplate: ", e);
			throw new SystemException("300", e);
		}
		return updatedTemplateContent;
	}

	/**
	 * This method is used to generate PDF file on the basis of provided data and location
	 * @param content
	 * @param folderPath
	 * @param fileName
	 * @param invoiceDate
	 * @throws CConvertException
	 * @throws SystemException
	 */
	@SuppressWarnings({ "rawtypes", "unchecked"})
	private static void generatePDF(String content, String folderPath, String fileName, Date invoiceDate)
			throws CConvertException, SystemException {
		if (logger.isDebugEnabled())
			logger.debug("Entering generatePDF: ");
		String fontPath = ConfigReader.getProperty("pdffontpath");
		String fileBaseURL = ConfigReader.getProperty("fileBaseURL");
		CYaHPConverter converter = null;
		List headerFooterList = new ArrayList();
		Map properties = new HashMap();
		properties.put(IHtmlToPdfTransformer.PDF_RENDERER_CLASS, IHtmlToPdfTransformer.FLYINGSAUCER_PDF_RENDERER);
//		if(WorkflowService.properties.get(IHtmlToPdfTransformer.FOP_TTF_FONT_PATH) == null)
		properties.put(IHtmlToPdfTransformer.FOP_TTF_FONT_PATH, fontPath);
		Calendar calendar = new GregorianCalendar();
		calendar.setTime(invoiceDate);
		String year = String.valueOf(calendar.get(Calendar.YEAR));
		String month = String.valueOf(calendar.get(Calendar.MONTH) + 1);
		String day = String.valueOf(calendar.get(Calendar.DATE));
		String filePath = folderPath + year + File.separator + month + File.separator + day;
		String pdfFilePath = filePath + File.separator + fileName;

		File dir = new File(filePath);
		if (!dir.exists())
			dir.mkdirs();

		try (OutputStream outpdf = new FileOutputStream(new File(pdfFilePath));) {
			converter = new CYaHPConverter();
			converter.convertToPdf(content, IHtmlToPdfTransformer.A4P, headerFooterList, fileBaseURL, outpdf,
					properties);
			outpdf.flush();
			if (logger.isDebugEnabled())
				logger.debug("PDF file successfully created and saved at : " + pdfFilePath);
		} catch (IOException e) {
			logger.fatal("Exception in generatePDF: ", e);
			throw new SystemException("300", e);
		} finally {
//			if (converter != null)
				//converter.destroy();
			if (logger.isDebugEnabled())
				logger.debug("Leaving generatePDF: ");
		}
	}
	
	/**
	 * This method is used to prepare the JSON data to process the template
	 * 
	 * @param pShipment
	 * @param pOrder
	 * @return {@code Map}
	 * @throws SystemException
	 */
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public static Map getJSONForServiceTemplate(Shipment pShipment, Order pOrder, boolean isPreview)
			throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering getJSONForTemplate: %s", pShipment.getNumber());
		Map<String, Object> rootMap = new HashMap<>();
		JSONObject invoiceTemplateJson = new JSONObject();
		String pattern = "dd-MMM-yyyy";
		JSONObject lBillingAddress = null;
		JSONObject lAccountDetails = null;
		try {
			lBillingAddress = new JSONObject(pShipment.getBillingAddress());
			lAccountDetails = new JSONObject(pShipment.getAccountDetails());
		} catch (JSONException e1) {
			throw new SystemException("300", new Throwable());
		}
		SimpleDateFormat simpleDateFormat = new SimpleDateFormat(pattern);
		try {
			BigDecimal totalFreightFee = new BigDecimal(0.0);
			BigDecimal totalCESS = new BigDecimal(0.0);
			BigDecimal totalCGST = new BigDecimal(0.0);
			BigDecimal totalSGST = new BigDecimal(0.0);
			Buyer lBuyer = pOrder.getBuyer();
			Seller lSeller = pOrder.getSeller();
			List<Consignee> lListConsignee = pOrder.getConsignees();
			Consignee lConsignee = null;
			for (Consignee llConsignee : lListConsignee) {
				if (pShipment.getConsignee_arx_id().equals(llConsignee.getArx_user_id())) {
					lConsignee = llConsignee;
					break;
				}
				if (lConsignee != null)
					break;
			}
			invoiceTemplateJson.put("isCompositionScheme",
					pShipment.getIsCompositionScheme() != null ? pShipment.getIsCompositionScheme() : false);
			invoiceTemplateJson.put("isUnregisteredSeller",
					pShipment.getIsUnregisteredSeller() != null ? pShipment.getIsUnregisteredSeller() : false);
			invoiceTemplateJson.put("isNormalTaxPayer",
					pShipment.getIsNormalTaxPayer() != null ? pShipment.getIsNormalTaxPayer() : false);
			//GEMFMT-1787 start
			invoiceTemplateJson.put("isUberInvoice", pOrder.isUberInvoice());
			if (StringUtils.isNotBlank(pShipment.geteInvoiceData())) {
				JSONObject eInvoiceData = new JSONObject(pShipment.geteInvoiceData());
				String lTurnOverAmount = eInvoiceData.optString("turnover", "0.0");
				invoiceTemplateJson.put("turnoverAmount", lTurnOverAmount);
			} else {
				invoiceTemplateJson.put("turnoverAmount", "0.0");
			}
			invoiceTemplateJson.put("declarationType",
					StringUtils.isNotBlank(pShipment.getDeclarationType()) ? pShipment.getDeclarationType() : "");
			// add gem logo path in invoiceTemplateJson
			invoiceTemplateJson.put("gemImageLogoPath", ConfigReader.getProperty("GemLogoPath"));
			// add akam logo path in invoiceTemplateJson
			invoiceTemplateJson.put("akamLogoPath", ConfigReader.getProperty("AkamLogoPath"));
			// add seller details in invoiceTemplateJson
			invoiceTemplateJson.put("seller", lSeller);
			// check billing address details and add into billing address JSON accordingly
			if (!lBillingAddress.has("building"))
				lBillingAddress.put("building", "");
			if (!lBillingAddress.has("flatDoorBlock"))
				lBillingAddress.put("flatDoorBlock", "");
			if (!lBillingAddress.has("roadStreetPost"))
				lBillingAddress.put("roadStreetPost", "");
			if (!lBillingAddress.has("areaLocality"))
				lBillingAddress.put("areaLocality", "");
			if (!lBillingAddress.has("townCityDistrict"))
				lBillingAddress.put("townCityDistrict", "");
			if (!lBillingAddress.has("state"))
				lBillingAddress.put("state", "");
			if (!lBillingAddress.has("pinCode"))
				lBillingAddress.put("pinCode", "");
			if (!lBillingAddress.has("emailId"))
				lBillingAddress.put("emailId", "");
			if (!lBillingAddress.has("mobileNo"))
				lBillingAddress.put("mobileNo", "");
			if (lBillingAddress.has("Gstin"))
				lBillingAddress.put("Gstin", lBillingAddress.get("Gstin"));
			else if (lBillingAddress.has("gstin"))
				lBillingAddress.put("Gstin", lBillingAddress.get("gstin"));
			else if (lBillingAddress.has("GSTIN"))
				lBillingAddress.put("Gstin", lBillingAddress.get("GSTIN"));
			else
				lBillingAddress.put("Gstin", "");

			// add billing address details in invoiceTemplateJson
			invoiceTemplateJson.put("billingAddress", lBillingAddress);
			// check account details and add into invoice template JSON accordingly
			if (!lAccountDetails.has("accountNo"))
				lAccountDetails.put("accountNo", "");
			if (!lAccountDetails.has("ifscCode"))
				lAccountDetails.put("ifscCode", "");
			// add account details in invoiceTemplateJson
			invoiceTemplateJson.put("accountDetails", lAccountDetails);
			// add shipment details in invoiceTemplateJson
			invoiceTemplateJson.put("shipment_total_value", pShipment.getTotal().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
			invoiceTemplateJson.put("shipment", pShipment);
			// add order details in invoiceTemplateJson
			invoiceTemplateJson.put("order", pOrder);
			// add buyer details in invoiceTemplateJson
			invoiceTemplateJson.put("buyer", lBuyer);
			// add consignee details in invoiceTemplateJson
			invoiceTemplateJson.put("consignee", lConsignee);
			// add formatted date in invoiceTemplateJson
			invoiceTemplateJson.put("orderDate", simpleDateFormat.format(pOrder.getConfirmedAt()));
			invoiceTemplateJson.put("invoiceDate", simpleDateFormat.format(pShipment.getInvoiceDate()));
			// invoiceTemplateJson.put("dispatchDate",
			// simpleDateFormat.format(pShipment.getShipped_at()));
			invoiceTemplateJson.put("gemInvoiceDate", simpleDateFormat.format(pShipment.getCreateOn()));
			invoiceTemplateJson.put("billingStartDate", simpleDateFormat.format(pShipment.getBillingStartDate()));
			invoiceTemplateJson.put("billingEndDate", simpleDateFormat.format(pShipment.getBillingEndDate()));

			String lParentGemInvoiceNo = "";
			if (StringUtils.isNotBlank(pShipment.getParentGemInvoiceNo()))
				lParentGemInvoiceNo = pShipment.getParentGemInvoiceNo();
			invoiceTemplateJson.put("parentGemInvoiceNo", lParentGemInvoiceNo);
			// add seller registered address's mobile number
			String lSellerRegMobileNo = "";
			if (StringUtils.isNotBlank(pShipment.getSellerRegMobileNo()))
				lSellerRegMobileNo = pShipment.getSellerRegMobileNo();
			invoiceTemplateJson.put("sellerRegMobileNo", lSellerRegMobileNo);

			String sellerTaxInvoiceUrl = ConfigReader.getProperty("FulfilmentBaseURL")
					+ ConfigReader.getProperty("FMT_SELLER_TAX_INVOICE_URL") + pShipment.getEncryptedShipmentNumber();
			invoiceTemplateJson.put("sellerTaxInvoiceUrl", sellerTaxInvoiceUrl);
			invoiceTemplateJson.put("place_of_supply",pShipment.getPlaceOfSupply());
			invoiceTemplateJson.put("place_of_supply_state",pShipment.getPlaceOfSupplyState());
			invoiceTemplateJson.put("pos_gstin",pShipment.getPos_Gstin());
			invoiceTemplateJson.put("supply_type",pShipment.getSupplyType());

			List lAddOnsList = new ArrayList<>();
			List itemList = new ArrayList<>();
			JSONObject itemJson = null;
			BigDecimal totalPrice = new BigDecimal(WorkflowConstants.GEM_ZERO);
			for (int i = 0; i < pShipment.getShipment_items().size(); i++) {
				itemJson = new JSONObject();
				ShipmentItem lShipmentItem = pShipment.getShipment_items().get(i);
				List<OrderItem> lOrderItems = pOrder.getOrderItems();
				OrderItem lOrderItem = null;
				boolean freightIntensive = false;
				for (OrderItem llOrderItem : lOrderItems) {
					if (lShipmentItem.getOrder_item_id().equals(llOrderItem.getItemId())) {
						lOrderItem = llOrderItem;
						for (int i1 = 0; i1 < lShipmentItem.getServiceAddOn().size(); i1++) {
							JSONObject lAddOnJson = new JSONObject();
							lAddOnJson.put("displayName", lShipmentItem.getServiceAddOn().get(i1).getDisplayName());
							lAddOnJson.put("value", lShipmentItem.getServiceAddOn().get(i1).getValue() + "");
							lAddOnJson.put("itemId", lOrderItem.getItemId());
							lAddOnsList.add(lAddOnJson);
						}
						if (lOrderItem.isFrieght_intensive()) {
							freightIntensive = true;
						}
						break;
					}
				}
				BigDecimal itemTotalPriceWithoutFreight = new BigDecimal(0);
				BigDecimal itemTotalPrice = new BigDecimal(0);
				BigDecimal itemFreightTotalFee = lShipmentItem.getFreight().getTotalValue().setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemfreightValue = lShipmentItem.getFreight().getValue().setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemfreightCGST = lShipmentItem.getFreight().getCGST().setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemfreightSGST_UGST_IGST = lShipmentItem.getFreight().getSGST_UGST_IGST().setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemFreightSGST = lShipmentItem.getFreight().getSGST().setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemFreightIGST = lShipmentItem.getFreight().getIGST().setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemFreightUTGST = lShipmentItem.getFreight().getUTGST().setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemfreightCESS = lShipmentItem.getFreight().getCESS().setScale(2,
						BigDecimal.ROUND_HALF_EVEN);

//				BigDecimal itemPricePerUnit = lOrderItem.getUnitPrice().getValue().setScale(2,
//						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemCGST = lShipmentItem.getCGST().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemSGST_IGST_UTGST = lShipmentItem.getSGST().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemSGST = lShipmentItem.getB_sgst().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemIGST = lShipmentItem.getB_igst().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemUTGST = lShipmentItem.getB_utgst().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemCESS = lShipmentItem.getCESS().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				// BigDecimal lQuantity = lShipmentItem.getDispatchedQty().setScale(2,
				// BigDecimal.ROUND_HALF_EVEN);

				totalCESS = totalCESS.add(itemCESS).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				totalCGST = totalCGST.add(itemCGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				totalSGST = totalSGST.add(itemSGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				totalFreightFee = totalFreightFee.add(itemFreightTotalFee).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				// itemTotalPriceWithoutFreight =
				// itemPricePerUnit.multiply(lQuantity).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				itemTotalPrice = itemTotalPriceWithoutFreight.add(itemFreightTotalFee).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				totalPrice = totalPrice.add(itemTotalPrice).setScale(2, BigDecimal.ROUND_HALF_EVEN);

				// add item details in itemJson
				itemJson.put("description", lOrderItem.getTitle());
				//GEMFMT-1787 starts
				if (pOrder.isUberInvoice()) {
					itemJson.put("uberServiceFeeTaxableAmount",
							pShipment.getShipment_items().get(0).getUber().getUberDetails()
									.getUberServiceFeeTaxableAmount().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString()
									+ "");
					itemJson.put("uberServiceFeeGST", pShipment.getShipment_items().get(0).getUber().getUberDetails()
							.getUberServiceFeeGST().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					itemJson.put("uberServiceFeeTotal", pShipment.getShipment_items().get(0).getUber().getUberDetails()
							.getUberServiceFeeTotal().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					itemJson.put("uberServiceFeeTaxRate",
							pShipment.getShipment_items().get(0).getUber().getUberDetails().getUberServiceFeeTaxRate()
									.setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					itemJson.put("uberServiceFeeSACCode",
							pShipment.getShipment_items().get(0).getUber().getUberDetails().getUberServiceFeeSACCode()
									.setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					itemJson.put("uberServiceFeeSGST", pShipment.getShipment_items().get(0).getUber().getUberDetails()
							.getUberServiceSGST().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					itemJson.put("uberServiceFeeRoundingOff",
							pShipment.getShipment_items().get(0).getUber().getUberDetails()
									.getUberServiceFeeRoundingOff().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString()
									+ "");
					itemJson.put("uberDiscount", pShipment.getShipment_items().get(0).getUber().getUberDetails()
							.getUberDiscount().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					itemJson.put("uberOtherAdjustments", pShipment.getShipment_items().get(0).getUber().getUberDetails()
							.getUberOtherAdjustments().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					itemJson.put("uberServiceFeeIGST", pShipment.getShipment_items().get(0).getUber().getUberDetails()
							.getUberServiceIGST().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					itemJson.put("uberServiceFeeCGST", pShipment.getShipment_items().get(0).getUber().getUberDetails()
							.getUberServiceFeeCGST().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					itemJson.put("driverFeeSACCode", pShipment.getShipment_items().get(0).getUber().getDriverDetails()
							.getDriverFeeSACCode().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					itemJson.put("driverFeeTaxRate", pShipment.getShipment_items().get(0).getUber().getDriverDetails()
							.getDriverFeeTaxRate().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					itemJson.put("driverFeeCGST", pShipment.getShipment_items().get(0).getUber().getDriverDetails()
							.getDriverFeeCGST().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					itemJson.put("driverFeeRoundingOff",
							pShipment.getShipment_items().get(0).getUber().getDriverDetails().getDriverFeeRoundinOff()
									.setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					itemJson.put("driverFeeSGST", pShipment.getShipment_items().get(0).getUber().getDriverDetails()
							.getDriverFeeSGST().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					itemJson.put("driverFeeTaxableAmount",
							pShipment.getShipment_items().get(0).getUber().getDriverDetails()
									.getDriverFeeTaxableAmount().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString()
									+ "");
					itemJson.put("driverFeeIGST", pShipment.getShipment_items().get(0).getUber().getDriverDetails()
							.getDriverFeeIGST().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					itemJson.put("driverFeeTotal", pShipment.getShipment_items().get(0).getUber().getDriverDetails()
							.getDriverFeeTotal().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					itemJson.put("driverFeeGST", pShipment.getShipment_items().get(0).getUber().getDriverDetails()
							.getDriverFeeGST().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
				}
				if (lOrderItem.getHsn_code() != null && !lOrderItem.getHsn_code().equalsIgnoreCase("null")) {
					itemJson.put("hsnCode", lOrderItem.getHsn_code());
				} else {
					itemJson.put("hsnCode", "-");
				}
				// itemJson.put("unitPrice", itemPricePerUnit + "");
				// itemJson.put("totalPrice", itemTotalPriceWithoutFreight + "");
				if (lShipmentItem.getOutputData() != null)
					itemJson.put("outputData", lShipmentItem.getOutputData());
				else {
					Specification lOutputData = new Specification();
					lOutputData.setDisplayName("Total");
					lShipmentItem.setOutputData(lOutputData);
					itemJson.put("outputData", lShipmentItem.getOutputData());
				}
				if (lShipmentItem.getInvoicingQuantityParams() != null)
					itemJson.put("invoicingQuantityParams", lShipmentItem.getInvoicingQuantityParams());
				else
					itemJson.put("invoicingQuantityParams", "");

				if (lShipmentItem.getServiceSuppliedQty() != null)
					itemJson.put("serviceSuppliedQty", lShipmentItem.getServiceSuppliedQty());

				itemJson.put("totalPrice",
						(lShipmentItem.getTotalPrice().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString()));
				itemJson.put("totalBaseCost",
						(lShipmentItem.getTotalBaseCost().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString()));
				itemJson.put("cracDeduction",
						(lShipmentItem.getCracDeduction().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString()));
				// add item wise GST related details in itemJson
				itemJson.put("itemCGST", itemCGST.toString() + "");
				itemJson.put("itemSGST", itemSGST.toString() + "");
				itemJson.put("itemIGST", itemIGST.toString() + "");
				itemJson.put("itemUTGST", itemUTGST.toString() + "");
				itemJson.put("itemSGST_IGST_UTGST", itemSGST_IGST_UTGST.toString() + "");
				itemJson.put("itemCESS", itemCESS.toString() + "");
				if (lOrderItem.getUom() != null && !lOrderItem.getUom().equalsIgnoreCase("null")) {
					itemJson.put("itemUom", lOrderItem.getUom());
				} else {
					itemJson.put("itemUom", "");
				}
				if (StringUtils.isNotBlank(lShipmentItem.getAdditionalDetails())) {
					JSONObject lAdditionalDetails = new JSONObject(lShipmentItem.getAdditionalDetails());
					if (lAdditionalDetails != null && lAdditionalDetails.has("gst_uq_name")
							&& !lAdditionalDetails.getString("gst_uq_name").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("gst_uq_name").equalsIgnoreCase("")) {
						itemJson.put("itemUQCCode", lAdditionalDetails.getString("gst_uq_name") + "");
					} else {
						itemJson.put("itemUQCCode", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("taxable_amount")
							&& !lAdditionalDetails.getString("taxable_amount").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("taxable_amount").equalsIgnoreCase("")) {
						itemJson.put("itemTaxableAmount", new BigDecimal(lAdditionalDetails.getString("taxable_amount"))
								.setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					} else {
						itemJson.put("itemTaxableAmount", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("tax_rate")
							&& !lAdditionalDetails.getString("tax_rate").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("tax_rate").equalsIgnoreCase("")) {
						itemJson.put("itemTaxRate", new BigDecimal(lAdditionalDetails.getString("tax_rate"))
								.setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					} else {
						itemJson.put("itemTaxRate", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("cess_rate")
							&& !lAdditionalDetails.getString("cess_rate").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("cess_rate").equalsIgnoreCase("")) {
						itemJson.put("itemCessRate", new BigDecimal(lAdditionalDetails.getString("cess_rate"))
								.setScale(3, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					} else {
						itemJson.put("itemCessRate", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("cess_amount")
							&& !lAdditionalDetails.getString("cess_amount").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("cess_amount").equalsIgnoreCase("")) {
						itemJson.put("itemCessAmount", lAdditionalDetails.getString("cess_amount") + "");
					} else {
						itemJson.put("itemCessAmount", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("cess_in_quantum")
							&& !lAdditionalDetails.getString("cess_in_quantum").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("cess_in_quantum").equalsIgnoreCase("")) {
						itemJson.put("itemCessInQuantum",
								new BigDecimal(lAdditionalDetails.getString("cess_in_quantum"))
										.setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					} else {
						itemJson.put("itemCessInQuantum", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("rounding_off")
							&& !lAdditionalDetails.getString("rounding_off").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("rounding_off").equalsIgnoreCase("")) {
						itemJson.put("roundingOff", new BigDecimal(lAdditionalDetails.getString("rounding_off"))
								.setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					} else {
						itemJson.put("roundingOff", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("sac_code")
							&& !lAdditionalDetails.getString("sac_code").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("sac_code").equalsIgnoreCase("")) {
						itemJson.put("itemSACCode", lAdditionalDetails.getString("sac_code") + "");
					} else {
						itemJson.put("itemSACCode", "");
					}
				} else {
					itemJson.put("itemUQCCode", "");
					itemJson.put("itemTaxableAmount", "");
					itemJson.put("itemTaxRate", "");
					itemJson.put("itemCessRate", "");
					itemJson.put("itemCessInQuantum", "");
					itemJson.put("roundingOff", "");
					itemJson.put("itemSACCode", "");
				}
				// add item wise freight values in itemJson
				itemJson.put("freightIntensive", freightIntensive);
				itemJson.put("itemfreightValue", itemfreightValue.toString() + "");
				itemJson.put("itemfreightSGST", itemFreightSGST.toString());
				itemJson.put("itemfreightIGST", itemFreightIGST.toString());
				itemJson.put("itemfreightUTGST", itemFreightUTGST.toString());
				itemJson.put("itemfreightCGST", itemfreightCGST.toString() + "");
				itemJson.put("itemfreightSGST_UGST_IGST", itemfreightSGST_UGST_IGST.toString() + "");
				itemJson.put("itemfreightCESS", itemfreightCESS.toString() + "");
				itemJson.put("itemFreightTotalFee", itemFreightTotalFee.toString() + "");
				//
				itemJson.put("itemId", lOrderItem.getItemId());
				// add itemJson in itemList
				itemList.add(itemJson);
			}
			// add totalPrice in invoiceTemplate JSON
			invoiceTemplateJson.put("totalPrice", totalPrice + "");
			/* START changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */
			String gstInvoiceOwner = "Buyer";
			if(null != pOrder && null != pOrder.getOtherDetails()) {
				gstInvoiceOwner = pOrder.getOtherDetails().getGstInvoiceOwner();
			}
			invoiceTemplateJson.put("gstInvoiceOwner", gstInvoiceOwner);
			/* END changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */
			// add invoiceTemplateJson in rootMap
			rootMap.put("invoiceTemplate", invoiceTemplateJson);
			// add itemList in rootMap
			rootMap.put("itemList", itemList);
			rootMap.put("addOns", lAddOnsList);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getJSONForTemplate: ", e);
			throw new SystemException("300", e);
		}
		LoggerUtility.printDebugLog(LOGGER, "Leavenig getJSONForTemplate: invoice root map: %s", rootMap);
		return rootMap;
	}

	/**
	 * This method is used to generate the invoice
	 * 
	 * @param pShipment
	 * @param pOrder
	 * @param templateFile
	 * @param folderPath
	 * @param fileName
	 * @throws SystemException
	 * @throws JSONException
	 * @throws CConvertException
	 */
	public static void generateServiceInvoice(Shipment pShipment, Order pOrder, String invoiceTemplatePath,
			String folderPath, String fileName) throws SystemException, JSONException, CConvertException {
		if (logger.isDebugEnabled())
			logger.debug("Entering generateInvoice: " + pShipment.getNumber());
		File invoiceTemplateFile = new File(invoiceTemplatePath);
		String tempString = "";
		StringBuilder sb = new StringBuilder();
		try (FileReader reader = new FileReader(invoiceTemplateFile)) {
			BufferedReader br = new BufferedReader(reader);
			while ((tempString = br.readLine()) != null) {
				sb.append(tempString);
			}
			br.close();
			// call generatePDF method to generate the invoice PDF
			generatePDF(applyTemplate(sb.toString(), getJSONForServiceTemplate(pShipment, pOrder, false)), folderPath,
					fileName, pShipment.getInvoiceDate());
			if (logger.isDebugEnabled())
				logger.debug("Leaving generateInvoice: " + pShipment.getNumber());
		} catch (IOException e) {
			logger.fatal("Exception in generateInvoice: ", e);
			throw new SystemException("300", e);
		}
	}
	
	
	/**
	 * This method is used to prepare the JSON data to process the template
	 * @param pShipment
	 * @param pOrder
	 * @return {@code Map}
	 * @throws SystemException
	 */
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public static Map getRailwayJSONForTemplate(Shipment pShipment, Order pOrder, boolean isPreview) throws SystemException {
		if (logger.isDebugEnabled())
			logger.debug("Entering getRailwayJSONForTemplate: " + pShipment.getNumber());

		HashMap<String, OrderDeliverySlotDetails> lDeliverySlotDetails = new HashMap<>();
		for (OrderItem item : pOrder.getOrderItems()) {
			for (OrderDeliverySlotDetails slot : item.getDeliverySlots()) {
				if (slot != null) {
					lDeliverySlotDetails.put(slot.getId(), slot);
				}
			}
		}
		for (ShipmentItem item : pShipment.getShipment_items()) {
			if (item.getDeliverySlotId() != null) {
				OrderDeliverySlotDetails lSlot = lDeliverySlotDetails.get(item.getDeliverySlotId());
				if (lSlot != null) {
					item.setMarketSlotId(lSlot.getSlotId());
				} else {
					item.setMarketSlotId("-");
				}
			}
		}
		Map<String, Object> rootMap = new HashMap<>();
		JSONObject invoiceTemplateJson = new JSONObject();
		String pattern = "dd-MMM-yyyy";
		JSONObject lBillingAddress = null;
		JSONObject lAccountDetails = null;
		JSONObject lAdditionalDetails = null;
		try {
			lBillingAddress = new JSONObject(pShipment.getBillingAddress());
			lAccountDetails = new JSONObject(pShipment.getAccountDetails());
		} catch (JSONException e1) {
			throw new SystemException("300", new Throwable());
		}
		SimpleDateFormat simpleDateFormat = new SimpleDateFormat(pattern);
		try {
			BigDecimal totalFreightFee = new BigDecimal(0.0);
			BigDecimal totalCESS = new BigDecimal(0.0);
			BigDecimal totalCGST = new BigDecimal(0.0);
			BigDecimal totalSGST = new BigDecimal(0.0);

			Buyer lBuyer = pOrder.getBuyer();
			Seller lSeller = pOrder.getSeller();
			List<Consignee> lListConsignee = pOrder.getConsignees();

			Consignee lConsignee = null;
			for (Consignee llConsignee : lListConsignee) {
				if (pShipment.getConsignee_arx_id().equals(llConsignee.getArx_user_id())) {
					lConsignee = llConsignee;
					break;
				}
				if (lConsignee != null)
					break;
			}
			invoiceTemplateJson.put("isCompositionScheme",
					pShipment.getIsCompositionScheme() != null ? pShipment.getIsCompositionScheme() : false);
			invoiceTemplateJson.put("isUnregisteredSeller",
					pShipment.getIsUnregisteredSeller() != null ? pShipment.getIsUnregisteredSeller() : false);
			invoiceTemplateJson.put("isNormalTaxPayer",
					pShipment.getIsNormalTaxPayer() != null ? pShipment.getIsNormalTaxPayer() : false);
			if (StringUtils.isNotBlank(pShipment.geteInvoiceData())) {
				JSONObject eInvoiceData = new JSONObject(pShipment.geteInvoiceData());
				String lTurnOverAmount = eInvoiceData.optString("turnover", "0.0");
				invoiceTemplateJson.put("turnoverAmount", lTurnOverAmount);
			} else {
				invoiceTemplateJson.put("turnoverAmount", "0.0");
			}
			invoiceTemplateJson.put("declarationType",
					StringUtils.isNotBlank(pShipment.getDeclarationType()) ? pShipment.getDeclarationType() : "");
			// add gem logo path in invoiceTemplateJson
			invoiceTemplateJson.put("gemImageLogoPath", ConfigReader.getProperty("GemLogoPath"));
			// add akam logo path in invoiceTemplateJson
			invoiceTemplateJson.put("akamLogoPath", ConfigReader.getProperty("AkamLogoPath"));
			// add seller details in invoiceTemplateJson
			invoiceTemplateJson.put("seller", lSeller);
			// check billing address details and add into billing address JSON accordingly
			if (!lBillingAddress.has("building"))
				lBillingAddress.put("building", "");
			if (!lBillingAddress.has("flatDoorBlock"))
				lBillingAddress.put("flatDoorBlock", "");
			if (!lBillingAddress.has("roadStreetPost"))
				lBillingAddress.put("roadStreetPost", "");
			if (!lBillingAddress.has("areaLocality"))
				lBillingAddress.put("areaLocality", "");
			if (!lBillingAddress.has("townCityDistrict"))
				lBillingAddress.put("townCityDistrict", "");
			if (!lBillingAddress.has("state"))
				lBillingAddress.put("state", "");
			if (!lBillingAddress.has("pinCode"))
				lBillingAddress.put("pinCode", "");
			if (!lBillingAddress.has("emailId"))
				lBillingAddress.put("emailId", "");
			if (!lBillingAddress.has("mobileNo"))
				lBillingAddress.put("mobileNo", "");
			if (lBillingAddress.has("Gstin"))
				lBillingAddress.put("Gstin", lBillingAddress.get("Gstin"));
			else if (lBillingAddress.has("gstin"))
				lBillingAddress.put("Gstin", lBillingAddress.get("gstin"));
			else if (lBillingAddress.has("GSTIN"))
				lBillingAddress.put("Gstin", lBillingAddress.get("GSTIN"));
			else
				lBillingAddress.put("Gstin", "");
			
			// add billing address details in invoiceTemplateJson
			invoiceTemplateJson.put("billingAddress", lBillingAddress);
			// check account details and add into invoice template JSON accordingly
			if (!lAccountDetails.has("accountNo"))
				lAccountDetails.put("accountNo", "");
			if (!lAccountDetails.has("ifscCode"))
				lAccountDetails.put("ifscCode", "");
			// add account details in invoiceTemplateJson
			invoiceTemplateJson.put("accountDetails", lAccountDetails);
			// add shipment details in invoiceTemplateJson
			invoiceTemplateJson.put("shipment", pShipment);
			// add order details in invoiceTemplateJson
			invoiceTemplateJson.put("order", pOrder);
			// add buyer details in invoiceTemplateJson
			invoiceTemplateJson.put("buyer", lBuyer);
			// add consignee details in invoiceTemplateJson
			invoiceTemplateJson.put("consignee", lConsignee);
			// add formatted date in invoiceTemplateJson
			invoiceTemplateJson.put("orderDate", simpleDateFormat.format(pOrder.getConfirmedAt()));
			invoiceTemplateJson.put("invoiceDate", simpleDateFormat.format(pShipment.getInvoiceDate()));
			invoiceTemplateJson.put("dispatchDate", simpleDateFormat.format(pShipment.getShipped_at()));
			invoiceTemplateJson.put("gemInvoiceDate", simpleDateFormat.format(pShipment.getCreateOn()));
			if (pShipment.getDisplayLotNo() != null) {
				invoiceTemplateJson.put("displayLotNo", pShipment.getDisplayLotNo().toString());
			} else {
				invoiceTemplateJson.put("displayLotNo", false);
			}
			String lParentGemInvoiceNo = "";
			if (StringUtils.isNotBlank(pShipment.getParentGemInvoiceNo()))
				lParentGemInvoiceNo = pShipment.getParentGemInvoiceNo();
			invoiceTemplateJson.put("parentGemInvoiceNo", lParentGemInvoiceNo);
			// add seller registered address's mobile number
			String lSellerRegMobileNo = "";
			if (StringUtils.isNotBlank(pShipment.getSellerRegMobileNo()))
				lSellerRegMobileNo = pShipment.getSellerRegMobileNo();
			invoiceTemplateJson.put("sellerRegMobileNo", lSellerRegMobileNo);
			String sellerTaxInvoiceUrl = ConfigReader.getProperty("FulfilmentBaseURL")
					+ ConfigReader.getProperty("FMT_SELLER_TAX_INVOICE_URL") + pShipment.getEncryptedShipmentNumber();
			invoiceTemplateJson.put("sellerTaxInvoiceUrl", sellerTaxInvoiceUrl);

			List itemList = new ArrayList<>();
			JSONObject itemJson = null;
			BigDecimal totalPrice = new BigDecimal(WorkflowConstants.GEM_ZERO);
			for (int i = 0; i < pShipment.getShipment_items().size(); i++) {
				itemJson = new JSONObject();
				ShipmentItem lShipmentItem = pShipment.getShipment_items().get(i);
				List<OrderItem> lOrderItems = pOrder.getOrderItems();
				OrderItem lOrderItem = null;
				boolean freightIntensive = false;
				for (OrderItem llOrderItem : lOrderItems) {
				if (lShipmentItem.getOrder_item_id().equals(llOrderItem.getItemId())) {
						lOrderItem = llOrderItem;
						if (lOrderItem.isFrieght_intensive()) {
							freightIntensive = true;
						}
						itemJson.put("is_ict_variant", llOrderItem.isIctVariant());
						break;
					}
					lOrderItem = llOrderItem;
					if (lOrderItem.isFrieght_intensive()) {
						freightIntensive = true;
					}
					itemJson.put("is_ict_variant", llOrderItem.isIctVariant());
					break;
				}
				BigDecimal itemTotalPriceWithoutFreight = new BigDecimal(0);
				BigDecimal itemTotalPrice = new BigDecimal(0);

			
				BigDecimal itemPricePerUnit = new BigDecimal(0.0);
			if (StringUtils.isNotBlank(lShipmentItem.getAdditionalDetails())) {
					lAdditionalDetails = new JSONObject(lShipmentItem.getAdditionalDetails());
					if (lAdditionalDetails != null && lAdditionalDetails.has("totalPrice_value")
							&& !lAdditionalDetails.getString("totalPrice_value").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("totalPrice_value").equalsIgnoreCase("")) {
						itemPricePerUnit = BigDecimal.valueOf(lAdditionalDetails.optDouble("totalPrice_value", 0.00d));
					} else {
						itemPricePerUnit = lOrderItem.getUnitPrice().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN);
					}
				} else {
					itemPricePerUnit = lOrderItem.getUnitPrice().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				}
				itemJson.put("description", lOrderItem.getTitle());
				if (StringUtils.isNotBlank(lShipmentItem.getPvcDocumentPath())) {
					itemPricePerUnit = lShipmentItem.getUnitPrice().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN);
					itemJson.put("description", itemJson.optString("description") + " (PVC applicable)");
				}else if (StringUtils.isNotBlank(lShipmentItem.getSvcDocumentPath())){
					
					
					if(itemJson.optString("description").contains("PVC applicable")) {
						itemJson.put("description", itemJson.optString("description").replace("PVC", "PVC and SVC"));
					}else {
						itemJson.put("description", itemJson.optString("description") + " (SVC applicable)");
					}
					
				} 
				BigDecimal itemCGST = lShipmentItem.getCGST().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemSGST_IGST_UTGST = lShipmentItem.getSGST().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemSGST = lShipmentItem.getB_sgst().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemIGST = lShipmentItem.getB_igst().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemUTGST = lShipmentItem.getB_utgst().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemCESS = lShipmentItem.getCESS().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lQuantity = lShipmentItem.getDispatchedQty().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				
				totalCESS = totalCESS.add(itemCESS).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				totalCGST = totalCGST.add(itemCGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				totalSGST = totalSGST.add(itemSGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				//totalFreightFee = totalFreightFee.add(itemFreightTotalFee).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				itemTotalPriceWithoutFreight = itemPricePerUnit.multiply(lQuantity).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				//itemTotalPrice = itemTotalPriceWithoutFreight.add(itemFreightTotalFee).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				//totalPrice = totalPrice.add(itemTotalPrice).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				totalPrice = itemTotalPriceWithoutFreight.setScale(2, BigDecimal.ROUND_HALF_EVEN);
				
				// add item details in itemJson
				
				if (lShipmentItem.getHSNCode() != null && !lShipmentItem.getHSNCode().equalsIgnoreCase("null")) {
					itemJson.put("hsnCode", lShipmentItem.getHSNCode());
				} else {
					itemJson.put("hsnCode", "-");
				}
				
				if (lShipmentItem.getDisplayStaggeredDelivery() != null
						&& lShipmentItem.getDisplayStaggeredDelivery()) {
					itemJson.put("slotId", lShipmentItem.getMarketSlotId());
					invoiceTemplateJson.put("displayLotNo", true);
				} else {
					itemJson.put("slotId", "-");
				}
				
				if (lShipmentItem.getExpected_delivery_date() != null)
					itemJson.put("expectedDeliveryDate",
							simpleDateFormat.format(lShipmentItem.getExpected_delivery_date()));
				else
					itemJson.put("expectedDeliveryDate", "");
				itemJson.put("suppliedQty", lShipmentItem.getDispatchedQty());
				itemJson.put("unitPrice", itemPricePerUnit + "");
				itemJson.put("totalPrice", itemTotalPriceWithoutFreight + "");
				// add item wise GST related details in itemJson
				itemJson.put("itemCGST", itemCGST + "");
				itemJson.put("itemSGST", itemSGST + "");
				itemJson.put("itemIGST", itemIGST + "");
				itemJson.put("itemUTGST", itemUTGST + "");
				itemJson.put("itemSGST_IGST_UTGST", itemSGST_IGST_UTGST + "");
				itemJson.put("itemCESS", itemCESS + "");
				itemJson.put("itemUom", lOrderItem.getUom());
				if (StringUtils.isNotBlank(lShipmentItem.getAdditionalDetails())) {
					lAdditionalDetails = new JSONObject(lShipmentItem.getAdditionalDetails());
					if (lAdditionalDetails != null && lAdditionalDetails.has("gst_uq_name")
							&& !lAdditionalDetails.getString("gst_uq_name").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("gst_uq_name").equalsIgnoreCase("")) {
						itemJson.put("itemUQCCode", lAdditionalDetails.getString("gst_uq_name") + "");
					} else {
						itemJson.put("itemUQCCode", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("taxable_amount")
							&& !lAdditionalDetails.getString("taxable_amount").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("taxable_amount").equalsIgnoreCase("")) {
						itemJson.put("itemTaxableAmount", lAdditionalDetails.getString("taxable_amount") + "");
					} else {
						itemJson.put("itemTaxableAmount", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("tax_rate")
							&& !lAdditionalDetails.getString("tax_rate").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("tax_rate").equalsIgnoreCase("")) {
						itemJson.put("itemTaxRate", lAdditionalDetails.getString("tax_rate") + "");
					} else {
						itemJson.put("itemTaxRate", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("cess_rate")
							&& !lAdditionalDetails.getString("cess_rate").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("cess_rate").equalsIgnoreCase("")) {
						itemJson.put("itemCessRate", lAdditionalDetails.getString("cess_rate") + "");
					} else {
						itemJson.put("itemCessRate", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("cess_in_quantum")
							&& !lAdditionalDetails.getString("cess_in_quantum").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("cess_in_quantum").equalsIgnoreCase("")) {
						itemJson.put("itemCessInQuantum", lAdditionalDetails.getString("cess_in_quantum") + "");
					} else {
						itemJson.put("itemCessInQuantum", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("cess_amount")
							&& !lAdditionalDetails.getString("cess_amount").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("cess_amount").equalsIgnoreCase("")) {
						itemJson.put("itemCessAmount", lAdditionalDetails.getString("cess_amount") + "");
					} else {
						itemJson.put("itemCessAmount", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("rounding_off")
							&& !lAdditionalDetails.getString("rounding_off").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("rounding_off").equalsIgnoreCase("")) {
						itemJson.put("roundingOff", lAdditionalDetails.getString("rounding_off") + "");
					} else {
						itemJson.put("roundingOff", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("unconditional_discount")
							&& !lAdditionalDetails.getString("unconditional_discount").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("unconditional_discount").equalsIgnoreCase("")) {
						itemJson.put("unconditionalDiscount", lAdditionalDetails.getString("unconditional_discount") + "");
					} else {
						itemJson.put("unconditionalDiscount", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("packing_charges")
							&& !lAdditionalDetails.getString("packing_charges").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("packing_charges").equalsIgnoreCase("")) {
						itemJson.put("packingCharges", lAdditionalDetails.getString("packing_charges") + "");
					} else {
						itemJson.put("packingCharges", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("excise_duty_rate")
							&& !lAdditionalDetails.getString("excise_duty_rate").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("excise_duty_rate").equalsIgnoreCase("")) {
						itemJson.put("exciseDutyRate", lAdditionalDetails.getString("excise_duty_rate") + "");
					} else {
						itemJson.put("exciseDutyRate", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("forwarding_charges")
							&& !lAdditionalDetails.getString("forwarding_charges").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("forwarding_charges").equalsIgnoreCase("")) {
						itemJson.put("forwardingCharges", lAdditionalDetails.getString("forwarding_charges") + "");
					} else {
						itemJson.put("forwardingCharges", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("freight")
							&& !lAdditionalDetails.getString("freight").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("freight").equalsIgnoreCase("")) {
						itemJson.put("freightRate", lAdditionalDetails.getString("freight") + "");
					} else {
						itemJson.put("freightRate", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("sales_tax_rate")
							&& !lAdditionalDetails.getString("sales_tax_rate").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("sales_tax_rate").equalsIgnoreCase("")) {
						itemJson.put("salesTaxRate", lAdditionalDetails.getString("sales_tax_rate") + "");
					} else {
						itemJson.put("salesTaxRate", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("gst_rate")
							&& !lAdditionalDetails.getString("gst_rate").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("gst_rate").equalsIgnoreCase("")) {
						itemJson.put("gstOnFreight", lAdditionalDetails.getString("gst_rate") + "");
					} else {
						itemJson.put("gstOnFreight", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("other_charges_I")
							&& !lAdditionalDetails.getString("other_charges_I").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("other_charges_I").equalsIgnoreCase("")) {
						itemJson.put("otherChargesI", lAdditionalDetails.getString("other_charges_I") + "");
					} else {
						itemJson.put("otherChargesI", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has("other_charges_II")
							&& !lAdditionalDetails.getString("other_charges_II").equalsIgnoreCase("null")
							&& !lAdditionalDetails.getString("other_charges_II").equalsIgnoreCase("")) {
						itemJson.put("otherChargesII", lAdditionalDetails.getString("other_charges_II") + "");
					} else {
						itemJson.put("otherChargesII", "");
					}
				} else {
					itemJson.put("itemUQCCode", "");
					itemJson.put("itemTaxableAmount", "");
					itemJson.put("itemTaxRate", "");
					itemJson.put("itemCessRate", "");
					itemJson.put("itemCessInQuantum", "");
					itemJson.put("itemCessAmount", "");
					itemJson.put("roundingOff", "");
					itemJson.put("unconditional_discount", "");
					itemJson.put("packing_charges", "");
					itemJson.put("excise_duty_rate", "");
					itemJson.put("forwarding_charges", "");
					itemJson.put("freight", "");
					itemJson.put("sales_tax_rate", "");
					itemJson.put("gst_rate", "");
					itemJson.put("other_charges_I", "");
					itemJson.put("other_charges_II", "");				}
				// add itemJson in itemList
				itemList.add(itemJson);
			}
			// add totalPrice in invoiceTemplate JSON
			invoiceTemplateJson.put("totalPrice", totalPrice + "");
			// QRCode start
			String lQRCodeFilePathString = null;
			if (!isPreview) {
				StringBuilder lQRCodeText = new StringBuilder();
				lQRCodeText.append("GeM Order Number: ");
				lQRCodeText.append(pOrder.getNumber());
				lQRCodeText.append("\n");
				lQRCodeText.append("GeM Invoice Number: ");
				lQRCodeText.append(pShipment.getGemInvoiceNo());
				lQRCodeText.append("\n");
				lQRCodeText.append("Please login to GeM portal for further action ");
				lQRCodeText.append(ConfigReader.getProperty("LOGISTICS_QR_CODE_URL"));
				JSONObject lDataJson = new JSONObject();
				lDataJson.put("contract_number", pOrder.getNumber());
				lDataJson.put("shipment_number", pShipment.getNumber());
				String lPdfstorepath = ConfigReader.getProperty("NAS_QR_CODE_STORAGE_PATH");
				String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
				Calendar calendar = new GregorianCalendar();
				calendar.setTime(pShipment.getInvoiceDate());
				String year = String.valueOf(calendar.get(Calendar.YEAR));
			//	int lYear = Calendar.getInstance().get(Calendar.YEAR);
				String lQRCodeFileStoragePath = basePath+year+lPdfstorepath;
			//	String lQRCodeFileStoragePath = ConfigReader.getProperty("QR_CODE_STORAGE_PATH");
				String lQRCodeFileName = pShipment.getNumber();
				String lQRCodeFileType = "png";
				StringBuilder lQRCodeFilePath = new StringBuilder();
				lQRCodeFilePath.append(lQRCodeFileStoragePath);
				lQRCodeFilePath.append(StringUtils.getDirectoryStructureByDate(pShipment.getInvoiceDate()));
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
				// QRCode for Dispatch Slip start
				StringBuilder lQRCodeForDispatchSlipFilePath = new StringBuilder();
				lQRCodeForDispatchSlipFilePath.append(lQRCodeFileStoragePath);
				lQRCodeForDispatchSlipFilePath
						.append(StringUtils.getDirectoryStructureByDate(pShipment.getInvoiceDate()));
				lQRCodeForDispatchSlipFilePath.append(lQRCodeFileName);
				lQRCodeForDispatchSlipFilePath.append(File.separator);
				lQRCodeForDispatchSlipFilePath.append(lQRCodeFileName);
				lQRCodeForDispatchSlipFilePath.append("_dispatchslip");
				lQRCodeForDispatchSlipFilePath.append(".");
				lQRCodeForDispatchSlipFilePath.append(lQRCodeFileType);
				File lQRCodeForDispatchSlipFile = new File(lQRCodeForDispatchSlipFilePath.toString());
				QRCodeUtility.createQRImage(lQRCodeForDispatchSlipFile, lQRCodeText.toString(), 250, lQRCodeFileType);
				// QRCode for Dispatch Slip end
			}
			// QRCode end
			// add QRCode in invoiceTemplate JSON
			invoiceTemplateJson.put("qrCodePath", lQRCodeFilePathString != null ? lQRCodeFilePathString : "");
			/* START changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */
			String gstInvoiceOwner = "Buyer";
			if(null != pOrder && null != pOrder.getOtherDetails()) {
				gstInvoiceOwner = pOrder.getOtherDetails().getGstInvoiceOwner();
			}
			invoiceTemplateJson.put("gstInvoiceOwner", gstInvoiceOwner);
			/* END changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */
			// add invoiceTemplateJson in rootMap
			rootMap.put("invoiceTemplate", invoiceTemplateJson);
			// add itemList in rootMap
			rootMap.put("itemList", itemList);
		} catch (Exception e) {
			logger.fatal("Exception in getRailwayJSONForTemplate: ", e);
			throw new SystemException("300", e);
		}
		if (logger.isDebugEnabled())
			logger.debug("Leavenig getRailwayJSONForTemplate: invoice root map: " + rootMap);
		return rootMap;
	}
	
	/**
	 * This method is used to generate the invoice
	 * @param pShipment
	 * @param pOrder
	 * @param templateFile
	 * @param folderPath
	 * @param fileName
	 * @throws SystemException
	 * @throws JSONException
	 * @throws CConvertException
	 */
	public static void generateRailwayInvoice(Shipment pShipment, Order pOrder, String invoiceTemplatePath, String folderPath,
			String fileName) throws SystemException, JSONException, CConvertException {
		if (logger.isDebugEnabled())
			logger.debug("Entering generateRailwayInvoice: " + pShipment.getNumber());
		File invoiceTemplateFile = new File(invoiceTemplatePath);
		String tempString = "";
		StringBuilder sb = new StringBuilder();
		try (FileReader reader = new FileReader(invoiceTemplateFile)) {
			BufferedReader br = new BufferedReader(reader);
			while ((tempString = br.readLine()) != null) {
				sb.append(tempString);
			}
			br.close();
			// call generatePDF method to generate the invoice PDF
			generatePDF(applyTemplate(sb.toString(), getRailwayJSONForTemplate(pShipment, pOrder, false)), folderPath, fileName,
					pShipment.getInvoiceDate());
			if (logger.isDebugEnabled())
				logger.debug("Leaving generateRailwayInvoice: " + pShipment.getNumber());
		} catch (IOException e) {
			logger.fatal("Exception in generateRailwayInvoice: ", e);
			throw new SystemException("300", e);
		}
	}


}
