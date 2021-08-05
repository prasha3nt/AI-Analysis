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
public class WorkflowConfig {
	private int WFID;
	private String StageCaption;
	private String StatusCaption;
	private String WFStage = "";
	private String WFStatus = "";
	private String Project;
	private String Expression;
	private String TrueStage;
	private String TrueStatus;
	private String FalseStage;
	private String FalseStatus;
	private String ruleType = "EXPRESSION";
	// private String entryBean;
	// private String exitBean;
	private WorkflowEvent[] entryBean;
	private WorkflowEvent[] exitBean;

	public int getWFID() {
		return WFID;
	}

	public void setWFID(int WFID) {
		this.WFID = WFID;
	}

	public String getStageCaption() {
		return StageCaption;
	}

	public void setStageCaption(String StageCaption) {
		this.StageCaption = StageCaption;
	}

	public String getStatusCaption() {
		return StatusCaption;
	}

	public void setStatusCaption(String StatusCaption) {
		this.StatusCaption = StatusCaption;
	}

	public String getWFStage() {
		return WFStage;
	}

	public void setWFStage(String WFStage) {
		this.WFStage = WFStage;
	}

	public String getWFStatus() {
		return WFStatus;
	}

	public void setWFStatus(String WFStatus) {
		this.WFStatus = WFStatus;
	}

	public String getProject() {
		return Project;
	}

	public void setProject(String Project) {
		this.Project = Project;
	}

	public String getExpression() {
		return Expression;
	}

	public void setExpression(String Expression) {
		this.Expression = Expression;
	}

	public String getTrueStage() {
		return TrueStage;
	}

	public void setTrueStage(String TrueStage) {
		this.TrueStage = TrueStage;
	}

	public String getTrueStatus() {
		return TrueStatus;
	}

	public void setTrueStatus(String TrueStatus) {
		this.TrueStatus = TrueStatus;
	}

	public String getFalseStage() {
		return FalseStage;
	}

	public void setFalseStage(String FalseStage) {
		this.FalseStage = FalseStage;
	}

	public String getFalseStatus() {
		return FalseStatus;
	}

	public void setFalseStatus(String FalseStatus) {
		this.FalseStatus = FalseStatus;
	}

	public WorkflowPK getWorkflowPK() {
		WorkflowPK lWorkflowPK = new WorkflowPK(this.getProject(), this.getWFStage(), this.getWFStatus());
		return lWorkflowPK;
	}

	public String getRuleType() {
		return ruleType;
	}

	public void setRuleType(String ruleType) {
		this.ruleType = ruleType;
	}

	public WorkflowEvent[] getEntryBean() {
		return entryBean;
	}

	public void setEntryBean(WorkflowEvent[] entryBean) {
		this.entryBean = entryBean;
	}

	public WorkflowEvent[] getExitBean() {
		return exitBean;
	}

	public void setExitBean(WorkflowEvent[] exitBean) {
		this.exitBean = exitBean;
	}

}
