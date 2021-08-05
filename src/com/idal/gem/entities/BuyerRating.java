/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.entities;

import java.io.Serializable;

import com.google.gson.annotations.SerializedName;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class BuyerRating implements Serializable {

	private static final long serialVersionUID = 531683846314627806L;
	@SerializedName("crac_40_status")
	private String crac40Status;
	@SerializedName("crac_40_count")
	private String crac40Count;
	@SerializedName("crac_70_status")
	private String crac70Status;
	@SerializedName("crac_70_count")
	private String crac70Count;
	@SerializedName("color_number")
	private String colorNumber;
	@SerializedName("is_icon_required")
	private boolean isIconRequired = false;

	public String getCrac40Status() {
		return crac40Status;
	}

	public void setCrac40Status(String crac40Status) {
		this.crac40Status = crac40Status;
	}

	public String getCrac40Count() {
		return crac40Count;
	}

	public void setCrac40Count(String crac40Count) {
		this.crac40Count = crac40Count;
	}

	public String getCrac70Status() {
		return crac70Status;
	}

	public void setCrac70Status(String crac70Status) {
		this.crac70Status = crac70Status;
	}

	public String getCrac70Count() {
		return crac70Count;
	}

	public void setCrac70Count(String crac70Count) {
		this.crac70Count = crac70Count;
	}

	public String getColorNumber() {
		return colorNumber;
	}

	public void setColorNumber(String colorNumber) {
		this.colorNumber = colorNumber;
	}

	public boolean isIconRequired() {
		return isIconRequired;
	}

	public void setIconRequired(boolean isIconRequired) {
		this.isIconRequired = isIconRequired;
	}

	@Override
	public String toString() {
		return "BuyerRating [crac40Status= " + crac40Status + ", crac40Count= " + crac40Count + ", crac70Status= "
				+ crac70Status + ", crac70Count= " + crac70Count + ", colorNumber= " + colorNumber
				+ ", isIconRequired= " + isIconRequired + "]";
	}
}
