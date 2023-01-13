package com.idal.gem.entities;

import java.io.Serializable;

public class Uber implements Serializable {
	
	private static final long serialVersionUID = -2352645542269666333L;
	private UberDetails uberDetails;
	private DriverDetails driverDetails;
	public UberDetails getUberDetails() {
		return uberDetails;
	}
	public void setUberDetails(UberDetails uberDetails) {
		this.uberDetails = uberDetails;
	}
	public DriverDetails getDriverDetails() {
		return driverDetails;
	}
	public void setDriverDetails(DriverDetails driverDetails) {
		this.driverDetails = driverDetails;
	}
	
	@Override
	public String toString() {
		return "Uber [uberDetails=" + uberDetails + ", driverDetails=" + driverDetails + "]";
	}
}
