package com.idal.gem.entities;

import org.json.JSONObject;

import com.google.gson.annotations.SerializedName;

public class Payments {
	
	@SerializedName("payment_method")
	private String paymentMethod;
	@SerializedName("payment_gateway")
	private String paymentGateway;
	@SerializedName("createdAt")
	private String created_at;
	@SerializedName("pg_transaction_id")
	private String pgTransactionId;
	private String status;
	private String action;
	@SerializedName("payment_id")
	private String paymentId;
	@SerializedName("payment_authority")
	private JSONObject paymentAuthority;
	private JSONObject amount;
	
	public String getPaymentMethod() {
		return paymentMethod;
	}
	public void setPaymentMethod(String paymentMethod) {
		this.paymentMethod = paymentMethod;
	}
	public String getPaymentGateway() {
		return paymentGateway;
	}
	public void setPaymentGateway(String paymentGateway) {
		this.paymentGateway = paymentGateway;
	}
	public String getCreated_at() {
		return created_at;
	}
	public void setCreated_at(String created_at) {
		this.created_at = created_at;
	}
	public String getPgTransactionId() {
		return pgTransactionId;
	}
	public void setPgTransactionId(String pgTransactionId) {
		this.pgTransactionId = pgTransactionId;
	}
	public String getStatus() {
		return status;
	}
	public void setStatus(String status) {
		this.status = status;
	}
	public String getAction() {
		return action;
	}
	public void setAction(String action) {
		this.action = action;
	}
	public String getPaymentId() {
		return paymentId;
	}
	public void setPaymentId(String paymentId) {
		this.paymentId = paymentId;
	}
	public JSONObject getPaymentAuthority() {
		return paymentAuthority;
	}
	public void setPaymentAuthority(JSONObject paymentAuthority) {
		this.paymentAuthority = paymentAuthority;
	}
	public JSONObject getAmount() {
		return amount;
	}
	public void setAmount(JSONObject amount) {
		this.amount = amount;
	}
	
	@Override
	public String toString() {
		return "Payments [paymentMethod=" + paymentMethod + ", paymentGateway=" + paymentGateway + ", created_at="
				+ created_at + ", pgTransactionId=" + pgTransactionId + ", status=" + status + ", action=" + action
				+ ", paymentId=" + paymentId + ", paymentAuthority=" + paymentAuthority + ", amount=" + amount + "]";
	}

}
