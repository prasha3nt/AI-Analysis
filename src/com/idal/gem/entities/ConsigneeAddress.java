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

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class ConsigneeAddress implements Serializable{

	private static final long serialVersionUID = -4178775701240943113L;
	private int id;
	private String name;
	private String email;
	private String nick_name;
	private String address;
	private String area;
	private String city;
	private String state;
	private String zip;
	private String country;
	private String landmark;
	private String landline;
	private String mobile;
	
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	public String getNickName() {
		return nick_name;
	}
	public void setNickName(String nickName) {
		this.nick_name = nickName;
	}
	public String getMobile() {
		return mobile;
	}
	public void setMobile(String mobile) {
		this.mobile = mobile;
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
	public int getId() {
		return id;
	}
	public void setId(int shippingId) {
		this.id = shippingId;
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
	public String getArea() {
		return area;
	}
	public void setArea(String area) {
		this.area = area;
	}
	
	@Override
	public String toString() {
		return "ConsigneeAddress [id=" + id + ", name=" + name + ", email=" + email + ", nick_name=" + nick_name
				+ ", address=" + address + ", area=" + area + ", city=" + city + ", state=" + state + ", zip=" + zip
				+ ", country=" + country + ", landmark=" + landmark + ", landline=" + landline + ", mobile=" + mobile
				+ "]";
	}
	
}
