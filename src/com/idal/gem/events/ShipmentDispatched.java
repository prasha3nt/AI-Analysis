/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.events;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.constants.WfStageConstants;
import com.idal.gem.entities.Consignee;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.OrderDeliverySlotDetails;
import com.idal.gem.entities.OrderItem;
import com.idal.gem.entities.Shipment;
import com.idal.gem.entities.ShipmentItem;
import com.idal.gem.entities.Uber;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IShipmentService;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.service.ShipmentServiceImpl;
import com.idal.gem.tools.AESUtility;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.EncryptionUtility;
import com.idal.gem.tools.JSONUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.ServiceUtil;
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
public class ShipmentDispatched implements IWorkflowEvent {
	private static final Logger logger = LogManager.getLogger(ShipmentDispatched.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in execute :: WFEntity Details :: " + pEntity);
		}

		if (pEntity.getWfAction().equalsIgnoreCase("Shipment Dispatched")) {
			this.shipmentDispatched(pEntity);
		} else if (pEntity.getWfAction().equalsIgnoreCase("ShipmentEdit")) {
			this.ShipmentEdit(pEntity);
		}
	}

	public void ShipmentEdit(WFEntity pEntity) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in ShipmentEdit in ShipmentDispatched Event");
		}

		Shipment lShipment = (Shipment) pEntity;
		try {
			LMDataAccessObject accessObject = new LMDataAccessObject();
			JSONObject dataToSend = new JSONObject();
			JSONObject invoice = new JSONObject();
			JSONObject payload = new JSONObject();

			invoice.put(LiteralConstants.URL, ConfigReader.getProperty(WorkflowConstants.SERVER_BASE_URL) + lShipment.getEncryptedShipmentNumber());
			invoice.put(WorkflowConstants.NUMBER, lShipment.getGemInvoiceNo());
			invoice.put(WorkflowConstants.INVOICED_AT, StringUtils.getDateAsString(lShipment.getInvoiceDate()));
			invoice.put(LiteralConstants.DISPATCH_MODE, lShipment.getDispatchMode());
			invoice.put(LiteralConstants.TRACKING_CODE, lShipment.getTracking_code());
			invoice.put(LiteralConstants.TRACKING_URL, lShipment.getTracking_url());
			invoice.put(WorkflowConstants.SELLER_INVOICE_NUMBER, "SN-" + lShipment.getSellerInvoiceNo());
			if (StringUtils.isNotBlank(lShipment.geteInvoiceData())) {
				invoice.put(WorkflowConstants.EINVOICE_DATA, new JSONObject(lShipment.geteInvoiceData()));
			}
			payload.put(WorkflowConstants.CONSIGNEE_POST_ID, lShipment.getPost_id());
			payload.put(WorkflowConstants.SHIPMENT_ID, lShipment.getNumber());
			payload.put(WorkflowConstants.DB_CONTRACT_NUMBER, lShipment.getOrder_number());
			payload.put(WorkflowConstants.ACCOUNT_DETAILS_1, new JSONObject(lShipment.getAccountDetails()));
			payload.put(WorkflowConstants.BILLING_ADDRESS_1, new JSONObject(lShipment.getBillingAddress()));
			if(StringUtils.isNotBlank(lShipment.getVendorGstinStatus())) {
				payload.put(WorkflowConstants.VENDOR_GSTIN_STATUS, lShipment.getVendorGstinStatus());
			} else {
				payload.put(WorkflowConstants.VENDOR_GSTIN_STATUS, "");
			}
			payload.put(WorkflowConstants.INVOICE, invoice);
			dataToSend.put(WorkflowConstants.PAYLOAD, payload);
			dataToSend.put(WorkflowConstants.AUTH_TOKEN, ConfigReader.getProperty(WorkflowConstants.INFI_AUTH_TOKEN));

			String url = ConfigReader.getProperty("infiShipmentEditUrl");
			String query = "insert into shipmentNotification(shipment_number, url, input,status, action, is_esign_done) values (?,?,?,?,?,?)";
			List<String> queryParams = new ArrayList<>();

			queryParams.add(lShipment.getNumber());
			queryParams.add(url);
			queryParams.add(dataToSend.toString());
			queryParams.add(WorkflowConstants.NEW);
			queryParams.add("ShipmentEditWhileDipatched");
			queryParams.add("0");

			int insertedRow = accessObject.executeUpdate(query, queryParams);
			if (insertedRow == 0)
				throw new SystemException("308", "");

			logger.debug("Row added in shipmentNotification " + queryParams);
		} catch (Exception exception) {
			logger.fatal("Exception while edit invoice ::  ", exception);
			throw new SystemException("308", exception);
		}
	}

	public void shipmentDispatched(WFEntity pEntity) throws SystemException {
		try {
			Shipment lShipment = (Shipment) pEntity;
			String orderNumber = lShipment.getOrder_number();
			IOrderService lOrderService = new OrderServiceImpl();
			Order lOrder = lOrderService.getOrder(orderNumber);
			if (lOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)) {
				this.serviceShipmentDispatched(pEntity);
			} else {
				String lParentShipmentNumber = lShipment.getParentShipmentNumber();
				List<ShipmentItem> lShipmentItems = lShipment.getShipment_items();
				List<Consignee> lConsigneeList = lOrder.getConsignees();
				Map<String, OrderDeliverySlotDetails> lDeliverySlotMap = new HashMap<>();
				Map<String, String> lOrderItemUomMap = new HashMap<>();
				for (Consignee lConsignee : lConsigneeList) {
					for(OrderItem lItem: lConsignee.getOrder_items()) {
						lOrderItemUomMap.put(lItem.getItemId(), lItem.getUom());
					}
					Shipment llShipment = lConsignee.getParentShipment();
					for (ShipmentItem item : llShipment.getShipment_items()) {
						List<OrderDeliverySlotDetails> lSlots = item.getDeliverySlots();
						for (OrderDeliverySlotDetails lSlot : lSlots) {
							lDeliverySlotMap.put(lSlot.getId(), lSlot);
						}
					}
					if (llShipment.getNumber().equals(lParentShipmentNumber)) {
						for (ShipmentItem lShipmentItem : lShipmentItems) {
							List<ShipmentItem> llShipmentItems = llShipment.getShipment_items();
							for (ShipmentItem lllShipmentItem : llShipmentItems) {
								if (lShipmentItem.getOrder_item_id().equalsIgnoreCase(lllShipmentItem.getOrder_item_id())
										&& lShipmentItem.getExpected_delivery_date().getTime() == lllShipmentItem
												.getExpected_delivery_date().getTime()) {
									BigDecimal lDispatchedQuanity = new BigDecimal(WorkflowConstants.GEM_ZERO);
									if (lllShipmentItem.getDispatchedQty() != null)
										lDispatchedQuanity = lllShipmentItem.getDispatchedQty();
									lDispatchedQuanity = lDispatchedQuanity.add(lShipmentItem.getDispatchedQty());
									lllShipmentItem.setDispatchedQty(lDispatchedQuanity);
	
									// Update shipment
									IShipmentService lShipmentServiceImpl = new ShipmentServiceImpl();
									if (llShipment.getWfStage().equals(WfStageConstants.SHIPMENT_CREATED)) {
										llShipment.setWfAction("ShipmentFullfillmentInProgress");
										lShipmentServiceImpl.updateAndRoute(llShipment);
									} else
										lShipmentServiceImpl.updateShipment(llShipment);
								}
							}
						}
					}
				}
	
				for (ShipmentItem lShipmentItem : lShipmentItems) {
					if (lShipmentItem.getDispatchedQty().compareTo(new BigDecimal(WorkflowConstants.GEM_ZERO)) == 1) {
						for (OrderItem lOrderItem : lOrder.getOrderItems()) {
							if (lShipmentItem.getOrder_item_id().equalsIgnoreCase(lOrderItem.getItemId())) {
								BigDecimal lDispatchedQuanity = new BigDecimal(WorkflowConstants.GEM_ZERO);
								if (lOrderItem.getDispatchedQuantity() != null)
									lDispatchedQuanity = lOrderItem.getDispatchedQuantity();
								lDispatchedQuanity = lDispatchedQuanity.add(lShipmentItem.getDispatchedQty());
								lOrderItem.setDispatchedQuantity(lDispatchedQuanity);
							}
						}
					}
				}
	
				lOrderService.updateOrderItems(lOrder);
	
				if (lOrder.getWfAction() == null || !(lOrder.getWfAction().equals(WorkflowConstants.WFACTION_FULFILMENT_IN_PROGRESS))) {
					lOrder.setWfAction(WorkflowConstants.WFACTION_FULFILMENT_IN_PROGRESS);
					IOrderService lOrderServiceImpl = new OrderServiceImpl();
					lOrderServiceImpl.updateAndRoute(lOrder);
				} else {
					IOrderService lOrderServiceImpl = new OrderServiceImpl();
					lOrderServiceImpl.updateOrder(lOrder);
				}
	
				JSONObject lJsonInfiRequest = new JSONObject();
				lJsonInfiRequest.put(WorkflowConstants.DB_CONTRACT_NUMBER, lShipment.getOrder_number());
				lJsonInfiRequest.put(WorkflowConstants.CONSIGNEE_POST_ID, lShipment.getPost_id());
				lJsonInfiRequest.put(WorkflowConstants.SHIPMENT_ID, lShipment.getNumber());
				lJsonInfiRequest.put("TReDS_Seller_Eligible", lShipment.getTredsSellerEligible());
	
				if (StringUtils.isNotBlank(lShipment.getInvoice_type())) {
					if (lShipment.getInvoice_type().equalsIgnoreCase(WorkflowConstants.REPLACEMENT)
							|| lShipment.getInvoice_type().equalsIgnoreCase(WorkflowConstants.RECTIFICATION)) {
						IShipmentService lIShipmentService = new ShipmentServiceImpl();
						Shipment lDbParentShipment = lIShipmentService.getShipmentByNumber(lParentShipmentNumber);
						lJsonInfiRequest.put(LiteralConstants.MKP_SHIPMENT_ID, lDbParentShipment.getMkp_shipment_id());
					} else {
						lJsonInfiRequest.put(LiteralConstants.MKP_SHIPMENT_ID, "");
					}
				}
	
				JSONObject lJsonInvoice = new JSONObject();
				lJsonInvoice.put(WorkflowConstants.NUMBER, lShipment.getGemInvoiceNo());
				String lEncrptedShipmentNumber = EncryptionUtility.doBase64Encode(
						AESUtility.doEncrypt(lShipment.getNumber(), ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY)));
				lJsonInvoice.put(WorkflowConstants.SELLER_INVOICE_NUMBER, "SN-" + lShipment.getSellerInvoiceNo());
				lJsonInvoice.put(WorkflowConstants.INVOICED_AT, StringUtils.getDateAsString(lShipment.getInvoiceDate()));
				lJsonInvoice.put("gem_invoice_date", StringUtils.getDateAsString(lShipment.getCreateOn()));
				String lInvoiceFilePath = ConfigReader.getProperty(WorkflowConstants.SERVER_BASE_URL) + lEncrptedShipmentNumber;
				lJsonInvoice.put(LiteralConstants.URL, lInvoiceFilePath);
				String lSellerTaxInvoiceFilePath = ConfigReader.getProperty(WorkflowConstants.FULFILMENT_BASE_URL)
						+ ConfigReader.getProperty(WorkflowConstants.FMT_SELLER_TAX_INVOICE_URL) + lEncrptedShipmentNumber;
				lJsonInvoice.put("seller_tax_invoice_url", lSellerTaxInvoiceFilePath);
				if (StringUtils.isNotBlank(lShipment.geteWayBillDocumentPath())) {
					String lSellerEwayBillFilePath = ConfigReader.getProperty(WorkflowConstants.FULFILMENT_BASE_URL)
							+ ConfigReader.getProperty("FMT_SELLER_E_WAY_BILL_URL")
							+ lShipment.getEncryptedShipmentNumber();
					lJsonInvoice.put("seller_e_way_bill_url", lSellerEwayBillFilePath);
				}
				lJsonInvoice.put(WorkflowConstants.INVOICE_TYPE, lShipment.getInvoice_type());
				if (StringUtils.isNotBlank(lShipment.getPlaceOfSupply())) {
					lJsonInvoice.put(LiteralConstants.PLACE_OF_SUPPLY, lShipment.getPlaceOfSupply());
				}
				if (StringUtils.isNotBlank(lShipment.getPlaceOfSupplyState())) {
					String[] lPlaceOfSupply = lShipment.getPlaceOfSupplyState().split(" / ");
					lJsonInvoice.put(LiteralConstants.PLACE_OF_SUUPLY_STATE, lPlaceOfSupply[0]);
					lJsonInvoice.put(LiteralConstants.PLACE_OF_SUPPLY_STATE_CODE, lPlaceOfSupply[1]);
				}
				if (StringUtils.isNotBlank(lShipment.getSupplyType())) {
					lJsonInvoice.put(LiteralConstants.SUPPLY_TYPE, lShipment.getSupplyType());
				}
				if (StringUtils.isNotBlank(lShipment.getPos_Gstin())) {
					lJsonInvoice.put(LiteralConstants.POS_GSTIN, lShipment.getPos_Gstin());
				}
				if (StringUtils.isNotBlank(lShipment.geteInvoiceData())) {
					lJsonInvoice.put(WorkflowConstants.EINVOICE_DATA, new JSONObject(lShipment.geteInvoiceData()));
				}
				JSONObject lJsonTotalAmount = new JSONObject();
				lJsonTotalAmount.put(WorkflowConstants.VALUE, lShipment.getTotal().getValue());
				lJsonTotalAmount.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());
				lJsonInvoice.put(LiteralConstants.AMOUNT, lJsonTotalAmount);
				lJsonInfiRequest.put(WorkflowConstants.INVOICE, lJsonInvoice);
	
				JSONArray lJsonArrayItems = new JSONArray();
				List<ShipmentItem> lpShipmentItems = lShipment.getShipment_items();
				for (ShipmentItem lShipmentItem : lpShipmentItems) {
					JSONObject lJsonItem = new JSONObject();
					lJsonItem.put(WorkflowConstants.ORDER_ITEM_ID, lShipmentItem.getOrder_item_id());
					lJsonItem.put(WorkflowConstants.QUANTITY, lShipmentItem.getDispatchedQty());
					String slotId = lShipmentItem.getDeliverySlotId() != null
							&& StringUtils.isNotBlank(lShipmentItem.getDeliverySlotId())
									? lDeliverySlotMap.get(lShipmentItem.getDeliverySlotId()).getSlotId()
									: "-1";
					lJsonItem.put(WorkflowConstants.SLOT_ID_1, slotId);
					if(lOrderItemUomMap.get(lShipmentItem.getOrder_item_id()) != null) {
						lJsonItem.put("uom", lOrderItemUomMap.get(lShipmentItem.getOrder_item_id()));						
					}
					JSONObject lJsonCgst = new JSONObject();
					lJsonCgst.put(WorkflowConstants.VALUE, lShipmentItem.getCGST());
					lJsonCgst.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());
	
					JSONObject lJsonSgst = new JSONObject();
					lJsonSgst.put(WorkflowConstants.VALUE, lShipmentItem.getB_sgst());
					lJsonSgst.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());
	
					JSONObject lJsonIgst = new JSONObject();
					lJsonIgst.put(WorkflowConstants.VALUE, lShipmentItem.getB_igst());
					lJsonIgst.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());
	
					JSONObject lJsonUTGST = new JSONObject();
					lJsonUTGST.put(WorkflowConstants.VALUE, lShipmentItem.getB_utgst());
					lJsonUTGST.put(WorkflowConstants.CURRENCY, lShipmentItem.getB_utgst());
	
					JSONObject lJsonCess = new JSONObject();
					lJsonCess.put(WorkflowConstants.VALUE, lShipmentItem.getCESS());
					lJsonCess.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());
	
					JSONObject lJsonFright = new JSONObject();
					if (lShipmentItem.getFreight() != null && lShipmentItem.getFreight().getValue() != null) {
						lJsonFright.put(WorkflowConstants.VALUE, lShipmentItem.getFreight().getTotalValue());
						JSONObject lFreightCGST = new JSONObject();
						lFreightCGST.put(WorkflowConstants.VALUE, lShipmentItem.getFreight().getCGST());
						lFreightCGST.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());
	
						JSONObject lFreightSGCT = new JSONObject();
						lFreightSGCT.put(WorkflowConstants.VALUE, lShipmentItem.getFreight().getSGST());
						lFreightSGCT.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());
	
						JSONObject lFreightIGST = new JSONObject();
						lFreightIGST.put(WorkflowConstants.VALUE, lShipmentItem.getFreight().getIGST());
						lFreightIGST.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());
	
						JSONObject lFreightUTGST = new JSONObject();
						lFreightUTGST.put(WorkflowConstants.VALUE, lShipmentItem.getFreight().getUTGST());
						lFreightUTGST.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());
	
						JSONObject lFreightCESS = new JSONObject();
						lFreightCESS.put(WorkflowConstants.VALUE, lShipmentItem.getFreight().getCESS());
						lFreightCESS.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());
	
						lJsonItem.put("freight_cgst", lFreightCGST);
						lJsonItem.put(LiteralConstants.FREIGHT_SGST, lFreightSGCT);
						lJsonItem.put(LiteralConstants.FREIGHT_IGST, lFreightIGST);
						lJsonItem.put(LiteralConstants.FREIGHT_UTGST, lFreightUTGST);
						lJsonItem.put("freight_cess", lFreightCESS);
					} else
						lJsonFright.put(WorkflowConstants.VALUE, "0.0");
	
					lJsonFright.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());
	
					lJsonItem.put(LiteralConstants.CGST, lJsonCgst);
					lJsonItem.put(LiteralConstants.SGST, lJsonSgst);
					lJsonItem.put(LiteralConstants.IGST, lJsonIgst);
					lJsonItem.put("utgst", lJsonUTGST);
					lJsonItem.put(LiteralConstants.CESS, lJsonCess);
	
					lJsonItem.put(WorkflowConstants.FREIGHT, lJsonFright);

					if (StringUtils.isNotBlank(lShipmentItem.getAdditionalDetails())) {
						JSONObject lAdditionalDetails = new JSONObject(lShipmentItem.getAdditionalDetails());
						lJsonItem.put(WorkflowConstants.GST_UQ_NAME, lAdditionalDetails.optString(WorkflowConstants.GST_UQ_NAME));
						lJsonItem.put(WorkflowConstants.GST_UQ_CODE, lAdditionalDetails.optString(WorkflowConstants.GST_UQ_CODE));
						lJsonItem.put(WorkflowConstants.TAXABLE_AMOUNT, lAdditionalDetails.optString(WorkflowConstants.TAXABLE_AMOUNT));
						lJsonItem.put(WorkflowConstants.TAX_RATE, lAdditionalDetails.optString(WorkflowConstants.TAX_RATE));
						lJsonItem.put(WorkflowConstants.CESS_RATE, lAdditionalDetails.optString(WorkflowConstants.CESS_RATE));
						lJsonItem.put(WorkflowConstants.CESS_IN_QUANTUM, lAdditionalDetails.optString(WorkflowConstants.CESS_IN_QUANTUM));
						lJsonItem.put(WorkflowConstants.ROUNDING_OFF, lAdditionalDetails.optString(WorkflowConstants.ROUNDING_OFF));
						lJsonItem.put(WorkflowConstants.CESS_AMOUNT, lAdditionalDetails.optString(WorkflowConstants.CESS_AMOUNT));
						//GEMFMT-1517
						IShipmentService lIShipmentService = new ShipmentServiceImpl();
						Shipment lDbParentShipment = lIShipmentService.getShipmentByNumber(lShipment.getNumber());
						List<ShipmentItem> lDbShipmentItems = lDbParentShipment.getShipment_items();
						for (ShipmentItem lDbShipmentItem : lDbShipmentItems) {
							if (lShipmentItem.getOrder_item_id().equalsIgnoreCase(lDbShipmentItem.getOrder_item_id())) {
								lShipmentItem.setEncryptedShipmentItemId(EncryptionUtility
										.doBase64Encode(AESUtility.doEncrypt(lDbShipmentItem.getItemId(),
												ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY))));
								break;
							}
						}
						if(lAdditionalDetails.has(WorkflowConstants.SVC_DETAILS) && lAdditionalDetails.get(WorkflowConstants.SVC_DETAILS) != null) {
							JSONObject svcDetails = lAdditionalDetails.optJSONObject(WorkflowConstants.SVC_DETAILS);
							String lSellerSVCFilePath = ConfigReader.getProperty(WorkflowConstants.FULFILMENT_BASE_URL)
									+ ConfigReader.getProperty("FMT_SVC_DOC_URL")
									+ lShipmentItem.getEncryptedShipmentItemId();
							svcDetails.put("svc_doc_url", lSellerSVCFilePath);
							JSONObject svcUnitPrice = new JSONObject();
							svcUnitPrice.put(WorkflowConstants.VALUE, lShipmentItem.getUnitPrice().getValue());
							svcUnitPrice.put(WorkflowConstants.CURRENCY, lShipmentItem.getUnitPrice().getCurrency());
							svcDetails.put("svc_unit_price", svcUnitPrice);
							lJsonItem.put(WorkflowConstants.SVC_DETAILS, svcDetails);
						}
						//GEMFMT-1517
					}
					if (StringUtils.isNotBlank(lShipmentItem.getPvcDocumentPath())) {
						IShipmentService lIShipmentService = new ShipmentServiceImpl();
						Shipment lDbParentShipment = lIShipmentService.getShipmentByNumber(lShipment.getNumber());
						List<ShipmentItem> lDbShipmentItems = lDbParentShipment.getShipment_items();
						for (ShipmentItem lDbShipmentItem : lDbShipmentItems) {
							if (lShipmentItem.getOrder_item_id().equalsIgnoreCase(lDbShipmentItem.getOrder_item_id())) {
								lShipmentItem.setEncryptedShipmentItemId(EncryptionUtility
										.doBase64Encode(AESUtility.doEncrypt(lDbShipmentItem.getItemId(),
												ConfigReader.getProperty("WorkflowConstants.FMT_SECRET_KEY"))));
								break;
							}
						}
						String lSellerPVCFilePath = ConfigReader.getProperty(WorkflowConstants.FULFILMENT_BASE_URL)
								+ ConfigReader.getProperty("FMT_PVC_DOC_URL")
								+ lShipmentItem.getEncryptedShipmentItemId();
						lJsonItem.put("pvc_doc_url", lSellerPVCFilePath);
						JSONObject pvcUnitPrice = new JSONObject();
						pvcUnitPrice.put(WorkflowConstants.VALUE, lShipmentItem.getUnitPrice().getValue());
						pvcUnitPrice.put(WorkflowConstants.CURRENCY, lShipmentItem.getUnitPrice().getCurrency());
						lJsonItem.put("pvc_unit_price", pvcUnitPrice);
					}
					lJsonArrayItems.put(lJsonItem);
				}
				lJsonInfiRequest.put(LiteralConstants.ITEMS, lJsonArrayItems);
	
				JSONObject lJsonDispatchDetail = new JSONObject();
				if (lShipment.getShipping_agent() != null)
					lJsonDispatchDetail.put("shipping_agent_code", lShipment.getShipping_agent());
				if (lShipment.getTracking_code() != null)
					lJsonDispatchDetail.put(LiteralConstants.TRACKING_CODE, lShipment.getTracking_code());
				if (lShipment.getTracking_url() != null)
					lJsonDispatchDetail.put("public_tracking_url", lShipment.getTracking_url());
				if (lShipment.getShipped_at() != null)
					lJsonDispatchDetail.put("shipped_at", StringUtils.getDateAsString(lShipment.getShipped_at()));
				if (StringUtils.isNotBlank(lShipment.getOnlineMediumName()))
					lJsonDispatchDetail.put("online_medium_name", lShipment.getOnlineMediumName());
				if (StringUtils.isNotBlank(lShipment.getTypeOfTransport()))
					lJsonDispatchDetail.put("type_of_transport", lShipment.getTypeOfTransport());
				if (StringUtils.isNotBlank(lShipment.getTypeOfPackages()))
					lJsonDispatchDetail.put("type_of_pacakges", lShipment.getTypeOfPackages());
				if (StringUtils.isNotBlank(lShipment.getNumberOfPackages()))
					lJsonDispatchDetail.put("number_of_packages", lShipment.getNumberOfPackages());
				lJsonDispatchDetail.put(LiteralConstants.DISPATCH_MODE, lShipment.getDispatchMode());

				lJsonInfiRequest.put("dispatch_details", lJsonDispatchDetail);
	
				JSONObject lBillingAddress = new JSONObject(lShipment.getBillingAddress());
				lJsonInfiRequest.put(WorkflowConstants.BILLING_ADDRESS_1, lBillingAddress);
				lJsonInfiRequest.put(WorkflowConstants.ACCOUNT_DETAILS_1, new JSONObject(lShipment.getAccountDetails()));
	
				if (lBillingAddress.has(WorkflowConstants.GSTIN_1) && !lBillingAddress.getString(WorkflowConstants.GSTIN_1).equalsIgnoreCase(LiteralConstants.NULL)
						&& !lBillingAddress.getString(WorkflowConstants.GSTIN_1).equalsIgnoreCase("")) {
					lJsonInfiRequest.put(WorkflowConstants.GSTIN_LOWERCASE, lBillingAddress.getString(WorkflowConstants.GSTIN_1));
				} else if (lOrder.getSeller().getGSTIN() != null && !lOrder.getSeller().getGSTIN().equalsIgnoreCase("")
						&& !lOrder.getSeller().getGSTIN().equalsIgnoreCase(LiteralConstants.NULL)) {
					lJsonInfiRequest.put(WorkflowConstants.GSTIN_LOWERCASE, lOrder.getSeller().getGSTIN());
				}
	
				if(StringUtils.isNotBlank(lShipment.getVendorGstinStatus()))
					lJsonInfiRequest.put(WorkflowConstants.VENDOR_GSTIN_STATUS, lShipment.getVendorGstinStatus());
				else
					lJsonInfiRequest.put(WorkflowConstants.VENDOR_GSTIN_STATUS, "");
	
				JSONObject lJsonShipmentDispatch = new JSONObject();
				String infiAuthToken = ConfigReader.getProperty(WorkflowConstants.INFI_AUTH_TOKEN);
				lJsonShipmentDispatch.put(WorkflowConstants.AUTH_TOKEN, infiAuthToken);
				lJsonShipmentDispatch.put(WorkflowConstants.PAYLOAD, lJsonInfiRequest);
	
				if (logger.isDebugEnabled())
					logger.debug("Infibeam JSON for invoice api" + lJsonShipmentDispatch);
	
				String infiInvoiceURL = ConfigReader.getProperty("infiInvoiceURL");
				String queryNofityDispatched = QueryHelper.getQueryByName("insert_shipmentNotification");
				List<String> queryParam = new ArrayList<String>();
				queryParam.add(lShipment.getNumber());
				queryParam.add(infiInvoiceURL);
				queryParam.add(lJsonShipmentDispatch.toString());
				queryParam.add("");
				queryParam.add(WorkflowConstants.NEW);
				queryParam.add(pEntity.getWfAction());
				queryParam.add("0");
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				int addedRow = lmDataAccessObject.executeUpdate(queryNofityDispatched, queryParam);
				if (addedRow != 1) {
					throw new SystemException("305", new Throwable());
				}
				addedRow = shipmentNotificationInsertPayment(lJsonShipmentDispatch, lShipment.getNumber(),
						lmDataAccessObject, queryNofityDispatched, lOrder.getSeller().getArx_seller_id(),
						pEntity.getWfAction());
				if (addedRow != 1) {
					throw new SystemException("305", new Throwable());
				}
			}
		} catch (Exception e) {
			logger.fatal("Exception in ShimentDispachted Event", e);
			throw new SystemException("305", e);
		}
	}

	public void serviceShipmentDispatched(WFEntity pEntity) throws SystemException {
		try {
			Shipment lShipment = (Shipment) pEntity;
			String orderNumber = lShipment.getOrder_number();
			IOrderService lOrderService = new OrderServiceImpl();
			Order lOrder = lOrderService.getOrder(orderNumber);
			String lParentShipmentNumber = lShipment.getParentShipmentNumber();
			List<ShipmentItem> lShipmentItems = lShipment.getShipment_items();
			List<Consignee> lConsigneeList = lOrder.getConsignees();
			for (Consignee lConsignee : lConsigneeList) {
				Shipment llShipment = lConsignee.getParentShipment();
				if (llShipment.getNumber().equals(lParentShipmentNumber)) {
					for (ShipmentItem lShipmentItem : lShipmentItems) {
						List<ShipmentItem> llShipmentItems = llShipment.getShipment_items();
						for (ShipmentItem lllShipmentItem : llShipmentItems) {
							if (lShipmentItem.getOrder_item_id().equalsIgnoreCase(lllShipmentItem.getOrder_item_id())) {
								// Update shipment
								IShipmentService lShipmentServiceImpl = new ShipmentServiceImpl();
								if (llShipment.getWfStage().equals(WfStageConstants.SHIPMENT_CREATED)) {
									llShipment.setWfAction("ShipmentFullfillmentInProgress");
									lShipmentServiceImpl.updateAndRoute(llShipment);
								} else
									lShipmentServiceImpl.updateShipment(llShipment);
							}
						}
					}
				}
			}
			lOrderService.updateOrderItems(lOrder);
			if (lOrder.getWfAction() == null || (!lOrder.getWfAction().equals(WorkflowConstants.WFACTION_FULFILMENT_IN_PROGRESS) && !lOrder.getWfStatus().equalsIgnoreCase(WorkflowConstants.WFSTATUS_WATING_FOR_INVOCING_POST_CANCELLATION))) {
				lOrder.setWfAction(WorkflowConstants.WFACTION_FULFILMENT_IN_PROGRESS);
				IOrderService lOrderServiceImpl = new OrderServiceImpl();
				lOrderServiceImpl.updateAndRoute(lOrder);
			} else {
				IOrderService lOrderServiceImpl = new OrderServiceImpl();
				lOrderServiceImpl.updateOrder(lOrder);
			}

			JSONObject lJsonInfiRequest = new JSONObject();
			lJsonInfiRequest.put(WorkflowConstants.DB_CONTRACT_NUMBER, lShipment.getOrder_number());
			lJsonInfiRequest.put(WorkflowConstants.CONSIGNEE_POST_ID, lShipment.getPost_id());
			lJsonInfiRequest.put(WorkflowConstants.SHIPMENT_ID, lShipment.getNumber());
			lJsonInfiRequest.put("TReDS_Seller_Eligible", lShipment.getTredsSellerEligible());
			lJsonInfiRequest.put(LiteralConstants.OFFERING_TTPE, lOrder.getOffering_type());

			JSONObject lJsonInvoice = new JSONObject();
			lJsonInvoice.put(WorkflowConstants.NUMBER, lShipment.getGemInvoiceNo());
			lJsonInvoice.put(WorkflowConstants.SELLER_INVOICE_NUMBER, "SN-" + lShipment.getSellerInvoiceNo());
			lJsonInvoice.put(WorkflowConstants.INVOICED_AT, StringUtils.getDateAsString(lShipment.getInvoiceDate()));
			lJsonInvoice.put("gem_invoice_date", StringUtils.getDateAsString(lShipment.getCreateOn()));
			String lInvoiceFilePath = ConfigReader.getProperty(WorkflowConstants.SERVER_BASE_URL) + lShipment.getEncryptedShipmentNumber();
			lJsonInvoice.put(LiteralConstants.URL, lInvoiceFilePath);
			String lSellerTaxInvoiceFilePath = ConfigReader.getProperty(WorkflowConstants.FULFILMENT_BASE_URL)
					+ ConfigReader.getProperty(WorkflowConstants.FMT_SELLER_TAX_INVOICE_URL) + lShipment.getEncryptedShipmentNumber();
			lJsonInvoice.put("seller_tax_invoice_url", lSellerTaxInvoiceFilePath);
			String lSellerSupportingDocPath = ConfigReader.getProperty(WorkflowConstants.FULFILMENT_BASE_URL)
					+ ConfigReader.getProperty("FMT_SELLER_SUPPORTING_DOC_URL")
					+ lShipment.getEncryptedShipmentNumber();
			lJsonInvoice.put("seller_supporting_doc_url", lSellerSupportingDocPath);
			lJsonInvoice.put(WorkflowConstants.INVOICE_TYPE, lShipment.getInvoice_type());
			lJsonInvoice.put(LiteralConstants.SERVICE_CODE, lShipment.getServiceCode());
			lJsonInvoice.put(WorkflowConstants.BILLING_START_DATE, StringUtils.getDateAsString(lShipment.getBillingStartDate()));
			lJsonInvoice.put(WorkflowConstants.BILLING_END_DATE, StringUtils.getDateAsString(lShipment.getBillingEndDate()));

			if (StringUtils.isNotBlank(lShipment.getPlaceOfSupply())) {
				lJsonInvoice.put(LiteralConstants.PLACE_OF_SUPPLY, lShipment.getPlaceOfSupply());
			}
			if (StringUtils.isNotBlank(lShipment.getPlaceOfSupplyState())) {
				String[] lPlaceOfSupply = lShipment.getPlaceOfSupplyState().split(" / ");
				lJsonInvoice.put(LiteralConstants.PLACE_OF_SUUPLY_STATE, lPlaceOfSupply[0]);
				lJsonInvoice.put(LiteralConstants.PLACE_OF_SUPPLY_STATE_CODE, lPlaceOfSupply[1]);
			}
			if (StringUtils.isNotBlank(lShipment.getSupplyType())) {
				lJsonInvoice.put(LiteralConstants.SUPPLY_TYPE, lShipment.getSupplyType());
			}
			if (StringUtils.isNotBlank(lShipment.getPos_Gstin())) {
				lJsonInvoice.put(LiteralConstants.POS_GSTIN, lShipment.getPos_Gstin());
			}
			if (StringUtils.isNotBlank(lShipment.geteInvoiceData())) {
				lJsonInvoice.put(WorkflowConstants.EINVOICE_DATA, new JSONObject(lShipment.geteInvoiceData()));
			}
			JSONObject lJsonTotalAmount = new JSONObject();
			lJsonTotalAmount.put(WorkflowConstants.VALUE, lShipment.getTotal().getValue());
			lJsonTotalAmount.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());
			lJsonInvoice.put(LiteralConstants.AMOUNT, lJsonTotalAmount);

			JSONObject lTotalBeforeDeduction = new JSONObject();
			lTotalBeforeDeduction.put("curruncy", lShipment.getTotalBeforeDeduction().getCurrency());
			lTotalBeforeDeduction.put(WorkflowConstants.VALUE, lShipment.getTotalBeforeDeduction().getValue());
			lJsonInvoice.put("amount_before_deduction", lTotalBeforeDeduction);

			lJsonInfiRequest.put(WorkflowConstants.INVOICE, lJsonInvoice);

			JSONArray lJsonArrayItems = new JSONArray();
			List<ShipmentItem> lpShipmentItems = lShipment.getShipment_items();
			for (ShipmentItem lShipmentItem : lpShipmentItems) {
				JSONObject lJsonItem = new JSONObject();
				lJsonItem.put(WorkflowConstants.ORDER_ITEM_ID, lShipmentItem.getOrder_item_id());

				// GEMFMT-1787
				JSONObject lInvoiceTypeJson = new JSONObject();
				if (lShipmentItem.getInvoiceType() != null) {
					lInvoiceTypeJson.put(LiteralConstants.DISPLAY_NAME_1, lShipmentItem.getInvoiceType().getDisplayName());
					lInvoiceTypeJson.put("val", lShipmentItem.getInvoiceType().getVariableName());
					lJsonItem.put(WorkflowConstants.INVOICE_TYPE, lInvoiceTypeJson);
				}

				JSONArray lQuantityParamsJsonArray = new JSONArray();
				if (lShipmentItem.getInvoicingQuantityParams() != null) {
					JSONObject lQuantityParamsJsonObject = new JSONObject();
					lQuantityParamsJsonObject.put(LiteralConstants.DISPLAY_NAME,
							lShipmentItem.getInvoicingQuantityParams().getDisplayName());
					lQuantityParamsJsonObject.put(LiteralConstants.VARIABLE_NAME_1,
							lShipmentItem.getInvoicingQuantityParams().getVariableName());
					lQuantityParamsJsonObject.put("code", lShipmentItem.getInvoicingQuantityParams().getCode());
					lQuantityParamsJsonObject.put(WorkflowConstants.VALUE, lShipmentItem.getServiceSuppliedQty());
					lQuantityParamsJsonArray.put(lQuantityParamsJsonObject);
				}
				lJsonItem.put(LiteralConstants.INVOICING_QUANTITY_PARAMS, lQuantityParamsJsonArray);

				JSONObject addOnJson = new JSONObject();
				if (lShipmentItem.getServiceAddOn() != null && !lShipmentItem.getServiceAddOn().isEmpty()) {
					for (int i = 0; i < lShipmentItem.getServiceAddOn().size(); i++) {
						JSONObject addOnJson1 = new JSONObject();
						addOnJson1.put(WorkflowConstants.VALUE, lShipmentItem.getServiceAddOn().get(i).getValue());
						addOnJson1.put(WorkflowConstants.CURRENCY, lShipmentItem.getServiceAddOn().get(i).getCurrency());
						addOnJson.put(lShipmentItem.getServiceAddOn().get(i).getCode(), addOnJson1);
					}
					lJsonItem.put("addons", addOnJson);
				}
				//GEMFMT-1787 starts
				BigDecimal lCracDeduction = lShipmentItem.getCracDeduction().getValue();
				BigDecimal lTotalBaseCost = lShipmentItem.getTotalBaseCost().getValue();
				String lTotalBaseCostCurrency = lShipmentItem.getTotalBaseCost().getCurrency();
				String lCracDeductionCurrency = lShipmentItem.getCracDeduction().getCurrency();
				if (lOrder.isUberInvoice() && lShipmentItem.getUber() != null) {
					
					lCracDeduction = new BigDecimal(WorkflowConstants.GEM_ZERO);
					lTotalBaseCost = lShipment.getTotal().getValue();
					JSONObject lUber = new JSONObject();
					Uber lUberDetails = lShipmentItem.getUber();
					if (lUberDetails != null) {
						
						lUber.put("uber_service_amount", JSONUtility.convertAmountAndCurrencyToJson(lShipmentItem.getTotalBaseCost().getValue(), lTotalBaseCostCurrency));
						lUber.put("other_adjustments", JSONUtility.convertAmountAndCurrencyToJson(lUberDetails.getOtherAdjustments(), lTotalBaseCostCurrency));
						lUber.put("uber_adjustments", JSONUtility.convertAmountAndCurrencyToJson(lShipmentItem.getCracDeduction().getValue(), lCracDeductionCurrency));
						
						JSONObject lJsonDriverDetails = new JSONObject();
						
						lJsonDriverDetails.put("total", JSONUtility.convertAmountAndCurrencyToJson(lUberDetails.getDriverFeeTotal(), lTotalBaseCostCurrency));
						lJsonDriverDetails.put(WorkflowConstants.TAXABLE_AMOUNT, JSONUtility.convertAmountAndCurrencyToJson(lUberDetails.getTaxableAmount(), lTotalBaseCostCurrency));
						lJsonDriverDetails.put(LiteralConstants.CGST, JSONUtility.convertAmountAndCurrencyToJson(lUberDetails.getCgst(), lTotalBaseCostCurrency));
						lJsonDriverDetails.put(LiteralConstants.SGST, JSONUtility.convertAmountAndCurrencyToJson(lUberDetails.getSgst(), lTotalBaseCostCurrency));
						lJsonDriverDetails.put(LiteralConstants.IGST, JSONUtility.convertAmountAndCurrencyToJson(lUberDetails.getIgst(), lTotalBaseCostCurrency));
						lJsonDriverDetails.put("gst", JSONUtility.convertAmountAndCurrencyToJson(lUberDetails.getGst(), lTotalBaseCostCurrency));
						lJsonDriverDetails.put(WorkflowConstants.ROUNDING_OFF, JSONUtility.convertAmountAndCurrencyToJson(BigDecimal.valueOf(lUberDetails.getRoundingOff()), lTotalBaseCostCurrency));
						
						lJsonDriverDetails.put(WorkflowConstants.TAX_RATE, lUberDetails.getTaxRate());
						lJsonDriverDetails.put(WorkflowConstants.SAC_CODE, lUberDetails.getSacCode());
	
						lUber.put("driver_details", lJsonDriverDetails);
					}
					lJsonItem.put("uber", lUber);
				}
				// GEMFMT-1787 ends
				JSONObject lJsonTotalBaseCost = new JSONObject();
				lJsonTotalBaseCost.put(WorkflowConstants.VALUE, lTotalBaseCost);
				lJsonTotalBaseCost.put(WorkflowConstants.CURRENCY, lShipmentItem.getTotalBaseCost().getCurrency());
				lJsonItem.put(LiteralConstants.TOTAL_BASE_COST, lJsonTotalBaseCost);

				JSONObject lJsonCgst = new JSONObject();
				lJsonCgst.put(WorkflowConstants.VALUE, lShipmentItem.getCGST());
				lJsonCgst.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());

				JSONObject lJsonSgst = new JSONObject();
				lJsonSgst.put(WorkflowConstants.VALUE, lShipmentItem.getSGST());
				lJsonSgst.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());

				JSONObject lJsonIgst = new JSONObject();
				lJsonIgst.put(WorkflowConstants.VALUE, lShipmentItem.getB_igst());
				lJsonIgst.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());

				JSONObject lJsonUTGST = new JSONObject();
				lJsonUTGST.put(WorkflowConstants.VALUE, lShipmentItem.getB_utgst());
				lJsonUTGST.put(WorkflowConstants.CURRENCY, lShipmentItem.getB_utgst());
				
				JSONArray lServiceNonDeliveryDeductionJsonArray = new JSONArray();
				JSONObject lJsonServiceNonDeliveryDeduction = new JSONObject();
				lJsonServiceNonDeliveryDeduction.put(WorkflowConstants.VALUE, lCracDeduction);
				lJsonServiceNonDeliveryDeduction.put(WorkflowConstants.CURRENCY, lCracDeductionCurrency);
				lServiceNonDeliveryDeductionJsonArray.put(lJsonServiceNonDeliveryDeduction);
				lJsonItem.put(LiteralConstants.SERVICE_NON_DELIVERY_DEDUCTION, lServiceNonDeliveryDeductionJsonArray);
				
				JSONObject lJsonCess = new JSONObject();
				lJsonCess.put(WorkflowConstants.VALUE, lShipmentItem.getCESS());
				lJsonCess.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());

				JSONObject lJsonFright = new JSONObject();
				if (lShipmentItem.getFreight() != null && lShipmentItem.getFreight().getValue() != null) {
					lJsonFright.put(WorkflowConstants.VALUE, lShipmentItem.getFreight().getTotalValue());
					JSONObject lFreightCGST = new JSONObject();
					lFreightCGST.put(WorkflowConstants.VALUE, lShipmentItem.getFreight().getCGST());
					lFreightCGST.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());

					JSONObject lFreightSGCT = new JSONObject();
					lFreightSGCT.put(WorkflowConstants.VALUE, lShipmentItem.getFreight().getSGST());
					lFreightSGCT.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());

					JSONObject lFreightIGST = new JSONObject();
					lFreightIGST.put(WorkflowConstants.VALUE, lShipmentItem.getFreight().getIGST());
					lFreightIGST.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());

					JSONObject lFreightUTGST = new JSONObject();
					lFreightUTGST.put(WorkflowConstants.VALUE, lShipmentItem.getFreight().getUTGST());
					lFreightUTGST.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());

					JSONObject lFreightCESS = new JSONObject();
					lFreightCESS.put(WorkflowConstants.VALUE, lShipmentItem.getFreight().getCESS());
					lFreightCESS.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());

					lJsonItem.put("freight_cgst", lFreightCGST);
					lJsonItem.put(LiteralConstants.FREIGHT_SGST, lFreightSGCT);
					lJsonItem.put(LiteralConstants.FREIGHT_IGST, lFreightIGST);
					lJsonItem.put(LiteralConstants.FREIGHT_UTGST, lFreightUTGST);
					lJsonItem.put("freight_cess", lFreightCESS);

					if (StringUtils.isNotBlank(lShipmentItem.getAdditionalDetails())) {
						JSONObject lAdditionalDetails = new JSONObject(lShipmentItem.getAdditionalDetails());
						lJsonItem.put(WorkflowConstants.GST_UQ_NAME, lAdditionalDetails.optString(WorkflowConstants.GST_UQ_NAME));
						lJsonItem.put(WorkflowConstants.GST_UQ_CODE, lAdditionalDetails.optString(WorkflowConstants.GST_UQ_CODE));
						lJsonItem.put(WorkflowConstants.TAXABLE_AMOUNT, lAdditionalDetails.optString(WorkflowConstants.TAXABLE_AMOUNT));
						lJsonItem.put(WorkflowConstants.TAX_RATE, lAdditionalDetails.optString(WorkflowConstants.TAX_RATE));
						lJsonItem.put(WorkflowConstants.CESS_RATE, lAdditionalDetails.optString(WorkflowConstants.CESS_RATE));
						lJsonItem.put(WorkflowConstants.CESS_IN_QUANTUM, lAdditionalDetails.optString(WorkflowConstants.CESS_IN_QUANTUM));
						lJsonItem.put(WorkflowConstants.ROUNDING_OFF, lAdditionalDetails.optString(WorkflowConstants.ROUNDING_OFF));
						lJsonItem.put(WorkflowConstants.CESS_AMOUNT, lAdditionalDetails.optString(WorkflowConstants.CESS_AMOUNT));
					}
				} else
					lJsonFright.put(WorkflowConstants.VALUE, "0.0");

				lJsonFright.put(WorkflowConstants.CURRENCY, lShipment.getTotal().getCurrency());

				lJsonItem.put(LiteralConstants.CGST, lJsonCgst);
				lJsonItem.put(LiteralConstants.SGST, lJsonSgst);
				lJsonItem.put(LiteralConstants.IGST, lJsonIgst);
				lJsonItem.put("utgst", lJsonUTGST);
				lJsonItem.put(LiteralConstants.CESS, lJsonCess);

				lJsonItem.put(WorkflowConstants.FREIGHT, lJsonFright);
				lJsonArrayItems.put(lJsonItem);
			}
			lJsonInfiRequest.put(LiteralConstants.ITEMS, lJsonArrayItems);

			JSONObject lBillingAddress = new JSONObject(lShipment.getBillingAddress());
			lJsonInfiRequest.put(WorkflowConstants.BILLING_ADDRESS_1, lBillingAddress);
			lJsonInfiRequest.put(WorkflowConstants.ACCOUNT_DETAILS_1, new JSONObject(lShipment.getAccountDetails()));

			if (lBillingAddress.has(WorkflowConstants.GSTIN_1) && !lBillingAddress.getString(WorkflowConstants.GSTIN_1).equalsIgnoreCase(LiteralConstants.NULL)
					&& !lBillingAddress.getString(WorkflowConstants.GSTIN_1).equalsIgnoreCase("")) {
				lJsonInfiRequest.put(WorkflowConstants.GSTIN_LOWERCASE, lBillingAddress.getString(WorkflowConstants.GSTIN_1));
			} else if (lOrder.getSeller().getGSTIN() != null && !lOrder.getSeller().getGSTIN().equalsIgnoreCase("")
					&& !lOrder.getSeller().getGSTIN().equalsIgnoreCase(LiteralConstants.NULL)) {
				lJsonInfiRequest.put(WorkflowConstants.GSTIN_LOWERCASE, lOrder.getSeller().getGSTIN());
			}

			if (StringUtils.isNotBlank(lShipment.getVendorGstinStatus()))
				lJsonInfiRequest.put(WorkflowConstants.VENDOR_GSTIN_STATUS, lShipment.getVendorGstinStatus());
			else
				lJsonInfiRequest.put("vendor_gstin_status", "");
			String lShippedAt = null;
			JSONObject lJsonDispatchDetail = new JSONObject();
			lJsonDispatchDetail.put(LiteralConstants.DISPATCH_MODE, "NA");
			lJsonDispatchDetail.put("shipped_at", "NA");
			lJsonInfiRequest.put("dispatch_details", lJsonDispatchDetail);

			JSONObject lJsonShipmentDispatch = new JSONObject();
			String infiAuthToken = ConfigReader.getProperty(WorkflowConstants.INFI_AUTH_TOKEN);
			lJsonShipmentDispatch.put(WorkflowConstants.AUTH_TOKEN, infiAuthToken);
			lJsonShipmentDispatch.put(WorkflowConstants.PAYLOAD, lJsonInfiRequest);

			if (logger.isDebugEnabled())
				logger.debug("Infibeam JSON for invoice api" + lJsonShipmentDispatch);

			String infiInvoiceURL = ConfigReader.getProperty("infiInvoiceURL");
			String queryNofityDispatched = QueryHelper.getQueryByName("insert_shipmentNotification");
			List<String> queryParam = new ArrayList<String>();
			queryParam.add(lShipment.getNumber());
			queryParam.add(infiInvoiceURL);
			queryParam.add(lJsonShipmentDispatch.toString());
			queryParam.add("");
			queryParam.add(WorkflowConstants.NEW);
			queryParam.add(pEntity.getWfAction());
			queryParam.add("0");
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			int addedRow = lmDataAccessObject.executeUpdate(queryNofityDispatched, queryParam);
			if (addedRow != 1) {
				throw new SystemException("305", new Throwable());
			}
			addedRow = shipmentNotificationInsertPayment(lJsonShipmentDispatch, lShipment.getNumber(),
					lmDataAccessObject, queryNofityDispatched, lOrder.getSeller().getArx_seller_id(),
					pEntity.getWfAction());
			if (addedRow != 1) {
				throw new SystemException("305", new Throwable());
			}
		} catch (Exception e) {
			logger.fatal("Exception in ShimentDispachted Event", e);
			throw new SystemException("305", e);
		}
	}

	private int shipmentNotificationInsertPayment(JSONObject pJsonShipmentDispatch, String pShipmentNumber,
			LMDataAccessObject pLMDataAccessObject, String pQueryNofityDispatched, String pArxSellerId,
			String pWfAction) throws Exception {
		String lPaymentMode = WorkflowConstants.RAIL;
		String lRequestType = "INVOICE";
		String lClientId = "Fulfilment";
		Long lTimeStamp = new Date().getTime();

		StringBuilder lCheckSumInputString = new StringBuilder();
		lCheckSumInputString.append(lPaymentMode);
		lCheckSumInputString.append(lRequestType);
		lCheckSumInputString.append(lClientId);
		lCheckSumInputString.append(ConfigReader.getProperty(LiteralConstants.PAYMENT_SYSTEM_INVOICE_PUSH_CHECKSUM_CONSTANT));
		lCheckSumInputString.append(lTimeStamp.toString());
		lCheckSumInputString.append(pArxSellerId);
		lCheckSumInputString.append(pShipmentNumber);

		String lCheckSum = EncryptionUtility.paymentCheckSumLogic(lCheckSumInputString.toString());

		pJsonShipmentDispatch.put(LiteralConstants.REQUEST_TYPE, lRequestType);
		pJsonShipmentDispatch.put("PAYMENT_MODE", lPaymentMode);
		pJsonShipmentDispatch.put("USER_ID", pArxSellerId);
		pJsonShipmentDispatch.put(LiteralConstants.TIMESTAMP, lTimeStamp.toString());
		pJsonShipmentDispatch.put(LiteralConstants.CHECKSUM, lCheckSum);
		pJsonShipmentDispatch.put("GEM_UID", pShipmentNumber);
		pJsonShipmentDispatch.put(LiteralConstants.CLIENT_ID, lClientId);

		if (logger.isDebugEnabled()) {
			logger.debug("Payment JSON for invoice api" + pJsonShipmentDispatch);
		}

		String paymentURL = ConfigReader.getProperty(LiteralConstants.PAYMENT_SYSTEM_INVOICE_PUSH_URL);
		List<String> queryParam = new ArrayList<String>();
		queryParam.add(pShipmentNumber);
		queryParam.add(paymentURL);
		queryParam.add(pJsonShipmentDispatch.toString());
		queryParam.add("");
		queryParam.add(WorkflowConstants.NEW);
		queryParam.add(pWfAction);
		queryParam.add("0");

		return pLMDataAccessObject.executeUpdate(pQueryNofityDispatched, queryParam);
	}
}