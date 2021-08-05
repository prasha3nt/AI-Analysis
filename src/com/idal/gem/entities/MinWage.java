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
public class MinWage implements Serializable {

	private static final long serialVersionUID = 7428207534884463320L;
	@SerializedName("total_min_wage_per_day")
	private BigDecimal totalMinWagePerDay;
	@SerializedName("esi")
	private BigDecimal esi;
	@SerializedName("epf")
	private BigDecimal epf;
	@SerializedName("eldi")
	private BigDecimal eldi;
	@SerializedName("pf_admin_charge")
	private BigDecimal pfAdminCharge;
	@SerializedName("other_allowance")
	private BigDecimal otherAllowance;
	@SerializedName("other_allowance_remarks")
	private String otherAllowanceRemarks;
	@SerializedName("total_amount")
	private BigDecimal totalAmount;
	@SerializedName("currency")
	private String currency;

	public MinWage(BigDecimal pTotalMinWagePerDay, BigDecimal pEsi, BigDecimal pEpf, BigDecimal pEldi,
			BigDecimal pPfAdminCharge, BigDecimal pOtherAllowance, String pOtherAllowanceRemarks,
			BigDecimal pTotalAmount, String pCurrency) {
		this.totalMinWagePerDay = pTotalMinWagePerDay;
		this.esi = pEsi;
		this.epf = pEpf;
		this.eldi = pEldi;
		this.pfAdminCharge = pPfAdminCharge;
		this.otherAllowance = pOtherAllowance;
		this.otherAllowanceRemarks = pOtherAllowanceRemarks;
		this.totalAmount = pTotalAmount;
		this.currency = pCurrency;
	}

	public BigDecimal getTotalMinWagePerDay() {
		return totalMinWagePerDay;
	}

	public void setTotalMinWagePerDay(BigDecimal totalMinWagePerDay) {
		this.totalMinWagePerDay = totalMinWagePerDay;
	}

	public BigDecimal getEsi() {
		return esi;
	}

	public void setEsi(BigDecimal esi) {
		this.esi = esi;
	}

	public BigDecimal getEpf() {
		return epf;
	}

	public void setEpf(BigDecimal epf) {
		this.epf = epf;
	}

	public BigDecimal getEldi() {
		return eldi;
	}

	public void setEldi(BigDecimal eldi) {
		this.eldi = eldi;
	}

	public BigDecimal getPfAdminCharge() {
		return pfAdminCharge;
	}

	public void setPfAdminCharge(BigDecimal pfAdminCharge) {
		this.pfAdminCharge = pfAdminCharge;
	}

	public BigDecimal getOtherAllowance() {
		return otherAllowance;
	}

	public void setOtherAllowance(BigDecimal otherAllowance) {
		this.otherAllowance = otherAllowance;
	}

	public String getOtherAllowanceRemarks() {
		return otherAllowanceRemarks;
	}

	public void setOtherAllowanceRemarks(String otherAllowanceRemarks) {
		this.otherAllowanceRemarks = otherAllowanceRemarks;
	}

	public BigDecimal getTotalAmount() {
		return totalAmount;
	}

	public void setTotalAmount(BigDecimal totalAmount) {
		this.totalAmount = totalAmount;
	}

	public String getCurrency() {
		return currency;
	}

	public void setCurrency(String currency) {
		this.currency = currency;
	}

	@Override
	public String toString() {
		return "MinWage [totalMinWagePerDay=" + totalMinWagePerDay + ", esi=" + esi + ", epf=" + epf + ", eldi=" + eldi
				+ ", pfAdminCharge=" + pfAdminCharge + ", otherAllowance=" + otherAllowance + ", otherAllowanceRemarks="
				+ otherAllowanceRemarks + ", totalAmount=" + totalAmount + ", currency=" + currency + "]";
	}
}
