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
						lShipment.setNumber(lResultSet.getString(WorkflowConstants.SHIPMENT_NUMBER));
						lShipment.setEncryptedShipmentNumber(EncryptionUtility.doBase64Encode(AESUtility
								.doEncrypt(lShipment.getNumber(), ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY))));
						lShipment.setConsignee_arx_id(lResultSet.getString(LiteralConstants.CONSIGNEE_ARX_ID));
						lShipment.setPost_id(lResultSet.getString(WorkflowConstants.CONSIGNEE_POST_ID));
						lShipment.setOrder_number(lResultSet.getString(LiteralConstants.CONTRACT_NUMBER));
						lShipment.setParentShipmentNumber(lResultSet.getString("parentShipmentNumber"));
						lShipment.setGemInvoiceNo(lResultSet.getString(WorkflowConstants.DB_GEM_INVOICE_NO));
						lShipment.setSellerInvoiceNo(lResultSet.getString("sellerInvoiceNo"));
						lShipment.setInvoiceDate(lResultSet.getTimestamp(WorkflowConstants.INVOICE_DATE));
						lShipment.setDispatchMode(lResultSet.getString("dispatchMode"));
						lShipment.setTracking_code(lResultSet.getString(LiteralConstants.TRACKING_CODE));
						lShipment.setReceivedDateTime(lResultSet.getTimestamp(LiteralConstants.RECEIVED_DATE_TIME));
						lShipment.setVerification_date(lResultSet.getTimestamp(LiteralConstants.ACCEPTANCE_DATE_TIME));
						lShipment.setTotal(new Amount());
						lShipment.getTotal().setValue(lResultSet.getBigDecimal("shipmentTotalvalue"));
						lShipment.getTotal().setCurrency(lResultSet.getString("shipmentTotalCurrency"));
						lShipment.setWfStage(lResultSet.getString(LiteralConstants.WFSTAGE));
						lShipment.setWfStatus(lResultSet.getString(LiteralConstants.WFSTATUS));
						lShipment.setWfAction(lResultSet.getString(LiteralConstants.WFACTION));
						lShipment.setProject(lResultSet.getString(WorkflowConstants.WF_PROJECT_1));
						lShipment.setStageCaption(lResultSet.getString(LiteralConstants.STAGE_CAPTION));
						lShipment.setStatusCaption(lResultSet.getString(LiteralConstants.STATUS_CAPTION));
						lShipment.setCreateOn(lResultSet.getTimestamp("createdOn"));
						lShipment.setTracking_url(lResultSet.getString(LiteralConstants.TRACKING_URL));
						lShipment.setPrc_id(lResultSet.getString("prc_id"));
						lShipment.setCrac_id(lResultSet.getString("crac_id"));
						lShipment.setPaymentData(lResultSet.getString("paymentData"));
						lShipment.setPaymentType(lResultSet.getString("paymentType"));
						lShipment.setShipped_at(lResultSet.getTimestamp("dispatch_date"));
						lShipment.setDeliveryDate(lResultSet.getTimestamp(LiteralConstants.DELIVERY_DATE));
						lShipment.setBillingAddress(lResultSet.getString(WorkflowConstants.BILLING_ADDRESS_1));
						lShipment.setAccountDetails(lResultSet.getString(WorkflowConstants.ACCOUNT_DETAILS));
						lShipment.setCrac_doc_url(lResultSet.getString("cracDocUrl"));
						lShipment.setVendorGstinStatus(lResultSet.getString("vendor_gstin_status"));
						lShipment.setSeller_invoice_document_path(lResultSet.getString(LiteralConstants.SELLER_INVOICE_DOCUMENT_PATH));
						lShipment.setSeller_shipment_invoice_doc_name(
								lResultSet.getString("seller_shipment_invoice_doc_name"));
						lShipment.setDeliveryProofDocumentPath(lResultSet.getString(LiteralConstants.DELIVERY_PROOF_DOCUMENT_PATH));
						lShipment.setDeliveryProofDocumentName(lResultSet.getString("delivery_proof_document_name"));
						lShipment.setTypeOfTransport(lResultSet.getString("typeOfTransport"));
						lShipment.setTypeOfPackages(lResultSet.getString("typeOfPackages"));
						lShipment.setNumberOfPackages(lResultSet.getString("numberOfPackages"));
						lShipment.setOnlineMediumName(lResultSet.getString("onlineMediumName"));
						lShipment.setMkp_shipment_id(lResultSet.getString(LiteralConstants.MKP_SHIPMENT_ID));
						lShipment.setInvoice_type(lResultSet.getString(WorkflowConstants.INVOICE_TYPE));
						lShipment.setDisplayLotNo(false);
						if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.SHIPMENT_ADDITIONAL_DETAILS))) {
							lShipment.setAdditionalDetails(lResultSet.getString(LiteralConstants.SHIPMENT_ADDITIONAL_DETAILS));
							JSONObject lServiceExtraParam = new JSONObject(
									lResultSet.getString(LiteralConstants.SHIPMENT_ADDITIONAL_DETAILS));
							if (StringUtils.isNotBlank(lServiceExtraParam.optString(WorkflowConstants.BILLING_START_DATE)))
								lShipment.setBillingStartDate(StringUtils
										.getDateFromString(lServiceExtraParam.optString(WorkflowConstants.BILLING_START_DATE)));
							if (StringUtils.isNotBlank(lServiceExtraParam.optString(WorkflowConstants.BILLING_END_DATE)))
								lShipment.setBillingEndDate(StringUtils
										.getDateFromString(lServiceExtraParam.optString(WorkflowConstants.BILLING_END_DATE)));
							lShipment.setServiceCode(lServiceExtraParam.optString(LiteralConstants.SERVICE_CODE, ""));
							lShipment.setSupplyType(lServiceExtraParam.optString(LiteralConstants.SUPPLY_TYPE, ""));
							lShipment.setPlaceOfSupply(lServiceExtraParam.optString(LiteralConstants.PLACE_OF_SUPPLY, ""));
							lShipment.setPlaceOfSupplyState(lServiceExtraParam.optString(LiteralConstants.PLACE_OF_SUUPLY_STATE, "")
									+ " / " + lServiceExtraParam.optString(LiteralConstants.PLACE_OF_SUPPLY_STATE_CODE, ""));
							lShipment.seteWayBillDocumentPath(
									lServiceExtraParam.optString(LiteralConstants.E_WAY_BILL_DOCUMENT_PATH, ""));
							lShipment.setPos_Gstin(lServiceExtraParam.optString(LiteralConstants.POS_GSTIN, ""));
							if (StringUtils.isNotBlank(lServiceExtraParam.optString(WorkflowConstants.DECLARATION_TYPE))) {
								lShipment.setDeclarationType(lServiceExtraParam.optString(WorkflowConstants.DECLARATION_TYPE));
							}
							if (lServiceExtraParam.optJSONObject(WorkflowConstants.EINVOICE_DATA) != null) {
								lShipment.seteInvoiceData(lServiceExtraParam.optJSONObject(WorkflowConstants.EINVOICE_DATA).toString());
							}
						}
						if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.SHIPMENT_SERVICE_ACCEPTED_DATA))) {
							JSONObject lServiceAcceptedData = new JSONObject(
									lResultSet.getString(LiteralConstants.SHIPMENT_SERVICE_ACCEPTED_DATA));
							if(lServiceAcceptedData.has(WorkflowConstants.INVOICE)) {
							lShipment.setCracAmount(new Amount());
							JSONObject lTotalAfterDeductionAmount = lServiceAcceptedData.getJSONObject(WorkflowConstants.INVOICE)
									.getJSONObject("total_after_deduction");
							lShipment.getCracAmount()
									.setValue(new BigDecimal(lTotalAfterDeductionAmount.getDouble(WorkflowConstants.VALUE)));
							lShipment.getCracAmount().setCurrency(lTotalAfterDeductionAmount.getString(WorkflowConstants.CURRENCY));
						}else if(lServiceAcceptedData.has(LiteralConstants.REJECTED_REASON_1)) {
							lShipment.setRejectedReason(lServiceAcceptedData.getString(LiteralConstants.REJECTED_REASON_1));
							if(lServiceAcceptedData.getBoolean(LiteralConstants.IS_REJECTED))
							lShipment.setInvoiceStatus(WorkflowConstants.SERVICE_STATUS_REJECTED);
						}
					 }
					}

					ShipmentItem lShipmentItem = new ShipmentItem();
					lShipmentItem.setItemId(lResultSet.getString("shipmentitem_id"));
					lShipmentItem.setOrder_item_id(lResultSet.getString(WorkflowConstants.ORDER_ITEM_ID));
					lShipmentItem.setShipmentNumber(lResultSet.getString(WorkflowConstants.SHIPMENT_NUMBER));
					lShipmentItem.setOffering_type(lResultSet.getString(LiteralConstants.OFFERING_TTPE));
					lShipmentItem.setHSNCode(lResultSet.getString(LiteralConstants.HSN_CODE));
					lShipmentItem.setCGST(lResultSet.getBigDecimal(LiteralConstants.CGST_1));
					lShipmentItem.setSGST(lResultSet.getBigDecimal(LiteralConstants.SGST_1));
					lShipmentItem.setTotalGST(lResultSet.getBigDecimal("totalGST"));
					lShipmentItem.setCESS(lResultSet.getBigDecimal(LiteralConstants.CESS_1));
					if (StringUtils.isNotBlank(lResultSet.getString(WorkflowConstants.QUANTITY))) {
						lShipmentItem.setQuantity(lResultSet.getBigDecimal(WorkflowConstants.QUANTITY));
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
					lShipmentItem.setDispatchedQty(lResultSet.getBigDecimal(LiteralConstants.DISPATCHED_QTY));
					lShipmentItem.setReceivedQty(lResultSet.getBigDecimal(LiteralConstants.RECEIVED_QTY));
					lShipmentItem.setAcceptedQty(lResultSet.getBigDecimal(LiteralConstants.ACCEPTED_QTY));
					lShipmentItem.setRejectedQty(lResultSet.getBigDecimal(LiteralConstants.REJECTED_QTY));
					lShipmentItem.setRemarks(lResultSet.getString(LiteralConstants.REMARKS));
					lShipmentItem.setAgency_name(lResultSet.getString("agency_name"));
					lShipmentItem.setDate_of_inspection(lResultSet.getTimestamp("date_of_inspection"));
					lShipmentItem.setInspection_cert_no(lResultSet.getString("inspection_cert_no"));
					lShipmentItem.setInspected_by(lResultSet.getString("inspected_by"));
					lShipmentItem.setReason(lResultSet.getString("shipmentReason"));
					lShipmentItem.setExpected_delivery_date(lResultSet.getTimestamp(LiteralConstants.EXPECTED_DELIVERY_DATE));
					lShipmentItem.setFrieght_intensive(lResultSet.getBoolean("orderItemFrieghtIntensive"));
					lShipmentItem.setFreight(new Freight());
					lShipmentItem.getFreight().setCGST(lResultSet.getBigDecimal("freight_CGST"));
					lShipmentItem.getFreight().setSGST_UGST_IGST(lResultSet.getBigDecimal("freight_SGST_UGST_IGST"));
					lShipmentItem.getFreight().setCESS(lResultSet.getBigDecimal("freight_CESS"));
					lShipmentItem.getFreight().setSGST(lResultSet.getBigDecimal(LiteralConstants.FREIGHT_SGST));
					lShipmentItem.getFreight().setIGST(lResultSet.getBigDecimal(LiteralConstants.FREIGHT_IGST));
					lShipmentItem.getFreight().setUTGST(lResultSet.getBigDecimal(LiteralConstants.FREIGHT_UTGST));
					lShipmentItem.getFreight().setGST(lResultSet.getBigDecimal("freight_GST"));
					lShipmentItem.getFreight().setTotalValue(lResultSet.getBigDecimal("total_freight_value"));
					lShipmentItem.getFreight().setValue(lResultSet.getBigDecimal(LiteralConstants.FRIEGHT_VALUE));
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
						if (!StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.REPLACEMENT_QTY))) {
							BigDecimal generatedReplacementInvoiceQty = lIOrderService.getTotalInvoiceTypeQtyShipped(
									lShipment.getNumber(), lShipmentItem.getOrder_item_id(), WorkflowConstants.REPLACEMENT);
							notReceivedQty = notReceivedQty.subtract(generatedReplacementInvoiceQty);
						}
					}
					totalPendingReplacementQty = totalPendingReplacementQty.add(notReceivedQty);
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.REPLACEMENT_QTY))) {
						lShipmentItem.setReplacementQty(lResultSet.getBigDecimal(LiteralConstants.REPLACEMENT_QTY));
						if (lResultSet.getBigDecimal(LiteralConstants.REPLACEMENT_QTY).compareTo(lZeroBigDecimal) == 1) {
							BigDecimal totalReplacementQty = lIOrderService.getTotalInvoiceTypeQtyShipped(
									lShipment.getNumber(), lShipmentItem.getOrder_item_id(), WorkflowConstants.REPLACEMENT);
							BigDecimal remainingReplQty = lResultSet.getBigDecimal(LiteralConstants.REPLACEMENT_QTY)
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
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.RECTIFICATION_QTY))) {
						lShipmentItem.setRectificationQty(lResultSet.getBigDecimal(LiteralConstants.RECTIFICATION_QTY));
						if (lResultSet.getBigDecimal(LiteralConstants.RECTIFICATION_QTY).compareTo(lZeroBigDecimal) == 1) {
							BigDecimal totalRectifQty = lIOrderService.getTotalInvoiceTypeQtyShipped(
									lShipment.getNumber(), lShipmentItem.getOrder_item_id(), WorkflowConstants.RECTIFICATION);
							BigDecimal remainingRectifQty = lResultSet.getBigDecimal(LiteralConstants.RECTIFICATION_QTY)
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
							|| lShipment.getWfStatus().equalsIgnoreCase(WorkflowConstants.GEMSHIPMENT_STAGE_SHIPMENTACCEPTED)) {
						lShipmentItem.setPendingItemToShip((lShipmentItem.getQuantity()
								.subtract(lShipmentItem.getReceivedQty() == null ? lZeroBigDecimal
										: lShipmentItem.getReceivedQty())));
					} else
						lShipmentItem.setPendingItemToShip(lShipmentItem.getQuantity()
								.subtract(lShipmentItem.getDispatchedQty() == null ? lZeroBigDecimal
										: lShipmentItem.getDispatchedQty()));
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.SHIPMENT_ITEM_ADDITIONAL_DETAILS))) {
						lShipmentItem.setAdditionalDetails(lResultSet.getString(LiteralConstants.SHIPMENT_ITEM_ADDITIONAL_DETAILS));
						JSONObject lShipmentItemServiceExtraParam = new JSONObject(
								lResultSet.getString(LiteralConstants.SHIPMENT_ITEM_ADDITIONAL_DETAILS));
						if (lShipmentItemServiceExtraParam.has(LiteralConstants.TOTAL_BASE_COST)) {
							Amount lTotalBaseCost = new Amount();
							lTotalBaseCost.setValue(new BigDecimal(lShipmentItemServiceExtraParam
									.getJSONObject(LiteralConstants.TOTAL_BASE_COST).getDouble(WorkflowConstants.VALUE)));
							lTotalBaseCost.setCurrency(lShipmentItemServiceExtraParam.getJSONObject(LiteralConstants.TOTAL_BASE_COST)
									.getString(WorkflowConstants.CURRENCY));
							lShipmentItem.setTotalBaseCost(lTotalBaseCost);
						}
						if (lShipmentItemServiceExtraParam.has(LiteralConstants.SERVICE_NON_DELIVERY_DEDUCTION)) {
							Amount lServiceNonDeliveryDeduction = new Amount();
							lServiceNonDeliveryDeduction.setValue(new BigDecimal(lShipmentItemServiceExtraParam
									.getJSONObject(LiteralConstants.SERVICE_NON_DELIVERY_DEDUCTION).getDouble(WorkflowConstants.VALUE)));
							lServiceNonDeliveryDeduction.setCurrency(lShipmentItemServiceExtraParam
									.getJSONObject(LiteralConstants.SERVICE_NON_DELIVERY_DEDUCTION).getString(WorkflowConstants.CURRENCY));
							lShipmentItem.setCracDeduction(lServiceNonDeliveryDeduction);
						}
						if (lShipmentItemServiceExtraParam.has(LiteralConstants.ADD_ON)) {
							JSONObject lAddons = lShipmentItemServiceExtraParam.getJSONObject(LiteralConstants.ADD_ON);
							Iterator l1 = lAddons.keys();
							List<Specification> lAddonList = new ArrayList<Specification>();
							while (l1.hasNext()) {
								String lKey = l1.next().toString();
								Specification lAddonData = new Specification();
								lAddonData.setDisplayName(lKey);
								lAddonData.setCurrency(lAddons.getJSONObject(lKey).getString(WorkflowConstants.CURRENCY));
								lAddonData.setValue(new BigDecimal(lAddons.getJSONObject(lKey).getString(WorkflowConstants.VALUE)));
								lAddonList.add(lAddonData);
							}
							lShipmentItem.setServiceAddOn(lAddonList);
						}
						if (lShipmentItemServiceExtraParam.has(LiteralConstants.OUTPUT_DATA)) {
							Specification lSpecification = new Specification();
							JSONObject lOutputDataJson = lShipmentItemServiceExtraParam.getJSONObject(LiteralConstants.OUTPUT_DATA);
							if (lOutputDataJson.has(LiteralConstants.VARIABLE_NAME_1) && lOutputDataJson.has(LiteralConstants.DISPLAY_NAME)) {
								lSpecification.setVariableName(lOutputDataJson.getString(LiteralConstants.VARIABLE_NAME_1));
								lSpecification.setDisplayName(lOutputDataJson.getString(LiteralConstants.DISPLAY_NAME));
								lShipmentItem.setOutputData(lSpecification);
							}
						}
						lShipmentItem.setShipmentItemId(lShipmentItemServiceExtraParam.optString(LiteralConstants.SHIPMENT_ITEM_ID_1));
						lShipmentItem
								.setPvcDocumentPath(lShipmentItemServiceExtraParam.optString(LiteralConstants.PVC_DOCUMENT_PATH, ""));
						lShipmentItem
						.setSvcDocumentPath(lShipmentItemServiceExtraParam.optString("svc_document_path", ""));
						
						lShipmentItem.setEncryptedShipmentItemId(EncryptionUtility.doBase64Encode(AESUtility
								.doEncrypt(lShipmentItem.getItemId(), ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY))));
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
			response.put(WorkflowConstants.SHIPMENT_NUMBER, pShipment.getNumber());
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
	                    pShipment.getOrder_number()+ LiteralConstants.SELLER_INVOICE_DOCUMENT_PATH_MSG + pShipment.getSeller_invoice_document_path());
	            lResponse.put(LiteralConstants.IS_FILE_PRESENT, false);
	            return lResponse;
	        }
		}
		try {
			lResponse.put(LiteralConstants.IS_FILE_PRESENT, true);
			lTransactionmanager.begin();
			lConnection = lServiceUtil.getConnection();
			lmDataAccessObject.setConnection(lConnection);
			
			String lStrInsertShipment = QueryHelper.getQueryByName("insert_shipment_for_shipmentDispatch");
			String lStrInsertShipmentItem = QueryHelper.getQueryByName("insert_shipmentItem_for_shipmentDispatch");

			String selectParentShipmentForUpdate = QueryHelper.getQueryByName(LiteralConstants.SELECT_SHIPMENT_FORUPDATE_QUERY);
			List<String> listParentShipmentForUpdate = new ArrayList<>();
			listParentShipmentForUpdate.add(pShipment.getParentShipmentNumber());
			lmDataAccessObject.fetchValues(selectParentShipmentForUpdate, listParentShipmentForUpdate);			

			String selectOrderItemForUpdate = QueryHelper.getQueryByName("select_orderitem_forupdate");
			List<String> listOrderItemForUpdate = new ArrayList<>();
			listOrderItemForUpdate.add(pShipment.getOrder_number());
			lmDataAccessObject.fetchValues(selectOrderItemForUpdate, listOrderItemForUpdate);

			String selectShipmentItemForUpdate = QueryHelper.getQueryByName(LiteralConstants.SELECT_SHIPMENTITEM_FORUPDATE_QUERY);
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
				if (!lInvoiceType.equalsIgnoreCase(WorkflowConstants.RECTIFICATION) && lInvoiceNoCount > 0) {
					SystemException lSystemException = new SystemException("1217", new Throwable());
					systemException.addException(lSystemException);
				}
				if (lInvoiceType.equalsIgnoreCase(WorkflowConstants.RECTIFICATION)) {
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
						if (pShipment.getInvoice_type().equalsIgnoreCase(WorkflowConstants.NEW) && pShipment.getShipment_items().get(i)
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
						organizationId=requestjson.optString(LiteralConstants.ORGANIZATION_ID_1);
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
				lExceptionResponse.put(LiteralConstants.ERROR_CODES, SystemException.getListException(systemException));
				lExceptionResponse.put(WorkflowConstants.RESPONSE_MESSAGE,LiteralConstants.INCORRECT_OR_INCOMPLETE_INPUT_PROVIDED);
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
			lShipment.add(WorkflowConstants.GEM_SHIPMENT_PROCESS);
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
			lAddtionalDetailsJson.put(LiteralConstants.IS_ESIGN_DONE, "N");
			if (StringUtils.isNotBlank(pShipment.getPlaceOfSupplyState())) {
				String[] placeOfSupply = pShipment.getPlaceOfSupplyState().split(" / ");
				lAddtionalDetailsJson.put(LiteralConstants.PLACE_OF_SUUPLY_STATE, placeOfSupply[0]);
				lAddtionalDetailsJson.put(LiteralConstants.PLACE_OF_SUPPLY_STATE_CODE, placeOfSupply[1]);
			}
			if (StringUtils.isNotBlank(pShipment.getPlaceOfSupply()))
				lAddtionalDetailsJson.put(LiteralConstants.PLACE_OF_SUPPLY, pShipment.getPlaceOfSupply());
			if (StringUtils.isNotBlank(pShipment.getSupplyType()))
				lAddtionalDetailsJson.put(LiteralConstants.SUPPLY_TYPE, pShipment.getSupplyType());
			if (StringUtils.isNotBlank(pShipment.getPos_Gstin()))
				lAddtionalDetailsJson.put(LiteralConstants.POS_GSTIN, pShipment.getPos_Gstin());
			if (StringUtils.isNotBlank(pShipment.geteWayBillDocumentPath()))
				lAddtionalDetailsJson.put(LiteralConstants.E_WAY_BILL_DOCUMENT_PATH, pShipment.geteWayBillDocumentPath());
			if (StringUtils.isNotBlank(pShipment.geteWayBillDocumentName()))
				lAddtionalDetailsJson.put("e_way_bill_document_name", pShipment.geteWayBillDocumentName());
			if (StringUtils.isNotBlank(pShipment.getDeclarationType()))
				lAddtionalDetailsJson.put(WorkflowConstants.DECLARATION_TYPE, pShipment.getDeclarationType());
			if (StringUtils.isNotBlank(pShipment.geteInvoiceData())) {
				JSONObject eInvoiceData = new JSONObject(pShipment.geteInvoiceData());
				lAddtionalDetailsJson.put(WorkflowConstants.EINVOICE_DATA, eInvoiceData);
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
					AESUtility.doEncrypt(String.valueOf(shipmentNumber), ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY))));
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
					lShipmentItem.add(LiteralConstants.INR);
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
					lAdditionalDetails.put(LiteralConstants.PVC_DOCUMENT_PATH,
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
			pShipment.setProject(WorkflowConstants.GEM_SHIPMENT_PROCESS);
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
			lResponse.put(WorkflowConstants.DB_GEM_INVOICE_NO, lGemInvoiceNumber);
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
					LOGGER.fatal(LiteralConstants.UNABLE_TO_CLOSE_CONNECTION + e.getMessage());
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
				SystemException systemExceptionStatus = new SystemException("221", LiteralConstants.INVALID_SHIPMENT_NUMBER);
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
				lExceptionResponse.put(LiteralConstants.ERROR_CODES, SystemException.getListException(systemExceptionObj));
				lExceptionResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.INCORRECT_OR_INCOMPLETE_INPUT_PROVIDED);
				return lExceptionResponse;
			}
			String selectParentShipmentForUpdate = QueryHelper.getQueryByName(LiteralConstants.SELECT_SHIPMENT_FORUPDATE_QUERY);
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
				lResponse.put(LiteralConstants.ERROR_CODES, SystemException.getListException(systemExceptionObj));
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.INCORRECT_OR_INCOMPLETE_INPUT_PROVIDED);
			} else {
				String shipmentNumber = pShipment.getNumber();
				String selectParentShipmentForUpdate = QueryHelper.getQueryByName(LiteralConstants.SELECT_SHIPMENT_FORUPDATE_QUERY);
				List<String> listParentShipmentForUpdate = new ArrayList<>();
				listParentShipmentForUpdate.add(shipmentNumber);
				lmDataAccessObject.fetchValues(selectParentShipmentForUpdate, listParentShipmentForUpdate);

				String selectShipmentItemForUpdate = QueryHelper.getQueryByName(LiteralConstants.SELECT_SHIPMENTITEM_FORUPDATE_QUERY);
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
					LOGGER.fatal(LiteralConstants.UNABLE_TO_CLOSE_CONNECTION + e.getMessage());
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
							.addException(new SystemException("1219", LiteralConstants.CRAC_EXIST_FOR_THE_SHIPMENT));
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
				lResponse.put(LiteralConstants.ERROR_CODES, SystemException.getListException(systemExceptionObj));
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.INCORRECT_OR_INCOMPLETE_INPUT_PROVIDED);
			} else {
				String shipmentNumber = pShipment.getNumber();

				String selectParentShipmentForUpdate = QueryHelper.getQueryByName(LiteralConstants.SELECT_SHIPMENT_FORUPDATE_QUERY);
				List<String> listParentShipmentForUpdate = new ArrayList<>();
				listParentShipmentForUpdate.add(shipmentNumber);
				lmDataAccessObject.fetchValues(selectParentShipmentForUpdate, listParentShipmentForUpdate);

				String selectShipmentItemForUpdate = QueryHelper.getQueryByName(LiteralConstants.SELECT_SHIPMENTITEM_FORUPDATE_QUERY);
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
									lAdditionalDetails.put(LiteralConstants.SHIPMENT_ITEM_ID_1, pShipmentItem.getShipmentItemId());
									lDBShipmentItem.setAdditionalDetails(lAdditionalDetails.toString());
								} else {
									JSONObject lAdditionalDetails = new JSONObject();
									lAdditionalDetails.put(LiteralConstants.SHIPMENT_ITEM_ID_1, pShipmentItem.getShipmentItemId());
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
				
				lDBShipment.setWfAction(WorkflowConstants.GEMSHIPMENT_STAGE_SHIPMENTACCEPTED);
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
					LOGGER.fatal(LiteralConstants.UNABLE_TO_CLOSE_CONNECTION + e.getMessage());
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
				String lPdfstorepath = ConfigReader.getProperty(LiteralConstants.NAS_PDF_STORE_PATH);
				String basePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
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
				LOGGER.fatal(LiteralConstants.EXCEPTION_IN_CREATE_INVOICE_PDF, ex);
				return null;
			}
			finally{
				if (input != null) {
		            try {
						input.close();
					} catch (IOException e) {
						LOGGER.fatal(LiteralConstants.EXCEPTION_IN_CREATE_INVOICE_PDF, e);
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

			if (!lPaymentData.has(WorkflowConstants.SHIPMENT_NUMBER)) {
				SystemException exception = new SystemException("388", new Throwable());
				exceptionList.addException(exception);
			} else {
				lShipmentNumber = lPaymentData.getString(WorkflowConstants.SHIPMENT_NUMBER);
				Shipment lDbShipment = shipmentService.getShipmentByNumber(lShipmentNumber);
				if (lDbShipment != null) {
					lContractNumber = lDbShipment.getOrder_number();
					lGemInvoiceNumber = lDbShipment.getGemInvoiceNo();
					if (lDbShipment.getWfStage().equals(WorkflowConstants.GEMSHIPMENT_STAGE_SHIPMENTPAID)) {
						lResponse.put(WorkflowConstants.SHIPMENT_NUMBER, lShipmentNumber);
						lResponse.put(WorkflowConstants.RESPONSE_CODE, "Fail");
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Shipment Already Paid");
						return lResponse;
					}
					if (!lPaymentData.has(LiteralConstants.INVOICE_NUMBER)) {
						SystemException exception = new SystemException("390", new Throwable());
						exceptionList.addException(exception);
					} else {
						if (!lPaymentData.getString(LiteralConstants.INVOICE_NUMBER).equals(lGemInvoiceNumber)) {
							SystemException exception = new SystemException("405", new Throwable());
							exceptionList.addException(exception);
						}
					}
					if (!lPaymentData.has(LiteralConstants.CONTRACT_NUMBER)) {
						SystemException exception = new SystemException("406", new Throwable());
						exceptionList.addException(exception);
					} else {
						if (!lPaymentData.getString(LiteralConstants.CONTRACT_NUMBER).equals(lContractNumber)) {
							SystemException exception = new SystemException("407", new Throwable());
							exceptionList.addException(exception);
						}
					}
				} else {
					SystemException exception = new SystemException("409", new Throwable());
					exceptionList.addException(exception);
				}
			}

			if (lPaymentData.has(LiteralConstants.PAYLOAD)) {
				if (lPaymentData.optJSONObject(LiteralConstants.PAYLOAD) != null && lPaymentData.getJSONObject(LiteralConstants.PAYLOAD) != null) {
					isOldPaymentStructure = true;
					if (!lPaymentData.has(LiteralConstants.PAYMENT_TYPE)) {
						SystemException exception = new SystemException("389", new Throwable());
						exceptionList.addException(exception);
					} else {
						paymentType = lPaymentData.getString(LiteralConstants.PAYMENT_TYPE);
					}

					lJsonPaymentData = lPaymentData.getJSONObject(LiteralConstants.PAYLOAD);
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
					if (!lJsonPaymentData.has(LiteralConstants.BILL_NUMBER)) {
						SystemException exception = new SystemException("394", new Throwable());
						exceptionList.addException(exception);
					}
					if (!lJsonPaymentData.has(LiteralConstants.TRANSACTION_DATE)) {
						SystemException exception = new SystemException("395", new Throwable());
						exceptionList.addException(exception);
					}
					if (!lJsonPaymentData.has(LiteralConstants.AMOUNT_PAID)) {
						SystemException exception = new SystemException("396", new Throwable());
						exceptionList.addException(exception);
					}
					if (!lJsonPaymentData.has(LiteralConstants.REMARKS)) {
						SystemException exception = new SystemException("397", new Throwable());
						exceptionList.addException(exception);
					}

					// validation for payment type Check.
					if (paymentType.equals(WorkflowConstants.PAYMENT_TYPE_CHEQUE)) {
						if (!lJsonPaymentData.has(LiteralConstants.BANK_NAME_1)) {
							SystemException exception = new SystemException("399", new Throwable());
							exceptionList.addException(exception);
						}
						if (!lJsonPaymentData.has("cheque_number")) {
							SystemException exception = new SystemException("400", new Throwable());
							exceptionList.addException(exception);
						}
					}
					if (paymentType.equals(WorkflowConstants.PAYMENT_TYPE_DEMANDDRAFT)) {
						if (!lJsonPaymentData.has(LiteralConstants.BANK_NAME_1)) {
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
				} else if (lPaymentData.optJSONArray(LiteralConstants.PAYLOAD) != null
						&& lPaymentData.getJSONArray(LiteralConstants.PAYLOAD) != null) {
					if (!lPaymentData.has(LiteralConstants.BILL_NUMBER)) {
						SystemException exception = new SystemException("394", new Throwable());
						exceptionList.addException(exception);
					}
					isOldPaymentStructure = false;
					lPayloadArray = lPaymentData.getJSONArray(LiteralConstants.PAYLOAD);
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
						if (!lJsonObject.has(LiteralConstants.TRANSACTION_DATE)) {
							SystemException exception = new SystemException("395", new Throwable());
							exceptionList.addException(exception);
						}
						if (!lJsonObject.has(LiteralConstants.AMOUNT_PAID)) {
							SystemException exception = new SystemException("396", new Throwable());
							exceptionList.addException(exception);
						}
						if (!lJsonObject.has(LiteralConstants.REMARKS)) {
							SystemException exception = new SystemException("397", new Throwable());
							exceptionList.addException(exception);
						}
						// validation for payment type Check.
						if (!lJsonObject.has(LiteralConstants.PAYMENT_TYPE)) {
							SystemException exception = new SystemException("389", new Throwable());
							exceptionList.addException(exception);
						} else {
							paymentType = lJsonObject.getString(LiteralConstants.PAYMENT_TYPE);
						}
						if (StringUtils.isNotBlank(paymentType)) {
							if (paymentType.equals(WorkflowConstants.PAYMENT_TYPE_CHEQUE)) {
								if (!lJsonObject.has(LiteralConstants.BANK_NAME_1)) {
									SystemException exception = new SystemException("399", new Throwable());
									exceptionList.addException(exception);
								}
								if (!lJsonObject.has("cheque_number")) {
									SystemException exception = new SystemException("400", new Throwable());
									exceptionList.addException(exception);
								}
							}
							if (paymentType.equals(WorkflowConstants.PAYMENT_TYPE_DEMANDDRAFT)) {
								if (!lJsonObject.has(LiteralConstants.BANK_NAME_1)) {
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
				lResponse.put(LiteralConstants.ERRORS, SystemException.getListException(exceptionList));
				return lResponse;
			}

			// Validation Finish
			Shipment lDbShipment = getShipmentByNumber(lShipmentNumber);
			lDbShipment.setPaymentType(paymentType);
			if (isOldPaymentStructure)
				lDbShipment.setPaymentData(lJsonPaymentData.toString());
			else
				lDbShipment.setPaymentData(lPaymentData.toString());
			lDbShipment.setWfAction(WorkflowConstants.GEMSHIPMENT_STAGE_SHIPMENTPAID);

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
					LOGGER.fatal(LiteralConstants.UNABLE_TO_CLOSE_CONNECTION + e.getMessage());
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
							ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY));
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
					String lNasPdfStorePath = ConfigReader.getProperty(LiteralConstants.NAS_PDF_STORE_PATH);
					String lNasFileStoreBasePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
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
						lResponse.header(LiteralConstants.CONTENT_DISPOSITION, LiteralConstants.ATTACHMENT_STRING + lNasPdfFile);
					} else {
						String lPdfFilePath = lPdfStorePath + lYear + File.separator + lMonth + File.separator + lDay
								+ File.separator + lShipmentNumber + ".pdf";
						File lPdfFile = new File(lPdfFilePath);
						if (lPdfFile.exists() && lPdfFile.length() != 0) {
							lResponse = Response.ok((Object) lPdfFile);
							lResponse.header(LiteralConstants.CONTENT_DISPOSITION, LiteralConstants.ATTACHMENT_STRING + lPdfFile);
						} else {
							IWorkflowEvent lWorkflowEvent = (IWorkflowEvent) ServiceUtil.getInstance()
									.getBean("GenerateInvoice");
							lWorkflowEvent.execute(lDBShipment);
							lPdfFile = new File(lNasPdfFilePath);
							if (lPdfFile.exists()) {
								lResponse = Response.ok((Object) lPdfFile);
								lResponse.header(LiteralConstants.CONTENT_DISPOSITION, LiteralConstants.ATTACHMENT_STRING + lPdfFile);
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
				LOGGER.fatal(LiteralConstants.EXCEPTION_IN_CREATE_INVOICE_PDF, ex);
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
			String invoiceTemplatePath = ConfigReader.getProperty(LiteralConstants.INVOICE_TEMPLATE_PATH);
			String lPdfstorepath = ConfigReader.getProperty(LiteralConstants.NAS_PDF_STORE_PATH);
			String basePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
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
					lResponse.put(LiteralConstants.IS_FILE_PRESENT, false);
					return lResponse;
				}
			}
			lResponse.put(LiteralConstants.IS_FILE_PRESENT, true);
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
											(SystemException.getListException(systemException).getJSONObject(0).get(LiteralConstants.MESSAGE).toString()));
									return lResponse;
								}
							}
						}
					}
				}
			}
			//GEMFMT-2180
			final String templatePath = ConfigReader.getProperty(LiteralConstants.INVOICE_TEMPLATE_PATH);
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
			final byte contentInByte[] = lInvoiceHtml.getBytes(LiteralConstants.UTF8);
			lInvoiceHtml = new String(new com.sun.jersey.core.util.Base64().encode(contentInByte));
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(LiteralConstants.INVOICE_HTML, lInvoiceHtml);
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
				lExceptionResponse.put(LiteralConstants.ERROR_CODES, SystemException.getListException(systemException));
				lExceptionResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.INCORRECT_OR_INCOMPLETE_INPUT_PROVIDED);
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
			lAdditionalDetailsJson.put(LiteralConstants.IS_ESIGN_DONE, "N");
			lAdditionalDetailsJson.put(WorkflowConstants.DECLARATION_TYPE, pShipment.getDeclarationType());
			if (StringUtils.isNotBlank(pShipment.geteInvoiceData())) {
				lAdditionalDetailsJson.put(WorkflowConstants.EINVOICE_DATA, new JSONObject(pShipment.geteInvoiceData()));
			}
			lDbShipment.setAdditionalDetails(lAdditionalDetailsJson.toString());
			lDbShipment.setIsCompositionScheme(pShipment.getIsCompositionScheme());
			lDbShipment.setIsNormalTaxPayer(pShipment.getIsNormalTaxPayer());
			lDbShipment.setIsUnregisteredSeller(pShipment.getIsUnregisteredSeller());
			lDbShipment.setWfAction("ShipmentEdit");
			lResponse = updateAndRoute(lDbShipment);
			lResponse.put(WorkflowConstants.DB_GEM_INVOICE_NO, lDbShipment.getGemInvoiceNo());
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
				String lContractNumber = lRequestJson.getString(LiteralConstants.CONTRACT_NUMBER);
				String lShipmentNumber = null;
				if (lRequestJson.has(WorkflowConstants.SHIPMENT_NUMBER) && StringUtils.isNotBlank(lRequestJson.getString(WorkflowConstants.SHIPMENT_NUMBER))) {
					lShipmentNumber = lRequestJson.getString(WorkflowConstants.SHIPMENT_NUMBER);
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
					String lWfStage = lDataMap.get(LiteralConstants.WFSTAGE).toString();
					String lExpectedDeliveryDate = lDataMap.get(LiteralConstants.EXPECTED_DELIVERY_DATE).toString();
					String lPrcDate = lDataMap.get(LiteralConstants.RECEIVED_DATE_TIME) != null ? lDataMap.get(LiteralConstants.RECEIVED_DATE_TIME).toString() : "";
					String lCracDate = lDataMap.get(LiteralConstants.ACCEPTANCE_DATE_TIME) != null ? lDataMap.get(LiteralConstants.ACCEPTANCE_DATE_TIME).toString() : "";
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
					lMetaJson.put(LiteralConstants.REQUEST, lRequestJson);
					lResponse.put(LiteralConstants.DATA, lDataJson);
					lResponse.put(LiteralConstants.META, lMetaJson);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				} else {
					JSONObject lMetaJson = new JSONObject();
					lMetaJson.put(LiteralConstants.REQUEST, lRequestJson);
					lResponse.put(LiteralConstants.META, lMetaJson);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No Data found");
				}
			} else {
				lResponse = lValidatedJson;
				JSONObject lMetaJson = new JSONObject();
				JSONObject lRequestJson = new JSONObject(pShipmentDetails);
				lMetaJson.put(LiteralConstants.REQUEST, lRequestJson);
				lResponse.put(LiteralConstants.META, lMetaJson);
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
			if (lRequest.has(LiteralConstants.CONTRACT_NUMBER) && StringUtils.isNotBlank(lRequest.getString(LiteralConstants.CONTRACT_NUMBER))) {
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
					ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY));
			String lInvoiceDocumentQuery = "select seller_invoice_document_path from shipment where shipment_number= ?";
			List<String> lInvoiceDocumentQueryParam = new ArrayList<>();
			lInvoiceDocumentQueryParam.add(lShipmentNumber);
			List<HashMap<String, Object>> lInvoiceDocumentDataList = lmDataAccessObject
					.fetchValues(lInvoiceDocumentQuery, lInvoiceDocumentQueryParam);
			if (StringUtils.isNotEmpty(lInvoiceDocumentDataList)) {
				HashMap<String, Object> lInvoiceDocumentData = lInvoiceDocumentDataList.get(0);
				if (lInvoiceDocumentData.get(LiteralConstants.SELLER_INVOICE_DOCUMENT_PATH) != null) {
					String lInvoiceRequestDocPath = lInvoiceDocumentData.get(LiteralConstants.SELLER_INVOICE_DOCUMENT_PATH).toString();
					if (StringUtils.isNotBlank(lInvoiceRequestDocPath)) {
						File lPdfFile = new File(lInvoiceRequestDocPath);
						boolean isFileExists = lPdfFile.exists();
						if (isFileExists) {
							lResponse = Response.ok((Object) lPdfFile);
							lResponse.header(LiteralConstants.CONTENT_DISPOSITION, LiteralConstants.ATTACHMENT_STRING + lPdfFile);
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
						ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY));
				Shipment lDBShipment = this.getShipmentByNumber(lShipmentNumber);
				String lDispatchSlipFilePath = ConfigReader.getProperty("DISPATCH_SLIP_FILE_PATH");
				String lPdfstorepath = ConfigReader.getProperty(LiteralConstants.NAS_DISPATCH_SLIP_FILE_PATH);
				String basePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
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
					lResponse.header(LiteralConstants.CONTENT_DISPOSITION, LiteralConstants.ATTACHMENT_STRING + lPdfFile);
				} else if (isNasFileExists && lNasPdfFile.length() != 0) {
					lResponse = Response.ok((Object) lNasPdfFile);
					lResponse.header(LiteralConstants.CONTENT_DISPOSITION, LiteralConstants.ATTACHMENT_STRING + lNasPdfFile);
				} else {
					IWorkflowEvent lWorkflowEvent = (IWorkflowEvent) ServiceUtil.getInstance()
							.getBean("GenerateDispatchSlip");
					lWorkflowEvent.execute(lDBShipment);
					lPdfFile = new File(lNasPdfFilePath);
					isFileExists = lPdfFile.exists();
					if (isFileExists) {
						lResponse = Response.ok((Object) lPdfFile);
						lResponse.header(LiteralConstants.CONTENT_DISPOSITION, LiteralConstants.ATTACHMENT_STRING + lPdfFile);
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
					ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY));
			String lDeliveryProofQuery = "select delivery_proof_document_path from shipment where shipment_number= ?";
			List<String> lDeliveryProofQueryParam = new ArrayList<>();
			lDeliveryProofQueryParam.add(lShipmentNumber);
			List<HashMap<String, Object>> lDeliveryProofDataList = lmDataAccessObject.fetchValues(lDeliveryProofQuery,
					lDeliveryProofQueryParam);
			if (StringUtils.isNotEmpty(lDeliveryProofDataList)) {
				HashMap<String, Object> lDeliveryProofData = lDeliveryProofDataList.get(0);
				if (lDeliveryProofData.get(LiteralConstants.DELIVERY_PROOF_DOCUMENT_PATH) != null) {
					String lDeliveryProofPath = lDeliveryProofData.get(LiteralConstants.DELIVERY_PROOF_DOCUMENT_PATH).toString();
					if (StringUtils.isNotBlank(lDeliveryProofPath)) {
						File lPdfFile = new File(lDeliveryProofPath);
						boolean isFileExists = lPdfFile.exists();
						if (isFileExists) {
							lResponse = Response.ok((Object) lPdfFile);
							lResponse.header(LiteralConstants.CONTENT_DISPOSITION, LiteralConstants.ATTACHMENT_STRING + lPdfFile);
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
				inputParams.add(shipmentItemDetail.optString(LiteralConstants.REPLACEMENT_QTY, "0"));
				inputParams.add(shipmentItemDetail.optString(LiteralConstants.RECTIFICATION_QTY, "0"));
				inputParams.add(shipmentItemDetail.optString("decline_reason", null));
				inputParams.add(shipmentItemDetail.getString("acknowledgement"));
				inputParams.add(shipmentItemDetail.getString(WorkflowConstants.ORDER_ITEM_ID));
				inputParams.add(shipmentItemDetail.getString(WorkflowConstants.SHIPMENT_NUMBER));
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
                    pShipment.getOrder_number()+ LiteralConstants.SELLER_INVOICE_DOCUMENT_PATH_MSG + pShipment.getSeller_invoice_document_path());
            lResponse.put(LiteralConstants.IS_FILE_PRESENT, false);
            return lResponse;
        }
		try {
			lResponse.put(LiteralConstants.IS_FILE_PRESENT, true);
			lTransactionmanager.begin();
			lConnection = lServiceUtil.getConnection();
			lmDataAccessObject.setConnection(lConnection);
			String lStrInsertShipment = QueryHelper.getQueryByName("insert_shipment_for_shipmentDispatch");
			String lStrInsertShipmentItem = QueryHelper.getQueryByName("insert_shipmentItem_for_shipmentDispatch");

			String selectParentShipmentForUpdate = QueryHelper.getQueryByName(LiteralConstants.SELECT_SHIPMENT_FORUPDATE_QUERY);
			List<String> listParentShipmentForUpdate = new ArrayList<>();
			listParentShipmentForUpdate.add(pShipment.getParentShipmentNumber());
			lmDataAccessObject.fetchValues(selectParentShipmentForUpdate, listParentShipmentForUpdate);

			String selectOrderItemForUpdate = QueryHelper.getQueryByName("select_orderitem_forupdate");
			List<String> listOrderItemForUpdate = new ArrayList<>();
			listOrderItemForUpdate.add(pShipment.getOrder_number());
			lmDataAccessObject.fetchValues(selectOrderItemForUpdate, listOrderItemForUpdate);

			String selectShipmentItemForUpdate = QueryHelper.getQueryByName(LiteralConstants.SELECT_SHIPMENTITEM_FORUPDATE_QUERY);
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
					if (lQtyJsonObject != null && lQtyJsonObject.has(LiteralConstants.IS_MAX_QUANTITY_REACHED)
							&& lQtyJsonObject.getBoolean(LiteralConstants.IS_MAX_QUANTITY_REACHED)) {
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
					if (ltotalBaseCostJsonObject != null && ltotalBaseCostJsonObject.has(LiteralConstants.IS_MAX_TOTAL_BASE_COST_REACHED)
							&& ltotalBaseCostJsonObject.getBoolean(LiteralConstants.IS_MAX_TOTAL_BASE_COST_REACHED)) {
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
						if (lAddOnPriceObj != null && lAddOnPriceObj.has(LiteralConstants.IS_MAX_ADD_ON_PRICE_REACHED)
								&& lAddOnPriceObj.getBoolean(LiteralConstants.IS_MAX_ADD_ON_PRICE_REACHED)) {
							SystemException lSystemException = new SystemException("1239",
									lAddOnPriceObj.getString(LiteralConstants.DISPLAY_NAME_1) + " can not be greater than "
											+ lAddOnPriceObj.getString(LiteralConstants.REMAINING_ADD_ON_TOTAL));
							systemException.addException(lSystemException);
						}

					}
				}

			}
			
			if (systemException.getListException() != null) {
				JSONObject lExceptionResponse = new JSONObject();
				lExceptionResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lExceptionResponse.put(LiteralConstants.ERROR_CODES, SystemException.getListException(systemException));
				lExceptionResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.INCORRECT_OR_INCOMPLETE_INPUT_PROVIDED);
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
			lShipment.add(WorkflowConstants.GEM_SHIPMENT_PROCESS);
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
			lTotalBeforeDeduction.put(WorkflowConstants.VALUE, pShipment.getTotalBeforeDeduction().getValue());
			JSONObject lJsonObject = new JSONObject();
			lJsonObject.put(WorkflowConstants.BILLING_START_DATE, StringUtils.getDateAsString(pShipment.getBillingStartDate()));
			lJsonObject.put(WorkflowConstants.BILLING_END_DATE, StringUtils.getDateAsString(pShipment.getBillingEndDate()));
			lJsonObject.put(LiteralConstants.SERVICE_CODE, pShipment.getServiceCode());
			lJsonObject.put(LiteralConstants.SERVICE_INVOICE_SUPPORT_DOCUMENT_PATH, pShipment.getServiceInvoiceSupportDocumentPath());
			lJsonObject.put("service_invoice_support_document_name", pShipment.getServiceInvoiceSupportDocumentName());
			lJsonObject.put("amount_before_deduction", lTotalBeforeDeduction);
			if (StringUtils.isNotBlank(pShipment.getPlaceOfSupplyState())) {
				String[] placeOfSupply = pShipment.getPlaceOfSupplyState().split(" / ");
				lJsonObject.put(LiteralConstants.PLACE_OF_SUUPLY_STATE, placeOfSupply[0]);
				lJsonObject.put(LiteralConstants.PLACE_OF_SUPPLY_STATE_CODE, placeOfSupply[1]);
			}
			if (StringUtils.isNotBlank(pShipment.getPlaceOfSupply()))
				lJsonObject.put(LiteralConstants.PLACE_OF_SUPPLY, pShipment.getPlaceOfSupply());
			if (StringUtils.isNotBlank(pShipment.getSupplyType()))
				lJsonObject.put(LiteralConstants.SUPPLY_TYPE, pShipment.getSupplyType());
			if (StringUtils.isNotBlank(pShipment.getPos_Gstin()))
				lJsonObject.put(LiteralConstants.POS_GSTIN, pShipment.getPos_Gstin());
			if (StringUtils.isNotBlank(pShipment.getDeclarationType()))
				lJsonObject.put(WorkflowConstants.DECLARATION_TYPE, pShipment.getDeclarationType());
			if (StringUtils.isNotBlank(pShipment.geteInvoiceData())) {
				JSONObject eInvoiceData = new JSONObject(pShipment.geteInvoiceData());
				lJsonObject.put(WorkflowConstants.EINVOICE_DATA, eInvoiceData);
			}
			lJsonObject.put(LiteralConstants.IS_ESIGN_DONE, "N");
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
					AESUtility.doEncrypt(String.valueOf(shipmentNumber), ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY))));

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
					lShipmentItem.add(LiteralConstants.INR);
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
				lJsonTotalBaseCost.put(WorkflowConstants.VALUE, pShipment.getShipment_items().get(i).getTotalBaseCost().getValue());
				lJsonTotalBaseCost.put(WorkflowConstants.CURRENCY,
						pShipment.getShipment_items().get(i).getTotalBaseCost().getCurrency());
				lJsonObject1.put(LiteralConstants.TOTAL_BASE_COST, lJsonTotalBaseCost);
				JSONObject lJsonServiceNonDeliveryDeduction = new JSONObject();
				lJsonServiceNonDeliveryDeduction.put(WorkflowConstants.VALUE,
						pShipment.getShipment_items().get(i).getCracDeduction().getValue());
				lJsonServiceNonDeliveryDeduction.put(WorkflowConstants.CURRENCY,
						pShipment.getShipment_items().get(i).getCracDeduction().getCurrency());
				lJsonObject1.put(LiteralConstants.SERVICE_NON_DELIVERY_DEDUCTION, lJsonServiceNonDeliveryDeduction);
				JSONObject lOutputDataJsonObject = new JSONObject();
				lOutputDataJsonObject.put(LiteralConstants.DISPLAY_NAME,
						pShipment.getShipment_items().get(i).getOutputData().getDisplayName());
				lOutputDataJsonObject.put(LiteralConstants.VARIABLE_NAME_1,
						pShipment.getShipment_items().get(i).getOutputData().getVariableName());
				lJsonObject1.put(LiteralConstants.OUTPUT_DATA, lOutputDataJsonObject);
				JSONArray lQuantityParamsJsonArray = new JSONArray();
				if (pShipment.getShipment_items().get(i).getInvoicingQuantityParams() != null) {
					JSONObject lQuantityParamsJsonObject = new JSONObject();
					lQuantityParamsJsonObject.put(LiteralConstants.DISPLAY_NAME,
							pShipment.getShipment_items().get(i).getInvoicingQuantityParams().getDisplayName());
					lQuantityParamsJsonObject.put(LiteralConstants.VARIABLE_NAME_1,
							pShipment.getShipment_items().get(i).getInvoicingQuantityParams().getVariableName());
					lQuantityParamsJsonObject.put(LiteralConstants.CODE,
							pShipment.getShipment_items().get(i).getInvoicingQuantityParams().getCode());
					lQuantityParamsJsonObject.put(WorkflowConstants.VALUE,
							pShipment.getShipment_items().get(i).getServiceSuppliedQty());
					lQuantityParamsJsonArray.put(lQuantityParamsJsonObject);
					lJsonObject1.put(LiteralConstants.INVOICING_QUANTITY_PARAMS, lQuantityParamsJsonArray);
				}
				JSONObject addOnJson = new JSONObject();
				if (!pShipment.getShipment_items().get(i).getServiceAddOn().isEmpty()) {
					for (int j = 0; j < pShipment.getShipment_items().get(i).getServiceAddOn().size(); j++) {
						JSONObject addOnJson1 = new JSONObject();
						addOnJson1.put(WorkflowConstants.VALUE,
								pShipment.getShipment_items().get(i).getServiceAddOn().get(j).getValue());
						addOnJson1.put(WorkflowConstants.CURRENCY,
								pShipment.getShipment_items().get(i).getServiceAddOn().get(j).getCurrency());
						addOnJson.put(pShipment.getShipment_items().get(i).getServiceAddOn().get(j).getCode(),
								addOnJson1);
					}
					lJsonObject1.put(LiteralConstants.ADD_ON, addOnJson);
				}
				JSONObject lInvoiceTypeJson = new JSONObject();
				lInvoiceTypeJson.put(LiteralConstants.DISPLAY_NAME_1,
						pShipment.getShipment_items().get(i).getInvoiceType().getDisplayName());
				lInvoiceTypeJson.put(LiteralConstants.VAL, pShipment.getShipment_items().get(i).getInvoiceType().getVariableName());
				lJsonObject1.put(WorkflowConstants.INVOICE_TYPE, lInvoiceTypeJson);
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
			pShipment.setProject(WorkflowConstants.GEM_SHIPMENT_PROCESS);
			pShipment.setWfStage("");
			pShipment.setWfStatus("");

			lResponse = updateAndRoute(pShipment);
			lResponse.put(WorkflowConstants.DB_GEM_INVOICE_NO, lGemInvoiceNumber);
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
                        pShipment.getOrder_number()+ LiteralConstants.SELLER_INVOICE_DOCUMENT_PATH_MSG + pShipment.getSeller_invoice_document_path());
                lResponse.put(LiteralConstants.IS_FILE_PRESENT, false);
                return lResponse;
            }
			lResponse.put(LiteralConstants.IS_FILE_PRESENT, true);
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
			byte[] contentInByte = lInvoiceHtml.getBytes(LiteralConstants.UTF8);
			lInvoiceHtml = new String(new com.sun.jersey.core.util.Base64().encode(contentInByte));
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(LiteralConstants.INVOICE_HTML, lInvoiceHtml);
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
			quantityJson.put(LiteralConstants.VALUES, pInput.get(WorkflowConstants.QUANTITY));

			JSONObject quantityParam = new JSONObject();
			quantityParam.put(WorkflowConstants.QUANTITY, quantityJson);

			JSONObject quantityParamJson = new JSONObject();
			quantityParamJson.put(WorkflowConstants.QUANTITY_PARAMS, quantityParam);
			if (StringUtils.isNotBlank(pInput.optString("est_param_code"))) {
				JSONObject estParamJsonValues = new JSONObject();
				estParamJsonValues.put(LiteralConstants.VALUES, pInput.get("est_param_value"));
				JSONObject estParam = new JSONObject();
				estParam.put(pInput.getString("est_param_code"), estParamJsonValues);
				quantityParamJson.put("est_params", estParam);
			}
			JSONObject consineeIdJson = new JSONObject();
			consineeIdJson.put(pInput.getString("consigneeId"), quantityParamJson);

			JSONObject itemIdJson = new JSONObject();
			itemIdJson.put("contract_period", pInput.get("contract_period"));
			itemIdJson.put(LiteralConstants.CONSIGNEES, consineeIdJson);

			JSONObject itemIdJson1 = new JSONObject();
			itemIdJson1.put(pInput.getString(WorkflowConstants.ORDER_ITEM_ID), itemIdJson);

			JSONObject lSheetJson = new JSONObject();
			lSheetJson.put("sheet", itemIdJson1);

			if (LOGGER.isDebugEnabled())
				LOGGER.debug("lSheetJson : " + lSheetJson.toString());

			String lTotalData = WebServiceUtil.getResponse(lGetTotalURL, lSheetJson.toString(), "application/json",
					WorkflowConstants.REQUEST_TYPE_POST);
			if (!lTotalData.equals("")) {
				LOGGER.debug("lTotalData : " + lTotalData);
				JSONObject lTotalDataJson = new JSONObject(lTotalData);
				if (lTotalDataJson.has(LiteralConstants.RESULT)) {
					lJsonObject = lTotalDataJson.getJSONObject(LiteralConstants.RESULT)
							.getJSONObject(pInput.getString(WorkflowConstants.ORDER_ITEM_ID))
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
					ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY));
			String lInvoiceDocumentQuery = QueryHelper.getQueryByName("select_additional_details_by_shipment_number");
			List<String> lInvoiceDocumentQueryParam = new ArrayList<>();
			lInvoiceDocumentQueryParam.add(lShipmentNumber);
			List<HashMap<String, Object>> lInvoiceDocumentDataList = lmDataAccessObject
					.fetchValues(lInvoiceDocumentQuery, lInvoiceDocumentQueryParam);
			if (StringUtils.isNotEmpty(lInvoiceDocumentDataList)) {
				HashMap<String, Object> lInvoiceDocumentData = lInvoiceDocumentDataList.get(0);
				if (lInvoiceDocumentData.get(LiteralConstants.ADDITIONAL_DETAILS) != null) {
					String lInvoiceRequestDocPath = "";
					JSONObject lServiceExtraParamJson = new JSONObject(
							lInvoiceDocumentData.get(LiteralConstants.ADDITIONAL_DETAILS).toString());
					if (lServiceExtraParamJson.has(LiteralConstants.SERVICE_INVOICE_SUPPORT_DOCUMENT_PATH))
						lInvoiceRequestDocPath = lServiceExtraParamJson
								.getString(LiteralConstants.SERVICE_INVOICE_SUPPORT_DOCUMENT_PATH);
					if (StringUtils.isNotBlank(lInvoiceRequestDocPath)) {
						File lPdfFile = new File(lInvoiceRequestDocPath);
						boolean isFileExists = lPdfFile.exists();
						if (isFileExists) {
							lResponse = Response.ok((Object) lPdfFile);
							lResponse.header(LiteralConstants.CONTENT_DISPOSITION, LiteralConstants.ATTACHMENT_STRING + lPdfFile);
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
			if (pInputJson.has(WorkflowConstants.NUMBER)) {
				Shipment lDBShipment = this.getShipmentByNumber(pInputJson.getString(WorkflowConstants.NUMBER));
				if (lDBShipment == null) {
					systemExceptionObj.addException(new SystemException("221", LiteralConstants.INVALID_SHIPMENT_NUMBER));
				} else if (lDBShipment != null && StringUtils.isNotBlank(lDBShipment.getMkp_shipment_id())) {
					systemExceptionObj
							.addException(new SystemException("1219", LiteralConstants.CRAC_EXIST_FOR_THE_SHIPMENT));
				}
			}
			if (!pInputJson.has(WorkflowConstants.NUMBER) || pInputJson.getString(WorkflowConstants.NUMBER).equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("225",
						"Invalid Shipment Number n Service Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (!pInputJson.has(LiteralConstants.MKP_SHIPMENT_ID) || pInputJson.getString(LiteralConstants.MKP_SHIPMENT_ID).equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("220",
						"Invalid mkp shipment id in Service Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (!pInputJson.has(WorkflowConstants.CONSIGNEE_POST_ID)
					|| pInputJson.getString(WorkflowConstants.CONSIGNEE_POST_ID).equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("224",
						"Invalid consignee post id in Service Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (!pInputJson.has(WorkflowConstants.INVOICE) || (pInputJson.has(WorkflowConstants.INVOICE)
					&& !pInputJson.getJSONObject(WorkflowConstants.INVOICE).has("total_after_deduction"))) {
				SystemException systemExceptionStatus = new SystemException("224",
						"Invalid invoice/total_after_deduction in Service Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (pInputJson.has(LiteralConstants.ITEMS)) {
				for (int i = 0; i < pInputJson.getJSONArray(LiteralConstants.ITEMS).length(); i++) {
					if (!pInputJson.getJSONArray(LiteralConstants.ITEMS).getJSONObject(i).has(WorkflowConstants.ORDER_ITEM_ID)
							|| pInputJson.getJSONArray(LiteralConstants.ITEMS).getJSONObject(i).get(WorkflowConstants.ORDER_ITEM_ID).equals("")) {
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
				lResponse.put(LiteralConstants.ERROR_CODES, SystemException.getListException(systemExceptionObj));
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.INCORRECT_OR_INCOMPLETE_INPUT_PROVIDED);
			} else {
				String lShipmentNumber = pInputJson.getString(WorkflowConstants.NUMBER);
				lTransactionmanager.begin();
				lConnection = lServiceUtil.getConnection();
				lmDataAccessObject.setConnection(lConnection);

				String selectParentShipmentForUpdate = QueryHelper.getQueryByName(LiteralConstants.SELECT_SHIPMENT_FORUPDATE_QUERY);
				List<String> listParentShipmentForUpdate = new ArrayList<>();
				listParentShipmentForUpdate.add(lShipmentNumber);
				lmDataAccessObject.fetchValues(selectParentShipmentForUpdate, listParentShipmentForUpdate);

				String selectShipmentItemForUpdate = QueryHelper.getQueryByName(LiteralConstants.SELECT_SHIPMENTITEM_FORUPDATE_QUERY);
				List<String> listShipmentItemForUpdate = new ArrayList<>();
				listShipmentItemForUpdate.add(lShipmentNumber);
				lmDataAccessObject.fetchValues(selectShipmentItemForUpdate, listShipmentItemForUpdate);

				Shipment lDBShipment = getShipmentByNumber(lShipmentNumber);
				lDBShipment.setMkp_shipment_id(pInputJson.getString(LiteralConstants.MKP_SHIPMENT_ID));
				lDBShipment.setServiceAcceptedData(pInputJson.toString());

				JSONArray lShipmentJsonArray = pInputJson.getJSONArray(LiteralConstants.ITEMS);
				List<ShipmentItem> lDBShipmentItems = lDBShipment.getShipment_items();
				for (int i = 0; i < lShipmentJsonArray.length(); i++) {
					JSONObject pShipmentItem = lShipmentJsonArray.getJSONObject(i);
					for (int j = 0; j < lDBShipmentItems.size(); j++) {
						ShipmentItem lDBShipmentItem = lDBShipmentItems.get(j);
						if (pShipmentItem != null && pShipmentItem.getString(WorkflowConstants.ORDER_ITEM_ID)
								.equals(lDBShipmentItem.getOrder_item_id())) {
							lDBShipmentItem.setServiceAcceptedData(pShipmentItem.toString());
							break;
						}
					}
				}
				lDBShipment.setWfAction(WorkflowConstants.GEMSHIPMENT_STAGE_SHIPMENTACCEPTED);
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
					LOGGER.fatal(LiteralConstants.UNABLE_TO_CLOSE_CONNECTION + e.getMessage());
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
						.getQueryByName(LiteralConstants.SELECT_SERVICE_ACCEPTED_DATA_BY_SHIPMENT_NUMBER_QUERY);
				String lServiceExtraParam = null;
				for (int i = 0; i < lDataList.size(); i++) {
					lServiceExtraParam = lDataList.get(i).get(LiteralConstants.ADDITIONAL_DETAILS) == null ? ""
							: lDataList.get(i).get(LiteralConstants.ADDITIONAL_DETAILS).toString();
					if (StringUtils.isNotBlank(lServiceExtraParam)) {
						Shipment lShipment = (Shipment) StringUtils.convertJsonToEntity(lServiceExtraParam,
								Shipment.class);
						if (pBillingStartDate.compareTo(lShipment.getBillingStartDate()) == 0
								&& pBillingEndDate.compareTo(lShipment.getBillingEndDate()) == 0) {

							String lShipmentNumber = lDataList.get(i).get(WorkflowConstants.SHIPMENT_NUMBER).toString();
							List<String> lshipmentAccptedInputParam = new ArrayList<>();
							lshipmentAccptedInputParam.add(lShipmentNumber);
							List<HashMap<String, Object>> lShipmentAcceptedData = lmDataAccessObject
									.fetchValues(lShipmentAcceptedDataQuery, lshipmentAccptedInputParam);
							if (StringUtils.isNotEmpty(lShipmentAcceptedData)) {
								if (lShipmentAcceptedData.get(0).get(LiteralConstants.SERVICE_ACCEPTED_DATA) != null) {
									JSONObject lServiceShipmentAccepted = new JSONObject(
											lShipmentAcceptedData.get(0).get(LiteralConstants.SERVICE_ACCEPTED_DATA).toString());
									if (lServiceShipmentAccepted.has(LiteralConstants.IS_REJECTED))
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
			if (pInputJson.has(WorkflowConstants.NUMBER)) {
				Shipment lDBShipment = this.getShipmentByNumber(pInputJson.getString(WorkflowConstants.NUMBER));
				if (lDBShipment == null) {
					systemExceptionObj.addException(new SystemException("221", LiteralConstants.INVALID_SHIPMENT_NUMBER));
				} else if (lDBShipment != null && StringUtils.isNotBlank(lDBShipment.getMkp_shipment_id())
						&& WorkflowConstants.SERVICE_STATUS_REJECTED.equalsIgnoreCase(lDBShipment.getInvoiceStatus())) {
					systemExceptionObj
					.addException(new SystemException("1241", "Service Invoice already rejected successfully"));
				} else if (lDBShipment != null && StringUtils.isNotBlank(lDBShipment.getMkp_shipment_id())) {
					systemExceptionObj
							.addException(new SystemException("1219", LiteralConstants.CRAC_EXIST_FOR_THE_SHIPMENT));
				}
			}
			if (!pInputJson.has(WorkflowConstants.NUMBER) || pInputJson.getString(WorkflowConstants.NUMBER).equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("225",
						"Invalid Shipment Number in Service Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (!pInputJson.has(LiteralConstants.MKP_SHIPMENT_ID) || pInputJson.getString(LiteralConstants.MKP_SHIPMENT_ID).equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("220",
						"Invalid mkp shipment id in Service Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (!pInputJson.has(WorkflowConstants.CONSIGNEE_POST_ID)
					|| pInputJson.getString(WorkflowConstants.CONSIGNEE_POST_ID).equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("224",
						"Invalid consignee post id in Service Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (!pInputJson.has(LiteralConstants.REJECTED_REASON_1) || pInputJson.getString(LiteralConstants.REJECTED_REASON_1).equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("1235",
						"Invalid rejection reason in Service Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (!pInputJson.has(LiteralConstants.IS_REJECTED) || pInputJson.getString(LiteralConstants.IS_REJECTED).equalsIgnoreCase("")) {
				SystemException systemExceptionStatus = new SystemException("1236",
						"Invalid rejected flag in Service Shipment Acceptance");
				systemExceptionObj.addException(systemExceptionStatus);
			}
			if (systemExceptionObj.getListException() != null) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(LiteralConstants.ERROR_CODES, SystemException.getListException(systemExceptionObj));
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.INCORRECT_OR_INCOMPLETE_INPUT_PROVIDED);
			} else {
				String lShipmentNumber = pInputJson.getString(WorkflowConstants.NUMBER);
				lTransactionmanager.begin();
				lConnection = lServiceUtil.getConnection();
				lmDataAccessObject.setConnection(lConnection);

				String selectParentShipmentForUpdate = QueryHelper.getQueryByName(LiteralConstants.SELECT_SHIPMENT_FORUPDATE_QUERY);
				List<String> listParentShipmentForUpdate = new ArrayList<>();
				listParentShipmentForUpdate.add(lShipmentNumber);
				lmDataAccessObject.fetchValues(selectParentShipmentForUpdate, listParentShipmentForUpdate);

				Shipment lDBShipment = getShipmentByNumber(lShipmentNumber);
				lDBShipment.setMkp_shipment_id(pInputJson.getString(LiteralConstants.MKP_SHIPMENT_ID));
				lDBShipment.setServiceAcceptedData(pInputJson.toString());

				lDBShipment.setWfAction(WorkflowConstants.GEMSHIPMENT_STAGE_SHIPMENTACCEPTED);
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
					LOGGER.fatal(LiteralConstants.UNABLE_TO_CLOSE_CONNECTION, e.getMessage());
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
				JSONObject lArxResponseJSON = ArxUtility.getUserDetailsByArxUserId(lInputJson.getString(LiteralConstants.ARX_USER_ID));
				if (JSONUtility.isSuccessResponse(lArxResponseJSON)) {
					JSONObject lArxJSON = lArxResponseJSON.optJSONObject(LiteralConstants.ARX_DATA);
					if (lArxJSON != null) {
						JSONArray lJsonEntityDetailsArray = lArxJSON.optJSONArray(LiteralConstants.ENTITYDETAILS);
						if (lJsonEntityDetailsArray != null) {
							for (int i = 0; i < lJsonEntityDetailsArray.length(); i++) {
								JSONObject lEntityJson = lJsonEntityDetailsArray.optJSONObject(i);
								if (lEntityJson != null && StringUtils.isNotBlank(lEntityJson.optString(LiteralConstants.PARENTID))
										&& lEntityJson.getString(LiteralConstants.PARENTID)
												.equalsIgnoreCase(WorkflowConstants.SELLER_PARENT_ID)) {
									if (lEntityJson.has(LiteralConstants.ENTITYENV)) {
										JSONObject entityEnv = lEntityJson.getJSONObject(LiteralConstants.ENTITYENV);
										JSONObject lEInvoiceData = this
												.getEInvoiceData(lEntityJson.getString(LiteralConstants.ENTITY));
										if (lEInvoiceData.length() != 0) {
											lResponse.put("einvoiceData", lEInvoiceData);
											String lCategoryExcluded = lEInvoiceData.getString("category_excluded");
											boolean lSelfDeclaration = lEInvoiceData.getBoolean("self_declaration");
											BigDecimal lTurnOverAmount = new BigDecimal(
													lEInvoiceData.getString(WorkflowConstants.TURNOVER)).setScale(2,
															BigDecimal.ROUND_HALF_EVEN);
											BigDecimal leInvoiceTurnOverAmountLimit = new BigDecimal(
													ConfigReader.getProperty("eInvoiceTurnOverAmountLimit")).setScale(2,
															BigDecimal.ROUND_HALF_EVEN);
											lResponse.put(WorkflowConstants.TURNOVER_AMOUNT, lTurnOverAmount);
											if (!lSelfDeclaration) {
												isFailure = true;
												lFailureString = "Self Declaration is false!!";
												break;
											} else {
												if (lCategoryExcluded.equalsIgnoreCase("no")) {
													if (lTurnOverAmount.compareTo(leInvoiceTurnOverAmountLimit) >= 0) {
														lResponse.put(LiteralConstants.SHOW_EINVOICE_UPLOAD, true);
														lResponse.put(WorkflowConstants.DECLARATION_TYPE, "1");
													} else {
														lResponse.put(LiteralConstants.SHOW_EINVOICE_UPLOAD, false);
														lResponse.put(WorkflowConstants.DECLARATION_TYPE, "3");
													}
												} else if (lCategoryExcluded.equalsIgnoreCase("yes")) {
													if (lTurnOverAmount.compareTo(leInvoiceTurnOverAmountLimit) >= 0) {
														//GEMOMSUP-5110
														lResponse.put(LiteralConstants.SHOW_EINVOICE_UPLOAD, false);
														lResponse.put(WorkflowConstants.DECLARATION_TYPE, "2");
													} else {
														lResponse.put(LiteralConstants.SHOW_EINVOICE_UPLOAD, false);
														lResponse.put(WorkflowConstants.DECLARATION_TYPE, "4");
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
														if (lJsonCompanyAddress.optString(WorkflowConstants.TYPE_OF_ADDRESS) == null
																|| (lJsonCompanyAddress.getString(WorkflowConstants.TYPE_OF_ADDRESS)
																		.equalsIgnoreCase(
																				WorkflowConstants.TYPE_OF_SELLER_ADDRESS_REGISTERED)
																		&& !lJsonCompanyAddress.optString(LiteralConstants.STATUS, "")
																				.equals("active"))) {
															if (!isFailure) {
																isFailure = true;
																lFailureString = "No Registered address found";
															}
														} else if (lJsonCompanyAddress
																.optString(WorkflowConstants.TYPE_OF_ADDRESS) != null
																&& lJsonCompanyAddress.getString(WorkflowConstants.TYPE_OF_ADDRESS)
																		.equalsIgnoreCase(
																				WorkflowConstants.TYPE_OF_SELLER_ADDRESS_REGISTERED)
																&& lJsonCompanyAddress.optString(LiteralConstants.STATUS, "")
																		.equals("active")) {
															JSONObject lGstindata = new JSONObject(
																	lJsonCompanyAddress.optString("gstin_data", "{}"));
															if (lGstindata.has(LiteralConstants.REGISTERED)) {
																isFailure = false;
																if (lGstindata.optString(LiteralConstants.REGISTERED, "").trim()
																		.equals("yes")
																		&& lGstindata.optString("registered_as", "")
																				.trim().equals("composition_scheme")) {
																	if (lJsonCompanyAddress
																			.optBoolean("is_gstin_verified", false)) {
																		lResponse.put(WorkflowConstants.IS_COMPOSITION_SCHEME, true);
																		lResponse.put(WorkflowConstants.IS_NORMAL_TAX_PAYER, false);
																		lResponse.put(WorkflowConstants.IS_UNREGISTERED_SELLER, false);
																	} else {
																		isGstinVerified = false;
																		lFailureString = "GSTIN not verified";
																	}
																}
																if (lGstindata.optString(LiteralConstants.REGISTERED, "").trim()
																		.equals("yes")
																		&& lGstindata.optString("registered_as").trim()
																				.equals("normal_tax_payer")) {
																	if (lJsonCompanyAddress
																			.optBoolean("is_gstin_verified", false)) {
																		lResponse.put(WorkflowConstants.IS_COMPOSITION_SCHEME, false);
																		lResponse.put(WorkflowConstants.IS_UNREGISTERED_SELLER, false);
																		lResponse.put(WorkflowConstants.IS_NORMAL_TAX_PAYER, true);
																	} else {
																		isGstinVerified = false;
																		lFailureString = "GSTIN not verified";
																	}
																}
																if (lGstindata.optString(LiteralConstants.REGISTERED, "").trim()
																		.equals("no")) {
																	lResponse.put(WorkflowConstants.IS_COMPOSITION_SCHEME, false);
																	lResponse.put(WorkflowConstants.IS_UNREGISTERED_SELLER, true);
																	lResponse.put(WorkflowConstants.IS_NORMAL_TAX_PAYER, false);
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
				lFailureString = LiteralConstants.INVALID_ARX_USER_ID;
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
		String lSellerEinvoiceDeclaration = ConfigReader.getProperty("sellerEInvoiceDeclaration") + pInput + "&auth_token=" + ConfigReader.getProperty(WorkflowConstants.INFI_AUTH_TOKEN);
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Inside getEInvoiceData : lSellerEinvoiceDeclaration : " + lSellerEinvoiceDeclaration);
		}
		String lUrlResponse = WebServiceUtil.getResponse(lSellerEinvoiceDeclaration, "", "",WorkflowConstants.REQUEST_TYPE_GET);
		if (!StringUtils.isEmpty(lUrlResponse)) {
			JSONObject lResponseJSON = new JSONObject(lUrlResponse);
			if(lResponseJSON.has(LiteralConstants.RESULT) && !lResponseJSON.isNull(LiteralConstants.RESULT)) {
				JSONObject lResultJson = lResponseJSON.getJSONObject(LiteralConstants.RESULT);
				if(lResultJson.has(WorkflowConstants.EINVOICE_DATA) && !lResultJson.isNull(WorkflowConstants.EINVOICE_DATA)) {
					return lResultJson.getJSONObject(WorkflowConstants.EINVOICE_DATA);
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
					ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY));
			String lEwaybillDocumentQuery = QueryHelper.getQueryByName("select_additional_details_by_shipment_number");
			List<String> lEwaybillDocumentQueryParam = new ArrayList<>();
			lEwaybillDocumentQueryParam.add(lShipmentNumber);
			List<HashMap<String, Object>> lEwaybillDocumentDataList = lmDataAccessObject
					.fetchValues(lEwaybillDocumentQuery, lEwaybillDocumentQueryParam);
			if (StringUtils.isNotEmpty(lEwaybillDocumentDataList)) {
				HashMap<String, Object> lEwaybillDocumentData = lEwaybillDocumentDataList.get(0);
				if (lEwaybillDocumentData.get(LiteralConstants.ADDITIONAL_DETAILS) != null) {
					String lEwayBillRequestDocPath = "";
					JSONObject lEwayBillDocumentJson = new JSONObject(
							lEwaybillDocumentData.get(LiteralConstants.ADDITIONAL_DETAILS).toString());
					if (lEwayBillDocumentJson.has(LiteralConstants.E_WAY_BILL_DOCUMENT_PATH))
						lEwayBillRequestDocPath = lEwayBillDocumentJson.getString(LiteralConstants.E_WAY_BILL_DOCUMENT_PATH);
					if (StringUtils.isNotBlank(lEwayBillRequestDocPath)) {
						File lPdfFile = new File(lEwayBillRequestDocPath);
						boolean isFileExists = lPdfFile.exists();
						if (isFileExists) {
							lResponse = Response.ok((Object) lPdfFile);
							lResponse.header(LiteralConstants.CONTENT_DISPOSITION, LiteralConstants.ATTACHMENT_STRING + lPdfFile);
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
			String lMaxQuantityQuery = QueryHelper.getQueryByName(LiteralConstants.SELECT_SHIPMENT_ITEM_BY_CONTRACT_NUMBER_QUERY);
			List<String> lInputParamas = new ArrayList<>();
			lInputParamas.add(pContractNumber);
			lInputParamas.add(pConsigneeArxId);
			lInputParamas.add(pOrderItemId);
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lMaxQuantityQuery, lInputParamas);
			if (StringUtils.isNotEmpty(lDataList)) {
				for (int i = 0; i < lDataList.size(); i++) {
					if (StringUtils.isNotBlank(lDataList.get(i).get(LiteralConstants.ADDITIONAL_DETAILS).toString())) {
						String lServiceAdditioanlParams = lDataList.get(i).get(LiteralConstants.ADDITIONAL_DETAILS).toString();
						JSONObject lServiceAdditionalDetailsJson = new JSONObject(lServiceAdditioanlParams);
						if (lServiceAdditionalDetailsJson.has(LiteralConstants.INVOICING_QUANTITY_PARAMS)) {
							JSONArray lInvoicinQuantityParamsJsonArray = lServiceAdditionalDetailsJson
									.getJSONArray(LiteralConstants.INVOICING_QUANTITY_PARAMS);
							if (lInvoicinQuantityParamsJsonArray != null
									&& lInvoicinQuantityParamsJsonArray.length() > 0 && lInvoicinQuantityParamsJsonArray
											.getJSONObject(0).getString(LiteralConstants.CODE).equalsIgnoreCase(pCode)) {
								String lShipmentAcceptedDataQuery = QueryHelper
										.getQueryByName(LiteralConstants.SELECT_SERVICE_ACCEPTED_DATA_BY_SHIPMENT_NUMBER_QUERY);
								String lShipmentNumber = lDataList.get(i).get(WorkflowConstants.SHIPMENT_NUMBER).toString();
								List<String> lshipmentAccptedInputParam = new ArrayList<>();
								lshipmentAccptedInputParam.add(lShipmentNumber);
								List<HashMap<String, Object>> lShipmentAcceptedData = lmDataAccessObject
										.fetchValues(lShipmentAcceptedDataQuery, lshipmentAccptedInputParam);
								if (StringUtils.isNotEmpty(lShipmentAcceptedData)) {
									if (lShipmentAcceptedData.get(0).get(LiteralConstants.SERVICE_ACCEPTED_DATA) != null) {
										JSONObject lServiceShipmentAccepted = new JSONObject(
												lShipmentAcceptedData.get(0).get(LiteralConstants.SERVICE_ACCEPTED_DATA).toString());
										if (!(lServiceShipmentAccepted.has(LiteralConstants.IS_REJECTED)))
											lTempQty = lTempQty.add(new BigDecimal(lInvoicinQuantityParamsJsonArray
													.getJSONObject(0).getDouble(WorkflowConstants.VALUE)));
									} else
										lTempQty = lTempQty.add(new BigDecimal(
												lInvoicinQuantityParamsJsonArray.getJSONObject(0).getDouble(WorkflowConstants.VALUE)));
								} else
									lTempQty = lTempQty.add(new BigDecimal(
											lInvoicinQuantityParamsJsonArray.getJSONObject(0).getDouble(WorkflowConstants.VALUE)));
							}
						}
					}
				}
			}
			lQtyJson.put("remainingQty", pMaxQty.subtract(lTempQty).toString());
			lTempQty = lTempQty.add(pQty);
			if (lTempQty.compareTo(pMaxQty) > 0)
				isMaxQuantityReached = true;
			lQtyJson.put(LiteralConstants.IS_MAX_QUANTITY_REACHED, isMaxQuantityReached);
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
			lPayloadJson.put(LiteralConstants.CONTRACT_NUMBER, lDBShipment.getOrder_number());
			lPayloadJson.put(WorkflowConstants.CONSIGNEE_POST_ID, lDBShipment.getPost_id());
			lPayloadJson.put(WorkflowConstants.SHIPMENT_ID, lDBShipment.getNumber());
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
								lShipmentItemJsonObject.put(LiteralConstants.SHIPMENT_ITEM_ID, lShipmentItem.getItemId());
								lShipmentItemJsonObject.put(LiteralConstants.STAGE, lPaymentPlan.getStage());
								lShipmentItemsJsonArray.put(lShipmentItemJsonObject);
							}
						}
					}
				}
			}
			lPayloadJson.put(LiteralConstants.SHIPMENT_ITEMS, lShipmentItemsJsonArray);
			lRequestJson.put(WorkflowConstants.PAYLOAD, lPayloadJson);
			lRequestJson.put(LiteralConstants.AUTH_TOKEN, ConfigReader.getProperty(WorkflowConstants.INFI_AUTH_TOKEN));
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
			lRequestJson.put(WorkflowConstants.PAYLOAD, lPayloadJson);

			if (LOGGER.isDebugEnabled())
				LOGGER.debug("raisePaymentRequest : lRequestJson :: " + lRequestJson.toString());

			ClientResponse response = WebServiceUtil.getClientResponse(
					ConfigReader.getProperty("RAISE_PAYMENT_REQUEST_URL"), lRequestJson.toString(),
					MediaType.APPLICATION_JSON);
			JSONObject lResponseJSON = new JSONObject(response.getEntity(String.class));
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("raisePaymentRequest : lResponseJSON : " + lResponseJSON.toString());
			if (response.getStatus() == Status.OK.getStatusCode()) {
				if (lResponseJSON.has(LiteralConstants.META)
						&& lResponseJSON.getJSONObject(LiteralConstants.META).optString(LiteralConstants.RESULT).equals("success")) {
					if (StringUtils.isNotBlank(lDBShipment.getAdditionalDetails())) {
						JSONObject lAdditionalDetails = new JSONObject(lDBShipment.getAdditionalDetails());
						String lPaymentRequestStatus = lAdditionalDetails.optString(LiteralConstants.PAYMENT_REQUEST_STATUS, "");
						if (lPaymentRequestStatus.equalsIgnoreCase("") || (StringUtils.isNotBlank(lPaymentRequestStatus)
								&& lPaymentRequestStatus.equalsIgnoreCase(LiteralConstants.REJECTED))) {
							lAdditionalDetails.put(LiteralConstants.PAYMENT_REQUEST_STATUS, "initiated");
							lAdditionalDetails.put("ict_workflow_id", lIctWorkflowID);
							lDBShipment.setAdditionalDetails(lAdditionalDetails.toString());
						}
					} else {
						JSONObject lAdditionalDetails = new JSONObject();
						lAdditionalDetails.put(LiteralConstants.PAYMENT_REQUEST_STATUS, "initiated");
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
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lResponseJSON.getString(LiteralConstants.RESULT));
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Something went wrong. Please try again.");
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
							lResponseJSON.getJSONObject(LiteralConstants.META).getString(LiteralConstants.MESSAGE));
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
			if (pShipmentDetailsJSON.has(WorkflowConstants.SHIPMENT_ID)
					&& StringUtils.isNotBlank(pShipmentDetailsJSON.getString(WorkflowConstants.SHIPMENT_ID))) {
				lDBShipment = this.getShipmentByNumber(pShipmentDetailsJSON.getString(WorkflowConstants.SHIPMENT_ID));
				if (lDBShipment != null) {
					Order lDbOrder = null;
					IOrderService lOrderService = new OrderServiceImpl();
					lDbOrder = lOrderService.getOrder(lDBShipment.getOrder_number());
					JSONObject lShipmentItemJSON;
					JSONObject lPaymentPlanJSON;
					if (pShipmentDetailsJSON.has(LiteralConstants.SHIPMENT_ITEMS)) {
						for (int i = 0; i < pShipmentDetailsJSON.getJSONArray(LiteralConstants.SHIPMENT_ITEMS).length(); i++) {
							lShipmentItemJSON = pShipmentDetailsJSON.getJSONArray(LiteralConstants.SHIPMENT_ITEMS).getJSONObject(i);
							if (lShipmentItemJSON.has(LiteralConstants.SHIPMENT_ITEM_ID)
									&& StringUtils.isNotBlank(pShipmentDetailsJSON.getString(WorkflowConstants.SHIPMENT_ID))) {
								lShipmentItemsJson.put(LiteralConstants.SHIPMENT_ITEM_ID,
										pShipmentDetailsJSON.getString(WorkflowConstants.SHIPMENT_ID));
							}
							if (lShipmentItemJSON.getJSONArray(LiteralConstants.PAYMENT_PLANS).getJSONObject(i).has(LiteralConstants.STAGE)) {
								for (int j = 0; j < lShipmentItemJSON.getJSONArray(LiteralConstants.PAYMENT_PLANS).length(); j++) {
									lPaymentPlanJSON = lShipmentItemJSON.getJSONArray(LiteralConstants.PAYMENT_PLANS).getJSONObject(i);
									if (lPaymentPlanJSON.has(LiteralConstants.STAGE)
											&& StringUtils.isNotBlank(lPaymentPlanJSON.getString(LiteralConstants.STAGE))) {
										lPaymentPlanJson.put(LiteralConstants.STAGE, lPaymentPlanJSON.getString(LiteralConstants.STAGE));
									}
									if (lPaymentPlanJSON.has(LiteralConstants.STATUS)
											&& StringUtils.isNotBlank(lPaymentPlanJSON.getString(LiteralConstants.STATUS))) {
										lPaymentPlanJson.put(LiteralConstants.STATUS, lPaymentPlanJSON.getString(LiteralConstants.STATUS));
									}
									lShipmentItemsJson.put(LiteralConstants.PAYMENT_PLANS, lPaymentPlanJson);
									for (int k = 0; k < lDBShipment.getShipment_items().size(); k++) {
										ShipmentItem lShipmentItem = lDBShipment.getShipment_items().get(k);
										List<OrderItem> lOrderItems = lDbOrder.getOrderItems();
										for (OrderItem llOrderItem : lOrderItems) {
											if (lShipmentItem.getOrder_item_id().equals(llOrderItem.getItemId())) {
												for (PaymentPlan lPaymentPlan : llOrderItem.getPaymentPlans()) {
													if (StringUtils.isNotBlank(lPaymentPlan.getStage()) && lPaymentPlan
															.getStage().equals(lPaymentPlanJSON.getString(LiteralConstants.STAGE))) {
														if (StringUtils
																.isNotBlank(lDBShipment.getAdditionalDetails())) {
															JSONObject lAdditionalDetails = new JSONObject(
																	lDBShipment.getAdditionalDetails());
															if (StringUtils.isNotBlank(lAdditionalDetails
																	.optString(LiteralConstants.PAYMENT_REQUEST_STATUS))) {
																if (lPaymentPlanJSON.optString(LiteralConstants.STATUS)
																		.equalsIgnoreCase(LiteralConstants.REJECTED)) {
																	lAdditionalDetails.put(LiteralConstants.PAYMENT_REQUEST_STATUS,
																			LiteralConstants.REJECTED);
																	lDBShipment.setAdditionalDetails(
																			lAdditionalDetails.toString());
																	lResponse.put(WorkflowConstants.RESPONSE_CODE,
																			WorkflowConstants.SUCCESS);
																} else if (lPaymentPlanJSON.optString(LiteralConstants.STATUS)
																		.equalsIgnoreCase("approved")) {
																	lAdditionalDetails.put(LiteralConstants.PAYMENT_REQUEST_STATUS,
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
			String lPdfstorepath = ConfigReader.getProperty(LiteralConstants.NAS_DISPATCH_SLIP_FILE_PATH);
			String basePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
			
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
		String lMaxQuantityQuery = QueryHelper.getQueryByName(LiteralConstants.SELECT_SHIPMENT_ITEM_BY_CONTRACT_NUMBER_QUERY);
		List<String> lInputParamas = new ArrayList<>();
		lInputParamas.add(pContractNumber);
		lInputParamas.add(pConsigneeArxId);
		lInputParamas.add(pOrderItemId);
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lMaxQuantityQuery, lInputParamas);
		if (StringUtils.isNotEmpty(lDataList)) {
			for (int i = 0; i < lDataList.size(); i++) {
				if (StringUtils.isNotBlank(lDataList.get(i).get(LiteralConstants.ADDITIONAL_DETAILS).toString())) {
					String lServiceAdditioanlParams = lDataList.get(i).get(LiteralConstants.ADDITIONAL_DETAILS).toString();
					JSONObject lServiceAdditionalDetailsJson = new JSONObject(lServiceAdditioanlParams);
					if (lServiceAdditionalDetailsJson.has(LiteralConstants.TOTAL_BASE_COST)) {
						JSONObject lTotalBaseCostJsonObject = lServiceAdditionalDetailsJson
								.getJSONObject(LiteralConstants.TOTAL_BASE_COST);
						JSONObject lServiceNonDelivaryDeductions = lServiceAdditionalDetailsJson
								.getJSONObject(LiteralConstants.SERVICE_NON_DELIVERY_DEDUCTION);
						if (lTotalBaseCostJsonObject != null) {
							String lShipmentAcceptedDataQuery = QueryHelper.getQueryByName(
									"select_service_accepted_data_by_shipment_number_and_order_item_id");
							String lShipmentNumber = lDataList.get(i).get(WorkflowConstants.SHIPMENT_NUMBER).toString();
							List<String> lshipmentAccptedInputParam = new ArrayList<>();
							lshipmentAccptedInputParam.add(lShipmentNumber);
							lshipmentAccptedInputParam.add(pOrderItemId);
							List<HashMap<String, Object>> lShipmentAcceptedData = lmDataAccessObject
									.fetchValues(lShipmentAcceptedDataQuery, lshipmentAccptedInputParam);
							if (StringUtils.isNotEmpty(lShipmentAcceptedData)) {
								if (lShipmentAcceptedData.get(0).get(LiteralConstants.SHIPMENT_SERVICE_ACCEPTED_DATA) != null) {
									JSONObject lServiceShipmentAccepted = new JSONObject(lShipmentAcceptedData.get(0)
											.get(LiteralConstants.SHIPMENT_SERVICE_ACCEPTED_DATA).toString());
									if (!(lServiceShipmentAccepted.has(LiteralConstants.IS_REJECTED))) {
										JSONObject lServiceShipmentItemAcceptedDataJson = new JSONObject(
												lShipmentAcceptedData.get(0).get("shipmentitem_service_accepted_data")
														.toString());
										JSONArray lConsigneeServiceNonDelivaryDeductions = null;
										if (lServiceShipmentItemAcceptedDataJson.has(LiteralConstants.SERVICE_NON_DELIVERY_DEDUCTION))
											lConsigneeServiceNonDelivaryDeductions = lServiceShipmentItemAcceptedDataJson
													.getJSONArray(LiteralConstants.SERVICE_NON_DELIVERY_DEDUCTION);
										if (lConsigneeServiceNonDelivaryDeductions != null) {
											for (int lDedcutionCount = 0; lDedcutionCount < lConsigneeServiceNonDelivaryDeductions
													.length(); lDedcutionCount++) {
												JSONObject LserviceNondeliveryDeductionValue = lConsigneeServiceNonDelivaryDeductions
														.getJSONObject(lDedcutionCount).getJSONObject(WorkflowConstants.VALUE);
												lTempBaseTotalCost = lTempBaseTotalCost.subtract(new BigDecimal(
														LserviceNondeliveryDeductionValue.getDouble(WorkflowConstants.VALUE)));
											}
										}
										lTempBaseTotalCost = lTempBaseTotalCost
												.add(new BigDecimal(lTotalBaseCostJsonObject.getDouble(WorkflowConstants.VALUE)));
									}
								} else {
									lTempBaseTotalCost = lTempBaseTotalCost
											.add(new BigDecimal(lTotalBaseCostJsonObject.getDouble(WorkflowConstants.VALUE)));
									lTempBaseTotalCost = lTempBaseTotalCost
											.subtract(new BigDecimal(lServiceNonDelivaryDeductions.getDouble(WorkflowConstants.VALUE)));
								}
							} else {
								lTempBaseTotalCost = lTempBaseTotalCost
										.add(new BigDecimal(lTotalBaseCostJsonObject.getDouble(WorkflowConstants.VALUE)));
								lTempBaseTotalCost = lTempBaseTotalCost
										.subtract(new BigDecimal(lServiceNonDelivaryDeductions.getDouble(WorkflowConstants.VALUE)));
							}
						}
					}
				}
			}
		}
		lResponse.put("remainingTotalBaseCost", pMaxTotalBaseCost.subtract(lTempBaseTotalCost).toString());
		lTempBaseTotalCost = lTempBaseTotalCost.add(pTotalBaseCost);
		isMaxTotalBaseCostReached = lTempBaseTotalCost.compareTo(pMaxTotalBaseCost) > 0;
		lResponse.put(LiteralConstants.IS_MAX_TOTAL_BASE_COST_REACHED, isMaxTotalBaseCostReached);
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
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT_PARAMETER);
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
			String lMaxQuantityQuery = QueryHelper.getQueryByName(LiteralConstants.SELECT_SHIPMENT_ITEM_BY_CONTRACT_NUMBER_QUERY);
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
						if (StringUtils.isNotBlank(lDataList.get(i).get(LiteralConstants.ADDITIONAL_DETAILS).toString())) {
							String lServiceAdditioanlParams = lDataList.get(i).get(LiteralConstants.ADDITIONAL_DETAILS).toString();
							JSONObject lServiceAdditionalDetailsJson = new JSONObject(lServiceAdditioanlParams);
							if (lServiceAdditionalDetailsJson.has(LiteralConstants.ADD_ON)) {
								JSONObject addOnToatlObj = lServiceAdditionalDetailsJson.getJSONObject(LiteralConstants.ADD_ON);
								if (addOnToatlObj != null) {
								if(addOnToatlObj.has(pAddOnsObj.get(addOnCount).getCode())){
									JSONObject tempAddon = addOnToatlObj
											.getJSONObject(pAddOnsObj.get(addOnCount).getCode());
									String lShipmentAcceptedDataQuery = QueryHelper
											.getQueryByName(LiteralConstants.SELECT_SERVICE_ACCEPTED_DATA_BY_SHIPMENT_NUMBER_QUERY);
									String lShipmentNumber = lDataList.get(i).get(WorkflowConstants.SHIPMENT_NUMBER).toString();
									List<String> lshipmentAccptedInputParam = new ArrayList<>();
									lshipmentAccptedInputParam.add(lShipmentNumber);
									List<HashMap<String, Object>> lShipmentAcceptedData = lmDataAccessObject
											.fetchValues(lShipmentAcceptedDataQuery, lshipmentAccptedInputParam);
									if (StringUtils.isNotEmpty(lShipmentAcceptedData)) {
										if (lShipmentAcceptedData.get(0).get(LiteralConstants.SERVICE_ACCEPTED_DATA) != null) {
											JSONObject lServiceShipmentAccepted = new JSONObject(lShipmentAcceptedData
													.get(0).get(LiteralConstants.SERVICE_ACCEPTED_DATA).toString());
											if (!(lServiceShipmentAccepted.has(LiteralConstants.IS_REJECTED))) {
												if (tempAddon != null)
													lTempAddOnPrice = lTempAddOnPrice.add(
															new BigDecimal(tempAddon.getDouble((WorkflowConstants.VALUE).toString())));
											}
										} else {
											if (tempAddon != null)
												lTempAddOnPrice = lTempAddOnPrice
														.add(new BigDecimal(tempAddon.getDouble((WorkflowConstants.VALUE).toString())));
										}
									} else {
										if (tempAddon != null)
											lTempAddOnPrice = lTempAddOnPrice
													.add(new BigDecimal(tempAddon.getDouble((WorkflowConstants.VALUE).toString())));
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
						lQtyJson.put(LiteralConstants.REMAINING_ADD_ON_TOTAL, lTempMaxAddOnValue.subtract(lTempAddOnPrice));
						lTempAddOnPrice = lTempAddOnPrice.add(pAddOnsObj.get(addOnCount).getValue());
						if (lTempAddOnPrice.compareTo(lTempMaxAddOnValue) > 0) {
							isMaxAddOnPriceReached = true;
							lQtyJson.put(LiteralConstants.CODE, pAddOnsObj.get(addOnCount).getCode());
							lQtyJson.put(LiteralConstants.DISPLAY_NAME_1, pAddOnsObj.get(addOnCount).getDisplayName());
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
						lQtyJson.put(LiteralConstants.REMAINING_ADD_ON_TOTAL, lTempMaxAddOnValue.subtract(lTempAddOnPrice));
						lTempAddOnPrice = lTempAddOnPrice.add(pAddOnsObj.get(addOnCount).getValue());
						if (lTempAddOnPrice.compareTo(lTempMaxAddOnValue) > 0) {
							isMaxAddOnPriceReached = true;
							lQtyJson.put(LiteralConstants.CODE, pAddOnsObj.get(addOnCount).getCode());
							lQtyJson.put(LiteralConstants.DISPLAY_NAME_1, pAddOnsObj.get(addOnCount).getDisplayName());
							break;
						}
					}
				}
			}
			lQtyJson.put(LiteralConstants.IS_MAX_ADD_ON_PRICE_REACHED, isMaxAddOnPriceReached);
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
					ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY));
			String lPVCDocumentQuery = QueryHelper.getQueryByName("select_additional_details_by_shipment_item_id");
			List<String> lPVCDocumentQueryParam = new ArrayList<>();
			lPVCDocumentQueryParam.add(lShipmentItemNumber);
			List<HashMap<String, Object>> lPVCDocumentDataList = lmDataAccessObject.fetchValues(lPVCDocumentQuery,
					lPVCDocumentQueryParam);
			if (StringUtils.isNotEmpty(lPVCDocumentDataList)) {
				HashMap<String, Object> lPVCDocumentData = lPVCDocumentDataList.get(0);
				if (lPVCDocumentData.get(LiteralConstants.ADDITIONAL_DETAILS) != null) {
					String lPVCRequestDocPath = "";
					JSONObject lPVCDocumentJson = new JSONObject(lPVCDocumentData.get(LiteralConstants.ADDITIONAL_DETAILS).toString());
					if (lPVCDocumentJson.has(LiteralConstants.PVC_DOCUMENT_PATH))
						lPVCRequestDocPath = lPVCDocumentJson.getString(LiteralConstants.PVC_DOCUMENT_PATH);
					if (StringUtils.isNotBlank(lPVCRequestDocPath)) {
						File lPdfFile = new File(lPVCRequestDocPath);
						boolean isFileExists = lPdfFile.exists();
						if (isFileExists) {
							lResponse = Response.ok((Object) lPdfFile);
							lResponse.header(LiteralConstants.CONTENT_DISPOSITION, LiteralConstants.ATTACHMENT_STRING + lPdfFile);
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
					if (lJsonObject.has(WorkflowConstants.PAYLOAD)) {
						JSONObject lContractJson = lJsonObject.getJSONObject(WorkflowConstants.PAYLOAD);
						if (JSONUtility.isValueBlank(lContractJson, LiteralConstants.CONTRACT_NUMBER)) {
							String lContractNumber = lContractJson.getString(LiteralConstants.CONTRACT_NUMBER);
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
																	.optString(LiteralConstants.IS_ESIGN_DONE);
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
									ldataResponse.put(LiteralConstants.CONTRACT_NUMBER, lContractNumber);
									ldataResponse.put("is_invoice_generated", lInvoiceCheck);
									lResponse.put(LiteralConstants.DATA, ldataResponse);
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								} else {
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "contract number does not exist");
								}
							} catch (SystemException e) {
								LOGGER.fatal("Exception checkShahayOrderInvoiceStatus : " + e.getLocalizedMessage());
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT_PARAMETER);
							}

						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid/Missing Contract Number!!");
						}

					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT_PARAMETER);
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
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT_PARAMETER);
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
		String lOrgId = pInputJson.optString(LiteralConstants.ORGANIZATION_ID, null);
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

			lDriverDetails.put(LiteralConstants.TOTAL, JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getUber().getDriverFeeTotal(), lTotalBaseCostCurrency));
			lDriverDetails.put(WorkflowConstants.TAXABLE_AMOUNT, JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getUber().getTaxableAmount(), lTotalBaseCostCurrency));
			lDriverDetails.put(LiteralConstants.CGST, JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getUber().getCgst(), lTotalBaseCostCurrency));
			lDriverDetails.put(LiteralConstants.SGST, JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getUber().getSgst(), lTotalBaseCostCurrency));
			lDriverDetails.put(LiteralConstants.IGST, JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getUber().getIgst(), lTotalBaseCostCurrency));
			lDriverDetails.put("gst", JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getUber().getGst(), lTotalBaseCostCurrency));
			lDriverDetails.put(WorkflowConstants.ROUNDING_OFF, JSONUtility.convertAmountAndCurrencyToJson(BigDecimal.valueOf(pShipmentItem.getUber().getRoundingOff()), lTotalBaseCostCurrency));
			lDriverDetails.put(WorkflowConstants.TAX_RATE, pShipmentItem.getUber().getTaxRate());
			lDriverDetails.put(WorkflowConstants.SAC_CODE, pShipmentItem.getUber().getSacCode());
			lUberDetails.put("driver_details", lDriverDetails);

			lUber.put("uber", lUberDetails);

			lUber.put(WorkflowConstants.TAX_RATE, lAdditionalDetails.optString(WorkflowConstants.TAX_RATE));
			lUber.put(WorkflowConstants.TAXABLE_AMOUNT, lAdditionalDetails.optString(WorkflowConstants.TAXABLE_AMOUNT));
			lUber.put(LiteralConstants.CGST, JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getCGST(), lTotalBaseCostCurrency));
			lUber.put(LiteralConstants.SGST, JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getB_sgst().add(pShipmentItem.getB_igst()).add(pShipmentItem.getB_utgst()), lTotalBaseCostCurrency));
			lUber.put(LiteralConstants.IGST, JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getB_igst(), lTotalBaseCostCurrency));
			lUber.put("gst", JSONUtility.convertAmountAndCurrencyToJson(pShipmentItem.getTotalGST(), lTotalBaseCostCurrency));
			lUber.put(WorkflowConstants.ROUNDING_OFF, lAdditionalDetails.optString(WorkflowConstants.ROUNDING_OFF));
			lUber.put(WorkflowConstants.SAC_CODE, lAdditionalDetails.optString(WorkflowConstants.SAC_CODE));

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
				if (!JSONUtility.isValueBlank(lInputJson, WorkflowConstants.ORDER_NUMBER)
						&& !JSONUtility.isValueBlank(lInputJson, LiteralConstants.CONSIGNEE_ARX_ID_1)) {
					String lOrderNumber = lInputJson.optString(WorkflowConstants.ORDER_NUMBER);
					String lConsigneeArxId = lInputJson.optString(LiteralConstants.CONSIGNEE_ARX_ID_1);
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
							if(lData.get(LiteralConstants.TOTAL_VALUE_1) != null) {
								lTotalValue = lData.get(LiteralConstants.TOTAL_VALUE_1).toString();
								lInvoiceAmount = new BigDecimal(lTotalValue);
								if(lData.get(LiteralConstants.SERVICE_ACCEPTED_DATA) != null) {
									lServiceAcceptedData = new JSONObject(lData.get(LiteralConstants.SERVICE_ACCEPTED_DATA).toString());
									if(JSONUtility.isValueBlank(lServiceAcceptedData, LiteralConstants.IS_REJECTED)) {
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
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT_PARAMETER);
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
					if (lDataList.get(i).get(LiteralConstants.TOTAL_VALUE_1) != null) {
						BigDecimal lInvoiceAmount = new BigDecimal(lDataList.get(i).get(LiteralConstants.TOTAL_VALUE_1).toString());
						if (lDataList.get(i).get(LiteralConstants.SERVICE_ACCEPTED_DATA) != null) {
							JSONObject lServiceAcceptedData = new JSONObject(
									lDataList.get(i).get(LiteralConstants.SERVICE_ACCEPTED_DATA).toString());

							if (!(lServiceAcceptedData.has(LiteralConstants.IS_REJECTED))) {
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
						ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY));
				String lAdditionalDetailsQuery = QueryHelper.getQueryByName("select_additional_details_by_shipment_item_id");
				List<String> lAdditionalDetailsQueryParam = new ArrayList<>();
				lAdditionalDetailsQueryParam.add(lShipmentItemNumber);
				List<HashMap<String, Object>> lAdditionalDetailsDataList = lmDataAccessObject.fetchValues(lAdditionalDetailsQuery,
						lAdditionalDetailsQueryParam);
				if (StringUtils.isNotEmpty(lAdditionalDetailsDataList)) {
					HashMap<String, Object> lAdditionalDetailsData = lAdditionalDetailsDataList.get(0);
					if (lAdditionalDetailsData.get(LiteralConstants.ADDITIONAL_DETAILS) != null) {
						JSONObject lAdditionDetailsJson = new JSONObject(lAdditionalDetailsData.get(LiteralConstants.ADDITIONAL_DETAILS).toString());
						if(lAdditionDetailsJson.has(LiteralConstants.SVC_DETAILS) && lAdditionDetailsJson.get(LiteralConstants.SVC_DETAILS) != null && !JSONUtility.isValueBlank(lAdditionDetailsJson, LiteralConstants.SVC_DETAILS)) {
							JSONObject lSVCDetailsJson = new JSONObject(lAdditionDetailsJson.get(LiteralConstants.SVC_DETAILS).toString());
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
					lResponse.header(LiteralConstants.CONTENT_DISPOSITION, LiteralConstants.ATTACHMENT_STRING + lPdfFile);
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
			String lOrganizationId = lInputJson.optString(LiteralConstants.ORGANIZATION_ID);
			int lStart = lInputJson.optInt(LiteralConstants.START);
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
						lIncidentRaised = this.isIncidentRaised(lData.get(LiteralConstants.CONTRACT_NUMBER).toString());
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
		SimpleDateFormat lOrderDateFormat = new SimpleDateFormat(LiteralConstants.DATETIME_FORMAT);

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
			lContractNumber = lData.optString(LiteralConstants.CONTRACT_NUMBER);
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
			pPageSize = Integer.parseInt(lCount.get(0).get(LiteralConstants.TOTAL_COUNT).toString());
		lUninvoicedShipmentQuery.append(" limit ").append(pStart - 1).append(",").append(pPageSize);
		
		List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lUninvoicedShipmentQuery.toString(),
				lInputParamas);
		JSONArray dataList = new JSONArray();
		if (CollectionUtils.isNotEmpty(lDataList)) {
			for (HashMap<String, Object> lData : lDataList) {
				JSONObject data = new JSONObject(lData);
				if (lOrderDateMap.containsKey(data.optString(LiteralConstants.CONTRACT_NUMBER))) {
					lFormattedOrderDate = new SimpleDateFormat(LiteralConstants.DATE_PATTERN).format(lOrderDateFormat
							.parse(lOrderDateMap.get(data.optString(LiteralConstants.CONTRACT_NUMBER)).replace(".0", "")));
					data.put("order_date", lFormattedOrderDate);
				}
				if (data.has(LiteralConstants.CONTRACT_NUMBER) && data.get(LiteralConstants.CONTRACT_NUMBER) != null
						&& !JSONUtility.isValueBlank(data, LiteralConstants.CONTRACT_NUMBER) && data.has(LiteralConstants.CONSIGNEE_ARX_ID)
						&& data.get(LiteralConstants.CONSIGNEE_ARX_ID) != null && !JSONUtility.isValueBlank(data, LiteralConstants.CONSIGNEE_ARX_ID)
						&& data.has(LiteralConstants.ORDER_ITEM_ID) && data.get(LiteralConstants.ORDER_ITEM_ID) != null
						&& !JSONUtility.isValueBlank(data, LiteralConstants.ORDER_ITEM_ID)) {
					lIsDataUpdated = this.isOrderUpdated(data.optString(LiteralConstants.CONTRACT_NUMBER),
							data.optString(LiteralConstants.CONSIGNEE_ARX_ID), data.optString(LiteralConstants.ORDER_ITEM_ID));
				}
				data.put("isDataUpdated", lIsDataUpdated);
				dataList.put(data);
			}
		}
		lResponse.put("list", dataList);
		lResponse.put(LiteralConstants.TOTAL_COUNT, lCount.get(0).get(LiteralConstants.TOTAL_COUNT));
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
		if(CollectionUtils.isNotEmpty(lDataList) && lDataList.get(0).get(LiteralConstants.CONTRACT_NUMBER).equals(pContractNumber) ) {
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
			if (lResponseJSON.has(LiteralConstants.INCIDENT_EXISTS) && lResponseJSON.get(LiteralConstants.INCIDENT_EXISTS) != null) {
				lIncidentRaised = (Boolean) lResponseJSON.get(LiteralConstants.INCIDENT_EXISTS);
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
									ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY))));
					resultData.put(LiteralConstants.CONTRACT_NUMBER, data.optString(LiteralConstants.CONTRACT_NUMBER));
					resultData.put(WorkflowConstants.ORDER_ITEM_ID, data.optString(WorkflowConstants.ORDER_ITEM_ID));
					resultData.put(WorkflowConstants.REASON, data.optString(WorkflowConstants.REASON));
					String order_details=data.optString(LiteralConstants.ORDER_DETAILS);
					JSONObject convertJsonObj = new JSONObject(order_details);
						resultData.put(LiteralConstants.RECEIVED_PAYMENT_AMOUNT, convertJsonObj.optString(LiteralConstants.RECEIVED_PAYMENT_AMOUNT));
				
						resultData.put(LiteralConstants.COMMENTS, convertJsonObj.optString(LiteralConstants.COMMENTS));
						resultData.put(LiteralConstants.PENDING_SHIPMENT_STATUS, convertJsonObj.optString(LiteralConstants.PENDING_SHIPMENT_STATUS));
						if(StringUtils.isNotBlank(convertJsonObj.optString(LiteralConstants.PAYMENT_PROOF_DOC))) {
							resultData.put(LiteralConstants.PAYMENT_PROOF_DOC, true);	
						}else {
							resultData.put(LiteralConstants.PAYMENT_PROOF_DOC, false);
						}
						resultData.put(LiteralConstants.BALANCE_QTY_STATUS, convertJsonObj.optString(LiteralConstants.BALANCE_QTY_STATUS));
						resultData.put(LiteralConstants.RECEIVED_PAYMENT_DATE, convertJsonObj.optString(LiteralConstants.RECEIVED_PAYMENT_DATE));
					
						resultData.put(LiteralConstants.ACCEPTED_QTY_INVOICE_AMOUNT, convertJsonObj.optString(LiteralConstants.ACCEPTED_QTY_INVOICE_AMOUNT));
						resultData.put(LiteralConstants.QTY_ACCEPTED_BY_BUYER, convertJsonObj.optString(LiteralConstants.QTY_ACCEPTED_BY_BUYER));
						resultData.put(LiteralConstants.INVOICE_DATE, convertJsonObj.optString(LiteralConstants.INVOICE_DATE));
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
					ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY));
			final String lBulkPayementDocumentQuery = QueryHelper
					.getQueryByName("select_bulk_payment_path_by_id");
			final List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(lBulkPaymentId);
			final List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lBulkPayementDocumentQuery,
					lQueryParam);
			if (StringUtils.isNotEmpty(lDataList)) {
				final HashMap<String, Object> lResultRow = lDataList.get(0);
				if (lResultRow.get(LiteralConstants.ORDER_DETAILS) != null) {
					JSONObject convertJsonObj = new JSONObject(lResultRow.get(LiteralConstants.ORDER_DETAILS).toString());
					if(convertJsonObj.has(LiteralConstants.PAYMENT_PROOF_DOC)){
						bulkPaymentOrderPath=convertJsonObj.getString(LiteralConstants.PAYMENT_PROOF_DOC);
					}
					if (StringUtils.isNotBlank(bulkPaymentOrderPath)) {
						final File lPdfFile = new File(bulkPaymentOrderPath);
						final boolean isFileExists = lPdfFile.exists();
						if (isFileExists) {
							lResponse = Response.ok((Object) lPdfFile);
							lResponse.header(LiteralConstants.CONTENT_DISPOSITION, LiteralConstants.ATTACHMENT_STRING + lPdfFile);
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
				if( lOrderDetails.has(LiteralConstants.CONTRACT_NUMBER) && StringUtils.isNotBlank(lOrderDetails.getString(LiteralConstants.CONTRACT_NUMBER)) 
						&& lOrderDetails.getString(LiteralConstants.CONTRACT_NUMBER) != JSONObject.NULL) {
					lQueryParams.add(lOrderDetails.getString(LiteralConstants.CONTRACT_NUMBER));
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Contract number not found");
					return lResponse;
				}
				if( lOrderDetails.has(LiteralConstants.PARENT_SHIPMENT) && StringUtils.isNotBlank(lOrderDetails.getString(LiteralConstants.PARENT_SHIPMENT)) 
						&& lOrderDetails.getString(LiteralConstants.PARENT_SHIPMENT) != JSONObject.NULL) {
					lQueryParams.add(lOrderDetails.getString(LiteralConstants.PARENT_SHIPMENT));
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.PARENT_SHIPMENT_NUMBER_NOT_FOUND); // we can also fetch this from getOrder
					return lResponse;
				}
				if( lOrderDetails.has(WorkflowConstants.ORDER_ITEM_ID) && StringUtils.isNotBlank(lOrderDetails.getString(WorkflowConstants.ORDER_ITEM_ID)) 
						&& lOrderDetails.getString(WorkflowConstants.ORDER_ITEM_ID) != JSONObject.NULL) {
					lQueryParams.add(lOrderDetails.getString(WorkflowConstants.ORDER_ITEM_ID));
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.PARENT_SHIPMENT_NUMBER_NOT_FOUND); // we can also fetch this from getOrder
					return lResponse;
				}
				if( lOrderDetails.has(LiteralConstants.CONSIGNEE_ARX_ID) && StringUtils.isNotBlank(lOrderDetails.getString(LiteralConstants.CONSIGNEE_ARX_ID)) 
						&& lOrderDetails.getString(LiteralConstants.CONSIGNEE_ARX_ID) != JSONObject.NULL) {
					lQueryParams.add(lOrderDetails.getString(LiteralConstants.CONSIGNEE_ARX_ID));
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.PARENT_SHIPMENT_NUMBER_NOT_FOUND); // we can also fetch this from getOrder
					return lResponse;
				}
				if( lOrderDetails.has(LiteralConstants.ORDER_TYPE) && StringUtils.isNotBlank(lOrderDetails.getString(LiteralConstants.ORDER_TYPE)) 
						&& lOrderDetails.getString(LiteralConstants.ORDER_TYPE) != JSONObject.NULL) {
					lQueryParams.add(lOrderDetails.getString(LiteralConstants.ORDER_TYPE));
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order type not found");
					return lResponse;
				}
				JSONObject lOrderUpdateDetails = new JSONObject(); // Details provided by seller for updating order
				lOrderUpdateDetails.put(LiteralConstants.PENDING_SHIPMENT_STATUS, lOrderDetails.optString(LiteralConstants.PENDING_SHIPMENT_STATUS));
				lOrderUpdateDetails.put(LiteralConstants.QTY_ACCEPTED_BY_BUYER, lOrderDetails.optString(LiteralConstants.QTY_ACCEPTED_BY_BUYER));
				lOrderUpdateDetails.put(LiteralConstants.INVOICE_DATE, lOrderDetails.optString(LiteralConstants.INVOICE_DATE));
				lOrderUpdateDetails.put(LiteralConstants.ACCEPTED_QTY_INVOICE_AMOUNT, lOrderDetails.optString(LiteralConstants.ACCEPTED_QTY_INVOICE_AMOUNT));
				lOrderUpdateDetails.put(LiteralConstants.RECEIVED_PAYMENT_AMOUNT, lOrderDetails.optString(LiteralConstants.RECEIVED_PAYMENT_AMOUNT));
				lOrderUpdateDetails.put(LiteralConstants.RECEIVED_PAYMENT_DATE, lOrderDetails.optString(LiteralConstants.RECEIVED_PAYMENT_DATE));
				lOrderUpdateDetails.put(LiteralConstants.PAYMENT_PROOF_DOC, lOrderDetails.optString(LiteralConstants.PAYMENT_PROOF_DOC));
				lOrderUpdateDetails.put(LiteralConstants.BALANCE_QTY_STATUS, lOrderDetails.optString(LiteralConstants.BALANCE_QTY_STATUS));
				lOrderUpdateDetails.put(LiteralConstants.COMMENTS, lOrderDetails.optString(LiteralConstants.COMMENTS));
				lQueryParams.add(lOrderUpdateDetails.toString());
				lQueryParams.add(lOrderDetails.optString(WorkflowConstants.REASON));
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
		SimpleDateFormat lOrderDateFormat = new SimpleDateFormat(LiteralConstants.DATETIME_FORMAT);
		try {
			if (pRequest != null && !pRequest.isEmpty()) {
				lRequestJson = new JSONObject(pRequest);
			}
			if (lRequestJson != null && lRequestJson.has(LiteralConstants.ORGANIZATION_ID) && !lDownloadCsv) {
				lOrganisationId = lRequestJson.getString(LiteralConstants.ORGANIZATION_ID);
				lStart = lRequestJson.optInt(LiteralConstants.START);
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
				lPageSize = Integer.parseInt(lCount.get(0).get(LiteralConstants.TOTAL_COUNT).toString());
			}
			lSelectPendingCracOrders.append(" order BY s.contract_number DESC limit ").append(lStart-1).append(",").append(lPageSize);
			List<HashMap<String, Object>> listResult = lmDataAccessObject.fetchValues(lSelectPendingCracOrders.toString(), lParamList);
			if (StringUtils.isNotEmpty(listResult)) {
				for (HashMap<String, Object> lResultRow : listResult) {
					JSONObject lData = new JSONObject();
					lIncidentRaised = this.isIncidentRaised(lResultRow.get(LiteralConstants.CONTRACT_NUMBER).toString());
					if (!lIncidentRaised) {

						lFormattedOrderDate = new SimpleDateFormat(LiteralConstants.DATE_PATTERN).format(
								lOrderDateFormat.parse(lResultRow.get(LiteralConstants.CREATED_ON).toString().replace(".0", "")));

						lData.put(WorkflowConstants.CONTRACT_NUMBER, lResultRow.get(LiteralConstants.CONTRACT_NUMBER));
						lData.put("shipmentNumber", lResultRow.get(WorkflowConstants.SHIPMENT_NUMBER));
						lData.put(LiteralConstants.CONSIGNEE_ARX_ID_1, lResultRow.get(LiteralConstants.CONSIGNEE_ARX_ID));
						lData.put("consigneeName", lResultRow.get(LiteralConstants.CONSIGNEE_NAME));
						lData.put(LiteralConstants.ORDER_ITEM_ID, lResultRow.get("id"));
						lData.put("orderItemTitle", lResultRow.get(LiteralConstants.TITLE));
						lData.put("totalQuantity", lResultRow.get(WorkflowConstants.QUANTITY));
						lData.put(LiteralConstants.TOTAL_VALUE, lResultRow.get(LiteralConstants.TOTAL_VALUE));
						lData.put(LiteralConstants.CREATED_ON, lFormattedOrderDate);
						lData.put(WorkflowConstants.DB_GEM_INVOICE_NO, lResultRow.get(WorkflowConstants.DB_GEM_INVOICE_NO));
						lData.put("cracDate", lResultRow.get("crac_date"));
						lData.put("cracQty", lResultRow.get("crac_qty"));
						if (lResultRow.containsKey(LiteralConstants.CONTRACT_NUMBER) && lResultRow.get(LiteralConstants.CONTRACT_NUMBER) != null
								&& !lResultRow.get(LiteralConstants.CONTRACT_NUMBER).toString().isEmpty()
								&& lResultRow.containsKey(LiteralConstants.CONSIGNEE_ARX_ID)
								&& lResultRow.get(LiteralConstants.CONSIGNEE_ARX_ID) != null
								&& !lResultRow.get(LiteralConstants.CONSIGNEE_ARX_ID).toString().isEmpty()
								&& lResultRow.containsKey("id") && lResultRow.get("id") != null
								&& !lResultRow.get("id").toString().isEmpty()) {
							lIsDataUpdated = this.isOrderUpdated(lResultRow.get(LiteralConstants.CONTRACT_NUMBER).toString(),
									lResultRow.get(LiteralConstants.CONSIGNEE_ARX_ID).toString(), lResultRow.get("id").toString());
						}
						lData.put("isDataUpdated", lIsDataUpdated);
						lResponseList.put(lData);
					}
				}
			}
			lResponse.put("list", lResponseList);
			lResponse.put(LiteralConstants.TOTAL_COUNT, lCount.get(0).get(LiteralConstants.TOTAL_COUNT));
		} catch (SystemException | JSONException e) {
			e.printStackTrace();
		}
		
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("leaving getPendingCracOrders :: lResponse :: " + lResponseList);
		return lResponse;
	}

	@Override
	public JSONObject pushEbillStatus(String pRequest) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in pushEbillStatus : %s", pRequest);

		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lJsonObject = new JSONObject(pRequest);
			String lAuthToken = ConfigReader.getProperty("FMT_PAYMENT_AUTH_TOKEN");
			if (lJsonObject.has(LiteralConstants.AUTH_TOKEN) && lAuthToken.compareTo(lJsonObject.getString(LiteralConstants.AUTH_TOKEN)) == 0) {
				if (lJsonObject.has("payload")) {
					String payload = lJsonObject.getString("payload");
					JSONObject lJsonRequest = new JSONObject(payload);
					String pGemInvoiceNo = lJsonRequest.optString("gem_invoice_number");
					String pPaymentStatus = lJsonRequest.optString(LiteralConstants.PAYMENT_STATUS);

					if (StringUtils.isNotBlank(pGemInvoiceNo) && StringUtils.isNotBlank(pPaymentStatus)) {
						String lShipmentNumber = pGemInvoiceNo.replace("GEM-", "").trim();
						Shipment lDBShipment = this.getShipmentByNumber(lShipmentNumber);
						if (lDBShipment != null) {
							JSONObject lAdditionalDetails = StringUtils.isEmpty(lDBShipment.getAdditionalDetails()) ?
									 new JSONObject(): new JSONObject(lDBShipment.getAdditionalDetails());
									 lAdditionalDetails.put("pfms_status", pPaymentStatus);
							lDBShipment.setAdditionalDetails(lAdditionalDetails.toString());
							lResponse = this.updateShipment(lDBShipment);
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Data not found");
						}
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
								"gem invoice number or payment status  not found");
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input parameter");
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid auth_token found");
			}
		} catch (Exception e) {
			LOGGER.fatal("Excpetion in pushEbillStatus : ", e);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
		}
		return lResponse;
	}
	
}
