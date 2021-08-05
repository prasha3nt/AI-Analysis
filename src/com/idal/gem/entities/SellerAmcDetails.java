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
public class SellerAmcDetails implements Serializable {
	private static final long serialVersionUID = 5841622098389958432L;

	@SerializedName("organization_id")
	private String orgId;

	@SerializedName("payment_id")
	private String paymentId;

	@SerializedName("transaction_status")
	private String transactionStatus;

	@SerializedName("amc_fy")
	private String amcFinancialYear;

	@SerializedName("is_active")
	private String isActive;

	@SerializedName("pan_number")
	private String panNumber;

	public String getOrgId() {
		return orgId;
	}

	public void setOrgId(String orgId) {
		this.orgId = orgId;
	}

	public String getPaymentId() {
		return paymentId;
	}

	public void setPaymentId(String paymentId) {
		this.paymentId = paymentId;
	}

	public String getTransactionStatus() {
		return transactionStatus;
	}

	public void setTransactionStatus(String transactionStatus) {
		this.transactionStatus = transactionStatus;
	}

	public String getAmcFinancialYear() {
		return amcFinancialYear;
	}

	public void setAmcFinancialYear(String amcFinancialYear) {
		this.amcFinancialYear = amcFinancialYear;
	}

	public String getIsActive() {
		return isActive;
	}

	public void setIsActive(String isActive) {
		this.isActive = isActive;
	}

	public String getPanNumber() {
		return panNumber;
	}

	public void setPanNumber(String panNumber) {
		this.panNumber = panNumber;
	}

	@Override
	public String toString() {
		return "SellerAmcDetails [orgId=" + orgId + ", paymentId=" + paymentId + ", transactionStatus="
				+ transactionStatus + ", amcFinancialYear=" + amcFinancialYear + ", isActive=" + isActive
				+ ", panNumber=" + panNumber + "]";
	}

}
