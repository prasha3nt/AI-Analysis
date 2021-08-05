/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.entities;

import java.util.Date;

import com.google.gson.annotations.SerializedName;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class StartupRunway extends Entity {
	private static final long serialVersionUID = -8217453839142569858L;
	private String action;
	@SerializedName("arx_seller_id")
	private String arxSellerId;
	private String dippRegistrationNumber;
	private Date dateOfIncorporation;
	private String nameOfStartup;
	private String typeOfEntity;
	private String classOfEntity;
	private boolean isSubsidiary;
	private String productName;
	private String productDescription;
	private String functionalUtility;
	private String productUniqueness;
	private String productDemonstrationUrl;
	private boolean isMakeInIndia;
	private String similarProduct;
	private String existingProduct;
	private String technicalSpecificationDocPath;
	private String productImagePath;
	private String unitValueOfProduct;
	private String sector;
	private String industry;
	private String categories;
	private String firstAlignedMinistry;
	private String secondAlignedMinistry;
	private String thirdAlignedMinistry;
	private String teamStrength;
	private String coreTeamMembers;
	private String nameAndDesignationOfAuthorizedRepresentative;
	private String emailId;
	private String presentStageOfStartup;
	private String intellectualPropertyRights;
	private String awards;
	private String journalPublications;
	private String publicTalks;
	private boolean isFreeTrial;
	private String sellerEmail;
	private String startUpSiteUrl;

	public String getAction() {
		return action;
	}

	public void setAction(String action) {
		this.action = action;
	}

	public String getArxSellerId() {
		return arxSellerId;
	}

	public void setArxSellerId(String arxSellerId) {
		this.arxSellerId = arxSellerId;
	}

	public String getDippRegistrationNumber() {
		return dippRegistrationNumber;
	}

	public void setDippRegistrationNumber(String dippRegistrationNumber) {
		this.dippRegistrationNumber = dippRegistrationNumber;
	}

	public Date getDateOfIncorporation() {
		return dateOfIncorporation;
	}

	public void setDateOfIncorporation(Date dateOfIncorporation) {
		this.dateOfIncorporation = dateOfIncorporation;
	}

	public String getNameOfStartup() {
		return nameOfStartup;
	}

	public void setNameOfStartup(String nameOfStartup) {
		this.nameOfStartup = nameOfStartup;
	}

	public String getTypeOfEntity() {
		return typeOfEntity;
	}

	public void setTypeOfEntity(String typeOfEntity) {
		this.typeOfEntity = typeOfEntity;
	}

	public String getClassOfEntity() {
		return classOfEntity;
	}

	public void setClassOfEntity(String classOfEntity) {
		this.classOfEntity = classOfEntity;
	}

	public boolean isSubsidiary() {
		return isSubsidiary;
	}

	public void setSubsidiary(boolean isSubsidiary) {
		this.isSubsidiary = isSubsidiary;
	}

	public String getProductName() {
		return productName;
	}

	public void setProductName(String productName) {
		this.productName = productName;
	}

	public String getProductDescription() {
		return productDescription;
	}

	public void setProductDescription(String productDescription) {
		this.productDescription = productDescription;
	}

	public String getFunctionalUtility() {
		return functionalUtility;
	}

	public void setFunctionalUtility(String functionalUtility) {
		this.functionalUtility = functionalUtility;
	}

	public String getProductUniqueness() {
		return productUniqueness;
	}

	public void setProductUniqueness(String productUniqueness) {
		this.productUniqueness = productUniqueness;
	}

	public String getProductDemonstrationUrl() {
		return productDemonstrationUrl;
	}

	public void setProductDemonstrationUrl(String productDemonstrationUrl) {
		this.productDemonstrationUrl = productDemonstrationUrl;
	}

	public boolean isMakeInIndia() {
		return isMakeInIndia;
	}

	public void setMakeInIndia(boolean isMakeInIndia) {
		this.isMakeInIndia = isMakeInIndia;
	}

	public String getSimilarProduct() {
		return similarProduct;
	}

	public void setSimilarProduct(String similarProduct) {
		this.similarProduct = similarProduct;
	}

	public String getExistingProduct() {
		return existingProduct;
	}

	public void setExistingProduct(String existingProduct) {
		this.existingProduct = existingProduct;
	}

	public String getTechnicalSpecificationDocPath() {
		return technicalSpecificationDocPath;
	}

	public void setTechnicalSpecificationDocPath(String technicalSpecificationDocPath) {
		this.technicalSpecificationDocPath = technicalSpecificationDocPath;
	}

	public String getProductImagePath() {
		return productImagePath;
	}

	public void setProductImagePath(String productImagePath) {
		this.productImagePath = productImagePath;
	}

	public String getUnitValueOfProduct() {
		return unitValueOfProduct;
	}

	public void setUnitValueOfProduct(String unitValueOfProduct) {
		this.unitValueOfProduct = unitValueOfProduct;
	}

	public String getSector() {
		return sector;
	}

	public void setSector(String sector) {
		this.sector = sector;
	}

	public String getIndustry() {
		return industry;
	}

	public void setIndustry(String industry) {
		this.industry = industry;
	}

	public String getCategories() {
		return categories;
	}

	public void setCategories(String categories) {
		this.categories = categories;
	}

	public String getFirstAlignedMinistry() {
		return firstAlignedMinistry;
	}

	public void setFirstAlignedMinistry(String firstAlignedMinistry) {
		this.firstAlignedMinistry = firstAlignedMinistry;
	}

	public String getSecondAlignedMinistry() {
		return secondAlignedMinistry;
	}

	public void setSecondAlignedMinistry(String secondAlignedMinistry) {
		this.secondAlignedMinistry = secondAlignedMinistry;
	}

	public String getThirdAlignedMinistry() {
		return thirdAlignedMinistry;
	}

	public void setThirdAlignedMinistry(String thirdAlignedMinistry) {
		this.thirdAlignedMinistry = thirdAlignedMinistry;
	}

	public String getTeamStrength() {
		return teamStrength;
	}

	public void setTeamStrength(String teamStrength) {
		this.teamStrength = teamStrength;
	}

	public String getCoreTeamMembers() {
		return coreTeamMembers;
	}

	public void setCoreTeamMembers(String coreTeamMembers) {
		this.coreTeamMembers = coreTeamMembers;
	}

	public String getNameAndDesignationOfAuthorizedRepresentative() {
		return nameAndDesignationOfAuthorizedRepresentative;
	}

	public void setNameAndDesignationOfAuthorizedRepresentative(String nameAndDesignationOfAuthorizedRepresentative) {
		this.nameAndDesignationOfAuthorizedRepresentative = nameAndDesignationOfAuthorizedRepresentative;
	}

	public String getEmailId() {
		return emailId;
	}

	public void setEmailId(String emailId) {
		this.emailId = emailId;
	}

	public String getPresentStageOfStartup() {
		return presentStageOfStartup;
	}

	public void setPresentStageOfStartup(String presentStageOfStartup) {
		this.presentStageOfStartup = presentStageOfStartup;
	}

	public String getIntellectualPropertyRights() {
		return intellectualPropertyRights;
	}

	public void setIntellectualPropertyRights(String intellectualPropertyRights) {
		this.intellectualPropertyRights = intellectualPropertyRights;
	}

	public String getAwards() {
		return awards;
	}

	public void setAwards(String awards) {
		this.awards = awards;
	}

	public String getJournalPublications() {
		return journalPublications;
	}

	public void setJournalPublications(String journalPublications) {
		this.journalPublications = journalPublications;
	}

	public String getPublicTalks() {
		return publicTalks;
	}

	public void setPublicTalks(String publicTalks) {
		this.publicTalks = publicTalks;
	}

	public boolean isFreeTrial() {
		return isFreeTrial;
	}

	public void setFreeTrial(boolean isFreeTrial) {
		this.isFreeTrial = isFreeTrial;
	}

	public String getSellerEmail() {
		return sellerEmail;
	}

	public void setSellerEmail(String sellerEmail) {
		this.sellerEmail = sellerEmail;
	}

	public String getStartUpSiteUrl() {
		return startUpSiteUrl;
	}

	public void setStartUpSiteUrl(String startUpSiteUrl) {
		this.startUpSiteUrl = startUpSiteUrl;
	}

	@Override
	public String toString() {
		return "StartupRunway [action=" + action + ", arxSellerId=" + arxSellerId + ", dippRegistrationNumber="
				+ dippRegistrationNumber + ", dateOfIncorporation=" + dateOfIncorporation + ", nameOfStartup="
				+ nameOfStartup + ", typeOfEntity=" + typeOfEntity + ", classOfEntity=" + classOfEntity
				+ ", isSubsidiary=" + isSubsidiary + ", productName=" + productName + ", productDescription="
				+ productDescription + ", functionalUtility=" + functionalUtility + ", productUniqueness="
				+ productUniqueness + ", productDemonstrationUrl=" + productDemonstrationUrl + ", isMakeInIndia="
				+ isMakeInIndia + ", similarProduct=" + similarProduct + ", existingProduct=" + existingProduct
				+ ", technicalSpecificationDocPath=" + technicalSpecificationDocPath + ", productImagePath="
				+ productImagePath + ", unitValueOfProduct=" + unitValueOfProduct + ", sector=" + sector + ", industry="
				+ industry + ", categories=" + categories + ", firstAlignedMinistry=" + firstAlignedMinistry
				+ ", secondAlignedMinistry=" + secondAlignedMinistry + ", thirdAlignedMinistry=" + thirdAlignedMinistry
				+ ", teamStrength=" + teamStrength + ", coreTeamMembers=" + coreTeamMembers
				+ ", nameAndDesignationOfAuthorizedRepresentative=" + nameAndDesignationOfAuthorizedRepresentative
				+ ", emailId=" + emailId + ", presentStageOfStartup=" + presentStageOfStartup
				+ ", intellectualPropertyRights=" + intellectualPropertyRights + ", awards=" + awards
				+ ", journalPublications=" + journalPublications + ", publicTalks=" + publicTalks + ", isFreeTrial="
				+ isFreeTrial + ", sellerEmail=" + sellerEmail + ", startUpSiteUrl=" + startUpSiteUrl + "]";
	}

}
