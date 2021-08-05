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
public class OemSubscriptionDetails extends WFEntity {

	private static final long serialVersionUID = -6880292974728269109L;
	private String oemSubscriptionDetailsId;
	private String arxSellerId;
	private String subscriptionType;
	private String subscriptionCategories;
	private BigDecimal subscriptionAmount;
	private Date subscriptionStartDate;
	private Date subscriptionEndDate;
	private boolean isActive;
	private String paymentId;
	private BigDecimal transactionCharges;

	public String getOemSubscriptionDetailsId() {
		return oemSubscriptionDetailsId;
	}

	public void setOemSubscriptionDetailsId(String oemSubscriptionDetailsId) {
		this.oemSubscriptionDetailsId = oemSubscriptionDetailsId;
	}

	public String getArxSellerId() {
		return arxSellerId;
	}

	public void setArxSellerId(String arxSellerId) {
		this.arxSellerId = arxSellerId;
	}

	public String getSubscriptionType() {
		return subscriptionType;
	}

	public void setSubscriptionType(String subscriptionType) {
		this.subscriptionType = subscriptionType;
	}

	public String getSubscriptionCategories() {
		return subscriptionCategories;
	}

	public void setSubscriptionCategories(String subscriptionCategories) {
		this.subscriptionCategories = subscriptionCategories;
	}

	public BigDecimal getSubscriptionAmount() {
		return subscriptionAmount;
	}

	public void setSubscriptionAmount(BigDecimal subscriptionAmount) {
		this.subscriptionAmount = subscriptionAmount;
	}

	public Date getSubscriptionStartDate() {
		return subscriptionStartDate;
	}

	public void setSubscriptionStartDate(Date subscriptionStartDate) {
		this.subscriptionStartDate = subscriptionStartDate;
	}

	public Date getSubscriptionEndDate() {
		return subscriptionEndDate;
	}

	public void setSubscriptionEndDate(Date subscriptionEndDate) {
		this.subscriptionEndDate = subscriptionEndDate;
	}

	public boolean isActive() {
		return isActive;
	}

	public void setActive(boolean isActive) {
		this.isActive = isActive;
	}

	public String getPaymentId() {
		return paymentId;
	}

	public void setPaymentId(String paymentId) {
		this.paymentId = paymentId;
	}

	public BigDecimal getTransactionCharges() {
		return transactionCharges;
	}

	public void setTransactionCharges(BigDecimal transactionCharges) {
		this.transactionCharges = transactionCharges;
	}

	@Override
	public String toString() {
		return "OemSubscriptionDetails [oemSubscriptionDetailsId=" + oemSubscriptionDetailsId + ", arxSellerId="
				+ arxSellerId + ", subscriptionType=" + subscriptionType + ", subscriptionCategories="
				+ subscriptionCategories + ", subscriptionAmount=" + subscriptionAmount + ", subscriptionStartDate="
				+ subscriptionStartDate + ", subscriptionEndDate=" + subscriptionEndDate + ", isActive=" + isActive
				+ ", paymentId=" + paymentId + ", transactionCharges=" + transactionCharges + "]";
	}

}
