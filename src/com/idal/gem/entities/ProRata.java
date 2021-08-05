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

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class ProRata implements Serializable {
	private static final long serialVersionUID = 3184465013599681320L;
	private BigDecimal CGST;
	private BigDecimal SGST;
	private BigDecimal UTGST;
	private BigDecimal IGST;
	private BigDecimal CESS;
	private BigDecimal GST;
	private BigDecimal value;
	private BigDecimal totalValue;
	private String currency;
	private BigDecimal taxableAmount;
	private BigDecimal taxRate;
	private BigDecimal cessRate;
	private BigDecimal cessPerQuantum;
	private BigDecimal roundingOff;
	private String sacCode;
	private String additionalDetails;
	private BigDecimal cessAmount;

	public ProRata(BigDecimal totalValue, BigDecimal value, BigDecimal GST, BigDecimal CESS, BigDecimal CGST,
			BigDecimal SGST, BigDecimal UTGST, BigDecimal IGST, String currency) {
		this.totalValue = totalValue;
		this.value = value;
		this.GST = GST;
		this.CESS = CESS;
		this.CGST = CGST;
		this.SGST = SGST;
		this.UTGST = UTGST;
		this.IGST = IGST;
		this.currency = currency;
	}

	public ProRata(BigDecimal totalValue, BigDecimal value, BigDecimal GST, BigDecimal CESS, BigDecimal CGST,
			BigDecimal SGST, BigDecimal UTGST, BigDecimal IGST, String currency, BigDecimal taxableAmount, BigDecimal taxRate,
			BigDecimal cessRate, BigDecimal cessPerQuantum, BigDecimal roundingOff, String sacCode,
			BigDecimal cessAmount) {
		this.totalValue = totalValue;
		this.value = value;
		this.GST = GST;
		this.CESS = CESS;
		this.CGST = CGST;
		this.SGST = SGST;
		this.UTGST = UTGST;
		this.IGST = IGST;
		this.currency = currency;
		this.taxableAmount = taxableAmount;
		this.taxRate = taxRate;
		this.cessRate = cessRate;
		this.cessPerQuantum = cessPerQuantum;
		this.roundingOff = roundingOff;
		this.sacCode = sacCode;
		this.cessAmount = cessAmount;
	}

	public BigDecimal getCGST() {
		return CGST;
	}

	public void setCGST(BigDecimal cGST) {
		CGST = cGST;
	}

	public BigDecimal getSGST() {
		return SGST;
	}

	public void setSGST(BigDecimal sGST) {
		SGST = sGST;
	}

	public BigDecimal getUTGST() {
		return UTGST;
	}

	public void setUTGST(BigDecimal uTGST) {
		UTGST = uTGST;
	}

	public BigDecimal getIGST() {
		return IGST;
	}

	public void setIGST(BigDecimal iGST) {
		IGST = iGST;
	}

	public BigDecimal getCESS() {
		return CESS;
	}

	public void setCESS(BigDecimal cESS) {
		CESS = cESS;
	}

	public BigDecimal getGST() {
		return GST;
	}

	public void setGST(BigDecimal gST) {
		GST = gST;
	}

	public BigDecimal getValue() {
		return value;
	}

	public void setValue(BigDecimal value) {
		this.value = value;
	}

	public String getCurrency() {
		return currency;
	}

	public void setCurrency(String currency) {
		this.currency = currency;
	}

	public BigDecimal getTotalValue() {
		return totalValue;
	}

	public void setTotalValue(BigDecimal totalValue) {
		this.totalValue = totalValue;
	}

	public BigDecimal getTaxableAmount() {
		return taxableAmount;
	}

	public void setTaxableAmount(BigDecimal taxableAmount) {
		this.taxableAmount = taxableAmount;
	}

	public BigDecimal getTaxRate() {
		return taxRate;
	}

	public void setTaxRate(BigDecimal taxRate) {
		this.taxRate = taxRate;
	}

	public BigDecimal getCessRate() {
		return cessRate;
	}

	public void setCessRate(BigDecimal cessRate) {
		this.cessRate = cessRate;
	}

	public BigDecimal getCessPerQuantum() {
		return cessPerQuantum;
	}

	public void setCessPerQuantum(BigDecimal cessPerQuantum) {
		this.cessPerQuantum = cessPerQuantum;
	}

	public BigDecimal getRoundingOff() {
		return roundingOff;
	}

	public void setRoundingOff(BigDecimal roundingOff) {
		this.roundingOff = roundingOff;
	}

	public String getSacCode() {
		return sacCode;
	}

	public void setSacCode(String sacCode) {
		this.sacCode = sacCode;
	}

	public String getAdditionalDetails() {
		return additionalDetails;
	}

	public void setAdditionalDetails(String additionalDetails) {
		this.additionalDetails = additionalDetails;
	}

	public BigDecimal getCessAmount() {
		return cessAmount;
	}

	public void setCessAmount(BigDecimal cessAmount) {
		this.cessAmount = cessAmount;
	}

	@Override
	public String toString() {
		return "ProRata [CGST=" + CGST + ", SGST=" + SGST + ", UTGST=" + UTGST + ", IGST=" + IGST + ", CESS=" + CESS
				+ ", GST=" + GST + ", value=" + value + ", totalValue=" + totalValue + ", currency=" + currency
				+ ", taxableAmount=" + taxableAmount + ", taxRate=" + taxRate + ", cessRate=" + cessRate
				+ ", cessPerQuantum=" + cessPerQuantum + ", roundingOff=" + roundingOff + ", sacCode=" + sacCode
				+ ", additionalDetails=" + additionalDetails + ", cessAmount=" + cessAmount + "]";
	}
}
