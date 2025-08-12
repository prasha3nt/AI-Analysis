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
	private String lumpsum;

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
	
	public String getLumpsum() {
		return lumpsum;
	}

	public void setLumpsum(String lumpsum) {
		this.lumpsum = lumpsum;
	}

	@Override
	public String toString() {
		return "Amendment [amended_purchase_number=" + amended_purchase_number + ", isAmended=" + isAmended
				+ ", amendment_type=" + amendment_type +", scope_of_work_document_for_lumpsum_amendment=" + lumpsum + ", originalContractUrl=" + originalContractUrl + "]";
	}
}
