/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.entities;

import com.google.gson.annotations.SerializedName;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class Amendment {

	private String amended_purchase_number = "-1";
	@SerializedName("is_amended")
	private String isAmended = "false";
	@SerializedName("original_contract_url")
	private String originalContractUrl = "-1";
	private String amendment_type = "-1";
	private String encodedNumber;
	
	// start changes GEMMISC-100
	private String extended_after_contract_end_date = "false";

	public String getAmended_purchase_number() {
		return amended_purchase_number;
	}

	public void setAmended_purchase_number(String amended_purchase_number) {
		this.amended_purchase_number = amended_purchase_number;
	}

	public String getIsAmended() {
		return isAmended;
	}

	public void setIsAmended(String isAmended) {
		this.isAmended = isAmended;
	}

	public String getOriginalContractUrl() {
		return originalContractUrl;
	}

	public void setOriginalContractUrl(String originalContractUrl) {
		this.originalContractUrl = originalContractUrl;
	}

	public String getAmendment_type() {
		return amendment_type;
	}

	public void setAmendment_type(String amendment_type) {
		this.amendment_type = amendment_type;
	}

	public String getEncodedNumber() {
		return encodedNumber;
	}

	public void setEncodedNumber(String encodedNumber) {
		this.encodedNumber = encodedNumber;
	}
	
	

	public String getExtended_after_contract_end_date() {
		return extended_after_contract_end_date;
	}

	public void setExtended_after_contract_end_date(String extended_after_contract_end_date) {
		this.extended_after_contract_end_date = extended_after_contract_end_date;
	}

	@Override
	public String toString() {
		return "Amendment [amended_purchase_number=" + amended_purchase_number + ", isAmended=" + isAmended
				+ ", amendment_type=" + amendment_type + ", originalContractUrl=" + originalContractUrl + ", extended_after_contract_end_date=" + extended_after_contract_end_date +"]";
	}
	
}
