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
import java.util.Date;
import java.util.List;

import com.google.gson.JsonElement;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class ServiceLog extends WFEntity {

	private static final long serialVersionUID = -9117674259216473117L;
	private int service_log_id;
	private String contract_number;
	private String shipment_number;
	private String invoice_number;
	private String order_item_id;
	private String consignee_arx_id;
	private Date start_date;
	private Date end_date;
	private JsonElement seller_entered_data;
	private JsonElement consignee_approved_data;
	private Date submittedDate;
	private Date approvedDate;
	private String logTotalValue;
	private String logTotalCurrency;
	private int logging_frequency_value;
	private String logging_frequency_unit;
	private int aggregate_cycle_id;
	private String consumable_unit_id;
	private String slot_id;
	private String is_delivered;
	private String seller_comments;
	private String consignee_comments;
	private String sla_required;
	private String sla_clause_id;
	private int sla_instance;
	private BigDecimal sla_amount;
	private List<ServiceLog> log_cycle_data;
	private BigDecimal crac_deduction_amount;
	private boolean isNextCreated;

	public int getService_log_id() {
		return service_log_id;
	}

	public void setService_log_id(int service_log_id) {
		this.service_log_id = service_log_id;
	}

	public String getContract_number() {
		return contract_number;
	}

	public void setContract_number(String contract_number) {
		this.contract_number = contract_number;
	}

	public String getShipment_number() {
		return shipment_number;
	}

	public void setShipment_number(String shipment_number) {
		this.shipment_number = shipment_number;
	}

	public String getInvoice_number() {
		return invoice_number;
	}

	public void setInvoice_number(String invoice_number) {
		this.invoice_number = invoice_number;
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

	public Date getStart_date() {
		return start_date;
	}

	public void setStart_date(Date start_date) {
		this.start_date = start_date;
	}

	public Date getEnd_date() {
		return end_date;
	}

	public void setEnd_date(Date end_date) {
		this.end_date = end_date;
	}

	public JsonElement getSeller_entered_data() {
		return seller_entered_data;
	}

	public void setSeller_entered_data(JsonElement seller_entered_data) {
		this.seller_entered_data = seller_entered_data;
	}

	public JsonElement getConsignee_approved_data() {
		return consignee_approved_data;
	}

	public void setConsignee_approved_data(JsonElement consignee_approved_data) {
		this.consignee_approved_data = consignee_approved_data;
	}

	public Date getSubmittedDate() {
		return submittedDate;
	}

	public void setSubmittedDate(Date submittedDate) {
		this.submittedDate = submittedDate;
	}

	public Date getApprovedDate() {
		return approvedDate;
	}

	public void setApprovedDate(Date approvedDate) {
		this.approvedDate = approvedDate;
	}

	public String getLogTotalValue() {
		return logTotalValue;
	}

	public void setLogTotalValue(String logTotalValue) {
		this.logTotalValue = logTotalValue;
	}

	public String getLogTotalCurrency() {
		return logTotalCurrency;
	}

	public void setLogTotalCurrency(String logTotalCurrency) {
		this.logTotalCurrency = logTotalCurrency;
	}

	public int getLogging_frequency_value() {
		return logging_frequency_value;
	}

	public void setLogging_frequency_value(int logging_frequency_value) {
		this.logging_frequency_value = logging_frequency_value;
	}

	public String getLogging_frequency_unit() {
		return logging_frequency_unit;
	}

	public void setLogging_frequency_unit(String logging_frequency_unit) {
		this.logging_frequency_unit = logging_frequency_unit;
	}

	public int getAggregate_cycle_id() {
		return aggregate_cycle_id;
	}

	public void setAggregate_cycle_id(int aggregate_cycle_id) {
		this.aggregate_cycle_id = aggregate_cycle_id;
	}

	public String getConsumable_unit_id() {
		return consumable_unit_id;
	}

	public void setConsumable_unit_id(String consumable_unit_id) {
		this.consumable_unit_id = consumable_unit_id;
	}

	public String getSlot_id() {
		return slot_id;
	}

	public void setSlot_id(String slot_id) {
		this.slot_id = slot_id;
	}

	public String getIs_delivered() {
		return is_delivered;
	}

	public void setIs_delivered(String is_delivered) {
		this.is_delivered = is_delivered;
	}

	public String getSeller_comments() {
		return seller_comments;
	}

	public void setSeller_comments(String seller_comments) {
		this.seller_comments = seller_comments;
	}

	public String getConsignee_comments() {
		return consignee_comments;
	}

	public void setConsignee_comments(String consignee_comments) {
		this.consignee_comments = consignee_comments;
	}

	public String getSla_required() {
		return sla_required;
	}

	public void setSla_required(String sla_required) {
		this.sla_required = sla_required;
	}

	public String getSla_clause_id() {
		return sla_clause_id;
	}

	public void setSla_clause_id(String sla_clause_id) {
		this.sla_clause_id = sla_clause_id;
	}

	public int getSla_instance() {
		return sla_instance;
	}

	public void setSla_instance(int sla_instance) {
		this.sla_instance = sla_instance;
	}

	public BigDecimal getSla_amount() {
		return sla_amount;
	}

	public void setSla_amount(BigDecimal sla_amount) {
		this.sla_amount = sla_amount;
	}

	public List<ServiceLog> getLog_cycle_data() {
		return log_cycle_data;
	}

	public void setLog_cycle_data(List<ServiceLog> log_cycle_data) {
		this.log_cycle_data = log_cycle_data;
	}

	public void addLogCycleData(ServiceLog pServiceLog) {
		this.log_cycle_data.add(pServiceLog);
	}

	public BigDecimal getCrac_deduction_amount() {
		return crac_deduction_amount;
	}

	public void setCrac_deduction_amount(BigDecimal crac_deduction_amount) {
		this.crac_deduction_amount = crac_deduction_amount;
	}

	public boolean isNextCreated() {
		return isNextCreated;
	}

	public void setNextCreated(boolean isNextCreated) {
		this.isNextCreated = isNextCreated;
	}

	@Override
	public String toString() {
		return "ServiceLog [service_log_id=" + service_log_id + ", contract_number=" + contract_number
				+ ", shipment_number=" + shipment_number + ", invoice_number=" + invoice_number + ", order_item_id="
				+ order_item_id + ", consignee_arx_id=" + consignee_arx_id + ", start_date=" + start_date
				+ ", end_date=" + end_date + ", seller_entered_data=" + seller_entered_data
				+ ", consignee_approved_data=" + consignee_approved_data + ", submittedDate=" + submittedDate
				+ ", approvedDate=" + approvedDate + ", logTotalValue=" + logTotalValue + ", logTotalCurrency="
				+ logTotalCurrency + ", logging_frequency_value=" + logging_frequency_value
				+ ", logging_frequency_unit=" + logging_frequency_unit + ", aggregate_cycle_id=" + aggregate_cycle_id
				+ ", consumable_unit_id=" + consumable_unit_id + ", slot_id=" + slot_id + ", is_delivered="
				+ is_delivered + ", seller_comments=" + seller_comments + ", consignee_comments=" + consignee_comments
				+ ", sla_required=" + sla_required + ", sla_clause_id=" + sla_clause_id + ", sla_instance="
				+ sla_instance + ", sla_amount=" + sla_amount + ", log_cycle_data=" + log_cycle_data
				+ ", crac_deduction_amount=" + crac_deduction_amount + ", isNextCreated=" + isNextCreated + "]";
	}
}
