package com.idal.gem.entities;

import java.io.Serializable;

public class GSTDetails implements Serializable{

	private static final long serialVersionUID = 3971363238340756540L;
	private String contractnumber;
	private Double gst_amount;
	private Amount totalValue;
	public String getContractnumber() {
		return contractnumber;
	}
	public void setContract_number(String contractnumber) {
		this.contractnumber = contractnumber;
	}
	public Double getGst_amount() {
		return gst_amount;
	}
	public void setGst_amount(Double gst_amount) {
		this.gst_amount = gst_amount;
	}
	public Amount getTotalValue() {
		return totalValue;
	}
	public void setTotalValue(Amount totalValue) {
		this.totalValue = totalValue;
	}
	
	
	public GSTDetails(String contractnumber, Double gst_amount, Amount totalValue) {
		super();
		this.contractnumber = contractnumber;
		this.gst_amount = gst_amount;
		this.totalValue = totalValue;
	}
	
	
	
	public GSTDetails() {
		super();
		// TODO Auto-generated constructor stub
	}
	@Override
	public String toString() {
		return "GSTDetails [contractnumber=" + contractnumber + ", gst_amount=" + gst_amount + ", totalValue="
				+ totalValue + "]";
	}
	
	

}
