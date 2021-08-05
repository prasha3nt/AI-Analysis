/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.entities;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.google.gson.annotations.SerializedName;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class ServiceBillingCycle extends WFEntity {

	private static final long serialVersionUID = -7537352173457871669L;
	private int billing_cycle_id;
	private String contract_number;
	private String order_item_id;
	private String consignee_arx_id;
	private String consignee_post_id;
	private int billing_cycle_number;
	private Date billing_cycle_start_date;
	private Date billing_cycle_end_date;
	private int billing_frequency_value;
	private String billing_frequency_unit;
	private String billing_status;
	private String billing_cycle_seller_data;
	private String billing_cycle_approved_data;
	private String parent_shipment_id;
	private String service_code;
	private String seller_invoice_number;
	private String gemInvoiceNumber;
	private Date invoice_date;
	private String account_details;
	private String billing_address;
	private Date shipment_at;
	private String shipping_address;
	private Freight freight;
	private ProRata pro_rata;
	private Amount crac_deduction_amount;
	private Amount sla_deduction_amount;
	private Amount bill_amount;
	private Amount other_charges;
	private String other_charges_remarks;
	private String serviceInvoicePath;
	private String invoice_pdf_url;
	private String gstin;
	private List<ServiceAggregateCycle> aggregate_cycle_data = new ArrayList<ServiceAggregateCycle>();
	private boolean isMinWageRequired;
	@SerializedName("min_wage")
	private MinWage minWage;
	private String sellerRegMobileNo;
	private boolean isNextCreated;
	private boolean isInvoiceGenerate;
	private String placeOfSupply;
	private String placeOfSupplyState;
	private String supplyType;
	private String posGstin;
	private String encryptedBillingCycleId;
	private String seller_invoice_document_path;
	private String seller_invoice_document_name;
	private Boolean isCompositionScheme;
	private Boolean isUnregisteredSeller;
	private Boolean isNormalTaxPayer;
	private Boolean displayEncryptedBillingCycleId;
	private Boolean displayEsignDocuments;
	private String declarationType;
	private String eInvoiceData;
	private String buyerMinistry;

	public int getBilling_cycle_id() {
		return billing_cycle_id;
	}

	public void setBilling_cycle_id(int billing_cycle_id) {
		this.billing_cycle_id = billing_cycle_id;
	}

	public String getContract_number() {
		return contract_number;
	}

	public void setContract_number(String contract_number) {
		this.contract_number = contract_number;
	}

	public String getOrder_item_id() {
		return order_item_id;
	}

	public void setOrder_item_id(String order_item_id) {
		this.order_item_id = order_item_id;
	}

	public String getConsignee_arx_id() {
		return consignee_arx_id;
	}

	public void setConsignee_arx_id(String consignee_arx_id) {
		this.consignee_arx_id = consignee_arx_id;
	}

	public String getConsignee_post_id() {
		return consignee_post_id;
	}

	public void setConsignee_post_id(String consignee_post_id) {
		this.consignee_post_id = consignee_post_id;
	}

	public int getBilling_cycle_number() {
		return billing_cycle_number;
	}

	public void setBilling_cycle_number(int billing_cycle_number) {
		this.billing_cycle_number = billing_cycle_number;
	}

	public Date getBilling_cycle_start_date() {
		return billing_cycle_start_date;
	}

	public void setBilling_cycle_start_date(Date billing_cycle_start_date) {
		this.billing_cycle_start_date = billing_cycle_start_date;
	}

	public Date getBilling_cycle_end_date() {
		return billing_cycle_end_date;
	}

	public void setBilling_cycle_end_date(Date billing_cycle_end_date) {
		this.billing_cycle_end_date = billing_cycle_end_date;
	}

	public int getBilling_frequency_value() {
		return billing_frequency_value;
	}

	public void setBilling_frequency_value(int billing_frequency_value) {
		this.billing_frequency_value = billing_frequency_value;
	}

	public String getBilling_frequency_unit() {
		return billing_frequency_unit;
	}

	public void setBilling_frequency_unit(String billing_frequency_unit) {
		this.billing_frequency_unit = billing_frequency_unit;
	}

	public String getBilling_status() {
		return billing_status;
	}

	public void setBilling_status(String billing_status) {
		this.billing_status = billing_status;
	}

	public String getBilling_cycle_seller_data() {
		return billing_cycle_seller_data;
	}

	public void setBilling_cycle_seller_data(String billing_cycle_seller_data) {
		this.billing_cycle_seller_data = billing_cycle_seller_data;
	}

	public String getBilling_cycle_approved_data() {
		return billing_cycle_approved_data;
	}

	public void setBilling_cycle_approved_data(String billing_cycle_approved_data) {
		this.billing_cycle_approved_data = billing_cycle_approved_data;
	}

	public String getParent_shipment_id() {
		return parent_shipment_id;
	}

	public void setParent_shipment_id(String parent_shipment_id) {
		this.parent_shipment_id = parent_shipment_id;
	}

	public String getSeller_invoice_number() {
		return seller_invoice_number;
	}

	public void setSeller_invoice_number(String seller_invoice_number) {
		this.seller_invoice_number = seller_invoice_number;
	}

	public Date getInvoice_date() {
		return invoice_date;
	}

	public void setInvoice_date(Date invoice_date) {
		this.invoice_date = invoice_date;
	}

	public String getAccount_details() {
		return account_details;
	}

	public void setAccount_details(String account_details) {
		this.account_details = account_details;
	}

	public String getBilling_address() {
		return billing_address;
	}

	public void setBilling_address(String billing_address) {
		this.billing_address = billing_address;
	}

	public Date getShipment_at() {
		return shipment_at;
	}

	public void setShipment_at(Date shipment_at) {
		this.shipment_at = shipment_at;
	}

	public String getShipping_address() {
		return shipping_address;
	}

	public void setShipping_address(String shipping_address) {
		this.shipping_address = shipping_address;
	}

	public Amount getCrac_deduction_amount() {
		return crac_deduction_amount;
	}

	public void setCrac_deduction_amount(Amount crac_deduction_amount) {
		this.crac_deduction_amount = crac_deduction_amount;
	}

	public Amount getSla_deduction_amount() {
		return sla_deduction_amount;
	}

	public void setSla_deduction_amount(Amount sla_deduction_amount) {
		this.sla_deduction_amount = sla_deduction_amount;
	}

	public Amount getBill_amount() {
		return bill_amount;
	}

	public void setBill_amount(Amount bill_amount) {
		this.bill_amount = bill_amount;
	}

	public Freight getFreight() {
		return freight;
	}

	public void setFreight(Freight freight) {
		this.freight = freight;
	}

	public Amount getOtherCharges() {
		return other_charges;
	}

	public void setOtherCharges(Amount otherCharges) {
		this.other_charges = otherCharges;
	}

	public String getOtherChargesRemarks() {
		return other_charges_remarks;
	}

	public void setOtherChargesRemarks(String otherChargesRemarks) {
		this.other_charges_remarks = otherChargesRemarks;
	}

	public ProRata getPro_rata() {
		return pro_rata;
	}

	public void setPro_rata(ProRata pro_rata) {
		this.pro_rata = pro_rata;
	}

	public String getGemInvoiceNumber() {
		return gemInvoiceNumber;
	}

	public void setGemInvoiceNumber(String gemInvoiceNumber) {
		this.gemInvoiceNumber = gemInvoiceNumber;
	}

	public String getServiceInvoicePath() {
		return serviceInvoicePath;
	}

	public void setServiceInvoicePath(String serviceInvoicePath) {
		this.serviceInvoicePath = serviceInvoicePath;
	}

	public String getInvoice_pdf_url() {
		return invoice_pdf_url;
	}

	public void setInvoice_pdf_url(String invoice_pdf_url) {
		this.invoice_pdf_url = invoice_pdf_url;
	}

	public String getGstin() {
		return gstin;
	}

	public void setGstin(String gstin) {
		this.gstin = gstin;
	}

	public String getService_code() {
		return service_code;
	}

	public void setService_code(String service_code) {
		this.service_code = service_code;
	}

	public List<ServiceAggregateCycle> getAggregate_cycle_data() {
		return aggregate_cycle_data;
	}

	public void setAggregate_cycle_data(List<ServiceAggregateCycle> aggregate_cycle_data) {
		this.aggregate_cycle_data = aggregate_cycle_data;
	}

	public void addAggregateCycle(ServiceAggregateCycle pServiceAggregateCycle) {
		this.aggregate_cycle_data.add(pServiceAggregateCycle);
	}

	public boolean isMinWageRequired() {
		return isMinWageRequired;
	}

	public void setMinWageRequired(boolean isMinWageRequired) {
		this.isMinWageRequired = isMinWageRequired;
	}

	public MinWage getMinWage() {
		return minWage;
	}

	public void setMinWage(MinWage minWage) {
		this.minWage = minWage;
	}

	public String getSellerRegMobileNo() {
		return sellerRegMobileNo;
	}

	public void setSellerRegMobileNo(String sellerRegMobileNo) {
		this.sellerRegMobileNo = sellerRegMobileNo;
	}

	public boolean isNextCreated() {
		return isNextCreated;
	}

	public void setNextCreated(boolean isNextCreated) {
		this.isNextCreated = isNextCreated;
	}

	public boolean isInvoiceGenerate() {
		return isInvoiceGenerate;
	}

	public void setInvoiceGenerate(boolean isInvoiceGenerate) {
		this.isInvoiceGenerate = isInvoiceGenerate;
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

	public String getPosGstin() {
		return posGstin;
	}

	public void setPosGstin(String posGstin) {
		this.posGstin = posGstin;
	}

	public String getEncryptedBillingCycleId() {
		return encryptedBillingCycleId;
	}

	public void setEncryptedBillingCycleId(String encryptedBillingCycleId) {
		this.encryptedBillingCycleId = encryptedBillingCycleId;
	}

	public String getSeller_invoice_document_path() {
		return seller_invoice_document_path;
	}

	public void setSeller_invoice_document_path(String seller_invoice_document_path) {
		this.seller_invoice_document_path = seller_invoice_document_path;
	}

	public String getSeller_invoice_document_name() {
		return seller_invoice_document_name;
	}

	public void setSeller_invoice_document_name(String seller_invoice_document_name) {
		this.seller_invoice_document_name = seller_invoice_document_name;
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

	public Boolean getDisplayEncryptedBillingCycleId() {
		return displayEncryptedBillingCycleId;
	}

	public void setDisplayEncryptedBillingCycleId(Boolean displayEncryptedBillingCycleId) {
		this.displayEncryptedBillingCycleId = displayEncryptedBillingCycleId;
	}

	public Boolean getDisplayEsignDocuments() {
		return displayEsignDocuments;
	}

	public void setDisplayEsignDocuments(Boolean displayEsignDocuments) {
		this.displayEsignDocuments = displayEsignDocuments;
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
	
	public String getBuyerMinistry() {
		return buyerMinistry;
	}

	public void setBuyerMinistry(String buyerMinistry) {
		this.buyerMinistry = buyerMinistry;
	}
	@Override
	public String toString() {
		return "ServiceBillingCycle [billing_cycle_id=" + billing_cycle_id + ", contract_number=" + contract_number
				+ ", order_item_id=" + order_item_id + ", consignee_arx_id=" + consignee_arx_id + ", consignee_post_id="
				+ consignee_post_id + ", billing_cycle_number=" + billing_cycle_number + ", billing_cycle_start_date="
				+ billing_cycle_start_date + ", billing_cycle_end_date=" + billing_cycle_end_date
				+ ", billing_frequency_value=" + billing_frequency_value + ", billing_frequency_unit="
				+ billing_frequency_unit + ", billing_status=" + billing_status + ", billing_cycle_seller_data="
				+ billing_cycle_seller_data + ", billing_cycle_approved_data=" + billing_cycle_approved_data
				+ ", parent_shipment_id=" + parent_shipment_id + ", service_code=" + service_code
				+ ", seller_invoice_number=" + seller_invoice_number + ", gemInvoiceNumber=" + gemInvoiceNumber
				+ ", invoice_date=" + invoice_date + ", account_details=" + account_details + ", billing_address="
				+ billing_address + ", shipment_at=" + shipment_at + ", shipping_address=" + shipping_address
				+ ", freight=" + freight + ", pro_rata=" + pro_rata + ", crac_deduction_amount=" + crac_deduction_amount
				+ ", sla_deduction_amount=" + sla_deduction_amount + ", bill_amount=" + bill_amount + ", other_charges="
				+ other_charges + ", other_charges_remarks=" + other_charges_remarks + ", serviceInvoicePath="
				+ serviceInvoicePath + ", invoice_pdf_url=" + invoice_pdf_url + ", gstin=" + gstin
				+ ", aggregate_cycle_data=" + aggregate_cycle_data + ", isMinWageRequired=" + isMinWageRequired
				+ ", minWage=" + minWage + ", sellerRegMobileNo=" + sellerRegMobileNo + ", isNextCreated="
				+ isNextCreated + ", isInvoiceGenerate=" + isInvoiceGenerate + ", placeOfSupply=" + placeOfSupply
				+ ", placeOfSupplyState=" + placeOfSupplyState + ", supplyType=" + supplyType + ", posGstin=" + posGstin
				+ ", encryptedBillingCycleId=" + encryptedBillingCycleId + ", seller_invoice_document_path="
				+ seller_invoice_document_path + ", seller_invoice_document_name=" + seller_invoice_document_name
				+ ", isCompositionScheme=" + isCompositionScheme + ", isUnregisteredSeller=" + isUnregisteredSeller
				+ ", isNormalTaxPayer=" + isNormalTaxPayer + ", displayEncryptedBillingCycleId="
				+ displayEncryptedBillingCycleId + ", displayEsignDocuments=" + displayEsignDocuments
				+ ", declarationType=" + declarationType + ", eInvoiceData=" + eInvoiceData + ", buyerMinistry="
				+ buyerMinistry + "]";
	}
}