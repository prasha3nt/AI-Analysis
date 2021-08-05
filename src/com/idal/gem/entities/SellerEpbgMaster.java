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
public class SellerEpbgMaster {
	private String organizationId;
	private String epbgReferenceNumber;
	private String sellerName;
	private BigDecimal epbgTotalLimit;
	private String epbgStatus;
	private Date epbgInitiatedDate;
	private Date epbgApprovedDate;
	private Date epbgExpiredDate;
	private String isActive;
	private Date createdDate;
	private Date modifiedDate;
	private String makerId;
	private String epgbData;
	private String epbgDocumentPath;
	private String requestData;
	private String responseData;
	private String verificationRequestData;
	private String verificationResponseData;
	private Date verificationRequestDate;
	private String panNumber;

	public String getOrganizationId() {
		return organizationId;
	}

	public void setOrganizationId(String organizationId) {
		this.organizationId = organizationId;
	}

	public String getEpbgReferenceNumber() {
		return epbgReferenceNumber;
	}

	public void setEpbgReferenceNumber(String epbgReferenceNumber) {
		this.epbgReferenceNumber = epbgReferenceNumber;
	}

	public String getSellerName() {
		return sellerName;
	}

	public void setSellerName(String sellerName) {
		this.sellerName = sellerName;
	}

	public BigDecimal getEpbgTotalLimit() {
		return epbgTotalLimit;
	}

	public void setEpbgTotalLimit(BigDecimal epbgTotalLimit) {
		this.epbgTotalLimit = epbgTotalLimit;
	}

	public String getEpbgStatus() {
		return epbgStatus;
	}

	public void setEpbgStatus(String epbgStatus) {
		this.epbgStatus = epbgStatus;
	}

	public Date getEpbgInitiatedDate() {
		return epbgInitiatedDate;
	}

	public void setEpbgInitiatedDate(Date epbgInitiatedDate) {
		this.epbgInitiatedDate = epbgInitiatedDate;
	}

	public Date getEpbgApprovedDate() {
		return epbgApprovedDate;
	}

	public void setEpbgApprovedDate(Date epbgApprovedDate) {
		this.epbgApprovedDate = epbgApprovedDate;
	}

	public Date getEpbgExpiredDate() {
		return epbgExpiredDate;
	}

	public void setEpbgExpiredDate(Date epbgExpiredDate) {
		this.epbgExpiredDate = epbgExpiredDate;
	}

	public String getIsActive() {
		return isActive;
	}

	public void setIsActive(String isActive) {
		this.isActive = isActive;
	}

	public Date getCreatedDate() {
		return createdDate;
	}

	public void setCreatedDate(Date createdDate) {
		this.createdDate = createdDate;
	}

	public Date getModifiedDate() {
		return modifiedDate;
	}

	public void setModifiedDate(Date modifiedDate) {
		this.modifiedDate = modifiedDate;
	}

	public String getMakerId() {
		return makerId;
	}

	public void setMakerId(String makerId) {
		this.makerId = makerId;
	}

	public String getEpgbData() {
		return epgbData;
	}

	public void setEpgbData(String epgbData) {
		this.epgbData = epgbData;
	}

	public String getEpbgDocumentPath() {
		return epbgDocumentPath;
	}

	public void setEpbgDocumentPath(String epbgDocumentPath) {
		this.epbgDocumentPath = epbgDocumentPath;
	}

	public String getRequestData() {
		return requestData;
	}

	public void setRequestData(String requestData) {
		this.requestData = requestData;
	}

	public String getResponseData() {
		return responseData;
	}

	public void setResponseData(String responseData) {
		this.responseData = responseData;
	}

	public String getVerificationRequestData() {
		return verificationRequestData;
	}

	public void setVerificationRequestData(String verificationRequestData) {
		this.verificationRequestData = verificationRequestData;
	}

	public String getVerificationResponseData() {
		return verificationResponseData;
	}

	public void setVerificationResponseData(String verificationResponseData) {
		this.verificationResponseData = verificationResponseData;
	}

	public Date getVerificationRequestDate() {
		return verificationRequestDate;
	}

	public void setVerificationRequestDate(Date verificationRequestDate) {
		this.verificationRequestDate = verificationRequestDate;
	}

	public String getPanNumber() {
		return panNumber;
	}

	public void setPanNumber(String panNumber) {
		this.panNumber = panNumber;
	}

	@Override
	public String toString() {
		return "SellerEpbgMaster [organizationId=" + organizationId + ", epbgReferenceNumber=" + epbgReferenceNumber
				+ ", sellerName=" + sellerName + ", epbgTotalLimit=" + epbgTotalLimit + ", epbgStatus=" + epbgStatus
				+ ", epbgInitiatedDate=" + epbgInitiatedDate + ", epbgApprovedDate=" + epbgApprovedDate
				+ ", epbgExpiredDate=" + epbgExpiredDate + ", isActive=" + isActive + ", createdDate=" + createdDate
				+ ", modifiedDate=" + modifiedDate + ", makerId=" + makerId + ", epgbData=" + epgbData
				+ ", epbgDocumentPath=" + epbgDocumentPath + ", requestData=" + requestData + ", responseData="
				+ responseData + ", verificationRequestData=" + verificationRequestData + ", verificationResponseData="
				+ verificationResponseData + ", verificationRequestDate=" + verificationRequestDate + ", panNumber="
				+ panNumber + "]";
	}

}
