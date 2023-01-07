package com.idal.gem.entities;

import java.io.Serializable;
import java.math.BigDecimal;

public class UberDetails implements Serializable{
	
	
	private static final long serialVersionUID = 5630509605619317044L;
	
	private BigDecimal uberServiceFeeTotal;
	private BigDecimal uberServiceTaxableAmount;
	private BigDecimal uberServiceFeeGST;
	private BigDecimal uberDiscount;
	private BigDecimal uberOtherAdjustments;
	private BigDecimal uberServiceFeeTaxRate;
	private BigDecimal uberServiceFeeCGST;
	private BigDecimal uberServiceFeeSGST;
	private BigDecimal uberServiceFeeIGST;
	private BigDecimal uberServiceFeeSACCode;
	private BigDecimal uberServiceFeeRoundingOff;
	private BigDecimal uberServiceFeeTaxableAmount;
	
	public BigDecimal getUberServiceFeeTaxableAmount() {
		return uberServiceFeeTaxableAmount;
	}
	public void setUberServiceFeeTaxableAmount(BigDecimal uberServiceFeeTaxableAmount) {
		this.uberServiceFeeTaxableAmount = uberServiceFeeTaxableAmount;
	}
	public BigDecimal getUberServiceFeeRoundingOff() {
		return uberServiceFeeRoundingOff;
	}
	public void setUberServiceFeeRoundingOff(BigDecimal uberServiceFeeRoundingOff) {
		this.uberServiceFeeRoundingOff = uberServiceFeeRoundingOff;
	}
	public BigDecimal getUberServiceFeeTotal() {
		return uberServiceFeeTotal;
	}
	public void setUberServiceFeeTotal(BigDecimal uberServiceFeeTotal) {
		this.uberServiceFeeTotal = uberServiceFeeTotal;
	}
	public BigDecimal getUberServiceTaxableAmount() {
		return uberServiceTaxableAmount;
	}
	public void setUberServiceTaxableAmount(BigDecimal uberServiceTaxableAmount) {
		this.uberServiceTaxableAmount = uberServiceTaxableAmount;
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
	public BigDecimal getUberServiceFeeTaxRate() {
		return uberServiceFeeTaxRate;
	}
	public void setUberServiceFeeTaxRate(BigDecimal uberServiceFeeTaxRate) {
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
	public BigDecimal getUberServiceFeeSACCode() {
		return uberServiceFeeSACCode;
	}
	public void setUberServiceFeeSACCode(BigDecimal uberServiceFeeSACCode) {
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
		return "UberDetails [uberServiceFeeTotal=" + uberServiceFeeTotal + ", uberServiceTaxableAmount=" + uberServiceTaxableAmount + ", uberDiscount=" + uberDiscount + ", uberOtherAdjustments=" + uberOtherAdjustments 
				+ ", uberServiceFeeTaxRate=" + uberServiceFeeTaxRate + ", uberServiceFeeCGST=" + uberServiceFeeCGST + ", uberServiceSGST=" + uberServiceFeeSGST + ", uberServiceIGST=" + uberServiceFeeIGST +
				", uberServiceFeeSACCode=" + uberServiceFeeSACCode + ", uberServiceFeeGST=" + uberServiceFeeGST + ", uberServiceFeeRoundingOff=" + uberServiceFeeRoundingOff + ", uberServiceFeeTaxableAmount=" + uberServiceFeeTaxableAmount +"]";
	}
	
}
