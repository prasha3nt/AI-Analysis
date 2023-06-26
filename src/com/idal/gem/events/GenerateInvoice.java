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

import com.idal.gem.constants.LiteralConstants;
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

	private static final Logger LOGGER = LogManager.getLogger(GenerateInvoice.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in execute :: WFEntity Details :: " + pEntity);
		}
		try {
			Shipment lShipment = (Shipment) pEntity;
			String orderNumber = lShipment.getOrder_number();
			IOrderService lOrderService = new OrderServiceImpl();
			Order lOrder = lOrderService.getOrder(orderNumber);
			String invoiceTemplatePath = ConfigReader.getProperty(LiteralConstants.INVOICE_TEMPLATE_PATH);
			String lPdfstorepath = ConfigReader.getProperty(LiteralConstants.NAS_PDF_STORE_PATH);
			String basePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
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
			LOGGER.fatal("Exception in GenereateInvoice Event", e);
			throw new SystemException("300", e);
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving execute from GenerateInvoice execute: ");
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
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering generateInvoice: " + pShipment.getNumber());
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
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("Leaving generateInvoice: " + pShipment.getNumber());
		} catch (IOException e) {
			LOGGER.fatal("Exception in generateInvoice: ", e);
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
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering getJSONForTemplate: " + pShipment.getNumber());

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
		String pattern = WorkflowConstants.DATE_PATTERN;
		JSONObject lBillingAddress = null;
		JSONObject lAccountDetails = null;
		JSONObject lAdditionalDetails = null;
		//GEMFMT-2627
		JSONObject lOrderAdditionalDetails = null;
		try {
			lBillingAddress = new JSONObject(pShipment.getBillingAddress());
			lAccountDetails = new JSONObject(pShipment.getAccountDetails());
		} catch (JSONException e1) {
			throw new SystemException("300", new Throwable());
		}
		SimpleDateFormat simpleDateFormat = new SimpleDateFormat(pattern);
		try {
			BigDecimal totalFreightFee = BigDecimal.valueOf(0.0);
			BigDecimal totalCESS = BigDecimal.valueOf(0.0);
			BigDecimal totalCGST = BigDecimal.valueOf(0.0);
			BigDecimal totalSGST = BigDecimal.valueOf(0.0);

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
			invoiceTemplateJson.put(WorkflowConstants.IS_COMPOSITION_SCHEME,
					pShipment.getIsCompositionScheme() != null ? pShipment.getIsCompositionScheme() : false);
			invoiceTemplateJson.put(WorkflowConstants.IS_UNREGISTERED_SELLER,
					pShipment.getIsUnregisteredSeller() != null ? pShipment.getIsUnregisteredSeller() : false);
			invoiceTemplateJson.put(WorkflowConstants.IS_NORMAL_TAX_PAYER,
					pShipment.getIsNormalTaxPayer() != null ? pShipment.getIsNormalTaxPayer() : false);
			if (StringUtils.isNotBlank(pShipment.geteInvoiceData())) {
				JSONObject eInvoiceData = new JSONObject(pShipment.geteInvoiceData());
				String lTurnOverAmount = eInvoiceData.optString(WorkflowConstants.TURNOVER, "0.0");
				invoiceTemplateJson.put(WorkflowConstants.TURNOVER_AMOUNT, lTurnOverAmount);
			} else {
				invoiceTemplateJson.put(WorkflowConstants.TURNOVER_AMOUNT, "0.0");
			}
			invoiceTemplateJson.put(WorkflowConstants.DECLARATION_TYPE,
					StringUtils.isNotBlank(pShipment.getDeclarationType()) ? pShipment.getDeclarationType() : "");
			// add gem logo path in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.GEM_IMAGE_LOGO_PATH, ConfigReader.getProperty(WorkflowConstants.GEM_LOGO_PATH));
			// add akam logo path in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.AKAM_LOGO_PATH, ConfigReader.getProperty(WorkflowConstants.AKAM_LOGO_PATH_1));
			// add seller details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.SELLER_LOWERCASE, lSeller);
			// check billing address details and add into billing address JSON accordingly
			if (!lBillingAddress.has(WorkflowConstants.BUILDING))
				lBillingAddress.put(WorkflowConstants.BUILDING, "");
			if (!lBillingAddress.has(WorkflowConstants.FLAT_DOOR_BLOCK))
				lBillingAddress.put(WorkflowConstants.FLAT_DOOR_BLOCK, "");
			if (!lBillingAddress.has(WorkflowConstants.ROAD_STREET_POST))
				lBillingAddress.put(WorkflowConstants.ROAD_STREET_POST, "");
			if (!lBillingAddress.has(WorkflowConstants.AREA_LOCALITY))
				lBillingAddress.put(WorkflowConstants.AREA_LOCALITY, "");
			if (!lBillingAddress.has(WorkflowConstants.TOWN_CITY_DISTRICT))
				lBillingAddress.put(WorkflowConstants.TOWN_CITY_DISTRICT, "");
			if (!lBillingAddress.has(WorkflowConstants.STATE))
				lBillingAddress.put(WorkflowConstants.STATE, "");
			if (!lBillingAddress.has(WorkflowConstants.PINCODE_1))
				lBillingAddress.put(WorkflowConstants.PINCODE_1, "");
			if (!lBillingAddress.has(WorkflowConstants.EMAILID))
				lBillingAddress.put(WorkflowConstants.EMAILID, "");
			if (!lBillingAddress.has(WorkflowConstants.MOBILE_NO))
				lBillingAddress.put(WorkflowConstants.MOBILE_NO, "");
			if (lBillingAddress.has(WorkflowConstants.GSTIN_1))
				lBillingAddress.put(WorkflowConstants.GSTIN_1, lBillingAddress.get(WorkflowConstants.GSTIN_1));
			else if (lBillingAddress.has(WorkflowConstants.GSTIN_LOWERCASE))
				lBillingAddress.put(WorkflowConstants.GSTIN_1, lBillingAddress.get(WorkflowConstants.GSTIN_LOWERCASE));
			else if (lBillingAddress.has(WorkflowConstants.GSTIN))
				lBillingAddress.put(WorkflowConstants.GSTIN_1, lBillingAddress.get(WorkflowConstants.GSTIN));
			else
				lBillingAddress.put(WorkflowConstants.GSTIN_1, "");

			// add billing address details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.BILLING_ADDRESS, lBillingAddress);
			// check account details and add into invoice template JSON accordingly
			if (!lAccountDetails.has(WorkflowConstants.ACCOUNT_NO))
				lAccountDetails.put(WorkflowConstants.ACCOUNT_NO, "");
			if (!lAccountDetails.has(WorkflowConstants.IFSC_CODE))
				lAccountDetails.put(WorkflowConstants.IFSC_CODE, "");
			// add account details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.ACCOUNT_DETAILS, lAccountDetails);
			// add shipment details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.SHIPMENT, pShipment);
			// add order details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.ORDER, pOrder);
			// add buyer details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.BUYER_LOWERCASE, lBuyer);
			// add consignee details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.CONSIGNEE, lConsignee);
			// add formatted date in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.ORDER_DATE, simpleDateFormat.format(pOrder.getConfirmedAt()));
			invoiceTemplateJson.put(WorkflowConstants.INVOICE_DATE, simpleDateFormat.format(pShipment.getInvoiceDate()));
			invoiceTemplateJson.put(WorkflowConstants.DISPATCH_DATE, simpleDateFormat.format(pShipment.getShipped_at()));
			invoiceTemplateJson.put(WorkflowConstants.GEM_INVOICE_DATE, simpleDateFormat.format(pShipment.getCreateOn()));
			if (pShipment.getDisplayLotNo() != null) {
				invoiceTemplateJson.put(WorkflowConstants.DISPLAY_LOT_NO, pShipment.getDisplayLotNo().toString());
			} else {
				invoiceTemplateJson.put(WorkflowConstants.DISPLAY_LOT_NO, false);
			}
			String lParentGemInvoiceNo = "";
			if (StringUtils.isNotBlank(pShipment.getParentGemInvoiceNo()))
				lParentGemInvoiceNo = pShipment.getParentGemInvoiceNo();
			invoiceTemplateJson.put(WorkflowConstants.PARENT_GEM_INVOICE_NO, lParentGemInvoiceNo);
			// add seller registered address's mobile number
			String lSellerRegMobileNo = "";
			if (StringUtils.isNotBlank(pShipment.getSellerRegMobileNo()))
				lSellerRegMobileNo = pShipment.getSellerRegMobileNo();
			invoiceTemplateJson.put(WorkflowConstants.SELLER_REG_MOBILE_NO, lSellerRegMobileNo);
			String sellerTaxInvoiceUrl = ConfigReader.getProperty(WorkflowConstants.FULFILMENT_BASE_URL)
					+ ConfigReader.getProperty(WorkflowConstants.FMT_SELLER_TAX_INVOICE_URL) + pShipment.getEncryptedShipmentNumber();
			invoiceTemplateJson.put(WorkflowConstants.SELLER_TAX_INVOICE_URL, sellerTaxInvoiceUrl);
			//GEMFMT-2627 starts
			String lDeliveryInstructions = LiteralConstants.NA;
			if (StringUtils.isNotBlank(pOrder.getAdditionalDetails())) {
				lOrderAdditionalDetails = new JSONObject(pOrder.getAdditionalDetails());
				if (StringUtils.isNotBlank(lOrderAdditionalDetails.optString(LiteralConstants.DELIVERY_INSTRUCTIONS))) {
					lDeliveryInstructions = lOrderAdditionalDetails.optString(LiteralConstants.DELIVERY_INSTRUCTIONS);
				}
			}
			invoiceTemplateJson.put("deliveryInstructions", lDeliveryInstructions);
			//GEMFMT-2627 ends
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
						itemJson.put(WorkflowConstants.IS_ICT_VARIANT, llOrderItem.isIctVariant());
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
					itemJson.put(WorkflowConstants.DESCRIPTION, lOrderItem.getTitle() + " (PVC applicable)");
				} else {
					itemJson.put(WorkflowConstants.DESCRIPTION, lOrderItem.getTitle());
				}
				/* END changes for  GEMFMT-1517 */
				if (StringUtils.isNotBlank(lShipmentItem.getAdditionalDetails())) {
					lAdditionalDetails = new JSONObject(lShipmentItem.getAdditionalDetails());
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.SVC_DETAILS)
							&& !lAdditionalDetails.getString(WorkflowConstants.SVC_DETAILS).equalsIgnoreCase(LiteralConstants.NULL)
								&& !lAdditionalDetails.getString(WorkflowConstants.SVC_DETAILS).equalsIgnoreCase("")) {
						itemPricePerUnit = lShipmentItem.getUnitPrice().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN);
					}
				}
				/* END changes for  GEMFMT-1517 */
				BigDecimal itemCGST = lShipmentItem.getCGST().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemSGST_IGST_UTGST = lShipmentItem.getSGST().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemSGST = lShipmentItem.getB_sgst().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemIGST = lShipmentItem.getB_igst().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemUTGST = lShipmentItem.getB_utgst().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemCESS = lShipmentItem.getCESS().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lQuantity = lShipmentItem.getDispatchedQty();// GEMFMT-2371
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
					itemJson.put(WorkflowConstants.SLOT_ID, lShipmentItem.getMarketSlotId());
					invoiceTemplateJson.put(WorkflowConstants.DISPLAY_LOT_NO, true);
				} else {
					itemJson.put(WorkflowConstants.SLOT_ID, "-");
				}
				if (lShipmentItem.getHSNCode() != null && !lShipmentItem.getHSNCode().equalsIgnoreCase(LiteralConstants.NULL)) {
					itemJson.put(WorkflowConstants.HSN_CODE, lShipmentItem.getHSNCode());
				} else {
					itemJson.put(WorkflowConstants.HSN_CODE, "-");
				}
				if (lShipmentItem.getExpected_delivery_date() != null)
					itemJson.put(WorkflowConstants.EXPECTED_DELIVERY_DATE,
							simpleDateFormat.format(lShipmentItem.getExpected_delivery_date()));
				else
					itemJson.put(WorkflowConstants.EXPECTED_DELIVERY_DATE, "");
				itemJson.put(LiteralConstants.SUPPLIED_QTY, lShipmentItem.getDispatchedQty());
				itemJson.put(LiteralConstants.UNIT_PRICE, itemPricePerUnit + "");
				itemJson.put(WorkflowConstants.TOTAL_PRICE, itemTotalPriceWithoutFreight + "");
				// add item wise GST related details in itemJson
				itemJson.put(WorkflowConstants.ITEM_CGST, itemCGST + "");
				itemJson.put(WorkflowConstants.ITEM_SGST, itemSGST + "");
				itemJson.put(WorkflowConstants.ITEM_IGST, itemIGST + "");
				itemJson.put(WorkflowConstants.ITEM_UTGST, itemUTGST + "");
				itemJson.put(WorkflowConstants.ITEM_SGST_IGST_UTGST, itemSGST_IGST_UTGST + "");
				itemJson.put(WorkflowConstants.ITEM_CESS, itemCESS + "");
				// add item wise freight values in itemJson
				itemJson.put("directFreightIntensive", lShipmentItem.isDirectFreightIntensive());
				itemJson.put(LiteralConstants.FREIGHT_INTENSIVE, freightIntensive);
				itemJson.put(LiteralConstants.ITEM_FREIGHT_VALUE, itemfreightValue + "");
				itemJson.put(LiteralConstants.ITEM_FREIGHT_SGST, itemFreightSGST);
				itemJson.put(LiteralConstants.ITEM_FREIGHT_IGST, itemFreightIGST);
				itemJson.put(LiteralConstants.ITEM_FREIGHT_UTGST, itemFreightUTGST);
				itemJson.put(LiteralConstants.ITEM_FREIGHT_CGST, itemfreightCGST + "");
				itemJson.put(LiteralConstants.ITEM_FREIGHT_SGST_UGST_IGST, itemfreightSGST_UGST_IGST + "");
				itemJson.put(LiteralConstants.ITEM_FREIGHT_CESS, itemfreightCESS + "");
				itemJson.put(LiteralConstants.ITEM_FREIGHT_TOTAL_FEE, itemFreightTotalFee + "");
				itemJson.put(WorkflowConstants.ITEM_UOM, lOrderItem.getUom());
				if (StringUtils.isNotBlank(lShipmentItem.getAdditionalDetails())) {
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.GST_UQ_NAME)
							&& !lAdditionalDetails.getString(WorkflowConstants.GST_UQ_NAME).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.GST_UQ_NAME).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ITEM_UQC_CODE, lAdditionalDetails.getString(WorkflowConstants.GST_UQ_NAME) + "");
					} else {
						itemJson.put(WorkflowConstants.ITEM_UQC_CODE, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.TAXABLE_AMOUNT)
							&& !lAdditionalDetails.getString(WorkflowConstants.TAXABLE_AMOUNT).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.TAXABLE_AMOUNT).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ITEM_TAXABLE_AMOUNT, lAdditionalDetails.getString(WorkflowConstants.TAXABLE_AMOUNT) + "");
					} else {
						itemJson.put(WorkflowConstants.ITEM_TAXABLE_AMOUNT, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.TAX_RATE)
							&& !lAdditionalDetails.getString(WorkflowConstants.TAX_RATE).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.TAX_RATE).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ITEM_TAX_RATE, lAdditionalDetails.getString(WorkflowConstants.TAX_RATE) + "");
					} else {
						itemJson.put(WorkflowConstants.ITEM_TAX_RATE, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.CESS_RATE)
							&& !lAdditionalDetails.getString(WorkflowConstants.CESS_RATE).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.CESS_RATE).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ITEM_CESS_RATE, lAdditionalDetails.getString(WorkflowConstants.CESS_RATE) + "");
					} else {
						itemJson.put(WorkflowConstants.ITEM_CESS_RATE, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.CESS_IN_QUANTUM)
							&& !lAdditionalDetails.getString(WorkflowConstants.CESS_IN_QUANTUM).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.CESS_IN_QUANTUM).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ITEM_CESS_IN_QUANTUM, lAdditionalDetails.getString(WorkflowConstants.CESS_IN_QUANTUM) + "");
					} else {
						itemJson.put(WorkflowConstants.ITEM_CESS_IN_QUANTUM, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.CESS_AMOUNT)
							&& !lAdditionalDetails.getString(WorkflowConstants.CESS_AMOUNT).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.CESS_AMOUNT).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ITEM_CESS_AMOUNT, lAdditionalDetails.getString(WorkflowConstants.CESS_AMOUNT) + "");
					} else {
						itemJson.put(WorkflowConstants.ITEM_CESS_AMOUNT, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.ROUNDING_OFF)
							&& !lAdditionalDetails.getString(WorkflowConstants.ROUNDING_OFF).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.ROUNDING_OFF).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ROUNDING_OFF_1, lAdditionalDetails.getString(WorkflowConstants.ROUNDING_OFF) + "");
					} else {
						itemJson.put(WorkflowConstants.ROUNDING_OFF_1, "");
					}
					/* START changes for GEMFMT-1517 */
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.SVC_DETAILS)
							&& !lAdditionalDetails.getString(WorkflowConstants.SVC_DETAILS).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.SVC_DETAILS).equalsIgnoreCase("")) {
						itemJson.put("isSvcEnabled", true + "");
					} else {
						itemJson.put("isSvcEnabled", false);
					}
					/* END changes for GEMFMT-1517 */

				} else {
					itemJson.put(WorkflowConstants.ITEM_UQC_CODE, "");
					itemJson.put(WorkflowConstants.ITEM_TAXABLE_AMOUNT, "");
					itemJson.put(WorkflowConstants.ITEM_TAX_RATE, "");
					itemJson.put(WorkflowConstants.ITEM_CESS_RATE, "");
					itemJson.put(WorkflowConstants.ITEM_CESS_IN_QUANTUM, "");
					itemJson.put(WorkflowConstants.ITEM_CESS_AMOUNT, "");
					itemJson.put(WorkflowConstants.ROUNDING_OFF_1, "");
				}
				// add itemJson in itemList
				itemList.add(itemJson);
			}
			// add totalPrice in invoiceTemplate JSON
			invoiceTemplateJson.put(WorkflowConstants.TOTAL_PRICE, totalPrice + "");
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
				lDataJson.put(LiteralConstants.CONTRACT_NUMBER, pOrder.getNumber());
				lDataJson.put(WorkflowConstants.SHIPMENT_NUMBER, pShipment.getNumber());
				String lPdfstorepath = ConfigReader.getProperty(LiteralConstants.NAS_QR_CODE_STORAGE_PATH);
				String basePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
				Calendar calendar = new GregorianCalendar();
				calendar.setTime(pShipment.getInvoiceDate());
				String year = String.valueOf(calendar.get(Calendar.YEAR));
				String lQRCodeFileStoragePath = basePath + year + lPdfstorepath;
				String lQRCodeFileName = pShipment.getNumber();
				String lQRCodeFileType = LiteralConstants.FILE_TYPE_PNG;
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
			invoiceTemplateJson.put(LiteralConstants.QR_CODE_PATH, lQRCodeFilePathString != null ? lQRCodeFilePathString : "");
			// add invoiceTemplateJson in rootMap
			/*
			 * START changes for GEMFMT-2259 - buyer/ consignee details under bill to
			 * section of the invoice
			 */
			String gstInvoiceOwner = WorkflowConstants.BUYER;
			if (null != pOrder && null != pOrder.getOtherDetails()) {
				gstInvoiceOwner = pOrder.getOtherDetails().getGstInvoiceOwner();
			}
			invoiceTemplateJson.put(WorkflowConstants.GST_INVOICE_OWNER, gstInvoiceOwner);
			/*
			 * END changes for GEMFMT-2259 - buyer/ consignee details under bill to section
			 * of the invoice
			 */
			rootMap.put(WorkflowConstants.INVOICE_TEMPLATE, invoiceTemplateJson);
			// add itemList in rootMap
			rootMap.put(WorkflowConstants.ITEM_LIST, itemList);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getJSONForTemplate: ", e);
			throw new SystemException("300", e);
		}
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leavenig getJSONForTemplate: invoice root map: " + rootMap);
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
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering applyTemplate: ");
		if (StringUtils.isEmpty(templateContent) || rootMap == null)
			return null;
		String updatedTemplateContent = null;
		try {
			Configuration config = new Configuration(Configuration.VERSION_2_3_23);
			Template template = new Template("INVOICE_TEMPLATE", new StringReader(templateContent), config);
			Writer out = new StringWriter();
			template.process(rootMap, out);
			updatedTemplateContent = out.toString();
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("Leaving applyTemplate: ");
		} catch (IOException | TemplateException e) {
			LOGGER.fatal("Exception in applyTemplate: ", e);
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
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering generatePDF: ");
		String fontPath = ConfigReader.getProperty(LiteralConstants.PDF_FONT_PATH);
		String fileBaseURL = ConfigReader.getProperty(LiteralConstants.FILE_BASE_URL);
		CYaHPConverter converter = null;
		List headerFooterList = new ArrayList();
		Map properties = new HashMap();
		properties.put(IHtmlToPdfTransformer.PDF_RENDERER_CLASS, IHtmlToPdfTransformer.FLYINGSAUCER_PDF_RENDERER);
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
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("PDF file successfully created and saved at : " + pdfFilePath);
		} catch (IOException e) {
			LOGGER.fatal("Exception in generatePDF: ", e);
			throw new SystemException("300", e);
		} finally {
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("Leaving generatePDF: ");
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
	public static Map getJSONForServiceTemplate(Shipment pShipment, Order pOrder)
			throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering getJSONForTemplate: %s", pShipment.getNumber());
		Map<String, Object> rootMap = new HashMap<>();
		JSONObject invoiceTemplateJson = new JSONObject();
		String pattern = WorkflowConstants.DATE_PATTERN;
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
			BigDecimal totalFreightFee = new BigDecimal(WorkflowConstants.GEM_ZERO);
			BigDecimal totalCESS = new BigDecimal(WorkflowConstants.GEM_ZERO);
			BigDecimal totalCGST = new BigDecimal(WorkflowConstants.GEM_ZERO);
			BigDecimal totalSGST = new BigDecimal(WorkflowConstants.GEM_ZERO);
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
			invoiceTemplateJson.put(WorkflowConstants.IS_COMPOSITION_SCHEME,
					pShipment.getIsCompositionScheme() != null ? pShipment.getIsCompositionScheme() : false);
			invoiceTemplateJson.put(WorkflowConstants.IS_UNREGISTERED_SELLER,
					pShipment.getIsUnregisteredSeller() != null ? pShipment.getIsUnregisteredSeller() : false);
			invoiceTemplateJson.put(WorkflowConstants.IS_NORMAL_TAX_PAYER,
					pShipment.getIsNormalTaxPayer() != null ? pShipment.getIsNormalTaxPayer() : false);
			// GEMFMT-1787
			invoiceTemplateJson.put("isUberInvoice", pOrder.isUberInvoice());
			if (StringUtils.isNotBlank(pShipment.geteInvoiceData())) {
				JSONObject eInvoiceData = new JSONObject(pShipment.geteInvoiceData());
				String lTurnOverAmount = eInvoiceData.optString(WorkflowConstants.TURNOVER, "0.0");
				invoiceTemplateJson.put(WorkflowConstants.TURNOVER_AMOUNT, lTurnOverAmount);
			} else {
				invoiceTemplateJson.put(WorkflowConstants.TURNOVER_AMOUNT, "0.0");
			}
			invoiceTemplateJson.put(WorkflowConstants.DECLARATION_TYPE,
					StringUtils.isNotBlank(pShipment.getDeclarationType()) ? pShipment.getDeclarationType() : "");
			// add gem logo path in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.GEM_IMAGE_LOGO_PATH, ConfigReader.getProperty(WorkflowConstants.GEM_LOGO_PATH));
			// add akam logo path in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.AKAM_LOGO_PATH, ConfigReader.getProperty(WorkflowConstants.AKAM_LOGO_PATH_1));
			// add seller details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.SELLER_LOWERCASE, lSeller);
			// check billing address details and add into billing address JSON accordingly
			if (!lBillingAddress.has(WorkflowConstants.BUILDING))
				lBillingAddress.put(WorkflowConstants.BUILDING, "");
			if (!lBillingAddress.has(WorkflowConstants.FLAT_DOOR_BLOCK))
				lBillingAddress.put(WorkflowConstants.FLAT_DOOR_BLOCK, "");
			if (!lBillingAddress.has(WorkflowConstants.ROAD_STREET_POST))
				lBillingAddress.put(WorkflowConstants.ROAD_STREET_POST, "");
			if (!lBillingAddress.has(WorkflowConstants.AREA_LOCALITY))
				lBillingAddress.put(WorkflowConstants.AREA_LOCALITY, "");
			if (!lBillingAddress.has(WorkflowConstants.TOWN_CITY_DISTRICT))
				lBillingAddress.put(WorkflowConstants.TOWN_CITY_DISTRICT, "");
			if (!lBillingAddress.has(WorkflowConstants.STATE))
				lBillingAddress.put(WorkflowConstants.STATE, "");
			if (!lBillingAddress.has(WorkflowConstants.PINCODE_1))
				lBillingAddress.put(WorkflowConstants.PINCODE_1, "");
			if (!lBillingAddress.has(WorkflowConstants.EMAILID))
				lBillingAddress.put(WorkflowConstants.EMAILID, "");
			if (!lBillingAddress.has(WorkflowConstants.MOBILE_NO))
				lBillingAddress.put(WorkflowConstants.MOBILE_NO, "");
			if (lBillingAddress.has(WorkflowConstants.GSTIN_1))
				lBillingAddress.put(WorkflowConstants.GSTIN_1, lBillingAddress.get(WorkflowConstants.GSTIN_1));
			else if (lBillingAddress.has(WorkflowConstants.GSTIN_LOWERCASE))
				lBillingAddress.put(WorkflowConstants.GSTIN_1, lBillingAddress.get(WorkflowConstants.GSTIN_LOWERCASE));
			else if (lBillingAddress.has(WorkflowConstants.GSTIN))
				lBillingAddress.put(WorkflowConstants.GSTIN_1, lBillingAddress.get(WorkflowConstants.GSTIN));
			else
				lBillingAddress.put(WorkflowConstants.GSTIN_1, "");

			// add billing address details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.BILLING_ADDRESS, lBillingAddress);
			// check account details and add into invoice template JSON accordingly
			if (!lAccountDetails.has(WorkflowConstants.ACCOUNT_NO))
				lAccountDetails.put(WorkflowConstants.ACCOUNT_NO, "");
			if (!lAccountDetails.has(WorkflowConstants.IFSC_CODE))
				lAccountDetails.put(WorkflowConstants.IFSC_CODE, "");
			// add account details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.ACCOUNT_DETAILS, lAccountDetails);
			// add shipment details in invoiceTemplateJson
			invoiceTemplateJson.put("shipment_total_value",
					pShipment.getTotal().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
			invoiceTemplateJson.put(WorkflowConstants.SHIPMENT, pShipment);
			// add order details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.ORDER, pOrder);
			// add buyer details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.BUYER_LOWERCASE, lBuyer);
			// add consignee details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.CONSIGNEE, lConsignee);
			// add formatted date in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.ORDER_DATE, simpleDateFormat.format(pOrder.getConfirmedAt()));
			invoiceTemplateJson.put(WorkflowConstants.INVOICE_DATE, simpleDateFormat.format(pShipment.getInvoiceDate()));
			invoiceTemplateJson.put(WorkflowConstants.GEM_INVOICE_DATE, simpleDateFormat.format(pShipment.getCreateOn()));
			invoiceTemplateJson.put("billingStartDate", simpleDateFormat.format(pShipment.getBillingStartDate()));
			invoiceTemplateJson.put("billingEndDate", simpleDateFormat.format(pShipment.getBillingEndDate()));

			String lParentGemInvoiceNo = "";
			if (StringUtils.isNotBlank(pShipment.getParentGemInvoiceNo()))
				lParentGemInvoiceNo = pShipment.getParentGemInvoiceNo();
			invoiceTemplateJson.put(WorkflowConstants.PARENT_GEM_INVOICE_NO, lParentGemInvoiceNo);
			// add seller registered address's mobile number
			String lSellerRegMobileNo = "";
			if (StringUtils.isNotBlank(pShipment.getSellerRegMobileNo()))
				lSellerRegMobileNo = pShipment.getSellerRegMobileNo();
			invoiceTemplateJson.put(WorkflowConstants.SELLER_REG_MOBILE_NO, lSellerRegMobileNo);

			String sellerTaxInvoiceUrl = ConfigReader.getProperty(WorkflowConstants.FULFILMENT_BASE_URL)
					+ ConfigReader.getProperty(WorkflowConstants.FMT_SELLER_TAX_INVOICE_URL) + pShipment.getEncryptedShipmentNumber();
			invoiceTemplateJson.put(WorkflowConstants.SELLER_TAX_INVOICE_URL, sellerTaxInvoiceUrl);
			invoiceTemplateJson.put(LiteralConstants.PLACE_OF_SUPPLY, pShipment.getPlaceOfSupply());
			invoiceTemplateJson.put(LiteralConstants.PLACE_OF_SUUPLY_STATE, pShipment.getPlaceOfSupplyState());
			invoiceTemplateJson.put(LiteralConstants.POS_GSTIN, pShipment.getPos_Gstin());
			invoiceTemplateJson.put(LiteralConstants.SUPPLY_TYPE, pShipment.getSupplyType());
			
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
							lAddOnJson.put(LiteralConstants.DISPLAY_NAME, lShipmentItem.getServiceAddOn().get(i1).getDisplayName());
							lAddOnJson.put(WorkflowConstants.VALUE, lShipmentItem.getServiceAddOn().get(i1).getValue() + "");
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

				BigDecimal itemCGST = lShipmentItem.getCGST().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemSGST_IGST_UTGST = lShipmentItem.getSGST().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemSGST = lShipmentItem.getB_sgst().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemIGST = lShipmentItem.getB_igst().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemUTGST = lShipmentItem.getB_utgst().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal itemCESS = lShipmentItem.getCESS().setScale(2, BigDecimal.ROUND_HALF_EVEN);

				totalCESS = totalCESS.add(itemCESS).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				totalCGST = totalCGST.add(itemCGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				totalSGST = totalSGST.add(itemSGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				totalFreightFee = totalFreightFee.add(itemFreightTotalFee).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				itemTotalPrice = itemTotalPriceWithoutFreight.add(itemFreightTotalFee).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				totalPrice = totalPrice.add(itemTotalPrice).setScale(2, BigDecimal.ROUND_HALF_EVEN);

				// add item details in itemJson
				itemJson.put(WorkflowConstants.DESCRIPTION, lOrderItem.getTitle());

				if (lOrderItem.getHsn_code() != null && !lOrderItem.getHsn_code().equalsIgnoreCase(LiteralConstants.NULL)) {
					itemJson.put(WorkflowConstants.HSN_CODE, lOrderItem.getHsn_code());
				} else {
					itemJson.put(WorkflowConstants.HSN_CODE, "-");
				}
				if (lShipmentItem.getOutputData() != null)
					itemJson.put(LiteralConstants.OUTPUT_DATA, lShipmentItem.getOutputData());
				else {
					Specification lOutputData = new Specification();
					lOutputData.setDisplayName("Total");
					lShipmentItem.setOutputData(lOutputData);
					itemJson.put(LiteralConstants.OUTPUT_DATA, lShipmentItem.getOutputData());
				}
				if (lShipmentItem.getInvoicingQuantityParams() != null)
					itemJson.put("invoicingQuantityParams", lShipmentItem.getInvoicingQuantityParams());
				else
					itemJson.put("invoicingQuantityParams", "");

				if (lShipmentItem.getServiceSuppliedQty() != null)
					itemJson.put("serviceSuppliedQty", lShipmentItem.getServiceSuppliedQty());

				itemJson.put(WorkflowConstants.TOTAL_PRICE,
						(lShipmentItem.getTotalPrice().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString()));
				// GEMFMT-1787 starts
				if (pOrder.isUberInvoice()) {
					itemJson.put("uberOtherAdjustments", lShipmentItem.getUber().getOtherAdjustments().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
					itemJson.put("driverFeeSACCode", String.valueOf(lShipmentItem.getUber().getSacCode()));
					itemJson.put("driverFeeTaxRate", String.valueOf(lShipmentItem.getUber().getTaxRate()));
					itemJson.put("driverFeeCGST", lShipmentItem.getUber().getCgst().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
					itemJson.put("driverFeeRoundingOff",
							String.valueOf(lShipmentItem.getUber().getRoundingOff()));
					itemJson.put("driverFeeSGST", lShipmentItem.getUber().getSgst().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
					itemJson.put("driverFeeTaxableAmount",
							lShipmentItem.getUber().getTaxableAmount().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
					itemJson.put("driverFeeIGST", lShipmentItem.getUber().getIgst().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
					itemJson.put("driverFeeTotal", lShipmentItem.getUber().getDriverFeeTotal().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
				} 
				//GEMFMT-1787 ends
				itemJson.put("totalBaseCost",
						(lShipmentItem.getTotalBaseCost().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString()));
				itemJson.put("cracDeduction",
						(lShipmentItem.getCracDeduction().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString()));
				// add item wise GST related details in itemJson
				itemJson.put(WorkflowConstants.ITEM_CGST, itemCGST.toString() + "");
				itemJson.put(WorkflowConstants.ITEM_SGST, itemSGST.toString() + "");
				itemJson.put(WorkflowConstants.ITEM_IGST, itemIGST.toString() + "");
				itemJson.put(WorkflowConstants.ITEM_UTGST, itemUTGST.toString() + "");
				itemJson.put(WorkflowConstants.ITEM_SGST_IGST_UTGST, itemSGST_IGST_UTGST.toString() + "");
				itemJson.put(WorkflowConstants.ITEM_CESS, itemCESS.toString() + "");
				if (lOrderItem.getUom() != null && !lOrderItem.getUom().equalsIgnoreCase(LiteralConstants.NULL)) {
					itemJson.put(WorkflowConstants.ITEM_UOM, lOrderItem.getUom());
				} else {
					itemJson.put(WorkflowConstants.ITEM_UOM, "");
				}
				if (StringUtils.isNotBlank(lShipmentItem.getAdditionalDetails())) {
					JSONObject lAdditionalDetails = new JSONObject(lShipmentItem.getAdditionalDetails());
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.GST_UQ_NAME)
							&& !lAdditionalDetails.getString(WorkflowConstants.GST_UQ_NAME).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.GST_UQ_NAME).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ITEM_UQC_CODE, lAdditionalDetails.getString(WorkflowConstants.GST_UQ_NAME) + "");
					} else {
						itemJson.put(WorkflowConstants.ITEM_UQC_CODE, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.TAXABLE_AMOUNT)
							&& !lAdditionalDetails.getString(WorkflowConstants.TAXABLE_AMOUNT).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.TAXABLE_AMOUNT).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ITEM_TAXABLE_AMOUNT, new BigDecimal(lAdditionalDetails.getString(WorkflowConstants.TAXABLE_AMOUNT))
								.setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					} else {
						itemJson.put(WorkflowConstants.ITEM_TAXABLE_AMOUNT, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.TAX_RATE)
							&& !lAdditionalDetails.getString(WorkflowConstants.TAX_RATE).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.TAX_RATE).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ITEM_TAX_RATE, new BigDecimal(lAdditionalDetails.getString(WorkflowConstants.TAX_RATE))
								.setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					} else {
						itemJson.put(WorkflowConstants.ITEM_TAX_RATE, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.CESS_RATE)
							&& !lAdditionalDetails.getString(WorkflowConstants.CESS_RATE).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.CESS_RATE).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ITEM_CESS_RATE, new BigDecimal(lAdditionalDetails.getString(WorkflowConstants.CESS_RATE))
								.setScale(3, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					} else {
						itemJson.put(WorkflowConstants.ITEM_CESS_RATE, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.CESS_AMOUNT)
							&& !lAdditionalDetails.getString(WorkflowConstants.CESS_AMOUNT).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.CESS_AMOUNT).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ITEM_CESS_AMOUNT, lAdditionalDetails.getString(WorkflowConstants.CESS_AMOUNT) + "");
					} else {
						itemJson.put(WorkflowConstants.ITEM_CESS_AMOUNT, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.CESS_IN_QUANTUM)
							&& !lAdditionalDetails.getString(WorkflowConstants.CESS_IN_QUANTUM).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.CESS_IN_QUANTUM).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ITEM_CESS_IN_QUANTUM,
								new BigDecimal(lAdditionalDetails.getString(WorkflowConstants.CESS_IN_QUANTUM))
										.setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					} else {
						itemJson.put(WorkflowConstants.ITEM_CESS_IN_QUANTUM, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.ROUNDING_OFF)
							&& !lAdditionalDetails.getString(WorkflowConstants.ROUNDING_OFF).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.ROUNDING_OFF).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ROUNDING_OFF_1, new BigDecimal(lAdditionalDetails.getString(WorkflowConstants.ROUNDING_OFF))
								.setScale(2, BigDecimal.ROUND_HALF_EVEN).toString() + "");
					} else {
						itemJson.put(WorkflowConstants.ROUNDING_OFF_1, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.SAC_CODE)
							&& !lAdditionalDetails.getString(WorkflowConstants.SAC_CODE).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.SAC_CODE).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ITEM_SAC_CODE, lAdditionalDetails.getString(WorkflowConstants.SAC_CODE) + "");
					} else {
						itemJson.put(WorkflowConstants.ITEM_SAC_CODE, "");
					}
				} else {
					itemJson.put(WorkflowConstants.ITEM_UQC_CODE, "");
					itemJson.put(WorkflowConstants.ITEM_TAXABLE_AMOUNT, "");
					itemJson.put(WorkflowConstants.ITEM_TAX_RATE, "");
					itemJson.put(WorkflowConstants.ITEM_CESS_RATE, "");
					itemJson.put(WorkflowConstants.ITEM_CESS_IN_QUANTUM, "");
					itemJson.put(WorkflowConstants.ROUNDING_OFF_1, "");
					itemJson.put(WorkflowConstants.ITEM_SAC_CODE, "");
				}
				// add item wise freight values in itemJson
				itemJson.put(LiteralConstants.FREIGHT_INTENSIVE, freightIntensive);
				itemJson.put(LiteralConstants.ITEM_FREIGHT_VALUE, itemfreightValue.toString() + "");
				itemJson.put(LiteralConstants.ITEM_FREIGHT_SGST, itemFreightSGST.toString());
				itemJson.put(LiteralConstants.ITEM_FREIGHT_IGST, itemFreightIGST.toString());
				itemJson.put(LiteralConstants.ITEM_FREIGHT_UTGST, itemFreightUTGST.toString());
				itemJson.put(LiteralConstants.ITEM_FREIGHT_CGST, itemfreightCGST.toString() + "");
				itemJson.put(LiteralConstants.ITEM_FREIGHT_SGST_UGST_IGST, itemfreightSGST_UGST_IGST.toString() + "");
				itemJson.put(LiteralConstants.ITEM_FREIGHT_CESS, itemfreightCESS.toString() + "");
				itemJson.put(LiteralConstants.ITEM_FREIGHT_TOTAL_FEE, itemFreightTotalFee.toString() + "");
				//
				if(lOrderItem != null) {
					itemJson.put("itemId", lOrderItem.getItemId());
				}
				// add itemJson in itemList
				itemList.add(itemJson);
			}
			// add totalPrice in invoiceTemplate JSON
			invoiceTemplateJson.put(WorkflowConstants.TOTAL_PRICE, totalPrice + "");
			/*
			 * START changes for GEMFMT-2259 - buyer/ consignee details under bill to
			 * section of the invoice
			 */
			String gstInvoiceOwner = WorkflowConstants.BUYER;
			if (null != pOrder && null != pOrder.getOtherDetails()) {
				gstInvoiceOwner = pOrder.getOtherDetails().getGstInvoiceOwner();
			}
			invoiceTemplateJson.put(WorkflowConstants.GST_INVOICE_OWNER, gstInvoiceOwner);
			/*
			 * END changes for GEMFMT-2259 - buyer/ consignee details under bill to section
			 * of the invoice
			 */
			// add invoiceTemplateJson in rootMap
			rootMap.put(WorkflowConstants.INVOICE_TEMPLATE, invoiceTemplateJson);
			// add itemList in rootMap
			rootMap.put(WorkflowConstants.ITEM_LIST, itemList);
			rootMap.put(LiteralConstants.ADD_ON, lAddOnsList);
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
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering generateInvoice: " + pShipment.getNumber());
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
			generatePDF(applyTemplate(sb.toString(), getJSONForServiceTemplate(pShipment, pOrder)), folderPath,
					fileName, pShipment.getInvoiceDate());
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("Leaving generateInvoice: " + pShipment.getNumber());
		} catch (IOException e) {
			LOGGER.fatal("Exception in generateInvoice: ", e);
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
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering getRailwayJSONForTemplate: " + pShipment.getNumber());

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
		String pattern = WorkflowConstants.DATE_PATTERN;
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
			BigDecimal totalFreightFee = BigDecimal.valueOf(0.0);
			BigDecimal totalCESS = BigDecimal.valueOf(0.0);
			BigDecimal totalCGST = BigDecimal.valueOf(0.0);
			BigDecimal totalSGST = BigDecimal.valueOf(0.0);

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
			invoiceTemplateJson.put(WorkflowConstants.IS_COMPOSITION_SCHEME,
					pShipment.getIsCompositionScheme() != null ? pShipment.getIsCompositionScheme() : false);
			invoiceTemplateJson.put(WorkflowConstants.IS_UNREGISTERED_SELLER,
					pShipment.getIsUnregisteredSeller() != null ? pShipment.getIsUnregisteredSeller() : false);
			invoiceTemplateJson.put(WorkflowConstants.IS_NORMAL_TAX_PAYER,
					pShipment.getIsNormalTaxPayer() != null ? pShipment.getIsNormalTaxPayer() : false);
			if (StringUtils.isNotBlank(pShipment.geteInvoiceData())) {
				JSONObject eInvoiceData = new JSONObject(pShipment.geteInvoiceData());
				String lTurnOverAmount = eInvoiceData.optString(WorkflowConstants.TURNOVER, "0.0");
				invoiceTemplateJson.put(WorkflowConstants.TURNOVER_AMOUNT, lTurnOverAmount);
			} else {
				invoiceTemplateJson.put(WorkflowConstants.TURNOVER_AMOUNT, "0.0");
			}
			invoiceTemplateJson.put(WorkflowConstants.DECLARATION_TYPE,
					StringUtils.isNotBlank(pShipment.getDeclarationType()) ? pShipment.getDeclarationType() : "");
			// add gem logo path in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.GEM_IMAGE_LOGO_PATH, ConfigReader.getProperty(WorkflowConstants.GEM_LOGO_PATH));
			// add akam logo path in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.AKAM_LOGO_PATH, ConfigReader.getProperty(WorkflowConstants.AKAM_LOGO_PATH_1));
			// add seller details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.SELLER_LOWERCASE, lSeller);
			// check billing address details and add into billing address JSON accordingly
			if (!lBillingAddress.has(WorkflowConstants.BUILDING))
				lBillingAddress.put(WorkflowConstants.BUILDING, "");
			if (!lBillingAddress.has(WorkflowConstants.FLAT_DOOR_BLOCK))
				lBillingAddress.put(WorkflowConstants.FLAT_DOOR_BLOCK, "");
			if (!lBillingAddress.has(WorkflowConstants.ROAD_STREET_POST))
				lBillingAddress.put(WorkflowConstants.ROAD_STREET_POST, "");
			if (!lBillingAddress.has(WorkflowConstants.AREA_LOCALITY))
				lBillingAddress.put(WorkflowConstants.AREA_LOCALITY, "");
			if (!lBillingAddress.has(WorkflowConstants.TOWN_CITY_DISTRICT))
				lBillingAddress.put(WorkflowConstants.TOWN_CITY_DISTRICT, "");
			if (!lBillingAddress.has(WorkflowConstants.STATE))
				lBillingAddress.put(WorkflowConstants.STATE, "");
			if (!lBillingAddress.has(WorkflowConstants.PINCODE_1))
				lBillingAddress.put(WorkflowConstants.PINCODE_1, "");
			if (!lBillingAddress.has(WorkflowConstants.EMAILID))
				lBillingAddress.put(WorkflowConstants.EMAILID, "");
			if (!lBillingAddress.has(WorkflowConstants.MOBILE_NO))
				lBillingAddress.put(WorkflowConstants.MOBILE_NO, "");
			if (lBillingAddress.has(WorkflowConstants.GSTIN_1))
				lBillingAddress.put(WorkflowConstants.GSTIN_1, lBillingAddress.get(WorkflowConstants.GSTIN_1));
			else if (lBillingAddress.has(WorkflowConstants.GSTIN_LOWERCASE))
				lBillingAddress.put(WorkflowConstants.GSTIN_1, lBillingAddress.get(WorkflowConstants.GSTIN_LOWERCASE));
			else if (lBillingAddress.has(WorkflowConstants.GSTIN))
				lBillingAddress.put(WorkflowConstants.GSTIN_1, lBillingAddress.get(WorkflowConstants.GSTIN));
			else
				lBillingAddress.put(WorkflowConstants.GSTIN_1, "");

			// add billing address details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.BILLING_ADDRESS, lBillingAddress);
			// check account details and add into invoice template JSON accordingly
			if (!lAccountDetails.has(WorkflowConstants.ACCOUNT_NO))
				lAccountDetails.put(WorkflowConstants.ACCOUNT_NO, "");
			if (!lAccountDetails.has(WorkflowConstants.IFSC_CODE))
				lAccountDetails.put(WorkflowConstants.IFSC_CODE, "");
			// add account details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.ACCOUNT_DETAILS, lAccountDetails);
			// add shipment details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.SHIPMENT, pShipment);
			// add order details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.ORDER, pOrder);
			// add buyer details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.BUYER_LOWERCASE, lBuyer);
			// add consignee details in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.CONSIGNEE, lConsignee);
			// add formatted date in invoiceTemplateJson
			invoiceTemplateJson.put(WorkflowConstants.ORDER_DATE, simpleDateFormat.format(pOrder.getConfirmedAt()));
			invoiceTemplateJson.put(WorkflowConstants.INVOICE_DATE, simpleDateFormat.format(pShipment.getInvoiceDate()));
			invoiceTemplateJson.put(WorkflowConstants.DISPATCH_DATE, simpleDateFormat.format(pShipment.getShipped_at()));
			invoiceTemplateJson.put(WorkflowConstants.GEM_INVOICE_DATE, simpleDateFormat.format(pShipment.getCreateOn()));
			if (pShipment.getDisplayLotNo() != null) {
				invoiceTemplateJson.put(WorkflowConstants.DISPLAY_LOT_NO, pShipment.getDisplayLotNo().toString());
			} else {
				invoiceTemplateJson.put(WorkflowConstants.DISPLAY_LOT_NO, false);
			}
			String lParentGemInvoiceNo = "";
			if (StringUtils.isNotBlank(pShipment.getParentGemInvoiceNo()))
				lParentGemInvoiceNo = pShipment.getParentGemInvoiceNo();
			invoiceTemplateJson.put(WorkflowConstants.PARENT_GEM_INVOICE_NO, lParentGemInvoiceNo);
			// add seller registered address's mobile number
			String lSellerRegMobileNo = "";
			if (StringUtils.isNotBlank(pShipment.getSellerRegMobileNo()))
				lSellerRegMobileNo = pShipment.getSellerRegMobileNo();
			invoiceTemplateJson.put(WorkflowConstants.SELLER_REG_MOBILE_NO, lSellerRegMobileNo);
			String sellerTaxInvoiceUrl = ConfigReader.getProperty(WorkflowConstants.FULFILMENT_BASE_URL)
					+ ConfigReader.getProperty(WorkflowConstants.FMT_SELLER_TAX_INVOICE_URL) + pShipment.getEncryptedShipmentNumber();
			invoiceTemplateJson.put(WorkflowConstants.SELLER_TAX_INVOICE_URL, sellerTaxInvoiceUrl);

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
						itemJson.put(WorkflowConstants.IS_ICT_VARIANT, llOrderItem.isIctVariant());
						break;
					}
					lOrderItem = llOrderItem;
					if (lOrderItem.isFrieght_intensive()) {
						freightIntensive = true;
					}
					itemJson.put(WorkflowConstants.IS_ICT_VARIANT, llOrderItem.isIctVariant());
				}
				BigDecimal itemTotalPriceWithoutFreight = BigDecimal.valueOf(0);
				BigDecimal itemTotalPrice = BigDecimal.valueOf(0);

				BigDecimal itemPricePerUnit = BigDecimal.valueOf(0.0);
				if (StringUtils.isNotBlank(lShipmentItem.getAdditionalDetails())) {
					lAdditionalDetails = new JSONObject(lShipmentItem.getAdditionalDetails());
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.TOTAL_PRICE_VALUE)
							&& !lAdditionalDetails.getString(WorkflowConstants.TOTAL_PRICE_VALUE).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.TOTAL_PRICE_VALUE).equalsIgnoreCase("")) {
						itemPricePerUnit = BigDecimal.valueOf(lAdditionalDetails.optDouble(WorkflowConstants.TOTAL_PRICE_VALUE, 0.00d));
					} else {
						itemPricePerUnit = lOrderItem.getUnitPrice().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN);
					}
				} else {
					itemPricePerUnit = lOrderItem.getUnitPrice().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN);
				}
				itemJson.put(WorkflowConstants.DESCRIPTION, lOrderItem.getTitle());
				if (StringUtils.isNotBlank(lShipmentItem.getPvcDocumentPath())) {
					itemPricePerUnit = lShipmentItem.getUnitPrice().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN);
					itemJson.put(WorkflowConstants.DESCRIPTION, itemJson.optString(WorkflowConstants.DESCRIPTION) + " (PVC applicable)");
				} else if (StringUtils.isNotBlank(lShipmentItem.getSvcDocumentPath())) {

					if (itemJson.optString(WorkflowConstants.DESCRIPTION).contains("PVC applicable")) {
						itemJson.put(WorkflowConstants.DESCRIPTION, itemJson.optString(WorkflowConstants.DESCRIPTION).replace("PVC", "PVC and SVC"));
					} else {
						itemJson.put(WorkflowConstants.DESCRIPTION, itemJson.optString(WorkflowConstants.DESCRIPTION) + " (SVC applicable)");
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
				itemTotalPriceWithoutFreight = itemPricePerUnit.multiply(lQuantity).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				totalPrice = itemTotalPriceWithoutFreight.setScale(2, BigDecimal.ROUND_HALF_EVEN);

				// add item details in itemJson

				if (lShipmentItem.getHSNCode() != null && !lShipmentItem.getHSNCode().equalsIgnoreCase(LiteralConstants.NULL)) {
					itemJson.put(WorkflowConstants.HSN_CODE, lShipmentItem.getHSNCode());
				} else {
					itemJson.put(WorkflowConstants.HSN_CODE, "-");
				}

				if (lShipmentItem.getDisplayStaggeredDelivery() != null
						&& lShipmentItem.getDisplayStaggeredDelivery()) {
					itemJson.put(WorkflowConstants.SLOT_ID, lShipmentItem.getMarketSlotId());
					invoiceTemplateJson.put(WorkflowConstants.DISPLAY_LOT_NO, true);
				} else {
					itemJson.put(WorkflowConstants.SLOT_ID, "-");
				}

				if (lShipmentItem.getExpected_delivery_date() != null)
					itemJson.put(WorkflowConstants.EXPECTED_DELIVERY_DATE,
							simpleDateFormat.format(lShipmentItem.getExpected_delivery_date()));
				else
					itemJson.put(WorkflowConstants.EXPECTED_DELIVERY_DATE, "");
				itemJson.put(LiteralConstants.SUPPLIED_QTY, lShipmentItem.getDispatchedQty());
				itemJson.put(LiteralConstants.UNIT_PRICE, itemPricePerUnit + "");
				itemJson.put(WorkflowConstants.TOTAL_PRICE, itemTotalPriceWithoutFreight + "");
				// add item wise GST related details in itemJson
				itemJson.put(WorkflowConstants.ITEM_CGST, itemCGST + "");
				itemJson.put(WorkflowConstants.ITEM_SGST, itemSGST + "");
				itemJson.put(WorkflowConstants.ITEM_IGST, itemIGST + "");
				itemJson.put(WorkflowConstants.ITEM_UTGST, itemUTGST + "");
				itemJson.put(WorkflowConstants.ITEM_SGST_IGST_UTGST, itemSGST_IGST_UTGST + "");
				itemJson.put(WorkflowConstants.ITEM_CESS, itemCESS + "");
				itemJson.put(WorkflowConstants.ITEM_UOM, lOrderItem.getUom());
				if (StringUtils.isNotBlank(lShipmentItem.getAdditionalDetails())) {
					lAdditionalDetails = new JSONObject(lShipmentItem.getAdditionalDetails());
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.GST_UQ_NAME)
							&& !lAdditionalDetails.getString(WorkflowConstants.GST_UQ_NAME).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.GST_UQ_NAME).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ITEM_UQC_CODE, lAdditionalDetails.getString(WorkflowConstants.GST_UQ_NAME) + "");
					} else {
						itemJson.put(WorkflowConstants.ITEM_UQC_CODE, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.TAXABLE_AMOUNT)
							&& !lAdditionalDetails.getString(WorkflowConstants.TAXABLE_AMOUNT).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.TAXABLE_AMOUNT).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ITEM_TAXABLE_AMOUNT, lAdditionalDetails.getString(WorkflowConstants.TAXABLE_AMOUNT) + "");
					} else {
						itemJson.put(WorkflowConstants.ITEM_TAXABLE_AMOUNT, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.TAX_RATE)
							&& !lAdditionalDetails.getString(WorkflowConstants.TAX_RATE).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.TAX_RATE).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ITEM_TAX_RATE, lAdditionalDetails.getString(WorkflowConstants.TAX_RATE) + "");
					} else {
						itemJson.put(WorkflowConstants.ITEM_TAX_RATE, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.CESS_RATE)
							&& !lAdditionalDetails.getString(WorkflowConstants.CESS_RATE).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.CESS_RATE).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ITEM_CESS_RATE, lAdditionalDetails.getString(WorkflowConstants.CESS_RATE) + "");
					} else {
						itemJson.put(WorkflowConstants.ITEM_CESS_RATE, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.CESS_IN_QUANTUM)
							&& !lAdditionalDetails.getString(WorkflowConstants.CESS_IN_QUANTUM).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.CESS_IN_QUANTUM).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ITEM_CESS_IN_QUANTUM, lAdditionalDetails.getString(WorkflowConstants.CESS_IN_QUANTUM) + "");
					} else {
						itemJson.put(WorkflowConstants.ITEM_CESS_IN_QUANTUM, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.CESS_AMOUNT)
							&& !lAdditionalDetails.getString(WorkflowConstants.CESS_AMOUNT).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.CESS_AMOUNT).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ITEM_CESS_AMOUNT, lAdditionalDetails.getString(WorkflowConstants.CESS_AMOUNT) + "");
					} else {
						itemJson.put(WorkflowConstants.ITEM_CESS_AMOUNT, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.ROUNDING_OFF)
							&& !lAdditionalDetails.getString(WorkflowConstants.ROUNDING_OFF).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.ROUNDING_OFF).equalsIgnoreCase("")) {
						itemJson.put(WorkflowConstants.ROUNDING_OFF_1, lAdditionalDetails.getString(WorkflowConstants.ROUNDING_OFF) + "");
					} else {
						itemJson.put(WorkflowConstants.ROUNDING_OFF_1, "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.UNCONDITIONAL_DISCOUNT)
							&& !lAdditionalDetails.getString(WorkflowConstants.UNCONDITIONAL_DISCOUNT).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.UNCONDITIONAL_DISCOUNT).equalsIgnoreCase("")) {
						itemJson.put("unconditionalDiscount",
								lAdditionalDetails.getString(WorkflowConstants.UNCONDITIONAL_DISCOUNT) + "");
					} else {
						itemJson.put("unconditionalDiscount", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.PACKING_CHARGES)
							&& !lAdditionalDetails.getString(WorkflowConstants.PACKING_CHARGES).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.PACKING_CHARGES).equalsIgnoreCase("")) {
						itemJson.put("packingCharges", lAdditionalDetails.getString(WorkflowConstants.PACKING_CHARGES) + "");
					} else {
						itemJson.put("packingCharges", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.EXCISE_DUTY_RATE)
							&& !lAdditionalDetails.getString(WorkflowConstants.EXCISE_DUTY_RATE).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.EXCISE_DUTY_RATE).equalsIgnoreCase("")) {
						itemJson.put("exciseDutyRate", lAdditionalDetails.getString(WorkflowConstants.EXCISE_DUTY_RATE) + "");
					} else {
						itemJson.put("exciseDutyRate", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.FORWARDING_CHARGES)
							&& !lAdditionalDetails.getString(WorkflowConstants.FORWARDING_CHARGES).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.FORWARDING_CHARGES).equalsIgnoreCase("")) {
						itemJson.put("forwardingCharges", lAdditionalDetails.getString(WorkflowConstants.FORWARDING_CHARGES) + "");
					} else {
						itemJson.put("forwardingCharges", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.FREIGHT)
							&& !lAdditionalDetails.getString(WorkflowConstants.FREIGHT).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.FREIGHT).equalsIgnoreCase("")) {
						itemJson.put("freightRate", lAdditionalDetails.getString(WorkflowConstants.FREIGHT) + "");
					} else {
						itemJson.put("freightRate", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.SALES_TAX_RATE)
							&& !lAdditionalDetails.getString(WorkflowConstants.SALES_TAX_RATE).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.SALES_TAX_RATE).equalsIgnoreCase("")) {
						itemJson.put("salesTaxRate", lAdditionalDetails.getString(WorkflowConstants.SALES_TAX_RATE) + "");
					} else {
						itemJson.put("salesTaxRate", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.GST_RATE)
							&& !lAdditionalDetails.getString(WorkflowConstants.GST_RATE).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.GST_RATE).equalsIgnoreCase("")) {
						itemJson.put("gstOnFreight", lAdditionalDetails.getString(WorkflowConstants.GST_RATE) + "");
					} else {
						itemJson.put("gstOnFreight", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.OTHER_CHARGES_I)
							&& !lAdditionalDetails.getString(WorkflowConstants.OTHER_CHARGES_I).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.OTHER_CHARGES_I).equalsIgnoreCase("")) {
						itemJson.put("otherChargesI", lAdditionalDetails.getString(WorkflowConstants.OTHER_CHARGES_I) + "");
					} else {
						itemJson.put("otherChargesI", "");
					}
					if (lAdditionalDetails != null && lAdditionalDetails.has(WorkflowConstants.OTHER_CHARGES_II)
							&& !lAdditionalDetails.getString(WorkflowConstants.OTHER_CHARGES_II).equalsIgnoreCase(LiteralConstants.NULL)
							&& !lAdditionalDetails.getString(WorkflowConstants.OTHER_CHARGES_II).equalsIgnoreCase("")) {
						itemJson.put("otherChargesII", lAdditionalDetails.getString(WorkflowConstants.OTHER_CHARGES_II) + "");
					} else {
						itemJson.put("otherChargesII", "");
					}
				} else {
					itemJson.put(WorkflowConstants.ITEM_UQC_CODE, "");
					itemJson.put(WorkflowConstants.ITEM_TAXABLE_AMOUNT, "");
					itemJson.put(WorkflowConstants.ITEM_TAX_RATE, "");
					itemJson.put(WorkflowConstants.ITEM_CESS_RATE, "");
					itemJson.put(WorkflowConstants.ITEM_CESS_IN_QUANTUM, "");
					itemJson.put(WorkflowConstants.ITEM_CESS_AMOUNT, "");
					itemJson.put(WorkflowConstants.ROUNDING_OFF_1, "");
					itemJson.put(WorkflowConstants.UNCONDITIONAL_DISCOUNT, "");
					itemJson.put(WorkflowConstants.PACKING_CHARGES, "");
					itemJson.put(WorkflowConstants.EXCISE_DUTY_RATE, "");
					itemJson.put(WorkflowConstants.FORWARDING_CHARGES, "");
					itemJson.put(WorkflowConstants.FREIGHT, "");
					itemJson.put(WorkflowConstants.SALES_TAX_RATE, "");
					itemJson.put(WorkflowConstants.GST_RATE, "");
					itemJson.put(WorkflowConstants.OTHER_CHARGES_I, "");
					itemJson.put(WorkflowConstants.OTHER_CHARGES_II, "");
				}
				// add itemJson in itemList
				itemList.add(itemJson);
			}
			// add totalPrice in invoiceTemplate JSON
			invoiceTemplateJson.put(WorkflowConstants.TOTAL_PRICE, totalPrice + "");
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
				lDataJson.put(LiteralConstants.CONTRACT_NUMBER, pOrder.getNumber());
				lDataJson.put(WorkflowConstants.SHIPMENT_NUMBER, pShipment.getNumber());
				String lPdfstorepath = ConfigReader.getProperty(LiteralConstants.NAS_QR_CODE_STORAGE_PATH);
				String basePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
				Calendar calendar = new GregorianCalendar();
				calendar.setTime(pShipment.getInvoiceDate());
				String year = String.valueOf(calendar.get(Calendar.YEAR));
				String lQRCodeFileStoragePath = basePath + year + lPdfstorepath;
				String lQRCodeFileName = pShipment.getNumber();
				String lQRCodeFileType = LiteralConstants.FILE_TYPE_PNG;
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
			invoiceTemplateJson.put(LiteralConstants.QR_CODE_PATH, lQRCodeFilePathString != null ? lQRCodeFilePathString : "");
			/*
			 * START changes for GEMFMT-2259 - buyer/ consignee details under bill to
			 * section of the invoice
			 */
			String gstInvoiceOwner = WorkflowConstants.BUYER;
			if (null != pOrder && null != pOrder.getOtherDetails()) {
				gstInvoiceOwner = pOrder.getOtherDetails().getGstInvoiceOwner();
			}
			invoiceTemplateJson.put(WorkflowConstants.GST_INVOICE_OWNER, gstInvoiceOwner);
			/*
			 * END changes for GEMFMT-2259 - buyer/ consignee details under bill to section
			 * of the invoice
			 */
			// add invoiceTemplateJson in rootMap
			rootMap.put(WorkflowConstants.INVOICE_TEMPLATE, invoiceTemplateJson);
			// add itemList in rootMap
			rootMap.put(WorkflowConstants.ITEM_LIST, itemList);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getRailwayJSONForTemplate: ", e);
			throw new SystemException("300", e);
		}
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leavenig getRailwayJSONForTemplate: invoice root map: " + rootMap);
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
	public static void generateRailwayInvoice(Shipment pShipment, Order pOrder, String invoiceTemplatePath, String folderPath,
			String fileName) throws SystemException, JSONException, CConvertException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering generateRailwayInvoice: " + pShipment.getNumber());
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
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("Leaving generateRailwayInvoice: " + pShipment.getNumber());
		} catch (IOException e) {
			LOGGER.fatal("Exception in generateRailwayInvoice: ", e);
			throw new SystemException("300", e);
		}
	}


}
