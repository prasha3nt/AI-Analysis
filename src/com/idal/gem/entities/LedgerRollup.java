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

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class LedgerRollup {
	private String organizationId;
	private BigDecimal epbgTotalLimit;
	private BigDecimal netDebitAmount;
	private BigDecimal epbgExaustedLimit;
	private int currentChallanNumber;
	private String panNumber;

	public String getOrganizationId() {
		return organizationId;
	}

	public void setOrganizationId(String organizationId) {
		this.organizationId = organizationId;
	}

	public BigDecimal getEpbgTotalLimit() {
		return epbgTotalLimit;
	}

	public void setEpbgTotalLimit(BigDecimal epbgTotalLimit) {
		this.epbgTotalLimit = epbgTotalLimit;
	}

	public BigDecimal getNetDebitAmount() {
		return netDebitAmount;
	}

	public void setNetDebitAmt(BigDecimal netDebitAmount) {
		this.netDebitAmount = netDebitAmount;
	}

	public BigDecimal getEpbgExaustedLimit() {
		return epbgExaustedLimit;
	}

	public void setEpbgExaustedLimit(BigDecimal epbgExaustedLimit) {
		this.epbgExaustedLimit = epbgExaustedLimit;
	}

	public int getCurrentChallanNumber() {
		return currentChallanNumber;
	}

	public void setCurrentChallanNumber(int currentChallanNumber) {
		this.currentChallanNumber = currentChallanNumber;
	}

	public String getPanNumber() {
		return panNumber;
	}

	public void setPanNumber(String panNumber) {
		this.panNumber = panNumber;
	}

	@Override
	public String toString() {
		return "LedgerRollup [organizationId=" + organizationId + ", epbgTotalLimit=" + epbgTotalLimit
				+ ", netDebitAmount=" + netDebitAmount + ", epbgExaustedLimit=" + epbgExaustedLimit
				+ ", currentChallanNumber=" + currentChallanNumber + ", panNumber=" + panNumber + "]";
	}
	
}
