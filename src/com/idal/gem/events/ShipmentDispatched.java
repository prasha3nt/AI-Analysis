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
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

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

			invoice.put("url", ConfigReader.getProperty("serverBaseURL") + lShipment.getEncryptedShipmentNumber());
			invoice.put("number", lShipment.getGemInvoiceNo());
			invoice.put("invoiced_at", StringUtils.getDateAsString(lShipment.getInvoiceDate()));
			invoice.put("dispatch_mode", lShipment.getDispatchMode());
			invoice.put("tracking_code", lShipment.getTracking_code());
			invoice.put("tracking_url", lShipment.getTracking_url());
			invoice.put("seller_invoice_number", "SN-" + lShipment.getSellerInvoiceNo());
			if (StringUtils.isNotBlank(lShipment.geteInvoiceData())) {
				invoice.put("einvoice_data", new JSONObject(lShipment.geteInvoiceData()));
			}
			payload.put("consignee_post_id", lShipment.getPost_id());
			payload.put("shipment_id", lShipment.getNumber());
			payload.put("contract_number", lShipment.getOrder_number());
			payload.put("account_details", new JSONObject(lShipment.getAccountDetails()));
			payload.put("billing_address", new JSONObject(lShipment.getBillingAddress()));
			if(StringUtils.isNotBlank(lShipment.getVendorGstinStatus())) {
				payload.put("vendor_gstin_status", lShipment.getVendorGstinStatus());
			} else {
				payload.put("vendor_gstin_status", "");
			}
			payload.put("invoice", invoice);
			dataToSend.put("payload", payload);
			dataToSend.put("auth_token", ConfigReader.getProperty("INFI_AUTH_TOKEN"));

			String url = ConfigReader.getProperty("infiShipmentEditUrl");
			String query = "insert into shipmentNotification(shipment_number, url, input,status, action, is_esign_done) values (?,?,?,?,?,?)";
			List<String> queryParams = new ArrayList<>();

			queryParams.add(lShipment.getNumber());
			queryParams.add(url);
			queryParams.add(dataToSend.toString());
			queryParams.add("NEW");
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
			} else if (lOrder.getAud() != null && lOrder.getAud().equalsIgnoreCase(WorkflowConstants.RAIL) && lOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_GOODS)) {
				this.shipmentDispatchedForRailway(pEntity);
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
									if (llShipment.getWfStage().equals("ShipmentCreated")) {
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
	
				if (lOrder.getWfAction() == null || !(lOrder.getWfAction().equals("fullfillmentInProgress"))) {
					lOrder.setWfAction("fullfillmentInProgress");
					IOrderService lOrderServiceImpl = new OrderServiceImpl();
					lOrderServiceImpl.updateAndRoute(lOrder);
				} else {
					IOrderService lOrderServiceImpl = new OrderServiceImpl();
					lOrderServiceImpl.updateOrder(lOrder);
				}
	
				JSONObject lJsonInfiRequest = new JSONObject();
				lJsonInfiRequest.put("contract_number", lShipment.getOrder_number());
				lJsonInfiRequest.put("consignee_post_id", lShipment.getPost_id());
				lJsonInfiRequest.put("shipment_id", lShipment.getNumber());
				lJsonInfiRequest.put("TReDS_Seller_Eligible", lShipment.getTredsSellerEligible());
	
				if (StringUtils.isNotBlank(lShipment.getInvoice_type())) {
					if (lShipment.getInvoice_type().equalsIgnoreCase(WorkflowConstants.REPLACEMENT)
							|| lShipment.getInvoice_type().equalsIgnoreCase(WorkflowConstants.RECTIFICATION)) {
						IShipmentService lIShipmentService = new ShipmentServiceImpl();
						Shipment lDbParentShipment = lIShipmentService.getShipmentByNumber(lParentShipmentNumber);
						lJsonInfiRequest.put("mkp_shipment_id", lDbParentShipment.getMkp_shipment_id());
					} else {
						lJsonInfiRequest.put("mkp_shipment_id", "");
					}
				}
	
				JSONObject lJsonInvoice = new JSONObject();
				lJsonInvoice.put("number", lShipment.getGemInvoiceNo());
				String lEncrptedShipmentNumber = EncryptionUtility.doBase64Encode(
						AESUtility.doEncrypt(lShipment.getNumber(), ConfigReader.getProperty("FMT_SECRET_KEY")));
				lJsonInvoice.put("seller_invoice_number", "SN-" + lShipment.getSellerInvoiceNo());
				lJsonInvoice.put("invoiced_at", StringUtils.getDateAsString(lShipment.getInvoiceDate()));
				lJsonInvoice.put("gem_invoice_date", StringUtils.getDateAsString(lShipment.getCreateOn()));
				String lInvoiceFilePath = ConfigReader.getProperty("serverBaseURL") + lEncrptedShipmentNumber;
				lJsonInvoice.put("url", lInvoiceFilePath);
				String lSellerTaxInvoiceFilePath = ConfigReader.getProperty("FulfilmentBaseURL")
						+ ConfigReader.getProperty("FMT_SELLER_TAX_INVOICE_URL") + lEncrptedShipmentNumber;
				lJsonInvoice.put("seller_tax_invoice_url", lSellerTaxInvoiceFilePath);
				if (StringUtils.isNotBlank(lShipment.geteWayBillDocumentPath())) {
					String lSellerEwayBillFilePath = ConfigReader.getProperty("FulfilmentBaseURL")
							+ ConfigReader.getProperty("FMT_SELLER_E_WAY_BILL_URL")
							+ lShipment.getEncryptedShipmentNumber();
					lJsonInvoice.put("seller_e_way_bill_url", lSellerEwayBillFilePath);
				}
				lJsonInvoice.put("invoice_type", lShipment.getInvoice_type());
				if (StringUtils.isNotBlank(lShipment.getPlaceOfSupply())) {
					lJsonInvoice.put("place_of_supply", lShipment.getPlaceOfSupply());
				}
				if (StringUtils.isNotBlank(lShipment.getPlaceOfSupplyState())) {
					String[] lPlaceOfSupply = lShipment.getPlaceOfSupplyState().split(" / ");
					lJsonInvoice.put("place_of_supply_state", lPlaceOfSupply[0]);
					lJsonInvoice.put("place_of_supply_state_code", lPlaceOfSupply[1]);
				}
				if (StringUtils.isNotBlank(lShipment.getSupplyType())) {
					lJsonInvoice.put("supply_type", lShipment.getSupplyType());
				}
				if (StringUtils.isNotBlank(lShipment.getPos_Gstin())) {
					lJsonInvoice.put("pos_gstin", lShipment.getPos_Gstin());
				}
				if (StringUtils.isNotBlank(lShipment.geteInvoiceData())) {
					lJsonInvoice.put("einvoice_data", new JSONObject(lShipment.geteInvoiceData()));
				}
				JSONObject lJsonTotalAmount = new JSONObject();
				lJsonTotalAmount.put("value", lShipment.getTotal().getValue());
				lJsonTotalAmount.put("currency", lShipment.getTotal().getCurrency());
				lJsonInvoice.put("amount", lJsonTotalAmount);
				lJsonInfiRequest.put("invoice", lJsonInvoice);
	
				JSONArray lJsonArrayItems = new JSONArray();
				List<ShipmentItem> lpShipmentItems = lShipment.getShipment_items();
				for (ShipmentItem lShipmentItem : lpShipmentItems) {
					JSONObject lJsonItem = new JSONObject();
					lJsonItem.put("order_item_id", lShipmentItem.getOrder_item_id());
					lJsonItem.put("quantity", lShipmentItem.getDispatchedQty());
					String slotId = lShipmentItem.getDeliverySlotId() != null
							&& StringUtils.isNotBlank(lShipmentItem.getDeliverySlotId())
									? lDeliverySlotMap.get(lShipmentItem.getDeliverySlotId()).getSlotId()
									: "-1";
					lJsonItem.put("slot_id", slotId);
					if(lOrderItemUomMap.get(lShipmentItem.getOrder_item_id()) != null) {
						lJsonItem.put("uom", lOrderItemUomMap.get(lShipmentItem.getOrder_item_id()));						
					}
					JSONObject lJsonCgst = new JSONObject();
					lJsonCgst.put("value", lShipmentItem.getCGST());
					lJsonCgst.put("currency", lShipment.getTotal().getCurrency());
	
					JSONObject lJsonSgst = new JSONObject();
					lJsonSgst.put("value", lShipmentItem.getSGST());
					lJsonSgst.put("currency", lShipment.getTotal().getCurrency());
	
					JSONObject lJsonIgst = new JSONObject();
					lJsonIgst.put("value", lShipmentItem.getB_igst());
					lJsonIgst.put("currency", lShipment.getTotal().getCurrency());
	
					JSONObject lJsonUTGST = new JSONObject();
					lJsonUTGST.put("value", lShipmentItem.getB_utgst());
					lJsonUTGST.put("currency", lShipmentItem.getB_utgst());
	
					JSONObject lJsonCess = new JSONObject();
					lJsonCess.put("value", lShipmentItem.getCESS());
					lJsonCess.put("currency", lShipment.getTotal().getCurrency());
	
					JSONObject lJsonFright = new JSONObject();
					if (lShipmentItem.getFreight() != null && lShipmentItem.getFreight().getValue() != null) {
						lJsonFright.put("value", lShipmentItem.getFreight().getTotalValue());
						JSONObject lFreightCGST = new JSONObject();
						lFreightCGST.put("value", lShipmentItem.getFreight().getCGST());
						lFreightCGST.put("currency", lShipment.getTotal().getCurrency());
	
						JSONObject lFreightSGCT = new JSONObject();
						// lFreightSGCT.put("value",lShipmentItem.getFreight().getSGST_UGST_IGST());
						lFreightSGCT.put("value", lShipmentItem.getFreight().getSGST());
						lFreightSGCT.put("currency", lShipment.getTotal().getCurrency());
	
						JSONObject lFreightIGST = new JSONObject();
						lFreightIGST.put("value", lShipmentItem.getFreight().getIGST());
						lFreightIGST.put("currency", lShipment.getTotal().getCurrency());
	
						JSONObject lFreightUTGST = new JSONObject();
						lFreightUTGST.put("value", lShipmentItem.getFreight().getUTGST());
						lFreightUTGST.put("currency", lShipment.getTotal().getCurrency());
	
						JSONObject lFreightCESS = new JSONObject();
						lFreightCESS.put("value", lShipmentItem.getFreight().getCESS());
						lFreightCESS.put("currency", lShipment.getTotal().getCurrency());
	
						lJsonItem.put("freight_cgst", lFreightCGST);
						lJsonItem.put("freight_sgst", lFreightSGCT);
						lJsonItem.put("freight_igst", lFreightIGST);
						lJsonItem.put("freight_utgst", lFreightUTGST);
						lJsonItem.put("freight_cess", lFreightCESS);
					} else
						lJsonFright.put("value", "0.0");
	
					lJsonFright.put("currency", lShipment.getTotal().getCurrency());
	
					lJsonItem.put("cgst", lJsonCgst);
					lJsonItem.put("sgst", lJsonSgst);
					lJsonItem.put("igst", lJsonIgst);
					lJsonItem.put("utgst", lJsonUTGST);
					lJsonItem.put("cess", lJsonCess);
	
					lJsonItem.put("freight", lJsonFright);

					if (StringUtils.isNotBlank(lShipmentItem.getAdditionalDetails())) {
						JSONObject lAdditionalDetails = new JSONObject(lShipmentItem.getAdditionalDetails());
						lJsonItem.put("gst_uq_name", lAdditionalDetails.optString("gst_uq_name"));
						lJsonItem.put("gst_uq_code", lAdditionalDetails.optString("gst_uq_code"));
						lJsonItem.put("taxable_amount", lAdditionalDetails.optString("taxable_amount"));
						lJsonItem.put("tax_rate", lAdditionalDetails.optString("tax_rate"));
						lJsonItem.put("cess_rate", lAdditionalDetails.optString("cess_rate"));
						lJsonItem.put("cess_in_quantum", lAdditionalDetails.optString("cess_in_quantum"));
						lJsonItem.put("rounding_off", lAdditionalDetails.optString("rounding_off"));
						lJsonItem.put("cess_amount", lAdditionalDetails.optString("cess_amount"));
						//GEMFMT-1517
						IShipmentService lIShipmentService = new ShipmentServiceImpl();
						Shipment lDbParentShipment = lIShipmentService.getShipmentByNumber(lShipment.getNumber());
						List<ShipmentItem> lDbShipmentItems = lDbParentShipment.getShipment_items();
						for (ShipmentItem lDbShipmentItem : lDbShipmentItems) {
							if (lShipmentItem.getOrder_item_id().equalsIgnoreCase(lDbShipmentItem.getOrder_item_id())) {
								lShipmentItem.setEncryptedShipmentItemId(EncryptionUtility
										.doBase64Encode(AESUtility.doEncrypt(lDbShipmentItem.getItemId(),
												ConfigReader.getProperty("FMT_SECRET_KEY"))));
								break;
							}
						}
						if(lAdditionalDetails.has("svc_details") && lAdditionalDetails.get("svc_details") != null) {
							JSONObject svcDetails = lAdditionalDetails.optJSONObject("svc_details");
							String lSellerSVCFilePath = ConfigReader.getProperty("FulfilmentBaseURL")
									+ ConfigReader.getProperty("FMT_SVC_DOC_URL")
									+ lShipmentItem.getEncryptedShipmentItemId();
							svcDetails.put("svc_doc_url", lSellerSVCFilePath);
							JSONObject svcUnitPrice = new JSONObject();
							svcUnitPrice.put("value", lShipmentItem.getUnitPrice().getValue());
							svcUnitPrice.put("currency", lShipmentItem.getUnitPrice().getCurrency());
							svcDetails.put("svc_unit_price", svcUnitPrice);
							lJsonItem.put("svc_details", svcDetails);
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
												ConfigReader.getProperty("FMT_SECRET_KEY"))));
								break;
							}
						}
						String lSellerPVCFilePath = ConfigReader.getProperty("FulfilmentBaseURL")
								+ ConfigReader.getProperty("FMT_PVC_DOC_URL")
								+ lShipmentItem.getEncryptedShipmentItemId();
						lJsonItem.put("pvc_doc_url", lSellerPVCFilePath);
						JSONObject pvcUnitPrice = new JSONObject();
						pvcUnitPrice.put("value", lShipmentItem.getUnitPrice().getValue());
						pvcUnitPrice.put("currency", lShipmentItem.getUnitPrice().getCurrency());
						lJsonItem.put("pvc_unit_price", pvcUnitPrice);
					}
					lJsonArrayItems.put(lJsonItem);
				}
				lJsonInfiRequest.put("items", lJsonArrayItems);
	
				JSONObject lJsonDispatchDetail = new JSONObject();
				if (lShipment.getShipping_agent() != null)
					lJsonDispatchDetail.put("shipping_agent_code", lShipment.getShipping_agent());
				if (lShipment.getTracking_code() != null)
					lJsonDispatchDetail.put("tracking_code", lShipment.getTracking_code());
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

				lJsonInfiRequest.put("dispatch_details", lJsonDispatchDetail);
	
				JSONObject lBillingAddress = new JSONObject(lShipment.getBillingAddress());
				lJsonInfiRequest.put("billing_address", lBillingAddress);
				lJsonInfiRequest.put("account_details", new JSONObject(lShipment.getAccountDetails()));
	
				if (lBillingAddress.has("Gstin") && !lBillingAddress.getString("Gstin").equalsIgnoreCase("null")
						&& !lBillingAddress.getString("Gstin").equalsIgnoreCase("")) {
					lJsonInfiRequest.put("gstin", lBillingAddress.getString("Gstin"));
				} else if (lOrder.getSeller().getGSTIN() != null && !lOrder.getSeller().getGSTIN().equalsIgnoreCase("")
						&& !lOrder.getSeller().getGSTIN().equalsIgnoreCase("null")) {
					lJsonInfiRequest.put("gstin", lOrder.getSeller().getGSTIN());
				}
	
				if(StringUtils.isNotBlank(lShipment.getVendorGstinStatus()))
					lJsonInfiRequest.put("vendor_gstin_status", lShipment.getVendorGstinStatus());
				else
					lJsonInfiRequest.put("vendor_gstin_status", "");
	
				JSONObject lJsonShipmentDispatch = new JSONObject();
				String infiAuthToken = ConfigReader.getProperty("INFI_AUTH_TOKEN");
				lJsonShipmentDispatch.put("auth_token", infiAuthToken);
				lJsonShipmentDispatch.put("payload", lJsonInfiRequest);
	
				if (logger.isDebugEnabled())
					logger.debug("Infibeam JSON for invoice api" + lJsonShipmentDispatch);
	
				String infiInvoiceURL = ConfigReader.getProperty("infiInvoiceURL");
				String queryNofityDispatched = QueryHelper.getQueryByName("insert_shipmentNotification");
				List<String> queryParam = new ArrayList<String>();
				queryParam.add(lShipment.getNumber());
				queryParam.add(infiInvoiceURL);
				queryParam.add(lJsonShipmentDispatch.toString());
				queryParam.add("");
				queryParam.add("NEW");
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
								if (llShipment.getWfStage().equals("ShipmentCreated")) {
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
			if (lOrder.getWfAction() == null || (!lOrder.getWfAction().equals("fullfillmentInProgress") && (!lOrder.getWfAction().equals(WorkflowConstants.WFACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER_FOR_SERVICE) &&
					!lOrder.getWfAction().equals(WorkflowConstants.WFACTION_FORCE_CANCELLATION_REQUEST_BY_BUYER_FOR_SERVICE)))) {
				lOrder.setWfAction("fullfillmentInProgress");
				IOrderService lOrderServiceImpl = new OrderServiceImpl();
				lOrderServiceImpl.updateAndRoute(lOrder);
			}else if(lOrder.getWfAction() != null && (lOrder.getWfAction().equals(WorkflowConstants.WFACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER_FOR_SERVICE)|| 
					(lOrder.getWfAction().equals(WorkflowConstants.WFACTION_FORCE_CANCELLATION_REQUEST_BY_BUYER_FOR_SERVICE)))) {//GEMFMT-2285
				lOrder.setWfAction(WorkflowConstants.WFACTION_ORDER_PARTIAL_COMPLETED);
				IOrderService lOrderServiceImpl = new OrderServiceImpl();
				lOrderServiceImpl.updateAndRoute(lOrder);
			}else {
				IOrderService lOrderServiceImpl = new OrderServiceImpl();
				lOrderServiceImpl.updateOrder(lOrder);
			}

			JSONObject lJsonInfiRequest = new JSONObject();
			lJsonInfiRequest.put("contract_number", lShipment.getOrder_number());
			lJsonInfiRequest.put("consignee_post_id", lShipment.getPost_id());
			lJsonInfiRequest.put("shipment_id", lShipment.getNumber());
			lJsonInfiRequest.put("TReDS_Seller_Eligible", lShipment.getTredsSellerEligible());
			lJsonInfiRequest.put("offering_type", lOrder.getOffering_type());

			JSONObject lJsonInvoice = new JSONObject();
			lJsonInvoice.put("number", lShipment.getGemInvoiceNo());
			lJsonInvoice.put("seller_invoice_number", "SN-" + lShipment.getSellerInvoiceNo());
			lJsonInvoice.put("invoiced_at", StringUtils.getDateAsString(lShipment.getInvoiceDate()));
			lJsonInvoice.put("gem_invoice_date", StringUtils.getDateAsString(lShipment.getCreateOn()));
			String lInvoiceFilePath = ConfigReader.getProperty("serverBaseURL") + lShipment.getEncryptedShipmentNumber();
			lJsonInvoice.put("url", lInvoiceFilePath);
			String lSellerTaxInvoiceFilePath = ConfigReader.getProperty("FulfilmentBaseURL")
					+ ConfigReader.getProperty("FMT_SELLER_TAX_INVOICE_URL") + lShipment.getEncryptedShipmentNumber();
			lJsonInvoice.put("seller_tax_invoice_url", lSellerTaxInvoiceFilePath);
			String lSellerSupportingDocPath = ConfigReader.getProperty("FulfilmentBaseURL")
					+ ConfigReader.getProperty("FMT_SELLER_SUPPORTING_DOC_URL")
					+ lShipment.getEncryptedShipmentNumber();
			lJsonInvoice.put("seller_supporting_doc_url", lSellerSupportingDocPath);
			lJsonInvoice.put("invoice_type", lShipment.getInvoice_type());
			lJsonInvoice.put("service_code", lShipment.getServiceCode());
			lJsonInvoice.put("billing_start_date", StringUtils.getDateAsString(lShipment.getBillingStartDate()));
			lJsonInvoice.put("billing_end_date", StringUtils.getDateAsString(lShipment.getBillingEndDate()));

			if (StringUtils.isNotBlank(lShipment.getPlaceOfSupply())) {
				lJsonInvoice.put("place_of_supply", lShipment.getPlaceOfSupply());
			}
			if (StringUtils.isNotBlank(lShipment.getPlaceOfSupplyState())) {
				String[] lPlaceOfSupply = lShipment.getPlaceOfSupplyState().split(" / ");
				lJsonInvoice.put("place_of_supply_state", lPlaceOfSupply[0]);
				lJsonInvoice.put("place_of_supply_state_code", lPlaceOfSupply[1]);
			}
			if (StringUtils.isNotBlank(lShipment.getSupplyType())) {
				lJsonInvoice.put("supply_type", lShipment.getSupplyType());
			}
			if (StringUtils.isNotBlank(lShipment.getPos_Gstin())) {
				lJsonInvoice.put("pos_gstin", lShipment.getPos_Gstin());
			}
			if (StringUtils.isNotBlank(lShipment.geteInvoiceData())) {
				lJsonInvoice.put("einvoice_data", new JSONObject(lShipment.geteInvoiceData()));
			}
			JSONObject lJsonTotalAmount = new JSONObject();
			lJsonTotalAmount.put("value", lShipment.getTotal().getValue());
			lJsonTotalAmount.put("currency", lShipment.getTotal().getCurrency());
			lJsonInvoice.put("amount", lJsonTotalAmount);

			JSONObject lTotalBeforeDeduction = new JSONObject();
			lTotalBeforeDeduction.put("curruncy", lShipment.getTotalBeforeDeduction().getCurrency());
			lTotalBeforeDeduction.put("value", lShipment.getTotalBeforeDeduction().getValue());
			lJsonInvoice.put("amount_before_deduction", lTotalBeforeDeduction);

			lJsonInfiRequest.put("invoice", lJsonInvoice);

			JSONArray lJsonArrayItems = new JSONArray();
			List<ShipmentItem> lpShipmentItems = lShipment.getShipment_items();
			for (ShipmentItem lShipmentItem : lpShipmentItems) {
				JSONObject lJsonItem = new JSONObject();
				lJsonItem.put("order_item_id", lShipmentItem.getOrder_item_id());

				// GEMFMT-1787 starts
				JSONObject lInvoiceTypeJson = new JSONObject();
				if (lShipmentItem.getInvoiceType() != null) {
					lInvoiceTypeJson.put("display_name", lShipmentItem.getInvoiceType().getDisplayName());
					lInvoiceTypeJson.put("val", lShipmentItem.getInvoiceType().getVariableName());
					lJsonItem.put("invoice_type", lInvoiceTypeJson);
				}

				JSONArray lQuantityParamsJsonArray = new JSONArray();
				if (lShipmentItem.getInvoicingQuantityParams() != null) {
					JSONObject lQuantityParamsJsonObject = new JSONObject();
					lQuantityParamsJsonObject.put("displayName",
							lShipmentItem.getInvoicingQuantityParams().getDisplayName());
					lQuantityParamsJsonObject.put("variableName",
							lShipmentItem.getInvoicingQuantityParams().getVariableName());
					lQuantityParamsJsonObject.put("code", lShipmentItem.getInvoicingQuantityParams().getCode());
					lQuantityParamsJsonObject.put("value", lShipmentItem.getServiceSuppliedQty());
					lQuantityParamsJsonArray.put(lQuantityParamsJsonObject);
				}
				lJsonItem.put("invoicing_quantity_params", lQuantityParamsJsonArray);

				JSONObject addOnJson = new JSONObject();
				if (lShipmentItem.getServiceAddOn() != null && !lShipmentItem.getServiceAddOn().isEmpty()) {
					for (int i = 0; i < lShipmentItem.getServiceAddOn().size(); i++) {
						JSONObject addOnJson1 = new JSONObject();
						addOnJson1.put("value", lShipmentItem.getServiceAddOn().get(i).getValue());
						addOnJson1.put("currency", lShipmentItem.getServiceAddOn().get(i).getCurrency());
						addOnJson.put(lShipmentItem.getServiceAddOn().get(i).getCode(), addOnJson1);
					}
					lJsonItem.put("addons", addOnJson);
				}
				//GEMFMT-1787 starts
				if (lOrder.isUberInvoice() && lShipmentItem.getUber() != null) {
					JSONObject lUber = new JSONObject();
					Uber lUberDetails = lShipmentItem.getUber();
					if (lUberDetails != null) {
						
						JSONObject lJsonOtherAdjustmets = new JSONObject();
						lJsonOtherAdjustmets.put("value", lUberDetails.getOtherAdjustments());
						lJsonOtherAdjustmets.put("currency", lShipmentItem.getTotalBaseCost().getCurrency());
						lUber.put("other_adjustments", lJsonOtherAdjustmets);
						
						JSONObject lJsonUberAdjustments = new JSONObject();
						lJsonUberAdjustments.put("value", lShipmentItem.getCracDeduction().getValue());
						lJsonUberAdjustments.put("currency", lShipmentItem.getTotalBaseCost().getCurrency());
						lUber.put("uber_adjustments", lJsonUberAdjustments);
						
						JSONArray lServiceNonDeliveryDeductionJsonArray = new JSONArray();
						JSONObject lJsonServiceNonDeliveryDeduction = new JSONObject();
						lJsonServiceNonDeliveryDeduction.put("value", WorkflowConstants.GEM_ZERO);
						lJsonServiceNonDeliveryDeduction.put("currency", lShipmentItem.getCracDeduction().getCurrency());
						lServiceNonDeliveryDeductionJsonArray.put(lJsonServiceNonDeliveryDeduction);
						lJsonItem.put("service_non_delivery_deduction", lServiceNonDeliveryDeductionJsonArray);
						
						JSONObject lJsonDriverDetails = new JSONObject();
						
						JSONObject lJsonDriverTotal = new JSONObject();
						lJsonDriverTotal.put("value", lUberDetails.getDriverFeeTotal());
						lJsonDriverTotal.put("currency", lShipmentItem.getTotalBaseCost().getCurrency());
						lJsonDriverDetails.put("total", lJsonDriverTotal);
						
						JSONObject lJsonDriverTaxableAmount = new JSONObject();
						lJsonDriverTaxableAmount.put("value", lUberDetails.getTaxableAmount());
						lJsonDriverTaxableAmount.put("currency", lShipmentItem.getTotalBaseCost().getCurrency());
						lJsonDriverDetails.put("taxable_amount", lJsonDriverTaxableAmount);
						
						JSONObject lJsonDriverCgst = new JSONObject();
						lJsonDriverCgst.put("value", lUberDetails.getCgst());
						lJsonDriverCgst.put("currency", lShipmentItem.getTotalBaseCost().getCurrency());
						lJsonDriverDetails.put("cgst", lJsonDriverCgst);
						
						JSONObject lJsonDriverSgst = new JSONObject();
						lJsonDriverSgst.put("value", lUberDetails.getSgst());
						lJsonDriverSgst.put("currency", lShipmentItem.getTotalBaseCost().getCurrency());
						lJsonDriverDetails.put("sgst", lJsonDriverSgst);
						
						JSONObject lJsonDriverIgst = new JSONObject();
						lJsonDriverIgst.put("value", lUberDetails.getIgst());
						lJsonDriverIgst.put("currency", lShipmentItem.getTotalBaseCost().getCurrency());
						lJsonDriverDetails.put("igst", lJsonDriverIgst);
						
						JSONObject lJsonDriverGst = new JSONObject();
						lJsonDriverGst.put("value", lUberDetails.getGst());
						lJsonDriverGst.put("currency", lShipmentItem.getTotalBaseCost().getCurrency());
						lJsonDriverDetails.put("gst", lJsonDriverGst);
						
						JSONObject lJsonDriverRoundingOff = new JSONObject();
						lJsonDriverRoundingOff.put("value", lUberDetails.getRoundingOff());
						lJsonDriverRoundingOff.put("currency", lShipmentItem.getTotalBaseCost().getCurrency());
						lJsonDriverDetails.put("rounding_off", lJsonDriverRoundingOff);
						
						lJsonDriverDetails.put("tax_rate", lUberDetails.getTaxRate());
						lJsonDriverDetails.put("sac_code", lUberDetails.getSacCode());
	
						lUber.put("driver_details", lJsonDriverDetails);
					}
					lJsonItem.put("uber", lUber);
				} else {
					
					JSONArray lServiceNonDeliveryDeductionJsonArray = new JSONArray();
					JSONObject lJsonServiceNonDeliveryDeduction = new JSONObject();
					lJsonServiceNonDeliveryDeduction.put("value", lShipmentItem.getCracDeduction().getValue());
					lJsonServiceNonDeliveryDeduction.put("currency", lShipmentItem.getCracDeduction().getCurrency());
					lServiceNonDeliveryDeductionJsonArray.put(lJsonServiceNonDeliveryDeduction);
					lJsonItem.put("service_non_delivery_deduction", lServiceNonDeliveryDeductionJsonArray);
				}
				// GEMFMT-1787 ends
				JSONObject lJsonTotalBaseCost = new JSONObject();
				lJsonTotalBaseCost.put("value", lShipmentItem.getTotalBaseCost().getValue());
				lJsonTotalBaseCost.put("currency", lShipmentItem.getTotalBaseCost().getCurrency());
				lJsonItem.put("total_base_cost", lJsonTotalBaseCost);

				JSONObject lJsonCgst = new JSONObject();
				lJsonCgst.put("value", lShipmentItem.getCGST());
				lJsonCgst.put("currency", lShipment.getTotal().getCurrency());

				JSONObject lJsonSgst = new JSONObject();
				lJsonSgst.put("value", lShipmentItem.getSGST());
				lJsonSgst.put("currency", lShipment.getTotal().getCurrency());

				JSONObject lJsonIgst = new JSONObject();
				lJsonIgst.put("value", lShipmentItem.getB_igst());
				lJsonIgst.put("currency", lShipment.getTotal().getCurrency());

				JSONObject lJsonUTGST = new JSONObject();
				lJsonUTGST.put("value", lShipmentItem.getB_utgst());
				lJsonUTGST.put("currency", lShipmentItem.getB_utgst());

				JSONObject lJsonCess = new JSONObject();
				lJsonCess.put("value", lShipmentItem.getCESS());
				lJsonCess.put("currency", lShipment.getTotal().getCurrency());

				JSONObject lJsonFright = new JSONObject();
				if (lShipmentItem.getFreight() != null && lShipmentItem.getFreight().getValue() != null) {
					lJsonFright.put("value", lShipmentItem.getFreight().getTotalValue());
					JSONObject lFreightCGST = new JSONObject();
					lFreightCGST.put("value", lShipmentItem.getFreight().getCGST());
					lFreightCGST.put("currency", lShipment.getTotal().getCurrency());

					JSONObject lFreightSGCT = new JSONObject();
					// lFreightSGCT.put("value",lShipmentItem.getFreight().getSGST_UGST_IGST());
					lFreightSGCT.put("value", lShipmentItem.getFreight().getSGST());
					lFreightSGCT.put("currency", lShipment.getTotal().getCurrency());

					JSONObject lFreightIGST = new JSONObject();
					lFreightIGST.put("value", lShipmentItem.getFreight().getIGST());
					lFreightIGST.put("currency", lShipment.getTotal().getCurrency());

					JSONObject lFreightUTGST = new JSONObject();
					lFreightUTGST.put("value", lShipmentItem.getFreight().getUTGST());
					lFreightUTGST.put("currency", lShipment.getTotal().getCurrency());

					JSONObject lFreightCESS = new JSONObject();
					lFreightCESS.put("value", lShipmentItem.getFreight().getCESS());
					lFreightCESS.put("currency", lShipment.getTotal().getCurrency());

					lJsonItem.put("freight_cgst", lFreightCGST);
					lJsonItem.put("freight_sgst", lFreightSGCT);
					lJsonItem.put("freight_igst", lFreightIGST);
					lJsonItem.put("freight_utgst", lFreightUTGST);
					lJsonItem.put("freight_cess", lFreightCESS);

					if (StringUtils.isNotBlank(lShipmentItem.getAdditionalDetails())) {
						JSONObject lAdditionalDetails = new JSONObject(lShipmentItem.getAdditionalDetails());
						lJsonItem.put("gst_uq_name", lAdditionalDetails.optString("gst_uq_name"));
						lJsonItem.put("gst_uq_code", lAdditionalDetails.optString("gst_uq_code"));
						lJsonItem.put("taxable_amount", lAdditionalDetails.optString("taxable_amount"));
						lJsonItem.put("tax_rate", lAdditionalDetails.optString("tax_rate"));
						lJsonItem.put("cess_rate", lAdditionalDetails.optString("cess_rate"));
						lJsonItem.put("cess_in_quantum", lAdditionalDetails.optString("cess_in_quantum"));
						lJsonItem.put("rounding_off", lAdditionalDetails.optString("rounding_off"));
						lJsonItem.put("cess_amount", lAdditionalDetails.optString("cess_amount"));
					}
				} else
					lJsonFright.put("value", "0.0");

				lJsonFright.put("currency", lShipment.getTotal().getCurrency());

				lJsonItem.put("cgst", lJsonCgst);
				lJsonItem.put("sgst", lJsonSgst);
				lJsonItem.put("igst", lJsonIgst);
				lJsonItem.put("utgst", lJsonUTGST);
				lJsonItem.put("cess", lJsonCess);

				lJsonItem.put("freight", lJsonFright);
				lJsonArrayItems.put(lJsonItem);
			}
			lJsonInfiRequest.put("items", lJsonArrayItems);

			JSONObject lBillingAddress = new JSONObject(lShipment.getBillingAddress());
			lJsonInfiRequest.put("billing_address", lBillingAddress);
			lJsonInfiRequest.put("account_details", new JSONObject(lShipment.getAccountDetails()));

			if (lBillingAddress.has("Gstin") && !lBillingAddress.getString("Gstin").equalsIgnoreCase("null")
					&& !lBillingAddress.getString("Gstin").equalsIgnoreCase("")) {
				lJsonInfiRequest.put("gstin", lBillingAddress.getString("Gstin"));
			} else if (lOrder.getSeller().getGSTIN() != null && !lOrder.getSeller().getGSTIN().equalsIgnoreCase("")
					&& !lOrder.getSeller().getGSTIN().equalsIgnoreCase("null")) {
				lJsonInfiRequest.put("gstin", lOrder.getSeller().getGSTIN());
			}

			if (StringUtils.isNotBlank(lShipment.getVendorGstinStatus()))
				lJsonInfiRequest.put("vendor_gstin_status", lShipment.getVendorGstinStatus());
			else
				lJsonInfiRequest.put("vendor_gstin_status", "");

			JSONObject lJsonShipmentDispatch = new JSONObject();
			String infiAuthToken = ConfigReader.getProperty("INFI_AUTH_TOKEN");
			lJsonShipmentDispatch.put("auth_token", infiAuthToken);
			lJsonShipmentDispatch.put("payload", lJsonInfiRequest);

			if (logger.isDebugEnabled())
				logger.debug("Infibeam JSON for invoice api" + lJsonShipmentDispatch);

			String infiInvoiceURL = ConfigReader.getProperty("infiInvoiceURL");
			String queryNofityDispatched = QueryHelper.getQueryByName("insert_shipmentNotification");
			List<String> queryParam = new ArrayList<String>();
			queryParam.add(lShipment.getNumber());
			queryParam.add(infiInvoiceURL);
			queryParam.add(lJsonShipmentDispatch.toString());
			queryParam.add("");
			queryParam.add("NEW");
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
		String lPaymentMode = "RAIL";
		String lRequestType = "INVOICE";
		String lClientId = "Fulfilment";
		Long lTimeStamp = new Date().getTime();

		StringBuilder lCheckSumInputString = new StringBuilder();
		lCheckSumInputString.append(lPaymentMode);
		lCheckSumInputString.append(lRequestType);
		lCheckSumInputString.append(lClientId);
		lCheckSumInputString.append(ConfigReader.getProperty("paymentSystemInvoicePushcheckSumConstant"));
		lCheckSumInputString.append(lTimeStamp.toString());
		lCheckSumInputString.append(pArxSellerId);
		lCheckSumInputString.append(pShipmentNumber);

		String lCheckSum = EncryptionUtility.paymentCheckSumLogic(lCheckSumInputString.toString());

		pJsonShipmentDispatch.put("REQUEST_TYPE", lRequestType);
		pJsonShipmentDispatch.put("PAYMENT_MODE", lPaymentMode);
		pJsonShipmentDispatch.put("USER_ID", pArxSellerId);
		pJsonShipmentDispatch.put("TIMESTAMP", lTimeStamp.toString());
		pJsonShipmentDispatch.put("CHECKSUM", lCheckSum);
		pJsonShipmentDispatch.put("GEM_UID", pShipmentNumber);
		pJsonShipmentDispatch.put("CLIENT_ID", lClientId);

		if (logger.isDebugEnabled()) {
			logger.debug("Payment JSON for invoice api" + pJsonShipmentDispatch);
		}

		String paymentURL = ConfigReader.getProperty("paymentSystemInvoicePushURL");
		List<String> queryParam = new ArrayList<String>();
		queryParam.add(pShipmentNumber);
		queryParam.add(paymentURL);
		queryParam.add(pJsonShipmentDispatch.toString());
		queryParam.add("");
		queryParam.add("NEW");
		queryParam.add(pWfAction);
		queryParam.add("0");

		return pLMDataAccessObject.executeUpdate(pQueryNofityDispatched, queryParam);
	}
	
	
	public void shipmentDispatchedForRailway(WFEntity pEntity) throws SystemException {
		try {
			Shipment lShipment = (Shipment) pEntity;
			String orderNumber = lShipment.getOrder_number();
			IOrderService lOrderService = new OrderServiceImpl();
			Order lOrder = lOrderService.getOrder(orderNumber);

			String lParentShipmentNumber = lShipment.getParentShipmentNumber();
			List<ShipmentItem> lShipmentItems = lShipment.getShipment_items();
			List<Consignee> lConsigneeList = lOrder.getConsignees();
			Map<String, OrderDeliverySlotDetails> lDeliverySlotMap = new HashMap<>();
			Map<String, String> lOrderItemUomMap = new HashMap<>();
			for (Consignee lConsignee : lConsigneeList) {
				for (OrderItem lItem : lConsignee.getOrder_items()) {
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
								if (llShipment.getWfStage().equals("ShipmentCreated")) {
									llShipment.setWfAction("ShipmentFullfillmentInProgress");
									lShipmentServiceImpl.updateAndRouteForRailway(llShipment);
								} else
									lShipmentServiceImpl.updateShipmentForRailway(llShipment);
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

			if (lOrder.getWfAction() == null || !(lOrder.getWfAction().equals("fullfillmentInProgress"))) {
				lOrder.setWfAction("fullfillmentInProgress");
				IOrderService lOrderServiceImpl = new OrderServiceImpl();
				lOrderServiceImpl.updateAndRoute(lOrder);
			} else {
				IOrderService lOrderServiceImpl = new OrderServiceImpl();
				lOrderServiceImpl.updateOrder(lOrder);
			}

			JSONObject lJsonInfiRequest = new JSONObject();
			lJsonInfiRequest.put("contract_number", lShipment.getOrder_number());
			lJsonInfiRequest.put("consignee_post_id", lShipment.getPost_id());
			lJsonInfiRequest.put("shipment_id", lShipment.getNumber());
			lJsonInfiRequest.put("TReDS_Seller_Eligible", lShipment.getTredsSellerEligible());

			if (StringUtils.isNotBlank(lShipment.getInvoice_type())) {
				if (lShipment.getInvoice_type().equalsIgnoreCase(WorkflowConstants.REPLACEMENT)
						|| lShipment.getInvoice_type().equalsIgnoreCase(WorkflowConstants.RECTIFICATION)) {
					IShipmentService lIShipmentService = new ShipmentServiceImpl();
					Shipment lDbParentShipment = lIShipmentService.getShipmentByNumber(lParentShipmentNumber);
					lJsonInfiRequest.put("mkp_shipment_id", lDbParentShipment.getMkp_shipment_id());
				} else {
					lJsonInfiRequest.put("mkp_shipment_id", "");
				}
			}

			JSONObject lJsonInvoice = new JSONObject();
			lJsonInvoice.put("number", lShipment.getGemInvoiceNo());
			lJsonInvoice.put("seller_invoice_number", "SN-" + lShipment.getSellerInvoiceNo());
			lJsonInvoice.put("invoiced_at", StringUtils.getDateAsString(lShipment.getInvoiceDate()));
			lJsonInvoice.put("gem_invoice_date", StringUtils.getDateAsString(lShipment.getCreateOn()));
			String lInvoiceFilePath = ConfigReader.getProperty("serverBaseURL")
					+ lShipment.getEncryptedShipmentNumber();
			lJsonInvoice.put("url", lInvoiceFilePath);
			String lSellerTaxInvoiceFilePath = ConfigReader.getProperty("FulfilmentBaseURL")
					+ ConfigReader.getProperty("FMT_SELLER_TAX_INVOICE_URL") + lShipment.getEncryptedShipmentNumber();
			lJsonInvoice.put("seller_tax_invoice_url", lSellerTaxInvoiceFilePath);
			if (StringUtils.isNotBlank(lShipment.geteWayBillDocumentPath())) {
				String lSellerEwayBillFilePath = ConfigReader.getProperty("FulfilmentBaseURL")
						+ ConfigReader.getProperty("FMT_SELLER_E_WAY_BILL_URL")
						+ lShipment.getEncryptedShipmentNumber();
				lJsonInvoice.put("seller_e_way_bill_url", lSellerEwayBillFilePath);
			}
			lJsonInvoice.put("invoice_type", lShipment.getInvoice_type());
			if (StringUtils.isNotBlank(lShipment.getPlaceOfSupply())) {
				lJsonInvoice.put("place_of_supply", lShipment.getPlaceOfSupply());
			}
			if (StringUtils.isNotBlank(lShipment.getPlaceOfSupplyState())) {
				String[] lPlaceOfSupply = lShipment.getPlaceOfSupplyState().split(" / ");
				lJsonInvoice.put("place_of_supply_state", lPlaceOfSupply[0]);
				lJsonInvoice.put("place_of_supply_state_code", lPlaceOfSupply[1]);
			}
			if (StringUtils.isNotBlank(lShipment.getSupplyType())) {
				lJsonInvoice.put("supply_type", lShipment.getSupplyType());
			}
			if (StringUtils.isNotBlank(lShipment.getPos_Gstin())) {
				lJsonInvoice.put("pos_gstin", lShipment.getPos_Gstin());
			}
			if (StringUtils.isNotBlank(lShipment.geteInvoiceData())) {
				lJsonInvoice.put("einvoice_data", new JSONObject(lShipment.geteInvoiceData()));
			}
			JSONObject lJsonTotalAmount = new JSONObject();
			lJsonTotalAmount.put("value", lShipment.getTotal().getValue());
			lJsonTotalAmount.put("currency", lShipment.getTotal().getCurrency());
			lJsonInvoice.put("amount", lJsonTotalAmount);
			lJsonInfiRequest.put("invoice", lJsonInvoice);

			JSONArray lJsonArrayItems = new JSONArray();
			List<ShipmentItem> lpShipmentItems = lShipment.getShipment_items();
			for (ShipmentItem lShipmentItem : lpShipmentItems) {
				JSONObject lJsonItem = new JSONObject();
				lJsonItem.put("order_item_id", lShipmentItem.getOrder_item_id());
				lJsonItem.put("quantity", lShipmentItem.getDispatchedQty());
				String slotId = lShipmentItem.getDeliverySlotId() != null
						&& StringUtils.isNotBlank(lShipmentItem.getDeliverySlotId())
								? lDeliverySlotMap.get(lShipmentItem.getDeliverySlotId()).getSlotId()
								: "-1";
				lJsonItem.put("slot_id", slotId);
				if (lOrderItemUomMap.get(lShipmentItem.getOrder_item_id()) != null) {
					lJsonItem.put("uom", lOrderItemUomMap.get(lShipmentItem.getOrder_item_id()));
				}
				JSONObject lJsonCgst = new JSONObject();
				lJsonCgst.put("value", lShipmentItem.getCGST());
				lJsonCgst.put("currency", lShipment.getTotal().getCurrency());

				JSONObject lJsonSgst = new JSONObject();
				lJsonSgst.put("value", lShipmentItem.getSGST());
				lJsonSgst.put("currency", lShipment.getTotal().getCurrency());

				JSONObject lJsonIgst = new JSONObject();
				lJsonIgst.put("value", lShipmentItem.getB_igst());
				lJsonIgst.put("currency", lShipment.getTotal().getCurrency());

				JSONObject lJsonUTGST = new JSONObject();
				lJsonUTGST.put("value", lShipmentItem.getB_utgst());
				lJsonUTGST.put("currency", lShipmentItem.getB_utgst());

				JSONObject lJsonCess = new JSONObject();
				lJsonCess.put("value", lShipmentItem.getCESS());
				lJsonCess.put("currency", lShipment.getTotal().getCurrency());

				JSONObject lJsonFright = new JSONObject();
				if (lShipmentItem.getFreight() != null && lShipmentItem.getFreight().getValue() != null) {
					lJsonFright.put("value", lShipmentItem.getFreight().getTotalValue());
					JSONObject lFreightCGST = new JSONObject();
					lFreightCGST.put("value", lShipmentItem.getFreight().getCGST());
					lFreightCGST.put("currency", lShipment.getTotal().getCurrency());

					JSONObject lFreightSGCT = new JSONObject();
					// lFreightSGCT.put("value",lShipmentItem.getFreight().getSGST_UGST_IGST());
					lFreightSGCT.put("value", lShipmentItem.getFreight().getSGST());
					lFreightSGCT.put("currency", lShipment.getTotal().getCurrency());

					JSONObject lFreightIGST = new JSONObject();
					lFreightIGST.put("value", lShipmentItem.getFreight().getIGST());
					lFreightIGST.put("currency", lShipment.getTotal().getCurrency());

					JSONObject lFreightUTGST = new JSONObject();
					lFreightUTGST.put("value", lShipmentItem.getFreight().getUTGST());
					lFreightUTGST.put("currency", lShipment.getTotal().getCurrency());

					JSONObject lFreightCESS = new JSONObject();
					lFreightCESS.put("value", lShipmentItem.getFreight().getCESS());
					lFreightCESS.put("currency", lShipment.getTotal().getCurrency());

					lJsonItem.put("freight_cgst", lFreightCGST);
					lJsonItem.put("freight_sgst", lFreightSGCT);
					lJsonItem.put("freight_igst", lFreightIGST);
					lJsonItem.put("freight_utgst", lFreightUTGST);
					lJsonItem.put("freight_cess", lFreightCESS);
				} else
					lJsonFright.put("value", "0.0");

				lJsonFright.put("currency", lShipment.getTotal().getCurrency());

				lJsonItem.put("cgst", lJsonCgst);
				lJsonItem.put("sgst", lJsonSgst);
				lJsonItem.put("igst", lJsonIgst);
				lJsonItem.put("utgst", lJsonUTGST);
				lJsonItem.put("cess", lJsonCess);

				lJsonItem.put("freight", lJsonFright);

				if (StringUtils.isNotBlank(lShipmentItem.getAdditionalDetails())) {
					JSONObject lAdditionalDetails = new JSONObject(lShipmentItem.getAdditionalDetails());
					lJsonItem.put("gst_uq_name", lAdditionalDetails.optString("gst_uq_name"));
				
					lJsonItem.put("taxable_amount", lAdditionalDetails.optString("taxable_amount"));
					lJsonItem.put("tax_rate", lAdditionalDetails.optString("tax_rate"));
		
					lJsonItem.put("rounding_off", lAdditionalDetails.optString("rounding_off"));
					lJsonItem.put("unconditional_discount", lAdditionalDetails.optString("unconditional_discount"));
					lJsonItem.put("packing_charges", lAdditionalDetails.optString("packing_charges"));
					lJsonItem.put("excise_duty_rate", lAdditionalDetails.optString("excise_duty_rate"));
					lJsonItem.put("forwarding_charges", lAdditionalDetails.optString("forwarding_charges"));
					lJsonItem.put("freight", lAdditionalDetails.optString("freight"));
					lJsonItem.put("sales_tax_rate", lAdditionalDetails.optString("sales_tax_rate"));
					lJsonItem.put("other_charges_I", lAdditionalDetails.optString("other_charges_I"));
					lJsonItem.put("other_charges_II", lAdditionalDetails.optString("other_charges_II"));					
									}
				if (StringUtils.isNotBlank(lShipmentItem.getPvcDocumentPath())) {
					IShipmentService lIShipmentService = new ShipmentServiceImpl();
					Shipment lDbParentShipment = lIShipmentService.getShipmentByNumber(lShipment.getNumber());
					List<ShipmentItem> lDbShipmentItems = lDbParentShipment.getShipment_items();
					for (ShipmentItem lDbShipmentItem : lDbShipmentItems) {
						if (lShipmentItem.getOrder_item_id().equalsIgnoreCase(lDbShipmentItem.getOrder_item_id())) {
							lShipmentItem.setEncryptedShipmentItemId(
									EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(lDbShipmentItem.getItemId(),
											ConfigReader.getProperty("FMT_SECRET_KEY"))));
							break;
						}
					}
					String lSellerPVCFilePath = ConfigReader.getProperty("FulfilmentBaseURL")
							+ ConfigReader.getProperty("FMT_RAIL_PVC_DOC_URL") + lShipmentItem.getEncryptedShipmentItemId();
					lJsonItem.put("pvc_doc_url", lSellerPVCFilePath);
					String lSellerSVCFilePath = ConfigReader.getProperty("FulfilmentBaseURL")
							+ ConfigReader.getProperty("FMT_RAIL_SVC_DOC_URL") + lShipmentItem.getEncryptedShipmentItemId();
					lJsonItem.put("svc_doc_url", lSellerSVCFilePath);
					JSONObject pvcUnitPrice = new JSONObject();
					pvcUnitPrice.put("value", lShipmentItem.getUnitPrice().getValue());
					pvcUnitPrice.put("currency", lShipmentItem.getUnitPrice().getCurrency());
					lJsonItem.put("pvc_unit_price", pvcUnitPrice);
				}
				lJsonArrayItems.put(lJsonItem);
			}
			lJsonInfiRequest.put("items", lJsonArrayItems);

			JSONObject lJsonDispatchDetail = new JSONObject();
			if (lShipment.getShipping_agent() != null)
				lJsonDispatchDetail.put("shipping_agent_code", lShipment.getShipping_agent());
			if (lShipment.getTracking_code() != null)
				lJsonDispatchDetail.put("tracking_code", lShipment.getTracking_code());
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

			lJsonInfiRequest.put("dispatch_details", lJsonDispatchDetail);

			JSONObject lBillingAddress = new JSONObject(lShipment.getBillingAddress());
			lJsonInfiRequest.put("billing_address", lBillingAddress);
			lJsonInfiRequest.put("account_details", new JSONObject(lShipment.getAccountDetails()));

			if (lBillingAddress.has("Gstin") && !lBillingAddress.getString("Gstin").equalsIgnoreCase("null")
					&& !lBillingAddress.getString("Gstin").equalsIgnoreCase("")) {
				lJsonInfiRequest.put("gstin", lBillingAddress.getString("Gstin"));
			} else if (lOrder.getSeller().getGSTIN() != null && !lOrder.getSeller().getGSTIN().equalsIgnoreCase("")
					&& !lOrder.getSeller().getGSTIN().equalsIgnoreCase("null")) {
				lJsonInfiRequest.put("gstin", lOrder.getSeller().getGSTIN());
			}

			if (StringUtils.isNotBlank(lShipment.getVendorGstinStatus()))
				lJsonInfiRequest.put("vendor_gstin_status", lShipment.getVendorGstinStatus());
			else
				lJsonInfiRequest.put("vendor_gstin_status", "");

			JSONObject lJsonShipmentDispatch = new JSONObject();
			String infiAuthToken = ConfigReader.getProperty("INFI_AUTH_TOKEN");
			lJsonShipmentDispatch.put("auth_token", infiAuthToken);
			lJsonShipmentDispatch.put("payload", lJsonInfiRequest);

			if (logger.isDebugEnabled())
				logger.debug("Infibeam JSON for invoice api" + lJsonShipmentDispatch);

			String infiInvoiceURL = ConfigReader.getProperty("infiInvoiceURL");//rAILWAY url			
			String queryNofityDispatched = QueryHelper.getQueryByName("insert_shipmentNotification");
			List<String> queryParam = new ArrayList<String>();
			queryParam.add(lShipment.getNumber());
			queryParam.add(infiInvoiceURL);
			queryParam.add(lJsonShipmentDispatch.toString());
			queryParam.add("");
			queryParam.add("NEW");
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

}
