/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.entities;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class WFEntity extends Entity {
	private static final long serialVersionUID = 5683355848851859460L;
	private String wfStage = "";
	private String wfStatus = "";
	private String wfAction;
	private String comments;
	private String project = "";
	private String stageCaption = "";
	private String statusCaption = "";

	public String getWfStage() {
		return wfStage;
	}

	public void setWfStage(String wfStage) {
		this.wfStage = wfStage;
	}

	public String getWfStatus() {
		return wfStatus;
	}

	public void setWfStatus(String wfStatus) {
		this.wfStatus = wfStatus;
	}

	public String getComments() {
		return comments;
	}

	public void setComments(String comments) {
		this.comments = comments;
	}

	public String getProject() {
		return project;
	}

	public void setProject(String project) {
		this.project = project;
	}

	public String getWfAction() {
		return wfAction;
	}

	public void setWfAction(String wfAction) {
		this.wfAction = wfAction;
	}

	public String getStageCaption() {
		return stageCaption;
	}

	public void setStageCaption(String stageCaption) {
		this.stageCaption = stageCaption;
	}

	public String getStatusCaption() {
		return statusCaption;
	}

	public void setStatusCaption(String statusCaption) {
		this.statusCaption = statusCaption;
	}

	@Override
	public String toString() {
		return "WFEntity [wfStage=" + wfStage + ", wfStatus=" + wfStatus + ", wfAction=" + wfAction + ", comments="
				+ comments + ", project=" + project + ", stageCaption=" + stageCaption + ", statusCaption="
				+ statusCaption + "]";
	}

}
