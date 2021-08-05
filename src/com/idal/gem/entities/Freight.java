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
public class Freight implements Serializable {

	private static final long serialVersionUID = 3184465013599681320L;
	private BigDecimal CGST;
	private BigDecimal SGST_UGST_IGST;
	private BigDecimal SGST;
	private BigDecimal UTGST;
	private BigDecimal IGST;
	private BigDecimal CESS;
	private BigDecimal GST;
	private BigDecimal value;
	private BigDecimal totalValue;
	private String currency;

	public BigDecimal getCGST() {
		return CGST;
	}

	public void setCGST(BigDecimal cGST) {
		CGST = cGST;
	}

	public BigDecimal getSGST_UGST_IGST() {
		return SGST_UGST_IGST;
	}

	public void setSGST_UGST_IGST(BigDecimal sGST_UGST_IGST) {
		SGST_UGST_IGST = sGST_UGST_IGST;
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

	public static long getSerialversionuid() {
		return serialVersionUID;
	}

	@Override
	public String toString() {
		return "Freight [CGST=" + CGST + ", SGST_UGST_IGST=" + SGST_UGST_IGST + ", SGST=" + SGST + ", UTGST=" + UTGST
				+ ", IGST=" + IGST + ", CESS=" + CESS + ", GST=" + GST + ", value=" + value + ", totalValue="
				+ totalValue + ", currency=" + currency + "]";
	}

}
