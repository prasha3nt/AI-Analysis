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

import com.google.gson.annotations.SerializedName;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class ServiceAggregateCycle extends Entity {

	private static final long serialVersionUID = -2299194616588987945L;
	private int aggregate_cycle_id;
	private String contract_number;
	private String order_item_id;
	private String consignee_arx_id;
	private String consignee_post_id;
	private int aggregate_cycle_number;
	private int aggregate_frequency_value;
	private String aggregate_frequency_unit;
	private int billing_cycle_id;
	private Date aggregate_cycle_start_date;
	private Date aggregate_cycle_end_date;
	private String aggregate_cycle_seller_data;
	private String aggregate_cycle_approved_data;
	private String wfStatus;
	private List<ServiceLog> log_cycle_data = new ArrayList<ServiceLog>();
	private boolean isNextCreated;
	private String encryptedAggregateCycleId;
	private String seller_comments;
	private String consignee_comments;
	private BigDecimal crac_deduction_amount;
	@SerializedName("service_logsheet_path")
	private String serviceLogsheetPath;
	@SerializedName("service_logsheet_name")
	private String serviceLogsheetName;
	private BigDecimal crac_capping;
	private BigDecimal crac_deduction_total_amount;

	public int getAggregate_cycle_id() {
		return aggregate_cycle_id;
	}

	public void setAggregate_cycle_id(int aggregate_cycle_id) {
		this.aggregate_cycle_id = aggregate_cycle_id;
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

	public int getAggregate_cycle_number() {
		return aggregate_cycle_number;
	}

	public void setAggregate_cycle_number(int aggregate_cycle_number) {
		this.aggregate_cycle_number = aggregate_cycle_number;
	}

	public int getAggregate_frequency_value() {
		return aggregate_frequency_value;
	}

	public void setAggregate_frequency_value(int aggregate_frequency_value) {
		this.aggregate_frequency_value = aggregate_frequency_value;
	}

	public String getAggregate_frequency_unit() {
		return aggregate_frequency_unit;
	}

	public void setAggregate_frequency_unit(String aggregate_frequency_unit) {
		this.aggregate_frequency_unit = aggregate_frequency_unit;
	}

	public int getBilling_cycle_id() {
		return billing_cycle_id;
	}

	public void setBilling_cycle_id(int billing_cycle_id) {
		this.billing_cycle_id = billing_cycle_id;
	}

	public Date getAggregate_cycle_start_date() {
		return aggregate_cycle_start_date;
	}

	public void setAggregate_cycle_start_date(Date aggregate_cycle_start_date) {
		this.aggregate_cycle_start_date = aggregate_cycle_start_date;
	}

	public Date getAggregate_cycle_end_date() {
		return aggregate_cycle_end_date;
	}

	public void setAggregate_cycle_end_date(Date aggregate_cycle_end_date) {
		this.aggregate_cycle_end_date = aggregate_cycle_end_date;
	}

	public String getAggregate_cycle_seller_data() {
		return aggregate_cycle_seller_data;
	}

	public void setAggregate_cycle_seller_data(String aggregate_cycle_seller_data) {
		this.aggregate_cycle_seller_data = aggregate_cycle_seller_data;
	}

	public String getAggregate_cycle_approved_data() {
		return aggregate_cycle_approved_data;
	}

	public void setAggregate_cycle_approved_data(String aggregate_cycle_approved_data) {
		this.aggregate_cycle_approved_data = aggregate_cycle_approved_data;
	}

	public String getWfStatus() {
		return wfStatus;
	}

	public void setWfStatus(String wfStatus) {
		this.wfStatus = wfStatus;
	}

	public List<ServiceLog> getLog_cycle_data() {
		return log_cycle_data;
	}

	public void setLog_cycle_data(List<ServiceLog> log_cycle_data) {
		this.log_cycle_data = log_cycle_data;
	}

	public void addLogCycle(ServiceLog serviceLog) {
		this.log_cycle_data.add(serviceLog);
	}

	public boolean isNextCreated() {
		return isNextCreated;
	}

	public void setNextCreated(boolean isNextCreated) {
		this.isNextCreated = isNextCreated;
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

	public BigDecimal getCrac_deduction_amount() {
		return crac_deduction_amount;
	}

	public void setCrac_deduction_amount(BigDecimal crac_deduction_amount) {
		this.crac_deduction_amount = crac_deduction_amount;
	}

	public String getServiceLogsheetPath() {
		return serviceLogsheetPath;
	}

	public void setServiceLogsheetPath(String serviceLogsheetPath) {
		this.serviceLogsheetPath = serviceLogsheetPath;
	}

	public String getServiceLogsheetName() {
		return serviceLogsheetName;
	}

	public void setServiceLogsheetName(String serviceLogsheetName) {
		this.serviceLogsheetName = serviceLogsheetName;
	}

	public String getEncryptedAggregateCycleId() {
		return encryptedAggregateCycleId;
	}

	public void setEncryptedAggregateCycleId(String encryptedAggregateCycleId) {
		this.encryptedAggregateCycleId = encryptedAggregateCycleId;
	}

	public BigDecimal getCrac_capping() {
		return crac_capping;
	}

	public void setCrac_capping(BigDecimal crac_capping) {
		this.crac_capping = crac_capping;
	}

	public BigDecimal getCrac_deduction_total_amount() {
		return crac_deduction_total_amount;
	}

	public void setCrac_deduction_total_amount(BigDecimal crac_deduction_total_amount) {
		this.crac_deduction_total_amount = crac_deduction_total_amount;
	}

	@Override
	public String toString() {
		return "ServiceAggregateCycle [aggregate_cycle_id=" + aggregate_cycle_id + ", contract_number="
				+ contract_number + ", order_item_id=" + order_item_id + ", consignee_arx_id=" + consignee_arx_id
				+ ", consignee_post_id=" + consignee_post_id + ", aggregate_cycle_number=" + aggregate_cycle_number
				+ ", aggregate_frequency_value=" + aggregate_frequency_value + ", aggregate_frequency_unit="
				+ aggregate_frequency_unit + ", billing_cycle_id=" + billing_cycle_id + ", aggregate_cycle_start_date="
				+ aggregate_cycle_start_date + ", aggregate_cycle_end_date=" + aggregate_cycle_end_date
				+ ", aggregate_cycle_seller_data=" + aggregate_cycle_seller_data + ", aggregate_cycle_approved_data="
				+ aggregate_cycle_approved_data + ", wfStatus=" + wfStatus + ", log_cycle_data=" + log_cycle_data
				+ ", isNextCreated=" + isNextCreated + ", encryptedAggregateCycleId=" + encryptedAggregateCycleId
				+ ", seller_comments=" + seller_comments + ", consignee_comments=" + consignee_comments
				+ ", crac_deduction_amount=" + crac_deduction_amount + ", serviceLogsheetPath=" + serviceLogsheetPath
				+ ", serviceLogsheetName=" + serviceLogsheetName + ", crac_capping=" + crac_capping
				+ ", crac_deduction_total_amount=" + crac_deduction_total_amount + "]";
	}
}
