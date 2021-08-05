package com.idal.gem.entities;

import java.io.Serializable;
import java.math.BigDecimal;

import com.google.gson.annotations.SerializedName;

public class SellerTdsDetails implements Serializable {

	private static final long serialVersionUID = 7012281892931064652L;

	private Integer id;

	@SerializedName("organization_id")
	private String orgId;

	@SerializedName("current_tc_accumulation")
	private BigDecimal currentAccumulatedTransactionCharge;

	@SerializedName("last_tc_accumulation")
	private BigDecimal lastAccumulatedTransactionCharge;

	@SerializedName("is_threshold_passed")
	private String isThresholdPassed;

	@SerializedName("tds_fy")
	private String tdsFinancialYear;

	@SerializedName("is_active")
	private String isActive;

	private Boolean isTdsLimitReached;

	@SerializedName("pan_number")
	private String panNumber;

	public SellerTdsDetails() {

	}

	public SellerTdsDetails(Integer id, String orgId, BigDecimal currentAccumulatedTransactionCharge,
			BigDecimal lastAccumulatedTransactionCharge, String isThresholdPassed, String tdsFinancialYear,
			String isActive, Boolean isTdsLimitReached, String panNumber) {
		super();
		this.id = id;
		this.orgId = orgId;
		this.currentAccumulatedTransactionCharge = currentAccumulatedTransactionCharge;
		this.lastAccumulatedTransactionCharge = lastAccumulatedTransactionCharge;
		this.isThresholdPassed = isThresholdPassed;
		this.tdsFinancialYear = tdsFinancialYear;
		this.isActive = isActive;
		this.isTdsLimitReached = isTdsLimitReached;
		this.panNumber = panNumber;
	}

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getOrgId() {
		return orgId;
	}

	public void setOrgId(String orgId) {
		this.orgId = orgId;
	}

	public BigDecimal getCurrentAccumulatedTransactionCharge() {
		return currentAccumulatedTransactionCharge;
	}

	public void setCurrentAccumulatedTransactionCharge(BigDecimal currentAccumulatedTransactionCharge) {
		this.currentAccumulatedTransactionCharge = currentAccumulatedTransactionCharge;
	}

	public BigDecimal getLastAccumulatedTransactionCharge() {
		return lastAccumulatedTransactionCharge;
	}

	public void setLastAccumulatedTransactionCharge(BigDecimal lastAccumulatedTransactionCharge) {
		this.lastAccumulatedTransactionCharge = lastAccumulatedTransactionCharge;
	}

	public String getIsThresholdPassed() {
		return isThresholdPassed;
	}

	public void setIsThresholdPassed(String isThresholdPassed) {
		this.isThresholdPassed = isThresholdPassed;
	}

	public String getTdsFinancialYear() {
		return tdsFinancialYear;
	}

	public void setTdsFinancialYear(String tdsFinancialYear) {
		this.tdsFinancialYear = tdsFinancialYear;
	}

	public String getIsActive() {
		return isActive;
	}

	public void setIsActive(String isActive) {
		this.isActive = isActive;
	}

	public Boolean getIsTdsLimitReached() {
		return isTdsLimitReached;
	}

	public void setIsTdsLimitReached(Boolean isTdsLimitReached) {
		this.isTdsLimitReached = isTdsLimitReached;
	}

	public String getPanNumber() {
		return panNumber;
	}

	public void setPanNumber(String panNumber) {
		this.panNumber = panNumber;
	}

	@Override
	public String toString() {
		return "SellerTdsDetails [id=" + id + ", orgId=" + orgId + ", currentAccumulatedTransactionCharge="
				+ currentAccumulatedTransactionCharge + ", lastAccumulatedTransactionCharge="
				+ lastAccumulatedTransactionCharge + ", isThresholdPassed=" + isThresholdPassed + ", tdsFinancialYear="
				+ tdsFinancialYear + ", isActive=" + isActive + ", isTdsLimitReached=" + isTdsLimitReached
				+ ", panNumber=" + panNumber + "]";
	}

	public static SellerTdsDetailsBuilder builder() {
		return new SellerTdsDetailsBuilder();
	}

	public static class SellerTdsDetailsBuilder {
		private Integer id;
		private String orgId;
		private BigDecimal currentAccumulatedTransactionCharge;
		private BigDecimal lastAccumulatedTransactionCharge;
		private String isThresholdPassed;
		private String tdsFinancialYear;
		private String isActive;
		private Boolean isTdsLimitReached;
		private String panNumber;

		public SellerTdsDetailsBuilder() {
		}

		public SellerTdsDetailsBuilder id(Integer id) {
			this.id = id;
			return this;
		}

		public SellerTdsDetailsBuilder orgId(String orgId) {
			this.orgId = orgId;
			return this;
		}

		public SellerTdsDetailsBuilder currentAccumulatedTransactionCharge(
				BigDecimal currentAccumulatedTransactionCharge) {
			this.currentAccumulatedTransactionCharge = currentAccumulatedTransactionCharge;
			return this;
		}

		public SellerTdsDetailsBuilder lastAccumulatedTransactionCharge(BigDecimal lastAccumulatedTransactionCharge) {
			this.lastAccumulatedTransactionCharge = lastAccumulatedTransactionCharge;
			return this;
		}

		public SellerTdsDetailsBuilder isThresholdPassed(String isThresholdPassed) {
			this.isThresholdPassed = isThresholdPassed;
			return this;
		}

		public SellerTdsDetailsBuilder tdsFinancialYear(String tdsFinancialYear) {
			this.tdsFinancialYear = tdsFinancialYear;
			return this;
		}

		public SellerTdsDetailsBuilder isActive(String isActive) {
			this.isActive = isActive;
			return this;
		}

		public SellerTdsDetailsBuilder isTdsLimitReached(Boolean isTdsLimitReached) {
			this.isTdsLimitReached = isTdsLimitReached;
			return this;
		}

		public SellerTdsDetailsBuilder panNumber(String panNumber) {
			this.panNumber = panNumber;
			return this;
		}

		public SellerTdsDetails build() {
			return new SellerTdsDetails(id, orgId, currentAccumulatedTransactionCharge,
					lastAccumulatedTransactionCharge, isThresholdPassed, tdsFinancialYear, isActive, isTdsLimitReached,
					panNumber);
		}
	}

}
