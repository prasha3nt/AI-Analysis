/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.entities;

import java.io.Serializable;
import java.util.Date;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class Contract implements Serializable {

	private static final long serialVersionUID = -8789840114743278471L;
	private String number;
	private String created_at;
	private Date start_date;
	private Date end_date;
	private String encodedNumber;

	public String getNumber() {
		return number;
	}

	public void setNumber(String number) {
		this.number = number;
	}

	public String getCreated_at() {
		return created_at;
	}

	public void setCreated_at(String created_at) {
		this.created_at = created_at;
	}

	public Date getStart_date() {
		return start_date;
	}

	public void setStart_date(Date start_date) {
		this.start_date = start_date;
	}

	public Date getEnd_date() {
		return end_date;
	}

	public void setEnd_date(Date end_date) {
		this.end_date = end_date;
	}

	public String getEncodedNumber() {
		return encodedNumber;
	}

	public void setEncodedNumber(String encodedNumber) {
		this.encodedNumber = encodedNumber;
	}

	@Override
	public String toString() {
		return "Contract [number=" + number + ", created_at=" + created_at + ", start_date=" + start_date
				+ ", end_date=" + end_date + ", encodedNumber=" + encodedNumber + "]";
	}
	
}
