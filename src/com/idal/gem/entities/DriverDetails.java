package com.idal.gem.entities;

import java.io.Serializable;
import java.math.BigDecimal;

public class DriverDetails implements Serializable{

	private static final long serialVersionUID = 1627124442056475252L;
	
	private BigDecimal driverFeeTotal;
	private BigDecimal driverFeeTaxableAmount;
	private BigDecimal driverFeeTaxRate;
	private BigDecimal driverFeeCGST;
	private BigDecimal driverFeeSGST;
	private BigDecimal driverFeeIGST;
	private BigDecimal driverFeeGST;
	private BigDecimal driverFeeSACCode;
	private BigDecimal driverFeeRoundinOff;
	
	public BigDecimal getDriverFeeRoundinOff() {
		return driverFeeRoundinOff;
	}
	public void setDriverFeeRoundinOff(BigDecimal driverFeeRoundinOff) {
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
	public BigDecimal getDriverFeeTaxRate() {
		return driverFeeTaxRate;
	}
	public void setDriverFeeTaxRate(BigDecimal driverFeeTaxRate) {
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
	public BigDecimal getDriverFeeSACCode() {
		return driverFeeSACCode;
	}
	public void setDriverFeeSACCode(BigDecimal driverFeeSACCode) {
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
