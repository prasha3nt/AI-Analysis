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
import java.math.BigDecimal;

import com.google.gson.annotations.SerializedName;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * 
 */
public class SellerAmcLedgerMaster implements Serializable {
	private static final long serialVersionUID = 532650615308344572L;

	@SerializedName("organization_id")
	private String orgId;

	@SerializedName("contract_number")
	private String contractNumber;

	@SerializedName("total_value")
	private BigDecimal totalValue;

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

	public String getContractNumber() {
		return contractNumber;
	}

	public void setContractNumber(String contractNumber) {
		this.contractNumber = contractNumber;
	}

	public BigDecimal getTotalValue() {
		return totalValue;
	}

	public String getAmcFinancialYear() {
		return amcFinancialYear;
	}

	public void setAmcFinancialYear(String amcFinancialYear) {
		this.amcFinancialYear = amcFinancialYear;
	}

	public void setTotalValue(BigDecimal totalValue) {
		this.totalValue = totalValue;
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
		return "SellerAmcLedgerMaster [orgId=" + orgId + ", contractNumber=" + contractNumber + ", totalValue="
				+ totalValue + ", amcFinancialYear=" + amcFinancialYear + ", isActive=" + isActive + ", panNumber="
				+ panNumber + "]";
	}
}
