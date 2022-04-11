package com.idal.gem.entities;

import java.io.Serializable;

public class TenderGstData implements Serializable {

	
	private Percent percent;

	public Percent getPercent() {
		return percent;
	}

	public void setPercent(Percent percent) {
		this.percent = percent;
	}

	@Override
	public String toString() {
		return "TenderGstData [percent=" + percent + "]";
	}


}
