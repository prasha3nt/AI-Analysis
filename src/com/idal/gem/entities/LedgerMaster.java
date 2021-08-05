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
import java.util.Date;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class LedgerMaster {
	private int ledgerId;
	private String organizationId;
	private String contractNumber;
	private BigDecimal contractAmount;
	private String transactionType;
	private BigDecimal transactionCharge;
	private BigDecimal transactionChargeWithoutTax;
	private BigDecimal transactionChargeCGST;
	private BigDecimal transactionChargeSGST;
	private BigDecimal transactionChargeIGST;
	private BigDecimal transactionChargeCESS;
	private BigDecimal transactionPercentageCharge;
	private BigDecimal transactionPercentageCGST;
	private BigDecimal transactionPercentageSGST;
	private BigDecimal transactionPercentageIGST;
	private BigDecimal transactionPercentageCESS;
	private int challanNumber;
	private String sellerData;
	private Date createDate;
	private Date modifiedDate;
	private String challanStatus;
	private String isNewPaymentStructure;
	private String isTcApplicable;
	private String isAmcApplicable;
	private String panNumber;
	private String isTdsApplicable;

	public int getLedgerId() {
		return ledgerId;
	}

	public void setLedgerId(int ledgerId) {
		this.ledgerId = ledgerId;
	}

	public String getOrganizationId() {
		return organizationId;
	}

	public void setOrganizationId(String organizationId) {
		this.organizationId = organizationId;
	}

	public String getContractNumber() {
		return contractNumber;
	}

	public void setContractNumber(String contractNumber) {
		this.contractNumber = contractNumber;
	}

	public BigDecimal getContractAmount() {
		return contractAmount;
	}

	public void setContractAmount(BigDecimal contractAmount) {
		this.contractAmount = contractAmount;
	}

	public String getTransactionType() {
		return transactionType;
	}

	public void setTransactionType(String transactionType) {
		this.transactionType = transactionType;
	}

	public BigDecimal getTransactionCharge() {
		return transactionCharge;
	}

	public void setTransactionCharge(BigDecimal transactionCharge) {
		this.transactionCharge = transactionCharge;
	}

	public BigDecimal getTransactionChargeWithoutTax() {
		return transactionChargeWithoutTax;
	}

	public void setTransactionChargeWithoutTax(BigDecimal transactionChargeWithoutTax) {
		this.transactionChargeWithoutTax = transactionChargeWithoutTax;
	}

	public BigDecimal getTransactionChargeCGST() {
		return transactionChargeCGST;
	}

	public void setTransactionChargeCGST(BigDecimal transactionChargeCGST) {
		this.transactionChargeCGST = transactionChargeCGST;
	}

	public BigDecimal getTransactionChargeSGST() {
		return transactionChargeSGST;
	}

	public void setTransactionChargeSGST(BigDecimal transactionChargeSGST) {
		this.transactionChargeSGST = transactionChargeSGST;
	}

	public BigDecimal getTransactionChargeIGST() {
		return transactionChargeIGST;
	}

	public void setTransactionChargeIGST(BigDecimal transactionChargeIGST) {
		this.transactionChargeIGST = transactionChargeIGST;
	}

	public BigDecimal getTransactionChargeCESS() {
		return transactionChargeCESS;
	}

	public void setTransactionChargeCESS(BigDecimal transactionChargeCESS) {
		this.transactionChargeCESS = transactionChargeCESS;
	}

	public BigDecimal getTransactionPercentageCharge() {
		return transactionPercentageCharge;
	}

	public void setTransactionPercentageCharge(BigDecimal transactionPercentageCharge) {
		this.transactionPercentageCharge = transactionPercentageCharge;
	}

	public BigDecimal getTransactionPercentageCGST() {
		return transactionPercentageCGST;
	}

	public void setTransactionPercentageCGST(BigDecimal transactionPercentageCGST) {
		this.transactionPercentageCGST = transactionPercentageCGST;
	}

	public BigDecimal getTransactionPercentageSGST() {
		return transactionPercentageSGST;
	}

	public void setTransactionPercentageSGST(BigDecimal transactionPercentageSGST) {
		this.transactionPercentageSGST = transactionPercentageSGST;
	}

	public BigDecimal getTransactionPercentageIGST() {
		return transactionPercentageIGST;
	}

	public void setTransactionPercentageIGST(BigDecimal transactionPercentageIGST) {
		this.transactionPercentageIGST = transactionPercentageIGST;
	}

	public BigDecimal getTransactionPercentageCESS() {
		return transactionPercentageCESS;
	}

	public void setTransactionPercentageCESS(BigDecimal transactionPercentageCESS) {
		this.transactionPercentageCESS = transactionPercentageCESS;
	}

	public int getChallanNumber() {
		return challanNumber;
	}

	public void setChallanNumber(int challanNumber) {
		this.challanNumber = challanNumber;
	}

	public String getSellerData() {
		return sellerData;
	}

	public void setSellerData(String sellerData) {
		this.sellerData = sellerData;
	}

	public Date getCreateDate() {
		return createDate;
	}

	public void setCreateDate(Date createDate) {
		this.createDate = createDate;
	}

	public Date getModifiedDate() {
		return modifiedDate;
	}

	public void setModifiedDate(Date modifiedDate) {
		this.modifiedDate = modifiedDate;
	}

	public String getChallanStatus() {
		return challanStatus;
	}

	public void setChallanStatus(String challanStatus) {
		this.challanStatus = challanStatus;
	}

	public String getIsNewPaymentStructure() {
		return isNewPaymentStructure;
	}

	public void setIsNewPaymentStructure(String isNewPaymentStructure) {
		this.isNewPaymentStructure = isNewPaymentStructure;
	}

	public String getIsTcApplicable() {
		return isTcApplicable;
	}

	public void setIsTcApplicable(String isTcApplicable) {
		this.isTcApplicable = isTcApplicable;
	}

	public String getIsAmcApplicable() {
		return isAmcApplicable;
	}

	public void setIsAmcApplicable(String isAmcApplicable) {
		this.isAmcApplicable = isAmcApplicable;
	}

	public String getPanNumber() {
		return panNumber;
	}

	public void setPanNumber(String panNumber) {
		this.panNumber = panNumber;
	}

	public String getIsTdsApplicable() {
		return isTdsApplicable;
	}

	public void setIsTdsApplicable(String isTdsApplicable) {
		this.isTdsApplicable = isTdsApplicable;
	}

	@Override
	public String toString() {
		return "LedgerMaster [ledgerId=" + ledgerId + ", organizationId=" + organizationId + ", contractNumber="
				+ contractNumber + ", contractAmount=" + contractAmount + ", transactionType=" + transactionType
				+ ", transactionCharge=" + transactionCharge + ", transactionChargeWithoutTax="
				+ transactionChargeWithoutTax + ", transactionChargeCGST=" + transactionChargeCGST
				+ ", transactionChargeSGST=" + transactionChargeSGST + ", transactionChargeIGST="
				+ transactionChargeIGST + ", transactionChargeCESS=" + transactionChargeCESS
				+ ", transactionPercentageCharge=" + transactionPercentageCharge + ", transactionPercentageCGST="
				+ transactionPercentageCGST + ", transactionPercentageSGST=" + transactionPercentageSGST
				+ ", transactionPercentageIGST=" + transactionPercentageIGST + ", transactionPercentageCESS="
				+ transactionPercentageCESS + ", challanNumber=" + challanNumber + ", sellerData=" + sellerData
				+ ", createDate=" + createDate + ", modifiedDate=" + modifiedDate + ", challanStatus=" + challanStatus
				+ ", isNewPaymentStructure=" + isNewPaymentStructure + ", isTcApplicable=" + isTcApplicable
				+ ", isAmcApplicable=" + isAmcApplicable + ", panNumber=" + panNumber + ", isTdsApplicable="
				+ isTdsApplicable + "]";
	}

}