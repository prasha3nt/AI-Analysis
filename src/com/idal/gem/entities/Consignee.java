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
import java.util.ArrayList;
import java.util.List;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class Consignee implements Serializable {

	private static final long serialVersionUID = -7935544556254313745L;
	private String arx_user_id;
	private String post_id; // Consignee Id
	private ConsigneeAddress shipping_address;
	private String orderNumber;
	private List<OrderItem> order_items = new ArrayList<OrderItem>();
	private List<Shipment> shipments;
	private Shipment parentShipment;
	private String gstin;
	/* START changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */
	private String organizationName;
	private String departmentName;
	/* END changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */

	public String getPost_id() {
		return post_id;
	}

	public void setPost_id(String post_id) {
		this.post_id = post_id;
	}

	public List<Shipment> getShipment() {
		return shipments;
	}

	public void setShipment(List<Shipment> shipments) {
		this.shipments = shipments;
	}

	public ConsigneeAddress getShipping_address() {
		return shipping_address;
	}

	public void setShipping_address(ConsigneeAddress shipping_address) {
		this.shipping_address = shipping_address;
	}

	public void addShipment(Shipment pShipment) {
		this.getShipment().add(pShipment);
	}

	public String getOrderNumber() {
		return orderNumber;
	}

	public void setOrderNumber(String orderNumber) {
		this.orderNumber = orderNumber;
	}

	public List<OrderItem> getOrder_items() {
		return order_items;
	}

	public void setOrder_items(List<OrderItem> order_items) {
		this.order_items = order_items;
	}

	public String getArx_user_id() {
		return arx_user_id;
	}

	public void setArx_user_id(String arx_user_id) {
		this.arx_user_id = arx_user_id;
	}

	public Shipment getParentShipment() {
		return parentShipment;
	}

	public void setParentShipment(Shipment parentShipment) {
		this.parentShipment = parentShipment;
	}

	public String getGstin() {
		return gstin;
	}

	public void setGstin(String gstin) {
		this.gstin = gstin;
	}

	/* START changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */
	public String getOrganizationName() {
		return organizationName;
	}

	public void setOrganizationName(String organizationName) {
		this.organizationName = organizationName;
	}

	public String getDepartmentName() {
		return departmentName;
	}

	public void setDepartmentName(String departmentName) {
		this.departmentName = departmentName;
	}
	/* END changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */

	@Override
	public String toString() {
		return "Consignee [arx_user_id=" + arx_user_id + ", post_id=" + post_id + ", shipping_address="
				+ shipping_address + ", orderNumber=" + orderNumber + ", order_items=" + order_items + ", shipments="
				+ shipments + ", parentShipment=" + parentShipment + ", gstin=" + gstin + ", organizationName="
				+ organizationName + ", departmentName=" + departmentName + "]";
	}
	
}
