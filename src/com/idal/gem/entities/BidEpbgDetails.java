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
public class BidEpbgDetails {

	private String transactionId;
	private String contractNumber;
	private String bidNumber;
	private BigDecimal orderTotalAmount;
	private BigDecimal epbgPercentageRequired;
	private BigDecimal epbgAmount;
	private String epbgRequestDocumentPath;
	private String epbgTransactionStatus;
	private String epbgTransactionMessage;
	private String sellerDetails;
	private String buyerDetails;
	private Date createdOn;
	private Date last_updated_on;
	private String is_issuer_details_filled;
	
	
	public String getTransactionId() {
		return transactionId;
	}
	public void setTransactionId(String transactionId) {
		this.transactionId = transactionId;
	}
	public String getContractNumber() {
		return contractNumber;
	}
	public void setContractNumber(String contractNumber) {
		this.contractNumber = contractNumber;
	}
	public String getBidNumber() {
		return bidNumber;
	}
	public void setBidNumber(String bidNumber) {
		this.bidNumber = bidNumber;
	}
	public BigDecimal getOrderTotalAmount() {
		return orderTotalAmount;
	}
	public void setOrderTotalAmount(BigDecimal orderTotalAmount) {
		this.orderTotalAmount = orderTotalAmount;
	}
	public BigDecimal getEpbgPercentageRequired() {
		return epbgPercentageRequired;
	}
	public void setEpbgPercentageRequired(BigDecimal epbgPercentageRequired) {
		this.epbgPercentageRequired = epbgPercentageRequired;
	}
	public BigDecimal getEpbgAmount() {
		return epbgAmount;
	}
	public void setEpbgAmount(BigDecimal epbgAmount) {
		this.epbgAmount = epbgAmount;
	}
	public String getEpbgRequestDocumentPath() {
		return epbgRequestDocumentPath;
	}
	public void setEpbgRequestDocumentPath(String epbgRequestDocumentPath) {
		this.epbgRequestDocumentPath = epbgRequestDocumentPath;
	}
	public String getEpbgTransactionStatus() {
		return epbgTransactionStatus;
	}
	public void setEpbgTransactionStatus(String epbgTransactionStatus) {
		this.epbgTransactionStatus = epbgTransactionStatus;
	}
	public String getEpbgTransactionMessage() {
		return epbgTransactionMessage;
	}
	public void setEpbgTransactionMessage(String epbgTransactionMessage) {
		this.epbgTransactionMessage = epbgTransactionMessage;
	}
	public String getSellerDetails() {
		return sellerDetails;
	}
	public void setSellerDetails(String sellerDetails) {
		this.sellerDetails = sellerDetails;
	}
	public String getBuyerDetails() {
		return buyerDetails;
	}
	public void setBuyerDetails(String buyerDetails) {
		this.buyerDetails = buyerDetails;
	}
	public Date getCreatedOn() {
		return createdOn;
	}
	public void setCreatedOn(Date createdOn) {
		this.createdOn = createdOn;
	}
	public Date getLast_updated_on() {
		return last_updated_on;
	}
	public void setLast_updated_on(Date last_updated_on) {
		this.last_updated_on = last_updated_on;
	}
	public String getIs_issuer_details_filled() {
		return is_issuer_details_filled;
	}
	public void setIs_issuer_details_filled(String is_issuer_details_filled) {
		this.is_issuer_details_filled = is_issuer_details_filled;
	}
	@Override
	public String toString() {
		return "BidEpbgDetails [transactionId=" + transactionId + ", contractNumber=" + contractNumber + ", bidNumber="
				+ bidNumber + ", orderTotalAmount=" + orderTotalAmount + ", epbgPercentageRequired="
				+ epbgPercentageRequired + ", epbgAmount=" + epbgAmount + ", epbgRequestDocumentPath="
				+ epbgRequestDocumentPath + ", epbgTransactionStatus=" + epbgTransactionStatus
				+ ", epbgTransactionMessage=" + epbgTransactionMessage + ", sellerDetails=" + sellerDetails
				+ ", buyerDetails=" + buyerDetails + ", createdOn=" + createdOn + ", last_updated_on=" + last_updated_on
				+ ", is_issuer_details_filled=" + is_issuer_details_filled + "]";
	}
	
	
}
