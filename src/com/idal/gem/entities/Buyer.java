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

import com.google.gson.annotations.SerializedName;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class Buyer implements Serializable {

	private static final long serialVersionUID = -907495569735300514L;
	private String arx_user_id;
	private String post_id;
	private String name;
	private String nickName;
	private String mobile;
	private String status;
	private String zip;
	private String email;
	private String landline;
	private String country;
	private String state;
	private String address;
	private String landmark;
	private String city;
	private String organizationName;
	private String departmentName;
	private String buyerMinistry;
	private String buyerOfficeZone;
	private String gstin;
	private String bankAccountNo;
	private String IFSCCode;
	private String bankName;
	private String buyerParentId;
	private String buyerDesignation = "";
	@SerializedName("contract")
	private Contract contract;
	@SerializedName("buyer_rating")
	private BuyerRating buyerRating;
	private String isCpse;

	
	public String getDepartmentName() {
		return departmentName;
	}

	public void setDepartmentName(String departmentName) {
		this.departmentName = departmentName;
	}

	public String getGstin() {
		return gstin;
	}

	public void setGstin(String gstin) {
		this.gstin = gstin;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getNickName() {
		return nickName;
	}

	public void setNickName(String nickName) {
		this.nickName = nickName;
	}

	public String getMobile() {
		return mobile;
	}

	public void setMobile(String mobile) {
		this.mobile = mobile;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public String getZip() {
		return zip;
	}

	public void setZip(String zip) {
		this.zip = zip;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getLandline() {
		return landline;
	}

	public void setLandline(String landline) {
		this.landline = landline;
	}

	public String getCountry() {
		return country;
	}

	public void setCountry(String country) {
		this.country = country;
	}

	public String getState() {
		return state;
	}

	public void setState(String state) {
		this.state = state;
	}

	public String getAddress() {
		return address;
	}

	public void setAddress(String address) {
		this.address = address;
	}

	public String getLandmark() {
		return landmark;
	}

	public void setLandmark(String landmark) {
		this.landmark = landmark;
	}

	public String getCity() {
		return city;
	}

	public void setCity(String city) {
		this.city = city;
	}

	public String getOrganizationName() {
		return organizationName;
	}

	public void setOrganizationName(String organizationName) {
		this.organizationName = organizationName;
	}

	public String getBankAccountNo() {
		return bankAccountNo;
	}

	public void setBankAccountNo(String bankAccountNo) {
		this.bankAccountNo = bankAccountNo;
	}

	public String getIFSCCode() {
		return IFSCCode;
	}

	public void setIFSCCode(String iFSCCode) {
		IFSCCode = iFSCCode;
	}

	public String getBankName() {
		return bankName;
	}

	public void setBankName(String bankName) {
		this.bankName = bankName;
	}

	public String getArxUserId() {
		return arx_user_id;
	}

	public void setArxUserId(String arx_user_id) {
		this.arx_user_id = arx_user_id;
	}

	public String getPostId() {
		return post_id;
	}

	public void setPostId(String post_id) {
		this.post_id = post_id;
	}

	public String getBuyerParentId() {
		return buyerParentId;
	}

	public void setBuyerParentId(String buyerParentId) {
		this.buyerParentId = buyerParentId;
	}

	public String getBuyerMinistry() {
		return buyerMinistry;
	}

	public void setBuyerMinistry(String buyerMinistry) {
		this.buyerMinistry = buyerMinistry;
	}

	public String getBuyerOfficeZone() {
		return buyerOfficeZone;
	}

	public void setBuyerOfficeZone(String buyerOfficeZone) {
		this.buyerOfficeZone = buyerOfficeZone;
	}

	public BuyerRating getBuyerRating() {
		return buyerRating;
	}

	public void setBuyerRating(BuyerRating buyerRating) {
		this.buyerRating = buyerRating;
	}

	public Contract getContract() {
		return contract;
	}

	public void setContract(Contract contract) {
		this.contract = contract;
	}

	@Override
	public String toString() {
		return "Buyer [arx_user_id=" + arx_user_id + ", post_id=" + post_id + ", name=" + name + ", nickName="
				+ nickName + ", mobile=" + mobile + ", status=" + status + ", zip=" + zip + ", email=" + email
				+ ", landline=" + landline + ", country=" + country + ", state=" + state + ", address=" + address
				+ ", landmark=" + landmark + ", city=" + city + ", organizationName=" + organizationName
				+ ", departmentName=" + departmentName + ", buyerMinistry=" + buyerMinistry + ", buyerOfficeZone="
				+ buyerOfficeZone + ", gstin=" + gstin + ", bankAccountNo=" + bankAccountNo + ", IFSCCode=" + IFSCCode
				+ ", bankName=" + bankName + ", buyerParentId=" + buyerParentId + ", buyerDesignation="
				+ buyerDesignation + ", contract=" + contract + ", buyerRating=" + buyerRating + ", isCpse=" + isCpse
				+ "]";
	}

	public String getBuyerDesignation() {
		return buyerDesignation;
	}

	public void setBuyerDesignation(String buyerDesignation) {
		this.buyerDesignation = buyerDesignation;
	}

	public String getIsCpse() {
		return isCpse;
	}

	public void setIsCpse(String isCpse) {
		this.isCpse = isCpse;
	}
}
