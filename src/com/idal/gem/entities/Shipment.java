/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.entities;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.annotations.SerializedName;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class Shipment extends WFEntity {

	private static final long serialVersionUID = 8758047751013211677L;
	private String number;
	private String consignee_arx_id;
	private String post_id;
	private String order_number;
	private String parentShipmentNumber = "-1";
	private String gemInvoiceNo;
	private String sellerInvoiceNo;
	private Date invoiceDate;
	private String status;
	private Date receivedDateTime;
	private Date deliveryDate;
	private String shipping_agent;
	private Date shipped_at;
	private String tracking_code;
	private List<ShipmentItem> shipment_items = new ArrayList<ShipmentItem>();
	private Date verification_date;
	private String dispatchMode;
	private Amount total;
	private String tracking_url;
	private String shipping_agent_code;
	private String paymentType;
	private String paymentData;
	private JsonElement paymentDataJson;
	private String invoiceFileName;
	private String crac_id;
	private String prc_id;
	private Date acceptanceDate;
	private String billingAddress;
	private String accountDetails;
	private String crac_doc_url;
	private String seller_invoice_document_path;
	private String seller_shipment_invoice_doc_name;
	private String sellerRegMobileNo;
	private String vendorGstinStatus;
	private boolean isOldPaymentStructure = false;
	private String tredsSellerEligible = "false";
	private String encryptedShipmentNumber;
	private String typeOfTransport;
	private String typeOfPackages;
	private String numberOfPackages;
	private String onlineMediumName;
	private Boolean displayDispatchSlip;
	@SerializedName("delivery_proof_document_path")
	private String deliveryProofDocumentPath;
	@SerializedName("delivery_proof_document_name")
	private String deliveryProofDocumentName;
	private Boolean displayShipment;
	private String mkp_shipment_id;
	private String invoice_type;
	private Boolean displayRectifInvoice;
	private Boolean displayReplInvoice;
	private BigDecimal totalRectifPendingQty;
	private BigDecimal totalReplPendingQty;
	private String parentGemInvoiceNo;
	private Boolean displayLotNo;
	private String placeOfSupply;
	private String placeOfSupplyState;
	private String supplyType;
	private String pos_Gstin;
	private String additionalDetails;
	@SerializedName("service_code")
	private String serviceCode;
	@SerializedName("billing_start_date")
	private Date billingStartDate;
	@SerializedName("billing_end_date")
	private Date billingEndDate;
	@SerializedName("service_invoice_support_document_path")
	private String serviceInvoiceSupportDocumentPath;
	@SerializedName("service_invoice_support_document_name")
	private String serviceInvoiceSupportDocumentName;
	private Amount totalBeforeDeduction;
	private String serviceAcceptedData;
	private Amount cracAmount;
	@SerializedName("e_way_bill_document_path")
	private String eWayBillDocumentPath;
	@SerializedName("e_way_bill_document_name")
	private String eWayBillDocumentName;
	private Boolean displayEwayBillDocument;
	private Boolean isCompositionScheme;
	private Boolean isUnregisteredSeller;
	private Boolean isNormalTaxPayer;
	private Boolean displayEncryptedShipmentNumber;
	private Boolean displayEsignDocuments;
	private Boolean isPaymentMode;
	@SerializedName("is_ict_variant")
	private String isIctVariant;
	private String declarationType;
	private String eInvoiceData;
	private String rejectedReason;
	private String invoiceStatus;
	/* START Changes for Integration with India Post - GEMFMT-1804 */
	private String indiaPostBookingDetails;
	/* END Changes for Integration with India Post - GEMFMT-1804 */
	/* START Addition of Claim reference number in CRAC API - GEMFMT-2505 */
	private String claimRefNo;
	/* END GEMFMT-2505 */
	
	private String serviceDeductionDocUrl;
	private String SDACUrl;
	private Boolean displaySDAC;
	private String editInvoice;
	
	//GEMMSIC-4072
	private String sellerSupportingDocPath;
	private String sellerTaxInvoiceUrl;	
	
	//excessSettlement
	private Boolean displayExcessDocument;
	private String excessDocPath;

	
	public String getSellerSupportingDocPath() {
		return sellerSupportingDocPath;
	}

	public void setSellerSupportingDocPath(String sellerSupportingDocPath) {
		this.sellerSupportingDocPath = sellerSupportingDocPath;
	}

	public String getSellerTaxInvoiceUrl() {
		return sellerTaxInvoiceUrl;
	}

	public void setSellerTaxInvoiceUrl(String sellerTaxInvoiceUrl) {
		this.sellerTaxInvoiceUrl = sellerTaxInvoiceUrl;
	}

	//GEMMSIC-4072 END
	

	
	public Date getVerification_date() {
		return verification_date;
	}

	public void setVerification_date(Date verification_date) {
		this.verification_date = verification_date;
	}

	public String getGemInvoiceNo() {
		return gemInvoiceNo;
	}

	public void setGemInvoiceNo(String gemInvoiceNo) {
		this.gemInvoiceNo = gemInvoiceNo;
	}

	public String getSellerInvoiceNo() {
		return sellerInvoiceNo;
	}

	public void setSellerInvoiceNo(String sellerInvoiceNo) {
		this.sellerInvoiceNo = sellerInvoiceNo;
	}

	public Date getInvoiceDate() {
		return invoiceDate;
	}

	public void setInvoiceDate(Date invoiceDate) {
		this.invoiceDate = invoiceDate;
	}

	public String getNumber() {
		return number;
	}

	public void setNumber(String number) {
		this.number = number;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public Date getReceivedDateTime() {
		return receivedDateTime;
	}

	public void setReceivedDateTime(Date receivedDateTime) {
		this.receivedDateTime = receivedDateTime;
	}

	public String getShipping_agent() {
		return shipping_agent;
	}

	public void setShipping_agent(String shipping_agent) {
		this.shipping_agent = shipping_agent;
	}

	public Date getShipped_at() {
		return shipped_at;
	}

	public void setShipped_at(Date shipped_at) {
		this.shipped_at = shipped_at;
	}

	public String getTracking_code() {
		return tracking_code;
	}

	public void setTracking_code(String tracking_code) {
		this.tracking_code = tracking_code;
	}

	public List<ShipmentItem> getShipment_items() {
		return shipment_items;
	}

	public void setShipment_items(List<ShipmentItem> shipment_items) {
		this.shipment_items = shipment_items;
	}

	public String getDispatchMode() {
		return dispatchMode;
	}

	public void setDispatchMode(String dispatchMode) {
		this.dispatchMode = dispatchMode;
	}

	public Amount getTotal() {
		return total;
	}

	public void setTotal(Amount total) {
		this.total = total;
	}

	public String getInvoiceFileName() {
		return invoiceFileName;
	}

	public void setInvoiceFileName(String invoiceFileName) {
		this.invoiceFileName = invoiceFileName;
	}

	public String getPost_id() {
		return post_id;
	}

	public void setPost_id(String post_id) {
		this.post_id = post_id;
	}

	public String getParentShipmentNumber() {
		return parentShipmentNumber;
	}

	public void setParentShipmentNumber(String parentShipmentNumber) {
		this.parentShipmentNumber = parentShipmentNumber;
	}

	public Date getDeliveryDate() {
		return deliveryDate;
	}

	public void setDeliveryDate(Date deliveryDate) {
		this.deliveryDate = deliveryDate;
	}

	public String getOrder_number() {
		return order_number;
	}

	public void setOrder_number(String order_number) {
		this.order_number = order_number;
	}

	public void addShipmentItem(ShipmentItem pShipmentItem) {
		this.shipment_items.add(pShipmentItem);
	}

	public String getConsignee_arx_id() {
		return consignee_arx_id;
	}

	public void setConsignee_arx_id(String consignee_arx_id) {
		this.consignee_arx_id = consignee_arx_id;
	}

	public String getTracking_url() {
		return tracking_url;
	}

	public void setTracking_url(String tracking_url) {
		this.tracking_url = tracking_url;
	}

	public String getShipping_agent_code() {
		return shipping_agent_code;
	}

	public void setShipping_agent_code(String shipping_agent_code) {
		this.shipping_agent_code = shipping_agent_code;
	}

	public String getCrac_id() {
		return crac_id;
	}

	public void setCrac_id(String crac_id) {
		this.crac_id = crac_id;
	}

	public String getPrc_id() {
		return prc_id;
	}

	public void setPrc_id(String prc_id) {
		this.prc_id = prc_id;
	}

	public Date getAcceptanceDate() {
		return acceptanceDate;
	}

	public void setAcceptanceDate(Date acceptanceDate) {
		this.acceptanceDate = acceptanceDate;
	}

	public String getPaymentData() {
		return paymentData;
	}

	public void setPaymentData(String paymentData) {
		this.paymentData = paymentData;
		try {
			JsonElement lPaymentData = new JsonParser().parse(paymentData);
			this.setPaymentDataJson(lPaymentData);
		} catch (Exception e) {

		}
	}

	public String getPaymentType() {
		return paymentType;
	}

	public void setPaymentType(String paymentType) {
		this.paymentType = paymentType;

	}

	public String getBillingAddress() {
		return billingAddress;
	}

	public void setBillingAddress(String billingAddress) {
		this.billingAddress = billingAddress;
	}

	public String getAccountDetails() {
		return accountDetails;
	}

	public void setAccountDetails(String accountDetails) {
		this.accountDetails = accountDetails;
	}

	public String getCrac_doc_url() {
		return crac_doc_url;
	}

	public void setCrac_doc_url(String crac_doc_url) {
		this.crac_doc_url = crac_doc_url;
	}

	public JsonElement getPaymentDataJson() {
		return paymentDataJson;
	}

	public void setPaymentDataJson(JsonElement paymentDataJson) {
		this.paymentDataJson = paymentDataJson;
	}

	public String getSeller_invoice_document_path() {
		return seller_invoice_document_path;
	}

	public void setSeller_invoice_document_path(String seller_invoice_document_path) {
		this.seller_invoice_document_path = seller_invoice_document_path;
	}

	public String getSeller_shipment_invoice_doc_name() {
		return seller_shipment_invoice_doc_name;
	}

	public void setSeller_shipment_invoice_doc_name(String seller_shipment_invoice_doc_name) {
		this.seller_shipment_invoice_doc_name = seller_shipment_invoice_doc_name;
	}

	public String getSellerRegMobileNo() {
		return sellerRegMobileNo;
	}

	public void setSellerRegMobileNo(String sellerRegMobileNo) {
		this.sellerRegMobileNo = sellerRegMobileNo;
	}

	public String getVendorGstinStatus() {
		return vendorGstinStatus;
	}

	public void setVendorGstinStatus(String vendorGstinStatus) {
		this.vendorGstinStatus = vendorGstinStatus;
	}

	public boolean isOldPaymentStructure() {
		return isOldPaymentStructure;
	}

	public void setOldPaymentStructure(boolean isOldPaymentStructure) {
		this.isOldPaymentStructure = isOldPaymentStructure;
	}

	public String getTredsSellerEligible() {
		return tredsSellerEligible;
	}

	public void setTredsSellerEligible(String tredsSellerEligible) {
		this.tredsSellerEligible = tredsSellerEligible;
	}

	public String getEncryptedShipmentNumber() {
		return encryptedShipmentNumber;
	}

	public void setEncryptedShipmentNumber(String encryptedShipmentNumber) {
		this.encryptedShipmentNumber = encryptedShipmentNumber;
	}

	public String getTypeOfTransport() {
		return typeOfTransport;
	}

	public void setTypeOfTransport(String typeOfTransport) {
		this.typeOfTransport = typeOfTransport;
	}

	public String getTypeOfPackages() {
		return typeOfPackages;
	}

	public void setTypeOfPackages(String typeOfPackages) {
		this.typeOfPackages = typeOfPackages;
	}

	public String getNumberOfPackages() {
		return numberOfPackages;
	}

	public void setNumberOfPackages(String numberOfPackages) {
		this.numberOfPackages = numberOfPackages;
	}

	public String getOnlineMediumName() {
		return onlineMediumName;
	}

	public void setOnlineMediumName(String onlineMediumName) {
		this.onlineMediumName = onlineMediumName;
	}

	public Boolean getDisplayDispatchSlip() {
		return displayDispatchSlip;
	}

	public void setDisplayDispatchSlip(Boolean displayDispatchSlip) {
		this.displayDispatchSlip = displayDispatchSlip;
	}

	public String getDeliveryProofDocumentPath() {
		return deliveryProofDocumentPath;
	}

	public void setDeliveryProofDocumentPath(String deliveryProofDocumentPath) {
		this.deliveryProofDocumentPath = deliveryProofDocumentPath;
	}

	public String getDeliveryProofDocumentName() {
		return deliveryProofDocumentName;
	}

	public void setDeliveryProofDocumentName(String deliveryProofDocumentName) {
		this.deliveryProofDocumentName = deliveryProofDocumentName;
	}

	public Boolean getDisplayShipment() {
		return displayShipment;
	}

	public void setDisplayShipment(Boolean displayShipment) {
		this.displayShipment = displayShipment;
	}

	public String getMkp_shipment_id() {
		return mkp_shipment_id;
	}

	public void setMkp_shipment_id(String mkp_shipment_id) {
		this.mkp_shipment_id = mkp_shipment_id;
	}

	public String getInvoice_type() {
		return invoice_type;
	}

	public void setInvoice_type(String invoice_type) {
		this.invoice_type = invoice_type;
	}

	public Boolean getDisplayRectifInvoice() {
		return displayRectifInvoice;
	}

	public void setDisplayRectifInvoice(Boolean displayRectifInvoice) {
		this.displayRectifInvoice = displayRectifInvoice;
	}

	public Boolean getDisplayReplInvoice() {
		return displayReplInvoice;
	}

	public void setDisplayReplInvoice(Boolean displayReplInvoice) {
		this.displayReplInvoice = displayReplInvoice;
	}

	public BigDecimal getTotalRectifPendingQty() {
		return totalRectifPendingQty;
	}

	public void setTotalRectifPendingQty(BigDecimal totalRectifPendingQty) {
		this.totalRectifPendingQty = totalRectifPendingQty;
	}

	public BigDecimal getTotalReplPendingQty() {
		return totalReplPendingQty;
	}

	public void setTotalReplPendingQty(BigDecimal totalReplPendingQty) {
		this.totalReplPendingQty = totalReplPendingQty;
	}

	public String getParentGemInvoiceNo() {
		return parentGemInvoiceNo;
	}

	public void setParentGemInvoiceNo(String parentGemInvoiceNo) {
		this.parentGemInvoiceNo = parentGemInvoiceNo;
	}

	public Boolean getDisplayLotNo() {
		return displayLotNo;
	}

	public void setDisplayLotNo(Boolean displayLotNo) {
		this.displayLotNo = displayLotNo;
	}

	public String getPlaceOfSupply() {
		return placeOfSupply;
	}

	public void setPlaceOfSupply(String placeOfSupply) {
		this.placeOfSupply = placeOfSupply;
	}

	public String getPlaceOfSupplyState() {
		return placeOfSupplyState;
	}

	public void setPlaceOfSupplyState(String placeOfSupplyState) {
		this.placeOfSupplyState = placeOfSupplyState;
	}

	public String getSupplyType() {
		return supplyType;
	}

	public void setSupplyType(String supplyType) {
		this.supplyType = supplyType;
	}

	public String getPos_Gstin() {
		return pos_Gstin;
	}

	public void setPos_Gstin(String pos_Gstin) {
		this.pos_Gstin = pos_Gstin;
	}

	public String getAdditionalDetails() {
		return additionalDetails;
	}

	public void setAdditionalDetails(String additionalDetails) {
		this.additionalDetails = additionalDetails;
	}

	public String getServiceCode() {
		return serviceCode;
	}

	public void setServiceCode(String serviceCode) {
		this.serviceCode = serviceCode;
	}

	public Date getBillingStartDate() {
		return billingStartDate;
	}

	public void setBillingStartDate(Date billingStartDate) {
		this.billingStartDate = billingStartDate;
	}

	public Date getBillingEndDate() {
		return billingEndDate;
	}

	public void setBillingEndDate(Date billingEndDate) {
		this.billingEndDate = billingEndDate;
	}

	public String getServiceInvoiceSupportDocumentPath() {
		return serviceInvoiceSupportDocumentPath;
	}

	public void setServiceInvoiceSupportDocumentPath(String serviceInvoiceSupportDocumentPath) {
		this.serviceInvoiceSupportDocumentPath = serviceInvoiceSupportDocumentPath;
	}

	public String getServiceInvoiceSupportDocumentName() {
		return serviceInvoiceSupportDocumentName;
	}

	public void setServiceInvoiceSupportDocumentName(String serviceInvoiceSupportDocumentName) {
		this.serviceInvoiceSupportDocumentName = serviceInvoiceSupportDocumentName;
	}

	public Amount getTotalBeforeDeduction() {
		return totalBeforeDeduction;
	}

	public void setTotalBeforeDeduction(Amount totalBeforeDeduction) {
		this.totalBeforeDeduction = totalBeforeDeduction;
	}

	public String getServiceAcceptedData() {
		return serviceAcceptedData;
	}

	public void setServiceAcceptedData(String serviceAcceptedData) {
		this.serviceAcceptedData = serviceAcceptedData;
	}

	public Amount getCracAmount() {
		return cracAmount;
	}

	public void setCracAmount(Amount cracAmount) {
		this.cracAmount = cracAmount;
	}

	public String geteWayBillDocumentPath() {
		return eWayBillDocumentPath;
	}

	public void seteWayBillDocumentPath(String eWayBillDocumentPath) {
		this.eWayBillDocumentPath = eWayBillDocumentPath;
	}

	public String geteWayBillDocumentName() {
		return eWayBillDocumentName;
	}

	public void seteWayBillDocumentName(String eWayBillDocumentName) {
		this.eWayBillDocumentName = eWayBillDocumentName;
	}

	public Boolean getDisplayEwayBillDocument() {
		return displayEwayBillDocument;
	}

	public void setDisplayEwayBillDocument(Boolean displayEwayBillDocument) {
		this.displayEwayBillDocument = displayEwayBillDocument;
	}

	public Boolean getIsCompositionScheme() {
		return isCompositionScheme;
	}

	public void setIsCompositionScheme(Boolean isCompositionScheme) {
		this.isCompositionScheme = isCompositionScheme;
	}

	public Boolean getIsUnregisteredSeller() {
		return isUnregisteredSeller;
	}

	public void setIsUnregisteredSeller(Boolean isUnregisteredSeller) {
		this.isUnregisteredSeller = isUnregisteredSeller;
	}

	public Boolean getIsNormalTaxPayer() {
		return isNormalTaxPayer;
	}

	public void setIsNormalTaxPayer(Boolean isNormalTaxPayer) {
		this.isNormalTaxPayer = isNormalTaxPayer;
	}

	public Boolean getDisplayEncryptedShipmentNumber() {
		return displayEncryptedShipmentNumber;
	}

	public void setDisplayEncryptedShipmentNumber(Boolean displayEncryptedShipmentNumber) {
		this.displayEncryptedShipmentNumber = displayEncryptedShipmentNumber;
	}

	public Boolean getDisplayEsignDocuments() {
		return displayEsignDocuments;
	}

	public void setDisplayEsignDocuments(Boolean displayEsignDocuments) {
		this.displayEsignDocuments = displayEsignDocuments;
	}

	public Boolean getIsPaymentMode() {
		return isPaymentMode;
	}

	public void setIsPaymentMode(Boolean isPaymentMode) {
		this.isPaymentMode = isPaymentMode;
	}

	public String getIsIctVariant() {
		return isIctVariant;
	}

	public void setIsIctVariant(String isIctVariant) {
		this.isIctVariant = isIctVariant;
	}

	public String getDeclarationType() {
		return declarationType;
	}

	public void setDeclarationType(String declarationType) {
		this.declarationType = declarationType;
	}

	public String geteInvoiceData() {
		return eInvoiceData;
	}

	public void seteInvoiceData(String eInvoiceData) {
		this.eInvoiceData = eInvoiceData;
	}

	public String getRejectedReason() {
		return rejectedReason;
	}

	public void setRejectedReason(String rejectedReason) {
		this.rejectedReason = rejectedReason;
	}

	public String getInvoiceStatus() {
		return invoiceStatus;
	}

	public void setInvoiceStatus(String invoiceStatus) {
		this.invoiceStatus = invoiceStatus;
	}

	/* START Changes for Integration with India Post - GEMFMT-1804 */
	public String getIndiaPostBookingDetails() {
		return indiaPostBookingDetails;
	}

	public void setIndiaPostBookingDetails(String indiaPostBookingDetails) {
		this.indiaPostBookingDetails = indiaPostBookingDetails;
	}
	/* END Changes for Integration with India Post - GEMFMT-1804 */
	
	/* START GEMFMT-2505 */
	public String getClaimRefNo() {
		return claimRefNo;
	}
	
	public void setClaimRefNo(String claimRefNo) {
		this.claimRefNo = claimRefNo;
	}
	/* END GEMFMT-2505 */
	
	public String getServiceDeductionDocUrl() {
		return serviceDeductionDocUrl;
	}
	
	public void setServiceDeductionDocUrl(String serviceDeductionDocUrl) {
		this.serviceDeductionDocUrl = serviceDeductionDocUrl;
	}
	
	public String getSDACUrl() {
		return SDACUrl;
	}
	
	public void setSDACUrl(String SDACUrl) {
		this.SDACUrl = SDACUrl;
	}
	
	public Boolean getDisplaySDAC() {
		return displaySDAC;
	}
	
	public void setDisplaySDAC(Boolean displaySDAC) {
		this.displaySDAC = displaySDAC;
	}

	public String getEditInvoice() {
		return editInvoice;
	}

	public void setEditInvoice(String editInvoice) {
		this.editInvoice = editInvoice;
	}
	//excessSettlement
	public void setExcessDocPath(String excessDocPath) {
		this.excessDocPath = excessDocPath;
	}
	
	public String getExcessDocPath() {
		return excessDocPath;
	}
	
	public Boolean getDisplayExcessDocument() {
		return displayExcessDocument;
	}

	public void setDisplayExcessDocument(Boolean displayExcessDocument) {
		this.displayExcessDocument = displayExcessDocument;
	}
	//excessSettlement
	
	@Override
	public String toString() {
		return "Shipment [number=" + number + ", consignee_arx_id=" + consignee_arx_id + ", post_id=" + post_id
				+ ", order_number=" + order_number + ", parentShipmentNumber=" + parentShipmentNumber
				+ ", gemInvoiceNo=" + gemInvoiceNo + ", sellerInvoiceNo=" + sellerInvoiceNo + ", invoiceDate="
				+ invoiceDate + ", status=" + status + ", receivedDateTime=" + receivedDateTime + ", deliveryDate="
				+ deliveryDate + ", shipping_agent=" + shipping_agent + ", shipped_at=" + shipped_at
				+ ", tracking_code=" + tracking_code + ", shipment_items=" + shipment_items + ", verification_date="
				+ verification_date + ", dispatchMode=" + dispatchMode + ", total=" + total + ", tracking_url="
				+ tracking_url + ", shipping_agent_code=" + shipping_agent_code + ", paymentType=" + paymentType
				+ ", paymentData=" + paymentData + ", paymentDataJson=" + paymentDataJson + ", invoiceFileName="
				+ invoiceFileName + ", crac_id=" + crac_id + ", prc_id=" + prc_id + ", acceptanceDate=" + acceptanceDate
				+ ", billingAddress=" + billingAddress + ", accountDetails=" + accountDetails + ", crac_doc_url="
				+ crac_doc_url + ", seller_invoice_document_path=" + seller_invoice_document_path
				+ ", seller_shipment_invoice_doc_name=" + seller_shipment_invoice_doc_name + ", sellerRegMobileNo="
				+ sellerRegMobileNo + ", vendorGstinStatus=" + vendorGstinStatus + ", isOldPaymentStructure="
				+ isOldPaymentStructure + ", tredsSellerEligible=" + tredsSellerEligible + ", encryptedShipmentNumber="
				+ encryptedShipmentNumber + ", typeOfTransport=" + typeOfTransport + ", typeOfPackages="
				+ typeOfPackages + ", numberOfPackages=" + numberOfPackages + ", onlineMediumName=" + onlineMediumName
				+ ", displayDispatchSlip=" + displayDispatchSlip + ", deliveryProofDocumentPath="
				+ deliveryProofDocumentPath + ", deliveryProofDocumentName=" + deliveryProofDocumentName
				+ ", displayShipment=" + displayShipment + ", mkp_shipment_id=" + mkp_shipment_id + ", invoice_type="
				+ invoice_type + ", displayRectifInvoice=" + displayRectifInvoice + ", displayReplInvoice="
				+ displayReplInvoice + ", totalRectifPendingQty=" + totalRectifPendingQty + ", totalReplPendingQty="
				+ totalReplPendingQty + ", parentGemInvoiceNo=" + parentGemInvoiceNo + ", displayLotNo=" + displayLotNo
				+ ", placeOfSupply=" + placeOfSupply + ", placeOfSupplyState=" + placeOfSupplyState + ", supplyType="
				+ supplyType + ", pos_Gstin=" + pos_Gstin + ", additionalDetails=" + additionalDetails
				+ ", serviceCode=" + serviceCode + ", billingStartDate=" + billingStartDate + ", billingEndDate="
				+ billingEndDate + ", serviceInvoiceSupportDocumentPath=" + serviceInvoiceSupportDocumentPath
				+ ", serviceInvoiceSupportDocumentName=" + serviceInvoiceSupportDocumentName + ", totalBeforeDeduction="
				+ totalBeforeDeduction + ", serviceAcceptedData=" + serviceAcceptedData + ", cracAmount=" + cracAmount
				+ ", eWayBillDocumentPath=" + eWayBillDocumentPath + ", eWayBillDocumentName=" + eWayBillDocumentName
				+ ", displayEwayBillDocument=" + displayEwayBillDocument + ", isCompositionScheme="
				+ isCompositionScheme + ", isUnregisteredSeller=" + isUnregisteredSeller + ", isNormalTaxPayer="
				+ isNormalTaxPayer + ", displayEncryptedShipmentNumber=" + displayEncryptedShipmentNumber
				+ ", displayEsignDocuments=" + displayEsignDocuments + ", isPaymentMode=" + isPaymentMode
				+ ", isIctVariant=" + isIctVariant + ", declarationType=" + declarationType + ", eInvoiceData="
				+ eInvoiceData + ", rejectedReason=" + rejectedReason + ", invoiceStatus=" + invoiceStatus + ", indiaPostBookingDetails=" 
				+ indiaPostBookingDetails + ", serviceDeductionDocUrl=" + serviceDeductionDocUrl + ", SDACUrl=" + SDACUrl 
				+ ", displaySDAC=" + displaySDAC +", claimRefNo=" + claimRefNo + ", excessDocPath="+ excessDocPath 
				+ ", displayExcessDocument=" + displayExcessDocument + ", sellerTaxInvoiceUrl=" + sellerTaxInvoiceUrl 
				+ ", sellerSupportingDocPath=" + sellerSupportingDocPath +"]";
	}


}
