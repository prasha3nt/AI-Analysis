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
import com.google.gson.annotations.SerializedName;

/**
 * 
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class ShipmentItem extends Entity {

	private static final long serialVersionUID = 4945461594084235004L;
	private String number;
	private String id;
	private String order_item_id;
	private String title;
	private String HSNCode;
	private BigDecimal CGST;
	private BigDecimal SGST;
	private BigDecimal b_sgst;
	private BigDecimal b_igst;
	private BigDecimal b_utgst;
	private BigDecimal totalGST;
	private BigDecimal CESS;
	private Freight freight;
	private BigDecimal quantity;
	private Amount unitPrice;
	private String unit;
	private Amount totalPrice;
	private BigDecimal dispatchedQty;
	private BigDecimal receivedQty;
	private BigDecimal acceptedQty;
	private BigDecimal rejectedQty;
	private String remarks;
	private String reason;
	private String agency_name;
	private Date date_of_inspection;
	private String inspection_cert_no;
	private String inspected_by;
	private String rejectedReason;
	private String shipmentitem_id;
	private boolean frieght_intensive;
	private Date expected_delivery_date;
	private String offering_type;
	private JsonElement service_params;
	private String rate_sheet_item_id;
	private BigDecimal replacementQty;
	private BigDecimal rectificationQty;
	private String supplementaryReason;
	private BigDecimal pendingItemToShip;
	private String acknowledgement;
	private Boolean showFlag;
	private BigDecimal pendingReplQty;
	private BigDecimal pendingRectifQty;
	private String deliverySlotId;
	private String marketSlotId;
	private List<OrderDeliverySlotDetails> deliverySlots = new ArrayList<OrderDeliverySlotDetails>();
	private Boolean displayStaggeredDelivery;
	private String additionalDetails;
	private List<Specification> serviceAddOn = new ArrayList<Specification>();
	private Amount totalBaseCost;
	//excessSettlement
	private Amount excessSettlement;
	private String excessRemarks;
	private String excessDocPath;
	//excessSettlement
	private String epfoDocPath;
	private String trnn;
	private Amount cracDeduction;
	private Specification outputData;
	private Specification invoiceType;
	private String serviceAcceptedData;
	private JsonElement cracServiceNonDeliveryDeduction;
	private JsonElement cracSlaDeduction;
	private BigDecimal serviceSuppliedQty;
	private BigDecimal serviceMaxQty;
	private Specification invoicingQuantityParams;
	private String shipmentItemId;
	private JsonElement addonPrice;
	//excessSettlement
	private JsonElement excessSettlementDetails;
	private Amount maxTotalBaseCost;
	private String maxAddonPrice;
	private boolean directFreightIntensive = true;
	@SerializedName("pvc_document_path")
	private String pvcDocumentPath;
	@SerializedName("pvc_document_name")
	private String pvcDocumentName;
	private String encryptedShipmentItemId;
	//GEMFMT-1787
	private boolean isOfflineItem = false;
	private Uber uber;
	
	@SerializedName("svc_document_path")
	private String svcDocumentPath;
	
	@SerializedName("pf_compliance_enabled")
	private boolean pfComplianceEnabled;

	public String getShipmentNumber() {
		return number;
	}

	public void setShipmentNumber(String number) {
		this.number = number;
	}

	public String getItemId() {
		return id;
	}

	public void setItemId(String itemId) {
		this.id = itemId;
	}

	public String getHSNCode() {
		return HSNCode;
	}

	public void setHSNCode(String hSNCode) {
		HSNCode = hSNCode;
	}

	public BigDecimal getCGST() {
		return CGST;
	}

	public void setCGST(BigDecimal cGST) {
		CGST = cGST;
	}

	public BigDecimal getSGST() {
		return SGST;
	}

	public void setSGST(BigDecimal sGST) {
		SGST = sGST;
	}

	public BigDecimal getTotalGST() {
		return totalGST;
	}

	public void setTotalGST(BigDecimal totalGST) {
		this.totalGST = totalGST;
	}

	public BigDecimal getCESS() {
		return CESS;
	}

	public void setCESS(BigDecimal cESS) {
		CESS = cESS;
	}

	public Freight getFreight() {
		return freight;
	}

	public void setFreight(Freight freight) {
		this.freight = freight;
	}

	public Amount getUnitPrice() {
		return unitPrice;
	}

	public void setUnitPrice(Amount unitPrice) {
		this.unitPrice = unitPrice;
	}

	public String getUnit() {
		return unit;
	}

	public void setUnit(String unit) {
		this.unit = unit;
	}

	public Amount getTotalPrice() {
		return totalPrice;
	}

	public void setTotalPrice(Amount totalPrice) {
		this.totalPrice = totalPrice;
	}

	public BigDecimal getDispatchedQty() {
		return dispatchedQty;
	}

	public void setDispatchedQty(BigDecimal dispatchedQty) {
		this.dispatchedQty = dispatchedQty;
	}

	public BigDecimal getReceivedQty() {
		return receivedQty;
	}

	public void setReceivedQty(BigDecimal receivedQty) {
		this.receivedQty = receivedQty;
	}

	public BigDecimal getAcceptedQty() {
		return acceptedQty;
	}

	public void setAcceptedQty(BigDecimal acceptedQty) {
		this.acceptedQty = acceptedQty;
	}

	public BigDecimal getRejectedQty() {
		return rejectedQty;
	}

	public void setRejectedQty(BigDecimal rejectedQty) {
		this.rejectedQty = rejectedQty;
	}

	public String getRemarks() {
		return remarks;
	}

	public void setRemarks(String remarks) {
		this.remarks = remarks;
	}

	public BigDecimal getQuantity() {
		return quantity;
	}

	public void setQuantity(BigDecimal quantity) {
		this.quantity = quantity;
	}

	public String getOrder_item_id() {
		return order_item_id;
	}

	public void setOrder_item_id(String order_item_id) {
		this.order_item_id = order_item_id;
	}

	public String getReason() {
		return reason;
	}

	public void setReason(String reason) {
		this.reason = reason;
	}

	public String getAgency_name() {
		return agency_name;
	}

	public void setAgency_name(String agency_name) {
		this.agency_name = agency_name;
	}

	public Date getDate_of_inspection() {
		return date_of_inspection;
	}

	public void setDate_of_inspection(Date date_of_inspection) {
		this.date_of_inspection = date_of_inspection;
	}

	public String getInspection_cert_no() {
		return inspection_cert_no;
	}

	public void setInspection_cert_no(String inspection_cert_no) {
		this.inspection_cert_no = inspection_cert_no;
	}

	public String getInspected_by() {
		return inspected_by;
	}

	public void setInspected_by(String inspected_by) {
		this.inspected_by = inspected_by;
	}

	public String getRejectedReason() {
		return rejectedReason;
	}

	public void setRejectedReason(String rejectedReason) {
		this.rejectedReason = rejectedReason;
	}

	public String getShipmentitem_id() {
		return shipmentitem_id;
	}

	public void setShipmentitem_id(String shipmentitem_id) {
		this.shipmentitem_id = shipmentitem_id;
	}

	public Date getExpected_delivery_date() {
		return expected_delivery_date;
	}

	public void setExpected_delivery_date(Date expected_delivery_date) {
		this.expected_delivery_date = expected_delivery_date;
	}

	public String getOffering_type() {
		return offering_type;
	}

	public void setOffering_type(String offering_type) {
		this.offering_type = offering_type;
	}

	public boolean isFrieght_intensive() {
		return frieght_intensive;
	}

	public void setFrieght_intensive(boolean frieght_intensive) {
		this.frieght_intensive = frieght_intensive;
	}

	public JsonElement getService_params() {
		return service_params;
	}

	public void setService_params(JsonElement service_params) {
		this.service_params = service_params;
	}

	public String getRate_sheet_item_id() {
		return rate_sheet_item_id;
	}

	public void setRate_sheet_item_id(String rate_sheet_item_id) {
		this.rate_sheet_item_id = rate_sheet_item_id;
	}

	public BigDecimal getB_sgst() {
		return b_sgst;
	}

	public void setB_sgst(BigDecimal b_sgst) {
		this.b_sgst = b_sgst;
	}

	public BigDecimal getB_igst() {
		return b_igst;
	}

	public void setB_igst(BigDecimal b_igst) {
		this.b_igst = b_igst;
	}

	public BigDecimal getB_utgst() {
		return b_utgst;
	}

	public void setB_utgst(BigDecimal b_utgst) {
		this.b_utgst = b_utgst;
	}

	public BigDecimal getReplacementQty() {
		return replacementQty;
	}

	public void setReplacementQty(BigDecimal replacementQty) {
		this.replacementQty = replacementQty;
	}

	public BigDecimal getRectificationQty() {
		return rectificationQty;
	}

	public void setRectificationQty(BigDecimal rectificationQty) {
		this.rectificationQty = rectificationQty;
	}

	public String getSupplementaryReason() {
		return supplementaryReason;
	}

	public void setSupplementaryReason(String supplementaryReason) {
		this.supplementaryReason = supplementaryReason;
	}

	public BigDecimal getPendingItemToShip() {
		return pendingItemToShip;
	}

	public void setPendingItemToShip(BigDecimal pendingItemToShip) {
		this.pendingItemToShip = pendingItemToShip;
	}

	public String getAcknowledgement() {
		return acknowledgement;
	}

	public void setAcknowledgement(String acknowledgement) {
		this.acknowledgement = acknowledgement;
	}

	public Boolean getShowFlag() {
		return showFlag;
	}

	public void setShowFlag(Boolean showFlag) {
		this.showFlag = showFlag;
	}

	public BigDecimal getPendingReplQty() {
		return pendingReplQty;
	}

	public void setPendingReplQty(BigDecimal pendingReplQty) {
		this.pendingReplQty = pendingReplQty;
	}

	public BigDecimal getPendingRectifQty() {
		return pendingRectifQty;
	}

	public void setPendingRectifQty(BigDecimal pendingRectifQty) {
		this.pendingRectifQty = pendingRectifQty;
	}

	public String getDeliverySlotId() {
		return deliverySlotId;
	}

	public void setDeliverySlotId(String deliverySlotId) {
		this.deliverySlotId = deliverySlotId;
	}

	public String getMarketSlotId() {
		return marketSlotId;
	}

	public void setMarketSlotId(String marketSlotId) {
		this.marketSlotId = marketSlotId;
	}

	public List<OrderDeliverySlotDetails> getDeliverySlots() {
		return deliverySlots;
	}

	public void setDeliverySlots(List<OrderDeliverySlotDetails> deliverySlots) {
		this.deliverySlots = deliverySlots;
	}

	public Boolean getDisplayStaggeredDelivery() {
		return displayStaggeredDelivery;
	}

	public void setDisplayStaggeredDelivery(Boolean displayStaggeredDelivery) {
		this.displayStaggeredDelivery = displayStaggeredDelivery;
	}

	public void addDeliverySlot(OrderDeliverySlotDetails pOrderDeliverySlotDetails) {
		this.deliverySlots.add(pOrderDeliverySlotDetails);
	}

	public String getAdditionalDetails() {
		return additionalDetails;
	}

	public void setAdditionalDetails(String additionalDetails) {
		this.additionalDetails = additionalDetails;
	}

	public List<Specification> getServiceAddOn() {
		return serviceAddOn;
	}

	public void setServiceAddOn(List<Specification> serviceAddOn) {
		this.serviceAddOn = serviceAddOn;
	}

	public Amount getTotalBaseCost() {
		return totalBaseCost;
	}
	
	public void setTotalBaseCost(Amount totalBaseCost) {
		this.totalBaseCost = totalBaseCost;
	}
	//excessSettlement
	public void setExcessSettlement(Amount excessSettlement) {
		this.excessSettlement = excessSettlement;
	}
	
	public Amount getExcessSettlement() {
		return excessSettlement;
	}
	
	public void setExcessRemarks(String excessRemarks) {
		this.excessRemarks = excessRemarks;
	}
	
	public String getExcessRemarks() {
		return excessRemarks;
	}
	
	public void setExcessDocPath(String excessDocPath) {
		this.excessDocPath = excessDocPath;
	}
	
	public String getExcessDocPath() {
		return excessDocPath;
	}
	//excessSettlement
	public void setEpfoDocPath(String epfoDocPath) {
		this.epfoDocPath = epfoDocPath;
	}
	
	public String getEpfoDocPath() {
		return epfoDocPath;
	}
	
	public void setTrnn(String trnn) {
		this.trnn = trnn;
	}
	
	public String getTrnn() {
		return trnn;
	}


	public Amount getCracDeduction() {
		return cracDeduction;
	}

	public void setCracDeduction(Amount cracDeduction) {
		this.cracDeduction = cracDeduction;
	}

	public Specification getOutputData() {
		return outputData;
	}

	public void setOutputData(Specification outputData) {
		this.outputData = outputData;
	}

	public Specification getInvoiceType() {
		return invoiceType;
	}

	public void setInvoiceType(Specification invoiceType) {
		this.invoiceType = invoiceType;
	}

	public String getServiceAcceptedData() {
		return serviceAcceptedData;
	}

	public void setServiceAcceptedData(String serviceAcceptedData) {
		this.serviceAcceptedData = serviceAcceptedData;
	}

	public JsonElement getCracServiceNonDeliveryDeduction() {
		return cracServiceNonDeliveryDeduction;
	}

	public void setCracServiceNonDeliveryDeduction(JsonElement cracServiceNonDeliveryDeduction) {
		this.cracServiceNonDeliveryDeduction = cracServiceNonDeliveryDeduction;
	}

	public JsonElement getCracSlaDeduction() {
		return cracSlaDeduction;
	}

	public void setCracSlaDeduction(JsonElement cracSlaDeduction) {
		this.cracSlaDeduction = cracSlaDeduction;
	}

	public BigDecimal getServiceSuppliedQty() {
		return serviceSuppliedQty;
	}

	public void setServiceSuppliedQty(BigDecimal serviceSuppliedQty) {
		this.serviceSuppliedQty = serviceSuppliedQty;
	}

	public BigDecimal getServiceMaxQty() {
		return serviceMaxQty;
	}

	public void setServiceMaxQty(BigDecimal serviceMaxQty) {
		this.serviceMaxQty = serviceMaxQty;
	}

	public Specification getInvoicingQuantityParams() {
		return invoicingQuantityParams;
	}

	public void setInvoicingQuantityParams(Specification invoicingQuantityParams) {
		this.invoicingQuantityParams = invoicingQuantityParams;
	}

	public String getShipmentItemId() {
		return shipmentItemId;
	}

	public void setShipmentItemId(String shipmentItemId) {
		this.shipmentItemId = shipmentItemId;
	}

	public JsonElement getAddonPrice() {
		return addonPrice;
	}

	public void setAddonPrice(JsonElement addonPrice) {
		this.addonPrice = addonPrice;
	}
	
	//excessSettlement
	public JsonElement getExcessSettlementDetails() {
		return excessSettlementDetails;
	}

	public void setExcessSettlementDetails(JsonElement excessSettlementDetails) {
		this.excessSettlementDetails = excessSettlementDetails;
	}
	//excessSettlement
	public Amount getMaxTotalBaseCost() {
		return maxTotalBaseCost;
	}

	public void setMaxTotalBaseCost(Amount maxTotalBaseCost) {
		this.maxTotalBaseCost = maxTotalBaseCost;
	}

	public String getMaxAddonPrice() {
		return maxAddonPrice;
	}

	public void setMaxAddonPrice(String maxAddonPrice) {
		this.maxAddonPrice = maxAddonPrice;
	}

	public boolean isDirectFreightIntensive() {
		return directFreightIntensive;
	}

	public void setDirectFreightIntensive(boolean directFreightIntensive) {
		this.directFreightIntensive = directFreightIntensive;
	}

	public String getPvcDocumentPath() {
		return pvcDocumentPath;
	}

	public void setPvcDocumentPath(String pvcDocumentPath) {
		this.pvcDocumentPath = pvcDocumentPath;
	}

	public String getPvcDocumentName() {
		return pvcDocumentName;
	}

	public void setPvcDocumentName(String pvcDocumentName) {
		this.pvcDocumentName = pvcDocumentName;
	}

	public String getEncryptedShipmentItemId() {
		return encryptedShipmentItemId;
	}

	public void setEncryptedShipmentItemId(String encryptedShipmentItemId) {
		this.encryptedShipmentItemId = encryptedShipmentItemId;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}
	// GEMFMT-1787 start
	public Uber getUber() {
		return uber;
	}

	public void setUber(Uber uber) {
		this.uber = uber;
	}
	// GEMFMT-1787 ends
	public boolean isOfflineItem() {
		return isOfflineItem;
	}

	public void setOfflineItem(boolean isOfflineItem) {
		this.isOfflineItem = isOfflineItem;
	}
	
	public boolean getPfComplianceEnabled() {
		return pfComplianceEnabled;
	}
	
	public void setPfComplianceEnabled(boolean pfComplianceEnabled) {
		this.pfComplianceEnabled = pfComplianceEnabled;
	}
	public String getSvcDocumentPath() {
		return svcDocumentPath;
	}

	public void setSvcDocumentPath(String svcDocumentPath) {
		this.svcDocumentPath = svcDocumentPath;
	}

	@Override
	public String toString() {
		return "ShipmentItem [number=" + number + ", id=" + id + ", order_item_id=" + order_item_id + ", title=" + title
				+ ", HSNCode=" + HSNCode + ", CGST=" + CGST + ", SGST=" + SGST + ", b_sgst=" + b_sgst + ", b_igst="
				+ b_igst + ", b_utgst=" + b_utgst + ", totalGST=" + totalGST + ", CESS=" + CESS + ", freight=" + freight
				+ ", quantity=" + quantity + ", unitPrice=" + unitPrice + ", unit=" + unit + ", totalPrice="
				+ totalPrice + ", dispatchedQty=" + dispatchedQty + ", receivedQty=" + receivedQty + ", acceptedQty="
				+ acceptedQty + ", rejectedQty=" + rejectedQty + ", remarks=" + remarks + ", reason=" + reason
				+ ", agency_name=" + agency_name + ", date_of_inspection=" + date_of_inspection
				+ ", inspection_cert_no=" + inspection_cert_no + ", inspected_by=" + inspected_by + ", rejectedReason="
				+ rejectedReason + ", shipmentitem_id=" + shipmentitem_id + ", frieght_intensive=" + frieght_intensive
				+ ", expected_delivery_date=" + expected_delivery_date + ", offering_type=" + offering_type
				+ ", service_params=" + service_params + ", rate_sheet_item_id=" + rate_sheet_item_id
				+ ", replacementQty=" + replacementQty + ", rectificationQty=" + rectificationQty
				+ ", supplementaryReason=" + supplementaryReason + ", pendingItemToShip=" + pendingItemToShip
				+ ", acknowledgement=" + acknowledgement + ", showFlag=" + showFlag + ", pendingReplQty="
				+ pendingReplQty + ", pendingRectifQty=" + pendingRectifQty + ", deliverySlotId=" + deliverySlotId
				+ ", marketSlotId=" + marketSlotId + ", deliverySlots=" + deliverySlots + ", displayStaggeredDelivery="
				+ displayStaggeredDelivery + ", additionalDetails=" + additionalDetails + ", serviceAddOn="
				+ serviceAddOn + ", totalBaseCost=" + totalBaseCost + ", cracDeduction=" + cracDeduction
				+ ", outputData=" + outputData + ", invoiceType=" + invoiceType + ", serviceAcceptedData="
				+ serviceAcceptedData + ", cracServiceNonDeliveryDeduction=" + cracServiceNonDeliveryDeduction
				+ ", cracSlaDeduction=" + cracSlaDeduction + ", serviceSuppliedQty=" + serviceSuppliedQty
				+ ", serviceMaxQty=" + serviceMaxQty + ", invoicingQuantityParams=" + invoicingQuantityParams
				+ ", shipmentItemId=" + shipmentItemId + ", addonPrice=" + addonPrice + ", maxTotalBaseCost="
				+ maxTotalBaseCost + ", maxAddonPrice=" + maxAddonPrice + ", directFreightIntensive="
				+ directFreightIntensive + ", pvcDocumentPath=" + pvcDocumentPath + ", pvcDocumentName="
				+ pvcDocumentName + ", encryptedShipmentItemId=" + encryptedShipmentItemId + ", isOfflineItem="
				+ isOfflineItem + ", uber=" + uber + ", excessSettlementDetails=" + excessSettlementDetails + ", excessSettlement="
				+ excessSettlement +", excessRemarks=" + excessRemarks+ ", pfComplianceEnabled=" + pfComplianceEnabled 
				+ ", epfoDocPath=" + epfoDocPath + ", trnn=" + trnn + ", svcDocumentPath=" +svcDocumentPath + "]";
	}
}
