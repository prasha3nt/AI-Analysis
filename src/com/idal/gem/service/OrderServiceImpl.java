/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import javax.ws.rs.core.MediaType;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.google.gson.reflect.TypeToken;
import com.idal.gem.constants.DatePatternConstants;
import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.constants.WfActionConstants;
import com.idal.gem.constants.WfStageConstants;
import com.idal.gem.constants.WfStatusConstants;
import com.idal.gem.entities.Amendment;
import com.idal.gem.entities.Amount;
import com.idal.gem.entities.Buyer;
import com.idal.gem.entities.BuyerRating;
import com.idal.gem.entities.Consignee;
import com.idal.gem.entities.ConsigneeAddress;
import com.idal.gem.entities.ConsumableUnitData;
import com.idal.gem.entities.Contract;
import com.idal.gem.entities.Demand;
import com.idal.gem.entities.Document;
import com.idal.gem.entities.Duration;
import com.idal.gem.entities.Freight;
import com.idal.gem.entities.Frequency;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.OrderAmendmentDetails;
import com.idal.gem.entities.OrderDeliverySlotDetails;
import com.idal.gem.entities.OrderItem;
import com.idal.gem.entities.OtherDetails;
import com.idal.gem.entities.PaymentPlan;
import com.idal.gem.entities.Payments;
import com.idal.gem.entities.Percent;
import com.idal.gem.entities.ProRata;
import com.idal.gem.entities.Seller;
import com.idal.gem.entities.SellerAmcDetails;
import com.idal.gem.entities.SellerTdsLedgerMaster;
import com.idal.gem.entities.ServiceAggregateCycle;
import com.idal.gem.entities.ServiceBillingCycle;
import com.idal.gem.entities.ServiceLog;
import com.idal.gem.entities.Shipment;
import com.idal.gem.entities.ShipmentItem;
import com.idal.gem.entities.Specification;
import com.idal.gem.entities.TenderGstData;
import com.idal.gem.events.GeneratePaymentReceipt;
import com.idal.gem.events.OrderAccepted;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.ICautionMoneyService;
import com.idal.gem.interfaces.IEpbgService;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IOrderServiceHelper;
import com.idal.gem.interfaces.IRevenueService;
import com.idal.gem.interfaces.IServicesService;
import com.idal.gem.interfaces.IUtlityWS;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.tools.AESUtility;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.EncryptionUtility;
import com.idal.gem.tools.JSONUtility;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.MessageConstants;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.TransactionManager;
import com.idal.gem.tools.WorkflowConstants;
import com.idal.gem.ws.WorkflowService;
import com.polaris.tools.LMDataAccessObject;
import com.polaris.tools.WebServiceUtil;
import com.sun.jersey.api.client.ClientResponse;
import com.sun.jersey.api.client.ClientResponse.Status;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class OrderServiceImpl implements IOrderService {

	private static final Logger LOGGER = LogManager.getLogger(OrderServiceImpl.class.getName());
	private static String USER_TICKET;

	@SuppressWarnings("unchecked")
	public JSONObject createOrder(Order pOrder, String pJsonOrder) throws SystemException, JSONException {
		Thread.currentThread().setName("ContractNumber" + pOrder.getContract().getNumber());
		LOGGER.entry();
		LoggerUtility.printDebugLog(LOGGER, "Entering in createOrder : pOrder : %s", pOrder);
		long start = System.currentTimeMillis();
		LOGGER.fatal("createOrder started for order " + pOrder.getContract().getNumber());
		JSONObject response = new JSONObject();
		HashMap<String, String> TpForItems = new HashMap<String, String>();
		TransactionManager lTransactionManager = new TransactionManager();
		lTransactionManager.begin();
		Connection lConnection = null;
		SystemException systemException = null;
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		try {
			HashMap<String, OrderItem> lOrderItems = new HashMap<String, OrderItem>();
			ServiceUtil lServiceUtil = ServiceUtil.getInstance();
			lConnection = lServiceUtil.getConnection();
			lMDataAccessObject.setConnection(lConnection);
			systemException = validateOrder(pOrder);
			if (systemException.getListException() != null) {
				response.put(LiteralConstants.ORDER_NO_1, pOrder.getContract().getNumber());
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				response.put(LiteralConstants.ERRORS, SystemException.getListException(systemException));
				return response;
			}
			// PCM related changes start : amended_purchase_number, original_contract_url
			if (pOrder.getAmendment() != null) {
				if (pOrder.getAmendment().getAmended_purchase_number() != null
						&& !pOrder.getAmendment().getAmended_purchase_number().equals("-1")) {
					if (pOrder.getAmendment().getAmendment_type()
							.equalsIgnoreCase(WorkflowConstants.AMENDMENT_TYPE_DELIVERY_DATE_EXTENSION)) {
						IEpbgService lEpbgService = new EpbgServiceImpl();
						pOrder = lEpbgService.checkBidEpbgStatus(pOrder);
						this.postContractChangesRequested(pOrder);
					}
					String lOriginalContractUrl = null;
					if (StringUtils.isNotEmpty(pOrder.getDocuments())) {
						for (Document lDocument : pOrder.getDocuments()) {
							if (lDocument != null && StringUtils.isNotBlank(lDocument.getType())
									&& lDocument.getType().equalsIgnoreCase("ContractOrder")
									&& StringUtils.isNotBlank(lDocument.getOriginalContractUrl())) {
								lOriginalContractUrl = lDocument.getOriginalContractUrl();
								break;
							}
						}
					}
					if (StringUtils.isNotBlank(lOriginalContractUrl))
						pOrder.getAmendment().setOriginalContractUrl(lOriginalContractUrl);
					else
						pOrder.getAmendment().setOriginalContractUrl("-1");
				}
			} else {
				pOrder.setAmendment(new Amendment());
				pOrder.getAmendment().setAmended_purchase_number("-1");
				pOrder.getAmendment().setOriginalContractUrl("-1");
				pOrder.getAmendment().setAmendment_type("-1");
				pOrder.getAmendment().setEncodedNumber("-1");
			}
			// PCM related changes end : amended_purchase_number, original_contract_url
			String lStrInsertOrder = QueryHelper.getQueryByName("insert_order");
			String lStrInsertOrderItem = QueryHelper.getQueryByName("insert_order_items");
			String lStrInsertBuyer = QueryHelper.getQueryByName("insert_buyer");
			String lStrInsertSeller = QueryHelper.getQueryByName("insert_seller");
			String lStrInsertConsignee = QueryHelper.getQueryByName("insert_consignee");
			String lStrInsertShipment = QueryHelper.getQueryByName("insert_shipment");
			String lStrInsertShipmentItem = QueryHelper.getQueryByName("insert_shipmentItem");
			String lStrInsertOrderDeliverySlot = QueryHelper.getQueryByName("insert_order_delivery_slot_details");

			pOrder.setNumber(pOrder.getContract().getNumber());
			pOrder.setCreateOn(new Date());
			pOrder.setLastUpdatedOn(new Date());

			Buyer lBuyer = pOrder.getBuyer();
			this.getUserDetails(lBuyer.getArxUserId(), this.getUserTicket(), lBuyer);

			Seller lSeller = pOrder.getSeller();
			this.getUserDetails(lSeller.getArx_seller_id(), this.getUserTicket(), lSeller);

			IUtlityWS iUtlityWS = new UtilityWsImpl();
			JSONObject lRequestJson = new JSONObject();
			lRequestJson.put(WorkflowConstants.USER_ID, pOrder.getBuyer().getArxUserId());
			JSONObject lResponseJson = iUtlityWS.getBuyerRatingData(lRequestJson.toString());
			BuyerRating lBuyerRating = new BuyerRating();
			if (JSONUtility.isSuccessResponse(lResponseJson)) {
				pOrder.setBuyerFlag(lResponseJson.getJSONObject(LiteralConstants.DATA).getString(LiteralConstants.COLOR_NUMBER));
				lBuyerRating.setCrac70Status(pOrder.getBuyerFlag());
			//	pOrder.getBuyer().getBuyerRating().setCrac70Status(pOrder.getBuyerFlag());
			}
			pOrder.getBuyer().setBuyerRating(lBuyerRating);

			JsonObject jsonSellerContractAddress = lSeller.getBilling_address().getAsJsonObject();
			if (jsonSellerContractAddress.has(LiteralConstants.ADDRESS) && !jsonSellerContractAddress.get(LiteralConstants.ADDRESS).isJsonNull())
				lSeller.setAddress(jsonSellerContractAddress.get(LiteralConstants.ADDRESS).getAsString());
			if (jsonSellerContractAddress.has(WorkflowConstants.STATE) && !jsonSellerContractAddress.get(WorkflowConstants.STATE).isJsonNull())
				lSeller.setState(jsonSellerContractAddress.get(WorkflowConstants.STATE).getAsString());
			if (jsonSellerContractAddress.has(WorkflowConstants.COUNTRY) && !jsonSellerContractAddress.get(WorkflowConstants.COUNTRY).isJsonNull())
				lSeller.setCountry(jsonSellerContractAddress.get(WorkflowConstants.COUNTRY).getAsString());
			if (jsonSellerContractAddress.has(LiteralConstants.CITY) && !jsonSellerContractAddress.get(LiteralConstants.CITY).isJsonNull())
				lSeller.setCity(jsonSellerContractAddress.get(LiteralConstants.CITY).getAsString());
			if (jsonSellerContractAddress.has(LiteralConstants.ZIP) && !jsonSellerContractAddress.get(LiteralConstants.ZIP).isJsonNull())
				lSeller.setZip(jsonSellerContractAddress.get(LiteralConstants.ZIP).getAsString());
			if (jsonSellerContractAddress.has(WorkflowConstants.EMAIL) && !jsonSellerContractAddress.get(WorkflowConstants.EMAIL).isJsonNull())
				lSeller.setEmail(jsonSellerContractAddress.get(WorkflowConstants.EMAIL).getAsString());
			if (jsonSellerContractAddress.has(WorkflowConstants.MOBILE) && !jsonSellerContractAddress.get(WorkflowConstants.MOBILE).isJsonNull())
				lSeller.setMobile(jsonSellerContractAddress.get(WorkflowConstants.MOBILE).getAsString());
			if (jsonSellerContractAddress.has(WorkflowConstants.GSTIN_LOWERCASE) && !jsonSellerContractAddress.get(WorkflowConstants.GSTIN_LOWERCASE).isJsonNull())
				lSeller.setGSTIN(jsonSellerContractAddress.get(WorkflowConstants.GSTIN_LOWERCASE).getAsString());
			String lEncodedPanNumber = AESUtility.doEncrypt(
					EncryptionUtility.doBase64Encode(lSeller.getPanNumber()),
					ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY));
			if (lEncodedPanNumber == null) {
				throw new SystemException("Error while encrypting pan number");
			}
			if(lEncodedPanNumber.length() > 50) {
				throw new SystemException("Invalid Pan number");
			}
			lSeller.setPanNumber(lEncodedPanNumber);

			List lOrderParamList = new ArrayList();
			lOrderParamList.add(pOrder.getContract().getNumber());
			lOrderParamList.add(lSeller.getOrganizationId());
			lOrderParamList.add(lEncodedPanNumber);
			lOrderParamList.add(lSeller.getArx_seller_id());
			lOrderParamList.add(StringUtils.getDateAsString(pOrder.getConfirmedAt()));
			lOrderParamList.add(pOrder.getDemand().getNumber());
			lOrderParamList.add(
					new SimpleDateFormat(WorkflowConstants.DATE_FORMAT).format(pOrder.getDemand().getCreated_at()));
			pOrder.setStatus("");
			lOrderParamList.add(pOrder.getStatus());
			lOrderParamList.add(pOrder.getEmail());
			lOrderParamList.add(StringUtils.getDateAsString(pOrder.getMaxDeliveryDate()));
			lOrderParamList.add("");
			lOrderParamList.add(pOrder.getPhoneNumber());
			if (pOrder.getPromotionAmount() != null) {
				lOrderParamList.add(pOrder.getPromotionAmount().getValue());
				lOrderParamList.add(pOrder.getPromotionAmount().getCurrency());
			} else {
				lOrderParamList.add(WorkflowConstants.GEM_ZERO);
				lOrderParamList.add(LiteralConstants.INR);
			}
			lOrderParamList.add(pOrder.getSiteStatus());
			lOrderParamList.add(pOrder.isSubscriptionPaymentPurchase());
			lOrderParamList.add(pOrder.getInstructions() != null ? pOrder.getInstructions().toString() : "");
			lOrderParamList.add(pOrder.getTotal().getValue());
			lOrderParamList.add(pOrder.getTotal().getCurrency());
			if (pOrder.getFreightChargesLimit() != null) {
				lOrderParamList.add(
						pOrder.getFreightChargesLimit().getValue() != null ? pOrder.getFreightChargesLimit().getValue()
								: WorkflowConstants.GEM_ZERO);
				lOrderParamList.add(pOrder.getFreightChargesLimit().getCurrency());
			} else {
				lOrderParamList.add(WorkflowConstants.GEM_ZERO);
				lOrderParamList.add(LiteralConstants.INR);
			}
			lOrderParamList.add(StringUtils.getDateAsString(pOrder.getMinDeliveryDate()));
			lOrderParamList.add(StringUtils.getDateAsString(pOrder.getDeliveryDate()));
			lOrderParamList.add("");
			lOrderParamList.add(WorkflowConstants.GEM_ZERO);
			lOrderParamList.add(LiteralConstants.INR);
			lOrderParamList.add(pOrder.getTotalQuantity());
			lOrderParamList.add(pOrder.getBuying_mode());
			lOrderParamList.add(pOrder.getComments());
			lOrderParamList.add(pOrder.getDemandId());
			lOrderParamList.add(pOrder.getDdoId());
			lOrderParamList.add(pOrder.getDdoCode());
			lOrderParamList.add(pOrder.getPurchaseId());
			lOrderParamList.add(pOrder.getPayAuthorityId());
			lOrderParamList.add(pOrder.getPaymentFlag());
			lOrderParamList.add(StringUtils.getDateAsString(pOrder.getAcceptanceDate()));
			lOrderParamList.add(StringUtils.getDateAsString(pOrder.getExpireDate()));
			lOrderParamList.add(StringUtils.getDateAsString(pOrder.getExtensionDate()));
			lOrderParamList.add(StringUtils.getDateAsString(pOrder.getRejectionDate()));
			lOrderParamList.add("");
			lOrderParamList.add(WfStageConstants.ORDER_PLACED);
			lOrderParamList.add(WfStageConstants.ORDER_PLACED);
			lOrderParamList.add("");
			lOrderParamList.add("Order Placed (Under Process)");
			lOrderParamList.add("Order Placed");
			lOrderParamList.add("GEMOrder");
			lOrderParamList.add(StringUtils.getDateAsString(pOrder.getCreateOn()));
			lOrderParamList.add(StringUtils.getDateAsString(pOrder.getLastUpdatedOn()));
			lOrderParamList.add(pOrder.getMakerId());
			lOrderParamList.add(pOrder.getCheckerId());
			lOrderParamList.add(pOrder.getOffering_type());
			lOrderParamList.add(StringUtils.getDateAsString(pOrder.getContract().getStart_date()));
			lOrderParamList.add(StringUtils.getDateAsString(pOrder.getContract().getEnd_date()));
			lOrderParamList.add(pOrder.getTender_details().toString());
			// Add version at order level
			lOrderParamList.add(WorkflowConstants.VERSION_2_0);
			
			if (pOrder.getTender_details() != null && !pOrder.getTender_details().isJsonNull()) {
				JSONObject lTenderDetails = new JSONObject(pOrder.getTender_details().toString());
				if (!JSONUtility.isValueBlank(lTenderDetails, "is_cpse")) {
					String lIsCpse = lTenderDetails.getString("is_cpse");
					if (LiteralConstants.STR_ONE.equalsIgnoreCase(lIsCpse)) {
						lBuyer.setIsCpse("1");
						lSeller.setIsCpse("1");
					} else {
						lBuyer.setIsCpse("0");
						lSeller.setIsCpse("0");
					}
				} else {
					lBuyer.setIsCpse("0");
					lSeller.setIsCpse("0");
				}

				String lBidEpbgFlag = ConfigReader.getProperty("bid_epbg_flag");
				if (lBidEpbgFlag != null && lBidEpbgFlag.equalsIgnoreCase("True")) {
					if (lTenderDetails != null && !JSONUtility.isValueBlank(lTenderDetails, LiteralConstants.EPBG_DETAILS)
							&& !lTenderDetails.getString(LiteralConstants.EPBG_DETAILS).equals(LiteralConstants.NULL)) {
						JSONObject epbgDetails = lTenderDetails.getJSONObject(LiteralConstants.EPBG_DETAILS);
						if (epbgDetails != null && epbgDetails.has("epbg_required")) {
							String isEpBgReqired = epbgDetails.getString("epbg_required");
							if (isEpBgReqired.equals("1")) {
								if (pOrder.getIsBidEpbgEnable() != null && ((pOrder.getIsBidEpbgEnable()
										.equals(WorkflowConstants.BID_EPBG_PARTIAL_VERIFIED_STATUS))
										|| pOrder.getIsBidEpbgEnable()
												.equals(WorkflowConstants.BID_EPBG_VERIFIED_STATUS))) {
									lOrderParamList.add(pOrder.getIsBidEpbgEnable());// is bid epbg required
									lOrderParamList.add(WorkflowConstants.GEM_YES);
								} else {
									pOrder.setIsBidEpbgEnable(WorkflowConstants.GEM_YES);
									lOrderParamList.add(WorkflowConstants.GEM_YES);// is bid epbg required
									lOrderParamList.add(WorkflowConstants.GEM_No);
								}
							} else {
								pOrder.setIsBidEpbgEnable(WorkflowConstants.GEM_No);
								lOrderParamList.add(WorkflowConstants.GEM_No);
								lOrderParamList.add(WorkflowConstants.GEM_No);
							}
						} else {
							pOrder.setIsBidEpbgEnable(WorkflowConstants.GEM_No);
							lOrderParamList.add(WorkflowConstants.GEM_No);
							lOrderParamList.add(WorkflowConstants.GEM_No);
						}
					} else {
						pOrder.setIsBidEpbgEnable(WorkflowConstants.GEM_No);
						lOrderParamList.add(WorkflowConstants.GEM_No);
						lOrderParamList.add(WorkflowConstants.GEM_No);
					}
				} else {
					pOrder.setIsBidEpbgEnable(WorkflowConstants.GEM_No);
					lOrderParamList.add(WorkflowConstants.GEM_No);
					lOrderParamList.add(WorkflowConstants.GEM_No);
				}
			} else {
				pOrder.setIsBidEpbgEnable(WorkflowConstants.GEM_No);
				lOrderParamList.add(WorkflowConstants.GEM_No);
				lOrderParamList.add(WorkflowConstants.GEM_No);
				lBuyer.setIsCpse("0");
				lSeller.setIsCpse("0");
			}
			
			lOrderParamList.add(pOrder.getAmendment().getAmended_purchase_number());
			lOrderParamList.add(pOrder.getAmendment().getOriginalContractUrl());
			lOrderParamList.add(StringUtils.getDateAsString(pOrder.getContract().getStart_date()));
			lOrderParamList.add(pOrder.getIsTredsEligible());
			lOrderParamList.add(pOrder.getAmendment().getAmendment_type());
			// isEligibleForPayment change start
			Date lAmcStartDate = StringUtils.getDateFromString(ConfigReader.getProperty("AMC_START_DATE"));// "2020-04-01T00:00:00"
			String lBuyingMode = pOrder.getBuying_mode();
			if (StringUtils.isNotBlank(lBuyingMode)
					&& !lBuyingMode.equalsIgnoreCase(WorkflowConstants.DIRECT_PURCHASE)) {
				if (pOrder.getTender_details() != null && !pOrder.getTender_details().isJsonNull()) {
					JsonObject lTenderDetailsJson = (JsonObject) pOrder.getTender_details();
					if (lTenderDetailsJson.has(LiteralConstants.TECH_OPEN_DATE)
							&& !lTenderDetailsJson.get(LiteralConstants.TECH_OPEN_DATE).isJsonNull()) {
						Date lStartDate = StringUtils
								.getDateFromString(lTenderDetailsJson.get(LiteralConstants.TECH_OPEN_DATE).getAsString()); //Change start_date key to tech_open_date against jira no :GEMFMT-2066 
						if (lStartDate.before(lAmcStartDate)) {
							pOrder.setIsEligibleForPayment("Y");
						}
					} else if (lTenderDetailsJson.has(LiteralConstants.START_DATE)
							&& !lTenderDetailsJson.get(LiteralConstants.START_DATE).isJsonNull()) {
						Date lStartDate = StringUtils
								.getDateFromString(lTenderDetailsJson.get(LiteralConstants.START_DATE).getAsString()); 
						if (lStartDate.before(lAmcStartDate)) {
							pOrder.setIsEligibleForPayment("Y");
						}
					}
				}
			}
			// isEligibleForPayment change end
			
			this.setAmcTcFlags(pOrder, lSeller.getPanNumber(), lSeller.getIsCpse(), lBuyer.getIsCpse(), lAmcStartDate,
					lSeller.getIsExemptedFromTransactionCharges());
			 
			lOrderParamList.add(pOrder.getIsSlabWiseTcApplicable());
			//aditional Details related to spliting			
			JSONObject lAdditionalDetails = new JSONObject();
			lAdditionalDetails.put(LiteralConstants.IS_TRANSACTION_CHARGES_REQUIRED, pOrder.getIsTransactionChargesRequired());
			lAdditionalDetails.put(LiteralConstants.IS_TC_OR_AMC_PAYMENT_REQUIRED, pOrder.getIsTcOrAmcPaymentRequired());
			lAdditionalDetails.put(LiteralConstants.IS_ELIGIBLE_FOR_PAYMENT, pOrder.getIsEligibleForPayment());
			lAdditionalDetails.put(LiteralConstants.IS_BUYER_FLAG, pOrder.getBuyerFlag());
			/* START changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */
			if(null != pOrder.getOtherDetails() && StringUtils.isNotBlank(pOrder.getOtherDetails().getGstInvoiceOwner())) {
				lAdditionalDetails.put(WorkflowConstants.GST_INVOICE_OWNER, pOrder.getOtherDetails().getGstInvoiceOwner());				
			}
			/* END changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */
			//START changes for GEMFMT-1517
			if(pOrder.getPayments() != null && !pOrder.getPayments().isEmpty()) {
//				JSONArray lPaymentsArray = new JSONArray(pOrder.getPayments());
//				JSONObject lPaymentsJson = lPaymentsArray.getJSONObject(0);
				String lPaymentMethod = null;
					for (Payments lPayments : pOrder.getPayments()) {
						if (lPayments != null && StringUtils.isNotBlank(lPayments.getPaymentMethod())) {
							lPaymentMethod = lPayments.getPaymentMethod();
							break;
						}
					}
				lAdditionalDetails.put(LiteralConstants.PAYMENT_METHOD, lPaymentMethod);
			}
			//END changes for GEMFMT-1517
			//GEMFMT-2627 starts
			String lDeliveryInstructions = LiteralConstants.NA;
			if(StringUtils.isNotBlank(pOrder.getDeliveryInstructions())) {
				lDeliveryInstructions = pOrder.getDeliveryInstructions();
			}
			lAdditionalDetails.put(LiteralConstants.DELIVERY_INSTRUCTIONS,lDeliveryInstructions);
			//GEMFMT-2627 ends
			lOrderParamList.add(lAdditionalDetails.toString());
			//aditional Details related to spliting		
			lOrderParamList.add("{}");
			lOrderParamList.add("");

			int lQueryStatus = lMDataAccessObject.executeUpdate(lStrInsertOrder, lOrderParamList);
			if (lQueryStatus == 0) {
				SystemException excOrdertable = new SystemException("901", "");
				systemException.addException(excOrdertable);
			}

			List<List> itemDataAsArgumentList = new ArrayList<List>();
			OrderItem item = null;
			Map<String, String> lOrderItemWiseLogLevelMap = new HashMap<>();
			Map<String, String> lOrderItemWiseVersionLevelMap = new HashMap<>();
			for (int i = 0; i < pOrder.getOrderItems().size(); i++) {
				String log_level = "";
				String lVersion = WorkflowConstants.VERSION_2_0;
				List itemRowDataAsArgument = new ArrayList();
				item = pOrder.getOrderItems().get(i);
				lOrderItems.put(item.getItemId(), item);
				itemRowDataAsArgument.add(pOrder.getContract().getNumber());// 1
				itemRowDataAsArgument.add(item.getItemId());// 2
				itemRowDataAsArgument.add(item.isGiftWrap());// 3
				itemRowDataAsArgument.add(0.00);// 4
				itemRowDataAsArgument.add(LiteralConstants.INR);// 5
				itemRowDataAsArgument.add(item.getExternalOrderItemId());// 6
				itemRowDataAsArgument.add(item.getBagId());// 7
				itemRowDataAsArgument.add(item.getTogetherId());// 8
				itemRowDataAsArgument.add(StringUtils.getDateAsString(item.getMaxDeliveryDate()));// 9
				itemRowDataAsArgument.add(StringUtils.getDateAsString(item.getDeliveryEstimate()));// 10
				itemRowDataAsArgument.add(StringUtils.getDateAsString(item.getItemAddedAt()));// 11

				if (item.getWebSellingPrice() != null) {
					itemRowDataAsArgument.add(item.getWebSellingPrice().getValue());// 12
					itemRowDataAsArgument.add(item.getWebSellingPrice().getCurrency());// 13
				} else {
					itemRowDataAsArgument.add(0.00);// item.getWebSellingPrice().getValue()//12
					itemRowDataAsArgument.add(LiteralConstants.INR); // item.getWebSellingPrice().getCurrency()//13
				}

				itemRowDataAsArgument.add(item.getQuantity());// 14
				itemRowDataAsArgument.add(item.getPromotions().toString());// 15
				itemRowDataAsArgument.add(item.getUnitPrice().getValue());// 16
				itemRowDataAsArgument.add(item.getUnitPrice().getCurrency());// 17
				if (item.getPromotionAmount() != null) {
					itemRowDataAsArgument.add(item.getPromotionAmount().getValue());// 18
					itemRowDataAsArgument.add(item.getPromotionAmount().getCurrency());// 19
				} else {
					itemRowDataAsArgument.add(0.00);// 18
					itemRowDataAsArgument.add(LiteralConstants.INR);// 19
				}

				itemRowDataAsArgument.add(item.isBuyable());// 20

				if (item.getTaxCharge() != null) {
					itemRowDataAsArgument.add(item.getTaxCharge().getValue());// 21
					itemRowDataAsArgument.add(item.getTaxCharge().getCurrency());// 22
				} else {
					itemRowDataAsArgument.add(0.00);// 21
					itemRowDataAsArgument.add(LiteralConstants.INR);// 22
				}

				itemRowDataAsArgument.add(item.isCodAvailable());// 23
				itemRowDataAsArgument.add(item.getGiftMessage());// 24
				itemRowDataAsArgument.add(item.isSubscribable());// 25
				itemRowDataAsArgument.add(item.getBasePrice().getValue());// 26
				itemRowDataAsArgument.add(item.getBasePrice().getCurrency());// 27
				itemRowDataAsArgument.add(item.getTotal().getValue());// 28
				itemRowDataAsArgument.add(item.getTotal().getCurrency());// 29
				itemRowDataAsArgument.add(item.getWarranty());// 30
				itemRowDataAsArgument.add(item.getTitle());// 31
				itemRowDataAsArgument.add(item.getVariantId());// 32
				itemRowDataAsArgument.add(StringUtils.getDateAsString(item.getMinDeliveryDate()));// 33
				itemRowDataAsArgument.add(StringUtils.getDateAsString(item.getDeliveryDate()));// 34
				itemRowDataAsArgument.add(item.getImageUrl());// 35
				itemRowDataAsArgument.add(item.getMaxAllowedQuantity());// 36
				if (item.getShippingCharge() != null) {
					itemRowDataAsArgument.add(item.getShippingCharge().getValue());// 37
					itemRowDataAsArgument.add(item.getShippingCharge().getCurrency());// 38
				} else {
					itemRowDataAsArgument.add(0.00);// 37
					itemRowDataAsArgument.add(LiteralConstants.INR);// 38
				}
				itemRowDataAsArgument.add(item.isPrimary());// 39
				itemRowDataAsArgument.add(item.getVariantStatus());// 40
				itemRowDataAsArgument.add(item.getCatalogId());// 41
				itemRowDataAsArgument.add(item.getMinAllowedQuantity());// 42
				itemRowDataAsArgument.add(item.getDispatchedQuantity());// 43
				itemRowDataAsArgument.add(item.getAcceptedQuantity());// 44
				itemRowDataAsArgument.add(item.getRejectedQuantity());// 45
				itemRowDataAsArgument.add(item.getReceivedQuantity());// 46
				itemRowDataAsArgument.add(item.getHsn_code());// 47
				itemRowDataAsArgument.add(item.getPdp_url());// 48
				if (item.isFrieght_intensive()) {
					itemRowDataAsArgument.add("Y");// 49
					pOrder.setFreightIntesive("Y");
				} else {
					itemRowDataAsArgument.add("N");// 49
				}
				itemRowDataAsArgument.add(pOrder.getOrderItems().get(i).getOffering_type());// 50
				itemRowDataAsArgument.add(pOrder.getOrderItems().get(i).getOffer_params().toString());// 51
				itemRowDataAsArgument.add(pOrder.getOrderItems().get(i).getSearch_data().toString());// 52
				itemRowDataAsArgument.add(pOrder.getOrderItems().get(i).getBilling_cycle());// 53

				if (pOrder.getContract().getStart_date() != null || pOrder.getContract().getEnd_date() != null) {
					itemRowDataAsArgument.add(StringUtils.getDateAsString(pOrder.getContract().getStart_date()));// 54
					itemRowDataAsArgument.add(StringUtils.getDateAsString(pOrder.getContract().getEnd_date()));// 55
				} else {
					itemRowDataAsArgument.add(StringUtils.getDateAsString(new Date()));// 54
					itemRowDataAsArgument.add(StringUtils.getDateAsString(new Date()));// 55
				}
				if (pOrder.getOrderItems().get(i).getRate_sheet() != null) {
					itemRowDataAsArgument.add(pOrder.getOrderItems().get(i).getRate_sheet().toString());// 56
				} else {
					itemRowDataAsArgument.add("");// 56
				}

				if (pOrder.getOrderItems().get(i).getOffering_type() != null && pOrder.getOrderItems().get(i)
						.getOffering_type().equals(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)) {
					// getting whole TPAPI json from market
					String TPAPI = ConfigReader.getProperty("TPAPI_URL") + pOrder.getOrderItems().get(i).getItemId();
					LOGGER.debug("Inside ::: " + WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES + " : TPAPI : "
							+ TPAPI);
					String TP = WebServiceUtil.getResponse(TPAPI, "", "", WorkflowConstants.REQUEST_TYPE_GET);
//					logger.debug("TP : " + TP);
					itemRowDataAsArgument.add(TP);// 57

					JSONObject lLogParams = new JSONObject();
					JSONArray lConsumableUnitFields = null;
					int billingFrequencyValue = 0;
					String billingFrequencyUnit = "";
					int aggregation_frequency_value = 0;
					String aggregation_frequency_unit = "";
					int logging_frequency_value = 0;
					String logging_frequency_unit = "";
					JSONObject tpapi_json = new JSONObject(TP);
					if (tpapi_json != null && tpapi_json.has(LiteralConstants.RESULT)) {
						JSONObject result = tpapi_json.getJSONObject(LiteralConstants.RESULT);
						boolean isFulfilmentRequired = false;
						if (result.has(LiteralConstants.SPECIFICATIONS)) {
							JSONObject specifications = result.getJSONObject(LiteralConstants.SPECIFICATIONS);
							if (specifications.has(LiteralConstants.IS_FULFILMENT_REQUIRED)) {
								itemRowDataAsArgument
										.add(String.valueOf(specifications.get(LiteralConstants.IS_FULFILMENT_REQUIRED)) != null
												? String.valueOf(specifications.get(LiteralConstants.IS_FULFILMENT_REQUIRED))
												: LiteralConstants.BOOLEAN_FALSE);// 58
								if (specifications.get(LiteralConstants.IS_FULFILMENT_REQUIRED) != null
										&& StringUtils.isNotBlank(specifications.getString(LiteralConstants.IS_FULFILMENT_REQUIRED)))
									isFulfilmentRequired = specifications.getBoolean(LiteralConstants.IS_FULFILMENT_REQUIRED);
							} else {
								itemRowDataAsArgument.add(LiteralConstants.BOOLEAN_FALSE);// 58
							}
							if (specifications.has(WorkflowConstants.QUANTITY_PARAMS)) {
								lLogParams.put(WorkflowConstants.QUANTITY_PARAMS, specifications.getJSONObject(WorkflowConstants.QUANTITY_PARAMS));
								if (specifications.has(WorkflowConstants.LOG_SHEET_PARAMS)) {
									lLogParams.put(WorkflowConstants.LOG_SHEET_PARAMS,
											specifications.getJSONObject(WorkflowConstants.LOG_SHEET_PARAMS));
								}
							} else {
								throw new SystemException("100", "quantity_params are not defined.");
							}
							if (specifications.has("log_sheet_config")) {
								JSONObject log_sheet_config = specifications.getJSONObject("log_sheet_config");
								if (log_sheet_config.has(LiteralConstants.LOG_LEVEL)) {
									log_level = log_sheet_config.getString(LiteralConstants.LOG_LEVEL);
									lOrderItemWiseLogLevelMap.put(pOrder.getOrderItems().get(i).getItemId(), log_level);
								}
								if (StringUtils.isNotBlank(log_level) && log_level.equalsIgnoreCase(WorkflowConstants.CONSUMABLE_UNIT)
										&& log_sheet_config.has(LiteralConstants.CONSUMABLE_UNIT_FIELDS)) {
									lConsumableUnitFields = log_sheet_config.getJSONArray(LiteralConstants.CONSUMABLE_UNIT_FIELDS);
									TpForItems.put(pOrder.getOrderItems().get(i).getItemId(),
											lConsumableUnitFields.toString());
								}

								if (isFulfilmentRequired && log_sheet_config.has("logging_frequency")
										&& log_sheet_config.has("aggregation_frequency")) {
									JSONObject aggregation_frequency = log_sheet_config
											.getJSONObject("aggregation_frequency");
									aggregation_frequency_value = aggregation_frequency.getInt(WorkflowConstants.VALUE);
									aggregation_frequency_unit = aggregation_frequency.getString("unit");
									JSONObject logging_frequency = log_sheet_config.getJSONObject("logging_frequency");
									logging_frequency_value = logging_frequency.getInt(WorkflowConstants.VALUE);
									logging_frequency_unit = logging_frequency.getString("unit");
								}
								if (isFulfilmentRequired
										&& pOrder.getOrderItems().get(i).getBillingCycleDetails() != null
										&& StringUtils.isNotBlank(
												pOrder.getOrderItems().get(i).getBillingCycleDetails().getUnit())
										&& pOrder.getOrderItems().get(i).getBillingCycleDetails().getValue() != 0) {
									billingFrequencyValue = pOrder.getOrderItems().get(i).getBillingCycleDetails()
											.getValue();
									billingFrequencyUnit = pOrder.getOrderItems().get(i).getBillingCycleDetails()
											.getUnit();
								}
							}
						}
					}
					if (logging_frequency_value != 0 && StringUtils.isNotBlank(logging_frequency_unit)
							&& aggregation_frequency_value != 0 && StringUtils.isNotBlank(aggregation_frequency_unit)
							&& !log_level.equals("")) {
						itemRowDataAsArgument.add(logging_frequency_value);// 59
						itemRowDataAsArgument.add(logging_frequency_unit);// 60
						itemRowDataAsArgument.add(aggregation_frequency_value);// 61
						itemRowDataAsArgument.add(aggregation_frequency_unit);// 62
						if (billingFrequencyValue != 0 && StringUtils.isNotBlank(billingFrequencyUnit)) {
							itemRowDataAsArgument.add(billingFrequencyValue);// 63
							itemRowDataAsArgument.add(billingFrequencyUnit);// 64
						} else {
							lVersion = WorkflowConstants.VERSION_1_0;
							itemRowDataAsArgument.add(0);// 63
							itemRowDataAsArgument.add("");// 64
						}
						itemRowDataAsArgument.add(log_level);// 65
						itemRowDataAsArgument.add(lLogParams.toString());// 66
						itemRowDataAsArgument
								.add(lConsumableUnitFields != null ? lConsumableUnitFields.toString() : "");// 67
						itemRowDataAsArgument.add(lVersion);// 68
						itemRowDataAsArgument.add(item.getProductCategoryId());// 69
						itemRowDataAsArgument.add(item.isDecimalQuantityEnabled());// 70
					} else {
//						new SystemException("100", "Log Sheet paramters are not configured properly");
						itemRowDataAsArgument.add(0);// 59
						itemRowDataAsArgument.add("");// 60
						itemRowDataAsArgument.add(0);// 61
						itemRowDataAsArgument.add("");// 62
						itemRowDataAsArgument.add(0);// 63
						itemRowDataAsArgument.add("");// 64
						itemRowDataAsArgument.add("");// 65
						itemRowDataAsArgument.add("");// 66
						itemRowDataAsArgument.add("");// 67
						lVersion = WorkflowConstants.VERSION_1_0;
						itemRowDataAsArgument.add(lVersion);// 68
						itemRowDataAsArgument.add(item.getProductCategoryId());// 69
						itemRowDataAsArgument.add(item.isDecimalQuantityEnabled());// 70
					}
				} else {
					itemRowDataAsArgument.add("");// 57
					itemRowDataAsArgument.add(LiteralConstants.BOOLEAN_FALSE);// 58
					itemRowDataAsArgument.add(0);// 59
					itemRowDataAsArgument.add("");// 60
					itemRowDataAsArgument.add(0);// 61
					itemRowDataAsArgument.add("");// 62
					itemRowDataAsArgument.add(0);// 63
					itemRowDataAsArgument.add("");// 64
					itemRowDataAsArgument.add("");// 65
					itemRowDataAsArgument.add("");// 66
					itemRowDataAsArgument.add("");// 67
					itemRowDataAsArgument.add(lVersion);// 68
					itemRowDataAsArgument.add(item.getProductCategoryId());// 69
					itemRowDataAsArgument.add(item.isDecimalQuantityEnabled());// 70
				}
				JSONObject lAdditionalDetailsJson = new JSONObject();
				lAdditionalDetailsJson.put(LiteralConstants.SKU_ID, item.getSkuId() != null ? item.getSkuId() : "-1");
				lAdditionalDetailsJson.put("uom", item.getUom() != null ? item.getUom() : "");
				lAdditionalDetailsJson.put(WorkflowConstants.IS_ICT_VARIANT, item.isIctVariant());
				//GEMFMT-1853
				if(item.getTenderGstData()!= null && item.getTenderGstData().getPercent().getCessRate()!=null 
						&& item.getTenderGstData().getPercent().getTaxRate()!=null && item.getTenderGstData().getPercent().getCessInQuantum()!=null) {
				lAdditionalDetailsJson.put(WorkflowConstants.TAX_RATE, item.getTenderGstData().getPercent().getTaxRate());
				lAdditionalDetailsJson.put(WorkflowConstants.CESS_RATE, item.getTenderGstData().getPercent().getCessRate());
				lAdditionalDetailsJson.put(WorkflowConstants.CESS_IN_QUANTUM, item.getTenderGstData().getPercent().getCessInQuantum());
				}
				//GEMFMT-1853
				if (StringUtils.isNotEmpty(item.getPaymentPlans())) {
					JSONArray lUpdatedPaymentPlanJsonArray = new JSONArray();
					for (PaymentPlan paymentPlan : item.getPaymentPlans()) {
						JSONObject lFilterJson = new JSONObject();
						lFilterJson.put(LiteralConstants.STAGE, paymentPlan.getStage());
						lFilterJson.put("mode", paymentPlan.getMode());
						lFilterJson.put(LiteralConstants.PERCENTAGE, paymentPlan.getPercentage());
						lUpdatedPaymentPlanJsonArray.put(lFilterJson);
					}
					lAdditionalDetailsJson.put(LiteralConstants.PAYMENT_PLAN, lUpdatedPaymentPlanJsonArray);
				}
				if (item.getTotalBaseCost() != null) {
					JSONObject lTotalBaseCost = new JSONObject();
					lTotalBaseCost.put(WorkflowConstants.CURRENCY, LiteralConstants.INR);
					lTotalBaseCost.put(WorkflowConstants.VALUE, item.getTotalBaseCost());
					lAdditionalDetailsJson.put(LiteralConstants.TOTAL_BASE_COST, lTotalBaseCost);
				}
				if (item.getAddonPrice() != null)
					lAdditionalDetailsJson.put(LiteralConstants.ADDON_PRICE, new JSONObject(item.getAddonPrice().toString()));
				if (item.getPvcEnable() != null && !item.getPvcEnable().isJsonNull())
					lAdditionalDetailsJson.put(LiteralConstants.PVC_ENABLE, new JSONObject(item.getPvcEnable().toString()));
				if (item.getInvoicingParam() != null && !item.getInvoicingParam().isJsonNull())
					lAdditionalDetailsJson.put(LiteralConstants.INVOICING_PARAM, new JSONObject(item.getInvoicingParam().toString()));
				
				//uber changes
				lAdditionalDetailsJson.put(LiteralConstants.IS_SPOT_HIRING_ITEM, item.isSpotHiringItem());
				
				itemRowDataAsArgument.add(lAdditionalDetailsJson.toString());
				itemRowDataAsArgument.add("{}");
				itemDataAsArgumentList.add(itemRowDataAsArgument);
				lOrderItemWiseVersionLevelMap.put(pOrder.getOrderItems().get(i).getItemId(), lVersion);
			}

			int[] numberOfitems = lMDataAccessObject.batchExecution(lStrInsertOrderItem, itemDataAsArgumentList);

			for (int lInsertedItemIndex : numberOfitems) {
				if (lInsertedItemIndex == 0) {
					SystemException excOrderItemtable = new SystemException("902", "");
					systemException.addException(excOrderItemtable);
					break;
				}
			}

			lBuyer.setContract(new Contract());
			lBuyer.getContract().setNumber(pOrder.getContract().getNumber());

			List lBuyerParamList = new ArrayList();
			lBuyerParamList.add(lBuyer.getArxUserId());
			lBuyerParamList.add(lBuyer.getPostId());
			lBuyerParamList.add(pOrder.getContract().getNumber());
			lBuyerParamList.add(lBuyer.getName());
			lBuyerParamList.add(lBuyer.getNickName());
			lBuyerParamList.add(lBuyer.getMobile());
			lBuyerParamList.add(lBuyer.getZip());
			lBuyerParamList.add(lBuyer.getEmail());
			lBuyerParamList.add(lBuyer.getLandline());
			lBuyerParamList.add(lBuyer.getCountry());
			lBuyerParamList.add(lBuyer.getState());
			lBuyerParamList.add(lBuyer.getAddress());
			lBuyerParamList.add(lBuyer.getLandmark());
			lBuyerParamList.add(lBuyer.getCity());
			lBuyerParamList.add(lBuyer.getBankAccountNo());
			lBuyerParamList.add(lBuyer.getIFSCCode());
			lBuyerParamList.add(lBuyer.getGstin());
			lBuyerParamList.add(lBuyer.getOrganizationName());
			lBuyerParamList.add(lBuyer.getDepartmentName());
			lBuyerParamList.add(lBuyer.getBuyerParentId());
			lBuyerParamList.add(lBuyer.getBuyerOfficeZone());
			lBuyerParamList.add(lBuyer.getBuyerMinistry());
			if(lBuyer.getBuyerRating() !=null && lBuyer.getBuyerRating().getCrac70Status() !=null)
			lBuyerParamList.add(lBuyer.getBuyerRating().getCrac70Status());
			else
			lBuyerParamList.add("-1");	
			lBuyerParamList.add("-1");
			lBuyerParamList.add(lBuyer.getBuyerDesignation());
			lBuyerParamList.add(lBuyer.getIsCpse());
			lQueryStatus = lMDataAccessObject.executeUpdate(lStrInsertBuyer, lBuyerParamList);

			if (lQueryStatus == 0) {
				SystemException excBuyertable = new SystemException("903", "");
				systemException.addException(excBuyertable);
			}

			List sellerDataAsArgument = new ArrayList();
			sellerDataAsArgument.add(lSeller.getArx_seller_id());
			sellerDataAsArgument.add(pOrder.getContract().getNumber());
			sellerDataAsArgument.add(lSeller.getName());
			sellerDataAsArgument.add(lSeller.getNickName());
			sellerDataAsArgument.add(lSeller.getMobile());
			sellerDataAsArgument.add(lSeller.getZip());
			sellerDataAsArgument.add(lSeller.getEmail());
			sellerDataAsArgument.add(lSeller.getLandline());
			sellerDataAsArgument.add(lSeller.getCountry());
			sellerDataAsArgument.add(lSeller.getState());
			sellerDataAsArgument.add(lSeller.getAddress());
			sellerDataAsArgument.add(lSeller.getLandmark());
			sellerDataAsArgument.add(lSeller.getCity());
			sellerDataAsArgument.add(lSeller.getBankAccountNo());
			sellerDataAsArgument.add(lSeller.getIFSCCode());
			sellerDataAsArgument.add(lSeller.getGSTIN());
			sellerDataAsArgument.add(lSeller.getOrganizationId());
			sellerDataAsArgument.add(lSeller.getOrganizationName());
			sellerDataAsArgument.add(lSeller.getOrderTransactionEbgEnabled());
			sellerDataAsArgument.add(lSeller.getIsExemptedFromTransactionCharges());
			sellerDataAsArgument.add(String.valueOf(lSeller.isIs_msme_verified()));
			sellerDataAsArgument.add(String.valueOf(lSeller.isStartupVerified()));
			sellerDataAsArgument.add(lSeller.getSecondarySellerDetails().toString());
			sellerDataAsArgument.add(lSeller.getPanNumber());
			sellerDataAsArgument.add(lSeller.getIsPanVerified());
			sellerDataAsArgument.add(lSeller.getIsCpse());

			int numberOfSellerInsert = lMDataAccessObject.executeUpdate(lStrInsertSeller, sellerDataAsArgument);

			if (numberOfSellerInsert == 0) {
				SystemException excSellertable = new SystemException("904", "");
				systemException.addException(excSellertable);
			}

			List<Consignee> consignees = pOrder.getConsignees();

			List<List> lstParamsConsignees = new ArrayList<List>();
			List<Object> lListParamShipment = new ArrayList<>();
			List<List> lstParamsShipmentItem = new ArrayList<List>();
			Consignee lConsignee = null;
			List<Object> lListParamConsignee = null;
			
//			int n = 0;// using for setting the slot in consumable unit data while shipment item iteration 
			for (int i = 0; i < consignees.size(); i++) {
				lListParamConsignee = new ArrayList<>();
				lConsignee = consignees.get(i);
				lListParamConsignee.add(lConsignee.getArx_user_id());
				lListParamConsignee.add(consignees.get(i).getPost_id());
				lListParamConsignee.add(pOrder.getContract().getNumber());
				lListParamConsignee.add(lConsignee.getShipping_address().getName());
				lListParamConsignee.add(lConsignee.getShipping_address().getEmail());
				lListParamConsignee.add(lConsignee.getShipping_address().getNickName());
				lListParamConsignee.add(lConsignee.getShipping_address().getAddress());
				lListParamConsignee.add(lConsignee.getShipping_address().getArea());
				lListParamConsignee.add(lConsignee.getShipping_address().getCity());
				lListParamConsignee.add(lConsignee.getShipping_address().getState());
				lListParamConsignee.add(lConsignee.getShipping_address().getZip());
				lListParamConsignee.add(lConsignee.getShipping_address().getCountry());
				lListParamConsignee.add(lConsignee.getShipping_address().getLandmark());
				lListParamConsignee.add(lConsignee.getShipping_address().getLandline());
				lListParamConsignee.add(lConsignee.getShipping_address().getMobile());
				lListParamConsignee.add(lConsignee.getGstin());
				lListParamConsignee.add("{}");
				lstParamsConsignees.add(lListParamConsignee);

				lListParamShipment.add(lConsignee.getPost_id());
				lListParamShipment.add(lConsignee.getArx_user_id());
				lListParamShipment.add(pOrder.getContract().getNumber());
				lListParamShipment.add("-1");
				lListParamShipment.add("");// lShipment.getGemInvoiceNo()
				lListParamShipment.add("");// lShipment.getSellerInvoiceNo()
				lListParamShipment.add(new SimpleDateFormat(WorkflowConstants.DATE_FORMAT)
						.format(Calendar.getInstance().getTime()).toString());// lShipment.getInvoiceDate()
				lListParamShipment.add("");// lShipment.getDispatchMode()
				lListParamShipment.add("");// lShipment.getTracking_code()
				lListParamShipment.add(new SimpleDateFormat(WorkflowConstants.DATE_FORMAT)
						.format(Calendar.getInstance().getTime()).toString());// lShipment.getReceivedDateTime()

				lListParamShipment.add(0.00);
				lListParamShipment.add(LiteralConstants.INR);

				lListParamShipment.add("");
				lListParamShipment.add(WfStageConstants.SHIPMENT_CREATED);
				lListParamShipment.add(WfStageConstants.SHIPMENT_CREATED);
				lListParamShipment.add(WfStageConstants.SHIPMENT_CREATED);
				lListParamShipment.add(WorkflowConstants.GEM_SHIPMENT_PROCESS);
				lListParamShipment.add("Shipment Created");
				lListParamShipment.add("Shipment Created");
				lListParamShipment.add("{}");

				int keyAsShipmentNumber = lMDataAccessObject.executeUpdateWithAutoGeneratedKeys(lStrInsertShipment,
						lListParamShipment);
				
				lListParamShipment.clear();

				// PreparedStatement lPreparedStatement =
				// lMDataAccessObject.getConnection().prepareStatement(lStrInsertShipment,
				// Statement.RETURN_GENERATED_KEYS);
				if (keyAsShipmentNumber == 0) {
					LOGGER.debug("New Shipment Added to DB :: " + lListParamShipment.toString());
					SystemException excShipmenttable = new SystemException("905", "");
					systemException.addException(excShipmenttable);
					break;
				}

				List<List> lListShipmentItem = new ArrayList<List>();
				List<List> lListDeliverySlot = new ArrayList<List>();
				for (int j = 0; j < consignees.get(i).getOrder_items().size(); j++) {
					OrderItem itemInput = consignees.get(i).getOrder_items().get(j);
					OrderItem lOrderItemDetail = lOrderItems.get(itemInput.getItemId());
					Amount lItemUnitPrice = lOrderItemDetail.getUnitPrice();
					int lShipmentItemQuantity = itemInput.getQuantity();
					String lHSNCode = lOrderItemDetail.getHsn_code();
					BigDecimal lShipmentItemTotalPrice = lItemUnitPrice.getValue()
							.multiply(new BigDecimal(lShipmentItemQuantity));
					JsonElement service_params = itemInput.getService_params();
					String rate_sheet_item_id = itemInput.getRate_sheet_item_id();

					List lShipmentItem = new ArrayList();
					lShipmentItem.add(itemInput.getItemId());
					lShipmentItem.add(keyAsShipmentNumber);
					lShipmentItem.add(itemInput.getQuantity());
					lShipmentItem.add(lItemUnitPrice.getValue());
					lShipmentItem.add(lItemUnitPrice.getCurrency());
					lShipmentItem.add(lShipmentItemTotalPrice);
					lShipmentItem.add(lItemUnitPrice.getCurrency());
					lShipmentItem.add(lHSNCode);
					lShipmentItem.add(StringUtils.getDateAsString(itemInput.getDelivery_date()));
					lShipmentItem.add(itemInput.getOffering_type());
					if (lOrderItemDetail.isFrieght_intensive()) {
						lShipmentItem.add("Y");
					} else {
						lShipmentItem.add("N");
					}
					if (service_params != null) {
						lShipmentItem.add(service_params.toString());
					} else {
						lShipmentItem.add("");
					}
					if (rate_sheet_item_id != null) {
						lShipmentItem.add(rate_sheet_item_id);
					} else {
						lShipmentItem.add("");
					}
					JSONObject lAdditionalDetailsJson = new JSONObject();
					if (itemInput.getTotalBaseCost() != null) {
						JSONObject lTotalBaseCost = new JSONObject();
						lTotalBaseCost.put(WorkflowConstants.CURRENCY, LiteralConstants.INR);
						lTotalBaseCost.put(WorkflowConstants.VALUE, itemInput.getTotalBaseCost());
						lAdditionalDetailsJson.put(LiteralConstants.TOTAL_BASE_COST, lTotalBaseCost);
					}
					if (itemInput.getAddonPrice() != null)
						lAdditionalDetailsJson.put(LiteralConstants.ADDON_PRICE, new JSONObject(itemInput.getAddonPrice().toString()));
					lShipmentItem.add(lAdditionalDetailsJson.toString());
					lShipmentItem.add("{}");
					lListShipmentItem.add(lShipmentItem);

					if (StringUtils.isNotBlank(lOrderItemWiseLogLevelMap.get(itemInput.getItemId()))
							&& lOrderItemWiseLogLevelMap.get(itemInput.getItemId())
									.equalsIgnoreCase(WorkflowConstants.CONSUMABLE_UNIT)
							&& StringUtils.isNotBlank(lOrderItemWiseVersionLevelMap.get(itemInput.getItemId()))
							&& lOrderItemWiseVersionLevelMap.get(itemInput.getItemId())
									.equalsIgnoreCase(WorkflowConstants.VERSION_2_0)
							&& StringUtils.isNotBlank(ConfigReader.getProperty(LiteralConstants.LOGGING_ENABLED))
							&& ConfigReader.getProperty(LiteralConstants.LOGGING_ENABLED).equalsIgnoreCase("YES")) {
						for (int n = 0; n < itemInput.getQuantity(); n++) {
							ConsumableUnitData consumableUnitData = new ConsumableUnitData();
							consumableUnitData.setContract_number(pOrder.getContract().getNumber());
							consumableUnitData.setOrder_item_id(itemInput.getItemId());
							consumableUnitData.setConsignee_arx_id(consignees.get(i).getArx_user_id());
							consumableUnitData.setSlot("Resource-" + (n + 1));
							JSONArray consumableArray = new JSONArray(TpForItems.get(itemInput.getItemId()));
							JSONObject consumableArrayWithDefaultValue = JSONUtility
									.getConsumableUnitDataWithdefaultValue(consumableArray);
							consumableUnitData.setConsumable_unit_fields_data(
									new JsonParser().parse(consumableArrayWithDefaultValue.toString()));
							consumableUnitData.set_is_active(LiteralConstants.BOOLEAN_TRUE);
							consumableUnitData.setIs_approved(LiteralConstants.BOOLEAN_TRUE);
							consumableUnitData.setWfStage(WorkflowConstants.AUTO_CREATED);
							consumableUnitData.setWfStatus(WorkflowConstants.AUTO_CREATED);

							createConsumableUnitData(consumableUnitData);
						}
					}
					if (pOrder.getAllowSlotInvoicing() != null && pOrder.getAllowSlotInvoicing()) {
						List<OrderDeliverySlotDetails> deliverySlots = itemInput.getDeliverySlots();
						List lDeliverySlot = new ArrayList<>();
						for (OrderDeliverySlotDetails deliverySlot : deliverySlots) {
							lDeliverySlot.add(pOrder.getContract().getNumber());
							lDeliverySlot.add(itemInput.getItemId());
							lDeliverySlot.add(consignees.get(i).getArx_user_id());
							lDeliverySlot.add(consignees.get(i).getPost_id());
							lDeliverySlot.add(deliverySlot.getSlotId());
							lDeliverySlot.add(deliverySlot.getQuantity());
							lDeliverySlot.add(StringUtils.getDateAsString(deliverySlot.getMinDeliveryDate()));
							lDeliverySlot.add(StringUtils.getDateAsString(deliverySlot.getMaxDeliveryDate()));
							lDeliverySlot.add("Y");
							lListDeliverySlot.add(lDeliverySlot);
							lDeliverySlot = new ArrayList<>();
						}
					}
				}

				int[] shipmentItem = lMDataAccessObject.batchExecution(lStrInsertShipmentItem, lListShipmentItem);
				for (int k : shipmentItem) {
					if (k == 0) {
						LOGGER.debug("New Shipment Added to DB :: " + lListParamShipment.toString());
						SystemException excShipmentItemtable = new SystemException("906", "");
						systemException.addException(excShipmentItemtable);
						break;
					}
					LoggerUtility.printDebugLog(LOGGER, "New Shipment Item addded in ShipmentItem :: %s", lListShipmentItem.toString());
				}
				if (lListDeliverySlot.size() > 0) {
					int[] deliverySlots = lMDataAccessObject.batchExecution(lStrInsertOrderDeliverySlot,
							lListDeliverySlot);
					for (int k : deliverySlots) {
						if (k == 0) {
							LOGGER.debug("New Delivery slot Added to DB :: " + lListDeliverySlot.toString());
							SystemException excOrderDeliverySlotTable = new SystemException("906", "");
							systemException.addException(excOrderDeliverySlotTable);
							break;
						}
						LoggerUtility.printDebugLog(LOGGER, "New Delivery slot Added in OrderDeliverySlotDetails :: %s", lListDeliverySlot.toString());
					}
				}
			}

			int[] numberOfConsigneeAddedInDB = lMDataAccessObject.batchExecution(lStrInsertConsignee,
					lstParamsConsignees);
			for (int l : numberOfConsigneeAddedInDB) {
				if (l == 0) {
					SystemException excConsigneetable = new SystemException("907", "");
					systemException.addException(excConsigneetable);
					break;
				}
				LoggerUtility.printDebugLog(LOGGER, "Consignee Added to Db ::  %s", lstParamsConsignees.toString());
			}
			response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			response.put(WorkflowConstants.RESPONSE_MESSAGE, "Order saved successfully");
			response.put(LiteralConstants.ORDER_NO_1, pOrder.getNumber());

			lTransactionManager.commit();

			LoggerUtility.printDebugLog(LOGGER, "In createOrder : lTransactionManager.commit() ");
		} catch (SQLException e) {
			response.put(LiteralConstants.ORDER_NO_1, pOrder.getContract().getNumber());
			response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			response.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("SQLException in createOrder :: ", e);
		} catch (Exception e) {
			response.put(LiteralConstants.ORDER_NO_1, pOrder.getContract().getNumber());
			response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			response.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			if (e instanceof SystemException) {
				SystemException lSystemException = (SystemException) e;
				if (lSystemException.getListException() != null) {
					response.put(LiteralConstants.ERRORS, SystemException.getListException(lSystemException));
				} else {
					JSONArray lResponse = new JSONArray();
					JSONObject lErrorJsonObject = new JSONObject();
					lErrorJsonObject.put("errorCode", lSystemException.getErrorCode());
					lErrorJsonObject.put(LiteralConstants.MESSAGE, lSystemException.getMessage());
					lResponse.put(lErrorJsonObject);
					response.put(LiteralConstants.ERRORS, lResponse);
				}
			}
			LOGGER.fatal("Exception in createOrder :: ", e);
		} finally {
			try {
				lTransactionManager.rollback();
			} catch (Exception e) {
				LOGGER.fatal("Failed to rollback transaction in create order", e);
			}
			try {
				String insertOrderTracking = QueryHelper.getQueryByName("insert_into_orderTracking");
				List<String> lOrderTrackingParam = new ArrayList<String>();
				lOrderTrackingParam.add(pOrder.getContract().getNumber());
				lOrderTrackingParam.add(pJsonOrder);
				lOrderTrackingParam.add(response.toString());
				lOrderTrackingParam.add(response.getString(WorkflowConstants.RESPONSE_CODE));
				lMDataAccessObject.executeUpdate(insertOrderTracking, lOrderTrackingParam);

				long finish = System.currentTimeMillis();
				long timeElapsed = finish - start;
				LOGGER.fatal("createOrder ended total time taken " + timeElapsed + " ms, for order "
						+ pOrder.getContract().getNumber());
			} catch (Exception m) {

			}
			try {
				if (lConnection != null) {
					lConnection.close();
					lConnection = null;
					lMDataAccessObject.setConnection(null);
				}
			} catch (Exception e) {
				LOGGER.fatal("Exception in createOrder :: ", e);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving createOrder :: response :: %s", response.toString());
		return response;
	}

	private void setAmcTcFlags(Order pOrder, String pSellerPanNumber, String pIsCpseSeller, String pIsCpseBuyer,
			Date pAmcStartDate, String pIsSellerExemptedForTc) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering setAmcTcFlags:: contractNumber: %s :: pan_number:: %s ::isCpseSeller :: %s:: isCpseBuyer :: %s :: pIsSellerExemptedForTc:: %s",
				pOrder.getNumber(), pSellerPanNumber, pIsCpseSeller, pIsCpseBuyer, pIsSellerExemptedForTc);
		BigDecimal lAmcLimit = new BigDecimal(ConfigReader.getProperty(LiteralConstants.AMC_LIMIT));
		BigDecimal lTcLimitForFy = new BigDecimal(ConfigReader.getProperty(LiteralConstants.FY_TRANSACTION_CUT_CHARGE_LIMIT));
		String lFinancialYear = DateUtility.getFinancialYearWithoutDate();
		IRevenueService lIRevenueService = new RevenueServiceImpl();
		boolean isSellerPaidAmc = lIRevenueService.isSellerPaidAmc(pSellerPanNumber, lFinancialYear);
		Order lAmendedOrder = null;
		if (pOrder.getAmendment() != null && pOrder.getAmendment().getAmended_purchase_number() != null
				&& !pOrder.getAmendment().getAmended_purchase_number().equals("-1")) {
			lAmendedOrder = this.getOrder(pOrder.getAmendment().getAmended_purchase_number());
		}

		if (pIsCpseBuyer.equalsIgnoreCase("1") && pIsCpseSeller.equalsIgnoreCase("1")) {
			pOrder.setIsSlabWiseTcApplicable("N");
			pOrder.setIsTcOrAmcPaymentRequired("N");
		} else if (pIsSellerExemptedForTc.equalsIgnoreCase(WorkflowConstants.GEM_No) && !lIRevenueService.isExemptedFromTc(pOrder)
				&& (lAmendedOrder == null || lAmendedOrder.getCreateOn().after(pAmcStartDate))
				&& (null != pOrder.getCreateOn() && pOrder.getCreateOn().after(pAmcStartDate))
				&& pOrder.getIsEligibleForPayment().equalsIgnoreCase("N")) {
			BigDecimal lAmcAndTcTotalLimit = lAmcLimit.add(lTcLimitForFy).setScale(2, BigDecimal.ROUND_HALF_EVEN);
			BigDecimal lTotalInCurrentFy = new BigDecimal(
					lIRevenueService.getOrderTotalForCurrentFinancialYear(pSellerPanNumber, lFinancialYear))
					.add(pOrder.getTotal().getValue());
			if (pOrder.getAmendment().getAmendment_type()
					.equalsIgnoreCase(WorkflowConstants.AMENDMENT_TYPE_DELIVERY_DATE_EXTENSION)) {
				pOrder.setIsTcOrAmcPaymentRequired("N");
			} else if (pOrder.getAmendment().getAmendment_type()
					.equalsIgnoreCase(WorkflowConstants.AMENDMENT_TYPE_QUANTITY_INCREASE)
					|| pOrder.getAmendment().getAmendment_type()
							.equalsIgnoreCase(WorkflowConstants.AMENDMENT_TYPE_SERVICE_QUANTITY_INCREASE)
					|| pOrder.getAmendment().getAmendment_type()
							.equalsIgnoreCase(WorkflowConstants.AMENDMENT_TYPE_CONTRACT_EXTENSION)) {
				BigDecimal lAmendedAndCurrentTotal = lAmendedOrder.getTotal().getValue()
						.add(pOrder.getTotal().getValue());
				if ((!isSellerPaidAmc && (lTotalInCurrentFy.compareTo(lAmcLimit) > -1
						|| lTotalInCurrentFy.compareTo(lAmcAndTcTotalLimit) > -1))
						|| (isSellerPaidAmc && lAmendedAndCurrentTotal.compareTo(lTcLimitForFy) > -1)) {
					pOrder.setIsTcOrAmcPaymentRequired("Y");
				}
			} else if (!isSellerPaidAmc
					&& (lTotalInCurrentFy.compareTo(lAmcLimit) > -1
							|| lTotalInCurrentFy.compareTo(lAmcAndTcTotalLimit) > -1)) {
				pOrder.setIsTcOrAmcPaymentRequired("Y");
			} else if (isSellerPaidAmc && (pOrder.getTotal().getValue().compareTo(lTcLimitForFy)> -1)) {
				pOrder.setIsTcOrAmcPaymentRequired("Y");
			} else {
				pOrder.setIsTcOrAmcPaymentRequired("N");
			}
			pOrder.setIsSlabWiseTcApplicable("Y");
		} else {
			BigDecimal lTransactionCutChargeLimit = new BigDecimal(
					ConfigReader.getProperty(LiteralConstants.TRANSACTION_CUT_CHARGE_LIMIT));
			if (pOrder.getTotal().getValue().compareTo(lTransactionCutChargeLimit) > -1) {
				pOrder.setIsTcOrAmcPaymentRequired("Y");
			} else {
				pOrder.setIsTcOrAmcPaymentRequired("N");
			}
			if (!pOrder.getAmendment().getAmended_purchase_number().equals("-1")) {
				if (pOrder.getAmendment().getAmendment_type()
						.equalsIgnoreCase(WorkflowConstants.AMENDMENT_TYPE_DELIVERY_DATE_EXTENSION)) {
					pOrder.setIsTcOrAmcPaymentRequired("N");
				} else if (pOrder.getAmendment().getAmendment_type()
						.equalsIgnoreCase(WorkflowConstants.AMENDMENT_TYPE_QUANTITY_INCREASE)) {
					try {
						BigDecimal lNewTotal = lAmendedOrder.getTotal().getValue().add(pOrder.getTotal().getValue());
						if (lNewTotal.compareTo(lTransactionCutChargeLimit) > 0) {
							pOrder.setIsTransactionChargesRequired("Y");
						}
					} catch (Exception e) {
						LOGGER.fatal("Exception in setAmcTcFlags : isTransactionChangesRequired : ", e);
					}
				}
			}
			pOrder.setIsSlabWiseTcApplicable("N");
		}
		
		LoggerUtility.printDebugLog(LOGGER, "Leaving setAmcTcFalgs: pOrder:: %s", pOrder);
	}

	@Override
	public JSONObject updateOrder(Order pOrder) throws SystemException {
		JSONObject lResponse = new JSONObject();
		Connection lConnection = null;
		try {
			ServiceUtil lServiceUtil = ServiceUtil.getInstance();
			lConnection = lServiceUtil.getConnection();

			lResponse = this.updateOrder(pOrder, lConnection);

		} catch (Exception e) {
			throw new SystemException("100", e);
		} finally {
			try {
				if (lConnection != null) {
					lConnection.close();
					lConnection = null;
				}
			} catch (Exception e) {
				LOGGER.fatal("Exception in updateOrder while closing connection ", e);
			}
		}

		return lResponse;
	}

	@SuppressWarnings("unchecked")
	public JSONObject updateOrder(Order pOrder, Connection pConnnection) throws SystemException, JSONException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in updateOrder :: pOrder :: " + pOrder);

		JSONObject lResponse = new JSONObject();
		LMDataAccessObject dataAccessObject = new LMDataAccessObject();
		dataAccessObject.setConnection(pConnnection);
		try {
			String lQueryUpdateOrder = QueryHelper.getQueryByName("updateOrder");
			List lUpdatePram = new ArrayList();
			lUpdatePram.add(StringUtils.getDateAsString(pOrder.getConfirmedAt()));
			lUpdatePram.add(pOrder.getStatus());
			lUpdatePram.add(pOrder.getEmail());
			lUpdatePram.add(pOrder.getMaxDeliveryDate());
			lUpdatePram.add("");
			lUpdatePram.add(pOrder.getPhoneNumber());
			if (pOrder.getPromotionAmount() != null) {
				lUpdatePram.add(pOrder.getPromotionAmount().getValue());
				lUpdatePram.add(pOrder.getPromotionAmount().getCurrency());
			} else {
				lUpdatePram.add(0.00);
				lUpdatePram.add(LiteralConstants.INR);
			}
			lUpdatePram.add(pOrder.getSiteStatus());
			lUpdatePram.add(pOrder.isSubscriptionPaymentPurchase());
			lUpdatePram.add(pOrder.getInstructions());
			lUpdatePram.add(pOrder.getTotal().getValue());
			lUpdatePram.add(pOrder.getTotal().getCurrency());
			lUpdatePram.add(pOrder.getMinDeliveryDate());
			lUpdatePram.add(pOrder.getDeliveryDate());
			lUpdatePram.add("");
			if (pOrder.getShippingCharge() != null) {
				lUpdatePram.add(pOrder.getShippingCharge().getValue());
				lUpdatePram.add(pOrder.getShippingCharge().getCurrency());
			} else {
				lUpdatePram.add(0.00);
				lUpdatePram.add(LiteralConstants.INR);
			}
			lUpdatePram.add(pOrder.getTotalQuantity());
			lUpdatePram.add(pOrder.getBuying_mode());
			lUpdatePram.add(pOrder.getComments());
			lUpdatePram.add(pOrder.getDemandId());
			lUpdatePram.add(pOrder.getDemand().getNumber());
			lUpdatePram.add(pOrder.getDemand().getCreated_at());
			lUpdatePram.add(pOrder.getDdoId());
			lUpdatePram.add(pOrder.getDdoCode());
			lUpdatePram.add(pOrder.getPurchaseId());
			lUpdatePram.add(pOrder.getPayAuthorityId());
			lUpdatePram.add(pOrder.getPaymentFlag());
			lUpdatePram.add(pOrder.getExtensionDate());
			lUpdatePram.add(StringUtils.getDateAsString(pOrder.getRejectionDate()));
			lUpdatePram.add(pOrder.getRejectionReason());
			lUpdatePram.add(pOrder.getWfStage());
			lUpdatePram.add(pOrder.getWfStatus());
			lUpdatePram.add(pOrder.getWfAction());
			lUpdatePram.add(pOrder.getStageCaption());
			lUpdatePram.add(pOrder.getStatusCaption());
			lUpdatePram.add(pOrder.getProject());
			lUpdatePram.add(StringUtils.getDateAsString(pOrder.getCreateOn()));
			lUpdatePram.add(StringUtils.getDateAsString(new Date()));
			lUpdatePram.add(pOrder.getMakerId());
			lUpdatePram.add(pOrder.getCheckerId());
			if (StringUtils.isNotBlank(pOrder.getWfStage()) && StringUtils.isNotBlank(pOrder.getWfStatus())
					&& pOrder.getWfStage().equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_ACCEPTED)
					&& pOrder.getWfStatus().equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_ACCEPTED)
					&& pOrder.getAcceptanceDate() == null) {
				pOrder.setAcceptanceDate(new Date());
			}
			lUpdatePram.add(StringUtils.getDateAsString(pOrder.getAcceptanceDate()));
			lUpdatePram.add(pOrder.getPaymentId());
			lUpdatePram.add(pOrder.getPaymentTransactionCharge());
			lUpdatePram.add(StringUtils.getDateAsString(pOrder.getBuyerCancellationrequestDate()));
			lUpdatePram.add(pOrder.getIsBidEpbgEnable());
			lUpdatePram.add(pOrder.getAmendment().getAmended_purchase_number());
			lUpdatePram.add(pOrder.getAmendment().getOriginalContractUrl());
			lUpdatePram.add(pOrder.getNewContractEndDate());
			lUpdatePram.add(pOrder.getContract().getEnd_date());
			lUpdatePram.add(pOrder.getAdditionalDetails());
			lUpdatePram.add(pOrder.getReason());
			lUpdatePram.add(StringUtils.getDateAsString(pOrder.getCancellationAcceptanceDate()));//GEMFMT-2547
			lUpdatePram.add(pOrder.getNumber());
			
			int isUpdateOrder = dataAccessObject.executeUpdate(lQueryUpdateOrder, lUpdatePram);
			if (isUpdateOrder == 0) {
				throw new SystemException("909", "");
			}
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order saved successfully");
			lResponse.put(LiteralConstants.ORDER_NO_1, pOrder.getNumber());
		} catch (SQLException e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("SQLException in updateOrder :: ", e);
			throw new SystemException(MessageConstants.SYS_SQL_EXCEPTION, e);
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("Exception in updateOrder :: ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("leaving updateOrder :: lResponse :: " + lResponse);

		return lResponse;
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	public void updateOrderItems(Order pOrder) throws SystemException {
		List<List> lstOrderItems = new ArrayList<List>();
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		try {
			String lStrQueryUpdateOrderItem = QueryHelper.getQueryByName("update_order_item_quantity");
			for (int i = 0; i < pOrder.getOrderItems().size(); i++) {
				List lstOrderItem = new ArrayList();
				OrderItem lOrderItem = pOrder.getOrderItems().get(i);
				lstOrderItem.add(lOrderItem.getDispatchedQuantity());
				lstOrderItem.add(lOrderItem.getAcceptedQuantity());
				lstOrderItem.add(lOrderItem.getRejectedQuantity());
				lstOrderItem.add(lOrderItem.getReceivedQuantity());
				lstOrderItem.add(lOrderItem.getItemId());
				lstOrderItem.add(pOrder.getContract().getNumber());
				lstOrderItems.add(lstOrderItem);
			}
			int[] numberOfitems = lMDataAccessObject.batchExecution(lStrQueryUpdateOrderItem, lstOrderItems);
			for (int j : numberOfitems) {
				if (j == 0)
					throw new SystemException("910", "");
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in updateOrderItems : ", e);
			throw new SystemException("910", "");
		}
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	public void updateOrderItem(OrderItem pOrderItem) throws Exception {
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		String lUpdateOrderItemQuery = "update `orderitem` set `isServiceStarted` = ? where `id` = ? and `contract_number` = ?";
		List lInputParamList = new ArrayList<>();
		lInputParamList.add(pOrderItem.isServiceStarted());
		lInputParamList.add(pOrderItem.getItemId());
		lInputParamList.add(pOrderItem.getContractNumber());
		int lUpdateOrderItem = lmDataAccessObject.executeUpdate(lUpdateOrderItemQuery, lInputParamList);
		if (lUpdateOrderItem == 0)
			throw new SystemException("924", "");
	}

	public Order getOrder(String contractNumber) throws SystemException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getOrder :: contractNumber :: " + contractNumber);
		}
		Order lOrder = fetchOrderfromDB(contractNumber);
		return lOrder;
	}

	public JSONObject getOrderJson(String pOrderDetails) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getOrder :: pOrderDetails :: %s", pOrderDetails);
		JSONObject lResponse = new JSONObject();
		if (pOrderDetails != null) {
			try {
				JSONObject inputObj = new JSONObject(pOrderDetails);
				String orderNo = inputObj.getString(WorkflowConstants.NUMBER);
				if (!orderNo.equalsIgnoreCase("")) {
					Order obj = fetchOrderfromDB(orderNo);
					if (obj != null) {
						String orderStr = StringUtils.convertEntityToJson(obj, Order.class);
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(LiteralConstants.DATA, orderStr);
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order id not found");
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Please send order id");
				}
			} catch (JSONException jse) {
				LOGGER.fatal("JSONException in getOrderJson ::", jse);
				throw new SystemException("100", jse);
			}

		}
		LoggerUtility.printDebugLog(LOGGER, "leaving getOrder :: response :: %s", lResponse);
		return lResponse;
	}

	@Override
	public JSONObject getOrders(String pOrderDetails) throws SystemException {
		if (LOGGER.isDebugEnabled()) {
		    LOGGER.debug("Entering in getOrders :: pOrderDetails :: " + pOrderDetails);
		}
		JSONObject response = new JSONObject();
		JSONObject inputObj = null;
		JSONArray filterObj = null;
		String recordString = "";
		StringBuilder orderQuery = new StringBuilder("select * from `order` ");
		StringBuilder lOrderCountQuery = new StringBuilder("select * from `order` ");
		StringBuilder lbuyerCountQuery = new StringBuilder("select a.* from `order` ");
		boolean lSearchOrderFlag = false;
		int totalNoOfRecords = 0;
		String columnName = "";
        String operator = "";
        String columnValue = "";
		List < Order > lOrderList;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		OrderServiceHelperImpl orderServiceHelperImpl = new OrderServiceHelperImpl();
		if (pOrderDetails != null) {
		    try {
		        String start = "0";
		        String noOfRec = "10";
		        String orderByDesc = "DESC";
		        List < String > subCont = new ArrayList < String > ();
		        String sellerId = "-1";
		        String organizationId = "-1";
		        String lOrganizationId = "-1";
		        String buyerdepartmentName = " ";
		        inputObj = new JSONObject(pOrderDetails);
		        filterObj = inputObj.getJSONArray(LiteralConstants.FILTERS);
		        for (int i = 0; i < filterObj.length(); i++) {
		            JSONObject jsonObj = filterObj.getJSONObject(i);
		             columnName = jsonObj.getString(LiteralConstants.COLUMN_NAME);
		             operator = jsonObj.getString(WorkflowConstants.OPERATOR);
		             columnValue = jsonObj.getString(LiteralConstants.COLUMN_VALUE);
		            if (columnName.equals(LiteralConstants.BUYER_DEPARTMENT_NAME) && StringUtils.isNotBlank(columnValue)) {
		                lSearchOrderFlag = true;
		                lbuyerCountQuery.append("a INNER JOIN buyer b on a.contract_number = b.contract_number ");
		            }


		            if (columnName.equals(LiteralConstants.TITLE) && StringUtils.isNotBlank(columnValue)) {
		                lSearchOrderFlag = true;
		                lbuyerCountQuery.append("a INNER JOIN orderitem b on a.contract_number = b.contract_number ");
		            }

		            if (columnName.equals(LiteralConstants.CONFIRMED_AT) && StringUtils.isNotBlank(columnValue)) {
		                orderByDesc = "ASC";
		            }

		        }

		        if (filterObj.length() > 0) {

		            orderQuery.append(LiteralConstants.WHERE_CLAUSE);
		            lOrderCountQuery.append(LiteralConstants.WHERE_CLAUSE);
		            lbuyerCountQuery.append(LiteralConstants.WHERE_CLAUSE);
		        }
		        if (lSearchOrderFlag) {
		            for (int i = 0; i < filterObj.length(); i++) {
		                JSONObject jsonObj = filterObj.getJSONObject(i);
		                columnName = jsonObj.getString(LiteralConstants.COLUMN_NAME);
		                operator = jsonObj.getString(WorkflowConstants.OPERATOR);
		                columnValue = jsonObj.getString(LiteralConstants.COLUMN_VALUE);
		                if (columnName.equals(LiteralConstants.ORGANIZATION_ID) && StringUtils.isNotBlank(columnValue))
		                    lOrganizationId = columnValue;
		                if (columnName.equals(LiteralConstants.OFFERING_TTPE) && StringUtils.isNotBlank(columnValue))
		                    columnName = "a.".concat(columnName);
		                String dataType = LiteralConstants.STRING_DATATYPE;
		                if (jsonObj.has(LiteralConstants.DATA_TYPE) && dataType.equalsIgnoreCase(LiteralConstants.STRING_DATATYPE)) {
		                    columnValue = "'" + columnValue + "'";
		                } else {
		                    columnValue = "'" + columnValue + "'";
		                }
		                String connector = "";
		                if (jsonObj.has(WorkflowConstants.CONNECTOR) && jsonObj.getString(WorkflowConstants.CONNECTOR) != null)
		                    connector = jsonObj.getString(WorkflowConstants.CONNECTOR);
		                lbuyerCountQuery.append(" ");
		                lbuyerCountQuery.append(columnName);
		                lbuyerCountQuery.append(" ");
		                lbuyerCountQuery.append(operator);
		                lbuyerCountQuery.append(" ");
		                lbuyerCountQuery.append(columnValue);
		                lbuyerCountQuery.append(" ");
		                lbuyerCountQuery.append(connector);
		            }
		            lbuyerCountQuery.append(" and a.wfStage != 'ContractChangeRequested'");
		            lbuyerCountQuery.append(" ORDER by confirmed_at ");
		            lbuyerCountQuery.append(orderByDesc);

		        } else {
		            for (int i = 0; i < filterObj.length(); i++) {
		                JSONObject jsonObj = filterObj.getJSONObject(i);
		                 columnName = jsonObj.getString(LiteralConstants.COLUMN_NAME);
		                 operator = jsonObj.getString(WorkflowConstants.OPERATOR);
		                 columnValue = jsonObj.getString(LiteralConstants.COLUMN_VALUE);
		                if (columnName.equals(LiteralConstants.ORGANIZATION_ID) && StringUtils.isNotBlank(columnValue))
		                    lOrganizationId = columnValue;
		                String dataType = LiteralConstants.STRING_DATATYPE;
		                if (jsonObj.has(LiteralConstants.DATA_TYPE) && dataType.equalsIgnoreCase(LiteralConstants.STRING_DATATYPE)) {
		                    columnValue = "'" + columnValue + "'";
		                } else {
		                    columnValue = "'" + columnValue + "'";
		                }
		                if (columnName.equals(LiteralConstants.BUYING_MODE) && columnValue.equals("'%RA%'")) {
		                    operator = "IN";
		                    columnValue = "('RA','softbid')";
		                }
		                String connector = "";
		                if (jsonObj.has(WorkflowConstants.CONNECTOR) && jsonObj.getString(WorkflowConstants.CONNECTOR) != null)
		                    connector = jsonObj.getString(WorkflowConstants.CONNECTOR);
		                lOrderCountQuery.append(" ");
		                lOrderCountQuery.append(columnName);
		                lOrderCountQuery.append(" ");
		                lOrderCountQuery.append(operator);
		                lOrderCountQuery.append(" ");
		                lOrderCountQuery.append(columnValue);
		                lOrderCountQuery.append(" ");
		                lOrderCountQuery.append(connector);
		            }
		            lOrderCountQuery.append(" and wfStage != 'ContractChangeRequested'");
		            lOrderCountQuery.append(" ORDER by confirmed_at ");
		            lOrderCountQuery.append(orderByDesc);
		        }
		        if (inputObj.has(LiteralConstants.START)) {
		            start = String.valueOf(inputObj.getInt(LiteralConstants.START));
		        }
		        if (inputObj.has(LiteralConstants.NO_OF_RECORDS_1) && inputObj.getInt(LiteralConstants.NO_OF_RECORDS_1) > 0) {
		            noOfRec = String.valueOf(inputObj.getInt(LiteralConstants.NO_OF_RECORDS_1));
		        }

		        if (inputObj.has(LiteralConstants.ORGANIZATION_ID)) {
		            organizationId = inputObj.getString(LiteralConstants.ORGANIZATION_ID);
		        }
		        if (inputObj.has(LiteralConstants.SELLERID_LOWERCASE)) {
		            sellerId = inputObj.getString(LiteralConstants.SELLERID_LOWERCASE);
		        }
		        if (LOGGER.isDebugEnabled())
		            LOGGER.debug("OrderCountQuery =" + lOrderCountQuery.toString());
		        if (lSearchOrderFlag) {
		            try {
		               // List < String > noOfContractRecord = orderServiceHelperImpl.getNoOfContractRecord(lbuyerCountQuery.toString());
		            	List < String > noOfContractRecord = orderServiceHelperImpl.getNoOfContractRecord(lbuyerCountQuery.toString());
		                totalNoOfRecords = noOfContractRecord.size();
		                int noOfRecord = inputObj.getInt(LiteralConstants.START) + 10;
		                if (noOfRecord > totalNoOfRecords)
		                    noOfRecord = totalNoOfRecords;
		                subCont = noOfContractRecord.subList(inputObj.getInt(LiteralConstants.START), noOfRecord); 
		                recordString = subCont.toString().replace("[", "(").replace("]", ")");
		            } catch (IndexOutOfBoundsException e) {
		                LOGGER.fatal("IndexOutOfBoundException in getOrder ::", e);
		            } catch (IllegalArgumentException e) {
		                LOGGER.fatal(LiteralConstants.EXCEPTION_IN_GETORDER, e);
		            } finally {
		                try {
		                    if (lmDataAccessObject.getConnection() != null) {
		                        lmDataAccessObject.getConnection().close();
		                        lmDataAccessObject.setConnection(null);
		                    }
		                } catch (Exception e) {
		                    LOGGER.fatal(LiteralConstants.JSONEXCEPTION_IN_CLOSING_CONNECTION, e);
		                }
		            }
		        } else {
		            try {
		                List < String > noOfContractRecord = orderServiceHelperImpl.getNoOfContractRecord(lOrderCountQuery.toString());
		                totalNoOfRecords = noOfContractRecord.size();
		                int noOfRecord = inputObj.getInt(LiteralConstants.START) + 10;
		                if (noOfRecord > totalNoOfRecords)
		                    noOfRecord = totalNoOfRecords;
		                subCont = noOfContractRecord.subList(inputObj.getInt(LiteralConstants.START), noOfRecord);
		                recordString = subCont.toString().replace("[", "(").replace("]", ")");
		               
		            } catch (IndexOutOfBoundsException e) {
		                LOGGER.fatal("IndexOutOfBoundException in getOrder ::", e);
		            } catch (IllegalArgumentException e) {
		                LOGGER.fatal(LiteralConstants.EXCEPTION_IN_GETORDER, e);
		            } finally {
		                try {
		                    if (lmDataAccessObject.getConnection() != null) {
		                        lmDataAccessObject.getConnection().close();
		                        lmDataAccessObject.setConnection(null);
		                    }
		                } catch (Exception e) {
		                    LOGGER.fatal(LiteralConstants.JSONEXCEPTION_IN_CLOSING_CONNECTION, e);
		                }
		            }
		        }
		        orderQuery.append("contract_number IN ");
		        orderQuery.append(recordString);
		        
		        StringBuilder lSortQuery = new StringBuilder(" ORDER BY confirmed_at ").append(orderByDesc);
		        lOrderList = fetchOrdersfromDB(start, noOfRec, orderQuery.toString(), lSortQuery);
		        if (lOrderList != null) {
		            Type listType = new TypeToken < List < Order >> () {}.getType();
		            GsonBuilder gsonBuilder = new GsonBuilder();
		            gsonBuilder.registerTypeAdapter(Amount.class, amountSerializer);
		            Gson lgson = gsonBuilder.setDateFormat(WorkflowConstants.DATE_FORMAT).create();
		            String orderStr = lgson.toJson(lOrderList, listType);
		            JSONArray lJsonArray = new JSONArray(orderStr);
		            response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
		            response.put(WorkflowConstants.TOTAL_NO_OF_RECORDS, totalNoOfRecords);
		            response.put(LiteralConstants.DATA, lJsonArray);
		            response.put("NoOfRecords", lJsonArray.length());
		            response.put("OrderExpireDuration", ConfigReader.getProperty("orderExpirePeriod"));
		            response.put("PaymentEnabled", ConfigReader.getProperty("PAYMENT_ENABLED"));
		            response.put("LoggingEnabled", ConfigReader.getProperty(LiteralConstants.LOGGING_ENABLED));
		        } else {
		            response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
		            response.put(WorkflowConstants.RESPONSE_MESSAGE, "Order id not found");
		        }
		    } catch (JSONException jse) {
		        LOGGER.fatal("JSONException in getOrder ::", jse);
		        throw new SystemException("100", jse);
		    } catch (Exception jse) {
		        LOGGER.fatal(LiteralConstants.EXCEPTION_IN_GETORDER, jse);
		        throw new SystemException("100", jse);
		    } finally {
		        try {
		            if (lmDataAccessObject.getConnection() != null) {
		                lmDataAccessObject.getConnection().close();
		                lmDataAccessObject.setConnection(null);
		            }
		        } catch (Exception e) {
		            LOGGER.fatal(LiteralConstants.JSONEXCEPTION_IN_CLOSING_CONNECTION, e);
		        }
		    }
		}
		if (LOGGER.isDebugEnabled()) {
		    LOGGER.debug("leaving getOrders :: response :: ");
		}
		return response;
	}

	@Override
	public JSONObject acceptOrder(Order pOrder) throws SystemException, JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in acceptOrder ::pOrder :: " + pOrder);
		}
		TransactionManager lTransactionManager = new TransactionManager();
		JSONObject lResponse = new JSONObject();
		try {
			lTransactionManager.begin();
			pOrder.setContract(new Contract());
			pOrder.getContract().setNumber(pOrder.getNumber());
			String lOrderNumber = pOrder.getContract().getNumber();

			Order lDBOrder = fetchOrderfromDB(lOrderNumber);
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("Accepting Order" + lDBOrder);

			if (lDBOrder.getSeller().getOrderTransactionEbgEnabled() != null
					&& !lDBOrder.getSeller().getOrderTransactionEbgEnabled().isEmpty()
					&& !lDBOrder.getSeller().getOrderTransactionEbgEnabled().equalsIgnoreCase(WorkflowConstants.GEM_YES)
					&& lDBOrder.getPanNumber() != null) {
				IRevenueService iRevenueService = new RevenueServiceImpl();
				if (iRevenueService.isTdsUploadPending(lDBOrder.getSeller().getOrganizationId())) {
					String lErrMsg = "Kindly upload TDS Certificate for last to last quarter to accept orders";
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lErrMsg);
					throw new Exception("Tds document upload pending");
				}
			}

			if (StringUtils.isNotBlank(lDBOrder.getWfStatus())
					&& lDBOrder.getWfStatus().equals(WorkflowConstants.GEM_ORDER_STAGE_WAITING_FOR_EPBG_CONFIRMATION)) {
				lDBOrder.setWfAction(WorkflowConstants.GEMC_ORDER_ACTION_ACCEPT_ORDER_WITH_EPBG);
			}else {
				lDBOrder.setWfAction(WorkflowConstants.GEMC_ORDER_ACTION_ACCEPT_ORDER);
			}
			lDBOrder.setAcceptanceDate(pOrder.getAcceptanceDate());
			JSONObject lAdditionalDetails = null;
			if (StringUtils.isEmpty(lDBOrder.getAdditionalDetails())) {
				lAdditionalDetails = new JSONObject();
				lAdditionalDetails.put(LiteralConstants.IS_ESIGN_DONE, pOrder.getIsEsignDone());
			} else {
				lAdditionalDetails = new JSONObject(lDBOrder.getAdditionalDetails());
				lAdditionalDetails.put(LiteralConstants.IS_ESIGN_DONE, pOrder.getIsEsignDone());
			}
			lDBOrder.setAdditionalDetails(lAdditionalDetails.toString());
			if(pOrder.getReason() !=null)
				lDBOrder.setReason(pOrder.getReason());

			lResponse = updateAndRoute(lDBOrder);
			lTransactionManager.commit();
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			if (!e.getMessage().equalsIgnoreCase("Tds document upload pending")) {
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error while accepting order.");
			}
		} finally {
			try {
				lTransactionManager.rollback();
			} catch (Exception e) {
				LOGGER.fatal("Failed to rollback transaction", e);
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving acceptOrder :: lResponse :: " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject expireOrder(Order pOrder) throws SystemException, JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in expireOrder ::pOrder :: " + pOrder);
		}
		JSONObject lResponse = new JSONObject();
		pOrder.setContract(new Contract());
		pOrder.getContract().setNumber(pOrder.getNumber());
		String lOrderNumber = pOrder.getContract().getNumber();
		Order lDBOrder = fetchOrderfromDB(lOrderNumber);
		lDBOrder.setWfAction("expireOrder");
		lDBOrder.setExpireDate(pOrder.getExpireDate());
		lResponse = updateAndRoute(lDBOrder);

		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving expireOrder :: lResponse :: " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject rejectOrder(Order pOrder) throws SystemException, JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in rejectOrder ::pOrder :: " + pOrder);
		}
		JSONObject lResponse = new JSONObject();
		TransactionManager lTransactionManager = new TransactionManager();
		try {
			lTransactionManager.begin();

			pOrder.setContract(new Contract());
			pOrder.getContract().setNumber(pOrder.getNumber());
			String lOrderNumber = pOrder.getContract().getNumber();
			Order lDBOrder = fetchOrderfromDB(lOrderNumber);
			lDBOrder.setWfAction("rejectOrder");
			lDBOrder.setRejectionDate(pOrder.getRejectionDate());
			lDBOrder.setRejectionReason(pOrder.getRejectionReason());
			lResponse = updateAndRoute(lDBOrder);
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("leaving rejectOrder :: lResponse :: " + lResponse);
			}
			lTransactionManager.commit();

		} catch (Exception e) {
			lTransactionManager.rollback();
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error while rejecting order.");
		} finally {
			try {
				lTransactionManager.rollback();
			} catch (Exception e) {
				LOGGER.fatal("Failed to rollback transaction in reject order", e);
			}
		}
		return lResponse;
	}

	@Override
	public JSONObject cancelOrder(Order pOrder) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Enter in order cancelled :: " + pOrder);

		JSONObject lResponse = new JSONObject();
		Order lDbOrder = null;
		TransactionManager lTransactionManager = new TransactionManager();
		try {
			lTransactionManager.begin();
			pOrder.setContract(new Contract());
			pOrder.getContract().setNumber(pOrder.getNumber());
			String lContractNumber = pOrder.getContract().getNumber();
			boolean isSellerRaiseCancellation = pOrder.isSellerRaiseCancellation();
			lDbOrder = fetchOrderfromDB(lContractNumber);
			if (lDbOrder != null) {
				/*
				 * if (!lDbOrder.getAmendment().getAmended_purchase_number().equals("-1") &&
				 * lDbOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.
				 * ORDER_OFFERING_TYPE_GOODS)) { String amendedContractNumber =
				 * lDbOrder.getAmendment().getAmended_purchase_number(); Order amdendedOrder =
				 * getOrder(amendedContractNumber);
				 * amdendedOrder.setWfAction("amendmentRejected");
				 * updateAndRoute(amdendedOrder);
				 * pOrder.setRejectionReason("Amendment in contract rejected by seller "); }
				 */
				lDbOrder.setRejectionReason(pOrder.getRejectionReason());
				lDbOrder.setWfAction("cancelOrder");
				lDbOrder.setRejectionDate(new Date());
				lDbOrder.setSellerRaiseCancellation(isSellerRaiseCancellation);
				if (StringUtils.isNotBlank(pOrder.getMakerId())) {
					lDbOrder.setMakerId(pOrder.getMakerId());
				}
				if (pOrder.getBuyerCancellationrequestDate() != null) {
					lDbOrder.setBuyerCancellationrequestDate(pOrder.getBuyerCancellationrequestDate());
				}
				lResponse = updateAndRoute(lDbOrder);
				if (lResponse.has(WorkflowConstants.RESPONSE_CODE) && lResponse
						.getString(WorkflowConstants.RESPONSE_CODE).equalsIgnoreCase(WorkflowConstants.SUCCESS)) {
					if (isSellerRaiseCancellation) {
						if (lDbOrder.getBuyer().getBuyerRating().getCrac70Status() == null
								|| !lDbOrder.getBuyer().getBuyerRating().getCrac70Status().equalsIgnoreCase("0")) {
							ICautionMoneyService lCautionServiceImpl = new CautionMoneyServiceImpl();
							String lPenaltyPercentage = ConfigReader
									.getProperty("ORDER_CANCELLATION_REJECTION_PENALTY_PERCENTAGE");
							lCautionServiceImpl.penaltyUtility(lDbOrder.getSeller().getOrganizationId(),
									lDbOrder.getNumber(), lDbOrder.getTotal().getValue().toString(), lPenaltyPercentage,
									pOrder.getRejectionReason(), lDbOrder.getSeller().getArx_seller_id());
						}
						MailNotificationUtility.sellerCancelledOrderMailToSeller(lDbOrder);
						MailNotificationUtility.sellerCancelledOrderMailToBuyer(lDbOrder);
					} else if (StringUtils.isNotBlank(pOrder.getRejectionReason())
							&& pOrder.getRejectionReason().contains("Auto cancelled by system after ")) {
						ICautionMoneyService lCautionServiceImpl = new CautionMoneyServiceImpl();
						String lPenaltyPercentage = ConfigReader.getProperty("AUTO_CANCELLATION_PENALTY_PERCENTAGE");
						lCautionServiceImpl.penaltyUtility(lDbOrder.getSeller().getOrganizationId(),
								lDbOrder.getNumber(), lDbOrder.getTotal().getValue().toString(), lPenaltyPercentage,
								pOrder.getRejectionReason(), lDbOrder.getSeller().getArx_seller_id());
						MailNotificationUtility.sendCancelOrderMail(lDbOrder);
						MailNotificationUtility.sendCancelOrderMailToBuyer(lDbOrder);
					}
				}
				lTransactionManager.commit();
			} else if (lDbOrder == null) {
				lResponse.put(LiteralConstants.ORDER_NO_1, pOrder.getContract().getNumber());
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order Not Found");
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				return lResponse;
			}
		} catch (Exception e) {
			try {
				LOGGER.fatal("Error while processing order cancelled :: ", e);
				lResponse.put(LiteralConstants.ORDER_NO_1, lDbOrder.getContract().getNumber());
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error while cancelling order.");
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			} catch (JSONException e1) {
				LOGGER.fatal("Error in response in Order cancelled :: " + e1.getMessage());
			}
		} finally {
			try {
				lTransactionManager.rollback();
			} catch (Exception e) {
				LOGGER.fatal("Failed to rollback in transaction in cancel order", e);
			}
		}

		return lResponse;
	}

	private Order fetchOrderfromDB(String pOrderId) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in fetchOrderfromDB ::pOrderId :: %s", pOrderId);
		Connection lConnection = null;
		PreparedStatement lPreparedStatement = null;
		ResultSet lResultSet = null;
		Order lOrder = null;
		HashMap<String, Order> lOrders = new HashMap<>();
		HashMap<String, OrderItem> lOrderItems = new HashMap<>();
		HashMap<String, Consignee> lConsignees = new HashMap<>();
		HashMap<String, Shipment> lShipments = new HashMap<>();
		HashMap<String, ShipmentItem> lShipmentItems = new HashMap<>();
		HashMap<String, OrderAmendmentDetails> lOrderAmendmentDetailsMap = this.getOrderAmendmentDetails(pOrderId);
		String lFmtSecretKey = ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY);
		LocalDate lCurrentDate = LocalDate.now();
		LinkedHashMap<String, OrderDeliverySlotDetails> lDeliverySlotDetails = this.getOrderDeliverySlots(pOrderId,
				lCurrentDate);
		BigDecimal lZeroBigDecimal = new BigDecimal(WorkflowConstants.GEM_ZERO);
		LocalDate lSupplementaryInvoiceStart = StringUtils
				.getDateFromString(ConfigReader.getProperty("SUPPLEMENTARY_INVOICE_START_DATE")).toInstant()
				.atZone(ZoneId.systemDefault()).toLocalDate();
		LocalDate lInvoiceCutOffDate = StringUtils.getDateFromString(ConfigReader.getProperty("INVOICE_CUTOFF"))
				.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
		Date lMaxExpectedDeliveryDate = null;
		LocalDate lOrderCreatedOn = null;
		LocalDate lStaggeredDeliveryCutOffDate = StringUtils
				.getDateFromString(ConfigReader.getProperty("STAGGERED_DELIVERY_CUTOFF")).toInstant()
				.atZone(ZoneId.systemDefault()).toLocalDate();
		LocalDate lInvoiceEncryptionCutOffDate = StringUtils
				.getDateFromString(ConfigReader.getProperty("INVOICE_ENCRYPTION_CUTOFF")).toInstant()
				.atZone(ZoneId.systemDefault()).toLocalDate();
		try {
			Date lDispatchSlipStartDate = StringUtils
					.getDateFromString(ConfigReader.getProperty("DISPATCH_SLIP_START_DATE"));
			String orderQuery = QueryHelper.getQueryByName("get_order_byordernumber");
			boolean isAmendment = this.isAmendment(pOrderId);
			lConnection = ServiceUtil.getInstance().getConnection();
			lPreparedStatement = lConnection.prepareStatement(orderQuery);
			lPreparedStatement.setString(1, pOrderId);
			lResultSet = lPreparedStatement.executeQuery();
			while (lResultSet.next()) {
				lOrder = new Order();
				String orderNumber = lResultSet.getString(LiteralConstants.CONTRACT_NUMBER);
				if (lOrders.get(orderNumber) == null) {
					lOrder.setNumber(lResultSet.getString(LiteralConstants.CONTRACT_NUMBER));
					lOrder.setContract(new Contract());
					lOrder.getContract().setNumber(lResultSet.getString(LiteralConstants.CONTRACT_NUMBER));
					lOrder.getContract().setEncodedNumber(EncryptionUtility.doBase64Encode(AESUtility
							.doEncrypt(orderNumber, ConfigReader.getProperty(LiteralConstants.CONTRACT_DOWNLOAD_SECRET_KEY))));
					if (lResultSet.getTime(LiteralConstants.ORDER_START_DATE) != null)
						lOrder.getContract().setStart_date(lResultSet.getTimestamp(LiteralConstants.ORDER_START_DATE));
					if (lResultSet.getTimestamp(LiteralConstants.ORDER_END_DATE) != null)
						lOrder.getContract().setEnd_date(lResultSet.getTimestamp(LiteralConstants.ORDER_END_DATE));
					lOrder.setConfirmedAt(lResultSet.getTimestamp(LiteralConstants.CONFIRMED_AT));
					lOrder.setStatus(lResultSet.getString(LiteralConstants.STATUS));
					lOrder.setEmail(lResultSet.getString(WorkflowConstants.EMAIL));
					lOrder.setMaxDeliveryDate(lResultSet.getDate(LiteralConstants.MAX_DELIVERY_DATE_1));
					lOrder.setpurchaseMessages(
							StringUtils.getListFrmComaSepString(lResultSet.getString(LiteralConstants.PURCHASE_MESSAGES)));
					lOrder.setPhoneNumber(lResultSet.getInt(LiteralConstants.PHONE_NUMBER));
					lOrder.setPromotionAmount(new Amount());
					lOrder.getPromotionAmount().setValue((lResultSet.getBigDecimal(LiteralConstants.PROMOTION_AMOUNT_VALUE)));
					lOrder.getPromotionAmount().setCurrency(lResultSet.getString(LiteralConstants.PROMOTION_AMOUNT_CURRENCY));
					lOrder.setSiteStatus(lResultSet.getString(LiteralConstants.SITE_STATUS));
					lOrder.setSubscriptionPaymentPurchase(
							new Boolean(lResultSet.getString(LiteralConstants.IS_SUBSCROPTION_PAYMENT_PURCHASE)));
					lOrder.setInstructions(lResultSet.getString(LiteralConstants.INSTRUCTIONS));
					lOrder.setTotal(new Amount());
					lOrder.getTotal().setValue(lResultSet.getBigDecimal(LiteralConstants.ORDER_TOTAL_VALUE));
					lOrder.getTotal().setCurrency(lResultSet.getString(LiteralConstants.ORDER_TOTAL_CURRENCY));
					lOrder.setFreightChargesLimit(new Amount());
					lOrder.getFreightChargesLimit().setValue(lResultSet.getBigDecimal(LiteralConstants.FREIGHT_CHARGES_LIMIT_VALUE));
					lOrder.getFreightChargesLimit().setCurrency(lResultSet.getString(LiteralConstants.FREIGHT_CHARGES_LIMIT_CURRENCY));
					lOrder.setRemainingFreightChargesLimit(lResultSet.getBigDecimal(LiteralConstants.FREIGHT_CHARGES_LIMIT_VALUE));
					lOrder.setMinDeliveryDate(lResultSet.getDate(LiteralConstants.MIN_DELIVERY_DATE_1));
					lOrder.setDeliveryDate(lResultSet.getDate(LiteralConstants.DELIVERY_DATE_1));
					lOrder.setPaymentMethodsUsed(
							StringUtils.getListFrmComaSepString(lResultSet.getString(LiteralConstants.PAYMENT_METHODS_USED)));
					lOrder.setShippingCharge(new Amount());
					lOrder.getShippingCharge().setValue(lResultSet.getBigDecimal("shipmentTotalValue"));
					lOrder.getShippingCharge().setCurrency(lResultSet.getString("shipmentTotalCurrency"));
					lOrder.setTotalQuantity(0);
					lOrder.setBuying_mode(lResultSet.getString(LiteralConstants.BUYING_MODE));
					lOrder.setPanNumber(lResultSet.getString(LiteralConstants.PAN_NUMBER));
					lOrder.setComments(lResultSet.getString(LiteralConstants.COMMENTS));
					lOrder.setDemandId(lResultSet.getString(LiteralConstants.DEMAND_ID));
					lOrder.setDemand(new Demand());
					lOrder.getDemand().setNumber(lResultSet.getString(LiteralConstants.DEMAND_NO));
					lOrder.getDemand().setCreated_at(lResultSet.getTimestamp("demandCreatedAt"));
					lOrder.setDdoId(lResultSet.getInt(LiteralConstants.DDO_ID));
					lOrder.setDdoCode(lResultSet.getString(LiteralConstants.DDO_CODE));

					lOrder.setPurchaseId(lResultSet.getInt(LiteralConstants.PURCHASE_ID));
					lOrder.setPayAuthorityId(lResultSet.getInt(LiteralConstants.PAY_AUTHORITY_ID));
					lOrder.setPaymentFlag(lResultSet.getInt(LiteralConstants.PAYMENT_FLAG));
					lOrder.setAcceptanceDate(lResultSet.getTimestamp(LiteralConstants.ACCEPTANCE_DATE_1));
					lOrder.setExpireDate(lResultSet.getTimestamp(LiteralConstants.EXPIRE_DATE));
					lOrder.setExtensionDate(lResultSet.getDate(LiteralConstants.EXTENSION_DATE));
					lOrder.setRejectionDate(lResultSet.getTimestamp(LiteralConstants.REJECTED_DATE));
					lOrder.setRejectionReason(lResultSet.getString(LiteralConstants.REJECTED_REASON));
					lOrder.setWfStage(lResultSet.getString(LiteralConstants.WFSTAGE));
					lOrder.setWfStatus(lResultSet.getString(LiteralConstants.WFSTATUS));
					lOrder.setWfAction(lResultSet.getString(LiteralConstants.WFACTION));
					lOrder.setStageCaption(lResultSet.getString(LiteralConstants.STAGE_CAPTION));
					lOrder.setStatusCaption(lResultSet.getString(LiteralConstants.STATUS_CAPTION));
					lOrder.setProject(lResultSet.getString(WorkflowConstants.WF_PROJECT_1));
					lOrder.setCreateOn(lResultSet.getTimestamp(LiteralConstants.CREATED_ON));
					if(null != lOrder.getCreateOn()) {
						lOrderCreatedOn = lOrder.getCreateOn().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
					}
					lOrder.setLastUpdatedOn(lResultSet.getTimestamp(LiteralConstants.LAST_UPDATED_ON));
					lOrder.setMakerId(lResultSet.getString(LiteralConstants.MAKER_ID));
					lOrder.setCheckerId(lResultSet.getString(LiteralConstants.CHECKER_ID));
					lOrder.setOffering_type(lResultSet.getString(LiteralConstants.ORDER_OFFERING_TYPE));
					lOrder.setVersion(lResultSet.getString(LiteralConstants.ORDER_VERSION));
					lOrder.setPaymentId(lResultSet.getString(LiteralConstants.PAYMENT_ID));
					lOrder.setPaymentTransactionCharge(lResultSet.getBigDecimal(LiteralConstants.PAYMENT_TRANSACTION_CHARGES));
					if (lResultSet.getDate(LiteralConstants.CANCELLATION_REQUEST_BY_BUYER_DATE) != null)
						lOrder.setBuyerCancellationrequestDate(
								lResultSet.getTimestamp(LiteralConstants.CANCELLATION_REQUEST_BY_BUYER_DATE));
					lOrder.setServiceStartDate(lResultSet.getTimestamp(WorkflowConstants.SERVICE_START_DATE));
					lOrder.setIsBidEpbgEnable(lResultSet.getString("is_bid_epbg_enable"));
					if (lResultSet.getString(LiteralConstants.TENDER_DETAILS) != null) {
						lOrder.setTender_details(new JsonParser().parse(lResultSet.getString(LiteralConstants.TENDER_DETAILS)));
					}
					if (lResultSet.getString("is_bidEpbg_issuer_Detail_filled") != null) {
						lOrder.setIs_bidEpbg_issuer_Detail_filled(
								lResultSet.getString("is_bidEpbg_issuer_Detail_filled"));
					}
					String lAmendmentPurchaseNumber = lResultSet.getString(LiteralConstants.AMENDED_PURCHASE_NUMBER);
					lOrder.setAmendment(new Amendment());
					lOrder.getAmendment().setAmended_purchase_number(lAmendmentPurchaseNumber);
					lOrder.getAmendment().setEncodedNumber(EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(
							lAmendmentPurchaseNumber, ConfigReader.getProperty(LiteralConstants.CONTRACT_DOWNLOAD_SECRET_KEY))));
					lOrder.getAmendment().setOriginalContractUrl(lResultSet.getString(LiteralConstants.ORIGINAL_CONTRACT_URL));
					lOrder.getAmendment().setAmendment_type(lResultSet.getString(LiteralConstants.AMENDMENT_TYPE));
					lOrder.setIsTredsEligible(lResultSet.getString("is_treds_eligible"));
					lOrder.setIsSlabWiseTcApplicable(lResultSet.getString(LiteralConstants.IS_SLAB_WISE_TC_APPLICABLE));
					lOrder.setNewContractEndDate((lResultSet.getTimestamp(WorkflowConstants.NEW_CONTRACT_END_DATE)));
					lOrder.setAdditionalDetails(lResultSet.getString(LiteralConstants.ORDER_ADDITIONAL_DETAILS));
					lOrder.setCancellationAcceptanceDate(lResultSet.getTimestamp("cancellation_acceptance_date"));
					//spliting changes start
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.ORDER_ADDITIONAL_DETAILS))) {
						JSONObject lOrderAdditionalDetails = new JSONObject(lResultSet.getString(LiteralConstants.ORDER_ADDITIONAL_DETAILS));
						if(lOrderAdditionalDetails.has(LiteralConstants.IS_TRANSACTION_CHARGES_REQUIRED))
						lOrder.setIsTransactionChargesRequired(lOrderAdditionalDetails.getString(LiteralConstants.IS_TRANSACTION_CHARGES_REQUIRED));
						if(lOrderAdditionalDetails.has(LiteralConstants.IS_TC_OR_AMC_PAYMENT_REQUIRED))
						lOrder.setIsTcOrAmcPaymentRequired(lOrderAdditionalDetails.getString(LiteralConstants.IS_TC_OR_AMC_PAYMENT_REQUIRED));
						if(lOrderAdditionalDetails.has(LiteralConstants.IS_ELIGIBLE_FOR_PAYMENT))
						lOrder.setIsEligibleForPayment(lOrderAdditionalDetails.getString(LiteralConstants.IS_ELIGIBLE_FOR_PAYMENT));
						if(lOrderAdditionalDetails.has(LiteralConstants.IS_BUYER_FLAG))
						lOrder.setBuyerFlag(lOrderAdditionalDetails.getString(LiteralConstants.IS_BUYER_FLAG));
						/* START changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */
						if(lOrderAdditionalDetails.has(WorkflowConstants.GST_INVOICE_OWNER)) {
							OtherDetails lOtherDetails = new OtherDetails();
							lOtherDetails.setGstInvoiceOwner(lOrderAdditionalDetails.getString(WorkflowConstants.GST_INVOICE_OWNER));	
							lOrder.setOtherDetails(lOtherDetails);
						}
						/* END changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */
						/*START changes for GEMFMT-1517 */
						if(lOrderAdditionalDetails.has(LiteralConstants.PAYMENT_METHOD)) {
//							lOrder.setPayment_method(lOrderAdditionalDetails.getString(LiteralConstants.PAYMENT_METHOD));
							String lAllowedPaymentMethods = ConfigReader.getProperty(LiteralConstants.PAYMENT_METHOD);
							String lPaymentMethod = lOrderAdditionalDetails.getString(LiteralConstants.PAYMENT_METHOD);
							if(lAllowedPaymentMethods.contains(lPaymentMethod)) {
								lOrder.setSvcEnabled(true);
							}
						}
						/*END changes for GEMFMT-1517 */
					}
					//spliting changes start
					
					if (lResultSet.getString(LiteralConstants.ORDER_SOURCE) != null
							&& !lResultSet.getString(LiteralConstants.ORDER_SOURCE).equals("")) {
						lOrder.setAud(lResultSet.getString(LiteralConstants.ORDER_SOURCE));
					}
					lOrder.setAllowSlotInvoicing(lDeliverySlotDetails.size() > 0);

					Seller lSeller = new Seller();
					lSeller.setArx_seller_id(lResultSet.getString(LiteralConstants.ARX_SELLER_ID));
					lSeller.setName(lResultSet.getString(LiteralConstants.SELLER_NAME));
					lSeller.setOrganizationName(lResultSet.getString(LiteralConstants.ORGANIZATION_NAME_1));
					lSeller.setNickName(lResultSet.getString(LiteralConstants.SELLER_NICKNAME));
					lSeller.setMobile(lResultSet.getString(LiteralConstants.SELLER_PHONE_NUMBER));
					lSeller.setZip(lResultSet.getString(LiteralConstants.SELLER_ZIP));
					lSeller.setEmail(lResultSet.getString(LiteralConstants.SELLER_EMAIL));
					lSeller.setLandline(lResultSet.getString(LiteralConstants.SELLER_LANDLINE));
					lSeller.setCountry(lResultSet.getString(LiteralConstants.SELLER_COUNTRY));
					lSeller.setState(lResultSet.getString(LiteralConstants.SELLER_STATE));
					lSeller.setAddress(lResultSet.getString(LiteralConstants.SELLER_ADDRESS));
					lSeller.setLandmark(lResultSet.getString(LiteralConstants.SELLER_LANDMARK));
					lSeller.setCity(lResultSet.getString(LiteralConstants.SELLER_CITY));
					lSeller.setBankAccountNo(lResultSet.getString(LiteralConstants.SELLER_BANK_ACCOUNT_NO));
					lSeller.setIFSCCode(lResultSet.getString(LiteralConstants.SELLER_IFSC_CODE));
					lSeller.setGSTIN(lResultSet.getString(LiteralConstants.SELLER_GSTIN));
					lSeller.setOrderTransactionEbgEnabled(lResultSet.getString(LiteralConstants.ORDER_TRANSACTION_EBG_ENABLED));
					lSeller.setOrganizationId(lResultSet.getString(LiteralConstants.ORGANIZATION_ID));
					lSeller.setPanNumber(lResultSet.getString(LiteralConstants.PAN_NUMBER));
					lSeller.setIsPanVerified(lResultSet.getString(LiteralConstants.IS__PAN_VERIFIED));
					lSeller.setIsExemptedFromTransactionCharges(
							lResultSet.getString("is_exempted_from_transaction_charges"));
					lSeller.setIs_msme_verified(lResultSet.getBoolean(LiteralConstants.IS_NAME_VERIFIED));
					lSeller.setStartupVerified(lResultSet.getBoolean(LiteralConstants.IS_STARTUP_VERIFIED));
					lSeller.setIsCpse(lResultSet.getString("seller_cpse"));
					if (lResultSet.getString("secondary_seller_details") != null) {
						lSeller.setSecondarySellerDetails(
								(JsonArray) new JsonParser().parse(lResultSet.getString("secondary_seller_details")));
					}
					lOrder.setSeller(lSeller);

					Buyer lBuyer = new Buyer();
					if (!StringUtils.isEmpty(lResultSet.getString(LiteralConstants.BUYER_ARX_USER_ID))) {
						lBuyer.setArxUserId(EncryptionUtility.doBase64Encode(
								AESUtility.doEncrypt((lResultSet.getString(LiteralConstants.BUYER_ARX_USER_ID)), lFmtSecretKey)));
					}
					lBuyer.setPostId(lResultSet.getString(LiteralConstants.BUYER_POST_ID));
					lBuyer.setName(lResultSet.getString(LiteralConstants.BUYER_NAME));
					lBuyer.setNickName(lResultSet.getString(LiteralConstants.BUYER_NICKNAME));
					if (!StringUtils.isEmpty(lResultSet.getString(LiteralConstants.BUYER_PHONE_NUMBER))) {
						lBuyer.setMobile(EncryptionUtility.doBase64Encode(
								AESUtility.doEncrypt((lResultSet.getString(LiteralConstants.BUYER_PHONE_NUMBER)), lFmtSecretKey)));
					}
					lBuyer.setZip(lResultSet.getString(LiteralConstants.BUYER_ZIP));
					lBuyer.setEmail(lResultSet.getString(LiteralConstants.BUYER_EMAIL));
					lBuyer.setLandline(lResultSet.getString(LiteralConstants.BUYER_LANDLINE));
					lBuyer.setCountry(lResultSet.getString(LiteralConstants.BUYER_COUNTRY));
					lBuyer.setState(lResultSet.getString(LiteralConstants.BUYER_STATE));
					lBuyer.setAddress(lResultSet.getString(LiteralConstants.BUYER_ADDRESS));
					lBuyer.setLandmark(lResultSet.getString(LiteralConstants.BUYER_LANDMARK));
					lBuyer.setCity(lResultSet.getString(LiteralConstants.BUYER_CITY));
					lBuyer.setBankAccountNo(lResultSet.getString(LiteralConstants.BUYER_BANK_ACCOUNT_NO));
					lBuyer.setIFSCCode(lResultSet.getString(LiteralConstants.BUYER_IFSC_CODE));
					lBuyer.setGstin(lResultSet.getString(LiteralConstants.BUYER_GSTIN));
					lBuyer.setOrganizationName(lResultSet.getString(LiteralConstants.BUYER_ORGANIZATION_NAME));
					lBuyer.setDepartmentName(lResultSet.getString(LiteralConstants.BUYER_DEPARTMENT_NAME));
					lBuyer.setBuyerParentId(lResultSet.getString(LiteralConstants.BUYER_PARENT_ID));
					lBuyer.setBuyerMinistry(lResultSet.getString(LiteralConstants.BUYER_MINISTRY));
					lBuyer.setBuyerOfficeZone(lResultSet.getString(LiteralConstants.BUYER_OFFICE_ZONE));
					lBuyer.setContract(new Contract());
					lBuyer.getContract().setNumber(lResultSet.getString(LiteralConstants.CONTRACT_NUMBER));
					// Buyer Rating start
					lBuyer.setBuyerRating(new BuyerRating());
					String lColorNumber = lResultSet.getString(LiteralConstants.CRAC_70_STATUS);
					lBuyer.getBuyerRating().setColorNumber(lColorNumber);
					String lColorName = StringUtils.getColorByNumber(lColorNumber);
					if (StringUtils.isNotBlank(lColorNumber) && lColorNumber.equals("0"))
						lBuyer.getBuyerRating().setIconRequired(true);
					lBuyer.getBuyerRating().setCrac70Status(lColorName);
					lBuyer.getBuyerRating().setCrac70Count(lResultSet.getString(LiteralConstants.CRAC_70_COUNT));
					lBuyer.setBuyerDesignation(lResultSet.getString(LiteralConstants.BUYER_DESIGNATION));
					lBuyer.setIsCpse(lResultSet.getString("buyer_cpse"));

					lOrder.setBuyer(lBuyer);
					// Buyer Rating end
					lOrders.put(orderNumber, lOrder);
				} else {
					lOrder = lOrders.get(orderNumber);
				}

				OrderItem lOrderItem = new OrderItem();
				String orderItemId = lResultSet.getString("id");
				if (lOrderItems.get(orderItemId) == null) {
					lOrderItem.setItemId(lResultSet.getString("id"));
					lOrderItem.setGiftWrap(new Boolean(lResultSet.getString(LiteralConstants.GIFT_WRAP)));
					lOrderItem.setGiftWrapCharge(new Amount());
					lOrderItem.getGiftWrapCharge().setValue(lResultSet.getBigDecimal(LiteralConstants.GIFT_WRAP_CHARGE_VALUE));
					lOrderItem.getGiftWrapCharge().setCurrency(lResultSet.getString(LiteralConstants.GIFT_WRAP_CHARGE_CURRENCY));
					lOrderItem.setExternalOrderItemId(lResultSet.getString(LiteralConstants.EXTERNAL_ORDER_ITEM_ID));
					lOrderItem.setBagId(lResultSet.getString(LiteralConstants.BAG_ID));
					lOrderItem.setTogetherId(lResultSet.getString(LiteralConstants.TOGETHER_ID));
					lOrderItem.setMaxDeliveryDate(lResultSet.getDate(LiteralConstants.MAX_DELIVERY_DATE));
					lOrderItem.setDeliveryEstimate(lResultSet.getDate(LiteralConstants.DELIVERY_ESTIMATE));
					lOrderItem.setItemAddedAt(lResultSet.getDate(LiteralConstants.ITEM_ADDED_AT));
					lOrderItem.setWebSellingPrice(new Amount());
					lOrderItem.getWebSellingPrice().setValue(lResultSet.getBigDecimal(LiteralConstants.WEB_SELLEING_PRICE_VALUE));
					lOrderItem.getWebSellingPrice().setCurrency(lResultSet.getString(LiteralConstants.WEB_SELLEING_PRICE_CURRENCY));
					lOrderItem.setQuantity(lResultSet.getInt(WorkflowConstants.QUANTITY));

					int lOrderQuantity = lOrder.getTotalQuantity();
					lOrderQuantity = lOrderQuantity + lOrderItem.getQuantity();
					lOrder.setTotalQuantity(lOrderQuantity);

					lOrderItem.setPromotions(StringUtils.getListFrmComaSepString(lResultSet.getString(LiteralConstants.PROMOTIONS)));
					lOrderItem.setUnitPrice(new Amount());
					lOrderItem.getUnitPrice().setValue(lResultSet.getBigDecimal(LiteralConstants.UNIT_PRICE_VALUE));
					lOrderItem.getUnitPrice().setCurrency(lResultSet.getString(LiteralConstants.UNIT_PRICE_CURRENCY));
					lOrderItem.setPromotionAmount(new Amount());
					lOrderItem.getPromotionAmount().setValue((lResultSet.getBigDecimal(LiteralConstants.PROMOTION_AMOUNT_VALUE)));
					lOrderItem.getPromotionAmount().setCurrency(lResultSet.getString(LiteralConstants.PROMOTION_AMOUNT_CURRENCY));
					lOrderItem.setBuyable(lResultSet.getString(LiteralConstants.IS_BUYABLE));
					lOrderItem.setTaxCharge(new Amount());
					lOrderItem.getTaxCharge().setValue((lResultSet.getBigDecimal(LiteralConstants.TAX_CHARGE_VALUE)));
					lOrderItem.getTaxCharge().setCurrency(lResultSet.getString(LiteralConstants.TAX_CJARGE_CURRENCY));
					lOrderItem.setCodAvailable(lResultSet.getString(LiteralConstants.IS_COD_AVAILABLE));
					lOrderItem.setGiftMessage(lResultSet.getString(LiteralConstants.GIFT_MESSAGE));
					lOrderItem.setSubscribable(new Boolean(lResultSet.getString(LiteralConstants.SUBSCRIBABLE)));
					lOrderItem.setBasePrice(new Amount());
					lOrderItem.getBasePrice().setValue(lResultSet.getBigDecimal(LiteralConstants.BASE_PRICE_VALUE));
					lOrderItem.getBasePrice().setCurrency(lResultSet.getString(LiteralConstants.BASE_PRICE_CURRENCY));
					lOrderItem.setTotal(new Amount());
					lOrderItem.getTotal().setValue((lResultSet.getBigDecimal(LiteralConstants.ITEM_TOTAL_VALUE)));
					lOrderItem.getTotal().setCurrency(lResultSet.getString(LiteralConstants.ITEM_TOTAL_CURRENCY));
					lOrderItem.setWarranty(lResultSet.getString(LiteralConstants.WARRANTY));
					lOrderItem.setTitle(lResultSet.getString(LiteralConstants.TITLE));
					lOrderItem.setVariantId(lResultSet.getString(LiteralConstants.VARIANT_ID));
					lOrderItem.setMinDeliveryDate(lResultSet.getDate(LiteralConstants.MIN_DELIVERY_DATE));
					lOrderItem.setDeliveryDate(lResultSet.getDate(LiteralConstants.DELIVERY_DATE));
					lOrderItem.setImageUrl(lResultSet.getString(LiteralConstants.IMAGE_URL));
					lOrderItem.setMaxAllowedQuantity(lResultSet.getInt(LiteralConstants.MAX_ALLOWED_QUANTITY));
					lOrderItem.setShippingCharge(new Amount());
					lOrderItem.getShippingCharge().setValue((lResultSet.getBigDecimal("shipmentItemTotalValue")));
					lOrderItem.getShippingCharge().setCurrency(lResultSet.getString("shipmentItemTotalCurrency"));
					lOrderItem.setPrimary(lResultSet.getString(LiteralConstants.IS_PRIMARY));
					lOrderItem.setVariantStatus(lResultSet.getString(LiteralConstants.VARIANT_STATUS));
					lOrderItem.setCatalogId(lResultSet.getString(LiteralConstants.CATALOG_ID));
					lOrderItem.setMinAllowedQuantity(lResultSet.getInt(LiteralConstants.MIN_ALLOWED_QUANTITY));
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.DISPATCHED_QTY))) {
						lOrderItem.setDispatchedQuantity(lResultSet.getBigDecimal(LiteralConstants.DISPATCHED_QTY));
					} else {
						lOrderItem.setDispatchedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.ACCEPTED_QTY))) {
						lOrderItem.setAcceptedQuantity(lResultSet.getBigDecimal(LiteralConstants.ACCEPTED_QTY));
					} else {
						lOrderItem.setAcceptedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.REJECTED_QTY))) {
						lOrderItem.setRejectedQuantity(lResultSet.getBigDecimal(LiteralConstants.REJECTED_QTY));
					} else {
						lOrderItem.setRejectedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.RECEIVED_QTY))) {
						lOrderItem.setReceivedQuantity(lResultSet.getBigDecimal(LiteralConstants.RECEIVED_QTY));
					} else {
						lOrderItem.setReceivedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					lOrderItem.setHsn_code(lResultSet.getString(LiteralConstants.HSN_CODE));
					lOrderItem.setPdp_url(lResultSet.getString(LiteralConstants.PDP_URL));
					lOrderItem.setFrieght_intensive(lResultSet.getBoolean(LiteralConstants.FRIEGHT_INTENSIVE));
					if(lOrderItem.isFrieght_intensive())
						lOrder.setFreightIntesive("Y");
					lOrderItem.setOffering_type(lResultSet.getString(LiteralConstants.ITEM_OFFERING_TYPE));
					JSONArray lValuesJsonArray = null;
					if (StringUtils.isNotBlank(lResultSet.getString("order_item_rate_sheet"))) {
						JSONObject lRateSheetDataJson = new JSONObject(lResultSet.getString("order_item_rate_sheet"));
						if (lRateSheetDataJson.has(LiteralConstants.RATE_SHEET_ITEMS)
								&& lRateSheetDataJson.get(LiteralConstants.RATE_SHEET_ITEMS) != null
								&& lRateSheetDataJson.getJSONArray(LiteralConstants.RATE_SHEET_ITEMS).getJSONObject(0).has(LiteralConstants.VALUES)
								&& lRateSheetDataJson.getJSONArray(LiteralConstants.RATE_SHEET_ITEMS).getJSONObject(0)
										.getJSONArray(LiteralConstants.VALUES) != null) {
							lValuesJsonArray = new JSONArray();
							lValuesJsonArray = lRateSheetDataJson.getJSONArray(LiteralConstants.RATE_SHEET_ITEMS).getJSONObject(0)
									.getJSONArray(LiteralConstants.VALUES);
							JSONArray lUpdatedValuesJsonArray = new JSONArray();
							for (int i = 0; i < lValuesJsonArray.length(); i++) {
								JSONObject lFilterJson = lValuesJsonArray.getJSONObject(i);
								if (lFilterJson.has(LiteralConstants.TYPE) && !lFilterJson.isNull(LiteralConstants.TYPE) && lFilterJson.has(WorkflowConstants.VALUE)
										&& !lFilterJson.isNull(WorkflowConstants.VALUE)) {
									lUpdatedValuesJsonArray.put(lFilterJson);
								}
							}
							lRateSheetDataJson.getJSONArray(LiteralConstants.RATE_SHEET_ITEMS).getJSONObject(0).put(LiteralConstants.VALUES,
									lUpdatedValuesJsonArray);
						}
						lOrderItem.setRate_sheet(new JsonParser().parse(lRateSheetDataJson.toString()));
					}
					if (lResultSet.getString(LiteralConstants.SEARCH_DATA) != null) {
						JSONObject lSearchDataJson = new JSONObject(lResultSet.getString(LiteralConstants.SEARCH_DATA));
						if (lSearchDataJson.has(LiteralConstants.SERVICE_PARAMS) && lSearchDataJson.get(LiteralConstants.SERVICE_PARAMS) != null
								&& lSearchDataJson.getJSONObject(LiteralConstants.SERVICE_PARAMS).has(LiteralConstants.FILTERS)
								&& lSearchDataJson.getJSONObject(LiteralConstants.SERVICE_PARAMS).getJSONArray(LiteralConstants.FILTERS) != null) {
							JSONArray lFilterJsonArray = lSearchDataJson.getJSONObject(LiteralConstants.SERVICE_PARAMS)
									.getJSONArray(LiteralConstants.FILTERS);
							JSONArray lUpdatedFilterJsonArray = new JSONArray();
							JSONArray lDisplayAddon = new JSONArray(); // Array to store intersection-GEMFMT-1638
							for (int i = 0; i < lFilterJsonArray.length(); i++) {
								JSONObject lFilterJson = lFilterJsonArray.getJSONObject(i);
								if (lFilterJson.has(LiteralConstants.TYPE) && !lFilterJson.isNull(LiteralConstants.TYPE) && lFilterJson.has(LiteralConstants.VALUES)
										&& !lFilterJson.isNull(LiteralConstants.VALUES)) {
									lUpdatedFilterJsonArray.put(lFilterJson);
									// GEMFMT-1638
									if (lFilterJson.getString(LiteralConstants.TYPE).equalsIgnoreCase("addon")
											&& !(lFilterJson.getJSONArray(LiteralConstants.VALUES).optString(0).equalsIgnoreCase(LiteralConstants.BOOLEAN_FALSE))
												&& !(lFilterJson.getJSONArray(LiteralConstants.VALUES).optString(0).equalsIgnoreCase(""))) {
										if(lValuesJsonArray != null) {
											for (int j = 0; j < lValuesJsonArray.length(); j++) {
												JSONObject lValuesJson = lValuesJsonArray.getJSONObject(j);
												if (lValuesJson.has(LiteralConstants.TYPE) && !lValuesJson.isNull(LiteralConstants.TYPE)
														&& lValuesJson.has(WorkflowConstants.VALUE) && !lValuesJson.isNull(WorkflowConstants.VALUE)) {
													if(lValuesJson.has(LiteralConstants.CODE) && !lValuesJson.isNull(LiteralConstants.CODE) && lFilterJson.has(LiteralConstants.CODE) && 														!lFilterJson.isNull(LiteralConstants.CODE)) {
														if (lValuesJson.getString(LiteralConstants.CODE).equalsIgnoreCase(lFilterJson.getString(LiteralConstants.CODE)) 
																&& lValuesJson.getString(LiteralConstants.TYPE).equalsIgnoreCase("addon")) {
															lDisplayAddon.put(lValuesJson); 
														}
													}
												}
											}
										}
									}
								}
							}
							lOrderItem.setDisplayAddon((JsonArray) new JsonParser().parse(lDisplayAddon.toString()));
							lSearchDataJson.getJSONObject(LiteralConstants.SERVICE_PARAMS).put(LiteralConstants.FILTERS, lUpdatedFilterJsonArray);
						}
						lOrderItem.setSearch_data(new JsonParser().parse(lSearchDataJson.toString()));
					}
					
					if (lResultSet.getString(LiteralConstants.OFFER_PARAMS) != null) {
						lOrderItem.setOffer_params(new JsonParser().parse(lResultSet.getString(LiteralConstants.OFFER_PARAMS)));
					}
					if (lResultSet.getString(LiteralConstants.BILLING_CYCLE) != null) {
						lOrderItem.setBilling_cycle(lResultSet.getString(LiteralConstants.BILLING_CYCLE));
					}
					if (lResultSet.getDate(WorkflowConstants.SERVICE_START_DATE) != null) {
						lOrderItem.setService_start_date(lResultSet.getDate(WorkflowConstants.SERVICE_START_DATE));
					}
					if (lResultSet.getDate(LiteralConstants.SERVICE_END_DATE) != null) {
						lOrderItem.setService_end_date(lResultSet.getDate(LiteralConstants.SERVICE_END_DATE));
					}
					// Set logging, aggregate and billing frequencies
					Frequency frequency = new Frequency();
					frequency.setLogging(new Duration(lResultSet.getString(LiteralConstants.LOGGING_FREQUENCY_UNIT),
							lResultSet.getInt(LiteralConstants.LOGGING_FREQUENCY_VALUE) != 0
									? lResultSet.getInt(LiteralConstants.LOGGING_FREQUENCY_VALUE)
									: null));
					frequency.setAggregate(new Duration(lResultSet.getString("aggregation_frequency_unit"),
							lResultSet.getInt("aggregation_frequency_value") != 0
									? lResultSet.getInt("aggregation_frequency_value")
									: null));
					frequency.setBilling(new Duration(lResultSet.getString(LiteralConstants.BILLING_FREQUENCY_UNIT),
							lResultSet.getInt(LiteralConstants.BILLING_FREQUENCY_VALUE) != 0
									? lResultSet.getInt(LiteralConstants.BILLING_FREQUENCY_VALUE)
									: null));
					lOrderItem.setFrequency(frequency);
					if (lResultSet.getString(LiteralConstants.LOG_LEVEL) != null)
						lOrderItem.setLog_level(lResultSet.getString(LiteralConstants.LOG_LEVEL));

					if (lResultSet.getString("log_params") != null)
						lOrderItem.setLog_params(new JsonParser().parse(lResultSet.getString("log_params")));

					if (lResultSet.getString(LiteralConstants.CONSUMABLE_UNIT_FIELDS) != null
							&& !lResultSet.getString(LiteralConstants.CONSUMABLE_UNIT_FIELDS).equals(""))
						lOrderItem.setConsumable_unit_fields(
								(JsonArray) new JsonParser().parse(lResultSet.getString(LiteralConstants.CONSUMABLE_UNIT_FIELDS)));
					// Add version at order item level
					lOrderItem.setVersion(lResultSet.getString(LiteralConstants.ORDER_ITEM_VERSION));
					lOrderItem.setIsFulfilmentRequired(lResultSet.getString(LiteralConstants.IS_FULFILMENT_REQUIRED).toString());
					lOrderItem.setProductCategoryId(lResultSet.getString(LiteralConstants.PRODUCT_CATEGORY_ID));
					lOrderItem.setDecimalQuantityEnabled(lResultSet.getBoolean(LiteralConstants.IS_DECIMAL_QTY_ENABLED));
					Set<OrderDeliverySlotDetails> lSlotSet = new LinkedHashSet<>();
					for (OrderDeliverySlotDetails lSlot : lDeliverySlotDetails.values()) {
						if (lSlot.getOrderItemId().equalsIgnoreCase(lOrderItem.getItemId())) {
							lSlotSet.add(lSlot);
						}
					}
					lOrderItem.setDeliverySlots(lSlotSet.stream().collect(Collectors.toList()));
					if (StringUtils.isNotBlank(lResultSet.getString("orderitem_additional_details"))) {
						JSONObject lAdditionalDetailsJson = new JSONObject(
								lResultSet.getString("orderitem_additional_details"));
						//GEMFMT-1853 STARTS
						if(lAdditionalDetailsJson.has(WorkflowConstants.TAX_RATE) && lAdditionalDetailsJson.has(WorkflowConstants.CESS_RATE) && lAdditionalDetailsJson.has(WorkflowConstants.CESS_IN_QUANTUM)) {
						Percent percent =new Percent();
						percent.setCessRate(lAdditionalDetailsJson.optString(WorkflowConstants.CESS_RATE, ""));
						percent.setCessInQuantum(lAdditionalDetailsJson.optString(WorkflowConstants.CESS_IN_QUANTUM, ""));
						percent.setTaxRate(lAdditionalDetailsJson.optString(WorkflowConstants.TAX_RATE, ""));
						
						TenderGstData tenderGstData = new TenderGstData();
						tenderGstData.setPercent(percent);
						lOrderItem.setTenderGstData(tenderGstData);
						}
						//GEMFMT-1853 ENDS
						lOrderItem.setSkuId(lAdditionalDetailsJson.optString(LiteralConstants.SKU_ID, ""));
						lOrderItem.setUom(lAdditionalDetailsJson.optString("uom", ""));
						lOrderItem.setIctVariant(lAdditionalDetailsJson.has(WorkflowConstants.IS_ICT_VARIANT)
								? lAdditionalDetailsJson.optBoolean(WorkflowConstants.IS_ICT_VARIANT, false)
								: false);
						if (lAdditionalDetailsJson.has(LiteralConstants.PAYMENT_PLAN)) {
							JSONArray lPaymentPlans = lAdditionalDetailsJson.getJSONArray(LiteralConstants.PAYMENT_PLAN);
							List<PaymentPlan> lPaymentPlansList = new ArrayList<PaymentPlan>();
							for (int i = 0; i < lPaymentPlans.length(); i++) {
								JSONObject lPaymentPlanJson = lPaymentPlans.getJSONObject(i);
								PaymentPlan lPaymentPlan = new PaymentPlan();
								lPaymentPlan.setMode(lPaymentPlanJson.optString("mode"));
								lPaymentPlan.setStage(lPaymentPlanJson.optString(LiteralConstants.STAGE));
								lPaymentPlan.setPercentage(lPaymentPlanJson.optString(LiteralConstants.PERCENTAGE) != null
										? new BigDecimal(lPaymentPlanJson.optString(LiteralConstants.PERCENTAGE))
										: new BigDecimal(WorkflowConstants.GEM_ZERO));
								lPaymentPlansList.add(lPaymentPlan);
							}
							lOrderItem.setPaymentPlans(lPaymentPlansList);
						}
						if (lAdditionalDetailsJson.has(LiteralConstants.ADDON_PRICE))
							lOrderItem.setAddonPrice(
									new JsonParser().parse(lAdditionalDetailsJson.optString(LiteralConstants.ADDON_PRICE, "")));
						if (lAdditionalDetailsJson.has(LiteralConstants.PVC_ENABLE) && (lAdditionalDetailsJson
								.getJSONObject(LiteralConstants.PVC_ENABLE).optString("applicable", "").equalsIgnoreCase("yes")))
							lOrderItem.setPvcEnable(true);
						else
							lOrderItem.setPvcEnable(false);
						if (lAdditionalDetailsJson.has("svc_enable") && (lAdditionalDetailsJson
								.getJSONObject("svc_enable").optString("applicable", "").equalsIgnoreCase("yes")))
							lOrderItem.setSvcEnable(true);
						else
							lOrderItem.setSvcEnable(false);
						if (lAdditionalDetailsJson.has(LiteralConstants.INVOICING_PARAM) && !lAdditionalDetailsJson.isNull(LiteralConstants.INVOICING_PARAM)) {
							JSONObject invoicingParam = lAdditionalDetailsJson.optJSONObject(LiteralConstants.INVOICING_PARAM);
							if(invoicingParam != null) {
							if (invoicingParam.has(WorkflowConstants.INVOICE_TYPE) && !invoicingParam.isNull(WorkflowConstants.INVOICE_TYPE) ) {
								JSONObject invoiceType = invoicingParam.getJSONObject(WorkflowConstants.INVOICE_TYPE);
								lOrder.setInvoiceType(invoiceType.getString(LiteralConstants.VAL));
								if (lOrder.getInvoiceType().equalsIgnoreCase("time_bound")
										|| lOrder.getInvoiceType().equalsIgnoreCase("quantity_bound")
										|| lOrder.getInvoiceType().equalsIgnoreCase("price_bound"))
									lOrder.setGenerateServiceInvoice(true);
								Specification lSpecification = new Specification();
								lSpecification.setDisplayName(invoiceType.getString(LiteralConstants.DISPLAY_NAME_1));
								lSpecification.setVariableName(invoiceType.getString(LiteralConstants.VAL));
								lOrderItem.setInvoiceType(lSpecification);
							}
							if (invoicingParam.has(LiteralConstants.INVOICING_QUANTITY_PARAMS)) {
								JSONArray invoicingQuantityParams = invoicingParam
										.optJSONArray(LiteralConstants.INVOICING_QUANTITY_PARAMS);
								if (invoicingQuantityParams != null && invoicingQuantityParams.length() > 0) {
									Specification lSpecification = new Specification();
									lSpecification.setDisplayName(
											invoicingQuantityParams.getJSONObject(0).optString(LiteralConstants.DISPLAY_NAME_1));
									lSpecification.setVariableName(invoicingQuantityParams.getJSONObject(0)
											.optString(LiteralConstants.VARIABLE_NAME));
									lSpecification.setCode(
											invoicingQuantityParams.getJSONObject(0).optString(LiteralConstants.CODE));
									lOrderItem.setInvoicingQuantityParams(lSpecification);
								}
							}
						 } 
						}
						//uber changes 
						if(lAdditionalDetailsJson.has(LiteralConstants.IS_SPOT_HIRING_ITEM))
							lOrderItem.setSpotHiringItem(lAdditionalDetailsJson.getBoolean(LiteralConstants.IS_SPOT_HIRING_ITEM));
						
					} else {
						lOrderItem.setSkuId("");
						lOrderItem.setUom("");
						lOrderItem.setIctVariant(false);
						lOrderItem.setPvcEnable(false);
						lOrderItem.setSvcEnable(false);
					}
					if (lOrder.getOffering_type().equals(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)
							&& StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.TECHNICAL_PARAMS))) {
						JSONObject lTpJson = new JSONObject(lResultSet.getString(LiteralConstants.TECHNICAL_PARAMS));
						if (lTpJson != null && lTpJson.has(LiteralConstants.RESULT)) {
							JSONObject lResult = lTpJson.getJSONObject(LiteralConstants.RESULT);
							if (lResult.has(LiteralConstants.SPECIFICATIONS)) {
								JSONObject specifications = lResult.getJSONObject(LiteralConstants.SPECIFICATIONS);
								if (specifications.has(LiteralConstants.INVOICING_PARAMS) && !specifications.isNull(LiteralConstants.INVOICING_PARAMS)) {
									JSONObject invoicingParam = specifications.optJSONObject(LiteralConstants.INVOICING_PARAMS);
									if(invoicingParam != null) {
									if (invoicingParam.has(WorkflowConstants.INVOICE_TYPE) && !invoicingParam.isNull(WorkflowConstants.INVOICE_TYPE)) {
										JSONObject invoiceType = invoicingParam.getJSONObject(WorkflowConstants.INVOICE_TYPE);
										lOrder.setInvoiceType(invoiceType.getString(LiteralConstants.VAL));
										if (lOrder.getInvoiceType().equalsIgnoreCase("time_bound")
												|| lOrder.getInvoiceType().equalsIgnoreCase("quantity_bound")
												|| lOrder.getInvoiceType().equalsIgnoreCase("price_bound"))
											lOrder.setGenerateServiceInvoice(true);
										Specification lSpecification = new Specification();
										lSpecification.setDisplayName(invoiceType.getString(LiteralConstants.DISPLAY_NAME_1));
										lSpecification.setVariableName(invoiceType.getString(LiteralConstants.VAL));
										lOrderItem.setInvoiceType(lSpecification);
									}
									if (invoicingParam.has(LiteralConstants.INVOICING_QUANTITY_PARAMS)) {
										JSONArray invoicingQuantityParams = invoicingParam
												.optJSONArray(LiteralConstants.INVOICING_QUANTITY_PARAMS);
										if (invoicingQuantityParams != null && invoicingQuantityParams.length() > 0) {
											Specification lSpecification = new Specification();
											lSpecification.setDisplayName(
													invoicingQuantityParams.getJSONObject(0).optString(LiteralConstants.DISPLAY_NAME_1));
											lSpecification.setVariableName(invoicingQuantityParams.getJSONObject(0)
													.optString(LiteralConstants.VARIABLE_NAME));
											lSpecification.setCode(
													invoicingQuantityParams.getJSONObject(0).optString(LiteralConstants.CODE));
											lOrderItem.setInvoicingQuantityParams(lSpecification);
										}
									}
								 } 
								}
								if (specifications.has(LiteralConstants.OUTPUT_DATA_1)) {
									if (specifications.getJSONObject(LiteralConstants.OUTPUT_DATA_1).has(LiteralConstants.TOTAL)) {
										JSONObject outputData = specifications.getJSONObject(LiteralConstants.OUTPUT_DATA_1)
												.getJSONObject(LiteralConstants.TOTAL);
										Specification lSpecification = new Specification();
										lSpecification.setDisplayName(outputData.getString(LiteralConstants.DISPLAY_NAME_1));
										lSpecification.setVariableName(outputData.getString(LiteralConstants.VARIABLE_NAME));
										lOrderItem.setOutputData(lSpecification);
									}
								}
								/*
								 * GEMFMT-2279 changes START 
								 * To update display name and hint for service bid order addons.
								 */
								if (specifications.has(WorkflowConstants.SPEC_DATA) && !specifications.isNull(WorkflowConstants.SPEC_DATA) 
										&& specifications.getJSONObject(WorkflowConstants.SPEC_DATA).has(WorkflowConstants.ADDON) 
											&& !specifications.getJSONObject(WorkflowConstants.SPEC_DATA).isNull(WorkflowConstants.ADDON)) {
									JSONObject lAddonDisplay = specifications.getJSONObject(WorkflowConstants.SPEC_DATA).getJSONObject(WorkflowConstants.ADDON);
									lOrderItem.setBidAddonDisplay(lAddonDisplay.toJSONArray(lAddonDisplay.names()));
								}
								/* GEMFMT-2279 changes END */
							}
						}
					}

					if (lResultSet.getString(LiteralConstants.ORDER_ITEM_RAILWAY_EXTRA_PARAMS) != null
							&& !lResultSet.getString(LiteralConstants.ORDER_ITEM_RAILWAY_EXTRA_PARAMS).equals("")) {
						lOrderItem.setRailwayExtraParams(
								new JsonParser().parse(lResultSet.getString(LiteralConstants.ORDER_ITEM_RAILWAY_EXTRA_PARAMS)));
					}
					lOrderItems.put(orderItemId, lOrderItem);
					if (lOrder.getOrderItems() == null)
						lOrder.setOrderItems(new ArrayList<OrderItem>());

					lOrder.addOrderItem(lOrderItem);
				}
				String lConsigneeArxId = lResultSet.getString(LiteralConstants.CONSIGNEE_ARX_ID);
				Consignee lConsignee = new Consignee();
				if (lConsignees.get(lConsigneeArxId) == null) {
					lConsignee.setPost_id(lResultSet.getString(WorkflowConstants.CONSIGNEE_POST_ID));
					lConsignee.setArx_user_id(lResultSet.getString(LiteralConstants.CONSIGNEE_ARX_ID));
					lConsignee.setOrderNumber(lResultSet.getString(LiteralConstants.CONTRACT_NUMBER));
					lConsignee.setShipping_address(new ConsigneeAddress());
					lConsignee.getShipping_address().setName(lResultSet.getString(LiteralConstants.CONSIGNEE_NAME));
					lConsignee.getShipping_address().setEmail(lResultSet.getString("consignee_email"));
					lConsignee.getShipping_address().setNickName(lResultSet.getString("consignee_nick_name"));
					lConsignee.getShipping_address().setAddress(lResultSet.getString("consignee_address"));
					lConsignee.getShipping_address().setArea(lResultSet.getString("consignee_area"));
					lConsignee.getShipping_address().setCity(lResultSet.getString("consignee_city"));
					lConsignee.getShipping_address().setState(lResultSet.getString("consignee_state"));
					lConsignee.getShipping_address().setZip(lResultSet.getString("consignee_zip"));
					lConsignee.getShipping_address().setCountry(lResultSet.getString("consignee_country"));
					lConsignee.getShipping_address().setLandmark(lResultSet.getString("consignee_landmark"));
					lConsignee.getShipping_address().setLandline(lResultSet.getString("consignee_landline"));
					lConsignee.getShipping_address().setMobile(lResultSet.getString("consignee_mobile"));
					lConsignee.setGstin(lResultSet.getString("consignee_gstin"));
					/* START changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */
					lConsignee.setOrganizationName(lResultSet.getString("consignee_organizationName"));
					lConsignee.setDepartmentName(lResultSet.getString("consignee_departmentName"));
					/* END changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */
				} else {
					lConsignee = lConsignees.get(lConsigneeArxId);
				}

				String shipmentNumber = lResultSet.getString(WorkflowConstants.SHIPMENT_NUMBER);
				Shipment lShipment = new Shipment();
				if (lShipments.get(shipmentNumber) == null) {
					lShipment.setNumber(lResultSet.getString(WorkflowConstants.SHIPMENT_NUMBER));
					lShipment.setConsignee_arx_id(lResultSet.getString(LiteralConstants.CONSIGNEE_ARX_ID));
					lShipment.setPost_id(lResultSet.getString(WorkflowConstants.CONSIGNEE_POST_ID));
					lShipment.setOrder_number(lResultSet.getString(LiteralConstants.CONTRACT_NUMBER));
					lShipment.setParentShipmentNumber(lResultSet.getString("parentShipmentNumber"));
					lShipment.setGemInvoiceNo(lResultSet.getString(WorkflowConstants.DB_GEM_INVOICE_NO));
					lShipment.setSellerInvoiceNo(lResultSet.getString("sellerInvoiceNo"));
					lShipment.setInvoiceDate(lResultSet.getTimestamp(WorkflowConstants.INVOICE_DATE));
					if (lShipment.getInvoiceDate() != null
							&& lShipment.getInvoiceDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
									.compareTo(lInvoiceEncryptionCutOffDate) >= 0) {
						lShipment.setDisplayEncryptedShipmentNumber(Boolean.TRUE);
					} else {
						lShipment.setDisplayEncryptedShipmentNumber(Boolean.FALSE);
					}
					lShipment.setDispatchMode(lResultSet.getString("dispatchMode"));
					lShipment.setTracking_code(lResultSet.getString(LiteralConstants.TRACKING_CODE));
					lShipment.setReceivedDateTime(lResultSet.getTimestamp(LiteralConstants.RECEIVED_DATE_TIME));
					lShipment.setAcceptanceDate(lResultSet.getTimestamp(LiteralConstants.ACCEPTANCE_DATE_TIME));
					lShipment.setTotal(new Amount());
					lShipment.getTotal().setValue(lResultSet.getBigDecimal("shipmentTotalValue"));
					lShipment.getTotal().setCurrency(lResultSet.getString("shipmentTotalCurrency"));
					lShipment.setWfStage(lResultSet.getString("shipmentStage"));
					lShipment.setWfStatus(lResultSet.getString("shipmentStatus"));
					lShipment.setWfAction(lResultSet.getString(LiteralConstants.WFACTION));
					lShipment.setProject(lResultSet.getString("shipmentProject"));
					lShipment.setStageCaption(lResultSet.getString("shipmentStageCaption"));
					lShipment.setStatusCaption(lResultSet.getString("shipmentStatusCaption"));
					if (lResultSet.getTimestamp("createdOn") != null) {
						lShipment.setCreateOn(lResultSet.getTimestamp("createdOn"));
					}
					if (lResultSet.getTimestamp(LiteralConstants.LAST_UPDATED_ON) != null) {
						lShipment.setLastUpdatedOn(lResultSet.getTimestamp(LiteralConstants.LAST_UPDATED_ON));
					}
					lShipment.setTracking_url(lResultSet.getString(LiteralConstants.TRACKING_URL));
					lShipment.setPrc_id(lResultSet.getString("prc_id"));
					lShipment.setCrac_id(lResultSet.getString("crac_id"));
					lShipment.setPaymentData(lResultSet.getString("paymentData"));
					boolean isOldPaymentStructure = false;
					if (StringUtils.isNotBlank(lShipment.getPaymentData())) {
						JSONObject lJsonObject = new JSONObject(lShipment.getPaymentData());
						if (lJsonObject != null) {
							if (!lJsonObject.has(LiteralConstants.PAYLOAD)) {
								isOldPaymentStructure = true;
							} else if (lJsonObject.has(LiteralConstants.PAYLOAD) && lJsonObject.getJSONArray(LiteralConstants.PAYLOAD) != null) {
								isOldPaymentStructure = false;
							}
						}
					}
					lShipment.setOldPaymentStructure(isOldPaymentStructure);
					lShipment.setPaymentType(lResultSet.getString("paymentType"));
					lShipment.setShipped_at(lResultSet.getTimestamp("dispatch_date"));
					lShipment.setDeliveryDate(lResultSet.getTimestamp("shipment_delivery_date"));
					lShipment.setBillingAddress(lResultSet.getString(WorkflowConstants.BILLING_ADDRESS_1));
					lShipment.setCrac_doc_url(lResultSet.getString("cracDocUrl"));
					lShipment.setSeller_invoice_document_path(lResultSet.getString(LiteralConstants.SELLER_INVOICE_DOCUMENT_PATH));
					lShipment.setSeller_shipment_invoice_doc_name(
							lResultSet.getString("seller_shipment_invoice_doc_name"));
					lShipment.setVendorGstinStatus(lResultSet.getString("vendor_gstin_status"));
					lShipment.setEncryptedShipmentNumber(EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(
							lResultSet.getString(WorkflowConstants.SHIPMENT_NUMBER), ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY))));
					lShipment.setTypeOfTransport(lResultSet.getString("typeOfTransport"));
					lShipment.setTypeOfPackages(lResultSet.getString("typeOfPackages"));
					lShipment.setNumberOfPackages(lResultSet.getString("numberOfPackages"));
					lShipment.setOnlineMediumName(lResultSet.getString("onlineMediumName"));
					lShipment.setDeliveryProofDocumentPath(lResultSet.getString(LiteralConstants.DELIVERY_PROOF_DOCUMENT_PATH));
					lShipment.setDeliveryProofDocumentName(lResultSet.getString("delivery_proof_document_name"));
					if (lShipment.getCreateOn() != null && lShipment.getCreateOn().after(lDispatchSlipStartDate)) {
						lShipment.setDisplayDispatchSlip(true);
					} else {
						lShipment.setDisplayDispatchSlip(false);
					}
					lShipment.setMkp_shipment_id(lResultSet.getString(LiteralConstants.MKP_SHIPMENT_ID));
					lShipment.setInvoice_type(lResultSet.getString(WorkflowConstants.INVOICE_TYPE));
					lShipment.setAdditionalDetails(lResultSet.getString(LiteralConstants.SHIPMENT_ADDITIONAL_DETAILS));
					if (StringUtils.isNotBlank(lShipment.getAdditionalDetails())) {
						JSONObject additionalDetails = new JSONObject(lShipment.getAdditionalDetails());
						if (StringUtils.isNotBlank(additionalDetails.optString(LiteralConstants.E_WAY_BILL_DOCUMENT_PATH)))
							lShipment.setDisplayEwayBillDocument(Boolean.TRUE);
						else
							lShipment.setDisplayEwayBillDocument(Boolean.FALSE);
						String isEsignDone = additionalDetails.optString(LiteralConstants.IS_ESIGN_DONE);
						if (isEsignDone != null) {
							lShipment.setDisplayEsignDocuments(isEsignDone.equalsIgnoreCase("N"));
						} else {
							lShipment.setDisplayEsignDocuments(Boolean.FALSE);
						}
					} else {
						lShipment.setDisplayEwayBillDocument(Boolean.FALSE);
						lShipment.setDisplayEsignDocuments(Boolean.FALSE);
					}
					if (lOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES)
							&& StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.SHIPMENT_ADDITIONAL_DETAILS))) {
						JSONObject lServiceExtraParam = new JSONObject(
								lResultSet.getString(LiteralConstants.SHIPMENT_ADDITIONAL_DETAILS));
						lShipment.setBillingStartDate(
								StringUtils.getDateFromString(lServiceExtraParam.optString(WorkflowConstants.BILLING_START_DATE)));
						lShipment.setBillingEndDate(
								StringUtils.getDateFromString(lServiceExtraParam.optString(WorkflowConstants.BILLING_END_DATE)));
						lShipment.setServiceCode(lServiceExtraParam.optString(LiteralConstants.SERVICE_CODE));
					}
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.SHIPMENT_SERVICE_ACCEPTED_DATA))) {
						JSONObject lServiceAcceptedData = new JSONObject(
								lResultSet.getString(LiteralConstants.SHIPMENT_SERVICE_ACCEPTED_DATA));
						if (lServiceAcceptedData.has(WorkflowConstants.INVOICE)) {
							lShipment.setCracAmount(new Amount());
							JSONObject lTotalAfterDeductionAmount = lServiceAcceptedData.getJSONObject(WorkflowConstants.INVOICE)
									.getJSONObject("total_after_deduction");
							lShipment.getCracAmount()
									.setValue(new BigDecimal(lTotalAfterDeductionAmount.getDouble("value")));
							lShipment.getCracAmount().setCurrency(lTotalAfterDeductionAmount.getString("currency"));
							//GEMFMT-2702 start
							lShipment.setClaimRefNo(lServiceAcceptedData.optString("claimRefNo"));
							//GEMFMT-2702 ends
						} else if (lServiceAcceptedData.has("rejected_reason")) {
							lShipment.setRejectedReason(lServiceAcceptedData.getString("rejected_reason"));
							if (lServiceAcceptedData.getBoolean("is_rejected"))
								lShipment.setInvoiceStatus("Rejected");
						}
					}
				} else {
					lShipment = lShipments.get(shipmentNumber);
				}

				String lShipmentItemId = lResultSet.getString("shipmentitem_id");
				if (lShipmentItems.get(lShipmentItemId) == null) {
					ShipmentItem lShipmentItem = new ShipmentItem();
					lShipmentItem.setItemId(lResultSet.getString("shipmentitem_id"));
					lShipmentItem.setOrder_item_id(lResultSet.getString(WorkflowConstants.ORDER_ITEM_ID));
					OrderItem lItem = lOrderItems.get(lShipmentItem.getOrder_item_id());
					if (lItem != null) {
						if (StringUtils.isNotBlank(lShipment.getIsIctVariant())) {
							boolean isIctVarient = Boolean.valueOf(lShipment.getIsIctVariant());
							if (isIctVarient && !lItem.isIctVariant()) {
								lShipment.setIsIctVariant(Boolean.toString(false));
							}
						} else {
							lShipment.setIsIctVariant(Boolean.toString(lItem.isIctVariant()));
						}
					} else {
						lShipment.setIsIctVariant(Boolean.toString(false));
					}
					//GEMFMT-2582
					Specification lSpecification = lItem.getInvoiceType();
					if(lShipment.getParentShipmentNumber().equals("-1") && (lSpecification == null || StringUtils.isEmpty(lSpecification.getVariableName()))) {
						lShipmentItem.setOfflineItem(true);
					}
					lShipmentItem.setShipmentNumber(lResultSet.getString(WorkflowConstants.SHIPMENT_NUMBER));
					lShipmentItem.setHSNCode(lResultSet.getString(LiteralConstants.HSN_CODE));
					lShipmentItem.setCGST(lResultSet.getBigDecimal(LiteralConstants.CGST_1));
					lShipmentItem.setSGST(lResultSet.getBigDecimal(LiteralConstants.SGST_1));
					lShipmentItem.setB_sgst(lResultSet.getBigDecimal("b_sgst"));
					lShipmentItem.setB_igst(lResultSet.getBigDecimal("b_igst"));
					lShipmentItem.setB_utgst(lResultSet.getBigDecimal("b_utgst"));
					lShipmentItem.setTotalGST(lResultSet.getBigDecimal("totalGST"));
					lShipmentItem.setCESS(lResultSet.getBigDecimal(LiteralConstants.CESS_1));
					lShipmentItem.setFreight(new Freight());
					lShipmentItem.getFreight().setTotalValue(lResultSet.getBigDecimal("total_freight_value"));
					lShipmentItem.getFreight().setCGST(lResultSet.getBigDecimal("freight_CGST"));
					lShipmentItem.getFreight().setSGST_UGST_IGST(lResultSet.getBigDecimal("freight_SGST_UGST_IGST"));
					lShipmentItem.getFreight().setSGST(lResultSet.getBigDecimal(LiteralConstants.SGST_1));
					lShipmentItem.getFreight().setIGST(lResultSet.getBigDecimal(LiteralConstants.FREIGHT_IGST));
					lShipmentItem.getFreight().setUTGST(lResultSet.getBigDecimal(LiteralConstants.FREIGHT_UTGST));
					lShipmentItem.getFreight().setSGST(lResultSet.getBigDecimal(LiteralConstants.FREIGHT_SGST));
					lShipmentItem.getFreight().setCESS(lResultSet.getBigDecimal("freight_CESS"));
					lShipmentItem.getFreight().setGST(lResultSet.getBigDecimal("freight_GST"));
					lShipmentItem.getFreight().setValue(lResultSet.getBigDecimal(LiteralConstants.FRIEGHT_VALUE));
					lShipmentItem.getFreight().setCurrency(lResultSet.getString("frieghtCurrency"));
					if ((lOrder.getFreightChargesLimit().getValue().compareTo(lZeroBigDecimal)) > 0) {
						if (lResultSet.getBigDecimal(LiteralConstants.FRIEGHT_VALUE) != null)
							lOrder.setRemainingFreightChargesLimit(lOrder.getRemainingFreightChargesLimit()
									.subtract(lResultSet.getBigDecimal(LiteralConstants.FRIEGHT_VALUE))
									.setScale(2, BigDecimal.ROUND_HALF_EVEN));
					}
					lShipmentItem.setUnitPrice(new Amount());
					lShipmentItem.getUnitPrice().setValue(lResultSet.getBigDecimal("unitPriceValue"));
					lShipmentItem.getUnitPrice().setCurrency(lResultSet.getString("unitPriceCurrency"));
					lShipmentItem.setUnit(lResultSet.getString("itemUnit"));
					lShipmentItem.setTotalPrice(new Amount());
					lShipmentItem.getTotalPrice().setCurrency(lResultSet.getString("shipmentItemTotalCurrency"));
					lShipmentItem.getTotalPrice().setValue(lResultSet.getBigDecimal("shipmentItemTotalValue"));
					lShipmentItem.setAcknowledgement(lResultSet.getString("acknowledgement"));
					if (StringUtils.isNotBlank(lResultSet.getString("shipmentItemQuantity"))) {
						lShipmentItem.setQuantity(lResultSet.getBigDecimal("shipmentItemQuantity"));
					} else {
						lShipmentItem.setQuantity(lZeroBigDecimal);
					}
					if (StringUtils.isNotBlank(lResultSet.getString("shipmentItemDispatchedQty"))) {
						lShipmentItem.setDispatchedQty(lResultSet.getBigDecimal("shipmentItemDispatchedQty"));
					} else {
						lShipmentItem.setDispatchedQty(lZeroBigDecimal);
					}
					if (StringUtils.isNotBlank(lResultSet.getString("shipmentReceivedQty"))) {
						lShipmentItem.setReceivedQty(lResultSet.getBigDecimal("shipmentReceivedQty"));
					} else {
						lShipmentItem.setReceivedQty(lZeroBigDecimal);
					}
					if (StringUtils.isNotBlank(lResultSet.getString("shipmentItemAcceptedQty"))) {
						lShipmentItem.setAcceptedQty(lResultSet.getBigDecimal("shipmentItemAcceptedQty"));
					} else {
						lShipmentItem.setAcceptedQty(lZeroBigDecimal);
					}
					if (lMaxExpectedDeliveryDate != null) {
						Date lExpectedDeliveryDate = lResultSet.getTimestamp(LiteralConstants.EXPECTED_DELIVERY_DATE);
						if (lExpectedDeliveryDate != null
								&& lExpectedDeliveryDate.compareTo(lMaxExpectedDeliveryDate) > 0) {
							lMaxExpectedDeliveryDate = lExpectedDeliveryDate;
						}
					} else {
						lMaxExpectedDeliveryDate = lResultSet.getTimestamp(LiteralConstants.EXPECTED_DELIVERY_DATE);
					}
					if(null != lOrderCreatedOn) {
						lShipmentItem
						.setDisplayStaggeredDelivery(lOrderCreatedOn.compareTo(lStaggeredDeliveryCutOffDate) >= 0);
					}
					String lDeliverySlotId = lResultSet.getString("delivery_slot_id");
					lShipmentItem.setDeliverySlotId(lDeliverySlotId);
					if (lDeliverySlotId != null && lDeliverySlotDetails.get(lDeliverySlotId) != null
							&& lShipment.getInvoice_type().equalsIgnoreCase(WorkflowConstants.NEW)) {
						OrderDeliverySlotDetails lDeliverySlot = lDeliverySlotDetails.get(lDeliverySlotId);
						lDeliverySlot.setPendingQty(
								lDeliverySlot.getPendingQty().subtract(lShipmentItem.getDispatchedQty()));
						lDeliverySlotDetails.put(lDeliverySlotId, lDeliverySlot);
					}
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.SHIPMENT_ITEM_REJECTED_QTY))) {
						lShipmentItem.setRejectedQty(lResultSet.getBigDecimal(LiteralConstants.SHIPMENT_ITEM_REJECTED_QTY));
						if (lResultSet.getBigDecimal(LiteralConstants.SHIPMENT_ITEM_REJECTED_QTY).compareTo(lZeroBigDecimal) == 1
								&& !StringUtils.isNotBlank(lShipmentItem.getAcknowledgement())) {
							lShipmentItem.setShowFlag(true);
							lShipment.setDisplayShipment(true);
						} else {
							lShipmentItem.setShowFlag(false);
							if (lShipment.getDisplayShipment() == null) {
								lShipment.setDisplayShipment(false);
							}
						}
					} else {
						lShipmentItem.setRejectedQty(lZeroBigDecimal);
						lShipmentItem.setShowFlag(false);
						lShipment.setDisplayShipment(false);
					}
					if (lShipment.getWfStatus().equalsIgnoreCase("ShipmentReceived")
							|| lShipment.getWfStatus().equalsIgnoreCase(WorkflowConstants.GEMSHIPMENT_STAGE_SHIPMENTACCEPTED)) {
						lShipmentItem.setPendingItemToShip(
								lShipmentItem.getQuantity().subtract(lShipmentItem.getReceivedQty()));
					} else {
						lShipmentItem.setPendingItemToShip(
								lShipmentItem.getQuantity().subtract(lShipmentItem.getDispatchedQty()));
					}
					BigDecimal totalPendingReplacementQty = lShipment.getTotalReplPendingQty() != null
							? lShipment.getTotalReplPendingQty()
							: lZeroBigDecimal;
					BigDecimal notReceivedQty;
					if (lShipment.getWfStatus().equalsIgnoreCase(WfStageConstants.SHIPMENT_DISPATCHED)
							|| lShipment.getWfStatus().equalsIgnoreCase(WfStageConstants.SHIPMENT_DELIVERED)) {
						notReceivedQty = lZeroBigDecimal;
					} else {
						BigDecimal receivedQty = lShipmentItem.getReceivedQty() == null ? lZeroBigDecimal
								: lShipmentItem.getReceivedQty();
						notReceivedQty = lShipmentItem.getDispatchedQty().subtract(receivedQty);
						if (!StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.REPLACEMENT_QTY))
								|| lResultSet.getBigDecimal(LiteralConstants.REPLACEMENT_QTY).compareTo(lZeroBigDecimal) == 0) {
							BigDecimal generatedReplacementInvoiceQty = getTotalInvoiceTypeQtyShipped(
									lShipment.getNumber(), lShipmentItem.getOrder_item_id(), WorkflowConstants.REPLACEMENT);
							notReceivedQty = notReceivedQty.subtract(generatedReplacementInvoiceQty);
						}
					}
					totalPendingReplacementQty = totalPendingReplacementQty.add(notReceivedQty);
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.REPLACEMENT_QTY))) {
						lShipmentItem.setReplacementQty(lResultSet.getBigDecimal(LiteralConstants.REPLACEMENT_QTY));
						if (lResultSet.getBigDecimal(LiteralConstants.REPLACEMENT_QTY).compareTo(lZeroBigDecimal) == 1) {
							BigDecimal totalReplacementQty = getTotalInvoiceTypeQtyShipped(lShipment.getNumber(),
									lShipmentItem.getOrder_item_id(), WorkflowConstants.REPLACEMENT);
							BigDecimal remainingReplQty = lResultSet.getBigDecimal(LiteralConstants.REPLACEMENT_QTY)
									.subtract(totalReplacementQty);
							lShipmentItem.setPendingReplQty(remainingReplQty);

							totalPendingReplacementQty = totalPendingReplacementQty.add(remainingReplQty);
						} else {
							lShipmentItem.setPendingReplQty(lZeroBigDecimal);
						}
					} else {
						lShipmentItem.setReplacementQty(lZeroBigDecimal);
						lShipmentItem.setPendingReplQty(lZeroBigDecimal);
					}
					lShipment.setTotalReplPendingQty(totalPendingReplacementQty);
					lShipmentItem.setPendingReplQty(lShipmentItem.getPendingReplQty().add(notReceivedQty));
					if (totalPendingReplacementQty.compareTo(lZeroBigDecimal) == 1) {
						lShipment.setDisplayReplInvoice(true);
					} else {
							lShipment.setDisplayReplInvoice(false);
					}
					
					BigDecimal totalPendingRectificationQty = lShipment.getTotalRectifPendingQty() != null
							? lShipment.getTotalRectifPendingQty()
							: lZeroBigDecimal;
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.RECTIFICATION_QTY))) {
						lShipmentItem.setRectificationQty(lResultSet.getBigDecimal(LiteralConstants.RECTIFICATION_QTY));
						if (lResultSet.getBigDecimal(LiteralConstants.RECTIFICATION_QTY).compareTo(lZeroBigDecimal) == 1) {
							BigDecimal totalRectifQty = getTotalInvoiceTypeQtyShipped(lShipment.getNumber(),
									lShipmentItem.getOrder_item_id(), WorkflowConstants.RECTIFICATION);
							BigDecimal remainingRectifQty = lResultSet.getBigDecimal(LiteralConstants.RECTIFICATION_QTY)
									.subtract(totalRectifQty);
							lShipmentItem.setPendingRectifQty(remainingRectifQty);

							totalPendingRectificationQty = totalPendingRectificationQty.add(remainingRectifQty);
						} else {
							lShipmentItem.setPendingRectifQty(lZeroBigDecimal);
						}

					} else {
						lShipmentItem.setPendingRectifQty(lZeroBigDecimal);
						lShipmentItem.setRectificationQty(lZeroBigDecimal);
					}
					lShipment.setTotalRectifPendingQty(totalPendingRectificationQty);

					if (totalPendingRectificationQty.compareTo(lZeroBigDecimal) == 1) {
						lShipment.setDisplayRectifInvoice(true);
					} else {
						lShipment.setDisplayRectifInvoice(false);
					}
					lShipmentItem.setSupplementaryReason(lResultSet.getString("supplementary_reason"));
					lShipmentItem.setReason(lResultSet.getString("shipmentReason"));
					lShipmentItem.setRemarks(lResultSet.getString(LiteralConstants.REMARKS));
					lShipmentItem.setAgency_name(lResultSet.getString("agency_name"));
					lShipmentItem.setDate_of_inspection(lResultSet.getTimestamp("date_of_inspection"));
					lShipmentItem.setInspection_cert_no(lResultSet.getString("inspection_cert_no"));
					lShipmentItem.setInspected_by(lResultSet.getString("inspected_by"));
					lShipmentItem.setExpected_delivery_date(lResultSet.getTimestamp(LiteralConstants.EXPECTED_DELIVERY_DATE));
					lShipmentItem.setOffering_type(lResultSet.getString("shipmentItemOfferingType"));
					if (lResultSet.getString("shipment_item_service_params") != null)
						lShipmentItem.setService_params(
								new JsonParser().parse(lResultSet.getString("shipment_item_service_params")));
					lShipmentItem.setRate_sheet_item_id(lResultSet.getString("shipmentitem_rate_sheet_item_id"));
					lShipmentItem.setAdditionalDetails(lResultSet.getString(LiteralConstants.SHIPMENT_ITEM_ADDITIONAL_DETAILS));
					if (StringUtils.isNotBlank(lShipmentItem.getAdditionalDetails())) {
						JSONObject additionalDetails = new JSONObject(lShipmentItem.getAdditionalDetails());
						lShipmentItem.setShipmentItemId(additionalDetails.optString(LiteralConstants.SHIPMENT_ITEM_ID_1));
						if (additionalDetails.has(LiteralConstants.TOTAL_BASE_COST)) {
							Amount lTotalBaseCost = new Amount();
							lTotalBaseCost.setValue(new BigDecimal(
									additionalDetails.getJSONObject(LiteralConstants.TOTAL_BASE_COST).getDouble(WorkflowConstants.VALUE)));
							lTotalBaseCost.setCurrency(
									additionalDetails.getJSONObject(LiteralConstants.TOTAL_BASE_COST).getString(WorkflowConstants.CURRENCY));
							lShipmentItem.setTotalBaseCost(lTotalBaseCost);
						}
						if (additionalDetails.has(LiteralConstants.ADDON_PRICE))
							lShipmentItem.setAddonPrice(
									new JsonParser().parse(additionalDetails.optString(LiteralConstants.ADDON_PRICE, "")));
					}
					if (StringUtils.isNotBlank(lResultSet.getString("shipment_item_service_accepted_data"))) {
						JSONObject lServiceShipmentItemAcceptedData = new JSONObject(
								lResultSet.getString("shipment_item_service_accepted_data"));
						JSONArray lSlaDeducations = lServiceShipmentItemAcceptedData.getJSONArray(("sla_deductions"));
						if (lSlaDeducations != null && lSlaDeducations.length() > 0) {
							lShipmentItem.setCracSlaDeduction(new JsonParser().parse(lSlaDeducations.toString()));
						}
						JSONArray lNonDeliveryDeductions = lServiceShipmentItemAcceptedData
								.getJSONArray((LiteralConstants.SERVICE_NON_DELIVERY_DEDUCTION));
						if (lNonDeliveryDeductions != null && lNonDeliveryDeductions.length() > 0) {
							lShipmentItem.setCracServiceNonDeliveryDeduction(
									new JsonParser().parse(lNonDeliveryDeductions.toString()));
						}
					}

					lShipmentItems.put(lShipmentItemId, lShipmentItem);
					if (lShipment.getShipment_items() == null)
						lShipment.setShipment_items(new ArrayList<ShipmentItem>());
					lShipment.addShipmentItem(lShipmentItem);
					if (lShipments.get(shipmentNumber) == null) {
						if (lConsignee.getShipment() == null)
							lConsignee.setShipment(new ArrayList<Shipment>());
						if (lShipment.getParentShipmentNumber().equals("-1"))
							lConsignee.setParentShipment(lShipment);
						else {
							String lInvoiceFilePath = ConfigReader.getProperty(WorkflowConstants.SERVER_BASE_URL) + lShipment.getNumber();
							lShipment.setInvoiceFileName(lInvoiceFilePath);
							lConsignee.addShipment(lShipment);
						}
					}
					if ((lShipment.getWfStage().equalsIgnoreCase(WfStageConstants.SHIPMENT_ACCEPTED)
							|| lShipment.getWfStage().equalsIgnoreCase(WfStageConstants.SHIPMENT_PAID)
							|| lShipment.getWfStage().equalsIgnoreCase(WfStageConstants.SHIPMENT_COMPLETED))
							&& StringUtils.isNotBlank(lShipment.getAdditionalDetails())) {
						JSONObject lAdditionalDetails = new JSONObject(lShipment.getAdditionalDetails());
						String lPaymentRequestStatus = lAdditionalDetails.optString(LiteralConstants.PAYMENT_REQUEST_STATUS, "");
						if (lPaymentRequestStatus.equalsIgnoreCase("") || (StringUtils.isNotBlank(lPaymentRequestStatus)
								&& lPaymentRequestStatus.equalsIgnoreCase(LiteralConstants.REJECTED))) {
							boolean isAnyQuantityAccepted = false;
							for (int i = 0; i < lShipment.getShipment_items().size(); i++) {
								ShipmentItem lShipmentItm = lShipment.getShipment_items().get(i);
								List<OrderItem> lOrderItms = lOrder.getOrderItems();
								if (lShipmentItm.getAcceptedQty() != null
										&& lShipmentItm.getAcceptedQty()
												.compareTo(new BigDecimal(WorkflowConstants.GEM_ZERO)) == 1
										&& !isAnyQuantityAccepted) {
									isAnyQuantityAccepted = true;
								}
								for (OrderItem llOrderItem : lOrderItms) {
									if (lShipmentItm.getOrder_item_id().equals(llOrderItem.getItemId())) {
										for (PaymentPlan lPaymentPlan : llOrderItem.getPaymentPlans()) {
											if (StringUtils.isNotBlank(lPaymentPlan.getMode())
													&& lPaymentPlan.getMode().equals("manual")
													&& isAnyQuantityAccepted) {
												lShipment.setIsPaymentMode(Boolean.TRUE);
											} else {
												lShipment.setIsPaymentMode(Boolean.FALSE);
											}
										}
										break;
									}
								}
							}
						} else {
							lShipment.setIsPaymentMode(Boolean.FALSE);
						}
					} else {
						lShipment.setIsPaymentMode(Boolean.FALSE);
					}
				}
				if (lDeliverySlotDetails != null && lDeliverySlotDetails.size() > 0) {
					Set<OrderDeliverySlotDetails> lDeliverySlotSet;
					for (ShipmentItem item : lConsignee.getParentShipment().getShipment_items()) {
						lDeliverySlotSet = new LinkedHashSet<>();
						for (OrderDeliverySlotDetails lDeliverySlot : lDeliverySlotDetails.values()) {
							if (lDeliverySlot.getOrderItemId().equalsIgnoreCase(item.getOrder_item_id())
									&& lDeliverySlot.getConsigneePostId().equalsIgnoreCase(lConsignee.getPost_id())) {
								lDeliverySlotSet.add(lDeliverySlot);
							}
						}
						item.setDeliverySlots(lDeliverySlotSet.stream().collect(Collectors.toList()));
						if (lDeliverySlotSet.isEmpty()) {
							item.setDisplayStaggeredDelivery(false);
						}
					}
				}
				lConsignees.put(lConsigneeArxId, lConsignee);
				lShipments.put(shipmentNumber, lShipment);

				/*
				 * String lOrderAmendmentDetailsId =
				 * lResultSet.getString("order_amendment_details_id"); if
				 * (StringUtils.isNotBlank(lOrderAmendmentDetailsId)) { OrderAmendmentDetails
				 * lOrderAmendmentDetails = new OrderAmendmentDetails(); if
				 * (lOrderAmendmentDetailsMap.get(lOrderAmendmentDetailsId) == null) {
				 * lOrderAmendmentDetails.setId(lOrderAmendmentDetailsId);
				 * lOrderAmendmentDetails.setContractNumber(lResultSet.getString(
				 * LiteralConstants.CONTRACT_NUMBER));
				 * lOrderAmendmentDetails.setMkpReferenceId(lResultSet.getString(
				 * LiteralConstants.MKP_REFERENCE_ID)); if
				 * ("-1".equalsIgnoreCase(lOrderAmendmentDetails.getMkpReferenceId()) &&
				 * "1".equalsIgnoreCase(lResultSet.getString(LiteralConstants.SELLER_ACCEPTED)) &&
				 * (lResultSet.getString("amendment_accepted_by_buyer") == null ||
				 * lResultSet.getString("amendment_accepted_by_buyer").equalsIgnoreCase(""))) {
				 * isAmendment = false;
				 * lOrderAmendmentDetails.setAmendmentStatus("Waiting for buyer approval"); }
				 * else { if (lResultSet.getString("amendment_accepted_by_buyer") != null &&
				 * lResultSet.getString("amendment_accepted_by_buyer").equalsIgnoreCase("0")) {
				 * lOrderAmendmentDetails.setAmendmentAcceptedByBuyer(false);
				 * lOrderAmendmentDetails.setAmendmentStatus(WorkflowConstants.SERVICE_STATUS_REJECTED); } else if
				 * (lResultSet.getString("amendment_accepted_by_buyer") != null &&
				 * lResultSet.getString("amendment_accepted_by_buyer").equalsIgnoreCase("1")) {
				 * lOrderAmendmentDetails.setAmendmentAcceptedByBuyer(true);
				 * lOrderAmendmentDetails.setAmendmentStatus("Accepted"); }
				 * lOrderAmendmentDetails.setRejectedReason(lResultSet.getString(
				 * "amendment_rejected_reason")); }
				 * lOrderAmendmentDetails.setAmendmentNumber(lResultSet.getString(
				 * LiteralConstants.AMENDMENT_NUMBER)); lOrderAmendmentDetails
				 * .setAmendmentInitiatedDate(lResultSet.getDate("amendment_initiated_date"));
				 * lOrderAmendmentDetails.setAmendmentInitiatedBy(lResultSet.getString(
				 * LiteralConstants.AMENDMENT_INITIATED_BY));
				 * lOrderAmendmentDetails.setAmendmentType(lResultSet.getString(
				 * "order_amendment_type"));
				 * lOrderAmendmentDetails.setAmendmentLetterUrl(lResultSet.getString(
				 * "amendment_letter_url"));
				 * lOrderAmendmentDetails.setSellerAccepted(lResultSet.getString(
				 * LiteralConstants.SELLER_ACCEPTED)); } else { lOrderAmendmentDetails =
				 * lOrderAmendmentDetailsMap.get(lOrderAmendmentDetailsId); }
				 * lOrderAmendmentDetailsMap.put(lOrderAmendmentDetailsId,
				 * lOrderAmendmentDetails); }
				 */
				lOrder.setAmendment(isAmendment);
			}
			for (Entry<String, Consignee> e : lConsignees.entrySet()) {
				lOrder.addConsignee(e.getValue());
			}
			for (Entry<String, OrderAmendmentDetails> e : lOrderAmendmentDetailsMap.entrySet()) {
				lOrder.addOrderAmendmentDetails(e.getValue());
				
				
			}
			LocalDate lExpectedDeliveryDate = lMaxExpectedDeliveryDate != null
					? lMaxExpectedDeliveryDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
					: null;
			if (lOrder != null) {
				if (lOrderCreatedOn != null && lExpectedDeliveryDate != null
						&& lOrderCreatedOn.compareTo(lInvoiceCutOffDate) >= 0) {
					lOrder.setDisplayGenerateInvoice(lCurrentDate.compareTo(lExpectedDeliveryDate) <= 0);

				} else {
					lOrder.setDisplayGenerateInvoice(true);
				}
				if(null != lOrderCreatedOn) {
					lOrder.setDisplayGenerateInvoiceText(lOrderCreatedOn.compareTo(lInvoiceCutOffDate) >= 0);
				}
				if (lExpectedDeliveryDate != null && (null != lOrderCreatedOn && lOrderCreatedOn.compareTo(lSupplementaryInvoiceStart) >= 0)) {
					lOrder.setDisplaySupplementaryInvoice(lCurrentDate.compareTo(lExpectedDeliveryDate) <= 0);
				} else {
					lOrder.setDisplaySupplementaryInvoice(true);
				}
				//GEMFMT-1787 starts
				lOrder.setUberInvoice(lOrder.getOffering_type() != null
						&& lOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES)
						&& new RevenueServiceImpl().isCabOrderAutoAcceptedTc(lOrder));
				//GEMFMT-1787 ends
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in fetchOrderfromDB :: ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		} finally {
			try {
				if (lResultSet != null) {
					lResultSet.close();
				}
				if (lPreparedStatement != null) {
					lPreparedStatement.close();
				}
				if (lConnection != null) {
					lConnection.close();
					lConnection = null;
				}
			} catch (Exception e) {
				LOGGER.fatal("Exception in fetchOrderfromDB :: ", e);
			}
		}

		return lOrder;
	}

	private List<Order> fetchOrdersfromDB_BACKUP(String pStartNumber, String pNoOfRecords, String pOrderQuery)
			throws SystemException {
		//This file is not in use backup for fetchOrdersfromDB
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in fetchOrdersfromDB :: startNumber :: " + pStartNumber + " :: noOfRecords ::"
					+ pNoOfRecords);
		}
		Connection lConnection = null;
		PreparedStatement lPreparedStatement = null;
		ResultSet lResultSet = null;
		List<Order> lListOrders = new ArrayList<Order>();
		LinkedHashMap<String, Order> lOrders = new LinkedHashMap<String, Order>();
		HashMap<String, OrderItem> lOrderItems = new HashMap<String, OrderItem>();
		StringBuilder lStrBuilderQuery = new StringBuilder();
		try {
			lStrBuilderQuery.append(
					"select  A.*,B.*,C.*,D.*,A.start_date as order_start_date, A.end_date as order_end_date,A.totalValue as orderTotalValue,A.offering_type as orderOfferingType,B.offering_type as itemOfferingType,"
							+ "A.version as order_version,B.version as order_item_version,A.totalCurrency as orderTotalCurrency,B.totalValue as itemTotalValue,B.totalCurrency as itemTotalCurrency,"
							+ "B.quantity as itemQuantity,(select count(*) as total_no_consignee from consignee where contract_number=A.contract_number) as total_no_consignee,A.order_source as order_source"
							+ " from (" + pOrderQuery + " LIMIT " + pStartNumber + ","
							+ pNoOfRecords + ") A ");
			lStrBuilderQuery.append("INNER JOIN orderItem B ON A.contract_number = B.contract_number ");
			lStrBuilderQuery.append("INNER JOIN buyer C ON A.contract_number = C.contract_number ");
			lStrBuilderQuery.append("INNER JOIN seller D ON A.contract_number = D.contract_number ");
//			lStrBuilderQuery.append("INNER JOIN (select contract_number ,count(*) as total_no_consignee from consignee group by contract_number) E ON E.contract_number = A.contract_number");
//			lStrBuilderQuery.append(" ORDER BY A.confirmed_at DESC");
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("GetOrders Final Query" + lStrBuilderQuery.toString());
			lConnection = ServiceUtil.getInstance().getConnection();
			lPreparedStatement = lConnection.prepareStatement(lStrBuilderQuery.toString());

			// stmt.setInt(1, pOrderId);
			lResultSet = lPreparedStatement.executeQuery();
			while (lResultSet.next()) {
				Order lOrder = new Order();
				String lOrderNumber = lResultSet.getString(LiteralConstants.CONTRACT_NUMBER);
				if (lOrders.get(lOrderNumber) == null) {
					lOrder = new Order();
					lOrder.setNumber(lResultSet.getString(LiteralConstants.CONTRACT_NUMBER));
					lOrder.setContract(new Contract());
					lOrder.getContract().setNumber(lResultSet.getString(LiteralConstants.CONTRACT_NUMBER));
					lOrder.getContract().setEncodedNumber(EncryptionUtility.doBase64Encode(AESUtility
							.doEncrypt(lOrderNumber, ConfigReader.getProperty(LiteralConstants.CONTRACT_DOWNLOAD_SECRET_KEY))));
					lOrder.getContract().setStart_date(lResultSet.getTimestamp(LiteralConstants.ORDER_START_DATE));
					lOrder.getContract().setEnd_date(lResultSet.getTimestamp(LiteralConstants.ORDER_END_DATE));
					lOrder.setConfirmedAt(lResultSet.getTimestamp(LiteralConstants.CONFIRMED_AT));
					lOrder.setStatus(lResultSet.getString(LiteralConstants.STATUS));
					lOrder.setEmail(lResultSet.getString(WorkflowConstants.EMAIL));
					lOrder.setMaxDeliveryDate(lResultSet.getDate(LiteralConstants.MAX_DELIVERY_DATE_1));
					lOrder.setpurchaseMessages(
							StringUtils.getListFrmComaSepString(lResultSet.getString(LiteralConstants.PURCHASE_MESSAGES)));
					lOrder.setPhoneNumber(lResultSet.getInt(LiteralConstants.PHONE_NUMBER));
					lOrder.setPromotionAmount(new Amount());
					lOrder.getPromotionAmount().setValue((lResultSet.getBigDecimal(LiteralConstants.PROMOTION_AMOUNT_VALUE)));
					lOrder.getPromotionAmount().setCurrency(lResultSet.getString(LiteralConstants.PROMOTION_AMOUNT_CURRENCY));
					lOrder.setSiteStatus(lResultSet.getString(LiteralConstants.SITE_STATUS));
					lOrder.setSubscriptionPaymentPurchase(
							new Boolean(lResultSet.getString(LiteralConstants.IS_SUBSCROPTION_PAYMENT_PURCHASE)));
					lOrder.setInstructions(lResultSet.getString(LiteralConstants.INSTRUCTIONS));
					lOrder.setTotal(new Amount());
					lOrder.getTotal().setValue(lResultSet.getBigDecimal(LiteralConstants.ORDER_TOTAL_VALUE));
					lOrder.getTotal().setCurrency(lResultSet.getString(LiteralConstants.ORDER_TOTAL_CURRENCY));
					lOrder.setMinDeliveryDate(lResultSet.getDate(LiteralConstants.MIN_DELIVERY_DATE_1));
					lOrder.setDeliveryDate(lResultSet.getDate(LiteralConstants.DELIVERY_DATE_1));
					lOrder.setPaymentMethodsUsed(
							StringUtils.getListFrmComaSepString(lResultSet.getString(LiteralConstants.PAYMENT_METHODS_USED)));
					lOrder.setShippingCharge(new Amount());
					lOrder.getShippingCharge().setValue(lResultSet.getBigDecimal(LiteralConstants.SHIPPING_CHARGE_VALUE));
					lOrder.getShippingCharge().setCurrency(lResultSet.getString(LiteralConstants.SHIPPING_CHARGE_CURRENCY));
					lOrder.setTotalQuantity(0);
					lOrder.setBuying_mode(lResultSet.getString(LiteralConstants.BUYING_MODE));
					lOrder.setPanNumber(lResultSet.getString(LiteralConstants.PAN_NUMBER));
					lOrder.setComments(lResultSet.getString(LiteralConstants.COMMENTS));
					lOrder.setDemandId(lResultSet.getString(LiteralConstants.DEMAND_ID));
					lOrder.setDemandNo(lResultSet.getString(LiteralConstants.DEMAND_NO));
					lOrder.setDdoId(lResultSet.getInt(LiteralConstants.DDO_ID));
					lOrder.setDdoCode(lResultSet.getString(LiteralConstants.DDO_CODE));
					lOrder.setPurchaseId(lResultSet.getInt(LiteralConstants.PURCHASE_ID));
					lOrder.setPayAuthorityId(lResultSet.getInt(LiteralConstants.PAY_AUTHORITY_ID));
					lOrder.setPaymentFlag(lResultSet.getInt(LiteralConstants.PAYMENT_FLAG));
					lOrder.setAcceptanceDate(lResultSet.getDate(LiteralConstants.ACCEPTANCE_DATE_1));
					lOrder.setExpireDate(lResultSet.getDate(LiteralConstants.EXPIRE_DATE));
					lOrder.setExtensionDate(lResultSet.getDate(LiteralConstants.EXTENSION_DATE));
					lOrder.setRejectionDate(lResultSet.getDate(LiteralConstants.REJECTED_DATE));
					lOrder.setRejectionReason(lResultSet.getString(LiteralConstants.REJECTED_REASON));
					lOrder.setWfStage(lResultSet.getString(LiteralConstants.WFSTAGE));
					lOrder.setWfStatus(lResultSet.getString(LiteralConstants.WFSTATUS));
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.WFACTION)))
						lOrder.setWfAction(lResultSet.getString(LiteralConstants.WFACTION));
					else
						lOrder.setWfAction("-1");
					lOrder.setStageCaption(lResultSet.getString(LiteralConstants.STAGE_CAPTION));
					lOrder.setStatusCaption(lResultSet.getString(LiteralConstants.STATUS_CAPTION));
					lOrder.setProject(lResultSet.getString(WorkflowConstants.WF_PROJECT_1));
					lOrder.setCreateOn(lResultSet.getTimestamp(LiteralConstants.CREATED_ON));
					lOrder.setLastUpdatedOn(lResultSet.getTimestamp(LiteralConstants.LAST_UPDATED_ON));
					lOrder.setMakerId(lResultSet.getString(LiteralConstants.MAKER_ID));
					lOrder.setCheckerId(lResultSet.getString(LiteralConstants.CHECKER_ID));
					lOrder.setNoOfConsignees(lResultSet.getString("total_no_consignee"));
					lOrder.setOffering_type(lResultSet.getString(LiteralConstants.ORDER_OFFERING_TYPE));
					lOrder.setVersion(lResultSet.getString(LiteralConstants.ORDER_VERSION));
					lOrder.setPaymentId(lResultSet.getString(LiteralConstants.PAYMENT_ID));
					lOrder.setPaymentTransactionCharge(lResultSet.getBigDecimal(LiteralConstants.PAYMENT_TRANSACTION_CHARGES));
					if (lResultSet.getString(LiteralConstants.TENDER_DETAILS) != null) {
						lOrder.setTender_details(new JsonParser().parse(lResultSet.getString(LiteralConstants.TENDER_DETAILS)));
					}
					String lAmendmentPurchaseNumber = lResultSet.getString(LiteralConstants.AMENDED_PURCHASE_NUMBER);
					lOrder.setAmendment(new Amendment());
					lOrder.getAmendment().setAmended_purchase_number(lAmendmentPurchaseNumber);
					lOrder.getAmendment().setEncodedNumber(EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(
							lAmendmentPurchaseNumber, ConfigReader.getProperty(LiteralConstants.CONTRACT_DOWNLOAD_SECRET_KEY))));
					lOrder.getAmendment().setOriginalContractUrl(lResultSet.getString(LiteralConstants.ORIGINAL_CONTRACT_URL));
					lOrder.getAmendment().setAmendment_type(lResultSet.getString(LiteralConstants.AMENDMENT_TYPE));
					lOrder.setFreightChargesLimit(new Amount());
					lOrder.getFreightChargesLimit().setValue(lResultSet.getBigDecimal(LiteralConstants.FREIGHT_CHARGES_LIMIT_VALUE));
					lOrder.getFreightChargesLimit().setCurrency(lResultSet.getString(LiteralConstants.FREIGHT_CHARGES_LIMIT_CURRENCY));
					String lTransactionCutChargeLimit = ConfigReader.getProperty(LiteralConstants.TRANSACTION_CUT_CHARGE_LIMIT);
					if (lOrder.getTotal().getValue().compareTo(new BigDecimal(lTransactionCutChargeLimit)) == 1) {
						lOrder.setRemainingExpireDuration("-1");
					} else {
						if(null != lOrder.getCreateOn()) {
							lOrder.setRemainingExpireDuration(this.getRemainingHoursByDate(lOrder.getCreateOn()));
						}
					}
					lOrder.setIsSlabWiseTcApplicable(lResultSet.getString(LiteralConstants.IS_SLAB_WISE_TC_APPLICABLE));
					lOrder.setNewContractEndDate((lResultSet.getTimestamp(WorkflowConstants.NEW_CONTRACT_END_DATE)));
					lOrder.setIsSellerAmcPending(
							(boolean) new RevenueServiceImpl()
									.isSellerAmcPending(lOrder.getPanNumber(),
											DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn()))
									.get(LiteralConstants.RESULT) ? "YES" : "NO");
					if (lResultSet.getString(LiteralConstants.ORDER_SOURCE) != null
							&& !lResultSet.getString(LiteralConstants.ORDER_SOURCE).equals("")) {
						lOrder.setAud(lResultSet.getString(LiteralConstants.ORDER_SOURCE));
					}

					Seller lSeller = new Seller();
					lSeller.setArx_seller_id(lResultSet.getString(LiteralConstants.ARX_SELLER_ID));
					lSeller.setName(lResultSet.getString(LiteralConstants.SELLER_NAME));
					lSeller.setNickName(lResultSet.getString(LiteralConstants.SELLER_NICKNAME));
					lSeller.setMobile(lResultSet.getString(LiteralConstants.SELLER_PHONE_NUMBER));
					lSeller.setZip(lResultSet.getString(LiteralConstants.SELLER_ZIP));
					lSeller.setEmail(lResultSet.getString(LiteralConstants.SELLER_EMAIL));
					lSeller.setLandline(lResultSet.getString(LiteralConstants.SELLER_LANDLINE));
					lSeller.setCountry(lResultSet.getString(LiteralConstants.SELLER_COUNTRY));
					lSeller.setState(lResultSet.getString(LiteralConstants.SELLER_STATE));
					lSeller.setAddress(lResultSet.getString(LiteralConstants.SELLER_ADDRESS));
					lSeller.setLandmark(lResultSet.getString(LiteralConstants.SELLER_LANDMARK));
					lSeller.setCity(lResultSet.getString(LiteralConstants.SELLER_CITY));
					lSeller.setBankAccountNo(lResultSet.getString(LiteralConstants.SELLER_BANK_ACCOUNT_NO));
					lSeller.setIFSCCode(lResultSet.getString(LiteralConstants.SELLER_IFSC_CODE));
					lSeller.setGSTIN(lResultSet.getString(LiteralConstants.SELLER_GSTIN));
					lSeller.setOrganizationId(lResultSet.getString(LiteralConstants.ORGANIZATION_ID));
					lOrder.setSeller(lSeller);

					Buyer lBuyer = new Buyer();
					lBuyer.setBuyerParentId(lResultSet.getString(LiteralConstants.BUYER_PARENT_ID));
					lBuyer.setArxUserId(lResultSet.getString(LiteralConstants.BUYER_ARX_USER_ID));
					lBuyer.setPostId(lResultSet.getString(LiteralConstants.BUYER_POST_ID));
					lBuyer.setName(lResultSet.getString(LiteralConstants.BUYER_NAME));
					lBuyer.setNickName(lResultSet.getString(LiteralConstants.BUYER_NICKNAME));
					lBuyer.setMobile(lResultSet.getString(LiteralConstants.BUYER_PHONE_NUMBER));
					lBuyer.setZip(lResultSet.getString(LiteralConstants.BUYER_ZIP));
					lBuyer.setEmail(lResultSet.getString(LiteralConstants.BUYER_EMAIL));
					lBuyer.setLandline(lResultSet.getString(LiteralConstants.BUYER_LANDLINE));
					lBuyer.setCountry(lResultSet.getString(LiteralConstants.BUYER_COUNTRY));
					lBuyer.setState(lResultSet.getString(LiteralConstants.BUYER_STATE));
					lBuyer.setAddress(lResultSet.getString(LiteralConstants.BUYER_ADDRESS));
					lBuyer.setLandmark(lResultSet.getString(LiteralConstants.BUYER_LANDMARK));
					lBuyer.setCity(lResultSet.getString(LiteralConstants.BUYER_CITY));
					lBuyer.setBankAccountNo(lResultSet.getString(LiteralConstants.BUYER_BANK_ACCOUNT_NO));
					lBuyer.setIFSCCode(lResultSet.getString(LiteralConstants.BUYER_IFSC_CODE));
					lBuyer.setGstin(lResultSet.getString(LiteralConstants.BUYER_GSTIN));
					lBuyer.setOrganizationName(lResultSet.getString(LiteralConstants.BUYER_ORGANIZATION_NAME));
					lBuyer.setDepartmentName(lResultSet.getString(LiteralConstants.BUYER_DEPARTMENT_NAME));
					lBuyer.setBuyerMinistry(lResultSet.getString(LiteralConstants.BUYER_MINISTRY));
					lBuyer.setBuyerOfficeZone(lResultSet.getString(LiteralConstants.BUYER_OFFICE_ZONE));
					// Buyer Rating start
					lBuyer.setBuyerRating(new BuyerRating());
					String lColorNumber = lResultSet.getString(LiteralConstants.CRAC_70_STATUS);
					lBuyer.getBuyerRating().setColorNumber(lColorNumber);
					String lColorName = StringUtils.getColorByNumber(lColorNumber);
					if (StringUtils.isNotBlank(lColorNumber) && lColorNumber.equals("0"))
						lBuyer.getBuyerRating().setIconRequired(true);
					lBuyer.getBuyerRating().setCrac70Status(lColorName);
					lBuyer.getBuyerRating().setCrac70Count(lResultSet.getString(LiteralConstants.CRAC_70_COUNT));
					lBuyer.setBuyerDesignation(lResultSet.getString(LiteralConstants.BUYER_DESIGNATION));
					lOrder.setBuyer(lBuyer);
				} else {
					lOrder = lOrders.get(lOrderNumber);
				}
				String orderItemHashMapKey = lOrderNumber + "-" + lResultSet.getString("id");
				String orderItemId = lResultSet.getString("id");
				if (lOrderItems.get(orderItemHashMapKey) == null) {
					OrderItem lOrderItem = new OrderItem();
					lOrderItem.setItemId(lResultSet.getString("id"));
					lOrderItem.setGiftWrap(new Boolean(lResultSet.getString(LiteralConstants.GIFT_WRAP)));
					lOrderItem.setGiftWrapCharge(new Amount());
					lOrderItem.getGiftWrapCharge().setValue(lResultSet.getBigDecimal(LiteralConstants.GIFT_WRAP_CHARGE_VALUE));
					lOrderItem.getGiftWrapCharge().setCurrency(lResultSet.getString(LiteralConstants.GIFT_WRAP_CHARGE_CURRENCY));
					lOrderItem.setExternalOrderItemId(lResultSet.getString(LiteralConstants.EXTERNAL_ORDER_ITEM_ID));
					lOrderItem.setBagId(lResultSet.getString(LiteralConstants.BAG_ID));
					lOrderItem.setTogetherId(lResultSet.getString(LiteralConstants.TOGETHER_ID));
					lOrderItem.setMaxDeliveryDate(lResultSet.getDate(LiteralConstants.MAX_DELIVERY_DATE));
					lOrderItem.setDeliveryEstimate(lResultSet.getDate(LiteralConstants.DELIVERY_ESTIMATE));
					lOrderItem.setItemAddedAt(lResultSet.getDate(LiteralConstants.ITEM_ADDED_AT));
					lOrderItem.setWebSellingPrice(new Amount());
					lOrderItem.getWebSellingPrice().setValue(lResultSet.getBigDecimal(LiteralConstants.WEB_SELLEING_PRICE_VALUE));
					lOrderItem.getWebSellingPrice().setCurrency(lResultSet.getString(LiteralConstants.WEB_SELLEING_PRICE_CURRENCY));
					lOrderItem.setQuantity(lResultSet.getInt(WorkflowConstants.QUANTITY));
					int lOrderQuantity = lOrder.getTotalQuantity();
					lOrderQuantity = lOrderQuantity + lOrderItem.getQuantity();
					lOrder.setTotalQuantity(lOrderQuantity);
					lOrderItem.setPromotions(StringUtils.getListFrmComaSepString(lResultSet.getString(LiteralConstants.PROMOTIONS)));
					lOrderItem.setUnitPrice(new Amount());
					lOrderItem.getUnitPrice().setValue(lResultSet.getBigDecimal(LiteralConstants.UNIT_PRICE_VALUE));
					lOrderItem.getUnitPrice().setCurrency(lResultSet.getString(LiteralConstants.UNIT_PRICE_CURRENCY));
					lOrderItem.setPromotionAmount(new Amount());
					lOrderItem.getPromotionAmount().setValue((lResultSet.getBigDecimal(LiteralConstants.PROMOTION_AMOUNT_VALUE)));
					lOrderItem.getPromotionAmount().setCurrency(lResultSet.getString(LiteralConstants.PROMOTION_AMOUNT_CURRENCY));
					lOrderItem.setBuyable(lResultSet.getString(LiteralConstants.IS_BUYABLE));
					lOrderItem.setTaxCharge(new Amount());
					lOrderItem.getTaxCharge().setValue((lResultSet.getBigDecimal(LiteralConstants.TAX_CHARGE_VALUE)));
					lOrderItem.getTaxCharge().setCurrency(lResultSet.getString(LiteralConstants.TAX_CJARGE_CURRENCY));
					lOrderItem.setCodAvailable(lResultSet.getString(LiteralConstants.IS_COD_AVAILABLE));
					lOrderItem.setGiftMessage(lResultSet.getString(LiteralConstants.GIFT_MESSAGE));
					lOrderItem.setSubscribable(new Boolean(lResultSet.getString(LiteralConstants.SUBSCRIBABLE)));
					lOrderItem.setBasePrice(new Amount());
					lOrderItem.getBasePrice().setValue(lResultSet.getBigDecimal(LiteralConstants.BASE_PRICE_VALUE));
					lOrderItem.getBasePrice().setCurrency(lResultSet.getString(LiteralConstants.BASE_PRICE_CURRENCY));
					lOrderItem.setTotal(new Amount());
					lOrderItem.getTotal().setValue((lResultSet.getBigDecimal(LiteralConstants.ITEM_TOTAL_VALUE)));
					lOrderItem.getTotal().setCurrency(lResultSet.getString(LiteralConstants.ITEM_TOTAL_CURRENCY));
					lOrderItem.setWarranty(lResultSet.getString(LiteralConstants.WARRANTY));
					lOrderItem.setTitle(lResultSet.getString(LiteralConstants.TITLE));
					lOrderItem.setVariantId(lResultSet.getString(LiteralConstants.VARIANT_ID));
					lOrderItem.setMinDeliveryDate(lResultSet.getDate(LiteralConstants.MIN_DELIVERY_DATE));
					lOrderItem.setDeliveryDate(lResultSet.getDate(LiteralConstants.DELIVERY_DATE));
					lOrderItem.setImageUrl(lResultSet.getString(LiteralConstants.IMAGE_URL));
					lOrderItem.setMaxAllowedQuantity(lResultSet.getInt(LiteralConstants.MAX_ALLOWED_QUANTITY));
					lOrderItem.setShippingCharge(new Amount());
					lOrderItem.getShippingCharge().setValue((lResultSet.getBigDecimal(LiteralConstants.SHIPPING_CHARGE_VALUE)));
					lOrderItem.getShippingCharge().setCurrency(lResultSet.getString(LiteralConstants.SHIPPING_CHARGE_CURRENCY));
					lOrderItem.setPrimary(lResultSet.getString(LiteralConstants.IS_PRIMARY));
					lOrderItem.setVariantStatus(lResultSet.getString(LiteralConstants.VARIANT_STATUS));
					lOrderItem.setCatalogId(lResultSet.getString(LiteralConstants.CATALOG_ID));
					lOrderItem.setMinAllowedQuantity(lResultSet.getInt(LiteralConstants.MIN_ALLOWED_QUANTITY));
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.DISPATCHED_QTY))) {
						lOrderItem.setDispatchedQuantity(lResultSet.getBigDecimal(LiteralConstants.DISPATCHED_QTY));
					} else {
						lOrderItem.setDispatchedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.ACCEPTED_QTY))) {
						lOrderItem.setAcceptedQuantity(lResultSet.getBigDecimal(LiteralConstants.ACCEPTED_QTY));
					} else {
						lOrderItem.setAcceptedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.REJECTED_QTY))) {
						lOrderItem.setRejectedQuantity(lResultSet.getBigDecimal(LiteralConstants.REJECTED_QTY));
					} else {
						lOrderItem.setRejectedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.RECEIVED_QTY))) {
						lOrderItem.setReceivedQuantity(lResultSet.getBigDecimal(LiteralConstants.RECEIVED_QTY));
					} else {
						lOrderItem.setReceivedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					lOrderItem.setHsn_code(lResultSet.getString(LiteralConstants.HSN_CODE));
					lOrderItem.setPdp_url(lResultSet.getString(LiteralConstants.PDP_URL));
					lOrderItem.setOffering_type(lResultSet.getString(LiteralConstants.ITEM_OFFERING_TYPE));
					if (lResultSet.getString(LiteralConstants.OFFER_PARAMS) != null) {
						lOrderItem.setOffer_params(new JsonParser().parse(lResultSet.getString(LiteralConstants.OFFER_PARAMS)));
					}
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.RATE_SHEET))) {
						JSONObject lRateSheetDataJson = new JSONObject(lResultSet.getString(LiteralConstants.RATE_SHEET));
						if (lRateSheetDataJson.has(LiteralConstants.RATE_SHEET_ITEMS)
								&& lRateSheetDataJson.get(LiteralConstants.RATE_SHEET_ITEMS) != null
								&& lRateSheetDataJson.getJSONArray(LiteralConstants.RATE_SHEET_ITEMS).getJSONObject(0).has(LiteralConstants.VALUES)
								&& lRateSheetDataJson.getJSONArray(LiteralConstants.RATE_SHEET_ITEMS).getJSONObject(0)
										.getJSONArray(LiteralConstants.VALUES) != null) {
							JSONArray lValuesJsonArray = lRateSheetDataJson.getJSONArray(LiteralConstants.RATE_SHEET_ITEMS)
									.getJSONObject(0).getJSONArray(LiteralConstants.VALUES);
							JSONArray lUpdatedValuesJsonArray = new JSONArray();
							for (int i = 0; i < lValuesJsonArray.length(); i++) {
								JSONObject lFilterJson = lValuesJsonArray.getJSONObject(i);
								if (lFilterJson.has(LiteralConstants.TYPE) && !lFilterJson.isNull(LiteralConstants.TYPE) && lFilterJson.has(WorkflowConstants.VALUE)
										&& !lFilterJson.isNull(WorkflowConstants.VALUE)) {
									lUpdatedValuesJsonArray.put(lFilterJson);
								}
							}
							lRateSheetDataJson.getJSONArray(LiteralConstants.RATE_SHEET_ITEMS).getJSONObject(0).put(LiteralConstants.VALUES,
									lUpdatedValuesJsonArray);
						}
						lOrderItem.setRate_sheet(new JsonParser().parse(lRateSheetDataJson.toString()));
					}
					if (lResultSet.getString(LiteralConstants.SEARCH_DATA) != null) {
						JSONObject lSearchDataJson = new JSONObject(lResultSet.getString(LiteralConstants.SEARCH_DATA));
						if (lSearchDataJson.has(LiteralConstants.SERVICE_PARAMS) && lSearchDataJson.get(LiteralConstants.SERVICE_PARAMS) != null
								&& lSearchDataJson.getJSONObject(LiteralConstants.SERVICE_PARAMS).has(LiteralConstants.FILTERS)
								&& lSearchDataJson.getJSONObject(LiteralConstants.SERVICE_PARAMS).getJSONArray(LiteralConstants.FILTERS) != null) {
							JSONArray lFilterJsonArray = lSearchDataJson.getJSONObject(LiteralConstants.SERVICE_PARAMS)
									.getJSONArray(LiteralConstants.FILTERS);
							JSONArray lUpdatedFilterJsonArray = new JSONArray();
							for (int i = 0; i < lFilterJsonArray.length(); i++) {
								JSONObject lFilterJson = lFilterJsonArray.getJSONObject(i);
								if (lFilterJson.has(LiteralConstants.TYPE) && !lFilterJson.isNull(LiteralConstants.TYPE) && lFilterJson.has(LiteralConstants.VALUES)
										&& !lFilterJson.isNull(LiteralConstants.VALUES)) {
									lUpdatedFilterJsonArray.put(lFilterJson);
								}
							}
							lSearchDataJson.getJSONObject(LiteralConstants.SERVICE_PARAMS).put(LiteralConstants.FILTERS, lUpdatedFilterJsonArray);
						}
						lOrderItem.setSearch_data(new JsonParser().parse(lSearchDataJson.toString()));
					}
					if (lResultSet.getString(LiteralConstants.BILLING_CYCLE) != null) {
						lOrderItem.setBilling_cycle(lResultSet.getString(LiteralConstants.BILLING_CYCLE));
					}
					if (lResultSet.getDate(WorkflowConstants.SERVICE_START_DATE) != null) {
						lOrderItem.setService_start_date(lResultSet.getDate(WorkflowConstants.SERVICE_START_DATE));
					}
					if (lResultSet.getDate(LiteralConstants.SERVICE_END_DATE) != null) {
						lOrderItem.setService_end_date(lResultSet.getDate(LiteralConstants.SERVICE_END_DATE));
					}
					// Add version at order item level
					lOrderItem.setVersion(lResultSet.getString(LiteralConstants.ORDER_ITEM_VERSION));
					lOrderItem.setIsFulfilmentRequired(lResultSet.getString(LiteralConstants.IS_FULFILMENT_REQUIRED));
					lOrderItem.setProductCategoryId(lResultSet.getString(LiteralConstants.PRODUCT_CATEGORY_ID));
					lOrderItem.setDecimalQuantityEnabled(lResultSet.getBoolean(LiteralConstants.IS_DECIMAL_QTY_ENABLED));
					lOrderItem.setFrieght_intensive(lResultSet.getBoolean(LiteralConstants.FRIEGHT_INTENSIVE));
					if (!lOrder.getShowFrieghtItensiveOption() && lOrderItem.isFrieght_intensive()) {
						lOrder.setShowFrieghtItensiveOption(lOrderItem.isFrieght_intensive());
					}
					lOrderItems.put(orderItemHashMapKey, lOrderItem);
					lOrder.addOrderItem(lOrderItem);
				}

				lOrders.put(lOrderNumber, lOrder);
			}
		} catch (Exception e) {
			LOGGER.fatal(LiteralConstants.EXCEPTION_IN_FETCH_ORDER, e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		} finally {
			try {
				if (lResultSet != null) {
					lResultSet.close();
				}
				if (lPreparedStatement != null) {
					lPreparedStatement.close();
				}
				if (lConnection != null) {
					lConnection.close();
					lConnection = null;
				}
			} catch (Exception e) {
				LOGGER.fatal(LiteralConstants.EXCEPTION_IN_FETCH_ORDER, e);
			}
		}
		lListOrders = new ArrayList<Order>(lOrders.values());
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving fetchOrdersfromDB :: lListOrders :: ");
		}
		return lListOrders;
	}

	
	
	private List<Order> fetchOrdersfromDB(String pStartNumber, String pNoOfRecords, String pOrderQuery, StringBuilder pSortQuery)
			throws SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in fetchOrdersfromDB :: startNumber : %s :: noOfRecords : %s", pStartNumber, pNoOfRecords);
		
		Connection lConnection = null;
		PreparedStatement lPreparedStatement = null;
		ResultSet lResultSet = null;
		List<Order> lListOrders = new ArrayList<>();
		LinkedHashMap<String, Order> lOrders = new LinkedHashMap<>();
		HashMap<String, OrderItem> lOrderItems = new HashMap<>();
		String lFmtSecretKey = ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY);
		StringBuilder lStrBuilderQuery = new StringBuilder();
		try {
			lStrBuilderQuery.append(
					"select  A.*,B.*,C.*,D.*,A.start_date as order_start_date, A.end_date as order_end_date,A.totalValue as orderTotalValue,A.offering_type as orderOfferingType,B.offering_type as itemOfferingType,"
							+ "A.version as order_version,B.version as order_item_version,A.totalCurrency as orderTotalCurrency,B.totalValue as itemTotalValue,B.totalCurrency as itemTotalCurrency,"
							+ "B.quantity as itemQuantity,(select count(*) as total_no_consignee from consignee where contract_number=A.contract_number) as total_no_consignee,A.order_source as order_source"
							+ " from (" + pOrderQuery + " ) A ");
			lStrBuilderQuery.append("INNER JOIN orderItem B ON A.contract_number = B.contract_number ");
			lStrBuilderQuery.append("INNER JOIN buyer C ON A.contract_number = C.contract_number ");
			lStrBuilderQuery.append("INNER JOIN seller D ON A.contract_number = D.contract_number ");
			lStrBuilderQuery.append(pSortQuery);
			
			LoggerUtility.printDebugLog(LOGGER, "Entering in fetchOrdersfromDB :: GetOrders Final Query : %s", lStrBuilderQuery.toString());
			lConnection = ServiceUtil.getInstance().getConnection();
			lPreparedStatement = lConnection.prepareStatement(lStrBuilderQuery.toString());

			lResultSet = lPreparedStatement.executeQuery();
			while (lResultSet.next()) {
				Order lOrder = new Order();
				String lOrderNumber = lResultSet.getString(LiteralConstants.CONTRACT_NUMBER);
				if (lOrders.get(lOrderNumber) == null) {
					lOrder = new Order();
					lOrder.setNumber(lResultSet.getString(LiteralConstants.CONTRACT_NUMBER));
					lOrder.setContract(new Contract());
					lOrder.getContract().setNumber(lResultSet.getString(LiteralConstants.CONTRACT_NUMBER));
					lOrder.getContract().setEncodedNumber(EncryptionUtility.doBase64Encode(AESUtility
							.doEncrypt(lOrderNumber, ConfigReader.getProperty(LiteralConstants.CONTRACT_DOWNLOAD_SECRET_KEY))));
					lOrder.getContract().setStart_date(lResultSet.getTimestamp(LiteralConstants.ORDER_START_DATE));
					lOrder.getContract().setEnd_date(lResultSet.getTimestamp(LiteralConstants.ORDER_END_DATE));
					lOrder.setConfirmedAt(lResultSet.getTimestamp(LiteralConstants.CONFIRMED_AT));
					lOrder.setStatus(lResultSet.getString(LiteralConstants.STATUS));
					lOrder.setEmail(lResultSet.getString(WorkflowConstants.EMAIL));
					lOrder.setMaxDeliveryDate(lResultSet.getDate(LiteralConstants.MAX_DELIVERY_DATE_1));
					lOrder.setpurchaseMessages(
							StringUtils.getListFrmComaSepString(lResultSet.getString(LiteralConstants.PURCHASE_MESSAGES)));
					lOrder.setPhoneNumber(lResultSet.getInt(LiteralConstants.PHONE_NUMBER));
					lOrder.setPromotionAmount(new Amount());
					lOrder.getPromotionAmount().setValue((lResultSet.getBigDecimal(LiteralConstants.PROMOTION_AMOUNT_VALUE)));
					lOrder.getPromotionAmount().setCurrency(lResultSet.getString(LiteralConstants.PROMOTION_AMOUNT_CURRENCY));
					lOrder.setSiteStatus(lResultSet.getString(LiteralConstants.SITE_STATUS));
					lOrder.setSubscriptionPaymentPurchase(
							new Boolean(lResultSet.getString(LiteralConstants.IS_SUBSCROPTION_PAYMENT_PURCHASE)));
					lOrder.setInstructions(lResultSet.getString(LiteralConstants.INSTRUCTIONS));
					lOrder.setTotal(new Amount());
					lOrder.getTotal().setValue(lResultSet.getBigDecimal(LiteralConstants.ORDER_TOTAL_VALUE));
					lOrder.getTotal().setCurrency(lResultSet.getString(LiteralConstants.ORDER_TOTAL_CURRENCY));
					lOrder.setMinDeliveryDate(lResultSet.getDate(LiteralConstants.MIN_DELIVERY_DATE_1));
					lOrder.setDeliveryDate(lResultSet.getDate(LiteralConstants.DELIVERY_DATE_1));
					lOrder.setPaymentMethodsUsed(
							StringUtils.getListFrmComaSepString(lResultSet.getString(LiteralConstants.PAYMENT_METHODS_USED)));
					lOrder.setShippingCharge(new Amount());
					lOrder.getShippingCharge().setValue(lResultSet.getBigDecimal(LiteralConstants.SHIPPING_CHARGE_VALUE));
					lOrder.getShippingCharge().setCurrency(lResultSet.getString(LiteralConstants.SHIPPING_CHARGE_CURRENCY));
					lOrder.setTotalQuantity(0);
					lOrder.setBuying_mode(lResultSet.getString(LiteralConstants.BUYING_MODE));
					lOrder.setPanNumber(lResultSet.getString(LiteralConstants.PAN_NUMBER));
					lOrder.setComments(lResultSet.getString(LiteralConstants.COMMENTS));
					lOrder.setDemandId(lResultSet.getString(LiteralConstants.DEMAND_ID));
					lOrder.setDemandNo(lResultSet.getString(LiteralConstants.DEMAND_NO));
					lOrder.setDdoId(lResultSet.getInt(LiteralConstants.DDO_ID));
					lOrder.setDdoCode(lResultSet.getString(LiteralConstants.DDO_CODE));
					lOrder.setPurchaseId(lResultSet.getInt(LiteralConstants.PURCHASE_ID));
					lOrder.setPayAuthorityId(lResultSet.getInt(LiteralConstants.PAY_AUTHORITY_ID));
					lOrder.setPaymentFlag(lResultSet.getInt(LiteralConstants.PAYMENT_FLAG));
					lOrder.setAcceptanceDate(lResultSet.getDate(LiteralConstants.ACCEPTANCE_DATE_1));
					lOrder.setExpireDate(lResultSet.getDate(LiteralConstants.EXPIRE_DATE));
					lOrder.setExtensionDate(lResultSet.getDate(LiteralConstants.EXTENSION_DATE));
					lOrder.setRejectionDate(lResultSet.getDate(LiteralConstants.REJECTED_DATE));
					lOrder.setRejectionReason(lResultSet.getString(LiteralConstants.REJECTED_REASON));
					lOrder.setWfStage(lResultSet.getString(LiteralConstants.WFSTAGE));
					lOrder.setWfStatus(lResultSet.getString(LiteralConstants.WFSTATUS));
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.WFACTION)))
						lOrder.setWfAction(lResultSet.getString(LiteralConstants.WFACTION));
					else
						lOrder.setWfAction("-1");
					lOrder.setStageCaption(lResultSet.getString(LiteralConstants.STAGE_CAPTION));
					lOrder.setStatusCaption(lResultSet.getString(LiteralConstants.STATUS_CAPTION));
					lOrder.setProject(lResultSet.getString(WorkflowConstants.WF_PROJECT_1));
					lOrder.setCreateOn(lResultSet.getTimestamp(LiteralConstants.CREATED_ON));
					lOrder.setLastUpdatedOn(lResultSet.getTimestamp(LiteralConstants.LAST_UPDATED_ON));
					lOrder.setMakerId(lResultSet.getString(LiteralConstants.MAKER_ID));
					lOrder.setCheckerId(lResultSet.getString(LiteralConstants.CHECKER_ID));
					lOrder.setNoOfConsignees(lResultSet.getString("total_no_consignee"));
					lOrder.setOffering_type(lResultSet.getString(LiteralConstants.ORDER_OFFERING_TYPE));
					lOrder.setVersion(lResultSet.getString(LiteralConstants.ORDER_VERSION));
					lOrder.setPaymentId(lResultSet.getString(LiteralConstants.PAYMENT_ID));
					lOrder.setPaymentTransactionCharge(lResultSet.getBigDecimal(LiteralConstants.PAYMENT_TRANSACTION_CHARGES));
					if (lResultSet.getString(LiteralConstants.TENDER_DETAILS) != null) {
						lOrder.setTender_details(new JsonParser().parse(lResultSet.getString(LiteralConstants.TENDER_DETAILS)));
					}
					String lAmendmentPurchaseNumber = lResultSet.getString(LiteralConstants.AMENDED_PURCHASE_NUMBER);
					lOrder.setAmendment(new Amendment());
					lOrder.getAmendment().setAmended_purchase_number(lAmendmentPurchaseNumber);
					lOrder.getAmendment().setEncodedNumber(EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(
							lAmendmentPurchaseNumber, ConfigReader.getProperty(LiteralConstants.CONTRACT_DOWNLOAD_SECRET_KEY))));
					lOrder.getAmendment().setOriginalContractUrl(lResultSet.getString(LiteralConstants.ORIGINAL_CONTRACT_URL));
					lOrder.getAmendment().setAmendment_type(lResultSet.getString(LiteralConstants.AMENDMENT_TYPE));
					lOrder.setFreightChargesLimit(new Amount());
					lOrder.getFreightChargesLimit().setValue(lResultSet.getBigDecimal(LiteralConstants.FREIGHT_CHARGES_LIMIT_VALUE));
					lOrder.getFreightChargesLimit().setCurrency(lResultSet.getString(LiteralConstants.FREIGHT_CHARGES_LIMIT_CURRENCY));
					String lTransactionCutChargeLimit = ConfigReader.getProperty(LiteralConstants.TRANSACTION_CUT_CHARGE_LIMIT);
					if (lOrder.getTotal().getValue().compareTo(new BigDecimal(lTransactionCutChargeLimit)) == 1) {
						lOrder.setRemainingExpireDuration("-1");
					} else {
						if(null != lOrder.getCreateOn()) {
							lOrder.setRemainingExpireDuration(this.getRemainingHoursByDate(lOrder.getCreateOn()));
						}
					}
					lOrder.setIsSlabWiseTcApplicable(lResultSet.getString(LiteralConstants.IS_SLAB_WISE_TC_APPLICABLE));
					lOrder.setNewContractEndDate((lResultSet.getTimestamp(WorkflowConstants.NEW_CONTRACT_END_DATE)));
					lOrder.setIsSellerAmcPending(
							(boolean) new RevenueServiceImpl()
									.isSellerAmcPending(lOrder.getPanNumber(),
											DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn()))
									.get(LiteralConstants.RESULT) ? "YES" : "NO");
					if (lResultSet.getString(LiteralConstants.ORDER_SOURCE) != null
							&& !lResultSet.getString(LiteralConstants.ORDER_SOURCE).equals("")) {
						lOrder.setAud(lResultSet.getString(LiteralConstants.ORDER_SOURCE));
					}
					lOrder.setAdditionalDetails(lResultSet.getString(LiteralConstants.ADDITIONAL_DETAILS));
					lOrder.setBuyerCancellationrequestDate((lResultSet.getTimestamp(LiteralConstants.CANCELLATION_REQUEST_BY_BUYER_DATE)));
					Seller lSeller = new Seller();
					lSeller.setArx_seller_id(lResultSet.getString(LiteralConstants.ARX_SELLER_ID));
					lSeller.setName(lResultSet.getString(LiteralConstants.SELLER_NAME));
					lSeller.setNickName(lResultSet.getString(LiteralConstants.SELLER_NICKNAME));
					lSeller.setMobile(lResultSet.getString(LiteralConstants.SELLER_PHONE_NUMBER));
					lSeller.setZip(lResultSet.getString(LiteralConstants.SELLER_ZIP));
					lSeller.setEmail(lResultSet.getString(LiteralConstants.SELLER_EMAIL));
					lSeller.setLandline(lResultSet.getString(LiteralConstants.SELLER_LANDLINE));
					lSeller.setCountry(lResultSet.getString(LiteralConstants.SELLER_COUNTRY));
					lSeller.setState(lResultSet.getString(LiteralConstants.SELLER_STATE));
					lSeller.setAddress(lResultSet.getString(LiteralConstants.SELLER_ADDRESS));
					lSeller.setLandmark(lResultSet.getString(LiteralConstants.SELLER_LANDMARK));
					lSeller.setCity(lResultSet.getString(LiteralConstants.SELLER_CITY));
					lSeller.setBankAccountNo(lResultSet.getString(LiteralConstants.SELLER_BANK_ACCOUNT_NO));
					lSeller.setIFSCCode(lResultSet.getString(LiteralConstants.SELLER_IFSC_CODE));
					lSeller.setGSTIN(lResultSet.getString(LiteralConstants.SELLER_GSTIN));
					lSeller.setOrganizationId(lResultSet.getString(LiteralConstants.ORGANIZATION_ID));
					lOrder.setSeller(lSeller);

					Buyer lBuyer = new Buyer();
					lBuyer.setBuyerParentId(lResultSet.getString(LiteralConstants.BUYER_PARENT_ID));
					if (!StringUtils.isEmpty(lResultSet.getString(LiteralConstants.BUYER_ARX_USER_ID))) {
						lBuyer.setArxUserId(EncryptionUtility.doBase64Encode(
								AESUtility.doEncrypt((lResultSet.getString(LiteralConstants.BUYER_ARX_USER_ID)), lFmtSecretKey)));
					}
					lBuyer.setPostId(lResultSet.getString(LiteralConstants.BUYER_POST_ID));
					lBuyer.setName(lResultSet.getString(LiteralConstants.BUYER_NAME));
					lBuyer.setNickName(lResultSet.getString(LiteralConstants.BUYER_NICKNAME));
					if (!StringUtils.isEmpty(lResultSet.getString(LiteralConstants.BUYER_PHONE_NUMBER))) {
						lBuyer.setMobile(EncryptionUtility.doBase64Encode(
								AESUtility.doEncrypt((lResultSet.getString(LiteralConstants.BUYER_PHONE_NUMBER)), lFmtSecretKey)));
					}
					lBuyer.setZip(lResultSet.getString(LiteralConstants.BUYER_ZIP));
					lBuyer.setEmail(lResultSet.getString(LiteralConstants.BUYER_EMAIL));
					lBuyer.setLandline(lResultSet.getString(LiteralConstants.BUYER_LANDLINE));
					lBuyer.setCountry(lResultSet.getString(LiteralConstants.BUYER_COUNTRY));
					lBuyer.setState(lResultSet.getString(LiteralConstants.BUYER_STATE));
					lBuyer.setAddress(lResultSet.getString("buyer_address"));
					lBuyer.setLandmark(lResultSet.getString(LiteralConstants.BUYER_LANDMARK));
					lBuyer.setCity(lResultSet.getString(LiteralConstants.BUYER_CITY));
					lBuyer.setBankAccountNo(lResultSet.getString(LiteralConstants.BUYER_BANK_ACCOUNT_NO));
					lBuyer.setIFSCCode(lResultSet.getString(LiteralConstants.BUYER_IFSC_CODE));
					lBuyer.setGstin(lResultSet.getString(LiteralConstants.BUYER_GSTIN));
					lBuyer.setOrganizationName(lResultSet.getString(LiteralConstants.BUYER_ORGANIZATION_NAME));
					lBuyer.setDepartmentName(lResultSet.getString(LiteralConstants.BUYER_DEPARTMENT_NAME));
					lBuyer.setBuyerMinistry(lResultSet.getString(LiteralConstants.BUYER_MINISTRY));
					lBuyer.setBuyerOfficeZone(lResultSet.getString(LiteralConstants.BUYER_OFFICE_ZONE));
					// Buyer Rating start
					lBuyer.setBuyerRating(new BuyerRating());
					String lColorNumber = lResultSet.getString(LiteralConstants.CRAC_70_STATUS);
					lBuyer.getBuyerRating().setColorNumber(lColorNumber);
					String lColorName = StringUtils.getColorByNumber(lColorNumber);
					if (StringUtils.isNotBlank(lColorNumber) && lColorNumber.equals("0"))
						lBuyer.getBuyerRating().setIconRequired(true);
					if(lColorName != null)
					lBuyer.getBuyerRating().setCrac70Status(lColorName);
					else
						lBuyer.getBuyerRating().setCrac70Status(lColorNumber);
					lBuyer.getBuyerRating().setCrac70Count(lResultSet.getString(LiteralConstants.CRAC_70_COUNT));
					lBuyer.setBuyerDesignation(lResultSet.getString(LiteralConstants.BUYER_DESIGNATION));
					lOrder.setBuyer(lBuyer);
				} else {
					lOrder = lOrders.get(lOrderNumber);
				}
				String orderItemHashMapKey = lOrderNumber + "-" + lResultSet.getString("id");
				String orderItemId = lResultSet.getString("id");
				if (lOrderItems.get(orderItemHashMapKey) == null) {
					OrderItem lOrderItem = new OrderItem();
					lOrderItem.setItemId(lResultSet.getString("id"));
					lOrderItem.setGiftWrap(new Boolean(lResultSet.getString(LiteralConstants.GIFT_WRAP)));
					lOrderItem.setGiftWrapCharge(new Amount());
					lOrderItem.getGiftWrapCharge().setValue(lResultSet.getBigDecimal(LiteralConstants.GIFT_WRAP_CHARGE_VALUE));
					lOrderItem.getGiftWrapCharge().setCurrency(lResultSet.getString(LiteralConstants.GIFT_WRAP_CHARGE_CURRENCY));
					lOrderItem.setExternalOrderItemId(lResultSet.getString(LiteralConstants.EXTERNAL_ORDER_ITEM_ID));
					lOrderItem.setBagId(lResultSet.getString(LiteralConstants.BAG_ID));
					lOrderItem.setTogetherId(lResultSet.getString(LiteralConstants.TOGETHER_ID));
					lOrderItem.setMaxDeliveryDate(lResultSet.getDate(LiteralConstants.MAX_DELIVERY_DATE));
					lOrderItem.setDeliveryEstimate(lResultSet.getDate(LiteralConstants.DELIVERY_ESTIMATE));
					lOrderItem.setItemAddedAt(lResultSet.getDate(LiteralConstants.ITEM_ADDED_AT));
					lOrderItem.setWebSellingPrice(new Amount());
					lOrderItem.getWebSellingPrice().setValue(lResultSet.getBigDecimal(LiteralConstants.WEB_SELLEING_PRICE_VALUE));
					lOrderItem.getWebSellingPrice().setCurrency(lResultSet.getString(LiteralConstants.WEB_SELLEING_PRICE_CURRENCY));
					lOrderItem.setQuantity(lResultSet.getInt(WorkflowConstants.QUANTITY));
					int lOrderQuantity = lOrder.getTotalQuantity();
					lOrderQuantity = lOrderQuantity + lOrderItem.getQuantity();
					lOrder.setTotalQuantity(lOrderQuantity);
					lOrderItem.setPromotions(StringUtils.getListFrmComaSepString(lResultSet.getString(LiteralConstants.PROMOTIONS)));
					lOrderItem.setUnitPrice(new Amount());
					lOrderItem.getUnitPrice().setValue(lResultSet.getBigDecimal(LiteralConstants.UNIT_PRICE_VALUE));
					lOrderItem.getUnitPrice().setCurrency(lResultSet.getString(LiteralConstants.UNIT_PRICE_CURRENCY));
					lOrderItem.setPromotionAmount(new Amount());
					lOrderItem.getPromotionAmount().setValue((lResultSet.getBigDecimal(LiteralConstants.PROMOTION_AMOUNT_VALUE)));
					lOrderItem.getPromotionAmount().setCurrency(lResultSet.getString(LiteralConstants.PROMOTION_AMOUNT_CURRENCY));
					lOrderItem.setBuyable(lResultSet.getString(LiteralConstants.IS_BUYABLE));
					lOrderItem.setTaxCharge(new Amount());
					lOrderItem.getTaxCharge().setValue((lResultSet.getBigDecimal(LiteralConstants.TAX_CHARGE_VALUE)));
					lOrderItem.getTaxCharge().setCurrency(lResultSet.getString(LiteralConstants.TAX_CJARGE_CURRENCY));
					lOrderItem.setCodAvailable(lResultSet.getString(LiteralConstants.IS_COD_AVAILABLE));
					lOrderItem.setGiftMessage(lResultSet.getString(LiteralConstants.GIFT_MESSAGE));
					lOrderItem.setSubscribable(new Boolean(lResultSet.getString(LiteralConstants.SUBSCRIBABLE)));
					lOrderItem.setBasePrice(new Amount());
					lOrderItem.getBasePrice().setValue(lResultSet.getBigDecimal(LiteralConstants.BASE_PRICE_VALUE));
					lOrderItem.getBasePrice().setCurrency(lResultSet.getString(LiteralConstants.BASE_PRICE_CURRENCY));
					lOrderItem.setTotal(new Amount());
					lOrderItem.getTotal().setValue((lResultSet.getBigDecimal(LiteralConstants.ITEM_TOTAL_VALUE)));
					lOrderItem.getTotal().setCurrency(lResultSet.getString(LiteralConstants.ITEM_TOTAL_CURRENCY));
					lOrderItem.setWarranty(lResultSet.getString(LiteralConstants.WARRANTY));
					lOrderItem.setTitle(lResultSet.getString(LiteralConstants.TITLE));
					lOrderItem.setVariantId(lResultSet.getString(LiteralConstants.VARIANT_ID));
					lOrderItem.setMinDeliveryDate(lResultSet.getDate(LiteralConstants.MIN_DELIVERY_DATE));
					lOrderItem.setDeliveryDate(lResultSet.getDate(LiteralConstants.DELIVERY_DATE));
					lOrderItem.setImageUrl(lResultSet.getString(LiteralConstants.IMAGE_URL));
					lOrderItem.setMaxAllowedQuantity(lResultSet.getInt(LiteralConstants.MAX_ALLOWED_QUANTITY));
					lOrderItem.setShippingCharge(new Amount());
					lOrderItem.getShippingCharge().setValue((lResultSet.getBigDecimal(LiteralConstants.SHIPPING_CHARGE_VALUE)));
					lOrderItem.getShippingCharge().setCurrency(lResultSet.getString(LiteralConstants.SHIPPING_CHARGE_CURRENCY));
					lOrderItem.setPrimary(lResultSet.getString(LiteralConstants.IS_PRIMARY));
					lOrderItem.setVariantStatus(lResultSet.getString(LiteralConstants.VARIANT_STATUS));
					lOrderItem.setCatalogId(lResultSet.getString(LiteralConstants.CATALOG_ID));
					lOrderItem.setMinAllowedQuantity(lResultSet.getInt(LiteralConstants.MIN_ALLOWED_QUANTITY));
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.DISPATCHED_QTY))) {
						lOrderItem.setDispatchedQuantity(lResultSet.getBigDecimal(LiteralConstants.DISPATCHED_QTY));
					} else {
						lOrderItem.setDispatchedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.ACCEPTED_QTY))) {
						lOrderItem.setAcceptedQuantity(lResultSet.getBigDecimal(LiteralConstants.ACCEPTED_QTY));
					} else {
						lOrderItem.setAcceptedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.REJECTED_QTY))) {
						lOrderItem.setRejectedQuantity(lResultSet.getBigDecimal(LiteralConstants.REJECTED_QTY));
					} else {
						lOrderItem.setRejectedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.RECEIVED_QTY))) {
						lOrderItem.setReceivedQuantity(lResultSet.getBigDecimal(LiteralConstants.RECEIVED_QTY));
					} else {
						lOrderItem.setReceivedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					lOrderItem.setHsn_code(lResultSet.getString(LiteralConstants.HSN_CODE));
					lOrderItem.setPdp_url(lResultSet.getString(LiteralConstants.PDP_URL));
					lOrderItem.setOffering_type(lResultSet.getString(LiteralConstants.ITEM_OFFERING_TYPE));
					if (lResultSet.getString(LiteralConstants.OFFER_PARAMS) != null) {
						lOrderItem.setOffer_params(new JsonParser().parse(lResultSet.getString(LiteralConstants.OFFER_PARAMS)));
					}
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.RATE_SHEET))) {
						JSONObject lRateSheetDataJson = new JSONObject(lResultSet.getString(LiteralConstants.RATE_SHEET));
						if (lRateSheetDataJson.has(LiteralConstants.RATE_SHEET_ITEMS)
								&& lRateSheetDataJson.get(LiteralConstants.RATE_SHEET_ITEMS) != null
								&& lRateSheetDataJson.getJSONArray(LiteralConstants.RATE_SHEET_ITEMS).getJSONObject(0).has(LiteralConstants.VALUES)
								&& lRateSheetDataJson.getJSONArray(LiteralConstants.RATE_SHEET_ITEMS).getJSONObject(0)
										.getJSONArray(LiteralConstants.VALUES) != null) {
							JSONArray lValuesJsonArray = lRateSheetDataJson.getJSONArray(LiteralConstants.RATE_SHEET_ITEMS)
									.getJSONObject(0).getJSONArray(LiteralConstants.VALUES);
							JSONArray lUpdatedValuesJsonArray = new JSONArray();
							for (int i = 0; i < lValuesJsonArray.length(); i++) {
								JSONObject lFilterJson = lValuesJsonArray.getJSONObject(i);
								if (lFilterJson.has(LiteralConstants.TYPE) && !lFilterJson.isNull(LiteralConstants.TYPE) && lFilterJson.has(WorkflowConstants.VALUE)
										&& !lFilterJson.isNull(WorkflowConstants.VALUE)) {
									lUpdatedValuesJsonArray.put(lFilterJson);
								}
							}
							lRateSheetDataJson.getJSONArray(LiteralConstants.RATE_SHEET_ITEMS).getJSONObject(0).put(LiteralConstants.VALUES,
									lUpdatedValuesJsonArray);
						}
						lOrderItem.setRate_sheet(new JsonParser().parse(lRateSheetDataJson.toString()));
					}
					if (lResultSet.getString(LiteralConstants.SEARCH_DATA) != null) {
						JSONObject lSearchDataJson = new JSONObject(lResultSet.getString(LiteralConstants.SEARCH_DATA));
						if (lSearchDataJson.has(LiteralConstants.SERVICE_PARAMS) && lSearchDataJson.get(LiteralConstants.SERVICE_PARAMS) != null
								&& lSearchDataJson.getJSONObject(LiteralConstants.SERVICE_PARAMS).has(LiteralConstants.FILTERS)
								&& lSearchDataJson.getJSONObject(LiteralConstants.SERVICE_PARAMS).getJSONArray(LiteralConstants.FILTERS) != null) {
							JSONArray lFilterJsonArray = lSearchDataJson.getJSONObject(LiteralConstants.SERVICE_PARAMS)
									.getJSONArray(LiteralConstants.FILTERS);
							JSONArray lUpdatedFilterJsonArray = new JSONArray();
							for (int i = 0; i < lFilterJsonArray.length(); i++) {
								JSONObject lFilterJson = lFilterJsonArray.getJSONObject(i);
								if (lFilterJson.has(LiteralConstants.TYPE) && !lFilterJson.isNull(LiteralConstants.TYPE) && lFilterJson.has(LiteralConstants.VALUES)
										&& !lFilterJson.isNull(LiteralConstants.VALUES)) {
									lUpdatedFilterJsonArray.put(lFilterJson);
								}
							}
							lSearchDataJson.getJSONObject(LiteralConstants.SERVICE_PARAMS).put(LiteralConstants.FILTERS, lUpdatedFilterJsonArray);
						}
						lOrderItem.setSearch_data(new JsonParser().parse(lSearchDataJson.toString()));
					}
					if (lResultSet.getString(LiteralConstants.BILLING_CYCLE) != null) {
						lOrderItem.setBilling_cycle(lResultSet.getString(LiteralConstants.BILLING_CYCLE));
					}
					if (lResultSet.getDate(WorkflowConstants.SERVICE_START_DATE) != null) {
						lOrderItem.setService_start_date(lResultSet.getDate(WorkflowConstants.SERVICE_START_DATE));
					}
					if (lResultSet.getDate(LiteralConstants.SERVICE_END_DATE) != null) {
						lOrderItem.setService_end_date(lResultSet.getDate(LiteralConstants.SERVICE_END_DATE));
					}
					// Add version at order item level
					lOrderItem.setVersion(lResultSet.getString(LiteralConstants.ORDER_ITEM_VERSION));
					lOrderItem.setIsFulfilmentRequired(lResultSet.getString(LiteralConstants.IS_FULFILMENT_REQUIRED));
					lOrderItem.setProductCategoryId(lResultSet.getString(LiteralConstants.PRODUCT_CATEGORY_ID));
					lOrderItem.setDecimalQuantityEnabled(lResultSet.getBoolean(LiteralConstants.IS_DECIMAL_QTY_ENABLED));
					lOrderItem.setFrieght_intensive(lResultSet.getBoolean(LiteralConstants.FRIEGHT_INTENSIVE));
					if (!lOrder.getShowFrieghtItensiveOption() && lOrderItem.isFrieght_intensive()) {
						lOrder.setShowFrieghtItensiveOption(lOrderItem.isFrieght_intensive());
					}
					lOrderItems.put(orderItemHashMapKey, lOrderItem);
					lOrder.addOrderItem(lOrderItem);
				}

				lOrders.put(lOrderNumber, lOrder);
			}
		} catch (Exception e) {
			LOGGER.fatal(LiteralConstants.EXCEPTION_IN_FETCH_ORDER, e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		} finally {
			try {
				if (lResultSet != null) {
					lResultSet.close();
				}
				if (lPreparedStatement != null) {
					lPreparedStatement.close();
				}
				if (lConnection != null) {
					lConnection.close();
					lConnection = null;
				}
			} catch (Exception e) {
				LOGGER.fatal(LiteralConstants.EXCEPTION_IN_FETCH_ORDER, e);
			}
		}
		lListOrders = new ArrayList<Order>(lOrders.values());
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving fetchOrdersfromDB :: lListOrders :: ");
		}
		return lListOrders;
	}
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	public JSONObject updateAndRoute(Order pOrder) throws SystemException, JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in updateAndRoute :: pOrder :: " + pOrder);
		}
		JSONObject response = new JSONObject();
		Order lDBOrder = null;
		try {
			String lOrderNumber = pOrder.getContract().getNumber();
			lDBOrder = fetchOrderfromDB(lOrderNumber);
			pOrder.setWfStage(lDBOrder.getWfStage());
			pOrder.setWfStatus(lDBOrder.getWfStatus());
			pOrder.setProject(lDBOrder.getProject());
			WorkflowService lWFservice = WorkflowService.getInstance();
			lWFservice.route(pOrder);
			updateOrderTableAudit(lDBOrder);
			response = updateOrder(pOrder);
			response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			response.put(WorkflowConstants.RESPONSE_MESSAGE, "Order modified successfully");
			response.put(LiteralConstants.ORDER_NO_1, pOrder.getNumber());
		} catch (Exception e) {
			response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			response.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("Exception in updateAndRoute :: ", e);
			throw new SystemException("100", e);
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving updateAndRoute :: response :: " + response);
		}
		return response;
	}

	public SystemException validateOrder(Order pOrder) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in validateOrder :: order :: %s", pOrder);
		SystemException systemExceptionObj = new SystemException("100", "");
		try {
			Order orderToValidateContractNumer = getOrder(pOrder.getContract().getNumber());
			if (orderToValidateContractNumer != null) {
				SystemException systemExceptionStatus = new SystemException("218", new Throwable());
				systemExceptionObj.addException(systemExceptionStatus);
				return systemExceptionObj;
			}
		} catch (SystemException e) {
			LOGGER.fatal("Order does not exist", e);
		}
		if (pOrder.getContract() == null || pOrder.getContract().getNumber() == null
				|| pOrder.getContract().getNumber().isEmpty()) {
			SystemException systemExceptionStatus = new SystemException("201", new Throwable());
			systemExceptionObj.addException(systemExceptionStatus);
		}
		if (pOrder.getContract() == null || pOrder.getContract().getCreated_at() == null
				|| pOrder.getContract().getCreated_at().isEmpty()) {
			SystemException systemExceptionStatus = new SystemException("202", new Throwable());
			systemExceptionObj.addException(systemExceptionStatus);
		}
		if (pOrder.getBuying_mode() == null || pOrder.getBuying_mode().isEmpty()) {
			SystemException systemExceptionStatus = new SystemException("203", new Throwable());
			systemExceptionObj.addException(systemExceptionStatus);
		}
		if (pOrder.getBuyer() == null || pOrder.getBuyer().getArxUserId() == "") {
			SystemException systemExceptionStatus = new SystemException("204", new Throwable());
			systemExceptionObj.addException(systemExceptionStatus);
		}
		if (pOrder.getSeller() == null) {
			SystemException systemExceptionStatus = new SystemException("205", new Throwable());
			systemExceptionObj.addException(systemExceptionStatus);
		}
		if (pOrder.getTotal() == null || pOrder.getTotal().getValue() == null
				|| pOrder.getTotal().getCurrency().isEmpty()) {
			SystemException systemExceptionStatus = new SystemException("206", new Throwable());
			systemExceptionObj.addException(systemExceptionStatus);
		}
		if (pOrder.getConfirmedAt() == null) {
			SystemException systemExceptionStatus = new SystemException("210", new Throwable());
			systemExceptionObj.addException(systemExceptionStatus);
		}
		String pTotal = pOrder.getTotal().getValue().toString();
		if(pTotal.split("\\.")[0].length() > 14) {
			SystemException systemExceptionStatus = new SystemException("261", new Throwable());
			systemExceptionObj.addException(systemExceptionStatus);
		}
		
		if (pOrder.getOrderItems() != null && !pOrder.getOrderItems().isEmpty()) {
			OrderItem lOrderItem = null;
			String lOfferingType = "";
			for (int i = 0; i < pOrder.getOrderItems().size(); i++) {
				lOrderItem = pOrder.getOrderItems().get(i);
				if (lOrderItem.getOffering_type() != null) {
					lOfferingType = lOrderItem.getOffering_type();
					if (lOfferingType.equals(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)) {
						if (lOrderItem.getSearch_data() == null) {
							SystemException systemExceptionStatus = new SystemException("603", new Throwable());
							systemExceptionObj.addException(systemExceptionStatus);
						}
					}
					if (lOfferingType.equals("goods")) {
						if (lOrderItem.getQuantity() == 0) {
							SystemException systemExceptionStatus = new SystemException("208", new Throwable());
							systemExceptionObj.addException(systemExceptionStatus);
						}

						if (!StringUtils.isNotBlank(lOrderItem.getItemId())) {
							SystemException systemExceptionStatus = new SystemException("209", new Throwable());
							systemExceptionObj.addException(systemExceptionStatus);
						}

						if (!StringUtils.isNotBlank(lOrderItem.getTitle())) {
							SystemException systemExceptionStatus = new SystemException("211", new Throwable());
							systemExceptionObj.addException(systemExceptionStatus);
						}

						if (lOrderItem.getUnitPrice() == null || lOrderItem.getUnitPrice().getValue() == BigDecimal.ZERO
								|| !StringUtils.isNotBlank(lOrderItem.getUnitPrice().getCurrency())) {
							SystemException systemExceptionStatus = new SystemException("212", new Throwable());
							systemExceptionObj.addException(systemExceptionStatus);
						}

						if (lOrderItem.getTotal() == null || lOrderItem.getTotal().getValue() == BigDecimal.ZERO
								|| !StringUtils.isNotBlank(lOrderItem.getTotal().getCurrency())) {
							SystemException systemExceptionStatus = new SystemException("213", new Throwable());
							systemExceptionObj.addException(systemExceptionStatus);
						}

						if (StringUtils.isNotBlank(lOrderItem.getHsn_code())
								&& lOrderItem.getHsn_code().length() > 100) {
							SystemException systemExceptionStatus = new SystemException("259", new Throwable());
							systemExceptionObj.addException(systemExceptionStatus);
						}
					}
				} else {
					SystemException systemExceptionStatus = new SystemException("600", new Throwable());
					systemExceptionObj.addException(systemExceptionStatus);
				}
				lOrderItem = null;
				lOfferingType = "";
			}
		} else {
			SystemException systemExceptionStatus = new SystemException("207", new Throwable());
			systemExceptionObj.addException(systemExceptionStatus);
		}
		if (pOrder.getConsignees() != null && pOrder.getConsignees().size() > 0) {
			for (int i = 0; i < pOrder.getConsignees().size(); i++) {
				Consignee lConsignee = pOrder.getConsignees().get(i);
				if (lConsignee == null || lConsignee.getPost_id() == null || lConsignee.getArx_user_id().equals("")) {
					SystemException systemExceptionStatus = new SystemException("215", new Throwable());
					systemExceptionObj.addException(systemExceptionStatus);
				}
				List<OrderItem> lOrderItems = lConsignee.getOrder_items();
				if (lOrderItems == null || lOrderItems.size() <= 0) {
					SystemException systemExceptionStatus = new SystemException("216", new Throwable());
					systemExceptionObj.addException(systemExceptionStatus);
				} else {
					for (int j = 0; j < lConsignee.getOrder_items().size(); j++) {
						OrderItem lConsigneeOrderItem = lConsignee.getOrder_items().get(j);
						if (lConsigneeOrderItem == null || lConsigneeOrderItem.getQuantity() == 0
								|| lConsigneeOrderItem.getItemId().isEmpty()) {
							SystemException systemExceptionStatus = new SystemException("217", new Throwable());
							systemExceptionObj.addException(systemExceptionStatus);
						}

						if (lConsigneeOrderItem.getDelivery_date() != null
								&& !DateUtility.isValidDate(lConsigneeOrderItem.getDelivery_date())) {
							SystemException systemExceptionStatus = new SystemException("260", new Throwable());
							systemExceptionObj.addException(systemExceptionStatus);
						}
						 
					}
				}
			}
		} else {
			SystemException systemExceptionStatus = new SystemException("214", new Throwable());
			systemExceptionObj.addException(systemExceptionStatus);
		}

		LoggerUtility.printDebugLog(LOGGER, "leaving readJson :: systemExceptionObj :: %s", systemExceptionObj);
		return systemExceptionObj;
	}

	private void putBuyerDetails(Object lEntity, JSONObject details) throws JSONException {
		Buyer buyer = (Buyer) lEntity;
		JSONArray entityDetails = details.getJSONArray(LiteralConstants.ENTITYDETAILS);
		HashMap<String, JSONObject> entities = new HashMap<>();
		if (details.has("nickName")) {
			buyer.setNickName(details.getString("nickName"));
		}
		if (details.has("firstName") && details.has("lastName")) {
			buyer.setName(details.getString("firstName") + " " + details.getString("lastName"));
		}
		if (details.has("userStatus")) {
			buyer.setStatus(details.getString("userStatus"));
		}
		if (details.has(WorkflowConstants.COUNTRY)) {
			buyer.setCountry(details.getString(WorkflowConstants.COUNTRY));
		}
		
		for (int i = 0; i < entityDetails.length(); i++) {
			JSONObject entity = entityDetails.getJSONObject(i);
			if (entity != null && entity.has(LiteralConstants.ENTITY)) {
				entities.put(entity.getString(LiteralConstants.ENTITY), entity);
				if (entity.has(LiteralConstants.ENTITYENV)) {
					JSONObject entityEnv = entity.getJSONObject(LiteralConstants.ENTITYENV);
					if (entityEnv.has(LiteralConstants.ENTITY_TYPE)) {
						if (entityEnv.getString(LiteralConstants.ENTITY_TYPE) != null
								&& !entityEnv.getString(LiteralConstants.ENTITY_TYPE).equals("")) {
							if (entityEnv.getString(LiteralConstants.ENTITY_TYPE).equals("department")) {
								buyer.setDepartmentName(entity.getString(LiteralConstants.ENTITY_DESCR));
							}
							if (entityEnv.getString(LiteralConstants.ENTITY_TYPE).equals("organization")) {
								buyer.setOrganizationName(entity.getString(LiteralConstants.ENTITY_DESCR));
							}
							if (entityEnv.getString(LiteralConstants.ENTITY_TYPE).equals("ministry")) {
								buyer.setBuyerMinistry(entity.getString(LiteralConstants.ENTITY_DESCR));
							}
							if (entityEnv.getString(LiteralConstants.ENTITY_TYPE).equals("org")) {
								buyer.setBuyerOfficeZone(entity.getString(LiteralConstants.ENTITY_DESCR));
							}
							if (entityEnv.getString(LiteralConstants.ENTITY_TYPE).equals("post")) {
								buyer.setBuyerDesignation(entity.getString(LiteralConstants.ENTITY_DESCR));
							}
						}
					}
				}
			}
		}
		JSONObject entityDetail = null;
		JSONObject firstParentNode = null;
		JSONObject firstEntityEnv = null;
		if (entities.get(buyer.getPostId()) != null) {
			entityDetail = entities.get(buyer.getPostId());
			String firstParentId = null;
			if (entityDetail != null && entityDetail.has(LiteralConstants.PARENTID)) {
				firstParentId = entityDetail.getString(LiteralConstants.PARENTID);
				if (firstParentId != null && entities.get(firstParentId) != null) {
					firstParentNode = entities.get(firstParentId);
					if (firstParentNode.has(LiteralConstants.ENTITYENV)) {
						firstEntityEnv = firstParentNode.getJSONObject(LiteralConstants.ENTITYENV);
						if (firstEntityEnv != null) {
							if (firstEntityEnv.has("streetAddress")) {
								buyer.setAddress(firstEntityEnv.getString("streetAddress"));
							}
							if (firstEntityEnv.has("district")) {
								buyer.setCity(firstEntityEnv.getString("district"));
							}
							if (firstEntityEnv.has(WorkflowConstants.STATE)) {
								buyer.setState(firstEntityEnv.getString(WorkflowConstants.STATE));
							}
							if (firstEntityEnv.has(WorkflowConstants.PINCODE_1)) {
								buyer.setZip(firstEntityEnv.getString(WorkflowConstants.PINCODE_1));
							}
							if (firstEntityEnv.has("officeContactNo")) {
								buyer.setLandline(firstEntityEnv.getString("officeContactNo"));
							}
						}
					}
				}
			}
		}
		String firstLevelPost = null;
		if (firstEntityEnv != null && firstEntityEnv.has(LiteralConstants.ENTITY_TYPE)) {
			firstLevelPost = firstEntityEnv.getString(LiteralConstants.ENTITY_TYPE);
		}
		/*
		 * if ("division".equals(firstLevelPost) && firstParentNode != null) { if
		 * (firstParentNode.has(LiteralConstants.ENTITY_DESCR)) {
		 * buyer.setDepartmentName(firstParentNode.getString(LiteralConstants.ENTITY_DESCR)); } }
		 */
		if ("org".equals(firstLevelPost)) {
			if (entityDetail != null && entityDetail.has(LiteralConstants.PARENTID)) {
				buyer.setBuyerParentId(entityDetail.getString(LiteralConstants.PARENTID));
			}
			// if (firstParentNode != null && firstParentNode.has(LiteralConstants.ENTITY_DESCR)) {
			// buyer.setOrganizationName(firstParentNode.getString(LiteralConstants.ENTITY_DESCR));
			// }
		} else {
			if (firstParentNode != null && firstParentNode.has(LiteralConstants.PARENTID)) {
				// JSONObject orgDetail = entities.get(firstParentNode.getString(LiteralConstants.PARENTID));
				// if (orgDetail != null && orgDetail.has(LiteralConstants.ENTITY_DESCR)) {
				// buyer.setOrganizationName(orgDetail.getString(LiteralConstants.ENTITY_DESCR));
				// }
				if (firstParentNode.has(LiteralConstants.PARENTID)) {
					buyer.setBuyerParentId(firstParentNode.getString(LiteralConstants.PARENTID));
				}
			}
		}
	}

	private void putSellerDetails(Object lEntity, JSONObject pEntityDetails) throws JSONException {
		Seller seller = (Seller) lEntity;
		if (pEntityDetails.has("entityList")) {
			JSONArray lListEntity = pEntityDetails.getJSONArray("entityList");
			for (int i = 0; i < lListEntity.length(); i++) {
				JSONObject lJsonEntity = lListEntity.getJSONObject(i);

				if (lJsonEntity.has(LiteralConstants.PARENTID)) {
					if (lJsonEntity.getString(LiteralConstants.PARENTID).equals(WorkflowConstants.SELLER_PARENT_ID)) {
						if (lJsonEntity.has("seqId")) {
							seller.setOrganizationId(lJsonEntity.getString("seqId"));
						}
						if (lJsonEntity.has(LiteralConstants.ENTITY_DESCR)) {
							seller.setOrganizationName(lJsonEntity.getString(LiteralConstants.ENTITY_DESCR));
						}
						if (lJsonEntity.has(LiteralConstants.ENTITYENV)) {
							JSONObject entityEnv = lJsonEntity.getJSONObject(LiteralConstants.ENTITYENV);
							if (entityEnv.has("COMPANY_PAN_NO")) {
								seller.setPanNumber(entityEnv.getString("COMPANY_PAN_NO"));
							}
							if (entityEnv.has(LiteralConstants.IS__PAN_VERIFIED)) {
								seller.setIsPanVerified(entityEnv.getString(LiteralConstants.IS__PAN_VERIFIED));
							}
							if (entityEnv.has(LiteralConstants.IS_NAME_VERIFIED)) {
								if (entityEnv.get(LiteralConstants.IS_NAME_VERIFIED).equals(WorkflowConstants.GEM_YES))
									seller.setIs_msme_verified(true);
							}
							if (entityEnv.has(LiteralConstants.IS_STARTUP_VERIFIED)) {
								if (entityEnv.get(LiteralConstants.IS_STARTUP_VERIFIED).equals(WorkflowConstants.GEM_YES))
									seller.setStartupVerified(true);
							}
							if (entityEnv.has("GSTIN")) {
								seller.setGSTIN(entityEnv.getString("GSTIN"));
							}
							if (entityEnv.has(LiteralConstants.ORDER_TRANSACTION_EBG_ENABLED)) {
								seller.setOrderTransactionEbgEnabled(
										entityEnv.getString(LiteralConstants.ORDER_TRANSACTION_EBG_ENABLED));
							}
							if (entityEnv.has("isExemptedFromTransacationCharges")) {
								seller.setIsExemptedFromTransactionCharges(
										entityEnv.getString("isExemptedFromTransacationCharges"));
							}
							if (entityEnv.has("COMPANY_DETAIL")) {
								JSONObject companyDetails = new JSONObject(entityEnv.getString("COMPANY_DETAIL"));
								if (companyDetails.has("companyAddress")) {
									JSONArray lCompanyAddresses = companyDetails.getJSONArray("companyAddress");
									JSONObject lFirstBillingAddress = null;
									JSONObject lFirstRegisteredAddress = null;
									JSONObject lFirstAddress = null;
									for (int j = 0; j < lCompanyAddresses.length(); j++) {
										JSONObject lJsonCompanyAddress = lCompanyAddresses.getJSONObject(j);

										if (lJsonCompanyAddress.has(WorkflowConstants.TYPE_OF_ADDRESS)) {
											if (lFirstBillingAddress == null
													&& lJsonCompanyAddress.getString(WorkflowConstants.TYPE_OF_ADDRESS) != null
													&& lJsonCompanyAddress.getString(WorkflowConstants.TYPE_OF_ADDRESS).equalsIgnoreCase(
															WorkflowConstants.TYPE_OF_SELLER_ADDRESS_BILLING)) {
												lFirstBillingAddress = lJsonCompanyAddress;
												break;
											}

											if (lFirstRegisteredAddress == null
													&& lJsonCompanyAddress.getString(WorkflowConstants.TYPE_OF_ADDRESS) != null
													&& lJsonCompanyAddress.getString(WorkflowConstants.TYPE_OF_ADDRESS).equalsIgnoreCase(
															WorkflowConstants.TYPE_OF_SELLER_ADDRESS_REGISTERED))
												lFirstRegisteredAddress = lJsonCompanyAddress;

											if (lFirstAddress == null
													&& lJsonCompanyAddress.getString(WorkflowConstants.TYPE_OF_ADDRESS) != null
													&& !lJsonCompanyAddress.getString(WorkflowConstants.TYPE_OF_ADDRESS).equalsIgnoreCase(
															WorkflowConstants.TYPE_OF_SELLER_ADDRESS_BILLING)
													&& !lJsonCompanyAddress.getString(WorkflowConstants.TYPE_OF_ADDRESS).equalsIgnoreCase(
															WorkflowConstants.TYPE_OF_SELLER_ADDRESS_REGISTERED))
												lFirstAddress = lJsonCompanyAddress;

										}
									}
									if (lFirstBillingAddress != null) {
										if (lFirstBillingAddress.has(WorkflowConstants.MOBILE_NO))
											seller.setMobile(lFirstBillingAddress.getString(WorkflowConstants.MOBILE_NO));
										if (lFirstBillingAddress.has(WorkflowConstants.EMAILID))
											seller.setEmail(lFirstBillingAddress.getString(WorkflowConstants.EMAILID));
										if (lFirstBillingAddress.has(WorkflowConstants.STATE))
											seller.setState(lFirstBillingAddress.getString(WorkflowConstants.STATE));
										if (lFirstBillingAddress.has(WorkflowConstants.ROAD_STREET_POST))
											seller.setAddress(lFirstBillingAddress.getString(WorkflowConstants.ROAD_STREET_POST));
										if (lFirstBillingAddress.has(WorkflowConstants.PINCODE_1))
											seller.setZip(lFirstBillingAddress.getString(WorkflowConstants.PINCODE_1));
										if (lFirstBillingAddress.has(WorkflowConstants.TOWN_CITY_DISTRICT))
											seller.setCity(lFirstBillingAddress.getString(WorkflowConstants.TOWN_CITY_DISTRICT));
										seller.setCountry(" ");

									} else if (lFirstRegisteredAddress != null) {
										if (lFirstRegisteredAddress.has(WorkflowConstants.MOBILE_NO))
											seller.setMobile(lFirstRegisteredAddress.getString(WorkflowConstants.MOBILE_NO));
										if (lFirstRegisteredAddress.has(WorkflowConstants.EMAILID))
											seller.setEmail(lFirstRegisteredAddress.getString(WorkflowConstants.EMAILID));
										if (lFirstRegisteredAddress.has(WorkflowConstants.STATE))
											seller.setState(lFirstRegisteredAddress.getString(WorkflowConstants.STATE));
										if (lFirstRegisteredAddress.has(WorkflowConstants.ROAD_STREET_POST))
											seller.setAddress(lFirstRegisteredAddress.getString(WorkflowConstants.ROAD_STREET_POST));
										if (lFirstRegisteredAddress.has(WorkflowConstants.PINCODE_1))
											seller.setZip(lFirstRegisteredAddress.getString(WorkflowConstants.PINCODE_1));
										if (lFirstRegisteredAddress.has(WorkflowConstants.TOWN_CITY_DISTRICT))
											seller.setCity(lFirstRegisteredAddress.getString(WorkflowConstants.TOWN_CITY_DISTRICT));
										seller.setCountry(" ");
									} else if (lFirstAddress != null) {
										if (lFirstAddress.has(WorkflowConstants.MOBILE_NO))
											seller.setMobile(lFirstAddress.getString(WorkflowConstants.MOBILE_NO));
										if (lFirstAddress.has(WorkflowConstants.EMAILID))
											seller.setEmail(lFirstAddress.getString(WorkflowConstants.EMAILID));
										if (lFirstAddress.has(WorkflowConstants.STATE))
											seller.setState(lFirstAddress.getString(WorkflowConstants.STATE));
										if (lFirstAddress.has(WorkflowConstants.ROAD_STREET_POST))
											seller.setAddress(lFirstAddress.getString(WorkflowConstants.ROAD_STREET_POST));
										if (lFirstAddress.has(WorkflowConstants.PINCODE_1))
											seller.setZip(lFirstAddress.getString(WorkflowConstants.PINCODE_1));
										if (lFirstAddress.has(WorkflowConstants.TOWN_CITY_DISTRICT))
											seller.setCity(lFirstAddress.getString(WorkflowConstants.TOWN_CITY_DISTRICT));
										seller.setCountry(" ");
									}
								}
								if (companyDetails.has(LiteralConstants.COMPANY_BANK_DETAILS)) {
									JSONArray lBankDetails = companyDetails.getJSONArray(LiteralConstants.COMPANY_BANK_DETAILS);

									for (int m = 0; m < lBankDetails.length(); m++) {
										JSONObject lBankDetail = lBankDetails.getJSONObject(m);

										if (lBankDetail.has("primaryAccount")) {
											if (lBankDetail.getString("primaryAccount").equalsIgnoreCase(LiteralConstants.BOOLEAN_TRUE)) {
												if (lBankDetail.has(LiteralConstants.ACCEPTANCE_DATE_1) && lBankDetail.has(WorkflowConstants.IFSC_CODE)) {
													seller.setBankAccountNo(lBankDetail.getString(LiteralConstants.ACCEPTANCE_DATE_1));
													seller.setIFSCCode(lBankDetail.getString(WorkflowConstants.IFSC_CODE));
												}
												break;
											} else {
												if (lBankDetail.has(LiteralConstants.ACCEPTANCE_DATE_1) && lBankDetail.has(WorkflowConstants.IFSC_CODE)) {
													seller.setBankAccountNo(lBankDetail.getString(LiteralConstants.ACCEPTANCE_DATE_1));
													seller.setIFSCCode(lBankDetail.getString(WorkflowConstants.IFSC_CODE));
												}
											}
										}
									}
								} else {
									LOGGER.debug("Company address not found in company details ::  ");
								}
							}

						}
						if (lJsonEntity.has(LiteralConstants.VALUES)) {
							for (int k = 0; k < lJsonEntity.getJSONArray(LiteralConstants.VALUES).length(); k++) {
								JSONObject lUserDetails = lJsonEntity.getJSONArray(LiteralConstants.VALUES).getJSONObject(k);

								if (lUserDetails.has("extraAttribute")) {
									JSONObject lExtraAttribute = lUserDetails.getJSONObject("extraAttribute");
									if (lExtraAttribute.has("u_migrated")) {
										if (lExtraAttribute.getString("u_migrated").equalsIgnoreCase("Y")) {
											if (lUserDetails.has(WorkflowConstants.MOBILE_NUMBER)) {
												seller.setMobile(lUserDetails.getString(WorkflowConstants.MOBILE_NUMBER));
											}
											if (lUserDetails.has(WorkflowConstants.EMAIL_ADDRESS)) {
												seller.setEmail(lUserDetails.getString(WorkflowConstants.EMAIL_ADDRESS));
											}
											break;
										}

										else {
											if (lExtraAttribute.has(WorkflowConstants.ADMIN_USER)) {
												if (lExtraAttribute.getString(WorkflowConstants.ADMIN_USER).equalsIgnoreCase("1")
														|| lExtraAttribute.getString(WorkflowConstants.ADMIN_USER)
																.equalsIgnoreCase("Y")) {
													if (lUserDetails.has(WorkflowConstants.MOBILE_NUMBER)) {
														seller.setMobile(lUserDetails.getString(WorkflowConstants.MOBILE_NUMBER));
													}
													if (lUserDetails.has(WorkflowConstants.EMAIL_ADDRESS)) {
														seller.setEmail(lUserDetails.getString(WorkflowConstants.EMAIL_ADDRESS));
													}
												}
												break;
											} else {
												if (lUserDetails.has(WorkflowConstants.MOBILE_NUMBER)) {
													seller.setMobile(lUserDetails.getString(WorkflowConstants.MOBILE_NUMBER));
												}
												if (lUserDetails.has(WorkflowConstants.EMAIL_ADDRESS)) {
													seller.setEmail(lUserDetails.getString(WorkflowConstants.EMAIL_ADDRESS));
												}
											}
										}

									}
								}
							}
						}
					}

					else {
						LOGGER.debug("entityEnv is not present in entityList json index object");
					}
				} else {
					LOGGER.debug("Parent ID is not present in entityList json");
				}
			}
		} else {
			LOGGER.debug("Entity List is not present in the output ::   ");
		}

	}

	public void getUserDetails(String pUserId, String pUserTicket, Object lEntity)
			throws JSONException, SystemException {
		if (lEntity instanceof Buyer) {
			JSONObject json = new JSONObject();
			json.put("ticket", pUserTicket);
			json.put(WorkflowConstants.USER_ID, pUserId);
			long start = System.currentTimeMillis();
			ClientResponse response = WebServiceUtil.getClientResponse(ConfigReader.getProperty("ArxLoggedInUserInfo"),
					json.toString(), MediaType.APPLICATION_JSON);
			long finish = System.currentTimeMillis();
			long timeElapsed = finish - start;
			LOGGER.fatal("ARX : getBuyerDetails : total time taken " + timeElapsed);
			if (response.getStatus() == Status.OK.getStatusCode()) {
				JSONObject responseJson = new JSONObject(response.getEntity(String.class));
				JSONObject statusResponse = (JSONObject) responseJson.get(LiteralConstants.SERVICE_STATUS_RESPONSE);
				int responseCode = (Integer) statusResponse.get(WorkflowConstants.RESPONSE_CODE);
				String responseMsg = (String) statusResponse.get(LiteralConstants.RESPONSE_MSG);
				if (responseCode == 0) {
					this.putBuyerDetails(lEntity, responseJson);
				} else if (responseCode > 0) {
					SystemException systemExceptionStatus = new SystemException("249", responseMsg);// Some errors
					LOGGER.fatal("Error while getting buyer information from ARX" + responseCode + "-" + responseMsg);
					throw systemExceptionStatus;
				}
			}
		}
		if (lEntity instanceof Seller) {
			JSONObject json = new JSONObject();
			json.put(LiteralConstants.USER_TICKET, pUserTicket);
			json.put(LiteralConstants.ENTITY, ((Seller) lEntity).getCompany_id());
			long start = System.currentTimeMillis();
			ClientResponse response = WebServiceUtil.getClientResponse(
					ConfigReader.getProperty("ARXGetUserDetailByEntity"), json.toString(), MediaType.APPLICATION_JSON);
			long finish = System.currentTimeMillis();
			long timeElapsed = finish - start;
			LOGGER.fatal("ARX : getSellerDetails : total time taken " + timeElapsed);
			if (response.getStatus() == Status.OK.getStatusCode()) {
				JSONObject responseJson = new JSONObject(response.getEntity(String.class));
				JSONObject statusResponse = (JSONObject) responseJson.get(LiteralConstants.SERVICE_STATUS_RESPONSE);
				int responseCode = (Integer) statusResponse.get(WorkflowConstants.RESPONSE_CODE);
				String responseMsg = (String) statusResponse.get(LiteralConstants.RESPONSE_MSG);
				if (responseCode == 0) {
					this.putSellerDetails(lEntity, responseJson);
				} else if (responseCode > 0) {
					SystemException systemExceptionStatus = new SystemException("249", responseMsg);// Some errors
					LOGGER.fatal("Error while getting seller information from ARX" + responseCode + "-" + responseMsg);
					throw systemExceptionStatus;
				}
			}
		}
	}

	public String getUserTicket() throws UnknownHostException, JSONException, SystemException {
		if (USER_TICKET == null) {
			JSONObject json = new JSONObject();
			json.put("pDtopInfo", InetAddress.getLocalHost().getHostAddress());
			json.put("pUserId", "ARMAAL");
			json.put("gisSessionRequired", true);
			ClientResponse response = WebServiceUtil.getClientResponse(ConfigReader.getProperty("ArxGenerateTicketURL"),
					json.toString(), MediaType.APPLICATION_JSON);
			if (response.getStatus() == Status.OK.getStatusCode()) {
				JSONObject statusResponse = new JSONObject(response.getEntity(String.class));
				JSONObject responseJson = (JSONObject) statusResponse.get(LiteralConstants.SERVICE_STATUS_RESPONSE);
				int responseCode = (Integer) responseJson.get(WorkflowConstants.RESPONSE_CODE);
				String responseMessage = (String) responseJson.get(LiteralConstants.RESPONSE_MSG);
				if (responseCode == 0) {
					USER_TICKET = String.valueOf(statusResponse.get("grnTicket"));
				} else if (responseCode > 0) {
					SystemException systemExceptionStatus = new SystemException(String.valueOf(responseCode),
							responseMessage);// Some errors
					LOGGER.debug("user Ticket Not generated " + systemExceptionStatus);
					throw systemExceptionStatus;
				}
			} else {
				SystemException systemExceptionStatus = new SystemException(String.valueOf(response.getStatus()),
						response.getClientResponseStatus().getReasonPhrase());// Some errors
				LOGGER.debug("user ticket api returned error " + systemExceptionStatus);
				throw systemExceptionStatus;
			}
		}
		return USER_TICKET;
	}

	public void updateOrderTableAudit(Order pOrder) throws SystemException {
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {

			String queryInsertOrderAudit = QueryHelper.getQueryByName("insert_order_audit");

			List lOrderParams = new ArrayList<>();

			lOrderParams.add(pOrder.getNumber());
			lOrderParams.add(pOrder.getSeller().getOrganizationId());
			lOrderParams.add(pOrder.getSeller().getArx_seller_id());
			lOrderParams.add(StringUtils.getDateAsString(pOrder.getConfirmedAt()));
			lOrderParams.add(pOrder.getEmail());
			lOrderParams.add(pOrder.getMaxDeliveryDate());
			lOrderParams.add("");
			lOrderParams.add(pOrder.getPhoneNumber());
			lOrderParams.add(pOrder.getSiteStatus());
			lOrderParams.add(pOrder.getInstructions());
			lOrderParams.add(pOrder.getTotal().getValue());
			lOrderParams.add(pOrder.getTotal().getCurrency());
			lOrderParams.add(pOrder.getMinDeliveryDate());
			lOrderParams.add(pOrder.getDeliveryDate());
			lOrderParams.add("");
			lOrderParams.add(pOrder.getTotalQuantity());
			lOrderParams.add(pOrder.getBuying_mode());
			lOrderParams.add(pOrder.getComments());
			lOrderParams.add(pOrder.getDemandId());
			lOrderParams.add(pOrder.getDemandNo());
			lOrderParams.add(pOrder.getDemand().getCreated_at());
			lOrderParams.add(pOrder.getDdoId());
			lOrderParams.add(pOrder.getDdoCode());
			lOrderParams.add(pOrder.getPurchaseId());
			lOrderParams.add(pOrder.getPayAuthorityId());
			lOrderParams.add(pOrder.getPaymentFlag());
			lOrderParams.add(pOrder.getAcceptanceDate());
			lOrderParams.add(pOrder.getExpireDate());
			lOrderParams.add(pOrder.getExtensionDate());
			lOrderParams.add(pOrder.getRejectionDate());
			lOrderParams.add(pOrder.getWfStage());
			lOrderParams.add(pOrder.getWfStatus());
			lOrderParams.add(pOrder.getWfAction());
			lOrderParams.add(pOrder.getStageCaption());
			lOrderParams.add(pOrder.getStatusCaption());
			lOrderParams.add(pOrder.getProject());
			lOrderParams.add(pOrder.getCreateOn());
			lOrderParams.add(pOrder.getLastUpdatedOn());
			lOrderParams.add(pOrder.getMakerId());
			lOrderParams.add(pOrder.getCheckerId());
			lOrderParams.add(pOrder.getOffering_type());
			lOrderParams.add(pOrder.getContract().getStart_date());
			lOrderParams.add(pOrder.getContract().getEnd_date());
			lOrderParams.add(pOrder.getPaymentId());
			lOrderParams.add(pOrder.getPaymentTransactionCharge());
			int updateAudit = lmDataAccessObject.executeUpdate(queryInsertOrderAudit, lOrderParams);
			if (updateAudit != 1) {
				throw new SystemException("", "Error in order audit");
			}
		} catch (Exception e) {

			LOGGER.fatal("Unable to add order to Audit ", e);
			throw new SystemException("", "Error in order audit");
		} finally {

			if (lmDataAccessObject.getConnection() != null) {
				try {
					lmDataAccessObject.getConnection().close();
					lmDataAccessObject.setConnection(null);
				} catch (SQLException e) {
					LOGGER.fatal("Unable to close connection in update order item", e);
				}

			}
		}
	}

	@Override
	public JSONObject adhocRoute(Order pOrder) {
		JSONObject lResponse = new JSONObject();
		TransactionManager lTransactionManager = new TransactionManager();
		try {
			lTransactionManager.begin();
			Order lOrder = getOrder(pOrder.getContract().getNumber());
			lOrder.setWfAction(pOrder.getWfAction());

			lResponse = updateAndRoute(lOrder);
			lTransactionManager.commit();
			lResponse.put("Order Number", pOrder.getContract().getNumber());
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order Routed Successfully");
		} catch (Exception exception) {
			try {
				lResponse.put("Order Number", pOrder.getContract().getNumber());
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order Route Fail");
			} catch (JSONException e) {
				LOGGER.fatal("Failed in transaction in cancel order", exception);
			}
		} finally {
			try {
				lTransactionManager.rollback();
			} catch (Exception e) {
				LOGGER.fatal("Failed to rollback in transaction in cancel order", e);
			}
		}
		return lResponse;
	}

	JsonSerializer<Amount> amountSerializer = new JsonSerializer<Amount>() {
		@Override
		public JsonElement serialize(Amount pAmount, Type typeOfSrc, JsonSerializationContext context) {
			JsonObject jsonAmount = new JsonObject();
			if (pAmount != null && pAmount.getValue() != null) {
				jsonAmount.addProperty(WorkflowConstants.VALUE, pAmount.getValue().toString());
				jsonAmount.addProperty(WorkflowConstants.CURRENCY, pAmount.getCurrency());
			} else {
				jsonAmount.addProperty(WorkflowConstants.VALUE, "0.0");
				jsonAmount.addProperty(WorkflowConstants.CURRENCY, LiteralConstants.INR);
			}

			return jsonAmount;
		}
	};

	@Override
	public Order getOrderOrNull(String pOrderNumber) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getOrderOrNull ");
		try {
			Order lDbOrder = getOrder(pOrderNumber);
			if (lDbOrder != null) {
				return lDbOrder;
			} else {
				return null;
			}
		} catch (Exception e) {
			if (LOGGER.isDebugEnabled())
				LOGGER.fatal("Exception in getOrderOrNull OrderServiceImpl : ", e);
			return null;
		}
	}

	@Override
	public JSONObject createServiceLog(ServiceLog pServiceLog) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in createServiceLog : " + pServiceLog);

		JSONObject lResponse = new JSONObject();
		boolean isLocalConnection = false;
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			String queryServiceLogCreation = "insert into service_log(contract_number,`shipment_number`,`invoice_number`,`order_item_id`,`consignee_arx_id`,`start_date`,`end_date`,`seller_entered_data`,`consignee_approved_data`,`submittedDate`,`approvedDate`,`logTotalValue`,`logTotalCurrency`,`makerId`,`checkerId`,`wfStage`,`wfStatus`,`logging_frequency_value`,`logging_frequency_unit`,`aggregate_cycle_id`,`consumable_unit_id`,`slot_id`,isNextCreated) value(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
			List serviceLogParams = new ArrayList<>();
			serviceLogParams.add(pServiceLog.getContract_number());
			serviceLogParams.add("-1");// pServiceLog.getShipment_number()
			serviceLogParams.add("-1");// pServiceLog.getInvoice_number()
			serviceLogParams.add(pServiceLog.getOrder_item_id());
			serviceLogParams.add(pServiceLog.getConsignee_arx_id());
			serviceLogParams.add(StringUtils.getDateAsString(pServiceLog.getStart_date()));
			serviceLogParams.add(StringUtils.getDateAsString(pServiceLog.getEnd_date()));
			serviceLogParams.add(pServiceLog.getSeller_entered_data().toString());
			serviceLogParams.add(pServiceLog.getConsignee_approved_data().toString());
			serviceLogParams.add(StringUtils.getDateAsString(pServiceLog.getSubmittedDate()));
			serviceLogParams.add(StringUtils.getDateAsString(pServiceLog.getApprovedDate()));
			serviceLogParams.add(pServiceLog.getLogTotalValue());
			serviceLogParams.add(pServiceLog.getLogTotalCurrency());
			serviceLogParams.add(pServiceLog.getMakerId());
			serviceLogParams.add(pServiceLog.getCheckerId());
			serviceLogParams.add(pServiceLog.getWfStage());
			serviceLogParams.add(pServiceLog.getWfStatus());
			serviceLogParams.add(pServiceLog.getLogging_frequency_value());
			serviceLogParams.add(pServiceLog.getLogging_frequency_unit());
			serviceLogParams.add(pServiceLog.getAggregate_cycle_id());
			if (StringUtils.isNotBlank(pServiceLog.getConsumable_unit_id()))
				serviceLogParams.add(pServiceLog.getConsumable_unit_id());
			else
				serviceLogParams.add("-1");// if log_level is aggregate
			if (StringUtils.isNotBlank(pServiceLog.getSlot_id()))
				serviceLogParams.add(pServiceLog.getSlot_id());
			else
				serviceLogParams.add("-1");// if log_level is aggregate
			serviceLogParams.add(pServiceLog.isNextCreated());

			int lLogId = lmDataAccessObject.executeUpdateWithAutoGeneratedKeys(queryServiceLogCreation,
					serviceLogParams);

			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Log Saved Successfully");
			lResponse.put(LiteralConstants.SERVICE_LOG_ID, lLogId);
		} catch (Exception exception) {
			LOGGER.fatal("Exception createServiceLog ", exception);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Log Saved Successfully");
				lResponse.put("ServiceLogId", "");
			} catch (Exception exc) {
				LOGGER.fatal("Exception While putting failure response in json  :: ", exc);
			}
		} finally {
			try {
				if (isLocalConnection && lConnection != null) {
					lConnection.close();
					lConnection = null;
					lmDataAccessObject.setConnection(lConnection);
				}
			} catch (Exception e) {
				LOGGER.fatal("Exception in createServiceLog : ", e);
			}
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving createServiceLog : lResponse : " + lResponse);

		return lResponse;
	}

	@Override
	public JSONObject updateServiceLogSellerData(List<ServiceLog> pService_log) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in update service log data in impl class with the input  ::: " + pService_log);
		}
		JSONObject lResponse = new JSONObject();
		TransactionManager lTransactionManager = null;
		Connection lConnection = null;
		try {
			LMDataAccessObject lAccessObject = new LMDataAccessObject();
			lTransactionManager = new TransactionManager();
			lTransactionManager.begin();
			lConnection = ServiceUtil.getInstance().getConnection();
			lAccessObject.setConnection(lConnection);
			for (ServiceLog lServiceLog : pService_log) {
				StringBuilder lUpdateQueryServiceLogSellerData = new StringBuilder();
				lUpdateQueryServiceLogSellerData.append("update service_log set ");
				lUpdateQueryServiceLogSellerData.append("submittedDate = ?, is_delivered = ?, seller_comments = ? ");
				lUpdateQueryServiceLogSellerData.append("where `service_log_id` = ?");
				List queryParams = new ArrayList<>();
				queryParams.add(StringUtils.getDateAsString(new Date()));
				queryParams.add(lServiceLog.getIs_delivered());
				queryParams.add(lServiceLog.getSeller_comments());// add seller_comments
				queryParams.add(lServiceLog.getService_log_id());
				int updated_row = lAccessObject.executeUpdate(lUpdateQueryServiceLogSellerData.toString(), queryParams);
				if (updated_row != 1) {
					throw new SystemException("921", "");
				}
			}
			lTransactionManager.commit();
			lConnection.close();
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Service Logs updated successfully");
		} catch (Exception exception) {
			LOGGER.fatal("Exception while update data in table :: ", exception);
			try {
				lTransactionManager.rollback();
				lConnection.close();
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Unable to update service Log");
			} catch (Exception exc) {
				LOGGER.debug("Exception while putting failuer exception in lResponse :: ", exc);
			}
		}
		return lResponse;
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	@Override
	public JSONObject updateServiceLogConsigneeData(List<ServiceLog> pServiceLogList) throws SystemException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in updateServiceLogConsigneeData : pServiceLogList : " + pServiceLogList.size());
		}
		JSONObject lResponse = new JSONObject();
		TransactionManager lTransactionManager = null;
		Connection lConnection = null;
		try {
			LMDataAccessObject lAccessObject = new LMDataAccessObject();
			lTransactionManager = new TransactionManager();
			lTransactionManager.begin();
			lConnection = ServiceUtil.getInstance().getConnection();
			lAccessObject.setConnection(lConnection);

			StringBuilder lUpdateQueryServiceLogConsigneeData = new StringBuilder();
			lUpdateQueryServiceLogConsigneeData.append("update service_log set ");
			lUpdateQueryServiceLogConsigneeData
					.append("consignee_approved_data = ?, consignee_comments = ?, approvedDate= ?, is_delivered = ?, ");
			lUpdateQueryServiceLogConsigneeData.append(
					"sla_required = ?, sla_clause_id = ?, sla_instance = ?, sla_amount = ?, crac_deduction_amount = ? ");
			lUpdateQueryServiceLogConsigneeData.append("where `service_log_id` = ?");
			List<List> lQueryParamsList = new ArrayList<List>();

			pServiceLogList.forEach(lServiceLog -> {
				List lQueryParams = new ArrayList<String>();
				lQueryParams.add(lServiceLog.getConsignee_approved_data().toString());// add consignee_approved_data
				lQueryParams.add(lServiceLog.getConsignee_comments());// add consignee_comments
				lServiceLog.setApprovedDate(new Date());// add approved date
				lQueryParams.add(StringUtils.getDateAsString(lServiceLog.getApprovedDate()));// add approvedDate
				lQueryParams.add(lServiceLog.getIs_delivered()); // add is_delivered
				if (StringUtils.isNotBlank(lServiceLog.getSla_required()))
					lQueryParams.add(lServiceLog.getSla_required()); // add sla_required
				else
					lQueryParams.add(LiteralConstants.BOOLEAN_FALSE); // add sla_required
				if (StringUtils.isNotBlank(lServiceLog.getSla_clause_id()))
					lQueryParams.add(lServiceLog.getSla_clause_id()); // add sla_clause_id
				else
					lQueryParams.add(""); // add sla_clause_id
				lQueryParams.add(lServiceLog.getSla_instance()); // add sla_instance
				if (lServiceLog.getSla_amount() != null)
					lQueryParams.add(lServiceLog.getSla_amount()); // add sla_amount
				else
					lQueryParams.add("0.00"); // add sla_amount
				if (lServiceLog.getCrac_deduction_amount() != null)
					lQueryParams.add(lServiceLog.getCrac_deduction_amount()); // add crac_deduction_amount
				else
					lQueryParams.add("0.00"); // add crac_deduction_amount
				lQueryParams.add(lServiceLog.getService_log_id());// add where condition parameter

				lQueryParamsList.add(lQueryParams);
			});

			int[] lRowCounts = lAccessObject.batchExecution(lUpdateQueryServiceLogConsigneeData.toString(),
					lQueryParamsList);
			for (int i = 0; i < lRowCounts.length; i++)
				if (lRowCounts[i] != 1)
					throw new SystemException("922", "");

			lTransactionManager.commit();
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Consignee data updated successfully");
		} catch (Exception exception) {
			lTransactionManager.rollback();
			LOGGER.fatal("Exception in updateServiceLogConsigneeData : ", exception);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Fail to update Consignee comments");
			} catch (Exception exc) {
				LOGGER.debug("Exception in updateServiceLogConsigneeData :: ", exc);
			}
		} finally {
			lTransactionManager.rollback();
		}
		return lResponse;
	}

	@Override
	public JSONObject createAggregateCycle(ServiceAggregateCycle pServiceAggregateCycle) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in createAggregateCycle : " + pServiceAggregateCycle);

		if ((pServiceAggregateCycle == null) || pServiceAggregateCycle.getContract_number() == null
				|| pServiceAggregateCycle.getOrder_item_id() == null
				|| pServiceAggregateCycle.getConsignee_arx_id() == null
				|| pServiceAggregateCycle.getConsignee_post_id() == null
				|| pServiceAggregateCycle.getAggregate_cycle_number() == 0
				|| pServiceAggregateCycle.getAggregate_frequency_value() == 0
				|| pServiceAggregateCycle.getAggregate_frequency_unit() == null
				|| pServiceAggregateCycle.getBilling_cycle_id() == 0
				|| pServiceAggregateCycle.getAggregate_cycle_start_date() == null
				|| pServiceAggregateCycle.getAggregate_cycle_end_date() == null
				|| pServiceAggregateCycle.getWfStatus() == null) {
			JSONObject exceptionJsonObject = new JSONObject();
			LOGGER.fatal("Invalid input some of the parameter is null that is why this failure occured ");
			try {
				exceptionJsonObject.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				exceptionJsonObject.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT);
			} catch (JSONException exception) {
				LOGGER.fatal("Exception while parsing the failure response in to json object ");
			}
		}

		JSONObject lResponse = new JSONObject();
		boolean isLocalConnection = false;
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			String queryCreateAggregateCycle = "insert into service_aggregate_cycle(contract_number,order_item_id,consignee_arx_id,consignee_post_id,aggregate_cycle_number,aggregate_frequency_value,aggregate_frequency_unit,billing_cycle_id,aggregate_cycle_start_date,aggregate_cycle_end_date,wfStatus,isNextCreated) values(?,?,?,?,?,?,?,?,?,?,?,?)";
			List queryParams = new ArrayList<>();
			queryParams.add(pServiceAggregateCycle.getContract_number());
			queryParams.add(pServiceAggregateCycle.getOrder_item_id());
			queryParams.add(pServiceAggregateCycle.getConsignee_arx_id());
			queryParams.add(pServiceAggregateCycle.getConsignee_post_id());
			queryParams.add(pServiceAggregateCycle.getAggregate_cycle_number());
			queryParams.add(pServiceAggregateCycle.getAggregate_frequency_value());
			queryParams.add(pServiceAggregateCycle.getAggregate_frequency_unit());
			queryParams.add(pServiceAggregateCycle.getBilling_cycle_id());
			queryParams.add(StringUtils.getDateAsString(pServiceAggregateCycle.getAggregate_cycle_start_date()));
			queryParams.add(StringUtils.getDateAsString(pServiceAggregateCycle.getAggregate_cycle_end_date()));
			queryParams.add(pServiceAggregateCycle.getWfStatus());
			queryParams.add(pServiceAggregateCycle.isNextCreated());

			if (lmDataAccessObject.getConnection() == null) {
				lConnection = ServiceUtil.getInstance().getConnection();
				isLocalConnection = true;
			} else {
				lConnection = lmDataAccessObject.getConnection();
			}

			int lAggregateCycleId = lmDataAccessObject.executeUpdateWithAutoGeneratedKeys(queryCreateAggregateCycle,
					queryParams);

			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.AGGREGATE_CYCLE_ID, lAggregateCycleId);
		} catch (Exception exception) {
			LOGGER.fatal("Exception createAggregateCycle " + exception);
		} finally {
			try {
				if (isLocalConnection && lConnection != null) {
					lConnection.close();
					lConnection = null;
					lmDataAccessObject.setConnection(lConnection);
				}
			} catch (Exception e) {
				LOGGER.fatal("Exception in createAggregateCycle : ", e);
			}
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving createAggregateCycle : lResponse : " + lResponse);

		return lResponse;
	}

	@Override
	public JSONObject updateAggregateCycleSellerData(ServiceAggregateCycle pServiceAggregateCycle) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in updateAggregateCycleSellerData method with input :: " + pServiceAggregateCycle);
		}
		JSONObject lResponse = new JSONObject();
		try {
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String queryUpdateAggregateCycle = "update service_aggregate_cycle set `seller_comments` = ? where aggregate_cycle_id = ? and is_active = 'Y' ";
			List queryParams = new ArrayList<>();
			queryParams.add(pServiceAggregateCycle.getSeller_comments());
			queryParams.add(pServiceAggregateCycle.getAggregate_cycle_id());
			int numberofrowinserted = accessObject.executeUpdate(queryUpdateAggregateCycle, queryParams);
			lResponse.put("aggregationCycleId", pServiceAggregateCycle.getAggregate_cycle_id());
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Aggregation cycle updated successfully");
		} catch (Exception exception) {
			LOGGER.fatal("Exception while Update seller entered data in  Aggregate Cycle :: " + exception);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			} catch (JSONException jsonException) {
				LOGGER.fatal(jsonException);
			}
		}
		return lResponse;
	}

	@Override
	public JSONObject updateAggregateCycleConsigneeData(ServiceAggregateCycle pServiceAggregateCycle) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug(
					"Entering in updateAggregateCycleConsigneeData method with input :: " + pServiceAggregateCycle);
		}
		JSONObject lResponse = new JSONObject();
		try {
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String queryUpdateAggregateCycle = "update service_aggregate_cycle set `consignee_comments` = ?, crac_deduction_amount = ? where aggregate_cycle_id = ? and is_active = 'Y'";
			List queryParams = new ArrayList<>();
			queryParams.add(pServiceAggregateCycle.getConsignee_comments());
			queryParams.add(pServiceAggregateCycle.getCrac_deduction_amount());
			queryParams.add(pServiceAggregateCycle.getAggregate_cycle_id());
			int numberofrowinserted = accessObject.executeUpdate(queryUpdateAggregateCycle, queryParams);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Aggregation cycle updated Successfully");
		} catch (Exception exception) {
			LOGGER.fatal("Exception while Updating Consignee Data in Aggregate Cycle :: " + exception);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			} catch (JSONException jsonException) {
				LOGGER.fatal(jsonException);
			}
		}
		return lResponse;
	}

	public JSONObject putDataInConsumableMaster(JSONObject pConsumableData) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in putDataInConsumableMaster in orderServiceImpl class  ::  " + pConsumableData);

		JSONObject lResponse = new JSONObject();

		String service_id = "";
		String service_name = "";
		String consumable_unit_fields = "";
		String is_enabled = "";
		try {
			if (pConsumableData.has("service_id")) {
				service_id = pConsumableData.getString("service_id");
			}
			if (pConsumableData.has("service_name")) {
				service_name = pConsumableData.getString("service_name");
			}
			if (pConsumableData.has(LiteralConstants.CONSUMABLE_UNIT_FIELDS)) {
				consumable_unit_fields = pConsumableData.getString(LiteralConstants.CONSUMABLE_UNIT_FIELDS);
			}
			if (pConsumableData.has("is_enabled")) {
				is_enabled = pConsumableData.getString("is_enabled");
			}
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String queryToInsertInConsumableMaster = "insert into consumable_unit_master(service_id,service_name,"
					+ "consumable_unit_fields) values(?,?,?)";
			List<String> queryParams = new ArrayList<>();
			queryParams.add(service_id);
			queryParams.add(service_name);
			queryParams.add(consumable_unit_fields);
			lResponse.put("serviceId", service_id);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "COnsumable identity saved successfully");
			int numberofrowinsert = accessObject.executeUpdate(queryToInsertInConsumableMaster, queryParams);
			if (numberofrowinsert == 0) {
				new SystemException("100", "SQL Exception");
			}
		} catch (Exception exception) {
			try {
				lResponse.put("serviceId", service_id);
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "COnsumable identity saved successfully");
			} catch (Exception e) {
				LOGGER.fatal("Exception in putDataInConsumableMaster json exception while writing response  ::  " + e);
			}

			LOGGER.fatal("Exception in putDataInConsumableMaster ::  " + exception);
		}
		return lResponse;
	}

	@Override
	public JSONArray getBillingCycles(String pOrderItemId, String pConsigneeArxId) throws SystemException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getBillingCycles : pOrderItemId : " + pOrderItemId + ", pConsigneeArxId : "
					+ pConsigneeArxId);

		JSONArray jsonArray = new JSONArray();
		JSONObject exceptionJsonObject = new JSONObject();
		if (!StringUtils.isNotBlank(pOrderItemId) || !StringUtils.isNotBlank(pConsigneeArxId)) {
			LOGGER.fatal(LiteralConstants.INVALID_ORDERITEM_ID_OR_CONSIGNEE_ID);
			try {
				LOGGER.fatal(LiteralConstants.INVALID_ORDERITEM_ID_OR_CONSIGNEE_ID);
				exceptionJsonObject.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				exceptionJsonObject.put(WorkflowConstants.RESPONSE_MESSAGE,
						LiteralConstants.INVALID_ORDERITEM_ID_OR_CONSIGNEE_ID);
				jsonArray.put(exceptionJsonObject);
				return jsonArray;
			} catch (JSONException exception) {
				LOGGER.fatal("Exception while parsing failure response into json Object");
			}
		}
		ServiceBillingCycle serviceBillingCycle = null;
		Connection lConnection = null;
		PreparedStatement lPreparedStatement = null;
		ResultSet lResultSet, lBuyerResultSet;
		lResultSet = lBuyerResultSet = null;
		String lDaysRequired = ConfigReader.getProperty("serviceInvoiceGeneratedDueDays");
		String lBuyerData = "select buyer_ministry from buyer where contract_number = ?";
		String lBuyerMinistry = null;
		try {
			String billingCycleQuery = "select * from service_billing_cycle where order_item_id = ? and consignee_arx_id = ? and is_active = 'Y' order by 1 desc";// QueryHelper.getQueryByName("get_billingcycle");
			lConnection = ServiceUtil.getInstance().getConnection();
			lPreparedStatement = lConnection.prepareStatement(billingCycleQuery);
			lPreparedStatement.setString(1, pOrderItemId);
			lPreparedStatement.setString(2, pConsigneeArxId);
			lResultSet = lPreparedStatement.executeQuery();
			if (lResultSet == null) {
				LOGGER.fatal(LiteralConstants.DATA_NOT_FOUND);
				try {
					LOGGER.fatal(LiteralConstants.DATA_NOT_FOUND);
					exceptionJsonObject.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					exceptionJsonObject.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.DATA_NOT_FOUND);
					jsonArray.put(exceptionJsonObject);
					return jsonArray;
				} catch (JSONException exception) {
					LOGGER.fatal("Exception while parsing failure response into json Object");
				}
			}
			LocalDate lInvoiceEncryptionCutOffDate = StringUtils
					.getDateFromString(ConfigReader.getProperty("INVOICE_ENCRYPTION_CUTOFF")).toInstant()
					.atZone(ZoneId.systemDefault()).toLocalDate();
			while (lResultSet.next()) {
				if (lBuyerResultSet == null) {
					lPreparedStatement = lConnection.prepareStatement(lBuyerData);
					lPreparedStatement.setString(1, lResultSet.getString(LiteralConstants.CONTRACT_NUMBER));
					lBuyerResultSet = lPreparedStatement.executeQuery();
					if (lBuyerResultSet != null) {
						lBuyerResultSet.next();
						lBuyerMinistry = lBuyerResultSet.getString(LiteralConstants.BUYER_MINISTRY);
					}
				}
				serviceBillingCycle = new ServiceBillingCycle();
				int lNoOfRecords = -1;
				int lTotalNoOfRecords = -1;
				String lAggregateCountQuery = QueryHelper
						.getQueryByName("select_aggregate_cycle_count_by_billing_cycle");
				List<String> lAggregateInputParamas = new ArrayList<>();
				lAggregateInputParamas.add(String.valueOf(lResultSet.getInt(WorkflowConstants.BILLING_CYCLE_ID)));
				lAggregateInputParamas.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_DRAFT);
				lAggregateInputParamas.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_WAITING_FOR_LOGSHEET_UPLOAD);
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lAggregateDataList = lmDataAccessObject.fetchValues(lAggregateCountQuery,
						lAggregateInputParamas);
				if (StringUtils.isNotEmpty(lAggregateDataList) && lAggregateDataList.get(0) != null) {
					lNoOfRecords = Integer.valueOf(lAggregateDataList.get(0).get(WorkflowConstants.TOTAL_NO_OF_RECORDS).toString());
				}
				if (lNoOfRecords > 0) {
					serviceBillingCycle.setInvoiceGenerate(false);
				} else {
					String lCountQuery = QueryHelper
							.getQueryByName("select_aggregate_cycle_count_by_billing_cycle_number");
					List<String> lInputParamas = new ArrayList<>();
					lInputParamas.add(String.valueOf(lResultSet.getInt(WorkflowConstants.BILLING_CYCLE_ID)));
					lInputParamas.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_CONSIGNEE_APPROVED);
					List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lCountQuery,
							lInputParamas);
					if (StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null) {
						lTotalNoOfRecords = Integer.valueOf(lDataList.get(0).get(WorkflowConstants.TOTAL_NO_OF_RECORDS).toString());
					}
					if (lTotalNoOfRecords > 0) {
						Calendar cal = Calendar.getInstance();
						cal.setTime(lResultSet.getTimestamp(WorkflowConstants.BILLING_CYCLE_END_DATE));
						cal.add(Calendar.DATE, Integer.valueOf(lDaysRequired));
						Long lExpectedDateForInvoice = cal.getTimeInMillis();
						Long currentDateTime = new Date().getTime();
						if (currentDateTime > lExpectedDateForInvoice)
							serviceBillingCycle.setInvoiceGenerate(true);
						else
							serviceBillingCycle.setInvoiceGenerate(false);
					} else {
						serviceBillingCycle.setInvoiceGenerate(true);
					}
				}
				serviceBillingCycle.setBuyerMinistry(lBuyerMinistry);
				serviceBillingCycle.setBilling_cycle_id(lResultSet.getInt(WorkflowConstants.BILLING_CYCLE_ID));
				serviceBillingCycle.setBilling_cycle_number(lResultSet.getInt(LiteralConstants.BILLING_CYCLE_NUMBER));
				serviceBillingCycle.setBilling_cycle_start_date(lResultSet.getTimestamp(LiteralConstants.BILLING_CYCLE_START_DATE));
				serviceBillingCycle.setBilling_cycle_end_date(lResultSet.getTimestamp(WorkflowConstants.BILLING_CYCLE_END_DATE));
				serviceBillingCycle.setBilling_frequency_value(lResultSet.getInt(LiteralConstants.BILLING_FREQUENCY_VALUE));
				serviceBillingCycle.setBilling_frequency_unit(lResultSet.getString(LiteralConstants.BILLING_FREQUENCY_UNIT));
				serviceBillingCycle.setBilling_status(lResultSet.getString("billing_status"));
				serviceBillingCycle.setBilling_cycle_seller_data(lResultSet.getString("billing_cycle_seller_data"));
				if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.WF_STAGE)) && (lResultSet.getString(LiteralConstants.WF_STAGE)
						.equalsIgnoreCase(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_INVOICE_GENERATED)
						|| lResultSet.getString(LiteralConstants.WF_STAGE)
								.equalsIgnoreCase(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_CRAC_GENERATED)
						|| lResultSet.getString(LiteralConstants.WF_STAGE)
								.equalsIgnoreCase(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_INVOICE_PAID))) {
					serviceBillingCycle.setCrac_deduction_amount(new Amount());
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.CRAC_DEDUCTION_AMOUNT_VALUE))) {
						serviceBillingCycle.getCrac_deduction_amount()
								.setValue(new BigDecimal(lResultSet.getString(LiteralConstants.CRAC_DEDUCTION_AMOUNT_VALUE)));
					} else {
						serviceBillingCycle.getCrac_deduction_amount()
								.setValue(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.CRAC_DEDUCTION_AMOUNT_CURRENCY))) {
						serviceBillingCycle.getCrac_deduction_amount()
								.setCurrency(lResultSet.getString(LiteralConstants.CRAC_DEDUCTION_AMOUNT_CURRENCY));
					} else {
						serviceBillingCycle.getCrac_deduction_amount().setCurrency(LiteralConstants.INR);
					}
					serviceBillingCycle.setSla_deduction_amount(new Amount());
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.SLA_DEDUCTION_AMOUNT_VALUE))) {
						serviceBillingCycle.getSla_deduction_amount()
								.setValue(new BigDecimal(lResultSet.getString(LiteralConstants.SLA_DEDUCTION_AMOUNT_VALUE)));
					} else {
						serviceBillingCycle.getSla_deduction_amount()
								.setValue(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					if (StringUtils.isNotBlank(lResultSet.getString(LiteralConstants.SLA_DEDUCTION_AMOUNT_CURRENCY))) {
						serviceBillingCycle.getSla_deduction_amount()
								.setCurrency(lResultSet.getString(LiteralConstants.SLA_DEDUCTION_AMOUNT_CURRENCY));
					} else {
						serviceBillingCycle.getSla_deduction_amount().setCurrency(LiteralConstants.INR);
					}
					String lProRataAdditionalDetailsStr = lResultSet.getString(LiteralConstants.ADDITIONAL_DETAILS);
					if (StringUtils.isNotBlank(lProRataAdditionalDetailsStr)) {
						JSONObject additionalDetails = new JSONObject(lProRataAdditionalDetailsStr);
						String isEsignDone = additionalDetails.optString(LiteralConstants.IS_ESIGN_DONE);
						if (isEsignDone != null) {
							serviceBillingCycle.setDisplayEsignDocuments(isEsignDone.equalsIgnoreCase("N"));
						} else {
							serviceBillingCycle.setDisplayEsignDocuments(Boolean.FALSE);
						}
					} else {
						serviceBillingCycle.setDisplayEsignDocuments(Boolean.FALSE);
					}
					if (StringUtils.isNotBlank(lProRataAdditionalDetailsStr)) {
						JSONObject lAdditionalDetails = new JSONObject(lProRataAdditionalDetailsStr);
						serviceBillingCycle
								.setPro_rata(new ProRata(new BigDecimal(lResultSet.getString(LiteralConstants.PRO_RATA_AMOUNT_VALUE)),
										new BigDecimal(lResultSet.getString(LiteralConstants.PRO_RATA_AMOUNT_VALUE)),
										new BigDecimal(lResultSet.getString(LiteralConstants.PRO_RATA_GST_VALUE)),
										new BigDecimal(lResultSet.getString(LiteralConstants.PRO_RATA_CESS_VALUE)),
										new BigDecimal(lResultSet.getString(LiteralConstants.PRO_RATA_CGST_VALUE)),
										new BigDecimal(lResultSet.getString(LiteralConstants.PRO_RATA_SGST_VALUE)),
										new BigDecimal(WorkflowConstants.GEM_ZERO),
										new BigDecimal(lResultSet.getString(LiteralConstants.PRO_RATA_IGST_VALUE)),
										lResultSet.getString(LiteralConstants.PRO_RATA_AMOUNT_CURRENCY),
										new BigDecimal(lAdditionalDetails.getString(WorkflowConstants.TAXABLE_AMOUNT) != null
												? lAdditionalDetails.getString(WorkflowConstants.TAXABLE_AMOUNT)
												: ""),
										new BigDecimal(lAdditionalDetails.getString(LiteralConstants.TAXABLE_RATE) != null
												? lAdditionalDetails.getString(LiteralConstants.TAXABLE_RATE)
												: ""),
										new BigDecimal(lAdditionalDetails.getString(WorkflowConstants.CESS_RATE) != null
												? lAdditionalDetails.getString(WorkflowConstants.CESS_RATE)
												: ""),
										new BigDecimal(lAdditionalDetails.getString(WorkflowConstants.CESS_PER_QUANTUM) != null
												? lAdditionalDetails.getString(WorkflowConstants.CESS_PER_QUANTUM)
												: ""),
										new BigDecimal(lAdditionalDetails.getString(WorkflowConstants.ROUNDING_OFF) != null
												? lAdditionalDetails.getString(WorkflowConstants.ROUNDING_OFF)
												: ""),
										lAdditionalDetails.optString(WorkflowConstants.SAC_CODE, ""),
										new BigDecimal(lAdditionalDetails.optString(WorkflowConstants.CESS_AMOUNT, "0.00"))));
					} else {
						serviceBillingCycle
								.setPro_rata(new ProRata(new BigDecimal(lResultSet.getString(LiteralConstants.PRO_RATA_AMOUNT_VALUE)),
										new BigDecimal(lResultSet.getString(LiteralConstants.PRO_RATA_AMOUNT_VALUE)),
										new BigDecimal(lResultSet.getString(LiteralConstants.PRO_RATA_GST_VALUE)),
										new BigDecimal(lResultSet.getString(LiteralConstants.PRO_RATA_CESS_VALUE)),
										new BigDecimal(lResultSet.getString(LiteralConstants.PRO_RATA_CGST_VALUE)),
										new BigDecimal(lResultSet.getString(LiteralConstants.PRO_RATA_SGST_VALUE)),
										new BigDecimal(WorkflowConstants.GEM_ZERO),
										new BigDecimal(lResultSet.getString(LiteralConstants.PRO_RATA_IGST_VALUE)),
										lResultSet.getString(LiteralConstants.PRO_RATA_AMOUNT_CURRENCY)));
					}
				}
				serviceBillingCycle.setWfStage(lResultSet.getString(LiteralConstants.WF_STAGE));
				serviceBillingCycle.setWfStatus(lResultSet.getString("wf_status"));
				serviceBillingCycle.setStageCaption(lResultSet.getString("stage_caption"));
				serviceBillingCycle.setStatusCaption(lResultSet.getString("status_caption"));
				serviceBillingCycle.setInvoice_date(lResultSet.getTimestamp(LiteralConstants.INVOICE_DATE));
				if (serviceBillingCycle.getInvoice_date() != null && serviceBillingCycle.getInvoice_date().toInstant()
						.atZone(ZoneId.systemDefault()).toLocalDate().compareTo(lInvoiceEncryptionCutOffDate) >= 0) {
					serviceBillingCycle.setDisplayEncryptedBillingCycleId(Boolean.TRUE);
					serviceBillingCycle.setEncryptedBillingCycleId(EncryptionUtility.doBase64Encode(
							AESUtility.doEncrypt(String.valueOf(serviceBillingCycle.getBilling_cycle_id()),
									ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY))));
				} else {
					serviceBillingCycle.setDisplayEncryptedBillingCycleId(Boolean.FALSE);
				}
				jsonArray.put(StringUtils.convertEntityToJson(serviceBillingCycle, ServiceBillingCycle.class));
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getBillingCycles : ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		} finally {
			try {
				if (lResultSet != null) {
					lResultSet.close();
				}
				if (lPreparedStatement != null) {
					lPreparedStatement.close();
				}
				if (lConnection != null) {
					lConnection.close();
				}
			} catch (Exception e) {
				LOGGER.fatal("Exception in getBillingCycles : finally : ", e);
			}
		}
		return jsonArray;
	}

	@Override
	public JSONArray getAggregateCycles(String pBillingCycleId, String pConsumer) throws SystemException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getAggregateCycles : pBillingCycleId : " + pBillingCycleId);

		JSONArray jsonArray = new JSONArray();
		JSONObject exceptionJsonObject = new JSONObject();
		if (pBillingCycleId == null || pBillingCycleId.equals("")) {
			try {
				LOGGER.fatal("Invalid input billing cycle id is null aur empty ");
				exceptionJsonObject.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				exceptionJsonObject.put(WorkflowConstants.RESPONSE_MESSAGE,
						"Invalid input billing cycle id is null aur empty");
				jsonArray.put(exceptionJsonObject);
				return jsonArray;
			} catch (JSONException exception) {
				LOGGER.fatal("Billing cycle is null aur empty ");
			}
		}
		ServiceAggregateCycle serviceAggregateCycle = null;
		Connection lConnection = null;
		PreparedStatement lPreparedStatement = null;
		ResultSet lResultSet = null;
		try {
			String billingCycleQueryForSeller = "select * from service_aggregate_cycle where billing_cycle_id = ? and is_active = 'Y' order by 1 desc";// QueryHelper.getQueryByName("get_aggregatecycle");
			// String billingCycleQueryForConsignee = "select * from service_aggregate_cycle
			// where billing_cycle_id = ? and wfStatus != ? order by 1 desc";//
			// QueryHelper.getQueryByName("get_aggregatecycle");
			String billingCycleQueryForConsignee = "select * from service_aggregate_cycle where billing_cycle_id = ? and is_active = 'Y' order by 1 desc";
			lConnection = ServiceUtil.getInstance().getConnection();
			if (pConsumer.equalsIgnoreCase(WorkflowConstants.SELLER_LOWERCASE)) {
				lPreparedStatement = lConnection.prepareStatement(billingCycleQueryForSeller);
				lPreparedStatement.setString(1, pBillingCycleId);
			} else if (pConsumer.equalsIgnoreCase(WorkflowConstants.CONSIGNEE)) {
				lPreparedStatement = lConnection.prepareStatement(billingCycleQueryForConsignee);
				lPreparedStatement.setString(1, pBillingCycleId);
				// lPreparedStatement.setString(2,
				// WorkflowConstants.AGGRIGATE_CYCLE_STATUS_DRAFT);
			}

			lResultSet = lPreparedStatement.executeQuery();
			if (lResultSet == null) {
				try {
					LOGGER.fatal("Data not found for this billing cycle id  ");
					exceptionJsonObject.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					exceptionJsonObject.put(WorkflowConstants.RESPONSE_MESSAGE,
							"Data not found for this billing cycle id ");
					jsonArray.put(exceptionJsonObject);
					return jsonArray;
				} catch (JSONException exception) {
					LOGGER.fatal("Billing cycle is null aur empty ");
				}
			}
			while (lResultSet.next()) {
				serviceAggregateCycle = new ServiceAggregateCycle();
				serviceAggregateCycle.setAggregate_cycle_id(lResultSet.getInt(WorkflowConstants.AGGREGATE_CYCLE_ID));
				serviceAggregateCycle.setContract_number(lResultSet.getString(LiteralConstants.CONTRACT_NUMBER));
				serviceAggregateCycle.setOrder_item_id(lResultSet.getString(WorkflowConstants.ORDER_ITEM_ID));
				serviceAggregateCycle.setConsignee_arx_id(lResultSet.getString(LiteralConstants.CONSIGNEE_ARX_ID));
				// serviceAggregateCycle.setConsignee_post_id(lResultSet.getString(WorkflowConstants.CONSIGNEE_POST_ID));
				serviceAggregateCycle.setAggregate_cycle_number(lResultSet.getInt("aggregate_cycle_number"));
				serviceAggregateCycle.setAggregate_frequency_value(lResultSet.getInt(LiteralConstants.AGGREGATE_FREQUENCY_VALUE));
				serviceAggregateCycle.setAggregate_frequency_unit(lResultSet.getString(LiteralConstants.AGGREGATE_FREQUENCY_UNIT));
				serviceAggregateCycle.setBilling_cycle_id(lResultSet.getInt(WorkflowConstants.BILLING_CYCLE_ID));
				serviceAggregateCycle
						.setAggregate_cycle_start_date(lResultSet.getTimestamp("aggregate_cycle_start_date"));
				serviceAggregateCycle.setAggregate_cycle_end_date(lResultSet.getTimestamp("aggregate_cycle_end_date"));
				serviceAggregateCycle
						.setAggregate_cycle_seller_data(lResultSet.getString("aggregate_cycle_seller_data"));
				serviceAggregateCycle
						.setAggregate_cycle_approved_data(lResultSet.getString("aggregate_cycle_approved_data"));
				serviceAggregateCycle.setWfStatus(lResultSet.getString(LiteralConstants.WFSTATUS));
				serviceAggregateCycle.setSeller_comments(lResultSet.getString("seller_comments"));
				serviceAggregateCycle.setConsignee_comments(lResultSet.getString("consignee_comments"));
				serviceAggregateCycle.setCrac_deduction_amount(lResultSet.getBigDecimal(LiteralConstants.CRAC_DEDUCTION_AMOUNT) != null
						? lResultSet.getBigDecimal(LiteralConstants.CRAC_DEDUCTION_AMOUNT)
						: new BigDecimal(WorkflowConstants.GEM_ZERO));
				serviceAggregateCycle.setServiceLogsheetPath(lResultSet.getString("service_logsheet_path"));
				serviceAggregateCycle.setServiceLogsheetName(lResultSet.getString("service_logsheet_name"));
				serviceAggregateCycle.setEncryptedAggregateCycleId((EncryptionUtility.doBase64Encode(
						AESUtility.doEncrypt(String.valueOf(serviceAggregateCycle.getAggregate_cycle_id()),
								ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY)))));
				IServicesService lIServicesService = new ServicesServiceImpl();
				BigDecimal lCracCapping = lIServicesService.getCracCappingAmount(
						serviceAggregateCycle.getContract_number(), serviceAggregateCycle.getConsignee_arx_id(),
						serviceAggregateCycle.getOrder_item_id());
				serviceAggregateCycle.setCrac_capping(lCracCapping);
				JSONObject lDeductionAmountJson = lIServicesService.getDeductionAmount(
						serviceAggregateCycle.getContract_number(), serviceAggregateCycle.getConsignee_arx_id(),
						serviceAggregateCycle.getOrder_item_id());
				serviceAggregateCycle.setCrac_deduction_total_amount(
						new BigDecimal(lDeductionAmountJson.getString(LiteralConstants.CRAC_DEDUCTION_TOTAL_AMOUNT)));
				jsonArray.put(StringUtils.convertEntityToJson(serviceAggregateCycle, ServiceAggregateCycle.class));
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getAggregateCycles : ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		} finally {
			try {
				if (lResultSet != null) {
					lResultSet.close();
				}
				if (lPreparedStatement != null) {
					lPreparedStatement.close();
				}
				if (lConnection != null) {
					lConnection.close();
				}
			} catch (Exception e) {
				LOGGER.fatal("Exception in getAggregateCycles : finally : ", e);
			}
		}
		return jsonArray;
	}

	private JSONObject validateLogCycleDetails(String pLogCycleDetails) throws JSONException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in validateLogCycleDetails : pLogCycleDetails : " + pLogCycleDetails);

		JSONObject lResponse = new JSONObject();
		try {
			if (StringUtils.isEmpty(pLogCycleDetails)) {
				LOGGER.fatal("Log cycle details is empty");
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Log cycle details is empty");
			}
			JSONObject lLogCycleJson = new JSONObject(pLogCycleDetails);
			if (!lLogCycleJson.has(WorkflowConstants.AGGREGATE_CYCLE_ID)) {
				LOGGER.fatal("aggregate_cycle_id does not exist");
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "aggregate_cycle_id does not exist");
			} else if (lLogCycleJson.has(WorkflowConstants.AGGREGATE_CYCLE_ID)
					&& StringUtils.isEmpty(lLogCycleJson.getString((WorkflowConstants.AGGREGATE_CYCLE_ID)))) {
				LOGGER.fatal("aggregate_cycle_id is empty");
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "aggregate_cycle_id is empty");
			} /*
				 * else if (!lLogCycleJson.has(LiteralConstants.START)) { logger.fatal("start does not exist");
				 * lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				 * lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "start does not exist"); }
				 * else if (lLogCycleJson.has(LiteralConstants.START) &&
				 * StringUtils.isEmpty(lLogCycleJson.getString((LiteralConstants.START)))) {
				 * logger.fatal("start is empty");
				 * lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				 * lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "start is emplty"); } else
				 * if (!lLogCycleJson.has(LiteralConstants.NO_OF_RECORDS)) {
				 * logger.fatal("noOfRecords does not exist");
				 * lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				 * lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
				 * "noOfRecords does not exist"); } else if (lLogCycleJson.has(LiteralConstants.NO_OF_RECORDS) &&
				 * StringUtils.isEmpty(lLogCycleJson.getString((LiteralConstants.NO_OF_RECORDS)))) {
				 * logger.fatal("noOfRecords is empty");
				 * lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				 * lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "noOfRecords is empty"); }
				 */ else {
				LOGGER.fatal("All validation successfullly passed");
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "All validation successfully passed");
			}
		} catch (JSONException exception) {
			LOGGER.fatal("Exception in validateLogCycleDetails : ", exception);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Exception in validateLogCycleDetails");
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving validateLogCycleDetails : lResponse : " + lResponse);

		return lResponse;
	}

	@Override
	public JSONObject getLogCycles(String pLogCycleDetails) throws SystemException, JSONException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getLogCycles : pLogCycleDetails : " + pLogCycleDetails);

		JSONObject lResponse = new JSONObject();
		JSONObject lValidateLogCycleDetails = validateLogCycleDetails(pLogCycleDetails);
		if (JSONUtility.isSuccessResponse(lValidateLogCycleDetails)) {
			ServiceLog serviceLog = null;
			Connection lConnection = null;
			PreparedStatement lPreparedStatement = null;
			ResultSet lResultSet = null;
			JSONArray lJsonArray = new JSONArray();
			JSONObject exceptionJsonObject = new JSONObject();
			try {
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				JSONObject lLogCycleJSON = new JSONObject(pLogCycleDetails);
				String lAggregateCycleId = lLogCycleJSON.getString(WorkflowConstants.AGGREGATE_CYCLE_ID);
				String lStartNumber = "0";// lLogCycleJSON.getString(LiteralConstants.START);
				String lNoOfRecords = "1000000";// lLogCycleJSON.getString(LiteralConstants.NO_OF_RECORDS);
				StringBuilder lLogCycleQuery = new StringBuilder(
						"select * from service_log where aggregate_cycle_id = ");// QueryHelper.getQueryByName("get_logcycle");
				lLogCycleQuery.append(lAggregateCycleId);// add aggregate_cycle_id value
				int lTotalNoOfRecords = lmDataAccessObject.getNoOfRecords(lLogCycleQuery.toString());// get count
				lLogCycleQuery.append(QueryHelper.getOrderByClause(LiteralConstants.SERVICE_LOG_ID, true));// add order by clause
				lLogCycleQuery.append(QueryHelper.getLimitClause(lStartNumber, lNoOfRecords));// add limit clause
				lConnection = ServiceUtil.getInstance().getConnection();
				LOGGER.debug("lLogCycleQuery : " + lLogCycleQuery.toString());
				lPreparedStatement = lConnection.prepareStatement(lLogCycleQuery.toString());
				lResultSet = lPreparedStatement.executeQuery();
				if (lResultSet == null || lTotalNoOfRecords == 0) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
							"No record found for the provided aggregate cycle id");
					return lResponse;
				}
				String lContractNumber = null, lOrderItemId = null, lConsigneeArxId = null,
						lLoggingFrequencyUnit = null;
				Integer lLoggingFrequencyValue = null;
				while (lResultSet.next()) {
					serviceLog = new ServiceLog();
					serviceLog.setService_log_id(lResultSet.getInt(LiteralConstants.SERVICE_LOG_ID));
					serviceLog.setStart_date(lResultSet.getTimestamp(LiteralConstants.START_DATE));
					serviceLog.setEnd_date(lResultSet.getTimestamp(LiteralConstants.END_DATE));
					if (lResultSet.getString(LiteralConstants.SELLER_ENTERED_DATA) != null
							&& !lResultSet.getString(LiteralConstants.SELLER_ENTERED_DATA).equals(""))
						serviceLog.setSeller_entered_data(
								new JsonParser().parse(lResultSet.getString(LiteralConstants.SELLER_ENTERED_DATA)));
					if (lResultSet.getString(LiteralConstants.CONSIGNEE_APPROVED_DATA) != null
							&& !lResultSet.getString(LiteralConstants.CONSIGNEE_APPROVED_DATA).equals(""))
						serviceLog.setConsignee_approved_data(
								new JsonParser().parse(lResultSet.getString(LiteralConstants.CONSIGNEE_APPROVED_DATA)));
					serviceLog.setSubmittedDate(lResultSet.getTimestamp("submittedDate"));
					serviceLog.setApprovedDate(lResultSet.getTimestamp("approvedDate"));
					serviceLog.setLogTotalValue(lResultSet.getString("logTotalValue"));
					serviceLog.setLogTotalCurrency(lResultSet.getString("logTotalCurrency"));
					serviceLog.setLogging_frequency_value(lResultSet.getInt(LiteralConstants.LOGGING_FREQUENCY_VALUE));
					serviceLog.setLogging_frequency_unit(lResultSet.getString(LiteralConstants.LOGGING_FREQUENCY_UNIT));
					serviceLog.setAggregate_cycle_id(lResultSet.getInt(WorkflowConstants.AGGREGATE_CYCLE_ID));
					serviceLog.setConsumable_unit_id(lResultSet.getString("consumable_unit_id"));
					serviceLog.setSlot_id(lResultSet.getString(WorkflowConstants.SLOT_ID_1));
					serviceLog.setIs_delivered(lResultSet.getString(LiteralConstants.IS_DELIVERED));
					serviceLog.setSeller_comments(lResultSet.getString("seller_comments"));
					serviceLog.setConsignee_comments(lResultSet.getString("consignee_comments"));
					serviceLog.setSla_required(lResultSet.getString("sla_required"));
					serviceLog.setSla_clause_id(
							lResultSet.getString(LiteralConstants.SLA_CLAUSE_ID) != null ? lResultSet.getString(LiteralConstants.SLA_CLAUSE_ID) : "");
					serviceLog.setSla_instance(lResultSet.getInt(LiteralConstants.SLA_INSTANCE));
					serviceLog.setSla_amount(new BigDecimal(lResultSet.getString("sla_amount")));
					serviceLog.setCrac_deduction_amount(new BigDecimal(lResultSet.getString(LiteralConstants.CRAC_DEDUCTION_AMOUNT)));
					lContractNumber = lResultSet.getString(LiteralConstants.CONTRACT_NUMBER);
					lOrderItemId = lResultSet.getString(WorkflowConstants.ORDER_ITEM_ID);
					lConsigneeArxId = lResultSet.getString(LiteralConstants.CONSIGNEE_ARX_ID);
					lLoggingFrequencyUnit = lResultSet.getString(LiteralConstants.LOGGING_FREQUENCY_UNIT);
					lLoggingFrequencyValue = lResultSet.getInt(LiteralConstants.LOGGING_FREQUENCY_VALUE);
					lJsonArray.put(StringUtils.convertEntityToJson(serviceLog, ServiceLog.class));
				}

				// SLA Clause data start
				String lContractLevelSlaQuery = "select sla_clause_id, count(sla_clause_id) as sla_instance from service_log where contract_number = ? and order_item_id = ? and consignee_arx_id = ? group by sla_clause_id";
				List<String> lContractLevelInputParam = new ArrayList<>();
				lContractLevelInputParam.add(lContractNumber);
				lContractLevelInputParam.add(lOrderItemId);
				lContractLevelInputParam.add(lConsigneeArxId);
				List<HashMap<String, Object>> lContractLevelDataMap = lmDataAccessObject
						.fetchValues(lContractLevelSlaQuery, lContractLevelInputParam);
				String lSlaClauseQuery = "select sla_clause_id,sla_clause_name from service_sla_clause_master where is_active = ?";
				List<String> lSlaInputParam = new ArrayList<>();
				lSlaInputParam.add(LiteralConstants.BOOLEAN_TRUE);
				List<HashMap<String, Object>> lSlaDataMap = lmDataAccessObject.fetchValues(lSlaClauseQuery,
						lSlaInputParam);
				JSONArray lSlaJsonArray = new JSONArray();
				if (StringUtils.isNotEmpty(lSlaDataMap)) {
					for (HashMap<String, Object> lResultRow : lSlaDataMap) {
						JSONObject lSlaJson = new JSONObject();
						String lSlaClauseId = lResultRow.get(LiteralConstants.SLA_CLAUSE_ID).toString();
						lSlaJson.put(LiteralConstants.SLA_CLAUSE_ID, lResultRow.get(LiteralConstants.SLA_CLAUSE_ID).toString());
						lSlaJson.put(LiteralConstants.SLA_CLAUSE_NAME, lResultRow.get(LiteralConstants.SLA_CLAUSE_NAME).toString());
						if (StringUtils.isNotEmpty(lContractLevelDataMap)) {
							for (HashMap<String, Object> lRow : lContractLevelDataMap) {
								if (lRow.get(LiteralConstants.SLA_CLAUSE_ID) != null
										&& lRow.get(LiteralConstants.SLA_CLAUSE_ID).toString().equalsIgnoreCase(lSlaClauseId)) {
									lSlaJson.put(LiteralConstants.SLA_INSTANCE, lRow.get(LiteralConstants.SLA_INSTANCE).toString());
									break;
								} else {
									lSlaJson.put(LiteralConstants.SLA_INSTANCE, "0");
								}
							}
						} else {
							lSlaJson.put(LiteralConstants.SLA_INSTANCE, "0");
						}
						lSlaJsonArray.put(lSlaJson);
					}
				}
				// SLA Clause data end

				// SLA document start
				String sla_document = "";
				String lTpQuery = "select technical_params from orderitem where contract_number = ? and id = ?";
				List<String> lTpInputParam = new ArrayList<>();
				lTpInputParam.add(lContractNumber);
				lTpInputParam.add(lOrderItemId);
				List<HashMap<String, Object>> lTpDataMap = lmDataAccessObject.fetchValues(lTpQuery, lTpInputParam);
				if (StringUtils.isNotEmpty(lTpDataMap)) {
					HashMap<String, Object> lTpData = lTpDataMap.get(0);
					if (lTpData != null && lTpData.get(LiteralConstants.TECHNICAL_PARAMS) != null) {
						String lTpString = lTpData.get(LiteralConstants.TECHNICAL_PARAMS).toString();
						JSONObject lTpJson = new JSONObject(lTpString);
						if (lTpJson != null && lTpJson.getJSONObject(LiteralConstants.RESULT) != null
								&& !lTpJson.getJSONObject(LiteralConstants.RESULT).isNull("sla")) {
							sla_document = lTpJson.getJSONObject(LiteralConstants.RESULT).getString("sla");
						}
					}
				}
				// SLA document end
				// pro_rata_amount, sla_capping and extra_usage_capping start
				Order lDbOrder = this.fetchOrderfromDB(lContractNumber);
				BigDecimal lProRataAmount = null;
				BigDecimal lSlaCapping = new BigDecimal(WorkflowConstants.GEM_ZERO);
				BigDecimal lExtraUsageCapping = new BigDecimal(WorkflowConstants.GEM_ZERO);
				BigDecimal lExtraUsageRemaining = new BigDecimal(WorkflowConstants.GEM_ZERO);
//				BigDecimal lServiceSlaCappingPercentage = new BigDecimal(WorkflowConstants.GEM_ZERO);
//				BigDecimal lServiceExtraUsageCappingPercentage = new BigDecimal(WorkflowConstants.GEM_ZERO);
				String lBillingCycleId = "";
				StringBuilder lBillingQuery = new StringBuilder();
				lBillingQuery.append("select billing_cycle_start_date, billing_cycle_end_date, billing_cycle_id ");
				lBillingQuery.append("from service_billing_cycle ");
				lBillingQuery.append("where billing_cycle_id = ");
				lBillingQuery.append(
						"(select billing_cycle_id from service_aggregate_cycle where aggregate_cycle_id = ? and is_active = 'Y')");
				List<String> lBillingInputParam = new ArrayList<>();
				lBillingInputParam.add(lAggregateCycleId);
				IServicesService lIServicesService = new ServicesServiceImpl();
				List<HashMap<String, Object>> lBillingDataList = lmDataAccessObject
						.fetchValues(lBillingQuery.toString(), lBillingInputParam);
				if (StringUtils.isNotEmpty(lBillingDataList) && lDbOrder != null) {
					HashMap<String, Object> lDataMap = lBillingDataList.get(0);
					lBillingCycleId = lDataMap.get(WorkflowConstants.BILLING_CYCLE_ID).toString();
					Date lBillingCycleStartDate = StringUtils
							.getDateFromString(lDataMap.get(LiteralConstants.BILLING_CYCLE_START_DATE).toString(), WorkflowConstants.DATE_FORMAT_1);
					Date lBillingCycleEndDate = StringUtils
							.getDateFromString(lDataMap.get(WorkflowConstants.BILLING_CYCLE_END_DATE).toString(), WorkflowConstants.DATE_FORMAT_1);
					long lContractPeriod = DateUtility.getDifferenceDays(lDbOrder.getContract().getStart_date(),
							lDbOrder.getContract().getEnd_date()) + 1;
					long lBillingPeriod = DateUtility.getDifferenceDays(lBillingCycleStartDate, lBillingCycleEndDate)
							+ 1;
					lProRataAmount = lIServicesService.getProRataAmount(lDbOrder.getTotal().getValue(), lContractPeriod,
							lBillingPeriod);
//					lSlaCapping = lProRataAmount.multiply(lServiceSlaCappingPercentage).setScale(2, BigDecimal.ROUND_HALF_EVEN);
//					lExtraUsageCapping = lProRataAmount.multiply(lServiceExtraUsageCappingPercentage).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				}
				BigDecimal lCracCappingDecimal = lIServicesService.getCracCappingAmount(lContractNumber,
						lConsigneeArxId, lOrderItemId);
				JSONObject lDeductionAmounJson = lIServicesService.getDeductionAmount(lContractNumber, lConsigneeArxId,
						lOrderItemId);
				// pro_rata_amount, sla_capping and extra_usage_capping end
				lResponse.put(LiteralConstants.DATA, lJsonArray);
				lResponse.put("sla_data", lSlaJsonArray);
				lResponse.put("sla_document", sla_document);
				lResponse.put(LiteralConstants.SLA_TOTAL_AMOUNT,
						lDeductionAmounJson.has(LiteralConstants.SLA_TOTAL_AMOUNT) ? lDeductionAmounJson.getString(LiteralConstants.SLA_TOTAL_AMOUNT)
								: null);
				lResponse.put(LiteralConstants.CRAC_DEDUCTION_TOTAL_AMOUNT,
						lDeductionAmounJson.has(LiteralConstants.CRAC_DEDUCTION_TOTAL_AMOUNT)
								? lDeductionAmounJson.getString(LiteralConstants.CRAC_DEDUCTION_TOTAL_AMOUNT)
								: null);
				lResponse.put("crac_capping", lCracCappingDecimal != null ? lCracCappingDecimal.toString() : null);
				lResponse.put("pro_rata_amount", lProRataAmount != null ? lProRataAmount.toString() : null);
				lResponse.put("sla_capping", lSlaCapping != null ? lSlaCapping.toString() : null);
				lResponse.put("extra_usage_capping", lExtraUsageCapping != null ? lExtraUsageCapping.toString() : null);
				lResponse.put("extra_usage_remaining", lExtraUsageRemaining.toString());
				lResponse.put(WorkflowConstants.TOTAL_NO_OF_RECORDS, lTotalNoOfRecords);
				lResponse.put(LiteralConstants.NO_OF_RECORDS, lJsonArray.length());
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			} catch (Exception e) {
				LOGGER.fatal("Exception in getLogCycles : ", e);
				throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
			} finally {
				try {
					if (lResultSet != null) {
						lResultSet.close();
					}
					if (lPreparedStatement != null) {
						lPreparedStatement.close();
					}
					if (lConnection != null) {
						lConnection.close();
					}
				} catch (Exception e) {
					LOGGER.fatal("Exception in getLogCycles : finally : ", e);
				}
			}
		} else {
			lResponse.put(WorkflowConstants.RESPONSE_CODE,
					lValidateLogCycleDetails.getString(WorkflowConstants.RESPONSE_CODE));
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
					lValidateLogCycleDetails.getString(WorkflowConstants.RESPONSE_MESSAGE));
		}
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving in getLogCycles : lResponse : " + lResponse);

		return lResponse;
	}

	@Override
	public JSONObject getTpParams(String order_item_id) {
		JSONObject lResponse = new JSONObject();
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getTP_Params method with orderid  :: " + order_item_id);
		}
		try {
			String TPAPI = ConfigReader.getProperty("TPAPI_URL");
			if (TPAPI == null || TPAPI.equalsIgnoreCase("")) {
				new SystemException("100", "Unable to get TP url from Config properties table");
			}
			TPAPI = TPAPI.concat(order_item_id);
			String TP_Data = WebServiceUtil.getResponse(TPAPI, "", "", WorkflowConstants.REQUEST_TYPE_GET);

			if (TP_Data == null) {
				throw new Exception();
			}
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(LiteralConstants.DATA, TP_Data);
		} catch (Exception exception) {
			LOGGER.fatal("Exception while getting response :: ", exception);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "");
			} catch (Exception exc) {
				LOGGER.fatal("Exception in parse failure response in json ::", exc);
			}
		}
		return lResponse;
	}

	@Override
	public JSONObject createServiceBillingCycle(ServiceBillingCycle pServiceBillingCycle) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in createServiceBillingCycle : " + pServiceBillingCycle);

		if (pServiceBillingCycle.getContract_number() == null || pServiceBillingCycle.getOrder_item_id() == null
				|| pServiceBillingCycle.getConsignee_arx_id() == null
				|| pServiceBillingCycle.getBilling_cycle_start_date() == null
				|| pServiceBillingCycle.getBilling_cycle_end_date() == null
				|| pServiceBillingCycle.getBilling_frequency_value() == 0
				|| pServiceBillingCycle.getBilling_frequency_unit() == null
				|| pServiceBillingCycle.getBilling_status() == null
				|| pServiceBillingCycle.getBilling_cycle_seller_data() == null
				|| pServiceBillingCycle.getBilling_cycle_approved_data() == null) {
			LOGGER.fatal("input has a null value parameter");
		}

		JSONObject lResponse = new JSONObject();
		boolean isLocalConnection = false;
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			String serviceBillingCycleLogQuery = "insert into service_billing_cycle(contract_number, order_item_id, consignee_arx_id, consignee_post_id, billing_cycle_number, billing_cycle_start_date, billing_cycle_end_date, billing_frequency_value, billing_frequency_unit, billing_status, billing_cycle_seller_data, billing_cycle_approved_data,wf_stage,wf_status,wf_action,stage_caption,status_caption,isNextCreated) value (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
			List serviceBillingCycleLogParams = new ArrayList<>();
			serviceBillingCycleLogParams.add(pServiceBillingCycle.getContract_number());
			serviceBillingCycleLogParams.add(pServiceBillingCycle.getOrder_item_id());
			serviceBillingCycleLogParams.add(pServiceBillingCycle.getConsignee_arx_id());
			serviceBillingCycleLogParams.add(pServiceBillingCycle.getConsignee_post_id());
			serviceBillingCycleLogParams.add(pServiceBillingCycle.getBilling_cycle_number());
			serviceBillingCycleLogParams
					.add(StringUtils.getDateAsString(pServiceBillingCycle.getBilling_cycle_start_date()));
			serviceBillingCycleLogParams
					.add(StringUtils.getDateAsString(pServiceBillingCycle.getBilling_cycle_end_date()));
			serviceBillingCycleLogParams.add(pServiceBillingCycle.getBilling_frequency_value());
			serviceBillingCycleLogParams.add(pServiceBillingCycle.getBilling_frequency_unit());
			serviceBillingCycleLogParams.add(pServiceBillingCycle.getBilling_status());
			serviceBillingCycleLogParams.add(pServiceBillingCycle.getBilling_cycle_seller_data());
			serviceBillingCycleLogParams.add(pServiceBillingCycle.getBilling_cycle_approved_data());
			serviceBillingCycleLogParams.add(pServiceBillingCycle.getWfStage());
			serviceBillingCycleLogParams.add(pServiceBillingCycle.getWfStatus());
			serviceBillingCycleLogParams.add(pServiceBillingCycle.getWfAction());
			serviceBillingCycleLogParams.add(pServiceBillingCycle.getStageCaption());
			serviceBillingCycleLogParams.add(pServiceBillingCycle.getStatusCaption());
			serviceBillingCycleLogParams.add(pServiceBillingCycle.isNextCreated());

			if (lmDataAccessObject.getConnection() == null) {
				lConnection = ServiceUtil.getInstance().getConnection();
				isLocalConnection = true;
			} else {
				lConnection = lmDataAccessObject.getConnection();
			}

			int lBillingCycleId = lmDataAccessObject.executeUpdateWithAutoGeneratedKeys(serviceBillingCycleLogQuery,
					serviceBillingCycleLogParams);

			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.BILLING_CYCLE_ID, lBillingCycleId);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Service Billing Cycle Log Saved Successfully");
		} catch (Exception e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException jsonException) {
				LOGGER.fatal("JSONException in createServiceBillingCycle : ", jsonException);
			}
			LOGGER.fatal("Exception in Service Billing Cycle Log : ", e);
		} finally {
			try {
				if (isLocalConnection && lConnection != null) {
					lConnection.close();
					lConnection = null;
					lmDataAccessObject.setConnection(lConnection);
				}
			} catch (Exception e) {
				LOGGER.fatal("Exception in createServiceBillingCycle : ", e);
			}
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving createServiceBillingCycle : lResponse : " + lResponse);

		return lResponse;
	}

	@Override
	public JSONObject createConsumableUnitData(ConsumableUnitData pConsumableUnitData) {
		JSONObject lResponse = new JSONObject();

		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Enter in createConsumableUnitData with data " + pConsumableUnitData);
		}

		if (pConsumableUnitData.getContract_number() == null || pConsumableUnitData.getOrder_item_id() == null
				|| pConsumableUnitData.getConsignee_arx_id() == null || pConsumableUnitData.getSlot() == null
				|| pConsumableUnitData.getConsumable_unit_fields_data().toString() == null) {
			LOGGER.fatal("Input has a null value while creation new consumable unit data ");
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Input data contain null value");
			} catch (JSONException jsonException) {
				LOGGER.fatal("Exception while parsing failure response in to json ", jsonException);
			}
		}

		try {
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String queryConsumableUnitDataInsert = "insert into consumable_unit_data(contract_number, order_item_id, consignee_arx_id, slot, consumable_unit_fields_data, is_active, is_approved, is_defined, wfStage, wfStatus) values(?,?,?,?,?,?,?,?,?,?)";
			List lQueryParams = new ArrayList<>();
			lQueryParams.add(pConsumableUnitData.getContract_number());// 1
			lQueryParams.add(pConsumableUnitData.getOrder_item_id());// 2
			lQueryParams.add(pConsumableUnitData.getConsignee_arx_id());// 3
			lQueryParams.add(pConsumableUnitData.getSlot());// 4
			lQueryParams.add(pConsumableUnitData.getConsumable_unit_fields_data().toString());// 5
			lQueryParams.add(LiteralConstants.BOOLEAN_TRUE);// 6
			lQueryParams.add(LiteralConstants.BOOLEAN_TRUE);// 7
			if (StringUtils.isNotBlank(pConsumableUnitData.getConsumable_unit_data_id())
					&& pConsumableUnitData.getConsumable_unit_data_id().equals("-1"))
				lQueryParams.add(LiteralConstants.BOOLEAN_TRUE);// 8
			else
				lQueryParams.add(LiteralConstants.BOOLEAN_FALSE);// 8
			lQueryParams.add(pConsumableUnitData.getWfStage());// 9
			lQueryParams.add(pConsumableUnitData.getWfStatus());// 10
			int rowInserted = accessObject.executeUpdate(queryConsumableUnitDataInsert, lQueryParams);
			if (rowInserted == 1) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Data Added Successfully");
			} else {
				throw new Exception();
			}
		} catch (Exception exception) {
			LOGGER.fatal("Exception in insertion of consumable_unit_data : ", exception);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Fail to Add Data");
			} catch (JSONException exception2) {
				LOGGER.fatal("Error while parseing json response in fail condition ", exception2);
			}

		}
		return lResponse;
	}

	public JSONObject getConsumableUnitData(JSONObject pInputJSON) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getConsumableUnitData method in OrderServiceImpl with data:: " + pInputJSON);
		}
		JSONObject lResponse = new JSONObject();
		String orderItemId = "";
		String consigneeArxId = "";
		String contractNumber = "";
		try {
			if (pInputJSON.has(WorkflowConstants.ORDER_ITEM_ID) && pInputJSON.has(LiteralConstants.CONSIGNEE_ARX_ID)
					&& pInputJSON.has(LiteralConstants.CONTRACT_NUMBER)) {
				orderItemId = pInputJSON.getString(WorkflowConstants.ORDER_ITEM_ID);
				consigneeArxId = pInputJSON.getString(LiteralConstants.CONSIGNEE_ARX_ID);
				contractNumber = pInputJSON.getString(LiteralConstants.CONTRACT_NUMBER);
			} else {
				LOGGER.fatal("Incorrect Input :: ", pInputJSON);
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Incorrect Input");
			}
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String query = "select * from consumable_unit_data where order_item_id = ? and consignee_arx_id = ? and contract_number = ?";
			List<String> queryParams = new ArrayList<String>();
			queryParams.add(orderItemId);
			queryParams.add(consigneeArxId);
			queryParams.add(contractNumber);

			JSONArray array = new JSONArray();
			List<HashMap<String, Object>> lResultdata = accessObject.fetchValues(query, queryParams);
			ConsumableUnitData unitData = null;
			if (lResultdata != null) {
				for (HashMap<String, Object> lResultRow : lResultdata) {
					unitData = new ConsumableUnitData();
					unitData.setConsumable_unit_fields_data(
							new JsonParser().parse(lResultRow.get("consumable_unit_fields_data").toString()));
					unitData.setOrder_item_id(lResultRow.get(WorkflowConstants.ORDER_ITEM_ID).toString());
					unitData.setConsumable_unit_data_id(lResultRow.get(LiteralConstants.CONSUMABLE_UNIT_DATA_ID).toString());
					unitData.set_is_active(lResultRow.get("is_active").toString());
					unitData.setContract_number(lResultRow.get(LiteralConstants.CONTRACT_NUMBER).toString());
					unitData.setConsignee_arx_id(lResultRow.get(LiteralConstants.CONSIGNEE_ARX_ID).toString());
					unitData.set_is_defined(lResultRow.get("is_defined").toString());
					unitData.setSlot(lResultRow.get(LiteralConstants.SLOT).toString());
					unitData.setWfStage(lResultRow.get(LiteralConstants.WFSTAGE).toString());
					unitData.setWfStage(lResultRow.get(LiteralConstants.WFSTATUS).toString());
					unitData.setIs_approved(lResultRow.get(LiteralConstants.IS_APPROVED).toString());

					JSONObject tempObj = new JSONObject(
							StringUtils.convertEntityToJson(unitData, ConsumableUnitData.class));
					array.put(tempObj);
				}
				lResponse.put(LiteralConstants.DATA, array);
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Consumable data unit served Successfully!");
			} else {
				lResponse.put("OrderItemId", pInputJSON);
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put("consumableDataUnit", "Data not found for this orderitem id and consignee arx id");
			}
		} catch (Exception exc) {
			try {
				LOGGER.fatal("Exception in select data :: ", exc);
				lResponse.put("OrderItemId", pInputJSON);
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			} catch (Exception e) {
				LOGGER.fatal("Exception while parse failure response into json object :: ", e);
			}
		}
		return lResponse;
	}

	@Override
	public JSONObject getLogDetails(JSONObject pJsonObject) throws SystemException, JSONException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getLogDetails : pJsonObject : " + pJsonObject);

		JSONObject lResponse = new JSONObject();
		JSONArray lBillingJsonArray = null;
		JSONArray lAggregateJsonArray = null;
		JSONArray lLoggingJsonArray = null;

		Connection lConnection = null;
		PreparedStatement lPreparedStatement = null;
		ResultSet lResultSet = null;

		SystemException systemException = validateGetLogDetailsJson(pJsonObject);
		if (systemException.getListException() != null) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(LiteralConstants.ERRORS, SystemException.getListException(systemException));
			return lResponse;
		} else {
			String logDetailsQuery = getLogDetailsQuery(pJsonObject);
			lConnection = ServiceUtil.getInstance().getConnection();
			try {
				lPreparedStatement = lConnection.prepareStatement(logDetailsQuery);
				lResultSet = lPreparedStatement.executeQuery();
				while (lResultSet.next()) {

				}
			} catch (SQLException e) {
				LOGGER.fatal("Exception in getLogDetails : ", e);
			}
		}

//		lBillingJsonArray = getBillingCycles(pJsonObject.getString(WorkflowConstants.ORDER_ITEM_ID), pJsonObject.getString(LiteralConstants.CONSIGNEE_ARX_ID));
//		lAggregateJsonArray = getAggregateCycles(pJsonObject.getString(WorkflowConstants.BILLING_CYCLE_ID));
//		lLoggingJsonArray = getLogCycles(pJsonObject.getString(WorkflowConstants.AGGREGATE_CYCLE_ID));
//		if (lBillingJsonArray != null && lBillingJsonArray.length() > 0)

//		lResponse.put(LiteralConstants.DATA, "");

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getLogDetails : lResponse : " + lResponse);

		return lResponse;
	}

	private String getLogDetailsQuery(JSONObject pJsonObject) throws JSONException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getLogDetailsQuery : pJsonObject : " + pJsonObject);

		StringBuilder lQuery = new StringBuilder();
		StringBuilder whereCondition = new StringBuilder(" where");
		String lContractNumber = pJsonObject.getString(LiteralConstants.CONTRACT_NUMBER);
		String lOrderItemId = pJsonObject.getString(WorkflowConstants.ORDER_ITEM_ID);
		String lConsigneeArxId = pJsonObject.getString(LiteralConstants.CONSIGNEE_ARX_ID);
		String lBillingCycleId = pJsonObject.getString(WorkflowConstants.BILLING_CYCLE_ID);
		String lAggregateCycleId = pJsonObject.getString(WorkflowConstants.AGGREGATE_CYCLE_ID);
		String lServiceLogId = pJsonObject.getString(LiteralConstants.SERVICE_LOG_ID);

		if (pJsonObject.getString("billing_data").equalsIgnoreCase("Y")) {
			lQuery.append("select * from service_billing_cycle sbc");
			if (pJsonObject.getString(WorkflowConstants.BILLING_CYCLE_ID).isEmpty())
				whereCondition.append(" sbc.contract_number='").append(lContractNumber)
						.append("' and sbc.order_item_id='").append(lOrderItemId).append("' and sbc.consignee_arx_id='")
						.append(lConsigneeArxId).append("'");
			else if (!pJsonObject.getString(WorkflowConstants.BILLING_CYCLE_ID).isEmpty())
				whereCondition.append(" sbc.billing_cycle_id=").append(lBillingCycleId);
		}
		if (pJsonObject.getString("aggregate_data").equalsIgnoreCase("Y")) {
			if (lQuery.length() > 0)
				lQuery.append(" inner join service_aggregate_cycle sac on sbc.billing_cycle_id = sac.billing_cycle_id");
			else
				lQuery.append("select * from service_aggregate_cycle sac");
			if (pJsonObject.getString(WorkflowConstants.AGGREGATE_CYCLE_ID).isEmpty()
					&& !whereCondition.toString().contains(LiteralConstants.CONTRACT_NUMBER))
				if (whereCondition.toString().contains("="))
					whereCondition.append(" and sac.contract_number='").append(lContractNumber)
							.append("' and sac.order_item_id='").append(lOrderItemId)
							.append("' and sac.consignee_arx_id='").append(lConsigneeArxId).append("'");
				else
					whereCondition.append(" sac.contract_number='").append(lContractNumber)
							.append("' and sac.order_item_id='").append(lOrderItemId)
							.append("' and sac.consignee_arx_id='").append(lConsigneeArxId).append("'");
			else if (!pJsonObject.getString(WorkflowConstants.AGGREGATE_CYCLE_ID).isEmpty())
				if (whereCondition.toString().contains("="))
					whereCondition.append(" and sac.aggregate_cycle_id=").append(lAggregateCycleId);
				else
					whereCondition.append(" sac.aggregate_cycle_id=").append(lAggregateCycleId);
		}
		if (pJsonObject.getString("logging_data").equalsIgnoreCase("Y")) {
			if (lQuery.length() > 0)
				lQuery.append(" inner join service_log sl on sac.aggregate_cycle_id = sl.aggregate_cycle_id ");
			else
				lQuery.append("select * from service_log sl ");
			if (pJsonObject.getString(LiteralConstants.SERVICE_LOG_ID).isEmpty()
					&& !whereCondition.toString().contains(LiteralConstants.CONTRACT_NUMBER))
				if (whereCondition.toString().contains("="))
					whereCondition.append(" and sl.contract_number='").append(lContractNumber)
							.append("' and sl.order_item_id='").append(lOrderItemId)
							/* .append("' and sl.consignee_arx_id='").append(lConsigneeArxId) */.append("'");
				else
					whereCondition.append(" sl.contract_number='").append(lContractNumber)
							.append("' and sl.order_item_id='").append(lOrderItemId)
							/* .append("' and sl.consignee_arx_id='").append(lConsigneeArxId) */.append("'");
			else if (!pJsonObject.getString(LiteralConstants.SERVICE_LOG_ID).isEmpty())
				if (whereCondition.toString().contains("="))
					whereCondition.append(" and sl.service_log_id=").append(lServiceLogId);
				else
					whereCondition.append(" sl.service_log_id=").append(lServiceLogId);
		}
		lQuery.append(whereCondition);

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getLogDetailsQuery : lQuery : " + lQuery.toString());

		return lQuery.toString();
	}

	private SystemException validateGetLogDetailsJson(JSONObject pJsonObject) throws JSONException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in validateGetLogDetails : pJsonObject : " + pJsonObject);

		SystemException lSystemException = new SystemException("100", "");
		if (pJsonObject != null) {
			if (!pJsonObject.has(LiteralConstants.CONTRACT_NUMBER)
					|| (pJsonObject.has(LiteralConstants.CONTRACT_NUMBER) && pJsonObject.getString(LiteralConstants.CONTRACT_NUMBER).isEmpty())) {
				SystemException systemExceptionStatus = new SystemException("201", new Throwable());
				lSystemException.addException(systemExceptionStatus);
			} else if (!pJsonObject.has(WorkflowConstants.ORDER_ITEM_ID)
					|| (pJsonObject.has(WorkflowConstants.ORDER_ITEM_ID) && pJsonObject.getString(WorkflowConstants.ORDER_ITEM_ID).isEmpty())) {
				SystemException systemExceptionStatus = new SystemException("209", new Throwable());
				lSystemException.addException(systemExceptionStatus);
			} else if (!pJsonObject.has(LiteralConstants.CONSIGNEE_ARX_ID)
					|| (pJsonObject.has(LiteralConstants.CONSIGNEE_ARX_ID) && pJsonObject.getString(LiteralConstants.CONSIGNEE_ARX_ID).isEmpty())) {
				SystemException systemExceptionStatus = new SystemException("219", new Throwable());
				lSystemException.addException(systemExceptionStatus);
			}
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getLogDetails : lSystemException : " + lSystemException);

		return lSystemException;
	}

	public JSONObject viewLogDiary(JSONObject pInputJson) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering viewLogDiary with data :: " + pInputJson);
		}
		boolean consumableRedirect = false;
		JSONObject lResponse = new JSONObject();
		try {
			JSONArray consumableUnitFieldArray = null;
			LMDataAccessObject accessObject = new LMDataAccessObject();

			if (pInputJson.has(LiteralConstants.CONSIGNEE_ARX_ID) && pInputJson.has(WorkflowConstants.ORDER_ITEM_ID)
					&& pInputJson.has(LiteralConstants.CONTRACT_NUMBER)) {
				String query = "select * from consumable_unit_data where consignee_arx_id = ? and order_item_id = ? and contract_number=?";
				List queryParams = new ArrayList<>();

				queryParams.add(pInputJson.getString(LiteralConstants.CONSIGNEE_ARX_ID));
				queryParams.add(pInputJson.getString(WorkflowConstants.ORDER_ITEM_ID));
				queryParams.add(pInputJson.getString(LiteralConstants.CONTRACT_NUMBER));

				List<HashMap<String, Object>> resultHashMapList = accessObject.fetchValues(query, queryParams);
				if (resultHashMapList == null) {
					LOGGER.fatal("data not found for order item id and consignee arx id :: " + pInputJson);
					lResponse.put("validationMessage",
							"Data not found for this combination of order item id and consignee id and contract number");
					throw new Exception();
				}
				consumableUnitFieldArray = new JSONArray();

				for (HashMap<String, Object> resultRow : resultHashMapList) {
					if (resultRow.get("is_active").toString().equals(LiteralConstants.BOOLEAN_TRUE)) {
						if (!resultRow.get("is_defined").toString().equals(LiteralConstants.BOOLEAN_TRUE)) {
							consumableRedirect = true;
						}
					}
				}
				if (!consumableRedirect) {
					JSONArray billingCycleArray = getBillingCycles(pInputJson.getString(LiteralConstants.CONSIGNEE_ARX_ID),
							pInputJson.getString(WorkflowConstants.ORDER_ITEM_ID));
					lResponse.put(LiteralConstants.DATA, billingCycleArray);
					lResponse.put("consumable_redirect", "N");
				} else {
					JSONArray data = null;
					JSONObject getConsumableDataCall = getConsumableUnitData(pInputJson);
					if (getConsumableDataCall != null && getConsumableDataCall.has(LiteralConstants.DATA)) {
						data = getConsumableDataCall.getJSONArray(LiteralConstants.DATA);
						consumableUnitFieldArray = data;
					}
					lResponse.put("consumable_redirect", "Y");
					lResponse.put(LiteralConstants.DATA, consumableUnitFieldArray);
				}

				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);

			} else {
				lResponse.put("validationMessage", "input JSON is not prepared properly");
				LOGGER.fatal("incorrect input data :: " + pInputJson);
				throw new Exception();
			}
		} catch (Exception exception) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Exception for view Log Diary ");
			} catch (Exception exception2) {
				LOGGER.fatal("Exception while parse failuew response into json object ::  ", exception2);
			}
		}

		return lResponse;
	}

	@SuppressWarnings("unchecked")
	@Override
	public JSONObject updateConsumableUnitIFields(List<ConsumableUnitData> pConsumableUnitData, String pContractNumber,
			String pOrderItemId, String pConsigneeArxId) {
		JSONObject lResponse = new JSONObject();
		TransactionManager transactionManager = new TransactionManager();
		try {
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String queryUpdateConsumableUnitData = "update consumable_unit_data set consumable_unit_fields_data = "
					+ "?, is_active = ?, is_approved = ?, is_defined = ?, wfStage = ?, wfStatus = ? where consumable_unit_data_id = ?";
			List<List> consumabledatalist = new ArrayList<>();
			transactionManager.begin();
			pConsumableUnitData.forEach(consumableRowData -> {
				if (consumableRowData.getConsumable_unit_data_id().equals("-1")) {
					consumableRowData.setContract_number(pContractNumber);
					consumableRowData.setConsignee_arx_id(pConsigneeArxId);
					consumableRowData.setOrder_item_id(pOrderItemId);
					consumableRowData.setWfStage(WorkflowConstants.WAITING_FOR_CONSIGNEE_REVIEW);
					consumableRowData.setWfStatus(WorkflowConstants.WAITING_FOR_CONSIGNEE_REVIEW);
					createConsumableUnitData(consumableRowData);
				} else {
					try {
						List queryParams = new ArrayList<>();
						queryParams.add(consumableRowData.getConsumable_unit_fields_data().toString());
						queryParams.add(consumableRowData.is_active());
						queryParams.add(consumableRowData.getIs_approved());
						queryParams.add(LiteralConstants.BOOLEAN_TRUE);
						queryParams.add(WorkflowConstants.WAITING_FOR_CONSIGNEE_REVIEW);
						queryParams.add(WorkflowConstants.WAITING_FOR_CONSIGNEE_REVIEW);
						queryParams.add(consumableRowData.getConsumable_unit_data_id());
						consumabledatalist.add(queryParams);
					} catch (Exception exception) {
						transactionManager.rollback();
						LOGGER.fatal("Exception while update the value in table with data :::  ", consumableRowData);
					}
				}
			});
			int[] savedata = accessObject.batchExecution(queryUpdateConsumableUnitData, consumabledatalist);
			for (int i = 0; i < savedata.length; i++) {
				if (savedata[i] != 1) {
					throw new Exception();
				}
			}
			// update all consumable unit data and set stage/status as
			// 'WaitingForConsigneeApproval'
			String lConsumableDataUpdateQuery = "update consumable_unit_data set wfStage = ?, wfStatus = ? where contract_number = ? and order_item_id = ? and consignee_arx_id = ?";
			List lQueryParamList = new ArrayList<>();
			lQueryParamList.add(WorkflowConstants.WAITING_FOR_CONSIGNEE_REVIEW);
			lQueryParamList.add(WorkflowConstants.WAITING_FOR_CONSIGNEE_REVIEW);
			lQueryParamList.add(pContractNumber);
			lQueryParamList.add(pOrderItemId);
			lQueryParamList.add(pConsigneeArxId);

			int lSavedata = accessObject.executeUpdate(lConsumableDataUpdateQuery, lQueryParamList);
			if (lSavedata <= 0)
				throw new SystemException("926", "");

			transactionManager.commit();
			Order lOrder = fetchOrderfromDB(pContractNumber);
			MailNotificationUtility.resourceProvidedBySellerMailToBuyer(lOrder, pOrderItemId);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Service Deliverables data saved successfully.");
		} catch (Exception exception) {
			transactionManager.rollback();
			LOGGER.fatal("Exception while update Consumable unit data :: ", exception);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Unable to save the service deliverables data.");
			} catch (Exception exception2) {
				LOGGER.fatal("Excception while parsing failure data into json obejct :: ", exception2);
			}
		} finally {
			transactionManager.rollback();
		}
		return lResponse;
	}

	public JSONObject getTaxPercentage(String pContractNumber, String pState, boolean isTdsApplicable) throws Exception {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getTaxPercentage for contract_number : %s :: isTdsApplicable %s", pContractNumber, isTdsApplicable);
		Order lOrder = this.fetchOrderfromDB(pContractNumber);
		JSONObject lPercentage = new JSONObject();
		BigDecimal lOrderValue = lOrder.getTotal().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN);
		BigDecimal lAmount = lOrder.getTotal().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN);
		BigDecimal lTdsTransactionAmount = new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2, BigDecimal.ROUND_HALF_EVEN);
		String lFinancialYear = DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn());
		LocalDate lOrderCreationDate = null != lOrder.getCreateOn() ? lOrder.getCreateOn().toInstant().atZone(ZoneId.systemDefault()).toLocalDate() : null;
		LocalDate lNewTransactionChargeRuleCutOffDate = StringUtils.getDateFromString(ConfigReader.getProperty("NEW_TRANSACTION_CHARGE_CUTOFF"))
				.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
		IRevenueService lIRevenueService = new RevenueServiceImpl();
		if ((lOrder.getWfStatus().equals(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT)
						|| lOrder.getWfStatus().equals("WaitingForEpbgConfirmation"))
				&& lOrder.getIsSlabWiseTcApplicable().equalsIgnoreCase("N")) {
			
			if (lIRevenueService.isPendingTransactionPresent(pContractNumber)) {
				throw new SystemException("A transaction is already inititated for the order. Kindly retry after 15 mins");
			}
			
			String pOfferingType = lOrder.getOffering_type();
			String lRuleType = "INTERSTATE";
			String lTransactionCutChargeLimit = ConfigReader.getProperty(LiteralConstants.TRANSACTION_CUT_CHARGE_LIMIT);
			BigDecimal lPreviousTotal = new BigDecimal(WorkflowConstants.GEM_ZERO);
			if (!lOrder.getAmendment().getAmended_purchase_number().equals("-1") && (lOrder.getAmendment()
					.getAmendment_type().equalsIgnoreCase(WorkflowConstants.AMENDMENT_TYPE_QUANTITY_INCREASE) || lOrder.getAmendment()
					.getAmendment_type().equalsIgnoreCase(WorkflowConstants.AMENDMENT_TYPE_SERVICE_QUANTITY_INCREASE) || lOrder.getAmendment()
					.getAmendment_type().equalsIgnoreCase(WorkflowConstants.AMENDMENT_TYPE_CONTRACT_EXTENSION))) {
				Order lDbOrder = this.getOrder(lOrder.getAmendment().getAmended_purchase_number());
				if (lDbOrder != null) {
					lPreviousTotal = lDbOrder.getTotal().getValue();
				}
				if (lPreviousTotal.compareTo(new BigDecimal(lTransactionCutChargeLimit)) == -1) {
					lAmount = lAmount.add(lPreviousTotal);
				}
			}
			if (pState != null && (pState.equalsIgnoreCase(LiteralConstants.DELHI) || pState.equalsIgnoreCase(LiteralConstants.NEW_DELHI)))
				lRuleType = "INTRASTATE";

			String lPercentageQuery = "SELECT RULE_ID,MIN_AMOUNT,MAX_AMOUNT,TRANSACTION_CHARGES_PERCENTAGE,CGST,SGST,IGST,CESS,OFFERING_TYPE FROM ORDER_PAYMENT_TRANSACTION_CHARGES_RULE WHERE OFFERING_TYPE = ? AND ? >=  MIN_AMOUNT AND ? <= MAX_AMOUNT AND RULE_TYPE = ? AND IS_NEW_RULE = ?";

			LMDataAccessObject lAccessObject = new LMDataAccessObject();
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(pOfferingType);
			lQueryParam.add(lAmount.toString());
			lQueryParam.add(lAmount.toString());
			lQueryParam.add(lRuleType);
			lQueryParam.add("N");
			List<HashMap<String, Object>> lPercentageQueryResult = lAccessObject.fetchValues(lPercentageQuery,
					lQueryParam);

			BigDecimal lPercentageCharge = new BigDecimal(
					lPercentageQueryResult.get(0).get(LiteralConstants.TRANSACTION_CHARGES_PERCENTAGE).toString());
			BigDecimal lPercentageCGST = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.CGST_1).toString());
			BigDecimal lPercentageSGST = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.SGST_1).toString());
			BigDecimal lPercentageIGST = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.IGST_1).toString());
			BigDecimal lPercentageCESS = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.CESS_1).toString());

			BigDecimal lTransactionCharge = lAmount.multiply(lPercentageCharge).setScale(2, BigDecimal.ROUND_HALF_EVEN);

			BigDecimal lCGST = lTransactionCharge.multiply(lPercentageCGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
			BigDecimal lSGST = lTransactionCharge.multiply(lPercentageSGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
			BigDecimal lIGST = lTransactionCharge.multiply(lPercentageIGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
			BigDecimal lCESS = lTransactionCharge.multiply(lPercentageCESS).setScale(2, BigDecimal.ROUND_HALF_EVEN);

			BigDecimal lNetTransactionCharge = lTransactionCharge.add(lCGST).add(lSGST).add(lIGST).add(lCESS)
					.setScale(2, BigDecimal.ROUND_HALF_EVEN);

			lPercentage.put(LiteralConstants.PERCENTAGE_CHARGE, lPercentageCharge);
			lPercentage.put(LiteralConstants.PERCENTAGE_CSGT, lPercentageCGST);
			lPercentage.put(LiteralConstants.PERCENTAGE_SGST, lPercentageSGST);
			lPercentage.put(LiteralConstants.PERCENTAGE_IGST, lPercentageIGST);
			lPercentage.put(LiteralConstants.PERCENTAGE_CESS, lPercentageCESS);
			lPercentage.put(LiteralConstants.TRANSACTION_CHARGE, lTransactionCharge);
			lPercentage.put(LiteralConstants.TOTAL_TRANSACTION_CHARGE, lNetTransactionCharge);
			lPercentage.put(LiteralConstants.TRANSACTION_CGST, lCGST);
			lPercentage.put(LiteralConstants.TRANSACTION_SGST, lSGST);
			lPercentage.put(LiteralConstants.TRANSACTION_IGST, lIGST);
			lPercentage.put(LiteralConstants.TRANSACTION_CESS, lCESS);
			lPercentage.put(LiteralConstants.TC_PAYABLE_ORDER_VALUE, lOrderValue);
			lPercentage.put(LiteralConstants.ORDER_VALUE, lOrderValue);
			lPercentage.put(LiteralConstants.NET_PAYABLE_AMOUNT, lNetTransactionCharge);
			lPercentage.put(LiteralConstants.IS_TC_APPLICABLE_1, true);
			lPercentage.put(LiteralConstants.IS_AMC_APPLICABLE_1, false);
			lPercentage.put(LiteralConstants.IS_NEW_PAYMENT_STRUCTURE_1, false);
		} else if ((lOrder.getWfStatus().equals(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT)
						|| lOrder.getWfStatus().equals("WaitingForEpbgConfirmation"))
				&& lOrder.getIsSlabWiseTcApplicable().equalsIgnoreCase("Y")) {
			
			if (lIRevenueService.isPendingTransactionPresent(pContractNumber)) {
				throw new SystemException("A transaction is already inititated for the order. Kindly retry after 15 mins");
			}
			
			boolean isAmcRequired = false;
			boolean isTcRequired = false;
			BigDecimal lAmcLimit = new BigDecimal(ConfigReader.getProperty(LiteralConstants.AMC_LIMIT)).setScale(2,
					BigDecimal.ROUND_HALF_EVEN);
			BigDecimal lTcLimitForFy = new BigDecimal(ConfigReader.getProperty(LiteralConstants.FY_TRANSACTION_CUT_CHARGE_LIMIT))
					.setScale(2, BigDecimal.ROUND_HALF_EVEN);
			lAmount = lOrder.getTotal().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN);
			BigDecimal lPreviousTotal = new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2,
					BigDecimal.ROUND_HALF_EVEN);
			BigDecimal lTotalInCurrentFy = new BigDecimal(lIRevenueService
					.getOrderTotalForCurrentFinancialYear(lOrder.getSeller().getPanNumber(), lFinancialYear));

			if (!lOrder.getAmendment().getAmended_purchase_number().equals("-1") && (lOrder.getAmendment()
					.getAmendment_type().equalsIgnoreCase(WorkflowConstants.AMENDMENT_TYPE_QUANTITY_INCREASE)
					|| lOrder.getAmendment().getAmendment_type()
							.equalsIgnoreCase(WorkflowConstants.AMENDMENT_TYPE_SERVICE_QUANTITY_INCREASE)
					|| lOrder.getAmendment().getAmendment_type()
							.equalsIgnoreCase(WorkflowConstants.AMENDMENT_TYPE_CONTRACT_EXTENSION))) {
				Order lDbOrder = this.getOrder(lOrder.getAmendment().getAmended_purchase_number());
				if (lDbOrder != null && lDbOrder.getIsSlabWiseTcApplicable().equalsIgnoreCase("Y")) {
					lPreviousTotal = lDbOrder.getTotal().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN);
					if (lPreviousTotal.compareTo(lTcLimitForFy) == -1) {
						lAmount = lOrder.getTotal().getValue().add(lPreviousTotal).setScale(2,
								BigDecimal.ROUND_HALF_EVEN);
						lTotalInCurrentFy = lTotalInCurrentFy.subtract(lPreviousTotal).setScale(2,
								BigDecimal.ROUND_HALF_EVEN);
					}
				}
			}
			lTotalInCurrentFy = lTotalInCurrentFy.add(lAmount).setScale(2, BigDecimal.ROUND_HALF_EVEN);
			boolean isSellerPaidAmc = lIRevenueService.isSellerPaidAmc(lOrder.getSeller().getPanNumber(),
					lFinancialYear);
			if (!isSellerPaidAmc) {
				Map<String, Object> lResult = lIRevenueService.isSellerAmcPending(lOrder.getSeller().getPanNumber(),
						lFinancialYear);
				boolean isSellerAmcPending = (boolean) lResult.get(LiteralConstants.RESULT);
				if (isSellerAmcPending) {
					String lMessage = "You cannot initiate AMC payment for this order since you have already initiated AMC payment for this Financial Year with Order no %s"
							+ "  Please wait for the Payment confirmation from the bank. In case you have not completed the previous AMC payment initiated via NEFT/ RTGS,"
							+ " please cancel the Payment Transaction for that Order";
					if (lResult.get(LiteralConstants.CONTRACT_NUMBER) != null) {
						lMessage = String.format(lMessage, lResult.get(LiteralConstants.CONTRACT_NUMBER).toString());
					} else if (lResult.get(LiteralConstants.CHALLAN_NUMBER) != null) {
						lMessage = String.format(lMessage, lResult.get(LiteralConstants.CHALLAN_NUMBER).toString());
					}

					throw new SystemException("1001", lMessage);
				}
				BigDecimal lAmcAndTcTotalLimit = lAmcLimit.add(lTcLimitForFy).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				if (lTotalInCurrentFy.compareTo(lAmcLimit) == 1 || lTotalInCurrentFy.compareTo(lAmcLimit) == 0) {
					isAmcRequired = true;
				}
				if (lTotalInCurrentFy.compareTo(lAmcAndTcTotalLimit) == 1
						|| lTotalInCurrentFy.compareTo(lAmcAndTcTotalLimit) == 0) {
					isTcRequired = true;
					lAmount = lTotalInCurrentFy.subtract(lAmcLimit).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				}
			} else {
				isTcRequired = true;
				// lAmount = lOrder.getTotal().getValue(); < 5L and order is not
				// AMENDMENT_TYPE_QUANTITY_INCREASE
			}

			Map<String, Object> lRequestMap = new HashMap<>();
			String lRuleType = "INTERSTATE";
			if (pState != null && (pState.equalsIgnoreCase(LiteralConstants.DELHI) || pState.equalsIgnoreCase(LiteralConstants.NEW_DELHI))) {
				lRuleType = "INTRASTATE";
			}
			String lOfferingType = lOrder.getOffering_type();
			if (!"Direct".equalsIgnoreCase(lOrder.getBuying_mode())) {
				JSONObject lTenderDetails = new JSONObject(lOrder.getTender_details().toString());
				LocalDate lPublishDate = StringUtils.getDateFromString(lTenderDetails.getString(LiteralConstants.START_DATE))
						.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
				if (lPublishDate.isAfter(lNewTransactionChargeRuleCutOffDate)
						|| lPublishDate.equals(lNewTransactionChargeRuleCutOffDate)) {
					lRequestMap.put(LiteralConstants.FINANCIAL_YEAR, "2022-2023");
				} else {
					lRequestMap.put(LiteralConstants.FINANCIAL_YEAR, "2020-2021");
				}

			} else {
				if (null != lOrderCreationDate && (lOrderCreationDate.isAfter(lNewTransactionChargeRuleCutOffDate)
						|| lOrderCreationDate.equals(lNewTransactionChargeRuleCutOffDate))) {
					lRequestMap.put(LiteralConstants.FINANCIAL_YEAR, "2022-2023");
				} else {
					lRequestMap.put(LiteralConstants.FINANCIAL_YEAR, "2020-2021");
				}
			}
			lRequestMap.put("isAmcRequired", isAmcRequired);
			lRequestMap.put("amcAmount", lAmcLimit.setScale(2, BigDecimal.ROUND_HALF_EVEN));
			lRequestMap.put("isTcRequired", isTcRequired);
			lRequestMap.put("tcAmount", lAmount.setScale(2, BigDecimal.ROUND_HALF_EVEN));
			lRequestMap.put("offeringType", lOfferingType);
			lRequestMap.put("ruleType", lRuleType);
			JSONObject lTransactionChargesJson = lIRevenueService.getAmcAndTransactionChargeDetails(lRequestMap);
			if (JSONUtility.isSuccessResponse(lTransactionChargesJson)) {
				JSONArray lSlabWiseTcDetails = lTransactionChargesJson.getJSONArray("slab_wise_transaction_details");
				JSONObject lOrderWiseTcDetails = lTransactionChargesJson
						.getJSONObject("order_wise_transaction_details");
				JSONObject lNetTcDetails = lOrderWiseTcDetails.getJSONObject(LiteralConstants.NET_TRANSACTION_DETAILS);
				BigDecimal lNetPaybelAmount = new BigDecimal(lNetTcDetails.get(LiteralConstants.TOTAL_TRANSACTION_CHARGE).toString());
				if (lTransactionChargesJson.getBoolean(LiteralConstants.IS_TC_APPLICABLE_1)) {
					JSONObject lOrderTcDetails = lOrderWiseTcDetails.getJSONObject(LiteralConstants.ORDER_TRANSACTION_DETAILS);
					lPercentage.put(LiteralConstants.PERCENTAGE_CHARGE, lOrderTcDetails.get(LiteralConstants.PERCENTAGE_CHARGE).toString());
					lPercentage.put(LiteralConstants.PERCENTAGE_CSGT, lOrderTcDetails.get(LiteralConstants.PERCENTAGE_CSGT).toString());
					lPercentage.put(LiteralConstants.PERCENTAGE_SGST, lOrderTcDetails.get(LiteralConstants.PERCENTAGE_SGST).toString());
					lPercentage.put(LiteralConstants.PERCENTAGE_IGST, lOrderTcDetails.get(LiteralConstants.PERCENTAGE_IGST).toString());
					lPercentage.put(LiteralConstants.PERCENTAGE_CESS, lOrderTcDetails.get(LiteralConstants.PERCENTAGE_CESS).toString());
					lPercentage.put(LiteralConstants.TRANSACTION_CHARGE, lOrderTcDetails.get(LiteralConstants.TRANSACTION_CHARGE).toString());
					lPercentage.put(LiteralConstants.TOTAL_TRANSACTION_CHARGE,
							lOrderTcDetails.get(LiteralConstants.TOTAL_TRANSACTION_CHARGE).toString());
					lPercentage.put(LiteralConstants.TRANSACTION_CGST, lOrderTcDetails.get(LiteralConstants.TRANSACTION_CGST).toString());
					lPercentage.put(LiteralConstants.TRANSACTION_SGST, lOrderTcDetails.get(LiteralConstants.TRANSACTION_SGST).toString());
					lPercentage.put(LiteralConstants.TRANSACTION_IGST, lOrderTcDetails.get(LiteralConstants.TRANSACTION_IGST).toString());
					lPercentage.put(LiteralConstants.TRANSACTION_CESS, lOrderTcDetails.get(LiteralConstants.TRANSACTION_CESS).toString());
					lPercentage.put(LiteralConstants.TC_PAYABLE_ORDER_VALUE, lOrderTcDetails.get(LiteralConstants.MAX_AMOUNT).toString());
					lPercentage.put(LiteralConstants.ORDER_VALUE, lOrderValue);
					lPercentage.put(LiteralConstants.ORDER_TRANSACTION_DETAILS, lOrderTcDetails);
				}
				if (lTransactionChargesJson.getBoolean(LiteralConstants.IS_AMC_APPLICABLE_1)) {
					lPercentage.put(LiteralConstants.SELLER_AMC_TRANSACTION_DETAILS,
							lOrderWiseTcDetails.getJSONObject(LiteralConstants.SELLER_AMC_TRANSACTION_DETAILS));
				}
				lPercentage.put(LiteralConstants.IS_TC_APPLICABLE_1, lTransactionChargesJson.getBoolean(LiteralConstants.IS_TC_APPLICABLE_1));
				lPercentage.put(LiteralConstants.IS_AMC_APPLICABLE_1, lTransactionChargesJson.getBoolean(LiteralConstants.IS_AMC_APPLICABLE_1));
				lPercentage.put("slab_wise_transaction_details", lSlabWiseTcDetails);
				lPercentage.put(LiteralConstants.NET_TRANSACTION_DETAILS, lNetTcDetails);
				lPercentage.put(LiteralConstants.NET_PAYABLE_AMOUNT, lNetPaybelAmount);
				lPercentage.put(LiteralConstants.IS_NEW_PAYMENT_STRUCTURE_1, true);
			}
		} else if (lOrder.getWfStatus().equals(WorkflowConstants.GEM_CHALLAN_STATUS_WAITING_FOR_PAYMENT_CONFIRMATION)
				|| (lOrder.getWfStatus().equals(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_CONFIRMATION))) {
			String lPaymentId = lOrder.getPaymentId();
			String lPercentageQuery = QueryHelper.getQueryByName("select_order_payment_transaction");
			LMDataAccessObject lAccessObject = new LMDataAccessObject();
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(lPaymentId);
			List<HashMap<String, Object>> lPercentageQueryResult = lAccessObject.fetchValues(lPercentageQuery,
					lQueryParam);
			String lBankTransactionId = "";
			boolean isNewPaymentStructure = false;
			if (lPercentageQueryResult.get(0).get(LiteralConstants.BANK_TRANSACTION_ID) != null) {
				lBankTransactionId = lPercentageQueryResult.get(0).get(LiteralConstants.BANK_TRANSACTION_ID).toString();
			}
			if (lPercentageQueryResult.get(0).get(LiteralConstants.IS_NEW_PAYMENT_STRUCTURE_1) != null
					&& lPercentageQueryResult.get(0).get(LiteralConstants.IS_NEW_PAYMENT_STRUCTURE_1).toString().equalsIgnoreCase("Y")) {
				lPercentage = new JSONObject(lPercentageQueryResult.get(0).get(LiteralConstants.TC_DETAILS).toString());
			} else {
				BigDecimal lPercentageCharge = new BigDecimal(
						lPercentageQueryResult.get(0).get(LiteralConstants.PERCENTAGE_CHARGE).toString());
				BigDecimal lPercentageCGST = new BigDecimal(
						lPercentageQueryResult.get(0).get(LiteralConstants.PERCENTAGE_CGST_1).toString());
				BigDecimal lPercentageSGST = new BigDecimal(
						lPercentageQueryResult.get(0).get(LiteralConstants.PERCENTAGE_SGST).toString());
				BigDecimal lPercentageIGST = new BigDecimal(
						lPercentageQueryResult.get(0).get(LiteralConstants.PERCENTAGE_IGST).toString());
				BigDecimal lPercentageCESS = new BigDecimal(
						lPercentageQueryResult.get(0).get(LiteralConstants.PERCENTAGE_CESS).toString());
				BigDecimal lTransactionCharge = new BigDecimal(
						lPercentageQueryResult.get(0).get(LiteralConstants.AMOUNT_WITHOUT_TAX_2).toString());
				BigDecimal lCGST = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.CGST_1).toString()).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lSGST = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.SGST_1).toString()).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lIGST = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.IGST_1).toString()).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lCESS = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.CESS_1).toString()).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lNetTransactionCharge = new BigDecimal(
						lPercentageQueryResult.get(0).get(LiteralConstants.AMOUNT_UPPERCASE).toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);

				lPercentage.put(LiteralConstants.PERCENTAGE_CHARGE, lPercentageCharge);
				lPercentage.put(LiteralConstants.PERCENTAGE_CSGT, lPercentageCGST);
				lPercentage.put(LiteralConstants.PERCENTAGE_SGST, lPercentageSGST);
				lPercentage.put(LiteralConstants.PERCENTAGE_IGST, lPercentageIGST);
				lPercentage.put(LiteralConstants.PERCENTAGE_CESS, lPercentageCESS);
				lPercentage.put(LiteralConstants.TRANSACTION_CHARGE, lTransactionCharge);
				lPercentage.put(LiteralConstants.TOTAL_TRANSACTION_CHARGE, lNetTransactionCharge);
				lPercentage.put(LiteralConstants.TRANSACTION_CGST, lCGST);
				lPercentage.put(LiteralConstants.TRANSACTION_SGST, lSGST);
				lPercentage.put(LiteralConstants.TRANSACTION_IGST, lIGST);
				lPercentage.put(LiteralConstants.TRANSACTION_CESS, lCESS);
				lPercentage.put(LiteralConstants.TC_PAYABLE_ORDER_VALUE, lOrderValue);
				lPercentage.put(LiteralConstants.ORDER_VALUE, lOrderValue);
				lPercentage.put(LiteralConstants.NET_PAYABLE_AMOUNT, lNetTransactionCharge);
				lPercentage.put(LiteralConstants.IS_TC_APPLICABLE_1, true);
				lPercentage.put(LiteralConstants.IS_AMC_APPLICABLE_1, false);
				lPercentage.put(LiteralConstants.IS_NEW_PAYMENT_STRUCTURE_1, false);
			}
			lTdsTransactionAmount = new BigDecimal(lPercentageQueryResult.get(0).get(LiteralConstants.AMOUNT_WITHOUT_TAX_2).toString())
					.setScale(2, BigDecimal.ROUND_HALF_EVEN);
			lPercentage.put(LiteralConstants.BANK_TRANSACTION_ID, lBankTransactionId);
		}

		if (lPercentage.length() != 0 && isTdsApplicable) {
			if (lTdsTransactionAmount.compareTo(new BigDecimal(WorkflowConstants.GEM_ZERO)) == 0) {
				if (lPercentage.has(LiteralConstants.NET_TRANSACTION_DETAILS)) {
					lTdsTransactionAmount = (BigDecimal) lPercentage.optJSONObject(LiteralConstants.NET_TRANSACTION_DETAILS)
							.get(LiteralConstants.TRANSACTION_CHARGE);
				} else {
					lTdsTransactionAmount = (BigDecimal) lPercentage.get(LiteralConstants.TRANSACTION_CHARGE);
				}
			}
			lTdsTransactionAmount = lTdsTransactionAmount.setScale(2, BigDecimal.ROUND_HALF_EVEN);
			SellerTdsLedgerMaster lSellerTdsLedgerMaster = lIRevenueService.sellerTdsLedgerMaster(
					lOrder.getSeller().getOrganizationId(), pContractNumber, lTdsTransactionAmount,
					lOrder.getPanNumber(), false, null, lFinancialYear, false);
			lPercentage.put("is_tds_applicable", lSellerTdsLedgerMaster.getIsTdsApplicable().equalsIgnoreCase("1"));
			/* START changes for GEMFMT-2705 */
			if(!lPercentage.has(LiteralConstants.TDS_AMOUNT)) {
				lPercentage.put(LiteralConstants.TDS_AMOUNT,
						lSellerTdsLedgerMaster.getTdsAmount().setScale(2, BigDecimal.ROUND_HALF_EVEN));
			}
			/* END changes for GEMFMT-2705 */
			lPercentage.put("is_threshold_transaction", lSellerTdsLedgerMaster.getIsThresholdTransaction());

			if (lSellerTdsLedgerMaster.getIsTdsApplicable().equalsIgnoreCase("1")
					&& !(lOrder.getWfStatus().equals(WorkflowConstants.GEM_CHALLAN_STATUS_WAITING_FOR_PAYMENT_CONFIRMATION)
							|| lOrder.getWfStatus().equals(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_CONFIRMATION))) {
				BigDecimal lNetPayableAmount = new BigDecimal(lPercentage.getString(LiteralConstants.NET_PAYABLE_AMOUNT))
						.subtract(lSellerTdsLedgerMaster.getTdsAmount()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				lPercentage.put("net_payable_amount", lNetPayableAmount);
				JSONObject lNetTransactionDetails = lPercentage.optJSONObject("net_transaction_details");
				// START changes for GEMFMT-2705
				if (lNetTransactionDetails != null) {
					if (!lNetTransactionDetails.has(LiteralConstants.TDS_AMOUNT)) {
						lNetTransactionDetails.put(LiteralConstants.TDS_AMOUNT,
								lSellerTdsLedgerMaster.getTdsAmount().setScale(2, BigDecimal.ROUND_HALF_EVEN));
					}
					lNetTransactionDetails.put(LiteralConstants.TOTAL_TRANSACTION_CHARGE, lNetPayableAmount);
					lPercentage.put("net_transaction_details", lNetTransactionDetails);
				}

				JSONObject lOrderTransactionDetails = lPercentage.optJSONObject(LiteralConstants.ORDER_TRANSACTION_DETAILS);
				if (lOrderTransactionDetails != null) {
					if (!lOrderTransactionDetails.has(LiteralConstants.TDS_AMOUNT)) {
						lOrderTransactionDetails.put(LiteralConstants.TDS_AMOUNT,
								lSellerTdsLedgerMaster.getTdsAmount().setScale(2, BigDecimal.ROUND_HALF_EVEN));
					}
					lPercentage.put("order_transaction_details", lOrderTransactionDetails);
				}
			}
		} else {
			lPercentage.put(LiteralConstants.IS_TDS_APPLICABLE_1, false);
		}
		String lFinancialYearWithDate = DateUtility.getFinancialYearFromDateWithDate(lOrder.getCreateOn());
		Map<String, BigDecimal> lTdsAndTransactionChargeCumulation = lIRevenueService
				.cumulativeTransactionAndTdsCharges(lOrder.getSeller().getPanNumber(), lFinancialYearWithDate);

		lPercentage.put("cumulative_tds_amount",
				lTdsAndTransactionChargeCumulation.get(LiteralConstants.TDS_AMOUNT_1).setScale(2, BigDecimal.ROUND_HALF_EVEN));
		lPercentage.put("cumulative_tc_amount",
				lTdsAndTransactionChargeCumulation.get("tc_amount").setScale(2, BigDecimal.ROUND_HALF_EVEN));

		LoggerUtility.printDebugLog(LOGGER, "Leaving getTaxPercentage : lPercentage : %s", lPercentage.toString());

		return lPercentage;
	}

	public JSONObject updateOrderPaymentStatus(Order pOrder) throws SystemException, JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in Update Order Payment Status ::pOrder :: %s", pOrder);
		JSONObject lResponse = new JSONObject();
		try {
			pOrder.setContract(new Contract());
			pOrder.getContract().setNumber(pOrder.getNumber());
			String lOrderNumber = pOrder.getContract().getNumber();
			Order lDBOrder = fetchOrderfromDB(lOrderNumber);
			lDBOrder.setWfAction(pOrder.getWfAction());
			lDBOrder.setPaymentId(pOrder.getPaymentId());
			lDBOrder.setPaymentTransactionCharge(pOrder.getPaymentTransactionCharge());
			if (!pOrder.isStatusUpdateTransaction() && (lDBOrder.getWfStatus()
					.equalsIgnoreCase(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT)
					|| lDBOrder.getWfStatus().equalsIgnoreCase(WorkflowConstants.GEM_CHALLAN_STATUS_WAITING_FOR_PAYMENT_CONFIRMATION)))
				lResponse = updateAndRoute(lDBOrder);
			else
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.STATUS_SUCCESS);

			String lFinancialYear = DateUtility.getFinancialYearFromDateWithoutDate(lDBOrder.getCreateOn());
			
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			if (JSONUtility.isSuccessResponse(lResponse) && (pOrder.getWfAction().equals(WfActionConstants.paymentSuccessful)
					|| pOrder.getWfAction().equals(WfActionConstants.paymentFailed))) {
				IRevenueService lIRevenueService = new RevenueServiceImpl();
				if (lDBOrder.getIsSlabWiseTcApplicable().equalsIgnoreCase("Y")) {
					boolean isSellerPaidAmc = lIRevenueService.isSellerPaidAmc(lDBOrder.getSeller().getPanNumber(),
							lFinancialYear);
					if (!isSellerPaidAmc) {
						String lQuery = "select is_amc_applicable from order_payment_transaction where payment_id = ?";
						List<String> lQueryParam = new ArrayList<>();
						lQueryParam.add(pOrder.getPaymentId());
						List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery, lQueryParam);
						if (StringUtils.isNotEmpty(lDataList)) {
							String lIsAmcApplicable = lDataList.get(0).get(LiteralConstants.IS_AMC_APPLICABLE_1).toString();
							if (lIsAmcApplicable.equalsIgnoreCase("Y")) {
								SellerAmcDetails lSellerAmcDetails = new SellerAmcDetails();
								lSellerAmcDetails.setOrgId(lDBOrder.getSeller().getOrganizationId());
								lSellerAmcDetails.setPanNumber(lDBOrder.getSeller().getPanNumber());
								lSellerAmcDetails.setPaymentId(pOrder.getPaymentId());
								IOrderServiceHelper orderServiceHelper = new OrderServiceHelperImpl();
								if (pOrder.getWfAction().equals(WfActionConstants.paymentSuccessful)) {
									lSellerAmcDetails.setTransactionStatus(LiteralConstants.SUCCESS);
									lSellerAmcDetails.setIsActive("Y");
									try {
										// Rollback the orders from WFSP/WFEC to WFSC/OA
										List<String> lSelectQueryParam = new ArrayList<>();
										lSelectQueryParam.add(WfStatusConstants.WAITING_FOR_SELLER_PAYMENT);
										lSelectQueryParam.add(WfStatusConstants.WAITING_FOR_EPBG_CONFIRMATION);
										lSelectQueryParam.add(lDBOrder.getSeller().getPanNumber());
										lSelectQueryParam.add("Y");
										lSelectQueryParam
												.add(ConfigReader.getProperty(LiteralConstants.FY_TRANSACTION_CUT_CHARGE_LIMIT));
										lSelectQueryParam.add(lOrderNumber);

										orderServiceHelper.rollBackOrders(lSelectQueryParam, true,
												DateUtility.getFinancialYearFromDateWithDate(lDBOrder.getCreateOn()));

									} catch (Exception ex) {
										throw new SystemException("1221", ex);
									}
								} else if (pOrder.getWfAction().equals(WfActionConstants.paymentFailed)) {
									lSellerAmcDetails.setTransactionStatus(LiteralConstants.FAILURE);
									lSellerAmcDetails.setIsActive("N");
									try {
										BigDecimal lAmcLimit = new BigDecimal(ConfigReader.getProperty(LiteralConstants.AMC_LIMIT));
										BigDecimal lRemainingInCurrentFy = lAmcLimit.subtract(
												new BigDecimal(lIRevenueService.getOrderTotalForCurrentFinancialYear(
														lDBOrder.getSeller().getPanNumber(),
														DateUtility.getFinancialYearFromDateWithoutDate(
																lDBOrder.getCreateOn()))));
										// Rollback the orders from WFSP/WFEC to WFSC/OA
										List<String> lSelectQueryParam = new ArrayList<>();
										lSelectQueryParam.add(WfStatusConstants.WAITING_FOR_SELLER_PAYMENT);
										lSelectQueryParam.add(WfStatusConstants.WAITING_FOR_EPBG_CONFIRMATION);
										lSelectQueryParam.add(lDBOrder.getSeller().getPanNumber());
										lSelectQueryParam.add("Y");
										lSelectQueryParam.add(lRemainingInCurrentFy.toString());

										orderServiceHelper.rollBackOrders(lSelectQueryParam, false,
												DateUtility.getFinancialYearFromDateWithDate(lDBOrder.getCreateOn()));

									} catch (Exception ex) {
										throw new SystemException("1221", ex);
									}
								}
								lIRevenueService.updateSellerAmcDetails(lSellerAmcDetails);
							}
						}
					}
				}
				String lQuery = "select REQUEST_DATE, is_tds_applicable, tan_number from order_payment_transaction where payment_id = ?";
				List<String> lQueryParam = new ArrayList<>();
				lQueryParam.add(pOrder.getPaymentId());
				List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery, lQueryParam);
				if (StringUtils.isNotEmpty(lDataList)) {
					String lIsTdsApplicable = lDataList.get(0).get(LiteralConstants.IS_TDS_APPLICABLE_1).toString();
					String lTanNumber = lDataList.get(0).get(LiteralConstants.TAN_NUMBER) == null ? "": lDataList.get(0).get(LiteralConstants.TAN_NUMBER).toString();
					LocalDate lRequestDate = new SimpleDateFormat(LiteralConstants.DATETIME_FORMAT)
							.parse(lDataList.get(0).get(LiteralConstants.REQUEST_DATE).toString()).toInstant()
							.atZone(ZoneId.systemDefault()).toLocalDate();
					LocalDate lTdsCutOffData = StringUtils
							.getDateFromString(ConfigReader.getProperty("TDS_CUT_OFF_DATE")).toInstant()
							.atZone(ZoneId.systemDefault()).toLocalDate();
					LocalDate lTanCutOffDate = StringUtils
							.getDateFromString(ConfigReader.getProperty("TAN_CUTOFF_DATE")).toInstant()
							.atZone(ZoneId.systemDefault()).toLocalDate();
					if (lRequestDate.isEqual(lTdsCutOffData) || lRequestDate.isAfter(lTdsCutOffData)) {
						if (!((lRequestDate.isEqual(lTanCutOffDate) || lRequestDate.isAfter(lTanCutOffDate))
								&& lIsTdsApplicable.equalsIgnoreCase("0") && lTanNumber.isEmpty())) {
							if (pOrder.getWfAction().equals(WfActionConstants.paymentSuccessful)) {
								lIRevenueService.sellerTdsTransactionStatusHandler(
										lDBOrder.getSeller().getOrganizationId(), pOrder.getNumber(), LiteralConstants.SUCCESS,
										pOrder.getPaymentId(), lDBOrder.getPanNumber(), lFinancialYear);
							} else if (pOrder.getWfAction().equals(WfActionConstants.paymentFailed)) {
								lIRevenueService.sellerTdsTransactionStatusHandler(
										lDBOrder.getSeller().getOrganizationId(), pOrder.getNumber(), LiteralConstants.FAILURE,
										pOrder.getPaymentId(), lDBOrder.getPanNumber(), lFinancialYear);
							}
						}

					}

				} else {
					throw new SystemException("1224", "Unable to find record for payment id " + pOrder.getPaymentId());
				}
			} else if (!JSONUtility.isSuccessResponse(lResponse)) {
				throw new SystemException("1224", LiteralConstants.ERROR_WHILE_UPDATING_ORDER_PAYMENT_STATUS);
			}
			if (JSONUtility.isSuccessResponse(lResponse) && (pOrder.getWfAction().equals(WfActionConstants.paymentSuccessful))){
				IRevenueService lIRevenueService =  new RevenueServiceImpl();
				lIRevenueService.insertTransactionEinvoiceData(pOrder,lmDataAccessObject);
			}
		} catch (Exception e) {
			LOGGER.fatal(LiteralConstants.ERROR_WHILE_UPDATING_ORDER_PAYMENT_STATUS, e);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.ERROR_WHILE_UPDATING_ORDER_PAYMENT_STATUS);
			throw new SystemException("1224", LiteralConstants.ERROR_WHILE_UPDATING_ORDER_PAYMENT_STATUS);
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving update order payment status lResponse :: " + lResponse);
		}
		return lResponse;
	}

	public JSONObject initiateOrderPayment(String pContractNumber, JSONObject pAddress, String pTanNumber) {
		JSONObject lResponse = new JSONObject();
		TransactionManager lTransactionManager = new TransactionManager();
		try {
			JSONObject lRequestData = new JSONObject();
			Order lOrder = this.getOrder(pContractNumber);
			String lState = pAddress.optString(WorkflowConstants.STATE, "");
			boolean isTdsApplicable = StringUtils.isNotBlank(pTanNumber);
			JSONObject lTransactionChargeDetails = this.getTaxPercentage(pContractNumber, lState, isTdsApplicable);
			BigDecimal lBigDecimalTransactionCharge = new BigDecimal(
					lTransactionChargeDetails.get(LiteralConstants.NET_PAYABLE_AMOUNT).toString());
			Date dateRequest = new Date();
			Long lCurrentTimeInMillSeconds = dateRequest.getTime();
			String lFinancialYear = DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn());

			String lClientId = ConfigReader.getProperty(LiteralConstants.PAYMENT_GATEWAY_CLIENT_ID);
			String lClientToken = ConfigReader.getProperty(LiteralConstants.PAYMENT_GATEWAY_CLIENT_TOKEN);
			String lBankIfscCode = ConfigReader.getProperty("GEM_BANK_ACCOUNT_IFSC");
			String lBankAccountNumber = ConfigReader.getProperty("GEM_BANK_ACCOUNT_NUMBER");
			String lBankAccountHolderName = ConfigReader.getProperty("GEM_BANK_ACCOUNT_NAME");
			String lRedirectURL = ConfigReader.getProperty("PAYMENT_GATEWAY_REDIRECT_URL");
			String lPaymentGatewayURL = ConfigReader.getProperty("PAYMENT_GATEWAY_URL");

			String lRequestDate = lCurrentTimeInMillSeconds.toString();
			String lBillNumber = lCurrentTimeInMillSeconds.toString();
			String lPaymentId = lCurrentTimeInMillSeconds.toString();
			String lTransactionCharge = lBigDecimalTransactionCharge.setScale(2, BigDecimal.ROUND_HALF_EVEN).toString();
			String lOrderId = lOrder.getContract().getNumber();
			String lBuyerId = lOrder.getSeller().getOrganizationId();
			String lAuthenticationData = "";

			if (ConfigReader.getProperty(LiteralConstants.PAYMENT_NEW_CHECKSUM_ENABLED) != null
					&& ConfigReader.getProperty(LiteralConstants.PAYMENT_NEW_CHECKSUM_ENABLED).equalsIgnoreCase(WorkflowConstants.GEM_No)) {
				// Old authenticationtoken
				lAuthenticationData = lPaymentId + ":" + lClientId + ":" + lRequestDate + ":" + lBillNumber + ":"
						+ lTransactionCharge + ":" + lClientToken + ":" + lRedirectURL;
			} else {
				// New authenticationtoken
				lAuthenticationData = lPaymentId + ":" + lClientId + ":" + lRequestDate + ":" + lBillNumber + ":"
						+ lTransactionCharge + ":" + lClientToken + ":" + lRedirectURL + ":" + lBankIfscCode + ":"
						+ lBankAccountNumber + ":" + lBankAccountHolderName + ":" + lOrderId;
			}
			// paymentid:clientid:request_date:token_no:amount:client_token:redirect_url:bank_ifsc_code:sbank_acc_no:sbank_acc_name:orderid

			String lAuthenticationToken = EncryptionUtility.generateMD5(lAuthenticationData);

			lRequestData.put(LiteralConstants.CLIENT_ID_1, lClientId);
			lRequestData.put(LiteralConstants.PAYMENT_ID, lPaymentId);
			lRequestData.put(LiteralConstants.REDIRECT_URL, lRedirectURL);
			lRequestData.put(LiteralConstants.REQUEST_DATE_1, lRequestDate);
			lRequestData.put(LiteralConstants.AUTHENTICATION, lAuthenticationToken);
			lRequestData.put(LiteralConstants.CATEGORY, "Fulfilment-Order-Transaction");

			JSONObject lPayload = new JSONObject();
			lPayload.put(LiteralConstants.BILL_NUMBER, lBillNumber);
			lPayload.put(LiteralConstants.BANK_IFSC_CODE, lBankIfscCode);
			lPayload.put(LiteralConstants.BANK_ACC_NUMBER, lBankAccountNumber);
			lPayload.put(LiteralConstants.BANK_ACC_NAME, lBankAccountHolderName);
			lPayload.put(LiteralConstants.AMOUNT, lTransactionCharge);
			lPayload.put(LiteralConstants.ORDER_ID, lOrderId);
			lPayload.put(LiteralConstants.BUYER_ID, lBuyerId);
			// CCAvenue
			lPayload.put(LiteralConstants.BILLING_NAME, lOrder.getSeller().getOrganizationName().replace("'", ""));
			String lAddress = pAddress.optString(WorkflowConstants.FLAT_DOOR_BLOCK, "") + pAddress.optString(WorkflowConstants.BUILDING, "")
					+ pAddress.optString(WorkflowConstants.ROAD_STREET_POST, "") + pAddress.optString(WorkflowConstants.AREA_LOCALITY, "");
			lPayload.put(WorkflowConstants.BILLING_ADDRESS_1, lAddress.replace("'", ""));
			lPayload.put(LiteralConstants.BILLING_CITY, pAddress.optString(WorkflowConstants.TOWN_CITY_DISTRICT, "").replace("'", ""));
			lPayload.put(LiteralConstants.BILLING_STATE, pAddress.optString(WorkflowConstants.STATE, "").replace("'", ""));
			lPayload.put(LiteralConstants.BILLING_ZIP, pAddress.optString(WorkflowConstants.PINCODE_1, ""));
			lPayload.put(LiteralConstants.BILLING_COUNTRY, pAddress.optString(WorkflowConstants.COUNTRY, "").replace("'", ""));
			lPayload.put(LiteralConstants.BILLING_TEL, pAddress.optString(WorkflowConstants.MOBILE_NO, ""));
			lPayload.put(LiteralConstants.BILLING_EMAIL, pAddress.optString(WorkflowConstants.EMAILID, ""));
			lPayload.put("product_info", "GEM-TRANSACTION-CHARGES");
			// CCAvenue
			lPayload.put("request_type", "OF");
			lPayload.put(LiteralConstants.SELLER_NAME, lOrder.getSeller().getOrganizationName());
//			lPayload.put("request_ip","-");			
			lRequestData.put(WorkflowConstants.PAYLOAD, lPayload);
			lTransactionManager.begin();

			BigDecimal lTdsTransactionCharge;
			if (lTransactionChargeDetails.has(LiteralConstants.NET_TRANSACTION_DETAILS)) {
				lTdsTransactionCharge = (BigDecimal) lTransactionChargeDetails.optJSONObject(LiteralConstants.NET_TRANSACTION_DETAILS)
						.get(LiteralConstants.TRANSACTION_CHARGE);
			} else {
				lTdsTransactionCharge = (BigDecimal) lTransactionChargeDetails.get(LiteralConstants.TRANSACTION_CHARGE);
			}

			IRevenueService lIRevenueService = new RevenueServiceImpl();
			SellerTdsLedgerMaster lSellerTdsLedgerMaster;
			if(isTdsApplicable) {
				lSellerTdsLedgerMaster = lIRevenueService.sellerTdsLedgerMaster(
						lOrder.getSeller().getOrganizationId(), pContractNumber, lTdsTransactionCharge,
						lOrder.getPanNumber(), true, lPaymentId, lFinancialYear, false);
			} else {
				lSellerTdsLedgerMaster = SellerTdsLedgerMaster.builder().tdsAmount(new BigDecimal(WorkflowConstants.GEM_ZERO)).build();
			}

			LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
			String lStrInsertPaymentTransaction = QueryHelper.getQueryByName("insert_order_payment_transaction");
			List lOrderPaymentTransactionParamList = new ArrayList();
			lOrderPaymentTransactionParamList.add(lPaymentId);
			lOrderPaymentTransactionParamList.add(lBillNumber);
			lOrderPaymentTransactionParamList.add(pContractNumber);
			lOrderPaymentTransactionParamList.add(StringUtils.getDateAsString(dateRequest));
			lOrderPaymentTransactionParamList.add(lBigDecimalTransactionCharge);
			lOrderPaymentTransactionParamList.add(lBuyerId);
			if (!lTransactionChargeDetails.getBoolean(LiteralConstants.IS_NEW_PAYMENT_STRUCTURE_1)) {
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get(LiteralConstants.TRANSACTION_CGST).toString());
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get(LiteralConstants.TRANSACTION_SGST).toString());
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get(LiteralConstants.TRANSACTION_IGST).toString());
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get(LiteralConstants.TRANSACTION_CESS).toString());
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get(LiteralConstants.TRANSACTION_CHARGE).toString());
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get(LiteralConstants.PERCENTAGE_CHARGE).toString());
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get(LiteralConstants.PERCENTAGE_CSGT).toString());
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get(LiteralConstants.PERCENTAGE_SGST).toString());
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get(LiteralConstants.PERCENTAGE_IGST).toString());
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get(LiteralConstants.PERCENTAGE_CESS).toString());
				lOrderPaymentTransactionParamList.add("N");
				lOrderPaymentTransactionParamList.add("Y");
				lOrderPaymentTransactionParamList.add("N");
			} else {
				JSONObject lNetTcDetails = lTransactionChargeDetails.getJSONObject(LiteralConstants.NET_TRANSACTION_DETAILS);
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get(LiteralConstants.TRANSACTION_CGST).toString());
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get(LiteralConstants.TRANSACTION_SGST).toString());
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get(LiteralConstants.TRANSACTION_IGST).toString());
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get(LiteralConstants.TRANSACTION_CESS).toString());
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get(LiteralConstants.TRANSACTION_CHARGE).toString());
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get(LiteralConstants.PERCENTAGE_CHARGE).toString());
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get(LiteralConstants.PERCENTAGE_CSGT).toString());
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get(LiteralConstants.PERCENTAGE_SGST).toString());
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get(LiteralConstants.PERCENTAGE_IGST).toString());
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get(LiteralConstants.PERCENTAGE_CESS).toString());
				lOrderPaymentTransactionParamList.add("Y");
				if (lTransactionChargeDetails.getBoolean(LiteralConstants.IS_TC_APPLICABLE_1))
					lOrderPaymentTransactionParamList.add("Y");
				else
					lOrderPaymentTransactionParamList.add("N");
				if (lTransactionChargeDetails.getBoolean(LiteralConstants.IS_AMC_APPLICABLE_1)) {
					lOrderPaymentTransactionParamList.add("Y");
					SellerAmcDetails lSellerAmcDetails = new SellerAmcDetails();
					lSellerAmcDetails.setOrgId(lOrder.getSeller().getOrganizationId());
					lSellerAmcDetails.setPanNumber(lOrder.getSeller().getPanNumber());
					lSellerAmcDetails.setPaymentId(lPaymentId);
					lSellerAmcDetails.setTransactionStatus(LiteralConstants.PENDING);
					lSellerAmcDetails.setAmcFinancialYear(lFinancialYear);
					lSellerAmcDetails.setIsActive("Y");
					lIRevenueService.createSellerAmcDetails(lSellerAmcDetails);
					IOrderServiceHelper orderServiceHelper = new OrderServiceHelperImpl();
					orderServiceHelper.rollBackOrders(lOrder, lMDataAccessObject);
				} else
					lOrderPaymentTransactionParamList.add("N");
			}
			lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.toString());
			lOrderPaymentTransactionParamList.add(LiteralConstants.PENDING);
			lOrderPaymentTransactionParamList.add(lRequestData.toString());
			lOrderPaymentTransactionParamList.add(pAddress.toString());
			lOrderPaymentTransactionParamList
					.add(lTransactionChargeDetails.optBoolean(LiteralConstants.IS_TDS_APPLICABLE_1, false) ? 1 : 0);
			lOrderPaymentTransactionParamList.add(lSellerTdsLedgerMaster.getTdsAmount());
			lOrderPaymentTransactionParamList.add(StringUtils.getDateAsString(dateRequest));
			lOrderPaymentTransactionParamList.add(pTanNumber);

			int lQueryStatus = lMDataAccessObject.executeUpdate(lStrInsertPaymentTransaction,
					lOrderPaymentTransactionParamList);
			if (lQueryStatus != 1)
				throw new SystemException("1000", "Unable to intitiate payment transaction");

			lOrder.setWfAction("paymentPending");
			lOrder.setPaymentId(lBillNumber);
			lOrder.setPaymentTransactionCharge(lBigDecimalTransactionCharge);
			JSONObject lOrderPaymentResponse = this.updateOrderPaymentStatus(lOrder);

			/*
			 * if (!JSONUtility.isSuccessResponse(lOrderPaymentResponse)) { throw new
			 * SystemException("1002",
			 * "Your payment has not initiated due to some system issue, please try again");
			 * }
			 */

			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(LiteralConstants.DATA, lRequestData);
			lResponse.put("payment_gateway_url", lPaymentGatewayURL);
			lTransactionManager.commit();
		} catch (SystemException e) {
			LOGGER.fatal("Error while inititating payment for contract_number" + pContractNumber, e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {

			}
		} catch (Exception e) {
			LOGGER.fatal("Error while inititating payment for contract_number" + pContractNumber, e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {

			}
		} finally {
			lTransactionManager.rollback();
		}
		return lResponse;
	}

	public JSONObject updateOrderPaymentStatus(String pOrderPaymentDetails) {
		JSONObject lResponse = new JSONObject();
		TransactionManager lTransactionManager = new TransactionManager();
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		String lFinancialYear = DateUtility.getFinancialYearWithoutDate();
		boolean isTransactionRolledBack = false;
		try {
			lTransactionManager.begin();
			JSONObject lJsonResponseData = new JSONObject(pOrderPaymentDetails);
			LoggerUtility.printDebugLog(LOGGER, "OrderTransactionResponse- %s", lJsonResponseData.toString());
			String lResponseCode = "";
			String lResponseStatus = "";
			String lResponseMessage = "";
			String lClientToken = ConfigReader.getProperty(LiteralConstants.PAYMENT_GATEWAY_CLIENT_TOKEN);
			if (lJsonResponseData.has(LiteralConstants.RESPONSE_CODE)) {
				lResponseCode = lJsonResponseData.getString(LiteralConstants.RESPONSE_CODE);
				if (lJsonResponseData.has(LiteralConstants.RESPONSE_STATUS))
					lResponseStatus = lJsonResponseData.getString(LiteralConstants.RESPONSE_STATUS);
				if (lJsonResponseData.has(LiteralConstants.RESPONSE_MESSAGE))
					lResponseMessage = lJsonResponseData.getString(LiteralConstants.RESPONSE_MESSAGE);
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(LiteralConstants.DATA, "Error while processing payment. Kindly try again.");
			} else if (lJsonResponseData.has(WorkflowConstants.PAYLOAD)) {
				String lStrTransactionDate = "";
				Date lDateTransactionDate = null;
				String lBankReferenceId = "";
				String lAmountPaid = "";
				String lBillNumber = "";
				String lPaymentStatus = "";
				String lPaymentGatewayName = "";
				String lOrderId = "";
				String lResponseAuthenticationToken = "";
				String lGemReceiptNumber = "";
				if (lJsonResponseData.has(LiteralConstants.TRANS_DATE)) {
					try {
						lStrTransactionDate = lJsonResponseData.getString(LiteralConstants.TRANS_DATE);
						SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
						lDateTransactionDate = lTransactionDateFormat.parse(lStrTransactionDate);
					} catch (Exception e) {
						LOGGER.fatal("OrderTransactionDataParseIssue", e);
						lDateTransactionDate = new Date();
					}
				}
				if (lJsonResponseData.has(LiteralConstants.AUTHENTICATION))
					lResponseAuthenticationToken = lJsonResponseData.getString(LiteralConstants.AUTHENTICATION);
				JSONObject lPayloadData = lJsonResponseData.getJSONObject(WorkflowConstants.PAYLOAD);
				if (lPayloadData.has(LiteralConstants.BANK_REFERENCE_ID))
					lBankReferenceId = lPayloadData.getString(LiteralConstants.BANK_REFERENCE_ID);
				if (lPayloadData.has(LiteralConstants.AMOUNT_PAID))
					lAmountPaid = lPayloadData.getString(LiteralConstants.AMOUNT_PAID);
				if (lPayloadData.has(LiteralConstants.BILL_NUMBER))
					lBillNumber = lPayloadData.getString(LiteralConstants.BILL_NUMBER);
				if (lPayloadData.has(LiteralConstants.PAYMENT_STATUS))
					lPaymentStatus = lPayloadData.getString(LiteralConstants.PAYMENT_STATUS);
				if (lPayloadData.has(LiteralConstants.PAYMENT_GATEWAY_NAME))
					lPaymentGatewayName = lPayloadData.getString(LiteralConstants.PAYMENT_GATEWAY_NAME);
				if (lPayloadData.has(LiteralConstants.ORDER_ID))
					lOrderId = lPayloadData.getString(LiteralConstants.ORDER_ID);

				StringBuilder lAuthenticationTokenData = new StringBuilder();
				lAuthenticationTokenData.append(lBankReferenceId);
				lAuthenticationTokenData.append(":");
				lAuthenticationTokenData.append(lAmountPaid);
				lAuthenticationTokenData.append(":");
				lAuthenticationTokenData.append(lBillNumber);
				lAuthenticationTokenData.append(":");
				lAuthenticationTokenData.append(lClientToken);

				String lAuthenticationToken = EncryptionUtility.generateMD5(lAuthenticationTokenData.toString());

				if (!lAuthenticationToken.equals(lResponseAuthenticationToken)) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
							"Error while processing payment. Kindly try again.");
				}

				JSONObject mailDetails = new JSONObject();
				mailDetails.put(WorkflowConstants.ORDER_NUMBER, lOrderId);
				mailDetails.put(LiteralConstants.CONTRACT_NUMBER, lOrderId);
				mailDetails.put(WorkflowConstants.REFERENCE_NUMBER, lBankReferenceId);
				mailDetails.put(LiteralConstants.GEM_REFERENCE_NUMBER, lBillNumber);
				mailDetails.put(LiteralConstants.PAYMENT_DATE, lStrTransactionDate);
				mailDetails.put(WorkflowConstants.AMOUNT_IN_INR, lAmountPaid);

				if (lPaymentStatus.equalsIgnoreCase(LiteralConstants.SUCCESS)) {
					int lReceiptNumber = getOrderPaymentReceiptNumber();
					Calendar now = Calendar.getInstance();
					int year = now.get(Calendar.YEAR);
					String yearInString = String.valueOf(year);
					lGemReceiptNumber = "GEM-" + yearInString + "-" + lReceiptNumber;
				}

				String lStrInsertPaymentTransaction = "update order_payment_transaction set bank_transaction_id = ?,payment_gateway_name = ?, 	transaction_date = ?, response = ? , TRANSACTION_STATUS = ? , invoice_number = ? where payment_id = ?";
				List<String> lOrderPaymentTransactionParamList = new ArrayList<>();
				lOrderPaymentTransactionParamList.add(lBankReferenceId);
				lOrderPaymentTransactionParamList.add(lPaymentGatewayName);
				lOrderPaymentTransactionParamList.add(StringUtils.getDateAsString(lDateTransactionDate));
				lOrderPaymentTransactionParamList.add(lJsonResponseData.toString());
				lOrderPaymentTransactionParamList.add(lPaymentStatus);
				lOrderPaymentTransactionParamList.add(lGemReceiptNumber);
				lOrderPaymentTransactionParamList.add(lBillNumber);

				int lQueryStatus = lMDataAccessObject.executeUpdate(lStrInsertPaymentTransaction,
						lOrderPaymentTransactionParamList);
				if (lQueryStatus != 1)
					throw new SystemException("1000", "Unable to update payment transaction");
				IRevenueService lIRevenueService = new RevenueServiceImpl();
				if (lPaymentStatus.equalsIgnoreCase(LiteralConstants.SUCCESS)) {
					Order lOrder = this.getOrder(lOrderId);
					lOrder.setWfAction(WfActionConstants.paymentSuccessful);
					lOrder.setPaymentId(lBillNumber);
					lOrder.setPaymentTransactionCharge(new BigDecimal(lAmountPaid));
					JSONObject lOrderPaymentResponse = this.updateOrderPaymentStatus(lOrder);

					lFinancialYear = DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn());

					if (!JSONUtility.isSuccessResponse(lOrderPaymentResponse)) {
						isTransactionRolledBack = true;
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.PENDING);
						lPaymentStatus = WorkflowConstants.PENDING;
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					}

				} else if (lPaymentStatus.equalsIgnoreCase(LiteralConstants.PENDING) || lPaymentStatus.equalsIgnoreCase("Awaited")) {
					/*
					 * IOrderService lIOrderService = new OrderServiceImpl(); Order lOrder =
					 * lIOrderService.getOrder(lOrderId); lOrder.setPaymentId(lBillNumber);
					 * lOrder.setPaymentTransactionCharge(new BigDecimal(lAmountPaid));
					 * lOrder.setWfAction("paymentPending");
					 * lIOrderService.updateOrderPaymentStatus(lOrder);
					 */
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.PENDING);
				} else if (lPaymentStatus.equalsIgnoreCase(LiteralConstants.FAILURE) || lPaymentStatus.equalsIgnoreCase("Aborted")
						|| lPaymentStatus.equalsIgnoreCase(LiteralConstants.CANCELLED) || lPaymentStatus.equalsIgnoreCase("Invalid")
						|| lPaymentStatus.equalsIgnoreCase("Unsuccessful")
						|| lPaymentStatus.equalsIgnoreCase("Fraud")) {
					Order lOrder = this.getOrder(lOrderId);
					lOrder.setWfAction(WfActionConstants.paymentFailed);
					lOrder.setPaymentId(lBillNumber);
					JSONObject lOrderPaymentResponse = this.updateOrderPaymentStatus(lOrder);
					if (lPayloadData.has(LiteralConstants.PAYMENT_REMARKS))
						lResponseMessage = lPayloadData.getString(LiteralConstants.PAYMENT_REMARKS);

					lFinancialYear = DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn());
					if (!JSONUtility.isSuccessResponse(lOrderPaymentResponse)) {
						isTransactionRolledBack = true;
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.PENDING);
						lPaymentStatus = WorkflowConstants.PENDING;
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					}
				}
				lResponse.put(LiteralConstants.DATA, lPayloadData);
				if (!isTransactionRolledBack) {
					lTransactionManager.commit();
				}
				// send AMC/TC notification to seller
				lIRevenueService.sendAmcAndTcNotificationToSeller(mailDetails, lPaymentStatus, lFinancialYear);
			}
		} catch (SystemException e) {
			LOGGER.fatal("Error while updating payment for contract_number", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {

			}
		} catch (Exception e) {
			LOGGER.fatal("Error while updating payment for contract_number", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {

			}
		} finally {
			lTransactionManager.rollback();
		}
		return lResponse;
	}

	@Override
	public FileOutputStream getOrderPaymentPdf(String contractNumber, FileOutputStream fileOutputStream) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getOrderPaymentPdf : " + contractNumber);
		}
		FileInputStream input = null;
		if (contractNumber != null) {
			try {
				Order lOrder = getOrderOrNull(contractNumber);
				String pdfstorepath = ConfigReader.getProperty(LiteralConstants.PAYMENT_CHARGE_INOVICE_STORAGE_PATH);
				String lPaymentId = lOrder.getPaymentId();
				String lPercentageQuery = "select DATE_FORMAT(TRANSACTION_DATE,'%d-%b-%Y') as TRANSACTION_DATE FROM ORDER_PAYMENT_TRANSACTION where PAYMENT_ID = ?";
				LMDataAccessObject lAccessObject = new LMDataAccessObject();
				List<String> lQueryParam = new ArrayList<String>();
				lQueryParam.add(lPaymentId);
				List<HashMap<String, Object>> lPercentageQueryResult = lAccessObject.fetchValues(lPercentageQuery,
						lQueryParam);
				String lTransactionDate = lPercentageQueryResult.get(0).get(LiteralConstants.TRANSACTION_DATE_1).toString();
				SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat(WorkflowConstants.DATE_PATTERN);
				Date lDateTransactionDate = lTransactionDateFormat.parse(lTransactionDate);
				Calendar calendar = new GregorianCalendar();
				calendar.setTime(lDateTransactionDate);
				String year = String.valueOf(calendar.get(Calendar.YEAR));
				String month = String.valueOf(calendar.get(Calendar.MONTH) + 1);
				String day = String.valueOf(calendar.get(Calendar.DAY_OF_MONTH));
				String pdfFilePath = pdfstorepath + year + File.separator + month + File.separator + day
						+ File.separator + lPaymentId + ".pdf";
				File pdfFile = new File(pdfFilePath);
				boolean fileExists = pdfFile.exists();
				if (fileExists) {
					input = new FileInputStream(pdfFile);
					int c;
					while ((c = input.read()) != -1) {
						fileOutputStream.write(c);
					}
					if (LOGGER.isDebugEnabled()) {
						LOGGER.debug("leaving generateInvoicePDF successfully");
					}
				} else {
					IWorkflowEvent lWorkflowEvent = (IWorkflowEvent) ServiceUtil.getInstance()
							.getBean("GeneratePaymentReceipt");
					lWorkflowEvent.execute(lOrder);
					pdfFile = new File(pdfFilePath);
					fileExists = pdfFile.exists();
					if (fileExists) {
						input = new FileInputStream(pdfFile);
						int c;
						while ((c = input.read()) != -1) {
							fileOutputStream.write(c);
						}
					}
				}
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in getOrderPaymentPdf : ", syex);
				return null;
			} catch (Exception ex) {
				LOGGER.fatal("Exception in getOrderPaymentPdf : ", ex);
				return null;
			} finally {
				if (input != null) {
					try {
						input.close();
					} catch (IOException e) {
						LOGGER.fatal("Exception in getOrderPaymentPdf : ", e);
					}
				}
			}
		}
		return fileOutputStream;
	}

	public JSONObject orderCancellationBuyerRequest(String pOrderNumber, String pRejectionReason,
			String lnewContractEndDate, String pInputDetails) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in orderCancellationBuyerRequest : " + pOrderNumber);
		}
		JSONObject lResponse = new JSONObject();
		Order lDbOrder = null;
		ICautionMoneyService lCautionServiceImpl = new CautionMoneyServiceImpl();
		String lPenaltyAmount = "0";
		try {
			JSONObject pAmendmentDetailsJSON = new JSONObject(pInputDetails);
			String lTransactionCutChargeLimit = ConfigReader.getProperty(LiteralConstants.TRANSACTION_CUT_CHARGE_LIMIT);
			lDbOrder = getOrder(pOrderNumber);
			if (lDbOrder == null) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order not found invalid order number");
			} else {
				if (lDbOrder.getWfStage().equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_CANCELLED)) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "order already in cancelled State");
					return lResponse;
				}
				if (lDbOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES)) {
					if(lDbOrder.isUberInvoice()){
					try {
						lDbOrder.setRejectionReason(pRejectionReason);
						lDbOrder.setBuyerCancellationrequestDate(new Date());
						lResponse = cancelOrder(lDbOrder);
						lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
						return lResponse;
					} catch (Exception exception) {
						LOGGER.fatal(LiteralConstants.EXCEPTION_WHILE_CANCEL_ORDER, exception);
						try {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.FAILURE_WHILE_CANCEL_ORDER);
							return lResponse;
						} catch (JSONException jsonException) {
							LOGGER.fatal(LiteralConstants.EXCEPTION_WHILE_PARSING,
									jsonException);
						}
					}
				}
					else if (pAmendmentDetailsJSON.has(LiteralConstants.IS_BUYER_REJECTED)
							&& !pAmendmentDetailsJSON.isNull(LiteralConstants.IS_BUYER_REJECTED)) {
						boolean lIsBuyerRejected = pAmendmentDetailsJSON.getBoolean(LiteralConstants.IS_BUYER_REJECTED);
						if (lIsBuyerRejected) {
							try {
								if(!(lDbOrder.getWfAction().equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_CANCELLED))&&
										!(lDbOrder.getWfAction().equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_REJECTED))&&
										!(lDbOrder.getWfAction().equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_COMPLETED))) {
								if(lDbOrder.getWfStage().equalsIgnoreCase("WaitingForInvoicingPostCancellation")) {
									lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order Already Waiting For Invoicing Post Cancellation");
								}else {
									if (pAmendmentDetailsJSON.has(LiteralConstants.CANCELLATION_REMARKS)
											&& !pAmendmentDetailsJSON.isNull(LiteralConstants.CANCELLATION_REMARKS)) {
										JSONObject lAdditionalDetails = null;
										if (StringUtils.isEmpty(lDbOrder.getAdditionalDetails())) {
											lAdditionalDetails = new JSONObject();
											lAdditionalDetails.put("buyer_remark", pAmendmentDetailsJSON.get(LiteralConstants.CANCELLATION_REMARKS));
										} else {
											lAdditionalDetails = new JSONObject(lDbOrder.getAdditionalDetails());
											lAdditionalDetails.put("buyer_remark", pAmendmentDetailsJSON.get(LiteralConstants.CANCELLATION_REMARKS));
										}
										lDbOrder.setAdditionalDetails(lAdditionalDetails.toString());
										}
								lDbOrder.setRejectionReason(pRejectionReason);
								lDbOrder.setBuyerCancellationrequestDate(new Date());
								lDbOrder.setWfAction(WorkflowConstants.WFACTION_FORCE_CANCELLATION_REQUEST_BY_BUYER_FOR_SERVICE);
								lDbOrder.setCancellationAcceptanceDate(new Date());
								lResponse = updateAndRoute(lDbOrder);
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Force Cancel Request By Buyer");
								MailNotificationUtility.orderCancelledByBuyerMailToSeller(lDbOrder);
								}
								  }	
								else {
									lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order already completed or cancelled");
								}	
							} catch (SystemException exception) {
								LOGGER.fatal(LiteralConstants.EXCEPTION_WHILE_CANCEL_ORDER, exception);
								try {
									lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.FAILURE_WHILE_CANCEL_ORDER);
								} catch (JSONException jsonException) {
									LOGGER.fatal(LiteralConstants.EXCEPTION_WHILE_PARSING,
											jsonException);
								}
							}
							
							return lResponse;
						}
					} else if (pAmendmentDetailsJSON.has(LiteralConstants.IS_BUYER_REVOKED_BEFORE_SELLER_ACTION)
							&& !pAmendmentDetailsJSON.isNull(LiteralConstants.IS_BUYER_REVOKED_BEFORE_SELLER_ACTION)) {
						boolean lIsBuyerRevoked = pAmendmentDetailsJSON
								.getBoolean(LiteralConstants.IS_BUYER_REVOKED_BEFORE_SELLER_ACTION);
						if (lIsBuyerRevoked) {
							if (lDbOrder.getWfStage().equalsIgnoreCase(
									WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER)) {
								if(lDbOrder.getConsignees().get(0).getShipment().size()>0) {
									lDbOrder.setWfAction(WorkflowConstants.WFACTION_FULFILMENT_IN_PROGRESS);	
								}
								else {
									lDbOrder.setWfAction(WorkflowConstants.CANCELLATION_REQUEST_REVOKED_BY_BUYER);
								}
								lDbOrder.setSellerResponseOnCancellationRequest("Cancellation Request Revoke By Buyer");
								updateAndRoute(lDbOrder);
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										"Cancellation Request Revoke By Buyer");
							} else {
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Already Action Taken By Seller");
								
							}
							return lResponse;
						}
					} else if (pAmendmentDetailsJSON.has(LiteralConstants.IS_BUYER_DROPPED_AFTER_SELLER_REJECTION)
							&& !pAmendmentDetailsJSON.isNull(LiteralConstants.IS_BUYER_DROPPED_AFTER_SELLER_REJECTION)) {
						boolean lIsBuyerDroppedRequest = pAmendmentDetailsJSON
								.getBoolean(LiteralConstants.IS_BUYER_DROPPED_AFTER_SELLER_REJECTION);
						if (lIsBuyerDroppedRequest) {
							if(!(lDbOrder.getWfAction().equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_CANCELLED))&&
									!(lDbOrder.getWfAction().equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_REJECTED))&&
									!(lDbOrder.getWfAction().equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_COMPLETED))) {
								/*if(lDbOrder.getConsignees().get(0).getShipment().size()>0) {
									lDbOrder.setWfAction(WorkflowConstants.WFACTION_FULFILMENT_IN_PROGRESS);	
								}
								else {
									lDbOrder.setWfAction("cancellationRequestRevokedByBuyer");
								}
								lDbOrder.setSellerResponseOnCancellationRequest(
										"Cancellation Request Dropped By Buyer");
								updateAndRoute(lDbOrder);*/
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										"Cancellation Request Dropped By Buyer");
							} else {
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order already completed or cancelled");
							}
							return lResponse;
						}
					} else if (pAmendmentDetailsJSON.has(LiteralConstants.IS_AUTO_DROPPED_AFTER_SELLER_REJECTION)
							&& !pAmendmentDetailsJSON.isNull(LiteralConstants.IS_AUTO_DROPPED_AFTER_SELLER_REJECTION)) {
						boolean lIsBuyerAutoDroppedRequest = pAmendmentDetailsJSON
								.getBoolean(LiteralConstants.IS_AUTO_DROPPED_AFTER_SELLER_REJECTION);
						if (lIsBuyerAutoDroppedRequest) {
							if (!lDbOrder.getWfAction()
									.equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_COMPLETED)) {
								JSONObject lAdditionalDetails = StringUtils.isEmpty(lDbOrder.getAdditionalDetails())
										? new JSONObject() : new JSONObject(lDbOrder.getAdditionalDetails());
								lAdditionalDetails.put("auto_dropped_after_seller_rejection", pAmendmentDetailsJSON);
								lDbOrder.setAdditionalDetails(lAdditionalDetails.toString());
								updateAndRoute(lDbOrder);
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										"Cancellation Request Auto Dropped By Buyer");
							} else {
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order Already completed");
							}
							return lResponse;
						}
					}
				}
				if (lDbOrder.getTotal().getValue().compareTo(new BigDecimal(lTransactionCutChargeLimit)) == -1) {
					// ------------------Case1
					if (lDbOrder.getWfStage().equals(WorkflowConstants.GEMORDER_STAGE_ORDER_PLACED)
							&& (lDbOrder.getWfStatus()
									.equals(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_CONFIRMATION))
							&& lDbOrder.getPaymentId().equalsIgnoreCase("-1")) {
						try {
							lDbOrder.setRejectionReason(pRejectionReason);
							lDbOrder.setBuyerCancellationrequestDate(new Date());
							lResponse = cancelOrder(lDbOrder);
							lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
							MailNotificationUtility.orderCancelledByBuyerMailToSeller(lDbOrder);
						} catch (Exception exception) {
							LOGGER.fatal(LiteralConstants.EXCEPTION_WHILE_CANCEL_ORDER, exception);
							try {
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.FAILURE_WHILE_CANCEL_ORDER);
								return lResponse;
							} catch (JSONException jsonException) {
								LOGGER.fatal(LiteralConstants.EXCEPTION_WHILE_PARSING,
										jsonException);
							}
						}
					} else if (lDbOrder.getWfStage().equals(WorkflowConstants.GEMORDER_STAGE_ORDER_PLACED) && (lDbOrder
							.getWfStatus().equals(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_CONFIRMATION))) {
						if (lDbOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_GOODS)) {
							List<Consignee> consigneesList = lDbOrder.getConsignees();
							for (Consignee consignee : consigneesList) {
								Shipment parentShipment = consignee.getParentShipment();
								List<ShipmentItem> parentShipmentItemList = parentShipment.getShipment_items();
								for (ShipmentItem parentShipmentItem : parentShipmentItemList) {
									Long itemExpectedDeliveryDate = parentShipmentItem.getExpected_delivery_date()
											.getTime();
									Long currentDateTime = new Date().getTime();
									if (currentDateTime > itemExpectedDeliveryDate) {
										lDbOrder.setRejectionReason(pRejectionReason);
										lDbOrder.setBuyerCancellationrequestDate(new Date());
										lResponse = cancelOrder(lDbOrder);
										lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
										MailNotificationUtility.orderCancelledByBuyerMailToSeller(lDbOrder);
										return lResponse;
									}
								}
							}
						}
						lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_BY_BUYER);
						lDbOrder.setBuyerCancellationrequestDate(new Date());
						lDbOrder.setRejectionReason(pRejectionReason);
						if (lDbOrder.getBuyerCancellationrequestDate() != null
								&& lDbOrder.getContract().getStart_date() != null
								&& lDbOrder.getBuyerCancellationrequestDate()
										.compareTo(lDbOrder.getContract().getStart_date()) > 0
								&& pAmendmentDetailsJSON.has(LiteralConstants.IS_AMENDMENT)
								&& pAmendmentDetailsJSON.getBoolean(LiteralConstants.IS_AMENDMENT) == true) {
							if (StringUtils.isNotBlank(lnewContractEndDate)) {
								lDbOrder.setNewContractEndDate(StringUtils.getDateFromString(lnewContractEndDate));
							} else {
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										LiteralConstants.MISSING_CONTRACT_END_DATE);
								return lResponse;
							}
						}
						try {
							if (pAmendmentDetailsJSON.has(LiteralConstants.IS_AMENDMENT)
									&& pAmendmentDetailsJSON.getBoolean(LiteralConstants.IS_AMENDMENT) == true) {
								IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
								lOrderServiceHelper.orderAmendmentRequest(pInputDetails);
							}
							updateAndRoute(lDbOrder);
							if (LOGGER.isDebugEnabled()) {
								LOGGER.debug(LiteralConstants.ORDER_SUCCESSFULLY_MOVED_TO
										+ WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER + LiteralConstants.STAGE_1
										+ pOrderNumber);
							}
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									LiteralConstants.ORDER_MOVED_FOR_SELLER_CANCELLATION);
							lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_PENDING);
							if(lDbOrder.getOffering_type()
									.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)) {
								MailNotificationUtility.buyerCancellationRequestMailToSellerForService(lDbOrder);
							}else {
							MailNotificationUtility.buyerCancellationRequestMailToSeller(lDbOrder);
							}
							if ((lDbOrder.getOffering_type()
									.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES))
									&& (lDbOrder.getBuyerCancellationrequestDate() != null
											&& lDbOrder.getContract().getStart_date() != null
											&& lDbOrder.getBuyerCancellationrequestDate()
													.compareTo(lDbOrder.getContract().getStart_date()) > 0)) {
								MailNotificationUtility.notifySellerForCancellationRequestedByBuyerForEpbgOrTransaction(
										lDbOrder.getContract().getNumber());
							}
						} catch (JSONException | SystemException exception) {
							LOGGER.fatal(
									LiteralConstants.EXCEPTION_IN_UPDATEANDROUTE_FOR_BUYER_CANCELLATION_STAGE,
									exception);
						}
					} else if (( lDbOrder.getWfStatus().equals(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT)
							&& lDbOrder.getOffering_type()
									.equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_GOODS))) {
						try {
							lDbOrder.setRejectionReason(pRejectionReason);
							lDbOrder.setBuyerCancellationrequestDate(new Date());
							lResponse = cancelOrder(lDbOrder);
							lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
							MailNotificationUtility.orderCancelledByBuyerMailToSeller(lDbOrder);
						} catch (Exception exception) {
							LOGGER.fatal(LiteralConstants.EXCEPTION_WHILE_CANCEL_ORDER, exception);
							try {
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.FAILURE_WHILE_CANCEL_ORDER);
								return lResponse;
							} catch (JSONException jsonException) {
								LOGGER.fatal(LiteralConstants.EXCEPTION_WHILE_PARSING,
										jsonException);
							}
						}
					}
					// for services
					else if ((lDbOrder.getWfStatus().equals(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT)
							&& lDbOrder.getOffering_type()
									.equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES))) {
						lDbOrder.setBuyerCancellationrequestDate(new Date());
						lDbOrder.setRejectionReason(pRejectionReason);
						try {
							if (pAmendmentDetailsJSON.has(LiteralConstants.IS_AMENDMENT)
									&& pAmendmentDetailsJSON.getBoolean(LiteralConstants.IS_AMENDMENT) == true) {
								IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
								lOrderServiceHelper.orderAmendmentRequest(pInputDetails);
							}
							String query = "SELECT COUNT(`TRANSACTION_STATUS`) as cnt from order_payment_transaction where contract_number = ?";
							List<String> queryParams = new ArrayList();
							queryParams.add(lDbOrder.getContract().getNumber());
							LMDataAccessObject accessObject = new LMDataAccessObject();
							List<HashMap<String, Object>> queryResult = null;
							try {
								queryResult = accessObject.fetchValues(query, queryParams);
							} catch (Exception e) {
								LOGGER.fatal("Exception in orderCancellationBuyerRequest : ", e);
							}
							int totalNoOfRecords = -1;
							if (queryResult != null) {
								totalNoOfRecords = Integer.valueOf(queryResult.get(0).get("cnt").toString());
							}
							if (totalNoOfRecords <= 0 || lDbOrder.getIsBidEpbgEnable().equalsIgnoreCase(WorkflowConstants.GEM_YES)) {
								lResponse = cancelOrder(lDbOrder);
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
								MailNotificationUtility.notifySellerForCancellationOrderDuetoNonpayment(
										lDbOrder.getContract().getNumber());
								return lResponse;
							}
							lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_BY_BUYER);
							updateAndRoute(lDbOrder);
							if (LOGGER.isDebugEnabled()) {
								LOGGER.debug(LiteralConstants.ORDER_SUCCESSFULLY_MOVED_TO
										+ WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER + LiteralConstants.STAGE_1
										+ pOrderNumber);
							}
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									LiteralConstants.ORDER_MOVED_FOR_SELLER_CANCELLATION);
							lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_PENDING);
							if(lDbOrder.getOffering_type()
									.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)) {
								MailNotificationUtility.buyerCancellationRequestMailToSellerForService(lDbOrder);
							}else {
							MailNotificationUtility.buyerCancellationRequestMailToSeller(lDbOrder);
							}
						} catch (JSONException | SystemException exception) {
							LOGGER.fatal(
									LiteralConstants.EXCEPTION_IN_UPDATEANDROUTE_FOR_BUYER_CANCELLATION_STAGE,
									exception);
						}
					} else if (((lDbOrder.getWfStatus().equals(WorkflowConstants.GEM_CHALLAN_STATUS_WAITING_FOR_PAYMENT_CONFIRMATION)))) {
						if (lDbOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_GOODS)) {
							List<Consignee> consigneesList = lDbOrder.getConsignees();
							for (Consignee consignee : consigneesList) {
								Shipment parentShipment = consignee.getParentShipment();
								List<ShipmentItem> parentShipmentItemList = parentShipment.getShipment_items();
								for (ShipmentItem parentShipmentItem : parentShipmentItemList) {
									Long itemExpectedDeliveryDate = parentShipmentItem.getExpected_delivery_date()
											.getTime();
									Long currentDateTime = new Date().getTime();
									if (currentDateTime > itemExpectedDeliveryDate) {
										lDbOrder.setRejectionReason(pRejectionReason);
										lDbOrder.setBuyerCancellationrequestDate(new Date());
										lResponse = cancelOrder(lDbOrder);
										lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
										MailNotificationUtility.orderCancelledByBuyerMailToSeller(lDbOrder);
										return lResponse;
									}
								}
							}
						}
						lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_BY_BUYER);
						lDbOrder.setBuyerCancellationrequestDate(new Date());
						lDbOrder.setRejectionReason(pRejectionReason);
						if (lDbOrder.getBuyerCancellationrequestDate() != null
								&& lDbOrder.getContract().getStart_date() != null
								&& lDbOrder.getBuyerCancellationrequestDate()
										.compareTo(lDbOrder.getContract().getStart_date()) > 0
								&& pAmendmentDetailsJSON.has(LiteralConstants.IS_AMENDMENT)
								&& pAmendmentDetailsJSON.getBoolean(LiteralConstants.IS_AMENDMENT) == true) {
							if (StringUtils.isNotBlank(lnewContractEndDate)) {
								lDbOrder.setNewContractEndDate(StringUtils.getDateFromString(lnewContractEndDate));
							} else {
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										LiteralConstants.MISSING_CONTRACT_END_DATE);
								return lResponse;
							}
						}
						try {
							if (pAmendmentDetailsJSON.has(LiteralConstants.IS_AMENDMENT)
									&& pAmendmentDetailsJSON.getBoolean(LiteralConstants.IS_AMENDMENT) == true) {
								IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
								lOrderServiceHelper.orderAmendmentRequest(pInputDetails);
							}
							updateAndRoute(lDbOrder);
							if (LOGGER.isDebugEnabled()) {
								LOGGER.debug(LiteralConstants.ORDER_SUCCESSFULLY_MOVED_TO
										+ WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER + LiteralConstants.STAGE_1
										+ pOrderNumber);
							}
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									LiteralConstants.ORDER_MOVED_FOR_SELLER_CANCELLATION);
							lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_PENDING);
							if(lDbOrder.getOffering_type()
									.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)) {
								MailNotificationUtility.buyerCancellationRequestMailToSellerForService(lDbOrder);
							}else {
							MailNotificationUtility.buyerCancellationRequestMailToSeller(lDbOrder);
							}
							if ((lDbOrder.getOffering_type()
									.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES))
									&& (lDbOrder.getBuyerCancellationrequestDate() != null
											&& lDbOrder.getContract().getStart_date() != null
											&& lDbOrder.getBuyerCancellationrequestDate()
													.compareTo(lDbOrder.getContract().getStart_date()) > 0)) {
								MailNotificationUtility.notifySellerForCancellationRequestedByBuyerForEpbgOrTransaction(
										lDbOrder.getContract().getNumber());
							}
						} catch (JSONException | SystemException exception) {
							LOGGER.fatal(
									LiteralConstants.EXCEPTION_IN_UPDATEANDROUTE_FOR_BUYER_CANCELLATION_STAGE,
									exception);
						}
					}
					// ------------------Case2 smaller
					else if ((lDbOrder.getWfStage().equals(WorkflowConstants.GEMORDER_STAGE_ORDER_ACCEPTED)
							&& lDbOrder.getWfStatus().equals(WorkflowConstants.GEMORDER_STAGE_ORDER_ACCEPTED))) {
						if (lDbOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_GOODS)) {
							List<Consignee> consigneesList = lDbOrder.getConsignees();
							for (Consignee consignee : consigneesList) {
								Shipment parentShipment = consignee.getParentShipment();
								List<ShipmentItem> parentShipmentItemList = parentShipment.getShipment_items();
								for (ShipmentItem parentShipmentItem : parentShipmentItemList) {
									Long itemExpectedDeliveryDate = parentShipmentItem.getExpected_delivery_date()
											.getTime();
									Long currentDateTime = new Date().getTime();
									if (currentDateTime > itemExpectedDeliveryDate) {
										lDbOrder.setRejectionReason(pRejectionReason);
										lDbOrder.setBuyerCancellationrequestDate(new Date());
										lResponse = cancelOrder(lDbOrder);
										if (JSONUtility.isSuccessResponse(lResponse)) {
											String lPenaltyPercentage = ConfigReader.getProperty(
													"ORDER_CANCELLATION_BUYER_DELIVERY_PERIOD_PENALTY_PERCENTAGE");
											lCautionServiceImpl.penaltyUtility(lDbOrder.getSeller().getOrganizationId(),
													lDbOrder.getNumber(), lDbOrder.getTotal().getValue().toString(),
													lPenaltyPercentage, pRejectionReason,
													lDbOrder.getSeller().getArx_seller_id());
											lResponse.put(WorkflowConstants.ORDER_STATUS,
													WorkflowConstants.STATUS_SUCCESS);
										}
										lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
										MailNotificationUtility.orderCancelledByBuyerMailToSeller(lDbOrder);
										return lResponse;
									}
								}
							}
						}
						lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_BY_BUYER);
						lDbOrder.setBuyerCancellationrequestDate(new Date());
						lDbOrder.setRejectionReason(pRejectionReason);
						/*
						 * if (lDbOrder.getOffering_type()
						 * .equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES) &&
						 * lDbOrder.getPaymentId().equals("-1") &&
						 * lDbOrder.getIsBidEpbgEnable().equalsIgnoreCase(WorkflowConstants.GEM_YES)) { lResponse =
						 * cancelOrder(lDbOrder); lResponse.put(WorkflowConstants.ORDER_STATUS,
						 * WorkflowConstants.STATUS_SUCCESS);
						 * MailNotificationUtility.notifySellerForCancellationOrderDuetoNonpayment(
						 * lDbOrder.getContract().getNumber()); return lResponse; }
						 */
						if (lDbOrder.getBuyerCancellationrequestDate() != null
								&& lDbOrder.getContract().getStart_date() != null
								&& lDbOrder.getBuyerCancellationrequestDate()
										.compareTo(lDbOrder.getContract().getStart_date()) > 0
								&& pAmendmentDetailsJSON.has(LiteralConstants.IS_AMENDMENT)
								&& pAmendmentDetailsJSON.getBoolean(LiteralConstants.IS_AMENDMENT) == true) {
							if (StringUtils.isNotBlank(lnewContractEndDate)) {
								lDbOrder.setNewContractEndDate(StringUtils.getDateFromString(lnewContractEndDate));
							} else {
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										LiteralConstants.MISSING_CONTRACT_END_DATE);
								return lResponse;
							}
						}
						try {
							if (pAmendmentDetailsJSON.has(LiteralConstants.IS_AMENDMENT)
									&& pAmendmentDetailsJSON.getBoolean(LiteralConstants.IS_AMENDMENT) == true) {
								IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
								lOrderServiceHelper.orderAmendmentRequest(pInputDetails);
							}
							updateAndRoute(lDbOrder);
							if (LOGGER.isDebugEnabled()) {
								LOGGER.debug(LiteralConstants.ORDER_SUCCESSFULLY_MOVED_TO
										+ WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER + LiteralConstants.STAGE_1
										+ pOrderNumber);
							}
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									LiteralConstants.ORDER_MOVED_FOR_SELLER_CANCELLATION);
							lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_PENDING);
							Date lcurruntDate = new Date();
							if(lDbOrder.getOffering_type()
									.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)) {
								MailNotificationUtility.buyerCancellationRequestMailToSellerForService(lDbOrder);
							}else {
							MailNotificationUtility.buyerCancellationRequestMailToSeller(lDbOrder);
							}
							if (lDbOrder.getOffering_type()
									.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)
									&& lDbOrder.getIsBidEpbgEnable().equalsIgnoreCase(WorkflowConstants.GEM_No)
									&& (lDbOrder.getBuyerCancellationrequestDate() != null
											&& lDbOrder.getContract().getStart_date() != null
											&& lDbOrder.getBuyerCancellationrequestDate()
													.compareTo(lDbOrder.getContract().getStart_date()) > 0)) {
								MailNotificationUtility
										.notifySellerForCancellationRequestedByBuyerForNotEpbgAndTransaction(
												lDbOrder.getContract().getNumber());
							} else if (lDbOrder.getOffering_type()
									.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)
									&& (lDbOrder.getBuyerCancellationrequestDate() != null
											&& lDbOrder.getContract().getStart_date() != null
											&& lDbOrder.getBuyerCancellationrequestDate()
													.compareTo(lDbOrder.getContract().getStart_date()) > 0)) {
								MailNotificationUtility.notifySellerForCancellationRequestedByBuyerForEpbgOrTransaction(
										lDbOrder.getContract().getNumber());
							}
						} catch (JSONException | SystemException exception) {
							LOGGER.fatal(
									LiteralConstants.EXCEPTION_IN_UPDATEANDROUTE_FOR_BUYER_CANCELLATION_STAGE,
									exception);
						}
					} else if ((lDbOrder.getWfStage()
							.equals(WorkflowConstants.GEMORDER_STAGE_ORDER_FULFILLMENTINPROGRESS)
							&& lDbOrder.getWfStatus()
									.equals(WorkflowConstants.GEMORDER_STAGE_ORDER_FULFILLMENTINPROGRESS))) {
						if (lDbOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_GOODS)) {
							List<Consignee> consigneesList = lDbOrder.getConsignees();
							Date lMaxDeliveryDate = null;
							for (Consignee consignee : consigneesList) {
								Shipment parentShipment = consignee.getParentShipment();
								List<ShipmentItem> parentShipmentItemList = parentShipment.getShipment_items();
								for (ShipmentItem parentShipmentItem : parentShipmentItemList) {
									if (lMaxDeliveryDate == null) {
										lMaxDeliveryDate = parentShipmentItem.getExpected_delivery_date();
									} else if (lMaxDeliveryDate
											.compareTo(parentShipmentItem.getExpected_delivery_date()) < 0) {
										lMaxDeliveryDate = parentShipmentItem.getExpected_delivery_date();
									}
								}
							}
							Calendar cal = Calendar.getInstance();
							cal.setTime(lMaxDeliveryDate);
							// cal.add(Calendar.DATE, Integer.valueOf(lDaysReuired));
							Long itemExpectedDeliveryDate = cal.getTimeInMillis();
							Long currentDateTime = new Date().getTime();
							if (currentDateTime > itemExpectedDeliveryDate) {
								lDbOrder.setRejectionReason(pRejectionReason);
								lDbOrder.setBuyerCancellationrequestDate(new Date());
								lResponse = cancelOrder(lDbOrder);
								if (JSONUtility.isSuccessResponse(lResponse)) {
									String lPenaltyPercentage = ConfigReader.getProperty(
											"ORDER_CANCELLATION_BUYER_EXTENDED_DELIVERY_PERIOD_PENALTY_PERCENATGE");
									lCautionServiceImpl.penaltyUtility(lDbOrder.getSeller().getOrganizationId(),
											lDbOrder.getNumber(), lDbOrder.getTotal().getValue().toString(),
											lPenaltyPercentage, pRejectionReason,
											lDbOrder.getSeller().getArx_seller_id());
								}
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
								MailNotificationUtility.orderCancelledByBuyerMailToSeller(lDbOrder);
								return lResponse;
							} else {
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										LiteralConstants.BUYER_CANNOT_CANCEL_ORDER);
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
							}
						} else {
							lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_BY_BUYER);
							lDbOrder.setBuyerCancellationrequestDate(new Date());
							lDbOrder.setRejectionReason(pRejectionReason);
							if (lDbOrder.getBuyerCancellationrequestDate() != null
									&& lDbOrder.getContract().getStart_date() != null
									&& lDbOrder.getBuyerCancellationrequestDate()
											.compareTo(lDbOrder.getContract().getStart_date()) > 0
									&& pAmendmentDetailsJSON.has(LiteralConstants.IS_AMENDMENT)
									&& pAmendmentDetailsJSON.getBoolean(LiteralConstants.IS_AMENDMENT) == true) {
								if (StringUtils.isNotBlank(lnewContractEndDate)) {
									lDbOrder.setNewContractEndDate(StringUtils.getDateFromString(lnewContractEndDate));
								} else {
									lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.FAILURE);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
											LiteralConstants.MISSING_CONTRACT_END_DATE);
									return lResponse;
								}
							}
							try {
								if (pAmendmentDetailsJSON.has(LiteralConstants.IS_AMENDMENT)
										&& pAmendmentDetailsJSON.getBoolean(LiteralConstants.IS_AMENDMENT) == true) {
									IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
									lOrderServiceHelper.orderAmendmentRequest(pInputDetails);
								}
								updateAndRoute(lDbOrder);
								if (LOGGER.isDebugEnabled()) {
									LOGGER.debug(LiteralConstants.ORDER_SUCCESSFULLY_MOVED_TO
											+ WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER
											+ LiteralConstants.STAGE_1 + pOrderNumber);
								}
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										LiteralConstants.ORDER_MOVED_FOR_SELLER_CANCELLATION);
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_PENDING);
								Date lcurruntDate = new Date();
								
								if(lDbOrder.getOffering_type()
										.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)) {
									MailNotificationUtility.buyerCancellationRequestMailToSellerForService(lDbOrder);
								}else {
								MailNotificationUtility.buyerCancellationRequestMailToSeller(lDbOrder);
								}
								if (lDbOrder.getOffering_type()
										.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)
										&& lDbOrder.getIsBidEpbgEnable().equalsIgnoreCase(WorkflowConstants.GEM_No)
										&& (lDbOrder.getBuyerCancellationrequestDate() != null
												&& lDbOrder.getContract().getStart_date() != null
												&& lDbOrder.getBuyerCancellationrequestDate()
														.compareTo(lDbOrder.getContract().getStart_date()) > 0)) {
									MailNotificationUtility
											.notifySellerForCancellationRequestedByBuyerForNotEpbgAndTransaction(
													lDbOrder.getContract().getNumber());
								} else if (lDbOrder.getOffering_type()
										.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)
										&& (lDbOrder.getBuyerCancellationrequestDate() != null
												&& lDbOrder.getContract().getStart_date() != null
												&& lDbOrder.getBuyerCancellationrequestDate()
														.compareTo(lDbOrder.getContract().getStart_date()) > 0)) {
									MailNotificationUtility
											.notifySellerForCancellationRequestedByBuyerForEpbgOrTransaction(
													lDbOrder.getContract().getNumber());
								}
							} catch (JSONException | SystemException exception) {
								LOGGER.fatal(
										LiteralConstants.EXCEPTION_IN_UPDATEANDROUTE_FOR_BUYER_CANCELLATION_STAGE,
										exception);
							}

						}

					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
								LiteralConstants.BUYER_CANNOT_CANCEL_ORDER);
						lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
					}
				} else if ((lDbOrder.getTotal().getValue().compareTo(new BigDecimal(lTransactionCutChargeLimit)) == 1)
						|| lDbOrder.getTotal().getValue().compareTo(new BigDecimal(lTransactionCutChargeLimit)) == 0) {
					// --------------Case1 greater
					// for goods
					if ((lDbOrder.getWfStatus().equals(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT)
							&& lDbOrder.getOffering_type()
									.equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_GOODS))) {
						try {
							lDbOrder.setRejectionReason(pRejectionReason);
							lDbOrder.setBuyerCancellationrequestDate(new Date());
							lResponse = cancelOrder(lDbOrder);
							lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
							MailNotificationUtility.orderCancelledByBuyerMailToSeller(lDbOrder);
						} catch (Exception exception) {
							LOGGER.fatal(LiteralConstants.EXCEPTION_WHILE_CANCEL_ORDER, exception);
							try {
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.FAILURE_WHILE_CANCEL_ORDER);
								return lResponse;
							} catch (JSONException jsonException) {
								LOGGER.fatal(LiteralConstants.EXCEPTION_WHILE_PARSING,
										jsonException);
							}
						}
					}
					// for services
					else if ((lDbOrder.getWfStatus().equals(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT)
							&& lDbOrder.getOffering_type()
									.equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES))) {
						lDbOrder.setBuyerCancellationrequestDate(new Date());
						lDbOrder.setRejectionReason(pRejectionReason);
						try {
							if (pAmendmentDetailsJSON.has(LiteralConstants.IS_AMENDMENT)
									&& pAmendmentDetailsJSON.getBoolean(LiteralConstants.IS_AMENDMENT) == true) {
								IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
								lOrderServiceHelper.orderAmendmentRequest(pInputDetails);
							}
							String query = "SELECT COUNT(`TRANSACTION_STATUS`) as cnt from order_payment_transaction where contract_number = ?";
							List<String> queryParams = new ArrayList();
							queryParams.add(lDbOrder.getContract().getNumber());
							LMDataAccessObject accessObject = new LMDataAccessObject();
							List<HashMap<String, Object>> queryResult = null;
							try {
								queryResult = accessObject.fetchValues(query, queryParams);
							} catch (Exception e) {
								LOGGER.fatal("Exception in orderCancellationBuyerRequest : ", e);
							}
							int totalNoOfRecords = -1;
							if (queryResult != null) {
								totalNoOfRecords = Integer.valueOf(queryResult.get(0).get("cnt").toString());
							}
							if (totalNoOfRecords <= 0 || lDbOrder.getIsBidEpbgEnable().equalsIgnoreCase(WorkflowConstants.GEM_YES)) {
								lResponse = cancelOrder(lDbOrder);
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
								MailNotificationUtility.notifySellerForCancellationOrderDuetoNonpayment(
										lDbOrder.getContract().getNumber());
								return lResponse;
							}
							lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_BY_BUYER);
							updateAndRoute(lDbOrder);
							if (LOGGER.isDebugEnabled()) {
								LOGGER.debug(LiteralConstants.ORDER_SUCCESSFULLY_MOVED_TO
										+ WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER + LiteralConstants.STAGE_1
										+ pOrderNumber);
							}
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									LiteralConstants.ORDER_MOVED_FOR_SELLER_CANCELLATION);
							lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_PENDING);
							if(lDbOrder.getOffering_type()
									.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)) {
								MailNotificationUtility.buyerCancellationRequestMailToSellerForService(lDbOrder);
							}else {
							MailNotificationUtility.buyerCancellationRequestMailToSeller(lDbOrder);
							}
						} catch (JSONException | SystemException exception) {
							LOGGER.fatal(
									LiteralConstants.EXCEPTION_IN_UPDATEANDROUTE_FOR_BUYER_CANCELLATION_STAGE,
									exception);
						}
					}
					// ------------------------------Case 2 greater
					else if (( (lDbOrder.getWfStatus().equals(WorkflowConstants.GEM_CHALLAN_STATUS_WAITING_FOR_PAYMENT_CONFIRMATION)
									|| (lDbOrder.getWfStatus().equals(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_CONFIRMATION))))
							|| (lDbOrder.getWfStage().equals(WorkflowConstants.GEMORDER_STAGE_ORDER_ACCEPTED)
									&& lDbOrder.getWfStatus()
											.equals(WorkflowConstants.GEMORDER_STAGE_ORDER_ACCEPTED))) {
						if (lDbOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_GOODS)) {
							List<Consignee> consigneesList = lDbOrder.getConsignees();
							for (Consignee consignee : consigneesList) {
								Shipment parentShipment = consignee.getParentShipment();
								List<ShipmentItem> parentShipmentItemList = parentShipment.getShipment_items();
								for (ShipmentItem parentShipmentItem : parentShipmentItemList) {
									Long itemExpectedDeliveryDate = parentShipmentItem.getExpected_delivery_date()
											.getTime();
									Long currentDateTime = new Date().getTime();
									if (currentDateTime > itemExpectedDeliveryDate) {
										lDbOrder.setRejectionReason(pRejectionReason);
										lDbOrder.setBuyerCancellationrequestDate(new Date());
										lResponse = cancelOrder(lDbOrder);
										if (JSONUtility.isSuccessResponse(lResponse)) {
											if (lDbOrder.getWfStage()
													.equals(WorkflowConstants.GEMORDER_STAGE_ORDER_ACCEPTED)
													&& lDbOrder.getWfStatus()
															.equals(WorkflowConstants.GEMORDER_STAGE_ORDER_ACCEPTED)) {
												String lPenaltyPercentage = ConfigReader.getProperty(
														"ORDER_CANCELLATION_BUYER_DELIVERY_PERIOD_PENALTY_PERCENTAGE");
												lCautionServiceImpl.penaltyUtility(
														lDbOrder.getSeller().getOrganizationId(), lDbOrder.getNumber(),
														lDbOrder.getTotal().getValue().toString(), lPenaltyPercentage,
														pRejectionReason, lDbOrder.getSeller().getArx_seller_id());
											}
										}
										lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
										MailNotificationUtility.orderCancelledByBuyerMailToSeller(lDbOrder);
										return lResponse;
									}
								}
							}
						}
						lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_BY_BUYER);
						lDbOrder.setBuyerCancellationrequestDate(new Date());
						lDbOrder.setRejectionReason(pRejectionReason);
						if (lDbOrder.getBuyerCancellationrequestDate() != null
								&& lDbOrder.getContract().getStart_date() != null
								&& lDbOrder.getBuyerCancellationrequestDate()
										.compareTo(lDbOrder.getContract().getStart_date()) > 0
								&& pAmendmentDetailsJSON.has(LiteralConstants.IS_AMENDMENT)
								&& pAmendmentDetailsJSON.getBoolean(LiteralConstants.IS_AMENDMENT) == true) {
							if (StringUtils.isNotBlank(lnewContractEndDate)) {
								lDbOrder.setNewContractEndDate(StringUtils.getDateFromString(lnewContractEndDate));
							} else {
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										LiteralConstants.MISSING_CONTRACT_END_DATE);
								return lResponse;
							}
						}
						try {
							if (pAmendmentDetailsJSON.has(LiteralConstants.IS_AMENDMENT)
									&& pAmendmentDetailsJSON.getBoolean(LiteralConstants.IS_AMENDMENT) == true) {
								IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
								lOrderServiceHelper.orderAmendmentRequest(pInputDetails);
							}
							updateAndRoute(lDbOrder);
							if (LOGGER.isDebugEnabled()) {
								LOGGER.debug(LiteralConstants.ORDER_SUCCESSFULLY_MOVED_TO
										+ WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER + LiteralConstants.STAGE_1
										+ pOrderNumber);
							}
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									LiteralConstants.ORDER_MOVED_FOR_SELLER_CANCELLATION);
							lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_PENDING);
							if(lDbOrder.getOffering_type()
									.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)) {
								MailNotificationUtility.buyerCancellationRequestMailToSellerForService(lDbOrder);
							}else {
							MailNotificationUtility.buyerCancellationRequestMailToSeller(lDbOrder);
							}
							if ((lDbOrder.getOffering_type()
									.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES))
									&& (lDbOrder.getBuyerCancellationrequestDate() != null
											&& lDbOrder.getContract().getStart_date() != null
											&& lDbOrder.getBuyerCancellationrequestDate()
													.compareTo(lDbOrder.getContract().getStart_date()) > 0)) {
								MailNotificationUtility.notifySellerForCancellationRequestedByBuyerForEpbgOrTransaction(
										lDbOrder.getContract().getNumber());
							}
						} catch (JSONException | SystemException exception) {
							LOGGER.fatal(
									LiteralConstants.EXCEPTION_IN_UPDATEANDROUTE_FOR_BUYER_CANCELLATION_STAGE,
									exception);
						}
					} else if ((lDbOrder.getWfStage()
							.equals(WorkflowConstants.GEMORDER_STAGE_ORDER_FULFILLMENTINPROGRESS)
							&& lDbOrder.getWfStatus()
									.equals(WorkflowConstants.GEMORDER_STAGE_ORDER_FULFILLMENTINPROGRESS))) {
						if (lDbOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_GOODS)) {
							List<Consignee> consigneesList = lDbOrder.getConsignees();
							Date lMaxDeliveryDate = null;
							for (Consignee consignee : consigneesList) {
								Shipment parentShipment = consignee.getParentShipment();
								List<ShipmentItem> parentShipmentItemList = parentShipment.getShipment_items();
								for (ShipmentItem parentShipmentItem : parentShipmentItemList) {
									if (lMaxDeliveryDate == null) {
										lMaxDeliveryDate = parentShipmentItem.getExpected_delivery_date();
									} else if (lMaxDeliveryDate
											.compareTo(parentShipmentItem.getExpected_delivery_date()) < 0) {
										lMaxDeliveryDate = parentShipmentItem.getExpected_delivery_date();
									}
								}
							}
							Calendar cal = Calendar.getInstance();
							cal.setTime(lMaxDeliveryDate);
							// cal.add(Calendar.DATE, Integer.valueOf(lDaysReuired));
							Long itemExpectedDeliveryDate = cal.getTimeInMillis();
							Long currentDateTime = new Date().getTime();
							if (currentDateTime > itemExpectedDeliveryDate) {
								lDbOrder.setRejectionReason(pRejectionReason);
								lDbOrder.setBuyerCancellationrequestDate(new Date());
								lResponse = cancelOrder(lDbOrder);
								if (JSONUtility.isSuccessResponse(lResponse)) {
									String lPenaltyPercentage = ConfigReader.getProperty(
											"ORDER_CANCELLATION_BUYER_EXTENDED_DELIVERY_PERIOD_PENALTY_PERCENATGE");
									lCautionServiceImpl.penaltyUtility(lDbOrder.getSeller().getOrganizationId(),
											lDbOrder.getNumber(), lDbOrder.getTotal().getValue().toString(),
											lPenaltyPercentage, pRejectionReason,
											lDbOrder.getSeller().getArx_seller_id());
								}
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
								MailNotificationUtility.orderCancelledByBuyerMailToSeller(lDbOrder);
								return lResponse;
							} else {
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										LiteralConstants.BUYER_CANNOT_CANCEL_ORDER);
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
							}
						} else {
							lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_BY_BUYER);
							lDbOrder.setBuyerCancellationrequestDate(new Date());
							lDbOrder.setRejectionReason(pRejectionReason);
							if (lDbOrder.getBuyerCancellationrequestDate() != null
									&& lDbOrder.getContract().getStart_date() != null
									&& lDbOrder.getBuyerCancellationrequestDate()
											.compareTo(lDbOrder.getContract().getStart_date()) > 0
									&& pAmendmentDetailsJSON.has(LiteralConstants.IS_AMENDMENT)
									&& pAmendmentDetailsJSON.getBoolean(LiteralConstants.IS_AMENDMENT) == true) {
								if (StringUtils.isNotBlank(lnewContractEndDate)) {
									lDbOrder.setNewContractEndDate(StringUtils.getDateFromString(lnewContractEndDate));
								} else {
									lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.FAILURE);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
											LiteralConstants.MISSING_CONTRACT_END_DATE);
									return lResponse;
								}
							}
							try {
								if (pAmendmentDetailsJSON.has(LiteralConstants.IS_AMENDMENT)
										&& pAmendmentDetailsJSON.getBoolean(LiteralConstants.IS_AMENDMENT) == true) {
									IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
									lOrderServiceHelper.orderAmendmentRequest(pInputDetails);
								}
								updateAndRoute(lDbOrder);
								if (LOGGER.isDebugEnabled()) {
									LOGGER.debug(LiteralConstants.ORDER_SUCCESSFULLY_MOVED_TO
											+ WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER
											+ LiteralConstants.STAGE_1 + pOrderNumber);
								}
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										LiteralConstants.ORDER_MOVED_FOR_SELLER_CANCELLATION);
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_PENDING);
								Date lcurruntDate = new Date();
								if(lDbOrder.getOffering_type()
										.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)) {
									MailNotificationUtility.buyerCancellationRequestMailToSellerForService(lDbOrder);
								}else {
								MailNotificationUtility.buyerCancellationRequestMailToSeller(lDbOrder);
								}
								if (lDbOrder.getOffering_type()
										.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)
										&& lDbOrder.getIsBidEpbgEnable().equalsIgnoreCase(WorkflowConstants.GEM_No)
										&& (lDbOrder.getBuyerCancellationrequestDate() != null
												&& lDbOrder.getContract().getStart_date() != null
												&& lDbOrder.getBuyerCancellationrequestDate()
														.compareTo(lDbOrder.getContract().getStart_date()) > 0)) {
									MailNotificationUtility
											.notifySellerForCancellationRequestedByBuyerForNotEpbgAndTransaction(
													lDbOrder.getContract().getNumber());
								} else if (lDbOrder.getOffering_type()
										.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)
										&& (lDbOrder.getBuyerCancellationrequestDate() != null
												&& lDbOrder.getContract().getStart_date() != null
												&& lDbOrder.getBuyerCancellationrequestDate()
														.compareTo(lDbOrder.getContract().getStart_date()) > 0)) {
									MailNotificationUtility
											.notifySellerForCancellationRequestedByBuyerForEpbgOrTransaction(
													lDbOrder.getContract().getNumber());
								}
							} catch (JSONException | SystemException exception) {
								LOGGER.fatal(
										LiteralConstants.EXCEPTION_IN_UPDATEANDROUTE_FOR_BUYER_CANCELLATION_STAGE,
										exception);
							}
						}
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
								LiteralConstants.BUYER_CANNOT_CANCEL_ORDER);
						lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
							LiteralConstants.BUYER_CANNOT_CANCEL_ORDER);
					lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
				}
			}
		} catch (JSONException e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (Exception exception) {
				LOGGER.fatal(LiteralConstants.EXCEPTION_WHILE_PARSING, exception);
			}
		} catch (SystemException e) {
			LOGGER.fatal("Exception while get order " + pOrderNumber, e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (Exception exception) {
				LOGGER.fatal(LiteralConstants.EXCEPTION_WHILE_PARSING, exception);
			}
		}
		return lResponse;
	}

	public JSONObject orderCancellationSellerResponse(String orderNumber, String response, String reason, String sellerRemark) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Enter in orderCancellationSellerResponse with input :: " + orderNumber + ", || " + response);

		JSONObject lResponse = new JSONObject();
		if (orderNumber == null || orderNumber.equals("") || response == null || response.equals("")) {
			LOGGER.fatal("Invalid input | order Number order response are blank or null");
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT);
				return lResponse;
			} catch (JSONException jsonException) {
				LOGGER.fatal(LiteralConstants.EXCEPTION_PARSING_FAILURE_RESPONSE, jsonException);
			}
		}
		Order lDbOrder = null;
		try {
			lDbOrder = getOrder(orderNumber);
		} catch (SystemException systemException) {
			LOGGER.fatal("Exception while getting order to cancel :: ", systemException);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.SYSTEM_EXCETION);
				return lResponse;
			} catch (JSONException jsonException) {
				LOGGER.fatal(LiteralConstants.EXCEPTION_PARSING_FAILURE_RESPONSE, jsonException);
			}
		}
		try {
			String lTransactionCutChargeLimit = ConfigReader.getProperty(LiteralConstants.TRANSACTION_CUT_CHARGE_LIMIT);
			if (lDbOrder.getTotal().getValue().compareTo(new BigDecimal(lTransactionCutChargeLimit)) == -1) {
				if (response.equals("Y")) {
					lDbOrder.setSellerResponseOnCancellationRequest(
							"order cancel due to cancellation raise by buyer and accepted by seller");
					lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER);
					lDbOrder.setRejectionDate(new Date());
					if (reason.equalsIgnoreCase("epbgAndTransactionChargesIsNotApplicable")) {
						if((StringUtils.isNotBlank(lDbOrder.getOffering_type()) && lDbOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES)) && (StringUtils.isNotBlank(lDbOrder.getWfStatus())
								&& lDbOrder.getWfStatus().equals(WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER))) {
							if(sellerRemark!=null && sellerRemark.equalsIgnoreCase(WorkflowConstants.WFACTION_NON_RESPONSED_CANCELLATION_BY_SYSTEM_FOR_SERVICE)
									&& lDbOrder.getBuyerCancellationrequestDate() != null
									&& lDbOrder.getContract().getStart_date() != null
									&& lDbOrder.getBuyerCancellationrequestDate()
											.compareTo(lDbOrder.getContract().getStart_date()) > 0) {
								lDbOrder.setWfAction(WorkflowConstants.WFACTION_NON_RESPONSED_CANCELLATION_BY_SYSTEM_FOR_SERVICE);
							}else
							lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER);
						} else {
							lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER);
						}
					}else if(lDbOrder.getBuyerCancellationrequestDate() != null
								&& lDbOrder.getContract().getStart_date() != null
								&& lDbOrder.getBuyerCancellationrequestDate()
										.compareTo(lDbOrder.getContract().getStart_date()) > 0 && lDbOrder.getNewContractEndDate() == null) {
							lDbOrder.setWfAction(WorkflowConstants.WFACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER_FOR_SERVICE);
						}else if (lDbOrder.getBuyerCancellationrequestDate() != null
							&& lDbOrder.getContract().getStart_date() != null
							&& lDbOrder.getBuyerCancellationrequestDate()
									.compareTo(lDbOrder.getContract().getStart_date()) > 0
							&& lDbOrder.getNewContractEndDate() != null) {
						lDbOrder.setWfAction(
								WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER_PCM);
						lDbOrder.getContract().setEnd_date(lDbOrder.getNewContractEndDate());
					} else {
						lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER);
					}
					lDbOrder.setCancellationAcceptanceDate(new Date());
					updateAndRoute(lDbOrder);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "order cancellation request accepted by seller");
					lResponse.put(reason, lDbOrder.getSellerResponseOnCancellationRequest());
					if((StringUtils.isNotBlank(lDbOrder.getOffering_type()) && lDbOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES)&& 
							!reason.equalsIgnoreCase("epbgAndTransactionChargesIsNotApplicable"))) {
						MailNotificationUtility.cancellationRequestAcceptedBySellerMailToSellerForService(lDbOrder);
					}else {
						MailNotificationUtility.cancellationRequestAcceptedBySellerMailToBuyer(lDbOrder);
						MailNotificationUtility.cancellationRequestAcceptedBySellerMailToSeller(lDbOrder);
					}
					return lResponse;
				} else if (response.equals("N")) {
					if(!(lDbOrder.getWfAction().equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_CANCELLED))&&
							!(lDbOrder.getWfAction().equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_REJECTED))&&
							!(lDbOrder.getWfAction().equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_COMPLETED))){
						if(lDbOrder.getConsignees().get(0).getShipment().size()>0) {
							lDbOrder.setWfAction(WorkflowConstants.WFACTION_FULFILMENT_IN_PROGRESS);	
						}
						else {
						lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_REJECTED_BY_SELLER);
					}
					lDbOrder.setSellerResponseOnCancellationRequest(reason);
					if (!StringUtils.isEmpty(sellerRemark) && sellerRemark!=null) {
					JSONObject lAdditionalDetails = null;
					if (StringUtils.isEmpty(lDbOrder.getAdditionalDetails())) {
						lAdditionalDetails = new JSONObject();
						lAdditionalDetails.put(LiteralConstants.SELLER_REMARK, sellerRemark);
					} else {
						lAdditionalDetails = new JSONObject(lDbOrder.getAdditionalDetails());
						lAdditionalDetails.put(LiteralConstants.SELLER_REMARK, sellerRemark);
					}
					lDbOrder.setAdditionalDetails(lAdditionalDetails.toString());
					}
					updateAndRoute(lDbOrder);
					if(lDbOrder.getWfAction().equalsIgnoreCase("fullfillmentInProgress")) {
						OrderAccepted orderAccepted=new OrderAccepted();
						orderAccepted.orderCancellationRejectBySeller(lDbOrder);
					}
					if((StringUtils.isNotBlank(lDbOrder.getOffering_type()) && lDbOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES))) {
						MailNotificationUtility.cancellationRequestRejectedBySellerMailToSellerForService(lDbOrder);
					}
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
							LiteralConstants.ORDER_CANCELLATION_REQUEST_NOT_ACCEPTED_BY_SELLER);
					return lResponse;
				}else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
							"order Already cancelled or completed");
					return lResponse;
				 }
				}
			} else if ((lDbOrder.getTotal().getValue().compareTo(new BigDecimal(lTransactionCutChargeLimit)) == 0)
					|| (lDbOrder.getTotal().getValue().compareTo(new BigDecimal(lTransactionCutChargeLimit)) == 1)) {
				if (response.equals("Y")) {
					lDbOrder.setSellerResponseOnCancellationRequest(
							"order cancel due to cancellation raise by buyer and accepted by seller");
					if (lDbOrder.getBuyerCancellationrequestDate() != null
							&& lDbOrder.getContract().getStart_date() != null
							&& lDbOrder.getBuyerCancellationrequestDate()
									.compareTo(lDbOrder.getContract().getStart_date()) > 0
							&& lDbOrder.getNewContractEndDate() != null) {
						lDbOrder.setWfAction(
								WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER_PCM);
						lDbOrder.getContract().setEnd_date(lDbOrder.getNewContractEndDate());
					} else if (lDbOrder.getBuyerCancellationrequestDate() != null
							&& lDbOrder.getContract().getStart_date() != null
							&& lDbOrder.getBuyerCancellationrequestDate()
									.compareTo(lDbOrder.getContract().getStart_date()) > 0
							&& lDbOrder.getNewContractEndDate() == null) {
						lDbOrder.setWfAction(WorkflowConstants.WFACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER_FOR_SERVICE);
					} else {
						lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER);
					}
					lDbOrder.setRejectionDate(new Date());
					lDbOrder.setCancellationAcceptanceDate(new Date());
					updateAndRoute(lDbOrder);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "order cancellation request accepted by seller");
					lResponse.put(reason, lDbOrder.getSellerResponseOnCancellationRequest());
					if((StringUtils.isNotBlank(lDbOrder.getOffering_type()) && lDbOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES))) {
						MailNotificationUtility.cancellationRequestAcceptedBySellerMailToSellerForService(lDbOrder);
					}else {
						MailNotificationUtility.cancellationRequestAcceptedBySellerMailToBuyer(lDbOrder);
						MailNotificationUtility.cancellationRequestAcceptedBySellerMailToSeller(lDbOrder);
					}
					return lResponse;
				} else if (response.equals("N")) {
					try {
						String query = "select `TRANSACTION_STATUS` from order_payment_transaction where `PAYMENT_ID` = ? and contract_number = ?";
						List<String> queryParams = new ArrayList();
						queryParams.add(lDbOrder.getPaymentId());
						queryParams.add(lDbOrder.getContract().getNumber());
						LMDataAccessObject accessObject = new LMDataAccessObject();
						List<HashMap<String, Object>> queryResult = accessObject.fetchValues(query, queryParams);
						if (queryResult != null) {
							String status = queryResult.get(0).get(LiteralConstants.TRANSACTION_STATUS).toString();
							if (status.equals(LiteralConstants.PENDING)) {
								lDbOrder.setRejectionReason("");
								lDbOrder.setWfAction("paymentPending");
								updateAndRoute(lDbOrder);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										LiteralConstants.ORDER_CANCELLATION_REQUEST_NOT_ACCEPTED_BY_SELLER);
								return lResponse;
							} else if (status.equals(LiteralConstants.SUCCESS) && lDbOrder.getAcceptanceDate() == null) {
								lDbOrder.setRejectionReason("");
								lDbOrder.setWfAction("paymentSuccessOrderNotAccpted");
								updateAndRoute(lDbOrder);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										LiteralConstants.ORDER_CANCELLATION_REQUEST_NOT_ACCEPTED_BY_SELLER);
								return lResponse;
							} else if (status.equals(LiteralConstants.SUCCESS) && lDbOrder.getAcceptanceDate() != null) {
								lDbOrder.setWfAction("paymentSuccessAndOrderAccpted");
								lDbOrder.setRejectionReason("");
								updateAndRoute(lDbOrder);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										LiteralConstants.ORDER_CANCELLATION_REQUEST_NOT_ACCEPTED_BY_SELLER);
								return lResponse;
							} else if (status.equals(LiteralConstants.FAILURE)) {
								lDbOrder.setRejectionReason("");
								lDbOrder.setWfAction("paymentFailure");
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										LiteralConstants.ORDER_CANCELLATION_REQUEST_NOT_ACCEPTED_BY_SELLER);
								return lResponse;
							}
						} else if (lDbOrder.getOffering_type()
								.equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_GOODS) && 
								lDbOrder.getSeller().getOrderTransactionEbgEnabled().equalsIgnoreCase(WorkflowConstants.GEM_YES)) {
							lDbOrder.setRejectionReason("");
							lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_REJECTED_BY_SELLER);
							updateAndRoute(lDbOrder);
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									LiteralConstants.ORDER_CANCELLATION_REQUEST_NOT_ACCEPTED_BY_SELLER);
							return lResponse;
						}
						else if (lDbOrder.getOffering_type()
								.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)) {
							lDbOrder.setRejectionReason("");
							lDbOrder.setWfAction("paymentNotInitiate");
							updateAndRoute(lDbOrder);
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									LiteralConstants.ORDER_CANCELLATION_REQUEST_NOT_ACCEPTED_BY_SELLER);
							return lResponse;
						}
					} catch (Exception exception) {
						LOGGER.fatal("Exception in orderCancellationSellerResponse : ", exception);
					}
				}
			}
		} catch (SystemException | JSONException exception) {
			LOGGER.fatal("Exception while update and route :: ", exception);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.SYSTEM_EXCETION);
			} catch (JSONException jsonException) {
				LOGGER.fatal(LiteralConstants.EXCEPTION_PARSING_FAILURE_RESPONSE, jsonException);
			}
		}
		return lResponse;
	}

	@Override
	public int getOrderPaymentReceiptNumber() throws Exception {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getOrderPaymentReceiptNumber");

		int lReceiptNumber = 0;
		String lSelectReceiptNumberForUpdateQuery = "select `value` from configproperties where `key` = ? FOR UPDATE";// QueryHelper.getQueryByName("select_receipt_number_forupdate");
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		List lInputParamList = new ArrayList();
		lInputParamList.add("GEM_PAYMENT_INVOICE_NUMBER");
		List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lSelectReceiptNumberForUpdateQuery,
				lInputParamList);
		if (StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null && lDataList.get(0).get(WorkflowConstants.VALUE) != null) {
			lReceiptNumber = Integer.parseInt(lDataList.get(0).get(WorkflowConstants.VALUE).toString());
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("lReceiptNumber : " + lReceiptNumber);
			String lUpdateReceiptNumberQuery = "update configproperties set `value` = ? where `key` = ? limit 1";
			List lInputParamReceiptNumbeList = new ArrayList();
			lReceiptNumber += 1;
			lInputParamReceiptNumbeList.add("" + lReceiptNumber);
			lInputParamReceiptNumbeList.add("GEM_PAYMENT_INVOICE_NUMBER");
			LMDataAccessObject lAccessObject = new LMDataAccessObject();
			int lResult = lAccessObject.executeUpdate(lUpdateReceiptNumberQuery, lInputParamReceiptNumbeList);
			if (lResult != 1)
				throw new SystemException("925", "");
		}
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getOrderPaymentReceiptNumber : lReceiptNumber : " + lReceiptNumber);

		return lReceiptNumber;
	}

	@Override
	public JSONObject approveOrRejectConsumableDataByConsignee(String pContractNumber, String pOrderItemId,
			String pConsigneeArxId, JSONArray pConsumableData) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in approveOrRejectConsumableDataByConsignee : pContractNumber : " + pContractNumber
					+ " : pOrderItemId : " + pOrderItemId + " : pConsigneeArxId : " + pConsigneeArxId
					+ " : pConsumableData : " + pConsumableData);

		JSONObject lResponse = new JSONObject();
		try {
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String queryUpdateConsumableUnitData = "update consumable_unit_data set is_approved = ?, wfStage = ?, wfStatus = ? where consumable_unit_data_id = ?";
			List<List> lConsumableDataList = new ArrayList<>();
			int lNoOfRejectedResource = 0;
			JSONArray lResourceJSONArray = new JSONArray();
			for (int i = 0; i < pConsumableData.length(); i++) {
				JSONObject lConsumbaleJson = pConsumableData.getJSONObject(i);
				List lQueryParamList = new ArrayList<>();
				lQueryParamList.add(lConsumbaleJson.getString(LiteralConstants.IS_APPROVED));
				if (lConsumbaleJson.getString(LiteralConstants.IS_APPROVED).equalsIgnoreCase(LiteralConstants.BOOLEAN_TRUE)) {
					lQueryParamList.add(WorkflowConstants.WAITING_FOR_SELLER_REVIEW);
					lQueryParamList.add(WorkflowConstants.WAITING_FOR_SELLER_REVIEW);
				} else if (lConsumbaleJson.getString(LiteralConstants.IS_APPROVED).equalsIgnoreCase(LiteralConstants.BOOLEAN_FALSE)) {
					lQueryParamList.add(WorkflowConstants.WAITING_FOR_SELLER_REVIEW);
					lQueryParamList.add(WorkflowConstants.WAITING_FOR_SELLER_REVIEW);
					lNoOfRejectedResource++;
					JSONObject lResourceJSONObject = new JSONObject();
					lResourceJSONObject.put("resource_name", lConsumbaleJson.getString(LiteralConstants.SLOT));
					lResourceJSONArray.put(lResourceJSONObject);
				}
				lQueryParamList.add(lConsumbaleJson.getString(LiteralConstants.CONSUMABLE_UNIT_DATA_ID));
				lConsumableDataList.add(lQueryParamList);
			}

			int[] lSaveData = accessObject.batchExecution(queryUpdateConsumableUnitData, lConsumableDataList);
			for (int i = 0; i < lSaveData.length; i++) {
				if (lSaveData[i] != 1)
					throw new SystemException("926", "");
			}

			// update all consumable unit data and set stage/status as
			// 'WaitingForSellerReview'
			String lConsumableDataUpdateQuery = "update consumable_unit_data set wfStage = ?, wfStatus = ? where contract_number = ? and order_item_id = ? and consignee_arx_id = ?";
			List lQueryParamList = new ArrayList<>();
			lQueryParamList.add(WorkflowConstants.WAITING_FOR_SELLER_REVIEW);
			lQueryParamList.add(WorkflowConstants.WAITING_FOR_SELLER_REVIEW);
			lQueryParamList.add(pContractNumber);
			lQueryParamList.add(pOrderItemId);
			lQueryParamList.add(pConsigneeArxId);

			int lSavedata = accessObject.executeUpdate(lConsumableDataUpdateQuery, lQueryParamList);
			if (lSavedata <= 0)
				throw new SystemException("926", "");

			Order lOrder = fetchOrderfromDB(pContractNumber);
			MailNotificationUtility.resourceRejectedByConsigneeMailToSeller(lOrder, lNoOfRejectedResource,
					lResourceJSONArray);

			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Service Resources details successfully saved.");
		} catch (Exception exception) {
			LOGGER.fatal("Exception in approveOrRejectConsumableDataByConsignee : ", exception);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
						"Unable to approve/reject the Service Resources details.");
			} catch (Exception exception2) {
				LOGGER.fatal(
						"Excception while parsing failure data into json obejct : approveOrRejectConsumableDataByConsignee : ",
						exception2);
			}
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving approveOrRejectConsumableDataByConsignee : lResponse : " + lResponse);

		return lResponse;
	}

	public JSONObject submitSellerAggregateCycle(String pAggregationCycleNumber) {
		JSONObject lResponse = new JSONObject();
		try {
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String updateAggregationStatus = "update service_aggregate_cycle set wfStatus = ? where aggregate_cycle_id = ? and is_active = 'Y' ";
			List queryParams = new ArrayList<>();
			queryParams.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_SELLER_REVIEWED);
			queryParams.add(pAggregationCycleNumber);
			int rowUpdated = accessObject.executeUpdate(updateAggregationStatus, queryParams);

			if (rowUpdated != 1) {
				LOGGER.fatal("Status is not updated");
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.AGGREGATE_NO_STATUS_UPDATE);
			}
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Aggregate cycle Status updated successfully");
			MailNotificationUtility
					.afterVerificationAndSubmissionOfSellerLogSheetMailToConsignee(pAggregationCycleNumber);
		} catch (Exception exception) {
			LOGGER.fatal("Exception while update aggregate cycle status ", exception);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.AGGREGATE_NO_STATUS_UPDATE);
			} catch (JSONException jsonException) {
				LOGGER.fatal("Exception while parsing the failure response in to json object :: ");
			}
		}
		return lResponse;
	}

	public JSONObject submitConsigneeAggregateCycle(String pAggregationCycleNumber) {
		JSONObject lResponse = new JSONObject();
		try {
			String lContractNumber = null;
			String lCurrentAggregateStatus = null;
			String lNewAggregateStatus = null;
			String lBillingCycleId = null;
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String lCurrentAggregateQuery = "select wfStatus, contract_number from service_aggregate_cycle where aggregate_cycle_id = ? and is_active = 'Y'";
			List<String> lCurrentAggregateInputParam = new ArrayList<>();
			lCurrentAggregateInputParam.add(pAggregationCycleNumber);
			List<HashMap<String, Object>> lCurrentAggregateData = accessObject.fetchValues(lCurrentAggregateQuery,
					lCurrentAggregateInputParam);
			if (StringUtils.isNotEmpty(lCurrentAggregateData) && lCurrentAggregateData.get(0) != null) {
				lCurrentAggregateStatus = lCurrentAggregateData.get(0).get(LiteralConstants.WFSTATUS) != null
						? lCurrentAggregateData.get(0).get(LiteralConstants.WFSTATUS).toString()
						: null;
				lContractNumber = lCurrentAggregateData.get(0).get(LiteralConstants.CONTRACT_NUMBER) != null
						? lCurrentAggregateData.get(0).get(LiteralConstants.CONTRACT_NUMBER).toString()
						: null;
				lBillingCycleId = lCurrentAggregateData.get(0).get(WorkflowConstants.BILLING_CYCLE_ID) != null
						? lCurrentAggregateData.get(0).get(WorkflowConstants.BILLING_CYCLE_ID).toString()
						: null;
			}

			if (StringUtils.isNotBlank(lCurrentAggregateStatus) && lCurrentAggregateStatus
					.equalsIgnoreCase(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_SELLER_REVIEWED))
				lNewAggregateStatus = WorkflowConstants.AGGRIGATE_CYCLE_STATUS_CONSIGNEE_APPROVED;
			else
				lNewAggregateStatus = WorkflowConstants.AGGRIGATE_CYCLE_STATUS_CONSIGNEE_REVIEWED;

			String updateAggregationStatus = "update service_aggregate_cycle set wfStatus = ? where aggregate_cycle_id = ? and is_active = 'Y'";
			List queryParams = new ArrayList<>();
			queryParams.add(lNewAggregateStatus);
			queryParams.add(pAggregationCycleNumber);
			int rowUpdated = accessObject.executeUpdate(updateAggregationStatus, queryParams);

			if (rowUpdated != 1) {
				LOGGER.fatal("Status is not updated");
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.AGGREGATE_NO_STATUS_UPDATE);
			}

			// after verification and submission of log sheet by consignee, send mail to
			// seller
			if (StringUtils.isNotBlank(lNewAggregateStatus)) {
				if (lNewAggregateStatus.equalsIgnoreCase(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_CONSIGNEE_REVIEWED)) {
					String lDateTime = StringUtils.getDateAsString(DateUtility.addOrSubtractDays(new Date(), 4));
					MailNotificationUtility
							.afterVerificationAndSubmissionOfConsigneeLogSheetMailToSeller(lContractNumber);
				} else if (lNewAggregateStatus
						.equalsIgnoreCase(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_CONSIGNEE_APPROVED)) {
					MailNotificationUtility.afterApprovedAndSubmissionOfConsigneeLogSheetMail(pAggregationCycleNumber,
							lBillingCycleId, lContractNumber);
				}
			}

			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Data Submitted Successfully");
		} catch (Exception exception) {
			LOGGER.fatal("Exception while update aggregate cycle status ", exception);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.AGGREGATE_NO_STATUS_UPDATE);
			} catch (JSONException jsonException) {
				LOGGER.fatal("Exception while parsing the failure response in to json object :: ", jsonException);
			}
		}
		return lResponse;
	}

	private void notifySellerForServiceLevelViolationsRecorded(String pAggregationCycleNumber) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in notifySellerForServiceLevelViolationsRecorded : pAggregationCycleNumber : "
					+ pAggregationCycleNumber);
		try {
			String lContractNumber = null;
			JSONArray lSlaJsonArray = null;
			LMDataAccessObject accessObject = new LMDataAccessObject();
			StringBuilder lSlaQuery = new StringBuilder();
			lSlaQuery.append(
					"select sl.contract_number as contract_number, sl.sla_instance as sla_instance, sla.sla_clause_name as sla_clause_name ");
			lSlaQuery.append(
					"from service_log sl inner join service_sla_clause_master sla on sl.sla_clause_id = sla.sla_clause_id ");
			lSlaQuery.append("where sl.aggregate_cycle_id = ?");
			List<String> lSlaInputParam = new ArrayList<>();
			lSlaInputParam.add(pAggregationCycleNumber);
			List<HashMap<String, Object>> lSlaData = accessObject.fetchValues(lSlaQuery.toString(), lSlaInputParam);
			if (StringUtils.isNotEmpty(lSlaData)) {
				lSlaJsonArray = new JSONArray();
				for (HashMap<String, Object> lData : lSlaData) {
					lContractNumber = lData.get(LiteralConstants.CONTRACT_NUMBER).toString();
					JSONObject lSlaJsonObject = new JSONObject();
					lSlaJsonObject.put(LiteralConstants.SLA_INSTANCE, String.valueOf(lData.get(LiteralConstants.SLA_INSTANCE)));
					lSlaJsonObject.put("sla_clause", String.valueOf(lData.get(LiteralConstants.SLA_CLAUSE_NAME)));
					lSlaJsonArray.put(lSlaJsonObject);
				}
			}
			// service level violations recorded by consignee, send mail to seller
			if (StringUtils.isNotBlank(lContractNumber) && lSlaJsonArray != null) {
				String lDateTime = StringUtils.getDateAsString(DateUtility.addOrSubtractDays(new Date(), 4));
				MailNotificationUtility.serviceLevelViolationsRecordedMailToSeller(lContractNumber, lSlaJsonArray,
						lDateTime);
			}
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("Leaving notifySellerForServiceLevelViolationsRecorded");
		} catch (Exception exception) {
			LOGGER.fatal("Exception in notifySellerForServiceLevelViolationsRecorded ", exception);
		}
	}

	public JSONObject updateServiceStartDate(String pServiceStartDate, String pContractNumber) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in updateServiceStartDate method with inputs " + pServiceStartDate + " :: "
					+ pContractNumber);

		LMDataAccessObject accessObject = new LMDataAccessObject();
		JSONObject lResponse = new JSONObject();
		try {
			String[] orderStageAndStatus = getContractStageAndStatus(pContractNumber);
			if (orderStageAndStatus != null) {
				if (orderStageAndStatus[0].equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_ACCEPTED)
						&& orderStageAndStatus[1].equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_ACCEPTED)) {
					String updateServiceStageDate = "update `order` set service_start_date = ? where contract_number = ? limit 1";
					List queryParams = new ArrayList<>();
					queryParams.add(StringUtils.getDateFromString(pServiceStartDate));
					queryParams.add(pContractNumber);
					int lNumberOfRowUpdated = accessObject.executeUpdate(updateServiceStageDate, queryParams);
					if (lNumberOfRowUpdated == 1) {
						this.pushServiceStartDateToMarket(pContractNumber, pServiceStartDate);
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Service start date updated properly");
					}
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
						"Not allowed to set service start date in in this stage");
			}
		} catch (Exception exception) {
			LOGGER.fatal("Exception in updateServiceStartDate : ", exception);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.SYSTEM_EXCETION);
			} catch (JSONException jsonException) {
				LOGGER.fatal("Exception while parsing the failure response into jsonobject", jsonException);
			}
		}
		return lResponse;
	}

	private void pushServiceStartDateToMarket(String pContractNumber, String pServiceStartDate) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in pushServiceStartDateToMarket : " + pContractNumber + " :: " + pServiceStartDate);
		try {
			String lInfiAuthToken = ConfigReader.getProperty(WorkflowConstants.INFI_AUTH_TOKEN);
			JSONObject lRequestJson = new JSONObject();
			JSONObject lRequestPayloadJson = new JSONObject();
			lRequestPayloadJson.put(LiteralConstants.CONTRACT_NUMBER, pContractNumber);
			lRequestPayloadJson.put(WorkflowConstants.SERVICE_START_DATE, StringUtils.getDateAsString(
					StringUtils.getDateFromString(pServiceStartDate, WorkflowConstants.DATE_FORMAT), "MM-dd-yyyy"));
			lRequestJson.put(LiteralConstants.AUTH_TOKEN, lInfiAuthToken);
			lRequestJson.put(WorkflowConstants.PAYLOAD, lRequestPayloadJson);

			String lInfiStoreServiceStartDateUrl = ConfigReader.getProperty("infiStoreServiceStartDateUrl");
			String lInsertOrderNotificationQuery = QueryHelper.getQueryByName(WorkflowConstants.INSERT_ORDER_NOTIFICATION);
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List lQueryParams = new ArrayList<String>();
			lQueryParams.add(pContractNumber);
			lQueryParams.add(lInfiStoreServiceStartDateUrl);
			lQueryParams.add(lRequestJson.toString());
			lQueryParams.add("");
			lQueryParams.add(WorkflowConstants.NEW);
			lQueryParams.add("ServiceStartDate");

			int lNumberOfRowInserted = lmDataAccessObject.executeUpdate(lInsertOrderNotificationQuery, lQueryParams);
			if (lNumberOfRowInserted != 1) {
				throw new SystemException("", "Exception in pushServiceStartDateToMarket");
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in pushServiceStartDateToMarket : ", e);
		}
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving pushServiceStartDateToMarket : ");
	}

	private String[] getContractStageAndStatus(String pContractNumber) {
		String[] stageStatusArray = new String[2];
		Connection connection = null;
		ResultSet lResultSet = null;
		PreparedStatement preparedStatement = null;
		try {
			connection = ServiceUtil.getInstance().getConnection();
			String query = "select wfStage, wfStatus from `order` where contract_number = ?";
			preparedStatement = connection.prepareStatement(query);
			preparedStatement.setString(1, pContractNumber);
			lResultSet = preparedStatement.executeQuery();
			if (lResultSet != null) {
				lResultSet.next();
				stageStatusArray[0] = lResultSet.getString(LiteralConstants.WFSTAGE).toString();
				stageStatusArray[1] = lResultSet.getString(LiteralConstants.WFSTATUS).toString();
			}
		} catch (SystemException systemException) {

		} catch (SQLException exception) {
			System.out.println("");
		} finally {
			try {
				if (connection != null)
					connection.close();
				if (lResultSet != null)
					lResultSet.close();
				if (preparedStatement != null)
					preparedStatement.close();
			} catch (SQLException sqlException) {
				LOGGER.fatal(
						"Exception while closing the connection and result set in getContractStageAndStatus method");
			}
		}
		return stageStatusArray;
	}

	public JSONObject generateDuplicatePaymentReceipt(JSONObject contractNumber) {
		JSONObject lResponse = new JSONObject();
		try {
			GeneratePaymentReceipt generatePaymentReceipt = new GeneratePaymentReceipt();
			String orderNumber = contractNumber.getString(LiteralConstants.CONTRACT_NUMBER);
			LOGGER.debug("Order Number :: ", orderNumber);
			Order order = getOrder(orderNumber);
			order.setWfAction(WfActionConstants.paymentSuccessful);
			generatePaymentReceipt.execute(order);
			LOGGER.debug("Receipt generated for Order number " + orderNumber + " Successfully");

			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
		} catch (Exception exception) {
			LOGGER.fatal("Exception while generate Receipt for order number  ", exception);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			} catch (JSONException jsonException) {

			}
		}
		return lResponse;
	}

	public JSONObject getOrderStatsForSeller(String pOrganizationId) {
		JSONObject lResponse = new JSONObject();
		String lStrStatsQuery = "select count(1) as noOfOrders,wfStage,wfStatus,stageCaption,statusCaption from `order` where organization_id = ? group by wfstage,wfStatus";
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		List lParamList = new ArrayList();
		lParamList.add(pOrganizationId);
		try {
			List<HashMap<String, Object>> listResult = lmDataAccessObject.fetchValues(lStrStatsQuery, lParamList);
			JSONArray lOrderData = new JSONArray();
			listResult.forEach(item -> {
				String lStrWfStage = (String) item.get(LiteralConstants.WFSTAGE);
				String lStrWfStatus = (String) item.get(LiteralConstants.WFSTATUS);
				String lStrStageCaption = (String) item.get(LiteralConstants.STAGE_CAPTION);
				String lStrStatusCaption = (String) item.get(LiteralConstants.STATUS_CAPTION);
				String lStrNoOfOrders = (String) item.get("noOfOrders");
				JSONObject lData = new JSONObject();
				try {
					lData.put(LiteralConstants.WFSTAGE, lStrWfStage);
					lData.put(LiteralConstants.WFSTATUS, lStrWfStatus);
					lData.put(LiteralConstants.STAGE_CAPTION, lStrStageCaption);
					lData.put(LiteralConstants.STATUS_CAPTION, lStrStatusCaption);
					lData.put("noOfOrders", lStrNoOfOrders);
					lOrderData.put(lData);
				} catch (JSONException e) {
					LOGGER.fatal("Error while adding data to jsonarray", e);
				}
			});
			lResponse.put(LiteralConstants.DATA, lOrderData);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
		} catch (Exception e) {
			LOGGER.fatal("Error in getOrderStatsForSeller ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
			}

		}
		return lResponse;
	}

	public JSONObject getTransactionPaymentDetails(String pInputDetails) throws SystemException {
		JSONObject response = new JSONObject();
		JSONObject inputObj = null;
		JSONArray filterObj = null;
		StringBuilder lQueryPaymentTransaction = new StringBuilder("select * from `order_payment_transaction` ");
		StringBuilder lQueryCountPaymentTransaction = new StringBuilder("select * from `order_payment_transaction` ");
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		if (pInputDetails != null) {
			try {
				String start = "0";
				String noOfRec = "10";
				inputObj = new JSONObject(pInputDetails);
				filterObj = inputObj.getJSONArray(LiteralConstants.FILTERS);
				if (filterObj.length() > 0) {
					lQueryPaymentTransaction.append(LiteralConstants.WHERE_CLAUSE);
					lQueryCountPaymentTransaction.append(LiteralConstants.WHERE_CLAUSE);
				}
				for (int i = 0; i < filterObj.length(); i++) {
					JSONObject jsonObj = filterObj.getJSONObject(i);
					String columnName = jsonObj.getString(LiteralConstants.COLUMN_NAME);
					String operator = jsonObj.getString(WorkflowConstants.OPERATOR);
					String columnValue = jsonObj.getString(LiteralConstants.COLUMN_VALUE);
					String dataType = LiteralConstants.STRING_DATATYPE;
					if (jsonObj.has(LiteralConstants.DATA_TYPE))
						dataType = jsonObj.getString(LiteralConstants.DATA_TYPE);
					if (jsonObj.has(LiteralConstants.DATA_TYPE) && dataType.equalsIgnoreCase(LiteralConstants.STRING_DATATYPE)) {
						columnValue = "'" + columnValue + "'";
					} else if (jsonObj.has(LiteralConstants.DATA_TYPE) && dataType.equalsIgnoreCase("date")) {
						columnName = "date(" + columnName + ")";
						columnValue = "'" + columnValue + "'";
					} else {
						columnValue = "'" + columnValue + "'";
					}
					String connector = "";
					if (jsonObj.has(WorkflowConstants.CONNECTOR) && jsonObj.getString(WorkflowConstants.CONNECTOR) != null)
						connector = jsonObj.getString(WorkflowConstants.CONNECTOR);
					lQueryPaymentTransaction
							.append(" " + columnName + " " + operator + " " + columnValue + " " + connector);
					lQueryCountPaymentTransaction
							.append(" " + columnName + " " + operator + " " + columnValue + " " + connector);
				}
				if (inputObj.has(LiteralConstants.START)) {
					start = String.valueOf(inputObj.getInt(LiteralConstants.START));
				}
				if (inputObj.has(LiteralConstants.NO_OF_RECORDS_1) && inputObj.getInt(LiteralConstants.NO_OF_RECORDS_1) > 0) {
					noOfRec = String.valueOf(inputObj.getInt(LiteralConstants.NO_OF_RECORDS_1));
				} else if (inputObj.has(LiteralConstants.NO_OF_RECORDS_1) && inputObj.getInt(LiteralConstants.NO_OF_RECORDS_1) == -1) {
					noOfRec = String.valueOf(inputObj.getInt(LiteralConstants.NO_OF_RECORDS_1));
				}

				if (LOGGER.isDebugEnabled())
					LOGGER.debug("OrderCountQuery =" + lQueryCountPaymentTransaction.toString());
				int totalNoOfRecords = lmDataAccessObject.getNoOfRecords(lQueryCountPaymentTransaction.toString());
				String lStrQueryPaymentData = "";

				if (noOfRec.equalsIgnoreCase("-1")) {
					lStrQueryPaymentData = "SELECT A.*, E.ACK_NO, E.ACK_DATE, E.IRN_NO, B.organization_id,B.organization_name,B.seller_GSTIN,B.seller_state,C.totalValue,D.`tds_amount`, D.`tds_certificate_document_path` from ( "
							+ lQueryPaymentTransaction
							+ ") A INNER JOIN seller B ON A.contract_number = B.contract_number INNER JOIN `order` C ON A.contract_number = C.contract_number "
							+ "LEFT JOIN `ot_seller_tds_ledger_master` D ON A.payment_id =  D.`payment_id`"
							+ "LEFT JOIN transaction_einvoice E ON A.payment_id = E.payment_id";
				} else {
					lStrQueryPaymentData = "SELECT A.*,  E.ACK_NO,  E.ACK_DATE,  E.IRN_NO,  B.organization_id,  B.organization_name,  B.seller_GSTIN,  B.seller_state,  C.totalValue,  D.tds_amount,  D.tds_certificate_document_path "
							+ "from ( " +lQueryPaymentTransaction + " limit " + start + "," + noOfRec +") A "
							+ "INNER JOIN seller B ON A.contract_number = B.contract_number "
							+ "INNER JOIN `order` C ON A.contract_number = C.contract_number "
							+ "LEFT JOIN ot_seller_tds_ledger_master D ON A.payment_id = D.payment_id "
							+ "LEFT JOIN transaction_einvoice E ON A.payment_id = E.payment_id";
				}
				List lParamList = new ArrayList();
				List<HashMap<String, Object>> listResult = lmDataAccessObject.fetchValues(lStrQueryPaymentData,
						lParamList);
				JSONArray lOrderData = new JSONArray();
				if (StringUtils.isNotEmpty(listResult)) {
					listResult.forEach(item -> {
						String lContractNumber = (String) item.get(WorkflowConstants.DB_CONTACT_NUMBER_1);
						String lOrganizationId = (String) item.get(LiteralConstants.ORGANIZATION_ID);
						String lOrganizationName = (String) item.get(LiteralConstants.ORGANIZATION_NAME_1);
						String lSellerGstin = (String) item.get(LiteralConstants.SELLER_GSTIN);
						String lSellerState = (String) item.get(LiteralConstants.SELLER_STATE);
						String lPaymentId = (String) item.get(WorkflowConstants.PAYMNET_ID);
						String lBankTransactionId = (String) item.get(LiteralConstants.BANK_TRANSACTION_ID);
						String lPaymentGatewatName = (String) item.get(LiteralConstants.PAYMENT_GATEWAY_NAME_UPPERCASE);
						Date lDateRequestDate = (Date) item.get(LiteralConstants.REQUEST_DATE);
						String lRequestDate = StringUtils.getDateAsString(lDateRequestDate);
						String lAmount = (String) item.get(LiteralConstants.AMOUNT_UPPERCASE);
						String lCgst = (String) item.get(LiteralConstants.CGST_1);
						String lSgst = (String) item.get(LiteralConstants.SGST_1);
						String lIgst = (String) item.get(LiteralConstants.IGST_1);
						String lContractAmount = (String) item.get(LiteralConstants.TOTAL_VALUE);
						Date lDateTransactionDate = (Date) item.get(LiteralConstants.TRANSACTION_DATE_1);
						String lTransactionDate = StringUtils.getDateAsString(lDateTransactionDate);
						String lAmountWithoutTax = (String) item.get(LiteralConstants.AMOUNT_WITHOUT_TAX_2);
						String lTransactionStatus = (String) item.get(LiteralConstants.TRANSACTION_STATUS);
						String lInvoiceNumber = (String) item.get(LiteralConstants.INVOICE_NUMBER);
						String lInvoiceReferenceNumber = (String) item.get(LiteralConstants.IRN_NO);
						String lAckNo = (String) item.get(LiteralConstants.ACK_NO);
						Date lAckDate = (Date) item.get(LiteralConstants.ACK_DATE);						
						String lTdsAmount = "";
						if (item.get(LiteralConstants.TDS_AMOUNT_1) != null)
							lTdsAmount = (String) item.get(LiteralConstants.TDS_AMOUNT_1);
						JSONObject lData = new JSONObject();
						try {
							lData.put(LiteralConstants.CONTRACT_NUMBER, lContractNumber);
							lData.put(LiteralConstants.ORGANIZATION_ID, lOrganizationId);
							lData.put(LiteralConstants.ORGANIZATION_NAME_1, lOrganizationName);
							lData.put(LiteralConstants.SELLER_GSTIN, lSellerGstin);
							lData.put(LiteralConstants.SELLER_STATE, lSellerState);
							lData.put(LiteralConstants.PAYMENT_ID, lPaymentId);
							lData.put(LiteralConstants.BANK_TRANSACTION_ID_LOWERCASE, lBankTransactionId);
							lData.put("payment_gateway_name", lPaymentGatewatName);
							lData.put(LiteralConstants.REQUEST_DATE, lRequestDate);
							lData.put("Amount", lAmount);
							lData.put(LiteralConstants.CGST_1, lCgst);
							lData.put(LiteralConstants.SGST_1, lSgst);
							lData.put(LiteralConstants.IGST_1, lIgst);
							lData.put("Transaction_date", lTransactionDate);
							lData.put("Amount_Without_tax", lAmountWithoutTax);
							lData.put("Transaction_Status", lTransactionStatus);
							lData.put("Invoice_number", lInvoiceNumber);
							lData.put(LiteralConstants.IRN_NO, lInvoiceReferenceNumber);
							lData.put(LiteralConstants.ACK_NO, lAckNo);
							lData.put(LiteralConstants.ACK_DATE, lAckDate);					
							lData.put("Invoice_url", ConfigReader.getProperty(WorkflowConstants.FULFILMENT_BASE_URL)
									+ "fds?contractNumber=" + lContractNumber);
							lData.put("contract_total_value", lContractAmount);
							if (item.get(LiteralConstants.TDS_AMOUNT_1) != null)
								lData.put(LiteralConstants.TDS_AMOUNT_1, lTdsAmount);
							if (item.get("tds_certificate_document_path") != null)
								lData.put("tds_certificate_url",
										ConfigReader.getProperty(WorkflowConstants.FULFILMENT_BASE_URL) + "fds?TDSCertificate="
												+ EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(lContractNumber,
														ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY))));
							lOrderData.put(lData);
						} catch (Exception e) {
							LOGGER.fatal("Error while adding data to jsonarray", e);
						}
					});
					response.put(LiteralConstants.DATA, lOrderData);
					response.put(WorkflowConstants.TOTAL_NO_OF_RECORDS, totalNoOfRecords);
					response.put("NoOfRecords", lOrderData.length());
					response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				} else {
					response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					response.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.NO_DATA_FOUND);
				}
			} catch (JSONException jse) {
				LOGGER.fatal("JSONException in getTransactionPaymentDetails ::", jse);
				throw new SystemException("100", jse);
			} catch (Exception jse) {
				LOGGER.fatal("Exception in getTransactionPaymentDetails ::", jse);
				throw new SystemException("100", jse);
			} finally {
				try {
					if (lmDataAccessObject.getConnection() != null) {
						lmDataAccessObject.getConnection().close();
						lmDataAccessObject.setConnection(null);
					}
				} catch (Exception e) {
					LOGGER.fatal(LiteralConstants.JSONEXCEPTION_IN_CLOSING_CONNECTION, e);
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving getTransactionPaymentDetails :: response :: ");
		}
		return response;
	}

	public JSONObject regeneratePaymentReceipt(String pContractNumber) throws SystemException {
		JSONObject lResponse = new JSONObject();

		Order lOrder = null;
		if (pContractNumber != null)
			lOrder = getOrder(pContractNumber);
		if (lOrder != null) {
			IWorkflowEvent lWorkflowEvent = (IWorkflowEvent) ServiceUtil.getInstance()
					.getBean("GeneratePaymentReceipt");
			lOrder.setWfAction(WfActionConstants.paymentSuccessful);
			lWorkflowEvent.execute(lOrder);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			} catch (JSONException e) {
			}
		}
		return lResponse;
	}

	public JSONObject cancelOrderPayment(String pContractNumber, boolean pIsAutoCancelInitiated) {
		JSONObject lResponse = new JSONObject();
		TransactionManager lTransactionManager = new TransactionManager();
		try {
			Order lOrder = null;
			if (pContractNumber != null)
				lOrder = getOrder(pContractNumber);
			if (lOrder != null) {
				String lPaymentId = lOrder.getPaymentId();
				JSONObject lPayloadData = getPaymentTransaction(lPaymentId);
				String lUrlPaymentStatus = ConfigReader.getProperty(LiteralConstants.PAYMENT_GATEWAY_STATUSAPI_URL);
				LoggerUtility.printDebugLog(LOGGER, "Payment Status request %s", lPayloadData);

				String lPaymentResponse = WebServiceUtil.getResponse(lUrlPaymentStatus, lPayloadData.toString(),
						WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON, WorkflowConstants.REQUEST_TYPE_POST);
				LoggerUtility.printDebugLog(LOGGER, "Payment Status response2 %s", lPaymentResponse);

				JSONObject lJsonPaymentResponse = new JSONObject(lPaymentResponse);
				String lStrOrderCancelStatus = lJsonPaymentResponse.getString("order_cancel_status");
				String lStrOrderCancelRemarks = lJsonPaymentResponse.getString("order_cancel_remarks");
				if (lStrOrderCancelStatus.equalsIgnoreCase("Successfully Cancelled")) {
					lOrder.setWfAction(WfActionConstants.paymentFailed);
					LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
					String lStrQueryUpdateSuccessTransaction = "update order_payment_transaction set VERIFICATION_REQUEST_DATA = ? , VERIFICATION_RESPONSE_DATA = ? , TRANSACTION_STATUS = ? , TRANSACTION_DATE = ?  where PAYMENT_ID = ?";
					List<String> lOrderPaymentTransactionParamList = new ArrayList<>();
					lOrderPaymentTransactionParamList.add(lPayloadData.toString()); // pRequest.toString()
					lOrderPaymentTransactionParamList.add(lPaymentResponse); // pResponse.toString()
					if(pIsAutoCancelInitiated) {
						lOrderPaymentTransactionParamList.add("AutoCancelled");
					}else {
						lOrderPaymentTransactionParamList.add("Cancelled");
					}
					lOrderPaymentTransactionParamList.add(StringUtils.getDateAsString(new Date()));
					lOrderPaymentTransactionParamList.add(lPaymentId);
					int lResult = lMDataAccessObject.executeUpdate(lStrQueryUpdateSuccessTransaction,
							lOrderPaymentTransactionParamList);  
					if (lResult == 1) {
						JSONObject lJsonResponse = updateAndRoute(lOrder);
						if (lJsonResponse.has(WorkflowConstants.RESPONSE_CODE) && lJsonResponse
								.get(WorkflowConstants.RESPONSE_CODE).equals(WorkflowConstants.SUCCESS)) {
							if (lOrder.getWfAction().equals(WfActionConstants.paymentFailed)) {
								IRevenueService lIRevenueService = new RevenueServiceImpl();
								if (lOrder.getIsSlabWiseTcApplicable().equalsIgnoreCase("Y")) {
									boolean isSellerPaidAmc = lIRevenueService.isSellerPaidAmc(
											lOrder.getSeller().getPanNumber(),
											DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn()));
									if (!isSellerPaidAmc
											&& StringUtils.isNotBlank(lPayloadData.getString(LiteralConstants.IS_AMC_APPLICABLE_1))
											&& lPayloadData.getString(LiteralConstants.IS_AMC_APPLICABLE_1).equalsIgnoreCase("Y")) {
										SellerAmcDetails lSellerAmcDetails = new SellerAmcDetails();
										lSellerAmcDetails.setOrgId(lOrder.getSeller().getOrganizationId());
										lSellerAmcDetails.setPanNumber(lOrder.getSeller().getPanNumber());
										lSellerAmcDetails.setPaymentId(lPaymentId);
										lSellerAmcDetails.setTransactionStatus(LiteralConstants.FAILURE);
										lSellerAmcDetails.setIsActive("N");
										try {
											BigDecimal lAmcLimit = new BigDecimal(
													ConfigReader.getProperty(LiteralConstants.AMC_LIMIT));
											BigDecimal lRemainingInCurrentFy = lAmcLimit.subtract(new BigDecimal(
													lIRevenueService.getOrderTotalForCurrentFinancialYear(
															lOrder.getSeller().getPanNumber(),
															DateUtility.getFinancialYearFromDateWithoutDate(
																	lOrder.getCreateOn()))));
											// Rollback the orders from WFSP/WFEC to WFSC/OA
											List<String> lSelectQueryParam = new ArrayList<>();
											lSelectQueryParam.add(WfStatusConstants.WAITING_FOR_SELLER_PAYMENT);
											lSelectQueryParam.add(WfStatusConstants.WAITING_FOR_EPBG_CONFIRMATION);
											lSelectQueryParam.add(lOrder.getSeller().getPanNumber());
											lSelectQueryParam.add("Y");
											lSelectQueryParam.add(lRemainingInCurrentFy.toString());
											IOrderServiceHelper orderServiceHelper = new OrderServiceHelperImpl();
											orderServiceHelper.rollBackOrders(lSelectQueryParam, false,
													DateUtility.getFinancialYearFromDateWithDate(lOrder.getCreateOn()));

										} catch (Exception ex) {
											throw new SystemException("1221", ex);
										}
										lIRevenueService.updateSellerAmcDetails(lSellerAmcDetails);
									}
								}
								String lQuery = "select REQUEST_DATE from order_payment_transaction where payment_id = ?";
								List<String> lQueryParam = new ArrayList<>();
								lQueryParam.add(lPaymentId);
								List<HashMap<String, Object>> lDataList = lMDataAccessObject.fetchValues(lQuery,
										lQueryParam);
								if (StringUtils.isNotEmpty(lDataList)) {
									LocalDate lRequestDate = new SimpleDateFormat(LiteralConstants.DATETIME_FORMAT)
											.parse(lDataList.get(0).get(LiteralConstants.REQUEST_DATE).toString()).toInstant()
											.atZone(ZoneId.systemDefault()).toLocalDate();
									LocalDate lTdsCutOffData = StringUtils
											.getDateFromString(ConfigReader.getProperty("TDS_CUT_OFF_DATE")).toInstant()
											.atZone(ZoneId.systemDefault()).toLocalDate();
									if (lRequestDate.isEqual(lTdsCutOffData) || lRequestDate.isAfter(lTdsCutOffData)) {
										lIRevenueService.sellerTdsTransactionStatusHandler(
												lOrder.getSeller().getOrganizationId(), lOrder.getNumber(), LiteralConstants.FAILURE,
												lPaymentId, lOrder.getPanNumber(),
												DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn()));
									}

								} else {
									throw new SystemException("1224",
											"Unable to find record for payment id " + lOrder.getPaymentId());
								}
							}
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lStrOrderCancelRemarks);
						} else {
							throw new SystemException("100", "Unable to cancel the order");
						}
					}
				} else if (lStrOrderCancelStatus.equalsIgnoreCase("Cancel Failed")) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lStrOrderCancelRemarks);
				}
			}
			lTransactionManager.commit();
		} catch (SystemException e) {
			LOGGER.fatal("Error while cancelling payment for contract_number" + pContractNumber, e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {

			}
		} catch (Exception e) {
			LOGGER.fatal("Error while cancelling payment for contract_number" + pContractNumber, e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {

			}
		} finally {
			lTransactionManager.rollback();
		}
		return lResponse;
	}

	public JSONObject getPaymentTransaction(String pPaymentId) {
		JSONObject lResponse = new JSONObject();
		String lStrQuery = "select PAYMENT_ID,BANK_TRANSACTION_ID,CONTRACT_NUMBER,BILL_NUMBER,PAYMENT_GATEWAY_NAME,AMOUNT,BUYER_ID,REQUEST_DATE,AMOUNT,BUYER_ID,TRANSACTION_DATE,RESPONSE,TRANSACTION_STATUS,is_amc_applicable FROM ORDER_PAYMENT_TRANSACTION WHERE PAYMENT_ID = ?";
		List<String> lQueryParam = new ArrayList<String>();
		lQueryParam.add(pPaymentId);
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			lConnection = ServiceUtil.getInstance().getConnection();
			lmDataAccessObject.setConnection(lConnection);
			String lClientId = ConfigReader.getProperty(LiteralConstants.PAYMENT_GATEWAY_CLIENT_ID);
			String lClientToken = ConfigReader.getProperty(LiteralConstants.PAYMENT_GATEWAY_CLIENT_TOKEN);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lStrQuery, lQueryParam);
			String lBankTransactionId = "";
			String lPaymentId = "";
			String lBillNumber = "";
			String lStrTransactionDate = "";
			String lPaymentGatewayName = "";

			if (lDataList.get(0).get(LiteralConstants.BANK_TRANSACTION_ID) != null)
				lBankTransactionId = lDataList.get(0).get(LiteralConstants.BANK_TRANSACTION_ID).toString();

			if (lDataList.get(0).get(WorkflowConstants.PAYMNET_ID) != null)
				lPaymentId = lDataList.get(0).get(WorkflowConstants.PAYMNET_ID).toString();

			if (lDataList.get(0).get(LiteralConstants.BILL_NUMBER_UPPERCASE) != null)
				lBillNumber = lDataList.get(0).get(LiteralConstants.BILL_NUMBER_UPPERCASE).toString();

			if (lDataList.get(0).get(LiteralConstants.PAYMENT_GATEWAY_NAME_UPPERCASE) != null)
				lPaymentGatewayName = lDataList.get(0).get(LiteralConstants.PAYMENT_GATEWAY_NAME_UPPERCASE).toString();

			BigDecimal lTransactionCharge = new BigDecimal(lDataList.get(0).get(LiteralConstants.AMOUNT_UPPERCASE).toString());
			SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd-MM-YYYY");

			try {
				if (lDataList.get(0).get(LiteralConstants.TRANSACTION_DATE_1) != null) {
					Date lDateTransactionDate = (Date) lDataList.get(0).get(LiteralConstants.TRANSACTION_DATE_1);
					lStrTransactionDate = lTransactionDateFormat.format(lDateTransactionDate);
				}
			} catch (Exception e) {

			}
			String lOrderId = lDataList.get(0).get(WorkflowConstants.DB_CONTACT_NUMBER_1).toString();
			String lPaymentStatus = lDataList.get(0).get(LiteralConstants.TRANSACTION_STATUS).toString();
			String lIsAmcApplicable = lDataList.get(0).get(LiteralConstants.IS_AMC_APPLICABLE_1).toString();

			if (lPaymentStatus.equalsIgnoreCase(LiteralConstants.PENDING) || lPaymentStatus.equalsIgnoreCase("New")) {
				lBankTransactionId = "";
			} else {
				lOrderId = "";
			}

			String lRequestDate = String.valueOf(new Date().getTime());
			StringBuilder lAuthenticationData = new StringBuilder();
			lAuthenticationData.append(lPaymentId);
			lAuthenticationData.append(":");
			lAuthenticationData.append(lClientId);
			lAuthenticationData.append(":");
			lAuthenticationData.append(lBankTransactionId);
			lAuthenticationData.append(":");
			lAuthenticationData.append(lOrderId);
			lAuthenticationData.append(":");
			lAuthenticationData.append(lStrTransactionDate);
			lAuthenticationData.append(":");
			lAuthenticationData.append(lRequestDate);
			lAuthenticationData.append(":");
			lAuthenticationData.append(lBillNumber);
			lAuthenticationData.append(":");
			lAuthenticationData.append(lTransactionCharge.toPlainString());
			lAuthenticationData.append(":");
			lAuthenticationData.append(lClientToken);

			String lAuthenticationToken = EncryptionUtility.generateMD5(lAuthenticationData.toString());

			JSONObject lJsonData = new JSONObject();
			lJsonData.put(LiteralConstants.CLIENT_ID_1, lClientId);
			lJsonData.put(LiteralConstants.BANK_TRANSACTION_ID_LOWERCASE, lBankTransactionId);
			lJsonData.put(LiteralConstants.ORDER_ID, lOrderId);
			lJsonData.put(LiteralConstants.TRANSACTION_DATE, lStrTransactionDate);
			lJsonData.put(LiteralConstants.PAYMENT_ID, lPaymentId);
			lJsonData.put(LiteralConstants.REQUEST_DATE_1, lRequestDate);
			lJsonData.put(LiteralConstants.BILL_NUMBER, lBillNumber);
			lJsonData.put(LiteralConstants.AMOUNT, lTransactionCharge.toPlainString());
			lJsonData.put(LiteralConstants.AUTHENTICATION, lAuthenticationToken);
			lJsonData.put("payment_mode", lPaymentGatewayName);
			lJsonData.put(LiteralConstants.TRANSACTION_TYPE, "cancel");
			lJsonData.put(LiteralConstants.IS_AMC_APPLICABLE_1, lIsAmcApplicable);

			return lJsonData;
		} catch (Exception e) {
			return lResponse;
		}
	}

	private void postContractChangesRequested(Order pOrder) throws SystemException, JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in postContractChangesRequested :: ");
		}
		Order lAmendedOrder = this.fetchOrderfromDB(pOrder.getAmendment().getAmended_purchase_number());
		lAmendedOrder.setWfAction("contractChangeRequested");
		if (lAmendedOrder.getWfStage().equals(WorkflowConstants.GEMORDER_STAGE_ORDER_ACCEPTED)) {
			updateAndRoute(lAmendedOrder);
		} else if (lAmendedOrder.getWfStage().equals(WorkflowConstants.ORDER_STAGE_CONTRACT_CHANGE_REQUESTED)) {
			throw new SystemException("1205", new Throwable());
		} else {
			throw new SystemException("1204", new Throwable());
		}
	}

	@Override
	public void updateBuyerRating(Buyer pBuyer) throws SystemException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in updateBuyerRating : pBuyer : " + pBuyer);

		boolean isLocalConnection = false;
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			if (lmDataAccessObject.getConnection() == null) {
				lConnection = ServiceUtil.getInstance().getConnection();
				isLocalConnection = true;
			} else
				lConnection = lmDataAccessObject.getConnection();

			this.updateBuyerRating(pBuyer, lConnection);
		} catch (Exception e) {
			throw new SystemException("100", e);
		} finally {
			try {
				if (isLocalConnection && lConnection != null) {
					lConnection.close();
					lConnection = null;
					lmDataAccessObject.setConnection(lConnection);
				}
			} catch (Exception e) {
				LOGGER.fatal("Exception in updateBuyerRating : ", e);
			}
		}
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving updateBuyerRating : ");
	}

	private void updateBuyerRating(Buyer pBuyer, Connection pConnection) throws Exception {
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		lmDataAccessObject.setConnection(pConnection);
		String lUpdateBuyerQuery = "update buyer set crac_70_status = ?, crac_70_count = ? where contract_number = ? and buyer_parent_id = ? limit 1";
		List<String> lInputParamList = new ArrayList<>();
		lInputParamList.add(pBuyer.getBuyerRating().getCrac70Status());
		lInputParamList.add(pBuyer.getBuyerRating().getCrac70Count());
		lInputParamList.add(pBuyer.getContract().getNumber());
		lInputParamList.add(pBuyer.getBuyerParentId());

		int lNoOfRows = lmDataAccessObject.executeUpdate(lUpdateBuyerQuery, lInputParamList);
		if (lNoOfRows == 0)
			throw new SystemException("", "");
	}

	public JSONObject getOrderMeta(String contractNumber) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getOrderMeta for contract nunber :: " + contractNumber);
		}
		JSONObject lResponse = new JSONObject();
		try {
			String lTransactionCutChargeLimit = ConfigReader.getProperty(LiteralConstants.TRANSACTION_CUT_CHARGE_LIMIT);
			String queryGetOrderStageStatus = "select wfStage, wfStatus, totalValue from `order` where contract_number = ? limit 1";
			List queryParams = new ArrayList<String>();
			queryParams.add(contractNumber);
			LMDataAccessObject dataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lResultList = dataAccessObject.fetchValues(queryGetOrderStageStatus,
					queryParams);
			if (lResultList != null) {
				HashMap<String, Object> lResult = lResultList.get(0);
				if (lResult != null) {
					String wfStage = lResult.get(LiteralConstants.WFSTAGE).toString();
					String wfStatus = lResult.get(LiteralConstants.WFSTATUS).toString();
					BigDecimal orderAmount = new BigDecimal(lResult.get(LiteralConstants.TOTAL_VALUE).toString());

					if (wfStage.equals(WorkflowConstants.GEMORDER_STAGE_ORDER_FULFILLMENTINPROGRESS)
							|| wfStage.equals(WorkflowConstants.GEMORDER_STAGE_ORDER_COMPLETED)
							|| wfStage.equals(WorkflowConstants.GEMORDER_STAGE_ORDER_PAID)) {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "This order is not eligible of amendment");
						lResponse.put("isEligibleForAmendment", "N");
						if (orderAmount.compareTo(new BigDecimal(lTransactionCutChargeLimit)) == 1) {
							lResponse.put(LiteralConstants.IS_TRANSACTION_CHARGES_PAID, "Y");
						} else {
							lResponse.put(LiteralConstants.IS_TRANSACTION_CHARGES_PAID, "NA");
						}
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "This order is eligible of amendment");
						lResponse.put("isEligibleForAmendment", "Y");
						if (orderAmount.compareTo(new BigDecimal(lTransactionCutChargeLimit)) == 1) {
							if (wfStatus.equalsIgnoreCase(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT)) {
								lResponse.put(LiteralConstants.IS_TRANSACTION_CHARGES_PAID, "N");
							}
							if (wfStatus.equalsIgnoreCase(WorkflowConstants.GEM_CHALLAN_STATUS_WAITING_FOR_PAYMENT_CONFIRMATION)) {
								lResponse.put(LiteralConstants.IS_TRANSACTION_CHARGES_PAID, "Y/WFPC");
							}
							if ( wfStatus.equalsIgnoreCase(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_CONFIRMATION)) {
								lResponse.put(LiteralConstants.IS_TRANSACTION_CHARGES_PAID, "Y");
							}
							if ( wfStatus.equalsIgnoreCase("OrderAccepted")) {
								lResponse.put(LiteralConstants.IS_TRANSACTION_CHARGES_PAID, "Y");
							}
						} else {
							lResponse.put(LiteralConstants.IS_TRANSACTION_CHARGES_PAID, "NA");
						}
					}
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid Order Id");
				LOGGER.fatal("Invalid Order id for checking 'isEligibleForAmendment' :: ", contractNumber);
			}
		} catch (Exception exception) {
			LOGGER.fatal("Exception while get data form database for contract number :: ", contractNumber);
		}
		return lResponse;
	}

	@Override
	public String getLeftTimeByDate(Date pCreateOnDate) {
		Date lComparableCreateOnDate = StringUtils.getDateFromString(StringUtils.getDateAsString(pCreateOnDate),
				DatePatternConstants.yyyyMMdd);
		Date lComparableCancelOrderDate = StringUtils.getDateFromString(ConfigReader.getProperty("cancelOrderDate"),
				DatePatternConstants.yyyyMMdd);
		String lOrderExpirePeriod = ConfigReader.getProperty("orderExpirePeriodAfterSpecificDate");
		if (lComparableCreateOnDate != null && lComparableCancelOrderDate != null) {
			if (lComparableCreateOnDate.before(lComparableCancelOrderDate)) {
				lOrderExpirePeriod = ConfigReader.getProperty("orderExpirePeriod");
			}
		}
		return String.valueOf(Integer.parseInt(lOrderExpirePeriod.split(" ")[0]) / 24);
	}

	private String getRemainingHoursByDate(Date pCreateOnDate) {
		String lRemainingHours = "-1";
		Date lCurrentDate = new Date();
		Date lFinalCancellationDate = DateUtility.addHoursToDate(pCreateOnDate,
				Integer.parseInt(this.getLeftTimeByDate(pCreateOnDate)) * 24);
		long lDiff = lFinalCancellationDate.getTime() - lCurrentDate.getTime();
		long lLeftHours = TimeUnit.HOURS.convert(lDiff, TimeUnit.MILLISECONDS);
		if (lLeftHours > 0) {
			if (lLeftHours == 1) {
				lRemainingHours = "Order will be auto accepted by the system in " + lLeftHours + " hour";
			} else {
				lRemainingHours = "Order will be auto accepted by the system in " + lLeftHours + " hours";
			}
		}
		return lRemainingHours;
	}

	@Override
	public BigDecimal getTotalInvoiceTypeQtyShipped(String parentShipmentNumber, String orderItemId, String invoiceType)
			throws SystemException {
		BigDecimal dispatchedQty = new BigDecimal(WorkflowConstants.GEM_ZERO);
		try {
			BigDecimal recivedQty = new BigDecimal(WorkflowConstants.GEM_ZERO);
			BigDecimal replacementQty = new BigDecimal(WorkflowConstants.GEM_ZERO);
			String lRemaningQtyToShipQuery = QueryHelper
					.getQueryByName("get_shipmentItem_by_parentshipmentNumberAndOrderItemId");
			List<String> lInputParams = new ArrayList<>();
			lInputParams.add(parentShipmentNumber);
			lInputParams.add(orderItemId);
			lInputParams.add(invoiceType);
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lRemaningQtyToShipQuery,
					lInputParams);
			if (StringUtils.isNotEmpty(lDataList)) {
				for (HashMap<String, Object> lResultRow : lDataList) {
					if (StringUtils.isNotBlank(lResultRow.get(LiteralConstants.DISPATCHED_QTY).toString())) {
						dispatchedQty = dispatchedQty.add(new BigDecimal(lResultRow.get(LiteralConstants.DISPATCHED_QTY).toString()));
					}
				}
			}
		} catch (Exception e) {
			throw new SystemException("100", e);
		}
		return dispatchedQty;
	}

	@Override
	public JSONObject getContractPreview(String pOrderNumber) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getContractPreview pOrderNumber : " + pOrderNumber);
		}
		JSONObject lResponse = new JSONObject();
		try {
			if (StringUtils.isNotBlank(pOrderNumber)) {
				JSONObject lRequestJson = new JSONObject(pOrderNumber);
				String lOrderNumber = AESUtility.doDecrypt(
						EncryptionUtility.doBase64Decode(lRequestJson.getString(WorkflowConstants.NUMBER)),
						ConfigReader.getProperty(LiteralConstants.CONTRACT_DOWNLOAD_SECRET_KEY));
				JSONObject lContractRequestJson = new JSONObject();
				lContractRequestJson.put("OrderId", lOrderNumber.split("-")[1]);
				String lContractResponseString = WebServiceUtil.getResponse(
						ConfigReader.getProperty("CONTRACT_API_URL") + "/rest/contract/order/htmldata",
						lContractRequestJson.toString(), WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON,
						WorkflowConstants.REQUEST_TYPE_POST);
				JSONObject lContractResponse = new JSONObject(lContractResponseString);
				if (JSONUtility.isSuccessResponse(lContractResponse)) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
					lResponse.put("contract_html", lContractResponse.getString(LiteralConstants.INVOICE_HTML));
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid Order Number");
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid Order Number");
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getContractPreview : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
			} catch (Exception ex) {
				LOGGER.fatal("Exception in getContractPreview :: ", ex);
			}
		}
		return lResponse;
	}

	private LinkedHashMap<String, OrderDeliverySlotDetails> getOrderDeliverySlots(String pOrderId,
			LocalDate pCurrentDate) throws SystemException {
		LinkedHashMap<String, OrderDeliverySlotDetails> lDeliverySlotMap = new LinkedHashMap<>();
		try {
			String lDelivreySlotQuery = QueryHelper.getQueryByName("get_delivery_slot");
			List<String> lInputParam = new ArrayList<String>();
			lInputParam.add("Y");
			lInputParam.add(pOrderId);
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lDelivreySlotQuery, lInputParam);
			if (StringUtils.isNotEmpty(lDataList)) {
				OrderDeliverySlotDetails lDeliverySlot;
				Date lMaxDeliveryDate = null;
				Date lMinDeliveryDate = null;
				for (HashMap<String, Object> lResultRow : lDataList) {
					lDeliverySlot = new OrderDeliverySlotDetails();
					lDeliverySlot.setId(lResultRow.get("id").toString());
					lDeliverySlot.setContractNumber(lResultRow.get(LiteralConstants.CONTRACT_NUMBER).toString());
					lDeliverySlot.setOrderItemId(lResultRow.get(WorkflowConstants.ORDER_ITEM_ID).toString());
					lDeliverySlot.setConsigneeArxId(lResultRow.get(LiteralConstants.CONSIGNEE_ARX_ID).toString());
					lDeliverySlot.setConsigneePostId(lResultRow.get(WorkflowConstants.CONSIGNEE_POST_ID).toString());
					lDeliverySlot.setSlotId(lResultRow.get(WorkflowConstants.SLOT_ID_1).toString());
					lDeliverySlot.setQuantity(new BigDecimal(lResultRow.get(WorkflowConstants.QUANTITY).toString()));
					lDeliverySlot.setPendingQty(new BigDecimal(lResultRow.get(WorkflowConstants.QUANTITY).toString()));
					lMinDeliveryDate = Timestamp.valueOf(lResultRow.get(LiteralConstants.MIN_DELIVERY_DATE).toString());
					lDeliverySlot.setMinDeliveryDate(lMinDeliveryDate);
					lMaxDeliveryDate = Timestamp.valueOf(lResultRow.get(LiteralConstants.MAX_DELIVERY_DATE).toString());
					lDeliverySlot.setMaxDeliveryDate(lMaxDeliveryDate);
					if ((!(pCurrentDate
							.isAfter(lMaxDeliveryDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()))
							|| (pCurrentDate.isEqual(
									lMaxDeliveryDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate())))
							&& (!(pCurrentDate.isBefore(
									lMinDeliveryDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()))
									|| (pCurrentDate.isEqual(lMinDeliveryDate.toInstant().atZone(ZoneId.systemDefault())
											.toLocalDate())))) {
						lDeliverySlot.setDisplaySlot(true);
					} else {
						lDeliverySlot.setDisplaySlot(false);
					}
					lDeliverySlot.setIsActive(lResultRow.get(LiteralConstants.IS_ACTIVE).toString());
					lDeliverySlotMap.put(lResultRow.get("id").toString(), lDeliverySlot);
				}
			}
		} catch (Exception e) {
			throw new SystemException("Error at fetching delivery slot", e);
		}
		return lDeliverySlotMap;
	}

	private HashMap<String, OrderAmendmentDetails> getOrderAmendmentDetails(String pOrderId) throws SystemException {
		HashMap<String, OrderAmendmentDetails> lOrderAmendmentDetailsMap = new HashMap<String, OrderAmendmentDetails>();
		try {
			String lDelivreySlotQuery = QueryHelper.getQueryByName("get_order_amendment_details_by_ordernumber");
			List<String> lInputParam = new ArrayList<String>();
			lInputParam.add(pOrderId);
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lDelivreySlotQuery, lInputParam);
			if (StringUtils.isNotEmpty(lDataList)) {
				for (HashMap<String, Object> lResultSet : lDataList) {
					String lOrderAmendmentDetailsId = lResultSet.get("id").toString();
					if (StringUtils.isNotBlank(lOrderAmendmentDetailsId)) {
						OrderAmendmentDetails lOrderAmendmentDetails = new OrderAmendmentDetails();
							lOrderAmendmentDetails.setId(lOrderAmendmentDetailsId);
							lOrderAmendmentDetails.setContractNumber(lResultSet.get(LiteralConstants.CONTRACT_NUMBER).toString());
							if(lResultSet.get(LiteralConstants.MKP_REFERENCE_ID) != null)
							lOrderAmendmentDetails.setMkpReferenceId(lResultSet.get(LiteralConstants.MKP_REFERENCE_ID).toString());
							if ("-1".equalsIgnoreCase(lOrderAmendmentDetails.getMkpReferenceId())
									&& "1".equalsIgnoreCase(lResultSet.get(LiteralConstants.SELLER_ACCEPTED).toString())
									&& (lResultSet.get(LiteralConstants.IS_AMENDMENT_ACCEPTED_BY_BUYER) == null
											|| lResultSet.get(LiteralConstants.IS_AMENDMENT_ACCEPTED_BY_BUYER).toString().equalsIgnoreCase(""))) {
								lOrderAmendmentDetails.setAmendmentStatus("Waiting for buyer approval");
							} else {
								if (lResultSet.get(LiteralConstants.IS_AMENDMENT_ACCEPTED_BY_BUYER) != null
										&& lResultSet.get(LiteralConstants.IS_AMENDMENT_ACCEPTED_BY_BUYER).toString().equalsIgnoreCase("0")) {
									lOrderAmendmentDetails.setAmendmentAcceptedByBuyer(false);
									lOrderAmendmentDetails.setAmendmentStatus(WorkflowConstants.SERVICE_STATUS_REJECTED);
								} else if (lResultSet.get(LiteralConstants.IS_AMENDMENT_ACCEPTED_BY_BUYER) != null
										&& lResultSet.get(LiteralConstants.IS_AMENDMENT_ACCEPTED_BY_BUYER).toString().equalsIgnoreCase("1")) {
									lOrderAmendmentDetails.setAmendmentAcceptedByBuyer(true);
									lOrderAmendmentDetails.setAmendmentStatus("Accepted");
								}
								if(lResultSet.get("reject_reason") !=null)
								lOrderAmendmentDetails.setRejectedReason(lResultSet.get("reject_reason").toString());
							}
							if(lResultSet.get(LiteralConstants.AMENDMENT_NUMBER) !=null)
							lOrderAmendmentDetails.setAmendmentNumber(lResultSet.get(LiteralConstants.AMENDMENT_NUMBER).toString());
							if(lResultSet.get("amendment_initiated_date") != null)
							lOrderAmendmentDetails.setAmendmentInitiatedDate(StringUtils.getDateFromString((lResultSet.get("amendment_initiated_date").toString()),LiteralConstants.DATETIME_FORMAT));
							if(lResultSet.get(LiteralConstants.AMENDMENT_INITIATED_BY) !=null)
							lOrderAmendmentDetails.setAmendmentInitiatedBy(lResultSet.get(LiteralConstants.AMENDMENT_INITIATED_BY).toString());
							if(lResultSet.get(LiteralConstants.AMENDMENT_TYPE) !=null)
							lOrderAmendmentDetails.setAmendmentType(lResultSet.get(LiteralConstants.AMENDMENT_TYPE).toString());
							if(lResultSet.get("amendment_letter_url") !=null)
							lOrderAmendmentDetails.setAmendmentLetterUrl(lResultSet.get("amendment_letter_url").toString());
							if(lResultSet.get(LiteralConstants.SELLER_ACCEPTED) !=null)
							lOrderAmendmentDetails.setSellerAccepted(lResultSet.get(LiteralConstants.SELLER_ACCEPTED).toString());
							//GEMFMT-1901 start
							if(lResultSet.get(LiteralConstants.ADDITIONAL_DETAILS) !=null ) {
								JSONObject lAditionalDetailsJSON = new JSONObject(lResultSet.get(LiteralConstants.ADDITIONAL_DETAILS).toString());
								if(!lAditionalDetailsJSON.optString(LiteralConstants.AMOUNT).equals("") && !lAditionalDetailsJSON.isNull(LiteralConstants.AMOUNT)) 
									lOrderAmendmentDetails.setAmendmentAmount(lAditionalDetailsJSON.getDouble(LiteralConstants.AMOUNT));
								if(!lAditionalDetailsJSON.optString(LiteralConstants.AMENDMENT_REQUEST_DATE).equals("") && !lAditionalDetailsJSON.isNull(LiteralConstants.AMENDMENT_REQUEST_DATE)) 
									lOrderAmendmentDetails.setAmendmentRequestDate(lAditionalDetailsJSON.optString(LiteralConstants.AMENDMENT_REQUEST_DATE));
								if(!lAditionalDetailsJSON.optString(LiteralConstants.NEW_START_DATE).equals("") && !lAditionalDetailsJSON.isNull(LiteralConstants.NEW_START_DATE)) 
									lOrderAmendmentDetails.setNewStartDate(lAditionalDetailsJSON.optString(LiteralConstants.NEW_START_DATE));
								if(!lAditionalDetailsJSON.optString(LiteralConstants.NEW_END_DATE).equals("") && !lAditionalDetailsJSON.isNull(LiteralConstants.NEW_END_DATE)) 
									lOrderAmendmentDetails.setNewEndDate(lAditionalDetailsJSON.optString(LiteralConstants.NEW_END_DATE));
								
									lOrderAmendmentDetails.setQuantity(lAditionalDetailsJSON.getDouble(WorkflowConstants.QUANTITY));
							}
							//GEMFMT-1901 ends
							lOrderAmendmentDetailsMap.put(lOrderAmendmentDetailsId, lOrderAmendmentDetails);
						} 
						
					}
				}
			
		} catch (Exception e) {
			throw new SystemException("Error at fetching amendment details", e);
		}
		return lOrderAmendmentDetailsMap;
	}

	private boolean isAmendment(String pOrderId) throws SystemException {
		Boolean isAmendment = true;
		try {
			String lDelivreySlotQuery = QueryHelper.getQueryByName("get_order_amendment_details_by_ordernumber");
			List<String> lInputParam = new ArrayList<String>();
			lInputParam.add(pOrderId);
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lDelivreySlotQuery, lInputParam);
			if (StringUtils.isNotEmpty(lDataList)) {
				for (HashMap<String, Object> lResultSet : lDataList) {
					String lOrderAmendmentDetailsId = lResultSet.get("id").toString();
					if (StringUtils.isNotBlank(lOrderAmendmentDetailsId)) {
						OrderAmendmentDetails lOrderAmendmentDetails = new OrderAmendmentDetails();
						if(lResultSet.get(LiteralConstants.MKP_REFERENCE_ID) != null)
						lOrderAmendmentDetails.setMkpReferenceId(lResultSet.get(LiteralConstants.MKP_REFERENCE_ID).toString());
							if ("-1".equalsIgnoreCase(lOrderAmendmentDetails.getMkpReferenceId())
									&& "1".equalsIgnoreCase(lResultSet.get(LiteralConstants.SELLER_ACCEPTED).toString())
									&& (lResultSet.get(LiteralConstants.IS_AMENDMENT_ACCEPTED_BY_BUYER) == null
											|| lResultSet.get(LiteralConstants.IS_AMENDMENT_ACCEPTED_BY_BUYER).toString().equalsIgnoreCase(""))) {
								isAmendment = false;
							} 						
						}
					}
			
				}
			} catch (Exception e) {
			throw new SystemException("Error at fetching amendment details", e);
		}
		return isAmendment;
	}
	
	//spliting new API
	@SuppressWarnings("unchecked")
	public JSONObject updateAndRouteOrder(Order pOrder) throws SystemException,JSONException {
		Thread.currentThread().setName("ContractNumber" + pOrder.getContract().getNumber());
		LoggerUtility.printDebugLog(LOGGER, "Entering in UpdateAndRouteOrder : pOrder : %s", pOrder);
		long start = System.currentTimeMillis();
		LOGGER.fatal("UpdateAndRouteOrder started for order " + pOrder.getContract().getNumber());
		JSONObject response = new JSONObject();
		TransactionManager lTransactionManager = new TransactionManager();
		lTransactionManager.begin();
		Connection lConnection = null;
		SystemException systemException = null;
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		try {
			ServiceUtil lServiceUtil = ServiceUtil.getInstance();
			lConnection = lServiceUtil.getConnection();
			lMDataAccessObject.setConnection(lConnection);
			Date lAmcStartDate = StringUtils.getDateFromString(ConfigReader.getProperty("AMC_START_DATE"));// "2020-04-01T00:00:00"
			Seller lSeller = pOrder.getSeller();
			Buyer lBuyer = pOrder.getBuyer();
			this.setAmcTcFlags(pOrder, lSeller.getPanNumber(), lSeller.getIsCpse(), lBuyer.getIsCpse(), lAmcStartDate,
					lSeller.getIsExemptedFromTransactionCharges());
			updateAndRoute(pOrder);
			response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			response.put(WorkflowConstants.RESPONSE_MESSAGE, "Order modified successfully");
			response.put(LiteralConstants.ORDER_NO_1, pOrder.getNumber());

			lTransactionManager.commit();

			LoggerUtility.printDebugLog(LOGGER, "In UpdateAndRouteOrder : lTransactionManager.commit() ");
			IRevenueService lIRevenueService =  new RevenueServiceImpl();
			String lLeftTime = this.getLeftTimeByDate(pOrder.getCreateOn());
			//GEMFMT-1708 start
			if(pOrder.getOffering_type() != null && pOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES)
                    && lIRevenueService.isCabOrderAutoAcceptedTc(pOrder)) {
				MailNotificationUtility.sendCabOrderPlacedMail(pOrder);
			}
			
			BigDecimal lAmcLimit = new BigDecimal(ConfigReader.getProperty(LiteralConstants.AMC_LIMIT));
			BigDecimal lTcLimitForFy = new BigDecimal(ConfigReader.getProperty(LiteralConstants.FY_TRANSACTION_CUT_CHARGE_LIMIT));
			BigDecimal lAmcAndTcTotalLimit = lAmcLimit.add(lTcLimitForFy).setScale(2, BigDecimal.ROUND_HALF_EVEN);
			String lFinancialYear = DateUtility.getFinancialYearWithoutDate();
			if(pOrder.getSeller().getPanNumber() != null || !pOrder.getSeller().getPanNumber().isEmpty()) {
			boolean isSellerPaidAmc = lIRevenueService.isSellerPaidAmc(pOrder.getSeller().getPanNumber(), lFinancialYear);
			BigDecimal lTotalInCurrentFy = new BigDecimal(lIRevenueService
					.getOrderTotalForCurrentFinancialYear(pOrder.getSeller().getPanNumber(), lFinancialYear))
							.add(pOrder.getTotal().getValue());
			if (!isSellerPaidAmc
					&& ((lTotalInCurrentFy.compareTo(lAmcLimit) == 1 || lTotalInCurrentFy.compareTo(lAmcLimit) == 0)
							|| (lTotalInCurrentFy.compareTo(lAmcAndTcTotalLimit) == 1
									|| lTotalInCurrentFy.compareTo(lAmcAndTcTotalLimit) == 0))
					&& pOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES)
					&& lIRevenueService.isCabOrderAutoAcceptedTc(pOrder)) {
				MailNotificationUtility.notifySellerForUberAMCLimit(pOrder);
			}
			}
			//GEMFMT-1708 ends
			if ((pOrder.getBuying_mode().equalsIgnoreCase(WorkflowConstants.DIRECT_PURCHASE)) && (pOrder.getWfStatus()
					.equalsIgnoreCase(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_CONFIRMATION)))
			MailNotificationUtility.notifySellerForOrderPlaced(pOrder.getContract().getNumber(),
					WorkflowConstants.ORDER_PLACED_EVENT_ID, lLeftTime, "OrderPlacedNotification");
			
			if ((pOrder.getBuying_mode().equals("RA") || pOrder.getBuying_mode().equals("Tender")
					|| pOrder.getBuying_mode().equals("DA")) && pOrder.getIsBidEpbgEnable().equals(WorkflowConstants.GEM_YES)) {
				MailNotificationUtility.bidEpbgEnableMailToSeller(pOrder);
			}
			if (pOrder.getAmendment() != null && pOrder.getAmendment().getAmended_purchase_number() != null
					&& !pOrder.getAmendment().getAmended_purchase_number().equals("-1")) {
				if (pOrder.getAmendment().getAmendment_type()
						.equalsIgnoreCase(WorkflowConstants.AMENDMENT_TYPE_DELIVERY_DATE_EXTENSION)) {
					MailNotificationUtility.orderAmendmentNotification(pOrder.getContract().getNumber(),
							pOrder.getAmendment().getAmended_purchase_number());
				} else if (pOrder.getAmendment().getAmendment_type()
						.equalsIgnoreCase(WorkflowConstants.AMENDMENT_TYPE_QUANTITY_INCREASE)) {
					MailNotificationUtility.quantityIncresingAmendmentNotification(pOrder);
				} else if (pOrder.getAmendment().getAmendment_type()
						.equalsIgnoreCase(WorkflowConstants.AMENDMENT_TYPE_SERVICE_QUANTITY_INCREASE)) {
					MailNotificationUtility.notifySellerForServiceQuantityIncreases(pOrder.getContract().getNumber());
				}
			}
		} catch (Exception e) {
			response.put(LiteralConstants.ORDER_NO_1, pOrder.getContract().getNumber());
			response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			response.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("Exception in UpdateAndRouteOrder :: ", e);
		} finally {
			try {
				lTransactionManager.rollback();
			} catch (Exception e) {
				LOGGER.fatal("Failed to rollback transaction in UpdateAndRouteOrder", e);
			}
			try {
				if (lConnection != null) {
					lConnection.close();
					lConnection = null;
					lMDataAccessObject.setConnection(null);
				}
			} catch (Exception e) {
				LOGGER.fatal("Exception in UpdateAndRouteOrder :: ", e);
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving UpdateAndRouteOrder :: response :: " + response);
		}
		return response;
	}
}