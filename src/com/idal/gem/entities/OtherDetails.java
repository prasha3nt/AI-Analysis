package com.idal.gem.entities;

import com.google.gson.annotations.SerializedName;

/**
 * Added as part of changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice
 * @author Intellect
 *
 */
public class OtherDetails {

	@SerializedName("gst_invoice_owner")
	private String gstInvoiceOwner;

	public String getGstInvoiceOwner() {
		return gstInvoiceOwner;
	}

	public void setGstInvoiceOwner(String gstInvoiceOwner) {
		this.gstInvoiceOwner = gstInvoiceOwner;
	}

	@Override
	public String toString() {
		return "OtherDetails [gstInvoiceOwner=" + gstInvoiceOwner + "]";
	}
}
