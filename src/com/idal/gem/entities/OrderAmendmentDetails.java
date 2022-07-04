/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.entities;

import java.util.Date;

import com.google.gson.annotations.SerializedName;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class OrderAmendmentDetails {

	private String id;
	@SerializedName("contract_number")
	private String contractNumber;
	@SerializedName("amendment_initiated_date")
	private Date amendmentInitiatedDate;
	@SerializedName("amendment_initiated_by")
	private String amendmentInitiatedBy;
	@SerializedName("amendment_type")
	private String amendmentType;
	@SerializedName("amendment_letter_url")
	private String amendmentLetterUrl;
	@SerializedName("mkp_reference_id")
	private String mkpReferenceId;
	@SerializedName("amendment_number")
	private String amendmentNumber;
	@SerializedName("additional_details")
	private String additionalDetails;
	private String sellerAccepted;
	@SerializedName("seller_request")
	private String sellerRequest;
	@SerializedName("seller_response")
	private String sellerResponse;
	@SerializedName("buyer_request")
	private String buyerRequest;
	@SerializedName("buyer_response")
	private String buyerResponse;
	private String amendmentStatus;
	private String rejectedReason;
	private boolean isAmendmentAcceptedByBuyer;
	//GEMFMT-1901 start
	private String serviceName;
	private String amendmentRequestDate;
	private String newStartDate;
	private String newEndDate;
	private String quantity;
	private String amendmentAmount;

	public String getNewStartDate() {
		return newStartDate;
	}

	public void setNewStartDate(String newStartDate) {
		this.newStartDate = newStartDate;
	}

	public String getNewEndDate() {
		return newEndDate;
	}

	public void setNewEndDate(String newEndDate) {
		this.newEndDate = newEndDate;
	}

	public String getQuantity() {
		return quantity;
	}

	public void setQuantity(String quantity) {
		this.quantity = quantity;
	}

	public String getAmendmentAmount() {
		return amendmentAmount;
	}

	public void setAmendmentAmount(String amendmentAmount) {
		this.amendmentAmount = amendmentAmount;
	}

	public String getAmendmentRequestDate() {
		return amendmentRequestDate;
	}

	public void setAmendmentRequestDate(String amendmentRequestDate) {
		this.amendmentRequestDate = amendmentRequestDate;
	}

	public String getServiceName() {
		return serviceName;
	}

	public void setServiceName(String serviceName) {
		this.serviceName = serviceName;
	}
	//GEMFMT-1901 ends

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getContractNumber() {
		return contractNumber;
	}

	public void setContractNumber(String contractNumber) {
		this.contractNumber = contractNumber;
	}

	public Date getAmendmentInitiatedDate() {
		return amendmentInitiatedDate;
	}

	public void setAmendmentInitiatedDate(Date amendmentInitiatedDate) {
		this.amendmentInitiatedDate = amendmentInitiatedDate;
	}

	public String getAmendmentInitiatedBy() {
		return amendmentInitiatedBy;
	}

	public void setAmendmentInitiatedBy(String amendmentInitiatedBy) {
		this.amendmentInitiatedBy = amendmentInitiatedBy;
	}

	public String getAmendmentType() {
		return amendmentType;
	}

	public void setAmendmentType(String amendmentType) {
		this.amendmentType = amendmentType;
	}

	public String getAmendmentLetterUrl() {
		return amendmentLetterUrl;
	}

	public void setAmendmentLetterUrl(String amendmentLetterUrl) {
		this.amendmentLetterUrl = amendmentLetterUrl;
	}

	public String getMkpReferenceId() {
		return mkpReferenceId;
	}

	public void setMkpReferenceId(String mkpReferenceId) {
		this.mkpReferenceId = mkpReferenceId;
	}

	public String getAmendmentNumber() {
		return amendmentNumber;
	}

	public void setAmendmentNumber(String amendmentNumber) {
		this.amendmentNumber = amendmentNumber;
	}

	public String getAdditionalDetails() {
		return additionalDetails;
	}

	public void setAdditionalDetails(String additionalDetails) {
		this.additionalDetails = additionalDetails;
	}

	public String getSellerAccepted() {
		return sellerAccepted;
	}

	public void setSellerAccepted(String sellerAccepted) {
		this.sellerAccepted = sellerAccepted;
	}

	public String getSellerRequest() {
		return sellerRequest;
	}

	public void setSellerRequest(String sellerRequest) {
		this.sellerRequest = sellerRequest;
	}

	public String getSellerResponse() {
		return sellerResponse;
	}

	public void setSellerResponse(String sellerResponse) {
		this.sellerResponse = sellerResponse;
	}

	public String getBuyerRequest() {
		return buyerRequest;
	}

	public void setBuyerRequest(String buyerRequest) {
		this.buyerRequest = buyerRequest;
	}

	public String getBuyerResponse() {
		return buyerResponse;
	}

	public void setBuyerResponse(String buyerResponse) {
		this.buyerResponse = buyerResponse;
	}

	public String getAmendmentStatus() {
		return amendmentStatus;
	}

	public void setAmendmentStatus(String amendmentStatus) {
		this.amendmentStatus = amendmentStatus;
	}

	public String getRejectedReason() {
		return rejectedReason;
	}

	public void setRejectedReason(String rejectedReason) {
		this.rejectedReason = rejectedReason;
	}

	public boolean isAmendmentAcceptedByBuyer() {
		return isAmendmentAcceptedByBuyer;
	}

	public void setAmendmentAcceptedByBuyer(boolean isAmendmentAcceptedByBuyer) {
		this.isAmendmentAcceptedByBuyer = isAmendmentAcceptedByBuyer;
	}

	@Override
	public String toString() {
		return "OrderAmendmentDetails [id=" + id + ", contractNumber=" + contractNumber + ", amendmentInitiatedDate="
				+ amendmentInitiatedDate + ", amendmentInitiatedBy=" + amendmentInitiatedBy + ", amendmentType="
				+ amendmentType + ", amendmentLetterUrl=" + amendmentLetterUrl + ", mkpReferenceId=" + mkpReferenceId
				+ ", amendmentNumber=" + amendmentNumber + ", additionalDetails=" + additionalDetails
				+ ", sellerAccepted=" + sellerAccepted + ", sellerRequest=" + sellerRequest + ", sellerResponse="
				+ sellerResponse + ", buyerRequest=" + buyerRequest + ", buyerResponse=" + buyerResponse
				+ ", amendmentStatus=" + amendmentStatus + ", rejectedReason=" + rejectedReason
				+ ", isAmendmentAcceptedByBuyer=" + isAmendmentAcceptedByBuyer + ", serviceName=" + serviceName
				+ ", amendmentRequestDate=" + amendmentRequestDate + ", newStartDate=" + newStartDate + ", newEndDate=" + newEndDate
				+ ", quantity=" + quantity + ", amendmentAmount=" + amendmentAmount + "]";
	}
}
