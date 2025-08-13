/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.entities;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * 
 */
public class Order extends WFEntity {

	private static final long serialVersionUID = -616937498291967482L;
	private String number;
	private Date confirmed_at;
	private String status;
	private String email;
	private Date maxDeliveryDate;
	private List<String> purchaseMessages = new ArrayList<String>();
	private int phoneNumber;
	private Demand demand;
	private Contract contract;
	private Amount promotionAmount;
	private String siteStatus;
	private boolean isSubscriptionPaymentPurchase;
	private String instructions = new String();
	private Amount total;
	// Start changes for GEMMISC-3543
	private BigDecimal invoiceRaisedAmount;
	private BigDecimal pendingInvoiceAmount;
	// END changes for GEMMISC-3543
	private Date minDeliveryDate;
	private Date deliveryDate;
	private List<String> paymentMethodsUsed = new ArrayList<String>();
	private Amount shippingCharge;
	private long totalQuantity;
	private String buying_mode;
	private List<OrderItem> order_items = new ArrayList<OrderItem>();
	private int ddoId;
	private int purchaserId;
	private int payAuthorityId;
	private int paymentFlag;
	private String demandId;
	private String demandNo;
	private String ddoCode;
	private Seller seller;
	private Buyer buyer;
	private Date acceptanceDate;
	private Date expireDate;
	private Date extensionDate;
	private Date rejectionDate;
	private String rejectionReason;
	private String noOfConsignees;
	private String offering_type;
	private JsonElement tender_details;
	private List<Consignee> consignees = new ArrayList<Consignee>();
	private String version;
	private String paymentId = "-1";
	private BigDecimal paymentTransactionCharge;
	private String isEligibleForPayment = "N";
	private Date buyerCancellationrequestDate;
	private String sellerResponseOnCancellationRequest;
	private Date serviceStartDate;
	private String isBidEpbgEnable;
	private BidEpbgDetails bidEpbgDetails;
	private String is_bidEpbg_issuer_Detail_filled;
	private Amendment amendment;
	private List<Document> documents = new ArrayList<Document>();
	@SerializedName("freight_charges_limit")
	private Amount freightChargesLimit;
	private BigDecimal remainingFreightChargesLimit;
	private boolean isSellerRaiseCancellation;
	@SerializedName("TReDS_Buyer_Eligible")
	private String isTredsEligible = "false";
	private String remainingExpireDuration = "-1";
	private String isTransactionChargesRequired = "N";
	private String isSlabWiseTcApplicable = "N";
	private String isTcOrAmcPaymentRequired = "N";
	private Boolean displaySupplementaryInvoice;
	private Boolean displayGenerateInvoice;
	private Boolean displayGenerateInvoiceText;
	@SerializedName("allow_slot_invoicing")
	private Boolean allowSlotInvoicing;
	private String invoiceType;
	private Date newContractEndDate;
	private boolean isGenerateServiceInvoice;
	private String additionalDetails;
	private String isEsignDone;
	private List<OrderAmendmentDetails> orderAmendmentDetails = new ArrayList<OrderAmendmentDetails>();
	private boolean showFrieghtItensiveOption = false;
	private boolean isAmendment;
	private String panNumber;
	private String isSellerAmcPending;
	private boolean isStatusUpdateTransaction = false;
	private String buyerFlag;
	private String reason;
	private String freightIntesive = "N";
	/*
	 * START changes for GEMFMT-2259 - buyer/ consignee details under bill to
	 * section of the invoice
	 */
	@SerializedName("other_details")
	private OtherDetails otherDetails;
	/*
	 * END changes for GEMFMT-2259 - buyer/ consignee details under bill to section
	 * of the invoice
	 */
	// GEMFMT-1787
	private boolean isUberInvoice = false;
	// GEMFMT-2720
	private boolean isPartialOrderEligible = true;
	@SerializedName("delivery_instructions")
	private String deliveryInstructions;
	private Date cancellationAcceptanceDate;

	// GEMPRODSUP-11897
	private boolean isNewEinvoice = false;
	private boolean isEinvoiceGenerated = false;
	private String ContractCreatedForAmcEinvoice;
	private boolean isTransactionChargesPaid = false;

	// sahay changes
	private JsonElement payment_authority_details;

	// GEMFMT-2845
	private boolean has180DaysPassed;
	private Date sellerPartialCancellationRequestDate;

	// start changes GeMPRODSUP-831 GST capture
	private String isGSTAMTEntered = "False";

	// start changes 3748
	private String tendertype = null;

	public String isGSTAMTEntered() {
		return isGSTAMTEntered;
	}

	public void setGSTAMTEntered(String isGSTAMTEntered) {
		this.isGSTAMTEntered = isGSTAMTEntered;
	}

	// end changes GeMPRODSUP-831 GST capture
	//558 change
	private String scope_of_work_document_for_lumpsum_amendment="false";
			
	public String getScope_of_work_document_for_lumpsum_amendment() {
				  return scope_of_work_document_for_lumpsum_amendment;
				}

	public void setScope_of_work_document_for_lumpsum_amendment(String scope_of_work_document_for_lumpsum_amendment) {
				  this.scope_of_work_document_for_lumpsum_amendment = scope_of_work_document_for_lumpsum_amendment;
				}
	//558 change
	
	public int getDdoId() {
		return ddoId;
	}

	public void setDdoId(int id_ddo_id) {
		this.ddoId = id_ddo_id;
	}

	public int getPurchaseId() {
		return purchaserId;
	}

	public void setPurchaseId(int purchaserId) {
		this.purchaserId = purchaserId;
	}

	public int getPayAuthorityId() {
		return payAuthorityId;
	}

	public void setPayAuthorityId(int payAuthorityId) {
		this.payAuthorityId = payAuthorityId;
	}

	public int getPaymentFlag() {
		return paymentFlag;
	}

	public void setPaymentFlag(int paymentFlag) {
		this.paymentFlag = paymentFlag;
	}

	public String getDemandId() {
		return demandId;
	}

	public void setDemandId(String demandId) {
		this.demandId = demandId;
	}

	public String getDemandNo() {
		return demandNo;
	}

	public void setDemandNo(String demandNo) {
		this.demandNo = demandNo;
	}

	public String getDdoCode() {
		return ddoCode;
	}

	public void setDdoCode(String ddoCode) {
		this.ddoCode = ddoCode;
	}

	public String getNumber() {
		return number;
	}

	public void setNumber(String number) {
		this.number = number;
	}

	public Date getConfirmedAt() {
		return confirmed_at;
	}

	public void setConfirmedAt(Date confirmed_at) {
		this.confirmed_at = confirmed_at;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public Date getMaxDeliveryDate() {
		return maxDeliveryDate;
	}

	public void setMaxDeliveryDate(Date maxDeliveryDate) {
		this.maxDeliveryDate = maxDeliveryDate;
	}

	public List<String> getpurchaseMessages() {
		return purchaseMessages;
	}

	public void setpurchaseMessages(List<String> purchase_messages) {
		this.purchaseMessages = purchase_messages;
	}

	public int getPhoneNumber() {
		return phoneNumber;
	}

	public void setPhoneNumber(int phoneNumber) {
		this.phoneNumber = phoneNumber;
	}

	public Amount getPromotionAmount() {
		return promotionAmount;
	}

	public void setPromotionAmount(Amount promotionAmount) {
		this.promotionAmount = promotionAmount;
	}

	public String getSiteStatus() {
		return siteStatus;
	}

	public void setSiteStatus(String siteStatus) {
		this.siteStatus = siteStatus;
	}

	public boolean isSubscriptionPaymentPurchase() {
		return isSubscriptionPaymentPurchase;
	}

	public void setSubscriptionPaymentPurchase(boolean isSubscriptionPaymentPurchase) {
		this.isSubscriptionPaymentPurchase = isSubscriptionPaymentPurchase;
	}

	public String getInstructions() {
		return instructions;
	}

	public void setInstructions(String instructions) {
		this.instructions = instructions;
	}

	public Amount getTotal() {
		return total;
	}

	public void setTotal(Amount total) {
		this.total = total;
	}

	// Start changes for GEMMISC-3543
	public BigDecimal getinvoiceRaisedAmount() {
		return invoiceRaisedAmount;
	}

	public void setinvoiceRaisedAmount(BigDecimal invoiceRaisedAmount) {
		this.invoiceRaisedAmount = invoiceRaisedAmount;
	}

	public BigDecimal getpendingInvoiceAmount() {
		return pendingInvoiceAmount;
	}

	public void setpendingInvoiceAmount(BigDecimal pendingInvoiceAmount) {
		this.pendingInvoiceAmount = pendingInvoiceAmount;
	}

	// END changes for GEMMISC-3543
	public Date getMinDeliveryDate() {
		return minDeliveryDate;
	}

	public void setMinDeliveryDate(Date minDeliveryDate) {
		this.minDeliveryDate = minDeliveryDate;
	}

	public Date getDeliveryDate() {
		return deliveryDate;
	}

	public void setDeliveryDate(Date deliveryDate) {
		this.deliveryDate = deliveryDate;
	}

	public List<String> getPaymentMethodsUsed() {
		return paymentMethodsUsed;
	}

	public void setPaymentMethodsUsed(List<String> paymentMethodsUsed) {
		this.paymentMethodsUsed = paymentMethodsUsed;
	}

	public Amount getShippingCharge() {
		return shippingCharge;
	}

	public void setShippingCharge(Amount shippingCharge) {
		this.shippingCharge = shippingCharge;
	}

	public long getTotalQuantity() {
		return totalQuantity;
	}

	public void setTotalQuantity(long totalQuantity) {
		this.totalQuantity = totalQuantity;
	}

	public List<OrderItem> getOrderItems() {
		return order_items;
	}

	public void setOrderItems(List<OrderItem> order_items) {
		this.order_items = order_items;
	}

	public List<OrderItem> getOrder_items() {
		return order_items;
	}

	public void setOrder_items(List<OrderItem> order_items) {
		this.order_items = order_items;
	}

	public Buyer getBuyer() {
		return buyer;
	}

	public void setBuyer(Buyer buyer) {
		this.buyer = buyer;
	}

	public Seller getSeller() {
		return seller;
	}

	public void setSeller(Seller seller) {
		this.seller = seller;
	}

	public Date getRejectionDate() {
		return rejectionDate;
	}

	public void setRejectionDate(Date rejectionDate) {
		this.rejectionDate = rejectionDate;
	}

	public String getRejectionReason() {
		return rejectionReason;
	}

	public void setRejectionReason(String rejectionReason) {
		this.rejectionReason = rejectionReason;
	}

	public List<Consignee> getConsignees() {
		return consignees;
	}

	public void setConsignees(List<Consignee> consignees) {
		this.consignees = consignees;
	}

	public String getBuying_mode() {
		return buying_mode;
	}

	public void setBuying_mode(String buying_mode) {
		this.buying_mode = buying_mode;
	}

	public Date getAcceptanceDate() {
		return acceptanceDate;
	}

	public void setAcceptanceDate(Date acceptanceDate) {
		this.acceptanceDate = acceptanceDate;
	}

	public Date getExpireDate() {
		return expireDate;
	}

	public void setExpireDate(Date expireDate) {
		this.expireDate = expireDate;
	}

	public Date getExtensionDate() {
		return extensionDate;
	}

	public void setExtensionDate(Date extensionDate) {
		this.extensionDate = extensionDate;
	}

	public Demand getDemand() {
		return demand;
	}

	public void setDemand(Demand demand) {
		this.demand = demand;
	}

	public Contract getContract() {
		return contract;
	}

	public void setContract(Contract contract) {
		this.contract = contract;
	}

	public void addOrderItem(OrderItem pOrderItem) {
		this.order_items.add(pOrderItem);
	}

	public void addConsignee(Consignee lConsignee) {
		this.getConsignees().add(lConsignee);
	}

	public String getNoOfConsignees() {
		return noOfConsignees;
	}

	public void setNoOfConsignees(String noOfConsignees) {
		this.noOfConsignees = noOfConsignees;
	}

	public String getOffering_type() {
		return offering_type;
	}

	public void setOffering_type(String offering_type) {
		this.offering_type = offering_type;
	}

	public JsonElement getTender_details() {
		return tender_details;
	}

	public void setTender_details(JsonElement tender_details) {
		this.tender_details = tender_details;
	}

	public String getVersion() {
		return version;
	}

	public void setVersion(String version) {
		this.version = version;
	}

	public String getPaymentId() {
		return paymentId;
	}

	public void setPaymentId(String paymentId) {
		this.paymentId = paymentId;
	}

	public BigDecimal getPaymentTransactionCharge() {
		return paymentTransactionCharge;
	}

	public void setPaymentTransactionCharge(BigDecimal paymentTransactionCharge) {
		this.paymentTransactionCharge = paymentTransactionCharge;
	}

	public String getIsEligibleForPayment() {
		return isEligibleForPayment;
	}

	public void setIsEligibleForPayment(String isEligibleForPayment) {
		this.isEligibleForPayment = isEligibleForPayment;
	}

	public Date getBuyerCancellationrequestDate() {
		return buyerCancellationrequestDate;
	}

	public void setBuyerCancellationrequestDate(Date buyerCancellationrequestDate) {
		this.buyerCancellationrequestDate = buyerCancellationrequestDate;
	}

	public String getSellerResponseOnCancellationRequest() {
		return sellerResponseOnCancellationRequest;
	}

	public void setSellerResponseOnCancellationRequest(String sellerResponseOnCancellationRequest) {
		this.sellerResponseOnCancellationRequest = sellerResponseOnCancellationRequest;
	}

	public Date getServiceStartDate() {
		return serviceStartDate;
	}

	public void setServiceStartDate(Date serviceStartDate) {
		this.serviceStartDate = serviceStartDate;
	}

	public String getIsBidEpbgEnable() {
		return isBidEpbgEnable;
	}

	public void setIsBidEpbgEnable(String isBidEpbgEnable) {
		this.isBidEpbgEnable = isBidEpbgEnable;
	}

	public BidEpbgDetails getBidEpbgDetails() {
		return bidEpbgDetails;
	}

	public void setBidEpbgDetails(BidEpbgDetails bidEpbgDetails) {
		this.bidEpbgDetails = bidEpbgDetails;
	}

	public String getIs_bidEpbg_issuer_Detail_filled() {
		return is_bidEpbg_issuer_Detail_filled;
	}

	public void setIs_bidEpbg_issuer_Detail_filled(String is_bidEpbg_issuer_Detail_filled) {
		this.is_bidEpbg_issuer_Detail_filled = is_bidEpbg_issuer_Detail_filled;
	}

	public Amendment getAmendment() {
		return amendment;
	}

	public void setAmendment(Amendment amendment) {
		this.amendment = amendment;
	}

	public List<Document> getDocuments() {
		return documents;
	}

	public void setDocuments(List<Document> documents) {
		this.documents = documents;
	}

	public Amount getFreightChargesLimit() {
		return freightChargesLimit;
	}

	public void setFreightChargesLimit(Amount freightChargesLimit) {
		this.freightChargesLimit = freightChargesLimit;
	}

	public BigDecimal getRemainingFreightChargesLimit() {
		return remainingFreightChargesLimit;
	}

	public void setRemainingFreightChargesLimit(BigDecimal remainingFreightChargesLimit) {
		this.remainingFreightChargesLimit = remainingFreightChargesLimit;
	}

	public boolean isSellerRaiseCancellation() {
		return isSellerRaiseCancellation;
	}

	public void setSellerRaiseCancellation(boolean isSellerRaiseCancellation) {
		this.isSellerRaiseCancellation = isSellerRaiseCancellation;
	}

	public String getIsTredsEligible() {
		return isTredsEligible;
	}

	public void setIsTredsEligible(String isTredsEligible) {
		this.isTredsEligible = isTredsEligible;
	}

	public String getRemainingExpireDuration() {
		return remainingExpireDuration;
	}

	public void setRemainingExpireDuration(String remainingExpireDuration) {
		this.remainingExpireDuration = remainingExpireDuration;
	}

	public String getIsTransactionChargesRequired() {
		return isTransactionChargesRequired;
	}

	public void setIsTransactionChargesRequired(String isTransactionChargesRequired) {
		this.isTransactionChargesRequired = isTransactionChargesRequired;
	}

	public String getIsSlabWiseTcApplicable() {
		return isSlabWiseTcApplicable;
	}

	public void setIsSlabWiseTcApplicable(String isSlabWiseTcApplicable) {
		this.isSlabWiseTcApplicable = isSlabWiseTcApplicable;
	}

	public String getIsTcOrAmcPaymentRequired() {
		return isTcOrAmcPaymentRequired;
	}

	public void setIsTcOrAmcPaymentRequired(String isTcOrAmcPaymentRequired) {
		this.isTcOrAmcPaymentRequired = isTcOrAmcPaymentRequired;
	}

	public Boolean getDisplaySupplementaryInvoice() {
		return displaySupplementaryInvoice;
	}

	public void setDisplaySupplementaryInvoice(Boolean displaySupplementaryInvoice) {
		this.displaySupplementaryInvoice = displaySupplementaryInvoice;
	}

	public Boolean getDisplayGenerateInvoice() {
		return displayGenerateInvoice;
	}

	public void setDisplayGenerateInvoice(Boolean displayGenerateInvoice) {
		this.displayGenerateInvoice = displayGenerateInvoice;
	}

	public Boolean getDisplayGenerateInvoiceText() {
		return displayGenerateInvoiceText;
	}

	public void setDisplayGenerateInvoiceText(Boolean displayGenerateInvoiceText) {
		this.displayGenerateInvoiceText = displayGenerateInvoiceText;
	}

	public Boolean getAllowSlotInvoicing() {
		return allowSlotInvoicing;
	}

	public void setAllowSlotInvoicing(Boolean allowSlotInvoicing) {
		this.allowSlotInvoicing = allowSlotInvoicing;
	}

	public String getInvoiceType() {
		return invoiceType;
	}

	public void setInvoiceType(String invoiceType) {
		this.invoiceType = invoiceType;
	}

	public Date getNewContractEndDate() {
		return newContractEndDate;
	}

	public void setNewContractEndDate(Date newContractEndDate) {
		this.newContractEndDate = newContractEndDate;
	}

	public boolean isGenerateServiceInvoice() {
		return isGenerateServiceInvoice;
	}

	public void setGenerateServiceInvoice(boolean isGenerateServiceInvoice) {
		this.isGenerateServiceInvoice = isGenerateServiceInvoice;
	}

	public String getAdditionalDetails() {
		return additionalDetails;
	}

	public void setAdditionalDetails(String additionalDetails) {
		this.additionalDetails = additionalDetails;
	}

	public String getIsEsignDone() {
		return isEsignDone;
	}

	public void setIsEsignDone(String isEsignDone) {
		this.isEsignDone = isEsignDone;
	}

	public List<OrderAmendmentDetails> getOrderAmendmentDetails() {
		return orderAmendmentDetails;
	}

	public void setOrderAmendmentDetails(List<OrderAmendmentDetails> orderAmendmentDetails) {
		this.orderAmendmentDetails = orderAmendmentDetails;
	}

	public void addOrderAmendmentDetails(OrderAmendmentDetails poOrderAmendmentDetails) {
		this.orderAmendmentDetails.add(poOrderAmendmentDetails);
	}

	public boolean getShowFrieghtItensiveOption() {
		return showFrieghtItensiveOption;
	}

	public void setShowFrieghtItensiveOption(boolean showFrieghtItensiveOption) {
		this.showFrieghtItensiveOption = showFrieghtItensiveOption;
	}

	public boolean isAmendment() {
		return isAmendment;
	}

	public void setAmendment(boolean isAmendment) {
		this.isAmendment = isAmendment;
	}

	public String getPanNumber() {
		return panNumber;
	}

	public void setPanNumber(String panNumber) {
		this.panNumber = panNumber;
	}

	public String getIsSellerAmcPending() {
		return isSellerAmcPending;
	}

	public void setIsSellerAmcPending(String isSellerAmcPending) {
		this.isSellerAmcPending = isSellerAmcPending;
	}

	public boolean isStatusUpdateTransaction() {
		return isStatusUpdateTransaction;
	}

	public void setStatusUpdateTransaction(boolean isStatusUpdateTransaction) {
		this.isStatusUpdateTransaction = isStatusUpdateTransaction;
	}

	public String getBuyerFlag() {
		return buyerFlag;
	}

	public void setBuyerFlag(String buyerFlag) {
		this.buyerFlag = buyerFlag;
	}

	public String getReason() {
		return reason;
	}

	public void setReason(String reason) {
		this.reason = reason;
	}

	public String getFreightIntesive() {
		return freightIntesive;
	}

	public void setFreightIntesive(String freightIntesive) {
		this.freightIntesive = freightIntesive;
	}

	/*
	 * START changes for GEMFMT-2259 - buyer/ consignee details under bill to
	 * section of the invoice
	 */
	public OtherDetails getOtherDetails() {
		return otherDetails;
	}

	public void setOtherDetails(OtherDetails otherDetails) {
		this.otherDetails = otherDetails;
	}

	/*
	 * END changes for GEMFMT-2259 - buyer/ consignee details under bill to section
	 * of the invoice
	 */
	// GEMFMT-1787 starts
	public boolean isUberInvoice() {
		return isUberInvoice;
	}

	public void setUberInvoice(boolean isUberInvoice) {
		this.isUberInvoice = isUberInvoice;
	}
	// GEMFMT-1787 ends

	public static String getCommaSepString(List<String> list) {
		StringBuffer str = new StringBuffer("");
		if (list != null) {
			for (int i = 0; i < list.size(); i++) {
				if ((list.size() - 1) == i) {
					str.append(list.get(i));
				} else {
					str.append(list.get(i) + ",");
				}
			}
		}
		return str.toString();
	}

	public String getDeliveryInstructions() {
		return deliveryInstructions;
	}

	public void setDeliveryInstructions(String deliveryInstructions) {
		this.deliveryInstructions = deliveryInstructions;
	}

	public Date getCancellationAcceptanceDate() {
		return cancellationAcceptanceDate;
	}

	public void setCancellationAcceptanceDate(Date cancellationAcceptanceDate) {
		this.cancellationAcceptanceDate = cancellationAcceptanceDate;
	}

	// GEMPRODSUP-11897 starts
	public boolean isNewEinvoice() {
		return isNewEinvoice;
	}

	public void setNewEinvoice(boolean isNewEinvoice) {
		this.isNewEinvoice = isNewEinvoice;
	}

	public boolean isEinvoiceGenerated() {
		return isEinvoiceGenerated;
	}

	public void setEinvoiceGenerated(boolean isEinvoiceGenerated) {
		this.isEinvoiceGenerated = isEinvoiceGenerated;
	}

	public String getContractCreatedForAmcEinvoice() {
		return ContractCreatedForAmcEinvoice;
	}

	public boolean isPartialOrderEligible() {
		return isPartialOrderEligible;
	}

	public void setContractCreatedForAmcEinvoice(String contractCreatedForAmcEinvoice) {
		ContractCreatedForAmcEinvoice = contractCreatedForAmcEinvoice;
	}

	public boolean isTransactionChargesPaid() {
		return isTransactionChargesPaid;
	}

	public void setTransactionChargesPaid(boolean isTransactionChargesPaid) {
		this.isTransactionChargesPaid = isTransactionChargesPaid;
	}

	public void setPartialOrderEligible(boolean isPartialOrderEligible) {
		this.isPartialOrderEligible = isPartialOrderEligible;
	}

	// GEMPRODSUP-11897 ends

	// start changes for sahay
	public JsonElement getPayment_authority_details() {
		return payment_authority_details;
	}

	public void setPayment_authority_details(JsonElement payment_authority_details) {
		this.payment_authority_details = payment_authority_details;
	}
	// End changes for sahay

	// GEMFMT-2845

	public boolean getHas180DaysPassed() {
		return has180DaysPassed;
	}

	public void setHas180DaysPassed(boolean has180DaysPassed) {
		this.has180DaysPassed = has180DaysPassed;
	}

	// GEMFMT-2845

	public Date getSellerPartialCancellationRequestDate() {
		return sellerPartialCancellationRequestDate;
	}

	public void setSellerPartialCancellationRequestDate(Date sellerPartialCancellationRequestDate) {
		this.sellerPartialCancellationRequestDate = sellerPartialCancellationRequestDate;
	}

	
	public String getTendertype() {
		return tendertype;
	}

	public void setTendertype(String tendertype) {
		this.tendertype = tendertype;
	}

	@Override
	public String toString() {
		return "Order [number=" + number + ", confirmed_at=" + confirmed_at + ", status=" + status + ", email=" + email
				+ ", maxDeliveryDate=" + maxDeliveryDate + ", purchaseMessages=" + purchaseMessages + ", phoneNumber="
				+ phoneNumber + ", demand=" + demand + ", contract=" + contract + ", promotionAmount=" + promotionAmount
				+ ", siteStatus=" + siteStatus + ", isSubscriptionPaymentPurchase=" + isSubscriptionPaymentPurchase
				+ ", instructions=" + instructions + ", total=" + total + ", minDeliveryDate=" + minDeliveryDate
				+ ", deliveryDate=" + deliveryDate + ", paymentMethodsUsed=" + paymentMethodsUsed + ", shippingCharge="
				+ shippingCharge + ", totalQuantity=" + totalQuantity + ", buying_mode=" + buying_mode
				+ ", order_items=" + order_items + ", ddoId=" + ddoId + ", purchaserId=" + purchaserId
				+ ", payAuthorityId=" + payAuthorityId + ", paymentFlag=" + paymentFlag + ", demandId=" + demandId
				+ ", demandNo=" + demandNo + ", ddoCode=" + ddoCode + ", seller=" + seller + ", buyer=" + buyer
				+ ", acceptanceDate=" + acceptanceDate + ", expireDate=" + expireDate + ", extensionDate="
				+ extensionDate + ", rejectionDate=" + rejectionDate + ", rejectionReason=" + rejectionReason
				+ ", noOfConsignees=" + noOfConsignees + ", offering_type=" + offering_type + ", tender_details="
				+ tender_details + ", consignees=" + consignees + ", version=" + version + ", paymentId=" + paymentId
				+ ", paymentTransactionCharge=" + paymentTransactionCharge + ", isEligibleForPayment="
				+ isEligibleForPayment + ", buyerCancellationrequestDate=" + buyerCancellationrequestDate
				+ ", sellerResponseOnCancellationRequest=" + sellerResponseOnCancellationRequest + ", serviceStartDate="
				+ serviceStartDate + ", isBidEpbgEnable=" + isBidEpbgEnable + ", bidEpbgDetails=" + bidEpbgDetails
				+ ", is_bidEpbg_issuer_Detail_filled=" + is_bidEpbg_issuer_Detail_filled + ", amendment=" + amendment
				+ ", documents=" + documents + ", freightChargesLimit=" + freightChargesLimit
				+ ", remainingFreightChargesLimit=" + remainingFreightChargesLimit + ", isSellerRaiseCancellation="
				+ isSellerRaiseCancellation + ", isTredsEligible=" + isTredsEligible + ", remainingExpireDuration="
				+ remainingExpireDuration + ", isTransactionChargesRequired=" + isTransactionChargesRequired
				+ ", isSlabWiseTcApplicable=" + isSlabWiseTcApplicable + ", isTcOrAmcPaymentRequired="
				+ isTcOrAmcPaymentRequired + ", displaySupplementaryInvoice=" + displaySupplementaryInvoice
				+ ", displayGenerateInvoice=" + displayGenerateInvoice + ", displayGenerateInvoiceText="
				+ displayGenerateInvoiceText + ", allowSlotInvoicing=" + allowSlotInvoicing + ", invoiceType="
				+ invoiceType + ", newContractEndDate=" + newContractEndDate + ", isGenerateServiceInvoice="
				+ isGenerateServiceInvoice + ", additionalDetails=" + additionalDetails + ", isEsignDone=" + isEsignDone
				+ ", orderAmendmentDetails=" + orderAmendmentDetails + ", showFrieghtItensiveOption="
				+ showFrieghtItensiveOption + ", isAmendment=" + isAmendment + ", panNumber=" + panNumber
				+ ", isSellerAmcPending=" + isSellerAmcPending + ", isStatusUpdateTransaction="
				+ isStatusUpdateTransaction + ", buyerFlag=" + buyerFlag + ", reason=" + reason + ", freightIntesive="
				+ freightIntesive + ", otherDetails=" + otherDetails + ", isUberInvoice=" + isUberInvoice
				+ ", cancellationAcceptanceDate=" + cancellationAcceptanceDate + ", isPartialOrderEligible="
				+ isPartialOrderEligible + ", isTransactionChargesPaid=" + isTransactionChargesPaid
				+ ", payment_authority_details=" + payment_authority_details + ", sellerPartialCancellationRequestDate="
				+ sellerPartialCancellationRequestDate + ", scope_of_work_document_for_lumpsum_amendment=" + scope_of_work_document_for_lumpsum_amendment + "]";
	}

}
