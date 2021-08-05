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

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class Frequency implements Serializable {

	private static final long serialVersionUID = 7109890115287384805L;
	private Duration logging;
	private Duration aggregate;
	private Duration billing;

	public Duration getLogging() {
		return logging;
	}

	public void setLogging(Duration logging) {
		this.logging = logging;
	}

	public Duration getAggregate() {
		return aggregate;
	}

	public void setAggregate(Duration aggregate) {
		this.aggregate = aggregate;
	}

	public Duration getBilling() {
		return billing;
	}

	public void setBilling(Duration billing) {
		this.billing = billing;
	}

	@Override
	public String toString() {
		return "Frequency [logging=" + logging + ", aggregate=" + aggregate + ", billing=" + billing + "]";
	}
}
