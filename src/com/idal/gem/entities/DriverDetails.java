package com.idal.gem.entities;

import java.io.Serializable;
import java.math.BigDecimal;

public class DriverDetails implements Serializable{

	private static final long serialVersionUID = 1627124442056475252L;
	//TODO saccode make as string or integer
	private BigDecimal driverFeeTotal;
	private BigDecimal driverFeeTaxableAmount;
	private double driverFeeTaxRate;
	private BigDecimal driverFeeCGST;
	private BigDecimal driverFeeSGST;
	private BigDecimal driverFeeIGST;
	private BigDecimal driverFeeGST;
	private String driverFeeSACCode;
	private double driverFeeRoundinOff;
	
	public double getDriverFeeRoundinOff() {
		return driverFeeRoundinOff;
	}
	public void setDriverFeeRoundinOff(double driverFeeRoundinOff) {
		this.driverFeeRoundinOff = driverFeeRoundinOff;
	}
	public BigDecimal getDriverFeeTotal() {
		return driverFeeTotal;
	}
	public void setDriverFeeTotal(BigDecimal driverFeeTotal) {
		this.driverFeeTotal = driverFeeTotal;
	}
	public BigDecimal getDriverFeeTaxableAmount() {
		return driverFeeTaxableAmount;
	}
	public void setDriverFeeTaxableAmount(BigDecimal driverFeeTaxableAmount) {
		this.driverFeeTaxableAmount = driverFeeTaxableAmount;
	}
	public double getDriverFeeTaxRate() {
		return driverFeeTaxRate;
	}
	public void setDriverFeeTaxRate(double driverFeeTaxRate) {
		this.driverFeeTaxRate = driverFeeTaxRate;
	}
	public BigDecimal getDriverFeeCGST() {
		return driverFeeCGST;
	}
	public void setDriverFeeCGST(BigDecimal driverFeeCGST) {
		this.driverFeeCGST = driverFeeCGST;
	}
	public BigDecimal getDriverFeeSGST() {
		return driverFeeSGST;
	}
	public void setDriverFeeSGST(BigDecimal driverFeeSGST) {
		this.driverFeeSGST = driverFeeSGST;
	}
	public BigDecimal getDriverFeeIGST() {
		return driverFeeIGST;
	}
	public void setDriverFeeIGST(BigDecimal driverFeeIGST) {
		this.driverFeeIGST = driverFeeIGST;
	}
	public BigDecimal getDriverFeeGST() {
		return driverFeeGST;
	}
	public void setDriverFeeGST(BigDecimal driverFeeGST) {
		this.driverFeeGST = driverFeeGST;
	}
	public String getDriverFeeSACCode() {
		return driverFeeSACCode;
	}
	public void setDriverFeeSACCode(String driverFeeSACCode) {
		this.driverFeeSACCode = driverFeeSACCode;
	}

	@Override
	public String toString() {
		return "DriverDetails [driverFeeTotal=" + driverFeeTotal + ", driverFeeTaxableAmount=" + driverFeeTaxableAmount
				+ ", driverFeeTaxRate=" + driverFeeTaxRate + ", driverFeeCGST=" + driverFeeCGST + ", driverFeeSGST="
				+ driverFeeSGST + ", driverFeeIGST=" + driverFeeIGST + ", driverFeeGST=" + driverFeeGST
				+ ", driverFeeSACCode=" + driverFeeSACCode + ", driverFeeRoundinOff=" + driverFeeRoundinOff + "]";
	}
}
