/*
i * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.service;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.ResponseBuilder;

import org.apache.commons.collections.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.constants.WfStageConstants;
import com.idal.gem.entities.Amount;
import com.idal.gem.entities.Consignee;
import com.idal.gem.entities.Freight;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.OrderDeliverySlotDetails;
import com.idal.gem.entities.OrderItem;
import com.idal.gem.entities.PaymentPlan;
import com.idal.gem.entities.Shipment;
import com.idal.gem.entities.ShipmentItem;
import com.idal.gem.entities.Specification;
import com.idal.gem.events.GenerateInvoice;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IShipmentService;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.tools.AESUtility;
import com.idal.gem.tools.ArxUtility;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.EncryptionUtility;
import com.idal.gem.tools.JSONUtility;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.MessageConstants;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.TransactionManager;
import com.idal.gem.tools.WorkflowConstants;
import com.idal.gem.ws.WorkflowService;
import com.polaris.tools.LMDataAccessObject;
import com.polaris.tools.WebServiceUtil;
import com.sun.jersey.api.client.ClientResponse;
import com.sun.jersey.api.client.ClientResponse.Status;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class ShipmentServiceImpl implements IShipmentService {

	private static final Logger LOGGER = LogManager.getLogger(ShipmentServiceImpl.class.getName());

	@SuppressWarnings({ "unchecked", "rawtypes" })
	public JSONObject updateShipment(Shipment pShipment,Connection pConnnection) throws SystemException, JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateShipment :: pShipment :: %s", pShipment);
		JSONObject lResponse = new JSONObject();
		try {
			LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
			lMDataAccessObject.setConnection(pConnnection);

			String lQueryUpdateShipment = QueryHelper.getQueryByName("updateShipment");
			String lQueryUpdateShipmentItem = QueryHelper.getQueryByName("updateShipmentItems");
			List lListParamShipment = new ArrayList();
			lListParamShipment.add(pShipment.getParentShipmentNumber());
			lListParamShipment.add(pShipment.getGemInvoiceNo());
			lListParamShipment.add(pShipment.getSellerInvoiceNo());
			lListParamShipment.add(StringUtils.getDateAsString(pShipment.getInvoiceDate()));
			lListParamShipment.add(pShipment.getDispatchMode());
			lListParamShipment.add(pShipment.getTracking_code());
			lListParamShipment.add(pShipment.getTracking_url());
			lListParamShipment.add(StringUtils.getDateAsString(pShipment.getReceivedDateTime()));
			lListParamShipment.add(pShipment.getTotal().getValue());
			lListParamShipment.add(pShipment.getTotal().getCurrency());
			lListParamShipment.add(pShipment.getInvoiceFileName());
			lListParamShipment.add(pShipment.getWfStage());
			lListParamShipment.add(pShipment.getWfStatus());
			lListParamShipment.add(pShipment.getWfAction());
			lListParamShipment.add(pShipment.getProject());
			lListParamShipment.add(pShipment.getStageCaption());
			lListParamShipment.add(pShipment.getStatusCaption());
			lListParamShipment.add(StringUtils.getDateAsString(pShipment.getCreateOn()));
			lListParamShipment.add(StringUtils.getDateAsString(new Date()));
			lListParamShipment.add(pShipment.getMakerId());
			lListParamShipment.add(pShipment.getCheckerId());
			lListParamShipment.add(pShipment.getPrc_id());
			lListParamShipment.add(pShipment.getCrac_id());
			if(pShipment.getVerification_date() != null){
				lListParamShipment.add(new SimpleDateFormat(WorkflowConstants.DATE_FORMAT).format(pShipment.getVerification_date()));
			}else {
				lListParamShipment.add(StringUtils.getDateAsString(pShipment.getVerification_date()));	
			}
			lListParamShipment.add(pShipment.getPaymentData());
			lListParamShipment.add(pShipment.getPaymentType());
			lListParamShipment.add(StringUtils.getDateAsString(pShipment.getShipped_at()));
			lListParamShipment.add(StringUtils.getDateAsString(pShipment.getDeliveryDate()));
			lListParamShipment.add(pShipment.getCrac_doc_url());
			lListParamShipment.add(pShipment.getBillingAddress());
			lListParamShipment.add(pShipment.getAccountDetails());
			lListParamShipment.add(pShipment.getSeller_invoice_document_path());
			lListParamShipment.add(pShipment.getSeller_shipment_invoice_doc_name());
			lListParamShipment.add(pShipment.getVendorGstinStatus());
			lListParamShipment.add(pShipment.getDeliveryProofDocumentPath());
			lListParamShipment.add(pShipment.getDeliveryProofDocumentName());
			lListParamShipment.add(pShipment.getTypeOfTransport());
			lListParamShipment.add(pShipment.getTypeOfPackages());
			lListParamShipment.add(pShipment.getNumberOfPackages());
			lListParamShipment.add(pShipment.getOnlineMediumName());
			lListParamShipment.add(pShipment.getMkp_shipment_id());
			lListParamShipment.add(pShipment.getServiceAcceptedData());
			lListParamShipment.add(pShipment.getAdditionalDetails());

			lListParamShipment.add(pShipment.getNumber());
		
			List<ShipmentItem> lShipmentItems = pShipment.getShipment_items();
			List<List> lListParamsShipmentItems = new ArrayList<>();
			//GEMFMT-1787 starts
			OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
			Order lOrder = orderServiceImpl.getOrder(pShipment.getOrder_number());
			//GEMFMT-1787 ends
			for (int i = 0; i < lShipmentItems.size(); i++) {
				ShipmentItem lShipmentItem = lShipmentItems.get(i);
				List lListParamShipmentItem = new ArrayList();
				lListParamShipmentItem.add(lShipmentItem.getHSNCode());
				lListParamShipmentItem.add(lShipmentItem.getCGST());
				lListParamShipmentItem.add(lShipmentItem.getSGST());
				lListParamShipmentItem.add(lShipmentItem.getTotalGST());
				lListParamShipmentItem.add(lShipmentItem.getCESS());
				lListParamShipmentItem.add(lShipmentItem.getUnitPrice().getValue());
				lListParamShipmentItem.add(lShipmentItem.getUnitPrice().getCurrency());
				lListParamShipmentItem.add(lShipmentItem.getUnit());
				lListParamShipmentItem.add(lShipmentItem.getTotalPrice().getValue());
				lListParamShipmentItem.add(lShipmentItem.getTotalPrice().getCurrency());
				lListParamShipmentItem.add(lShipmentItem.getQuantity());
				lListParamShipmentItem.add(lShipmentItem.getDispatchedQty());
				lListParamShipmentItem.add(lShipmentItem.getReceivedQty());
				lListParamShipmentItem.add(lShipmentItem.getAcceptedQty());
				lListParamShipmentItem.add(lShipmentItem.getRejectedQty());
				lListParamShipmentItem.add(lShipmentItem.getRemarks());
				lListParamShipmentItem.add(lShipmentItem.getReason());
				lListParamShipmentItem.add(lShipmentItem.getInspected_by());
				lListParamShipmentItem.add(lShipmentItem.getInspection_cert_no());
				if (lShipmentItem.getDate_of_inspection() != null) {
					lListParamShipmentItem.add(new SimpleDateFormat(WorkflowConstants.DATE_FORMAT)
							.format(lShipmentItem.getDate_of_inspection()));
				} else {
					lListParamShipmentItem.add(lShipmentItem.getDate_of_inspection());
				}
				lListParamShipmentItem.add(lShipmentItem.getAgency_name());	
				lListParamShipmentItem.add(StringUtils.getDateAsString(lShipmentItem.getExpected_delivery_date()));
				
				lListParamShipmentItem.add(lShipmentItem.getFreight().getCGST());
				lListParamShipmentItem.add(lShipmentItem.getFreight().getSGST_UGST_IGST());
				lListParamShipmentItem.add(lShipmentItem.getFreight().getCESS());
				lListParamShipmentItem.add(lShipmentItem.getFreight().getGST());
				lListParamShipmentItem.add(lShipmentItem.getFreight().getValue());
				lListParamShipmentItem.add(lShipmentItem.getFreight().getCurrency());
				lListParamShipmentItem.add(lShipmentItem.getFreight().getTotalValue());
				lListParamShipmentItem.add(lShipmentItem.getServiceAcceptedData());
				lListParamShipmentItem.add(lShipmentItem.getAdditionalDetails());
				//GEMFMT-1787
				lListParamShipmentItem.add(this.getUberDetails(lShipmentItem, lOrder.isUberInvoice()));

				//Where clause params
				lListParamShipmentItem.add(lShipmentItem.getOrder_item_id());
				lListParamShipmentItem.add(pShipment.getNumber());
				lListParamsShipmentItems.add(lListParamShipmentItem);
			}
			int lStatus = lMDataAccessObject.executeUpdate(lQueryUpdateShipment, lListParamShipment);
			if(lStatus == 0)
			{
				throw new SystemException("913","");
			}
			int[] lStatuss = lMDataAccessObject.batchExecution(lQueryUpdateShipmentItem, lListParamsShipmentItems);
			for(int m : lStatuss)
			{
				if(m == 0)
				{
					throw new SystemException("914","");
				}
			}
			lResponse.put(WorkflowConstants.RESPONSE_CODE,WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Shipment modified successfully");
		} catch (SQLException e) {
			throw new SystemException(MessageConstants.SYS_SQL_EXCEPTION, e);
		} catch (Exception e) {
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		}

		LoggerUtility.printDebugLog(LOGGER, "leaving updateShipment :: lResponse :: %s", lResponse);
		return lResponse;

	}

	@Override
	public JSONObject updateShipment(Shipment pShipment) throws SystemException, JSONException {
		JSONObject lResponse = new JSONObject();
		Connection lConnection = null;
		LMDataAccessObject dataAccessObject = new LMDataAccessObject();
		try {
			ServiceUtil lServiceUtil = ServiceUtil.getInstance();
			lConnection = lServiceUtil.getConnection();
			lResponse = this.updateShipment(pShipment, lConnection);
		} catch (Exception e) {
			throw new SystemException("100", e);
		} finally {
			try {
				if (lConnection != null) {
					lConnection.close();
					lConnection = null;
					dataAccessObject.setConnection(null);
				}
			} catch (Exception e) {
				LOGGER.fatal("Unable to close connection in updateShipment :: ", e);
			}
		}
		return lResponse;
	}

	@SuppressWarnings("rawtypes")
	@Override
	public Shipment getShipmentByNumber(String pShipmentNumber) throws SystemException, JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getShipmentByNumber :: pShipmentNumber :: " + pShipmentNumber);
		}
		Connection lConnection = null;
		PreparedStatement stmt = null;
		ResultSet lResultSet = null;
		boolean isLocalConnection = false;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		Shipment lShipment = null;
		String lQueryShipment = QueryHelper.getQueryByName("get_shipments_by_shipmentNumber");
		try {
			if (lmDataAccessObject.getConnection() == null) {
				lConnection = ServiceUtil.getInstance().getConnection();
				isLocalConnection = true;
			} else
				lConnection = lmDataAccessObject.getConnection();
			stmt = lConnection.prepareStatement(lQueryShipment);
			stmt.setString(1, pShipmentNumber);
			lResultSet = stmt.executeQuery();
			IOrderService lIOrderService = new OrderServiceImpl();
			BigDecimal lZeroBigDecimal = new BigDecimal(WorkflowConstants.GEM_ZERO);
			while (lResultSet.next()) {
				try {
					if (lShipment == null) {
						lShipment = new Shipment();
						lShipment.setNumber(lResultSet.getString("shipment_number"));
						lShipment.setEncryptedShipmentNumber(EncryptionUtility.doBase64Encode(AESUtility
								.doEncrypt(lShipment.getNumber(), ConfigReader.getProperty("FMT_SECRET_KEY"))));
						lShipment.setConsignee_arx_id(lResultSet.getString("consignee_arx_id"));
						lShipment.setPost_id(lResultSet.getString("consignee_post_id"));
						lShipment.setOrder_number(lResultSet.getString("contract_number"));
						lShipment.setParentShipmentNumber(lResultSet.getString("parentShipmentNumber"));
						lShipment.setGemInvoiceNo(lResultSet.getString("gemInvoiceNo"));
						lShipment.setSellerInvoiceNo(lResultSet.getString("sellerInvoiceNo"));
						lShipment.setInvoiceDate(lResultSet.getTimestamp("invoiceDate"));
						lShipment.setDispatchMode(lResultSet.getString("dispatchMode"));
						lShipment.setTracking_code(lResultSet.getString("tracking_code"));
						lShipment.setReceivedDateTime(lResultSet.getTimestamp("receivedDateTime"));
						lShipment.setVerification_date(lResultSet.getTimestamp("acceptanceDateTime"));
						lShipment.setTotal(new Amount());
						lShipment.getTotal().setValue(lResultSet.getBigDecimal("shipmentTotalvalue"));
						lShipment.getTotal().setCurrency(lResultSet.getString("shipmentTotalCurrency"));
						lShipment.setWfStage(lResultSet.getString("wfStage"));
						lShipment.setWfStatus(lResultSet.getString("wfStatus"));
						lShipment.setWfAction(lResultSet.getString("wfAction"));
						lShipment.setProject(lResultSet.getString("project"));
						lShipment.setStageCaption(lResultSet.getString("stageCaption"));
						lShipment.setStatusCaption(lResultSet.getString("statusCaption"));
						lShipment.setCreateOn(lResultSet.getTimestamp("createdOn"));
						lShipment.setTracking_url(lResultSet.getString("tracking_url"));
						lShipment.setPrc_id(lResultSet.getString("prc_id"));
						lShipment.setCrac_id(lResultSet.getString("crac_id"));
						lShipment.setPaymentData(lResultSet.getString("paymentData"));
						lShipment.setPaymentType(lResultSet.getString("paymentType"));
						lShipment.setShipped_at(lResultSet.getTimestamp("dispatch_date"));
						lShipment.setDeliveryDate(lResultSet.getTimestamp("delivery_date"));
						lShipment.setBillingAddress(lResultSet.getString("billing_address"));
						lShipment.setAccountDetails(lResultSet.getString("accountDetails"));
						lShipment.setCrac_doc_url(lResultSet.getString("cracDocUrl"));
						lShipment.setVendorGstinStatus(lResultSet.getString("vendor_gstin_status"));
						lShipment.setSeller_invoice_document_path(lResultSet.getString("seller_invoice_document_path"));
						lShipment.setSeller_shipment_invoice_doc_name(
								lResultSet.getString("seller_shipment_invoice_doc_name"));
						lShipment.setDeliveryProofDocumentPath(lResultSet.getString("delivery_proof_document_path"));
						lShipment.setDeliveryProofDocumentName(lResultSet.getString("delivery_proof_document_name"));
						lShipment.setTypeOfTransport(lResultSet.getString("typeOfTransport"));
						lShipment.setTypeOfPackages(lResultSet.getString("typeOfPackages"));
						lShipment.setNumberOfPackages(lResultSet.getString("numberOfPackages"));
						lShipment.setOnlineMediumName(lResultSet.getString("onlineMediumName"));
						lShipment.setMkp_shipment_id(lResultSet.getString("mkp_shipment_id"));
						lShipment.setInvoice_type(lResultSet.getString("invoice_type"));
						lShipment.setDisplayLotNo(false);
						if (StringUtils.isNotBlank(lResultSet.getString("shipment_additional_details"))) {
							lShipment.setAdditionalDetails(lResultSet.getString("shipment_additional_details"));
							JSONObject lServiceExtraParam = new JSONObject(
									lResultSet.getString("shipment_additional_details"));
							if (StringUtils.isNotBlank(lServiceExtraParam.optString("billing_start_date")))
								lShipment.setBillingStartDate(StringUtils
										.getDateFromString(lServiceExtraParam.optString("billing_start_date")));
							if (StringUtils.isNotBlank(lServiceExtraParam.optString("billing_end_date")))
								lShipment.setBillingEndDate(StringUtils
										.getDateFromString(lServiceExtraParam.optString("billing_end_date")));
							lShipment.setServiceCode(lServiceExtraParam.optString("service_code", ""));
							lShipment.setSupplyType(lServiceExtraParam.optString("supply_type", ""));
							lShipment.setPlaceOfSupply(lServiceExtraParam.optString("place_of_supply", ""));
							lShipment.setPlaceOfSupplyState(lServiceExtraParam.optString("place_of_supply_state", "")
									+ " / " + lServiceExtraParam.optString("place_of_supply_state_code", ""));
							lShipment.seteWayBillDocumentPath(
									lServiceExtraParam.optString("e_way_bill_document_path", ""));
							lShipment.setPos_Gstin(lServiceExtraParam.optString("pos_gstin", ""));
							if (StringUtils.isNotBlank(lServiceExtraParam.optString("declaration_type"))) {
								lShipment.setDeclarationType(lServiceExtraParam.optString("declaration_type"));
							}
							if (lServiceExtraParam.optJSONObject("einvoice_data") != null) {
								lShipment.seteInvoiceData(lServiceExtraParam.optJSONObject("einvoice_data").toString());
							}
						}
						if (StringUtils.isNotBlank(lResultSet.getString("shipment_service_accepted_data"))) {
							JSONObject lServiceAcceptedData = new JSONObject(
									lResultSet.getString("shipment_service_accepted_data"));
							if(lServiceAcceptedData.has("invoice")) {
							lShipment.setCracAmount(new Amount());
							JSONObject lTotalAfterDeductionAmount = lServiceAcceptedData.getJSONObject("invoice")
									.getJSONObject("total_after_deduction");
							lShipment.getCracAmount()
									.setValue(new BigDecimal(lTotalAfterDeductionAmount.getDouble("value")));
							lShipment.getCracAmount().setCurrency(lTotalAfterDeductionAmount.getString("currency"));
						}else if(lServiceAcceptedData.has("rejected_reason")) {
							lShipment.setRejectedReason(lServiceAcceptedData.getString("rejected_reason"));
							if(lServiceAcceptedData.getBoolean("is_rejected"))
							lShipment.setInvoiceStatus("Rejected");
						}
					 }
					}

					ShipmentItem lShipmentItem = new ShipmentItem();
					lShipmentItem.setItemId(lResultSet.getString("shipmentitem_id"));
					lShipmentItem.setOrder_item_id(lResultSet.getString("order_item_id"));
					lShipmentItem.setShipmentNumber(lResultSet.getString("shipment_number"));
					lShipmentItem.setOffering_type(lResultSet.getString("offering_type"));
					lShipmentItem.setHSNCode(lResultSet.getString("HSNCode"));
					lShipmentItem.setCGST(lResultSet.getBigDecimal("CGST"));
					lShipmentItem.setSGST(lResultSet.getBigDecimal("SGST"));
					lShipmentItem.setTotalGST(lResultSet.getBigDecimal("totalGST"));
					lShipmentItem.setCESS(lResultSet.getBigDecimal("CESS"));
					if (StringUtils.isNotBlank(lResultSet.getString("quantity"))) {
						lShipmentItem.setQuantity(lResultSet.getBigDecimal("quantity"));
					} else {
						lShipmentItem.setQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					lShipmentItem.setUnitPrice(new Amount());
					lShipmentItem.getUnitPrice().setValue(lResultSet.getBigDecimal("unitPriceValue"));
					lShipmentItem.getUnitPrice().setCurrency(lResultSet.getString("unitPriceCurrency"));
					lShipmentItem.setUnit(lResultSet.getString("itemUnit"));
					lShipmentItem.setTotalPrice(new Amount());
					lShipmentItem.getTotalPrice().setCurrency(lResultSet.getString("shipmentItemTotalCurrency"));
					lShipmentItem.getTotalPrice().setValue(lResultSet.getBigDecimal("shipmentItemTotalValue"));
					lShipmentItem.setDispatchedQty(lResultSet.getBigDecimal("dispatchedQty"));
					lShipmentItem.setReceivedQty(lResultSet.getBigDecimal("receivedQty"));
					lShipmentItem.setAcceptedQty(lResultSet.getBigDecimal("acceptedQty"));
					lShipmentItem.setRejectedQty(lResultSet.getBigDecimal("rejectedQty"));
					lShipmentItem.setRemarks(lResultSet.getString("remarks"));
					lShipmentItem.setAgency_name(lResultSet.getString("agency_name"));
					lShipmentItem.setDate_of_inspection(lResultSet.getTimestamp("date_of_inspection"));
					lShipmentItem.setInspection_cert_no(lResultSet.getString("inspection_cert_no"));
					lShipmentItem.setInspected_by(lResultSet.getString("inspected_by"));
					lShipmentItem.setReason(lResultSet.getString("shipmentReason"));
					lShipmentItem.setExpected_delivery_date(lResultSet.getTimestamp("expected_delivery_date"));
					lShipmentItem.setFrieght_intensive(lResultSet.getBoolean("orderItemFrieghtIntensive"));
					lShipmentItem.setFreight(new Freight());
					lShipmentItem.getFreight().setCGST(lResultSet.getBigDecimal("freight_CGST"));
					lShipmentItem.getFreight().setSGST_UGST_IGST(lResultSet.getBigDecimal("freight_SGST_UGST_IGST"));
					lShipmentItem.getFreight().setCESS(lResultSet.getBigDecimal("freight_CESS"));
					lShipmentItem.getFreight().setSGST(lResultSet.getBigDecimal("freight_sgst"));
					lShipmentItem.getFreight().setIGST(lResultSet.getBigDecimal("freight_igst"));
					lShipmentItem.getFreight().setUTGST(lResultSet.getBigDecimal("freight_utgst"));
					lShipmentItem.getFreight().setGST(lResultSet.getBigDecimal("freight_GST"));
					lShipmentItem.getFreight().setTotalValue(lResultSet.getBigDecimal("total_freight_value"));
					lShipmentItem.getFreight().setValue(lResultSet.getBigDecimal("frieghtValue"));
					lShipmentItem.getFreight().setCurrency(lResultSet.getString("frieghtCurrency"));
					lShipmentItem.setB_sgst(lResultSet.getBigDecimal("b_sgst"));
					lShipmentItem.setB_igst(lResultSet.getBigDecimal("b_igst"));
					lShipmentItem.setB_utgst(lResultSet.getBigDecimal("b_utgst"));
					lShipmentItem.setAcknowledgement(lResultSet.getString("acknowledgement"));
					lShipmentItem.setDeliverySlotId(lResultSet.getString("delivery_slot_id"));
					lShipmentItem.setDisplayStaggeredDelivery(
							lResultSet.getString("delivery_slot_id") == null ? false : true);
					if (!lShipment.getDisplayLotNo() && lShipmentItem.getDeliverySlotId() != null) {
						lShipment.setDisplayLotNo(true);
					}
					BigDecimal totalPendingReplacementQty = lShipment.getTotalReplPendingQty() != null
							? lShipment.getTotalReplPendingQty()
							: lZeroBigDecimal;
					BigDecimal notReceivedQty;
					if (lShipment.getWfStatus().equalsIgnoreCase(WfStageConstants.SHIPMENT_DISPATCHED)
							|| lShipment.getWfStatus().equalsIgnoreCase(WfStageConstants.SHIPMENT_DELIVERED)) {
						notReceivedQty = lZeroBigDecimal;
					} else {
						BigDecimal lReceivedQty = lShipmentItem.getReceivedQty() == null ? lZeroBigDecimal
								: lShipmentItem.getReceivedQty();
						BigDecimal lDispatchQty = lShipmentItem.getDispatchedQty() == null ? lZeroBigDecimal
								: lShipmentItem.getDispatchedQty();
						notReceivedQty = lDispatchQty.subtract(lReceivedQty);
						if (!StringUtils.isNotBlank(lResultSet.getString("replacement_qty"))) {
							BigDecimal generatedReplacementInvoiceQty = lIOrderService.getTotalInvoiceTypeQtyShipped(
									lShipment.getNumber(), lShipmentItem.getOrder_item_id(), "REPLACEMENT");
							notReceivedQty = notReceivedQty.subtract(generatedReplacementInvoiceQty);
						}
					}
					totalPendingReplacementQty = totalPendingReplacementQty.add(notReceivedQty);
					if (StringUtils.isNotBlank(lResultSet.getString("replacement_qty"))) {
						lShipmentItem.setReplacementQty(lResultSet.getBigDecimal("replacement_qty"));
						if (lResultSet.getBigDecimal("replacement_qty").compareTo(lZeroBigDecimal) == 1) {
							BigDecimal totalReplacementQty = lIOrderService.getTotalInvoiceTypeQtyShipped(
									lShipment.getNumber(), lShipmentItem.getOrder_item_id(), "REPLACEMENT");
							BigDecimal remainingReplQty = lResultSet.getBigDecimal("replacement_qty")
									.subtract(totalReplacementQty);
							lShipmentItem.setPendingReplQty(remainingReplQty);
							totalPendingReplacementQty = totalPendingReplacementQty.add(remainingReplQty);
						} else {
							lShipmentItem.setPendingReplQty(lZeroBigDecimal);
						}
						lShipment.setTotalReplPendingQty(totalPendingReplacementQty);
					} else {
						lShipmentItem.setReplacementQty(lZeroBigDecimal);
						lShipmentItem.setPendingReplQty(lZeroBigDecimal);
					}
					lShipmentItem.setPendingReplQty(lShipmentItem.getPendingReplQty().add(notReceivedQty));
					if (totalPendingReplacementQty.compareTo(lZeroBigDecimal) == 1) {
						lShipment.setDisplayReplInvoice(true);
					} else {
						lShipment.setDisplayReplInvoice(false);
					}
					BigDecimal totalPendingRectificationQty = lShipment.getTotalRectifPendingQty() != null
							? lShipment.getTotalRectifPendingQty()
							: lZeroBigDecimal;
					if (StringUtils.isNotBlank(lResultSet.getString("rectification_qty"))) {
						lShipmentItem.setRectificationQty(lResultSet.getBigDecimal("rectification_qty"));
						if (lResultSet.getBigDecimal("rectification_qty").compareTo(lZeroBigDecimal) == 1) {
							BigDecimal totalRectifQty = lIOrderService.getTotalInvoiceTypeQtyShipped(
									lShipment.getNumber(), lShipmentItem.getOrder_item_id(), "RECTIFICATION");
							BigDecimal remainingRectifQty = lResultSet.getBigDecimal("rectification_qty")
									.subtract(totalRectifQty);
							lShipmentItem.setPendingRectifQty(remainingRectifQty);
							totalPendingRectificationQty = totalPendingRectificationQty.add(remainingRectifQty);
						} else {
							lShipmentItem.setPendingRectifQty(lZeroBigDecimal);
						}
						lShipment.setTotalRectifPendingQty(totalPendingRectificationQty);
					} else {
						lShipmentItem.setPendingRectifQty(lZeroBigDecimal);
						lShipmentItem.setRectificationQty(lZeroBigDecimal);
					}
					if (totalPendingRectificationQty.compareTo(lZeroBigDecimal) == 1) {
						lShipment.setDisplayRectifInvoice(true);
					} else {
						lShipment.setDisplayRectifInvoice(false);
					}
					lShipmentItem.setSupplementaryReason(lResultSet.getString("supplementary_reason"));
					if (lShipment.getWfStatus().equalsIgnoreCase("ShipmentFullfillmentInProgress")) {
						BigDecimal lDispatchQty = lShipmentItem.getDispatchedQty() == null ? lZeroBigDecimal
								: lShipmentItem.getDispatchedQty();
						BigDecimal lRemaingQty = lShipmentItem.getQuantity().subtract(lDispatchQty);
						lShipmentItem.setPendingItemToShip(lRemaingQty);
					} else if (lShipment.getWfStatus().equalsIgnoreCase("ShipmentReceived")
							|| lShipment.getWfStatus().equalsIgnoreCase("ShipmentAccepted")) {
						lShipmentItem.setPendingItemToShip((lShipmentItem.getQuantity()
								.subtract(lShipmentItem.getReceivedQty() == null ? lZeroBigDecimal
										: lShipmentItem.getReceivedQty())));
					} else
						lShipmentItem.setPendingItemToShip(lShipmentItem.getQuantity()
								.subtract(lShipmentItem.getDispatchedQty() == null ? lZeroBigDecimal
										: lShipmentItem.getDispatchedQty()));
					if (StringUtils.isNotBlank(lResultSet.getString("shipmentitem_additional_details"))) {
						lShipmentItem.setAdditionalDetails(lResultSet.getString("shipmentitem_additional_details"));
						JSONObject lShipmentItemServiceExtraParam = new JSONObject(
								lResultSet.getString("shipmentitem_additional_details"));
						if (lShipmentItemServiceExtraParam.has("total_base_cost")) {
							Amount lTotalBaseCost = new Amount();
							lTotalBaseCost.setValue(new BigDecimal(lShipmentItemServiceExtraParam
									.getJSONObject("total_base_cost").getDouble("value")));
							lTotalBaseCost.setCurrency(lShipmentItemServiceExtraParam.getJSONObject("total_base_cost")
									.getString("currency"));
							lShipmentItem.setTotalBaseCost(lTotalBaseCost);
						}
						if (lShipmentItemServiceExtraParam.has("service_non_delivery_deduction")) {
							Amount lServiceNonDeliveryDeduction = new Amount();
							lServiceNonDeliveryDeduction.setValue(new BigDecimal(lShipmentItemServiceExtraParam
									.getJSONObject("service_non_delivery_deduction").getDouble("value")));
							lServiceNonDeliveryDeduction.setCurrency(lShipmentItemServiceExtraParam
									.getJSONObject("service_non_delivery_deduction").getString("currency"));
							lShipmentItem.setCracDeduction(lServiceNonDeliveryDeduction);
						}
						if (lShipmentItemServiceExtraParam.has("addOns")) {
							JSONObject lAddons = lShipmentItemServiceExtraParam.getJSONObject("addOns");
							Iterator l1 = lAddons.keys();
							List<Specification> lAddonList = new ArrayList<Specification>();
							while (l1.hasNext()) {
								String lKey = l1.next().toString();
								Specification lAddonData = new Specification();
								lAddonData.setDisplayName(lKey);
								lAddonData.setCurrency(lAddons.getJSONObject(lKey).getString("currency"));
								lAddonData.setValue(new BigDecimal(lAddons.getJSONObject(lKey).getString("value")));
								lAddonList.add(lAddonData);
							}
							lShipmentItem.setServiceAddOn(lAddonList);
						}
						if (lShipmentItemServiceExtraParam.has("outputData")) {
							Specification lSpecification = new Specification();
							JSONObject lOutputDataJson = lShipmentItemServiceExtraParam.getJSONObject("outputData");
							if (lOutputDataJson.has("variableName") && lOutputDataJson.has("displayName")) {
								lSpecification.setVariableName(lOutputDataJson.getString("variableName"));
								lSpecification.setDisplayName(lOutputDataJson.getString("displayName"));
								lShipmentItem.setOutputData(lSpecification);
							}
						}
						lShipmentItem.setShipmentItemId(lShipmentItemServiceExtraParam.optString("shipmentItemId"));
						lShipmentItem
								.setPvcDocumentPath(lShipmentItemServiceExtraParam.optString("pvc_document_path", ""));
						lShipmentItem
						.setSvcDocumentPath(lShipmentItemServiceExtraParam.optString("svc_document_path", ""));
						
						lShipmentItem.setEncryptedShipmentItemId(EncryptionUtility.doBase64Encode(AESUtility
								.doEncrypt(lShipmentItem.getItemId(), ConfigReader.getProperty("FMT_SECRET_KEY"))));
					}
					if (lShipment.getShipment_items() == null)
						lShipment.setShipment_items(new ArrayList<ShipmentItem>());
					lShipment.addShipmentItem(lShipmentItem);
				} catch (Exception e1) {
					LOGGER.fatal("Exception in getShipmentByNumber while block :: ", e1);
				}
			}
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("getShipmentByNumber finished ");
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in fetchInvoicefromDB :: ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		} finally {
			try {
				if (lResultSet != null) {
					lResultSet.close();
				}
				if (stmt != null) {
					stmt.close();
				}
				if (isLocalConnection && lConnection != null) {
					lConnection.close();
					lmDataAccessObject.setConnection(null);
					lConnection = null;
				}
			} catch (Exception e) {
				LOGGER.fatal("Exception in fetchInvoicefromDB :: ", e);
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving getShipmentByNumber :: lResponse :: ");
		}
		return lShipment;
	}

	@Override
	public JSONObject updateAndRoute(Shipment pShipment) throws SystemException, JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in updateAndRoute :: pShipment :: " + pShipment);
		}
		JSONObject response = new JSONObject();
		Shipment lDBShipment = null;
		try {
			String shipmentNumber = pShipment.getNumber();
			lDBShipment = getShipmentByNumber(shipmentNumber);
			pShipment.setWfStage(lDBShipment.getWfStage());
			pShipment.setWfStatus(lDBShipment.getWfStatus());
			pShipment.setProject(lDBShipment.getProject());
			WorkflowService lWFservice = WorkflowService.getInstance();
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("updateAndRoute :: " + pShipment);
			}
			lWFservice.route(pShipment);
			updateShipmentAudit(lDBShipment, "N");
			response = updateShipment(pShipment);
			response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			response.put(WorkflowConstants.RESPONSE_MESSAGE, "Shipment modified successfully");
			response.put("ShipmentNumber", pShipment.getNumber());
		} catch (Exception e) {
			response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			response.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("Exception in updateAndRoute :: ", e);
			throw new SystemException("100", e);
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving updateAndRoute :: response :: " + response);
		}
		return response;
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	@Override
	public JSONObject shipmentDispatch(Shipment pShipment) throws SystemException, JSONException {
		JSONObject lResponse = new JSONObject();
		LoggerUtility.printDebugLog(LOGGER, "Entering in shipmentDispatch :: pShipment :: %s", pShipment);
		IShipmentService shipmentService = new ShipmentServiceImpl();
		ServiceUtil lServiceUtil = ServiceUtil.getInstance();
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		SystemException systemException = new SystemException("500", "");
		TransactionManager lTransactionmanager = new TransactionManager();
		String lInvoiceType = pShipment.getInvoice_type();
		if(!WorkflowConstants.RECTIFICATION.equalsIgnoreCase(lInvoiceType)) {
			final File lFile = new File(pShipment.getSeller_invoice_document_path());
			if(!lFile.exists()) {
	            LOGGER.fatal("ShipmentServiceImpl :: shipmentDispatch:: File not present at :: Order_number() :: " +
	                    pShipment.getOrder_number()+ " :: Seller_invoice_document_path :: " + pShipment.getSeller_invoice_document_path());
	            lResponse.put("is_file_present", false);
	            return lResponse;
	        }
		}
		try {
			lResponse.put("is_file_present", true);
			lTransactionmanager.begin();
			lConnection = lServiceUtil.getConnection();
			lmDataAccessObject.setConnection(lConnection);
			
			String lStrInsertShipment = QueryHelper.getQueryByName("insert_shipment_for_shipmentDispatch");
			String lStrInsertShipmentItem = QueryHelper.getQueryByName("insert_shipmentItem_for_shipmentDispatch");

			String selectParentShipmentForUpdate = QueryHelper.getQueryByName("select_shipment_forupdate");
			List<String> listParentShipmentForUpdate = new ArrayList<>();
			listParentShipmentForUpdate.add(pShipment.getParentShipmentNumber());
			lmDataAccessObject.fetchValues(selectParentShipmentForUpdate, listParentShipmentForUpdate);			

			String selectOrderItemForUpdate = QueryHelper.getQueryByName("select_orderitem_forupdate");
			List<String> listOrderItemForUpdate = new ArrayList<>();
			listOrderItemForUpdate.add(pShipment.getOrder_number());
			lmDataAccessObject.fetchValues(selectOrderItemForUpdate, listOrderItemForUpdate);

			String selectShipmentItemForUpdate = QueryHelper.getQueryByName("select_shipmentitem_forupdate");
			List<String> listShipmentItemForUpdate = new ArrayList<>();
			listShipmentItemForUpdate.add(pShipment.getParentShipmentNumber());
			lmDataAccessObject.fetchValues(selectShipmentItemForUpdate, listShipmentItemForUpdate);		

			String parentShipmentNumber = pShipment.getParentShipmentNumber(); 
			Shipment lDbParentShipment = shipmentService.getShipmentByNumber(parentShipmentNumber);
			List<ShipmentItem> lDbListParentShipmentItem = lDbParentShipment.getShipment_items();
			
			if (pShipment.getPost_id() == null || pShipment.getPost_id().equalsIgnoreCase("")) {
				SystemException lSystemException = new SystemException("236", new Throwable());
				systemException.addException(lSystemException);
			}

			if (pShipment.getParentShipmentNumber() == null
					|| pShipment.getParentShipmentNumber().equalsIgnoreCase("")) {
				SystemException lSystemException = new SystemException("237", new Throwable());
				systemException.addException(lSystemException);
			}

			if (pShipment.getOrder_number() == null || pShipment.getOrder_number().equalsIgnoreCase("")) {
				SystemException lSystemException = new SystemException("238", new Throwable());
				systemException.addException(lSystemException);
			}
			
			if (pShipment.getSellerInvoiceNo() == null || pShipment.getSellerInvoiceNo().equalsIgnoreCase("")) {
				SystemException lSystemException = new SystemException("239", new Throwable());
				systemException.addException(lSystemException);
			} else if (pShipment.getSellerInvoiceNo().length() > 16) {
				SystemException lSystemException = new SystemException("1217", new Throwable());
				systemException.addException(lSystemException);
			} else if (!StringUtils.doValidateByRegex(pShipment.getSellerInvoiceNo(),
					WorkflowConstants.GEM_SELLER_INVOICE_REGEX)) {
				SystemException lSystemException = new SystemException("1217", new Throwable());
				systemException.addException(lSystemException);
			} else {
				Order lDbOrder = null;
				OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
				lDbOrder = orderServiceImpl.getOrder(pShipment.getOrder_number());
				int lInvoiceNoCount = this.getSellerInvoiceCountForCurrentFinancialYear(
						lDbOrder.getSeller().getOrganizationId(), pShipment.getInvoiceDate(),
						pShipment.getSellerInvoiceNo());
				final List<ShipmentItem> lShippedItemList = pShipment.getShipment_items();
				final List<OrderItem> lOrderItemsList = lDbOrder.getOrder_items();
				for (final ShipmentItem lShippedItem : lShippedItemList) {
					for (final OrderItem lOrderitem : lOrderItemsList) {
						if (lShippedItem.getOrder_item_id().equalsIgnoreCase(lOrderitem.getItemId())
								&& !lOrderitem.isPvcEnable()
								&& (lShippedItem.getUnitPrice().getValue()
										.compareTo(lOrderitem.getUnitPrice().getValue()) != 0)
								&& !lShippedItem.getAdditionalDetails().contains("svc_details")) {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "You can't change value of unit price");
							return lResponse;
						}
					
				  }
				}	
				if (!lInvoiceType.equalsIgnoreCase("RECTIFICATION") && lInvoiceNoCount > 0) {
					SystemException lSystemException = new SystemException("1217", new Throwable());
					systemException.addException(lSystemException);
				}
				if (lInvoiceType.equalsIgnoreCase("RECTIFICATION")) {
					pShipment.setSeller_invoice_document_path(lDbParentShipment.getSeller_invoice_document_path());
					pShipment.setSeller_shipment_invoice_doc_name(
							lDbParentShipment.getSeller_shipment_invoice_doc_name());
					pShipment.setParentGemInvoiceNo(lDbParentShipment.getGemInvoiceNo());
				}
			}

			if (pShipment.getInvoiceDate() == null) {
				SystemException systemExceptionStatus = new SystemException("240", new Throwable());
				systemException.addException(systemExceptionStatus);
			}

			if (pShipment.getShipped_at() == null) {
				SystemException systemExceptionStatus = new SystemException("241",
						"Invalid ShipedAt in Shipment Dispatched");
				systemException.addException(systemExceptionStatus);
			}

			if (pShipment.getDispatchMode() == null || pShipment.getDispatchMode().equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("243",
						"Invalid / Missing dispatch mode field");
				systemException.addException(systemExceptionStatus);
			}

			if (pShipment.getAccountDetails() == null || pShipment.getAccountDetails().equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("253",
						"Invalid / Missing bank account field");
				systemException.addException(systemExceptionStatus);
			}

			if (pShipment.getSeller_invoice_document_path() == null
					|| pShipment.getSeller_invoice_document_path().equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("254",
						"Invalid / Missing Seller invoice document path");
				systemException.addException(systemExceptionStatus);
			}

			if (pShipment.getSeller_shipment_invoice_doc_name() == null
					|| pShipment.getSeller_shipment_invoice_doc_name().equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("255",
						"Invalid / Missing Seller invoice document name");
				systemException.addException(systemExceptionStatus);
			}

			BigDecimal shipmentTotalPrice = new BigDecimal(0);
			for (int i = 0; i < pShipment.getShipment_items().size(); i++) {
				// dispatched Quantity Validation
				if (pShipment.getShipment_items().get(i).getQuantity() != null && pShipment.getShipment_items().get(i)
						.getQuantity().compareTo(new BigDecimal(WorkflowConstants.GEM_ZERO)) == -1) {
					SystemException systemExceptionStatus = new SystemException("245",
							"Invalid Order Item Quantity in Shipment Dispatched");
					systemException.addException(systemExceptionStatus);
				}
				boolean isValidOrderItem = false;
				for (int j = 0; j < lDbListParentShipmentItem.size(); j++) {
					BigDecimal shipmentItemTotalValue = new BigDecimal(0);
					if (lDbListParentShipmentItem.get(j).getOrder_item_id()
							.equals(pShipment.getShipment_items().get(i).getOrder_item_id())
							&& lDbListParentShipmentItem.get(j).getExpected_delivery_date().getTime() == pShipment
									.getShipment_items().get(i).getExpected_delivery_date().getTime()) {
						/* START changes for GEMFMT-1517 */
						if (StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getPvcDocumentPath()) || pShipment.getShipment_items().get(i).getAdditionalDetails().contains(WorkflowConstants.SVC_DETAILS)) {
						/* END changes for GEMFMT-1517 */
							shipmentItemTotalValue = pShipment.getShipment_items().get(i).getUnitPrice().getValue()
									.multiply(pShipment.getShipment_items().get(i).getQuantity());
						} else {
							shipmentItemTotalValue = lDbListParentShipmentItem.get(j).getUnitPrice().getValue()
									.multiply(pShipment.getShipment_items().get(i).getQuantity());
						}

						if (pShipment.getShipment_items().get(i).getFreight() != null
								&& (pShipment.getShipment_items().get(i).getFreight().getValue() != null
								|| pShipment.getShipment_items().get(i).getFreight().getValue()
										.compareTo(new BigDecimal(0)) == 1)) {
							shipmentItemTotalValue = shipmentItemTotalValue
									.add(pShipment.getShipment_items().get(i).getFreight().getTotalValue());
						}
						

						shipmentTotalPrice = shipmentTotalPrice.add(shipmentItemTotalValue);
						isValidOrderItem = true;
						/* START changes for GEMFMT-1517 */
						if (!StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getPvcDocumentPath()) && !pShipment.getShipment_items().get(i).getAdditionalDetails().contains(WorkflowConstants.SVC_DETAILS)) {
						/* END changes for GEMFMT-1517 */
							pShipment.getShipment_items().get(i).setUnitPrice(new Amount());
							pShipment.getShipment_items().get(i).getUnitPrice()
									.setValue(lDbListParentShipmentItem.get(j).getUnitPrice().getValue());
							pShipment.getShipment_items().get(i).getUnitPrice()
									.setCurrency(lDbListParentShipmentItem.get(j).getUnitPrice().getCurrency());
						}
						pShipment.getShipment_items().get(i).setTotalPrice(new Amount());
						pShipment.getShipment_items().get(i).getTotalPrice().setValue(shipmentItemTotalValue);
						pShipment.getShipment_items().get(i).getTotalPrice()
								.setCurrency(lDbListParentShipmentItem.get(j).getTotalPrice().getCurrency());

						pShipment.getShipment_items().get(i).setExpected_delivery_date(
								lDbListParentShipmentItem.get(j).getExpected_delivery_date());
						pShipment.getShipment_items().get(i)
								.setOffering_type(lDbListParentShipmentItem.get(j).getOffering_type());

						pShipment.getShipment_items().get(i)
								.setFrieght_intensive(lDbListParentShipmentItem.get(j).isFrieght_intensive());

						BigDecimal parentShipmentItemQty = lDbListParentShipmentItem.get(j).getPendingItemToShip();
						if (pShipment.getInvoice_type().equalsIgnoreCase("NEW") && pShipment.getShipment_items().get(i)
								.getDispatchedQty().compareTo(parentShipmentItemQty) == 1) {
							SystemException systemExceptionStatus = new SystemException("251",
									"Dispatched quantity can not be more than ordered quantity");
							systemException.addException(systemExceptionStatus);
						}
						if (StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getPvcDocumentPath())) {
							BigDecimal lMinUnitPrice = new BigDecimal(WorkflowConstants.GEM_ZERO);
							lMinUnitPrice = lDbListParentShipmentItem.get(j).getUnitPrice().getValue()
									.divide(new BigDecimal(2));
							BigDecimal lMaxUnitPrice = new BigDecimal(WorkflowConstants.GEM_ZERO);
							lMaxUnitPrice = lDbListParentShipmentItem.get(j).getUnitPrice().getValue()
									.multiply(new BigDecimal(2));
							BigDecimal lUnitPrice = pShipment.getShipment_items().get(i).getUnitPrice().getValue();
							if (lUnitPrice.compareTo(lMinUnitPrice) < 0 || lUnitPrice.compareTo(lMaxUnitPrice) > 0) {
								SystemException systemExceptionStatus = new SystemException("1241",
										"Please enter unit price between " + lMinUnitPrice + " and " + lMaxUnitPrice);
								systemException.addException(systemExceptionStatus);
								break;
							}
						}
					}
				}
				
				pShipment.setTotal(new Amount());
				pShipment.getTotal().setValue(shipmentTotalPrice);
				pShipment.getTotal().setCurrency(lDbParentShipment.getTotal().getCurrency());
				//correct item shipped Validation
				if(!isValidOrderItem)
				{
					SystemException systemExceptionStatus = new SystemException("252","Dispatched Invalid Order Item");
					systemException.addException(systemExceptionStatus);
				}
				if(pShipment.getShipment_items().get(i).getOrder_item_id().equals(""))
				{
					SystemException systemExceptionStatus = new SystemException("244","Invalid Order Item Id in Shipment Dispatched");
					systemException.addException(systemExceptionStatus);
				}
				
			}
			
			/* START Changes for Integration with India Post - GEMFMT-1804 */
			JSONObject indiaPostBookingResponse = null;
			JSONArray bookingInputJsonArray = null;
			JSONArray bookingJsonArray = null;
			boolean isIndiaPostBookingSuccess = false;
			String organizationId=null;
			/* For GEMFMT-2127 */
			String bookingType= null;
			
			if(StringUtils.isNotBlank(pShipment.getIndiaPostBookingDetails())) {
				indiaPostBookingResponse = new IndiaPostServiceImpl().bookParcel(pShipment.getIndiaPostBookingDetails());
				boolean isIndiaPostBookingFailure = false;
				try {
					if(null != indiaPostBookingResponse && indiaPostBookingResponse.has(WorkflowConstants.RESPONSE_CODE) && 
							indiaPostBookingResponse.getString(WorkflowConstants.RESPONSE_CODE).equals(WorkflowConstants.SUCCESS)) {
						JSONObject requestjson = new JSONObject(pShipment.getIndiaPostBookingDetails());
						organizationId=requestjson.optString("organizationId");
						/* for GEMFMT-2127*/
						bookingType=requestjson.optString("bookingType");
						bookingInputJsonArray = indiaPostBookingResponse.getJSONArray(WorkflowConstants.INPUT_DATA);
						bookingJsonArray = indiaPostBookingResponse.getJSONArray(WorkflowConstants.DATA);
						if(bookingJsonArray.length() == bookingInputJsonArray.length()) {
							isIndiaPostBookingSuccess = true;
						}else {
							isIndiaPostBookingFailure = true;
						}
					/* START fix for GEMARX-564 */
					} else {
						isIndiaPostBookingFailure = true;
					}
					/* END fix for GEMARX-564 */
				} catch (Exception e) {
					isIndiaPostBookingFailure = true;
				}
				
				if(isIndiaPostBookingFailure) {
					SystemException systemExceptionStatus = new SystemException("329","Error while booking through India Post");
					systemException.addException(systemExceptionStatus);
				}
			}
			/* END Changes for Integration with India Post - GEMFMT-1804 */
			
			if(systemException.getListException() != null) {
				JSONObject lExceptionResponse = new JSONObject();
				lExceptionResponse.put(WorkflowConstants.RESPONSE_CODE,WorkflowConstants.FAILURE);
				lExceptionResponse.put("errorCodes", SystemException.getListException(systemException));
				lExceptionResponse.put(WorkflowConstants.RESPONSE_MESSAGE,"Incorrect / incomplete input provided");
				return lExceptionResponse;
			}


			List lShipment = new ArrayList();
			lShipment.add(pShipment.getPost_id());
			lShipment.add(lDbParentShipment.getConsignee_arx_id());
			lShipment.add(pShipment.getOrder_number());
			lShipment.add(pShipment.getParentShipmentNumber());
			lShipment.add(pShipment.getGemInvoiceNo());
			lShipment.add(pShipment.getSellerInvoiceNo());
			lShipment.add(pShipment.getInvoiceDate());
			lShipment.add(pShipment.getDispatchMode());
			lShipment.add(pShipment.getTracking_code());
			lShipment.add(pShipment.getReceivedDateTime());
			lShipment.add(pShipment.getTotal().getValue());//
			lShipment.add(pShipment.getTotal().getCurrency());//
			lShipment.add(pShipment.getInvoiceFileName());
			lShipment.add(pShipment.getShipped_at());
			lShipment.add("");
			lShipment.add("");
			lShipment.add(pShipment.getWfAction());
			lShipment.add("GEMShipment");
			lShipment.add(pShipment.getStageCaption());
			lShipment.add(pShipment.getStatusCaption());
			lShipment.add(pShipment.getTracking_url());
			lShipment.add(pShipment.getShipping_agent_code());
			lShipment.add(pShipment.getBillingAddress());
			lShipment.add(pShipment.getAccountDetails());		

			pShipment.setCreateOn(new Date());
			pShipment.setLastUpdatedOn(new Date());

			lShipment.add(pShipment.getCreateOn());// createdOn 
			lShipment.add(pShipment.getLastUpdatedOn()); // LastUpdated On
			lShipment.add(pShipment.getSeller_invoice_document_path());
			lShipment.add(pShipment.getSeller_shipment_invoice_doc_name());
			lShipment.add(pShipment.getVendorGstinStatus());
			lShipment.add(pShipment.getTredsSellerEligible());
			lShipment.add(pShipment.getTypeOfTransport());
			lShipment.add(pShipment.getTypeOfPackages());
			lShipment.add(pShipment.getNumberOfPackages());
			lShipment.add(pShipment.getOnlineMediumName());
			lShipment.add(pShipment.getInvoice_type());
			JSONObject lAddtionalDetailsJson = new JSONObject();
			lAddtionalDetailsJson.put("is_esign_done", "N");
			if (StringUtils.isNotBlank(pShipment.getPlaceOfSupplyState())) {
				String[] placeOfSupply = pShipment.getPlaceOfSupplyState().split(" / ");
				lAddtionalDetailsJson.put("place_of_supply_state", placeOfSupply[0]);
				lAddtionalDetailsJson.put("place_of_supply_state_code", placeOfSupply[1]);
			}
			if (StringUtils.isNotBlank(pShipment.getPlaceOfSupply()))
				lAddtionalDetailsJson.put("place_of_supply", pShipment.getPlaceOfSupply());
			if (StringUtils.isNotBlank(pShipment.getSupplyType()))
				lAddtionalDetailsJson.put("supply_type", pShipment.getSupplyType());
			if (StringUtils.isNotBlank(pShipment.getPos_Gstin()))
				lAddtionalDetailsJson.put("pos_gstin", pShipment.getPos_Gstin());
			if (StringUtils.isNotBlank(pShipment.geteWayBillDocumentPath()))
				lAddtionalDetailsJson.put("e_way_bill_document_path", pShipment.geteWayBillDocumentPath());
			if (StringUtils.isNotBlank(pShipment.geteWayBillDocumentName()))
				lAddtionalDetailsJson.put("e_way_bill_document_name", pShipment.geteWayBillDocumentName());
			if (StringUtils.isNotBlank(pShipment.getDeclarationType()))
				lAddtionalDetailsJson.put("declaration_type", pShipment.getDeclarationType());
			if (StringUtils.isNotBlank(pShipment.geteInvoiceData())) {
				JSONObject eInvoiceData = new JSONObject(pShipment.geteInvoiceData());
				lAddtionalDetailsJson.put("einvoice_data", eInvoiceData);
			}
			if (StringUtils.isNotBlank(lAddtionalDetailsJson.toString()))
				lShipment.add(lAddtionalDetailsJson.toString());
			else
				lShipment.add("");
			pShipment.setAdditionalDetails(lAddtionalDetailsJson.toString());
			int shipmentNumber = lmDataAccessObject.executeUpdateWithAutoGeneratedKeys(lStrInsertShipment, lShipment);
			if(shipmentNumber == 0)
			{
				throw new SystemException("911","");
			}

			pShipment.setNumber(String.valueOf(shipmentNumber));
			// add GemInvoiceNo start
			String lGemInvoiceNumber = "GEM-" + String.valueOf(shipmentNumber);
			pShipment.setGemInvoiceNo(lGemInvoiceNumber);
			// add GemInvoiceNo end
			pShipment.setEncryptedShipmentNumber(EncryptionUtility.doBase64Encode(
					AESUtility.doEncrypt(String.valueOf(shipmentNumber), ConfigReader.getProperty("FMT_SECRET_KEY"))));
			List<List> lShipmentItems = new ArrayList<List>();
			List lShipmentItem = null;
			
			//GEMFMT-1787
			String lEmptyJson = JSONUtility.getEmptyJSONObject().toString();
			for (int i = 0; i < pShipment.getShipment_items().size(); i++) {
				lShipmentItem = new ArrayList();
				lShipmentItem.add(pShipment.getShipment_items().get(i).getOrder_item_id());
				lShipmentItem.add(shipmentNumber);
				if (StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getHSNCode())) {
					lShipmentItem.add(pShipment.getShipment_items().get(i).getHSNCode());
				} else if (StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getAdditionalDetails())) {
					String lHsnCode = (new JSONObject(pShipment.getShipment_items().get(i).getAdditionalDetails())).optString("product_hsn_code");
					pShipment.getShipment_items().get(i).setHSNCode(lHsnCode);
					lShipmentItem.add(lHsnCode);
				} else {
					lShipmentItem.add("");
				}
				lShipmentItem.add(pShipment.getShipment_items().get(i).getCGST());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getB_sgst().add(pShipment.getShipment_items().get(i).getB_igst())
						.add(pShipment.getShipment_items().get(i).getB_utgst()));
				lShipmentItem.add(pShipment.getShipment_items().get(i).getB_sgst());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getB_igst());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getB_utgst());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getTotalGST());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getCESS());
				if(pShipment.getShipment_items().get(i).getFreight() == null)
				{
					lShipmentItem.add(0.0);
					lShipmentItem.add("INR");
				}
				else
				{
					lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getValue());
					lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getCurrency()); 
				}
				lShipmentItem.add(pShipment.getShipment_items().get(i).getUnitPrice().getValue());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getUnitPrice().getCurrency());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getUnit());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getTotalPrice().getValue());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getTotalPrice().getCurrency());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getQuantity());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getDispatchedQty());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getReceivedQty());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getAcceptedQty());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getRejectedQty());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getRemarks());
				lShipmentItem.add(StringUtils.getDateAsString(pShipment.getShipment_items().get(i).getExpected_delivery_date()));
				lShipmentItem.add(pShipment.getShipment_items().get(i).getOffering_type());
				
				if(pShipment.getShipment_items().get(i).isFrieght_intensive())
				{
					lShipmentItem.add("Y");
				}
				else
				{
					lShipmentItem.add("N");
				}
				
				BigDecimal itemfreightGST = pShipment.getShipment_items().get(i).getFreight().getCGST().add(pShipment.getShipment_items().get(i).getFreight().getSGST_UGST_IGST());
				BigDecimal itemFreightTotalTax = itemfreightGST.add(pShipment.getShipment_items().get(i).getFreight().getCESS());
				BigDecimal itemFreightTotalValue = itemFreightTotalTax.add(pShipment.getShipment_items().get(i).getFreight().getValue());
				
				lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getCGST());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getSGST().add(pShipment.getShipment_items().get(i).getFreight().getIGST())
						.add(pShipment.getShipment_items().get(i).getFreight().getUTGST()));
				lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getSGST());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getIGST());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getUTGST());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getCESS());
				lShipmentItem.add(itemfreightGST);
				
				lShipmentItem.add(itemFreightTotalValue);
				lShipmentItem.add(StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getDeliverySlotId())
						? pShipment.getShipment_items().get(i).getDeliverySlotId()
						: null);
				JSONObject lAdditionalDetails = new JSONObject(
						pShipment.getShipment_items().get(i).getAdditionalDetails());
				if (StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getPvcDocumentPath()))
					lAdditionalDetails.put("pvc_document_path",
							pShipment.getShipment_items().get(i).getPvcDocumentPath());
				if (StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getPvcDocumentName()))
					lAdditionalDetails.put("pvc_document_name",
							pShipment.getShipment_items().get(i).getPvcDocumentName());
				if (StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getSvcDocumentPath()))
					lAdditionalDetails.put("svc_document_path",
							pShipment.getShipment_items().get(i).getSvcDocumentPath());
				if (StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getSvcDocumentName()))
					lAdditionalDetails.put("svc_document_name",
							pShipment.getShipment_items().get(i).getSvcDocumentName());
				pShipment.getShipment_items().get(i).setAdditionalDetails(lAdditionalDetails.toString());
				lShipmentItem.add(lAdditionalDetails.toString());
				//GEMFMT-1787
				lShipmentItem.add(lEmptyJson);
				lShipmentItems.add(lShipmentItem);
			}

			int[] updateShipmentItem = lmDataAccessObject.batchExecution(lStrInsertShipmentItem, lShipmentItems);
			for(int k : updateShipmentItem)
			{
				if(k == 0)
				{
					throw new SystemException("912","");
				}
			}
			pShipment.setProject("GEMShipment");
			pShipment.setWfStage("");
			pShipment.setWfStatus("");

			/* START Changes for Integration with India Post - GEMFMT-1804 */
			List<String> trackingIds = null;
			if(isIndiaPostBookingSuccess) {
				String lStrInsertIndiaPostBooking = QueryHelper.getQueryByName("insert_india_post_booking");
				List<List> bookingDetails = new ArrayList<List>();
				List bookingData = null;

				trackingIds = new ArrayList();
				for (int i = 0; i < bookingJsonArray.length(); i++) {
					JSONObject bookingResponseData = bookingJsonArray.getJSONObject(i);
					bookingData = new ArrayList();
					bookingData.add(pShipment.getOrder_number());
					bookingData.add(shipmentNumber);
					bookingData.add(lGemInvoiceNumber);
					bookingData.add(bookingResponseData.optString("requestid"));
					
					String trackingId = bookingResponseData.optString("articleid");
					trackingIds.add(trackingId);
					bookingData.add(trackingId);
					bookingData.add(organizationId);
					/* For GEMFMT-2127 */
					bookingData.add(bookingType);
					bookingData.add(bookingInputJsonArray.get(i).toString());
					bookingData.add(IndiaPostServiceHelperImpl.getCurrentDate(WorkflowConstants.IP_DATE_TIME_FORMAT));
					bookingData.add(IndiaPostServiceHelperImpl.getCurrentDate(WorkflowConstants.IP_DATE_TIME_FORMAT));
					bookingDetails.add(bookingData);
				}

				int[] updateIndiaPostBooking = lmDataAccessObject.batchExecution(lStrInsertIndiaPostBooking,
						bookingDetails);
				for (int k : updateIndiaPostBooking) {
					if (k == 0) {
						throw new SystemException("929", "");
					}
				}
			}
			/* END Changes for Integration with India Post - GEMFMT-1804 */
			
			lResponse = updateAndRoute(pShipment);			
			lResponse.put("gemInvoiceNo", lGemInvoiceNumber);
			/* START Changes for Integration with India Post - GEMFMT-1804 */
			if(isIndiaPostBookingSuccess && CollectionUtils.isNotEmpty(trackingIds)) {
				lResponse.put("indiaPostTrackingIds", org.apache.commons.lang.StringUtils.join(trackingIds, ", "));
			}
			/* END Changes for Integration with India Post - GEMFMT-1804 */
			
			lTransactionmanager.commit();
		
		}catch (SQLException e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE,WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Unable to generate invoice");
			LOGGER.fatal("Exception in shipment dispatch ::", e);
		}
		catch (Exception e) {

			lResponse.put(WorkflowConstants.RESPONSE_CODE,WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Unable to generate Invoice");
			LOGGER.fatal("Exception in shipment dispatch :: ", e);
		}finally{
			try{
				lTransactionmanager.rollback();
			}catch(Exception e){
				LOGGER.fatal("Unable to rollback connection in finally block of shipment dispatch",e);
			}
			if (lConnection != null) {
				try {
					lConnection.close();
					lmDataAccessObject.setConnection(null);
					lConnection = null;
				} catch (SQLException e) {
					LOGGER.fatal("Unable to close connection " + e.getMessage());
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving shipmentDispatch :: lResponse :: " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject shipmentDelivered(Shipment pShipment) throws SystemException, JSONException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in shipmentDelivered : " + pShipment);
		JSONObject lResponse = new JSONObject();
		ServiceUtil lServiceUtil = ServiceUtil.getInstance();
		Connection lConnection = null;
		TransactionManager lTransactionmanager = new TransactionManager();
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			lTransactionmanager.begin();
			lConnection = lServiceUtil.getConnection();
			lmDataAccessObject.setConnection(lConnection);

			SystemException systemExceptionObj = new SystemException("500", "");
			if (pShipment.getNumber() == null || pShipment.getNumber().equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("221", "Invalid Shipment Number");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (pShipment.getDeliveryDate() == null) {
				SystemException systemExceptionStatus = new SystemException("222", "Invalid Shipment Delivery Date");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (pShipment.getDeliveryProofDocumentPath() == null || pShipment.getDeliveryProofDocumentPath().equals("")) {
				SystemException systemExceptionStatus = new SystemException("256", "Invalid Delivery Proof Document Path");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (pShipment.getDeliveryProofDocumentName() == null || pShipment.getDeliveryProofDocumentName().equals("")) {
				SystemException systemExceptionStatus = new SystemException("257", "Invalid Delivery Proof Document Name");
				systemExceptionObj.addException(systemExceptionStatus);
			}

			if (systemExceptionObj.getListException() != null) {
				JSONObject lExceptionResponse = new JSONObject();
				lExceptionResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lExceptionResponse.put("errorCodes", SystemException.getListException(systemExceptionObj));
				lExceptionResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Incorrect / incomplete input provided");
				return lExceptionResponse;
			}
			String selectParentShipmentForUpdate = QueryHelper.getQueryByName("select_shipment_forupdate");
			List<String> listParentShipmentForUpdate = new ArrayList<>();
			listParentShipmentForUpdate.add(pShipment.getNumber());
			lmDataAccessObject.fetchValues(selectParentShipmentForUpdate, listParentShipmentForUpdate);

			String shipmentNumber = pShipment.getNumber();
			Shipment lDBShipment = getShipmentByNumber(shipmentNumber);
			lDBShipment.setDeliveryDate(pShipment.getDeliveryDate());
			lDBShipment.setDeliveryProofDocumentPath(pShipment.getDeliveryProofDocumentPath());
			lDBShipment.setDeliveryProofDocumentName(pShipment.getDeliveryProofDocumentName());
			lDBShipment.setWfAction("ShipmentDelivered");
			lResponse = updateAndRoute(lDBShipment);
			lTransactionmanager.commit();
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error while updating delivery date. Please try Again");
		} finally {
			try {
				lTransactionmanager.rollback();
			} catch (Exception e) {
				LOGGER.fatal("Failed to rollback transaction in shipment delivered", e);
			}
			if (lConnection != null) {
				try {
					lConnection.close();
					lmDataAccessObject.setConnection(null);
					lConnection = null;
				} catch (SQLException e) {
					LOGGER.fatal("Unable to close connection" + e.getMessage());
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving shipmentDelivered : lResponse : " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject shipmentReceived(Shipment pShipment) throws SystemException, JSONException {
		JSONObject lResponse = new JSONObject();
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in shipmentReceived :: pShipment :: " + pShipment);
		}
		SystemException systemExceptionObj = new SystemException("500", "");
		ServiceUtil lServiceUtil = ServiceUtil.getInstance();
		Connection lConnection = null;
		TransactionManager lTransactionmanager = new TransactionManager();
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			if (pShipment.getNumber() != null) {
				Shipment lDBShipment = this.getShipmentByNumber(pShipment.getNumber());
				if (lDBShipment != null && lDBShipment.getPrc_id() != null) {
					systemExceptionObj
							.addException(new SystemException("1218", "PRC for this shipment is already exists."));
				}
			}
			lTransactionmanager.begin();
			lConnection = lServiceUtil.getConnection();
			lmDataAccessObject.setConnection(lConnection);
			if (pShipment.getPost_id() == null || pShipment.getPost_id().equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("230",
						"Invalid PostId in Shipment Received");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (pShipment.getNumber() == null || pShipment.getNumber().equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("231",
						"Invalid Shipment Number in Shipment Received");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (pShipment.getShipment_items() != null) {
				for (int i = 0; i < pShipment.getShipment_items().size(); i++) {
					if (pShipment.getShipment_items().get(i).getOrder_item_id().equals("")) {
						SystemException systemExceptionStatus = new SystemException("233",
								"Invalid order id in shipment Item in shipment Acceptance.");
						systemExceptionObj.addException(systemExceptionStatus);
					}
					if (pShipment.getShipment_items().get(i).getReceivedQty()
							.compareTo(new BigDecimal(WorkflowConstants.GEM_ZERO)) == -1) {
						SystemException systemExceptionStatus = new SystemException("234",
								"Invalid received quantity in shipment Received.");
						systemExceptionObj.addException(systemExceptionStatus);
					}
				}
			} else {
				SystemException systemExceptionStatus = new SystemException("235",
						"Invalid shipment Item in shipment Received.");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (systemExceptionObj.getListException() != null) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put("errorCodes", SystemException.getListException(systemExceptionObj));
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Incorrect / incomplete input provided");
			} else {
				String shipmentNumber = pShipment.getNumber();
				String selectParentShipmentForUpdate = QueryHelper.getQueryByName("select_shipment_forupdate");
				List<String> listParentShipmentForUpdate = new ArrayList<>();
				listParentShipmentForUpdate.add(shipmentNumber);
				lmDataAccessObject.fetchValues(selectParentShipmentForUpdate, listParentShipmentForUpdate);

				String selectShipmentItemForUpdate = QueryHelper.getQueryByName("select_shipmentitem_forupdate");
				List<String> listShipmentItemForUpdate = new ArrayList<>();
				listShipmentItemForUpdate.add(shipmentNumber);
				lmDataAccessObject.fetchValues(selectShipmentItemForUpdate, listShipmentItemForUpdate);

				Shipment lDBShipment = getShipmentByNumber(shipmentNumber);
				lDBShipment.setReceivedDateTime(pShipment.getReceivedDateTime());
				lDBShipment.setPrc_id(pShipment.getPrc_id());
				if(pShipment.getMkp_shipment_id() != null) {
					lDBShipment.setMkp_shipment_id(pShipment.getMkp_shipment_id());
				}
				List<ShipmentItem> pShipmentItems = pShipment.getShipment_items();
				List<ShipmentItem> lDBShipmentItems = lDBShipment.getShipment_items();

				for (int i = 0; i < pShipmentItems.size(); i++) {
					ShipmentItem pShipmentItem = pShipmentItems.get(i);
					for (int j = 0; j < lDBShipmentItems.size(); j++) {
						ShipmentItem lDBShipmentItem = lDBShipmentItems.get(j);
						if (pShipmentItem != null
								&& pShipmentItem.getOrder_item_id().equals(lDBShipmentItem.getOrder_item_id())) {
								lDBShipmentItem.setReceivedQty(pShipmentItem.getReceivedQty());
								break;
//							}
						}
					}
				}
				lDBShipment.setWfAction("ShipmentReceived");
				lResponse = updateAndRoute(lDBShipment);
				lTransactionmanager.commit();
			}
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, systemExceptionObj.getErrorCode());
			LOGGER.fatal("Exception in Shipment Received | PRC ", e);
		} finally {
			try {
				lTransactionmanager.rollback();
			} catch (Exception e) {
				LOGGER.fatal("Failed to rollback transaction in Shipment received", e);
			}
			if (lConnection != null) {
				try {
					lConnection.close();
					lmDataAccessObject.setConnection(null);
					lConnection = null;
				} catch (SQLException e) {
					LOGGER.fatal("Unable to close connection " + e.getMessage());
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving shipmentReceived :: lResponse :: " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject shipmentAccepted(Shipment pShipment) throws SystemException, JSONException {
		JSONObject lResponse = new JSONObject();
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in shipmentAccepted :: pShipment :: " + pShipment);
		}
		ServiceUtil lServiceUtil = ServiceUtil.getInstance();
		Connection lConnection = null;
		TransactionManager lTransactionmanager = new TransactionManager();
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			SystemException systemExceptionObj = new SystemException("500", "");
			if (pShipment.getNumber() != null) {
				Shipment lDBShipment = this.getShipmentByNumber(pShipment.getNumber());
				if (lDBShipment != null && lDBShipment.getCrac_id() != null) {
					systemExceptionObj
							.addException(new SystemException("1219", "CRAC for this shipment is already exists."));
				}
			}
			lTransactionmanager.begin();
			lConnection = lServiceUtil.getConnection();
			lmDataAccessObject.setConnection(lConnection);
			if (pShipment.getPost_id() == null || pShipment.getPost_id().equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("224",
						"Invalid PostId in Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (pShipment.getNumber() == null || pShipment.getNumber().equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("225",
						"Invalid Shipment Number in Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (pShipment.getVerification_date() == null) {
				SystemException systemExceptionStatus = new SystemException("226",
						"Invalid Shipment Acceptance Date OR CracURL");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (pShipment.getCrac_doc_url() == null && pShipment.getCrac_doc_url().equals("")) {
				SystemException systemExceptionStatus = new SystemException("226",
						"Invalid Shipment Acceptance Date OR CracURL");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (pShipment.getShipment_items() != null) {
				for (int i = 0; i < pShipment.getShipment_items().size(); i++) {
					if (pShipment.getShipment_items().get(i).getOrder_item_id().equals("")) {
						SystemException systemExceptionStatus = new SystemException("227",
								"Invalid order id in shipment Item in shipment Acceptance");
						systemExceptionObj.addException(systemExceptionStatus);
					}
					if (pShipment.getShipment_items().get(i).getAcceptedQty()
							.compareTo(new BigDecimal(WorkflowConstants.GEM_ZERO)) == -1
							|| pShipment.getShipment_items().get(i).getRejectedQty()
									.compareTo(new BigDecimal(WorkflowConstants.GEM_ZERO)) == -1) {
						SystemException systemExceptionStatus = new SystemException("228",
								"Invalid accept or reject quantity in shipment Acceptance");
						systemExceptionObj.addException(systemExceptionStatus);
					}
				}
			} else {
				SystemException systemExceptionStatus = new SystemException("229",
						"Invalid shipment Item in shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (systemExceptionObj.getListException() != null) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put("errorCodes", SystemException.getListException(systemExceptionObj));
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Incorrect / incomplete input provided");
			} else {
				String shipmentNumber = pShipment.getNumber();

				String selectParentShipmentForUpdate = QueryHelper.getQueryByName("select_shipment_forupdate");
				List<String> listParentShipmentForUpdate = new ArrayList<>();
				listParentShipmentForUpdate.add(shipmentNumber);
				lmDataAccessObject.fetchValues(selectParentShipmentForUpdate, listParentShipmentForUpdate);

				String selectShipmentItemForUpdate = QueryHelper.getQueryByName("select_shipmentitem_forupdate");
				List<String> listShipmentItemForUpdate = new ArrayList<>();
				listShipmentItemForUpdate.add(shipmentNumber);
				lmDataAccessObject.fetchValues(selectShipmentItemForUpdate, listShipmentItemForUpdate);

				Shipment lDBShipment = getShipmentByNumber(shipmentNumber);

				lDBShipment.setVerification_date(pShipment.getVerification_date());
				lDBShipment.setCrac_id(pShipment.getCrac_id());
				lDBShipment.setCrac_doc_url(pShipment.getCrac_doc_url());
				lDBShipment.setReceivedDateTime(pShipment.getReceivedDateTime());
				if(pShipment.getMkp_shipment_id() != null) {
					lDBShipment.setMkp_shipment_id(pShipment.getMkp_shipment_id());					
				}
				List<ShipmentItem> pShipmentItems = pShipment.getShipment_items();
				List<ShipmentItem> lDBShipmentItems = lDBShipment.getShipment_items();
				for (int i = 0; i < pShipmentItems.size(); i++) {
					ShipmentItem pShipmentItem = pShipmentItems.get(i);
					for (int j = 0; j < lDBShipmentItems.size(); j++) {
						ShipmentItem lDBShipmentItem = lDBShipmentItems.get(j);
						if (pShipmentItem != null
								&& pShipmentItem.getOrder_item_id().equals(lDBShipmentItem.getOrder_item_id())) {
							lDBShipmentItem.setReceivedQty(pShipmentItem.getReceivedQty());
							lDBShipmentItem.setAcceptedQty(pShipmentItem.getAcceptedQty());
							lDBShipmentItem.setRejectedQty(pShipmentItem.getRejectedQty());
							lDBShipmentItem.setReason(pShipmentItem.getReason());
							lDBShipmentItem.setAgency_name(pShipmentItem.getAgency_name());
							lDBShipmentItem.setInspected_by(pShipmentItem.getInspected_by());
							lDBShipmentItem.setInspection_cert_no(pShipmentItem.getInspection_cert_no());
							lDBShipmentItem.setDate_of_inspection(pShipmentItem.getDate_of_inspection());
							if (StringUtils.isNotBlank(pShipmentItem.getShipmentItemId())) {
								if (StringUtils.isNotBlank(lDBShipmentItem.getAdditionalDetails())) {
									JSONObject lAdditionalDetails = new JSONObject(
											lDBShipmentItem.getAdditionalDetails());
									lAdditionalDetails.put("shipmentItemId", pShipmentItem.getShipmentItemId());
									lDBShipmentItem.setAdditionalDetails(lAdditionalDetails.toString());
								} else {
									JSONObject lAdditionalDetails = new JSONObject();
									lAdditionalDetails.put("shipmentItemId", pShipmentItem.getShipmentItemId());
									lDBShipmentItem.setAdditionalDetails(lAdditionalDetails.toString());
								}
							}
							break;
						}
					}
				}
				// Start GEMFMT-2505
				if (StringUtils.isNotBlank(pShipment.getClaimRefNo())) {
					if (StringUtils.isNotBlank(lDBShipment.getAdditionalDetails())) {
						JSONObject lAdditionalDetails = new JSONObject(
								lDBShipment.getAdditionalDetails());
						lAdditionalDetails.put("claimRefNo", pShipment.getClaimRefNo());
						lDBShipment.setAdditionalDetails(lAdditionalDetails.toString());
					} else {
						JSONObject lAdditionalDetails = new JSONObject();
						lAdditionalDetails.put("claimRefNo", pShipment.getClaimRefNo());
						lDBShipment.setAdditionalDetails(lAdditionalDetails.toString());
					}
				}
				//END GEMFMT -2505
				
				lDBShipment.setWfAction("ShipmentAccepted");
				lResponse = updateAndRoute(lDBShipment);
				lTransactionmanager.commit();
				MailNotificationUtility.generationOfCRACMail(lDBShipment);
			}
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("Exception in ShipmentAccepted | CRAC Call :: ", e);
		} finally {
			try {
				lTransactionmanager.rollback();
			} catch (Exception e) {
				LOGGER.fatal("Failed to rollback transaction in shipment accepted", e);
			}
			if (lConnection != null) {
				try {
					lConnection.close();
					lmDataAccessObject.setConnection(null);
					lConnection = null;
				} catch (SQLException e) {
					LOGGER.fatal("Unable to close connection " + e.getMessage());
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving shipmentReceived :: lResponse :: " + lResponse);
		}
		return lResponse;
	}

	public FileOutputStream getInvoicePDF(String shipmentNumber,FileOutputStream fileOutputStream){
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getInvoice PDF for " + shipmentNumber);			
		}
		FileInputStream input=null;
		if (shipmentNumber != null) {
			try {

				IShipmentService shipmentServiceImpl = new ShipmentServiceImpl();
				Shipment lDBShipment = shipmentServiceImpl.getShipmentByNumber(shipmentNumber);
				String pdfstorepath = ConfigReader.getProperty("pdfstorepath");
				String lPdfstorepath = ConfigReader.getProperty("naspdfstorepath");
				String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
				java.util.Date lInvoiceDate = lDBShipment.getInvoiceDate();
				Calendar calendar = new GregorianCalendar();
				calendar.setTime(lInvoiceDate);
				String year = String.valueOf(calendar.get(Calendar.YEAR));
				String pdfstoreNaspath = basePath+year+lPdfstorepath;
				String month = String.valueOf(calendar.get(Calendar.MONTH) + 1);
				String day = String.valueOf(calendar.get(Calendar.DAY_OF_MONTH));
				String pdfFilePath = pdfstorepath+year+File.separator+month+File.separator+day+File.separator + shipmentNumber + ".pdf";
				File pdfFile = new File(pdfFilePath);
				boolean fileExists = pdfFile.exists();
				//Nas changes
				String pdfNasFilePath = pdfstoreNaspath+year+File.separator+month+File.separator+day+File.separator + shipmentNumber + ".pdf";
				File pdfNasFile = new File(pdfNasFilePath);
				boolean fileNasExists = pdfNasFile.exists();
				if(fileExists){
					input = new FileInputStream(pdfFile);
					int c;
			         while ((c = input.read()) != -1) {
			        	 fileOutputStream.write(c);
			         }
					if (LOGGER.isDebugEnabled()) {
						LOGGER.debug("leaving generateInvoicePDF successfully");
					}
				}else 	if(fileNasExists){
					input = new FileInputStream(pdfNasFile);
					int c;
			         while ((c = input.read()) != -1) {
			        	 fileOutputStream.write(c);
			         }
					if (LOGGER.isDebugEnabled()) {
						LOGGER.debug("leaving generateInvoicePDF successfully");
					}
				}
				else{
					IWorkflowEvent lWorkflowEvent = (IWorkflowEvent) ServiceUtil.getInstance().getBean("GenerateInvoice");
					lWorkflowEvent.execute(lDBShipment);
					pdfFile = new File(pdfNasFilePath);
					fileExists = pdfFile.exists();
					if(fileExists){
						input = new FileInputStream(pdfFile);
						int c;
				         while ((c = input.read()) != -1) {
				        	 fileOutputStream.write(c);
				         }
					}     
				}
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in createInvoicePDF :: ", syex);
				return null;
			} catch (Exception ex) {
				LOGGER.fatal("Exception in createInvoicePDF :: ", ex);
				return null;
			}
			finally{
				if (input != null) {
		            try {
						input.close();
					} catch (IOException e) {
						LOGGER.fatal("Exception in createInvoicePDF :: ", e);
					}
		         }
			}
		}
		return fileOutputStream;
	}

	public JSONObject shipmentPayment(String pShipmentPaymentDetails) throws SystemException, JSONException {
		JSONObject lResponse = new JSONObject();
		JSONObject lPaymentData = new JSONObject(pShipmentPaymentDetails);
		JSONObject lJsonPaymentData = null;
		JSONArray lPayloadArray = null;
		boolean isOldPaymentStructure = false;
		SystemException exceptionList = new SystemException("100", "");
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in shipment Payment :: payment details :: " + pShipmentPaymentDetails);
		}
		ServiceUtil lServiceUtil = ServiceUtil.getInstance();
		Connection lConnection = lServiceUtil.getConnection();
		TransactionManager lTransactionManager = new TransactionManager();
		lTransactionManager.begin();
		IShipmentService shipmentService = new ShipmentServiceImpl();
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			lmDataAccessObject.setConnection(lConnection);
			String paymentType = "";
			String lShipmentNumber = "";
			String lContractNumber = "-1";
			String lGemInvoiceNumber = "-1";

			if (!lPaymentData.has("shipment_number")) {
				SystemException exception = new SystemException("388", new Throwable());
				exceptionList.addException(exception);
			} else {
				lShipmentNumber = lPaymentData.getString("shipment_number");
				Shipment lDbShipment = shipmentService.getShipmentByNumber(lShipmentNumber);
				if (lDbShipment != null) {
					lContractNumber = lDbShipment.getOrder_number();
					lGemInvoiceNumber = lDbShipment.getGemInvoiceNo();
					if (lDbShipment.getWfStage().equals("ShipmentPaid")) {
						lResponse.put("ShipmentNumber", lShipmentNumber);
						lResponse.put(WorkflowConstants.RESPONSE_CODE, "Fail");
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Shipment Already Paid");
						return lResponse;
					}
					if (!lPaymentData.has("invoice_number")) {
						SystemException exception = new SystemException("390", new Throwable());
						exceptionList.addException(exception);
					} else {
						if (!lPaymentData.getString("invoice_number").equals(lGemInvoiceNumber)) {
							SystemException exception = new SystemException("405", new Throwable());
							exceptionList.addException(exception);
						}
					}
					if (!lPaymentData.has("contract_number")) {
						SystemException exception = new SystemException("406", new Throwable());
						exceptionList.addException(exception);
					} else {
						if (!lPaymentData.getString("contract_number").equals(lContractNumber)) {
							SystemException exception = new SystemException("407", new Throwable());
							exceptionList.addException(exception);
						}
					}
				} else {
					SystemException exception = new SystemException("409", new Throwable());
					exceptionList.addException(exception);
				}
			}

			if (lPaymentData.has("PAYLOAD")) {
				if (lPaymentData.optJSONObject("PAYLOAD") != null && lPaymentData.getJSONObject("PAYLOAD") != null) {
					isOldPaymentStructure = true;
					if (!lPaymentData.has("PAYMENT_TYPE")) {
						SystemException exception = new SystemException("389", new Throwable());
						exceptionList.addException(exception);
					} else {
						paymentType = lPaymentData.getString("PAYMENT_TYPE");
					}

					lJsonPaymentData = lPaymentData.getJSONObject("PAYLOAD");
					if (!lJsonPaymentData.has("sanction_number")) {
						SystemException exception = new SystemException("391", new Throwable());
						exceptionList.addException(exception);
					}
					if (!lJsonPaymentData.has("voucher_number")) {
						SystemException exception = new SystemException("392", new Throwable());
						exceptionList.addException(exception);
					}
					if (!lJsonPaymentData.has("token_number")) {
						SystemException exception = new SystemException("393", new Throwable());
						exceptionList.addException(exception);
					}
					if (!lJsonPaymentData.has("bill_number")) {
						SystemException exception = new SystemException("394", new Throwable());
						exceptionList.addException(exception);
					}
					if (!lJsonPaymentData.has("transaction_date")) {
						SystemException exception = new SystemException("395", new Throwable());
						exceptionList.addException(exception);
					}
					if (!lJsonPaymentData.has("amount_paid")) {
						SystemException exception = new SystemException("396", new Throwable());
						exceptionList.addException(exception);
					}
					if (!lJsonPaymentData.has("remarks")) {
						SystemException exception = new SystemException("397", new Throwable());
						exceptionList.addException(exception);
					}

					// validation for payment type Check.
					if (paymentType.equals(WorkflowConstants.PAYMENT_TYPE_CHEQUE)) {
						if (!lJsonPaymentData.has("bank_name")) {
							SystemException exception = new SystemException("399", new Throwable());
							exceptionList.addException(exception);
						}
						if (!lJsonPaymentData.has("cheque_number")) {
							SystemException exception = new SystemException("400", new Throwable());
							exceptionList.addException(exception);
						}
					}
					if (paymentType.equals(WorkflowConstants.PAYMENT_TYPE_DEMANDDRAFT)) {
						if (!lJsonPaymentData.has("bank_name")) {
							SystemException exception = new SystemException("399", new Throwable());
							exceptionList.addException(exception);
						}
						if (!lJsonPaymentData.has("dd_number")) {
							SystemException exception = new SystemException("401", new Throwable());
							exceptionList.addException(exception);
						}
					}
					if (paymentType.equals(WorkflowConstants.PAYMENT_TYPE_INTERNETBANKING)
							|| paymentType.equals(WorkflowConstants.PAYMENT_TYPE_RTGS)
							|| paymentType.equals(WorkflowConstants.PAYMENT_TYPE_NEFT)
							|| paymentType.equals(WorkflowConstants.PAYMENT_TYPE_OTHER)) {
						if (!lJsonPaymentData.has("transaction_number")) {
							SystemException exception = new SystemException("402", new Throwable());
							exceptionList.addException(exception);
						}
					}
					if (paymentType.equals(WorkflowConstants.PAYMENT_TYPE_PFMS)) {
						if (!lJsonPaymentData.has("pfms_transaction_number")) {
							SystemException exception = new SystemException("403", new Throwable());
							exceptionList.addException(exception);
						}
						if (!lJsonPaymentData.has("bank_transaction_number")) {
							SystemException exception = new SystemException("404", new Throwable());
							exceptionList.addException(exception);
						}
					}
				} else if (lPaymentData.optJSONArray("PAYLOAD") != null
						&& lPaymentData.getJSONArray("PAYLOAD") != null) {
					if (!lPaymentData.has("bill_number")) {
						SystemException exception = new SystemException("394", new Throwable());
						exceptionList.addException(exception);
					}
					isOldPaymentStructure = false;
					lPayloadArray = lPaymentData.getJSONArray("PAYLOAD");
					for (int i = 0; i < lPayloadArray.length(); i++) {
						JSONObject lJsonObject = lPayloadArray.getJSONObject(i);
						if (!lJsonObject.has("sanction_number")) {
							SystemException exception = new SystemException("391", new Throwable());
							exceptionList.addException(exception);
						}
						if (!lJsonObject.has("voucher_number")) {
							SystemException exception = new SystemException("392", new Throwable());
							exceptionList.addException(exception);
						}
						if (!lJsonObject.has("token_number")) {
							SystemException exception = new SystemException("393", new Throwable());
							exceptionList.addException(exception);
						}
						if (!lJsonObject.has("transaction_date")) {
							SystemException exception = new SystemException("395", new Throwable());
							exceptionList.addException(exception);
						}
						if (!lJsonObject.has("amount_paid")) {
							SystemException exception = new SystemException("396", new Throwable());
							exceptionList.addException(exception);
						}
						if (!lJsonObject.has("remarks")) {
							SystemException exception = new SystemException("397", new Throwable());
							exceptionList.addException(exception);
						}
						// validation for payment type Check.
						if (!lJsonObject.has("PAYMENT_TYPE")) {
							SystemException exception = new SystemException("389", new Throwable());
							exceptionList.addException(exception);
						} else {
							paymentType = lJsonObject.getString("PAYMENT_TYPE");
						}
						if (StringUtils.isNotBlank(paymentType)) {
							if (paymentType.equals(WorkflowConstants.PAYMENT_TYPE_CHEQUE)) {
								if (!lJsonObject.has("bank_name")) {
									SystemException exception = new SystemException("399", new Throwable());
									exceptionList.addException(exception);
								}
								if (!lJsonObject.has("cheque_number")) {
									SystemException exception = new SystemException("400", new Throwable());
									exceptionList.addException(exception);
								}
							}
							if (paymentType.equals(WorkflowConstants.PAYMENT_TYPE_DEMANDDRAFT)) {
								if (!lJsonObject.has("bank_name")) {
									SystemException exception = new SystemException("399", new Throwable());
									exceptionList.addException(exception);
								}
								if (!lJsonObject.has("dd_number")) {
									SystemException exception = new SystemException("401", new Throwable());
									exceptionList.addException(exception);
								}
							}
							if (paymentType.equals(WorkflowConstants.PAYMENT_TYPE_INTERNETBANKING)
									|| paymentType.equals(WorkflowConstants.PAYMENT_TYPE_RTGS)
									|| paymentType.equals(WorkflowConstants.PAYMENT_TYPE_NEFT)
									|| paymentType.equals(WorkflowConstants.PAYMENT_TYPE_OTHER)) {
								if (!lJsonObject.has("transaction_number")) {
									SystemException exception = new SystemException("402", new Throwable());
									exceptionList.addException(exception);
								}
							}
							if (paymentType.equals(WorkflowConstants.PAYMENT_TYPE_PFMS)) {
								if (!lJsonObject.has("pfms_transaction_number")) {
									SystemException exception = new SystemException("403", new Throwable());
									exceptionList.addException(exception);
								}
								if (!lJsonObject.has("bank_transaction_number")) {
									SystemException exception = new SystemException("404", new Throwable());
									exceptionList.addException(exception);
								}
							}
						} else {
							SystemException exception = new SystemException("389", new Throwable());
							exceptionList.addException(exception);
						}
					}
				}
			} else {
				SystemException exception = new SystemException("398", new Throwable());
				exceptionList.addException(exception);
			}

			if (exceptionList.getListException() != null) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put("errors", SystemException.getListException(exceptionList));
				return lResponse;
			}

			// Validation Finish
			Shipment lDbShipment = getShipmentByNumber(lShipmentNumber);
			lDbShipment.setPaymentType(paymentType);
			if (isOldPaymentStructure)
				lDbShipment.setPaymentData(lJsonPaymentData.toString());
			else
				lDbShipment.setPaymentData(lPaymentData.toString());
			lDbShipment.setWfAction("ShipmentPaid");

			lResponse = updateAndRoute(lDbShipment);
			lTransactionManager.commit();
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("Exception in shipment payment :: ", e);
		} finally {
			try {
				lTransactionManager.rollback();
			} catch (Exception e) {
				LOGGER.fatal("Failed to rollback transaction in shipment payment method", e);
			}
			if (lConnection != null) {
				try {
					lConnection.close();
					lmDataAccessObject.setConnection(null);
					lConnection = null;
				} catch (SQLException e) {
					LOGGER.fatal("Unable to close connection " + e.getMessage());
				}
			}
		}

		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving shipment payment  :: lResponse :: " + lResponse);
		}
		return lResponse;
	}

	@Override
	public Response generateInvoicePdf(String pShipmentNumber) {
		ResponseBuilder lResponse;
		String lShipmentNumber = "";

		if (pShipmentNumber != null) {
			try {
				Shipment lDBShipment = this.getShipmentByNumber(pShipmentNumber);
				if (lDBShipment == null) {
					lShipmentNumber = AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(pShipmentNumber),
							ConfigReader.getProperty("FMT_SECRET_KEY"));
					lDBShipment = this.getShipmentByNumber(lShipmentNumber);
				} else {
					LocalDate lInvoiceEncryptionCutOffDate = StringUtils
							.getDateFromString(ConfigReader.getProperty("INVOICE_ENCRYPTION_CUTOFF")).toInstant()
							.atZone(ZoneId.systemDefault()).toLocalDate();
					if (lDBShipment.getInvoiceDate() != null
							&& lDBShipment.getInvoiceDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
									.compareTo(lInvoiceEncryptionCutOffDate) >= 0) {
						LoggerUtility.printDebugLog(LOGGER, "Not Authorized to access the file");
						lDBShipment = null;
					}
				}

				if (lDBShipment != null) {
					String lNasPdfStorePath = ConfigReader.getProperty("naspdfstorepath");
					String lNasFileStoreBasePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
					String lPdfStorePath = ConfigReader.getProperty("pdfstorepath");
					Date lInvoiceDate = lDBShipment.getInvoiceDate();
					Calendar calendar = new GregorianCalendar();
					calendar.setTime(lInvoiceDate);

					String lYear = String.valueOf(calendar.get(Calendar.YEAR));
					String lMonth = String.valueOf(calendar.get(Calendar.MONTH) + 1);
					String lDay = String.valueOf(calendar.get(Calendar.DAY_OF_MONTH));

					String lNasPdfFilePath = lNasFileStoreBasePath + lYear + lNasPdfStorePath + lYear + File.separator
							+ lMonth + File.separator + lDay + File.separator + lShipmentNumber + ".pdf";

					File lNasPdfFile = new File(lNasPdfFilePath);
					if (lNasPdfFile.exists() && lNasPdfFile.length() != 0) {
						lResponse = Response.ok((Object) lNasPdfFile);
						lResponse.header("Content-Disposition", "attachment; " + lNasPdfFile);
					} else {
						String lPdfFilePath = lPdfStorePath + lYear + File.separator + lMonth + File.separator + lDay
								+ File.separator + lShipmentNumber + ".pdf";
						File lPdfFile = new File(lPdfFilePath);
						if (lPdfFile.exists() && lPdfFile.length() != 0) {
							lResponse = Response.ok((Object) lPdfFile);
							lResponse.header("Content-Disposition", "attachment; " + lPdfFile);
						} else {
							IWorkflowEvent lWorkflowEvent = (IWorkflowEvent) ServiceUtil.getInstance()
									.getBean("GenerateInvoice");
							lWorkflowEvent.execute(lDBShipment);
							lPdfFile = new File(lNasPdfFilePath);
							if (lPdfFile.exists()) {
								lResponse = Response.ok((Object) lPdfFile);
								lResponse.header("Content-Disposition", "attachment; " + lPdfFile);
							} else {
								lResponse = Response.status(404);
							}

						}
					}
				} else {
					lResponse = Response.status(404);
				}

			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in createInvoicePDF :: ", syex);
				lResponse = Response.serverError();
			} catch (Exception ex) {
				LOGGER.fatal("Exception in createInvoicePDF :: ", ex);
				lResponse = Response.serverError();
			}
		} else {
			lResponse = Response.status(404);
		}
		return lResponse.build();
	}
	
	public JSONObject updateShipmentAudit(Shipment pShipment, String pIsDeleted) throws SystemException, JSONException {
		JSONObject lResponse = new JSONObject();
		Connection lConnection = null;
		boolean isLocalConnection = false;
		LMDataAccessObject dataAccessObject = new LMDataAccessObject();
		try {
			if (dataAccessObject.getConnection() == null) {
				lConnection = ServiceUtil.getInstance().getConnection();
				isLocalConnection = true;
			} else
				lConnection = dataAccessObject.getConnection();
			this.updateShipmentAudit(pShipment, pIsDeleted, lConnection);
		} catch (Exception e) {
			throw new SystemException("100", e);
		} finally {
			try {
				if (isLocalConnection && lConnection != null) {
					lConnection.close();
					lConnection = null;
					dataAccessObject.setConnection(null);
				}
			} catch (Exception e) {
				LOGGER.fatal("Exception in shipment audit :: ", e);
			}
		}

		return lResponse;
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	public void updateShipmentAudit(Shipment pShipment,String isDeleted,Connection pConnection) throws SystemException
	{
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try
		{	
			lmDataAccessObject.setConnection(pConnection);
			String queryInsertShipmentAudit = QueryHelper.getQueryByName("insert_shipment_audit") ;
			String queryInsertShipmentITEMAudit = QueryHelper.getQueryByName("insert_shipment_item_audit") ;

			
			List lShipmentParam = new ArrayList();
			
			lShipmentParam.add(pShipment.getNumber());
			lShipmentParam.add(pShipment.getPost_id());
			lShipmentParam.add(pShipment.getOrder_number());
			lShipmentParam.add(pShipment.getParentShipmentNumber());
			lShipmentParam.add(pShipment.getGemInvoiceNo());
			lShipmentParam.add(pShipment.getSellerInvoiceNo());
			lShipmentParam.add(StringUtils.getDateAsString(pShipment.getInvoiceDate()));
			lShipmentParam.add(pShipment.getDispatchMode());
			lShipmentParam.add(pShipment.getTracking_code());
			lShipmentParam.add(StringUtils.getDateAsString(pShipment.getReceivedDateTime()));
			lShipmentParam.add(StringUtils.getDateAsString(pShipment.getAcceptanceDate()));//this is changed to verification date
			lShipmentParam.add(pShipment.getTotal().getValue());
			lShipmentParam.add(pShipment.getTotal().getCurrency());
			lShipmentParam.add(pShipment.getInvoiceFileName());
			lShipmentParam.add(pShipment.getWfStatus());
			lShipmentParam.add(pShipment.getWfStage());
			lShipmentParam.add(pShipment.getWfAction());
			lShipmentParam.add(pShipment.getProject());
			lShipmentParam.add(pShipment.getStageCaption());
			lShipmentParam.add(pShipment.getStatusCaption());
			lShipmentParam.add(isDeleted);
			lShipmentParam.add(StringUtils.getDateAsString(pShipment.getCreateOn()));
			lShipmentParam.add(StringUtils.getDateAsString(pShipment.getLastUpdatedOn()));
			lShipmentParam.add(pShipment.getMakerId());
			lShipmentParam.add(pShipment.getCheckerId());
			lShipmentParam.add(pShipment.getTracking_url());
			lShipmentParam.add(pShipment.getShipping_agent_code());
			
			lShipmentParam.add(pShipment.getPrc_id());
			lShipmentParam.add(pShipment.getCrac_id());
			lShipmentParam.add(pShipment.getPaymentType());
			lShipmentParam.add(pShipment.getPaymentData());
			lShipmentParam.add(StringUtils.getDateAsString(pShipment.getShipped_at()));
			lShipmentParam.add(StringUtils.getDateAsString(pShipment.getDeliveryDate()));
			lShipmentParam.add(pShipment.getBillingAddress());	
			lShipmentParam.add(pShipment.getAccountDetails());
			int shipmentItemAuditNumber = lmDataAccessObject.executeUpdateWithAutoGeneratedKeys(queryInsertShipmentAudit, lShipmentParam);
			
			if(shipmentItemAuditNumber <= 0)
			{
				throw new SystemException("","");
			}
			List<List> lShipmentItemList = new ArrayList<>();

			for(int i = 0; i < pShipment.getShipment_items().size(); i++)
			{
				List lShipmentItemParam = new ArrayList<ShipmentItem>();
				ShipmentItem lShipmentItem = pShipment.getShipment_items().get(i);
				
				lShipmentItemParam.add(lShipmentItem.getItemId());
				lShipmentItemParam.add(lShipmentItem.getOrder_item_id());
				lShipmentItemParam.add(lShipmentItem.getShipmentNumber());
				lShipmentItemParam.add(lShipmentItem.getHSNCode());
				lShipmentItemParam.add(lShipmentItem.getCGST());
				lShipmentItemParam.add(lShipmentItem.getSGST());
				lShipmentItemParam.add(lShipmentItem.getTotalGST());
				lShipmentItemParam.add(lShipmentItem.getCESS());
				lShipmentItemParam.add(lShipmentItem.getFreight().getValue());
				lShipmentItemParam.add(lShipmentItem.getFreight().getCurrency());
				lShipmentItemParam.add(lShipmentItem.getUnitPrice().getValue());
				lShipmentItemParam.add(lShipmentItem.getUnitPrice().getCurrency());
				lShipmentItemParam.add(lShipmentItem.getUnit());
				lShipmentItemParam.add(lShipmentItem.getTotalPrice().getValue());
				lShipmentItemParam.add(lShipmentItem.getTotalPrice().getCurrency());
				lShipmentItemParam.add(lShipmentItem.getQuantity());
				lShipmentItemParam.add(lShipmentItem.getDispatchedQty());
				lShipmentItemParam.add(lShipmentItem.getReceivedQty());
				lShipmentItemParam.add(lShipmentItem.getAcceptedQty());
				lShipmentItemParam.add(lShipmentItem.getRejectedQty());
				lShipmentItemParam.add(lShipmentItem.getRejectedReason());//This is changed to reason.
				lShipmentItemParam.add(lShipmentItem.getRemarks());
				lShipmentItemParam.add(shipmentItemAuditNumber);
				lShipmentItemParam.add(lShipmentItem.getExpected_delivery_date());
				
				lShipmentItemList.add(lShipmentItemParam);
			}
			
			int[] updatedShipmentItem = lmDataAccessObject.batchExecution(queryInsertShipmentITEMAudit, lShipmentItemList);
			for(int z = 0; z < updatedShipmentItem.length; z++)
			{
				if(updatedShipmentItem[z] != 1)
				{
					throw new SystemException("","");
				}
				
			}
			
		}
		catch(Exception e)
		{
			LOGGER.fatal("Unable to add Shipment to Audit " + e.getMessage());
			throw new SystemException("","");
		}
	}
	@Override
	public JSONObject generateDuplicateInvoice(Shipment pShipment) {
		JSONObject response = new JSONObject();
		LoggerUtility.printDebugLog(LOGGER, "Entering in ShipmentServiceImpl::generateDuplicateInvoice :: WFEntity Details :: %s", pShipment);
		try {
			String shipmentNumber = pShipment.getNumber();
			IShipmentService lShipmentObj = new ShipmentServiceImpl();
			Shipment lShipment = lShipmentObj.getShipmentByNumber(shipmentNumber);
			String orderNumber = lShipment.getOrder_number();
			IOrderService lOrderService = new OrderServiceImpl();
			Order lOrder = lOrderService.getOrder(orderNumber);
			String invoiceTemplatePath = ConfigReader.getProperty("INVOICE_TEMPLATE_PATH");
			String lPdfstorepath = ConfigReader.getProperty("naspdfstorepath");
			String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
			Calendar calendar = new GregorianCalendar();
			calendar.setTime(pShipment.getInvoiceDate());
			String year = String.valueOf(calendar.get(Calendar.YEAR));
			String lQRCodeFileStoragePath = basePath+year+lPdfstorepath;
			String pdfstorepath = basePath+year+lPdfstorepath;
			String fileName = lShipment.getNumber() + ".pdf";

			// call generateInvoice method to generate the invoice
			GenerateInvoice.generateInvoice(lShipment, lOrder, invoiceTemplatePath, pdfstorepath, fileName);

			response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
		} catch (Exception e) {
			LOGGER.fatal(e.getMessage(), e);
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving ShipmentServiceImpl::generateDuplicateInvoice");
		return response;
	}
	
	@SuppressWarnings({ "static-access", "rawtypes"})
	@Override
	public JSONObject generateShipmentPreview(Shipment pShipment) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in class ShipmentServiceImpl method generateShipmentPreview pRequestData : %s", pShipment);
		final JSONObject lResponse = new JSONObject();
		FileReader reader = null;
		BufferedReader br =null;
		try {
			if(!WorkflowConstants.RECTIFICATION.equalsIgnoreCase(pShipment.getInvoice_type()) && !"Y".equalsIgnoreCase(pShipment.getEditInvoice())) {
				final File lFile = new File(pShipment.getSeller_invoice_document_path());
				if(!lFile.exists()) {
					LoggerUtility.printDebugLog(LOGGER, "ShipmentServiceImpl :: generateShipmentPreview :: "
							+ "File not present at :: Order_number() :: %s  :: Seller_invoice_document_path :: ",
							pShipment.getOrder_number(), pShipment.getSeller_invoice_document_path());
					lResponse.put("is_file_present", false);
					return lResponse;
				}
			}
			lResponse.put("is_file_present", true);
			final OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
			final Order lDbOrder = orderServiceImpl.getOrder(pShipment.getOrder_number());
			//GEMFMT-2180
			final List<ShipmentItem> lShippedItemList = pShipment.getShipment_items();
			final List<OrderItem> lOrderItemsList = lDbOrder.getOrder_items();
			for (final ShipmentItem lShippedItem : lShippedItemList) {
				for (final OrderItem lOrderitem : lOrderItemsList) {
					if (lShippedItem.getOrder_item_id().equals(lOrderitem.getItemId())) {
						final List<OrderDeliverySlotDetails> lDeliverySlotsList = lOrderitem.getDeliverySlots();
						for (final OrderDeliverySlotDetails lDeliverySlot : lDeliverySlotsList) {
							if (lDeliverySlot.getConsigneeArxId().equals(pShipment.getConsignee_arx_id())
									&& (lShippedItem.getDeliverySlotId().isEmpty()
											|| lShippedItem.getDeliverySlotId() == null)) {
								SystemException systemException = new SystemException("100", "");
								systemException.addException(new SystemException("1253", new Throwable()));
								if (systemException.getMessage() != null) {
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
											(SystemException.getListException(systemException).getJSONObject(0).get("message").toString()));
									return lResponse;
								}
							}
						}
					}
				}
			}
			//GEMFMT-2180
			final String templatePath = ConfigReader.getProperty("INVOICE_TEMPLATE_PATH");
			final File invoiceTemplateFile = new File(templatePath);
			String tempString = "";
			final StringBuilder sb = new StringBuilder();
			 reader = new FileReader(invoiceTemplateFile);
			 br = new BufferedReader(reader);
			while ((tempString = br.readLine()) != null) {
				sb.append(tempString);
			}
			if (pShipment.getShipment_items() != null) {
				final String parentshipmentNumber = pShipment.getParentShipmentNumber();
				final Shipment lParentShipment = getShipmentByNumber(parentshipmentNumber);
				final List<ShipmentItem> parentShipmentItems = lParentShipment.getShipment_items();
				for (final ShipmentItem shipedItem : lShippedItemList) {
					for (final ShipmentItem parentshipmentItem : parentShipmentItems) {
						if (shipedItem.getOrder_item_id().equals(parentshipmentItem.getOrder_item_id())) {
							shipedItem.setExpected_delivery_date(parentshipmentItem.getExpected_delivery_date());
						}
					}
				}
			}
			pShipment.setGemInvoiceNo("-");
			pShipment.setCreateOn(new Date());
			final Map lMap = GenerateInvoice.getJSONForTemplate(pShipment, lDbOrder, true);
			final String finalString = sb.toString()
					.replace("<img alt='GEM Logo' src=${invoiceTemplate.gemImageLogoPath}/>", "").replace(
							"<span><a href='${invoiceTemplate.sellerTaxInvoiceUrl}'>Click here to download seller invoice</a></span><br/><br/><br/>",
							"").replace("<img src=${invoiceTemplate.akamLogoPath} alt='Azadi Ka Amrit Mahotsav'>", "");
			String lInvoiceHtml = GenerateInvoice.applyTemplate(finalString, lMap);
			final byte contentInByte[] = lInvoiceHtml.getBytes("UTF8");
			lInvoiceHtml = new String(new com.sun.jersey.core.util.Base64().encode(contentInByte));
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put("invoice_html", lInvoiceHtml);
		} catch (Exception e) {
			LOGGER.fatal("Exception while getting the invoice html content : error: " , e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Fail to get html");

			} catch (Exception exc) {
				LOGGER.fatal("fail to response in json ::  " , exc);
			}
		}finally {
			try {
				if (reader != null) {
					reader.close();
				}
				if (br != null) {
					br.close();
				}
			} catch (Exception e) {
				LOGGER.fatal("Exception in generateShipmentPreview with shipment number :: ", e);
			}
		}

		return lResponse;
	}

	@Override
	public JSONObject shipmentEdit(Shipment pShipment) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in updateShipment with the data :: " + pShipment);
		}
		JSONObject lResponse = new JSONObject();
		TransactionManager transactionManager = new TransactionManager();
		SystemException systemException = new SystemException("500", "");
		try {
			transactionManager.begin();
			Shipment lDbShipment = getShipmentByNumber(pShipment.getNumber());
			if (pShipment.getSellerInvoiceNo() == null || pShipment.getSellerInvoiceNo().equalsIgnoreCase("")) {
				SystemException lSystemException = new SystemException("239", new Throwable());
				systemException.addException(lSystemException);
			} else if (pShipment.getSellerInvoiceNo().length() > 16) {
				SystemException lSystemException = new SystemException("1217", new Throwable());
				systemException.addException(lSystemException);
			} else if (!StringUtils.doValidateByRegex(pShipment.getSellerInvoiceNo(),
					WorkflowConstants.GEM_SELLER_INVOICE_REGEX)){
				SystemException lSystemException = new SystemException("1217", new Throwable());
				systemException.addException(lSystemException);
			} else if (!lDbShipment.getSellerInvoiceNo().equals(pShipment.getSellerInvoiceNo())) {
				Order lDbOrder = null;
				OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
				lDbOrder = orderServiceImpl.getOrder(pShipment.getOrder_number());
				int lInvoiceNoCount = getSellerInvoiceCountForCurrentFinancialYear(
						lDbOrder.getSeller().getOrganizationId(), lDbShipment.getInvoiceDate(),
						pShipment.getSellerInvoiceNo());
				if (lInvoiceNoCount > 0) {
					SystemException lSystemException = new SystemException("1217", new Throwable());
					systemException.addException(lSystemException);
				}
			}
			if (systemException.getListException() != null) {
				JSONObject lExceptionResponse = new JSONObject();
				lExceptionResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lExceptionResponse.put("errorCodes", SystemException.getListException(systemException));
				lExceptionResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Incorrect / incomplete input provided");
				return lExceptionResponse;
			}
			if (pShipment.getSellerInvoiceNo() != null && !pShipment.getSellerInvoiceNo().equals(""))
				lDbShipment.setSellerInvoiceNo(pShipment.getSellerInvoiceNo());
			if (pShipment.getBillingAddress() != null && !pShipment.getBillingAddress().equals(""))
				lDbShipment.setBillingAddress(pShipment.getBillingAddress());
			if (pShipment.getAccountDetails() != null && !pShipment.getAccountDetails().equals(""))
				lDbShipment.setAccountDetails(pShipment.getAccountDetails());
			if (pShipment.getDispatchMode() != null && !pShipment.getDispatchMode().equals(""))
				lDbShipment.setDispatchMode(pShipment.getDispatchMode());
			if (pShipment.getTracking_url() != null)
				lDbShipment.setTracking_url(pShipment.getTracking_url());
			if (pShipment.getTracking_code() != null)
				lDbShipment.setTracking_code(pShipment.getTracking_code());
			if (pShipment.getVendorGstinStatus() != null)
				lDbShipment.setVendorGstinStatus(pShipment.getVendorGstinStatus());
			if (pShipment.getTypeOfTransport() != null)
				lDbShipment.setTypeOfTransport(pShipment.getTypeOfTransport());
			if (pShipment.getTypeOfPackages() != null)
				lDbShipment.setTypeOfPackages(pShipment.getTypeOfPackages());
			if (pShipment.getNumberOfPackages() != null)
				lDbShipment.setNumberOfPackages(pShipment.getNumberOfPackages());
			if (pShipment.getOnlineMediumName() != null)
				lDbShipment.setOnlineMediumName(pShipment.getOnlineMediumName());
			JSONObject lAdditionalDetailsJson;
			if (lDbShipment.getAdditionalDetails() != null) {
				String lAdditionalDetails = lDbShipment.getAdditionalDetails();
				lAdditionalDetailsJson = new JSONObject(lAdditionalDetails);
			} else {
				lAdditionalDetailsJson = new JSONObject();
			}
			lAdditionalDetailsJson.put("is_esign_done", "N");
			lAdditionalDetailsJson.put("declaration_type", pShipment.getDeclarationType());
			if (StringUtils.isNotBlank(pShipment.geteInvoiceData())) {
				lAdditionalDetailsJson.put("einvoice_data", new JSONObject(pShipment.geteInvoiceData()));
			}
			lDbShipment.setAdditionalDetails(lAdditionalDetailsJson.toString());
			lDbShipment.setIsCompositionScheme(pShipment.getIsCompositionScheme());
			lDbShipment.setIsNormalTaxPayer(pShipment.getIsNormalTaxPayer());
			lDbShipment.setIsUnregisteredSeller(pShipment.getIsUnregisteredSeller());
			lDbShipment.setWfAction("ShipmentEdit");
			lResponse = updateAndRoute(lDbShipment);
			lResponse.put("gemInvoiceNo", lDbShipment.getGemInvoiceNo());
			transactionManager.commit();
		} catch (Exception exception) {
			transactionManager.rollback();
			LOGGER.fatal("Exception in update shipment value :: ", exception);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Fail to update shipment");
			} catch (Exception exc) {
				LOGGER.fatal("Exception While parsing failure response in json object");
			}
		} finally {
			transactionManager.rollback();
		}
		return lResponse;
	}

	@Override
	public JSONObject checkPrcCracByShipment(String pShipmentDetails) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in checkPrcCracByShipment : pShipmentDetails : " + pShipmentDetails);

		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lValidatedJson = validateCheckPrcCracByShipmentJson(pShipmentDetails);
			if (JSONUtility.isSuccessResponse(lValidatedJson)) {
				JSONObject lRequestJson = lValidatedJson.getJSONObject("requestJson");
				String lContractNumber = lRequestJson.getString("contract_number");
				String lShipmentNumber = null;
				if (lRequestJson.has("shipment_number") && StringUtils.isNotBlank(lRequestJson.getString("shipment_number"))) {
					lShipmentNumber = lRequestJson.getString("shipment_number");
				}

				String lQuery = "";
				List<String> lQueryParmas = new ArrayList<>();
				if (StringUtils.isNotBlank(lShipmentNumber)) {
					lQueryParmas.add(lShipmentNumber);
					StringBuilder lShipmentNumberWiseQueryBuilder = new StringBuilder();
					lShipmentNumberWiseQueryBuilder.append("select s.wfStage, si.expected_delivery_date as expected_delivery_date,s.receivedDateTime,s.acceptanceDateTime ");
					lShipmentNumberWiseQueryBuilder.append("from shipment s ");
					lShipmentNumberWiseQueryBuilder.append("inner join shipmentitem si on s.shipment_number = si.shipment_number ");
					lShipmentNumberWiseQueryBuilder.append("where s.shipment_number = ? ");
					lShipmentNumberWiseQueryBuilder.append("limit 1");
					lQuery = lShipmentNumberWiseQueryBuilder.toString();
				} else {
					lQueryParmas.add(lContractNumber);
					StringBuilder lOrderNumberWiseQueryBuilder = new StringBuilder();
					lOrderNumberWiseQueryBuilder.append("select s.wfStage, min(si.expected_delivery_date) as expected_delivery_date,s.receivedDateTime,s.acceptanceDateTime ");
					lOrderNumberWiseQueryBuilder.append("from shipment s ");
					lOrderNumberWiseQueryBuilder.append("inner join shipmentitem si on s.shipment_number = si.shipment_number ");
					lOrderNumberWiseQueryBuilder.append("where s.contract_number = ?");
					lQuery = lOrderNumberWiseQueryBuilder.toString();
				}
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery, lQueryParmas);
				if (StringUtils.isNotEmpty(lDataList)) {
					HashMap<String, Object> lDataMap = lDataList.get(0);
					String lWfStage = lDataMap.get("wfStage").toString();
					String lExpectedDeliveryDate = lDataMap.get("expected_delivery_date").toString();
					String lPrcDate = lDataMap.get("receivedDateTime") != null ? lDataMap.get("receivedDateTime").toString() : "";
					String lCracDate = lDataMap.get("acceptanceDateTime") != null ? lDataMap.get("acceptanceDateTime").toString() : "";
					JSONObject lDataJson = new JSONObject();
					boolean isPrcDone = false;
					boolean isCracGenerated = false;
					if (lWfStage.equalsIgnoreCase(WorkflowConstants.GEMSHIPMENT_STAGE_SHIPMENTACCEPTED)
							|| lWfStage.equalsIgnoreCase(WorkflowConstants.GEMSHIPMENT_STAGE_SHIPMENTCOMPLETED)
							|| lWfStage.equalsIgnoreCase(WorkflowConstants.GEMSHIPMENT_STAGE_SHIPMENTPAID)) {
						isPrcDone = true;
						isCracGenerated = true;
					} else if (lWfStage.equalsIgnoreCase(WorkflowConstants.GEMSHIPMENT_STAGE_SHIPMENTRECEIVED)) {
						isPrcDone = true;
						isCracGenerated = false;
					}
					lDataJson.put("isPrcDone", isPrcDone);
					lDataJson.put("isCracGenerated", isCracGenerated);
					lDataJson.put("expectedDeliveryDate", lExpectedDeliveryDate);
					lDataJson.put("prcDate", lPrcDate);
					lDataJson.put("cracDate", lCracDate);
					JSONObject lMetaJson = new JSONObject();
					lMetaJson.put("request", lRequestJson);
					lResponse.put("data", lDataJson);
					lResponse.put("meta", lMetaJson);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				} else {
					JSONObject lMetaJson = new JSONObject();
					lMetaJson.put("request", lRequestJson);
					lResponse.put("meta", lMetaJson);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No Data found");
				}
			} else {
				lResponse = lValidatedJson;
				JSONObject lMetaJson = new JSONObject();
				JSONObject lRequestJson = new JSONObject(pShipmentDetails);
				lMetaJson.put("request", lRequestJson);
				lResponse.put("meta", lMetaJson);
			}
		} catch (Exception e) {
			try {
				LOGGER.fatal("Exception in checkPrcCracByShipment : ", e);
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException ex) {
				LOGGER.fatal("JSONException in checkPrcCracByShipment ", ex);
			}
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving checkPrcCracByShipment : lResponse : " + lResponse);

		return lResponse;
	}

	private JSONObject validateCheckPrcCracByShipmentJson(String pShipmentDetails) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in validateCheckPrcCracByShipmentJson : pShipmentDetails : " + pShipmentDetails);

		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lRequest = new JSONObject(pShipmentDetails);
			if (lRequest.has("contract_number") && StringUtils.isNotBlank(lRequest.getString("contract_number"))) {
				lResponse.put("requestJson", lRequest);
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid value for contract_number");
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in validateCheckPrcCracByShipmentJson : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException ex) {
				LOGGER.fatal("JSONException in validateCheckPrcCracByShipmentJson ", ex);
			}
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving validateCheckPrcCracByShipmentJson : lResponse : " + lResponse);

		return lResponse;
	}

	private int getSellerInvoiceCountForCurrentFinancialYear(String pOrganizationId, Date pInvoiceDate, String pInvoiceNumber)
			throws SystemException {
		int totalNoOfRecords = -1;
		try {
			Calendar lCalendar = Calendar.getInstance();
			lCalendar.setTime(pInvoiceDate);
			int lInoviceYear = lCalendar.get(Calendar.YEAR);
			String lInvoceDate = null;
			String lStartDate = null;
			if (lCalendar.get(Calendar.MONTH) <= 3) {
				lInvoceDate = lInoviceYear + "-03-31";
				lInvoceDate = lInvoceDate + " 23:59:59";
				lInoviceYear = lInoviceYear - 1;
				lStartDate = lInoviceYear + "-04-01";	
				lStartDate = lStartDate + " 00:00:00";
			} else {
				lStartDate = lInoviceYear + "-04-01";
				lStartDate = lStartDate + " 00:00:00";
				lInoviceYear = lInoviceYear + 1;
				lInvoceDate = lInoviceYear + "-03-31";
				lInvoceDate = lInvoceDate + " 23:59:59";
			}
			String lCountQuery = QueryHelper.getQueryByName("select_sellerinvoicecount_by_unique_for_finencial_year");
			List<String> lInputParamas = new ArrayList<>();
			lInputParamas.add(pOrganizationId);
			lInputParamas.add(pInvoiceNumber);
			lInputParamas.add(lStartDate);
			lInputParamas.add(lInvoceDate);
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lCountQuery, lInputParamas);
			if (StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null) {
				totalNoOfRecords = 1;
			}
		} catch (Exception e) {
			throw new SystemException("100", e);
		}

		return totalNoOfRecords;
	}

	@Override
	public Response getSellerTaxInvoice(String pShipmentNumber) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getSellerTaxInvoice : " + pShipmentNumber);
		}
		ResponseBuilder lResponse;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			String lShipmentNumber = AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(pShipmentNumber),
					ConfigReader.getProperty("FMT_SECRET_KEY"));
			String lInvoiceDocumentQuery = "select seller_invoice_document_path from shipment where shipment_number= ?";
			List<String> lInvoiceDocumentQueryParam = new ArrayList<>();
			lInvoiceDocumentQueryParam.add(lShipmentNumber);
			List<HashMap<String, Object>> lInvoiceDocumentDataList = lmDataAccessObject
					.fetchValues(lInvoiceDocumentQuery, lInvoiceDocumentQueryParam);
			if (StringUtils.isNotEmpty(lInvoiceDocumentDataList)) {
				HashMap<String, Object> lInvoiceDocumentData = lInvoiceDocumentDataList.get(0);
				if (lInvoiceDocumentData.get("seller_invoice_document_path") != null) {
					String lInvoiceRequestDocPath = lInvoiceDocumentData.get("seller_invoice_document_path").toString();
					if (StringUtils.isNotBlank(lInvoiceRequestDocPath)) {
						File lPdfFile = new File(lInvoiceRequestDocPath);
						boolean isFileExists = lPdfFile.exists();
						if (isFileExists) {
							lResponse = Response.ok((Object) lPdfFile);
							lResponse.header("Content-Disposition", "attachment; " + lPdfFile);
							return lResponse.build();
						}
					}
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getSellerTaxInvoice :: ", e);
			lResponse = Response.serverError();
			return lResponse.build();
		}
		lResponse = Response.status(404);
		return lResponse.build();
	}

	@Override
	public Response generateDispatchSlipPdf(String pShipmentNumber) {
		ResponseBuilder lResponse;
		if (StringUtils.isNotBlank(pShipmentNumber)) {
			try {
				String lEncodedString = EncryptionUtility.doBase64Decode(pShipmentNumber);
				String lShipmentNumber = AESUtility.doDecrypt(lEncodedString,
						ConfigReader.getProperty("FMT_SECRET_KEY"));
				Shipment lDBShipment = this.getShipmentByNumber(lShipmentNumber);
				String lDispatchSlipFilePath = ConfigReader.getProperty("DISPATCH_SLIP_FILE_PATH");
				String lPdfstorepath = ConfigReader.getProperty("NAS_DISPATCH_SLIP_FILE_PATH");
				String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
				Date lInvoiceDate = lDBShipment.getInvoiceDate();
				Calendar lCalendar = new GregorianCalendar();
				lCalendar.setTime(lInvoiceDate);
				String lYear = String.valueOf(lCalendar.get(Calendar.YEAR));
				String lNasDispatchSlipFilePath = basePath + lYear + lPdfstorepath;
				String lMonth = String.valueOf(lCalendar.get(Calendar.MONTH) + 1);
				String lDay = String.valueOf(lCalendar.get(Calendar.DAY_OF_MONTH));
				String lPdfFilePath = lDispatchSlipFilePath + lYear + File.separator + lMonth + File.separator + lDay
						+ File.separator + lShipmentNumber + ".pdf";
				File lPdfFile = new File(lPdfFilePath);
				boolean isFileExists = lPdfFile.exists();
				String lNasPdfFilePath = lNasDispatchSlipFilePath + lYear + File.separator + lMonth + File.separator
						+ lDay + File.separator + lShipmentNumber + ".pdf";
				File lNasPdfFile = new File(lNasPdfFilePath);
				boolean isNasFileExists = lNasPdfFile.exists();
				if (isFileExists && lPdfFile.length() != 0) {
					lResponse = Response.ok((Object) lPdfFile);
					lResponse.header("Content-Disposition", "attachment; " + lPdfFile);
				} else if (isNasFileExists && lNasPdfFile.length() != 0) {
					lResponse = Response.ok((Object) lNasPdfFile);
					lResponse.header("Content-Disposition", "attachment; " + lNasPdfFile);
				} else {
					IWorkflowEvent lWorkflowEvent = (IWorkflowEvent) ServiceUtil.getInstance()
							.getBean("GenerateDispatchSlip");
					lWorkflowEvent.execute(lDBShipment);
					lPdfFile = new File(lNasPdfFilePath);
					isFileExists = lPdfFile.exists();
					if (isFileExists) {
						lResponse = Response.ok((Object) lPdfFile);
						lResponse.header("Content-Disposition", "attachment; " + lPdfFile);
					} else {
						lResponse = Response.status(404);
					}
				}
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in generateDispatchSlipPdf : ", syex);
				lResponse = Response.serverError();
			} catch (Exception ex) {
				LOGGER.fatal("Exception in generateDispatchSlipPdf : ", ex);
				lResponse = Response.serverError();
			}
		} else {
			lResponse = Response.status(404);
		}
		return lResponse.build();
	}
	
	@Override
	public Response getSellerDeliveryProof(String pShipmentNumber) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getSellerDeliveryProof : " + pShipmentNumber);
		}
		ResponseBuilder lResponse;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			String lShipmentNumber = AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(pShipmentNumber),
					ConfigReader.getProperty("FMT_SECRET_KEY"));
			String lDeliveryProofQuery = "select delivery_proof_document_path from shipment where shipment_number= ?";
			List<String> lDeliveryProofQueryParam = new ArrayList<>();
			lDeliveryProofQueryParam.add(lShipmentNumber);
			List<HashMap<String, Object>> lDeliveryProofDataList = lmDataAccessObject.fetchValues(lDeliveryProofQuery,
					lDeliveryProofQueryParam);
			if (StringUtils.isNotEmpty(lDeliveryProofDataList)) {
				HashMap<String, Object> lDeliveryProofData = lDeliveryProofDataList.get(0);
				if (lDeliveryProofData.get("delivery_proof_document_path") != null) {
					String lDeliveryProofPath = lDeliveryProofData.get("delivery_proof_document_path").toString();
					if (StringUtils.isNotBlank(lDeliveryProofPath)) {
						File lPdfFile = new File(lDeliveryProofPath);
						boolean isFileExists = lPdfFile.exists();
						if (isFileExists) {
							lResponse = Response.ok((Object) lPdfFile);
							lResponse.header("Content-Disposition", "attachment; " + lPdfFile);
							return lResponse.build();
						}
					}
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getSellerDeliveryProof :: ", e);
			lResponse = Response.serverError();
			return lResponse.build();
		}
		lResponse = Response.status(404);
		return lResponse.build();
	}

	@SuppressWarnings("rawtypes")
	@Override
	public JSONObject updateSupplementaryInvoiceDetails(JSONObject pShipmentDetails)
			throws JSONException, SystemException {
		JSONArray shipmentItemDetails = pShipmentDetails.getJSONArray("shipmentItems");
		JSONObject lResponse = new JSONObject();
		List<String> inputParams;
		List<List> listInputParams = new ArrayList<>();
		JSONObject shipmentItemDetail;
		try {
			for (int i = 0; i < shipmentItemDetails.length(); i++) {
				inputParams = new ArrayList<>();
				shipmentItemDetail = shipmentItemDetails.getJSONObject(i);
				inputParams.add(shipmentItemDetail.optString("replacement_qty", "0"));
				inputParams.add(shipmentItemDetail.optString("rectification_qty", "0"));
				inputParams.add(shipmentItemDetail.optString("decline_reason", null));
				inputParams.add(shipmentItemDetail.getString("acknowledgement"));
				inputParams.add(shipmentItemDetail.getString("order_item_id"));
				inputParams.add(shipmentItemDetail.getString("shipment_number"));
				listInputParams.add(inputParams);
			}
			LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
			String query = QueryHelper.getQueryByName("update_shipment_item_quantity");
			int[] result = lMDataAccessObject.batchExecution(query, listInputParams);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Records updated Successfully");
			lResponse.put("no_of_records", result[0]);
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error while updating records. Please try Again");
			lResponse.put("error", e.getMessage());
		}
		return lResponse;
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	@Override
	public JSONObject serviceShipmentDispatch(Shipment pShipment) throws SystemException, JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in shipmentDispatch :: pShipment :: %s", pShipment);
		JSONObject lResponse = new JSONObject();
		IShipmentService shipmentService = new ShipmentServiceImpl();
		ServiceUtil lServiceUtil = ServiceUtil.getInstance();
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		SystemException systemException = new SystemException("500", "");
		TransactionManager lTransactionmanager = new TransactionManager();
		final File lFile = new File(pShipment.getSeller_invoice_document_path());
		if(!lFile.exists()) {
            LOGGER.fatal("ShipmentServiceImpl :: serviceShipmentDispatch:: File not present at :: Order_number() :: " +
                    pShipment.getOrder_number()+ " :: Seller_invoice_document_path :: " + pShipment.getSeller_invoice_document_path());
            lResponse.put("is_file_present", false);
            return lResponse;
        }
		try {
			lResponse.put("is_file_present", true);
			lTransactionmanager.begin();
			lConnection = lServiceUtil.getConnection();
			lmDataAccessObject.setConnection(lConnection);
			String lStrInsertShipment = QueryHelper.getQueryByName("insert_shipment_for_shipmentDispatch");
			String lStrInsertShipmentItem = QueryHelper.getQueryByName("insert_shipmentItem_for_shipmentDispatch");

			String selectParentShipmentForUpdate = QueryHelper.getQueryByName("select_shipment_forupdate");
			List<String> listParentShipmentForUpdate = new ArrayList<>();
			listParentShipmentForUpdate.add(pShipment.getParentShipmentNumber());
			lmDataAccessObject.fetchValues(selectParentShipmentForUpdate, listParentShipmentForUpdate);

			String selectOrderItemForUpdate = QueryHelper.getQueryByName("select_orderitem_forupdate");
			List<String> listOrderItemForUpdate = new ArrayList<>();
			listOrderItemForUpdate.add(pShipment.getOrder_number());
			lmDataAccessObject.fetchValues(selectOrderItemForUpdate, listOrderItemForUpdate);

			String selectShipmentItemForUpdate = QueryHelper.getQueryByName("select_shipmentitem_forupdate");
			List<String> listShipmentItemForUpdate = new ArrayList<>();
			listShipmentItemForUpdate.add(pShipment.getParentShipmentNumber());
			lmDataAccessObject.fetchValues(selectShipmentItemForUpdate, listShipmentItemForUpdate);

			String parentShipmentNumber = pShipment.getParentShipmentNumber();
			Shipment lDbParentShipment = shipmentService.getShipmentByNumber(parentShipmentNumber);
			if (pShipment.getPost_id() == null || pShipment.getPost_id().equalsIgnoreCase("")) {
				SystemException lSystemException = new SystemException("236", new Throwable());
				systemException.addException(lSystemException);
			}

			if (pShipment.getParentShipmentNumber() == null
					|| pShipment.getParentShipmentNumber().equalsIgnoreCase("")) {
				SystemException lSystemException = new SystemException("237", new Throwable());
				systemException.addException(lSystemException);
			}

			if (pShipment.getOrder_number() == null || pShipment.getOrder_number().equalsIgnoreCase("")) {
				SystemException lSystemException = new SystemException("238", new Throwable());
				systemException.addException(lSystemException);
			}

			if (pShipment.getSellerInvoiceNo() == null || pShipment.getSellerInvoiceNo().equalsIgnoreCase("")) {
				SystemException lSystemException = new SystemException("239", new Throwable());
				systemException.addException(lSystemException);
			} else if (pShipment.getSellerInvoiceNo().length() > 16) {
				SystemException lSystemException = new SystemException("1217", new Throwable());
				systemException.addException(lSystemException);
			} else if (!StringUtils.doValidateByRegex(pShipment.getSellerInvoiceNo(),
					WorkflowConstants.GEM_SELLER_INVOICE_REGEX)) {
				SystemException lSystemException = new SystemException("1217", new Throwable());
				systemException.addException(lSystemException);
			} else {
				Order lDbOrder = null;
				OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
				lDbOrder = orderServiceImpl.getOrder(pShipment.getOrder_number());
				int lInvoiceNoCount = this.getSellerInvoiceCountForCurrentFinancialYear(
						lDbOrder.getSeller().getOrganizationId(), pShipment.getInvoiceDate(),
						pShipment.getSellerInvoiceNo());
				if (lInvoiceNoCount > 0) {
					SystemException lSystemException = new SystemException("1217", new Throwable());
					systemException.addException(lSystemException);
				}
			}
			List<ShipmentItem> lItems = pShipment.getShipment_items();
			if (pShipment.getBillingStartDate() != null && pShipment.getBillingEndDate() != null) {
				List<String> lOrderItemsIds = lItems.stream().map(ShipmentItem::getOrder_item_id).collect(Collectors.toList());
				boolean isDuplicateInvoice = this.isDuplicateBillingCycle(pShipment.getOrder_number(),
						pShipment.getBillingStartDate(), pShipment.getBillingEndDate(),
						pShipment.getConsignee_arx_id(), lOrderItemsIds, lmDataAccessObject);
				if (isDuplicateInvoice) {
					SystemException lSystemException = new SystemException("1223", new Throwable());
					systemException.addException(lSystemException);
				}
			}
			if (pShipment.getInvoiceDate() == null) {
				SystemException systemExceptionStatus = new SystemException("240", new Throwable());
				systemException.addException(systemExceptionStatus);
			}

			if (pShipment.getAccountDetails() == null || pShipment.getAccountDetails().equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("253",
						"Invalid / Missing bank account field");
				systemException.addException(systemExceptionStatus);
			}
			
			for (ShipmentItem lItem : lItems) {
				if (lItem.getInvoiceType().getVariableName().equalsIgnoreCase("quantity_bound")) {
					JSONObject lQtyJsonObject = this.isMaxQuantityReached(pShipment.getOrder_number(),
							lItem.getServiceMaxQty(), lItem.getInvoicingQuantityParams().getCode(),
							lItem.getServiceSuppliedQty(), pShipment.getConsignee_arx_id(), lItem.getOrder_item_id());
					if (lQtyJsonObject != null && lQtyJsonObject.has("isMaxQuantityReached")
							&& lQtyJsonObject.getBoolean("isMaxQuantityReached")) {
						SystemException lSystemException = new SystemException("1237",
								lItem.getInvoicingQuantityParams().getDisplayName() + " can not be greater than "
										+ lQtyJsonObject.getString("remainingQty"));
						systemException.addException(lSystemException);
					}

				}

				if (lItem.getInvoiceType().getVariableName().equalsIgnoreCase("price_bound")) {
					JSONObject ltotalBaseCostJsonObject = this.fetchIsMaxBaseTotalCostReached(
							pShipment.getOrder_number(), lItem.getMaxTotalBaseCost().getValue(),
							lItem.getTotalBaseCost().getValue(), pShipment.getConsignee_arx_id(),
							lItem.getOrder_item_id());
					if (ltotalBaseCostJsonObject != null && ltotalBaseCostJsonObject.has("isMaxTotalBaseCostReached")
							&& ltotalBaseCostJsonObject.getBoolean("isMaxTotalBaseCostReached")) {
						String lServiceName = lItem.getTitle();
						String lFieldName = lItem.getOutputData().getDisplayName();
						SystemException lSystemException = new SystemException("1238",
								"For " + lServiceName + ", the amount entered in " + lFieldName
										+ " cannot be greater than "
										+ ltotalBaseCostJsonObject.getString("remainingTotalBaseCost"));
						systemException.addException(lSystemException);

					}
					if (lItem.getServiceAddOn().size() > 0) {
						JSONObject lAddOnPriceObj = this.isMaxAddOnPriceReached(pShipment.getOrder_number(),
								lItem.getServiceAddOn(), new JSONObject(lItem.getMaxAddonPrice()),
								pShipment.getConsignee_arx_id(), lItem.getOrder_item_id());
						if (lAddOnPriceObj != null && lAddOnPriceObj.has("isMaxAddOnPriceReached")
								&& lAddOnPriceObj.getBoolean("isMaxAddOnPriceReached")) {
							SystemException lSystemException = new SystemException("1239",
									lAddOnPriceObj.getString("display_name") + " can not be greater than "
											+ lAddOnPriceObj.getString("remainingAddOnTotal"));
							systemException.addException(lSystemException);
						}

					}
				}

			}
			
			if (systemException.getListException() != null) {
				JSONObject lExceptionResponse = new JSONObject();
				lExceptionResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lExceptionResponse.put("errorCodes", SystemException.getListException(systemException));
				lExceptionResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Incorrect / incomplete input provided");
				return lExceptionResponse;
			}

			List lShipment = new ArrayList();
			lShipment.add(pShipment.getPost_id());
			lShipment.add(lDbParentShipment.getConsignee_arx_id());
			lShipment.add(pShipment.getOrder_number());
			lShipment.add(pShipment.getParentShipmentNumber());
			lShipment.add(pShipment.getGemInvoiceNo());
			lShipment.add(pShipment.getSellerInvoiceNo());
			lShipment.add(pShipment.getInvoiceDate());
			lShipment.add(pShipment.getDispatchMode());
			lShipment.add(pShipment.getTracking_code());
			lShipment.add(pShipment.getReceivedDateTime());
			lShipment.add(pShipment.getTotal().getValue());//
			lShipment.add(pShipment.getTotal().getCurrency());//
			lShipment.add(pShipment.getInvoiceFileName());
			lShipment.add(pShipment.getShipped_at());
			lShipment.add("");
			lShipment.add("");
			lShipment.add(pShipment.getWfAction());
			lShipment.add("GEMShipment");
			lShipment.add(pShipment.getStageCaption());
			lShipment.add(pShipment.getStatusCaption());
			lShipment.add(pShipment.getTracking_url());
			lShipment.add(pShipment.getShipping_agent_code());
			lShipment.add(pShipment.getBillingAddress());
			lShipment.add(pShipment.getAccountDetails());

			pShipment.setCreateOn(new Date());
			pShipment.setLastUpdatedOn(new Date());

			lShipment.add(pShipment.getCreateOn());// createdOn
			lShipment.add(pShipment.getLastUpdatedOn()); // LastUpdated On
			lShipment.add(pShipment.getSeller_invoice_document_path());
			lShipment.add(pShipment.getSeller_shipment_invoice_doc_name());
			lShipment.add(pShipment.getVendorGstinStatus());
			lShipment.add(pShipment.getTredsSellerEligible());
			lShipment.add(pShipment.getTypeOfTransport());
			lShipment.add(pShipment.getTypeOfPackages());
			lShipment.add(pShipment.getNumberOfPackages());
			lShipment.add(pShipment.getOnlineMediumName());
			lShipment.add(pShipment.getInvoice_type());
			JSONObject lTotalBeforeDeduction = new JSONObject();
			lTotalBeforeDeduction.put("curruncy", pShipment.getTotalBeforeDeduction().getCurrency());
			lTotalBeforeDeduction.put("value", pShipment.getTotalBeforeDeduction().getValue());
			JSONObject lJsonObject = new JSONObject();
			lJsonObject.put("billing_start_date", StringUtils.getDateAsString(pShipment.getBillingStartDate()));
			lJsonObject.put("billing_end_date", StringUtils.getDateAsString(pShipment.getBillingEndDate()));
			lJsonObject.put("service_code", pShipment.getServiceCode());
			lJsonObject.put("service_invoice_support_document_path", pShipment.getServiceInvoiceSupportDocumentPath());
			lJsonObject.put("service_invoice_support_document_name", pShipment.getServiceInvoiceSupportDocumentName());
			lJsonObject.put("amount_before_deduction", lTotalBeforeDeduction);
			if (StringUtils.isNotBlank(pShipment.getPlaceOfSupplyState())) {
				String[] placeOfSupply = pShipment.getPlaceOfSupplyState().split(" / ");
				lJsonObject.put("place_of_supply_state", placeOfSupply[0]);
				lJsonObject.put("place_of_supply_state_code", placeOfSupply[1]);
			}
			if (StringUtils.isNotBlank(pShipment.getPlaceOfSupply()))
				lJsonObject.put("place_of_supply", pShipment.getPlaceOfSupply());
			if (StringUtils.isNotBlank(pShipment.getSupplyType()))
				lJsonObject.put("supply_type", pShipment.getSupplyType());
			if (StringUtils.isNotBlank(pShipment.getPos_Gstin()))
				lJsonObject.put("pos_gstin", pShipment.getPos_Gstin());
			if (StringUtils.isNotBlank(pShipment.getDeclarationType()))
				lJsonObject.put("declaration_type", pShipment.getDeclarationType());
			if (StringUtils.isNotBlank(pShipment.geteInvoiceData())) {
				JSONObject eInvoiceData = new JSONObject(pShipment.geteInvoiceData());
				lJsonObject.put("einvoice_data", eInvoiceData);
			}
			lJsonObject.put("is_esign_done", "N");
			lShipment.add(lJsonObject.toString());
			pShipment.setAdditionalDetails(lJsonObject.toString());

			int shipmentNumber = lmDataAccessObject.executeUpdateWithAutoGeneratedKeys(lStrInsertShipment, lShipment);
			if (shipmentNumber == 0) {
				throw new SystemException("911", "");
			}

			pShipment.setNumber(String.valueOf(shipmentNumber));
			// add GemInvoiceNo start
			String lGemInvoiceNumber = "GEM-" + String.valueOf(shipmentNumber);
			pShipment.setGemInvoiceNo(lGemInvoiceNumber);
			// add GemInvoiceNo end
			pShipment.setEncryptedShipmentNumber(EncryptionUtility.doBase64Encode(
					AESUtility.doEncrypt(String.valueOf(shipmentNumber), ConfigReader.getProperty("FMT_SECRET_KEY"))));

			List<List> lShipmentItems = new ArrayList<>();
			List lShipmentItem = null;
			//GEMFMT-1787 start
			OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
			Order lOrder = orderServiceImpl.getOrder(pShipment.getOrder_number());
			//GEMFMT-1787 ends
			
			for (int i = 0; i < pShipment.getShipment_items().size(); i++) {
				lShipmentItem = new ArrayList();
				lShipmentItem.add(pShipment.getShipment_items().get(i).getOrder_item_id());
				lShipmentItem.add(shipmentNumber);
				lShipmentItem.add(pShipment.getShipment_items().get(i).getHSNCode());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getCGST());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getB_sgst()
						.add(pShipment.getShipment_items().get(i).getB_igst())
						.add(pShipment.getShipment_items().get(i).getB_utgst()));
				lShipmentItem.add(pShipment.getShipment_items().get(i).getB_sgst());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getB_igst());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getB_utgst());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getTotalGST());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getCESS());
				if (pShipment.getShipment_items().get(i).getFreight() == null) {
					lShipmentItem.add(0.0);
					lShipmentItem.add("INR");
				} else {
					lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getValue());
					lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getCurrency());
				}
				lShipmentItem.add(pShipment.getShipment_items().get(i).getUnitPrice().getValue());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getUnitPrice().getCurrency());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getUnit());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getTotalPrice().getValue());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getTotalPrice().getCurrency());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getQuantity());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getDispatchedQty());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getReceivedQty());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getAcceptedQty());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getRejectedQty());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getRemarks());
				lShipmentItem.add(
						StringUtils.getDateAsString(pShipment.getShipment_items().get(i).getExpected_delivery_date()));
				lShipmentItem.add(pShipment.getShipment_items().get(i).getOffering_type());

				if (pShipment.getShipment_items().get(i).isFrieght_intensive()) {
					lShipmentItem.add("Y");
				} else {
					lShipmentItem.add("N");
				}

				BigDecimal itemfreightGST = pShipment.getShipment_items().get(i).getFreight().getCGST()
						.add(pShipment.getShipment_items().get(i).getFreight().getSGST_UGST_IGST());
				BigDecimal itemFreightTotalTax = itemfreightGST
						.add(pShipment.getShipment_items().get(i).getFreight().getCESS());
				BigDecimal itemFreightTotalValue = itemFreightTotalTax
						.add(pShipment.getShipment_items().get(i).getFreight().getValue());

				lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getCGST());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getSGST()
						.add(pShipment.getShipment_items().get(i).getFreight().getIGST())
						.add(pShipment.getShipment_items().get(i).getFreight().getUTGST()));
				lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getSGST());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getIGST());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getUTGST());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getCESS());
				lShipmentItem.add(itemfreightGST);
				lShipmentItem.add(itemFreightTotalValue);
				lShipmentItem.add(null);
				JSONObject lJsonObject1 = new JSONObject(pShipment.getShipment_items().get(i).getAdditionalDetails());
				JSONObject lJsonTotalBaseCost = new JSONObject();
				lJsonTotalBaseCost.put("value", pShipment.getShipment_items().get(i).getTotalBaseCost().getValue());
				lJsonTotalBaseCost.put("currency",
						pShipment.getShipment_items().get(i).getTotalBaseCost().getCurrency());
				lJsonObject1.put("total_base_cost", lJsonTotalBaseCost);
				JSONObject lJsonServiceNonDeliveryDeduction = new JSONObject();
				lJsonServiceNonDeliveryDeduction.put("value",
						pShipment.getShipment_items().get(i).getCracDeduction().getValue());
				lJsonServiceNonDeliveryDeduction.put("currency",
						pShipment.getShipment_items().get(i).getCracDeduction().getCurrency());
				lJsonObject1.put("service_non_delivery_deduction", lJsonServiceNonDeliveryDeduction);
				JSONObject lOutputDataJsonObject = new JSONObject();
				lOutputDataJsonObject.put("displayName",
						pShipment.getShipment_items().get(i).getOutputData().getDisplayName());
				lOutputDataJsonObject.put("variableName",
						pShipment.getShipment_items().get(i).getOutputData().getVariableName());
				lJsonObject1.put("outputData", lOutputDataJsonObject);
				JSONArray lQuantityParamsJsonArray = new JSONArray();
				if (pShipment.getShipment_items().get(i).getInvoicingQuantityParams() != null) {
					JSONObject lQuantityParamsJsonObject = new JSONObject();
					lQuantityParamsJsonObject.put("displayName",
							pShipment.getShipment_items().get(i).getInvoicingQuantityParams().getDisplayName());
					lQuantityParamsJsonObject.put("variableName",
							pShipment.getShipment_items().get(i).getInvoicingQuantityParams().getVariableName());
					lQuantityParamsJsonObject.put("code",
							pShipment.getShipment_items().get(i).getInvoicingQuantityParams().getCode());
					lQuantityParamsJsonObject.put("value",
							pShipment.getShipment_items().get(i).getServiceSuppliedQty());
					lQuantityParamsJsonArray.put(lQuantityParamsJsonObject);
					lJsonObject1.put("invoicing_quantity_params", lQuantityParamsJsonArray);
				}
				JSONObject addOnJson = new JSONObject();
				if (!pShipment.getShipment_items().get(i).getServiceAddOn().isEmpty()) {
					for (int j = 0; j < pShipment.getShipment_items().get(i).getServiceAddOn().size(); j++) {
						JSONObject addOnJson1 = new JSONObject();
						addOnJson1.put("value",
								pShipment.getShipment_items().get(i).getServiceAddOn().get(j).getValue());
						addOnJson1.put("currency",
								pShipment.getShipment_items().get(i).getServiceAddOn().get(j).getCurrency());
						addOnJson.put(pShipment.getShipment_items().get(i).getServiceAddOn().get(j).getCode(),
								addOnJson1);
					}
					lJsonObject1.put("addOns", addOnJson);
				}
				JSONObject lInvoiceTypeJson = new JSONObject();
				lInvoiceTypeJson.put("display_name",
						pShipment.getShipment_items().get(i).getInvoiceType().getDisplayName());
				lInvoiceTypeJson.put("val", pShipment.getShipment_items().get(i).getInvoiceType().getVariableName());
				lJsonObject1.put("invoice_type", lInvoiceTypeJson);
				lShipmentItem.add(lJsonObject1.toString());
				//GEMFMT-1787
				lShipmentItem.add(this.getUberDetails(pShipment.getShipment_items().get(i), lOrder.isUberInvoice()));
				pShipment.getShipment_items().get(i).setAdditionalDetails(lJsonObject1.toString());
				lShipmentItems.add(lShipmentItem);
			}

			int[] updateShipmentItem = lmDataAccessObject.batchExecution(lStrInsertShipmentItem, lShipmentItems);
			for (int k : updateShipmentItem) {
				if (k == 0) {
					throw new SystemException("912", "");
				}
			}
			pShipment.setProject("GEMShipment");
			pShipment.setWfStage("");
			pShipment.setWfStatus("");

			lResponse = updateAndRoute(pShipment);
			lResponse.put("gemInvoiceNo", lGemInvoiceNumber);
			lTransactionmanager.commit();

		} catch (SQLException e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Unable to generate invoice");
			LOGGER.fatal("Exception in service shipment dispatch ::", e);
		} catch (Exception e) {

			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Unable to generate Invoice");
			LOGGER.fatal("Exception in service shipment dispatch :: ", e);
		} finally {
			try {
				lTransactionmanager.rollback();
			} catch (Exception e) {
				LOGGER.fatal("Unable to rollback connection in finally block of service shipment dispatch", e);
			}
			if (lConnection != null) {
				try {
					lConnection.close();
					lmDataAccessObject.setConnection(null);
					lConnection = null;
				} catch (SQLException e) {
					LOGGER.fatal("Unable to close connection :: %s", e.getMessage());
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving serviceShipmentDispatch :: lResponse :: %s", lResponse);
		return lResponse;
	}

	@SuppressWarnings({ "static-access", "rawtypes", "resource" })
	@Override
	public JSONObject generateServiceShipmentPreview(Shipment pShipment) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in generateServiceShipmentPreview with shipment number :: %s", pShipment);
		JSONObject lResponse = new JSONObject();
		FileReader reader = null;
		BufferedReader br = null;
		try {
			final File lFile = new File(pShipment.getSeller_invoice_document_path());
			if(!lFile.exists()) {
                LOGGER.fatal("ShipmentServiceImpl :: generateServiceShipmentPreview:: File not present at :: Order_number() :: " +
                        pShipment.getOrder_number()+ " :: Seller_invoice_document_path :: " + pShipment.getSeller_invoice_document_path());
                lResponse.put("is_file_present", false);
                return lResponse;
            }
			lResponse.put("is_file_present", true);
			OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
			Order lDbOrder = orderServiceImpl.getOrder(pShipment.getOrder_number());
			String templatePath = ConfigReader.getProperty("SERVICE_INVOICE_TEMPLATE_PATH");
			File invoiceTemplateFile = new File(templatePath);
			String tempString = "";
			StringBuilder sb = new StringBuilder();
			 reader = new FileReader(invoiceTemplateFile);
			 br = new BufferedReader(reader);
			while ((tempString = br.readLine()) != null) {
				sb.append(tempString);
			}
			pShipment.setGemInvoiceNo("-");
			pShipment.setCreateOn(new Date());
			Map lMap = GenerateInvoice.getJSONForServiceTemplate(pShipment, lDbOrder);
			String finalString = sb.toString()
					.replace("<img alt='GEM Logo' src=${invoiceTemplate.gemImageLogoPath}/>", "")
					.replace("<span><a href='${invoiceTemplate.sellerTaxInvoiceUrl}'>Click here to download service provider invoice</a></span><br/><br/><br/>","")
					.replace("<img src=${invoiceTemplate.akamLogoPath} alt='Azadi Ka Amrit Mahotsav'>", "");
			String lInvoiceHtml = GenerateInvoice.applyTemplate(finalString, lMap);
			byte[] contentInByte = lInvoiceHtml.getBytes("UTF8");
			lInvoiceHtml = new String(new com.sun.jersey.core.util.Base64().encode(contentInByte));
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put("invoice_html", lInvoiceHtml);
		} catch (Exception e) {
			LOGGER.fatal("Exception while getting the invoice html content", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Fail to get html");

			} catch (Exception exc) {
				LOGGER.fatal("fail to response in json", exc);
			}
		}finally {
			try {
				if (reader != null) {
					reader.close();
				}
				if (br != null) {
					br.close();
				}
			} catch (Exception e) {
				LOGGER.fatal("Exception in generateServiceShipmentPreview with shipment number :: ", e);
			}
		}
		return lResponse;
	}

	@Override
	public JSONObject getTotalForFulfilment(JSONObject pInput) throws SystemException, JSONException {
		JSONObject lJsonObject = new JSONObject();
		try {
			String lGetTotalURL = ConfigReader.getProperty("GET_TOTAL_FOR_FULFILMENT_URL");
			JSONObject quantityJson = new JSONObject();
			quantityJson.put("values", pInput.get("quantity"));

			JSONObject quantityParam = new JSONObject();
			quantityParam.put("quantity", quantityJson);

			JSONObject quantityParamJson = new JSONObject();
			quantityParamJson.put("quantity_params", quantityParam);
			if (StringUtils.isNotBlank(pInput.optString("est_param_code"))) {
				JSONObject estParamJsonValues = new JSONObject();
				estParamJsonValues.put("values", pInput.get("est_param_value"));
				JSONObject estParam = new JSONObject();
				estParam.put(pInput.getString("est_param_code"), estParamJsonValues);
				quantityParamJson.put("est_params", estParam);
			}
			JSONObject consineeIdJson = new JSONObject();
			consineeIdJson.put(pInput.getString("consigneeId"), quantityParamJson);

			JSONObject itemIdJson = new JSONObject();
			itemIdJson.put("contract_period", pInput.get("contract_period"));
			itemIdJson.put("consignees", consineeIdJson);

			JSONObject itemIdJson1 = new JSONObject();
			itemIdJson1.put(pInput.getString("order_item_id"), itemIdJson);

			JSONObject lSheetJson = new JSONObject();
			lSheetJson.put("sheet", itemIdJson1);

			if (LOGGER.isDebugEnabled())
				LOGGER.debug("lSheetJson : " + lSheetJson.toString());

			String lTotalData = WebServiceUtil.getResponse(lGetTotalURL, lSheetJson.toString(), "application/json",
					WorkflowConstants.REQUEST_TYPE_POST);
			if (!lTotalData.equals("")) {
				LOGGER.debug("lTotalData : " + lTotalData);
				JSONObject lTotalDataJson = new JSONObject(lTotalData);
				if (lTotalDataJson.has("result")) {
					lJsonObject = lTotalDataJson.getJSONObject("result")
							.getJSONObject(pInput.getString("order_item_id"))
							.getJSONObject(pInput.getString("consigneeId"));
				}
			}
		} catch (Exception ex) {
			LOGGER.fatal("Exception in getTotalForFulfilment ", ex);
		}
		return lJsonObject;
	}

	@Override
	public Response getSellerSupportingDoc(String pShipmentNumber) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getSellerSupportingDoc : " + pShipmentNumber);
		}
		ResponseBuilder lResponse;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			String lShipmentNumber = AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(pShipmentNumber),
					ConfigReader.getProperty("FMT_SECRET_KEY"));
			String lInvoiceDocumentQuery = QueryHelper.getQueryByName("select_additional_details_by_shipment_number");
			List<String> lInvoiceDocumentQueryParam = new ArrayList<>();
			lInvoiceDocumentQueryParam.add(lShipmentNumber);
			List<HashMap<String, Object>> lInvoiceDocumentDataList = lmDataAccessObject
					.fetchValues(lInvoiceDocumentQuery, lInvoiceDocumentQueryParam);
			if (StringUtils.isNotEmpty(lInvoiceDocumentDataList)) {
				HashMap<String, Object> lInvoiceDocumentData = lInvoiceDocumentDataList.get(0);
				if (lInvoiceDocumentData.get("additional_details") != null) {
					String lInvoiceRequestDocPath = "";
					JSONObject lServiceExtraParamJson = new JSONObject(
							lInvoiceDocumentData.get("additional_details").toString());
					if (lServiceExtraParamJson.has("service_invoice_support_document_path"))
						lInvoiceRequestDocPath = lServiceExtraParamJson
								.getString("service_invoice_support_document_path");
					if (StringUtils.isNotBlank(lInvoiceRequestDocPath)) {
						File lPdfFile = new File(lInvoiceRequestDocPath);
						boolean isFileExists = lPdfFile.exists();
						if (isFileExists) {
							lResponse = Response.ok((Object) lPdfFile);
							lResponse.header("Content-Disposition", "attachment; " + lPdfFile);
							return lResponse.build();
						}
					}
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getSellerSupportingDoc :: ", e);
			lResponse = Response.serverError();
			return lResponse.build();
		}
		lResponse =	Response.status(404);
		return lResponse.build();
	}

	@Override
	public JSONObject serviceShipmentAccepted(JSONObject pInputJson) throws SystemException, JSONException {
		JSONObject lResponse = new JSONObject();
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in serviceShipmentAccepted :: pInputJson :: " + pInputJson);
		}
		ServiceUtil lServiceUtil = ServiceUtil.getInstance();
		Connection lConnection = null;
		TransactionManager lTransactionmanager = new TransactionManager();
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			SystemException systemExceptionObj = new SystemException("500", "");
			if (pInputJson.has("number")) {
				Shipment lDBShipment = this.getShipmentByNumber(pInputJson.getString("number"));
				if (lDBShipment == null) {
					systemExceptionObj.addException(new SystemException("221", "Invalid Shipment Number"));
				} else if (lDBShipment != null && StringUtils.isNotBlank(lDBShipment.getMkp_shipment_id())) {
					systemExceptionObj
							.addException(new SystemException("1219", "CRAC for this shipment is already exists."));
				}
			}
			if (!pInputJson.has("number") || pInputJson.getString("number").equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("225",
						"Invalid Shipment Number n Service Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (!pInputJson.has("mkp_shipment_id") || pInputJson.getString("mkp_shipment_id").equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("220",
						"Invalid mkp shipment id in Service Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (!pInputJson.has("consignee_post_id")
					|| pInputJson.getString("consignee_post_id").equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("224",
						"Invalid consignee post id in Service Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (!pInputJson.has("invoice") || (pInputJson.has("invoice")
					&& !pInputJson.getJSONObject("invoice").has("total_after_deduction"))) {
				SystemException systemExceptionStatus = new SystemException("224",
						"Invalid invoice/total_after_deduction in Service Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (pInputJson.has("items")) {
				for (int i = 0; i < pInputJson.getJSONArray("items").length(); i++) {
					if (!pInputJson.getJSONArray("items").getJSONObject(i).has("order_item_id")
							|| pInputJson.getJSONArray("items").getJSONObject(i).get("order_item_id").equals("")) {
						SystemException systemExceptionStatus = new SystemException("227",
								"Invalid order_item_id in items in service shipment Acceptance");
						systemExceptionObj.addException(systemExceptionStatus);
					}
				}
			} else {
				SystemException systemExceptionStatus = new SystemException("229",
						"Invalid shipment Item in service shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (systemExceptionObj.getListException() != null) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put("errorCodes", SystemException.getListException(systemExceptionObj));
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Incorrect / incomplete input provided");
			} else {
				String lShipmentNumber = pInputJson.getString("number");
				lTransactionmanager.begin();
				lConnection = lServiceUtil.getConnection();
				lmDataAccessObject.setConnection(lConnection);

				String selectParentShipmentForUpdate = QueryHelper.getQueryByName("select_shipment_forupdate");
				List<String> listParentShipmentForUpdate = new ArrayList<>();
				listParentShipmentForUpdate.add(lShipmentNumber);
				lmDataAccessObject.fetchValues(selectParentShipmentForUpdate, listParentShipmentForUpdate);

				String selectShipmentItemForUpdate = QueryHelper.getQueryByName("select_shipmentitem_forupdate");
				List<String> listShipmentItemForUpdate = new ArrayList<>();
				listShipmentItemForUpdate.add(lShipmentNumber);
				lmDataAccessObject.fetchValues(selectShipmentItemForUpdate, listShipmentItemForUpdate);

				Shipment lDBShipment = getShipmentByNumber(lShipmentNumber);
				lDBShipment.setMkp_shipment_id(pInputJson.getString("mkp_shipment_id"));
				lDBShipment.setServiceAcceptedData(pInputJson.toString());

				JSONArray lShipmentJsonArray = pInputJson.getJSONArray("items");
				List<ShipmentItem> lDBShipmentItems = lDBShipment.getShipment_items();
				for (int i = 0; i < lShipmentJsonArray.length(); i++) {
					JSONObject pShipmentItem = lShipmentJsonArray.getJSONObject(i);
					for (int j = 0; j < lDBShipmentItems.size(); j++) {
						ShipmentItem lDBShipmentItem = lDBShipmentItems.get(j);
						if (pShipmentItem != null && pShipmentItem.getString("order_item_id")
								.equals(lDBShipmentItem.getOrder_item_id())) {
							lDBShipmentItem.setServiceAcceptedData(pShipmentItem.toString());
							break;
						}
					}
				}
				lDBShipment.setWfAction("ShipmentAccepted");
				lResponse = updateAndRoute(lDBShipment);
				lTransactionmanager.commit();
			}
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("Exception in serviceShipmentAccepted | CRAC Call :: ", e);
		} finally {
			try {
				lTransactionmanager.rollback();
			} catch (Exception e) {
				LOGGER.fatal("Failed to rollback transaction in Service shipment accepted", e);
			}
			if (lConnection != null) {
				try {
					lConnection.close();
					lmDataAccessObject.setConnection(null);
					lConnection = null;
				} catch (SQLException e) {
					LOGGER.fatal("Unable to close connection " + e.getMessage());
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving serviceShipmentAccepted :: lResponse :: " + lResponse);
		}
		return lResponse;
	}

	private boolean isDuplicateBillingCycle(String pContractNumber, Date pBillingStartDate, Date pBillingEndDate,
			String pConsigneeArxId, List<String> pServiceItemIds, LMDataAccessObject lmDataAccessObject)
			throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in isDuplicateBillingCycle : pContractNumber : %s",
				pContractNumber);
		boolean isDuplicateBillingCycle = false;
		try {
			StringBuilder lDuplicateBilling = new StringBuilder();
			lDuplicateBilling.append(
					QueryHelper.getQueryByName("select_additional_details_by_contract_number_by_order_item_id"));
			lDuplicateBilling.append(LMDataAccessObject.getQueryPlaceHolder(pServiceItemIds.size())).append(")");
			List<String> lInputParamas = new ArrayList<>();
			lInputParamas.add(pContractNumber);
			lInputParamas.add(pConsigneeArxId);
			lInputParamas.addAll(pServiceItemIds);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lDuplicateBilling.toString(),
					lInputParamas);
			if (StringUtils.isNotEmpty(lDataList)) {
				String lShipmentAcceptedDataQuery = QueryHelper
						.getQueryByName("select_service_accepted_data_by_shipment_number");
				String lServiceExtraParam = null;
				for (int i = 0; i < lDataList.size(); i++) {
					lServiceExtraParam = lDataList.get(i).get("additional_details") == null ? ""
							: lDataList.get(i).get("additional_details").toString();
					if (StringUtils.isNotBlank(lServiceExtraParam)) {
						Shipment lShipment = (Shipment) StringUtils.convertJsonToEntity(lServiceExtraParam,
								Shipment.class);
						if (pBillingStartDate.compareTo(lShipment.getBillingStartDate()) == 0
								&& pBillingEndDate.compareTo(lShipment.getBillingEndDate()) == 0) {

							String lShipmentNumber = lDataList.get(i).get("shipment_number").toString();
							List<String> lshipmentAccptedInputParam = new ArrayList<>();
							lshipmentAccptedInputParam.add(lShipmentNumber);
							List<HashMap<String, Object>> lShipmentAcceptedData = lmDataAccessObject
									.fetchValues(lShipmentAcceptedDataQuery, lshipmentAccptedInputParam);
							if (StringUtils.isNotEmpty(lShipmentAcceptedData)) {
								if (lShipmentAcceptedData.get(0).get("service_accepted_data") != null) {
									JSONObject lServiceShipmentAccepted = new JSONObject(
											lShipmentAcceptedData.get(0).get("service_accepted_data").toString());
									if (lServiceShipmentAccepted.has("is_rejected"))
										isDuplicateBillingCycle = false;
									else {
										isDuplicateBillingCycle = true;
										break;
									}
								} else {
									isDuplicateBillingCycle = true;
									break;
								}
							} else {
								isDuplicateBillingCycle = true;
								break;
							}
						} else if (pBillingStartDate.compareTo(lShipment.getBillingStartDate()) < 0
								&& pBillingEndDate.compareTo(lShipment.getBillingStartDate()) < 0) {
							isDuplicateBillingCycle = false;
						} else if (pBillingStartDate.compareTo(lShipment.getBillingEndDate()) > 0) {
							isDuplicateBillingCycle = false;
						} else {
							isDuplicateBillingCycle = true;
							break;
						}
					}
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Excpetion in isDuplicateBillingCycle : ", e);
			throw new SystemException("100", e);
		}
		return isDuplicateBillingCycle;
	}

	@Override
	public JSONObject serviceShipmentRejected(JSONObject pInputJson) throws SystemException, JSONException {
		JSONObject lResponse = new JSONObject();
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in serviceShipmentRejected :: pInputJson :: " + pInputJson);
		}
		ServiceUtil lServiceUtil = ServiceUtil.getInstance();
		Connection lConnection = null;
		TransactionManager lTransactionmanager = new TransactionManager();
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			SystemException systemExceptionObj = new SystemException("500", "");
			if (pInputJson.has("number")) {
				Shipment lDBShipment = this.getShipmentByNumber(pInputJson.getString("number"));
				if (lDBShipment == null) {
					systemExceptionObj.addException(new SystemException("221", "Invalid Shipment Number"));
				} else if (lDBShipment != null && StringUtils.isNotBlank(lDBShipment.getMkp_shipment_id())
						&& WorkflowConstants.SERVICE_STATUS_REJECTED.equalsIgnoreCase(lDBShipment.getInvoiceStatus())) {
					systemExceptionObj
					.addException(new SystemException("1241", "Service Invoice already rejected successfully"));
				} else if (lDBShipment != null && StringUtils.isNotBlank(lDBShipment.getMkp_shipment_id())) {
					systemExceptionObj
							.addException(new SystemException("1219", "CRAC for this shipment is already exists."));
				}
			}
			if (!pInputJson.has("number") || pInputJson.getString("number").equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("225",
						"Invalid Shipment Number in Service Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (!pInputJson.has("mkp_shipment_id") || pInputJson.getString("mkp_shipment_id").equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("220",
						"Invalid mkp shipment id in Service Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (!pInputJson.has("consignee_post_id")
					|| pInputJson.getString("consignee_post_id").equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("224",
						"Invalid consignee post id in Service Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (!pInputJson.has("rejected_reason") || pInputJson.getString("rejected_reason").equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("1235",
						"Invalid rejection reason in Service Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (!pInputJson.has("is_rejected") || pInputJson.getString("is_rejected").equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("1236",
						"Invalid rejected flag in Service Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (systemExceptionObj.getListException() != null) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put("errorCodes", SystemException.getListException(systemExceptionObj));
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Incorrect / incomplete input provided");
			} else {
				String lShipmentNumber = pInputJson.getString("number");
				lTransactionmanager.begin();
				lConnection = lServiceUtil.getConnection();
				lmDataAccessObject.setConnection(lConnection);

				String selectParentShipmentForUpdate = QueryHelper.getQueryByName("select_shipment_forupdate");
				List<String> listParentShipmentForUpdate = new ArrayList<>();
				listParentShipmentForUpdate.add(lShipmentNumber);
				lmDataAccessObject.fetchValues(selectParentShipmentForUpdate, listParentShipmentForUpdate);

				Shipment lDBShipment = getShipmentByNumber(lShipmentNumber);
				lDBShipment.setMkp_shipment_id(pInputJson.getString("mkp_shipment_id"));
				lDBShipment.setServiceAcceptedData(pInputJson.toString());

				lDBShipment.setWfAction("ShipmentAccepted");
				lResponse = updateAndRoute(lDBShipment);
				lTransactionmanager.commit();
			}
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("Exception in serviceShipmentRejected | CRAC Call :: ", e);
		} finally {
			try {
				lTransactionmanager.rollback();
			} catch (Exception e) {
				LOGGER.fatal("Failed to rollback transaction in serviceShipmentRejected", e);
			}
			if (lConnection != null) {
				try {
					lConnection.close();
					lmDataAccessObject.setConnection(null);
					lConnection = null;
				} catch (SQLException e) {
					LOGGER.fatal("Unable to close connection ", e.getMessage());
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving serviceShipmentRejected :: lResponse :: " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject getInvoiceEntity(String pArxUserId) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getInvoiceEntity : pArxUserId : " + pArxUserId);
		}
		JSONObject lResponse = new JSONObject();
		boolean isFailure = false;
		boolean isGstinVerified = true;
		String lFailureString = "";
		try {
			if (StringUtils.isNotBlank(pArxUserId)) {
				JSONObject lInputJson = new JSONObject(pArxUserId);
				JSONObject lArxResponseJSON = ArxUtility.getUserDetailsByArxUserId(lInputJson.getString("arx_user_id"));
				if (JSONUtility.isSuccessResponse(lArxResponseJSON)) {
					JSONObject lArxJSON = lArxResponseJSON.optJSONObject("arx_data");
					if (lArxJSON != null) {
						JSONArray lJsonEntityDetailsArray = lArxJSON.optJSONArray("entityDetails");
						if (lJsonEntityDetailsArray != null) {
							for (int i = 0; i < lJsonEntityDetailsArray.length(); i++) {
								JSONObject lEntityJson = lJsonEntityDetailsArray.optJSONObject(i);
								if (lEntityJson != null && StringUtils.isNotBlank(lEntityJson.optString("parentId"))
										&& lEntityJson.getString("parentId")
												.equalsIgnoreCase(WorkflowConstants.SELLER_PARENT_ID)) {
									if (lEntityJson.has("entityEnv")) {
										JSONObject entityEnv = lEntityJson.getJSONObject("entityEnv");
										JSONObject lEInvoiceData = this
												.getEInvoiceData(lEntityJson.getString("entity"));
										if (lEInvoiceData.length() != 0) {
											lResponse.put("einvoiceData", lEInvoiceData);
											String lCategoryExcluded = lEInvoiceData.getString("category_excluded");
											boolean lSelfDeclaration = lEInvoiceData.getBoolean("self_declaration");
											BigDecimal lTurnOverAmount = new BigDecimal(
													lEInvoiceData.getString("turnover")).setScale(2,
															BigDecimal.ROUND_HALF_EVEN);
											BigDecimal leInvoiceTurnOverAmountLimit = new BigDecimal(
													ConfigReader.getProperty("eInvoiceTurnOverAmountLimit")).setScale(2,
															BigDecimal.ROUND_HALF_EVEN);
											lResponse.put("turnoverAmount", lTurnOverAmount);
											if (!lSelfDeclaration) {
												isFailure = true;
												lFailureString = "Self Declaration is false!!";
												break;
											} else {
												if (lCategoryExcluded.equalsIgnoreCase("no")) {
													if (lTurnOverAmount.compareTo(leInvoiceTurnOverAmountLimit) >= 0) {
														lResponse.put("showEInvoiceUpload", true);
														lResponse.put("declarationType", "1");
													} else {
														lResponse.put("showEInvoiceUpload", false);
														lResponse.put("declarationType", "3");
													}
												} else if (lCategoryExcluded.equalsIgnoreCase("yes")) {
													if (lTurnOverAmount.compareTo(leInvoiceTurnOverAmountLimit) >= 0) {
														//GEMOMSUP-5110
														lResponse.put("showEInvoiceUpload", false);
														lResponse.put("declarationType", "2");
													} else {
														lResponse.put("showEInvoiceUpload", false);
														lResponse.put("declarationType", "4");
													}
												} else {
													isFailure = true;
													lFailureString = "Invalid category excluded value!!";
													break;
												}

											}

										} else {
											isFailure = true;
											lFailureString = "eInvoice Data not Found!!";
											break;
										}
										if (entityEnv.has("COMPANY_DETAIL")) {
											JSONObject companyDetails = new JSONObject(
													entityEnv.optString("COMPANY_DETAIL", "{}"));
											if (companyDetails.has("companyAddress")) {
												JSONArray lCompanyAddresses = companyDetails
														.getJSONArray("companyAddress");
												for (int j = 0; j < lCompanyAddresses.length(); j++) {
													JSONObject lJsonCompanyAddress = lCompanyAddresses.optJSONObject(j);
													if (lJsonCompanyAddress != null) {
														if (lJsonCompanyAddress.optString("typeOfAddress") == null
																|| (lJsonCompanyAddress.getString("typeOfAddress")
																		.equalsIgnoreCase(
																				WorkflowConstants.TYPE_OF_SELLER_ADDRESS_REGISTERED)
																		&& !lJsonCompanyAddress.optString("status", "")
																				.equals("active"))) {
															if (!isFailure) {
																isFailure = true;
																lFailureString = "No Registered address found";
															}
														} else if (lJsonCompanyAddress
																.optString("typeOfAddress") != null
																&& lJsonCompanyAddress.getString("typeOfAddress")
																		.equalsIgnoreCase(
																				WorkflowConstants.TYPE_OF_SELLER_ADDRESS_REGISTERED)
																&& lJsonCompanyAddress.optString("status", "")
																		.equals("active")) {
															JSONObject lGstindata = new JSONObject(
																	lJsonCompanyAddress.optString("gstin_data", "{}"));
															if (lGstindata.has("registered")) {
																isFailure = false;
																if (lGstindata.optString("registered", "").trim()
																		.equals("yes")
																		&& lGstindata.optString("registered_as", "")
																				.trim().equals("composition_scheme")) {
																	if (lJsonCompanyAddress
																			.optBoolean("is_gstin_verified", false)) {
																		lResponse.put("isCompositionScheme", true);
																		lResponse.put("isNormalTaxPayer", false);
																		lResponse.put("isUnregisteredSeller", false);
																	} else {
																		isGstinVerified = false;
																		lFailureString = "GSTIN not verified";
																	}
																}
																if (lGstindata.optString("registered", "").trim()
																		.equals("yes")
																		&& lGstindata.optString("registered_as").trim()
																				.equals("normal_tax_payer")) {
																	if (lJsonCompanyAddress
																			.optBoolean("is_gstin_verified", false)) {
																		lResponse.put("isCompositionScheme", false);
																		lResponse.put("isUnregisteredSeller", false);
																		lResponse.put("isNormalTaxPayer", true);
																	} else {
																		isGstinVerified = false;
																		lFailureString = "GSTIN not verified";
																	}
																}
																if (lGstindata.optString("registered", "").trim()
																		.equals("no")) {
																	lResponse.put("isCompositionScheme", false);
																	lResponse.put("isUnregisteredSeller", true);
																	lResponse.put("isNormalTaxPayer", false);
																}
															} else {
																isFailure = true;
																lFailureString = "GSTIN data not found";
															}
															break;
														}
													}
												}
											} else {
												isFailure = true;
												lFailureString = "Company address not found!!";
											}
										} else {
											isFailure = true;
											lFailureString = "Company details not found!!";
										}
									}
									break;
								} else {
									isFailure = true;
									lFailureString = WorkflowConstants.FAILURE;
								}
							}
						} else {
							isFailure = true;
							lFailureString = "Entity details not found";
						}
					} else {
						isFailure = true;
						lFailureString = "ARX Data not found";
					}
				} else {
					isFailure = true;
					lFailureString = WorkflowConstants.FAILURE;
				}
			} else {
				isFailure = true;
				lFailureString = "Invalid Arx user id";
			}
			if (isFailure || !isGstinVerified) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lFailureString);
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			}
		} catch (JSONException e) {
			LOGGER.fatal("Exception in getInvoiceEntity : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getInvoiceEntity : ", e1);
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving getInvoiceEntity : lResponse : " + lResponse);
		}
		return lResponse;
	}

	private JSONObject getEInvoiceData(String pInput) throws JSONException {
		JSONObject lResponse = new JSONObject();
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getEInvoiceData : " + pInput);
		}
		String lSellerEinvoiceDeclaration = ConfigReader.getProperty("sellerEInvoiceDeclaration") + pInput + "&auth_token=" + ConfigReader.getProperty("INFI_AUTH_TOKEN");
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Inside getEInvoiceData : lSellerEinvoiceDeclaration : " + lSellerEinvoiceDeclaration);
		}
		String lUrlResponse = WebServiceUtil.getResponse(lSellerEinvoiceDeclaration, "", "",WorkflowConstants.REQUEST_TYPE_GET);
		if (!StringUtils.isEmpty(lUrlResponse)) {
			JSONObject lResponseJSON = new JSONObject(lUrlResponse);
			if(lResponseJSON.has("result") && !lResponseJSON.isNull("result")) {
				JSONObject lResultJson = lResponseJSON.getJSONObject("result");
				if(lResultJson.has("einvoice_data") && !lResultJson.isNull("einvoice_data")) {
					return lResultJson.getJSONObject("einvoice_data");
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving getEInvoiceData : lResponse : " + lResponse);
		}
		return lResponse;
	}

	@Override
	public Response getEwayBillDocument(String pShipmentNumber) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getEwayBillDocument : " + pShipmentNumber);
		}
		ResponseBuilder lResponse;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			String lShipmentNumber = AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(pShipmentNumber),
					ConfigReader.getProperty("FMT_SECRET_KEY"));
			String lEwaybillDocumentQuery = QueryHelper.getQueryByName("select_additional_details_by_shipment_number");
			List<String> lEwaybillDocumentQueryParam = new ArrayList<>();
			lEwaybillDocumentQueryParam.add(lShipmentNumber);
			List<HashMap<String, Object>> lEwaybillDocumentDataList = lmDataAccessObject
					.fetchValues(lEwaybillDocumentQuery, lEwaybillDocumentQueryParam);
			if (StringUtils.isNotEmpty(lEwaybillDocumentDataList)) {
				HashMap<String, Object> lEwaybillDocumentData = lEwaybillDocumentDataList.get(0);
				if (lEwaybillDocumentData.get("additional_details") != null) {
					String lEwayBillRequestDocPath = "";
					JSONObject lEwayBillDocumentJson = new JSONObject(
							lEwaybillDocumentData.get("additional_details").toString());
					if (lEwayBillDocumentJson.has("e_way_bill_document_path"))
						lEwayBillRequestDocPath = lEwayBillDocumentJson.getString("e_way_bill_document_path");
					if (StringUtils.isNotBlank(lEwayBillRequestDocPath)) {
						File lPdfFile = new File(lEwayBillRequestDocPath);
						boolean isFileExists = lPdfFile.exists();
						if (isFileExists) {
							lResponse = Response.ok((Object) lPdfFile);
							lResponse.header("Content-Disposition", "attachment; " + lPdfFile);
							return lResponse.build();
						}
					}
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getEwayBillDocument :: ", e);
			lResponse = Response.serverError();
			return lResponse.build();
		}
		lResponse = Response.status(404);
		return lResponse.build();
	}

	private JSONObject isMaxQuantityReached(String pContractNumber, BigDecimal pMaxQty, String pCode, BigDecimal pQty,
			String pConsigneeArxId, String pOrderItemId) throws SystemException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in isMaxQuantityReached : pContractNumber : " + pContractNumber);
		}
		boolean isMaxQuantityReached = false;
		JSONObject lQtyJson = new JSONObject();
		try {
			BigDecimal lTempQty = new BigDecimal(WorkflowConstants.GEM_ZERO);
			String lMaxQuantityQuery = QueryHelper.getQueryByName("select_shipment_item_by_contract_number");
			List<String> lInputParamas = new ArrayList<>();
			lInputParamas.add(pContractNumber);
			lInputParamas.add(pConsigneeArxId);
			lInputParamas.add(pOrderItemId);
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lMaxQuantityQuery, lInputParamas);
			if (StringUtils.isNotEmpty(lDataList)) {
				for (int i = 0; i < lDataList.size(); i++) {
					if (StringUtils.isNotBlank(lDataList.get(i).get("additional_details").toString())) {
						String lServiceAdditioanlParams = lDataList.get(i).get("additional_details").toString();
						JSONObject lServiceAdditionalDetailsJson = new JSONObject(lServiceAdditioanlParams);
						if (lServiceAdditionalDetailsJson.has("invoicing_quantity_params")) {
							JSONArray lInvoicinQuantityParamsJsonArray = lServiceAdditionalDetailsJson
									.getJSONArray("invoicing_quantity_params");
							if (lInvoicinQuantityParamsJsonArray != null
									&& lInvoicinQuantityParamsJsonArray.length() > 0 && lInvoicinQuantityParamsJsonArray
											.getJSONObject(0).getString("code").equalsIgnoreCase(pCode)) {
								String lShipmentAcceptedDataQuery = QueryHelper
										.getQueryByName("select_service_accepted_data_by_shipment_number");
								String lShipmentNumber = lDataList.get(i).get("shipment_number").toString();
								List<String> lshipmentAccptedInputParam = new ArrayList<>();
								lshipmentAccptedInputParam.add(lShipmentNumber);
								List<HashMap<String, Object>> lShipmentAcceptedData = lmDataAccessObject
										.fetchValues(lShipmentAcceptedDataQuery, lshipmentAccptedInputParam);
								if (StringUtils.isNotEmpty(lShipmentAcceptedData)) {
									if (lShipmentAcceptedData.get(0).get("service_accepted_data") != null) {
										JSONObject lServiceShipmentAccepted = new JSONObject(
												lShipmentAcceptedData.get(0).get("service_accepted_data").toString());
										if (!(lServiceShipmentAccepted.has("is_rejected")))
											lTempQty = lTempQty.add(new BigDecimal(lInvoicinQuantityParamsJsonArray
													.getJSONObject(0).getDouble("value")));
									} else
										lTempQty = lTempQty.add(new BigDecimal(
												lInvoicinQuantityParamsJsonArray.getJSONObject(0).getDouble("value")));
								} else
									lTempQty = lTempQty.add(new BigDecimal(
											lInvoicinQuantityParamsJsonArray.getJSONObject(0).getDouble("value")));
							}
						}
					}
				}
			}
			lQtyJson.put("remainingQty", pMaxQty.subtract(lTempQty).toString());
			lTempQty = lTempQty.add(pQty);
			if (lTempQty.compareTo(pMaxQty) > 0)
				isMaxQuantityReached = true;
			lQtyJson.put("isMaxQuantityReached", isMaxQuantityReached);
		} catch (Exception e) {
			LOGGER.fatal("Excpetion in isMaxQuantityReached : ", e);
			throw new SystemException("100", e);
		}
		return lQtyJson;
	}

	@Override
	public JSONObject raisePaymentRequest(String pShipmentNumber) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in raisePaymentRequest : pShipmentNumber : " + pShipmentNumber);
		}
		JSONObject lResponse = new JSONObject();
		Shipment lDBShipment = null;
		try {
			lDBShipment = this.getShipmentByNumber(pShipmentNumber);
			JSONObject lRequestJson = new JSONObject();
			JSONObject lPayloadJson = new JSONObject();
			lPayloadJson.put("contract_number", lDBShipment.getOrder_number());
			lPayloadJson.put("consignee_post_id", lDBShipment.getPost_id());
			lPayloadJson.put("shipment_id", lDBShipment.getNumber());
			JSONArray lShipmentItemsJsonArray = new JSONArray();
			Order lDbOrder = null;
			IOrderService lOrderService = new OrderServiceImpl();
			lDbOrder = lOrderService.getOrder(lDBShipment.getOrder_number());
			for (int i = 0; i < lDBShipment.getShipment_items().size(); i++) {
				ShipmentItem lShipmentItem = lDBShipment.getShipment_items().get(i);
				List<OrderItem> lOrderItms = lDbOrder.getOrderItems();
				for (OrderItem llOrderItem : lOrderItms) {
					if (lShipmentItem.getOrder_item_id().equals(llOrderItem.getItemId())) {
						for (PaymentPlan lPaymentPlan : llOrderItem.getPaymentPlans()) {
							if (StringUtils.isNotBlank(lPaymentPlan.getMode())
									&& lPaymentPlan.getMode().equals("manual")) {
								JSONObject lShipmentItemJsonObject = new JSONObject();
								lShipmentItemJsonObject.put("mkp_shipment_item_id", lShipmentItem.getShipmentItemId());
								lShipmentItemJsonObject.put("shipment_item_id", lShipmentItem.getItemId());
								lShipmentItemJsonObject.put("stage", lPaymentPlan.getStage());
								lShipmentItemsJsonArray.put(lShipmentItemJsonObject);
							}
						}
					}
				}
			}
			lPayloadJson.put("shipment_items", lShipmentItemsJsonArray);
			lRequestJson.put("payload", lPayloadJson);
			lRequestJson.put("auth_token", ConfigReader.getProperty("INFI_AUTH_TOKEN"));
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("raisePaymentRequest : lRequestJson : " + lRequestJson.toString());

			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(lDBShipment.getOrder_number());
			lQueryParams.add(lDBShipment.getNumber());
			lQueryParams.add(lRequestJson.toString());
			int lIctWorkflowID = lmDataAccessObject.executeUpdateWithAutoGeneratedKeys(
					QueryHelper.getQueryByName("insert_ict_payment_release_details"), lQueryParams);

			lPayloadJson.put("workflow_id", lIctWorkflowID);
			lRequestJson.put("payload", lPayloadJson);

			if (LOGGER.isDebugEnabled())
				LOGGER.debug("raisePaymentRequest : lRequestJson :: " + lRequestJson.toString());

			ClientResponse response = WebServiceUtil.getClientResponse(
					ConfigReader.getProperty("RAISE_PAYMENT_REQUEST_URL"), lRequestJson.toString(),
					MediaType.APPLICATION_JSON);
			JSONObject lResponseJSON = new JSONObject(response.getEntity(String.class));
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("raisePaymentRequest : lResponseJSON : " + lResponseJSON.toString());
			if (response.getStatus() == Status.OK.getStatusCode()) {
				if (lResponseJSON.has("meta")
						&& lResponseJSON.getJSONObject("meta").optString("result").equals("success")) {
					if (StringUtils.isNotBlank(lDBShipment.getAdditionalDetails())) {
						JSONObject lAdditionalDetails = new JSONObject(lDBShipment.getAdditionalDetails());
						String lPaymentRequestStatus = lAdditionalDetails.optString("payement_request_status", "");
						if (lPaymentRequestStatus.equalsIgnoreCase("") || (StringUtils.isNotBlank(lPaymentRequestStatus)
								&& lPaymentRequestStatus.equalsIgnoreCase("rejected"))) {
							lAdditionalDetails.put("payement_request_status", "initiated");
							lAdditionalDetails.put("ict_workflow_id", lIctWorkflowID);
							lDBShipment.setAdditionalDetails(lAdditionalDetails.toString());
						}
					} else {
						JSONObject lAdditionalDetails = new JSONObject();
						lAdditionalDetails.put("payement_request_status", "initiated");
						lAdditionalDetails.put("ict_workflow_id", lIctWorkflowID);
						lDBShipment.setAdditionalDetails(lAdditionalDetails.toString());
					}
					lQueryParams.clear();
					lQueryParams.add(lRequestJson.toString());
					lQueryParams.add(lResponseJSON.toString());
					lQueryParams.add(String.valueOf(lIctWorkflowID));
					lmDataAccessObject.executeUpdate(QueryHelper.getQueryByName("update_ict_payment_release_details"),
							lQueryParams);
					lResponse = updateShipment(lDBShipment);

					if (JSONUtility.isSuccessResponse(lResponse)) {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lResponseJSON.getString("result"));
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Something went wrong. Please try again.");
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
							lResponseJSON.getJSONObject("meta").getString("message"));
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in raisePaymentRequest :: ", e);
		}

		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving raisePaymentRequest : lResponse : " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject paymentReleaseResponse(String pShipmentDetails) throws SystemException, JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in paymentReleaseResponse : pShipmentDetails : " + pShipmentDetails);
		}
		JSONObject lPaymentPlanJson = new JSONObject();
		JSONObject lShipmentItemsJson = new JSONObject();
		JSONObject lResponse = new JSONObject();
		Shipment lDBShipment = null;
		try {
			JSONObject pShipmentDetailsJSON = new JSONObject(pShipmentDetails);
			if (pShipmentDetailsJSON.has("shipment_id")
					&& StringUtils.isNotBlank(pShipmentDetailsJSON.getString("shipment_id"))) {
				lDBShipment = this.getShipmentByNumber(pShipmentDetailsJSON.getString("shipment_id"));
				if (lDBShipment != null) {
					Order lDbOrder = null;
					IOrderService lOrderService = new OrderServiceImpl();
					lDbOrder = lOrderService.getOrder(lDBShipment.getOrder_number());
					JSONObject lShipmentItemJSON;
					JSONObject lPaymentPlanJSON;
					if (pShipmentDetailsJSON.has("shipment_items")) {
						for (int i = 0; i < pShipmentDetailsJSON.getJSONArray("shipment_items").length(); i++) {
							lShipmentItemJSON = pShipmentDetailsJSON.getJSONArray("shipment_items").getJSONObject(i);
							if (lShipmentItemJSON.has("shipment_item_id")
									&& StringUtils.isNotBlank(pShipmentDetailsJSON.getString("shipment_id"))) {
								lShipmentItemsJson.put("shipment_item_id",
										pShipmentDetailsJSON.getString("shipment_id"));
							}
							if (lShipmentItemJSON.getJSONArray("payment_plans").getJSONObject(i).has("stage")) {
								for (int j = 0; j < lShipmentItemJSON.getJSONArray("payment_plans").length(); j++) {
									lPaymentPlanJSON = lShipmentItemJSON.getJSONArray("payment_plans").getJSONObject(i);
									if (lPaymentPlanJSON.has("stage")
											&& StringUtils.isNotBlank(lPaymentPlanJSON.getString("stage"))) {
										lPaymentPlanJson.put("stage", lPaymentPlanJSON.getString("stage"));
									}
									if (lPaymentPlanJSON.has("status")
											&& StringUtils.isNotBlank(lPaymentPlanJSON.getString("status"))) {
										lPaymentPlanJson.put("status", lPaymentPlanJSON.getString("status"));
									}
									lShipmentItemsJson.put("payment_plans", lPaymentPlanJson);
									for (int k = 0; k < lDBShipment.getShipment_items().size(); k++) {
										ShipmentItem lShipmentItem = lDBShipment.getShipment_items().get(k);
										List<OrderItem> lOrderItems = lDbOrder.getOrderItems();
										for (OrderItem llOrderItem : lOrderItems) {
											if (lShipmentItem.getOrder_item_id().equals(llOrderItem.getItemId())) {
												for (PaymentPlan lPaymentPlan : llOrderItem.getPaymentPlans()) {
													if (StringUtils.isNotBlank(lPaymentPlan.getStage()) && lPaymentPlan
															.getStage().equals(lPaymentPlanJSON.getString("stage"))) {
														if (StringUtils
																.isNotBlank(lDBShipment.getAdditionalDetails())) {
															JSONObject lAdditionalDetails = new JSONObject(
																	lDBShipment.getAdditionalDetails());
															if (StringUtils.isNotBlank(lAdditionalDetails
																	.optString("payement_request_status"))) {
																if (lPaymentPlanJSON.optString("status")
																		.equalsIgnoreCase("rejected")) {
																	lAdditionalDetails.put("payement_request_status",
																			"rejected");
																	lDBShipment.setAdditionalDetails(
																			lAdditionalDetails.toString());
																	lResponse.put(WorkflowConstants.RESPONSE_CODE,
																			WorkflowConstants.SUCCESS);
																} else if (lPaymentPlanJSON.optString("status")
																		.equalsIgnoreCase("approved")) {
																	lAdditionalDetails.put("payement_request_status",
																			"approved");
																	lDBShipment.setAdditionalDetails(
																			lAdditionalDetails.toString());
																	lResponse.put(WorkflowConstants.RESPONSE_CODE,
																			WorkflowConstants.SUCCESS);
																}
															} else {
																lResponse.put(WorkflowConstants.RESPONSE_CODE,
																		WorkflowConstants.FAILURE);
																lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
																		"Payment request is not initiated for this shipment_id");
															}
														} else {
															lResponse.put(WorkflowConstants.RESPONSE_CODE,
																	WorkflowConstants.FAILURE);
															lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
																	"Payment request is not initiated for this shipment_id");
														}
													}
												}
											}
										}
									}
								}
							}
						}
					}
					if (JSONUtility.isSuccessResponse(lResponse)) {
						lResponse = updateShipment(lDBShipment);
						if (JSONUtility.isSuccessResponse(lResponse)) {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									"Payment release response updated successfully");
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									"Something went wrong. Please try again.");
						}
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid shipment_id");
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid value for shipment_id");
			}
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("Exception in paymentReleaseResponse :: ", e);
		}

		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving paymentReleaseResponse : lResponse : " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject generateDuplicateDispatchSlip(String pShipmentNumber) {
		JSONObject lResponse = new JSONObject();
		try {
			Shipment lDBShipment = this.getShipmentByNumber(pShipmentNumber);
			String lPdfstorepath = ConfigReader.getProperty("NAS_DISPATCH_SLIP_FILE_PATH");
			String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
			
			Date lInvoiceDate = lDBShipment.getInvoiceDate();
			Calendar lCalendar = new GregorianCalendar();
			lCalendar.setTime(lInvoiceDate);
			String lYear = String.valueOf(lCalendar.get(Calendar.YEAR));
			String lDispatchSlipFilePath = basePath+lYear+lPdfstorepath;
			String lMonth = String.valueOf(lCalendar.get(Calendar.MONTH) + 1);
			String lDay = String.valueOf(lCalendar.get(Calendar.DAY_OF_MONTH));
			String lPdfFilePath = lDispatchSlipFilePath + lYear + File.separator + lMonth + File.separator + lDay
					+ File.separator + pShipmentNumber + ".pdf";
			IWorkflowEvent lWorkflowEvent = (IWorkflowEvent) ServiceUtil.getInstance().getBean("GenerateDispatchSlip");
			lWorkflowEvent.execute(lDBShipment);
			File lPdfFile = new File(lPdfFilePath);
			boolean isFileExists = lPdfFile.exists();
			if (isFileExists) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in generateDispatchSlipPdf : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			} catch (JSONException je) {
				LOGGER.fatal("JSONException in generateDispatchSlipPdf : ", je);
			}
		}

		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving generateDuplicateDispatchSlip");
		}

		return lResponse;
	}

	private JSONObject fetchIsMaxBaseTotalCostReached(String pContractNumber, BigDecimal pMaxTotalBaseCost,
			BigDecimal pTotalBaseCost, String pConsigneeArxId, String pOrderItemId)
			throws SystemException, JSONException {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering in fetchIsMaxBaseTotalCostReached : pContractNumber : %s : pMaxTotalBaseCost : %s : pTotalBaseCost: %s : pConsigneeArxId: %s : pOrderItemId %s",
				pContractNumber, pMaxTotalBaseCost, pTotalBaseCost, pConsigneeArxId, pOrderItemId);
		JSONObject lResponse = new JSONObject();
		boolean isMaxTotalBaseCostReached = false;
		BigDecimal lTempBaseTotalCost = new BigDecimal(WorkflowConstants.GEM_ZERO);
		String lMaxQuantityQuery = QueryHelper.getQueryByName("select_shipment_item_by_contract_number");
		List<String> lInputParamas = new ArrayList<>();
		lInputParamas.add(pContractNumber);
		lInputParamas.add(pConsigneeArxId);
		lInputParamas.add(pOrderItemId);
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lMaxQuantityQuery, lInputParamas);
		if (StringUtils.isNotEmpty(lDataList)) {
			for (int i = 0; i < lDataList.size(); i++) {
				if (StringUtils.isNotBlank(lDataList.get(i).get("additional_details").toString())) {
					String lServiceAdditioanlParams = lDataList.get(i).get("additional_details").toString();
					JSONObject lServiceAdditionalDetailsJson = new JSONObject(lServiceAdditioanlParams);
					if (lServiceAdditionalDetailsJson.has("total_base_cost")) {
						JSONObject lTotalBaseCostJsonObject = lServiceAdditionalDetailsJson
								.getJSONObject("total_base_cost");
						JSONObject lServiceNonDelivaryDeductions = lServiceAdditionalDetailsJson
								.getJSONObject("service_non_delivery_deduction");
						if (lTotalBaseCostJsonObject != null) {
							String lShipmentAcceptedDataQuery = QueryHelper.getQueryByName(
									"select_service_accepted_data_by_shipment_number_and_order_item_id");
							String lShipmentNumber = lDataList.get(i).get("shipment_number").toString();
							List<String> lshipmentAccptedInputParam = new ArrayList<>();
							lshipmentAccptedInputParam.add(lShipmentNumber);
							lshipmentAccptedInputParam.add(pOrderItemId);
							List<HashMap<String, Object>> lShipmentAcceptedData = lmDataAccessObject
									.fetchValues(lShipmentAcceptedDataQuery, lshipmentAccptedInputParam);
							if (StringUtils.isNotEmpty(lShipmentAcceptedData)) {
								if (lShipmentAcceptedData.get(0).get("shipment_service_accepted_data") != null) {
									JSONObject lServiceShipmentAccepted = new JSONObject(lShipmentAcceptedData.get(0)
											.get("shipment_service_accepted_data").toString());
									if (!(lServiceShipmentAccepted.has("is_rejected"))) {
										JSONObject lServiceShipmentItemAcceptedDataJson = new JSONObject(
												lShipmentAcceptedData.get(0).get("shipmentitem_service_accepted_data")
														.toString());
										JSONArray lConsigneeServiceNonDelivaryDeductions = null;
										if (lServiceShipmentItemAcceptedDataJson.has("service_non_delivery_deduction"))
											lConsigneeServiceNonDelivaryDeductions = lServiceShipmentItemAcceptedDataJson
													.getJSONArray("service_non_delivery_deduction");
										if (lConsigneeServiceNonDelivaryDeductions != null) {
											for (int lDedcutionCount = 0; lDedcutionCount < lConsigneeServiceNonDelivaryDeductions
													.length(); lDedcutionCount++) {
												JSONObject LserviceNondeliveryDeductionValue = lConsigneeServiceNonDelivaryDeductions
														.getJSONObject(lDedcutionCount).getJSONObject("value");
												lTempBaseTotalCost = lTempBaseTotalCost.subtract(new BigDecimal(
														LserviceNondeliveryDeductionValue.getDouble("value")));
											}
										}
										lTempBaseTotalCost = lTempBaseTotalCost
												.add(new BigDecimal(lTotalBaseCostJsonObject.getDouble("value")));
									}
								} else {
									lTempBaseTotalCost = lTempBaseTotalCost
											.add(new BigDecimal(lTotalBaseCostJsonObject.getDouble("value")));
									lTempBaseTotalCost = lTempBaseTotalCost
											.subtract(new BigDecimal(lServiceNonDelivaryDeductions.getDouble("value")));
								}
							} else {
								lTempBaseTotalCost = lTempBaseTotalCost
										.add(new BigDecimal(lTotalBaseCostJsonObject.getDouble("value")));
								lTempBaseTotalCost = lTempBaseTotalCost
										.subtract(new BigDecimal(lServiceNonDelivaryDeductions.getDouble("value")));
							}
						}
					}
				}
			}
		}
		lResponse.put("remainingTotalBaseCost", pMaxTotalBaseCost.subtract(lTempBaseTotalCost).toString());
		lTempBaseTotalCost = lTempBaseTotalCost.add(pTotalBaseCost);
		isMaxTotalBaseCostReached = lTempBaseTotalCost.compareTo(pMaxTotalBaseCost) > 0;
		lResponse.put("isMaxTotalBaseCostReached", isMaxTotalBaseCostReached);
		return lResponse;
	}

	@Override
	public JSONObject isMaxBaseTotalCostReached(String pInputJson) throws JSONException, SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in isMaxBaseTotalCostReached : pInputJson : %s", pInputJson);
		JSONObject lResponse = new JSONObject();
		JSONObject lInputJson = new JSONObject(pInputJson);
		if (!JSONUtility.isValueBlank(lInputJson, "Order_number")
				&& !JSONUtility.isValueBlank(lInputJson, "MaxTotalBaseCost")
				&& !JSONUtility.isValueBlank(lInputJson, "TotalBaseCost")
				&& !JSONUtility.isValueBlank(lInputJson, "Consignee_arx_id")
				&& !JSONUtility.isValueBlank(lInputJson, "Order_item_id")) {
			String lOrderNumber = lInputJson.optString("Order_number");
			BigDecimal lMaxTotalBaseCost = new BigDecimal(lInputJson.getString("MaxTotalBaseCost"));
			BigDecimal lTotalBaseCost = new BigDecimal(lInputJson.getString("TotalBaseCost"));
			String lConsigneeArxId = lInputJson.optString("Consignee_arx_id");
			String lOrderItemId = lInputJson.optString("Order_item_id");
			try {
				lResponse = this.fetchIsMaxBaseTotalCostReached(lOrderNumber, lMaxTotalBaseCost, lTotalBaseCost,
						lConsigneeArxId, lOrderItemId);
			} catch (Exception e) {
				LOGGER.fatal("Excpetion in isMaxBaseTotalCostReached : ", e);
				throw new SystemException("100", e);
			}
		} else {
			lResponse.put(WorkflowConstants.RESPONSE_STATUS, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input parameter");
		}
		return lResponse;
	}

	private JSONObject isMaxAddOnPriceReached(String pContractNumber, List<Specification> pAddOnsObj,
			JSONObject pAddOnsConsigneeMaxObj, String pConsigneeArxId, String pOrderItemId) throws SystemException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in isMaxAddOnPriceReached : pContractNumber : " + pContractNumber);
		}
		boolean isMaxAddOnPriceReached = false;
		JSONObject lQtyJson = new JSONObject();
		try {
			String lMaxQuantityQuery = QueryHelper.getQueryByName("select_shipment_item_by_contract_number");
			List<String> lInputParamas = new ArrayList<>();
			lInputParamas.add(pContractNumber);
			lInputParamas.add(pConsigneeArxId);
			lInputParamas.add(pOrderItemId);
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lMaxQuantityQuery, lInputParamas);
			for (int addOnCount = 0; addOnCount < pAddOnsObj.size(); addOnCount++) {
				BigDecimal lTempAddOnPrice = new BigDecimal(WorkflowConstants.GEM_ZERO);
				if (StringUtils.isNotEmpty(lDataList)) {
					for (int i = 0; i < lDataList.size(); i++) {
						if (StringUtils.isNotBlank(lDataList.get(i).get("additional_details").toString())) {
							String lServiceAdditioanlParams = lDataList.get(i).get("additional_details").toString();
							JSONObject lServiceAdditionalDetailsJson = new JSONObject(lServiceAdditioanlParams);
							if (lServiceAdditionalDetailsJson.has("addOns")) {
								JSONObject addOnToatlObj = lServiceAdditionalDetailsJson.getJSONObject("addOns");
								if (addOnToatlObj != null) {
								if(addOnToatlObj.has(pAddOnsObj.get(addOnCount).getCode())){
									JSONObject tempAddon = addOnToatlObj
											.getJSONObject(pAddOnsObj.get(addOnCount).getCode());
									String lShipmentAcceptedDataQuery = QueryHelper
											.getQueryByName("select_service_accepted_data_by_shipment_number");
									String lShipmentNumber = lDataList.get(i).get("shipment_number").toString();
									List<String> lshipmentAccptedInputParam = new ArrayList<>();
									lshipmentAccptedInputParam.add(lShipmentNumber);
									List<HashMap<String, Object>> lShipmentAcceptedData = lmDataAccessObject
											.fetchValues(lShipmentAcceptedDataQuery, lshipmentAccptedInputParam);
									if (StringUtils.isNotEmpty(lShipmentAcceptedData)) {
										if (lShipmentAcceptedData.get(0).get("service_accepted_data") != null) {
											JSONObject lServiceShipmentAccepted = new JSONObject(lShipmentAcceptedData
													.get(0).get("service_accepted_data").toString());
											if (!(lServiceShipmentAccepted.has("is_rejected"))) {
												if (tempAddon != null)
													lTempAddOnPrice = lTempAddOnPrice.add(
															new BigDecimal(tempAddon.getDouble(("value").toString())));
											}
										} else {
											if (tempAddon != null)
												lTempAddOnPrice = lTempAddOnPrice
														.add(new BigDecimal(tempAddon.getDouble(("value").toString())));
										}
									} else {
										if (tempAddon != null)
											lTempAddOnPrice = lTempAddOnPrice
													.add(new BigDecimal(tempAddon.getDouble(("value").toString())));
									}
								}
							}
							}
						}
					}
					BigDecimal lTempMaxAddOnValue = null;
					if (pAddOnsConsigneeMaxObj.has(pAddOnsObj.get(addOnCount).getCode())) {
						lTempMaxAddOnValue = new BigDecimal(
								pAddOnsConsigneeMaxObj.getDouble(pAddOnsObj.get(addOnCount).getCode()));
					}
					if (lTempMaxAddOnValue != null && pAddOnsObj.get(addOnCount).getValue()
							.compareTo(new BigDecimal(WorkflowConstants.GEM_ZERO)) > 0) {
						lQtyJson.put("remainingAddOnTotal", lTempMaxAddOnValue.subtract(lTempAddOnPrice));
						lTempAddOnPrice = lTempAddOnPrice.add(pAddOnsObj.get(addOnCount).getValue());
						if (lTempAddOnPrice.compareTo(lTempMaxAddOnValue) > 0) {
							isMaxAddOnPriceReached = true;
							lQtyJson.put("code", pAddOnsObj.get(addOnCount).getCode());
							lQtyJson.put("display_name", pAddOnsObj.get(addOnCount).getDisplayName());
							break;
						}
					}
				} else {
					BigDecimal lTempMaxAddOnValue = null;
					if (pAddOnsConsigneeMaxObj.has(pAddOnsObj.get(addOnCount).getCode())) {
						lTempMaxAddOnValue = new BigDecimal(
								pAddOnsConsigneeMaxObj.getDouble(pAddOnsObj.get(addOnCount).getCode()));
					}
					if (lTempMaxAddOnValue != null && pAddOnsObj.get(addOnCount).getValue()
							.compareTo(new BigDecimal(WorkflowConstants.GEM_ZERO)) > 0) {
						lQtyJson.put("remainingAddOnTotal", lTempMaxAddOnValue.subtract(lTempAddOnPrice));
						lTempAddOnPrice = lTempAddOnPrice.add(pAddOnsObj.get(addOnCount).getValue());
						if (lTempAddOnPrice.compareTo(lTempMaxAddOnValue) > 0) {
							isMaxAddOnPriceReached = true;
							lQtyJson.put("code", pAddOnsObj.get(addOnCount).getCode());
							lQtyJson.put("display_name", pAddOnsObj.get(addOnCount).getDisplayName());
							break;
						}
					}
				}
			}
			lQtyJson.put("isMaxAddOnPriceReached", isMaxAddOnPriceReached);
		} catch (Exception e) {
			LOGGER.fatal("Excpetion in isMaxAddOnPriceReached : ", e);
			throw new SystemException("100", e);
		}
		return lQtyJson;
	}

	@Override
	public Response getPVCDocument(String pShipmentItemId) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getPVCDocument : " + pShipmentItemId);
		}
		ResponseBuilder lResponse;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			String lShipmentItemNumber = AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(pShipmentItemId),
					ConfigReader.getProperty("FMT_SECRET_KEY"));
			String lPVCDocumentQuery = QueryHelper.getQueryByName("select_additional_details_by_shipment_item_id");
			List<String> lPVCDocumentQueryParam = new ArrayList<>();
			lPVCDocumentQueryParam.add(lShipmentItemNumber);
			List<HashMap<String, Object>> lPVCDocumentDataList = lmDataAccessObject.fetchValues(lPVCDocumentQuery,
					lPVCDocumentQueryParam);
			if (StringUtils.isNotEmpty(lPVCDocumentDataList)) {
				HashMap<String, Object> lPVCDocumentData = lPVCDocumentDataList.get(0);
				if (lPVCDocumentData.get("additional_details") != null) {
					String lPVCRequestDocPath = "";
					JSONObject lPVCDocumentJson = new JSONObject(lPVCDocumentData.get("additional_details").toString());
					if (lPVCDocumentJson.has("pvc_document_path"))
						lPVCRequestDocPath = lPVCDocumentJson.getString("pvc_document_path");
					if (StringUtils.isNotBlank(lPVCRequestDocPath)) {
						File lPdfFile = new File(lPVCRequestDocPath);
						boolean isFileExists = lPdfFile.exists();
						if (isFileExists) {
							lResponse = Response.ok((Object) lPdfFile);
							lResponse.header("Content-Disposition", "attachment; " + lPdfFile);
							return lResponse.build();
						}
					}
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getPVCDocument :: ", e);
			lResponse = Response.serverError();
			return lResponse.build();
		}
		lResponse = Response.status(404);
		return lResponse.build();
	}
	
	@Override
	public JSONObject checkShahayOrderInvoiceStatus(String pOrderDetails) throws JSONException {
		JSONObject lResponse = new JSONObject();
		if (pOrderDetails != null) {
			JSONObject lJsonObject = new JSONObject(pOrderDetails);
			if (lJsonObject.has(LiteralConstants.AUTHTOKEN)) {
				String lInputAuthToken = lJsonObject.getString(LiteralConstants.AUTHTOKEN);
				String lAuthToken = ConfigReader.getProperty("FMT_PAYMENT_AUTH_TOKEN");
				if (lAuthToken.compareTo(lInputAuthToken) == 0) {
					if (lJsonObject.has("payload")) {
						JSONObject lContractJson = lJsonObject.getJSONObject("payload");
						if (JSONUtility.isValueBlank(lContractJson, "contract_number")) {
							String lContractNumber = lContractJson.getString("contract_number");
							try {
								IOrderService lOrderService = new OrderServiceImpl();
								boolean lInvoiceCheck = false;
								Order lOrder = lOrderService.getOrder(lContractNumber);
								if (lOrder != null) {
									String lWfStatus = lOrder.getWfStatus();
									if (WorkflowConstants.GEMORDER_STAGE_ORDER_COMPLETED.equalsIgnoreCase(lWfStatus)
											|| WorkflowConstants.GEMORDER_STAGE_ORDER_PAID
													.equalsIgnoreCase(lWfStatus)) {
										lInvoiceCheck = true;
									} else if (WorkflowConstants.GEMORDER_STAGE_ORDER_FULFILLMENTINPROGRESS
											.equalsIgnoreCase(lWfStatus)) {
										List<Consignee> lConsigneeList = lOrder.getConsignees();
										if (lConsigneeList != null) {
											for (Consignee lConsignee : lConsigneeList) {
												List<Shipment> lShipmentList = lConsignee.getShipment();
												if (lShipmentList != null) {
													for (Shipment shipment : lShipmentList) {
														String lAdditionalDetails = shipment.getAdditionalDetails();
														if (lAdditionalDetails != null
																&& !lAdditionalDetails.equalsIgnoreCase("")) {
															JSONObject lAdditionalDetailsJson = new JSONObject(
																	lAdditionalDetails);
															String lESignDone = lAdditionalDetailsJson
																	.optString("is_esign_done");
															if (lESignDone.equalsIgnoreCase("O")
																	|| lESignDone.equalsIgnoreCase("E")
																	|| lESignDone.equalsIgnoreCase("D")) {
																lInvoiceCheck = true;
																break;
															}
														}
													}
												}
											}
										}
									}

									JSONObject ldataResponse = new JSONObject();
									ldataResponse.put("contract_number", lContractNumber);
									ldataResponse.put("is_invoice_generated", lInvoiceCheck);
									lResponse.put("data", ldataResponse);
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								} else {
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "contract number does not exist");
								}
							} catch (SystemException e) {
								LOGGER.fatal("Exception checkShahayOrderInvoiceStatus : " + e.getLocalizedMessage());
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input parameter");
							}

						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid/Missing Contract Number!!");
						}

					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input parameter");
					}

				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid auth token");
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "auth token is not present");
			}
		} else {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input parameter");
		}

		return lResponse;
	}

	@Override
	public JSONObject invokeCabServiceInvoicing(JSONObject pInputJson) throws JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in invokeCabServiceInvoicing :: pInputJson :: " + pInputJson);
		}
		JSONObject lResponse = new JSONObject();
		String lStatementId = pInputJson.optString("statement_id", null);
		String lOrgId = pInputJson.optString("organization_id", null);
		try {

			if (lStatementId != null && lOrgId != null) {
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				String lQuery = QueryHelper.getQueryByName("insert_input_details_for_cab_invoicing");
				List<String> lQueryParam = new ArrayList<String>();
				lQueryParam.add(lStatementId);
				lQueryParam.add(lOrgId);
				lQueryParam.add(pInputJson.toString());
				int lResult = lmDataAccessObject.executeUpdate(lQuery, lQueryParam);
				if (lResult == 0) {
					throw new Exception("Error while inserting in cab_invoicing");
				}
				lResponse.put(WorkflowConstants.RESPONSE_STATUS, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Request submitted successfully");
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_STATUS, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Incorrect statement_id / organization_id");
			}
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_STATUS, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
		}
		return lResponse;
	}
	
	//GEMFMT-1787
	private String getUberDetails(ShipmentItem pShipmentItem, boolean isUberInvoice)
			throws JSONException {
		JSONObject lUber = new JSONObject();
		if (isUberInvoice && pShipmentItem.getUber() != null) {
			JSONObject lAdditionalDetails = new JSONObject(pShipmentItem.getAdditionalDetails());
			JSONObject lUberDetails = new JSONObject();
			
			String lTotalBaseCostCurrency = pShipmentItem.getTotalBaseCost().getCurrency();
			
			lUberDetails.put("other_adjustments", JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getUber().getOtherAdjustments(), lTotalBaseCostCurrency));

			lUberDetails.put("uber_adjustments", JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getCracDeduction().getValue(), lTotalBaseCostCurrency));

			lUberDetails.put("uber_service_amount", JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getTotalBaseCost().getValue(), lTotalBaseCostCurrency));
			
			JSONObject lDriverDetails = new JSONObject();

			lDriverDetails.put("total", JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getUber().getDriverFeeTotal(), lTotalBaseCostCurrency));
			lDriverDetails.put("taxable_amount", JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getUber().getTaxableAmount(), lTotalBaseCostCurrency));
			lDriverDetails.put("cgst", JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getUber().getCgst(), lTotalBaseCostCurrency));
			lDriverDetails.put("sgst", JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getUber().getSgst(), lTotalBaseCostCurrency));
			lDriverDetails.put("igst", JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getUber().getIgst(), lTotalBaseCostCurrency));
			lDriverDetails.put("gst", JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getUber().getGst(), lTotalBaseCostCurrency));
			lDriverDetails.put("rounding_off", JSONUtility.convertAmountAndCurrencyToJson(BigDecimal.valueOf(pShipmentItem.getUber().getRoundingOff()), lTotalBaseCostCurrency));
			lDriverDetails.put("tax_rate", pShipmentItem.getUber().getTaxRate());
			lDriverDetails.put("sac_code", pShipmentItem.getUber().getSacCode());
			lUberDetails.put("driver_details", lDriverDetails);

			lUber.put("uber", lUberDetails);

			lUber.put("tax_rate", lAdditionalDetails.optString("tax_rate"));
			lUber.put("taxable_amount", lAdditionalDetails.optString("taxable_amount"));
			lUber.put("cgst", JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getCGST(), lTotalBaseCostCurrency));
			lUber.put("sgst", JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getB_sgst().add(pShipmentItem.getB_igst()).add(pShipmentItem.getB_utgst()), lTotalBaseCostCurrency));
			lUber.put("igst", JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getB_igst(), lTotalBaseCostCurrency));
			lUber.put("gst", JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getTotalGST(), lTotalBaseCostCurrency));
			lUber.put("rounding_off", lAdditionalDetails.optString("rounding_off"));
			lUber.put("sac_code", lAdditionalDetails.optString("sac_code"));

		}
		return lUber.toString();
	}
	
	@Override
	public JSONObject isMaxInvoiceAmountReached(String pInputJson) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in isMaxInvoiceAmountReached : pInputJson : %s", pInputJson);
		JSONObject lResponse = new JSONObject();
		try {
			if (StringUtils.isNotBlank(pInputJson)) {
				JSONObject lInputJson = new JSONObject(pInputJson);
				if (!JSONUtility.isValueBlank(lInputJson, "orderNumber")
						&& !JSONUtility.isValueBlank(lInputJson, "consigneeArxId")) {
					String lOrderNumber = lInputJson.optString("orderNumber");
					String lConsigneeArxId = lInputJson.optString("consigneeArxId");
					BigDecimal lMaxTotalBaseCost = new BigDecimal(lInputJson.getString("maxTotalBaseCost"));
					BigDecimal lTotalInvoiceAmount = new BigDecimal(lInputJson.getString("totalInvoiceAmount"));
					boolean isMaxInvoiceAmountReached = false;
					BigDecimal lTempInvoiceValue = new BigDecimal(WorkflowConstants.GEM_ZERO);
					String lInvoiceAmountQuery = QueryHelper.getQueryByName("select_shipment_by_contract_number");
					List<String> lInputParamas = new ArrayList<>();
					lInputParamas.add(lOrderNumber);
					lInputParamas.add(lConsigneeArxId);
					LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
					List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lInvoiceAmountQuery,
							lInputParamas);
					if (lDataList != null) {
						BigDecimal lInvoiceAmount = new BigDecimal(WorkflowConstants.GEM_ZERO);
						String lTotalValue = null;
						JSONObject lServiceAcceptedData = new JSONObject();
						for(HashMap<String, Object> lData: lDataList) {
							if(lData.get("totalvalue") != null) {
								lTotalValue = lData.get("totalvalue").toString();
								lInvoiceAmount = new BigDecimal(lTotalValue);
								if(lData.get("service_accepted_data") != null) {
									lServiceAcceptedData = new JSONObject(lData.get("service_accepted_data").toString());
									if(JSONUtility.isValueBlank(lServiceAcceptedData, "is_rejected")) {
										lTempInvoiceValue = lTempInvoiceValue.add(lInvoiceAmount);
									}
								} else {
									lTempInvoiceValue = lTempInvoiceValue.add(lInvoiceAmount);
								}
							}
						}
					}
					lResponse.put("remainingInvoiceAmount", lMaxTotalBaseCost.subtract(lTempInvoiceValue).toString());
					lTempInvoiceValue = lTempInvoiceValue.add(lTotalInvoiceAmount);
					isMaxInvoiceAmountReached = lTempInvoiceValue.compareTo(lMaxTotalBaseCost) > 0;
					lResponse.put("isMaxInvoiceAmountReached", isMaxInvoiceAmountReached);
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_STATUS, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input parameter");
			}
		} catch (Exception e) {
			LOGGER.fatal("Excpetion in isMaxInvoiceAmountReached : ", e);
			throw new SystemException("100", e);
		}

		return lResponse;
	}
	
	
	public JSONObject isMaxInvoiceAmountReached1(String pContractNumber, BigDecimal pMaxTotalBaseCost,
			BigDecimal pTotalInvoiceAmount, String pConsigneeArxId) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in isMaxInvoiceAmountReached : ContractNumber : %s", pContractNumber);
		JSONObject lResponse = new JSONObject();
		try {
			boolean isMaxInvoiceAmountReached = false;
			BigDecimal lTempInvoiceValue = new BigDecimal(WorkflowConstants.GEM_ZERO);
			String lInvoiceAmountQuery = QueryHelper.getQueryByName("select_shipment_by_contract_number");
			List<String> lInputParamas = new ArrayList<>();
			lInputParamas.add(pContractNumber);
			lInputParamas.add(pConsigneeArxId);
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lInvoiceAmountQuery,
					lInputParamas);
			if (lDataList != null) {
				for (int i = 0; i < lDataList.size(); i++) {
					if (lDataList.get(i).get("totalvalue") != null) {
						BigDecimal lInvoiceAmount = new BigDecimal(lDataList.get(i).get("totalvalue").toString());
						if (lDataList.get(i).get("service_accepted_data") != null) {
							JSONObject lServiceAcceptedData = new JSONObject(
									lDataList.get(i).get("service_accepted_data").toString());

							if (!(lServiceAcceptedData.has("is_rejected"))) {
								lTempInvoiceValue = lTempInvoiceValue.add(lInvoiceAmount);
							}
						} else {
							lTempInvoiceValue = lTempInvoiceValue.add(lInvoiceAmount);
						}
					}
				}
			}
			lResponse.put("remainingInvoiceAmount", pMaxTotalBaseCost.subtract(lTempInvoiceValue).toString());
			lTempInvoiceValue = lTempInvoiceValue.add(pTotalInvoiceAmount);
			if (lTempInvoiceValue.compareTo(pMaxTotalBaseCost) > 0)
				isMaxInvoiceAmountReached = true;
			lResponse.put("isMaxInvoiceAmountReached", isMaxInvoiceAmountReached);
		} catch (Exception e) {
			LOGGER.fatal("Excpetion in isMaxInvoiceAmountReached : ", e);
			throw new SystemException("100", e);
		}
		return lResponse;
	}

	@Override
	public Response getSVCDocument(String pShipmentItemId) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getSVCDocument : " + pShipmentItemId);
		}
		ResponseBuilder lResponse;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		String lSVCRequestDocPath = null;
		try {
			Path path = Paths.get(pShipmentItemId);
			if(Files.exists(path)) {
				lSVCRequestDocPath = pShipmentItemId;
			} else {
				String lShipmentItemNumber = AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(pShipmentItemId),
						ConfigReader.getProperty("FMT_SECRET_KEY"));
				String lAdditionalDetailsQuery = QueryHelper.getQueryByName("select_additional_details_by_shipment_item_id");
				List<String> lAdditionalDetailsQueryParam = new ArrayList<>();
				lAdditionalDetailsQueryParam.add(lShipmentItemNumber);
				List<HashMap<String, Object>> lAdditionalDetailsDataList = lmDataAccessObject.fetchValues(lAdditionalDetailsQuery,
						lAdditionalDetailsQueryParam);
				if (StringUtils.isNotEmpty(lAdditionalDetailsDataList)) {
					HashMap<String, Object> lAdditionalDetailsData = lAdditionalDetailsDataList.get(0);
					if (lAdditionalDetailsData.get("additional_details") != null) {
						JSONObject lAdditionDetailsJson = new JSONObject(lAdditionalDetailsData.get("additional_details").toString());
						if(lAdditionDetailsJson.has("svcDetails") && lAdditionDetailsJson.get("svcDetails") != null && !JSONUtility.isValueBlank(lAdditionDetailsJson, "svcDetails")) {
							JSONObject lSVCDetailsJson = new JSONObject(lAdditionDetailsJson.get("svcDetails").toString());
							if (lSVCDetailsJson.has("svc_doc_url"))
								lSVCRequestDocPath = lSVCDetailsJson.getString("svc_doc_url");
						}
					}
				}
			}
			if (StringUtils.isNotBlank(lSVCRequestDocPath)) {
				File lPdfFile = new File(lSVCRequestDocPath);
				boolean isFileExists = lPdfFile.exists();
				if (isFileExists) {
					lResponse = Response.ok((Object) lPdfFile);
					lResponse.header("Content-Disposition", "attachment; " + lPdfFile);
					return lResponse.build();
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getSVCDocument :: ", e);
			lResponse = Response.serverError();
			return lResponse.build();
		}
		lResponse = Response.status(404);
		return lResponse.build();
	}
	//GEMFMT-2432 starts
	@Override
	public JSONObject getUninvoicedShipmentDetails(String pInputJson) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getUninvoicedShipmentDetails : %s", pInputJson);
		JSONObject lResponse = new JSONObject();
		Boolean lIncidentRaised = false;
		try {
			JSONObject lInputJson = new JSONObject(pInputJson);
			String lOrganizationId = lInputJson.optString("organization_id");
			int lStart = lInputJson.optInt("start");
			int lPageSize = lInputJson.optInt("page_size");
			Boolean lDownloadCsv = lInputJson.optBoolean("download_csv");
			if (lPageSize == 0 || lStart == 0) {
				throw new SystemException("Invalid/Missing start and page size");
			}
			if(lOrganizationId != null && !lOrganizationId.isEmpty()) {
				String lContractNumbersQuery = QueryHelper.getQueryByName("select_orders_by_organization_id");
				List<String> lInputParamas = new ArrayList<>();
				lInputParamas.add(lOrganizationId);
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lContractNumbersQuery,
						lInputParamas);

				JSONArray dataList = new JSONArray();
				if (CollectionUtils.isNotEmpty(lDataList)) {
					for (HashMap<String, Object> lData : lDataList) {
						lIncidentRaised = this.isIncidentRaised(lData.get("contract_number").toString());
						if(!lIncidentRaised) {
						JSONObject data = new JSONObject(lData);
						dataList.put(data);
						}
					}
					JSONObject lResultData = this.getShipmentDetails(dataList, lStart, lPageSize, lDownloadCsv);
					lResponse.put(WorkflowConstants.DATA, lResultData);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.ERR_NO_DATA_AVAILABLE);
				}
			}
		} catch(Exception e) {
			LOGGER.fatal("Excpetion in getUninvoicedShipmentDetails : ", e);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
		}
		return lResponse;
	}
	
	private JSONObject getShipmentDetails(JSONArray pDataList, int pStart, int pPageSize, boolean pDownloadCsv) throws JSONException, SystemException, ParseException {
		JSONObject lResponse = new JSONObject();
		String lUninvoicedShipmentPartialQuery = QueryHelper
				.getQueryByName("select_uninvoiced_shipment_by_organization_id");
		String lCountUninvoicedShipmentPartialQuery = "SELECT COUNT(1) as total_count FROM (";
		final StringBuilder lUninvoicedShipmentQuery = new StringBuilder(50);
		final StringBuilder lCountUninvoicedShipmentQuery = new StringBuilder(50);
		lUninvoicedShipmentQuery.append(lUninvoicedShipmentPartialQuery);
		lCountUninvoicedShipmentQuery.append(lCountUninvoicedShipmentPartialQuery);
		LocalDate lCurrentDate = LocalDate.now();
		String lFormattedOrderDate;
		SimpleDateFormat lOrderDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

		Boolean lIsDataUpdated = false;
		String lOrderDate = "";
		HashMap<String, String> lOrderDateMap = new HashMap<>();
		StringBuilder lFetchContractNumberQuery = new StringBuilder(50);
		StringBuilder lUninvoicedShipmentWhereQuery = new StringBuilder(50);
		lUninvoicedShipmentWhereQuery.append("AND s.parentShipmentNumber = ? and si.expected_delivery_date < ? and si.dispatchedQty < si.quantity group by s.contract_number, oi.id, oi.title, si.unitPriceValue, c.consignee_arx_id, s.shipment_number");
		lFetchContractNumberQuery.append("(");
		String lContractNumber = "";
		for (int i = 0; i < pDataList.length(); i++) {
			JSONObject lData = pDataList.getJSONObject(i);
			lFetchContractNumberQuery.append("'");
			lContractNumber = lData.optString("contract_number");
			lOrderDate = lData.optString("order_date");
			lOrderDateMap.put(lContractNumber, lOrderDate);
			lFetchContractNumberQuery.append(lContractNumber);
			if (i == pDataList.length() - 1) {
				lFetchContractNumberQuery.append("'");
			} else {
				lFetchContractNumberQuery.append("',");
			}
		}
		lFetchContractNumberQuery.append(") ");
		lUninvoicedShipmentQuery.append(lFetchContractNumberQuery);
		lUninvoicedShipmentQuery.append(lUninvoicedShipmentWhereQuery);
		lCountUninvoicedShipmentQuery.append(lUninvoicedShipmentQuery);
		lCountUninvoicedShipmentQuery.append(" ) a;");
		List<String> lInputParamas = new ArrayList<>();
		lInputParamas.add("-1");
		lInputParamas.add(lCurrentDate.minusDays(Long.parseLong(ConfigReader.getProperty("BULK_UPLOAD_CUTOFF_DAYS"))).toString());
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		List<HashMap<String, Object>> lCount = lmDataAccessObject.fetchValues(lCountUninvoicedShipmentQuery.toString(),
				lInputParamas);
		if(pDownloadCsv)
			pPageSize = Integer.parseInt(lCount.get(0).get("total_count").toString());
		lUninvoicedShipmentQuery.append(" limit ").append(pStart - 1).append(",").append(pPageSize);
		
		List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lUninvoicedShipmentQuery.toString(),
				lInputParamas);
		JSONArray dataList = new JSONArray();
		if (CollectionUtils.isNotEmpty(lDataList)) {
			for (HashMap<String, Object> lData : lDataList) {
				JSONObject data = new JSONObject(lData);
				if (lOrderDateMap.containsKey(data.optString("contract_number"))) {
					lFormattedOrderDate = new SimpleDateFormat("dd-MM-yyyy").format(lOrderDateFormat
							.parse(lOrderDateMap.get(data.optString("contract_number")).replace(".0", "")));
					data.put("order_date", lFormattedOrderDate);
				}
				if (data.has("contract_number") && data.get("contract_number") != null
						&& !JSONUtility.isValueBlank(data, "contract_number") && data.has("consignee_arx_id")
						&& data.get("consignee_arx_id") != null && !JSONUtility.isValueBlank(data, "consignee_arx_id")
						&& data.has("orderItemId") && data.get("orderItemId") != null
						&& !JSONUtility.isValueBlank(data, "orderItemId")) {
					lIsDataUpdated = this.isOrderUpdated(data.optString("contract_number"),
							data.optString("consignee_arx_id"), data.optString("orderItemId"));
				}
				data.put("isDataUpdated", lIsDataUpdated);
				dataList.put(data);
			}
		}
		lResponse.put("list", dataList);
		lResponse.put("total_count", lCount.get(0).get("total_count"));
		return lResponse;
	}
	
	private Boolean isOrderUpdated(String pContractNumber, String pConsigneeArxId, String pOrderitemId) throws SystemException {
		Boolean lOderUpdated = false;
		String lUpdatedOrderQuery = QueryHelper.getQueryByName("select_order_updated");
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		List<String> lInputParamas = new ArrayList<>();
		lInputParamas.add(pContractNumber);
		lInputParamas.add(pConsigneeArxId);
		lInputParamas.add(pOrderitemId);
		List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lUpdatedOrderQuery,
				lInputParamas);
		if(CollectionUtils.isNotEmpty(lDataList) && lDataList.get(0).get("contract_number").equals(pContractNumber) ) {
			lOderUpdated = true;
		}
		return lOderUpdated;
	}
	
	private Boolean isIncidentRaised(String pContractNumber) throws JSONException, SystemException {

		final JSONObject lInputJson = new JSONObject();
		lInputJson.put(LiteralConstants.ORDER_NO, pContractNumber);
		Boolean lIncidentRaised = false;

		final ClientResponse response = WebServiceUtil.getClientResponse(
				ConfigReader.getProperty("RAISED_INCIDENT_API"), lInputJson.toString(), MediaType.APPLICATION_JSON);

		JSONObject lResponseJSON = new JSONObject(response.getEntity(String.class));
		if (response.getStatus() == Status.OK.getStatusCode()) {
			if (lResponseJSON.has("INCIDENT_EXISTS") && lResponseJSON.get("INCIDENT_EXISTS") != null) {
				lIncidentRaised = (Boolean) lResponseJSON.get("INCIDENT_EXISTS");
			}
		} else {
			throw new SystemException(WorkflowConstants.FAILURE);
		}

		return lIncidentRaised;
	}
	
	@Override
	public JSONObject getViewShipmentDetails(String pContractNumber, String pOrderItemId, String pConsigneeArxId) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getViewShipmentDetails : OrderItemId : %s", pOrderItemId);
		JSONObject lResponse = new JSONObject();
		try {
				String lViewDataQuery = QueryHelper.getQueryByName("select_view_details_by_order_item_id");
				List<String> lInputParamas = new ArrayList<>();
				lInputParamas.add(pContractNumber);
				lInputParamas.add(pOrderItemId);
				lInputParamas.add(pConsigneeArxId);
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lViewDataQuery,
						lInputParamas);
					
					if(CollectionUtils.isNotEmpty(lDataList)) {
					JSONObject data = new JSONObject(lDataList.get(0));
					JSONObject resultData = new JSONObject();
					resultData.put("id",
							EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(
									data.get("id").toString(),
									ConfigReader.getProperty("FMT_SECRET_KEY"))));
					resultData.put("contract_number", data.optString("contract_number"));
					resultData.put("order_item_id", data.optString("order_item_id"));
					resultData.put("reason", data.optString("reason"));
					String order_details=data.optString("order_details");
					JSONObject convertJsonObj = new JSONObject(order_details);
						resultData.put("received_payment_amount", convertJsonObj.optString("received_payment_amount"));
				
						resultData.put("comments", convertJsonObj.optString("comments"));
						resultData.put("pending_shipment_status", convertJsonObj.optString("pending_shipment_status"));
						if(StringUtils.isNotBlank(convertJsonObj.optString("payment_proof_doc"))) {
							resultData.put("payment_proof_doc", true);	
						}else {
							resultData.put("payment_proof_doc", false);
						}
						resultData.put("balance_qty_status", convertJsonObj.optString("balance_qty_status"));
						resultData.put("received_payment_date", convertJsonObj.optString("received_payment_date"));
					
						resultData.put("accepted_qty_invoice_amount", convertJsonObj.optString("accepted_qty_invoice_amount"));
						resultData.put("qty_accepted_by_buyer", convertJsonObj.optString("qty_accepted_by_buyer"));
						resultData.put("invoice_date", convertJsonObj.optString("invoice_date"));
					lResponse.put(WorkflowConstants.DATA, resultData);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.ERR_NO_DATA_AVAILABLE);
				}
		} catch(Exception e) {
			LOGGER.fatal("Excpetion in getViewShipmentDetails : ", e);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
		}
		return lResponse;
	}
	
	@Override
	public Response getPdfForbulkPayment(String pBulkPaymentId) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getPdfForbulkPayment : %s", pBulkPaymentId);
		ResponseBuilder lResponse;
		final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		String bulkPaymentOrderPath="";
		try {
			final String lBulkPaymentId = AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(pBulkPaymentId),
					ConfigReader.getProperty("FMT_SECRET_KEY"));
			final String lBulkPayementDocumentQuery = QueryHelper
					.getQueryByName("select_bulk_payment_path_by_id");
			final List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(lBulkPaymentId);
			final List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lBulkPayementDocumentQuery,
					lQueryParam);
			if (StringUtils.isNotEmpty(lDataList)) {
				final HashMap<String, Object> lResultRow = lDataList.get(0);
				if (lResultRow.get("order_details") != null) {
					JSONObject convertJsonObj = new JSONObject(lResultRow.get("order_details").toString());
					if(convertJsonObj.has("payment_proof_doc")){
						bulkPaymentOrderPath=convertJsonObj.getString("payment_proof_doc");
					}
					if (StringUtils.isNotBlank(bulkPaymentOrderPath)) {
						final File lPdfFile = new File(bulkPaymentOrderPath);
						final boolean isFileExists = lPdfFile.exists();
						if (isFileExists) {
							lResponse = Response.ok((Object) lPdfFile);
							lResponse.header(LiteralConstants.CONTENT_DISPOSITION, "attachment; " + lPdfFile);
							return lResponse.build();
						}
					}
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getPdfForbulkPayment :: ", e);
			lResponse = Response.serverError();
			return lResponse.build();
		}
		lResponse = Response.status(404);
		return lResponse.build();
	}
	
	public JSONObject updatePendingOrder(String pOrderDetails) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in updatePendingOrder :: pOrderDetails :: " + pOrderDetails);
		}
		JSONObject lResponse = new JSONObject();
		List<String> lQueryParams = new ArrayList<String>();
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		TransactionManager lTransactionManager = new TransactionManager();
		try {
			lTransactionManager.begin();
			JSONObject lOrderDetails = new JSONObject(pOrderDetails);
			String lQuery = QueryHelper.getQueryByName("insert_bulk_order_update");
			if(lOrderDetails != null ||  lOrderDetails.length() != 0) {
				if( lOrderDetails.has("contract_number") && StringUtils.isNotBlank(lOrderDetails.getString("contract_number")) 
						&& lOrderDetails.getString("contract_number") != JSONObject.NULL) {
					lQueryParams.add(lOrderDetails.getString("contract_number"));
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Contract number not found");
					return lResponse;
				}
				if( lOrderDetails.has("parent_shipment") && StringUtils.isNotBlank(lOrderDetails.getString("parent_shipment")) 
						&& lOrderDetails.getString("parent_shipment") != JSONObject.NULL) {
					lQueryParams.add(lOrderDetails.getString("parent_shipment"));
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "parent shipment number not found"); // we can also fetch this from getOrder
					return lResponse;
				}
				if( lOrderDetails.has("order_item_id") && StringUtils.isNotBlank(lOrderDetails.getString("order_item_id")) 
						&& lOrderDetails.getString("order_item_id") != JSONObject.NULL) {
					lQueryParams.add(lOrderDetails.getString("order_item_id"));
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "parent shipment number not found"); // we can also fetch this from getOrder
					return lResponse;
				}
				if( lOrderDetails.has("consignee_arx_id") && StringUtils.isNotBlank(lOrderDetails.getString("consignee_arx_id")) 
						&& lOrderDetails.getString("consignee_arx_id") != JSONObject.NULL) {
					lQueryParams.add(lOrderDetails.getString("consignee_arx_id"));
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "parent shipment number not found"); // we can also fetch this from getOrder
					return lResponse;
				}
				if( lOrderDetails.has("order_type") && StringUtils.isNotBlank(lOrderDetails.getString("order_type")) 
						&& lOrderDetails.getString("order_type") != JSONObject.NULL) {
					lQueryParams.add(lOrderDetails.getString("order_type"));
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order type not found");
					return lResponse;
				}
				JSONObject lOrderUpdateDetails = new JSONObject(); // Details provided by seller for updating order
				lOrderUpdateDetails.put("pending_shipment_status", lOrderDetails.optString("pending_shipment_status"));
				lOrderUpdateDetails.put("qty_accepted_by_buyer", lOrderDetails.optString("qty_accepted_by_buyer"));
				lOrderUpdateDetails.put("invoice_date", lOrderDetails.optString("invoice_date"));
				lOrderUpdateDetails.put("accepted_qty_invoice_amount", lOrderDetails.optString("accepted_qty_invoice_amount"));
				lOrderUpdateDetails.put("received_payment_amount", lOrderDetails.optString("received_payment_amount"));
				lOrderUpdateDetails.put("received_payment_date", lOrderDetails.optString("received_payment_date"));
				lOrderUpdateDetails.put("payment_proof_doc", lOrderDetails.optString("payment_proof_doc"));
				lOrderUpdateDetails.put("balance_qty_status", lOrderDetails.optString("balance_qty_status"));
				lOrderUpdateDetails.put("comments", lOrderDetails.optString("comments"));
				lQueryParams.add(lOrderUpdateDetails.toString());
				lQueryParams.add(lOrderDetails.optString("reason"));
				int lAddedRow = lMDataAccessObject.executeUpdate(lQuery, lQueryParams);
				if (lAddedRow == 1) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Details saved successfully");
				} else {
					throw new SystemException("Error while inserting data in 'bulk_order_update' table", new Throwable());
				}
				lTransactionManager.commit();
			}

		} catch (Exception e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
				LOGGER.fatal("Exception in updatePendingOrder :: ", e);
			} catch (JSONException e1) {
				LOGGER.fatal("JSON Exception in updatePendingOrder :: ", e);
			}
			finally {
				try {
					lTransactionManager.rollback();
				} catch(Exception e1) {
					LOGGER.fatal("Failed to rollback transaction in updatePendingOrder", e);
				}
			}
		}
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("leaving updatePendingOrder :: lResponse :: " + lResponse);
		
		return lResponse;
	}
	
	public JSONObject getPendingCracOrders(String pRequest) throws ParseException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getPendingCracOrders");
		}
		JSONObject lResponse = new JSONObject();
		JSONArray lResponseList = new JSONArray();
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		JSONObject lRequestJson = null;
		String lOrganisationId = null;
		Boolean lIsDataUpdated = false;
		Boolean lIncidentRaised = false;
		Boolean lDownloadCsv = lResponse.optBoolean("download_csv");
		String lFormattedOrderDate;
		final StringBuilder lCountQuery = new StringBuilder(50);
		final StringBuilder lSelectPendingCracOrders = new StringBuilder(50);
		String lPartialCountQuery = "SELECT COUNT(1) as total_count FROM (";
		lCountQuery.append(lPartialCountQuery);
		int lStart = 0;
		int lPageSize = 0;
		SimpleDateFormat lOrderDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		try {
			if (pRequest != null && !pRequest.isEmpty()) {
				lRequestJson = new JSONObject(pRequest);
			}
			if (lRequestJson != null && lRequestJson.has("organization_id") && !lDownloadCsv) {
				lOrganisationId = lRequestJson.getString("organization_id");
				lStart = lRequestJson.optInt("start");
				lPageSize = lRequestJson.optInt("page_size");
				if (lPageSize == 0 || lStart == 0) {
					throw new SystemException("Invalid/Missing start and page size");
				}
			}
			String lQuery = QueryHelper.getQueryByName("get_pending_crac_orders");
			lSelectPendingCracOrders.append(lQuery);
			lCountQuery.append(lQuery);
			lCountQuery.append(" ) a;");
			
			List<String> lParamList = new ArrayList<>();
			lParamList.add(lOrganisationId);
			List<HashMap<String, Object>> lCount = lmDataAccessObject.fetchValues(lCountQuery.toString(), lParamList);
			if(lDownloadCsv)
			{
				lPageSize = Integer.parseInt(lCount.get(0).get("total_count").toString());
			}
			lSelectPendingCracOrders.append(" order BY s.contract_number DESC limit ").append(lStart-1).append(",").append(lPageSize);
			List<HashMap<String, Object>> listResult = lmDataAccessObject.fetchValues(lSelectPendingCracOrders.toString(), lParamList);
			if (StringUtils.isNotEmpty(listResult)) {
				for (HashMap<String, Object> lResultRow : listResult) {
					JSONObject lData = new JSONObject();
					lIncidentRaised = this.isIncidentRaised(lResultRow.get("contract_number").toString());
					if (!lIncidentRaised) {

						lFormattedOrderDate = new SimpleDateFormat("dd-MM-yyyy").format(
								lOrderDateFormat.parse(lResultRow.get("createOn").toString().replace(".0", "")));

						lData.put("contractNumber", lResultRow.get("contract_number"));
						lData.put("shipmentNumber", lResultRow.get("shipment_number"));
						lData.put("consigneeArxId", lResultRow.get("consignee_arx_id"));
						lData.put("consigneeName", lResultRow.get("consignee_name"));
						lData.put("orderItemId", lResultRow.get("id"));
						lData.put("orderItemTitle", lResultRow.get("title"));
						lData.put("totalQuantity", lResultRow.get("quantity"));
						lData.put("totalValue", lResultRow.get("totalValue"));
						lData.put("createOn", lFormattedOrderDate);
						lData.put("gemInvoiceNo", lResultRow.get("gemInvoiceNo"));
						lData.put("cracDate", lResultRow.get("crac_date"));
						lData.put("cracQty", lResultRow.get("crac_qty"));
						if (lResultRow.containsKey("contract_number") && lResultRow.get("contract_number") != null
								&& !lResultRow.get("contract_number").toString().isEmpty()
								&& lResultRow.containsKey("consignee_arx_id")
								&& lResultRow.get("consignee_arx_id") != null
								&& !lResultRow.get("consignee_arx_id").toString().isEmpty()
								&& lResultRow.containsKey("id") && lResultRow.get("id") != null
								&& !lResultRow.get("id").toString().isEmpty()) {
							lIsDataUpdated = this.isOrderUpdated(lResultRow.get("contract_number").toString(),
									lResultRow.get("consignee_arx_id").toString(), lResultRow.get("id").toString());
						}
						lData.put("isDataUpdated", lIsDataUpdated);
						lResponseList.put(lData);
					}
				}
			}
			lResponse.put("list", lResponseList);
			lResponse.put("total_count", lCount.get(0).get("total_count"));
		} catch (SystemException | JSONException e) {
			e.printStackTrace();
		}
		
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("leaving getPendingCracOrders :: lResponse :: " + lResponseList);
		return lResponse;
	}
	
	/* START changes for GEMFMT-2234 */
	public JSONObject bulkUploadByBuyer(String pRequest) {
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lRequest = new JSONObject(pRequest);
			if(lRequest.has("contract_number") && !lRequest.isNull("contract_number") && !lRequest.getString("contract_number").isEmpty()) {
				OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
				Order lOrder = orderServiceImpl.getOrder(lRequest.getString("contract_number"));
				if(lOrder != null) {
					JSONArray lConsignees = lRequest.getJSONArray("consignees");
					for(int i=0; i < lConsignees.length(); i++) {
						JSONObject lConsignee = lConsignees.getJSONObject(i);
						if(lConsignee.has("shipments") && !lConsignee.isNull("shipments") && lConsignee.has("post_id") && lConsignee.has("arx_id")) {
							JSONArray lShipments = lConsignee.getJSONArray("shipments");
							for(int j=0; j < lShipments.length(); j++) {
								JSONObject lShipmentJson = lShipments.getJSONObject(j);
								if(!lShipmentJson.has("shipment_number") && lShipmentJson.isNull("shipment_number") && !lShipmentJson.getString("shipment_number").isEmpty()) {
									lResponse = this.createDummyInvoice( this.getShipmentObject(lRequest, lRequest.getString("contract_number"), lConsignee.getString("post_id")) );
								}
								if(lShipmentJson.has("prc_id") && !lShipmentJson.isNull("prc_id") && !lShipmentJson.getString("prc_id").isEmpty()) {
									// Method for performing PRC.
									this.shipmentReceived( this.getShipmentObject(lRequest, lRequest.getString("contract_number"), lConsignee.getString("post_id")) );
								}
								if(lShipmentJson.has("crac_id") && !lShipmentJson.isNull("crac_id") && !lShipmentJson.getString("crac_id").isEmpty()) {
									this.shipmentAccepted( this.getShipmentObject(lRequest, lRequest.getString("contract_number"), lConsignee.getString("post_id")) );
								}
							}
						}
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order id not found");
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid request : Contract number not found");
			}
		} catch (JSONException e) {
			LOGGER.fatal("JSONException ShipmentServiceImpl bulkUploadByBuyer ", e);
		} catch (SystemException sysEx) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, sysEx.getMessage());
			} catch (JSONException e) {
				LOGGER.fatal("JSONException in ShipmentServiceImpl bulkUploadByBuyer ", e);
			}
			LOGGER.fatal("SystemException in ShipmentServiceImpl bulkUploadByBuyer :: ", sysEx);
			sysEx.printStackTrace();
		}
		return lResponse;
	}
	/* END changes for GEMFMT-2234 */
	
	private Shipment getShipmentObject( JSONObject pRequest, String pContractNumber, String pPostId) {
		Shipment lShipment = null;
		JSONObject lShipmentJson = new JSONObject();
		try {
			lShipmentJson.put("order_number", pContractNumber);
			lShipmentJson.put("post_id", pPostId);
			if(pRequest.has("shipment_number")) {
				lShipmentJson.put("number", pRequest.getString("shipment_number"));
				if(pRequest.has("prc_id")) {
					lShipmentJson.put("prc_id", pRequest.getString("prc_id"));
				}
				if(pRequest.has("crac_id")) {
					lShipmentJson.put("crac_id", pRequest.getString("crac_id"));
					lShipmentJson.put("crac_doc_url", pRequest.has("crac_doc_url") ? pRequest.getString("crac_doc_url") : "");
					lShipmentJson.put("verification_date", pRequest.has("acceptance_date") ? pRequest.getString("acceptance_date") : "");
				}
				lShipmentJson.put("receivedDateTime", pRequest.has("received_date") ? pRequest.getString("received_date") : "");
				lShipmentJson.put("mkp_shipment_id", pRequest.has("mkp_shipment_id") ? pRequest.getString("mkp_shipment_id") : "");
			}else {
				lShipmentJson.put("sellerInvoiceNo", pRequest.getString("seller_invoice_number"));
				lShipmentJson.put("invoiceDate", pRequest.has("invoice_date") ? pRequest.getString("invoice_date") : "");
				JSONObject lTotal = new JSONObject();
				lTotal.put("value", pRequest.getString("total_value"));
				lTotal.put("currency", "INR");
				lShipmentJson.put("total", lTotal);
				lShipmentJson.put("paymentType", pRequest.has("payment_type") ? pRequest.getString("payment_type") : "");
				lShipmentJson.put("supplyType", pRequest.has("supply_type") ? pRequest.getString("supply_type") : "");
			}
			JSONArray lShipmentItemsJson = new JSONArray();
			JSONArray lShipmentItems = pRequest.getJSONArray("shipment_items");
			for(int i = 0; i < lShipmentItems.length(); i++) {
				JSONObject lShipmentItem = lShipmentItems.getJSONObject(i);
				JSONObject lShipmentItemJson = new JSONObject();
				lShipmentItemJson.put("order_item_id", lShipmentItem.getString("order_item_id"));
				if(pRequest.has("shipment_number")) {
					if(pRequest.has("crac_id")) {
						if(lShipmentItem.has("received_qty") && !lShipmentItem.has("prc_id")) {
							lShipmentItemJson.put("receivedQty", Integer.parseInt(lShipmentItem.getString("received_qty")));
						}
						lShipmentItemJson.put("acceptedQty", Integer.parseInt(lShipmentItem.getString("accepted_qty")));
						lShipmentItemJson.put("rejectedQty", Integer.parseInt(lShipmentItem.getString("rejected_qty")));
						lShipmentItemJson.put("reason", lShipmentItem.has("reason") ? lShipmentItem.getString("reason") : "bulk upload crac");
						lShipmentItemJson.put("inspected_by", lShipmentItem.has("inspected_by") ? lShipmentItem.getString("inspected_by") : "");
						lShipmentItemJson.put("agency_name", lShipmentItem.has("agency_name") ? lShipmentItem.getString("agency_name") : "");
						lShipmentItemJson.put("inspection_cert_no", lShipmentItem.has("inspection_cert_no") ? lShipmentItem.getString("inspection_cert_no") : "");
						lShipmentItemJson.put("date_of_inspection", lShipmentItem.has("date_of_inspection") ? lShipmentItem.getString("date_of_inspection") : "");
					}
					if(pRequest.has("prc_id")) {
						lShipmentItemJson.put("receivedQty", Integer.parseInt(lShipmentItem.getString("received_qty")));
					}
				} else {
					lShipmentItemJson.put("deliverySlotId", lShipmentItem.has("slot_id") ? lShipmentItem.getString("slot_id") : "");
					lShipmentItemJson.put("receivedQty", Integer.parseInt(lShipmentItem.getString("received_qty")));
					JSONObject lAdditionalDetails = new JSONObject();
					lAdditionalDetails.put("taxable_amount", Float.parseFloat(lShipmentItem.getString("taxable_amount")));
					lAdditionalDetails.put("tax_rate", Integer.parseInt(lShipmentItem.getString("tax_rate")));
					lAdditionalDetails.put("cess_amount", Float.parseFloat(lShipmentItem.getString("cess_amount")));
					lShipmentItemJson.put("additionalDetails", lAdditionalDetails);
					JSONObject lUnitPrice = new JSONObject();
					lUnitPrice.put("value", lShipmentItem.getString("unit_price"));
					lUnitPrice.put("currency", lShipmentItem.getString("INR"));
					lShipmentItemJson.put("unitPrice", lUnitPrice);
					lShipmentItemJson.put("freight", lShipmentItem.getJSONObject("freight"));
				}
				lShipmentItemsJson.put(lShipmentItemJson);
			}
			lShipmentJson.put("shipment_items", lShipmentItemsJson);
			lShipment = (Shipment) StringUtils.convertJsonToEntity(lShipmentJson.toString(), Shipment.class);
		} catch (JSONException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (SystemException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return lShipment;
	}
	
	@SuppressWarnings({ "unchecked", "rawtypes" })
	private JSONObject createDummyInvoice( Shipment pShipment) {
		JSONObject lResponse = new JSONObject();
		LoggerUtility.printDebugLog(LOGGER, "Entering in shipmentDispatch :: pShipment :: %s", pShipment);
		IShipmentService shipmentService = new ShipmentServiceImpl();
		ServiceUtil lServiceUtil = ServiceUtil.getInstance();
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		SystemException systemException = new SystemException("500", "");
		TransactionManager lTransactionmanager = new TransactionManager();
		String lInvoiceType = pShipment.getInvoice_type();
		try {
			if(!WorkflowConstants.RECTIFICATION.equalsIgnoreCase(lInvoiceType)) {
				final File lFile = new File(pShipment.getSeller_invoice_document_path());
				if(!lFile.exists()) {
		            LOGGER.fatal("ShipmentServiceImpl :: shipmentDispatch:: File not present at :: Order_number() :: " +
		                    pShipment.getOrder_number()+ " :: Seller_invoice_document_path :: " + pShipment.getSeller_invoice_document_path());
		            lResponse.put("is_file_present", false);
		            return lResponse;
		        }
			}
			lResponse.put("is_file_present", true);
			lTransactionmanager.begin();
			lConnection = lServiceUtil.getConnection();
			lmDataAccessObject.setConnection(lConnection);
			
			String lStrInsertShipment = QueryHelper.getQueryByName("insert_shipment_for_shipmentDispatch");
			String lStrInsertShipmentItem = QueryHelper.getQueryByName("insert_shipmentItem_for_shipmentDispatch");

			String selectParentShipmentForUpdate = QueryHelper.getQueryByName("select_shipment_forupdate");
			List<String> listParentShipmentForUpdate = new ArrayList<>();
			listParentShipmentForUpdate.add(pShipment.getParentShipmentNumber());
			lmDataAccessObject.fetchValues(selectParentShipmentForUpdate, listParentShipmentForUpdate);			

			String selectOrderItemForUpdate = QueryHelper.getQueryByName("select_orderitem_forupdate");
			List<String> listOrderItemForUpdate = new ArrayList<>();
			listOrderItemForUpdate.add(pShipment.getOrder_number());
			lmDataAccessObject.fetchValues(selectOrderItemForUpdate, listOrderItemForUpdate);

			String selectShipmentItemForUpdate = QueryHelper.getQueryByName("select_shipmentitem_forupdate");
			List<String> listShipmentItemForUpdate = new ArrayList<>();
			listShipmentItemForUpdate.add(pShipment.getParentShipmentNumber());
			lmDataAccessObject.fetchValues(selectShipmentItemForUpdate, listShipmentItemForUpdate);		

			String parentShipmentNumber = pShipment.getParentShipmentNumber(); 
			Shipment lDbParentShipment = shipmentService.getShipmentByNumber(parentShipmentNumber);
			List<ShipmentItem> lDbListParentShipmentItem = lDbParentShipment.getShipment_items();
			
			if (pShipment.getPost_id() == null || pShipment.getPost_id().equalsIgnoreCase("")) {
				SystemException lSystemException = new SystemException("236", new Throwable());
				systemException.addException(lSystemException);
			}

			if (pShipment.getParentShipmentNumber() == null
					|| pShipment.getParentShipmentNumber().equalsIgnoreCase("")) {
				SystemException lSystemException = new SystemException("237", new Throwable());
				systemException.addException(lSystemException);
			}

			if (pShipment.getOrder_number() == null || pShipment.getOrder_number().equalsIgnoreCase("")) {
				SystemException lSystemException = new SystemException("238", new Throwable());
				systemException.addException(lSystemException);
			}
			
			if (pShipment.getSellerInvoiceNo() == null || pShipment.getSellerInvoiceNo().equalsIgnoreCase("")) {
				SystemException lSystemException = new SystemException("239", new Throwable());
				systemException.addException(lSystemException);
			} else if (pShipment.getSellerInvoiceNo().length() > 16) {
				SystemException lSystemException = new SystemException("1217", new Throwable());
				systemException.addException(lSystemException);
			} else if (!StringUtils.doValidateByRegex(pShipment.getSellerInvoiceNo(),
					WorkflowConstants.GEM_SELLER_INVOICE_REGEX)) {
				SystemException lSystemException = new SystemException("1217", new Throwable());
				systemException.addException(lSystemException);
			} else {
				Order lDbOrder = null;
				OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
				lDbOrder = orderServiceImpl.getOrder(pShipment.getOrder_number());
				int lInvoiceNoCount = this.getSellerInvoiceCountForCurrentFinancialYear(
						lDbOrder.getSeller().getOrganizationId(), pShipment.getInvoiceDate(),
						pShipment.getSellerInvoiceNo());
				final List<ShipmentItem> lShippedItemList = pShipment.getShipment_items();
				final List<OrderItem> lOrderItemsList = lDbOrder.getOrder_items();
				for (final ShipmentItem lShippedItem : lShippedItemList) {
					for (final OrderItem lOrderitem : lOrderItemsList) {
						if (lShippedItem.getOrder_item_id().equalsIgnoreCase(lOrderitem.getItemId())
								&& !lOrderitem.isPvcEnable()
								&& (lShippedItem.getUnitPrice().getValue()
										.compareTo(lOrderitem.getUnitPrice().getValue()) != 0)
								&& !lShippedItem.getAdditionalDetails().contains("svc_details")) {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "You can't change value of unit price");
							return lResponse;
						}
					
				  }
				}	
				if (!lInvoiceType.equalsIgnoreCase("RECTIFICATION") && lInvoiceNoCount > 0) {
					SystemException lSystemException = new SystemException("1217", new Throwable());
					systemException.addException(lSystemException);
				}
				if (lInvoiceType.equalsIgnoreCase("RECTIFICATION")) {
					pShipment.setSeller_invoice_document_path(lDbParentShipment.getSeller_invoice_document_path());
					pShipment.setSeller_shipment_invoice_doc_name(
							lDbParentShipment.getSeller_shipment_invoice_doc_name());
					pShipment.setParentGemInvoiceNo(lDbParentShipment.getGemInvoiceNo());
				}
			}

			if (pShipment.getInvoiceDate() == null) {
				SystemException systemExceptionStatus = new SystemException("240", new Throwable());
				systemException.addException(systemExceptionStatus);
			}

			if (pShipment.getShipped_at() == null) {
				SystemException systemExceptionStatus = new SystemException("241",
						"Invalid ShipedAt in Shipment Dispatched");
				systemException.addException(systemExceptionStatus);
			}

			if (pShipment.getDispatchMode() == null || pShipment.getDispatchMode().equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("243",
						"Invalid / Missing dispatch mode field");
				systemException.addException(systemExceptionStatus);
			}

			if (pShipment.getAccountDetails() == null || pShipment.getAccountDetails().equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("253",
						"Invalid / Missing bank account field");
				systemException.addException(systemExceptionStatus);
			}

			if (pShipment.getSeller_invoice_document_path() == null
					|| pShipment.getSeller_invoice_document_path().equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("254",
						"Invalid / Missing Seller invoice document path");
				systemException.addException(systemExceptionStatus);
			}

			if (pShipment.getSeller_shipment_invoice_doc_name() == null
					|| pShipment.getSeller_shipment_invoice_doc_name().equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("255",
						"Invalid / Missing Seller invoice document name");
				systemException.addException(systemExceptionStatus);
			}

			BigDecimal shipmentTotalPrice = new BigDecimal(0);
			for (int i = 0; i < pShipment.getShipment_items().size(); i++) {
				// dispatched Quantity Validation
				if (pShipment.getShipment_items().get(i).getQuantity() != null && pShipment.getShipment_items().get(i)
						.getQuantity().compareTo(new BigDecimal(WorkflowConstants.GEM_ZERO)) == -1) {
					SystemException systemExceptionStatus = new SystemException("245",
							"Invalid Order Item Quantity in Shipment Dispatched");
					systemException.addException(systemExceptionStatus);
				}
				boolean isValidOrderItem = false;
				for (int j = 0; j < lDbListParentShipmentItem.size(); j++) {
					BigDecimal shipmentItemTotalValue = new BigDecimal(0);
					if (lDbListParentShipmentItem.get(j).getOrder_item_id()
							.equals(pShipment.getShipment_items().get(i).getOrder_item_id())
							&& lDbListParentShipmentItem.get(j).getExpected_delivery_date().getTime() == pShipment
									.getShipment_items().get(i).getExpected_delivery_date().getTime()) {
						/* START changes for GEMFMT-1517 */
						if (StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getPvcDocumentPath()) || pShipment.getShipment_items().get(i).getAdditionalDetails().contains(WorkflowConstants.SVC_DETAILS)) {
						/* END changes for GEMFMT-1517 */
							shipmentItemTotalValue = pShipment.getShipment_items().get(i).getUnitPrice().getValue()
									.multiply(pShipment.getShipment_items().get(i).getQuantity());
						} else {
							shipmentItemTotalValue = lDbListParentShipmentItem.get(j).getUnitPrice().getValue()
									.multiply(pShipment.getShipment_items().get(i).getQuantity());
						}

						if (pShipment.getShipment_items().get(i).getFreight() != null
								&& (pShipment.getShipment_items().get(i).getFreight().getValue() != null
								|| pShipment.getShipment_items().get(i).getFreight().getValue()
										.compareTo(new BigDecimal(0)) == 1)) {
							shipmentItemTotalValue = shipmentItemTotalValue
									.add(pShipment.getShipment_items().get(i).getFreight().getTotalValue());
						}
						

						shipmentTotalPrice = shipmentTotalPrice.add(shipmentItemTotalValue);
						isValidOrderItem = true;
						/* START changes for GEMFMT-1517 */
						if (!StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getPvcDocumentPath()) && !pShipment.getShipment_items().get(i).getAdditionalDetails().contains(WorkflowConstants.SVC_DETAILS)) {
						/* END changes for GEMFMT-1517 */
							pShipment.getShipment_items().get(i).setUnitPrice(new Amount());
							pShipment.getShipment_items().get(i).getUnitPrice()
									.setValue(lDbListParentShipmentItem.get(j).getUnitPrice().getValue());
							pShipment.getShipment_items().get(i).getUnitPrice()
									.setCurrency(lDbListParentShipmentItem.get(j).getUnitPrice().getCurrency());
						}
						pShipment.getShipment_items().get(i).setTotalPrice(new Amount());
						pShipment.getShipment_items().get(i).getTotalPrice().setValue(shipmentItemTotalValue);
						pShipment.getShipment_items().get(i).getTotalPrice()
								.setCurrency(lDbListParentShipmentItem.get(j).getTotalPrice().getCurrency());

						pShipment.getShipment_items().get(i).setExpected_delivery_date(
								lDbListParentShipmentItem.get(j).getExpected_delivery_date());
						pShipment.getShipment_items().get(i)
								.setOffering_type(lDbListParentShipmentItem.get(j).getOffering_type());

						pShipment.getShipment_items().get(i)
								.setFrieght_intensive(lDbListParentShipmentItem.get(j).isFrieght_intensive());

						BigDecimal parentShipmentItemQty = lDbListParentShipmentItem.get(j).getPendingItemToShip();
						if (pShipment.getInvoice_type().equalsIgnoreCase("NEW") && pShipment.getShipment_items().get(i)
								.getDispatchedQty().compareTo(parentShipmentItemQty) == 1) {
							SystemException systemExceptionStatus = new SystemException("251",
									"Dispatched quantity can not be more than ordered quantity");
							systemException.addException(systemExceptionStatus);
						}
						if (StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getPvcDocumentPath())) {
							BigDecimal lMinUnitPrice = new BigDecimal(WorkflowConstants.GEM_ZERO);
							lMinUnitPrice = lDbListParentShipmentItem.get(j).getUnitPrice().getValue()
									.divide(new BigDecimal(2));
							BigDecimal lMaxUnitPrice = new BigDecimal(WorkflowConstants.GEM_ZERO);
							lMaxUnitPrice = lDbListParentShipmentItem.get(j).getUnitPrice().getValue()
									.multiply(new BigDecimal(2));
							BigDecimal lUnitPrice = pShipment.getShipment_items().get(i).getUnitPrice().getValue();
							if (lUnitPrice.compareTo(lMinUnitPrice) < 0 || lUnitPrice.compareTo(lMaxUnitPrice) > 0) {
								SystemException systemExceptionStatus = new SystemException("1241",
										"Please enter unit price between " + lMinUnitPrice + " and " + lMaxUnitPrice);
								systemException.addException(systemExceptionStatus);
								break;
							}
						}
					}
				}
				
				pShipment.setTotal(new Amount());
				pShipment.getTotal().setValue(shipmentTotalPrice);
				pShipment.getTotal().setCurrency(lDbParentShipment.getTotal().getCurrency());
				//correct item shipped Validation
				if(!isValidOrderItem)
				{
					SystemException systemExceptionStatus = new SystemException("252","Dispatched Invalid Order Item");
					systemException.addException(systemExceptionStatus);
				}
				if(pShipment.getShipment_items().get(i).getOrder_item_id().equals(""))
				{
					SystemException systemExceptionStatus = new SystemException("244","Invalid Order Item Id in Shipment Dispatched");
					systemException.addException(systemExceptionStatus);
				}
				
			}
			
			if(systemException.getListException() != null) {
				JSONObject lExceptionResponse = new JSONObject();
				lExceptionResponse.put(WorkflowConstants.RESPONSE_CODE,WorkflowConstants.FAILURE);
				lExceptionResponse.put("errorCodes", SystemException.getListException(systemException));
				lExceptionResponse.put(WorkflowConstants.RESPONSE_MESSAGE,"Incorrect / incomplete input provided");
				return lExceptionResponse;
			}


			List lShipment = new ArrayList();
			lShipment.add(pShipment.getPost_id());
			lShipment.add(lDbParentShipment.getConsignee_arx_id());
			lShipment.add(pShipment.getOrder_number());
			lShipment.add(pShipment.getParentShipmentNumber());
			lShipment.add(pShipment.getGemInvoiceNo());
			lShipment.add(pShipment.getSellerInvoiceNo());
			lShipment.add(pShipment.getInvoiceDate());
			lShipment.add(pShipment.getDispatchMode());
			lShipment.add(pShipment.getTracking_code());
			lShipment.add(pShipment.getReceivedDateTime());
			lShipment.add(pShipment.getTotal().getValue());//
			lShipment.add(pShipment.getTotal().getCurrency());//
			lShipment.add(pShipment.getInvoiceFileName());
			lShipment.add(pShipment.getShipped_at());
			lShipment.add("");
			lShipment.add("");
			lShipment.add(pShipment.getWfAction());
			lShipment.add("GEMShipment");
			lShipment.add(pShipment.getStageCaption());
			lShipment.add(pShipment.getStatusCaption());
			lShipment.add(pShipment.getTracking_url());
			lShipment.add(pShipment.getShipping_agent_code());
			lShipment.add(pShipment.getBillingAddress());
			lShipment.add(pShipment.getAccountDetails());		

			pShipment.setCreateOn(new Date());
			pShipment.setLastUpdatedOn(new Date());

			lShipment.add(pShipment.getCreateOn());// createdOn 
			lShipment.add(pShipment.getLastUpdatedOn()); // LastUpdated On
			lShipment.add(pShipment.getSeller_invoice_document_path());
			lShipment.add(pShipment.getSeller_shipment_invoice_doc_name());
			lShipment.add(pShipment.getVendorGstinStatus());
			lShipment.add(pShipment.getTredsSellerEligible());
			lShipment.add(pShipment.getTypeOfTransport());
			lShipment.add(pShipment.getTypeOfPackages());
			lShipment.add(pShipment.getNumberOfPackages());
			lShipment.add(pShipment.getOnlineMediumName());
			lShipment.add(pShipment.getInvoice_type());
			JSONObject lAddtionalDetailsJson = new JSONObject();
			lAddtionalDetailsJson.put("is_esign_done", "N");
			if (StringUtils.isNotBlank(pShipment.getPlaceOfSupplyState())) {
				String[] placeOfSupply = pShipment.getPlaceOfSupplyState().split(" / ");
				lAddtionalDetailsJson.put("place_of_supply_state", placeOfSupply[0]);
				lAddtionalDetailsJson.put("place_of_supply_state_code", placeOfSupply[1]);
			}
			if (StringUtils.isNotBlank(pShipment.getPlaceOfSupply()))
				lAddtionalDetailsJson.put("place_of_supply", pShipment.getPlaceOfSupply());
			if (StringUtils.isNotBlank(pShipment.getSupplyType()))
				lAddtionalDetailsJson.put("supply_type", pShipment.getSupplyType());
			if (StringUtils.isNotBlank(pShipment.getPos_Gstin()))
				lAddtionalDetailsJson.put("pos_gstin", pShipment.getPos_Gstin());
			if (StringUtils.isNotBlank(pShipment.geteWayBillDocumentPath()))
				lAddtionalDetailsJson.put("e_way_bill_document_path", pShipment.geteWayBillDocumentPath());
			if (StringUtils.isNotBlank(pShipment.geteWayBillDocumentName()))
				lAddtionalDetailsJson.put("e_way_bill_document_name", pShipment.geteWayBillDocumentName());
			if (StringUtils.isNotBlank(pShipment.getDeclarationType()))
				lAddtionalDetailsJson.put("declaration_type", pShipment.getDeclarationType());
			if (StringUtils.isNotBlank(pShipment.geteInvoiceData())) {
				JSONObject eInvoiceData = new JSONObject(pShipment.geteInvoiceData());
				lAddtionalDetailsJson.put("einvoice_data", eInvoiceData);
			}
			if (StringUtils.isNotBlank(lAddtionalDetailsJson.toString()))
				lShipment.add(lAddtionalDetailsJson.toString());
			else
				lShipment.add("");
			pShipment.setAdditionalDetails(lAddtionalDetailsJson.toString());
			int shipmentNumber = lmDataAccessObject.executeUpdateWithAutoGeneratedKeys(lStrInsertShipment, lShipment);
			if(shipmentNumber == 0)
			{
				throw new SystemException("911","");
			}

			pShipment.setNumber(String.valueOf(shipmentNumber));
			// add GemInvoiceNo start
			String lGemInvoiceNumber = "GEM-" + String.valueOf(shipmentNumber);
			pShipment.setGemInvoiceNo(lGemInvoiceNumber);
			// add GemInvoiceNo end
			pShipment.setEncryptedShipmentNumber(EncryptionUtility.doBase64Encode(
					AESUtility.doEncrypt(String.valueOf(shipmentNumber), ConfigReader.getProperty("FMT_SECRET_KEY"))));
			List<List> lShipmentItems = new ArrayList<List>();
			List lShipmentItem = null;
			
			//GEMFMT-1787
			String lEmptyJson = JSONUtility.getEmptyJSONObject().toString();
			for (int i = 0; i < pShipment.getShipment_items().size(); i++) {
				lShipmentItem = new ArrayList();
				lShipmentItem.add(pShipment.getShipment_items().get(i).getOrder_item_id());
				lShipmentItem.add(shipmentNumber);
				if (StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getHSNCode())) {
					lShipmentItem.add(pShipment.getShipment_items().get(i).getHSNCode());
				} else if (StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getAdditionalDetails())) {
					String lHsnCode = (new JSONObject(pShipment.getShipment_items().get(i).getAdditionalDetails())).optString("product_hsn_code");
					pShipment.getShipment_items().get(i).setHSNCode(lHsnCode);
					lShipmentItem.add(lHsnCode);
				} else {
					lShipmentItem.add("");
				}
				lShipmentItem.add(pShipment.getShipment_items().get(i).getCGST());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getB_sgst().add(pShipment.getShipment_items().get(i).getB_igst())
						.add(pShipment.getShipment_items().get(i).getB_utgst()));
				lShipmentItem.add(pShipment.getShipment_items().get(i).getB_sgst());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getB_igst());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getB_utgst());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getTotalGST());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getCESS());
				if(pShipment.getShipment_items().get(i).getFreight() == null)
				{
					lShipmentItem.add(0.0);
					lShipmentItem.add("INR");
				}
				else
				{
					lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getValue());
					lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getCurrency()); 
				}
				lShipmentItem.add(pShipment.getShipment_items().get(i).getUnitPrice().getValue());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getUnitPrice().getCurrency());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getUnit());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getTotalPrice().getValue());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getTotalPrice().getCurrency());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getQuantity());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getDispatchedQty());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getReceivedQty());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getAcceptedQty());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getRejectedQty());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getRemarks());
				lShipmentItem.add(StringUtils.getDateAsString(pShipment.getShipment_items().get(i).getExpected_delivery_date()));
				lShipmentItem.add(pShipment.getShipment_items().get(i).getOffering_type());
				
				if(pShipment.getShipment_items().get(i).isFrieght_intensive())
				{
					lShipmentItem.add("Y");
				}
				else
				{
					lShipmentItem.add("N");
				}
				
				BigDecimal itemfreightGST = pShipment.getShipment_items().get(i).getFreight().getCGST().add(pShipment.getShipment_items().get(i).getFreight().getSGST_UGST_IGST());
				BigDecimal itemFreightTotalTax = itemfreightGST.add(pShipment.getShipment_items().get(i).getFreight().getCESS());
				BigDecimal itemFreightTotalValue = itemFreightTotalTax.add(pShipment.getShipment_items().get(i).getFreight().getValue());
				
				lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getCGST());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getSGST().add(pShipment.getShipment_items().get(i).getFreight().getIGST())
						.add(pShipment.getShipment_items().get(i).getFreight().getUTGST()));
				lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getSGST());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getIGST());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getUTGST());
				lShipmentItem.add(pShipment.getShipment_items().get(i).getFreight().getCESS());
				lShipmentItem.add(itemfreightGST);
				
				lShipmentItem.add(itemFreightTotalValue);
				lShipmentItem.add(StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getDeliverySlotId())
						? pShipment.getShipment_items().get(i).getDeliverySlotId()
						: null);
				JSONObject lAdditionalDetails = new JSONObject(
						pShipment.getShipment_items().get(i).getAdditionalDetails());
				if (StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getPvcDocumentPath()))
					lAdditionalDetails.put("pvc_document_path",
							pShipment.getShipment_items().get(i).getPvcDocumentPath());
				if (StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getPvcDocumentName()))
					lAdditionalDetails.put("pvc_document_name",
							pShipment.getShipment_items().get(i).getPvcDocumentName());
				if (StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getSvcDocumentPath()))
					lAdditionalDetails.put("svc_document_path",
							pShipment.getShipment_items().get(i).getSvcDocumentPath());
				if (StringUtils.isNotBlank(pShipment.getShipment_items().get(i).getSvcDocumentName()))
					lAdditionalDetails.put("svc_document_name",
							pShipment.getShipment_items().get(i).getSvcDocumentName());
				pShipment.getShipment_items().get(i).setAdditionalDetails(lAdditionalDetails.toString());
				lShipmentItem.add(lAdditionalDetails.toString());
				//GEMFMT-1787
				lShipmentItem.add(lEmptyJson);
				lShipmentItems.add(lShipmentItem);
			}

			int[] updateShipmentItem = lmDataAccessObject.batchExecution(lStrInsertShipmentItem, lShipmentItems);
			for(int k : updateShipmentItem)
			{
				if(k == 0)
				{
					throw new SystemException("912","");
				}
			}
		} catch( JSONException e) {
			
		} catch (SystemException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return lResponse;
	}	
}
