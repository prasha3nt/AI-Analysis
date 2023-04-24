package com.idal.gem.entities;

import java.io.Serializable;
import java.math.BigDecimal;

public class Uber implements Serializable {
	
	//GEMFMT-1787
	private static final long serialVersionUID = -2352645542269666333L;
	private BigDecimal otherAdjustments;
	private BigDecimal driverFeeTotal;
	private BigDecimal taxableAmount;
	private double taxRate;
	private BigDecimal cgst;
	private BigDecimal sgst;
	private BigDecimal igst;
	private BigDecimal gst;
	private String sacCode;
	private double roundingOff;
	
	public BigDecimal getOtherAdjustments() {
		return otherAdjustments;
	}
	public void setOtherAdjustments(BigDecimal otherAdjustments) {
		this.otherAdjustments = otherAdjustments;
	}
	public BigDecimal getDriverFeeTotal() {
		return driverFeeTotal;
	}
	public void setDriverFeeTotal(BigDecimal driverFeeTotal) {
		this.driverFeeTotal = driverFeeTotal;
	}
	public BigDecimal getTaxableAmount() {
		return taxableAmount;
	}
	public void setTaxableAmount(BigDecimal taxableAmount) {
		this.taxableAmount = taxableAmount;
	}
	public double getTaxRate() {
		return taxRate;
	}
	public void setTaxRate(double taxRate) {
		this.taxRate = taxRate;
	}
	
	public String getSacCode() {
		return sacCode;
	}
	public void setSacCode(String sacCode) {
		this.sacCode = sacCode;
	}
	public double getRoundingOff() {
		return roundingOff;
	}
	public void setRoundingOff(double roundingOff) {
		this.roundingOff = roundingOff;
	}
	public BigDecimal getCgst() {
		return cgst;
	}
	public void setCgst(BigDecimal cgst) {
		this.cgst = cgst;
	}
	public BigDecimal getSgst() {
		return sgst;
	}
	public void setSgst(BigDecimal sgst) {
		this.sgst = sgst;
	}
	public BigDecimal getIgst() {
		return igst;
	}
	public void setIgst(BigDecimal igst) {
		this.igst = igst;
	}
	public BigDecimal getGst() {
		return gst;
	}
	public void setGst(BigDecimal gst) {
		this.gst = gst;
	}
	@Override
	public String toString() {
		return "Uber [otherAdjustments=" + otherAdjustments + ", driverFeeTotal=" + driverFeeTotal + ", taxableAmount="
				+ taxableAmount + ", taxRate=" + taxRate + ", cgst=" + cgst + ", sgst=" + sgst + ", igst=" + igst
				+ ", gst=" + gst + ", sacCode=" + sacCode + ", roundingOff=" + roundingOff + "]";
	}
	
	
}
