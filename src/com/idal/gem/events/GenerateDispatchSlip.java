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
import com.idal.gem.entities.OrderItem;
import com.idal.gem.entities.Seller;
import com.idal.gem.entities.Shipment;
import com.idal.gem.entities.ShipmentItem;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.ConfigReader;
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
public class GenerateDispatchSlip implements IWorkflowEvent {
	private static final Logger logger = LogManager.getLogger(GenerateDispatchSlip.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in execute :: WFEntity Details :: " + pEntity);
		}
		try {
			Shipment lShipment = (Shipment) pEntity;
			String lOrderNumber = lShipment.getOrder_number();
			IOrderService lOrderService = new OrderServiceImpl();
			Order lOrder = lOrderService.getOrder(lOrderNumber);
			if(lOrder.getOffering_type().equals(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_GOODS)) {
				String lDispatchSlipTemplatePath = ConfigReader.getProperty(LiteralConstants.DISPATCH_SLIP_TEMPLATE_PATH);
				String lPdfstorepath = ConfigReader.getProperty(LiteralConstants.NAS_DISPATCH_SLIP_FILE_PATH);
				String basePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
				Calendar calendar = new GregorianCalendar();
				calendar.setTime(lShipment.getInvoiceDate());
				String year = String.valueOf(calendar.get(Calendar.YEAR));
				String lDispatchSlipFilePath = basePath+year+lPdfstorepath;
				String lFileName = lShipment.getNumber() + ".pdf";

				// call generateDispatchSlip method to generate the dispatch slip
				if (lOrder.getAud() != null && WorkflowConstants.RAIL.equalsIgnoreCase(lOrder.getAud())) {
					generateDispatchSlipForRailway(lShipment, lOrder, lDispatchSlipTemplatePath, lDispatchSlipFilePath, lFileName);
				} else {
					generateDispatchSlip(lShipment, lOrder, lDispatchSlipTemplatePath, lDispatchSlipFilePath, lFileName);
				}
				
			}
		} catch (Exception e) {
			logger.fatal("Exception in GenerateDispatchSlip Event", e);
			throw new SystemException("300", e);
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving execute from GenerateDispatchSlip execute: ");
		}
	}

	public static void generateDispatchSlip(Shipment pShipment, Order pOrder, String pDispatchSlipTemplatePath, String pDispatchSlipFilePath,
			String pFileName) throws SystemException, JSONException, CConvertException {
		if (logger.isDebugEnabled())
			logger.debug("Entering generateDispatchSlip: " + pShipment.getNumber());
		File lDispatchSlipTemplateFile = new File(pDispatchSlipTemplatePath);
		String lTempString = "";
		StringBuilder sb = new StringBuilder();
		try (FileReader reader = new FileReader(lDispatchSlipTemplateFile)) {
			BufferedReader br = new BufferedReader(reader);
			while ((lTempString = br.readLine()) != null) {
				sb.append(lTempString);
			}
			br.close();
			// call generatePDF method to generate the dispatch slip PDF
			generatePDF(applyTemplate(sb.toString(), getJSONForTemplate(pShipment, pOrder, false)), pDispatchSlipFilePath, pFileName,
					pShipment.getInvoiceDate());
			if (logger.isDebugEnabled())
				logger.debug("Leaving generateDispatchSlip: " + pShipment.getNumber());
		} catch (IOException e) {
			logger.fatal("Exception in generateDispatchSlip: ", e);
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

		Map<String, Object> lRootMap = new HashMap<>();
		JSONObject lDispatchSlipTemplateJson = new JSONObject();
		String lDateFormat = WorkflowConstants.DATE_PATTERN;
		JSONObject lBillingAddress = null;
		JSONObject lAccountDetails = null;
		try {
			lBillingAddress = new JSONObject(pShipment.getBillingAddress());
			lAccountDetails = new JSONObject(pShipment.getAccountDetails());
		} catch (JSONException e1) {
			throw new SystemException("300", new Throwable());
		}
		SimpleDateFormat simpleDateFormat = new SimpleDateFormat(lDateFormat);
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
			// add gem logo path in invoiceTemplateJson
			lDispatchSlipTemplateJson.put(WorkflowConstants.GEM_IMAGE_LOGO_PATH, ConfigReader.getProperty(WorkflowConstants.GEM_LOGO_PATH));
			// add akam logo path in invoiceTemplateJson
			lDispatchSlipTemplateJson.put(WorkflowConstants.AKAM_LOGO_PATH, ConfigReader.getProperty(WorkflowConstants.AKAM_LOGO_PATH_1));
			// add seller details in invoiceTemplateJson
			lDispatchSlipTemplateJson.put(WorkflowConstants.SELLER_LOWERCASE, lSeller);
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
			lDispatchSlipTemplateJson.put(WorkflowConstants.BILLING_ADDRESS, lBillingAddress);
			// check account details and add into invoice template JSON accordingly
			if (!lAccountDetails.has(WorkflowConstants.ACCOUNT_NO))
				lAccountDetails.put(WorkflowConstants.ACCOUNT_NO, "");
			if (!lAccountDetails.has(WorkflowConstants.IFSC_CODE))
				lAccountDetails.put(WorkflowConstants.IFSC_CODE, "");
			// add account details in invoiceTemplateJson
			lDispatchSlipTemplateJson.put(WorkflowConstants.ACCOUNT_DETAILS, lAccountDetails);
			// add shipment details in invoiceTemplateJson
			lDispatchSlipTemplateJson.put(WorkflowConstants.SHIPMENT, pShipment);
			// add order details in invoiceTemplateJson
			lDispatchSlipTemplateJson.put(WorkflowConstants.ORDER, pOrder);
			// add buyer details in invoiceTemplateJson
			lDispatchSlipTemplateJson.put(WorkflowConstants.BUYER_LOWERCASE, lBuyer);
			// add consignee details in invoiceTemplateJson
			lDispatchSlipTemplateJson.put(WorkflowConstants.CONSIGNEE, lConsignee);
			// add formatted date in invoiceTemplateJson
			lDispatchSlipTemplateJson.put(WorkflowConstants.ORDER_DATE, simpleDateFormat.format(pOrder.getConfirmedAt()));
			lDispatchSlipTemplateJson.put(WorkflowConstants.INVOICE_DATE, simpleDateFormat.format(pShipment.getInvoiceDate()));
			lDispatchSlipTemplateJson.put(WorkflowConstants.DISPATCH_DATE, simpleDateFormat.format(pShipment.getShipped_at()));
			// add seller registered address's mobile number
			String lSellerRegMobileNo = "";
			if (StringUtils.isNotBlank(pShipment.getSellerRegMobileNo()))
				lSellerRegMobileNo = pShipment.getSellerRegMobileNo();
			lDispatchSlipTemplateJson.put(WorkflowConstants.SELLER_REG_MOBILE_NO, lSellerRegMobileNo);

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
				totalFreightFee = totalFreightFee.add(itemFreightTotalFee).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				itemTotalPriceWithoutFreight = itemPricePerUnit.multiply(lQuantity).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				itemTotalPrice = itemTotalPriceWithoutFreight.add(itemFreightTotalFee).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				totalPrice = totalPrice.add(itemTotalPrice).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				
				// add item details in itemJson
				itemJson.put(WorkflowConstants.DESCRIPTION, lOrderItem.getTitle());
				if (lOrderItem.getHsn_code() != null && !lOrderItem.getHsn_code().equalsIgnoreCase(LiteralConstants.NULL)) {
					itemJson.put(WorkflowConstants.HSN_CODE, lOrderItem.getHsn_code());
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
				itemJson.put(LiteralConstants.FREIGHT_INTENSIVE, freightIntensive);
				itemJson.put(LiteralConstants.ITEM_FREIGHT_VALUE, itemfreightValue + "");
				itemJson.put(LiteralConstants.ITEM_FREIGHT_SGST, itemFreightSGST);
				itemJson.put(LiteralConstants.ITEM_FREIGHT_IGST, itemFreightIGST);
				itemJson.put(LiteralConstants.ITEM_FREIGHT_UTGST, itemFreightUTGST);
				itemJson.put(LiteralConstants.ITEM_FREIGHT_CGST, itemfreightCGST + "");
				itemJson.put(LiteralConstants.ITEM_FREIGHT_SGST_UGST_IGST, itemfreightSGST_UGST_IGST + "");
				itemJson.put(LiteralConstants.ITEM_FREIGHT_CESS, itemfreightCESS + "");
				itemJson.put(LiteralConstants.ITEM_FREIGHT_TOTAL_FEE, itemFreightTotalFee + "");
				// add itemJson in itemList
				itemList.add(itemJson);
			}
			// add totalPrice in invoiceTemplate JSON
			lDispatchSlipTemplateJson.put(WorkflowConstants.TOTAL_PRICE, totalPrice + "");
			String lPdfstorepath = ConfigReader.getProperty(LiteralConstants.NAS_QR_CODE_STORAGE_PATH);
			String basePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
			Calendar calendar = new GregorianCalendar();
			calendar.setTime(pShipment.getInvoiceDate());
			String year = String.valueOf(calendar.get(Calendar.YEAR));
			String lQRCodeFileStoragePath = basePath+year+lPdfstorepath;
			String lQRCodeFileName = pShipment.getNumber();
			String lQRCodeFileType = LiteralConstants.FILE_TYPE_PNG;
			StringBuilder lQRCodeFilePath = new StringBuilder();
			lQRCodeFilePath.append(lQRCodeFileStoragePath);
			lQRCodeFilePath.append(StringUtils.getDirectoryStructureByDate(pShipment.getInvoiceDate()));
			lQRCodeFilePath.append(lQRCodeFileName);
			lQRCodeFilePath.append(File.separator);
			lQRCodeFilePath.append(lQRCodeFileName);
			lQRCodeFilePath.append("_dispatchslip");
			lQRCodeFilePath.append(".");
			lQRCodeFilePath.append(lQRCodeFileType);
			String lQRCodeFilePathString = "file:" + File.separator + File.separator + lQRCodeFilePath.toString();
			// add QRCode in invoiceTemplate JSON
			lDispatchSlipTemplateJson.put(LiteralConstants.QR_CODE_PATH, lQRCodeFilePathString != null ? lQRCodeFilePathString : "");
			// add invoiceTemplateJson in rootMap
			lRootMap.put(WorkflowConstants.INVOICE_TEMPLATE, lDispatchSlipTemplateJson);
			// add itemList in rootMap
			lRootMap.put(WorkflowConstants.ITEM_LIST, itemList);
		} catch (Exception e) {
			logger.fatal("Exception in getJSONForTemplate: ", e);
			throw new SystemException("300", e);
		}
		if (logger.isDebugEnabled())
			logger.debug("Leavenig getJSONForTemplate: invoice root map: " + lRootMap);
		return lRootMap;
	}

	/**
	 * This method is used to process provided data into template
	 * @param pTemplateContent
	 * @param pRootMap
	 * @return {@code String}
	 * @throws JSONException
	 * @throws SystemException
	 */
	@SuppressWarnings("rawtypes")
	public static String applyTemplate(String pTemplateContent, Map pRootMap) throws JSONException, SystemException {
		if (logger.isDebugEnabled())
			logger.debug("Entering applyTemplate: ");
		if (StringUtils.isEmpty(pTemplateContent) || pRootMap == null)
			return null;
		String lUpdatedTemplateContent = null;
		try {
			Configuration lConfig = new Configuration(Configuration.VERSION_2_3_23);
			Template lTemplate = new Template("DISPATCH_SLIP_TEMPLATE", new StringReader(pTemplateContent), lConfig);
			Writer lOut = new StringWriter();
			lTemplate.process(pRootMap, lOut);
			lUpdatedTemplateContent = lOut.toString();
			if (logger.isDebugEnabled())
				logger.debug("Leaving applyTemplate: ");
		} catch (IOException | TemplateException e) {
			logger.fatal("Exception in applyTemplate: ", e);
			throw new SystemException("300", e);
		}
		return lUpdatedTemplateContent;
	}

	/**
	 * This method is used to generate PDF file on the basis of provided data and location
	 * @param pContent
	 * @param lFolderPath
	 * @param lFileName
	 * @param lInvoiceDate
	 * @throws CConvertException
	 * @throws SystemException
	 */
	@SuppressWarnings({ "rawtypes", "unchecked"})
	private static void generatePDF(String pContent, String lFolderPath, String lFileName, Date lInvoiceDate)
			throws CConvertException, SystemException {
		if (logger.isDebugEnabled())
			logger.debug("Entering generatePDF: ");
		String lFontPath = ConfigReader.getProperty(LiteralConstants.PDF_FONT_PATH);
		String lFileBaseURL = ConfigReader.getProperty(LiteralConstants.FILE_BASE_URL);
		CYaHPConverter lConverter = null;
		List lHeaderFooterList = new ArrayList();
		Map lProperties = new HashMap();
		lProperties.put(IHtmlToPdfTransformer.PDF_RENDERER_CLASS, IHtmlToPdfTransformer.FLYINGSAUCER_PDF_RENDERER);
		lProperties.put(IHtmlToPdfTransformer.FOP_TTF_FONT_PATH, lFontPath);
		Calendar lCalendar = new GregorianCalendar();
		lCalendar.setTime(lInvoiceDate);
		String lYear = String.valueOf(lCalendar.get(Calendar.YEAR));
		String lMonth = String.valueOf(lCalendar.get(Calendar.MONTH) + 1);
		String lDay = String.valueOf(lCalendar.get(Calendar.DATE));
		String lFilePath = lFolderPath + lYear + File.separator + lMonth + File.separator + lDay;
		String lPdfFilePath = lFilePath + File.separator + lFileName;

		File lDir = new File(lFilePath);
		if (!lDir.exists())
			lDir.mkdirs();

		try (OutputStream lOutpdf = new FileOutputStream(new File(lPdfFilePath));) {
			lConverter = new CYaHPConverter();
			lConverter.convertToPdf(pContent, IHtmlToPdfTransformer.A4P, lHeaderFooterList, lFileBaseURL, lOutpdf,
					lProperties);
			lOutpdf.flush();
			if (logger.isDebugEnabled())
				logger.debug("PDF file successfully created and saved at : " + lPdfFilePath);
		} catch (IOException e) {
			logger.fatal("Exception in generatePDF: ", e);
			throw new SystemException("300", e);
		} finally {
			if (logger.isDebugEnabled())
				logger.debug("Leaving generatePDF: ");
		}
	}
	
	public static void generateDispatchSlipForRailway(Shipment pShipment, Order pOrder, String pDispatchSlipTemplatePath, String pDispatchSlipFilePath,
			String pFileName) throws SystemException, JSONException, CConvertException {
		if (logger.isDebugEnabled())
			logger.debug("Entering generateDispatchSlipForRailway: " + pShipment.getNumber());
		File lDispatchSlipTemplateFile = new File(pDispatchSlipTemplatePath);
		String lTempString = "";
		StringBuilder sb = new StringBuilder();
		try (FileReader reader = new FileReader(lDispatchSlipTemplateFile)) {
			BufferedReader br = new BufferedReader(reader);
			while ((lTempString = br.readLine()) != null) {
				sb.append(lTempString);
			}
			br.close();
			// call generatePDF method to generate the dispatch slip PDF
			generatePDF(applyTemplate(sb.toString(), getJSONForRailwayTemplate(pShipment, pOrder, false)), pDispatchSlipFilePath, pFileName,
					pShipment.getInvoiceDate());
			if (logger.isDebugEnabled())
				logger.debug("Leaving generateDispatchSlipForRailway: " + pShipment.getNumber());
		} catch (IOException e) {
			logger.fatal("Exception in generateDispatchSlipForRailway: ", e);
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
	public static Map getJSONForRailwayTemplate(Shipment pShipment, Order pOrder, boolean isPreview) throws SystemException {
		if (logger.isDebugEnabled())
			logger.debug("Entering getJSONForRailwayTemplate: " + pShipment.getNumber());

		Map<String, Object> lRootMap = new HashMap<>();
		JSONObject lDispatchSlipTemplateJson = new JSONObject();
		String lDateFormat = WorkflowConstants.DATE_PATTERN;
		JSONObject lBillingAddress = null;
		JSONObject lAccountDetails = null;
		try {
			lBillingAddress = new JSONObject(pShipment.getBillingAddress());
			lAccountDetails = new JSONObject(pShipment.getAccountDetails());
		} catch (JSONException e1) {
			throw new SystemException("300", new Throwable());
		}
		SimpleDateFormat simpleDateFormat = new SimpleDateFormat(lDateFormat);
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
			// add gem logo path in invoiceTemplateJson
			lDispatchSlipTemplateJson.put(WorkflowConstants.GEM_IMAGE_LOGO_PATH, ConfigReader.getProperty(WorkflowConstants.GEM_LOGO_PATH));
			// add akam logo path in invoiceTemplateJson
			lDispatchSlipTemplateJson.put(WorkflowConstants.AKAM_LOGO_PATH, ConfigReader.getProperty(WorkflowConstants.AKAM_LOGO_PATH_1));
			// add seller details in invoiceTemplateJson
			lDispatchSlipTemplateJson.put(WorkflowConstants.SELLER_LOWERCASE, lSeller);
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
			lDispatchSlipTemplateJson.put(WorkflowConstants.BILLING_ADDRESS, lBillingAddress);
			// check account details and add into invoice template JSON accordingly
			if (!lAccountDetails.has(WorkflowConstants.ACCOUNT_NO))
				lAccountDetails.put(WorkflowConstants.ACCOUNT_NO, "");
			if (!lAccountDetails.has(WorkflowConstants.IFSC_CODE))
				lAccountDetails.put(WorkflowConstants.IFSC_CODE, "");
			// add account details in invoiceTemplateJson
			lDispatchSlipTemplateJson.put(WorkflowConstants.ACCOUNT_DETAILS, lAccountDetails);
			// add shipment details in invoiceTemplateJson
			lDispatchSlipTemplateJson.put(WorkflowConstants.SHIPMENT, pShipment);
			// add order details in invoiceTemplateJson
			lDispatchSlipTemplateJson.put(WorkflowConstants.ORDER, pOrder);
			// add buyer details in invoiceTemplateJson
			lDispatchSlipTemplateJson.put(WorkflowConstants.BUYER_LOWERCASE, lBuyer);
			// add consignee details in invoiceTemplateJson
			lDispatchSlipTemplateJson.put(WorkflowConstants.CONSIGNEE, lConsignee);
			// add formatted date in invoiceTemplateJson
			lDispatchSlipTemplateJson.put(WorkflowConstants.ORDER_DATE, simpleDateFormat.format(pOrder.getConfirmedAt()));
			lDispatchSlipTemplateJson.put(WorkflowConstants.INVOICE_DATE, simpleDateFormat.format(pShipment.getInvoiceDate()));
			lDispatchSlipTemplateJson.put(WorkflowConstants.DISPATCH_DATE, simpleDateFormat.format(pShipment.getShipped_at()));
			// add seller registered address's mobile number
			String lSellerRegMobileNo = "";
			if (StringUtils.isNotBlank(pShipment.getSellerRegMobileNo()))
				lSellerRegMobileNo = pShipment.getSellerRegMobileNo();
			lDispatchSlipTemplateJson.put(WorkflowConstants.SELLER_REG_MOBILE_NO, lSellerRegMobileNo);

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
						break;
					}
				}
				BigDecimal itemTotalPriceWithoutFreight = new BigDecimal(0);
				BigDecimal itemTotalPrice = new BigDecimal(0);

				BigDecimal itemPricePerUnit = lOrderItem.getUnitPrice().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN);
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
				itemTotalPriceWithoutFreight = itemPricePerUnit.multiply(lQuantity).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				itemTotalPrice = itemTotalPriceWithoutFreight.setScale(2, BigDecimal.ROUND_HALF_EVEN);
				totalPrice = totalPrice.add(itemTotalPrice).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				
				// add item details in itemJson
				itemJson.put(WorkflowConstants.DESCRIPTION, lOrderItem.getTitle());
				if (lOrderItem.getHsn_code() != null && !lOrderItem.getHsn_code().equalsIgnoreCase(LiteralConstants.NULL)) {
					itemJson.put(WorkflowConstants.HSN_CODE, lOrderItem.getHsn_code());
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
				itemJson.put(LiteralConstants.FREIGHT_INTENSIVE, freightIntensive);
				// add itemJson in itemList
				itemList.add(itemJson);
			}
			// add totalPrice in invoiceTemplate JSON
			lDispatchSlipTemplateJson.put(WorkflowConstants.TOTAL_PRICE, totalPrice + "");
			String lPdfstorepath = ConfigReader.getProperty(LiteralConstants.NAS_QR_CODE_STORAGE_PATH);
			String basePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
			Calendar calendar = new GregorianCalendar();
			calendar.setTime(pShipment.getInvoiceDate());
			String year = String.valueOf(calendar.get(Calendar.YEAR));
			String lQRCodeFileStoragePath = basePath+year+lPdfstorepath;
			String lQRCodeFileName = pShipment.getNumber();
			String lQRCodeFileType = LiteralConstants.FILE_TYPE_PNG;
			StringBuilder lQRCodeFilePath = new StringBuilder();
			lQRCodeFilePath.append(lQRCodeFileStoragePath);
			lQRCodeFilePath.append(StringUtils.getDirectoryStructureByDate(pShipment.getInvoiceDate()));
			lQRCodeFilePath.append(lQRCodeFileName);
			lQRCodeFilePath.append(File.separator);
			lQRCodeFilePath.append(lQRCodeFileName);
			lQRCodeFilePath.append("_dispatchslip");
			lQRCodeFilePath.append(".");
			lQRCodeFilePath.append(lQRCodeFileType);
			String lQRCodeFilePathString = "file:" + File.separator + File.separator + lQRCodeFilePath.toString();
			// add QRCode in invoiceTemplate JSON
			lDispatchSlipTemplateJson.put(LiteralConstants.QR_CODE_PATH, lQRCodeFilePathString != null ? lQRCodeFilePathString : "");
			// add invoiceTemplateJson in rootMap
			lRootMap.put(WorkflowConstants.INVOICE_TEMPLATE, lDispatchSlipTemplateJson);
			// add itemList in rootMap
			lRootMap.put(WorkflowConstants.ITEM_LIST, itemList);
		} catch (Exception e) {
			logger.fatal("Exception in getJSONForRailwayTemplate: ", e);
			throw new SystemException("300", e);
		}
		if (logger.isDebugEnabled())
			logger.debug("Leavenig getJSONForRailwayTemplate: invoice root map: " + lRootMap);
		return lRootMap;
	}

}
