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

import org.json.JSONArray;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class OrderItem extends Entity {

	private static final long serialVersionUID = 2434923743449924430L;
	private String contractNumber;
	private String id;
	private boolean giftWrap;
	private Amount giftWrapCharge;
	private String externalOrderItemId;
	private String bagId;
	@SerializedName("together_id")
	private String togetherId;
	private Date max_delivery_date;
	private Date deliveryEstimate;
	private Date itemAddedAt;
	private Amount webSellingPrice;
	private int quantity;
	private BigDecimal dispatchedQty;
	private BigDecimal acceptedQty;
	private BigDecimal rejectedQty;
	private BigDecimal receivedQty;
	private List<String> promotions = new ArrayList<String>();
	private Amount unit_price;
	private Amount promotionAmount;
	private String isBuyable;
	private Amount taxCharge;
	private String isCodAvailable;
	private String giftMessage;
	private boolean subscribable;
	private Amount base_price;
	private Amount total;
	private String warranty;
	private String title;
	private String variant_id;
	private Date min_delivery_date;
	private Date deliveryDate;
	private String image_url;
	private int maxAllowedQuantity;
	private Amount shippingCharge;
	private String isPrimary;
	private String variantStatus;
	private String catalog_id;
	private int minAllowedQuantity;
	private String hsn_code;
	private String pdp_url;
	private Date delivery_date;
	private boolean frieght_intensive;
	private String offering_type;
	private JsonElement offer_params;
	// JsonObject | JsonElement
	private JsonElement search_data;
	private String billing_cycle;
	private Date service_start_date;
	private Date service_end_date;
	private JsonElement service_params;
	private JsonElement rate_sheet;
	private String rate_sheet_item_id;
	private JsonElement technical_params;
	private Frequency frequency;
	private String log_level;
	private JsonElement log_params;
	private JsonArray consumable_unit_fields;
	@SerializedName("billing_cycle_details")
	private Duration billingCycleDetails;
	private String version;
	private boolean isServiceStarted;
	private String isFulfilmentRequired;
	@SerializedName("product_category_id")
	private String productCategoryId;
	@SerializedName("decimal_qty_enabled")
	private boolean isDecimalQuantityEnabled;
	@SerializedName("delivery_slots")
	private List<OrderDeliverySlotDetails> deliverySlots = new ArrayList<>();
	@SerializedName("sku_id")
	private String skuId;
	@SerializedName("uom")
	private String uom;
	private Specification outputData;
	private Specification invoiceType;
	private Specification invoicingQuantityParams;
	@SerializedName("payment_plan")
	private List<PaymentPlan> paymentPlans = new ArrayList<>();
	@SerializedName("is_ict_variant")
	private boolean isIctVariant;
	@SerializedName("total_base_cost")
	private BigDecimal totalBaseCost;
	@SerializedName("addon_price")
	private JsonElement addonPrice;
	private Amount totalBaseCostMax;
	@SerializedName("pvc_enable")
	private JsonElement pvcEnable;
	private boolean isPvcEnable;
	@SerializedName("railway_extra_params")
	private JsonElement railwayExtraParams;
	@SerializedName("svc_enable")
	private JsonElement svcEnable;
	private boolean isSvcEnable;
	@SerializedName("invoicing_param")
	private JsonElement invoicingParam;
	private JsonArray displayAddon;
	@SerializedName("tender_gst_data")
	private TenderGstData tenderGstData;
	//GEMFMT-2279 STARTS
	private JSONArray bidAddonDisplay;
	//GEMFMT-2279 END
	//uber
	@SerializedName("is_spot_hiring_item")
	private boolean isSpotHiringItem = false;
	//uber
	//GEMFMT-2689 starts
	@SerializedName("excess_settlement_details")
	private JsonElement excessSettlementDetails;
	private boolean isExcessSettlementEnable = false;
	private Amount remainingSettlementAmount;
	//GEMFMT-2689 ends
	
	public TenderGstData getTenderGstData() {
		return tenderGstData;
	}

	public void setTenderGstData(TenderGstData tenderGstData) {
		this.tenderGstData = tenderGstData;
	}

	public String getContractNumber() {
		return contractNumber;
	}

	public void setContractNumber(String contractNumber) {
		this.contractNumber = contractNumber;
	}

	public JsonElement getLog_params() {
		return log_params;
	}

	public void setLog_params(JsonElement log_params) {
		this.log_params = log_params;
	}

	public JsonElement getService_params() {
		return service_params;
	}

	public void setService_params(JsonElement service_params) {
		this.service_params = service_params;
	}

	public BigDecimal getDispatchedQuantity() {
		return dispatchedQty;
	}

	public void setDispatchedQuantity(BigDecimal dispatchedQuantity) {
		this.dispatchedQty = dispatchedQuantity;
	}

	public BigDecimal getAcceptedQuantity() {
		return acceptedQty;
	}

	public void setAcceptedQuantity(BigDecimal acceptedQuantity) {
		this.acceptedQty = acceptedQuantity;
	}

	public BigDecimal getRejectedQuantity() {
		return rejectedQty;
	}

	public void setRejectedQuantity(BigDecimal rejectedQuantity) {
		this.rejectedQty = rejectedQuantity;
	}

	public String getItemId() {
		return id;
	}

	public void setItemId(String id) {
		this.id = id;
	}

	public boolean isGiftWrap() {
		return giftWrap;
	}

	public void setGiftWrap(boolean giftWrap) {
		this.giftWrap = giftWrap;
	}

	public Amount getGiftWrapCharge() {
		return giftWrapCharge;
	}

	public void setGiftWrapCharge(Amount giftWrapCharge) {
		this.giftWrapCharge = giftWrapCharge;
	}

	public String getExternalOrderItemId() {
		return externalOrderItemId;
	}

	public void setExternalOrderItemId(String externalOrderItemId) {
		this.externalOrderItemId = externalOrderItemId;
	}

	public String getBagId() {
		return bagId;
	}

	public void setBagId(String bagId) {
		this.bagId = bagId;
	}

	public String getTogetherId() {
		return togetherId;
	}

	public void setTogetherId(String togetherId) {
		this.togetherId = togetherId;
	}

	public Date getMaxDeliveryDate() {
		return max_delivery_date;
	}

	public void setMaxDeliveryDate(Date max_delivery_date) {
		this.max_delivery_date = max_delivery_date;
	}

	public Date getDeliveryEstimate() {
		return deliveryEstimate;
	}

	public void setDeliveryEstimate(Date deliveryEstimate) {
		this.deliveryEstimate = deliveryEstimate;
	}

	public Date getItemAddedAt() {
		return itemAddedAt;
	}

	public void setItemAddedAt(Date itemAddedAt) {
		this.itemAddedAt = itemAddedAt;
	}

	public Amount getWebSellingPrice() {
		return webSellingPrice;
	}

	public void setWebSellingPrice(Amount webSellingPrice) {
		this.webSellingPrice = webSellingPrice;
	}

	public int getQuantity() {
		return quantity;
	}

	public void setQuantity(int quantity) {
		this.quantity = quantity;
	}

	public List<String> getPromotions() {
		return promotions;
	}

	public void setPromotions(List<String> promotions) {
		this.promotions = promotions;
	}

	public Amount getUnitPrice() {
		return unit_price;
	}

	public void setUnitPrice(Amount unit_price) {
		this.unit_price = unit_price;
	}

	public Amount getPromotionAmount() {
		return promotionAmount;
	}

	public void setPromotionAmount(Amount promotionAmount) {
		this.promotionAmount = promotionAmount;
	}

	public String isBuyable() {
		return isBuyable;
	}

	public void setBuyable(String isBuyable) {
		this.isBuyable = isBuyable;
	}

	public Amount getTaxCharge() {
		return taxCharge;
	}

	public void setTaxCharge(Amount taxCharge) {
		this.taxCharge = taxCharge;
	}

	public String isCodAvailable() {
		return isCodAvailable;
	}

	public void setCodAvailable(String isCodAvailable) {
		this.isCodAvailable = isCodAvailable;
	}

	public String getGiftMessage() {
		return giftMessage;
	}

	public void setGiftMessage(String giftMessage) {
		this.giftMessage = giftMessage;
	}

	public boolean isSubscribable() {
		return subscribable;
	}

	public void setSubscribable(boolean subscribable) {
		this.subscribable = subscribable;
	}

	public Amount getBasePrice() {
		return base_price;
	}

	public void setBasePrice(Amount base_price) {
		this.base_price = base_price;
	}

	public Amount getTotal() {
		return total;
	}

	public void setTotal(Amount total) {
		this.total = total;
	}

	public String getWarranty() {
		return warranty;
	}

	public void setWarranty(String warranty) {
		this.warranty = warranty;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getVariantId() {
		return variant_id;
	}

	public void setVariantId(String variant_id) {
		this.variant_id = variant_id;
	}

	public Date getMinDeliveryDate() {
		return min_delivery_date;
	}

	public void setMinDeliveryDate(Date min_delivery_date) {
		this.min_delivery_date = min_delivery_date;
	}

	public Date getDeliveryDate() {
		return deliveryDate;
	}

	public void setDeliveryDate(Date deliveryDate) {
		this.deliveryDate = deliveryDate;
	}

	public String getImageUrl() {
		return image_url;
	}

	public void setImageUrl(String image_url) {
		this.image_url = image_url;
	}

	public int getMaxAllowedQuantity() {
		return maxAllowedQuantity;
	}

	public void setMaxAllowedQuantity(int maxAllowedQuantity) {
		this.maxAllowedQuantity = maxAllowedQuantity;
	}

	public Amount getShippingCharge() {
		return shippingCharge;
	}

	public void setShippingCharge(Amount shippingCharge) {
		this.shippingCharge = shippingCharge;
	}

	public String isPrimary() {
		return isPrimary;
	}

	public void setPrimary(String isPrimary) {
		this.isPrimary = isPrimary;
	}

	public String getVariantStatus() {
		return variantStatus;
	}

	public void setVariantStatus(String variantStatus) {
		this.variantStatus = variantStatus;
	}

	public String getCatalogId() {
		return catalog_id;
	}

	public void setCatalogId(String catalog_id) {
		this.catalog_id = catalog_id;
	}

	public int getMinAllowedQuantity() {
		return minAllowedQuantity;
	}

	public void setMinAllowedQuantity(int minAllowedQuantity) {
		this.minAllowedQuantity = minAllowedQuantity;
	}

	public BigDecimal getReceivedQuantity() {
		return receivedQty;
	}

	public void setReceivedQuantity(BigDecimal receivedQuantity) {
		this.receivedQty = receivedQuantity;
	}

	public String getHsn_code() {
		return hsn_code;
	}

	public void setHsn_code(String hsn_code) {
		this.hsn_code = hsn_code;
	}

	public String getPdp_url() {
		return pdp_url;
	}

	public void setPdp_url(String pdp_url) {
		this.pdp_url = pdp_url;
	}

	public Date getDelivery_date() {
		return delivery_date;
	}

	public void setDelivery_date(Date delivery_date) {
		this.delivery_date = delivery_date;
	}

	public boolean isFrieght_intensive() {
		return frieght_intensive;
	}

	public void setFrieght_intensive(boolean frieght_intensive) {
		this.frieght_intensive = frieght_intensive;
	}

	public String getOffering_type() {
		return offering_type;
	}

	public void setOffering_type(String offering_type) {
		this.offering_type = offering_type;
	}

	public JsonElement getOffer_params() {
		return offer_params;
	}

	public void setOffer_params(JsonElement offer_params) {
		this.offer_params = offer_params;
	}

	public JsonElement getSearch_data() {
		return search_data;
	}

	public void setSearch_data(JsonElement search_data) {
		this.search_data = search_data;
	}

	public String getBilling_cycle() {
		return billing_cycle;
	}

	public void setBilling_cycle(String billing_cycle) {
		this.billing_cycle = billing_cycle;
	}

	public Date getService_start_date() {
		return service_start_date;
	}

	public void setService_start_date(Date service_start_date) {
		this.service_start_date = service_start_date;
	}

	public Date getService_end_date() {
		return service_end_date;
	}

	public void setService_end_date(Date service_end_date) {
		this.service_end_date = service_end_date;
	}

	public JsonElement getRate_sheet() {
		return rate_sheet;
	}

	public void setRate_sheet(JsonElement rate_sheet) {
		this.rate_sheet = rate_sheet;
	}

	public String getRate_sheet_item_id() {
		return rate_sheet_item_id;
	}

	public void setRate_sheet_item_id(String rate_sheet_item_id) {
		this.rate_sheet_item_id = rate_sheet_item_id;
	}

	public JsonElement getTechnical_params() {
		return technical_params;
	}

	public void setTechnical_params(JsonElement technical_params) {
		this.technical_params = technical_params;
	}

	public Frequency getFrequency() {
		return frequency;
	}

	public void setFrequency(Frequency frequency) {
		this.frequency = frequency;
	}

	public String getLog_level() {
		return log_level;
	}

	public void setLog_level(String log_level) {
		this.log_level = log_level;
	}

	public JsonArray getConsumable_unit_fields() {
		return consumable_unit_fields;
	}

	public void setConsumable_unit_fields(JsonArray consumable_unit_fields) {
		this.consumable_unit_fields = consumable_unit_fields;
	}

	public Duration getBillingCycleDetails() {
		return billingCycleDetails;
	}

	public void setBillingCycleDetails(Duration billingCycleDetails) {
		this.billingCycleDetails = billingCycleDetails;
	}

	public String getVersion() {
		return version;
	}

	public void setVersion(String version) {
		this.version = version;
	}

	public boolean isServiceStarted() {
		return isServiceStarted;
	}

	public void setServiceStarted(boolean isServiceStarted) {
		this.isServiceStarted = isServiceStarted;
	}

	public String getIsFulfilmentRequired() {
		return isFulfilmentRequired;
	}

	public void setIsFulfilmentRequired(String isFulfilmentRequired) {
		this.isFulfilmentRequired = isFulfilmentRequired;
	}

	public String getProductCategoryId() {
		return productCategoryId;
	}

	public void setProductCategoryId(String productCategoryId) {
		this.productCategoryId = productCategoryId;
	}

	public boolean isDecimalQuantityEnabled() {
		return isDecimalQuantityEnabled;
	}

	public void setDecimalQuantityEnabled(boolean isDecimalQuantityEnabled) {
		this.isDecimalQuantityEnabled = isDecimalQuantityEnabled;
	}

	public List<OrderDeliverySlotDetails> getDeliverySlots() {
		return deliverySlots;
	}

	public void setDeliverySlots(List<OrderDeliverySlotDetails> deliverySlots) {
		this.deliverySlots = deliverySlots;
	}

	public void addDeliverySlot(OrderDeliverySlotDetails pOrderDeliverySlotDetails) {
		this.deliverySlots.add(pOrderDeliverySlotDetails);
	}

	public String getSkuId() {
		return skuId;
	}

	public void setSkuId(String skuId) {
		this.skuId = skuId;
	}

	public String getUom() {
		return uom;
	}

	public void setUom(String uom) {
		this.uom = uom;
	}

	public Specification getOutputData() {
		return outputData;
	}

	public void setOutputData(Specification outputData) {
		this.outputData = outputData;
	}

	public Specification getInvoiceType() {
		return invoiceType;
	}

	public void setInvoiceType(Specification invoiceType) {
		this.invoiceType = invoiceType;
	}

	public Specification getInvoicingQuantityParams() {
		return invoicingQuantityParams;
	}

	public void setInvoicingQuantityParams(Specification invoicingQuantityParams) {
		this.invoicingQuantityParams = invoicingQuantityParams;
	}

	public List<PaymentPlan> getPaymentPlans() {
		return paymentPlans;
	}

	public void setPaymentPlans(List<PaymentPlan> paymentPlans) {
		this.paymentPlans = paymentPlans;
	}

	public void addPaymentPlan(PaymentPlan paymentPlan) {
		this.paymentPlans.add(paymentPlan);
	}

	public boolean isIctVariant() {
		return isIctVariant;
	}

	public void setIctVariant(boolean isIctVariant) {
		this.isIctVariant = isIctVariant;
	}

	public BigDecimal getTotalBaseCost() {
		return totalBaseCost;
	}

	public void setTotalBaseCost(BigDecimal totalBaseCost) {
		this.totalBaseCost = totalBaseCost;
	}

	public JsonElement getAddonPrice() {
		return addonPrice;
	}

	public void setAddonPrice(JsonElement addonPrice) {
		this.addonPrice = addonPrice;
	}

	public Amount getTotalBaseCostMax() {
		return totalBaseCostMax;
	}

	public void setTotalBaseCostMax(Amount totalBaseCostMax) {
		this.totalBaseCostMax = totalBaseCostMax;
	}

	public JsonElement getPvcEnable() {
		return pvcEnable;
	}

	public void setPvcEnable(JsonElement pvcEnable) {
		this.pvcEnable = pvcEnable;
	}

	public boolean isPvcEnable() {
		return isPvcEnable;
	}

	public void setPvcEnable(boolean isPvcEnable) {
		this.isPvcEnable = isPvcEnable;
	}	
	public JsonElement getRailwayExtraParams() {
		return railwayExtraParams;
	}

	public void setRailwayExtraParams(JsonElement railwayExtraParams) {
		this.railwayExtraParams = railwayExtraParams;
	}	
	
	public JsonElement getSvcEnable() {
		return svcEnable;
	}

	public void setSvcEnable(JsonElement svcEnable) {
		this.svcEnable = svcEnable;
	}
	
	public boolean isSvcEnable() {
		return isSvcEnable;
	}

	public void setSvcEnable(boolean isSvcEnable) {
		this.isSvcEnable = isSvcEnable;
	}
	
	public void setDisplayAddon(JsonArray displayAddon) {
		this.displayAddon = displayAddon;
	}

	public JsonElement getInvoicingParam() {
		return invoicingParam;
	}

	public void setInvoicingParam(JsonElement invoicingParam) {
		this.invoicingParam = invoicingParam;
	}
	
	//GEMFMT-2279 changes START
	public JSONArray getBidAddonDisplay() {
		return bidAddonDisplay;
	}
	
	public void setBidAddonDisplay(JSONArray bidAddonDisplay) {
		this.bidAddonDisplay = bidAddonDisplay;
	}
	//GEMFMT-2279 changes END
	public boolean isSpotHiringItem() {
		return isSpotHiringItem;
	}

	public void setSpotHiringItem(boolean isSpotHiringItem) {
		this.isSpotHiringItem = isSpotHiringItem;
	}
	//GEMFMT-2689 starts
	public JsonElement getExcessSettlementDetails() {
		return excessSettlementDetails;
	}

	public void setExcessSettlementDetails(JsonElement excessSettlementDetails) {
		this.excessSettlementDetails = excessSettlementDetails;
	}
	
	public boolean isExcessSettlementEnable() {
		return isExcessSettlementEnable;
	}

	public void setExcessSettlementEnable(boolean isExcessSettlementEnable) {
		this.isExcessSettlementEnable = isExcessSettlementEnable;
	}
	
	public Amount getRemainingSettlementAmount() {
		return remainingSettlementAmount;
	}

	public void setRemainingSettlementAmount(Amount remainingSettlementAmount) {
		this.remainingSettlementAmount = remainingSettlementAmount;
	}
	//GEMFMT-2689 ends
	
	@Override
	public String toString() {
		return "OrderItem [contractNumber=" + contractNumber + ", id=" + id + ", giftWrap=" + giftWrap
				+ ", giftWrapCharge=" + giftWrapCharge + ", externalOrderItemId=" + externalOrderItemId + ", bagId="
				+ bagId + ", togetherId=" + togetherId + ", max_delivery_date=" + max_delivery_date
				+ ", deliveryEstimate=" + deliveryEstimate + ", itemAddedAt=" + itemAddedAt + ", webSellingPrice="
				+ webSellingPrice + ", quantity=" + quantity + ", dispatchedQty=" + dispatchedQty + ", acceptedQty="
				+ acceptedQty + ", rejectedQty=" + rejectedQty + ", receivedQty=" + receivedQty + ", promotions="
				+ promotions + ", unit_price=" + unit_price + ", promotionAmount=" + promotionAmount + ", isBuyable="
				+ isBuyable + ", taxCharge=" + taxCharge + ", isCodAvailable=" + isCodAvailable + ", giftMessage="
				+ giftMessage + ", subscribable=" + subscribable + ", base_price=" + base_price + ", total=" + total
				+ ", warranty=" + warranty + ", title=" + title + ", variant_id=" + variant_id + ", min_delivery_date="
				+ min_delivery_date + ", deliveryDate=" + deliveryDate + ", image_url=" + image_url
				+ ", maxAllowedQuantity=" + maxAllowedQuantity + ", shippingCharge=" + shippingCharge + ", isPrimary="
				+ isPrimary + ", variantStatus=" + variantStatus + ", catalog_id=" + catalog_id
				+ ", minAllowedQuantity=" + minAllowedQuantity + ", hsn_code=" + hsn_code + ", pdp_url=" + pdp_url
				+ ", delivery_date=" + delivery_date + ", frieght_intensive=" + frieght_intensive + ", offering_type="
				+ offering_type + ", offer_params=" + offer_params + ", search_data=" + search_data + ", billing_cycle="
				+ billing_cycle + ", service_start_date=" + service_start_date + ", service_end_date="
				+ service_end_date + ", service_params=" + service_params + ", rate_sheet=" + rate_sheet
				+ ", rate_sheet_item_id=" + rate_sheet_item_id + ", technical_params=" + technical_params
				+ ", frequency=" + frequency + ", log_level=" + log_level + ", log_params=" + log_params
				+ ", consumable_unit_fields=" + consumable_unit_fields + ", billingCycleDetails=" + billingCycleDetails
				+ ", version=" + version + ", isServiceStarted=" + isServiceStarted + ", isFulfilmentRequired="
				+ isFulfilmentRequired + ", productCategoryId=" + productCategoryId + ", isDecimalQuantityEnabled="
				+ isDecimalQuantityEnabled + ", deliverySlots=" + deliverySlots + ", skuId=" + skuId + ", uom=" + uom
				+ ", outputData=" + outputData + ", invoiceType=" + invoiceType + ", invoicingQuantityParams="
				+ invoicingQuantityParams + ", paymentPlans=" + paymentPlans + ", isIctVariant=" + isIctVariant
				+ ", totalBaseCost=" + totalBaseCost + ", addonPrice=" + addonPrice + ", totalBaseCostMax="
				+ totalBaseCostMax + ", pvcEnable=" + pvcEnable + ", isPvcEnable=" + isPvcEnable
				+ ", railwayExtraParams=" + railwayExtraParams + ", svcEnable=" + svcEnable + ", isSvcEnable="
				+ isSvcEnable + ", invoicingParam=" + invoicingParam + ", displayAddon=" + displayAddon
				+ ", tenderGstData=" + tenderGstData + ", bidAddonDisplay=" + bidAddonDisplay
				+ ", excessSettlementDetails=" + excessSettlementDetails + ", isExcessSettlementEnable="
				+ isExcessSettlementEnable + ", remainingSettlementAmount="
						+ remainingSettlementAmount + "]";
	}

//	@Override
//	public String toString() {
//		return "OrderItem [contractNumber=" + contractNumber + ", id=" + id + ", giftWrap=" + giftWrap
//				+ ", giftWrapCharge=" + giftWrapCharge + ", externalOrderItemId=" + externalOrderItemId + ", bagId="
//				+ bagId + ", togetherId=" + togetherId + ", max_delivery_date=" + max_delivery_date
//				+ ", deliveryEstimate=" + deliveryEstimate + ", itemAddedAt=" + itemAddedAt + ", webSellingPrice="
//				+ webSellingPrice + ", quantity=" + quantity + ", dispatchedQty=" + dispatchedQty + ", acceptedQty="
//				+ acceptedQty + ", rejectedQty=" + rejectedQty + ", receivedQty=" + receivedQty + ", promotions="
//				+ promotions + ", unit_price=" + unit_price + ", promotionAmount=" + promotionAmount + ", isBuyable="
//				+ isBuyable + ", taxCharge=" + taxCharge + ", isCodAvailable=" + isCodAvailable + ", giftMessage="
//				+ giftMessage + ", subscribable=" + subscribable + ", base_price=" + base_price + ", total=" + total
//				+ ", warranty=" + warranty + ", title=" + title + ", variant_id=" + variant_id + ", min_delivery_date="
//				+ min_delivery_date + ", deliveryDate=" + deliveryDate + ", image_url=" + image_url
//				+ ", maxAllowedQuantity=" + maxAllowedQuantity + ", shippingCharge=" + shippingCharge + ", isPrimary="
//				+ isPrimary + ", variantStatus=" + variantStatus + ", catalog_id=" + catalog_id
//				+ ", minAllowedQuantity=" + minAllowedQuantity + ", hsn_code=" + hsn_code + ", pdp_url=" + pdp_url
//				+ ", delivery_date=" + delivery_date + ", frieght_intensive=" + frieght_intensive + ", offering_type="
//				+ offering_type + ", offer_params=" + offer_params + ", search_data=" + search_data + ", billing_cycle="
//				+ billing_cycle + ", service_start_date=" + service_start_date + ", service_end_date="
//				+ service_end_date + ", service_params=" + service_params + ", rate_sheet=" + rate_sheet
//				+ ", rate_sheet_item_id=" + rate_sheet_item_id + ", technical_params=" + technical_params
//				+ ", frequency=" + frequency + ", log_level=" + log_level + ", log_params=" + log_params
//				+ ", consumable_unit_fields=" + consumable_unit_fields + ", billingCycleDetails=" + billingCycleDetails
//				+ ", version=" + version + ", isServiceStarted=" + isServiceStarted + ", isFulfilmentRequired="
//				+ isFulfilmentRequired + ", productCategoryId=" + productCategoryId + ", isDecimalQuantityEnabled="
//				+ isDecimalQuantityEnabled + ", deliverySlots=" + deliverySlots + ", skuId=" + skuId + ", uom=" + uom
//				+ ", outputData=" + outputData + ", invoiceType=" + invoiceType + ", invoicingQuantityParams="
//				+ invoicingQuantityParams + ", paymentPlans=" + paymentPlans + ", isIctVariant=" + isIctVariant
//				+ ", totalBaseCost=" + totalBaseCost + ", addonPrice=" + addonPrice + ", totalBaseCostMax="
//				+ totalBaseCostMax + ", pvcEnable=" + pvcEnable + ", isPvcEnable=" + isPvcEnable
//				+ ", railwayExtraParams=" + railwayExtraParams + ", svcEnable=" + svcEnable + ", isSvcEnable="
//				+ isSvcEnable + ", invoicingParam=" + invoicingParam + ", displayAddon=" + displayAddon +"]";
//	}
	
}
