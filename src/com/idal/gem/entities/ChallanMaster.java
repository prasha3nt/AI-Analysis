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
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class ChallanMaster extends WFEntity {
	private static final long serialVersionUID = 2756539276309103706L;
	private int challanNumber;
	private String organizationId;
	private String challanStatus;
	private String epbgChallanDocumentPath;
	private String gemChallanNumber;
	private Date generatedDate;
	private Date paymentDueDate;
	private String paymentId;
	private BigDecimal challanAmount;
	private BigDecimal challanAmountWithoutTax;
	private BigDecimal transactionCharge;
	private String isAmcApplicable = "N";
	private List<LedgerMaster> ledgerMasters = new ArrayList<>();
	private String panNumber;
	private BigDecimal tdsAmount;
	
	//GEMFMT-2842
	private String isEinvoiceGenerated = "N";
	
	public int getChallanNumber() {
		return challanNumber;
	}

	public void setChallanNumber(int challanNumber) {
		this.challanNumber = challanNumber;
	}

	public String getOrganizationId() {
		return organizationId;
	}

	public void setOrganizationId(String organizationId) {
		this.organizationId = organizationId;
	}

	public String getChallanStatus() {
		return challanStatus;
	}

	public void setChallanStatus(String challanStatus) {
		this.challanStatus = challanStatus;
	}

	public String getEpbgChallanDocumentPath() {
		return epbgChallanDocumentPath;
	}

	public void setEpbgChallanDocumentPath(String epbgChallanDocumentPath) {
		this.epbgChallanDocumentPath = epbgChallanDocumentPath;
	}

	public String getGemChallanNumber() {
		return gemChallanNumber;
	}

	public void setGemChallanNumber(String gemChallanNumber) {
		this.gemChallanNumber = gemChallanNumber;
	}

	public Date getGeneratedDate() {
		return generatedDate;
	}

	public void setGeneratedDate(Date generatedDate) {
		this.generatedDate = generatedDate;
	}

	public Date getPaymentDueDate() {
		return paymentDueDate;
	}

	public void setPaymentDueDate(Date paymentDueDate) {
		this.paymentDueDate = paymentDueDate;
	}

	public String getPaymentId() {
		return paymentId;
	}

	public void setPaymentId(String paymentId) {
		this.paymentId = paymentId;
	}

	public BigDecimal getChallanAmount() {
		return challanAmount;
	}

	public void setChallanAmount(BigDecimal challanAmount) {
		this.challanAmount = challanAmount;
	}

	public BigDecimal getChallanAmountWithoutTax() {
		return challanAmountWithoutTax;
	}

	public void setChallanAmountWithoutTax(BigDecimal challanAmountWithoutTax) {
		this.challanAmountWithoutTax = challanAmountWithoutTax;
	}

	public BigDecimal getTransactionCharge() {
		return transactionCharge;
	}

	public void setTransactionCharge(BigDecimal transactionCharge) {
		this.transactionCharge = transactionCharge;
	}

	public String getIsAmcApplicable() {
		return isAmcApplicable;
	}

	public void setIsAmcApplicable(String isAmcApplicable) {
		this.isAmcApplicable = isAmcApplicable;
	}

	public List<LedgerMaster> getLedgerMasters() {
		return ledgerMasters;
	}

	public void setLedgerMasters(List<LedgerMaster> ledgerMasters) {
		this.ledgerMasters = ledgerMasters;
	}

	public void addLedgerMaster(LedgerMaster ledgerMaster) {
		this.ledgerMasters.add(ledgerMaster);
	}

	public String getPanNumber() {
		return panNumber;
	}

	public void setPanNumber(String panNumber) {
		this.panNumber = panNumber;
	}

	public BigDecimal getTdsAmount() {
		return tdsAmount;
	}

	public void setTdsAmount(BigDecimal tdsAmount) {
		this.tdsAmount = tdsAmount;
	}

	

	public String getIsEinvoiceGenerated() {
		return isEinvoiceGenerated;
	}

	public void setIsEinvoiceGenerated(String isEinvoiceGenerated) {
		this.isEinvoiceGenerated = isEinvoiceGenerated;
	}

	@Override
	public String toString() {
		return "ChallanMaster [challanNumber=" + challanNumber + ", organizationId=" + organizationId
				+ ", challanStatus=" + challanStatus + ", epbgChallanDocumentPath=" + epbgChallanDocumentPath
				+ ", gemChallanNumber=" + gemChallanNumber + ", generatedDate=" + generatedDate + ", paymentDueDate="
				+ paymentDueDate + ", paymentId=" + paymentId + ", challanAmount=" + challanAmount
				+ ", challanAmountWithoutTax=" + challanAmountWithoutTax + ", transactionCharge=" + transactionCharge
				+ ", isAmcApplicable=" + isAmcApplicable + ", ledgerMasters=" + ledgerMasters + ", panNumber="
				+ panNumber + ",isEinvoiceGenerated="+ isEinvoiceGenerated + "]";
	}

}
