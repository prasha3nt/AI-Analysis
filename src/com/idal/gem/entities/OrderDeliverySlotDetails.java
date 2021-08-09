package com.idal.gem.entities;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

import com.google.gson.annotations.SerializedName;

public class OrderDeliverySlotDetails implements Serializable {
	private static final long serialVersionUID = 5536684729296365474L;
	private String id;
	private String contractNumber;
	private String orderItemId;
	private String consigneeArxId;
	private String consigneePostId;

	@SerializedName("slot_id")
	private String slotId;

	@SerializedName("qty")
	private BigDecimal quantity;

	@SerializedName("min_delivery_date")
	private Date minDeliveryDate;

	@SerializedName("max_delivery_date")
	private Date maxDeliveryDate;

	private String isActive;
	private BigDecimal pendingQty;
	private Boolean displaySlot;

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

	public String getOrderItemId() {
		return orderItemId;
	}

	public void setOrderItemId(String orderItemId) {
		this.orderItemId = orderItemId;
	}

	public String getConsigneeArxId() {
		return consigneeArxId;
	}

	public void setConsigneeArxId(String consigneeArxId) {
		this.consigneeArxId = consigneeArxId;
	}

	public String getConsigneePostId() {
		return consigneePostId;
	}

	public void setConsigneePostId(String consigneePostId) {
		this.consigneePostId = consigneePostId;
	}

	public String getSlotId() {
		return slotId;
	}

	public void setSlotId(String slotId) {
		this.slotId = slotId;
	}

	public BigDecimal getQuantity() {
		return quantity;
	}

	public void setQuantity(BigDecimal quantity) {
		this.quantity = quantity;
	}

	public Date getMinDeliveryDate() {
		return minDeliveryDate;
	}

	public void setMinDeliveryDate(Date minDeliveryDate) {
		this.minDeliveryDate = minDeliveryDate;
	}

	public Date getMaxDeliveryDate() {
		return maxDeliveryDate;
	}

	public void setMaxDeliveryDate(Date maxDeliveryDate) {
		this.maxDeliveryDate = maxDeliveryDate;
	}

	public String getIsActive() {
		return isActive;
	}

	public void setIsActive(String isActive) {
		this.isActive = isActive;
	}

	public BigDecimal getPendingQty() {
		return pendingQty;
	}

	public void setPendingQty(BigDecimal pendingQty) {
		this.pendingQty = pendingQty;
	}
	
	public Boolean getDisplaySlot() {
		return displaySlot;
	}

	public void setDisplaySlot(Boolean displaySlot) {
		this.displaySlot = displaySlot;
	}

	@Override
	public String toString() {
		return "OrderDeliverySlotDetails [id=" + id + ", contractNumber=" + contractNumber + ", orderItemId="
				+ orderItemId + ", consigneeArxId=" + consigneeArxId + ", consigneePostId=" + consigneePostId
				+ ", slotId=" + slotId + ", quantity=" + quantity + ", minDeliveryDate=" + minDeliveryDate
				+ ", maxDeliveryDate=" + maxDeliveryDate + ", isActive=" + isActive + ", pendingQty=" + pendingQty
				+ ", displaySlot=" + displaySlot + "]";
	}

}
