/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.entities;

import java.util.Objects;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class WorkflowPK {
	private final String project;
	private final String wfStage;
	private final String wfStatus;

	public WorkflowPK(String pProject, String pWfStage, String pWfStatus) {
		this.project = pProject;
		this.wfStage = pWfStage;
		this.wfStatus = pWfStatus;
	}

	public String getProject() {
		return project;
	}

	public String getWfStage() {
		return wfStage;
	}

	public String getWfStatus() {
		return wfStatus;
	}
	
	@Override
	public String toString() {
		return "WorkflowPK [project = "+ project +" wfStage = "+ wfStage +" wfStatus = "+wfStatus+" ]";
	}
	
	

	@Override
	public int hashCode() {
		int hash = 7;
		return hash;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) {
			return true;
		}
		if (obj == null) {
			return false;
		}
		if (getClass() != obj.getClass()) {
			return false;
		}
		final WorkflowPK other = (WorkflowPK) obj;
		if (!Objects.equals(this.wfStage,other.wfStage)) {
			return false;
		}
		if (!Objects.equals(this.wfStatus,other.wfStatus)) {
			return false;
		}
		if (!Objects.equals(this.project, other.project)) {
			return false;
		}
		return true;
	}

}
