/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.entities;

import com.google.gson.JsonElement;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class ConsumableUnitData extends Entity {

	private static final long serialVersionUID = 4320060370898297527L;
	
	private String consumable_unit_data_id; 
	private String contract_number;
	private String order_item_id;
	private String consignee_arx_id;
	private String slot;
	private JsonElement consumable_unit_fields_data;
	private String is_active;
	private String is_defined;
	private String wfStage;
	private String wfStatus;
	private String is_approved;
	
	public String getContract_number() {
		return contract_number;
	}
	public void setContract_number(String contract_number) {
		this.contract_number = contract_number;
	}
	public JsonElement getConsumable_unit_fields_data() {
		return consumable_unit_fields_data;
	}
	public void setConsumable_unit_fields_data(JsonElement consumable_unit_fields_data) {
		this.consumable_unit_fields_data = consumable_unit_fields_data;
	}
	public String is_active() {
		return is_active;
	}
	public void set_is_active(String is_active) {
		this.is_active = is_active;
	}
	public String getOrder_item_id() {
		return order_item_id;
	}
	public void setOrder_item_id(String order_item_id) {
		this.order_item_id = order_item_id;
	}
	public String getSlot() {
		return slot;
	}
	public void setSlot(String slot) {
		this.slot = slot;
	}
	public String getConsignee_arx_id() {
		return consignee_arx_id;
	}
	public void setConsignee_arx_id(String consignee_arx_id) {
		this.consignee_arx_id = consignee_arx_id;
	}
	public String is_defined() {
		return is_defined;
	}
	public void set_is_defined(String is_defined) {
		this.is_defined = is_defined;
	}
	public String getConsumable_unit_data_id() {
		return consumable_unit_data_id;
	}
	public void setConsumable_unit_data_id(String consumable_unit_data_id) {
		this.consumable_unit_data_id = consumable_unit_data_id;
	}
	public String getWfStage() {
		return wfStage;
	}
	public void setWfStage(String wfStage) {
		this.wfStage = wfStage;
	}
	public String getWfStatus() {
		return wfStatus;
	}
	public void setWfStatus(String wfStatus) {
		this.wfStatus = wfStatus;
	}
	public String getIs_approved() {
		return is_approved;
	}
	public void setIs_approved(String is_approved) {
		this.is_approved = is_approved;
	}
	
	@Override
	public String toString() {
		return "ConsumableUnitData [consumable_unit_data_id=" + consumable_unit_data_id + ", contract_number="
				+ contract_number + ", order_item_id=" + order_item_id + ", consignee_arx_id=" + consignee_arx_id
				+ ", slot=" + slot + ", consumable_unit_fields_data=" + consumable_unit_fields_data + ", is_active="
				+ is_active + ", is_defined=" + is_defined + ", wfStage=" + wfStage + ", wfStatus=" + wfStatus
				+ ", is_approved=" + is_approved + "]";
	}
	
}
