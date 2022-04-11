package com.idal.gem.entities;

import java.io.Serializable;

import com.google.gson.annotations.SerializedName;

public class Percent implements Serializable {
	
	private static final long serialVersionUID = 6949492893206209542L;

	@SerializedName("gst_percent")
	private String taxRate;
	
	@SerializedName("gst_cess_1")
	private String cessRate;
	
	@SerializedName("gst_cess_2")
	private String cessInQuantum;
	
	public String getTaxRate() {
		return taxRate;
	}
	public void setTaxRate(String taxRate) {
		this.taxRate = taxRate;
	}
	public String getCessRate() {
		return cessRate;
	}
	public void setCessRate(String cessRate) {
		this.cessRate = cessRate;
	}
	public String getCessInQuantum() {
		return cessInQuantum;
	}
	public void setCessInQuantum(String cessInQuantum) {
		this.cessInQuantum = cessInQuantum;
	}
	
	@Override
	public String toString() {
		return "Percent [taxRate=" + taxRate + ", cessRate=" + cessRate + ", cessInQuantum=" + cessInQuantum + "]";
	}
	
}
