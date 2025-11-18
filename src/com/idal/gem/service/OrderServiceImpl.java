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
import java.time.LocalDateTime;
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
import com.idal.gem.entities.GSTDetails;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.OrderAmendmentDetails;
import com.idal.gem.entities.OrderDeliverySlotDetails;
import com.idal.gem.entities.OrderItem;
import com.idal.gem.entities.OtherDetails;
import com.idal.gem.entities.PaymentPlan;
import com.idal.gem.entities.Percent;
import com.idal.gem.entities.ProRata;
import com.idal.gem.entities.Seller;
import com.idal.gem.entities.SellerAmcDetails;
import com.idal.gem.entities.SellerTdsDetails;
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
				response.put("orderNo", pOrder.getContract().getNumber());
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				response.put("errors", SystemException.getListException(systemException));
				return response;
			}
			
			//558 change
			JSONObject json = new JSONObject(pJsonOrder);
			String isLumpsum="false";
			if(json.has("amendment")) {
				JSONObject newObj=json.getJSONObject("amendment");
				if(newObj.has("scope_of_work_document_for_lumpsum_amendment"))
				isLumpsum="true";
				
			}
 			pOrder.setScope_of_work_document_for_lumpsum_amendment(isLumpsum);
			//558 change
			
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
			lRequestJson.put("userId", pOrder.getBuyer().getArxUserId());
			JSONObject lResponseJson = iUtlityWS.getBuyerRatingData(lRequestJson.toString());
			BuyerRating lBuyerRating = new BuyerRating();
			if (JSONUtility.isSuccessResponse(lResponseJson)) {
				pOrder.setBuyerFlag(lResponseJson.getJSONObject("data").getString("color_number"));
				lBuyerRating.setCrac70Status(pOrder.getBuyerFlag());
				// pOrder.getBuyer().getBuyerRating().setCrac70Status(pOrder.getBuyerFlag());
			}
			pOrder.getBuyer().setBuyerRating(lBuyerRating);

			JsonObject jsonSellerContractAddress = lSeller.getBilling_address().getAsJsonObject();
			if (jsonSellerContractAddress.has("address") && !jsonSellerContractAddress.get("address").isJsonNull())
				lSeller.setAddress(jsonSellerContractAddress.get("address").getAsString());
			if (jsonSellerContractAddress.has("state") && !jsonSellerContractAddress.get("state").isJsonNull())
				lSeller.setState(jsonSellerContractAddress.get("state").getAsString());
			if (jsonSellerContractAddress.has("country") && !jsonSellerContractAddress.get("country").isJsonNull())
				lSeller.setCountry(jsonSellerContractAddress.get("country").getAsString());
			if (jsonSellerContractAddress.has("city") && !jsonSellerContractAddress.get("city").isJsonNull())
				lSeller.setCity(jsonSellerContractAddress.get("city").getAsString());
			if (jsonSellerContractAddress.has("zip") && !jsonSellerContractAddress.get("zip").isJsonNull())
				lSeller.setZip(jsonSellerContractAddress.get("zip").getAsString());
			if (jsonSellerContractAddress.has("email") && !jsonSellerContractAddress.get("email").isJsonNull())
				lSeller.setEmail(jsonSellerContractAddress.get("email").getAsString());
			if (jsonSellerContractAddress.has("mobile") && !jsonSellerContractAddress.get("mobile").isJsonNull())
				lSeller.setMobile(jsonSellerContractAddress.get("mobile").getAsString());
			if (jsonSellerContractAddress.has("gstin") && !jsonSellerContractAddress.get("gstin").isJsonNull())
				lSeller.setGSTIN(jsonSellerContractAddress.get("gstin").getAsString());
			String lEncodedPanNumber = AESUtility.doEncrypt(
									EncryptionUtility.doBase64Encode(lSeller.getPanNumber()),
								ConfigReader.getProperty("FMT_SECRET_KEY"));
			if (lEncodedPanNumber == null) {
				throw new SystemException("Error while encrypting pan number");
			}
			if (lEncodedPanNumber.length() > 50) {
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
				lOrderParamList.add("INR");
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
				lOrderParamList.add("INR");
			}
			lOrderParamList.add(StringUtils.getDateAsString(pOrder.getMinDeliveryDate()));
			lOrderParamList.add(StringUtils.getDateAsString(pOrder.getDeliveryDate()));
			lOrderParamList.add("");
			lOrderParamList.add(WorkflowConstants.GEM_ZERO);
			lOrderParamList.add("INR");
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
			lOrderParamList.add("OrderPlaced");
			lOrderParamList.add("OrderPlaced");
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
					if (lTenderDetails != null && !JSONUtility.isValueBlank(lTenderDetails, "epbg_details")
							&& !lTenderDetails.getString("epbg_details").equals("null")) {
						JSONObject epbgDetails = lTenderDetails.getJSONObject("epbg_details");
					if (epbgDetails != null && epbgDetails.has("epbg_required")) {
						String isEpBgReqired = epbgDetails.getString("epbg_required");
						if (isEpBgReqired.equals("1")) {
							if (pOrder.getIsBidEpbgEnable() != null && ((pOrder.getIsBidEpbgEnable()
									.equals(WorkflowConstants.BID_EPBG_PARTIAL_VERIFIED_STATUS))
									|| pOrder.getIsBidEpbgEnable()
											.equals(WorkflowConstants.BID_EPBG_VERIFIED_STATUS))) {
								lOrderParamList.add(pOrder.getIsBidEpbgEnable());// is bid epbg required
								lOrderParamList.add("Yes");
							} else {
								pOrder.setIsBidEpbgEnable("Yes");
								lOrderParamList.add("Yes");// is bid epbg required
								lOrderParamList.add("No");
							}
						} else {
							pOrder.setIsBidEpbgEnable("No");
							lOrderParamList.add("No");
							lOrderParamList.add("No");
						}
					} else {
						pOrder.setIsBidEpbgEnable("No");
						lOrderParamList.add("No");
						lOrderParamList.add("No");
					}
				} else {
					pOrder.setIsBidEpbgEnable("No");
					lOrderParamList.add("No");
					lOrderParamList.add("No");
				}
			} else {
				pOrder.setIsBidEpbgEnable("No");
				lOrderParamList.add("No");
				lOrderParamList.add("No");
			}
			} else {
				pOrder.setIsBidEpbgEnable("No");
				lOrderParamList.add("No");
				lOrderParamList.add("No");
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
					
					if(lTenderDetailsJson.has("tender_type")) {
						pOrder.setTendertype(lTenderDetailsJson.get("tender_type").getAsString());

					}
					
					if (lTenderDetailsJson.has("tech_open_date")
							&& !lTenderDetailsJson.get("tech_open_date").isJsonNull()) {
						Date lStartDate = StringUtils
								.getDateFromString(lTenderDetailsJson.get("tech_open_date").getAsString()); //Change start_date key to tech_open_date against jira no :GEMFMT-2066 
						if (lStartDate.before(lAmcStartDate)) {
							pOrder.setIsEligibleForPayment("Y");
						}
					} else if (lTenderDetailsJson.has("start_date")
							&& !lTenderDetailsJson.get("start_date").isJsonNull()) {
						Date lStartDate = StringUtils
								.getDateFromString(lTenderDetailsJson.get("start_date").getAsString());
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
			// aditional Details related to spliting
			JSONObject lAdditionalDetails = new JSONObject();
			lAdditionalDetails.put("isTransactionChargesRequired", pOrder.getIsTransactionChargesRequired());
			lAdditionalDetails.put("isTcOrAmcPaymentRequired", pOrder.getIsTcOrAmcPaymentRequired());
			lAdditionalDetails.put("isEligibleForPayment", pOrder.getIsEligibleForPayment());
			lAdditionalDetails.put("isBuyerFlag", pOrder.getBuyerFlag());
			/*
			 * START changes for GEMFMT-2259 - buyer/ consignee details under bill to
			 * section of the invoice
			 */
			if(null != pOrder.getOtherDetails() && StringUtils.isNotBlank(pOrder.getOtherDetails().getGstInvoiceOwner())) {
				lAdditionalDetails.put("gstInvoiceOwner", pOrder.getOtherDetails().getGstInvoiceOwner());
			}
			/*
			 * END changes for GEMFMT-2259 - buyer/ consignee details under bill to section
			 * of the invoice
			 */
			String lDeliveryInstructions = LiteralConstants.NA;
			if(StringUtils.isNotBlank(pOrder.getDeliveryInstructions())) {
				lDeliveryInstructions = pOrder.getDeliveryInstructions();
			}
			lAdditionalDetails.put("delivery_instructions",lDeliveryInstructions);
			lOrderParamList.add(lAdditionalDetails.toString());
			// aditional Details related to spliting

			//start changes GeMPRODSUP-831 GST capture
			lOrderParamList.add("False");
			//end changes GeMPRODSUP-831 GST capture
			
			//Start sahay changes 
			lOrderParamList.add(pOrder.getPayment_authority_details().toString());
			//End sahay changes 
			
			//558 change
			lOrderParamList.add(pOrder.getScope_of_work_document_for_lumpsum_amendment());
			//558 change
			// start changes 3748
			if (pOrder.getTender_details() != null && !pOrder.getTender_details().isJsonNull()) {
				JSONObject lTenderDetails = new JSONObject(pOrder.getTender_details().toString());
				if (!JSONUtility.isValueBlank(lTenderDetails, "tender_type")) {
					String tendertype = lTenderDetails.getString("tender_type");
					lOrderParamList.add(tendertype);
				}else {
					lOrderParamList.add(null);
				}
				
			}
			else {
				lOrderParamList.add(null);
			}
			// end changes 3748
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
				itemRowDataAsArgument.add("INR");// 5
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
					itemRowDataAsArgument.add("INR"); // item.getWebSellingPrice().getCurrency()//13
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
					itemRowDataAsArgument.add("INR");// 19
				}

				itemRowDataAsArgument.add(item.isBuyable());// 20

				if (item.getTaxCharge() != null) {
					itemRowDataAsArgument.add(item.getTaxCharge().getValue());// 21
					itemRowDataAsArgument.add(item.getTaxCharge().getCurrency());// 22
				} else {
					itemRowDataAsArgument.add(0.00);// 21
					itemRowDataAsArgument.add("INR");// 22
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
					itemRowDataAsArgument.add("INR");// 38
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
					if (tpapi_json != null && tpapi_json.has("result")) {
						JSONObject result = tpapi_json.getJSONObject("result");
						boolean isFulfilmentRequired = false;
						if (result.has("specifications")) {
							JSONObject specifications = result.getJSONObject("specifications");
							if (specifications.has("is_fulfilment_required")) {
								itemRowDataAsArgument
										.add(String.valueOf(specifications.get("is_fulfilment_required")) != null
												? String.valueOf(specifications.get("is_fulfilment_required"))
												: "false");// 58
								if (specifications.get("is_fulfilment_required") != null
										&& StringUtils.isNotBlank(specifications.getString("is_fulfilment_required")))
									isFulfilmentRequired = specifications.getBoolean("is_fulfilment_required");
							} else {
								itemRowDataAsArgument.add("false");// 58
							}
							if (specifications.has("quantity_params")) {
								lLogParams.put("quantity_params", specifications.getJSONObject("quantity_params"));
								if (specifications.has("log_sheet_params")) {
									lLogParams.put("log_sheet_params",
											specifications.getJSONObject("log_sheet_params"));
								}
							} /*
								 * else { throw new SystemException("100", "quantity_params are not defined.");
								 * }
								 */
							if (specifications.has("log_sheet_config")) {
								JSONObject log_sheet_config = specifications.getJSONObject("log_sheet_config");
								if (log_sheet_config.has("log_level")) {
									log_level = log_sheet_config.getString("log_level");
									lOrderItemWiseLogLevelMap.put(pOrder.getOrderItems().get(i).getItemId(), log_level);
								}
								if (StringUtils.isNotBlank(log_level) && log_level.equalsIgnoreCase("consumable_unit")
										&& log_sheet_config.has("consumable_unit_fields")) {
									lConsumableUnitFields = log_sheet_config.getJSONArray("consumable_unit_fields");
									TpForItems.put(pOrder.getOrderItems().get(i).getItemId(),
											lConsumableUnitFields.toString());
								}

								if (isFulfilmentRequired && log_sheet_config.has("logging_frequency")
										&& log_sheet_config.has("aggregation_frequency")) {
									JSONObject aggregation_frequency = log_sheet_config
											.getJSONObject("aggregation_frequency");
									aggregation_frequency_value = aggregation_frequency.getInt("value");
									aggregation_frequency_unit = aggregation_frequency.getString("unit");
									JSONObject logging_frequency = log_sheet_config.getJSONObject("logging_frequency");
									logging_frequency_value = logging_frequency.getInt("value");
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
					itemRowDataAsArgument.add("false");// 58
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
				lAdditionalDetailsJson.put("sku_id", item.getSkuId() != null ? item.getSkuId() : "-1");
				lAdditionalDetailsJson.put("uom", item.getUom() != null ? item.getUom() : "");
				lAdditionalDetailsJson.put("is_ict_variant", item.isIctVariant());
				lAdditionalDetailsJson.put("project_lumpsum_based", item.isProjectLumpsumBased());


				if (item.getTenderGstData() != null && item.getTenderGstData().getPercent().getCessRate() != null
						&& item.getTenderGstData().getPercent().getTaxRate() != null
						&& item.getTenderGstData().getPercent().getCessInQuantum() != null) {
					lAdditionalDetailsJson.put("tax_rate", item.getTenderGstData().getPercent().getTaxRate());
					lAdditionalDetailsJson.put("cess_rate", item.getTenderGstData().getPercent().getCessRate());
					lAdditionalDetailsJson.put("cess_in_quantum", item.getTenderGstData().getPercent().getCessInQuantum());
				}

				if (StringUtils.isNotEmpty(item.getPaymentPlans())) {
					JSONArray lUpdatedPaymentPlanJsonArray = new JSONArray();
					for (PaymentPlan paymentPlan : item.getPaymentPlans()) {
						JSONObject lFilterJson = new JSONObject();
						lFilterJson.put("stage", paymentPlan.getStage());
						lFilterJson.put("mode", paymentPlan.getMode());
						lFilterJson.put("percentage", paymentPlan.getPercentage());
						lUpdatedPaymentPlanJsonArray.put(lFilterJson);
					}
					lAdditionalDetailsJson.put("payment_plan", lUpdatedPaymentPlanJsonArray);
				}
				if (item.getTotalBaseCost() != null) {
					JSONObject lTotalBaseCost = new JSONObject();
					lTotalBaseCost.put("currency", "INR");
					lTotalBaseCost.put("value", item.getTotalBaseCost());
					lAdditionalDetailsJson.put("total_base_cost", lTotalBaseCost);
				}
				if (item.getAddonPrice() != null)
					lAdditionalDetailsJson.put("addon_price", new JSONObject(item.getAddonPrice().toString()));
				if (item.getPvcEnable() != null && !item.getPvcEnable().isJsonNull())
					lAdditionalDetailsJson.put("pvc_enable", new JSONObject(item.getPvcEnable().toString()));
				//uber changes
				lAdditionalDetailsJson.put("is_spot_hiring_item", item.isSpotHiringItem());
				itemRowDataAsArgument.add(lAdditionalDetailsJson.toString());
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
			if (lBuyer.getBuyerRating() != null && lBuyer.getBuyerRating().getCrac70Status() != null)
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
			
			//Start GEMMISC-940 

			if (lSeller.getRegistered_gstin() != null && lSeller.getRegistered_address() != null
					&& lSeller.getSelected_registered_address() != null) {
 
				sellerDataAsArgument.add(lSeller.getRegistered_gstin());
				sellerDataAsArgument.add(lSeller.getRegistered_address());
				sellerDataAsArgument.add(lSeller.getSelected_registered_address().toString());
			}
			
			else {
				sellerDataAsArgument.add(null);
				sellerDataAsArgument.add(null);
				sellerDataAsArgument.add(null);
			}
			//End GEMMISC-940

			int numberOfSellerInsert = lMDataAccessObject.executeUpdate(lStrInsertSeller, sellerDataAsArgument);

			if (numberOfSellerInsert == 0) {
				SystemException excSellertable = new SystemException("904", "");
				systemException.addException(excSellertable);
			}

			List<Consignee> consignees = pOrder.getConsignees();

			List<List> lstParamsConsignees = new ArrayList<List>();
			List<List> lstParamsShipmentItem = new ArrayList<List>();
//			int n = 0;// using for setting the slot in consumable unit data while shipment item iteration 
			for (int i = 0; i < consignees.size(); i++) {
				List lListParamConsignee = new ArrayList();
				Consignee lConsignee = consignees.get(i);
				lListParamConsignee.add(consignees.get(i).getArx_user_id());
				lListParamConsignee.add(consignees.get(i).getPost_id());
				lListParamConsignee.add(pOrder.getContract().getNumber());
				lListParamConsignee.add(consignees.get(i).getShipping_address().getName());
				lListParamConsignee.add(consignees.get(i).getShipping_address().getEmail());
				lListParamConsignee.add(consignees.get(i).getShipping_address().getNickName());
				lListParamConsignee.add(consignees.get(i).getShipping_address().getAddress());
				lListParamConsignee.add(consignees.get(i).getShipping_address().getArea());
				lListParamConsignee.add(consignees.get(i).getShipping_address().getCity());
				lListParamConsignee.add(consignees.get(i).getShipping_address().getState());
				lListParamConsignee.add(consignees.get(i).getShipping_address().getZip());
				lListParamConsignee.add(consignees.get(i).getShipping_address().getCountry());
				lListParamConsignee.add(consignees.get(i).getShipping_address().getLandmark());
				lListParamConsignee.add(consignees.get(i).getShipping_address().getLandline());
				lListParamConsignee.add(consignees.get(i).getShipping_address().getMobile());
				lListParamConsignee.add(consignees.get(i).getGstin());
				lstParamsConsignees.add(lListParamConsignee);

				List<Object> lListParamShipment = new ArrayList();
				lListParamShipment.add(consignees.get(i).getPost_id());
				lListParamShipment.add(consignees.get(i).getArx_user_id());
				lListParamShipment.add(pOrder.getContract().getNumber());
				lListParamShipment.add("-1");
				lListParamShipment.add("");// lShipment.getGemInvoiceNo()
				lListParamShipment.add("");// lShipment.getSellerInvoiceNo()
				lListParamShipment.add(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss")
						.format(Calendar.getInstance().getTime()).toString());// lShipment.getInvoiceDate()
				lListParamShipment.add("");// lShipment.getDispatchMode()
				lListParamShipment.add("");// lShipment.getTracking_code()
				lListParamShipment.add(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss")
						.format(Calendar.getInstance().getTime()).toString());// lShipment.getReceivedDateTime()

				lListParamShipment.add(0.00);
				lListParamShipment.add("INR");

				lListParamShipment.add("");
				lListParamShipment.add("ShipmentCreated");
				lListParamShipment.add("ShipmentCreated");
				lListParamShipment.add("ShipmentCreated");
				lListParamShipment.add("GEMShipment");
				lListParamShipment.add("Shipment Created");
				lListParamShipment.add("Shipment Created");

				int keyAsShipmentNumber = lMDataAccessObject.executeUpdateWithAutoGeneratedKeys(lStrInsertShipment,
						lListParamShipment);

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
					long lShipmentItemQuantity = itemInput.getQuantity();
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
						lTotalBaseCost.put("currency", "INR");
						lTotalBaseCost.put("value", itemInput.getTotalBaseCost());
						lAdditionalDetailsJson.put("total_base_cost", lTotalBaseCost);
					}
					if (itemInput.getAddonPrice() != null)
						lAdditionalDetailsJson.put("addon_price", new JSONObject(itemInput.getAddonPrice().toString()));
					
					//excessSettlement
					// GEMFMT-2836 Excess Settlement STARTS
					 
					if (itemInput.getExcessSettlementDetails() != null) {  
						JSONObject serviceParams = new JSONObject(itemInput.getService_params().toString());
						JSONObject excessSettlement = new JSONObject(itemInput.getExcessSettlementDetails().toString());
						Double lSetValue;
						lSetValue = ((excessSettlement.getDouble("excess_settlement_percentage")) / 100)
								* (serviceParams.getJSONObject("estimated_total").getDouble("value"));
						
						itemInput.getExcessSettlementDetails().getAsJsonObject().addProperty("excess_settlement_value", lSetValue);
						lAdditionalDetailsJson.put("excess_settlement_details", new JSONObject(itemInput.getExcessSettlementDetails().toString()));
					}
									
					// GEMFMT-2836 Excess Settlement Ends
					//excessSettlement
					
					//GEMMISC-3719 STARTS
					lAdditionalDetailsJson.put("pf_compliance_enabled", itemInput.getPfComplianceEnabled());
					//GEMMISC-3719 ENDS
					
					lShipmentItem.add(lAdditionalDetailsJson.toString());
					lListShipmentItem.add(lShipmentItem);

					if (StringUtils.isNotBlank(lOrderItemWiseLogLevelMap.get(itemInput.getItemId()))
							&& lOrderItemWiseLogLevelMap.get(itemInput.getItemId())
									.equalsIgnoreCase(WorkflowConstants.CONSUMABLE_UNIT)
							&& StringUtils.isNotBlank(lOrderItemWiseVersionLevelMap.get(itemInput.getItemId()))
							&& lOrderItemWiseVersionLevelMap.get(itemInput.getItemId())
									.equalsIgnoreCase(WorkflowConstants.VERSION_2_0)
							&& StringUtils.isNotBlank(ConfigReader.getProperty("LOGGING_ENABLED"))
							&& ConfigReader.getProperty("LOGGING_ENABLED").equalsIgnoreCase("YES")) {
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
							consumableUnitData.set_is_active("true");
							consumableUnitData.setIs_approved("true");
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
			response.put("orderNo", pOrder.getNumber());

			lTransactionManager.commit();

			LoggerUtility.printDebugLog(LOGGER, "In createOrder : lTransactionManager.commit() ");
		} catch (SQLException e) {
			response.put("orderNo", pOrder.getContract().getNumber());
			response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			response.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("SQLException in createOrder :: ", e);
		} catch (Exception e) {
			response.put("orderNo", pOrder.getContract().getNumber());
			response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			response.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			if (e instanceof SystemException) {
				SystemException lSystemException = (SystemException) e;
				if (lSystemException.getListException() != null) {
					response.put("errors", SystemException.getListException(lSystemException));
				} else {
					JSONArray lResponse = new JSONArray();
					JSONObject lErrorJsonObject = new JSONObject();
					lErrorJsonObject.put("errorCode", lSystemException.getErrorCode());
					lErrorJsonObject.put("message", lSystemException.getMessage());
					lResponse.put(lErrorJsonObject);
					response.put("errors", lResponse);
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
			Date pAmcStartDate, String pIsSellerExemptedForTc) throws SystemException, JSONException, SQLException {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering setAmcTcFlags:: contractNumber: %s :: pan_number:: %s ::isCpseSeller :: %s:: isCpseBuyer :: %s :: pIsSellerExemptedForTc:: %s",
				pOrder.getNumber(), pSellerPanNumber, pIsCpseSeller, pIsCpseBuyer, pIsSellerExemptedForTc);
		BigDecimal lAmcLimit = new BigDecimal(ConfigReader.getProperty("AMC_LIMIT"));
		BigDecimal lTcLimitForFy = new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2, BigDecimal.ROUND_HALF_EVEN);
		try {
			lTcLimitForFy = getTcCutoffLimit(pOrder);
		} catch (Exception e) {
			LOGGER.fatal("Exception in fetching cutOffLimit ", e);
		}
		
		
		
		String lFinancialYear = DateUtility.getFinancialYearWithoutDate();
		IRevenueService lIRevenueService = new RevenueServiceImpl();
		boolean isSellerPaidAmc = lIRevenueService.isSellerPaidAmc(pSellerPanNumber, lFinancialYear);
		Order lAmendedOrder = null;
		if (pOrder.getAmendment() != null && pOrder.getAmendment().getAmended_purchase_number() != null
				&& !pOrder.getAmendment().getAmended_purchase_number().equals("-1")) {
			lAmendedOrder = this.getOrder(pOrder.getAmendment().getAmended_purchase_number());
		}
		
		
		
		if ((pIsCpseBuyer.equalsIgnoreCase("1") && pIsCpseSeller.equalsIgnoreCase("1")) || (!pOrder.getTendertype().isEmpty() && pOrder.getTendertype().equalsIgnoreCase("Single"))) {
			//start changes GEMFMT-2838
			BigDecimal lTotalInCurrentFy = new BigDecimal(lIRevenueService.getOrderTotalForCurrentFinancialYear(pSellerPanNumber, lFinancialYear)).add(pOrder.getTotal().getValue());
			if((!isSellerPaidAmc) && (lTotalInCurrentFy.compareTo(lAmcLimit) > -1))
			{ 
				
				if (pOrder.getAdditionalDetails()!= null)
				{
				String queryToUpdateAMCFlags ="UPDATE `order` SET `is_slab_wise_tc_applicable` = ?,  additional_details = ? where contract_number = ?";
						List<String> queryParamsUpdatecpse = new ArrayList<>();
						queryParamsUpdatecpse.add("Y");
						JSONObject additional_details = new JSONObject(pOrder.getAdditionalDetails().toString());
						additional_details.put("isTcOrAmcPaymentRequired", "Y");
			           
						pOrder.setAdditionalDetails(additional_details.toString());
						queryParamsUpdatecpse.add(additional_details.toString());
						
						queryParamsUpdatecpse.add(pOrder.getNumber());
						LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
						int value=lmDataAccessObject.executeUpdate(queryToUpdateAMCFlags,queryParamsUpdatecpse);
						LoggerUtility.printDebugLog(LOGGER,"Query Data/result :%s",queryToUpdateAMCFlags,queryParamsUpdatecpse,value);
				        JSONObject lAdditionalDetails = new JSONObject();
				        if(value==1)
				        {
				        	LoggerUtility.printDebugLog(LOGGER, "Data successfully added ");
				        }
				}
				
				
				pOrder.setIsSlabWiseTcApplicable("Y");
				pOrder.setIsTcOrAmcPaymentRequired("Y");
			}
			//end changed GEMFMT-2838
		} else if (pIsSellerExemptedForTc.equalsIgnoreCase("No") && !lIRevenueService.isExemptedFromTc(pOrder)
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
			} 
			
			else {
				pOrder.setIsTcOrAmcPaymentRequired("N");
			}
			pOrder.setIsSlabWiseTcApplicable("Y");
		} else {
			BigDecimal lTransactionCutChargeLimit = new BigDecimal(
					ConfigReader.getProperty("transactionCutChargeLimit"));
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
		
		
		//start changes for GEMMISC-3828
		if(pOrder.getBuying_mode().equalsIgnoreCase("RC")) {
			
			if (pOrder.getTotal().getValue().compareTo(lTcLimitForFy) > 0) {
						pOrder.setIsTransactionChargesRequired("Y");
						pOrder.setIsTcOrAmcPaymentRequired("Y");
						pOrder.setIsSlabWiseTcApplicable("Y");
			}
		}
		//end changes for GEMMISC-3828
		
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
				lUpdatePram.add("INR");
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
				lUpdatePram.add("INR");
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
			lUpdatePram.add(StringUtils.getDateAsString(pOrder.getSellerPartialCancellationRequestDate()));
			lUpdatePram.add(pOrder.getNumber());

			int isUpdateOrder = dataAccessObject.executeUpdate(lQueryUpdateOrder, lUpdatePram);
			if (isUpdateOrder == 0) {
				throw new SystemException("909", "");
			}
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order saved successfully");
			lResponse.put("orderNo", pOrder.getNumber());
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
				String orderNo = inputObj.getString("number");
				if (!orderNo.equalsIgnoreCase("")) {
					Order obj = fetchOrderfromDB(orderNo);
					if (obj != null) {
						String orderStr = StringUtils.convertEntityToJson(obj, Order.class);
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put("data", orderStr);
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
		LoggerUtility.printDebugLog(LOGGER, "Entering in getOrders :: pOrderDetails :: %s", pOrderDetails);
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
        List < Order > lOrderList = null;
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
		        filterObj = inputObj.getJSONArray("filters");
		        for (int i = 0; i < filterObj.length(); i++) {
		            JSONObject jsonObj = filterObj.getJSONObject(i);
		             columnName = jsonObj.getString("columnname");
		             operator = jsonObj.getString("operator");
		             columnValue = jsonObj.getString("columnvalue");
		            if (columnName.equals("buyer_departmentName") && StringUtils.isNotBlank(columnValue)) {
		                lSearchOrderFlag = true;
		                lbuyerCountQuery.append("a INNER JOIN buyer b on a.contract_number = b.contract_number ");
		            }


		            if (columnName.equals("title") && StringUtils.isNotBlank(columnValue)) {
		                lSearchOrderFlag = true;
		                lbuyerCountQuery.append("a INNER JOIN orderitem b on a.contract_number = b.contract_number ");
		            }

		            if (columnName.equals("confirmed_at") && StringUtils.isNotBlank(columnValue)) {
		                orderByDesc = "ASC";
		            }

		        }

		        if (filterObj.length() > 0) {

		            orderQuery.append("where ");
		            lOrderCountQuery.append("where ");
		            lbuyerCountQuery.append("where ");
		        }
		        if (lSearchOrderFlag) {
		            for (int i = 0; i < filterObj.length(); i++) {
		                JSONObject jsonObj = filterObj.getJSONObject(i);
		                columnName = jsonObj.getString("columnname");
		                operator = jsonObj.getString("operator");
		                columnValue = jsonObj.getString("columnvalue");
		                if (columnName.equals("organization_id") && StringUtils.isNotBlank(columnValue))
		                    lOrganizationId = columnValue;
		                if (columnName.equals("offering_type") && StringUtils.isNotBlank(columnValue))
		                    columnName = "a.".concat(columnName);
		                String dataType = "String";
		                if (jsonObj.has("dataType") && dataType.equalsIgnoreCase("String")) {
		                    columnValue = "'" + columnValue + "'";
		                } else {
		                    columnValue = "'" + columnValue + "'";
		                }
		                String connector = "";
		                if (jsonObj.has("connector") && jsonObj.getString("connector") != null)
		                    connector = jsonObj.getString("connector");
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
		                 columnName = jsonObj.getString("columnname");
		                 operator = jsonObj.getString("operator");
		                 columnValue = jsonObj.getString("columnvalue");
		                if (columnName.equals("organization_id") && StringUtils.isNotBlank(columnValue))
		                    lOrganizationId = columnValue;
		                String dataType = "String";
		                if (jsonObj.has("dataType") && dataType.equalsIgnoreCase("String")) {
		                    columnValue = "'" + columnValue + "'";
		                } else {
		                    columnValue = "'" + columnValue + "'";
		                }
		                if (columnName.equals("buying_mode") && columnValue.equals("'%RA%'")) {
		                    operator = "IN";
		                    columnValue = "('RA','softbid')";
		                }
		                String connector = "";
		                if (jsonObj.has("connector") && jsonObj.getString("connector") != null)
		                    connector = jsonObj.getString("connector");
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
		        if (inputObj.has("start")) {
		            start = String.valueOf(inputObj.getInt("start"));
		        }
		        if (inputObj.has("noofRecords") && inputObj.getInt("noofRecords") > 0) {
		            noOfRec = String.valueOf(inputObj.getInt("noofRecords"));
		        }

		        if (inputObj.has("organization_id")) {
		            organizationId = inputObj.getString("organization_id");
		        }
		        if (inputObj.has("sellerId")) {
		            sellerId = inputObj.getString("sellerId");
		        }
		        if (LOGGER.isDebugEnabled())
		            LOGGER.debug("OrderCountQuery =" + lOrderCountQuery.toString());
		        if (lSearchOrderFlag) {
		            try {
		               // List < String > noOfContractRecord = orderServiceHelperImpl.getNoOfContractRecord(lbuyerCountQuery.toString());
		            	List < String > noOfContractRecord = orderServiceHelperImpl.getNoOfContractRecord(lbuyerCountQuery.toString());
		                totalNoOfRecords = noOfContractRecord.size();
		                if (totalNoOfRecords > 0) {
		                int noOfRecord = inputObj.getInt("start") + 10;
		                if (noOfRecord > totalNoOfRecords)
		                    noOfRecord = totalNoOfRecords;
		                subCont = noOfContractRecord.subList(inputObj.getInt("start"), noOfRecord); 
		                recordString = subCont.toString().replace("[", "(").replace("]", ")");
		                }
		            } catch (IndexOutOfBoundsException e) {
		                LOGGER.fatal("IndexOutOfBoundException in getOrder ::", e);
		            } catch (IllegalArgumentException e) {
		                LOGGER.fatal("Exception in getOrder ::", e);
		            } finally {
		                try {
		                    if (lmDataAccessObject.getConnection() != null) {
		                        lmDataAccessObject.getConnection().close();
		                        lmDataAccessObject.setConnection(null);
		                    }
		                } catch (Exception e) {
		                    LOGGER.fatal("JSONException in closing connnection ::", e);
		                }
		            }
		        } else {
		            try {
		                List < String > noOfContractRecord = orderServiceHelperImpl.getNoOfContractRecord(lOrderCountQuery.toString());
		                totalNoOfRecords = noOfContractRecord.size();
		                if (totalNoOfRecords > 0) {
		                int noOfRecord = inputObj.getInt("start") + 10;
		                if (noOfRecord > totalNoOfRecords)
		                    noOfRecord = totalNoOfRecords;
		                subCont = noOfContractRecord.subList(inputObj.getInt("start"), noOfRecord);
		                recordString = subCont.toString().replace("[", "(").replace("]", ")");
		                }
		            } catch (IndexOutOfBoundsException e) {
		                LOGGER.fatal("IndexOutOfBoundException in getOrder ::", e);
		            } catch (IllegalArgumentException e) {
		                LOGGER.fatal("Exception in getOrder ::", e);
		            } finally {
		                try {
		                    if (lmDataAccessObject.getConnection() != null) {
		                        lmDataAccessObject.getConnection().close();
		                        lmDataAccessObject.setConnection(null);
		                    }
		                } catch (Exception e) {
		                    LOGGER.fatal("JSONException in closing connnection ::", e);
		                }
		            }
		        }
		        orderQuery.append("contract_number IN ");
		        orderQuery.append(recordString);
		        if (totalNoOfRecords > 0) {
					StringBuilder lSortQuery = new StringBuilder(" ORDER BY confirmed_at ").append(orderByDesc);
					lOrderList = fetchOrdersfromDB(start, noOfRec, orderQuery.toString(), lSortQuery);
				}
				if (lOrderList != null) {
		            Type listType = new TypeToken < List < Order >> () {}.getType();
		            GsonBuilder gsonBuilder = new GsonBuilder();
		            gsonBuilder.registerTypeAdapter(Amount.class, amountSerializer);
		            Gson lgson = gsonBuilder.setDateFormat(WorkflowConstants.DATE_FORMAT).create();
		            String orderStr = lgson.toJson(lOrderList, listType);
		            JSONArray lJsonArray = new JSONArray(orderStr);
		            response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
		            response.put("totalNoOfRecords", totalNoOfRecords);
		            response.put("data", lJsonArray);
		            response.put("NoOfRecords", lJsonArray.length());
		            response.put("OrderExpireDuration", ConfigReader.getProperty("orderExpirePeriod"));
		            response.put("PaymentEnabled", ConfigReader.getProperty("PAYMENT_ENABLED"));
		            response.put("LoggingEnabled", ConfigReader.getProperty("LOGGING_ENABLED"));
		        } else {
		            response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
		            response.put(WorkflowConstants.RESPONSE_MESSAGE, "Order id not found");
		        }
		    } catch (JSONException jse) {
		        LOGGER.fatal("JSONException in getOrder ::", jse);
		        throw new SystemException("100", jse);
		    } catch (Exception jse) {
		        LOGGER.fatal("Exception in getOrder ::", jse);
		        throw new SystemException("100", jse);
		    } finally {
		        try {
		            if (lmDataAccessObject.getConnection() != null) {
		                lmDataAccessObject.getConnection().close();
		                lmDataAccessObject.setConnection(null);
		            }
		        } catch (Exception e) {
		            LOGGER.fatal("JSONException in closing connnection ::", e);
		        }
		    }
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving getOrders :: response :: ");
		return response;
	}

	@Override
	public JSONObject acceptOrder(Order pOrder) throws SystemException, JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in acceptOrder ::pOrder :: " + pOrder);
		}
		TransactionManager lTransactionManager = new TransactionManager();
		JSONObject lResponse = new JSONObject();
		try{
			lTransactionManager.begin();
			pOrder.setContract(new Contract());
			pOrder.getContract().setNumber(pOrder.getNumber());
			String lOrderNumber = pOrder.getContract().getNumber();
			
			Order lDBOrder = fetchOrderfromDB(lOrderNumber);
			if(LOGGER.isDebugEnabled())
				LOGGER.debug("Accepting Order" + lDBOrder);
			
			// End changes for GEMFMT-2861 tds logic removed

			if (StringUtils.isNotBlank(lDBOrder.getWfStatus())
					&& lDBOrder.getWfStatus().equals(WorkflowConstants.GEM_ORDER_STAGE_WAITING_FOR_EPBG_CONFIRMATION)) {
				lDBOrder.setWfAction(WorkflowConstants.GEMC_ORDER_ACTION_ACCEPT_ORDER_WITH_EPBG);
			} else {
				lDBOrder.setWfAction(WorkflowConstants.GEMC_ORDER_ACTION_ACCEPT_ORDER);
			}
			lDBOrder.setAcceptanceDate(pOrder.getAcceptanceDate());
			JSONObject lAdditionalDetails = null;
			if (StringUtils.isEmpty(lDBOrder.getAdditionalDetails())) {
				lAdditionalDetails = new JSONObject();
				lAdditionalDetails.put("is_esign_done", pOrder.getIsEsignDone());
			} else {
				lAdditionalDetails = new JSONObject(lDBOrder.getAdditionalDetails());
				lAdditionalDetails.put("is_esign_done", pOrder.getIsEsignDone());
			}
			lDBOrder.setAdditionalDetails(lAdditionalDetails.toString());
			if(pOrder.getReason() !=null)
				lDBOrder.setReason(pOrder.getReason());

			lResponse = updateAndRoute(lDBOrder);
			lTransactionManager.commit();
		}catch(Exception e){
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			if(!e.getMessage().equalsIgnoreCase("Tds document upload pending")) {
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error while accepting order.");
			}
		}finally{
			try{
				lTransactionManager.rollback();
			}catch(Exception e){
				LOGGER.fatal("Failed to rollback transaction",e);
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
		try{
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

		}catch(Exception e){
			lTransactionManager.rollback();
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error while rejecting order.");
		}finally{
			try{
				lTransactionManager.rollback();
			}catch(Exception e){
				LOGGER.fatal("Failed to rollback transaction in reject order",e);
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
			LOGGER.debug("Enter in order lDbOrder.isEinvoiceGenerated() :: lDbOrder.isEinvoiceGenerated() " + lDbOrder.isEinvoiceGenerated());
			
			if (lDbOrder != null) {
				/*
				 * if (!lDbOrder.getAmendment().getAmended_purchase_number().equals("-1")) {
				 * String amendedContractNumber =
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
				
				
				lTransactionManager.commit();
				if (lResponse.has(WorkflowConstants.RESPONSE_CODE) && lResponse
						.getString(WorkflowConstants.RESPONSE_CODE).equalsIgnoreCase(WorkflowConstants.SUCCESS)) {
					if (isSellerRaiseCancellation) {
						MailNotificationUtility.sellerCancelledOrderMailToSeller(lDbOrder);
						MailNotificationUtility.sellerCancelledOrderMailToBuyer(lDbOrder);
					} else if (StringUtils.isNotBlank(pOrder.getRejectionReason())
							&& pOrder.getRejectionReason().contains("Auto cancelled by system after ")) {
						MailNotificationUtility.sendCancelOrderMail(lDbOrder);
						MailNotificationUtility.sendCancelOrderMailToBuyer(lDbOrder);
					}
				}
			} else if (lDbOrder == null) {
				lResponse.put("orderNo", pOrder.getContract().getNumber());
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order Not Found");
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				return lResponse;
			}
		} catch (Exception e) {
			try {
				LOGGER.fatal("Error while processing order cancelled :: ", e);
				lResponse.put("orderNo", lDbOrder.getContract().getNumber());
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
		//Start changes for GEMMISC-3543 
		JSONObject lResponse = new JSONObject();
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
		//GEMPRODSUP-11897-GenerateAutoEinvoice-revenue-policy
		LocalDate lEInvoiceCutOffDate = StringUtils
				.getDateFromString(ConfigReader.getProperty("EINVOICE_CUT_OFF_DATE")).toInstant()
				.atZone(ZoneId.systemDefault()).toLocalDate();
		LocalDate lEInvoiceCutOfEndfDate = StringUtils.getDateFromString(ConfigReader.getProperty("EINVOICE_CUT_OFF_END_DATE"))
				.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
		// eND GEMPRODSUP-11897-GenerateAutoEinvoice-revenue-policy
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
				String orderNumber = lResultSet.getString("contract_number");
				if (lOrders.get(orderNumber) == null) {
					lOrder.setNumber(lResultSet.getString("contract_number"));
					lOrder.setContract(new Contract());
					lOrder.getContract().setNumber(lResultSet.getString("contract_number"));
					lOrder.getContract().setEncodedNumber(EncryptionUtility.doBase64Encode(AESUtility
							.doEncrypt(orderNumber, ConfigReader.getProperty("CONTRACT_DOWNLOAD_SECRET_KEY"))));
					if (lResultSet.getTime("order_start_date") != null)
						lOrder.getContract().setStart_date(lResultSet.getTimestamp("order_start_date"));
					if (lResultSet.getTimestamp("order_end_date") != null)
						lOrder.getContract().setEnd_date(lResultSet.getTimestamp("order_end_date"));
					lOrder.setConfirmedAt(lResultSet.getTimestamp("confirmed_at"));
					lOrder.setStatus(lResultSet.getString("status"));
					lOrder.setEmail(lResultSet.getString("email"));
					lOrder.setMaxDeliveryDate(lResultSet.getDate("maxDeliveryDate"));
					lOrder.setpurchaseMessages(
							StringUtils.getListFrmComaSepString(lResultSet.getString("purchaseMessages")));
					lOrder.setPhoneNumber(lResultSet.getInt("phoneNumber"));
					lOrder.setPromotionAmount(new Amount());
					lOrder.getPromotionAmount().setValue((lResultSet.getBigDecimal("promotionAmountValue")));
					lOrder.getPromotionAmount().setCurrency(lResultSet.getString("promotionAmountCurrency"));
					lOrder.setSiteStatus(lResultSet.getString("siteStatus"));
					lOrder.setSubscriptionPaymentPurchase(
							new Boolean(lResultSet.getString("isSubscriptionPaymentPurchase")));
					lOrder.setInstructions(lResultSet.getString("instructions"));
					lOrder.setTotal(new Amount());
					lOrder.getTotal().setValue(lResultSet.getBigDecimal("orderTotalValue"));
					lOrder.getTotal().setCurrency(lResultSet.getString("orderTotalCurrency"));
					//Start changes for GEMMISC-3543 
					String checkServices = lResultSet.getString("orderOfferingType");
					if (checkServices.contains("services")) {
						lResponse = getInvoiceAmountPerOrder(orderNumber);
						JSONObject data = lResponse.getJSONObject("data");
						if (data != null) {
							
							if (data.has("pendingInvoiceAmount")) {
						        lOrder.setpendingInvoiceAmount(new BigDecimal(data.getString("pendingInvoiceAmount")));
						    }
						 
						    if (data.has("invoiceRaisedAmount")) {
						    	lOrder.setinvoiceRaisedAmount(new BigDecimal(data.getString("invoiceRaisedAmount")));
						    }
						}
					}
					//End changes for GEMMISC-3543  
					lOrder.setFreightChargesLimit(new Amount());
					lOrder.getFreightChargesLimit().setValue(lResultSet.getBigDecimal("freightChargeslimitValue"));
					lOrder.getFreightChargesLimit().setCurrency(lResultSet.getString("freightChargeslimitCurrency"));
					lOrder.setRemainingFreightChargesLimit(lResultSet.getBigDecimal("freightChargeslimitValue"));
					lOrder.setMinDeliveryDate(lResultSet.getDate("minDeliveryDate"));
					lOrder.setDeliveryDate(lResultSet.getDate("deliveryDate"));
					lOrder.setPaymentMethodsUsed(
							StringUtils.getListFrmComaSepString(lResultSet.getString("paymentMethodsUsed")));
					lOrder.setShippingCharge(new Amount());
					lOrder.getShippingCharge().setValue(lResultSet.getBigDecimal("shipmentTotalValue"));
					lOrder.getShippingCharge().setCurrency(lResultSet.getString("shipmentTotalCurrency"));
					lOrder.setTotalQuantity(0);
					lOrder.setBuying_mode(lResultSet.getString("buying_mode"));
					lOrder.setPanNumber(lResultSet.getString("pan_number"));
					lOrder.setComments(lResultSet.getString("comments"));
					lOrder.setDemandId(lResultSet.getString("demandId"));
					lOrder.setDemand(new Demand());
					lOrder.getDemand().setNumber(lResultSet.getString("demandNo"));
					lOrder.getDemand().setCreated_at(lResultSet.getTimestamp("demandCreatedAt"));
					lOrder.setDdoId(lResultSet.getInt("ddoId"));
					lOrder.setDdoCode(lResultSet.getString("ddoCode"));

					lOrder.setPurchaseId(lResultSet.getInt("purchaseId"));
					lOrder.setPayAuthorityId(lResultSet.getInt("payAuthorityId"));
					lOrder.setPaymentFlag(lResultSet.getInt("paymentFlag"));
					lOrder.setAcceptanceDate(lResultSet.getTimestamp("acceptanceDate"));
					lOrder.setExpireDate(lResultSet.getTimestamp("expireDate"));
					lOrder.setExtensionDate(lResultSet.getDate("extensionDate"));
					lOrder.setRejectionDate(lResultSet.getTimestamp("rejectedDate"));
					lOrder.setRejectionReason(lResultSet.getString("rejectedReason"));
					lOrder.setWfStage(lResultSet.getString("wfStage"));
					lOrder.setWfStatus(lResultSet.getString("wfStatus"));
					lOrder.setWfAction(lResultSet.getString("wfAction"));
					lOrder.setStageCaption(lResultSet.getString("stageCaption"));
					lOrder.setStatusCaption(lResultSet.getString("statusCaption"));
					lOrder.setProject(lResultSet.getString("project"));
					lOrder.setCreateOn(lResultSet.getTimestamp("createOn"));
					if(null != lOrder.getCreateOn()) {
						lOrderCreatedOn = lOrder.getCreateOn().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
					}
					lOrder.setLastUpdatedOn(lResultSet.getTimestamp("lastUpdatedOn"));
					lOrder.setMakerId(lResultSet.getString("makerId"));
					lOrder.setCheckerId(lResultSet.getString("checkerId"));
					lOrder.setOffering_type(lResultSet.getString("orderOfferingType"));
					lOrder.setVersion(lResultSet.getString("order_version"));
					lOrder.setPaymentId(lResultSet.getString("payment_id"));
					lOrder.setPaymentTransactionCharge(lResultSet.getBigDecimal("payment_transaction_charges"));
					if (lResultSet.getDate("cancellation_request_by_buyer_date") != null)
						lOrder.setBuyerCancellationrequestDate(
								lResultSet.getTimestamp("cancellation_request_by_buyer_date"));
					if (lResultSet.getDate("partial_cancellation_request_by_seller_date") != null)
						lOrder.setSellerPartialCancellationRequestDate(
								lResultSet.getTimestamp("partial_cancellation_request_by_seller_date"));
					lOrder.setServiceStartDate(lResultSet.getTimestamp("service_start_date"));
					lOrder.setIsBidEpbgEnable(lResultSet.getString("is_bid_epbg_enable"));
					if (lResultSet.getString("tender_details") != null) {
						lOrder.setTender_details(new JsonParser().parse(lResultSet.getString("tender_details")));
					}
					if (lResultSet.getString("is_bidEpbg_issuer_Detail_filled") != null) {
						lOrder.setIs_bidEpbg_issuer_Detail_filled(
								lResultSet.getString("is_bidEpbg_issuer_Detail_filled"));
					}
					if(StringUtils.isNotBlank(lResultSet.getString("tender_type"))) {
						lOrder.setTendertype(lResultSet.getString("tender_type"));	
					}
					String lAmendmentPurchaseNumber = lResultSet.getString("amended_purchase_number");
					lOrder.setAmendment(new Amendment());
					lOrder.getAmendment().setAmended_purchase_number(lAmendmentPurchaseNumber);
					lOrder.getAmendment().setEncodedNumber(EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(
							lAmendmentPurchaseNumber, ConfigReader.getProperty("CONTRACT_DOWNLOAD_SECRET_KEY"))));
					lOrder.getAmendment().setOriginalContractUrl(lResultSet.getString("original_contract_url"));
					lOrder.getAmendment().setAmendment_type(lResultSet.getString("amendment_type"));
					lOrder.setIsTredsEligible(lResultSet.getString("is_treds_eligible"));
					lOrder.setIsSlabWiseTcApplicable(lResultSet.getString("is_slab_wise_tc_applicable"));
					lOrder.setNewContractEndDate((lResultSet.getTimestamp("new_contract_end_date")));
					lOrder.setAdditionalDetails(lResultSet.getString("order_additional_details"));
					lOrder.setCancellationAcceptanceDate(lResultSet.getTimestamp("cancellation_acceptance_date"));
					//spliting changes start
					if (StringUtils.isNotBlank(lResultSet.getString("order_additional_details"))) {
					JSONObject lOrderAdditionalDetails = new JSONObject(lResultSet.getString("order_additional_details"));
					if(lOrderAdditionalDetails.has("isTransactionChargesRequired"))
					lOrder.setIsTransactionChargesRequired(lOrderAdditionalDetails.getString("isTransactionChargesRequired"));
					if(lOrderAdditionalDetails.has("isTcOrAmcPaymentRequired"))
					lOrder.setIsTcOrAmcPaymentRequired(lOrderAdditionalDetails.getString("isTcOrAmcPaymentRequired"));
					if(lOrderAdditionalDetails.has("isEligibleForPayment"))
					lOrder.setIsEligibleForPayment(lOrderAdditionalDetails.getString("isEligibleForPayment"));
					if(lOrderAdditionalDetails.has("isBuyerFlag"))
					lOrder.setBuyerFlag(lOrderAdditionalDetails.getString("isBuyerFlag"));
						/* START changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */
						if(lOrderAdditionalDetails.has("gstInvoiceOwner")) {
							OtherDetails lOtherDetails = new OtherDetails();
							lOtherDetails.setGstInvoiceOwner(lOrderAdditionalDetails.getString("gstInvoiceOwner"));	
							lOrder.setOtherDetails(lOtherDetails);
						}
						/* END changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */
						if(lOrderAdditionalDetails.has("isEinvoiceGenerated")) {
							lOrder.setEinvoiceGenerated(lOrderAdditionalDetails.optBoolean("isEinvoiceGenerated", false));
							LoggerUtility.printDebugLog(LOGGER, "FetchOrderFromDB Inside isEinvoiceGenerated true  ::lOrder :: %s", lOrder.isEinvoiceGenerated());
						}
						else {
							lOrder.setEinvoiceGenerated(false);
							LoggerUtility.printDebugLog(LOGGER, "FetchOrderFromDB Inside isEinvoiceGenerated false  ::lOrder :: %s", lOrder.isEinvoiceGenerated());
						}
						if(lOrderAdditionalDetails.has("isTransactionChargesPaid")) {
							lOrder.setTransactionChargesPaid(lOrderAdditionalDetails.optBoolean("isTransactionChargesPaid", false));
						}
						else {
							lOrder.setTransactionChargesPaid(false);
						}
						LoggerUtility.printDebugLog(LOGGER, "FetchOrderFromDB outside if else isEinvoiceGenerated ::lOrder :: %s", lOrder);
					}
					//spliting changes start
					
					lOrder.setAllowSlotInvoicing(lDeliverySlotDetails.size() > 0);
					//start changes GeMPRODSUP-831 GST capture
					lOrder.setGSTAMTEntered(lResultSet.getString("is_gstamt_entered"));
					//end changes GeMPRODSUP-831 GST capture
					
					//Satrt changes for Sahay
					if(StringUtils.isNotBlank(lResultSet.getString("payment_authority_details"))) {
						lOrder.setPayment_authority_details(new JsonParser().parse(lResultSet.getString("payment_authority_details")));	
					}
					//End changes for Sahay
					//558 change
					String ls=lResultSet.getString("scope_of_work_document_for_lumpsum_amendment");
					if("true".equalsIgnoreCase(ls)) {
						lOrder.setScope_of_work_document_for_lumpsum_amendment("true");
					}
					else {
						lOrder.setScope_of_work_document_for_lumpsum_amendment("false");
					}
					//558 change
					//3748
					if(StringUtils.isNotBlank(lResultSet.getString("tender_type"))) {
						lOrder.setTendertype(lResultSet.getString("tender_type"));	
					}
					
					Seller lSeller = new Seller();
					lSeller.setArx_seller_id(lResultSet.getString("arx_seller_id"));
					lSeller.setName(lResultSet.getString("seller_name"));
					lSeller.setOrganizationName(lResultSet.getString("organization_name"));
					lSeller.setNickName(lResultSet.getString("seller_nickName"));
					lSeller.setMobile(lResultSet.getString("seller_phone_number"));
					lSeller.setZip(lResultSet.getString("seller_zip"));
					lSeller.setEmail(lResultSet.getString("seller_email"));
					lSeller.setLandline(lResultSet.getString("seller_landline"));
					lSeller.setCountry(lResultSet.getString("seller_country"));
					lSeller.setState(lResultSet.getString("seller_state"));
					lSeller.setAddress(lResultSet.getString("seller_address"));
					lSeller.setLandmark(lResultSet.getString("seller_landmark"));
					lSeller.setCity(lResultSet.getString("seller_city"));
					lSeller.setBankAccountNo(lResultSet.getString("seller_bankAccountNo"));
					lSeller.setIFSCCode(lResultSet.getString("seller_IFSCCode"));
					lSeller.setGSTIN(lResultSet.getString("seller_GSTIN"));
					lSeller.setOrderTransactionEbgEnabled(lResultSet.getString("order_transaction_ebg_enabled"));
					lSeller.setOrganizationId(lResultSet.getString("organization_id"));
					lSeller.setPanNumber(lResultSet.getString("pan_number"));
					lSeller.setIsPanVerified(lResultSet.getString("is_pan_verified"));
					lSeller.setIsExemptedFromTransactionCharges(
							lResultSet.getString("is_exempted_from_transaction_charges"));
					lSeller.setIs_msme_verified(lResultSet.getBoolean("is_msme_verified"));
					lSeller.setStartupVerified(lResultSet.getBoolean("is_startup_verified"));
					lSeller.setIsCpse(lResultSet.getString("seller_cpse"));
					if (lResultSet.getString("secondary_seller_details") != null) {
						lSeller.setSecondarySellerDetails(
								(JsonArray) new JsonParser().parse(lResultSet.getString("secondary_seller_details")));
					}
					lOrder.setSeller(lSeller);
					
					//Start GEMMISC-940 
					if(StringUtils.isNotBlank(lResultSet.getString("registered_gstin")) && StringUtils.isNotBlank(lResultSet.getString("registered_address")) && StringUtils.isNotBlank(lResultSet.getString("selected_registered_address"))) {
						lSeller.setRegistered_gstin(lResultSet.getString("registered_gstin"));
						lSeller.setRegistered_address(lResultSet.getString("registered_address"));
						lSeller.setSelected_registered_address(new JsonParser().parse(lResultSet.getString("selected_registered_address")));	
					}
					//End GEMMISC-940

					Buyer lBuyer = new Buyer();

					if (!StringUtils.isEmpty(lResultSet.getString("buyer_arx_user_id"))) {
						lBuyer.setArxUserId(EncryptionUtility.doBase64Encode(
								AESUtility.doEncrypt((lResultSet.getString("buyer_arx_user_id")), lFmtSecretKey)));
					}

					lBuyer.setPostId(lResultSet.getString("buyer_post_id"));
					lBuyer.setName(lResultSet.getString("buyer_name"));
					lBuyer.setNickName(lResultSet.getString("buyer_nickName"));

					if (!StringUtils.isEmpty(lResultSet.getString("buyer_phone_number"))) {
						lBuyer.setMobile(EncryptionUtility.doBase64Encode(
								AESUtility.doEncrypt((lResultSet.getString("buyer_phone_number")), lFmtSecretKey)));
					}

					lBuyer.setZip(lResultSet.getString("buyer_zip"));
					lBuyer.setEmail(lResultSet.getString("buyer_email"));
					lBuyer.setLandline(lResultSet.getString("buyer_landline"));
					lBuyer.setCountry(lResultSet.getString("buyer_country"));
					lBuyer.setState(lResultSet.getString("buyer_state"));
					lBuyer.setAddress(lResultSet.getString("buyer_address"));
					lBuyer.setLandmark(lResultSet.getString("buyer_landmark"));
					lBuyer.setCity(lResultSet.getString("buyer_city"));
					lBuyer.setBankAccountNo(lResultSet.getString("buyer_bankAccountNo"));
					lBuyer.setIFSCCode(lResultSet.getString("buyer_IFSCCode"));
					lBuyer.setGstin(lResultSet.getString("buyer_GSTIN"));
					lBuyer.setOrganizationName(lResultSet.getString("buyer_organizationName"));
					lBuyer.setDepartmentName(lResultSet.getString("buyer_departmentName"));
					lBuyer.setBuyerParentId(lResultSet.getString("buyer_parent_id"));
					lBuyer.setBuyerMinistry(lResultSet.getString("buyer_ministry"));
					lBuyer.setBuyerOfficeZone(lResultSet.getString("buyer_office_zone"));
					lBuyer.setContract(new Contract());
					lBuyer.getContract().setNumber(lResultSet.getString("contract_number"));
					// Buyer Rating start
					lBuyer.setBuyerRating(new BuyerRating());
					String lColorNumber = lResultSet.getString("crac_70_status");
					lBuyer.getBuyerRating().setColorNumber(lColorNumber);
					String lColorName = StringUtils.getColorByNumber(lColorNumber);
					if (StringUtils.isNotBlank(lColorNumber) && lColorNumber.equals("0"))
						lBuyer.getBuyerRating().setIconRequired(true);
					lBuyer.getBuyerRating().setCrac70Status(lColorName);
					lBuyer.getBuyerRating().setCrac70Count(lResultSet.getString("crac_70_count"));
					lBuyer.setBuyerDesignation(lResultSet.getString("buyer_designation"));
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
					lOrderItem.setGiftWrap(new Boolean(lResultSet.getString("giftWrap")));
					lOrderItem.setGiftWrapCharge(new Amount());
					lOrderItem.getGiftWrapCharge().setValue(lResultSet.getBigDecimal("giftWrapChargeValue"));
					lOrderItem.getGiftWrapCharge().setCurrency(lResultSet.getString("giftWrapChargeCurrency"));
					lOrderItem.setExternalOrderItemId(lResultSet.getString("externalOrderItemId"));
					lOrderItem.setBagId(lResultSet.getString("bagId"));
					lOrderItem.setTogetherId(lResultSet.getString("togetherId"));
					lOrderItem.setMaxDeliveryDate(lResultSet.getDate("max_delivery_date"));
					lOrderItem.setDeliveryEstimate(lResultSet.getDate("delivery_estimate"));
					lOrderItem.setItemAddedAt(lResultSet.getDate("item_added_at"));
					lOrderItem.setWebSellingPrice(new Amount());
					lOrderItem.getWebSellingPrice().setValue(lResultSet.getBigDecimal("webSellingPriceValue"));
					lOrderItem.getWebSellingPrice().setCurrency(lResultSet.getString("webSellingPriceCurrency"));
					lOrderItem.setQuantity(lResultSet.getLong("quantity"));

					long lOrderQuantity = lOrder.getTotalQuantity();
					lOrderQuantity = lOrderQuantity + lOrderItem.getQuantity();
					lOrder.setTotalQuantity(lOrderQuantity);

					lOrderItem.setPromotions(StringUtils.getListFrmComaSepString(lResultSet.getString("promotions")));
					lOrderItem.setUnitPrice(new Amount());
					lOrderItem.getUnitPrice().setValue(lResultSet.getBigDecimal("unit_price_value"));
					lOrderItem.getUnitPrice().setCurrency(lResultSet.getString("unit_price_currency"));
					lOrderItem.setPromotionAmount(new Amount());
					lOrderItem.getPromotionAmount().setValue((lResultSet.getBigDecimal("promotionAmountValue")));
					lOrderItem.getPromotionAmount().setCurrency(lResultSet.getString("promotionAmountCurrency"));
					lOrderItem.setBuyable(lResultSet.getString("isBuyable"));
					lOrderItem.setTaxCharge(new Amount());
					lOrderItem.getTaxCharge().setValue((lResultSet.getBigDecimal("taxChargeValue")));
					lOrderItem.getTaxCharge().setCurrency(lResultSet.getString("taxChargeCurrency"));
					lOrderItem.setCodAvailable(lResultSet.getString("isCodAvailable"));
					lOrderItem.setGiftMessage(lResultSet.getString("giftMessage"));
					lOrderItem.setSubscribable(new Boolean(lResultSet.getString("subscribable")));
					lOrderItem.setBasePrice(new Amount());
					lOrderItem.getBasePrice().setValue(lResultSet.getBigDecimal("base_price_value"));
					lOrderItem.getBasePrice().setCurrency(lResultSet.getString("base_price_currency"));
					lOrderItem.setTotal(new Amount());
					lOrderItem.getTotal().setValue((lResultSet.getBigDecimal("itemTotalValue")));
					lOrderItem.getTotal().setCurrency(lResultSet.getString("itemTotalCurrency"));
					lOrderItem.setWarranty(lResultSet.getString("warranty"));
					lOrderItem.setTitle(lResultSet.getString("title"));
					lOrderItem.setVariantId(lResultSet.getString("variant_id"));
					lOrderItem.setMinDeliveryDate(lResultSet.getDate("min_delivery_date"));
					lOrderItem.setDeliveryDate(lResultSet.getDate("delivery_date"));
					lOrderItem.setImageUrl(lResultSet.getString("image_url"));
					lOrderItem.setMaxAllowedQuantity(lResultSet.getInt("maxAllowedQuantity"));
					lOrderItem.setShippingCharge(new Amount());
					lOrderItem.getShippingCharge().setValue((lResultSet.getBigDecimal("shipmentItemTotalValue")));
					lOrderItem.getShippingCharge().setCurrency(lResultSet.getString("shipmentItemTotalCurrency"));
					lOrderItem.setPrimary(lResultSet.getString("isPrimary"));
					lOrderItem.setVariantStatus(lResultSet.getString("variantStatus"));
					lOrderItem.setCatalogId(lResultSet.getString("catalog_id"));
					lOrderItem.setMinAllowedQuantity(lResultSet.getInt("minAllowedQuantity"));
					if (StringUtils.isNotBlank(lResultSet.getString("dispatchedQty"))) {
						lOrderItem.setDispatchedQuantity(lResultSet.getBigDecimal("dispatchedQty"));
					} else {
						lOrderItem.setDispatchedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					if (StringUtils.isNotBlank(lResultSet.getString("acceptedQty"))) {
						lOrderItem.setAcceptedQuantity(lResultSet.getBigDecimal("acceptedQty"));
					} else {
						lOrderItem.setAcceptedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					if (StringUtils.isNotBlank(lResultSet.getString("rejectedQty"))) {
						lOrderItem.setRejectedQuantity(lResultSet.getBigDecimal("rejectedQty"));
					} else {
						lOrderItem.setRejectedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					if (StringUtils.isNotBlank(lResultSet.getString("receivedQty"))) {
						lOrderItem.setReceivedQuantity(lResultSet.getBigDecimal("receivedQty"));
					} else {
						lOrderItem.setReceivedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					lOrderItem.setHsn_code(lResultSet.getString("HSNCode"));
					lOrderItem.setPdp_url(lResultSet.getString("PDPUrl"));
					lOrderItem.setFrieght_intensive(lResultSet.getBoolean("frieght_intensive"));
					if(lOrderItem.isFrieght_intensive())
						lOrder.setFreightIntesive("Y");
					lOrderItem.setOffering_type(lResultSet.getString("itemOfferingType"));
					JSONArray lValuesJsonArray = null;
					if (StringUtils.isNotBlank(lResultSet.getString("order_item_rate_sheet"))) {
						JSONObject lRateSheetDataJson = new JSONObject(lResultSet.getString("order_item_rate_sheet"));
						if (lRateSheetDataJson.has("rate_sheet_items")
								&& lRateSheetDataJson.get("rate_sheet_items") != null
								&& lRateSheetDataJson.getJSONArray("rate_sheet_items").getJSONObject(0).has("values")
								&& lRateSheetDataJson.getJSONArray("rate_sheet_items").getJSONObject(0)
										.getJSONArray("values") != null) {
							lValuesJsonArray = new JSONArray();
							lValuesJsonArray = lRateSheetDataJson.getJSONArray("rate_sheet_items").getJSONObject(0)
									.getJSONArray("values");
							JSONArray lUpdatedValuesJsonArray = new JSONArray();
							for (int i = 0; i < lValuesJsonArray.length(); i++) {
								JSONObject lFilterJson = lValuesJsonArray.getJSONObject(i);
								if (lFilterJson.has("type") && !lFilterJson.isNull("type") && lFilterJson.has("value")
										&& !lFilterJson.isNull("value")) {
									lUpdatedValuesJsonArray.put(lFilterJson);
								}
							}
							lRateSheetDataJson.getJSONArray("rate_sheet_items").getJSONObject(0).put("values",
									lUpdatedValuesJsonArray);
						}
						lOrderItem.setRate_sheet(new JsonParser().parse(lRateSheetDataJson.toString()));
					}
					if (lResultSet.getString("search_data") != null) {
						JSONObject lSearchDataJson = new JSONObject(lResultSet.getString("search_data"));
						if (lSearchDataJson.has("service_params") && lSearchDataJson.get("service_params") != null
								&& lSearchDataJson.getJSONObject("service_params").has("filters")
								&& lSearchDataJson.getJSONObject("service_params").getJSONArray("filters") != null) {
							JSONArray lFilterJsonArray = lSearchDataJson.getJSONObject("service_params")
									.getJSONArray("filters");
							JSONArray lUpdatedFilterJsonArray = new JSONArray();
							JSONArray lDisplayAddon = new JSONArray(); // Array to store intersection-GEMFMT-1638
							for (int i = 0; i < lFilterJsonArray.length(); i++) {
								JSONObject lFilterJson = lFilterJsonArray.getJSONObject(i);
								if (lFilterJson.has("type") && !lFilterJson.isNull("type") && lFilterJson.has("values")
										&& !lFilterJson.isNull("values")) {
									lUpdatedFilterJsonArray.put(lFilterJson);
									// GEMFMT-1638
									if (lFilterJson.getString("type").equalsIgnoreCase("addon")
											&& !(lFilterJson.getJSONArray("values").optString(0).equalsIgnoreCase("false"))
												&& !(lFilterJson.getJSONArray("values").optString(0).equalsIgnoreCase(""))) {
										if(lValuesJsonArray != null) {
											for (int j = 0; j < lValuesJsonArray.length(); j++) {
												JSONObject lValuesJson = lValuesJsonArray.getJSONObject(j);
												if (lValuesJson.has("type") && !lValuesJson.isNull("type")
														&& lValuesJson.has("value") && !lValuesJson.isNull("value")) {
													if(lValuesJson.has("code") && !lValuesJson.isNull("code") && lFilterJson.has("code") && 														!lFilterJson.isNull("code")) {
														if (lValuesJson.getString("code").equalsIgnoreCase(lFilterJson.getString("code")) 
																&& lValuesJson.getString("type").equalsIgnoreCase("addon")) {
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
							lSearchDataJson.getJSONObject("service_params").put("filters", lUpdatedFilterJsonArray);
						}
						lOrderItem.setSearch_data(new JsonParser().parse(lSearchDataJson.toString()));
					}
					if (lResultSet.getString("offer_params") != null) {
						lOrderItem.setOffer_params(new JsonParser().parse(lResultSet.getString("offer_params")));
					}
					if (lResultSet.getString("billing_cycle") != null) {
						lOrderItem.setBilling_cycle(lResultSet.getString("billing_cycle"));
					}
					if (lResultSet.getDate("service_start_date") != null) {
						lOrderItem.setService_start_date(lResultSet.getDate("service_start_date"));
					}
					if (lResultSet.getDate("service_end_date") != null) {
						lOrderItem.setService_end_date(lResultSet.getDate("service_end_date"));
					}
					// Set logging, aggregate and billing frequencies
					Frequency frequency = new Frequency();
					frequency.setLogging(new Duration(lResultSet.getString("logging_frequency_unit"),
							lResultSet.getInt("logging_frequency_value") != 0
									? lResultSet.getInt("logging_frequency_value")
									: null));
					frequency.setAggregate(new Duration(lResultSet.getString("aggregation_frequency_unit"),
							lResultSet.getInt("aggregation_frequency_value") != 0
									? lResultSet.getInt("aggregation_frequency_value")
									: null));
					frequency.setBilling(new Duration(lResultSet.getString("billing_frequency_unit"),
							lResultSet.getInt("billing_frequency_value") != 0
									? lResultSet.getInt("billing_frequency_value")
									: null));
					lOrderItem.setFrequency(frequency);
					if (lResultSet.getString("log_level") != null)
						lOrderItem.setLog_level(lResultSet.getString("log_level"));

					if (lResultSet.getString("log_params") != null)
						lOrderItem.setLog_params(new JsonParser().parse(lResultSet.getString("log_params")));

					if (lResultSet.getString("consumable_unit_fields") != null
							&& !lResultSet.getString("consumable_unit_fields").equals(""))
						lOrderItem.setConsumable_unit_fields(
								(JsonArray) new JsonParser().parse(lResultSet.getString("consumable_unit_fields")));
					// Add version at order item level
					lOrderItem.setVersion(lResultSet.getString("order_item_version"));
					lOrderItem.setIsFulfilmentRequired(lResultSet.getString("is_fulfilment_required").toString());
					lOrderItem.setProductCategoryId(lResultSet.getString("product_category_id"));
					lOrderItem.setDecimalQuantityEnabled(lResultSet.getBoolean("is_decimal_qty_enabled"));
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
						
						if (lAdditionalDetailsJson.has("tax_rate") && lAdditionalDetailsJson.has("cess_rate")
								&& lAdditionalDetailsJson.has("cess_in_quantum")) {
							Percent percent = new Percent();
							percent.setCessRate(lAdditionalDetailsJson.optString("cess_rate", ""));
							percent.setCessInQuantum(lAdditionalDetailsJson.optString("cess_in_quantum", ""));
							percent.setTaxRate(lAdditionalDetailsJson.optString("tax_rate", ""));

							TenderGstData tenderGstData = new TenderGstData();
							tenderGstData.setPercent(percent);
							lOrderItem.setTenderGstData(tenderGstData);
						}
						
						lOrderItem.setSkuId(lAdditionalDetailsJson.optString("sku_id", ""));
						lOrderItem.setUom(lAdditionalDetailsJson.optString("uom", ""));
						lOrderItem.setIctVariant(lAdditionalDetailsJson.has("is_ict_variant")
								? lAdditionalDetailsJson.optBoolean("is_ict_variant", false)
								: false);
						lOrderItem.setProjectLumpsumBased(lAdditionalDetailsJson.has("project_lumpsum_based")
								? lAdditionalDetailsJson.optBoolean("project_lumpsum_based", false)
								: false);
						if (lAdditionalDetailsJson.has("payment_plan")) {
							JSONArray lPaymentPlans = lAdditionalDetailsJson.getJSONArray("payment_plan");
							List<PaymentPlan> lPaymentPlansList = new ArrayList<PaymentPlan>();
							for (int i = 0; i < lPaymentPlans.length(); i++) {
								JSONObject lPaymentPlanJson = lPaymentPlans.getJSONObject(i);
								PaymentPlan lPaymentPlan = new PaymentPlan();
								lPaymentPlan.setMode(lPaymentPlanJson.optString("mode"));
								lPaymentPlan.setStage(lPaymentPlanJson.optString("stage"));
								lPaymentPlan.setPercentage(lPaymentPlanJson.optString("percentage") != null
										? new BigDecimal(lPaymentPlanJson.optString("percentage"))
										: new BigDecimal(WorkflowConstants.GEM_ZERO));
								lPaymentPlansList.add(lPaymentPlan);
							}
							lOrderItem.setPaymentPlans(lPaymentPlansList);
						}
						if (lAdditionalDetailsJson.has("addon_price"))
							lOrderItem.setAddonPrice(
									new JsonParser().parse(lAdditionalDetailsJson.optString("addon_price", "")));
						if (lAdditionalDetailsJson.has("pvc_enable") && (lAdditionalDetailsJson
								.getJSONObject("pvc_enable").optString("applicable", "").equalsIgnoreCase("yes")))
							lOrderItem.setPvcEnable(true);
						else
							lOrderItem.setPvcEnable(false);
						//uber changes 
						if(lAdditionalDetailsJson.has("is_spot_hiring_item"))
							lOrderItem.setSpotHiringItem(lAdditionalDetailsJson.getBoolean("is_spot_hiring_item"));
					} else {
						lOrderItem.setSkuId("");
						lOrderItem.setUom("");
						lOrderItem.setIctVariant(false);
						lOrderItem.setPvcEnable(false);
					}
					if (lOrder.getOffering_type().equals(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)
							&& StringUtils.isNotBlank(lResultSet.getString("technical_params"))) {
						
						// GEMFMT-2845 STARTS

						if (lResultSet.getTimestamp("order_end_date") != null)

						{
						  boolean flag = false;

						  LocalDate contractEndDate = lResultSet.getTimestamp("order_end_date")
						                                  .toInstant()
						                                  .atZone(ZoneId.systemDefault())
						                                  .toLocalDate();

						  String temp = ConfigReader.getProperty("serviceInvoiceExtraDays");

						  long serviceInvoiceExtraDays = Long.parseLong(temp);

						  LocalDate lastDateToGenerateServiceInvoice =
						      contractEndDate.plusDays(serviceInvoiceExtraDays);

						  if (lCurrentDate.compareTo(lastDateToGenerateServiceInvoice) >= 0)

						  {
						    flag = true;
						  }

						  lOrder.setHas180DaysPassed(flag);
						}

						// GEMFMT-2845 ENDS
						
						JSONObject lTpJson = new JSONObject(lResultSet.getString("technical_params"));
						if (lTpJson != null && lTpJson.has("result")) {
							JSONObject lResult = lTpJson.getJSONObject("result");
							if (lResult.has("specifications")) {
								JSONObject specifications = lResult.getJSONObject("specifications");
								if (specifications.has("invoicing_params") && !specifications.isNull("invoicing_params") ) {
									JSONObject invoicingParam = specifications.getJSONObject("invoicing_params");

									if (invoicingParam.has("invoice_type") && !invoicingParam.isNull("invoice_type") ) {
										JSONObject invoiceType = invoicingParam.getJSONObject("invoice_type");
										lOrder.setInvoiceType(invoiceType.getString("val"));
										if (lOrder.getInvoiceType().equalsIgnoreCase("time_bound")
												|| lOrder.getInvoiceType().equalsIgnoreCase("quantity_bound")
												|| lOrder.getInvoiceType().equalsIgnoreCase("price_bound"))
											lOrder.setGenerateServiceInvoice(true);
										Specification lSpecification = new Specification();
										lSpecification.setDisplayName(invoiceType.getString("display_name"));
										lSpecification.setVariableName(invoiceType.getString("val"));
										lOrderItem.setInvoiceType(lSpecification);
									}
									if (invoicingParam.has("invoicing_quantity_params")) {
										JSONArray invoicingQuantityParams = invoicingParam
												.optJSONArray("invoicing_quantity_params");
										if (invoicingQuantityParams != null && invoicingQuantityParams.length() > 0) {
											Specification lSpecification = new Specification();
											lSpecification.setDisplayName(
													invoicingQuantityParams.getJSONObject(0).optString("display_name"));
											lSpecification.setVariableName(invoicingQuantityParams.getJSONObject(0)
													.optString("variable_name"));
											lSpecification.setCode(
													invoicingQuantityParams.getJSONObject(0).optString("code"));
											lOrderItem.setInvoicingQuantityParams(lSpecification);
										}
									}
								}
								if (specifications.has("output_data")) {
									if (specifications.getJSONObject("output_data").has("total")) {
										JSONObject outputData = specifications.getJSONObject("output_data")
												.getJSONObject("total");
										Specification lSpecification = new Specification();
										lSpecification.setDisplayName(outputData.getString("display_name"));
										lSpecification.setVariableName(outputData.getString("variable_name"));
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
					lOrderItems.put(orderItemId, lOrderItem);
					if (lOrder.getOrderItems() == null)
						lOrder.setOrderItems(new ArrayList<OrderItem>());

					lOrder.addOrderItem(lOrderItem);
				}

				String lConsigneeArxId = lResultSet.getString("consignee_arx_id");
				Consignee lConsignee = new Consignee();
				if (lConsignees.get(lConsigneeArxId) == null) {
					lConsignee.setPost_id(lResultSet.getString("consignee_post_id"));
					lConsignee.setArx_user_id(lResultSet.getString("consignee_arx_id"));
					lConsignee.setOrderNumber(lResultSet.getString("contract_number"));
					lConsignee.setShipping_address(new ConsigneeAddress());
					lConsignee.getShipping_address().setName(lResultSet.getString("consignee_name"));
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

				String shipmentNumber = lResultSet.getString("shipment_number");
				Shipment lShipment = new Shipment();
				if (lShipments.get(shipmentNumber) == null) {
					lShipment.setNumber(lResultSet.getString("shipment_number"));
					lShipment.setConsignee_arx_id(lResultSet.getString("consignee_arx_id"));
					lShipment.setPost_id(lResultSet.getString("consignee_post_id"));
					lShipment.setOrder_number(lResultSet.getString("contract_number"));
					lShipment.setParentShipmentNumber(lResultSet.getString("parentShipmentNumber"));
					lShipment.setGemInvoiceNo(lResultSet.getString("gemInvoiceNo"));
					lShipment.setSellerInvoiceNo(lResultSet.getString("sellerInvoiceNo"));
					lShipment.setInvoiceDate(lResultSet.getTimestamp("invoiceDate"));
					if (lShipment.getInvoiceDate() != null
							&& lShipment.getInvoiceDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
									.compareTo(lInvoiceEncryptionCutOffDate) >= 0) {
						lShipment.setDisplayEncryptedShipmentNumber(Boolean.TRUE);
					} else {
						lShipment.setDisplayEncryptedShipmentNumber(Boolean.FALSE);
					}
					lShipment.setDispatchMode(lResultSet.getString("dispatchMode"));
					lShipment.setTracking_code(lResultSet.getString("tracking_code"));
					lShipment.setReceivedDateTime(lResultSet.getTimestamp("receivedDateTime"));
					lShipment.setAcceptanceDate(lResultSet.getTimestamp("acceptanceDateTime"));
					lShipment.setTotal(new Amount());
					lShipment.getTotal().setValue(lResultSet.getBigDecimal("shipmentTotalValue"));
					lShipment.getTotal().setCurrency(lResultSet.getString("shipmentTotalCurrency"));
					lShipment.setWfStage(lResultSet.getString("shipmentStage"));
					lShipment.setWfStatus(lResultSet.getString("shipmentStatus"));
					lShipment.setWfAction(lResultSet.getString("wfAction"));
					lShipment.setProject(lResultSet.getString("shipmentProject"));
					lShipment.setStageCaption(lResultSet.getString("shipmentStageCaption"));
					lShipment.setStatusCaption(lResultSet.getString("shipmentStatusCaption"));
					if (lResultSet.getTimestamp("createdOn") != null) {
						lShipment.setCreateOn(lResultSet.getTimestamp("createdOn"));
					}
					if (lResultSet.getTimestamp("lastUpdatedOn") != null) {
						lShipment.setLastUpdatedOn(lResultSet.getTimestamp("lastUpdatedOn"));
					}
					lShipment.setTracking_url(lResultSet.getString("tracking_url"));
					lShipment.setPrc_id(lResultSet.getString("prc_id"));
					lShipment.setCrac_id(lResultSet.getString("crac_id"));
					lShipment.setPaymentData(lResultSet.getString("paymentData"));
					boolean isOldPaymentStructure = false;
					if (StringUtils.isNotBlank(lShipment.getPaymentData())) {
						JSONObject lJsonObject = new JSONObject(lShipment.getPaymentData());
						if (lJsonObject != null) {
							if (!lJsonObject.has("PAYLOAD")) {
								isOldPaymentStructure = true;
							} else if (lJsonObject.has("PAYLOAD") && lJsonObject.getJSONArray("PAYLOAD") != null) {
								isOldPaymentStructure = false;
							}
						}
					}
					lShipment.setOldPaymentStructure(isOldPaymentStructure);
					lShipment.setPaymentType(lResultSet.getString("paymentType"));
					lShipment.setShipped_at(lResultSet.getTimestamp("dispatch_date"));
					lShipment.setDeliveryDate(lResultSet.getTimestamp("shipment_delivery_date"));
					lShipment.setBillingAddress(lResultSet.getString("billing_address"));
					lShipment.setCrac_doc_url(lResultSet.getString("cracDocUrl"));
					lShipment.setSeller_invoice_document_path(lResultSet.getString("seller_invoice_document_path"));
					lShipment.setSeller_shipment_invoice_doc_name(
							lResultSet.getString("seller_shipment_invoice_doc_name"));
					lShipment.setVendorGstinStatus(lResultSet.getString("vendor_gstin_status"));
					lShipment.setEncryptedShipmentNumber(EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(
							lResultSet.getString("shipment_number"), ConfigReader.getProperty("FMT_SECRET_KEY"))));
					
					String checkIfServices = lResultSet.getString("orderOfferingType");
					if(checkIfServices.contains("services"))
					{
						String sellerTaxInvoiceUrl = ConfigReader.getProperty("FulfilmentBaseURL")
								+ ConfigReader.getProperty("FMT_SELLER_TAX_INVOICE_URL")
								+ EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(lResultSet.getString("shipment_number"), ConfigReader.getProperty("FMT_SECRET_KEY")));
						lShipment.setSellerTaxInvoiceUrl(sellerTaxInvoiceUrl);
						
						String lSellerSupportingDocPath = ConfigReader.getProperty("FulfilmentBaseURL")
								+ ConfigReader.getProperty("FMT_SELLER_SUPPORTING_DOC_URL")
								+ EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(lResultSet.getString("shipment_number"), ConfigReader.getProperty("FMT_SECRET_KEY")));
						lShipment.setSellerSupportingDocPath(lSellerSupportingDocPath);
					}
					
					lShipment.setTypeOfTransport(lResultSet.getString("typeOfTransport"));
					lShipment.setTypeOfPackages(lResultSet.getString("typeOfPackages"));
					lShipment.setNumberOfPackages(lResultSet.getString("numberOfPackages"));
					lShipment.setOnlineMediumName(lResultSet.getString("onlineMediumName"));
					lShipment.setDeliveryProofDocumentPath(lResultSet.getString("delivery_proof_document_path"));
					lShipment.setDeliveryProofDocumentName(lResultSet.getString("delivery_proof_document_name"));
					if (lShipment.getCreateOn() != null && lShipment.getCreateOn().after(lDispatchSlipStartDate)) {
						lShipment.setDisplayDispatchSlip(true);
					} else {
						lShipment.setDisplayDispatchSlip(false);
					}
					lShipment.setMkp_shipment_id(lResultSet.getString("mkp_shipment_id"));
					lShipment.setInvoice_type(lResultSet.getString("invoice_type"));
					lShipment.setAdditionalDetails(lResultSet.getString("shipment_additional_details"));
					if (StringUtils.isNotBlank(lShipment.getAdditionalDetails())) {
						JSONObject additionalDetails = new JSONObject(lShipment.getAdditionalDetails());
						if (StringUtils.isNotBlank(additionalDetails.optString("e_way_bill_document_path")))
							lShipment.setDisplayEwayBillDocument(Boolean.TRUE);
						else
							lShipment.setDisplayEwayBillDocument(Boolean.FALSE);
						String isEsignDone = additionalDetails.optString("is_esign_done");
						if (isEsignDone != null) {
							lShipment.setDisplayEsignDocuments(isEsignDone.equalsIgnoreCase("N"));
						} else {
							lShipment.setDisplayEsignDocuments(Boolean.FALSE);
						}
						if (StringUtils.isNotBlank(additionalDetails.optString("excess_doc_path")))
						{
							String lExcessDocPath = ConfigReader.getProperty("FulfilmentBaseURL")
									+ ConfigReader.getProperty("EXCESS_SETTLEMENT_DOC_URL")
									+ EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(lResultSet.getString("shipment_number"), ConfigReader.getProperty("FMT_SECRET_KEY")));

							lShipment.setExcessDocPath(lExcessDocPath);
							lShipment.setDisplayExcessDocument(true);
						}
						else
						{
							lShipment.setExcessDocPath("");
							lShipment.setDisplayExcessDocument(false);
						}
						
					} else {
						lShipment.setDisplayEwayBillDocument(Boolean.FALSE);
						lShipment.setDisplayEsignDocuments(Boolean.FALSE);
						lShipment.setExcessDocPath("");
						lShipment.setDisplayExcessDocument(false);


					}
					if (lOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES)
							&& StringUtils.isNotBlank(lResultSet.getString("shipment_additional_details"))) {
						JSONObject lServiceExtraParam = new JSONObject(
								lResultSet.getString("shipment_additional_details"));
						lShipment.setBillingStartDate(
								StringUtils.getDateFromString(lServiceExtraParam.optString("billing_start_date")));
						lShipment.setBillingEndDate(
								StringUtils.getDateFromString(lServiceExtraParam.optString("billing_end_date")));
						lShipment.setServiceCode(lServiceExtraParam.optString("service_code"));
					}
					
					lShipment.setDisplaySDAC(Boolean.FALSE);
					if (StringUtils.isNotBlank(lResultSet.getString("shipment_service_accepted_data"))) {
						JSONObject lServiceAcceptedData = new JSONObject(
								lResultSet.getString("shipment_service_accepted_data"));
						if(lServiceAcceptedData.has("invoice")) {
						lShipment.setCracAmount(new Amount());
						JSONObject lTotalAfterDeductionAmount = lServiceAcceptedData.getJSONObject("invoice")
								.getJSONObject("total_after_deduction");
						lShipment.getCracAmount()
								.setValue(new BigDecimal(lTotalAfterDeductionAmount.getDouble("value")));
						lShipment.getCracAmount().setCurrency(lTotalAfterDeductionAmount.getString("currency"));
						//GEMFMT-2702 start
						lShipment.setClaimRefNo(lServiceAcceptedData.optString("claimRefNo"));
						//GEMFMT-2702 ends
						
						
						//GEMMISC-483 starts
						if(lServiceAcceptedData.has("service_delivery_acceptance_document"))
						{
							lShipment.setDisplaySDAC(Boolean.TRUE);
							lShipment.setSDACUrl(lServiceAcceptedData.optString("service_delivery_acceptance_document"));
						}
						if(lServiceAcceptedData.has("service_deduction_doc_url")&& !lServiceAcceptedData.isNull("service_deduction_doc_url"))
						{
							
							lShipment.setServiceDeductionDocUrl(lServiceAcceptedData.getString("service_deduction_doc_url"));
						}
						
						//GEMMISC-483 ends
						
						
					}else if(lServiceAcceptedData.has("rejected_reason")) {
						lShipment.setRejectedReason(lServiceAcceptedData.getString("rejected_reason"));
						if(lServiceAcceptedData.getBoolean("is_rejected"))
						lShipment.setInvoiceStatus("Rejected");
					}
				 }
				 /*START GEMFMT-2720*/
				 if(!(lShipment.getWfStage().equalsIgnoreCase(WorkflowConstants.GEMSHIPMENT_STAGE_SHIPMENTACCEPTED) || lShipment.getWfStage().equalsIgnoreCase(WorkflowConstants.GEMSHIPMENT_STAGE_SHIPMENTPAID))
					 	 && !lShipment.getParentShipmentNumber().equals("-1") && lOrder.isPartialOrderEligible()){
				 	 lOrder.setPartialOrderEligible(false);
				 }
				
				/*END GEMFMT-2720*/
				} else {
					lShipment = lShipments.get(shipmentNumber);
				}

				String lShipmentItemId = lResultSet.getString("shipmentitem_id");
				if (lShipmentItems.get(lShipmentItemId) == null) {
					ShipmentItem lShipmentItem = new ShipmentItem();
					lShipmentItem.setItemId(lResultSet.getString("shipmentitem_id"));
					lShipmentItem.setOrder_item_id(lResultSet.getString("order_item_id"));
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
					lShipmentItem.setShipmentNumber(lResultSet.getString("shipment_number"));
					lShipmentItem.setHSNCode(lResultSet.getString("HSNCode"));
					lShipmentItem.setCGST(lResultSet.getBigDecimal("CGST"));
					lShipmentItem.setSGST(lResultSet.getBigDecimal("SGST"));
					lShipmentItem.setB_sgst(lResultSet.getBigDecimal("b_sgst"));
					lShipmentItem.setB_igst(lResultSet.getBigDecimal("b_igst"));
					lShipmentItem.setB_utgst(lResultSet.getBigDecimal("b_utgst"));
					lShipmentItem.setTotalGST(lResultSet.getBigDecimal("totalGST"));
					lShipmentItem.setCESS(lResultSet.getBigDecimal("CESS"));
					lShipmentItem.setFreight(new Freight());
					lShipmentItem.getFreight().setTotalValue(lResultSet.getBigDecimal("total_freight_value"));
					lShipmentItem.getFreight().setCGST(lResultSet.getBigDecimal("freight_CGST"));
					lShipmentItem.getFreight().setSGST_UGST_IGST(lResultSet.getBigDecimal("freight_SGST_UGST_IGST"));
					lShipmentItem.getFreight().setSGST(lResultSet.getBigDecimal("SGST"));
					lShipmentItem.getFreight().setIGST(lResultSet.getBigDecimal("freight_igst"));
					lShipmentItem.getFreight().setUTGST(lResultSet.getBigDecimal("freight_utgst"));
					lShipmentItem.getFreight().setSGST(lResultSet.getBigDecimal("freight_sgst"));
					lShipmentItem.getFreight().setCESS(lResultSet.getBigDecimal("freight_CESS"));
					lShipmentItem.getFreight().setGST(lResultSet.getBigDecimal("freight_GST"));
					lShipmentItem.getFreight().setValue(lResultSet.getBigDecimal("frieghtValue"));
					lShipmentItem.getFreight().setCurrency(lResultSet.getString("frieghtCurrency"));
					if ((lOrder.getFreightChargesLimit().getValue().compareTo(lZeroBigDecimal)) > 0) {
						if (lResultSet.getBigDecimal("frieghtValue") != null)
							lOrder.setRemainingFreightChargesLimit(lOrder.getRemainingFreightChargesLimit()
									.subtract(lResultSet.getBigDecimal("frieghtValue"))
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
						Date lExpectedDeliveryDate = lResultSet.getTimestamp("expected_delivery_date");
						if (lExpectedDeliveryDate != null
								&& lExpectedDeliveryDate.compareTo(lMaxExpectedDeliveryDate) > 0) {
							lMaxExpectedDeliveryDate = lExpectedDeliveryDate;
						}
					} else {
						lMaxExpectedDeliveryDate = lResultSet.getTimestamp("expected_delivery_date");
					}
					if (null != lOrderCreatedOn) {
						lShipmentItem.setDisplayStaggeredDelivery(
								lOrderCreatedOn.compareTo(lStaggeredDeliveryCutOffDate) >= 0);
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
					if (StringUtils.isNotBlank(lResultSet.getString("shipmentItemRejectedQty"))) {
						lShipmentItem.setRejectedQty(lResultSet.getBigDecimal("shipmentItemRejectedQty"));
						if (lResultSet.getBigDecimal("shipmentItemRejectedQty").compareTo(lZeroBigDecimal) == 1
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
							|| lShipment.getWfStatus().equalsIgnoreCase("ShipmentAccepted")) {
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
						if (!StringUtils.isNotBlank(lResultSet.getString("replacement_qty"))
								|| lResultSet.getBigDecimal("replacement_qty").compareTo(lZeroBigDecimal) == 0) {
							BigDecimal generatedReplacementInvoiceQty = getTotalInvoiceTypeQtyShipped(
									lShipment.getNumber(), lShipmentItem.getOrder_item_id(), "REPLACEMENT");
							notReceivedQty = notReceivedQty.subtract(generatedReplacementInvoiceQty);
						}
					}
					totalPendingReplacementQty = totalPendingReplacementQty.add(notReceivedQty);
					if (StringUtils.isNotBlank(lResultSet.getString("replacement_qty"))) {
						lShipmentItem.setReplacementQty(lResultSet.getBigDecimal("replacement_qty"));
						if (lResultSet.getBigDecimal("replacement_qty").compareTo(lZeroBigDecimal) == 1) {
							BigDecimal totalReplacementQty = getTotalInvoiceTypeQtyShipped(lShipment.getNumber(),
									lShipmentItem.getOrder_item_id(), "REPLACEMENT");
							BigDecimal remainingReplQty = lResultSet.getBigDecimal("replacement_qty")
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
					if (StringUtils.isNotBlank(lResultSet.getString("rectification_qty"))) {
						lShipmentItem.setRectificationQty(lResultSet.getBigDecimal("rectification_qty"));
						if (lResultSet.getBigDecimal("rectification_qty").compareTo(lZeroBigDecimal) == 1) {
							BigDecimal totalRectifQty = getTotalInvoiceTypeQtyShipped(lShipment.getNumber(),
									lShipmentItem.getOrder_item_id(), "RECTIFICATION");
							BigDecimal remainingRectifQty = lResultSet.getBigDecimal("rectification_qty")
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
					lShipmentItem.setRemarks(lResultSet.getString("remarks"));
					lShipmentItem.setAgency_name(lResultSet.getString("agency_name"));
					lShipmentItem.setDate_of_inspection(lResultSet.getTimestamp("date_of_inspection"));
					lShipmentItem.setInspection_cert_no(lResultSet.getString("inspection_cert_no"));
					lShipmentItem.setInspected_by(lResultSet.getString("inspected_by"));
					lShipmentItem.setExpected_delivery_date(lResultSet.getTimestamp("expected_delivery_date"));
					lShipmentItem.setOffering_type(lResultSet.getString("shipmentItemOfferingType"));
					if (lResultSet.getString("shipment_item_service_params") != null)
						lShipmentItem.setService_params(
								new JsonParser().parse(lResultSet.getString("shipment_item_service_params")));
					lShipmentItem.setRate_sheet_item_id(lResultSet.getString("shipmentitem_rate_sheet_item_id"));
					lShipmentItem.setAdditionalDetails(lResultSet.getString("shipmentitem_additional_details"));
					if (StringUtils.isNotBlank(lShipmentItem.getAdditionalDetails())) {
						JSONObject additionalDetails = new JSONObject(lShipmentItem.getAdditionalDetails());
						lShipmentItem.setShipmentItemId(additionalDetails.optString("shipmentItemId"));
						if (additionalDetails.has("total_base_cost")) {
							Amount lTotalBaseCost = new Amount();
							lTotalBaseCost.setValue(new BigDecimal(
									additionalDetails.getJSONObject("total_base_cost").getDouble("value")));
							lTotalBaseCost.setCurrency(
									additionalDetails.getJSONObject("total_base_cost").getString("currency"));
							lShipmentItem.setTotalBaseCost(lTotalBaseCost);
						}
						
						if (additionalDetails.has("addon_price"))
							lShipmentItem.setAddonPrice(
									new JsonParser().parse(additionalDetails.optString("addon_price", "")));
						
						//excessSettlement
						//GEMFMT-2836 Excess Settlement starts
						if (additionalDetails.has("excess_settlement_details")) {
							lShipmentItem.setExcessSettlementDetails(
									new JsonParser().parse(additionalDetails.optString("excess_settlement_details", "")));
						}
						//GEMFMT-2836 Excess Settlement ends
						//excessSettlement
						
						//GEMMISC-3719 STARTS
						if (additionalDetails.has("pf_compliance_enabled")) {
							lShipmentItem.setPfComplianceEnabled(additionalDetails.optBoolean("pf_compliance_enabled", false));
						}

						//GEMMISC-3719 ENDS
					}
					if (StringUtils.isNotBlank(lResultSet.getString("shipment_item_service_accepted_data"))) {
						JSONObject lServiceShipmentItemAcceptedData = new JSONObject(
								lResultSet.getString("shipment_item_service_accepted_data"));
						JSONArray lSlaDeducations = lServiceShipmentItemAcceptedData.getJSONArray(("sla_deductions"));
						if (lSlaDeducations != null && lSlaDeducations.length() > 0) {
							lShipmentItem.setCracSlaDeduction(new JsonParser().parse(lSlaDeducations.toString()));
						}
						JSONArray lNonDeliveryDeductions = lServiceShipmentItemAcceptedData
								.getJSONArray(("service_non_delivery_deduction"));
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
							String lInvoiceFilePath = ConfigReader.getProperty("serverBaseURL") + lShipment.getNumber();
							lShipment.setInvoiceFileName(lInvoiceFilePath);
							lConsignee.addShipment(lShipment);
						}
					}
					if ((lShipment.getWfStage().equalsIgnoreCase(WfStageConstants.SHIPMENT_ACCEPTED)
							|| lShipment.getWfStage().equalsIgnoreCase(WfStageConstants.SHIPMENT_PAID)
							|| lShipment.getWfStage().equalsIgnoreCase(WfStageConstants.SHIPMENT_COMPLETED))
							&& StringUtils.isNotBlank(lShipment.getAdditionalDetails())) {
						JSONObject lAdditionalDetails = new JSONObject(lShipment.getAdditionalDetails());
						String lPaymentRequestStatus = lAdditionalDetails.optString("payement_request_status", "");
						if (lPaymentRequestStatus.equalsIgnoreCase("") || (StringUtils.isNotBlank(lPaymentRequestStatus)
								&& lPaymentRequestStatus.equalsIgnoreCase("rejected"))) {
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
				//GEMPRODSUP-11897-revenue	
				lOrder.setDisplayGenerateInvoiceText(lOrderCreatedOn.compareTo(lInvoiceCutOffDate) >= 0);
				if (lOrder.getWfStatus().equals(WorkflowConstants.ORDER_STATUS_WAITING_FOR_PAYMENT_CONFERMATION)) {
					lOrder.setNewEinvoice(new RevenueServiceImpl().isNewEinvoiceApplicable(lOrder.getNumber(),
						lEInvoiceCutOffDate.toString()));
				} else {
					lOrder.setNewEinvoice(true);
				}
				/*
				if (lOrder.getWfStatus().equals(WorkflowConstants.ORDER_STATUS_WAITING_FOR_PAYMENT_CONFERMATION)) {
					if(lOrderCreatedOn.isBefore(lEInvoiceCutOffDate) 
							|| ( lOrderCreatedOn.isAfter(lEInvoiceCutOffDate) 
									&& lOrderCreatedOn.isBefore(lEInvoiceCutOfEndfDate) ) ) {	
						lOrder.setNewEinvoice(false);
					} else {
						lOrder.setNewEinvoice(true);
					}
				} else {
					lOrder.setNewEinvoice(true);
				}
				*/
				/*
				if(lOrderCreatedOn.isBefore(lEInvoiceCutOffDate) || lOrderCreatedOn.isAfter(lEInvoiceCutOfEndfDate)) {	
					lOrder.setNewEinvoice(false);
					
				} else {
					lOrder.setNewEinvoice(true);
				}
				*/
				
				// END GEMPRODSUP-11897-revenue	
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
		//Start GEMPRODSUP-11897-revenue-policy
		LocalDate lEInvoiceCutOffDate = StringUtils.getDateFromString(ConfigReader.getProperty("EINVOICE_CUT_OFF_DATE"))
				.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
		LocalDate lEInvoiceCutOfEndfDate = StringUtils.getDateFromString(ConfigReader.getProperty("EINVOICE_CUT_OFF_END_DATE"))
				.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
		LocalDate lOrderCreatedOn = null;
		//END GEMPRODSUP-11897-revenue-policy
		
		try {
			lStrBuilderQuery.append("select  A.*,B.*,C.*,D.*,A.additional_details as order_additional_details,A.start_date as order_start_date, A.end_date as order_end_date,A.totalValue as orderTotalValue,A.offering_type as orderOfferingType,B.offering_type as itemOfferingType,"
							+ "A.version as order_version,B.version as order_item_version,A.totalCurrency as orderTotalCurrency,B.totalValue as itemTotalValue,B.totalCurrency as itemTotalCurrency,"
							+ "B.quantity as itemQuantity,(select count(*) as total_no_consignee from consignee where contract_number=A.contract_number) as total_no_consignee"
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
				String lOrderNumber = lResultSet.getString("contract_number");
				if(lOrders.get(lOrderNumber) == null){
					lOrder = new Order();
					lOrder.setNumber(lResultSet.getString("contract_number"));
					lOrder.setContract(new Contract());
					lOrder.getContract().setNumber(lResultSet.getString("contract_number"));
					lOrder.getContract().setEncodedNumber(EncryptionUtility.doBase64Encode(AESUtility
							.doEncrypt(lOrderNumber, ConfigReader.getProperty("CONTRACT_DOWNLOAD_SECRET_KEY"))));
					lOrder.getContract().setStart_date(lResultSet.getTimestamp("order_start_date"));
					lOrder.getContract().setEnd_date(lResultSet.getTimestamp("order_end_date"));
					lOrder.setConfirmedAt(lResultSet.getTimestamp("confirmed_at"));
					lOrder.setStatus(lResultSet.getString("status"));
					lOrder.setEmail(lResultSet.getString("email"));
					lOrder.setMaxDeliveryDate(lResultSet.getDate("maxDeliveryDate"));
					lOrder.setpurchaseMessages(
							StringUtils.getListFrmComaSepString(lResultSet.getString("purchaseMessages")));
					lOrder.setPhoneNumber(lResultSet.getInt("phoneNumber"));
					lOrder.setPromotionAmount(new Amount());
					lOrder.getPromotionAmount().setValue((lResultSet.getBigDecimal("promotionAmountValue")));
					lOrder.getPromotionAmount().setCurrency(lResultSet.getString("promotionAmountCurrency"));
					lOrder.setSiteStatus(lResultSet.getString("siteStatus"));
					lOrder.setSubscriptionPaymentPurchase(
							new Boolean(lResultSet.getString("isSubscriptionPaymentPurchase")));
					lOrder.setInstructions(lResultSet.getString("instructions"));
					lOrder.setTotal(new Amount());
					lOrder.getTotal().setValue(lResultSet.getBigDecimal("orderTotalValue"));
					lOrder.getTotal().setCurrency(lResultSet.getString("orderTotalCurrency"));
					lOrder.setMinDeliveryDate(lResultSet.getDate("minDeliveryDate"));
					lOrder.setDeliveryDate(lResultSet.getDate("deliveryDate"));
					lOrder.setPaymentMethodsUsed(
							StringUtils.getListFrmComaSepString(lResultSet.getString("paymentMethodsUsed")));
					lOrder.setShippingCharge(new Amount());
					lOrder.getShippingCharge().setValue(lResultSet.getBigDecimal("shippingChargeValue"));
					lOrder.getShippingCharge().setCurrency(lResultSet.getString("shippingChargeCurrency"));
					lOrder.setTotalQuantity(0);
					lOrder.setBuying_mode(lResultSet.getString("buying_mode"));
					lOrder.setPanNumber(lResultSet.getString("pan_number"));
					lOrder.setComments(lResultSet.getString("comments"));
					lOrder.setDemandId(lResultSet.getString("demandId"));
					lOrder.setDemandNo(lResultSet.getString("demandNo"));
					lOrder.setDdoId(lResultSet.getInt("ddoId"));
					lOrder.setDdoCode(lResultSet.getString("ddoCode"));
					lOrder.setPurchaseId(lResultSet.getInt("purchaseId"));
					lOrder.setPayAuthorityId(lResultSet.getInt("payAuthorityId"));
					lOrder.setPaymentFlag(lResultSet.getInt("paymentFlag"));
					lOrder.setAcceptanceDate(lResultSet.getDate("acceptanceDate"));
					lOrder.setExpireDate(lResultSet.getDate("expireDate"));
					lOrder.setExtensionDate(lResultSet.getDate("extensionDate"));
					lOrder.setRejectionDate(lResultSet.getDate("rejectedDate"));
					lOrder.setRejectionReason(lResultSet.getString("rejectedReason"));
					lOrder.setWfStage(lResultSet.getString("wfStage"));
					lOrder.setWfStatus(lResultSet.getString("wfStatus"));
					if (StringUtils.isNotBlank(lResultSet.getString("wfAction")))
						lOrder.setWfAction(lResultSet.getString("wfAction"));
					else
						lOrder.setWfAction("-1");
					lOrder.setStageCaption(lResultSet.getString("stageCaption"));
					lOrder.setStatusCaption(lResultSet.getString("statusCaption"));
					lOrder.setProject(lResultSet.getString("project"));
					lOrder.setCreateOn(lResultSet.getTimestamp("createOn"));
					lOrder.setLastUpdatedOn(lResultSet.getTimestamp("lastUpdatedOn"));
					lOrder.setMakerId(lResultSet.getString("makerId"));
					lOrder.setCheckerId(lResultSet.getString("checkerId"));
					lOrder.setNoOfConsignees(lResultSet.getString("total_no_consignee"));
					lOrder.setOffering_type(lResultSet.getString("orderOfferingType"));
					lOrder.setVersion(lResultSet.getString("order_version"));
					lOrder.setPaymentId(lResultSet.getString("payment_id"));
					lOrder.setPaymentTransactionCharge(lResultSet.getBigDecimal("payment_transaction_charges"));
					if (lResultSet.getString("tender_details") != null) {
						lOrder.setTender_details(new JsonParser().parse(lResultSet.getString("tender_details")));
					}
					String lAmendmentPurchaseNumber = lResultSet.getString("amended_purchase_number");
					lOrder.setAmendment(new Amendment());
					lOrder.getAmendment().setAmended_purchase_number(lAmendmentPurchaseNumber);
					lOrder.getAmendment().setEncodedNumber(EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(
							lAmendmentPurchaseNumber, ConfigReader.getProperty("CONTRACT_DOWNLOAD_SECRET_KEY"))));
					lOrder.getAmendment().setOriginalContractUrl(lResultSet.getString("original_contract_url"));
					lOrder.getAmendment().setAmendment_type(lResultSet.getString("amendment_type"));
					lOrder.setFreightChargesLimit(new Amount());
					lOrder.getFreightChargesLimit().setValue(lResultSet.getBigDecimal("freightChargeslimitValue"));
					lOrder.getFreightChargesLimit().setCurrency(lResultSet.getString("freightChargeslimitCurrency"));
					String lTransactionCutChargeLimit = ConfigReader.getProperty("transactionCutChargeLimit");
					if (lOrder.getTotal().getValue().compareTo(new BigDecimal(lTransactionCutChargeLimit)) == 1) {
						lOrder.setRemainingExpireDuration("-1");
					} else {
						if(null != lOrder.getCreateOn()) {
							lOrder.setRemainingExpireDuration(this.getRemainingHoursByDate(lOrder.getCreateOn(), lResultSet.getString("scope_of_work_document_for_lumpsum_amendment")));
						}
					}
					lOrder.setIsSlabWiseTcApplicable(lResultSet.getString("is_slab_wise_tc_applicable"));
					lOrder.setNewContractEndDate((lResultSet.getTimestamp("new_contract_end_date")));
					lOrder.setIsSellerAmcPending(
							(boolean) new RevenueServiceImpl()
									.isSellerAmcPending(lOrder.getPanNumber(),
											DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn()))
									.get("result") ? "YES" : "NO");
					//GEMPRODSUP-11897-AutoEinvoice-revenue-policy
					lOrder.setAdditionalDetails(lResultSet.getString("additional_details"));
					
					
					lOrder.setBuyerCancellationrequestDate((lResultSet.getTimestamp("cancellation_request_by_buyer_date")));
					lOrder.setSellerPartialCancellationRequestDate((lResultSet.getTimestamp("partial_cancellation_request_by_seller_date")));
					if (StringUtils.isNotBlank(lResultSet.getString("additional_details"))) {
						JSONObject lOrderAdditionalDetails = new JSONObject(lResultSet.getString("additional_details"));
						if(lOrderAdditionalDetails.has("isEinvoiceGenerated")) {
							lOrder.setEinvoiceGenerated(lOrderAdditionalDetails.optBoolean("isEinvoiceGenerated", false));
							LoggerUtility.printDebugLog(LOGGER, "Inside FetchordersFromDB isEinvoiceGenerated true  ::lOrder :: %s", lOrder.isEinvoiceGenerated());
						}
						else {
							lOrder.setEinvoiceGenerated(false);
							LoggerUtility.printDebugLog(LOGGER, "Inside FetchordersFromDB isEinvoiceGenerated false  ::lOrder :: %s", lOrder.isEinvoiceGenerated());
						}
						LoggerUtility.printDebugLog(LOGGER, " FetchordersFromDB outside if else isEinvoiceGenerated  ::lOrder :: %s", lOrder);
					}
					if(null != lOrder.getCreateOn()) {
						//GEMFMT-2746
						lOrderCreatedOn = lOrder.getCreateOn().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
						if (lOrder.getWfStatus().equals(WorkflowConstants.ORDER_STATUS_WAITING_FOR_PAYMENT_CONFERMATION)) {
							lOrder.setNewEinvoice(new RevenueServiceImpl().isNewEinvoiceApplicable(lOrder.getNumber(),
								lEInvoiceCutOffDate.toString()));
						} else {
							lOrder.setNewEinvoice(true);
						}
						/*
						if (lOrderCreatedOn.isBefore(lEInvoiceCutOffDate)
								|| lOrderCreatedOn.isAfter(lEInvoiceCutOfEndfDate)) {
							lOrder.setNewEinvoice(false);

						} else {
							lOrder.setNewEinvoice(true);
						}
						*/
						
					}
                   //start changes GeMPRODSUP-831 GST capture
					
					if(lResultSet.getString("is_gstamt_entered")!="True") {
						
						JSONObject lOrderList = getGSTData(lResultSet.getString("contract_number"));
						if(lOrderList.has("contract_number")) {
							lOrder.setGSTAMTEntered("True");
						}
						else {
							lOrder.setGSTAMTEntered("False");
						}
						
					}
					
					else {
						lOrder.setGSTAMTEntered(lResultSet.getString("is_gstamt_entered"));
					}

					//end changes GeMPRODSUP-831 GST capture
					
					//start changes for sahay
					if(StringUtils.isNotBlank(lResultSet.getString("payment_authority_details"))) {
						lOrder.setPayment_authority_details(new JsonParser().parse(lResultSet.getString("payment_authority_details")));
						
					}
					//End changes for sahay
					//558 change
					String ls=lResultSet.getString("scope_of_work_document_for_lumpsum_amendment");
					if("true".equalsIgnoreCase(ls)) {
						lOrder.setScope_of_work_document_for_lumpsum_amendment("true");
					}
					else {
						lOrder.setScope_of_work_document_for_lumpsum_amendment("false");
					}
					//558 change
					
					Seller lSeller = new Seller();
					lSeller.setArx_seller_id(lResultSet.getString("arx_seller_id"));
					lSeller.setName(lResultSet.getString("seller_name"));
					lSeller.setNickName(lResultSet.getString("seller_nickName"));
					lSeller.setMobile(lResultSet.getString("seller_phone_number"));
					lSeller.setZip(lResultSet.getString("seller_zip"));
					lSeller.setEmail(lResultSet.getString("seller_email"));
					lSeller.setLandline(lResultSet.getString("seller_landline"));
					lSeller.setCountry(lResultSet.getString("seller_country"));
					lSeller.setState(lResultSet.getString("seller_state"));
					lSeller.setAddress(lResultSet.getString("seller_address"));
					lSeller.setLandmark(lResultSet.getString("seller_landmark"));
					lSeller.setCity(lResultSet.getString("seller_city"));
					lSeller.setBankAccountNo(lResultSet.getString("seller_bankAccountNo"));
					lSeller.setIFSCCode(lResultSet.getString("seller_IFSCCode"));
					lSeller.setGSTIN(lResultSet.getString("seller_GSTIN"));
					lSeller.setOrganizationId(lResultSet.getString("organization_id"));
					lOrder.setSeller(lSeller);
					//Start GEMMISC-940 
					if(StringUtils.isNotBlank(lResultSet.getString("registered_gstin")) && StringUtils.isNotBlank(lResultSet.getString("registered_address")) && StringUtils.isNotBlank(lResultSet.getString("selected_registered_address"))) {
						lSeller.setRegistered_gstin(lResultSet.getString("registered_gstin"));
						lSeller.setRegistered_address(lResultSet.getString("registered_address"));
						lSeller.setSelected_registered_address(new JsonParser().parse(lResultSet.getString("selected_registered_address")));	
					}
					//End GEMMISC-940
					
					Buyer lBuyer = new Buyer();
					lBuyer.setBuyerParentId(lResultSet.getString("buyer_parent_id"));
					
					if (!StringUtils.isEmpty(lResultSet.getString("buyer_arx_user_id"))) {
						lBuyer.setArxUserId(EncryptionUtility.doBase64Encode(
								AESUtility.doEncrypt((lResultSet.getString("buyer_arx_user_id")), lFmtSecretKey)));
					}

					lBuyer.setPostId(lResultSet.getString("buyer_post_id"));
					lBuyer.setName(lResultSet.getString("buyer_name"));
					lBuyer.setNickName(lResultSet.getString("buyer_nickName"));

					if (!StringUtils.isEmpty(lResultSet.getString("buyer_phone_number"))) {
						lBuyer.setMobile(EncryptionUtility.doBase64Encode(
								AESUtility.doEncrypt((lResultSet.getString("buyer_phone_number")), lFmtSecretKey)));
					}

					lBuyer.setZip(lResultSet.getString("buyer_zip"));
					lBuyer.setEmail(lResultSet.getString("buyer_email"));
					lBuyer.setLandline(lResultSet.getString("buyer_landline"));
					lBuyer.setCountry(lResultSet.getString("buyer_country"));
					lBuyer.setState(lResultSet.getString("buyer_state"));
					lBuyer.setAddress(lResultSet.getString("buyer_address"));
					lBuyer.setLandmark(lResultSet.getString("buyer_landmark"));
					lBuyer.setCity(lResultSet.getString("buyer_city"));
					lBuyer.setBankAccountNo(lResultSet.getString("buyer_bankAccountNo"));
					lBuyer.setIFSCCode(lResultSet.getString("buyer_IFSCCode"));
					lBuyer.setGstin(lResultSet.getString("buyer_GSTIN"));
					lBuyer.setOrganizationName(lResultSet.getString("buyer_organizationName"));
					lBuyer.setDepartmentName(lResultSet.getString("buyer_departmentName"));
					lBuyer.setBuyerMinistry(lResultSet.getString("buyer_ministry"));
					lBuyer.setBuyerOfficeZone(lResultSet.getString("buyer_office_zone"));
					// Buyer Rating start
					lBuyer.setBuyerRating(new BuyerRating());
					String lColorNumber = lResultSet.getString("crac_70_status");
					lBuyer.getBuyerRating().setColorNumber(lColorNumber);
					String lColorName = StringUtils.getColorByNumber(lColorNumber);
					if (StringUtils.isNotBlank(lColorNumber) && lColorNumber.equals("0"))
						lBuyer.getBuyerRating().setIconRequired(true);
					if(lColorName != null)
					lBuyer.getBuyerRating().setCrac70Status(lColorName);
					else
						lBuyer.getBuyerRating().setCrac70Status(lColorNumber);
					lBuyer.getBuyerRating().setCrac70Count(lResultSet.getString("crac_70_count"));
					lBuyer.setBuyerDesignation(lResultSet.getString("buyer_designation"));
					lOrder.setBuyer(lBuyer);
				} else {
					lOrder = lOrders.get(lOrderNumber);
				}
				String orderItemHashMapKey = lOrderNumber + "-" + lResultSet.getString("id");
				String orderItemId = lResultSet.getString("id");
					if(lOrderItems.get(orderItemHashMapKey) == null){
						OrderItem lOrderItem = new OrderItem();
						lOrderItem.setItemId(lResultSet.getString("id"));
						lOrderItem.setGiftWrap(new Boolean(lResultSet.getString("giftWrap")));
						lOrderItem.setGiftWrapCharge(new Amount());
						lOrderItem.getGiftWrapCharge().setValue(lResultSet.getBigDecimal("giftWrapChargeValue"));
						lOrderItem.getGiftWrapCharge().setCurrency(lResultSet.getString("giftWrapChargeCurrency"));
						lOrderItem.setExternalOrderItemId(lResultSet.getString("externalOrderItemId"));
						lOrderItem.setBagId(lResultSet.getString("bagId"));
						lOrderItem.setTogetherId(lResultSet.getString("togetherId"));
						lOrderItem.setMaxDeliveryDate(lResultSet.getDate("max_delivery_date"));
						lOrderItem.setDeliveryEstimate(lResultSet.getDate("delivery_estimate"));
						lOrderItem.setItemAddedAt(lResultSet.getDate("item_added_at"));
						lOrderItem.setWebSellingPrice(new Amount());
						lOrderItem.getWebSellingPrice().setValue(lResultSet.getBigDecimal("webSellingPriceValue"));
						lOrderItem.getWebSellingPrice().setCurrency(lResultSet.getString("webSellingPriceCurrency"));
						lOrderItem.setQuantity(lResultSet.getLong("quantity"));
						long lOrderQuantity = lOrder.getTotalQuantity();
						lOrderQuantity = lOrderQuantity + lOrderItem.getQuantity();
						lOrder.setTotalQuantity(lOrderQuantity);
						lOrderItem.setPromotions(StringUtils.getListFrmComaSepString(lResultSet.getString("promotions")));
						lOrderItem.setUnitPrice(new Amount());
						lOrderItem.getUnitPrice().setValue(lResultSet.getBigDecimal("unit_price_value"));
						lOrderItem.getUnitPrice().setCurrency(lResultSet.getString("unit_price_currency"));
						lOrderItem.setPromotionAmount(new Amount());
						lOrderItem.getPromotionAmount().setValue((lResultSet.getBigDecimal("promotionAmountValue")));
						lOrderItem.getPromotionAmount().setCurrency(lResultSet.getString("promotionAmountCurrency"));
						lOrderItem.setBuyable(lResultSet.getString("isBuyable"));
						lOrderItem.setTaxCharge(new Amount());
						lOrderItem.getTaxCharge().setValue((lResultSet.getBigDecimal("taxChargeValue")));
						lOrderItem.getTaxCharge().setCurrency(lResultSet.getString("taxChargeCurrency"));
						lOrderItem.setCodAvailable(lResultSet.getString("isCodAvailable"));
						lOrderItem.setGiftMessage(lResultSet.getString("giftMessage"));
						lOrderItem.setSubscribable(new Boolean(lResultSet.getString("subscribable")));
						lOrderItem.setBasePrice(new Amount());
						lOrderItem.getBasePrice().setValue(lResultSet.getBigDecimal("base_price_value"));
						lOrderItem.getBasePrice().setCurrency(lResultSet.getString("base_price_currency"));	
						lOrderItem.setTotal(new Amount());
						lOrderItem.getTotal().setValue((lResultSet.getBigDecimal("itemTotalValue")));
						lOrderItem.getTotal().setCurrency(lResultSet.getString("itemTotalCurrency"));
						lOrderItem.setWarranty(lResultSet.getString("warranty"));
						lOrderItem.setTitle(lResultSet.getString("title"));
						lOrderItem.setVariantId(lResultSet.getString("variant_id"));
						lOrderItem.setMinDeliveryDate(lResultSet.getDate("min_delivery_date"));
						lOrderItem.setDeliveryDate(lResultSet.getDate("delivery_date"));
						lOrderItem.setImageUrl(lResultSet.getString("image_url"));
						lOrderItem.setMaxAllowedQuantity(lResultSet.getInt("maxAllowedQuantity"));
						lOrderItem.setShippingCharge(new Amount());	
						lOrderItem.getShippingCharge().setValue((lResultSet.getBigDecimal("shippingChargeValue")));
						lOrderItem.getShippingCharge().setCurrency(lResultSet.getString("shippingChargeCurrency"));
						lOrderItem.setPrimary(lResultSet.getString("isPrimary"));
						lOrderItem.setVariantStatus(lResultSet.getString("variantStatus"));
						lOrderItem.setCatalogId(lResultSet.getString("catalog_id"));
						lOrderItem.setMinAllowedQuantity(lResultSet.getInt("minAllowedQuantity"));
						if (StringUtils.isNotBlank(lResultSet.getString("dispatchedQty"))) {
							lOrderItem.setDispatchedQuantity(lResultSet.getBigDecimal("dispatchedQty"));
						} else {
							lOrderItem.setDispatchedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
						}
						if (StringUtils.isNotBlank(lResultSet.getString("acceptedQty"))) {
							lOrderItem.setAcceptedQuantity(lResultSet.getBigDecimal("acceptedQty"));
						} else {
							lOrderItem.setAcceptedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
						}
						if (StringUtils.isNotBlank(lResultSet.getString("rejectedQty"))) {
							lOrderItem.setRejectedQuantity(lResultSet.getBigDecimal("rejectedQty"));
						} else {
							lOrderItem.setRejectedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
						}
						if (StringUtils.isNotBlank(lResultSet.getString("receivedQty"))) {
							lOrderItem.setReceivedQuantity(lResultSet.getBigDecimal("receivedQty"));
						} else {
							lOrderItem.setReceivedQuantity(new BigDecimal(WorkflowConstants.GEM_ZERO));
						}
						lOrderItem.setHsn_code(lResultSet.getString("HSNCode"));
						lOrderItem.setPdp_url(lResultSet.getString("PDPUrl"));
						lOrderItem.setOffering_type(lResultSet.getString("itemOfferingType"));
					if (lResultSet.getString("offer_params") != null) {
							lOrderItem.setOffer_params(new JsonParser().parse(lResultSet.getString("offer_params")));
						}
						if (StringUtils.isNotBlank(lResultSet.getString("rate_sheet"))) {
							JSONObject lRateSheetDataJson = new JSONObject(lResultSet.getString("rate_sheet"));
						if (lRateSheetDataJson.has("rate_sheet_items")
								&& lRateSheetDataJson.get("rate_sheet_items") != null
									&& lRateSheetDataJson.getJSONArray("rate_sheet_items").getJSONObject(0).has("values")
								&& lRateSheetDataJson.getJSONArray("rate_sheet_items").getJSONObject(0)
										.getJSONArray("values") != null) {
							JSONArray lValuesJsonArray = lRateSheetDataJson.getJSONArray("rate_sheet_items")
									.getJSONObject(0).getJSONArray("values");
								JSONArray lUpdatedValuesJsonArray = new JSONArray();
								for (int i = 0; i < lValuesJsonArray.length(); i++) {
									JSONObject lFilterJson = lValuesJsonArray.getJSONObject(i);
									if (lFilterJson.has("type") && !lFilterJson.isNull("type") && lFilterJson.has("value")
											&& !lFilterJson.isNull("value")) {
										lUpdatedValuesJsonArray.put(lFilterJson);
									}
								}
								lRateSheetDataJson.getJSONArray("rate_sheet_items").getJSONObject(0).put("values", lUpdatedValuesJsonArray);
							}
							lOrderItem.setRate_sheet(new JsonParser().parse(lRateSheetDataJson.toString()));
						}
						if (lResultSet.getString("search_data") != null) {
							JSONObject lSearchDataJson = new JSONObject(lResultSet.getString("search_data"));
							if (lSearchDataJson.has("service_params") && lSearchDataJson.get("service_params") != null
									&& lSearchDataJson.getJSONObject("service_params").has("filters")
									&& lSearchDataJson.getJSONObject("service_params").getJSONArray("filters") != null) {
								JSONArray lFilterJsonArray = lSearchDataJson.getJSONObject("service_params")
										.getJSONArray("filters");
								JSONArray lUpdatedFilterJsonArray = new JSONArray();
								for (int i = 0; i < lFilterJsonArray.length(); i++) {
									JSONObject lFilterJson = lFilterJsonArray.getJSONObject(i);
									if (lFilterJson.has("type") && !lFilterJson.isNull("type") && lFilterJson.has("values")
											&& !lFilterJson.isNull("values")) {
										lUpdatedFilterJsonArray.put(lFilterJson);
									}
								}
								lSearchDataJson.getJSONObject("service_params").put("filters", lUpdatedFilterJsonArray);
							}
							lOrderItem.setSearch_data(new JsonParser().parse(lSearchDataJson.toString()));
						}
					if (lResultSet.getString("billing_cycle") != null) {
							lOrderItem.setBilling_cycle(lResultSet.getString("billing_cycle"));
						}
					if (lResultSet.getDate("service_start_date") != null) {
							lOrderItem.setService_start_date(lResultSet.getDate("service_start_date"));
						}
					if (lResultSet.getDate("service_end_date") != null) {
							lOrderItem.setService_end_date(lResultSet.getDate("service_end_date"));
						}
						// Add version at order item level
						lOrderItem.setVersion(lResultSet.getString("order_item_version"));
						lOrderItem.setIsFulfilmentRequired(lResultSet.getString("is_fulfilment_required"));
						lOrderItem.setProductCategoryId(lResultSet.getString("product_category_id"));
						lOrderItem.setDecimalQuantityEnabled(lResultSet.getBoolean("is_decimal_qty_enabled"));
						lOrderItem.setFrieght_intensive(lResultSet.getBoolean("frieght_intensive"));
						if (!lOrder.getShowFrieghtItensiveOption() && lOrderItem.isFrieght_intensive()) {
							lOrder.setShowFrieghtItensiveOption(lOrderItem.isFrieght_intensive());
						}
						lOrderItems.put(orderItemHashMapKey, lOrderItem);
						lOrder.addOrderItem(lOrderItem);
					}
					
					lOrders.put(lOrderNumber, lOrder);
			}
			} catch (Exception e) {
			LOGGER.fatal("Exception in fetchOrdersfromDB :: ", e);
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
				LOGGER.fatal("Exception in fetchOrdersfromDB :: ", e);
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
			
			if(pOrder.getFreightIntesive()=="Y") {
				LOGGER.debug("Entering in updateAndRoute freight " + pOrder.getContract().getNumber());
			}
			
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
			response.put("orderNo", pOrder.getNumber());
			
			if(pOrder.getFreightIntesive()=="Y") {
				LOGGER.debug("Entering in updateAndRoute freight response " + response);
			}
			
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
		if(pTotal.split("\\.")[0].length() > 16) {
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
		JSONArray entityDetails = details.getJSONArray("entityDetails");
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
		if (details.has("country")) {
			buyer.setCountry(details.getString("country"));
		}
		
		for (int i = 0; i < entityDetails.length(); i++) {
			JSONObject entity = entityDetails.getJSONObject(i);
			if (entity != null && entity.has("entity")) {
				entities.put(entity.getString("entity"), entity);
				if (entity.has("entityEnv")) {
					JSONObject entityEnv = entity.getJSONObject("entityEnv");
					if (entityEnv.has("ENTITY_TYPE")) {
						if (entityEnv.getString("ENTITY_TYPE") != null
								&& !entityEnv.getString("ENTITY_TYPE").equals("")) {
							if (entityEnv.getString("ENTITY_TYPE").equals("department")) {
								buyer.setDepartmentName(entity.getString("entityDescr"));
							}
							if (entityEnv.getString("ENTITY_TYPE").equals("organization")) {
								buyer.setOrganizationName(entity.getString("entityDescr"));
							}
							if (entityEnv.getString("ENTITY_TYPE").equals("ministry")) {
								buyer.setBuyerMinistry(entity.getString("entityDescr"));
							}
							if (entityEnv.getString("ENTITY_TYPE").equals("org")) {
								buyer.setBuyerOfficeZone(entity.getString("entityDescr"));
							}
							if(entityEnv.getString("ENTITY_TYPE").equals("post")){
								buyer.setBuyerDesignation(entity.getString("entityDescr"));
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
			if (entityDetail != null && entityDetail.has("parentId")) {
				firstParentId = entityDetail.getString("parentId");
				if (firstParentId != null && entities.get(firstParentId) != null) {
					firstParentNode = entities.get(firstParentId);
					if (firstParentNode.has("entityEnv")) {
						firstEntityEnv = firstParentNode.getJSONObject("entityEnv");
						if (firstEntityEnv != null) {
							if (firstEntityEnv.has("streetAddress")) {
								buyer.setAddress(firstEntityEnv.getString("streetAddress"));
							}
							if (firstEntityEnv.has("district")) {
								buyer.setCity(firstEntityEnv.getString("district"));
							}
							if (firstEntityEnv.has("state")) {
								buyer.setState(firstEntityEnv.getString("state"));
							}
							if (firstEntityEnv.has("pinCode")) {
								buyer.setZip(firstEntityEnv.getString("pinCode"));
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
		if (firstEntityEnv != null && firstEntityEnv.has("ENTITY_TYPE")) {
			firstLevelPost = firstEntityEnv.getString("ENTITY_TYPE");
		}
		/*
		 * if ("division".equals(firstLevelPost) && firstParentNode != null) { if
		 * (firstParentNode.has("entityDescr")) {
		 * buyer.setDepartmentName(firstParentNode.getString("entityDescr")); } }
		 */
		if ("org".equals(firstLevelPost)) {
			if (entityDetail != null && entityDetail.has("parentId")) {
				buyer.setBuyerParentId(entityDetail.getString("parentId"));
			}
			// if (firstParentNode != null && firstParentNode.has("entityDescr")) {
			// buyer.setOrganizationName(firstParentNode.getString("entityDescr"));
			// }
		} else {
			if (firstParentNode != null && firstParentNode.has("parentId")) {
				// JSONObject orgDetail = entities.get(firstParentNode.getString("parentId"));
				// if (orgDetail != null && orgDetail.has("entityDescr")) {
				// buyer.setOrganizationName(orgDetail.getString("entityDescr"));
				// }
				if (firstParentNode.has("parentId")) {
					buyer.setBuyerParentId(firstParentNode.getString("parentId"));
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
						
				if (lJsonEntity.has("parentId")) {
					if (lJsonEntity.getString("parentId").equals(WorkflowConstants.SELLER_PARENT_ID)) {
								if(lJsonEntity.has("seqId")){
									seller.setOrganizationId(lJsonEntity.getString("seqId"));
								}
								if(lJsonEntity.has("entityDescr")){
									seller.setOrganizationName(lJsonEntity.getString("entityDescr"));
								}
						if (lJsonEntity.has("entityEnv")) {
									JSONObject entityEnv = lJsonEntity.getJSONObject("entityEnv");
									if(entityEnv.has("COMPANY_PAN_NO")) {
										seller.setPanNumber(entityEnv.getString("COMPANY_PAN_NO"));
									}
									if(entityEnv.has("is_pan_verified")) {
										seller.setIsPanVerified(entityEnv.getString("is_pan_verified"));
									}
							if (entityEnv.has("is_msme_verified")) {
										if(entityEnv.get("is_msme_verified").equals("Yes"))
											seller.setIs_msme_verified(true);
									}
							if (entityEnv.has("is_startup_verified")) {
										if(entityEnv.get("is_startup_verified").equals("Yes"))
											seller.setStartupVerified(true);
									}
							if (entityEnv.has("GSTIN")) {
										seller.setGSTIN(entityEnv.getString("GSTIN"));
									}
							if (entityEnv.has("order_transaction_ebg_enabled")) {
								seller.setOrderTransactionEbgEnabled(
										entityEnv.getString("order_transaction_ebg_enabled"));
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
												
										if (lJsonCompanyAddress.has("typeOfAddress")) {
											if (lFirstBillingAddress == null
													&& lJsonCompanyAddress.getString("typeOfAddress") != null
													&& lJsonCompanyAddress.getString("typeOfAddress").equalsIgnoreCase(
															WorkflowConstants.TYPE_OF_SELLER_ADDRESS_BILLING)) {
														lFirstBillingAddress = lJsonCompanyAddress;
														break;
													}

											if (lFirstRegisteredAddress == null
													&& lJsonCompanyAddress.getString("typeOfAddress") != null
													&& lJsonCompanyAddress.getString("typeOfAddress").equalsIgnoreCase(
															WorkflowConstants.TYPE_OF_SELLER_ADDRESS_REGISTERED))
														lFirstRegisteredAddress = lJsonCompanyAddress;

											if (lFirstAddress == null
													&& lJsonCompanyAddress.getString("typeOfAddress") != null
													&& !lJsonCompanyAddress.getString("typeOfAddress").equalsIgnoreCase(
															WorkflowConstants.TYPE_OF_SELLER_ADDRESS_BILLING)
													&& !lJsonCompanyAddress.getString("typeOfAddress").equalsIgnoreCase(
															WorkflowConstants.TYPE_OF_SELLER_ADDRESS_REGISTERED))
														lFirstAddress = lJsonCompanyAddress;
													
												}			
											}
											if(lFirstBillingAddress != null){
												if(lFirstBillingAddress.has("mobileNo"))
													seller.setMobile(lFirstBillingAddress.getString("mobileNo"));
												if(lFirstBillingAddress.has("emailId"))
													seller.setEmail(lFirstBillingAddress.getString("emailId"));
												if(lFirstBillingAddress.has("state"))
													seller.setState(lFirstBillingAddress.getString("state"));
												if(lFirstBillingAddress.has("roadStreetPost"))
													seller.setAddress(lFirstBillingAddress.getString("roadStreetPost"));
												if(lFirstBillingAddress.has("pinCode"))
													seller.setZip(lFirstBillingAddress.getString("pinCode"));
												if(lFirstBillingAddress.has("townCityDistrict"))
													seller.setCity(lFirstBillingAddress.getString("townCityDistrict"));
												seller.setCountry(" ");
												
											}else if(lFirstRegisteredAddress != null){
												if(lFirstRegisteredAddress.has("mobileNo"))
													seller.setMobile(lFirstRegisteredAddress.getString("mobileNo"));
												if(lFirstRegisteredAddress.has("emailId"))
													seller.setEmail(lFirstRegisteredAddress.getString("emailId"));
												if(lFirstRegisteredAddress.has("state"))
													seller.setState(lFirstRegisteredAddress.getString("state"));
												if(lFirstRegisteredAddress.has("roadStreetPost"))
													seller.setAddress(lFirstRegisteredAddress.getString("roadStreetPost"));
												if(lFirstRegisteredAddress.has("pinCode"))
													seller.setZip(lFirstRegisteredAddress.getString("pinCode"));
												if(lFirstRegisteredAddress.has("townCityDistrict"))
													seller.setCity(lFirstRegisteredAddress.getString("townCityDistrict"));
												seller.setCountry(" ");
											}else if(lFirstAddress !=null){
												if(lFirstAddress.has("mobileNo"))
													seller.setMobile(lFirstAddress.getString("mobileNo"));
												if(lFirstAddress.has("emailId"))
													seller.setEmail(lFirstAddress.getString("emailId"));
												if(lFirstAddress.has("state"))
													seller.setState(lFirstAddress.getString("state"));
												if(lFirstAddress.has("roadStreetPost"))
													seller.setAddress(lFirstAddress.getString("roadStreetPost"));
												if(lFirstAddress.has("pinCode"))
													seller.setZip(lFirstAddress.getString("pinCode"));
												if(lFirstAddress.has("townCityDistrict"))
													seller.setCity(lFirstAddress.getString("townCityDistrict"));
												seller.setCountry(" ");
											}
										}
								if (companyDetails.has("companyBankDetails")) {
									JSONArray lBankDetails = companyDetails.getJSONArray("companyBankDetails");

									for (int m = 0; m < lBankDetails.length(); m++) {
										JSONObject lBankDetail = lBankDetails.getJSONObject(m);

										if (lBankDetail.has("primaryAccount")) {
											if (lBankDetail.getString("primaryAccount").equalsIgnoreCase("true")) {
												if (lBankDetail.has("accountNo") && lBankDetail.has("ifscCode")) {
													seller.setBankAccountNo(lBankDetail.getString("accountNo"));
													seller.setIFSCCode(lBankDetail.getString("ifscCode"));
												}
												break;
											} else {
												if (lBankDetail.has("accountNo") && lBankDetail.has("ifscCode")) {
													seller.setBankAccountNo(lBankDetail.getString("accountNo"));
													seller.setIFSCCode(lBankDetail.getString("ifscCode"));
												}
											}
										}
									}
								} else {
									LOGGER.debug("Company address not found in company details ::  ");
								}
							}

						}
						if (lJsonEntity.has("userDetailList")) {
							for (int k = 0; k < lJsonEntity.getJSONArray("userDetailList").length(); k++) {
								JSONObject lUserDetails = lJsonEntity.getJSONArray("userDetailList").getJSONObject(k);

								if (lUserDetails.has("extraAttribute")) {
									JSONObject lExtraAttribute = lUserDetails.getJSONObject("extraAttribute");
									if (lExtraAttribute.has("u_migrated")) {
										if (lExtraAttribute.getString("u_migrated").equalsIgnoreCase("Y")) {
											if (lUserDetails.has("mobileNumber")) {
												seller.setMobile(lUserDetails.getString("mobileNumber"));
											}
											if (lUserDetails.has("emailAddress")) {
												seller.setEmail(lUserDetails.getString("emailAddress"));
											}
											break;
										}

										else {
											if (lExtraAttribute.has("adminUser")) {
												if (lExtraAttribute.getString("adminUser").equalsIgnoreCase("1")
														|| lExtraAttribute.getString("adminUser")
																.equalsIgnoreCase("Y")) {
													if (lUserDetails.has("mobileNumber")) {
														seller.setMobile(lUserDetails.getString("mobileNumber"));
													}
													if (lUserDetails.has("emailAddress")) {
														seller.setEmail(lUserDetails.getString("emailAddress"));
													}
												}
												break;
											} else {
												if (lUserDetails.has("mobileNumber")) {
													seller.setMobile(lUserDetails.getString("mobileNumber"));
												}
												if (lUserDetails.has("emailAddress")) {
													seller.setEmail(lUserDetails.getString("emailAddress"));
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
			json.put("userId", pUserId);
			long start = System.currentTimeMillis();
			ClientResponse response = WebServiceUtil.getClientResponse(ConfigReader.getProperty("ArxLoggedInUserInfo"),
					json.toString(), MediaType.APPLICATION_JSON);
			long finish = System.currentTimeMillis();
			long timeElapsed = finish - start;
			LOGGER.fatal("ARX : getBuyerDetails : total time taken " + timeElapsed);
			if (response.getStatus() == Status.OK.getStatusCode()) {
				JSONObject responseJson = new JSONObject(response.getEntity(String.class));
				JSONObject statusResponse = (JSONObject) responseJson.get("serviceStatusResponse");
				int responseCode = (Integer) statusResponse.get("responseCode");
				String responseMsg = (String) statusResponse.get("responseMsg");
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
			json.put("userTicket", pUserTicket);
			json.put("entity", ((Seller) lEntity).getCompany_id());
			long start = System.currentTimeMillis();
			ClientResponse response = WebServiceUtil.getClientResponse(
					ConfigReader.getProperty("ARXGetUserDetailByEntity"), json.toString(), MediaType.APPLICATION_JSON);
			long finish = System.currentTimeMillis();
			long timeElapsed = finish - start;
			LOGGER.fatal("ARX : getSellerDetails : total time taken " + timeElapsed);
			if (response.getStatus() == Status.OK.getStatusCode()) {
				JSONObject responseJson = new JSONObject(response.getEntity(String.class));
				JSONObject statusResponse = (JSONObject) responseJson.get("serviceStatusResponse");
				int responseCode = (Integer) statusResponse.get("responseCode");
				String responseMsg = (String) statusResponse.get("responseMsg");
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
	public String getUserTicket() throws UnknownHostException, JSONException, SystemException{
		if(USER_TICKET ==null){
		JSONObject json = new JSONObject();
		json.put("pDtopInfo", InetAddress.getLocalHost().getHostAddress());
		json.put("pUserId", "ARMAAL");
		json.put("gisSessionRequired", true);
		ClientResponse response= WebServiceUtil.getClientResponse(ConfigReader.getProperty("ArxGenerateTicketURL"), json.toString(), MediaType.APPLICATION_JSON);
			if(response.getStatus()==Status.OK.getStatusCode()){
			JSONObject statusResponse=new JSONObject(response.getEntity(String.class));
			JSONObject responseJson=(JSONObject)statusResponse.get("serviceStatusResponse");
			int responseCode= (Integer)responseJson.get("responseCode");
			String responseMessage=(String)responseJson.get("responseMsg");
			if(responseCode==0){
				USER_TICKET=String.valueOf(statusResponse.get("grnTicket"));
			}
			else if(responseCode>0){
				SystemException systemExceptionStatus = new SystemException(String.valueOf(responseCode),responseMessage);//Some errors
				LOGGER.debug("user Ticket Not generated " + systemExceptionStatus);
				throw systemExceptionStatus;
			}
			}else {
				SystemException systemExceptionStatus = new SystemException(String.valueOf(response.getStatus()),response.getClientResponseStatus().getReasonPhrase());//Some errors
				LOGGER.debug("user ticket api returned error " + systemExceptionStatus);
				throw systemExceptionStatus;
			}
		}
		return USER_TICKET;
	}	

	
	
	public void updateOrderTableAudit(Order pOrder) throws SystemException
	{
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try
		{
			
			String queryInsertOrderAudit = QueryHelper.getQueryByName("insert_order_audit") ;
			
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
			if(updateAudit != 1)
			{
				throw new SystemException("","Error in order audit");
			}
		}
		catch(Exception e)
		{
			
			LOGGER.fatal("Unable to add order to Audit ",e);
			throw new SystemException("","Error in order audit");
		}finally{
			
			if(lmDataAccessObject.getConnection() != null){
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
	        if(pAmount != null && pAmount.getValue() != null){
	        	jsonAmount.addProperty("value", pAmount.getValue().toString());
	        	jsonAmount.addProperty("currency", pAmount.getCurrency());
	        }
	        else{
	        	jsonAmount.addProperty("value", "0.0");	        		
	        	jsonAmount.addProperty("currency", "INR");	        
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

			int lLogId = lmDataAccessObject.executeUpdateWithAutoGeneratedKeys(queryServiceLogCreation, serviceLogParams);

			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Log Saved Successfully");
			lResponse.put("service_log_id", lLogId);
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
			lUpdateQueryServiceLogConsigneeData.append("consignee_approved_data = ?, consignee_comments = ?, approvedDate= ?, is_delivered = ?, ");
			lUpdateQueryServiceLogConsigneeData.append("sla_required = ?, sla_clause_id = ?, sla_instance = ?, sla_amount = ?, crac_deduction_amount = ? ");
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
					lQueryParams.add("false"); // add sla_required
				if(StringUtils.isNotBlank(lServiceLog.getSla_clause_id()))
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

			int[] lRowCounts = lAccessObject.batchExecution(lUpdateQueryServiceLogConsigneeData.toString(), lQueryParamsList);
			for (int i = 0; i < lRowCounts.length; i++)
				if (lRowCounts[i] != 1)
					throw new SystemException("922","");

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
				exceptionJsonObject.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input");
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
			lResponse.put("aggregate_cycle_id", lAggregateCycleId);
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
			if (pConsumableData.has("consumable_unit_fields")) {
				consumable_unit_fields = pConsumableData.getString("consumable_unit_fields");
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
			LOGGER.fatal("Invalid input OrderItem id or Consignee arx id");
			try {
				LOGGER.fatal("Invalid input OrderItem id or Consignee arx id");
				exceptionJsonObject.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				exceptionJsonObject.put(WorkflowConstants.RESPONSE_MESSAGE,
						"Invalid input OrderItem id or Consignee arx id");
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
				LOGGER.fatal("Data not found for this input");
				try {
					LOGGER.fatal("Data not found for this input");
					exceptionJsonObject.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					exceptionJsonObject.put(WorkflowConstants.RESPONSE_MESSAGE, "Data not found for this input");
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
				if(lBuyerResultSet == null) {
					lPreparedStatement = lConnection.prepareStatement(lBuyerData);
					lPreparedStatement.setString(1, lResultSet.getString("contract_number"));
					lBuyerResultSet = lPreparedStatement.executeQuery();
					if(lBuyerResultSet != null) {
						lBuyerResultSet.next();
						lBuyerMinistry = lBuyerResultSet.getString("buyer_ministry");
					}
				}
				serviceBillingCycle = new ServiceBillingCycle();
				int lNoOfRecords = -1;
				int lTotalNoOfRecords = -1;
				String lAggregateCountQuery = QueryHelper
						.getQueryByName("select_aggregate_cycle_count_by_billing_cycle");
				List<String> lAggregateInputParamas = new ArrayList<>();
				lAggregateInputParamas.add(String.valueOf(lResultSet.getInt("billing_cycle_id")));
				lAggregateInputParamas.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_DRAFT);
				lAggregateInputParamas.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_WAITING_FOR_LOGSHEET_UPLOAD);
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lAggregateDataList = lmDataAccessObject.fetchValues(lAggregateCountQuery,
						lAggregateInputParamas);
				if (StringUtils.isNotEmpty(lAggregateDataList) && lAggregateDataList.get(0) != null) {
					lNoOfRecords = Integer.valueOf(lAggregateDataList.get(0).get("totalNoOfRecords").toString());
				}
				if (lNoOfRecords > 0) {
					serviceBillingCycle.setInvoiceGenerate(false);
				} else {
					String lCountQuery = QueryHelper
							.getQueryByName("select_aggregate_cycle_count_by_billing_cycle_number");
					List<String> lInputParamas = new ArrayList<>();
					lInputParamas.add(String.valueOf(lResultSet.getInt("billing_cycle_id")));
					lInputParamas.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_CONSIGNEE_APPROVED);
					List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lCountQuery,
							lInputParamas);
					if (StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null) {
						lTotalNoOfRecords = Integer.valueOf(lDataList.get(0).get("totalNoOfRecords").toString());
					}
					if (lTotalNoOfRecords > 0) {
						Calendar cal = Calendar.getInstance();
						cal.setTime(lResultSet.getTimestamp("billing_cycle_end_date"));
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
				serviceBillingCycle.setBilling_cycle_id(lResultSet.getInt("billing_cycle_id"));
				serviceBillingCycle.setBilling_cycle_number(lResultSet.getInt("billing_cycle_number"));
				serviceBillingCycle.setBilling_cycle_start_date(lResultSet.getTimestamp("billing_cycle_start_date"));
				serviceBillingCycle.setBilling_cycle_end_date(lResultSet.getTimestamp("billing_cycle_end_date"));
				serviceBillingCycle.setBilling_frequency_value(lResultSet.getInt("billing_frequency_value"));
				serviceBillingCycle.setBilling_frequency_unit(lResultSet.getString("billing_frequency_unit"));
				serviceBillingCycle.setBilling_status(lResultSet.getString("billing_status"));
				serviceBillingCycle.setBilling_cycle_seller_data(lResultSet.getString("billing_cycle_seller_data"));
				if (StringUtils.isNotBlank(lResultSet.getString("wf_stage")) && (lResultSet.getString("wf_stage")
						.equalsIgnoreCase(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_INVOICE_GENERATED)
						|| lResultSet.getString("wf_stage")
								.equalsIgnoreCase(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_CRAC_GENERATED)
						|| lResultSet.getString("wf_stage")
								.equalsIgnoreCase(WorkflowConstants.SERVICE_BILLING_CYCLE_STAUTS_INVOICE_PAID))) {
					serviceBillingCycle.setCrac_deduction_amount(new Amount());
					if (StringUtils.isNotBlank(lResultSet.getString("crac_deduction_amount_value"))) {
						serviceBillingCycle.getCrac_deduction_amount()
								.setValue(new BigDecimal(lResultSet.getString("crac_deduction_amount_value")));
					} else {
						serviceBillingCycle.getCrac_deduction_amount()
								.setValue(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					if (StringUtils.isNotBlank(lResultSet.getString("crac_deduction_amount_currency"))) {
						serviceBillingCycle.getCrac_deduction_amount()
								.setCurrency(lResultSet.getString("crac_deduction_amount_currency"));
					} else {
						serviceBillingCycle.getCrac_deduction_amount().setCurrency("INR");
					}
					serviceBillingCycle.setSla_deduction_amount(new Amount());
					if (StringUtils.isNotBlank(lResultSet.getString("sla_deduction_amount_value"))) {
						serviceBillingCycle.getSla_deduction_amount()
								.setValue(new BigDecimal(lResultSet.getString("sla_deduction_amount_value")));
					} else {
						serviceBillingCycle.getSla_deduction_amount()
								.setValue(new BigDecimal(WorkflowConstants.GEM_ZERO));
					}
					if (StringUtils.isNotBlank(lResultSet.getString("sla_deduction_amount_currency"))) {
						serviceBillingCycle.getSla_deduction_amount()
								.setCurrency(lResultSet.getString("sla_deduction_amount_currency"));
					} else {
						serviceBillingCycle.getSla_deduction_amount().setCurrency("INR");
					}
					String lProRataAdditionalDetailsStr = lResultSet.getString("additional_details");
					if (StringUtils.isNotBlank(lProRataAdditionalDetailsStr)) {
						JSONObject additionalDetails = new JSONObject(lProRataAdditionalDetailsStr);
						String isEsignDone = additionalDetails.optString("is_esign_done");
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
								.setPro_rata(new ProRata(new BigDecimal(lResultSet.getString("pro_rata_amount_value")),
										new BigDecimal(lResultSet.getString("pro_rata_amount_value")),
										new BigDecimal(lResultSet.getString("pro_rata_GST_value")),
										new BigDecimal(lResultSet.getString("pro_rata_CESS_value")),
										new BigDecimal(lResultSet.getString("pro_rata_CGST_value")),
										new BigDecimal(lResultSet.getString("pro_rata_SGST_value")),
										new BigDecimal(WorkflowConstants.GEM_ZERO),
										new BigDecimal(lResultSet.getString("pro_rata_IGST_value")),
										lResultSet.getString("pro_rata_amount_currency"),
										new BigDecimal(lAdditionalDetails.getString("taxable_amount") != null
												? lAdditionalDetails.getString("taxable_amount")
												: ""),
										new BigDecimal(lAdditionalDetails.getString("taxable_rate") != null
												? lAdditionalDetails.getString("taxable_rate")
												: ""),
										new BigDecimal(lAdditionalDetails.getString("cess_rate") != null
												? lAdditionalDetails.getString("cess_rate")
												: ""),
										new BigDecimal(lAdditionalDetails.getString("cess_per_quantum") != null
												? lAdditionalDetails.getString("cess_per_quantum")
												: ""),
										new BigDecimal(lAdditionalDetails.getString("rounding_off") != null
												? lAdditionalDetails.getString("rounding_off")
												: ""),
										lAdditionalDetails.optString("sac_code", ""),
										new BigDecimal(lAdditionalDetails.optString("cess_amount", "0.00"))));
					} else {
						serviceBillingCycle
								.setPro_rata(new ProRata(new BigDecimal(lResultSet.getString("pro_rata_amount_value")),
										new BigDecimal(lResultSet.getString("pro_rata_amount_value")),
										new BigDecimal(lResultSet.getString("pro_rata_GST_value")),
										new BigDecimal(lResultSet.getString("pro_rata_CESS_value")),
										new BigDecimal(lResultSet.getString("pro_rata_CGST_value")),
										new BigDecimal(lResultSet.getString("pro_rata_SGST_value")),
										new BigDecimal(WorkflowConstants.GEM_ZERO),
										new BigDecimal(lResultSet.getString("pro_rata_IGST_value")),
										lResultSet.getString("pro_rata_amount_currency")));
					}
				}
				serviceBillingCycle.setWfStage(lResultSet.getString("wf_stage"));
				serviceBillingCycle.setWfStatus(lResultSet.getString("wf_status"));
				serviceBillingCycle.setStageCaption(lResultSet.getString("stage_caption"));
				serviceBillingCycle.setStatusCaption(lResultSet.getString("status_caption"));
				serviceBillingCycle.setInvoice_date(lResultSet.getTimestamp("invoice_date"));
				if (serviceBillingCycle.getInvoice_date() != null && serviceBillingCycle.getInvoice_date().toInstant()
						.atZone(ZoneId.systemDefault()).toLocalDate().compareTo(lInvoiceEncryptionCutOffDate) >= 0) {
					serviceBillingCycle.setDisplayEncryptedBillingCycleId(Boolean.TRUE);
					serviceBillingCycle.setEncryptedBillingCycleId(EncryptionUtility.doBase64Encode(
							AESUtility.doEncrypt(String.valueOf(serviceBillingCycle.getBilling_cycle_id()),
									ConfigReader.getProperty("FMT_SECRET_KEY"))));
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
			if (pConsumer.equalsIgnoreCase("seller")) {
				lPreparedStatement = lConnection.prepareStatement(billingCycleQueryForSeller);
				lPreparedStatement.setString(1, pBillingCycleId);
			} else if (pConsumer.equalsIgnoreCase("consignee")) {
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
				serviceAggregateCycle.setAggregate_cycle_id(lResultSet.getInt("aggregate_cycle_id"));
				serviceAggregateCycle.setContract_number(lResultSet.getString("contract_number"));
				serviceAggregateCycle.setOrder_item_id(lResultSet.getString("order_item_id"));
				serviceAggregateCycle.setConsignee_arx_id(lResultSet.getString("consignee_arx_id"));
				// serviceAggregateCycle.setConsignee_post_id(lResultSet.getString("consignee_post_id"));
				serviceAggregateCycle.setAggregate_cycle_number(lResultSet.getInt("aggregate_cycle_number"));
				serviceAggregateCycle.setAggregate_frequency_value(lResultSet.getInt("aggregate_frequency_value"));
				serviceAggregateCycle.setAggregate_frequency_unit(lResultSet.getString("aggregate_frequency_unit"));
				serviceAggregateCycle.setBilling_cycle_id(lResultSet.getInt("billing_cycle_id"));
				serviceAggregateCycle
						.setAggregate_cycle_start_date(lResultSet.getTimestamp("aggregate_cycle_start_date"));
				serviceAggregateCycle.setAggregate_cycle_end_date(lResultSet.getTimestamp("aggregate_cycle_end_date"));
				serviceAggregateCycle
						.setAggregate_cycle_seller_data(lResultSet.getString("aggregate_cycle_seller_data"));
				serviceAggregateCycle
						.setAggregate_cycle_approved_data(lResultSet.getString("aggregate_cycle_approved_data"));
				serviceAggregateCycle.setWfStatus(lResultSet.getString("wfStatus"));
				serviceAggregateCycle.setSeller_comments(lResultSet.getString("seller_comments"));
				serviceAggregateCycle.setConsignee_comments(lResultSet.getString("consignee_comments"));
				serviceAggregateCycle.setCrac_deduction_amount(lResultSet.getBigDecimal("crac_deduction_amount") != null
						? lResultSet.getBigDecimal("crac_deduction_amount")
						: new BigDecimal(WorkflowConstants.GEM_ZERO));
				serviceAggregateCycle.setServiceLogsheetPath(lResultSet.getString("service_logsheet_path"));
				serviceAggregateCycle.setServiceLogsheetName(lResultSet.getString("service_logsheet_name"));
				serviceAggregateCycle.setEncryptedAggregateCycleId((EncryptionUtility.doBase64Encode(
						AESUtility.doEncrypt(String.valueOf(serviceAggregateCycle.getAggregate_cycle_id()),
								ConfigReader.getProperty("FMT_SECRET_KEY")))));
				IServicesService lIServicesService = new ServicesServiceImpl();
				BigDecimal lCracCapping = lIServicesService.getCracCappingAmount(
						serviceAggregateCycle.getContract_number(), serviceAggregateCycle.getConsignee_arx_id(),
						serviceAggregateCycle.getOrder_item_id());
				serviceAggregateCycle.setCrac_capping(lCracCapping);
				JSONObject lDeductionAmountJson = lIServicesService.getDeductionAmount(
						serviceAggregateCycle.getContract_number(), serviceAggregateCycle.getConsignee_arx_id(),
						serviceAggregateCycle.getOrder_item_id());
				serviceAggregateCycle.setCrac_deduction_total_amount(
						new BigDecimal(lDeductionAmountJson.getString("crac_deduction_total_amount")));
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
			if (!lLogCycleJson.has("aggregate_cycle_id")) {
				LOGGER.fatal("aggregate_cycle_id does not exist");
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "aggregate_cycle_id does not exist");
			} else if (lLogCycleJson.has("aggregate_cycle_id") && StringUtils.isEmpty(lLogCycleJson.getString(("aggregate_cycle_id")))) {
				LOGGER.fatal("aggregate_cycle_id is empty");
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "aggregate_cycle_id is empty");
			} /*else if (!lLogCycleJson.has("start")) {
				logger.fatal("start does not exist");
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "start does not exist");
			} else if (lLogCycleJson.has("start") && StringUtils.isEmpty(lLogCycleJson.getString(("start")))) {
				logger.fatal("start is empty");
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "start is emplty");
			} else if (!lLogCycleJson.has("noOfRecords")) {
				logger.fatal("noOfRecords does not exist");
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "noOfRecords does not exist");
			} else if (lLogCycleJson.has("noOfRecords") && StringUtils.isEmpty(lLogCycleJson.getString(("noOfRecords")))) {
				logger.fatal("noOfRecords is empty");
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "noOfRecords is empty");
			}*/ else {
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
				String lAggregateCycleId = lLogCycleJSON.getString("aggregate_cycle_id");
				String lStartNumber = "0";//lLogCycleJSON.getString("start");
				String lNoOfRecords = "1000000";//lLogCycleJSON.getString("noOfRecords");
				StringBuilder lLogCycleQuery = new StringBuilder("select * from service_log where aggregate_cycle_id = ");// QueryHelper.getQueryByName("get_logcycle");
				lLogCycleQuery.append(lAggregateCycleId);// add aggregate_cycle_id value
				int lTotalNoOfRecords = lmDataAccessObject.getNoOfRecords(lLogCycleQuery.toString());// get count
				lLogCycleQuery.append(QueryHelper.getOrderByClause("service_log_id", true));// add order by clause
				lLogCycleQuery.append(QueryHelper.getLimitClause(lStartNumber, lNoOfRecords));// add limit clause
				lConnection = ServiceUtil.getInstance().getConnection();
				LOGGER.debug("lLogCycleQuery : " + lLogCycleQuery.toString());
				lPreparedStatement = lConnection.prepareStatement(lLogCycleQuery.toString());
				lResultSet = lPreparedStatement.executeQuery();
				if (lResultSet == null || lTotalNoOfRecords == 0) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No record found for the provided aggregate cycle id");
					return lResponse;
				}
				String lContractNumber = null, lOrderItemId = null, lConsigneeArxId = null, lLoggingFrequencyUnit = null;
				Integer lLoggingFrequencyValue = null;
				while (lResultSet.next()) {
					serviceLog = new ServiceLog();
					serviceLog.setService_log_id(lResultSet.getInt("service_log_id"));
					serviceLog.setStart_date(lResultSet.getTimestamp("start_date"));
					serviceLog.setEnd_date(lResultSet.getTimestamp("end_date"));
					if (lResultSet.getString("seller_entered_data") != null && !lResultSet.getString("seller_entered_data").equals(""))
						serviceLog.setSeller_entered_data(new JsonParser().parse(lResultSet.getString("seller_entered_data")));
					if (lResultSet.getString("consignee_approved_data") != null && !lResultSet.getString("consignee_approved_data").equals(""))
						serviceLog.setConsignee_approved_data(new JsonParser().parse(lResultSet.getString("consignee_approved_data")));
					serviceLog.setSubmittedDate(lResultSet.getTimestamp("submittedDate"));
					serviceLog.setApprovedDate(lResultSet.getTimestamp("approvedDate"));
					serviceLog.setLogTotalValue(lResultSet.getString("logTotalValue"));
					serviceLog.setLogTotalCurrency(lResultSet.getString("logTotalCurrency"));
					serviceLog.setLogging_frequency_value(lResultSet.getInt("logging_frequency_value"));
					serviceLog.setLogging_frequency_unit(lResultSet.getString("logging_frequency_unit"));
					serviceLog.setAggregate_cycle_id(lResultSet.getInt("aggregate_cycle_id"));
					serviceLog.setConsumable_unit_id(lResultSet.getString("consumable_unit_id"));
					serviceLog.setSlot_id(lResultSet.getString("slot_id"));
					serviceLog.setIs_delivered(lResultSet.getString("is_delivered"));
					serviceLog.setSeller_comments(lResultSet.getString("seller_comments"));
					serviceLog.setConsignee_comments(lResultSet.getString("consignee_comments"));
					serviceLog.setSla_required(lResultSet.getString("sla_required"));
					serviceLog.setSla_clause_id(lResultSet.getString("sla_clause_id") != null ? lResultSet.getString("sla_clause_id") : "");
					serviceLog.setSla_instance(lResultSet.getInt("sla_instance"));
					serviceLog.setSla_amount(new BigDecimal(lResultSet.getString("sla_amount")));
					serviceLog.setCrac_deduction_amount(new BigDecimal(lResultSet.getString("crac_deduction_amount")));
					lContractNumber = lResultSet.getString("contract_number");
					lOrderItemId = lResultSet.getString("order_item_id");
					lConsigneeArxId = lResultSet.getString("consignee_arx_id");
					lLoggingFrequencyUnit = lResultSet.getString("logging_frequency_unit");
					lLoggingFrequencyValue = lResultSet.getInt("logging_frequency_value");
					lJsonArray.put(StringUtils.convertEntityToJson(serviceLog, ServiceLog.class));
				}

				// SLA Clause data start
				String lContractLevelSlaQuery = "select sla_clause_id, count(sla_clause_id) as sla_instance from service_log where contract_number = ? and order_item_id = ? and consignee_arx_id = ? group by sla_clause_id";
				List<String> lContractLevelInputParam = new ArrayList<>();
				lContractLevelInputParam.add(lContractNumber);
				lContractLevelInputParam.add(lOrderItemId);
				lContractLevelInputParam.add(lConsigneeArxId);
				List<HashMap<String, Object>> lContractLevelDataMap = lmDataAccessObject.fetchValues(lContractLevelSlaQuery, lContractLevelInputParam);
				String lSlaClauseQuery = "select sla_clause_id,sla_clause_name from service_sla_clause_master where is_active = ?";
				List<String> lSlaInputParam = new ArrayList<>();
				lSlaInputParam.add("true");
				List<HashMap<String, Object>> lSlaDataMap = lmDataAccessObject.fetchValues(lSlaClauseQuery, lSlaInputParam);
				JSONArray lSlaJsonArray = new JSONArray();
				if (StringUtils.isNotEmpty(lSlaDataMap)) {
					for (HashMap<String, Object> lResultRow : lSlaDataMap) {
						JSONObject lSlaJson = new JSONObject();
						String lSlaClauseId = lResultRow.get("sla_clause_id").toString();
						lSlaJson.put("sla_clause_id", lResultRow.get("sla_clause_id").toString());
						lSlaJson.put("sla_clause_name", lResultRow.get("sla_clause_name").toString());
						if (StringUtils.isNotEmpty(lContractLevelDataMap)) {
							for (HashMap<String, Object> lRow : lContractLevelDataMap) {
								if (lRow.get("sla_clause_id") != null && lRow.get("sla_clause_id").toString().equalsIgnoreCase(lSlaClauseId)) {
									lSlaJson.put("sla_instance", lRow.get("sla_instance").toString());
									break;
								} else {
									lSlaJson.put("sla_instance", "0");
								}
							}
						} else {
							lSlaJson.put("sla_instance", "0");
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
					if (lTpData != null && lTpData.get("technical_params") != null) {
						String lTpString = lTpData.get("technical_params").toString();
						JSONObject lTpJson = new JSONObject(lTpString);
						if (lTpJson != null && lTpJson.getJSONObject("result") != null && !lTpJson.getJSONObject("result").isNull("sla")) {
							sla_document = lTpJson.getJSONObject("result").getString("sla");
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
				lBillingQuery.append("(select billing_cycle_id from service_aggregate_cycle where aggregate_cycle_id = ? and is_active = 'Y')");
				List<String> lBillingInputParam = new ArrayList<>();
				lBillingInputParam.add(lAggregateCycleId);
				IServicesService lIServicesService = new ServicesServiceImpl();
				List<HashMap<String, Object>> lBillingDataList = lmDataAccessObject.fetchValues(lBillingQuery.toString(), lBillingInputParam);
				if (StringUtils.isNotEmpty(lBillingDataList) && lDbOrder != null) {
					HashMap<String, Object> lDataMap = lBillingDataList.get(0);
					lBillingCycleId = lDataMap.get("billing_cycle_id").toString();
					Date lBillingCycleStartDate = StringUtils.getDateFromString(lDataMap.get("billing_cycle_start_date").toString(), "yyyy-MM-dd");
					Date lBillingCycleEndDate = StringUtils.getDateFromString(lDataMap.get("billing_cycle_end_date").toString(), "yyyy-MM-dd");
					long lContractPeriod = DateUtility.getDifferenceDays(lDbOrder.getContract().getStart_date(), lDbOrder.getContract().getEnd_date()) + 1;
					long lBillingPeriod = DateUtility.getDifferenceDays(lBillingCycleStartDate, lBillingCycleEndDate) + 1;
					lProRataAmount = lIServicesService.getProRataAmount(lDbOrder.getTotal().getValue(), lContractPeriod, lBillingPeriod);
//					lSlaCapping = lProRataAmount.multiply(lServiceSlaCappingPercentage).setScale(2, BigDecimal.ROUND_HALF_EVEN);
//					lExtraUsageCapping = lProRataAmount.multiply(lServiceExtraUsageCappingPercentage).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				}
				BigDecimal lCracCappingDecimal = lIServicesService.getCracCappingAmount(lContractNumber, lConsigneeArxId, lOrderItemId);
				JSONObject lDeductionAmounJson = lIServicesService.getDeductionAmount(lContractNumber, lConsigneeArxId, lOrderItemId);
				// pro_rata_amount, sla_capping and extra_usage_capping end
				lResponse.put("data", lJsonArray);
				lResponse.put("sla_data", lSlaJsonArray);
				lResponse.put("sla_document", sla_document);
				lResponse.put("sla_total_amount", lDeductionAmounJson.has("sla_total_amount")?lDeductionAmounJson.getString("sla_total_amount"):null);
				lResponse.put("crac_deduction_total_amount", lDeductionAmounJson.has("crac_deduction_total_amount")?lDeductionAmounJson.getString("crac_deduction_total_amount"):null);
				lResponse.put("crac_capping", lCracCappingDecimal !=null ? lCracCappingDecimal.toString() : null);
				lResponse.put("pro_rata_amount", lProRataAmount !=null ? lProRataAmount.toString() : null);
				lResponse.put("sla_capping", lSlaCapping !=null ? lSlaCapping.toString() : null);
				lResponse.put("extra_usage_capping", lExtraUsageCapping !=null ? lExtraUsageCapping.toString() : null);
				lResponse.put("extra_usage_remaining", lExtraUsageRemaining.toString());
				lResponse.put("totalNoOfRecords", lTotalNoOfRecords);
				lResponse.put("noOfRecords", lJsonArray.length());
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
			lResponse.put(WorkflowConstants.RESPONSE_CODE, lValidateLogCycleDetails.getString(WorkflowConstants.RESPONSE_CODE));
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lValidateLogCycleDetails.getString(WorkflowConstants.RESPONSE_MESSAGE));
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
			lResponse.put("data", TP_Data);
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
			lResponse.put("billing_cycle_id", lBillingCycleId);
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
			lQueryParams.add(pConsumableUnitData.getContract_number());//1
			lQueryParams.add(pConsumableUnitData.getOrder_item_id());//2
			lQueryParams.add(pConsumableUnitData.getConsignee_arx_id());//3
			lQueryParams.add(pConsumableUnitData.getSlot());//4
			lQueryParams.add(pConsumableUnitData.getConsumable_unit_fields_data().toString());//5
			lQueryParams.add("true");//6
			lQueryParams.add("true");//7
			if (StringUtils.isNotBlank(pConsumableUnitData.getConsumable_unit_data_id()) && pConsumableUnitData.getConsumable_unit_data_id().equals("-1"))
				lQueryParams.add("true");//8
			else
				lQueryParams.add("false");//8
			lQueryParams.add(pConsumableUnitData.getWfStage());//9
			lQueryParams.add(pConsumableUnitData.getWfStatus());//10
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
			if (pInputJSON.has("order_item_id") && pInputJSON.has("consignee_arx_id") && pInputJSON.has("contract_number")) {
				orderItemId = pInputJSON.getString("order_item_id");
				consigneeArxId = pInputJSON.getString("consignee_arx_id");
				contractNumber = pInputJSON.getString("contract_number");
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
					unitData.setConsumable_unit_fields_data(new JsonParser().parse(lResultRow.get("consumable_unit_fields_data").toString()));
					unitData.setOrder_item_id(lResultRow.get("order_item_id").toString());
					unitData.setConsumable_unit_data_id(lResultRow.get("consumable_unit_data_id").toString());
					unitData.set_is_active(lResultRow.get("is_active").toString());
					unitData.setContract_number(lResultRow.get("contract_number").toString());
					unitData.setConsignee_arx_id(lResultRow.get("consignee_arx_id").toString());
					unitData.set_is_defined(lResultRow.get("is_defined").toString());
					unitData.setSlot(lResultRow.get("slot").toString());
					unitData.setWfStage(lResultRow.get("wfStage").toString());
					unitData.setWfStage(lResultRow.get("wfStatus").toString());
					unitData.setIs_approved(lResultRow.get("is_approved").toString());

					JSONObject tempObj = new JSONObject(StringUtils.convertEntityToJson(unitData, ConsumableUnitData.class));
					array.put(tempObj);
				}
				lResponse.put("data", array);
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
			lResponse.put("errors", SystemException.getListException(systemException));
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
		
//		lBillingJsonArray = getBillingCycles(pJsonObject.getString("order_item_id"), pJsonObject.getString("consignee_arx_id"));
//		lAggregateJsonArray = getAggregateCycles(pJsonObject.getString("billing_cycle_id"));
//		lLoggingJsonArray = getLogCycles(pJsonObject.getString("aggregate_cycle_id"));
//		if (lBillingJsonArray != null && lBillingJsonArray.length() > 0)
		
//		lResponse.put("data", "");

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getLogDetails : lResponse : " + lResponse);

		return lResponse;
	}
	
	private String getLogDetailsQuery(JSONObject pJsonObject) throws JSONException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getLogDetailsQuery : pJsonObject : " + pJsonObject);
		
		StringBuilder lQuery = new StringBuilder();
		StringBuilder whereCondition = new StringBuilder(" where");
		String lContractNumber = pJsonObject.getString("contract_number");
		String lOrderItemId = pJsonObject.getString("order_item_id");
		String lConsigneeArxId = pJsonObject.getString("consignee_arx_id");
		String lBillingCycleId = pJsonObject.getString("billing_cycle_id");
		String lAggregateCycleId = pJsonObject.getString("aggregate_cycle_id");
		String lServiceLogId = pJsonObject.getString("service_log_id");
		
		if (pJsonObject.getString("billing_data").equalsIgnoreCase("Y")) {
			lQuery.append("select * from service_billing_cycle sbc");
			if (pJsonObject.getString("billing_cycle_id").isEmpty())
				whereCondition.append(" sbc.contract_number='").append(lContractNumber).append("' and sbc.order_item_id='").append(lOrderItemId).append("' and sbc.consignee_arx_id='").append(lConsigneeArxId).append("'");
			else if (!pJsonObject.getString("billing_cycle_id").isEmpty())
				whereCondition.append(" sbc.billing_cycle_id=").append(lBillingCycleId);
		}
		if (pJsonObject.getString("aggregate_data").equalsIgnoreCase("Y")) {
			if (lQuery.length() > 0)
				lQuery.append(" inner join service_aggregate_cycle sac on sbc.billing_cycle_id = sac.billing_cycle_id");
			else
				lQuery.append("select * from service_aggregate_cycle sac");
			if (pJsonObject.getString("aggregate_cycle_id").isEmpty() && !whereCondition.toString().contains("contract_number"))
				if (whereCondition.toString().contains("="))
					whereCondition.append(" and sac.contract_number='").append(lContractNumber).append("' and sac.order_item_id='").append(lOrderItemId).append("' and sac.consignee_arx_id='").append(lConsigneeArxId).append("'");
				else
					whereCondition.append(" sac.contract_number='").append(lContractNumber).append("' and sac.order_item_id='").append(lOrderItemId).append("' and sac.consignee_arx_id='").append(lConsigneeArxId).append("'");
			else if (!pJsonObject.getString("aggregate_cycle_id").isEmpty())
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
			if (pJsonObject.getString("service_log_id").isEmpty() && !whereCondition.toString().contains("contract_number"))
				if (whereCondition.toString().contains("="))
					whereCondition.append(" and sl.contract_number='").append(lContractNumber).append("' and sl.order_item_id='").append(lOrderItemId)/*.append("' and sl.consignee_arx_id='").append(lConsigneeArxId)*/.append("'");
				else
					whereCondition.append(" sl.contract_number='").append(lContractNumber).append("' and sl.order_item_id='").append(lOrderItemId)/*.append("' and sl.consignee_arx_id='").append(lConsigneeArxId)*/.append("'");
			else if (!pJsonObject.getString("service_log_id").isEmpty())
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
		
		SystemException lSystemException = new SystemException("100","");
		if (pJsonObject != null) {
			if (!pJsonObject.has("contract_number") || (pJsonObject.has("contract_number") && pJsonObject.getString("contract_number").isEmpty())) {
				SystemException systemExceptionStatus = new SystemException("201",new Throwable());
				lSystemException.addException(systemExceptionStatus);
			} else if (!pJsonObject.has("order_item_id") || (pJsonObject.has("order_item_id") && pJsonObject.getString("order_item_id").isEmpty())) {
				SystemException systemExceptionStatus = new SystemException("209",new Throwable());
				lSystemException.addException(systemExceptionStatus);
			} else if (!pJsonObject.has("consignee_arx_id") || (pJsonObject.has("consignee_arx_id") && pJsonObject.getString("consignee_arx_id").isEmpty())) {
				SystemException systemExceptionStatus = new SystemException("219",new Throwable());
				lSystemException.addException(systemExceptionStatus);
			}
		}
		
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving getLogDetails : lSystemException : " + lSystemException);
		
		return lSystemException;
	}
	
	public JSONObject viewLogDiary(JSONObject pInputJson)
	{
		if(LOGGER.isDebugEnabled())
		{
			LOGGER.debug("Entering viewLogDiary with data :: " + pInputJson);
		}
		boolean consumableRedirect = false;
		JSONObject lResponse = new JSONObject();
		try
		{
			JSONArray consumableUnitFieldArray = null;
			LMDataAccessObject accessObject = new LMDataAccessObject();
			
			if(pInputJson.has("consignee_arx_id") && pInputJson.has("order_item_id") && pInputJson.has("contract_number"))
			{
				String query = "select * from consumable_unit_data where consignee_arx_id = ? and order_item_id = ? and contract_number=?";
				List queryParams = new ArrayList<>();
				
				queryParams.add(pInputJson.getString("consignee_arx_id"));
				queryParams.add(pInputJson.getString("order_item_id"));
				queryParams.add(pInputJson.getString("contract_number"));
				
				List<HashMap<String, Object>> resultHashMapList = accessObject.fetchValues(query, queryParams);
				if(resultHashMapList == null)
				{
					LOGGER.fatal("data not found for order item id and consignee arx id :: " + pInputJson);
					lResponse.put("validationMessage", "Data not found for this combination of order item id and consignee id and contract number");	
					throw new Exception();
				}
				consumableUnitFieldArray = new JSONArray();
				
				for(HashMap<String, Object> resultRow : resultHashMapList)
				{
					if(resultRow.get("is_active").toString().equals("true"))
					{
						if(!resultRow.get("is_defined").toString().equals("true"))
						{
							consumableRedirect = true;
						}
					}
				}
				if(!consumableRedirect)
				{
					JSONArray billingCycleArray = getBillingCycles(pInputJson.getString("consignee_arx_id"), pInputJson.getString("order_item_id"));
					lResponse.put("data", billingCycleArray);
					lResponse.put("consumable_redirect", "N");
				}
				else
				{
					JSONArray data = null;
					JSONObject getConsumableDataCall = getConsumableUnitData(pInputJson);
					if(getConsumableDataCall != null && getConsumableDataCall.has("data"))
					{
						data = getConsumableDataCall.getJSONArray("data");
						consumableUnitFieldArray = data;
					}
					lResponse.put("consumable_redirect", "Y");
					lResponse.put("data", consumableUnitFieldArray);
				}
				
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				
			}
			else
			{
				lResponse.put("validationMessage", "input JSON is not prepared properly");
				LOGGER.fatal("incorrect input data :: " + pInputJson);
				throw new Exception();
			}
		}
		catch(Exception exception)
		{
			try
			{
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Exception for view Log Diary ");
			}
			catch(Exception exception2)
			{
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
						queryParams.add("true");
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
			// update all consumable unit data and set stage/status as 'WaitingForConsigneeApproval'
			String lConsumableDataUpdateQuery = "update consumable_unit_data set wfStage = ?, wfStatus = ? where contract_number = ? and order_item_id = ? and consignee_arx_id = ?";
			List lQueryParamList = new ArrayList<>();
			lQueryParamList.add(WorkflowConstants.WAITING_FOR_CONSIGNEE_REVIEW);
			lQueryParamList.add(WorkflowConstants.WAITING_FOR_CONSIGNEE_REVIEW);
			lQueryParamList.add(pContractNumber);
			lQueryParamList.add(pOrderItemId);
			lQueryParamList.add(pConsigneeArxId);

			int lSavedata = accessObject.executeUpdate(lConsumableDataUpdateQuery, lQueryParamList);
			if (lSavedata <= 0)
				throw new SystemException("926","");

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
		if (StringUtils.isNotBlank(lOrder.getSeller().getOrderTransactionEbgEnabled())
				&& lOrder.getSeller().getOrderTransactionEbgEnabled().equalsIgnoreCase("Yes")) {
			isTdsApplicable = true;
		}
		JSONObject lPercentage = new JSONObject();
		BigDecimal lOrderValue = lOrder.getTotal().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN);
		BigDecimal lAmount = lOrder.getTotal().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN);
		BigDecimal lTdsTransactionAmount = new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2, BigDecimal.ROUND_HALF_EVEN);
		String lFinancialYear = DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn());
		LocalDate lOrderCreationDate = null != lOrder.getCreateOn() ? lOrder.getCreateOn().toInstant().atZone(ZoneId.systemDefault()).toLocalDate() : null;
		
		   // Start Changes for GEMFMT-2831
				BigDecimal lTcLimitForFy = new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				try {
					lTcLimitForFy = getTcCutoffLimit(lOrder);
				} catch (Exception e) {
					LOGGER.fatal("Exception in fetching cutOffLimit ", e);
				}
				// End Changes for GEMFMT-2831
		
		IRevenueService lIRevenueService = new RevenueServiceImpl();
		if(!lOrder.isEinvoiceGenerated()) {
			// start changes for GEMMISC-3828
			if ((lOrder.getWfStatus().equals("WaitingForSellerPayment") || lOrder.getWfStatus().equals("WaitingForEpbgConfirmation")) && lOrder.getIsSlabWiseTcApplicable().equalsIgnoreCase("N") && !lOrder.getBuying_mode().equalsIgnoreCase("RC")) {
			// end changes for GEMMISC-3828
			if(!((lOrder.getWfStatus().equals("WaitingForSellerPayment")
					) 
					&& lOrder.getIsSlabWiseTcApplicable().equalsIgnoreCase("N") 
					&& (lOrder.getSeller().getIsCpse().equalsIgnoreCase("1") 
					&& lOrder.getBuyer().getIsCpse().equalsIgnoreCase("1") ))) {
				LoggerUtility.printDebugLog(LOGGER, "Inside Limited to Not Restricted CPSE for IsSellerCpse : %s :: IsBuyerCpse %s", lOrder.getSeller().getIsCpse(), lOrder.getBuyer().getIsCpse());
				
				if (lIRevenueService.isPendingTransactionPresent(pContractNumber)) {
					throw new SystemException("A transaction is already inititated for the order. Kindly retry after 15 mins");
				}
				String pOfferingType = lOrder.getOffering_type();
				String lRuleType = "INTERSTATE";
				String lTransactionCutChargeLimit = ConfigReader.getProperty("transactionCutChargeLimit");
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
				if (pState != null && (pState.equalsIgnoreCase("Delhi") || pState.equalsIgnoreCase("New Delhi")))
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
						lPercentageQueryResult.get(0).get("TRANSACTION_CHARGES_PERCENTAGE").toString());
				BigDecimal lPercentageCGST = new BigDecimal(lPercentageQueryResult.get(0).get("CGST").toString());
				BigDecimal lPercentageSGST= new BigDecimal(lPercentageQueryResult.get(0).get("SGST").toString());
				BigDecimal lPercentageIGST = new BigDecimal(lPercentageQueryResult.get(0).get("IGST").toString());
				BigDecimal lPercentageCESS = new BigDecimal(lPercentageQueryResult.get(0).get("CESS").toString());
	
				BigDecimal lTransactionCharge = lAmount.multiply(lPercentageCharge).setScale(2, BigDecimal.ROUND_HALF_EVEN);
	
				BigDecimal lCGST = lTransactionCharge.multiply(lPercentageCGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lSGST = lTransactionCharge.multiply(lPercentageSGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lIGST = lTransactionCharge.multiply(lPercentageIGST).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lCESS = lTransactionCharge.multiply(lPercentageCESS).setScale(2, BigDecimal.ROUND_HALF_EVEN);
	
				BigDecimal lNetTransactionCharge = lTransactionCharge.add(lCGST).add(lSGST).add(lIGST).add(lCESS)
						.setScale(2, BigDecimal.ROUND_HALF_EVEN);
	
				lPercentage.put("PERCENTAGE_CHARGE", lPercentageCharge);
				lPercentage.put("PERCENTAGE_CSGT", lPercentageCGST);
				lPercentage.put("PERCENTAGE_SGST", lPercentageSGST);
				lPercentage.put("PERCENTAGE_IGST", lPercentageIGST);
				lPercentage.put("PERCENTAGE_CESS", lPercentageCESS);
				lPercentage.put("TRANSACTION_CHARGE", lTransactionCharge);
				lPercentage.put("TOTAL_TRANSACTION_CHARGE", lNetTransactionCharge);
				lPercentage.put("TRANSACTION_CGST", lCGST);
				lPercentage.put("TRANSACTION_SGST", lSGST);
				lPercentage.put("TRANSACTION_IGST", lIGST);
				lPercentage.put("TRANSACTION_CESS", lCESS);
				lPercentage.put("tc_payable_order_value", lOrderValue);
				lPercentage.put("order_value", lOrderValue);
				lPercentage.put("net_payable_amount", lNetTransactionCharge);
				lPercentage.put("is_tc_applicable", true);
				lPercentage.put("is_amc_applicable", false);
				lPercentage.put("is_new_payment_structure", false);
				
				
			} 
			
			} 
			
			//start changes for GEMMISC-3828
			else if ((lOrder.getWfStatus().equals("WaitingForSellerPayment")
					|| lOrder.getWfStatus().equals("WaitingForEpbgConfirmation"))
				&& lOrder.getIsSlabWiseTcApplicable().equalsIgnoreCase("Y")
					&& lOrder.getBuying_mode().equalsIgnoreCase("RC")) {
				if (!((lOrder.getWfStatus().equals("WaitingForSellerPayment"))
						&& lOrder.getIsSlabWiseTcApplicable().equalsIgnoreCase("N")
						&& (lOrder.getSeller().getIsCpse().equalsIgnoreCase("1")
								&& lOrder.getBuyer().getIsCpse().equalsIgnoreCase("1")))) {
					
					LoggerUtility.printDebugLog(LOGGER, "Inside Not restricted for RC : %s :: IsBuyerCpse %s :: BuyingMode %s", lOrder.getSeller().getIsCpse(), lOrder.getBuyer().getIsCpse(), lOrder.getBuying_mode().equalsIgnoreCase("RC"));

					if (lIRevenueService.isPendingTransactionPresent(pContractNumber)) {
						throw new SystemException(
								"A transaction is already inititated for the order. Kindly retry after 15 mins");
					}
					boolean isAmcRequired = false;
					boolean isTcRequired = true;
					BigDecimal lAmcLimit = new BigDecimal(ConfigReader.getProperty("AMC_LIMIT")).setScale(2,
							BigDecimal.ROUND_HALF_EVEN);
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
					// Start changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897
					

					/*
					 * boolean isDuplicateTrsanction =
					 * lIRevenueService.isTransactionInitiated(pContractNumber);
					 * if(isDuplicateTrsanction) { throw new SystemException("258",
					 * "Transaction already initiated for the current contract"); }
					 */

					Map<String, Object> lRequestMap = new HashMap<>();
					String lRuleType = "INTERSTATE";
					if (pState != null && (pState.equalsIgnoreCase("Delhi") || pState.equalsIgnoreCase("New Delhi"))) {
						lRuleType = "INTRASTATE";
					}
					String lOfferingType = lOrder.getOffering_type();
					// start changes for GEMMISC-3649
					if (!"Direct".equalsIgnoreCase(lOrder.getBuying_mode())
							&& !lOrder.getBuying_mode().equalsIgnoreCase("RC")) {
						JSONObject lTenderDetails = new JSONObject(lOrder.getTender_details().toString());

						/* START changes for GEMOMSUP-6607 */ /* START Changes for GEMPRODSUP-6171 */
						if (lTenderDetails.has("tech_open_date") && null != lTenderDetails.get("tech_open_date")
								&& StringUtils.isNotBlank(lTenderDetails.getString("tech_open_date"))) {
							LocalDate lPublishDate = StringUtils
									.getDateFromString(lTenderDetails.getString("tech_open_date")).toInstant()
									.atZone(ZoneId.systemDefault()).toLocalDate();
							lRequestMap.put(LiteralConstants.FINANCIAL_YEAR, this.getFYForTcRule(lPublishDate));
						} else {
							lRequestMap.put(LiteralConstants.FINANCIAL_YEAR, this.getFYForTcRule(lOrderCreationDate));
						}
						/* END changes for GEMOMSUP-6607 */ /* END Changes for GEMPRODSUP-6171 */
					} else {
						lRequestMap.put(LiteralConstants.FINANCIAL_YEAR, this.getFYForTcRule(lOrderCreationDate));
					}
					lRequestMap.put("isAmcRequired", isAmcRequired);
					lRequestMap.put("amcAmount", lAmcLimit.setScale(2, BigDecimal.ROUND_HALF_EVEN));
					lRequestMap.put("isTcRequired", isTcRequired);
					lRequestMap.put("tcAmount", lAmount.setScale(2, BigDecimal.ROUND_HALF_EVEN));
					lRequestMap.put("offeringType", lOfferingType);
					lRequestMap.put("ruleType", lRuleType);
					JSONObject lTransactionChargesJson = lIRevenueService
							.getAmcAndTransactionChargeDetails(lRequestMap);
					if (JSONUtility.isSuccessResponse(lTransactionChargesJson)) {
						JSONArray lSlabWiseTcDetails = lTransactionChargesJson
								.getJSONArray("slab_wise_transaction_details");
						JSONObject lOrderWiseTcDetails = lTransactionChargesJson
								.getJSONObject("order_wise_transaction_details");
						JSONObject lNetTcDetails = lOrderWiseTcDetails.getJSONObject("net_transaction_details");
						BigDecimal lNetPaybelAmount = new BigDecimal(
								lNetTcDetails.get("TOTAL_TRANSACTION_CHARGE").toString());
						if (lTransactionChargesJson.getBoolean("is_tc_applicable")) {
							JSONObject lOrderTcDetails = lOrderWiseTcDetails.getJSONObject("order_transaction_details");
							lPercentage.put("PERCENTAGE_CHARGE", lOrderTcDetails.get("PERCENTAGE_CHARGE").toString());
							lPercentage.put("PERCENTAGE_CSGT", lOrderTcDetails.get("PERCENTAGE_CSGT").toString());
							lPercentage.put("PERCENTAGE_SGST", lOrderTcDetails.get("PERCENTAGE_SGST").toString());
							lPercentage.put("PERCENTAGE_IGST", lOrderTcDetails.get("PERCENTAGE_IGST").toString());
							lPercentage.put("PERCENTAGE_CESS", lOrderTcDetails.get("PERCENTAGE_CESS").toString());
							lPercentage.put("TRANSACTION_CHARGE", lOrderTcDetails.get("TRANSACTION_CHARGE").toString());
							lPercentage.put("TOTAL_TRANSACTION_CHARGE",
									lOrderTcDetails.get("TOTAL_TRANSACTION_CHARGE").toString());
							lPercentage.put("TRANSACTION_CGST", lOrderTcDetails.get("TRANSACTION_CGST").toString());
							lPercentage.put("TRANSACTION_SGST", lOrderTcDetails.get("TRANSACTION_SGST").toString());
							lPercentage.put("TRANSACTION_IGST", lOrderTcDetails.get("TRANSACTION_IGST").toString());
							lPercentage.put("TRANSACTION_CESS", lOrderTcDetails.get("TRANSACTION_CESS").toString());
							lPercentage.put("tc_payable_order_value", lOrderTcDetails.get("MAX_AMOUNT").toString());
							lPercentage.put("order_value", lOrderValue);
							lPercentage.put("order_transaction_details", lOrderTcDetails);
						}
						if (lTransactionChargesJson.getBoolean("is_amc_applicable")) {
							lPercentage.put("seller_amc_transaction_details",
									lOrderWiseTcDetails.getJSONObject("seller_amc_transaction_details"));
						}
						lPercentage.put("is_tc_applicable", lTransactionChargesJson.getBoolean("is_tc_applicable"));
						lPercentage.put("is_amc_applicable", lTransactionChargesJson.getBoolean("is_amc_applicable"));
						lPercentage.put("slab_wise_transaction_details", lSlabWiseTcDetails);
						lPercentage.put("net_transaction_details", lNetTcDetails);
						lPercentage.put("net_payable_amount", lNetPaybelAmount);
						lPercentage.put("is_new_payment_structure", true);
					}

				}

			} 
			//end changes for GEMMISC-3828
			
			
			//start changes for GEMFMT-2838

				
				else if((lOrder.getWfStatus().equals("WaitingForSellerPayment")
						) 
						&& lOrder.getIsSlabWiseTcApplicable().equalsIgnoreCase("Y") 
						&& ((lOrder.getSeller().getIsCpse().equalsIgnoreCase("1") 
						&& lOrder.getBuyer().getIsCpse().equalsIgnoreCase("1") ) || (!lOrder.getTendertype().isEmpty() && lOrder.getTendertype().equalsIgnoreCase("Single")))) {

						LoggerUtility.printDebugLog(LOGGER,
								"Inside Limited to Restricted CPSE for IsSellerCpse : %s :: IsBuyerCpse %s",
								lOrder.getSeller().getIsCpse(), lOrder.getBuyer().getIsCpse());
						if (lIRevenueService.isPendingTransactionPresent(pContractNumber)) {
							throw new SystemException(
									"A transaction is already inititated for the order. Kindly retry after 15 mins");
						}
						boolean isAmcRequired = false;
						boolean isTcRequired = false;
						BigDecimal lAmcLimit = new BigDecimal(ConfigReader.getProperty("AMC_LIMIT")).setScale(2,
								BigDecimal.ROUND_HALF_EVEN);
//						BigDecimal lTcLimitForFy = new BigDecimal(ConfigReader.getProperty("FY_TRANSACTION_CUT_CHARGE_LIMIT"))
//								.setScale(2, BigDecimal.ROUND_HALF_EVEN);
						lAmount = lOrder.getTotal().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN);
						BigDecimal lPreviousTotal = new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2,
								BigDecimal.ROUND_HALF_EVEN);
						BigDecimal lTotalInCurrentFy = new BigDecimal(
								lIRevenueService.getOrderTotalForCurrentFinancialYear(lOrder.getSeller().getPanNumber(),
										lFinancialYear));

						if (!lOrder.getAmendment().getAmended_purchase_number().equals("-1")
								&& (lOrder.getAmendment().getAmendment_type()
										.equalsIgnoreCase(WorkflowConstants.AMENDMENT_TYPE_QUANTITY_INCREASE)
										|| lOrder.getAmendment().getAmendment_type().equalsIgnoreCase(
												WorkflowConstants.AMENDMENT_TYPE_SERVICE_QUANTITY_INCREASE)
										|| lOrder.getAmendment().getAmendment_type().equalsIgnoreCase(
												WorkflowConstants.AMENDMENT_TYPE_CONTRACT_EXTENSION))) {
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
						// Start changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897
						
						//Start changes for AMC/TC Un-linking - GEMMISC-3797 
						boolean isAMCEinvoiceCreated = (boolean) lIRevenueService.isEinvoiceCreatedForAmc(lOrder.getSeller().getPanNumber(), lFinancialYear, pContractNumber).get("result");
						
						if (!isAMCEinvoiceCreated) {
							BigDecimal lAmcAndTcTotalLimit = lAmcLimit.add(lTcLimitForFy).setScale(2,
									BigDecimal.ROUND_HALF_EVEN);
							if (lTotalInCurrentFy.compareTo(lAmcLimit) >= 0) {
								isAmcRequired = true;
							}
						} else {
							
						}
						//End changes for AMC/TC Un-linking - GEMMISC-3797 
						
						
						/*if (!isSellerPaidAmc) {
							Map<String, Object> lResult;
							String lMessage = null;
							if (lOrder.isNewEinvoice()) {
								lResult = lIRevenueService.isEinvoiceCreatedForAmc(lOrder.getSeller().getPanNumber(),
										lFinancialYear, pContractNumber);
								lMessage = "You cannot initiate AMC payment for this order since you have already created Einvoice for AMC payment for this Financial Year with Order no %s"
										+ "  Please complete the payment for the order.";
							} else {
								lResult = lIRevenueService.isSellerAmcPending(lOrder.getSeller().getPanNumber(),
										lFinancialYear);
								lMessage = "You cannot initiate AMC payment for this order since you have already initiated AMC payment for this Financial Year with Order no %s"
										+ "  Please wait for the Payment confirmation from the bank. In case you have not completed the previous AMC payment initiated via NEFT/ RTGS,"
										+ " please cancel the Payment Transaction for that Order";
							}
							boolean isSellerAmcPending = (boolean) lResult.get("result");
							if (isSellerAmcPending) {
								if (lResult.get(LiteralConstants.CONTRACT_NUMBER) != null) {
									lMessage = String.format(lMessage,
											lResult.get(LiteralConstants.CONTRACT_NUMBER).toString());
								} else if (lResult.get(LiteralConstants.CHALLAN_NUMBER) != null) {
									lMessage = String.format(lMessage,
											lResult.get(LiteralConstants.CHALLAN_NUMBER).toString());
								}

								throw new SystemException("1001", lMessage);
							}
							BigDecimal lAmcAndTcTotalLimit = lAmcLimit.add(lTcLimitForFy).setScale(2,
									BigDecimal.ROUND_HALF_EVEN);
							if (lTotalInCurrentFy.compareTo(lAmcLimit) >= 0) {
								isAmcRequired = true;
							}
						}*/
						
						

						/*
						 * boolean isDuplicateTrsanction =
						 * lIRevenueService.isTransactionInitiated(pContractNumber);
						 * if(isDuplicateTrsanction) { throw new SystemException("258",
						 * "Transaction already initiated for the current contract"); }
						 */

						Map<String, Object> lRequestMap = new HashMap<>();
						String lRuleType = "INTERSTATE";
						if (pState != null
								&& (pState.equalsIgnoreCase("Delhi") || pState.equalsIgnoreCase("New Delhi"))) {
							lRuleType = "INTRASTATE";
						}
						String lOfferingType = lOrder.getOffering_type();
						
						//start changes for GEMMISC-3649
						if (!"Direct".equalsIgnoreCase(lOrder.getBuying_mode()) && ! lOrder.getBuying_mode().equalsIgnoreCase("RC")) {
							
							JSONObject lTenderDetails = new JSONObject(lOrder.getTender_details().toString());

							/* START changes for GEMOMSUP-6607 */ /* Start changes for GEMFMT-2831 */
							if (lTenderDetails.has("tech_open_date") && null != lTenderDetails.get("tech_open_date")
									&& StringUtils.isNotBlank(lTenderDetails.getString("tech_open_date"))) {
								LocalDate lPublishDate = StringUtils
										.getDateFromString(lTenderDetails.getString("tech_open_date")).toInstant()
										.atZone(ZoneId.systemDefault()).toLocalDate();
								lRequestMap.put(LiteralConstants.FINANCIAL_YEAR, this.getFYForTcRule(lPublishDate));
							} else {
								lRequestMap.put(LiteralConstants.FINANCIAL_YEAR,
										this.getFYForTcRule(lOrderCreationDate));
							}
							/* END changes for GEMOMSUP-6607 */ /* End changes for GEMFMT-2831 */
						} else {
							lRequestMap.put(LiteralConstants.FINANCIAL_YEAR, this.getFYForTcRule(lOrderCreationDate));
						}
						lRequestMap.put("isAmcRequired", isAmcRequired);
						lRequestMap.put("amcAmount", lAmcLimit.setScale(2, BigDecimal.ROUND_HALF_EVEN));
						lRequestMap.put("isTcRequired", isTcRequired);
						lRequestMap.put("tcAmount", lAmount.setScale(2, BigDecimal.ROUND_HALF_EVEN));
						lRequestMap.put("offeringType", lOfferingType);
						lRequestMap.put("ruleType", lRuleType);
						JSONObject lTransactionChargesJson = lIRevenueService
								.getAmcAndTransactionChargeDetails(lRequestMap);
						if (JSONUtility.isSuccessResponse(lTransactionChargesJson)) {
							JSONArray lSlabWiseTcDetails = lTransactionChargesJson
									.getJSONArray("slab_wise_transaction_details");
							JSONObject lOrderWiseTcDetails = lTransactionChargesJson
									.getJSONObject("order_wise_transaction_details");
							JSONObject lNetTcDetails = lOrderWiseTcDetails.getJSONObject("net_transaction_details");
							BigDecimal lNetPaybelAmount = new BigDecimal(
									lNetTcDetails.get("TOTAL_TRANSACTION_CHARGE").toString());
							if (lTransactionChargesJson.getBoolean("is_tc_applicable")) {
								JSONObject lOrderTcDetails = lOrderWiseTcDetails
										.getJSONObject("order_transaction_details");
								lPercentage.put("PERCENTAGE_CHARGE",
										lOrderTcDetails.get("PERCENTAGE_CHARGE").toString());
								lPercentage.put("PERCENTAGE_CSGT", lOrderTcDetails.get("PERCENTAGE_CSGT").toString());
								lPercentage.put("PERCENTAGE_SGST", lOrderTcDetails.get("PERCENTAGE_SGST").toString());
								lPercentage.put("PERCENTAGE_IGST", lOrderTcDetails.get("PERCENTAGE_IGST").toString());
								lPercentage.put("PERCENTAGE_CESS", lOrderTcDetails.get("PERCENTAGE_CESS").toString());
								lPercentage.put("TRANSACTION_CHARGE",
										lOrderTcDetails.get("TRANSACTION_CHARGE").toString());
								lPercentage.put("TOTAL_TRANSACTION_CHARGE",
										lOrderTcDetails.get("TOTAL_TRANSACTION_CHARGE").toString());
								lPercentage.put("TRANSACTION_CGST", lOrderTcDetails.get("TRANSACTION_CGST").toString());
								lPercentage.put("TRANSACTION_SGST", lOrderTcDetails.get("TRANSACTION_SGST").toString());
								lPercentage.put("TRANSACTION_IGST", lOrderTcDetails.get("TRANSACTION_IGST").toString());
								lPercentage.put("TRANSACTION_CESS", lOrderTcDetails.get("TRANSACTION_CESS").toString());
								lPercentage.put("tc_payable_order_value", lOrderTcDetails.get("MAX_AMOUNT").toString());
								lPercentage.put("order_value", lOrderValue);
								lPercentage.put("order_transaction_details", lOrderTcDetails);
							}
							if (lTransactionChargesJson.getBoolean("is_amc_applicable")) {
								lPercentage.put("seller_amc_transaction_details",
										lOrderWiseTcDetails.getJSONObject("seller_amc_transaction_details"));
							}
							lPercentage.put("is_tc_applicable", lTransactionChargesJson.getBoolean("is_tc_applicable"));
							lPercentage.put("is_amc_applicable",
									lTransactionChargesJson.getBoolean("is_amc_applicable"));
							lPercentage.put("slab_wise_transaction_details", lSlabWiseTcDetails);
							lPercentage.put("net_transaction_details", lNetTcDetails);
							lPercentage.put("net_payable_amount", lNetPaybelAmount);
							lPercentage.put("is_new_payment_structure", true);
						}

					}
			//end changes for GEMFMT-2838

			else if ((lOrder.getWfStatus().equals("WaitingForSellerPayment")
							|| lOrder.getWfStatus().equals("WaitingForEpbgConfirmation"))
					&& lOrder.getIsSlabWiseTcApplicable().equalsIgnoreCase("Y")) {
				if (lIRevenueService.isPendingTransactionPresent(pContractNumber)) {
					throw new SystemException("A transaction is already inititated for the order. Kindly retry after 15 mins");
				}
				boolean isAmcRequired = false;
				boolean isTcRequired = false;
				BigDecimal lAmcLimit = new BigDecimal(ConfigReader.getProperty("AMC_LIMIT")).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
//				BigDecimal lTcLimitForFy = new BigDecimal(ConfigReader.getProperty("FY_TRANSACTION_CUT_CHARGE_LIMIT"))
//						.setScale(2, BigDecimal.ROUND_HALF_EVEN);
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
				//Start changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 
				
				//Start changes for AMC/TC Un-linking - GEMMISC-3797 
				boolean isAMCEinvoiceCreated = (boolean) lIRevenueService.isEinvoiceCreatedForAmc(lOrder.getSeller().getPanNumber(), lFinancialYear, pContractNumber).get("result");
				if (!isAMCEinvoiceCreated) {
					BigDecimal lAmcAndTcTotalLimit = lAmcLimit.add(lTcLimitForFy).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					if (lTotalInCurrentFy.compareTo(lAmcLimit) >= 0) {
						isAmcRequired = true;
					}
					if (lTotalInCurrentFy.compareTo(lAmcAndTcTotalLimit) >= 0) {
						isTcRequired = true;
						lAmount = lTotalInCurrentFy.subtract(lAmcLimit).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					}
				} else {
					if (lTotalInCurrentFy.compareTo(lTcLimitForFy) >= 0) {
						isTcRequired = true;
					}
				}
				//End changes for AMC/TC Un-linking - GEMMISC-3797 
				
				/*boolean isDuplicateTrsanction = lIRevenueService.isTransactionInitiated(pContractNumber);
				if(isDuplicateTrsanction) {
					throw new SystemException("258", "Transaction already initiated for the current contract"); 
				}*/
				
				Map<String, Object> lRequestMap = new HashMap<>();
				String lRuleType = "INTERSTATE";
				if (pState != null && (pState.equalsIgnoreCase("Delhi") || pState.equalsIgnoreCase("New Delhi"))) {
					lRuleType = "INTRASTATE";
				}
				String lOfferingType = lOrder.getOffering_type();
				//start changes for GEMMISC-3649
				if (!"Direct".equalsIgnoreCase(lOrder.getBuying_mode()) && ! lOrder.getBuying_mode().equalsIgnoreCase("RC")) {
					JSONObject lTenderDetails = new JSONObject(lOrder.getTender_details().toString());
					
					/* START changes for GEMOMSUP-6607 */ /* Start changes for GEMFMT-2831 */
					if (lTenderDetails.has("tech_open_date") && null != lTenderDetails.get("tech_open_date") 
							&& StringUtils.isNotBlank(lTenderDetails.getString("tech_open_date"))) {
						LocalDate lPublishDate = StringUtils.getDateFromString(lTenderDetails.getString("tech_open_date"))
								.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
						lRequestMap.put(LiteralConstants.FINANCIAL_YEAR, this.getFYForTcRule(lPublishDate));
					} else {
						lRequestMap.put(LiteralConstants.FINANCIAL_YEAR, this.getFYForTcRule(lOrderCreationDate));
					}
					/* END changes for GEMOMSUP-6607 */ /* End changes for GEMFMT-2831 */
				} else {
					lRequestMap.put(LiteralConstants.FINANCIAL_YEAR, this.getFYForTcRule(lOrderCreationDate));
				}
				lRequestMap.put("isAmcRequired", isAmcRequired);
				lRequestMap.put("amcAmount", lAmcLimit.setScale(2, BigDecimal.ROUND_HALF_EVEN));
				lRequestMap.put("isTcRequired", isTcRequired);
				lRequestMap.put("tcAmount", lAmount.setScale(2, BigDecimal.ROUND_HALF_EVEN));
				lRequestMap.put("offeringType", lOfferingType);
				lRequestMap.put("ruleType", lRuleType);
				JSONObject lTransactionChargesJson  = lIRevenueService.getAmcAndTransactionChargeDetails(lRequestMap);
				if (JSONUtility.isSuccessResponse(lTransactionChargesJson)) {
					JSONArray lSlabWiseTcDetails = lTransactionChargesJson.getJSONArray("slab_wise_transaction_details");
					JSONObject lOrderWiseTcDetails = lTransactionChargesJson
							.getJSONObject("order_wise_transaction_details");
					JSONObject lNetTcDetails = lOrderWiseTcDetails.getJSONObject("net_transaction_details");
					BigDecimal lNetPaybelAmount = new BigDecimal(lNetTcDetails.get("TOTAL_TRANSACTION_CHARGE").toString());
					if (lTransactionChargesJson.getBoolean("is_tc_applicable")) {
						JSONObject lOrderTcDetails = lOrderWiseTcDetails.getJSONObject("order_transaction_details");
						lPercentage.put("PERCENTAGE_CHARGE", lOrderTcDetails.get("PERCENTAGE_CHARGE").toString());
						lPercentage.put("PERCENTAGE_CSGT", lOrderTcDetails.get("PERCENTAGE_CSGT").toString());
						lPercentage.put("PERCENTAGE_SGST", lOrderTcDetails.get("PERCENTAGE_SGST").toString());
						lPercentage.put("PERCENTAGE_IGST", lOrderTcDetails.get("PERCENTAGE_IGST").toString());
						lPercentage.put("PERCENTAGE_CESS", lOrderTcDetails.get("PERCENTAGE_CESS").toString());
						lPercentage.put("TRANSACTION_CHARGE", lOrderTcDetails.get("TRANSACTION_CHARGE").toString());
						lPercentage.put("TOTAL_TRANSACTION_CHARGE",
								lOrderTcDetails.get("TOTAL_TRANSACTION_CHARGE").toString());
						lPercentage.put("TRANSACTION_CGST", lOrderTcDetails.get("TRANSACTION_CGST").toString());
						lPercentage.put("TRANSACTION_SGST", lOrderTcDetails.get("TRANSACTION_SGST").toString());
						lPercentage.put("TRANSACTION_IGST", lOrderTcDetails.get("TRANSACTION_IGST").toString());
						lPercentage.put("TRANSACTION_CESS", lOrderTcDetails.get("TRANSACTION_CESS").toString());
						lPercentage.put("tc_payable_order_value", lOrderTcDetails.get("MAX_AMOUNT").toString());
						lPercentage.put("order_value", lOrderValue);
						lPercentage.put("order_transaction_details", lOrderTcDetails);
					}
					if (lTransactionChargesJson.getBoolean("is_amc_applicable")) {
						lPercentage.put("seller_amc_transaction_details",
								lOrderWiseTcDetails.getJSONObject("seller_amc_transaction_details"));
					}
					lPercentage.put("is_tc_applicable", lTransactionChargesJson.getBoolean("is_tc_applicable"));
					lPercentage.put("is_amc_applicable", lTransactionChargesJson.getBoolean("is_amc_applicable"));
					lPercentage.put("slab_wise_transaction_details", lSlabWiseTcDetails);
					lPercentage.put("net_transaction_details", lNetTcDetails);
					lPercentage.put("net_payable_amount", lNetPaybelAmount);
					lPercentage.put("is_new_payment_structure", true);
				}
			} else if (lOrder.getWfStatus().equals("WaitingForPaymentConfirmation")
					|| (lOrder.getWfStatus().equals("WaitingForSellerConfirmation"))) {
				String lPaymentId = lOrder.getPaymentId(); 
				String lPercentageQuery = QueryHelper.getQueryByName("select_order_payment_transaction");
				LMDataAccessObject lAccessObject = new LMDataAccessObject();
				List<String> lQueryParam = new ArrayList<>();
				lQueryParam.add(lPaymentId);
				List<HashMap<String, Object>> lPercentageQueryResult = lAccessObject.fetchValues(lPercentageQuery,
						lQueryParam);
				String lBankTransactionId = "";
				if (lPercentageQueryResult.get(0).get("BANK_TRANSACTION_ID") != null) {
					lBankTransactionId = lPercentageQueryResult.get(0).get("BANK_TRANSACTION_ID").toString();
				}
				if (lPercentageQueryResult.get(0).get("is_new_payment_structure") != null
						&& lPercentageQueryResult.get(0).get("is_new_payment_structure").toString().equalsIgnoreCase("Y")) {
					lPercentage = new JSONObject(lPercentageQueryResult.get(0).get("tc_details").toString());
				} else {
					BigDecimal lPercentageCharge = new BigDecimal(
							lPercentageQueryResult.get(0).get("PERCENTAGE_CHARGE").toString());
					BigDecimal lPercentageCGST = new BigDecimal(
							lPercentageQueryResult.get(0).get("PERCENTAGE_CGST").toString());
					BigDecimal lPercentageSGST = new BigDecimal(
							lPercentageQueryResult.get(0).get("PERCENTAGE_SGST").toString());
					BigDecimal lPercentageIGST = new BigDecimal(
							lPercentageQueryResult.get(0).get("PERCENTAGE_IGST").toString());
					BigDecimal lPercentageCESS = new BigDecimal(
							lPercentageQueryResult.get(0).get("PERCENTAGE_CESS").toString());
					BigDecimal lTransactionCharge = new BigDecimal(
							lPercentageQueryResult.get(0).get("AMOUNT_WITHOUT_TAX").toString());
					BigDecimal lCGST = new BigDecimal(lPercentageQueryResult.get(0).get("CGST").toString()).setScale(2,
							BigDecimal.ROUND_HALF_EVEN);
					BigDecimal lSGST = new BigDecimal(lPercentageQueryResult.get(0).get("SGST").toString()).setScale(2,
							BigDecimal.ROUND_HALF_EVEN);
					BigDecimal lIGST = new BigDecimal(lPercentageQueryResult.get(0).get("IGST").toString()).setScale(2,
							BigDecimal.ROUND_HALF_EVEN);
					BigDecimal lCESS = new BigDecimal(lPercentageQueryResult.get(0).get("CESS").toString()).setScale(2,
							BigDecimal.ROUND_HALF_EVEN);
					BigDecimal lNetTransactionCharge = new BigDecimal(
							lPercentageQueryResult.get(0).get("AMOUNT").toString()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
	
					lPercentage.put("PERCENTAGE_CHARGE", lPercentageCharge);
					lPercentage.put("PERCENTAGE_CSGT", lPercentageCGST);
					lPercentage.put("PERCENTAGE_SGST", lPercentageSGST);
					lPercentage.put("PERCENTAGE_IGST", lPercentageIGST);
					lPercentage.put("PERCENTAGE_CESS", lPercentageCESS);
					lPercentage.put("TRANSACTION_CHARGE", lTransactionCharge);
					lPercentage.put("TOTAL_TRANSACTION_CHARGE", lNetTransactionCharge);
					lPercentage.put("TRANSACTION_CGST", lCGST);
					lPercentage.put("TRANSACTION_SGST", lSGST);
					lPercentage.put("TRANSACTION_IGST", lIGST);
					lPercentage.put("TRANSACTION_CESS", lCESS);
					lPercentage.put("tc_payable_order_value", lOrderValue);
					lPercentage.put("order_value", lOrderValue);
					lPercentage.put("net_payable_amount", lNetTransactionCharge);
					lPercentage.put("is_tc_applicable", true);
					lPercentage.put("is_amc_applicable", false);
					lPercentage.put("is_new_payment_structure", false);
				}
				lTdsTransactionAmount = new BigDecimal(lPercentageQueryResult.get(0).get("AMOUNT_WITHOUT_TAX").toString())
						.setScale(2, BigDecimal.ROUND_HALF_EVEN);
				lPercentage.put("BANK_TRANSACTION_ID", lBankTransactionId);
			}
	
	
			if (lPercentage.length() != 0 && isTdsApplicable) {
				if (lTdsTransactionAmount.compareTo(new BigDecimal(WorkflowConstants.GEM_ZERO)) == 0) {
					if (lPercentage.has("net_transaction_details")) {
						lTdsTransactionAmount = (BigDecimal) lPercentage.optJSONObject("net_transaction_details")
								.get("TRANSACTION_CHARGE");
					} else {
						lTdsTransactionAmount = (BigDecimal) lPercentage.get("TRANSACTION_CHARGE");
					}
				}
				lTdsTransactionAmount = lTdsTransactionAmount.setScale(2,BigDecimal.ROUND_HALF_EVEN);
				SellerTdsLedgerMaster lSellerTdsLedgerMaster = lIRevenueService.sellerTdsLedgerMaster(
						lOrder.getSeller().getOrganizationId(), pContractNumber, lTdsTransactionAmount,
						lOrder.getPanNumber(), false, null, lFinancialYear, false);
				lPercentage.put("is_tds_applicable", lSellerTdsLedgerMaster.getIsTdsApplicable().equalsIgnoreCase("1"));
				/* START changes for GEMFMT-2705 */
				if(!lPercentage.has("TDS_AMOUNT")) {
					lPercentage.put("TDS_AMOUNT",
							lSellerTdsLedgerMaster.getTdsAmount().setScale(2, BigDecimal.ROUND_HALF_EVEN));
				}
				/* END changes for GEMFMT-2705 */
				lPercentage.put("is_threshold_transaction", lSellerTdsLedgerMaster.getIsThresholdTransaction());
				
				if (lSellerTdsLedgerMaster.getIsTdsApplicable().equalsIgnoreCase("1")
						&& !(lOrder.getWfStatus().equals("WaitingForPaymentConfirmation")
								|| lOrder.getWfStatus().equals("WaitingForSellerConfirmation"))) {
					BigDecimal lNetPayableAmount = new BigDecimal(lPercentage.getString("net_payable_amount"))
							.subtract(lSellerTdsLedgerMaster.getTdsAmount()).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lPercentage.put("net_payable_amount", lNetPayableAmount);
					JSONObject lNetTransactionDetails = lPercentage.optJSONObject("net_transaction_details");
					// START changes for GEMFMT-2705
					if (lNetTransactionDetails != null) {
						if (!lNetTransactionDetails.has("TDS_AMOUNT")) {
							lNetTransactionDetails.put("TDS_AMOUNT",
									lSellerTdsLedgerMaster.getTdsAmount().setScale(2, BigDecimal.ROUND_HALF_EVEN));
						}
						lNetTransactionDetails.put("TOTAL_TRANSACTION_CHARGE", lNetPayableAmount);
						lPercentage.put("net_transaction_details", lNetTransactionDetails);
					}
	
					JSONObject lOrderTransactionDetails = lPercentage.optJSONObject("order_transaction_details");
					if (lOrderTransactionDetails != null) {
						if (!lOrderTransactionDetails.has("TDS_AMOUNT")) {
							lOrderTransactionDetails.put("TDS_AMOUNT",
									lSellerTdsLedgerMaster.getTdsAmount().setScale(2, BigDecimal.ROUND_HALF_EVEN));
						}
						lPercentage.put("order_transaction_details", lOrderTransactionDetails);
					}
				}
			} else {
				lPercentage.put("is_tds_applicable", false);
			}
			
			String lFinancialYearWithDate = DateUtility.getFinancialYearFromDateWithDate(lOrder.getCreateOn());
			Map<String, BigDecimal> lTdsAndTransactionChargeCumulation = lIRevenueService
					.cumulativeTransactionAndTdsCharges(lOrder.getSeller().getPanNumber(), lFinancialYearWithDate);
			
			// start changes for GEMMISC-2905
			
			final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			RevenueServiceImpl lRevenueServiceImpl = new RevenueServiceImpl();
			OrderServiceHelperImpl lOrderServiceHelperImpl = new OrderServiceHelperImpl();
			final BigDecimal lTdsThresholdLimit = new BigDecimal(ConfigReader.getProperty("TDS_THRESHOLD_LIMIT")).setScale(2,BigDecimal.ROUND_HALF_EVEN);
			BigDecimal lLastAccumulatedTCAmount = new BigDecimal(WorkflowConstants.GEM_ZERO);
			BigDecimal lAccumulatedTDSAmount = lRevenueServiceImpl.getcumulativeTDS(lOrder.getPanNumber(), lFinancialYear);
			
			final SellerTdsDetails lSellerTdsDetails = lRevenueServiceImpl.isTdsLimitReached(lOrder.getSeller().getOrganizationId(), 
					DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn()), lmDataAccessObject,
					lOrder.getPanNumber());
			JSONObject isTdsConsideredFalseEinvoiceLatestRecord = lOrderServiceHelperImpl.getEinvoiceAdditionalDetailsByPanNumber(lOrder.getPanNumber(), lFinancialYear);
			Boolean isTdsConsideredTrueReached = lRevenueServiceImpl.isTDSThresholdreached(lOrder.getPanNumber(), lFinancialYear);
			BigDecimal base_tc_amount = lTdsTransactionAmount;
			BigDecimal lAccumulatedTCAmount = new BigDecimal(WorkflowConstants.GEM_ZERO);
			
			JSONObject isSoftDeletedEinvoiceDetailsPresent = lOrderServiceHelperImpl.getSoftDeletedEinvoiceAdditionalDetails(pContractNumber);
			
			if(isTdsConsideredFalseEinvoiceLatestRecord.has("is_tds_considered") && !isTdsConsideredTrueReached ) {
				lLastAccumulatedTCAmount = new BigDecimal(isTdsConsideredFalseEinvoiceLatestRecord.optString("tc_accumulation", "0.00"));
				
				//lAccumulatedTCAmount = lAccumulatedTCAmount.add(lLastAccumulatedTCAmount).add(base_tc_amount).setScale(2, BigDecimal.ROUND_HALF_EVEN);)
				lPercentage.put("cumulative_tc_amount", lLastAccumulatedTCAmount.setScale(2, BigDecimal.ROUND_HALF_EVEN));
				lPercentage.put("cumulative_tds_amount", new BigDecimal(WorkflowConstants.GEM_ZERO));
				
			} else if (isTdsConsideredFalseEinvoiceLatestRecord.has("is_tds_considered") && isTdsConsideredTrueReached){
				lPercentage.put("cumulative_tc_amount", new BigDecimal(WorkflowConstants.GEM_ZERO));
				lPercentage.put("cumulative_tds_amount", lAccumulatedTDSAmount);
				
				if(isSoftDeletedEinvoiceDetailsPresent.has("TRANSACTION_DETAILS")) {
					lPercentage = new JSONObject(isSoftDeletedEinvoiceDetailsPresent.optString("TRANSACTION_DETAILS"));
				}
				
				
			} else if (!(boolean)lSellerTdsDetails.getIsTdsLimitReached()){
				lLastAccumulatedTCAmount = lRevenueServiceImpl.getAccumulatedAmount(lmDataAccessObject, lOrder.getPanNumber(),
						lFinancialYear, WorkflowConstants.TDS_PAYMENT_STATUS_PENDING,
									WorkflowConstants.TDS_PAYMENT_STATUS_SUCCESS, "1");
				if(lSellerTdsDetails.getId() == null) {
					lPercentage.put("cumulative_tc_amount", lLastAccumulatedTCAmount.setScale(2, BigDecimal.ROUND_HALF_EVEN));
					lPercentage.put("cumulative_tds_amount", new BigDecimal(WorkflowConstants.GEM_ZERO));
				}
				if(isTdsConsideredTrueReached) {
					lPercentage.put("cumulative_tc_amount", new BigDecimal(WorkflowConstants.GEM_ZERO));
					lPercentage.put("cumulative_tds_amount", lAccumulatedTDSAmount);
				}
			} else {
				lPercentage.put("cumulative_tc_amount", new BigDecimal(WorkflowConstants.GEM_ZERO));
				lPercentage.put("cumulative_tds_amount", lAccumulatedTDSAmount);
				
			}
			// end changes for GEMMISC-2905
			
			}else {
			lPercentage = new JSONObject(lIRevenueService.getTaxPercentageAfterEinvoice(pContractNumber).optString("TRANSACTION_DETAILS"));
		}
	 
		LoggerUtility.printDebugLog(LOGGER, "Leaving getTaxPercentage : lPercentage : %s", lPercentage.toString());

		return lPercentage;
	}
	

	
	//START Changes for GEMFMT-2834//
		private String getFYForTcRule(LocalDate pDateToBeCompared) {
			LocalDate lNewTransactionChargeRuleCutOffDate = StringUtils.getDateFromString(ConfigReader.getProperty("NEW_TRANSACTION_CHARGE_CUTOFF"))
					.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
			LocalDate lRevenuePloicyV4CutOffDate = StringUtils.getDateFromString(ConfigReader.getProperty("REVENUE_POLICY_V1.4_CUTOFF"))
					.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
			LocalDate lRevenuePolicyV5CutOffDate = StringUtils.getDateFromString(ConfigReader.getProperty("REVENUE_POLICY_V1.5_CUTOFF"))
					.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
			String lFinancialYear = "2020-2021";
			if (pDateToBeCompared != null && (pDateToBeCompared.isAfter(lRevenuePolicyV5CutOffDate)
					|| pDateToBeCompared.equals(lRevenuePolicyV5CutOffDate))) {
				lFinancialYear = "2024-2025";
			}
			else if (pDateToBeCompared != null && (pDateToBeCompared.isAfter(lRevenuePloicyV4CutOffDate)
					|| pDateToBeCompared.equals(lRevenuePloicyV4CutOffDate))) {
				lFinancialYear = "2023-2024";
			} else if (pDateToBeCompared != null && (pDateToBeCompared.isAfter(lNewTransactionChargeRuleCutOffDate)
					|| pDateToBeCompared.equals(lNewTransactionChargeRuleCutOffDate))) {
				lFinancialYear = "2022-2023";
			} 
			return lFinancialYear;
		}
		//END Changes for GEMFMT-2834//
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
					|| lDBOrder.getWfStatus().equalsIgnoreCase("WaitingForPaymentConfirmation")))
					lResponse = updateAndRoute(lDBOrder);
			else 
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.STATUS_SUCCESS);
			
			String lFinancialYear = DateUtility.getFinancialYearFromDateWithoutDate(lDBOrder.getCreateOn());
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			if (JSONUtility.isSuccessResponse(lResponse) && (pOrder.getWfAction().equals("paymentSuccessful")
					|| pOrder.getWfAction().equals("paymentFailed"))) {
				IRevenueService lIRevenueService = new RevenueServiceImpl();
				//start GEMFMT-2838
				Seller lSeller = pOrder.getSeller();
                Buyer lBuyer = pOrder.getBuyer();
                
        	 if (lDBOrder.getIsSlabWiseTcApplicable().equalsIgnoreCase("Y") || (lDBOrder.getIsTcOrAmcPaymentRequired().equalsIgnoreCase("Y") && lSeller.getIsCpse().equalsIgnoreCase("1")  && lBuyer.getIsCpse().equalsIgnoreCase("1")) || (!lDBOrder.getTendertype().isEmpty() && lDBOrder.getTendertype().equalsIgnoreCase("Single"))) {
        	                 //end GEMFMT-2838
        						boolean isSellerPaidAmc = lIRevenueService.isSellerPaidAmc(lDBOrder.getSeller().getPanNumber(),
        								lFinancialYear);
        						if (!isSellerPaidAmc) {
        							String lQuery = "select is_amc_applicable from order_payment_transaction where payment_id = ?";
        							List<String> lQueryParam = new ArrayList<>();
        							lQueryParam.add(pOrder.getPaymentId());
        							List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery, lQueryParam);
        							if (StringUtils.isNotEmpty(lDataList)) {
        								String lIsAmcApplicable = lDataList.get(0).get("is_amc_applicable").toString();
        								if (lIsAmcApplicable.equalsIgnoreCase("Y")) {
        									SellerAmcDetails lSellerAmcDetails = new SellerAmcDetails();
        									lSellerAmcDetails.setOrgId(lDBOrder.getSeller().getOrganizationId());
        									lSellerAmcDetails.setPanNumber(lDBOrder.getSeller().getPanNumber());
        									lSellerAmcDetails.setPaymentId(pOrder.getPaymentId());
        									IOrderServiceHelper orderServiceHelper = new OrderServiceHelperImpl();
        									if (pOrder.getWfAction().equals("paymentSuccessful")) {
        										lSellerAmcDetails.setTransactionStatus("Success");
        										lSellerAmcDetails.setIsActive("Y");
        										try {
        											LoggerUtility.printDebugLog(LOGGER, "Entering into rollup post AMC successful :: %s", lOrderNumber);
        											// Rollback the orders from WFSP/WFEC to WFSC/OA
        											List<String> lSelectQueryParam = new ArrayList<>();
        											lSelectQueryParam.add(WfStatusConstants.WAITING_FOR_SELLER_PAYMENT);
        											lSelectQueryParam.add(WfStatusConstants.WAITING_FOR_EPBG_CONFIRMATION);
        											lSelectQueryParam.add(lDBOrder.getSeller().getPanNumber());
        											lSelectQueryParam.add("Y");
        											lSelectQueryParam.add(getTcCutoffLimit(pOrder).toString());
        									        lSelectQueryParam.add(lOrderNumber);
        									        //Start GEMFMT-2838 CPSE
        									        String Pan=lDBOrder.getSeller().getPanNumber();
        									        LoggerUtility.printDebugLog(LOGGER, "Entering into rollback post AMC successful :: lSelectQueryParam : %s :: Pan: %s", lSelectQueryParam.toString(),Pan);
        											orderServiceHelper.rollBackOrdersCPSE(lSelectQueryParam, true,
        													DateUtility.getFinancialYearFromDateWithDate(lDBOrder.getCreateOn()), lOrderNumber,Pan);
        											LoggerUtility.printDebugLog(LOGGER, "exit in cpse rollback :: %s", pOrder);
        									        
//        									        orderServiceHelper.rollBackOrders(lSelectQueryParam, true,
//        													DateUtility.getFinancialYearFromDateWithDate(lDBOrder.getCreateOn()));
//        											}
        											//end GEMFMT 2838
        											

        										} catch (Exception ex) {
        											throw new SystemException("1221", ex);
        										}
        									} else if (pOrder.getWfAction().equals("paymentFailed")) {
        										lSellerAmcDetails.setTransactionStatus("Failure");
        										lSellerAmcDetails.setIsActive("N");
        										try {
        											BigDecimal lAmcLimit = new BigDecimal(ConfigReader.getProperty("AMC_LIMIT"));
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
					String lIsTdsApplicable = lDataList.get(0).get("is_tds_applicable").toString();
					String lTanNumber = lDataList.get(0).get("tan_number") == null ? "": lDataList.get(0).get("tan_number").toString();
					LocalDate lRequestDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
							.parse(lDataList.get(0).get("REQUEST_DATE").toString()).toInstant()
							.atZone(ZoneId.systemDefault()).toLocalDate();
					LocalDate lTdsCutOffData = StringUtils
							.getDateFromString(ConfigReader.getProperty("TDS_CUT_OFF_DATE")).toInstant()
							.atZone(ZoneId.systemDefault()).toLocalDate();
					LocalDate lTanCutOffDate = StringUtils
							.getDateFromString(ConfigReader.getProperty("TAN_CUTOFF_DATE")).toInstant()
							.atZone(ZoneId.systemDefault()).toLocalDate();
					if ((lRequestDate.isEqual(lTdsCutOffData) || lRequestDate.isAfter(lTdsCutOffData))
							&& !((lRequestDate.isEqual(lTanCutOffDate) || lRequestDate.isAfter(lTanCutOffDate))
									&& (lTanNumber == null || lTanNumber.isEmpty()) &&
									(lIsTdsApplicable.equalsIgnoreCase("0") || (lIsTdsApplicable.equalsIgnoreCase("1") &&
											(lTanNumber == null || lTanNumber.isEmpty())) ))) {
						if (pOrder.getWfAction().equals("paymentSuccessful")) {
							lIRevenueService.sellerTdsTransactionStatusHandler(lDBOrder.getSeller().getOrganizationId(),
									pOrder.getNumber(), "Success", pOrder.getPaymentId(), lDBOrder.getPanNumber(),
									lFinancialYear);
						} else if (pOrder.getWfAction().equals("paymentFailed")) {
							lIRevenueService.sellerTdsTransactionStatusHandler(lDBOrder.getSeller().getOrganizationId(),
									pOrder.getNumber(), "Failure", pOrder.getPaymentId(), lDBOrder.getPanNumber(),
									lFinancialYear);
						}
					}

				} else {
					throw new SystemException("1224", "Unable to find record for payment id " + pOrder.getPaymentId());
				}
			} else if (!JSONUtility.isSuccessResponse(lResponse)) {
				throw new SystemException("1224", "Error while updating order payment status");
			}
			
			/* START changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897
			   Added && !pOrder.isNewEinvoice()  */
			if (JSONUtility.isSuccessResponse(lResponse) && (pOrder.getWfAction().equals("paymentSuccessful")) && !pOrder.isEinvoiceGenerated()){
				IRevenueService lIRevenueService =  new RevenueServiceImpl();
				lIRevenueService.insertTransactionEinvoiceData(pOrder,lmDataAccessObject);
			}
			
			/* START changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */
			if(pOrder.isEinvoiceGenerated()) {
				String lQueryToUpdate = QueryHelper.getQueryByName("update_einvoice_reference_paymentid");
				List<Object> updateQueryParams = new ArrayList<>();
				updateQueryParams.add(pOrder.getPaymentId());
				updateQueryParams.add(pOrder.getNumber());
				
				int lQueryStatus = lmDataAccessObject.executeUpdate(lQueryToUpdate, updateQueryParams);
				if (lQueryStatus != 1)
					throw new SystemException("1000", "Unable to update einvoice refernce paymentid");
				if (JSONUtility.isSuccessResponse(lResponse)
						&& pOrder.getWfAction().equals(WfActionConstants.paymentSuccessful)) {
					
					
					IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
					lOrderServiceHelper.updateOrderAdditionalDetails(pOrder, "isTransactionChargesPaid", true);
					GeneratePaymentReceipt generatePaymentReceipt = new GeneratePaymentReceipt();
					generatePaymentReceipt.execute(pOrder);
				}
			}
			/* END changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */
		} catch (Exception e) {
			LOGGER.fatal("Error while updating order payment status", e);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error while updating order payment status");
			throw new SystemException("1224", "Error while updating order payment status");
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving update order payment status lResponse :: " + lResponse);
		}
		return lResponse;
	}

	public JSONObject initiateOrderPayment(String pContractNumber, JSONObject pAddress, String pTanNumber) {
		JSONObject lResponse = new JSONObject();
		TransactionManager lTransactionManager = new TransactionManager();
		try{
			JSONObject lRequestData = new JSONObject();
			Order lOrder = this.getOrder(pContractNumber);
			String lState = pAddress.optString("state", "");
			boolean isTdsApplicable = StringUtils.isNotBlank(pTanNumber);
			
			//GEMPRODSUP-11897-AutoEinvoice-revenue-policy starts
			String lInvoiceNumber = null;
			String lGemRecieptNumber = null;
			JSONObject lTransactionChargeDetails = null;
			if (lOrder.isEinvoiceGenerated()) {
				String lQuery = QueryHelper.getQueryByName("select_einvoice_transaction_details");
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<String> lQueryParam = new ArrayList<>();
				lQueryParam.add(lOrder.getNumber());
				List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery, lQueryParam);
				if (StringUtils.isNotEmpty(lDataList)) {
					lTransactionChargeDetails = new JSONObject(lDataList.get(0).get("TRANSACTION_DETAILS").toString());
					lInvoiceNumber = lDataList.get(0).get("INVOICE_NUMBER").toString();
				}
				String[] lInvoiceNumberArray = lInvoiceNumber.split("-");
				lGemRecieptNumber = "GEMR-" + lInvoiceNumberArray[1] + "-" + lInvoiceNumberArray[2];
			}else {
				lTransactionChargeDetails = this.getTaxPercentage(pContractNumber, lState, isTdsApplicable);
			}
			//GEMPRODSUP-11897-AutoEinvoice-revenue-policy END
			
			BigDecimal lBigDecimalTransactionCharge = new BigDecimal(
					lTransactionChargeDetails.get("net_payable_amount").toString());
			Date dateRequest = new Date();
			Long lCurrentTimeInMillSeconds = dateRequest.getTime();
			String lFinancialYear = DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn());

			String lClientId = ConfigReader.getProperty("PAYMENT_GATEWAY_CLIENT_ID");
			String lClientToken = ConfigReader.getProperty("PAYMENT_GATEWAY_CLIENT_TOKEN");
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

			if (ConfigReader.getProperty("PAYMENT_NEW_CHECKSUM_ENABLED") != null
					&& ConfigReader.getProperty("PAYMENT_NEW_CHECKSUM_ENABLED").equalsIgnoreCase("No")) {
				// Old authenticationtoken
				lAuthenticationData = lPaymentId + ":" + lClientId + ":" + lRequestDate + ":" + lBillNumber + ":"
						+ lTransactionCharge + ":" + lClientToken + ":" + lRedirectURL;
			} else {
				// New authenticationtoken
				lAuthenticationData = lPaymentId + ":" + lClientId + ":" + lRequestDate + ":" + lBillNumber + ":"
						+ lTransactionCharge + ":" + lClientToken + ":" + lRedirectURL + ":" + lBankIfscCode + ":"
						+ lBankAccountNumber + ":" + lBankAccountHolderName + ":" + lOrderId;
			}
			//paymentid:clientid:request_date:token_no:amount:client_token:redirect_url:bank_ifsc_code:sbank_acc_no:sbank_acc_name:orderid

			String lAuthenticationToken = EncryptionUtility.generateMD5(lAuthenticationData);

			lRequestData.put("client_id",lClientId);
			lRequestData.put("payment_id",lPaymentId);
			lRequestData.put("redirect_url",lRedirectURL);
			lRequestData.put("request_date",lRequestDate);
			lRequestData.put("authentication",lAuthenticationToken);
			lRequestData.put("category","Fulfilment-Order-Transaction");
	
			JSONObject lPayload = new JSONObject();
			lPayload.put("bill_number",lBillNumber);
			lPayload.put("bank_ifsc_code",lBankIfscCode);
			lPayload.put("bank_acc_number",lBankAccountNumber);
			lPayload.put("bank_acc_name",lBankAccountHolderName);
			lPayload.put("amount",lTransactionCharge);
			lPayload.put("order_id",lOrderId);
			lPayload.put("buyer_id",lBuyerId);
			//START Changes GEMMISC-611
			lPayload.put("invoice_no", lInvoiceNumber);
			lPayload.put("txn_type",LiteralConstants.TC_AMC_TRANSACTION_TYPE);  
			//END Changes GEMMISC-611
			//CCAvenue
			lPayload.put("billing_name",lOrder.getSeller().getOrganizationName().replace("'", ""));
			String lAddress = pAddress.optString("flatDoorBlock", "") + pAddress.optString("building", "")
					+ pAddress.optString("roadStreetPost", "") + pAddress.optString("areaLocality", "");
			lPayload.put("billing_address",lAddress.replace("'",""));
			lPayload.put("billing_city",pAddress.optString("townCityDistrict", "").replace("'", ""));
			lPayload.put("billing_state",pAddress.optString("state", "").replace("'", ""));
			lPayload.put("billing_zip",pAddress.optString("pinCode", ""));
			lPayload.put("billing_country",pAddress.optString("country", "").replace("'", ""));
			lPayload.put("billing_tel",pAddress.optString("mobileNo", ""));
			lPayload.put("billing_email",pAddress.optString("emailId", ""));
			lPayload.put("product_info", "GEM-TRANSACTION-CHARGES");
			//CCAvenue Uncommented for UAT 
			lPayload.put("request_type","OF");
			lPayload.put("seller_name",lOrder.getSeller().getOrganizationName());
			//commented for Prod
//			lPayload.put("request_ip","-");			
			lRequestData.put("payload",lPayload);
	 		lTransactionManager.begin();

			BigDecimal lTdsTransactionCharge;
			if (lTransactionChargeDetails.has("net_transaction_details")) {
				lTdsTransactionCharge = new BigDecimal (lTransactionChargeDetails.optJSONObject("net_transaction_details")
						.get("TRANSACTION_CHARGE").toString());
			} else {
				lTdsTransactionCharge = new BigDecimal (lTransactionChargeDetails.get("TRANSACTION_CHARGE").toString());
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
			if (!lTransactionChargeDetails.getBoolean("is_new_payment_structure")) {
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get("TRANSACTION_CGST").toString());
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get("TRANSACTION_SGST").toString());
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get("TRANSACTION_IGST").toString());
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get("TRANSACTION_CESS").toString());
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get("TRANSACTION_CHARGE").toString());
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get("PERCENTAGE_CHARGE").toString());
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get("PERCENTAGE_CSGT").toString());
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get("PERCENTAGE_SGST").toString());
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get("PERCENTAGE_IGST").toString());
				lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.get("PERCENTAGE_CESS").toString());
				lOrderPaymentTransactionParamList.add("N");
				lOrderPaymentTransactionParamList.add("Y");
				lOrderPaymentTransactionParamList.add("N");
			} else {
				JSONObject lNetTcDetails = lTransactionChargeDetails.getJSONObject("net_transaction_details");
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get("TRANSACTION_CGST").toString());
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get("TRANSACTION_SGST").toString());
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get("TRANSACTION_IGST").toString());
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get("TRANSACTION_CESS").toString());
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get("TRANSACTION_CHARGE").toString());
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get("PERCENTAGE_CHARGE").toString());
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get("PERCENTAGE_CSGT").toString());
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get("PERCENTAGE_SGST").toString());
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get("PERCENTAGE_IGST").toString());
				lOrderPaymentTransactionParamList.add(lNetTcDetails.get("PERCENTAGE_CESS").toString());
				lOrderPaymentTransactionParamList.add("Y");
				if (lTransactionChargeDetails.getBoolean("is_tc_applicable"))
					lOrderPaymentTransactionParamList.add("Y");
				else
					lOrderPaymentTransactionParamList.add("N");
				if (lTransactionChargeDetails.getBoolean("is_amc_applicable")) {
					lOrderPaymentTransactionParamList.add("Y");
					SellerAmcDetails lSellerAmcDetails = new SellerAmcDetails();
					lSellerAmcDetails.setOrgId(lOrder.getSeller().getOrganizationId());
					lSellerAmcDetails.setPanNumber(lOrder.getSeller().getPanNumber());
					lSellerAmcDetails.setPaymentId(lPaymentId);
					lSellerAmcDetails.setTransactionStatus("Pending");
					lSellerAmcDetails.setAmcFinancialYear(lFinancialYear);
					lSellerAmcDetails.setIsActive("Y");
					lIRevenueService.createSellerAmcDetails(lSellerAmcDetails);
					IOrderServiceHelper orderServiceHelper = new OrderServiceHelperImpl();
					orderServiceHelper.rollBackOrders(lOrder, lMDataAccessObject);
				} else
					lOrderPaymentTransactionParamList.add("N");
			}
			lOrderPaymentTransactionParamList.add(lTransactionChargeDetails.toString());
			lOrderPaymentTransactionParamList.add("Pending");
			lOrderPaymentTransactionParamList.add(lRequestData.toString());
			lOrderPaymentTransactionParamList.add(pAddress.toString());
			lOrderPaymentTransactionParamList
					.add(lTransactionChargeDetails.optBoolean("is_tds_applicable", false) ? 1 : 0);
			lOrderPaymentTransactionParamList.add(lSellerTdsLedgerMaster.getTdsAmount());
			lOrderPaymentTransactionParamList.add(StringUtils.getDateAsString(dateRequest));
			lOrderPaymentTransactionParamList.add(pTanNumber);
			
			//GEMPRODSUP-11897-AutoEinvoice-revenue-policy Start
			 if (lOrder.isEinvoiceGenerated()) {
				 lOrderPaymentTransactionParamList.add(lGemRecieptNumber);
			 }else {
				 lOrderPaymentTransactionParamList.add(WorkflowConstants.EMPTY_STRING);
			 }
			
			// GEMPRODSUP-11897-AutoEinvoice-revenue-policy End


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
			lResponse.put("data", lRequestData);
			lResponse.put("payment_gateway_url", lPaymentGatewayURL);
			lTransactionManager.commit();
			LOGGER.fatal("Before Finally block" );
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
			LOGGER.fatal("Inside finally Rollback done" );
		}
		return lResponse;
	}

	public JSONObject updateOrderPaymentStatus(String pOrderPaymentDetails) {
		JSONObject lResponse = new JSONObject();
		TransactionManager lTransactionManager = new TransactionManager();
		LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
		String lFinancialYear =  DateUtility.getFinancialYearWithoutDate();
		boolean isTransactionRolledBack = false;
		try {
			lTransactionManager.begin();
			JSONObject lJsonResponseData = new JSONObject(pOrderPaymentDetails);
			LoggerUtility.printDebugLog(LOGGER, "OrderTransactionResponse- %s", lJsonResponseData.toString());
			String lResponseCode = "";
			String lResponseStatus = "";
			String lResponseMessage = "";
			String lClientToken = ConfigReader.getProperty("PAYMENT_GATEWAY_CLIENT_TOKEN");
			if (lJsonResponseData.has("response_code")) {
				lResponseCode = lJsonResponseData.getString("response_code");
				if (lJsonResponseData.has("response_status"))
					lResponseStatus = lJsonResponseData.getString("response_status");
				if (lJsonResponseData.has("response_message"))
					lResponseMessage = lJsonResponseData.getString("response_message");
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put("data", "Error while processing payment. Kindly try again.");
			} else if (lJsonResponseData.has("payload")) {
				String lStrTransactionDate = "";
				Date lDateTransactionDate = null;
				String lBankReferenceId = "";
				String lAmountPaid = "";
				String lBillNumber = "";
				String lPaymentStatus = "";
				String lPaymentStatusprev = "";
				String lPaymentGatewayName = "";
				String lOrderId = "";
				String lResponseAuthenticationToken = "";
				/* START changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */
				//String lGemReceiptNumber = "";
				/* END changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */
				if (lJsonResponseData.has("trans_date")) {
					LoggerUtility.printDebugLog(LOGGER, "Inside trans_date");
					try {
						//lStrTransactionDate = "31/03/2024 10:58:53";
						lStrTransactionDate = lJsonResponseData.getString("trans_date");
						SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
						lDateTransactionDate = lTransactionDateFormat.parse(lStrTransactionDate);
					} catch (Exception e) {
						LOGGER.fatal("OrderTransactionDataParseIssue", e);
						lDateTransactionDate = new Date();
					}
				}
				if (lJsonResponseData.has("authentication"))
					lResponseAuthenticationToken = lJsonResponseData.getString("authentication");
				JSONObject lPayloadData = lJsonResponseData.getJSONObject("payload");
				if (lPayloadData.has("bank_reference_id"))
					lBankReferenceId = lPayloadData.getString("bank_reference_id");
				if (lPayloadData.has("amount_paid"))
					lAmountPaid = lPayloadData.getString("amount_paid");
				if (lPayloadData.has("bill_number"))
					lBillNumber = lPayloadData.getString("bill_number");
				if (lPayloadData.has("payment_status"))
                   lPaymentStatus = lPayloadData.getString("payment_status");
				if (lPayloadData.has("paymentgateway_name"))
					lPaymentGatewayName = lPayloadData.getString("paymentgateway_name");
				if (lPayloadData.has("order_id"))
					lOrderId = lPayloadData.getString("order_id");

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
				mailDetails.put("order_number", lOrderId);
				mailDetails.put("contract_number", lOrderId);
				mailDetails.put("reference_number", lBankReferenceId);
				mailDetails.put("gem_reference_number", lBillNumber);
				mailDetails.put("payment_date", lStrTransactionDate);
				mailDetails.put("amount_in_inr", lAmountPaid);
				
				/* START changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */
			//	if (lPaymentStatus.equalsIgnoreCase("Success")) {
			//		int lReceiptNumber = getOrderPaymentReceiptNumber();
			//		Calendar now = Calendar.getInstance();
			//		int year = now.get(Calendar.YEAR);
			//		String yearInString = String.valueOf(year);
			//		lGemReceiptNumber = "GEM-" + yearInString + "-" + lReceiptNumber;
			//	}
				

				
				StringBuilder lStrInsertPaymentTransaction = new StringBuilder(
										QueryHelper.getQueryByName("update_payment_details"));
				Order lOrder = this.getOrder(lOrderId);
				String lGemReceiptNumber = null;
				LoggerUtility.printDebugLog(LOGGER, "Outside Success- %s", lPaymentStatus);
				if (lPaymentStatus.equalsIgnoreCase("Success")) {
					LoggerUtility.printDebugLog(LOGGER, "Inside Success- %s", lPaymentStatus);
					if (lOrder.isEinvoiceGenerated()) {
						LoggerUtility.printDebugLog(LOGGER, "Invoice isEinvoiceGenerated Already");
						lStrInsertPaymentTransaction.append(" where payment_id = ?");
					} else {
						int lReceiptNumber = getOrderPaymentReceiptNumber();
						Calendar now = Calendar.getInstance();
						int year = now.get(Calendar.YEAR);
						String yearInString = String.valueOf(year);
						lGemReceiptNumber = "GEM-" + yearInString + "-" + lReceiptNumber;
						lStrInsertPaymentTransaction.append(" , invoice_number = ? where payment_id = ?");
						LoggerUtility.printDebugLog(LOGGER, "Invoice not generate ");
					}
				} else {
					if (lOrder.isEinvoiceGenerated()) {
						LoggerUtility.printDebugLog(LOGGER, "else if payment not success isEinvoiceGenerated  -%s", lPaymentStatus);
						lStrInsertPaymentTransaction.append(" where payment_id = ?");
					} else {
						lStrInsertPaymentTransaction.append(" , invoice_number = ? where payment_id = ?");
						LoggerUtility.printDebugLog(LOGGER, "else if payment not success -%s", lPaymentStatus);
					}
					
				}
				/* END changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */
				
				//start changes for GEMFMT-2823
				
				  if (lPaymentStatus.equalsIgnoreCase("Failure")) 
				  { 
					  lPaymentStatusprev = "Failure"; 
					  lPaymentStatus = "Waiting"; 
				  } 
				  else if(lPaymentStatus.equalsIgnoreCase("Success")) 
				  { lPaymentStatusprev = "Success"; 
				   	lPaymentStatus= "Waiting"; 
				  }
				 
				 
				//end changes for GEMFMT-2823
				
				List<String> lOrderPaymentTransactionParamList = new ArrayList<>();
				lOrderPaymentTransactionParamList.add(lBankReferenceId);
				lOrderPaymentTransactionParamList.add(lPaymentGatewayName);
				lOrderPaymentTransactionParamList.add(StringUtils.getDateAsString(lDateTransactionDate));
				lOrderPaymentTransactionParamList.add(lJsonResponseData.toString());
				lOrderPaymentTransactionParamList.add(lPaymentStatus);
				//start changes for double verification for failure GEMFMT-2823
				lOrderPaymentTransactionParamList.add(lPaymentStatusprev);
				//end changes for double verification for failure GEMFMT-2823
				/* START changes for AutoEinvoice-revenue-policy - GEMPRODSUP-11897 */
				if(!lOrder.isEinvoiceGenerated()){
					lOrderPaymentTransactionParamList.add(lGemReceiptNumber);
				}
				/* END changes for AutoEinvoice-revenue-policy - GEMPRODSUP-11897 */
				lOrderPaymentTransactionParamList.add(lBillNumber);
					
				int lQueryStatus = lMDataAccessObject.executeUpdate(lStrInsertPaymentTransaction.toString()  ,
						lOrderPaymentTransactionParamList);
				LoggerUtility.printDebugLog(LOGGER, "Query execute ");
				if (lQueryStatus != 1)
					throw new SystemException("1000", "Unable to update payment transaction");
				IRevenueService lIRevenueService = new RevenueServiceImpl();
				if (lPaymentStatus.equalsIgnoreCase("Success")) {
					lOrder.setWfAction("paymentSuccessful");
					lOrder.setPaymentId(lBillNumber);
					lOrder.setPaymentTransactionCharge(new BigDecimal(lAmountPaid));
					JSONObject lOrderPaymentResponse = this.updateOrderPaymentStatus(lOrder);

					lFinancialYear =  DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn());
					
					if (!JSONUtility.isSuccessResponse(lOrderPaymentResponse)) {
						isTransactionRolledBack = true;		
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.PENDING);
						lPaymentStatus = WorkflowConstants.PENDING;
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					}
					
				} else if (lPaymentStatus.equalsIgnoreCase("Pending") || lPaymentStatus.equalsIgnoreCase("Awaited") || lPaymentStatus.equalsIgnoreCase("Waiting")) {
					/*IOrderService lIOrderService = new OrderServiceImpl();
					Order lOrder = lIOrderService.getOrder(lOrderId);
					lOrder.setPaymentId(lBillNumber);
					lOrder.setPaymentTransactionCharge(new BigDecimal(lAmountPaid));
					lOrder.setWfAction("paymentPending");
					lIOrderService.updateOrderPaymentStatus(lOrder);*/
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.PENDING);
				} else if (lPaymentStatus.equalsIgnoreCase("Failure") || lPaymentStatus.equalsIgnoreCase("Aborted")
						|| lPaymentStatus.equalsIgnoreCase("Cancelled") || lPaymentStatus.equalsIgnoreCase("Invalid")
						|| lPaymentStatus.equalsIgnoreCase("Unsuccessful")
						|| lPaymentStatus.equalsIgnoreCase("Fraud")) {
					lOrder.setWfAction("paymentFailed");
					lOrder.setPaymentId(lBillNumber);
					JSONObject lOrderPaymentResponse = this.updateOrderPaymentStatus(lOrder);
					if (lPayloadData.has("payment_remarks"))
						lResponseMessage = lPayloadData.getString("payment_remarks");

					lFinancialYear =  DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn());
					if (!JSONUtility.isSuccessResponse(lOrderPaymentResponse)) {
						isTransactionRolledBack = true;		
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.PENDING);
						lPaymentStatus = WorkflowConstants.PENDING;
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					}
				}
				lResponse.put("data", lPayloadData);
				if(!isTransactionRolledBack) {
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
				String pdfstorepath = ConfigReader.getProperty("PAYMENT_CHARGE_INVOICE_STORAGE_PATH");
				String lPaymentId = lOrder.getPaymentId();
				String lPercentageQuery = "select DATE_FORMAT(TRANSACTION_DATE,'%d-%b-%Y') as TRANSACTION_DATE FROM ORDER_PAYMENT_TRANSACTION where PAYMENT_ID = ?";
				LMDataAccessObject lAccessObject = new LMDataAccessObject();
				List<String> lQueryParam = new ArrayList<String>();
				lQueryParam.add(lPaymentId);
				List<HashMap<String, Object>> lPercentageQueryResult = lAccessObject.fetchValues(lPercentageQuery,
						lQueryParam);
				String lTransactionDate = lPercentageQueryResult.get(0).get("TRANSACTION_DATE").toString();
				SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd-MMM-yyyy");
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
		try {
			JSONObject pAmendmentDetailsJSON = new JSONObject(pInputDetails);
			String lTransactionCutChargeLimit = ConfigReader.getProperty("transactionCutChargeLimit");
			lDbOrder = getOrder(pOrderNumber);
			if (lDbOrder == null) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order not found invalid order number");
			} else {
				
				//start changes GEMMISC-2807
				if (lDbOrder.getWfStage().equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_CANCELLED)) {
					lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.Status_CANCELLATION_ALREADY_ACTIONED);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order already in cancelled State");
					return lResponse;
				}
				//end changes GEMMISC-2807
				
				if (lDbOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES)) {
					
						try
						{
							Long contractEndDate = lDbOrder.getContract().getEnd_date().getTime();
							if(!StringUtils.isEmpty(lnewContractEndDate))
							{
								contractEndDate=StringUtils.getDateFromString(lnewContractEndDate).getTime();
							}
							Long currentDateTime = new Date().getTime();
							
							if((contractEndDate<currentDateTime) && lDbOrder.isPartialOrderEligible()) 
							{
								if((lDbOrder.getWfStage().equals(WorkflowConstants.GEMORDER_STAGE_ORDER_FULFILLMENTINPROGRESS) && lDbOrder.getWfStatus().equals(WorkflowConstants.GEMORDER_STAGE_ORDER_FULFILLMENTINPROGRESS)))
								{
									lDbOrder.setWfAction(WorkflowConstants.WFACTION_ORDER_PARTIAL_COMPLETED);
									lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
											LiteralConstants.MSG_ORDER_MODIFIED_SUCCESSFULLY);
									if (!StringUtils.isEmpty(pRejectionReason))
									{
										lDbOrder.setRejectionReason(pRejectionReason);
									}
									lDbOrder.setBuyerCancellationrequestDate(new Date());
									updateAndRoute(lDbOrder);
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								}
								else
								{
									lDbOrder.setRejectionReason(pRejectionReason);
									lDbOrder.setBuyerCancellationrequestDate(new Date());
									lResponse = cancelOrder(lDbOrder);
									lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
									MailNotificationUtility.orderCancelledByBuyerMailToSeller(lDbOrder);

								}
								return lResponse;
							}
						}
						catch (Exception exception)
						{
							LOGGER.fatal("Exception while cancel order :: ", exception);
							try {
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Failure while cancel order");
								return lResponse;
							} catch (JSONException jsonException) {
								LOGGER.fatal("Exception While parsing to failure response into jsonObject :: ",
										jsonException);
							}
						}
					
					if(lDbOrder.isUberInvoice()){
						try {
							lDbOrder.setRejectionReason(pRejectionReason);
							lDbOrder.setBuyerCancellationrequestDate(new Date());
							
						     	lResponse = cancelOrder(lDbOrder);
							
							
							lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
							return lResponse;
						} catch (Exception exception) {
							LOGGER.fatal("Exception while cancel order :: ", exception);
							try {
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Failure while cancel order");
								return lResponse;
							} catch (JSONException jsonException) {
								LOGGER.fatal("Exception While parsing to failure response into jsonObject :: ",
										jsonException);
							}
						}
					}
					
					else if (pAmendmentDetailsJSON.has("is_buyer_rejected")
							&& !pAmendmentDetailsJSON.isNull("is_buyer_rejected")) {
						boolean lIsBuyerRejected = pAmendmentDetailsJSON.getBoolean("is_buyer_rejected");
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
									if (pAmendmentDetailsJSON.has("cancellation_remarks")
											&& !pAmendmentDetailsJSON.isNull("cancellation_remarks")) {
										JSONObject lAdditionalDetails = null;
										if (StringUtils.isEmpty(lDbOrder.getAdditionalDetails())) {
											lAdditionalDetails = new JSONObject();
											lAdditionalDetails.put("buyer_remark", pAmendmentDetailsJSON.get("cancellation_remarks"));
										} else {
											lAdditionalDetails = new JSONObject(lDbOrder.getAdditionalDetails());
											lAdditionalDetails.put("buyer_remark", pAmendmentDetailsJSON.get("cancellation_remarks"));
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
								LOGGER.fatal("Exception while cancel order :: ", exception);
								try {
									lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Failure while cancel order");
								} catch (JSONException jsonException) {
									LOGGER.fatal("Exception While parsing to failure response into jsonObject :: ",
											jsonException);
								}
							}
							
							return lResponse;
						}
					} else if (pAmendmentDetailsJSON.has("is_buyer_revoked_before_seller_action")
							&& !pAmendmentDetailsJSON.isNull("is_buyer_revoked_before_seller_action")) {
						boolean lIsBuyerRevoked = pAmendmentDetailsJSON
								.getBoolean("is_buyer_revoked_before_seller_action");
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
					} else if (pAmendmentDetailsJSON.has("is_buyer_dropped_after_seller_rejection")
							&& !pAmendmentDetailsJSON.isNull("is_buyer_dropped_after_seller_rejection")) {
						boolean lIsBuyerDroppedRequest = pAmendmentDetailsJSON
								.getBoolean("is_buyer_dropped_after_seller_rejection");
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
					} else if (pAmendmentDetailsJSON.has("is_auto_dropped_after_seller_rejection")
							&& !pAmendmentDetailsJSON.isNull("is_auto_dropped_after_seller_rejection")) {
						boolean lIsBuyerAutoDroppedRequest = pAmendmentDetailsJSON
								.getBoolean("is_auto_dropped_after_seller_rejection");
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
				} if (lDbOrder.getTotal().getValue().compareTo(new BigDecimal(lTransactionCutChargeLimit)) == -1) {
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
							LOGGER.fatal("Exception while cancel order :: ", exception);
							try {
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Failure while cancel order");
								return lResponse;
							} catch (JSONException jsonException) {
								LOGGER.fatal("Exception While parsing to failure response into jsonObject :: ",
										jsonException);
							}
						}
					} else if (pAmendmentDetailsJSON.has(LiteralConstants.IS_PARTIAL_CANCELLATION)
							&& !pAmendmentDetailsJSON.isNull(LiteralConstants.IS_PARTIAL_CANCELLATION) && pAmendmentDetailsJSON
									.getBoolean(LiteralConstants.IS_PARTIAL_CANCELLATION)) {
						
						if (lDbOrder.getWfStage()
								.equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_FULFILLMENTINPROGRESS)
								&& lDbOrder.isPartialOrderEligible()) {
							List<Consignee> consigneesList = lDbOrder.getConsignees();
							Date lMaxDeliveryDate = null;
							for (Consignee consignee : consigneesList) {
								Shipment parentShipment = consignee.getParentShipment();
								List<ShipmentItem> parentShipmentItemList = parentShipment.getShipment_items();
								for (ShipmentItem parentShipmentItem : parentShipmentItemList) {
									Long itemExpectedDeliveryDate = parentShipmentItem.getExpected_delivery_date()
											.getTime();
									Long currentDateTime = new Date().getTime();
									if (currentDateTime > itemExpectedDeliveryDate) {
										lDbOrder.setWfAction(WorkflowConstants.WFACTION_ORDER_PARTIAL_COMPLETED);
										lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
										lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
												LiteralConstants.MSG_ORDER_MODIFIED_SUCCESSFULLY);
									}
									else {
										lDbOrder.setWfAction(WorkflowConstants.WFACTION_REQUEST_FOR_PARTIAL_CLOSURE_BY_BUYER);
										lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.PENDING);
										lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
												LiteralConstants.PARTIAL_CANCELLATION_SUCCESS_MSG);
									}
								}
							}
							if (!StringUtils.isEmpty(pRejectionReason))
								lDbOrder.setRejectionReason(pRejectionReason);
							lDbOrder.setBuyerCancellationrequestDate(new Date());
							updateAndRoute(lDbOrder);
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						} else {
							lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									LiteralConstants.ORDER_CANCELLATION_FAILURE_MSG);
						}
						return lResponse;
					}
					// IS_BUYER_REVOKED_BEFORE_SELLER_ACTION for goods 
						else if (pAmendmentDetailsJSON.has(LiteralConstants.IS_BUYER_REVOKED_BEFORE_SELLER_ACTION)
								&& !pAmendmentDetailsJSON.isNull(LiteralConstants.IS_BUYER_REVOKED_BEFORE_SELLER_ACTION)
								&& pAmendmentDetailsJSON
										.getBoolean(LiteralConstants.IS_BUYER_REVOKED_BEFORE_SELLER_ACTION)) {
							if (lDbOrder.getWfAction().equalsIgnoreCase(
									WorkflowConstants.WFACTION_REQUEST_FOR_PARTIAL_CLOSURE_BY_BUYER)) {
								lDbOrder.setWfAction(WorkflowConstants.WFACTION_PARTIAL_REQUEST_REJECTED_BY_SELLER);
								if (!StringUtils.isEmpty(pRejectionReason)) {
									lDbOrder.setRejectionReason(pRejectionReason);
								}
								updateAndRoute(lDbOrder);
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										"Cancellation Request Revoke By Buyer");
							} else {
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										"Already Action Taken By Seller");
							}
							return lResponse;
						}
					 else if (lDbOrder.getWfStage().equals(WorkflowConstants.GEMORDER_STAGE_ORDER_PLACED) && (lDbOrder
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
								&& pAmendmentDetailsJSON.has("is_amendment")
								&& pAmendmentDetailsJSON.getBoolean("is_amendment") == true) {
							if (StringUtils.isNotBlank(lnewContractEndDate)) {
								lDbOrder.setNewContractEndDate(StringUtils.getDateFromString(lnewContractEndDate));
							} else {
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										"Missing / Invalid new_contract_end_date");
								return lResponse;
							}
						}
						try {
							if (pAmendmentDetailsJSON.has("is_amendment")
									&& pAmendmentDetailsJSON.getBoolean("is_amendment") == true) {
								IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
								lOrderServiceHelper.orderAmendmentRequest(pInputDetails);
							} 
							
							
							updateAndRoute(lDbOrder);
							
						
							if (LOGGER.isDebugEnabled()) {
								LOGGER.debug("Order Successfully moved to "
										+ WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER + " stage"
										+ pOrderNumber);
							}
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									"Order successfully redirected to seller confirmation for cancellation request");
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
							
							
							
						}
						
						catch (JSONException | SystemException exception) {
							LOGGER.fatal(
									"Exception in updateAndRoute while putting the order into buyer cancellation request stage ::",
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
							LOGGER.fatal("Exception while cancel order :: ", exception);
							try {
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Failure while cancel order");
								return lResponse;
							} catch (JSONException jsonException) {
								LOGGER.fatal("Exception While parsing to failure response into jsonObject :: ",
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
							if (pAmendmentDetailsJSON.has("is_amendment")
									&& pAmendmentDetailsJSON.getBoolean("is_amendment") == true) {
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
							if (totalNoOfRecords <= 0 || lDbOrder.getIsBidEpbgEnable().equalsIgnoreCase("Yes")) {
							     	lResponse = cancelOrder(lDbOrder);
							     	
							     	lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
									MailNotificationUtility.notifySellerForCancellationOrderDuetoNonpayment(
											lDbOrder.getContract().getNumber());
								return lResponse;
						}
							lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_BY_BUYER);
							updateAndRoute(lDbOrder);
							if (LOGGER.isDebugEnabled()) {
								LOGGER.debug("Order Successfully moved to "
										+ WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER + " stage"
										+ pOrderNumber);
							}
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									"Order successfully redirected to seller confirmation for cancellation request");
							lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_PENDING);
							if(lDbOrder.getOffering_type()
									.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)) {
								MailNotificationUtility.buyerCancellationRequestMailToSellerForService(lDbOrder);
							}else {
							MailNotificationUtility.buyerCancellationRequestMailToSeller(lDbOrder);
							}
						} catch (JSONException | SystemException exception) {
							LOGGER.fatal(
									"Exception in updateAndRoute while putting the order into buyer cancellation request stage ::",
									exception);
						}
					} else if (((lDbOrder.getWfStatus().equals("WaitingForPaymentConfirmation")))) {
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
								&& pAmendmentDetailsJSON.has("is_amendment")
								&& pAmendmentDetailsJSON.getBoolean("is_amendment") == true) {
							if (StringUtils.isNotBlank(lnewContractEndDate)) {
								lDbOrder.setNewContractEndDate(StringUtils.getDateFromString(lnewContractEndDate));
							} else {
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										"Missing / Invalid new_contract_end_date");
								return lResponse;
							}
						}
						try {
							if (pAmendmentDetailsJSON.has("is_amendment")
									&& pAmendmentDetailsJSON.getBoolean("is_amendment") == true) {
								IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
								lOrderServiceHelper.orderAmendmentRequest(pInputDetails);
							}
							
							updateAndRoute(lDbOrder);
							
						
							if (LOGGER.isDebugEnabled()) {
								LOGGER.debug("Order Successfully moved to "
										+ WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER + " stage"
										+ pOrderNumber);
							}
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									"Order successfully redirected to seller confirmation for cancellation request");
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
									"Exception in updateAndRoute while putting the order into buyer cancellation request stage ::",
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
						/*if (lDbOrder.getOffering_type()
								.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)
								&& lDbOrder.getPaymentId().equals("-1")
								&& lDbOrder.getIsBidEpbgEnable().equalsIgnoreCase("Yes")) {
							lResponse = cancelOrder(lDbOrder);
							lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
							MailNotificationUtility.notifySellerForCancellationOrderDuetoNonpayment(
									lDbOrder.getContract().getNumber());
							return lResponse;
						}*/
						if (lDbOrder.getBuyerCancellationrequestDate() != null
								&& lDbOrder.getContract().getStart_date() != null
								&& lDbOrder.getBuyerCancellationrequestDate()
										.compareTo(lDbOrder.getContract().getStart_date()) > 0
								&& pAmendmentDetailsJSON.has("is_amendment")
								&& pAmendmentDetailsJSON.getBoolean("is_amendment") == true) {
							if (StringUtils.isNotBlank(lnewContractEndDate)) {
								lDbOrder.setNewContractEndDate(StringUtils.getDateFromString(lnewContractEndDate));
							} else {
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										"Missing / Invalid new_contract_end_date");
								return lResponse;
							}
						}
						try {
							if (pAmendmentDetailsJSON.has("is_amendment")
									&& pAmendmentDetailsJSON.getBoolean("is_amendment") == true) {
								IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
								lOrderServiceHelper.orderAmendmentRequest(pInputDetails);
							}
							updateAndRoute(lDbOrder);
							if (LOGGER.isDebugEnabled()) {
								LOGGER.debug("Order Successfully moved to "
										+ WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER + " stage"
										+ pOrderNumber);
							}
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									"Order successfully redirected to seller confirmation for cancellation request");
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
									&& lDbOrder.getIsBidEpbgEnable().equalsIgnoreCase("No")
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
									"Exception in updateAndRoute while putting the order into buyer cancellation request stage ::",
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
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
								MailNotificationUtility.orderCancelledByBuyerMailToSeller(lDbOrder);
								return lResponse;
							} else {
								lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_BY_BUYER);
								lDbOrder.setBuyerCancellationrequestDate(new Date());
								lDbOrder.setRejectionReason(pRejectionReason);
								updateAndRoute(lDbOrder);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										"Order successfully redirected to seller confirmation for cancellation request");
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_PENDING);
								MailNotificationUtility.buyerCancellationRequestMailToSeller(lDbOrder);

							}
						} else {
							lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_BY_BUYER);
							lDbOrder.setBuyerCancellationrequestDate(new Date());
							lDbOrder.setRejectionReason(pRejectionReason);
							if (lDbOrder.getBuyerCancellationrequestDate() != null
									&& lDbOrder.getContract().getStart_date() != null
									&& lDbOrder.getBuyerCancellationrequestDate()
											.compareTo(lDbOrder.getContract().getStart_date()) > 0
									&& pAmendmentDetailsJSON.has("is_amendment")
									&& pAmendmentDetailsJSON.getBoolean("is_amendment") == true) {
								if (StringUtils.isNotBlank(lnewContractEndDate)) {
									lDbOrder.setNewContractEndDate(StringUtils.getDateFromString(lnewContractEndDate));
								} else {
									lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.FAILURE);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
											"Missing / Invalid new_contract_end_date");
									return lResponse;
								}
							}
							try {
								if (pAmendmentDetailsJSON.has("is_amendment")
										&& pAmendmentDetailsJSON.getBoolean("is_amendment") == true) {
									IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
									lOrderServiceHelper.orderAmendmentRequest(pInputDetails);
								}
								updateAndRoute(lDbOrder);
								if (LOGGER.isDebugEnabled()) {
									LOGGER.debug("Order Successfully moved to "
											+ WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER
											+ " stage" + pOrderNumber);
								}
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										"Order successfully redirected to seller confirmation for cancellation request");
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
										&& lDbOrder.getIsBidEpbgEnable().equalsIgnoreCase("No")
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
										"Exception in updateAndRoute while putting the order into buyer cancellation request stage ::",
										exception);
							}

						}

					} 
				
				//changes of GEMMISC-4631
				
				else if ((lDbOrder.getWfStage()
						.equals(WorkflowConstants.GEMORDER_STAGE_ORDER_PLACED)
						&& lDbOrder.getWfStatus()
								.equals(WorkflowConstants.GEMORDER_STAGE_ORDER_WaitingForEpbgConfirmation))) {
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
							lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
							MailNotificationUtility.orderCancelledByBuyerMailToSeller(lDbOrder);
							return lResponse;
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									"Buyer is not allowed to cancel the order in this stage.");
							lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
						}
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
								"Buyer is not allowed to cancel the order in this stage.");
						lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
					}
				}
				}
				
				
				
				//End of GEMMISC-4631
				
				
				
				
				else if ((lDbOrder.getTotal().getValue().compareTo(new BigDecimal(lTransactionCutChargeLimit)) == 1)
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
							LOGGER.fatal("Exception while cancel order :: ", exception);
							try {
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Failure while cancel order");
								return lResponse;
							} catch (JSONException jsonException) {
								LOGGER.fatal("Exception While parsing to failure response into jsonObject :: ",
										jsonException);
							}
						}
					}
					
					
					//changes of GEMMISC-4631 for more than 30L
					
					else if ((lDbOrder.getWfStage()
							.equals(WorkflowConstants.GEMORDER_STAGE_ORDER_PLACED)
							&& lDbOrder.getWfStatus()
									.equals(WorkflowConstants.GEMORDER_STAGE_ORDER_WaitingForEpbgConfirmation))) {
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
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
								MailNotificationUtility.orderCancelledByBuyerMailToSeller(lDbOrder);
								return lResponse;
							} 
							 else {
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
											"Buyer is not allowed to cancel the order in this stage.");
									lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
								}
						
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									"Buyer is not allowed to cancel the order in this stage.");
							lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
						}
					}
					
					
					
					
					//End of GEMMISC-4631
					
					
					
					
					
					// for services
					else if ((lDbOrder.getWfStatus().equals(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT)
							&& lDbOrder.getOffering_type()
									.equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES))) {
						lDbOrder.setBuyerCancellationrequestDate(new Date());
						lDbOrder.setRejectionReason(pRejectionReason);
						try {
							if (pAmendmentDetailsJSON.has("is_amendment")
									&& pAmendmentDetailsJSON.getBoolean("is_amendment") == true) {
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
							if (totalNoOfRecords <= 0 || lDbOrder.getIsBidEpbgEnable().equalsIgnoreCase("Yes")) {
								
								
								lResponse = cancelOrder(lDbOrder);
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
								MailNotificationUtility.notifySellerForCancellationOrderDuetoNonpayment(
										lDbOrder.getContract().getNumber());
								
								
								return lResponse;
							}
							lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_BY_BUYER);
							updateAndRoute(lDbOrder);
							if (LOGGER.isDebugEnabled()) {
								LOGGER.debug("Order Successfully moved to "
										+ WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER + " stage"
										+ pOrderNumber);
							}
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									"Order successfully redirected to seller confirmation for cancellation request");
							lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_PENDING);
							if(lDbOrder.getOffering_type()
									.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)) {
								MailNotificationUtility.buyerCancellationRequestMailToSellerForService(lDbOrder);
							}else {
							MailNotificationUtility.buyerCancellationRequestMailToSeller(lDbOrder);
							}
						} catch (JSONException | SystemException exception) {
							LOGGER.fatal(
									"Exception in updateAndRoute while putting the order into buyer cancellation request stage ::",
									exception);
						}
					}
					// ------------------------------Case 2 greater
					else if (( (lDbOrder.getWfStatus().equals("WaitingForPaymentConfirmation")
									|| (lDbOrder.getWfStatus().equals("WaitingForSellerConfirmation"))))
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
								&& pAmendmentDetailsJSON.has("is_amendment")
								&& pAmendmentDetailsJSON.getBoolean("is_amendment") == true) {
							if (StringUtils.isNotBlank(lnewContractEndDate)) {
								lDbOrder.setNewContractEndDate(StringUtils.getDateFromString(lnewContractEndDate));
							} else {
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										"Missing / Invalid new_contract_end_date");
								return lResponse;
							}
						}
						try {
							if (pAmendmentDetailsJSON.has("is_amendment")
									&& pAmendmentDetailsJSON.getBoolean("is_amendment") == true) {
								IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
								lOrderServiceHelper.orderAmendmentRequest(pInputDetails);
							}
							updateAndRoute(lDbOrder);
							if (LOGGER.isDebugEnabled()) {
								LOGGER.debug("Order Successfully moved to "
										+ WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER + " stage"
										+ pOrderNumber);
							}
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									"Order successfully redirected to seller confirmation for cancellation request");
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
									"Exception in updateAndRoute while putting the order into buyer cancellation request stage ::",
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
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
								MailNotificationUtility.orderCancelledByBuyerMailToSeller(lDbOrder);
								return lResponse;
							} else {
								lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_BY_BUYER);
								lDbOrder.setBuyerCancellationrequestDate(new Date());
								lDbOrder.setRejectionReason(pRejectionReason);
								updateAndRoute(lDbOrder);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										"Order successfully redirected to seller confirmation for cancellation request");
								lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_PENDING);
								MailNotificationUtility.buyerCancellationRequestMailToSeller(lDbOrder);
							}
						} else {
							lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_BY_BUYER);
							lDbOrder.setBuyerCancellationrequestDate(new Date());
							lDbOrder.setRejectionReason(pRejectionReason);
							if (lDbOrder.getBuyerCancellationrequestDate() != null
									&& lDbOrder.getContract().getStart_date() != null
									&& lDbOrder.getBuyerCancellationrequestDate()
											.compareTo(lDbOrder.getContract().getStart_date()) > 0
									&& pAmendmentDetailsJSON.has("is_amendment")
									&& pAmendmentDetailsJSON.getBoolean("is_amendment") == true) {
								if (StringUtils.isNotBlank(lnewContractEndDate)) {
									lDbOrder.setNewContractEndDate(StringUtils.getDateFromString(lnewContractEndDate));
								} else {
									lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.FAILURE);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
											"Missing / Invalid new_contract_end_date");
									return lResponse;
								}
							}
							try {
								if (pAmendmentDetailsJSON.has("is_amendment")
										&& pAmendmentDetailsJSON.getBoolean("is_amendment") == true) {
									IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
									lOrderServiceHelper.orderAmendmentRequest(pInputDetails);
								}
								
								updateAndRoute(lDbOrder);
								
								if (LOGGER.isDebugEnabled()) {
									LOGGER.debug("Order Successfully moved to "
											+ WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER
											+ " stage" + pOrderNumber);
								}
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										"Order successfully redirected to seller confirmation for cancellation request");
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
										&& lDbOrder.getIsBidEpbgEnable().equalsIgnoreCase("No")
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
										"Exception in updateAndRoute while putting the order into buyer cancellation request stage ::",
										exception);
							}
						}
					}
					
					else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
								"Buyer is not allowed to cancel the order in this stage.");
						lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
					}
				} 
				//start changes GEMMISC-2807
				else if (lDbOrder.getWfStage().equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER)) {
					lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.Status_ALREADY_PENDING);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
							LiteralConstants.Cancel_Requestaccept_Pending_MSG);
					return lResponse;
				}
				//end changes GEMMISC-2807
				
				else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
							"Buyer is not allowed to cancel the order in this stage.");
					lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
				
				
			
				}}
		} catch (JSONException e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (Exception exception) {
				LOGGER.fatal("Exception While parsing to failure response into jsonObject :: ", exception);
			}
		} catch (SystemException e) {
			LOGGER.fatal("Exception while get order " + pOrderNumber, e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (Exception exception) {
				LOGGER.fatal("Exception While parsing to failure response into jsonObject :: ", exception);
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
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input");
				return lResponse;
			} catch (JSONException jsonException) {
				LOGGER.fatal("Exception while parsing failure response into :: ", jsonException);
			}
		}
		Order lDbOrder = null;
		try {
			lDbOrder = getOrder(orderNumber);
		} catch (SystemException systemException) {
			LOGGER.fatal("Exception while getting order to cancel :: ", systemException);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "System Exception");
				return lResponse;
			} catch (JSONException jsonException) {
				LOGGER.fatal("Exception while parsing failure response into :: ", jsonException);
			}
		}
		try {
			String lTransactionCutChargeLimit = ConfigReader.getProperty("transactionCutChargeLimit");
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
					} else if(lDbOrder.getWfStage().equalsIgnoreCase(WorkflowConstants.WFSTATUS_WAITING_FOR_PARTIAL_CLOSURE)){
						if(StringUtils.isNotBlank(reason))
						lDbOrder.setReason(reason);	
						lDbOrder.setWfAction(WorkflowConstants.WFACTION_PARTIAL_REQUEST_ACCEPTED_BY_SELLER);					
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
					if((lDbOrder.getWfAction().equalsIgnoreCase(WorkflowConstants.WFACTION_REQUEST_FOR_PARTIAL_CLOSURE_BY_BUYER))) {
						if(StringUtils.isNotBlank(reason))
							lDbOrder.setReason(reason);	
						lDbOrder.setWfAction(WorkflowConstants.WFACTION_PARTIAL_REQUEST_REJECTED_BY_SELLER);
						lDbOrder.setSellerResponseOnCancellationRequest(reason);
						if (!StringUtils.isEmpty(sellerRemark) && sellerRemark!=null) {
							JSONObject lAdditionalDetails = null;
							if (StringUtils.isEmpty(lDbOrder.getAdditionalDetails())) {
								lAdditionalDetails = new JSONObject();
								lAdditionalDetails.put("seller_remark", sellerRemark);
							} else {
								lAdditionalDetails = new JSONObject(lDbOrder.getAdditionalDetails());
								lAdditionalDetails.put("seller_remark", sellerRemark);
							}
							lDbOrder.setAdditionalDetails(lAdditionalDetails.toString());
							}
						updateAndRoute(lDbOrder);
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
								"order cancellation request not accepted by seller");
						return lResponse;
					}
					else if(!(lDbOrder.getWfAction().equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_CANCELLED))&&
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
						lAdditionalDetails.put("seller_remark", sellerRemark);
					} else {
						lAdditionalDetails = new JSONObject(lDbOrder.getAdditionalDetails());
						lAdditionalDetails.put("seller_remark", sellerRemark);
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
							"order cancellation request not accepted by seller");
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
					} else if(lDbOrder.getWfStage().equalsIgnoreCase(WorkflowConstants.WFSTATUS_WAITING_FOR_PARTIAL_CLOSURE)){
						if(StringUtils.isNotBlank(reason))
						lDbOrder.setReason(reason);	
						lDbOrder.setWfAction(WorkflowConstants.WFACTION_PARTIAL_REQUEST_ACCEPTED_BY_SELLER);					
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
						if((lDbOrder.getWfAction().equalsIgnoreCase(WorkflowConstants.WFACTION_REQUEST_FOR_PARTIAL_CLOSURE_BY_BUYER))) {
							if(StringUtils.isNotBlank(reason))
								lDbOrder.setReason(reason);	
							lDbOrder.setWfAction(WorkflowConstants.WFACTION_PARTIAL_REQUEST_REJECTED_BY_SELLER);
							lDbOrder.setSellerResponseOnCancellationRequest(reason);
							updateAndRoute(lDbOrder);
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									"order cancellation request not accepted by seller");
							return lResponse;
						}
						String query = "select `TRANSACTION_STATUS` from order_payment_transaction where `PAYMENT_ID` = ? and contract_number = ?";
						List<String> queryParams = new ArrayList();
						queryParams.add(lDbOrder.getPaymentId());
						queryParams.add(lDbOrder.getContract().getNumber());
						LMDataAccessObject accessObject = new LMDataAccessObject();
						List<HashMap<String, Object>> queryResult = accessObject.fetchValues(query, queryParams);
						if (queryResult != null) {
							String status = queryResult.get(0).get("TRANSACTION_STATUS").toString();
							if (status.equals("Pending")) {
								lDbOrder.setRejectionReason("");
								lDbOrder.setWfAction("paymentPending");
								updateAndRoute(lDbOrder);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										"order cancellation request not accepted by seller");
								return lResponse;
							} else if (status.equals("Success") && lDbOrder.getAcceptanceDate() == null) {
								lDbOrder.setRejectionReason("");
								lDbOrder.setWfAction("paymentSuccessOrderNotAccpted");
								updateAndRoute(lDbOrder);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										"order cancellation request not accepted by seller");
								return lResponse;
							} else if (status.equals("Success") && lDbOrder.getAcceptanceDate() != null) {
								lDbOrder.setWfAction("paymentSuccessAndOrderAccpted");
								lDbOrder.setRejectionReason("");
								updateAndRoute(lDbOrder);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										"order cancellation request not accepted by seller");
								return lResponse;
							} else if (status.equals("Failure")) {
								lDbOrder.setRejectionReason("");
								lDbOrder.setWfAction("paymentFailure");
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
										"order cancellation request not accepted by seller");
								return lResponse;
							}
						} else if (lDbOrder.getOffering_type()
								.equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_GOODS) && 
								lDbOrder.getSeller().getOrderTransactionEbgEnabled().equalsIgnoreCase("Yes")) {
							lDbOrder.setRejectionReason("");
							lDbOrder.setWfAction(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_REJECTED_BY_SELLER);
							updateAndRoute(lDbOrder);
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									"order cancellation request not accepted by seller");
							return lResponse;
						}else if (lDbOrder.getOffering_type()
								.equalsIgnoreCase(WorkflowConstants.ORDER_ITEM_OFFERING_TYPE_SERVICES)) {
							lDbOrder.setRejectionReason("");
							lDbOrder.setWfAction("paymentNotInitiate");
							updateAndRoute(lDbOrder);
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
									"order cancellation request not accepted by seller");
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
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "System Exception");
			} catch (JSONException jsonException) {
				LOGGER.fatal("Exception while parsing failure response into :: ", jsonException);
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
		if (StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null && lDataList.get(0).get("value") != null) {
			lReceiptNumber = Integer.parseInt(lDataList.get(0).get("value").toString());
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
				lQueryParamList.add(lConsumbaleJson.getString("is_approved"));
				if (lConsumbaleJson.getString("is_approved").equalsIgnoreCase("true")) {
					lQueryParamList.add(WorkflowConstants.WAITING_FOR_SELLER_REVIEW);
					lQueryParamList.add(WorkflowConstants.WAITING_FOR_SELLER_REVIEW);
				} else if (lConsumbaleJson.getString("is_approved").equalsIgnoreCase("false")) {
					lQueryParamList.add(WorkflowConstants.WAITING_FOR_SELLER_REVIEW);
					lQueryParamList.add(WorkflowConstants.WAITING_FOR_SELLER_REVIEW);
					lNoOfRejectedResource++;
					JSONObject lResourceJSONObject = new JSONObject();
					lResourceJSONObject.put("resource_name", lConsumbaleJson.getString("slot"));
					lResourceJSONArray.put(lResourceJSONObject);
				}
				lQueryParamList.add(lConsumbaleJson.getString("consumable_unit_data_id"));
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
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Aggregate cycle Status Not updated");
			}
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Aggregate cycle Status updated successfully");
		} catch (Exception exception) {
			LOGGER.fatal("Exception while update aggregate cycle status ", exception);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Aggregate cycle Status Not updated");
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
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String lCurrentAggregateQuery = "select wfStatus, contract_number from service_aggregate_cycle where aggregate_cycle_id = ? and is_active = 'Y'";
			List<String> lCurrentAggregateInputParam = new ArrayList<>();
			lCurrentAggregateInputParam.add(pAggregationCycleNumber);
			List<HashMap<String, Object>> lCurrentAggregateData = accessObject.fetchValues(lCurrentAggregateQuery,
					lCurrentAggregateInputParam);
			if (StringUtils.isNotEmpty(lCurrentAggregateData) && lCurrentAggregateData.get(0) != null) {
				lCurrentAggregateStatus = lCurrentAggregateData.get(0).get("wfStatus") != null
						? lCurrentAggregateData.get(0).get("wfStatus").toString()
						: null;
				lContractNumber = lCurrentAggregateData.get(0).get("contract_number") != null
						? lCurrentAggregateData.get(0).get("contract_number").toString()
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
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Aggregate cycle Status Not updated");
			}

			// after verification and submission of log sheet by consignee, send mail to
			// seller
			if (StringUtils.isNotBlank(lNewAggregateStatus)) {
				if (lNewAggregateStatus.equalsIgnoreCase(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_CONSIGNEE_REVIEWED)) {
					String lDateTime = StringUtils.getDateAsString(DateUtility.addOrSubtractDays(new Date(), 4));
					MailNotificationUtility.afterVerificationAndSubmissionOfLogSheetMailToSeller(lContractNumber,
							lDateTime);
//					notifySellerForServiceLevelViolationsRecorded(pAggregationCycleNumber);
				} else if (lNewAggregateStatus
						.equalsIgnoreCase(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_CONSIGNEE_APPROVED)) {
//					notifySellerForServiceLevelViolationsRecorded(pAggregationCycleNumber);
				}
			}

			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Data Submitted Successfully");
		} catch (Exception exception) {
			LOGGER.fatal("Exception while update aggregate cycle status ", exception);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Aggregate cycle Status Not updated");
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
					lContractNumber = lData.get("contract_number").toString();
					JSONObject lSlaJsonObject = new JSONObject();
					lSlaJsonObject.put("sla_instance", String.valueOf(lData.get("sla_instance")));
					lSlaJsonObject.put("sla_clause", String.valueOf(lData.get("sla_clause_name")));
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
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "System Exception");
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
			String lInfiAuthToken = ConfigReader.getProperty("INFI_AUTH_TOKEN");
			JSONObject lRequestJson = new JSONObject();
			JSONObject lRequestPayloadJson = new JSONObject();
			lRequestPayloadJson.put("contract_number", pContractNumber);
			lRequestPayloadJson.put("service_start_date", StringUtils.getDateAsString(
					StringUtils.getDateFromString(pServiceStartDate, "yyyy-MM-dd'T'HH:mm:ss"), "MM-dd-yyyy"));
			lRequestJson.put("auth_token", lInfiAuthToken);
			lRequestJson.put("payload", lRequestPayloadJson);

			String lInfiStoreServiceStartDateUrl = ConfigReader.getProperty("infiStoreServiceStartDateUrl");
			String lInsertOrderNotificationQuery = QueryHelper.getQueryByName("insert_ordernotification");
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List lQueryParams = new ArrayList<String>();
			lQueryParams.add(pContractNumber);
			lQueryParams.add(lInfiStoreServiceStartDateUrl);
			lQueryParams.add(lRequestJson.toString());
			lQueryParams.add("");
			lQueryParams.add("NEW");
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
				stageStatusArray[0] = lResultSet.getString("wfStage").toString();
				stageStatusArray[1] = lResultSet.getString("wfStatus").toString();
			}
		} catch (SystemException systemException) {

		} catch (SQLException exception) {
			System.out.println("");
		} finally {
			try {
				if(connection != null)
				connection.close();
				if(lResultSet != null)
				lResultSet.close();
				if(preparedStatement !=null)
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
			String orderNumber = contractNumber.getString("contract_number");
			LOGGER.debug("Order Number :: ", orderNumber);
			Order order = getOrder(orderNumber);
			order.setWfAction("paymentSuccessful");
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
				String lStrWfStage = (String) item.get("wfStage");
				String lStrWfStatus = (String) item.get("wfStatus");
				String lStrStageCaption = (String) item.get("stageCaption");
				String lStrStatusCaption = (String) item.get("statusCaption");
				String lStrNoOfOrders = (String) item.get("noOfOrders");
				JSONObject lData = new JSONObject();
				try {
					lData.put("wfStage", lStrWfStage);
					lData.put("wfStatus", lStrWfStatus);
					lData.put("stageCaption", lStrStageCaption);
					lData.put("statusCaption", lStrStatusCaption);
					lData.put("noOfOrders", lStrNoOfOrders);
					lOrderData.put(lData);
				} catch (JSONException e) {
					LOGGER.fatal("Error while adding data to jsonarray", e);
				}
			});
			lResponse.put("data", lOrderData);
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
				filterObj = inputObj.getJSONArray("filters");
				if (filterObj.length() > 0) {
					lQueryPaymentTransaction.append("where ");
					lQueryCountPaymentTransaction.append("where ");
				}
				for (int i = 0; i < filterObj.length(); i++) {
					JSONObject jsonObj = filterObj.getJSONObject(i);
					String columnName = jsonObj.getString("columnname");
					String operator = jsonObj.getString("operator");
					String columnValue = jsonObj.getString("columnvalue");
					String dataType = "String";
					if (jsonObj.has("dataType"))
						dataType = jsonObj.getString("dataType");
					if (jsonObj.has("dataType") && dataType.equalsIgnoreCase("String")) {
						columnValue = "'" + columnValue + "'";
					} else if (jsonObj.has("dataType") && dataType.equalsIgnoreCase("date")) {
						columnName = "date(" + columnName + ")";
						columnValue = "'" + columnValue + "'";
					} else {
						columnValue = "'" + columnValue + "'";
					}
					String connector = "";
					if (jsonObj.has("connector") && jsonObj.getString("connector") != null)
						connector = jsonObj.getString("connector");
					lQueryPaymentTransaction
							.append(" " + columnName + " " + operator + " " + columnValue + " " + connector);
					lQueryCountPaymentTransaction
							.append(" " + columnName + " " + operator + " " + columnValue + " " + connector);
				}
				if (inputObj.has("start")) {
					start = String.valueOf(inputObj.getInt("start"));
				}
				if (inputObj.has("noofRecords") && inputObj.getInt("noofRecords") > 0) {
					noOfRec = String.valueOf(inputObj.getInt("noofRecords"));
				} else if (inputObj.has("noofRecords") && inputObj.getInt("noofRecords") == -1) {
					noOfRec = String.valueOf(inputObj.getInt("noofRecords"));
				}

				if (LOGGER.isDebugEnabled())
					LOGGER.debug("OrderCountQuery =" + lQueryCountPaymentTransaction.toString());
				int totalNoOfRecords = lmDataAccessObject.getNoOfRecords(lQueryCountPaymentTransaction.toString());
				String lStrQueryPaymentData = "";

				if (noOfRec.equalsIgnoreCase("-1")) {
					lStrQueryPaymentData = "SELECT A.*, E.ACK_NO, E.ACK_DATE, E.IRN_NO, E.INVOICE_NUMBER,E.CREATION_DATE, B.organization_id,B.organization_name,B.seller_GSTIN,B.seller_state,C.totalValue,D.`tds_amount`, D.`tds_certificate_document_path` from ( "
							+ lQueryPaymentTransaction
							+ ") A INNER JOIN seller B ON A.contract_number = B.contract_number INNER JOIN `order` C ON A.contract_number = C.contract_number "
							+ "LEFT JOIN `ot_seller_tds_ledger_master` D ON A.payment_id =  D.`payment_id`"
							+ "LEFT JOIN transaction_einvoice E ON (A.payment_id = E.PAYMENT_ID OR A.payment_id = E.REFERNCE_PAYMENT_ID)";
				} else {
					lStrQueryPaymentData = "SELECT A.*,  E.ACK_NO,  E.ACK_DATE,  E.IRN_NO, E.INVOICE_NUMBER,E.CREATION_DATE,  B.organization_id,  B.organization_name,  B.seller_GSTIN,  B.seller_state,  C.totalValue,  D.tds_amount,  D.tds_certificate_document_path "
							+ "from ( " +lQueryPaymentTransaction + " limit " + start + "," + noOfRec +") A "
							+ "INNER JOIN seller B ON A.contract_number = B.contract_number "
							+ "INNER JOIN `order` C ON A.contract_number = C.contract_number "
							+ "LEFT JOIN ot_seller_tds_ledger_master D ON A.payment_id = D.payment_id "
							+ "LEFT JOIN transaction_einvoice E ON (A.payment_id = E.PAYMENT_ID OR A.payment_id = E.REFERNCE_PAYMENT_ID )";
				}
				List lParamList = new ArrayList();
				List<HashMap<String, Object>> listResult = lmDataAccessObject.fetchValues(lStrQueryPaymentData,
						lParamList);
				JSONArray lOrderData = new JSONArray();
				if (StringUtils.isNotEmpty(listResult)) {
					listResult.forEach(item -> {
						String lTransactionCharges = null;
						
						String lContractNumber = (String) item.get("CONTRACT_NUMBER");
						String lOrganizationId = (String) item.get("organization_id");
						String lOrganizationName = (String) item.get("organization_name");
						String lSellerGstin = (String) item.get("seller_GSTIN");
						String lSellerState = (String) item.get("seller_state");
						String lPaymentId = (String) item.get("PAYMENT_ID");
						String lBankTransactionId = (String) item.get("BANK_TRANSACTION_ID");
						String lPaymentGatewatName = (String) item.get("PAYMENT_GATEWAY_NAME");
						Date lDateRequestDate = (Date) item.get("REQUEST_DATE");
						String lRequestDate = StringUtils.getDateAsString(lDateRequestDate);
						String lAmount = (String) item.get("AMOUNT");
						String lCgst = (String) item.get("CGST");
						String lSgst = (String) item.get("SGST");
						String lIgst = (String) item.get("IGST");
						String lContractAmount = (String) item.get("totalValue");
						Date lDateTransactionDate = (Date) item.get("TRANSACTION_DATE");
						String lTransactionDate = StringUtils.getDateAsString(lDateTransactionDate);
						String lAmountWithoutTax = (String) item.get("AMOUNT_WITHOUT_TAX");
						String lTransactionStatus = (String) item.get("TRANSACTION_STATUS");
						String lInvoiceNumber = (String) item.get("invoice_number");
						String lInvoiceReferenceNumber = (String) item.get("IRN_NO");
						String lAckNo = (String) item.get("ACK_NO");
						Date lAckDate = (Date) item.get("ACK_DATE");
						String tan = (String)item.get("tan_number");
						String EInvoiceNumber = (String) item.get("INVOICE_NUMBER");
						Date lDateEinvoice = (Date) item.get("CREATION_DATE");
						String lEinvoiceDate = StringUtils.getDateAsString(lDateEinvoice);
						String lTdsAmount = "";
						String lParcentageCharges=(String)item.get("PERCENTAGE_CHARGE");
						
						if (item.get("tds_amount") != null)
							lTdsAmount = (String) item.get("tds_amount");
						JSONObject lData = new JSONObject();
						try {
							lData.put("contract_number", lContractNumber);
							lData.put("organization_id", lOrganizationId);
							lData.put("organization_name", lOrganizationName);
							lData.put("seller_GSTIN", lSellerGstin);
							lData.put("seller_state", lSellerState);
							lData.put("payment_id", lPaymentId);
							lData.put("bank_transaction_id", lBankTransactionId);
							lData.put("payment_gateway_name", lPaymentGatewatName);
							lData.put("REQUEST_DATE", lRequestDate);
							lData.put("Amount", lAmount);
							lData.put("CGST", lCgst);
							lData.put("SGST", lSgst);
							lData.put("IGST", lIgst);
							lData.put("Transaction_date", lTransactionDate);
							lData.put("Amount_Without_tax", lAmountWithoutTax);
							lData.put("Transaction_Status", lTransactionStatus);
							lData.put("Invoice_number", lInvoiceNumber);
							lData.put("IRN_NO", lInvoiceReferenceNumber);
							lData.put("ACK_NO", lAckNo);
							lData.put("ACK_DATE", lAckDate);					
							lData.put("Invoice_url", ConfigReader.getProperty("FulfilmentBaseURL")
									+ "fds?contractNumber=" + lContractNumber);
							if(!EInvoiceNumber.isEmpty()) {
								lData.put("EInvoice_url", ConfigReader.getProperty("FulfilmentBaseURL")
										+ "fds?einvoice_contract_number=" + lContractNumber);
							}else {
								lData.put("EInvoice_url","");
							}
							lData.put("EInvoice_number", EInvoiceNumber);
							lData.put("EInvoiceDate", lEinvoiceDate);
							lData.put("contract_total_value", lContractAmount);
							lData.put("ParcentageCharges", lParcentageCharges);
							lData.put("tanNo", tan);
							if (item.get("tds_amount") != null)
								lData.put("tds_amount", lTdsAmount);
							if (item.get("tds_certificate_document_path") != null)
								lData.put("tds_certificate_url",
										ConfigReader.getProperty("FulfilmentBaseURL") + "fds?TDSCertificate="
												+ EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(lContractNumber,
														ConfigReader.getProperty("FMT_SECRET_KEY"))));
							lOrderData.put(lData);
						} catch (Exception e) {
							LOGGER.fatal("Error while adding data to jsonarray", e);
						}
					});
					response.put("data", lOrderData);
					response.put("totalNoOfRecords", totalNoOfRecords);
					response.put("NoOfRecords", lOrderData.length());
					response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				} else {
					response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					response.put(WorkflowConstants.RESPONSE_MESSAGE, "No data found");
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
					LOGGER.fatal("JSONException in closing connnection ::", e);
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
			lOrder.setWfAction("paymentSuccessful");
			lWorkflowEvent.execute(lOrder);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			} catch (JSONException e) {
			}
		}
		return lResponse;
	}

	public JSONObject cancelOrderPayment(String pContractNumber, boolean pIsAutoCancelInitiated) {
		LoggerUtility.printDebugLog(LOGGER, "starting cancelOrderPayment:: ");
		LoggerUtility.printDebugLog(LOGGER, "pIsAutoCancelInitiated:: %s", pIsAutoCancelInitiated);
		JSONObject lResponse = new JSONObject();
		TransactionManager lTransactionManager = new TransactionManager();
		try {
			Order lOrder = null;
			if (pContractNumber != null)
				lOrder = getOrder(pContractNumber);
			if (lOrder != null) {
				String lPaymentId = lOrder.getPaymentId();
				JSONObject lPayloadData = getPaymentTransaction(lPaymentId);
				String lUrlPaymentStatus = ConfigReader.getProperty("PAYMENT_GATEWAY_STATUSAPI_URL");
				LoggerUtility.printDebugLog(LOGGER, "Payment Status request %s", lPayloadData);

				String lPaymentResponse = WebServiceUtil.getResponse(lUrlPaymentStatus, lPayloadData.toString(),
						WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON, WorkflowConstants.REQUEST_TYPE_POST);
				LoggerUtility.printDebugLog(LOGGER, "Payment Status response2 %s", lPaymentResponse);

				JSONObject lJsonPaymentResponse = new JSONObject(lPaymentResponse);
				String lStrOrderCancelStatus = lJsonPaymentResponse.getString("order_cancel_status");
				String lStrOrderCancelRemarks = lJsonPaymentResponse.getString("order_cancel_remarks");
				LoggerUtility.printDebugLog(LOGGER, "lStrOrderCancelStatus %s", lStrOrderCancelStatus);
				LoggerUtility.printDebugLog(LOGGER, "lStrOrderCancelStatus %s", lStrOrderCancelRemarks);
				if (lStrOrderCancelStatus.equalsIgnoreCase("Successfully Cancelled")) {
					lOrder.setWfAction("paymentFailed");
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
							if (lOrder.getWfAction().equals("paymentFailed")) {
								IRevenueService lIRevenueService = new RevenueServiceImpl();
			                   if(lOrder.getIsSlabWiseTcApplicable().equalsIgnoreCase("Y")) {
								boolean isSellerPaidAmc = lIRevenueService
										.isSellerPaidAmc(lOrder.getSeller().getPanNumber(), DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn()));
								if (!isSellerPaidAmc
										&& StringUtils.isNotBlank(lPayloadData.getString("is_amc_applicable"))
										&& lPayloadData.getString("is_amc_applicable").equalsIgnoreCase("Y")) {
									SellerAmcDetails lSellerAmcDetails = new SellerAmcDetails();
									lSellerAmcDetails.setOrgId(lOrder.getSeller().getOrganizationId());
									lSellerAmcDetails.setPanNumber(lOrder.getSeller().getPanNumber());
									lSellerAmcDetails.setPaymentId(lPaymentId);
									lSellerAmcDetails.setTransactionStatus("Failure");
									lSellerAmcDetails.setIsActive("N");
									try {
									BigDecimal lAmcLimit = new BigDecimal(ConfigReader.getProperty("AMC_LIMIT"));
									BigDecimal lRemainingInCurrentFy = lAmcLimit.subtract(
											new BigDecimal(lIRevenueService.getOrderTotalForCurrentFinancialYear(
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
								String lQuery = "select REQUEST_DATE, is_tds_applicable, tan_number from order_payment_transaction where payment_id = ?";
								List<String> lQueryParam = new ArrayList<>();
								lQueryParam.add(lPaymentId);
								List<HashMap<String, Object>> lDataList = lMDataAccessObject.fetchValues(lQuery,
										lQueryParam);
								if (StringUtils.isNotEmpty(lDataList)) {
									LocalDate lRequestDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
											.parse(lDataList.get(0).get("REQUEST_DATE").toString()).toInstant()
											.atZone(ZoneId.systemDefault()).toLocalDate();
									LocalDate lTdsCutOffData = StringUtils
											.getDateFromString(ConfigReader.getProperty("TDS_CUT_OFF_DATE")).toInstant()
											.atZone(ZoneId.systemDefault()).toLocalDate();
									String lIsTdsApplicable = lDataList.get(0).get("is_tds_applicable").toString();
									String lTanNumber = lDataList.get(0).get("tan_number") == null ? "": lDataList.get(0).get("tan_number").toString();
									LocalDate lTanCutOffDate = StringUtils
											.getDateFromString(ConfigReader.getProperty("TAN_CUTOFF_DATE")).toInstant()
											.atZone(ZoneId.systemDefault()).toLocalDate();
									if ((lRequestDate.isEqual(lTdsCutOffData) || lRequestDate.isAfter(lTdsCutOffData))
											&& !((lRequestDate.isEqual(lTanCutOffDate) || lRequestDate.isAfter(lTanCutOffDate))
													&& (lTanNumber == null || lTanNumber.isEmpty()) && lIsTdsApplicable.equalsIgnoreCase("0") )) {
										lIRevenueService.sellerTdsTransactionStatusHandler(
												lOrder.getSeller().getOrganizationId(), lOrder.getNumber(), "Failure",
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
		LoggerUtility.printDebugLog(LOGGER, "cancelOrderPayment response %s", lResponse);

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
			String lClientId = ConfigReader.getProperty("PAYMENT_GATEWAY_CLIENT_ID");
			String lClientToken = ConfigReader.getProperty("PAYMENT_GATEWAY_CLIENT_TOKEN");
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lStrQuery, lQueryParam);
			String lBankTransactionId = "";
			String lPaymentId = "";
			String lBillNumber = "";
			String lStrTransactionDate = "";
			String lPaymentGatewayName = "";

			if (lDataList.get(0).get("BANK_TRANSACTION_ID") != null)
				lBankTransactionId = lDataList.get(0).get("BANK_TRANSACTION_ID").toString();

			if (lDataList.get(0).get("PAYMENT_ID") != null)
				lPaymentId = lDataList.get(0).get("PAYMENT_ID").toString();

			if (lDataList.get(0).get("BILL_NUMBER") != null)
				lBillNumber = lDataList.get(0).get("BILL_NUMBER").toString();

			if (lDataList.get(0).get("PAYMENT_GATEWAY_NAME") != null)
				lPaymentGatewayName = lDataList.get(0).get("PAYMENT_GATEWAY_NAME").toString();

			BigDecimal lTransactionCharge = new BigDecimal(lDataList.get(0).get("AMOUNT").toString());
			SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd-MM-YYYY");

			try {
				if (lDataList.get(0).get("TRANSACTION_DATE") != null) {
					Date lDateTransactionDate = (Date) lDataList.get(0).get("TRANSACTION_DATE");
					lStrTransactionDate = lTransactionDateFormat.format(lDateTransactionDate);
				}
			} catch (Exception e) {

			}
			String lOrderId = lDataList.get(0).get("CONTRACT_NUMBER").toString();
			String lPaymentStatus = lDataList.get(0).get("TRANSACTION_STATUS").toString();
			String lIsAmcApplicable = lDataList.get(0).get("is_amc_applicable").toString();

			if (lPaymentStatus.equalsIgnoreCase("Pending") || lPaymentStatus.equalsIgnoreCase("New")) {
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
			lJsonData.put("client_id", lClientId);
			lJsonData.put("bank_transaction_id", lBankTransactionId);
			lJsonData.put("order_id", lOrderId);
			lJsonData.put("transaction_date", lStrTransactionDate);
			lJsonData.put("payment_id", lPaymentId);
			lJsonData.put("request_date", lRequestDate);
			lJsonData.put("bill_number", lBillNumber);
			lJsonData.put("amount", lTransactionCharge.toPlainString());
			lJsonData.put("authentication", lAuthenticationToken);
			lJsonData.put("payment_mode", lPaymentGatewayName);
			lJsonData.put("transaction_type", "cancel");
			lJsonData.put("is_amc_applicable", lIsAmcApplicable);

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
			String lTransactionCutChargeLimit = ConfigReader.getProperty("transactionCutChargeLimit");
			String queryGetOrderStageStatus = "select wfStage, wfStatus, totalValue from `order` where contract_number = ? limit 1";
			List queryParams = new ArrayList<String>();
			queryParams.add(contractNumber);
			LMDataAccessObject dataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lResultList = dataAccessObject.fetchValues(queryGetOrderStageStatus,
					queryParams);
			if (lResultList != null) {
				HashMap<String, Object> lResult = lResultList.get(0);
				if (lResult != null) {
					String wfStage = lResult.get("wfStage").toString();
					String wfStatus = lResult.get("wfStatus").toString();
					BigDecimal orderAmount = new BigDecimal(lResult.get("totalValue").toString());

					if (wfStage.equals(WorkflowConstants.GEMORDER_STAGE_ORDER_FULFILLMENTINPROGRESS)
							|| wfStage.equals(WorkflowConstants.GEMORDER_STAGE_ORDER_COMPLETED)
							|| wfStage.equals(WorkflowConstants.GEMORDER_STAGE_ORDER_PAID)) {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "This order is not eligible of amendment");
						lResponse.put("isEligibleForAmendment", "N");
						if (orderAmount.compareTo(new BigDecimal(lTransactionCutChargeLimit)) == 1) {
							lResponse.put("isTransactionChargesPaid", "Y");
						} else {
							lResponse.put("isTransactionChargesPaid", "NA");
						}
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "This order is eligible of amendment");
						lResponse.put("isEligibleForAmendment", "Y");
						if (orderAmount.compareTo(new BigDecimal(lTransactionCutChargeLimit)) == 1) {
							if (wfStatus.equalsIgnoreCase("WaitingForSellerPayment")) {
								lResponse.put("isTransactionChargesPaid", "N");
							}
							if (wfStatus.equalsIgnoreCase("WaitingForPaymentConfirmation")) {
								lResponse.put("isTransactionChargesPaid", "Y/WFPC");
							}
							if ( wfStatus.equalsIgnoreCase("WaitingForSellerConfirmation")) {
								lResponse.put("isTransactionChargesPaid", "Y");
							}
							if ( wfStatus.equalsIgnoreCase("OrderAccepted")) {
								lResponse.put("isTransactionChargesPaid", "Y");
							}
						} else {
							lResponse.put("isTransactionChargesPaid", "NA");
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

	private String getRemainingHoursByDate(Date pCreateOnDate, String Lumpsum) {
		String safeInput = (Lumpsum==null) ? "":Lumpsum;
		String lRemainingHours = "-1";
		Date lCurrentDate = new Date();
		Date lFinalCancellationDate = DateUtility.addHoursToDate(pCreateOnDate,
				Integer.parseInt(this.getLeftTimeByDate(pCreateOnDate)) * 24);
		long lDiff = lFinalCancellationDate.getTime() - lCurrentDate.getTime();
		long lLeftHours = TimeUnit.HOURS.convert(lDiff, TimeUnit.MILLISECONDS);
		if (lLeftHours > 0) {
			if (safeInput.equalsIgnoreCase("false")) {
				if (lLeftHours == 1) {
					lRemainingHours = "Order will be auto accepted by the system in " + lLeftHours + " hour";
				} else {
					lRemainingHours = "Order will be auto accepted by the system in " + lLeftHours + " hours";
				}
			}
			else {
				if (lLeftHours == 1) {
					lRemainingHours = "Order will be auto rejected by the system in " + lLeftHours + " hour";
				} else {
					lRemainingHours = "Order will be auto rejected by the system in " + lLeftHours + " hours";
				}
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
					if (StringUtils.isNotBlank(lResultRow.get("dispatchedQty").toString())) {
						dispatchedQty = dispatchedQty.add(new BigDecimal(lResultRow.get("dispatchedQty").toString()));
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
						EncryptionUtility.doBase64Decode(lRequestJson.getString("number")),
						ConfigReader.getProperty("CONTRACT_DOWNLOAD_SECRET_KEY"));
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
					lResponse.put("contract_html", lContractResponse.getString("invoice_html"));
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

	private LinkedHashMap<String, OrderDeliverySlotDetails> getOrderDeliverySlots(String pOrderId, LocalDate pCurrentDate)
			throws SystemException {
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
					lDeliverySlot.setContractNumber(lResultRow.get("contract_number").toString());
					lDeliverySlot.setOrderItemId(lResultRow.get("order_item_id").toString());
					lDeliverySlot.setConsigneeArxId(lResultRow.get("consignee_arx_id").toString());
					lDeliverySlot.setConsigneePostId(lResultRow.get("consignee_post_id").toString());
					lDeliverySlot.setSlotId(lResultRow.get("slot_id").toString());
					lDeliverySlot.setQuantity(new BigDecimal(lResultRow.get("quantity").toString()));
					lDeliverySlot.setPendingQty(new BigDecimal(lResultRow.get("quantity").toString()));
					lDeliverySlot.setMinDeliveryDate(Timestamp.valueOf(lResultRow.get("min_delivery_date").toString()));
					lMinDeliveryDate = Timestamp.valueOf(lResultRow.get("min_delivery_date").toString());
					lDeliverySlot.setMinDeliveryDate(lMinDeliveryDate);
					lMaxDeliveryDate = Timestamp.valueOf(lResultRow.get("max_delivery_date").toString());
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
					lDeliverySlot.setIsActive(lResultRow.get("isActive").toString());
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
							lOrderAmendmentDetails.setContractNumber(lResultSet.get("contract_number").toString());
							if(lResultSet.get("mkp_reference_id") != null)
							lOrderAmendmentDetails.setMkpReferenceId(lResultSet.get("mkp_reference_id").toString());
							if ("-1".equalsIgnoreCase(lOrderAmendmentDetails.getMkpReferenceId())
									&& "1".equalsIgnoreCase(lResultSet.get("seller_accepted").toString())
									&& (lResultSet.get("is_amendment_accepted_by_buyer") == null
											|| lResultSet.get("is_amendment_accepted_by_buyer").toString().equalsIgnoreCase(""))) {
								lOrderAmendmentDetails.setAmendmentStatus("Waiting for buyer approval");
							} else {
								if (lResultSet.get("is_amendment_accepted_by_buyer") != null
										&& lResultSet.get("is_amendment_accepted_by_buyer").toString().equalsIgnoreCase("0")) {
									lOrderAmendmentDetails.setAmendmentAcceptedByBuyer(false);
									lOrderAmendmentDetails.setAmendmentStatus("Rejected");
								} else if (lResultSet.get("is_amendment_accepted_by_buyer") != null
										&& lResultSet.get("is_amendment_accepted_by_buyer").toString().equalsIgnoreCase("1")) {
									lOrderAmendmentDetails.setAmendmentAcceptedByBuyer(true);
									lOrderAmendmentDetails.setAmendmentStatus("Accepted");
								}
								if(lResultSet.get("reject_reason") !=null)
								lOrderAmendmentDetails.setRejectedReason(lResultSet.get("reject_reason").toString());
							}
							if(lResultSet.get("amendment_number") !=null)
							lOrderAmendmentDetails.setAmendmentNumber(lResultSet.get("amendment_number").toString());
							if(lResultSet.get("amendment_initiated_date") != null)
							lOrderAmendmentDetails.setAmendmentInitiatedDate(StringUtils.getDateFromString((lResultSet.get("amendment_initiated_date").toString()),"yyyy-MM-dd HH:mm:ss"));
							if(lResultSet.get("amendment_initiated_by") !=null)
							lOrderAmendmentDetails.setAmendmentInitiatedBy(lResultSet.get("amendment_initiated_by").toString());
							if(lResultSet.get("amendment_type") !=null)
							lOrderAmendmentDetails.setAmendmentType(lResultSet.get("amendment_type").toString());
							if(lResultSet.get("amendment_letter_url") !=null)
							lOrderAmendmentDetails.setAmendmentLetterUrl(lResultSet.get("amendment_letter_url").toString());
							if(lResultSet.get("seller_accepted") !=null)
							lOrderAmendmentDetails.setSellerAccepted(lResultSet.get("seller_accepted").toString());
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
						if(lResultSet.get("mkp_reference_id") != null)
						lOrderAmendmentDetails.setMkpReferenceId(lResultSet.get("mkp_reference_id").toString());
							if ("-1".equalsIgnoreCase(lOrderAmendmentDetails.getMkpReferenceId())
									&& "1".equalsIgnoreCase(lResultSet.get("seller_accepted").toString())
									&& (lResultSet.get("is_amendment_accepted_by_buyer") == null
											|| lResultSet.get("is_amendment_accepted_by_buyer").toString().equalsIgnoreCase(""))) {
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
		
		if(pOrder.getFreightIntesive()=="Y") {
			LOGGER.debug("Entering in updateAndRouteOrder freight " + pOrder.getContract().getNumber());
		}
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
			BigDecimal lTcLimitForFy = getTcCutoffLimit(pOrder);
			Seller lSeller = pOrder.getSeller();
			Buyer lBuyer = pOrder.getBuyer();
			this.setAmcTcFlags(pOrder, lSeller.getPanNumber(), lSeller.getIsCpse(), lBuyer.getIsCpse(), lAmcStartDate,
					lSeller.getIsExemptedFromTransactionCharges());
			updateAndRoute(pOrder);
			response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			response.put(WorkflowConstants.RESPONSE_MESSAGE, "Order modified successfully");
			response.put("orderNo", pOrder.getNumber());

			lTransactionManager.commit();

			LoggerUtility.printDebugLog(LOGGER, "In UpdateAndRouteOrder : lTransactionManager.commit() ");
			IRevenueService lIRevenueService =  new RevenueServiceImpl();
			String lLeftTime = this.getLeftTimeByDate(pOrder.getCreateOn());
			//GEMFMT-1708 start
			if(pOrder.getOffering_type() != null && pOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES)
                    && lIRevenueService.isCabOrderAutoAcceptedTc(pOrder)) {
				MailNotificationUtility.sendCabOrderPlacedMail(pOrder);
			}
			
			BigDecimal lAmcLimit = new BigDecimal(ConfigReader.getProperty("AMC_LIMIT"));
			// BigDecimal lTcLimitForFy = new BigDecimal(ConfigReader.getProperty("FY_TRANSACTION_CUT_CHARGE_LIMIT"));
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
			if((pOrder.getBuying_mode().equalsIgnoreCase(WorkflowConstants.DIRECT_PURCHASE)) &&
					(pOrder.getWfStatus().equalsIgnoreCase(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_CONFIRMATION)) )
			MailNotificationUtility.notifySellerForOrderPlaced(pOrder.getContract().getNumber(),
					WorkflowConstants.ORDER_PLACED_EVENT_ID, lLeftTime, "OrderPlacedNotification");
			
			if ((pOrder.getBuying_mode().equals("RA") || pOrder.getBuying_mode().equals("Tender")
					|| pOrder.getBuying_mode().equals("DA")) && pOrder.getIsBidEpbgEnable().equals("Yes")) {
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
			response.put("orderNo", pOrder.getContract().getNumber());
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

	//GEMFMT-2720 starts
	@Override
	public JSONObject initiatedPartialCancellation(String pRequest) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in initiatedPartialCancellation : %s", pRequest);

		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lJsonObject = new JSONObject(pRequest);
			
			
			String lAuthToken = ConfigReader.getProperty("MH_AUTH_TOKEN");
			String lMHApiURL=ConfigReader.getProperty(LiteralConstants.MH_API_URL);
			String lContract_number = lJsonObject.getString(LiteralConstants.CONTRACT_NUMBER);
			String lcancellation_reason = lJsonObject.getString(LiteralConstants.CANCELLATION_REASON);
			String lIncident_id = lJsonObject.getString(LiteralConstants.INCIDENT_ID);
			Boolean lIsSellerRevokedFlag = lJsonObject.getBoolean(LiteralConstants.IS_SELLER_REVOKED_BEFORE_BUYER_ACTION);
			
			LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
			
			if ((lIsSellerRevokedFlag || StringUtils.isNotBlank(lcancellation_reason))
					&& StringUtils.isNotBlank(lContract_number)) {
				Order lDbOrder = getOrder(lContract_number);
				if (lDbOrder == null) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order not found invalid order number");
				} else {
					JSONObject lMHRequest = new JSONObject();
					JSONObject lJsonRequest = new JSONObject();
					long timestamp = System.currentTimeMillis();

					lMHRequest.put(LiteralConstants.MH_INTERFACE_NAME, LiteralConstants.MH_INTERFACE_VALUE);
					lMHRequest.put(LiteralConstants.AUTH_TOKEN, lAuthToken);
					lJsonRequest.put(LiteralConstants.CONTRACT_NUMBER, lContract_number);
					lJsonRequest.put(LiteralConstants.CANCELLATION_REASON, lcancellation_reason);
					lJsonRequest.put(LiteralConstants.INCIDENT_ID, lIncident_id);
					lJsonRequest.put(LiteralConstants.IS_SELLER_REVOKED_BEFORE_BUYER_ACTION, lIsSellerRevokedFlag);
					lMHRequest.put(LiteralConstants.PAYLOAD.toLowerCase(), lJsonRequest);

					String lInsertPartialOrderTracking = QueryHelper.getQueryByName("insert_partial_order_tracking");
					String lUpdatePartialOrderTracking = QueryHelper.getQueryByName("update_partial_order_tracking");

					List lPartialOrderTrackingParamList = new ArrayList();
					lPartialOrderTrackingParamList.add(timestamp);
					lPartialOrderTrackingParamList.add(lContract_number);
					lPartialOrderTrackingParamList.add(lMHApiURL);
					lPartialOrderTrackingParamList.add(lMHRequest.toString());

					int lQueryStatus = lMDataAccessObject.executeUpdate(lInsertPartialOrderTracking,
							lPartialOrderTrackingParamList);
					if (lQueryStatus != 1)
						throw new SystemException("1000", "Unable to intitiate partial order");
					else if (lQueryStatus == 1) {

						lPartialOrderTrackingParamList.clear();
						final ClientResponse clientResponse = WebServiceUtil.getClientResponse(lMHApiURL,
								lMHRequest.toString(), MediaType.APPLICATION_JSON);
						if (null != clientResponse && clientResponse.getStatus() == Status.OK.getStatusCode()) {
							JSONObject responseJson = new JSONObject(clientResponse.getEntity(String.class));
							String lMHResponse = responseJson.getString("MH_RESPONSE");
							JSONObject lMHResponseJson = new JSONObject(lMHResponse);
							String lMHExtSysResponse = lMHResponseJson.getString("MH_EXT_SYS_RESPONSE");
							JSONObject lMHExtSysResponseJson = new JSONObject(lMHExtSysResponse);
							String lMeta = lMHExtSysResponseJson.getString("meta");
							JSONObject lMetaJson = new JSONObject(lMeta);
							if (lMetaJson.has("result")
									&& lMetaJson.getString("result").equalsIgnoreCase(LiteralConstants.SUCCESS)) {
								lPartialOrderTrackingParamList.add(responseJson.toString());
								lPartialOrderTrackingParamList.add(LiteralConstants.SUCCESS);
								lPartialOrderTrackingParamList.add(timestamp);
								lPartialOrderTrackingParamList.add(lContract_number);
								if (lIsSellerRevokedFlag)
									lDbOrder.setWfAction(WorkflowConstants.WFACTION_FULFILMENT_IN_PROGRESS);
								else
									lDbOrder.setWfAction(
											WorkflowConstants.WFACTION_REQUEST_FOR_PARTIAL_CLOSURE_BY_SELLER);
								lDbOrder.setSellerPartialCancellationRequestDate(new Date());
								updateAndRoute(lDbOrder);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								if (lIsSellerRevokedFlag)
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
											"Revoke request send to buyer sucessfully");
								else
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
											"Partial request send to buyer sucessfully");
							} else {
								lPartialOrderTrackingParamList.add(responseJson.toString());
								lPartialOrderTrackingParamList.add(LiteralConstants.FAILURE);
								lPartialOrderTrackingParamList.add(timestamp);
								lPartialOrderTrackingParamList.add(lContract_number);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Something went wrong");
							}
						} else {
							lPartialOrderTrackingParamList.add(clientResponse);
							lPartialOrderTrackingParamList.add(LiteralConstants.FAILURE);
							lPartialOrderTrackingParamList.add(timestamp);
							lPartialOrderTrackingParamList.add(lContract_number);
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Something went wrong");
						}

					}

					int lUpdateQueryStatus = lMDataAccessObject.executeUpdate(lUpdatePartialOrderTracking,
							lPartialOrderTrackingParamList);
				}

			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Cancellation Reason not found");
			}
		} catch (Exception e) {
			LOGGER.fatal("Excpetion in initiatedPartialCancellation : ", e);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
		}
		return lResponse;
	}

	@Override
	public JSONObject responsePartialCancellationByBuyer(String pRequest) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in responsePartialCancellationByBuyer : %s", pRequest);

		JSONObject lResponse = new JSONObject();
		try {
			Order lDbOrder = null;
			JSONObject lJsonObject = new JSONObject(pRequest);
			if (lJsonObject.has(WorkflowConstants.DB_CONTRACT_NUMBER)
					&& !lJsonObject.isNull(WorkflowConstants.DB_CONTRACT_NUMBER)) {
				String lContract_number = lJsonObject.getString(WorkflowConstants.DB_CONTRACT_NUMBER);
				lDbOrder = getOrder(lContract_number);
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.ORDER_NOT_FOUND);
				return lResponse;
			}

			if (lDbOrder == null) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.ORDER_NOT_FOUND);
			} else {
				if (lJsonObject.has(LiteralConstants.REJECTION_REMARK)
						&& lDbOrder.getOffering_type().equalsIgnoreCase(WorkflowConstants.ORDER_OFFERING_TYPE_GOODS)
						&& lDbOrder.getWfStage()
								.equalsIgnoreCase(WorkflowConstants.WFSTATUS_WAITING_FOR_PARTIAL_CLOSURE)) {
					String lRejection_remarks = lJsonObject.getString(LiteralConstants.REJECTION_REMARK);
					if (lJsonObject.has(LiteralConstants.CANCELLATION_RESPONSE) && !lJsonObject.isNull(LiteralConstants.CANCELLATION_RESPONSE)) {
						String lCancellation_response = lJsonObject.getString(LiteralConstants.CANCELLATION_RESPONSE);
						if(StringUtils.isNotBlank(lRejection_remarks)) {
						JSONObject lAdditionalDetails = StringUtils.isEmpty(lDbOrder.getAdditionalDetails())
								? new JSONObject()
								: new JSONObject(lDbOrder.getAdditionalDetails());
						lAdditionalDetails.put("buyer_rejection_remarks", lRejection_remarks);
						lDbOrder.setAdditionalDetails(lAdditionalDetails.toString());
						}
						if (lCancellation_response.equalsIgnoreCase(LiteralConstants.REJECTED)) {
							lDbOrder.setWfAction(WorkflowConstants.WFACTION_FULFILMENT_IN_PROGRESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Request successfully Rejected By Buyer");
						} else if (lCancellation_response.equalsIgnoreCase(LiteralConstants.ACCEPTED)) {
							lDbOrder.setWfAction(WorkflowConstants.WFACTION_ORDER_PARTIAL_COMPLETED);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Request successfully Accepted By Buyer");
						}
						updateAndRoute(lDbOrder);
						lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					} else {
						lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid paylod");
					}
				} else {
					lResponse.put(WorkflowConstants.ORDER_STATUS, WorkflowConstants.STATUS_FAIL);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
							LiteralConstants.ORDER_CANCELLATION_FAILURE_MSG);
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Excpetion in responsePartialCancellationByBuyer : ", e);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
		}
		return lResponse;
	}
    //GEMFMT-2720 ends
	
	//GEMPRODSUP-831 starts
		@Override
		public JSONObject gstData(String pContractNumber, double GSTvalue)
				throws SystemException, JSONException, SQLException {
			LoggerUtility.printDebugLog(LOGGER, "Entering captureGST:: pContractNumber: %s :: gstAmount:: %s",pContractNumber, GSTvalue);
			JSONObject lResponse = new JSONObject();
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			
			try {
				Order pOrder = fetchOrderfromDB(pContractNumber);
				BigDecimal Gstval = new BigDecimal(GSTvalue).setScale(2, BigDecimal.ROUND_HALF_EVEN);
				
				if (pOrder != null) {
					String IOrderNumber = pOrder.getContract().getNumber();
					BigDecimal IOrderValue = pOrder.getTotal().getValue();
					String ICreatedBy = pOrder.getSeller().getArx_seller_id();
					
					if(IOrderNumber != null && Gstval != null){
						
						String lgstData = getGSTData(IOrderNumber).toString();
						if ((lgstData.length()> 2)) {
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "GST value already saved");
							LoggerUtility.printDebugLog(LOGGER, "lgstData: %s already found",lgstData);
						} else {
							LoggerUtility.printDebugLog(LOGGER, "Contract number:: pContractNumber: %s found",IOrderNumber);
							BigDecimal ICalculatedGstmaxval = IOrderValue.multiply(new BigDecimal(0.2188));
							BigDecimal ICalculatedGstminval = IOrderValue.multiply(new BigDecimal(0.0476));
	 
							if (Gstval.compareTo(BigDecimal.ZERO) == 0
									|| (Gstval.compareTo(ICalculatedGstminval) == 1
											&& Gstval.compareTo(ICalculatedGstmaxval) == -1)
									|| Gstval.compareTo(ICalculatedGstmaxval) == 0
									|| Gstval.compareTo(ICalculatedGstminval) == 0) {
								String linsertgstdata = QueryHelper.getQueryByName("insert_gst_details");
								List lInputParamList = new ArrayList<>();
								lInputParamList.add(pContractNumber);
								lInputParamList.add(Gstval);
								lInputParamList.add(IOrderValue);
								lInputParamList.add(1);
								lInputParamList.add(ICreatedBy);
								
								int lUpdateOrderItem = lmDataAccessObject.executeUpdate(linsertgstdata, lInputParamList);
								
								if (lUpdateOrderItem == 0)
									throw new SystemException("924", "");
								else {
									
									//start changes GeMPRODSUP-831 GST capture
									String lQueryToUpdate = QueryHelper.getQueryByName("updateGSTFlag");
									List<Object> updateQueryParams = new ArrayList<>();
									updateQueryParams.add("True");
									updateQueryParams.add(pContractNumber);
									
									int lQueryStatus = lmDataAccessObject.executeUpdate(lQueryToUpdate, updateQueryParams);
									//end changes GeMPRODSUP-831 GST capture
									
									LOGGER.debug("GST value updated successfully",lUpdateOrderItem);
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								}							
							}
							else {
								
								LOGGER.debug("Enter correct GST value");
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Enter correct GST value");
							}					
						}
					} else if(IOrderNumber == null ) {
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order id not found");
						LoggerUtility.printDebugLog(LOGGER, "Order id:: pContractNumber: %s not found in getOrder details ",IOrderNumber);
						
					} 	else if(Gstval == null){
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Please enter GST value");						
					}		
				}
				
			} catch (Exception e) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			}
			return lResponse;
		}
		
		public JSONObject getGSTData(String contractNumber) throws SystemException, JSONException {
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("Entering in getOrder :: contractNumber :: " + contractNumber);
			}
			JSONObject lResponse = new JSONObject();
			GSTDetails gstdetails = new GSTDetails();
			if(contractNumber != null){
				String lgstQuery = QueryHelper.getQueryByName("select_gst_details");
				List<String> llgstQueryInputParam = new ArrayList<>();
				llgstQueryInputParam.add(contractNumber);
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();			
				List<HashMap<String, Object>> lgstData = lmDataAccessObject.fetchValues(lgstQuery, llgstQueryInputParam);
				
				if (StringUtils.isNotEmpty(lgstData)) {
					String contractnum = lgstData.get(0).toString();
					gstdetails.setContract_number(lgstData.get(0).toString());
					lResponse.put("contract_number",contractnum);
				}
			}
			return lResponse;
		}
		
		//GEMPRODSUP-831 ends
		
		/* START changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */
		@Override
		public String getOrderPaymentReceiptNumberforAutoEinvoice() throws Exception {
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("Entering in getOrderPaymentReceiptNumberforAutoEinvoice");

			String lSelectReceiptNumberForUpdateQuery = "select `value` from configproperties where `key` = ? FOR UPDATE";// QueryHelper.getQueryByName("select_receipt_number_forupdate");
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List lInputParamList = new ArrayList();
			lInputParamList.add("GEM_PAYMENT_EINVOICE_NUMBER");
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lSelectReceiptNumberForUpdateQuery,
					lInputParamList);
			String formatUpdatedlReceiptNumber ="";
			if (StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null && lDataList.get(0).get("value") != null) {
				int lReceiptNumber = Integer.parseInt(lDataList.get(0).get("value").toString());
				if (LOGGER.isDebugEnabled())
					LOGGER.debug("lReceiptNumber : " + lReceiptNumber);
				String lUpdateReceiptNumberQuery = "update configproperties set `value` = ? where `key` = ? limit 1";
				List lInputParamReceiptNumbeList = new ArrayList();
				int updatedlReceiptNumber =lReceiptNumber+ 1;
				formatUpdatedlReceiptNumber = String.format("%06d",updatedlReceiptNumber);
				lInputParamReceiptNumbeList.add("" + formatUpdatedlReceiptNumber);
				lInputParamReceiptNumbeList.add("GEM_PAYMENT_EINVOICE_NUMBER");
				LMDataAccessObject lAccessObject = new LMDataAccessObject();
				int lResult = lAccessObject.executeUpdate(lUpdateReceiptNumberQuery, lInputParamReceiptNumbeList);
				if (lResult != 1)
					throw new SystemException("925", "");
			}
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("Leaving getOrderPaymentReceiptNumberforAutoEinvoice : lReceiptNumber : " + formatUpdatedlReceiptNumber);

			return formatUpdatedlReceiptNumber;
		}
		/* END changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */
		
		/* START changes for Cancel Button Functionality-GEMFMT-2818_Prod_Replica */

		public JSONObject cancelOrderPaymentByUser(String pContractNumber) {

			JSONObject lResponse = new JSONObject();
			TransactionManager lTransactionManager = new TransactionManager();
			try {
				LoggerUtility.printDebugLog(LOGGER, "Starting Cancellation for payment transaction %s", pContractNumber);
				StringBuilder lQuery = new StringBuilder();
				Order lOrder = null;
				lQuery.append(
						"select PAYMENT_ID,CONTRACT_NUMBER,REQUEST_DATE,TRANSACTION_DATE,TRANSACTION_STATUS FROM ORDER_PAYMENT_TRANSACTION WHERE CONTRACT_NUMBER = ? and (TRANSACTION_STATUS = ? OR TRANSACTION_STATUS =?) ");
				List<String> lQueryParam = new ArrayList<>();
				if (pContractNumber != null) {
					lOrder = getOrder(pContractNumber);
					lQueryParam.add(pContractNumber);
					lQueryParam.add("InProgress");
					lQueryParam.add("Pending");
				}
				Connection lConnection = null;
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				lConnection = ServiceUtil.getInstance().getConnection();
				lmDataAccessObject.setConnection(lConnection);
				List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery.toString(), lQueryParam);
				int lsize = lDataList.size();
				String lTransactionStatus = null;
				LocalDateTime lRequestDate2 = null;
				if (StringUtils.isNotEmpty(lDataList)) {
					if (lDataList.get(lsize - 1).get("TRANSACTION_STATUS") != null) {
						lTransactionStatus = lDataList.get(lsize - 1).get("TRANSACTION_STATUS").toString();
						lRequestDate2 = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
								.parse(lDataList.get(0).get("REQUEST_DATE").toString()).toInstant()
								.atZone(ZoneId.systemDefault()).toLocalDateTime();
					}

				} else {
					throw new SystemException("1224",
							"Unable to find transaction status record for payment id " + lOrder.getPaymentId());
				}
				if (lOrder != null) {
					String lPaymentId = lOrder.getPaymentId();
					String cancelcutofftime = ConfigReader.getProperty("CANCEL_CUTOFF_TIME");
					long cancelcutoff = Long.parseLong(cancelcutofftime);
					if (lRequestDate2.isBefore(LocalDateTime.now().minusMinutes(cancelcutoff))) {

						if (lTransactionStatus.equalsIgnoreCase("InProgress") || lTransactionStatus.equalsIgnoreCase("Pending")) {
							JSONObject lPayloadData = getPaymentTransaction(lPaymentId);
							String lUrlPaymentStatus = ConfigReader.getProperty("PAYMENT_GATEWAY_STATUSAPI_URL");
							LoggerUtility.printDebugLog(LOGGER, "Payment Status request %s", lPayloadData);

							String lPaymentResponse = WebServiceUtil.getResponse(lUrlPaymentStatus, lPayloadData.toString(),
									WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON, WorkflowConstants.REQUEST_TYPE_POST);
							LoggerUtility.printDebugLog(LOGGER, "Payment Status response2 %s", lPaymentResponse);

							JSONObject lJsonPaymentResponse = new JSONObject(lPaymentResponse);
							String lStrOrderCancelStatus = lJsonPaymentResponse.getString("order_cancel_status");
							String lStrOrderCancelRemarks = lJsonPaymentResponse.getString("order_cancel_remarks");
							if (lStrOrderCancelStatus.equalsIgnoreCase("Successfully Cancelled")) {
								lOrder.setWfAction("paymentFailed");
								LMDataAccessObject lMDataAccessObject = new LMDataAccessObject();
								String lStrQueryUpdateSuccessTransaction = "update order_payment_transaction set VERIFICATION_REQUEST_DATA = ? , VERIFICATION_RESPONSE_DATA = ? , TRANSACTION_STATUS = ? , TRANSACTION_DATE = ?  where PAYMENT_ID = ?";
								List<String> lOrderPaymentTransactionParamList = new ArrayList<>();
								lOrderPaymentTransactionParamList.add(lPayloadData.toString()); // pRequest.toString()
								// lOrderPaymentTransactionParamList.add(lPaymentResponse); //
								// pResponse.toString()
								lOrderPaymentTransactionParamList.add(" ");
								lOrderPaymentTransactionParamList.add("Cancelled");
								lOrderPaymentTransactionParamList.add(StringUtils.getDateAsString(new Date()));
								lOrderPaymentTransactionParamList.add(lPaymentId);
								int lResult = lMDataAccessObject.executeUpdate(lStrQueryUpdateSuccessTransaction,
										lOrderPaymentTransactionParamList);
								if (lResult == 1) {
									JSONObject lJsonResponse = updateAndRoute(lOrder);
									if (lJsonResponse.has(WorkflowConstants.RESPONSE_CODE) && lJsonResponse
											.get(WorkflowConstants.RESPONSE_CODE).equals(WorkflowConstants.SUCCESS)) {
										if (lOrder.getWfAction().equals("paymentFailed")) {
											IRevenueService lIRevenueService = new RevenueServiceImpl();
											if (lOrder.getIsSlabWiseTcApplicable().equalsIgnoreCase("Y")) {
												boolean isSellerPaidAmc = lIRevenueService
														.isSellerPaidAmc(lOrder.getSeller().getPanNumber(), DateUtility
																.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn()));
												if (!isSellerPaidAmc
														&& StringUtils
																.isNotBlank(lPayloadData.getString("is_amc_applicable"))
														&& lPayloadData.getString("is_amc_applicable")
																.equalsIgnoreCase("Y")) {
													SellerAmcDetails lSellerAmcDetails = new SellerAmcDetails();
													lSellerAmcDetails.setOrgId(lOrder.getSeller().getOrganizationId());
													lSellerAmcDetails.setPanNumber(lOrder.getSeller().getPanNumber());
													lSellerAmcDetails.setPaymentId(lPaymentId);
													lSellerAmcDetails.setTransactionStatus("Failure");
													lSellerAmcDetails.setIsActive("N");
													try {
														BigDecimal lAmcLimit = new BigDecimal(
																ConfigReader.getProperty("AMC_LIMIT"));
														BigDecimal lRemainingInCurrentFy = lAmcLimit
																.subtract(new BigDecimal(lIRevenueService
																		.getOrderTotalForCurrentFinancialYear(
																				lOrder.getSeller().getPanNumber(),
																				DateUtility
																						.getFinancialYearFromDateWithoutDate(
																								lOrder.getCreateOn()))));
														// Rollback the orders from WFSP/WFEC to WFSC/OA
														List<String> lSelectQueryParam = new ArrayList<>();
														lSelectQueryParam.add(WfStatusConstants.WAITING_FOR_SELLER_PAYMENT);
														lSelectQueryParam
																.add(WfStatusConstants.WAITING_FOR_EPBG_CONFIRMATION);
														lSelectQueryParam.add(lOrder.getSeller().getPanNumber());
														lSelectQueryParam.add("Y");
														lSelectQueryParam.add(lRemainingInCurrentFy.toString());
														IOrderServiceHelper orderServiceHelper = new OrderServiceHelperImpl();
														orderServiceHelper.rollBackOrders(lSelectQueryParam, false,
																DateUtility.getFinancialYearFromDateWithDate(
																		lOrder.getCreateOn()));

													} catch (Exception ex) {
														throw new SystemException("1221", ex);
													}
													lIRevenueService.updateSellerAmcDetails(lSellerAmcDetails);
												}
											}
											String lQuery2 = "select REQUEST_DATE, is_tds_applicable, tan_number from order_payment_transaction where payment_id = ?";
											List<String> lQueryParam2 = new ArrayList<>();
											lQueryParam2.add(lPaymentId);
											List<HashMap<String, Object>> lDataList2 = lMDataAccessObject
													.fetchValues(lQuery2, lQueryParam2);
											if (StringUtils.isNotEmpty(lDataList2)) {
												LocalDate lRequestDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
														.parse(lDataList2.get(0).get("REQUEST_DATE").toString()).toInstant()
														.atZone(ZoneId.systemDefault()).toLocalDate();
												LocalDate lTdsCutOffData = StringUtils
														.getDateFromString(ConfigReader.getProperty("TDS_CUT_OFF_DATE"))
														.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
												String lIsTdsApplicable = lDataList2.get(0).get("is_tds_applicable")
														.toString();
												String lTanNumber = lDataList2.get(0).get("tan_number") == null ? ""
														: lDataList2.get(0).get("tan_number").toString();
												LocalDate lTanCutOffDate = StringUtils
														.getDateFromString(ConfigReader.getProperty("TAN_CUTOFF_DATE"))
														.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
												if ((lRequestDate.isEqual(lTdsCutOffData)
														|| lRequestDate.isAfter(lTdsCutOffData))
														&& !((lRequestDate.isEqual(lTanCutOffDate)
																|| lRequestDate.isAfter(lTanCutOffDate))
																&& (lTanNumber == null || lTanNumber.isEmpty())
																&& lIsTdsApplicable.equalsIgnoreCase("0"))) {
													lIRevenueService.sellerTdsTransactionStatusHandler(
															lOrder.getSeller().getOrganizationId(), lOrder.getNumber(),
															"Failure", lPaymentId, lOrder.getPanNumber(),
															DateUtility.getFinancialYearFromDateWithoutDate(
																	lOrder.getCreateOn()));
												}
											} else {
												throw new SystemException("1224",
														"Unable to find record for payment id " + lOrder.getPaymentId());
											}
										}
										lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
										lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,"Transaction cancelled successfully");

									} else {
										throw new SystemException("100", "Unable to cancel the order");
									}
								}
							} 
							else if (lStrOrderCancelStatus.equalsIgnoreCase("Cancel Failed") && lStrOrderCancelRemarks.equalsIgnoreCase("Params are not matching with system.")) {
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,"It seems like your transaction status is Success/Failure, Please click on Check Latest Status Button to check latest status");
								
							}
							
							else if (lStrOrderCancelStatus.equalsIgnoreCase("Cancel Failed")) {
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							}
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Please retry after 15 mins");
						}
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
								"Please wait for "+ cancelcutofftime + " minutes after transaction request to cancel transaction");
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

		/* END changes for Cancel Button Functionality-GEMFMT-2818 */
		
		//start changes for double verification for success GEMFMT-2823
				public JSONObject getPaymentTransactionSuccess(String pPaymentId) {
					JSONObject lResponse = new JSONObject();
					String lStrQuery = "select PAYMENT_ID,BANK_TRANSACTION_ID,CONTRACT_NUMBER,BILL_NUMBER,PAYMENT_GATEWAY_NAME,AMOUNT,BUYER_ID,REQUEST_DATE,AMOUNT,BUYER_ID,TRANSACTION_DATE,RESPONSE,TRANSACTION_STATUS,is_amc_applicable FROM ORDER_PAYMENT_TRANSACTION WHERE PAYMENT_ID = ?";
					List<String> lQueryParam = new ArrayList<String>();
					lQueryParam.add(pPaymentId);
					Connection lConnection = null;
					LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
					try {
						lConnection = ServiceUtil.getInstance().getConnection();
						lmDataAccessObject.setConnection(lConnection);
						String lClientId = ConfigReader.getProperty("PAYMENT_GATEWAY_CLIENT_ID");
						String lClientToken = ConfigReader.getProperty("PAYMENT_GATEWAY_CLIENT_TOKEN");
						List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lStrQuery, lQueryParam);
						String lBankTransactionId = "";
						String lPaymentId = "";
						String lBillNumber = "";
						String lStrTransactionDate = "";
						BigDecimal lTransactionCharge = null;
						SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd-MM-yyyy");

						if (lDataList.get(0).get("BANK_TRANSACTION_ID") != null)
							lBankTransactionId = lDataList.get(0).get("BANK_TRANSACTION_ID").toString();

						if (lDataList.get(0).get("PAYMENT_ID") != null)
							lPaymentId = lDataList.get(0).get("PAYMENT_ID").toString();

						if (lDataList.get(0).get("BILL_NUMBER") != null)
							lBillNumber = lDataList.get(0).get("BILL_NUMBER").toString();

						lTransactionCharge = new BigDecimal(lDataList.get(0).get("AMOUNT").toString());
						try {
							if (lDataList.get(0).get("TRANSACTION_DATE") != null) {
								Date lDateTransactionDate = (Date) lDataList.get(0).get("TRANSACTION_DATE");
								lStrTransactionDate = lTransactionDateFormat.format(lDateTransactionDate);
							}
						} catch (Exception e) {

						}
						String lOrderId = lDataList.get(0).get("CONTRACT_NUMBER").toString();
						String lPaymentStatus = lDataList.get(0).get("TRANSACTION_STATUS").toString();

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
						lJsonData.put("client_id", lClientId);
						lJsonData.put("bank_transaction_id", lBankTransactionId);
						lJsonData.put("order_id", lOrderId);
						lJsonData.put(LiteralConstants.TRANSACTION_DATE, lStrTransactionDate);
						lJsonData.put("payment_id", lPaymentId);
						lJsonData.put("request_date", lRequestDate);
						lJsonData.put("bill_number", lBillNumber);
						lJsonData.put(LiteralConstants.AMOUNT, lTransactionCharge.toPlainString());
						lJsonData.put("authentication", lAuthenticationToken);
						lJsonData.put("transaction_type", "double_verification");
						

						return lJsonData;
					} catch (Exception e) {
						return lResponse;
					}
				}
				//end changes for double verification for success GEMFMT-2823
				
				//Start Changes for GEMFMT-2834
				public BigDecimal getTcCutoffLimit (Order pOrder) throws Exception
				{
					LoggerUtility.printDebugLog(LOGGER, "Entering in getTcCutOffLimit for order : %s " ,pOrder);
					BigDecimal lTcLimitForFy = new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					
				try {
					 LocalDate lCompareToDate = null != pOrder.getCreateOn() ? pOrder.getCreateOn().toInstant().atZone(ZoneId.systemDefault()).toLocalDate() : null;
						
					 
					//start changes for GEMMISC-3828
					 if(pOrder.getBuying_mode().equalsIgnoreCase("RC")) {
						 lTcLimitForFy=new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2, BigDecimal.ROUND_HALF_EVEN);;
					 }
					 else {
						
					 
					 if (!"Direct".equalsIgnoreCase(pOrder.getBuying_mode()) && ! pOrder.getBuying_mode().equalsIgnoreCase("RC")) {
						
						JSONObject lTenderDetails = new JSONObject(pOrder.getTender_details().toString());
						if (lTenderDetails.has("tech_open_date") && null != lTenderDetails.get("tech_open_date") 
								&& StringUtils.isNotBlank(lTenderDetails.getString("tech_open_date"))) {
							 lCompareToDate = StringUtils.getDateFromString(lTenderDetails.getString("tech_open_date"))
									.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
							 } 
					}
					LocalDate lRevenuePolicyV5CutOffDate = StringUtils.getDateFromString(ConfigReader.getProperty("REVENUE_POLICY_V1.5_CUTOFF"))
							.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
					
					BigDecimal lOldTcLimit = new BigDecimal(ConfigReader.getProperty("FY_TRANSACTION_CUT_CHARGE_LIMIT"))
							.setScale(2, BigDecimal.ROUND_HALF_EVEN);
					BigDecimal lNewTcLimit = new BigDecimal(ConfigReader.getProperty("FY_TRANSACTION_CUT_CHARGE_LIMIT_NEW"))
							.setScale(2, BigDecimal.ROUND_HALF_EVEN);
					 lTcLimitForFy = (lCompareToDate.isAfter(lRevenuePolicyV5CutOffDate) || lCompareToDate.equals(lRevenuePolicyV5CutOffDate)) ? lNewTcLimit : lOldTcLimit ;
					 
					
					}
				}
				//end changes for GEMMISC-3828
					catch ( Exception e)
					{
						LOGGER.fatal("Exception in fetching cutOffLimit ", e);
					}
				LoggerUtility.printDebugLog(LOGGER, "Leaving getTcCutOffLimit with lTcLimitForFy : %s " ,lTcLimitForFy.toString());
				return lTcLimitForFy;
					}
				
					//End Changes for GEMFMT-2834
				
				//Start changes for GEMMISC-3543 
				public JSONObject getInvoiceAmountPerOrder(String contractNumber) throws SystemException {
					LoggerUtility.printDebugLog(LOGGER,
							"Entering in checkEeckInvoicePresent to check EInvoice is Present or Not :: generateEInvoice :: %s",
							contractNumber);
					JSONObject response = new JSONObject();
					String lcontractNumber;
					JSONArray lOrderArray = new JSONArray();
					JSONObject lDataJson = new JSONObject();
					LMDataAccessObject lAccessObject = new LMDataAccessObject();
					try {
						JSONObject lRequest = new JSONObject();
						lRequest.put("contractNumber", contractNumber);
						JSONObject data = new JSONObject();
						lcontractNumber = lRequest.getString(WorkflowConstants.CONTRACT_NUMBER);
						String pendingInvoiceData = QueryHelper.getQueryByName("select_orders_Invoice_Data");
						List<String> lQueryParamBackend = new ArrayList<>();
						SimpleDateFormat dateFormatter = new SimpleDateFormat("yyyy-MM-dd");
						lQueryParamBackend.add(lcontractNumber);
						lQueryParamBackend.add(lcontractNumber);
						lQueryParamBackend.add(lcontractNumber);
						List<HashMap<String, Object>> pendingInvoiceResult = lAccessObject
								.fetchValues(pendingInvoiceData.toString(), lQueryParamBackend);
						LoggerUtility.printDebugLog(LOGGER, "eInvoiceResult %s", pendingInvoiceResult);
						if (StringUtils.isNotEmpty(pendingInvoiceResult)) {
							for (int i = 0; i <= pendingInvoiceResult.size()-1; i++) {
								BigDecimal invoice_RaisedAmt = BigDecimal.ZERO;
								BigDecimal pending_Amt = BigDecimal.ZERO;
								if(pendingInvoiceResult.get(i).get("Contract_Number")!=null) {
									String contract_number = (String) pendingInvoiceResult.get(i).get("Contract_Number");
									String billingCycle = (String) pendingInvoiceResult.get(i).get("Billing_Cycle");
									BigDecimal contract_Amount = new BigDecimal(pendingInvoiceResult.get(i).get("Total_Contract_Value").toString());
									invoice_RaisedAmt = new BigDecimal(pendingInvoiceResult.get(i).get("Invoice_Raised_Amount").toString());
									pending_Amt = new BigDecimal(pendingInvoiceResult.get(i).get("Pending_Invoice_Amount").toString());
									
									try {
										data.put("contractNumber", contract_number);
										data.put("totalContractValue", contract_Amount);
										data.put("invoiceRaisedAmount", invoice_RaisedAmt);
										data.put("pendingInvoiceAmount", pending_Amt);							
										//lOrderArray.put(data);
									} catch (JSONException e) {
										LOGGER.info("Error while adding data to jsonarray", e);
									}
								}
							}
							response.put("data", data);
							response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						} else {
							LoggerUtility.printDebugLog(LOGGER, "No Order Found : %s", lcontractNumber);
							response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							response.put(WorkflowConstants.RESPONSE_MESSAGE, "No Order Found ");
						}
					} catch (JSONException jse) {
						LOGGER.info("JSONException in getPendingInvoiceData ::", jse);
						throw new SystemException("100", jse);
					} catch (Exception jse) {
						LOGGER.info("Exception in getPendingInvoiceData ::", jse);
						throw new SystemException("100", jse);
					} finally {
						try {
							if (lAccessObject.getConnection() != null) {
								lAccessObject.getConnection().close();
								lAccessObject.setConnection(null);
							}
						} catch (Exception e) {
							LOGGER.info("JSONException in closing connnection ::", e);
						}
					}
					if (LOGGER.isDebugEnabled()) {
						LOGGER.debug("leaving getPendingInvoiceData :: response :: ", response);
					}
					return response;
				}
				//END changes for GEMMISC-3543 
}

