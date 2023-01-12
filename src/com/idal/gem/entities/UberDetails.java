package com.idal.gem.entities;

import java.io.Serializable;
import java.math.BigDecimal;

public class UberDetails implements Serializable{
	
	
	private static final long serialVersionUID = 5630509605619317044L;
	//TODO saccode make as string or integer
	private BigDecimal uberServiceFeeTotal;
	private BigDecimal uberServiceFeeGST;
	private BigDecimal uberDiscount;
	private BigDecimal uberOtherAdjustments;
	private double uberServiceFeeTaxRate;
	private BigDecimal uberServiceFeeCGST;
	private BigDecimal uberServiceFeeSGST;
	private BigDecimal uberServiceFeeIGST;
	private String uberServiceFeeSACCode;
	private double uberServiceFeeRoundingOff;
	private BigDecimal uberServiceFeeTaxableAmount;
	
	public BigDecimal getUberServiceFeeTaxableAmount() {
		return uberServiceFeeTaxableAmount;
	}
	public void setUberServiceFeeTaxableAmount(BigDecimal uberServiceFeeTaxableAmount) {
		this.uberServiceFeeTaxableAmount = uberServiceFeeTaxableAmount;
	}
	public double getUberServiceFeeRoundingOff() {
		return uberServiceFeeRoundingOff;
	}
	public void setUberServiceFeeRoundingOff(double uberServiceFeeRoundingOff) {
		this.uberServiceFeeRoundingOff = uberServiceFeeRoundingOff;
	}
	public BigDecimal getUberServiceFeeTotal() {
		return uberServiceFeeTotal;
	}
	public void setUberServiceFeeTotal(BigDecimal uberServiceFeeTotal) {
		this.uberServiceFeeTotal = uberServiceFeeTotal;
	}
	public BigDecimal getUberDiscount() {
		return uberDiscount;
	}
	public void setUberDiscount(BigDecimal uberDiscount) {
		this.uberDiscount = uberDiscount;
	}
	public BigDecimal getUberOtherAdjustments() {
		return uberOtherAdjustments;
	}
	public void setUberOtherAdjustments(BigDecimal uberOtherAdjustments) {
		this.uberOtherAdjustments = uberOtherAdjustments;
	}
	public double getUberServiceFeeTaxRate() {
		return uberServiceFeeTaxRate;
	}
	public void setUberServiceFeeTaxRate(double uberServiceFeeTaxRate) {
		this.uberServiceFeeTaxRate = uberServiceFeeTaxRate;
	}
	public BigDecimal getUberServiceFeeCGST() {
		return uberServiceFeeCGST;
	}
	public void setUberServiceFeeCGST(BigDecimal uberServiceFeeCGST) {
		this.uberServiceFeeCGST = uberServiceFeeCGST;
	}
	public BigDecimal getUberServiceSGST() {
		return uberServiceFeeSGST;
	}
	public void setUberServiceSGST(BigDecimal uberServiceSGST) {
		this.uberServiceFeeSGST = uberServiceSGST;
	}
	public BigDecimal getUberServiceIGST() {
		return uberServiceFeeIGST;
	}
	public void setUberServiceIGST(BigDecimal uberServiceIGST) {
		this.uberServiceFeeIGST = uberServiceIGST;
	}
	public String getUberServiceFeeSACCode() {
		return uberServiceFeeSACCode;
	}
	public void setUberServiceFeeSACCode(String uberServiceFeeSACCode) {
		this.uberServiceFeeSACCode = uberServiceFeeSACCode;
	}
	public BigDecimal getUberServiceFeeGST() {
		return uberServiceFeeGST;
	}
	public void setUberServiceFeeGST(BigDecimal uberServiceFeeGST) {
		this.uberServiceFeeGST = uberServiceFeeGST;
	}
	
	@Override
	public String toString() {
		return "UberDetails [uberServiceFeeTotal=" + uberServiceFeeTotal + ", uberDiscount=" + uberDiscount
				+ ", uberOtherAdjustments=" + uberOtherAdjustments + ", uberServiceFeeTaxRate=" + uberServiceFeeTaxRate
				+ ", uberServiceFeeCGST=" + uberServiceFeeCGST + ", uberServiceSGST=" + uberServiceFeeSGST
				+ ", uberServiceIGST=" + uberServiceFeeIGST + ", uberServiceFeeSACCode=" + uberServiceFeeSACCode
				+ ", uberServiceFeeGST=" + uberServiceFeeGST + ", uberServiceFeeRoundingOff="
				+ uberServiceFeeRoundingOff + ", uberServiceFeeTaxableAmount=" + uberServiceFeeTaxableAmount + "]";
	}
	
}
