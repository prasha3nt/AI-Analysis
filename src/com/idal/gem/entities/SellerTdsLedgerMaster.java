package com.idal.gem.entities;
import java.util.Date;


import java.io.Serializable;
import java.math.BigDecimal;

import com.google.gson.annotations.SerializedName;

public class SellerTdsLedgerMaster implements Serializable {
	private static final long serialVersionUID = -5463869906963633242L;

	private Integer id;
	
	@SerializedName("organization_id")
	private String orgId;

	@SerializedName("reference_number")
	private String referenceNumber;

	@SerializedName("base_tc_value")
	private BigDecimal baseTransactionAmount;

	@SerializedName("tc_accumulation")
	private BigDecimal accumulatedTransactionCharge;

	@SerializedName("tds_amount")
	private BigDecimal tdsAmount;

	@SerializedName("is_threshold_transaction")
	private String isThresholdTransaction;

	@SerializedName("payment_id")
	private String paymentId;

	@SerializedName("is_tds_applicable")
	private String isTdsApplicable;

	@SerializedName("tds_fy")
	private String tdsFinancialYear;

	@SerializedName("transaction_status")
	private String transactionStatus;

	@SerializedName("is_active")
	private String isActive;
	
	@SerializedName("pan_number")
	private String panNumber;
	
	//start changes for GEMMISC-2905
	@SerializedName("tds_considered")
	private boolean tds_considered;

	@SerializedName("tds_considered_at")
	private Date tds_considered_at;
	
	
	
	public SellerTdsLedgerMaster() {

	}

	public SellerTdsLedgerMaster(Integer id, String orgId, String referenceNumber, BigDecimal baseTransactionAmount,
			BigDecimal accumulatedTransactionCharge, BigDecimal tdsAmount, String isThresholdTransaction,
			String paymentId, String isTdsApplicable, String tdsFinancialYear, String transactionStatus,
			String isActive, String panNumber, boolean tds_considered, Date tds_considered_at) {
		super();
		this.id = id;
		this.orgId = orgId;
		this.referenceNumber = referenceNumber;
		this.baseTransactionAmount = baseTransactionAmount;
		this.accumulatedTransactionCharge = accumulatedTransactionCharge;
		this.tdsAmount = tdsAmount;
		this.isThresholdTransaction = isThresholdTransaction;
		this.paymentId = paymentId;
		this.isTdsApplicable = isTdsApplicable;
		this.tdsFinancialYear = tdsFinancialYear;
		this.transactionStatus = transactionStatus;
		this.isActive = isActive;
		this.panNumber = panNumber;
		this.tds_considered=tds_considered;
		this.tds_considered_at=tds_considered_at;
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

	public String getReferenceNumber() {
		return referenceNumber;
	}

	public void setReferenceNumber(String referenceNumber) {
		this.referenceNumber = referenceNumber;
	}

	public BigDecimal getBaseTransactionAmount() {
		return baseTransactionAmount;
	}

	public void setBaseTransactionAmount(BigDecimal baseTransactionAmount) {
		this.baseTransactionAmount = baseTransactionAmount;
	}

	public BigDecimal getAccumulatedTransactionCharge() {
		return accumulatedTransactionCharge;
	}

	public void setAccumulatedTransactionCharge(BigDecimal accumulatedTransactionCharge) {
		this.accumulatedTransactionCharge = accumulatedTransactionCharge;
	}

	public BigDecimal getTdsAmount() {
		return tdsAmount;
	}

	public void setTdsAmount(BigDecimal tdsAmount) {
		this.tdsAmount = tdsAmount;
	}

	public String getIsThresholdTransaction() {
		return isThresholdTransaction;
	}

	public void setIsThresholdTransaction(String isThresholdTransaction) {
		this.isThresholdTransaction = isThresholdTransaction;
	}

	public String getPaymentId() {
		return paymentId;
	}

	public void setPaymentId(String paymentId) {
		this.paymentId = paymentId;
	}

	public String getIsTdsApplicable() {
		return isTdsApplicable;
	}

	public void setIsTdsApplicable(String isTdsApplicable) {
		this.isTdsApplicable = isTdsApplicable;
	}

	public String getTdsFinancialYear() {
		return tdsFinancialYear;
	}

	public void setTdsFinancialYear(String tdsFinancialYear) {
		this.tdsFinancialYear = tdsFinancialYear;
	}

	public String getTransactionStatus() {
		return transactionStatus;
	}

	public void setTransactionStatus(String transactionStatus) {
		this.transactionStatus = transactionStatus;
	}

	public String getIsActive() {
		return isActive;
	}

	public void setIsActive(String isActive) {
		this.isActive = isActive;
	}

	public String getPanNumber() {
		return panNumber;
	}

	public void setPanNumber(String panNumber) {
		this.panNumber = panNumber;
	}
	
	public boolean getTds_considered() {
		return tds_considered;
	}

	public void setTds_considered(boolean tds_considered) {
		this.tds_considered = tds_considered;
	}

	public Date getTds_considered_at() {
		return tds_considered_at;
	}

	public void setTds_considered_at(Date tds_considered_at) {
		this.tds_considered_at = tds_considered_at;
	}

	@Override
	public String toString() {
		return "SellerTdsLedgerMaster [id=" + id + ", orgId=" + orgId + ", referenceNumber=" + referenceNumber
				+ ", baseTransactionAmount=" + baseTransactionAmount + ", accumulatedTransactionCharge="
				+ accumulatedTransactionCharge + ", tdsAmount=" + tdsAmount + ", isThresholdTransaction="
				+ isThresholdTransaction + ", paymentId=" + paymentId + ", isTdsApplicable=" + isTdsApplicable
				+ ", tdsFinancialYear=" + tdsFinancialYear + ", transactionStatus=" + transactionStatus + ", isActive="
				+ isActive + ", panNumber=" + panNumber + ", tds_considered=" + tds_considered + ", tds_considered_at="
				+ tds_considered_at + "]";
	}

	public static SellerTdsLedgerMasterBuilder builder() {
		return new SellerTdsLedgerMasterBuilder();
	}

	public static class SellerTdsLedgerMasterBuilder {
		private Integer id;
		private String orgId;
		private String referenceNumber;
		private BigDecimal baseTransactionAmount;
		private BigDecimal accumulatedTransactionCharge;
		private BigDecimal tdsAmount;
		private String isThresholdTransaction;
		private String paymentId;
		private String isTdsApplicable;
		private String tdsFinancialYear;
		private String transactionStatus;
		private String isActive;
		private String panNumber;
		private boolean tds_considered;
		private Date tds_considered_at;

		private SellerTdsLedgerMasterBuilder() {

		}
		
		public SellerTdsLedgerMasterBuilder id(Integer id) {
			this.id = id;
			return this;
		}

		public SellerTdsLedgerMasterBuilder orgId(String orgId) {
			this.orgId = orgId;
			return this;
		}

		public SellerTdsLedgerMasterBuilder referenceNumber(String referenceNumber) {
			this.referenceNumber = referenceNumber;
			return this;
		}

		public SellerTdsLedgerMasterBuilder baseTransactionAmount(BigDecimal baseTransactionAmount) {
			this.baseTransactionAmount = baseTransactionAmount;
			return this;
		}

		public SellerTdsLedgerMasterBuilder accumulatedTransactionCharge(BigDecimal accumulatedTransactionCharge) {
			this.accumulatedTransactionCharge = accumulatedTransactionCharge;
			return this;
		}

		public SellerTdsLedgerMasterBuilder tdsAmount(BigDecimal tdsAmount) {
			this.tdsAmount = tdsAmount;
			return this;
		}

		public SellerTdsLedgerMasterBuilder isThresholdTransaction(String isThresholdTransaction) {
			this.isThresholdTransaction = isThresholdTransaction;
			return this;
		}
		
		public SellerTdsLedgerMasterBuilder paymentId(String paymentId) {
			this.paymentId = paymentId;
			return this;
		}
		
		public SellerTdsLedgerMasterBuilder isTdsApplicable(String isTdsApplicable) {
			this.isTdsApplicable = isTdsApplicable;
			return this;
		}

		public SellerTdsLedgerMasterBuilder tdsFinancialYear(String tdsFinancialYear) {
			this.tdsFinancialYear = tdsFinancialYear;
			return this;
		}

		public SellerTdsLedgerMasterBuilder transactionStatus(String transactionStatus) {
			this.transactionStatus = transactionStatus;
			return this;
		}

		public SellerTdsLedgerMasterBuilder isActive(String isActive) {
			this.isActive = isActive;
			return this;
		}
		
		public SellerTdsLedgerMasterBuilder panNumber(String panNumber) {
			this.panNumber = panNumber;
			return this;
		}
		
		public SellerTdsLedgerMasterBuilder tds_considered(boolean tds_considered) {
			this.tds_considered = tds_considered;
			return this;
		}
		
		public SellerTdsLedgerMasterBuilder tds_considered_at(Date tds_considered_at) {
			this.tds_considered_at = tds_considered_at;
			return this;
		}

		public SellerTdsLedgerMaster build() {
			return new SellerTdsLedgerMaster(id,orgId, referenceNumber, baseTransactionAmount,
					accumulatedTransactionCharge, tdsAmount, isThresholdTransaction, paymentId, isTdsApplicable,
					tdsFinancialYear, transactionStatus, isActive, panNumber,tds_considered,tds_considered_at);
		}
	}
}
