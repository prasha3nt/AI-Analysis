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
public class ConsumableMaster {

	private String service_id;
	private String service_name;
	private JsonElement consumable_unit_fields;
	private boolean is_enabled;
	
	
	public String getService_id() {
		return service_id;
	}
	public void setService_id(String service_id) {
		this.service_id = service_id;
	}
	public String getService_name() {
		return service_name;
	}
	public void setService_name(String service_name) {
		this.service_name = service_name;
	}
	public JsonElement getConsumable_unit_fields() {
		return consumable_unit_fields;
	}
	public void setConsumable_unit_fields(JsonElement consumable_unit_fields) {
		this.consumable_unit_fields = consumable_unit_fields;
	}
	public boolean isIs_enabled() {
		return is_enabled;
	}
	public void setIs_enabled(boolean is_enabled) {
		this.is_enabled = is_enabled;
	}
	
	
}
