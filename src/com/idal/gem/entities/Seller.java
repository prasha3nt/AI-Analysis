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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class Seller implements Serializable {

	private static final long serialVersionUID = 3313107302625217763L;
	private String organizationId;
	private String organizationName;
	private String arx_seller_id;
	private String company_id;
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
	private String bankAccountNo;
	private String IFSCCode;
	private String bankName;
	private String gstin;
	private JsonElement billing_address;
	private String orderTransactionEbgEnabled = "No";
	private String isExemptedFromTransactionCharges = "No";
	private boolean isStartupVerified = false;
	private boolean is_msme_verified = false;
	@SerializedName("notification_list")
	private JsonArray secondarySellerDetails = new JsonArray();
	@SerializedName("COMPANY_PAN_NO")
	private String panNumber;
	@SerializedName("is_pan_verified")
	private String isPanVerified;
	private String isCpse;
	private String isgovSeller;
	//GEMMISC-940 start
	private String registered_gstin;
	private String registered_address;
	private JsonElement selected_registered_address;

	//GEMMISC-940 end
	
	public boolean isStartupVerified() {
		return isStartupVerified;
	}

	public String getIsgovSeller() {
		return isgovSeller;
	}

	public void setIsgovSeller(String isgovSeller) {
		this.isgovSeller = isgovSeller;
	}

	public void setStartupVerified(boolean isStartupVerified) {
		this.isStartupVerified = isStartupVerified;
	}

	public boolean isIs_msme_verified() {
		return is_msme_verified;
	}

	public void setIs_msme_verified(boolean is_msme_verified) {
		this.is_msme_verified = is_msme_verified;
	}

	public String getOrganizationId() {
		return organizationId;
	}

	public void setOrganizationId(String organizationId) {
		this.organizationId = organizationId;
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

	public void setIFSCCode(String IFSCCode) {
		this.IFSCCode = IFSCCode;
	}

	public String getGSTIN() {
		return gstin;
	}

	public void setGSTIN(String gstin) {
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

	public String getBankName() {
		return bankName;
	}

	public void setBankName(String bankName) {
		this.bankName = bankName;
	}

	public String getArx_seller_id() {
		return arx_seller_id;
	}

	public void setArx_seller_id(String arx_seller_id) {
		this.arx_seller_id = arx_seller_id;
	}

	public String getCompany_id() {
		return company_id;
	}

	public void setCompany_id(String company_id) {
		this.company_id = company_id;
	}

	public JsonElement getBilling_address() {
		return billing_address;
	}

	public void setBilling_address(JsonElement billing_address) {
		this.billing_address = billing_address;
	}

	public String getOrderTransactionEbgEnabled() {
		return orderTransactionEbgEnabled;
	}

	public void setOrderTransactionEbgEnabled(String orderTransactionEbgEnabled) {
		this.orderTransactionEbgEnabled = orderTransactionEbgEnabled;
	}

	public String getIsExemptedFromTransactionCharges() {
		return isExemptedFromTransactionCharges;
	}

	public void setIsExemptedFromTransactionCharges(String isExemptedFromTransactionCharges) {
		this.isExemptedFromTransactionCharges = isExemptedFromTransactionCharges;
	}

	public JsonArray getSecondarySellerDetails() {
		return secondarySellerDetails;
	}

	public void setSecondarySellerDetails(JsonArray secondarySellerDetails) {
		this.secondarySellerDetails = secondarySellerDetails;
	}

	public String getPanNumber() {
		return panNumber;
	}

	public void setPanNumber(String panNumber) {
		this.panNumber = panNumber;
	}

	public String getIsPanVerified() {
		return isPanVerified;
	}

	public void setIsPanVerified(String isPanVerified) {
		this.isPanVerified = isPanVerified;
	}

	public String getIsCpse() {
		return isCpse;
	}

	public void setIsCpse(String isCpse) {
		this.isCpse = isCpse;
	}

	//GEMMISC-940 start
	public String getRegistered_gstin() {
		return registered_gstin;
	}

	public void setRegistered_gstin(String registered_gstin) {
		this.registered_gstin = registered_gstin;
	}

	public String getRegistered_address() {
		return registered_address;
	}

	public void setRegistered_address(String registered_address) {
		this.registered_address = registered_address;
	}

	public JsonElement getSelected_registered_address() {
		return selected_registered_address;
	}

	public void setSelected_registered_address(JsonElement selected_registered_address) {
		this.selected_registered_address = selected_registered_address;
	}

	@Override
	public String toString() {
		return "Seller [organizationId=" + organizationId + ", organizationName=" + organizationName
				+ ", arx_seller_id=" + arx_seller_id + ", company_id=" + company_id + ", name=" + name + ", nickName="
				+ nickName + ", mobile=" + mobile + ", status=" + status + ", zip=" + zip + ", email=" + email
				+ ", landline=" + landline + ", country=" + country + ", state=" + state + ", address=" + address
				+ ", landmark=" + landmark + ", city=" + city + ", bankAccountNo=" + bankAccountNo + ", IFSCCode="
				+ IFSCCode + ", bankName=" + bankName + ", gstin=" + gstin + ", billing_address=" + billing_address
				+ ", orderTransactionEbgEnabled=" + orderTransactionEbgEnabled + ", isExemptedFromTransactionCharges="
				+ isExemptedFromTransactionCharges + ", isStartupVerified=" + isStartupVerified + ", is_msme_verified="
				+ is_msme_verified + ", secondarySellerDetails=" + secondarySellerDetails + ", panNumber=" + panNumber +" ,isgovSeller=" +isgovSeller
				+ ", isPanVerified=" + isPanVerified + ", isCpse=" + isCpse + ", registered_gstin=" + registered_gstin
				+ ", registered_address=" + registered_address + ", selected_registered_address="
				+ selected_registered_address + "]";
	}

	//GEMMISC-940 end
}
