/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.tools;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.apache.commons.collections.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.google.gson.JsonArray;
import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.constants.MailEventConstants;
import com.idal.gem.entities.ChallanMaster;
import com.idal.gem.entities.OemSubscriptionDetails;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.OrderItem;
import com.idal.gem.entities.Seller;
import com.idal.gem.entities.Shipment;
import com.idal.gem.entities.ShipmentItem;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IEpbgService;
import com.idal.gem.interfaces.IOemService;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.service.EpbgServiceImpl;
import com.idal.gem.service.OemServiceImpl;
import com.idal.gem.service.OrderServiceImpl;
import com.polaris.tools.LMDataAccessObject;
import com.polaris.tools.WebServiceUtil;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class MailNotificationUtility {
	private static final Logger LOGGER = LogManager.getLogger(MailNotificationUtility.class.getName());

	private MailNotificationUtility() {
		/* Private Constructor will prevent the instantiation of this class directly */
	}

	public static void bidEpbgEnableMailToSeller(Order pOrder)
	{
		try
		{
			if(LOGGER.isDebugEnabled())
			{
				LOGGER.debug("Entering in module for bidEpbgEnableMailToSeller+ ");
			}
			String contractNumber = "";
			/*GEMMISC-1166 START*/
			Date lConfirmedDate=null;
			/*GEMMISC-1166 ENDS*/
			if(pOrder.getIsBidEpbgEnable().equals("Yes"))
			{
				contractNumber = pOrder.getContract().getNumber();
				/*GEMMISC-1166 START*/
				lConfirmedDate = pOrder.getConfirmedAt();
				/*GEMMISC-1166 ENDS*/
			}
				/*GEMMISC-1166 START*/
			Calendar lEpbgSubmissionDate = Calendar.getInstance();
			lEpbgSubmissionDate.setTime(lConfirmedDate);
			lEpbgSubmissionDate.add(Calendar.DATE, +15);
				/*GEMMISC-1166 ENDS*/
			String lFinalEpbgSubmissionDate= StringUtils.getDateAsString(lEpbgSubmissionDate.getTime(),WorkflowConstants.DATE_FORMAT_1);
			JSONObject payload = new JSONObject();
			payload.put(WorkflowConstants.DB_CONTRACT_NUMBER, contractNumber);
			/*GEMMISC-1166 START*/
			payload.put("epbg_submission_date",lFinalEpbgSubmissionDate);
			/*GEMMISC-1166 ENDS*/
			sendMail(payload, getRecipientArray(pOrder, WorkflowConstants.SELLER), WorkflowConstants.BID_EPBG_ENABLE_MAIL_TO_SELLER, "bidEpbgEnableMailToSeller", pOrder.getContract().getNumber());
		}
		catch(Exception exception)
		{
			LOGGER.debug("Exception while sending bid epbg enable mail to seller ", exception);
		}
	}
	public static void sendCancelOrderMail(Order pOrder) {
		try {
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("Entering in module for sending notification to seller for order cancelled + ");
			}

			JSONObject payLoadData = new JSONObject();
			payLoadData.put(WorkflowConstants.ORDER_NUMBER, pOrder.getContract().getNumber());
			payLoadData.put(WorkflowConstants.ORDER_CREATE_DATE, StringUtils.getDateAsString(pOrder.getCreateOn()));
			payLoadData.put(WorkflowConstants.BUYER_OFFICE, pOrder.getBuyer().getOrganizationName());
			payLoadData.put(WorkflowConstants.CANCELLATION_DATE, StringUtils.getDateAsString(pOrder.getRejectionDate()));

			sendMail(payLoadData, getRecipientArray(pOrder, WorkflowConstants.SELLER), WorkflowConstants.SELLER_CANCELLED_ORDER_EMAIL_TO_SELLER_EVENT_ID, "CancelOrderNotification", pOrder.getContract().getNumber());
		} catch (Exception e) {
			LOGGER.fatal("Can't send notification as seller dont have any email id or a invalid emailID ", e);
		}
	}
	public static void buyerCancellationRequestMailToSeller(Order pOrder)
	{
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in module for sending notification to seller for buyerCancellationRequestMailToSeller + ");
		}
		JSONObject payloadData = new JSONObject();
		try
		{
			payloadData.put(WorkflowConstants.BUYER_OFFICE, pOrder.getBuyer().getOrganizationName());
			payloadData.put(WorkflowConstants.ORDER_NUMBER, pOrder.getContract().getNumber());
			payloadData.put(WorkflowConstants.ORDER_CREATE_DATE, pOrder.getCreateOn());
			payloadData.put(WorkflowConstants.DB_CONTRACT_NUMBER, pOrder.getContract().getNumber());
			payloadData.put(WorkflowConstants.REASON, pOrder.getRejectionReason());
			sendMail(payloadData, getRecipientArray(pOrder, WorkflowConstants.SELLER),
					WorkflowConstants.ORDER_CANCELLATION_REQUEST_BY_BUYER_EMAIL_EVENT_ID, WorkflowConstants.BUYER_CANCELLATION_REQUEST, pOrder.getContract().getNumber());
		}
		catch(JSONException jsonException)
		{
			
		}
	}
	
	public static void autoRejectionOfBuyerCancellationRequest(Order pOrder)
	{
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in module for sending notification to seller for autoRejectionOfBuyerCancellationRequest");
		}
		JSONObject payloadData = new JSONObject();
		try
		{
			payloadData.put("seller_name", pOrder.getSeller().getOrganizationName());
			payloadData.put(WorkflowConstants.ORDER_NUMBER, pOrder.getContract().getNumber());
			payloadData.put(WorkflowConstants.ORDER_CREATE_DATE, pOrder.getCreateOn());
			payloadData.put("days", ConfigReader.getProperty("BuyerCancelltionRequestAutoRejectionPeriodInDays"));
			
			sendMail(payloadData, getRecipientArray(pOrder, WorkflowConstants.SELLER),
					WorkflowConstants.AUTO_REJECTION_OF_BUYER_CANCELLATION_REQUEST_EMAIL_EVENT_ID, WorkflowConstants.AUTO_REJECTION_OF_BUYER_CANCELLATION_REQUEST, pOrder.getContract().getNumber());
		}
		catch(JSONException jsonException)
		{
			
		}
	}
	
	public static void orderCancelledByBuyerMailToSeller(Order pOrder) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in module for sending notification to seller for orderCancelledByBuyerMailToSeller");
		}
		JSONObject payloadData = new JSONObject();
		try {
			payloadData.put(WorkflowConstants.DB_CONTRACT_NUMBER, pOrder.getContract().getNumber());
			payloadData.put(WorkflowConstants.REASON, pOrder.getRejectionReason());
			
			sendMail(payloadData, getRecipientArray(pOrder, WorkflowConstants.SELLER),
					WorkflowConstants.ORDER_FORCE_CANCELLATION_BY_BUYER_WITHOUT_SELLER_CONFIRMATION_EMAIL_EVENT_ID,
					WorkflowConstants.ORDER_CANCELLATION_BY_BUYER, pOrder.getContract().getNumber());
		} catch (JSONException jsonException) {

		}
	}

	public static String notifySellerForOrderPlaced(String pContractNumber, String eventId, String timeLeft,
			String notificationAction) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in notifySellerForOrderPlaced : ");
		try {
			IOrderService iOrderService = new OrderServiceImpl();
			Order lDbOrder = iOrderService.getOrder(pContractNumber);
			boolean isMaskedValueNeedToDisplay = false;
			if (StringUtils.isNotBlank(lDbOrder.getBuying_mode())
					&& StringUtils.isNotBlank(lDbOrder.getBuyer().getBuyerMinistry())
					&& lDbOrder.getBuying_mode().equalsIgnoreCase(WorkflowConstants.DIRECT_PURCHASE)
					&& lDbOrder.getBuyer().getBuyerMinistry().equalsIgnoreCase("Ministry of Defence")) {
				isMaskedValueNeedToDisplay = true;
			}
			JSONObject payLoadData = new JSONObject();
			payLoadData.put(WorkflowConstants.ORDER_NUMBER, StringUtils.getValueOrHyphen(lDbOrder.getContract().getNumber()));
			payLoadData.put(WorkflowConstants.ORDER_DATE_1, StringUtils.getValueOrHyphen(lDbOrder.getConfirmedAt().toString()));
			payLoadData.put(WorkflowConstants.ORDER_CREATE_DATE, StringUtils.getDateAsString(lDbOrder.getConfirmedAt(),"dd-MM-yyyy"));
			payLoadData.put("order_value", StringUtils.getValueOrHyphen(lDbOrder.getTotal().getValue().toString()));
			payLoadData.put("buyer_name",
					isMaskedValueNeedToDisplay
							? StringUtils.getMaskedvalue(StringUtils.getValueOrHyphen(lDbOrder.getBuyer().getName()))
							: StringUtils.getValueOrHyphen(lDbOrder.getBuyer().getName()));
			payLoadData.put(WorkflowConstants.BUYER_OFFICE, StringUtils.getValueOrHyphen(lDbOrder.getBuyer().getOrganizationName()));
			payLoadData.put("buyer_dept", StringUtils.getValueOrHyphen(lDbOrder.getBuyer().getDepartmentName()));
			payLoadData.put(WorkflowConstants.TIME_LEFT, StringUtils.getValueOrHyphen(timeLeft));
			StringBuilder buyerLocation = new StringBuilder();
			if (lDbOrder.getBuyer().getAddress() != null) {
				buyerLocation.append(
						isMaskedValueNeedToDisplay ? StringUtils.getMaskedvalue(lDbOrder.getBuyer().getAddress())
								: lDbOrder.getBuyer().getAddress());
				buyerLocation.append(", ");
			}
			if (lDbOrder.getBuyer().getCity() != null) {
				buyerLocation.append(lDbOrder.getBuyer().getCity());
				buyerLocation.append(", ");
			}
			if (lDbOrder.getBuyer().getState() != null) {
				buyerLocation.append(lDbOrder.getBuyer().getState());
				buyerLocation.append(", ");
			}
			if (lDbOrder.getBuyer().getZip() != null) {
				buyerLocation.append(lDbOrder.getBuyer().getZip());
			}
			payLoadData.put("buyer_location", StringUtils.getValueOrHyphen(buyerLocation.toString()));
			payLoadData.put("total_consignee",
					StringUtils.getValueOrHyphen(String.valueOf(lDbOrder.getConsignees().size())));
			JSONArray consignees = new JSONArray();
			BigDecimal order_total_quantity = new BigDecimal(WorkflowConstants.GEM_ZERO);
			JSONArray product_per_consignee = new JSONArray();
			for (int i = 0; i < lDbOrder.getConsignees().size(); i++) {
				JSONObject consignee = new JSONObject();
				String consignee_name = isMaskedValueNeedToDisplay
						? StringUtils.getMaskedvalue(lDbOrder.getConsignees().get(i).getShipping_address().getName())
						: lDbOrder.getConsignees().get(i).getShipping_address().getName();
				StringBuilder consignee_location = new StringBuilder();
				if (lDbOrder.getConsignees().get(i).getShipping_address().getAddress() != null) {
					consignee_location.append(isMaskedValueNeedToDisplay
							? StringUtils
									.getMaskedvalue(lDbOrder.getConsignees().get(i).getShipping_address().getAddress())
							: lDbOrder.getConsignees().get(i).getShipping_address().getAddress());
					consignee_location.append(",");
				}
				if (lDbOrder.getConsignees().get(i).getShipping_address().getArea() != null) {
					consignee_location.append(lDbOrder.getConsignees().get(i).getShipping_address().getArea());
					consignee_location.append(",");
				}
				if (lDbOrder.getConsignees().get(i).getShipping_address().getCity() != null) {
					consignee_location.append(lDbOrder.getConsignees().get(i).getShipping_address().getCity());
					consignee_location.append(",");
				}
				if (lDbOrder.getConsignees().get(i).getShipping_address().getState() != null) {
					consignee_location.append(lDbOrder.getConsignees().get(i).getShipping_address().getState());
				}
				String consignee_contact_number = isMaskedValueNeedToDisplay
						? StringUtils.getMaskedvalue(lDbOrder.getConsignees().get(i).getShipping_address().getMobile())
						: lDbOrder.getConsignees().get(i).getShipping_address().getMobile();
				product_per_consignee = new JSONArray();
				for (int j = 0; j < lDbOrder.getConsignees().get(i).getParentShipment().getShipment_items()
						.size(); j++) {
					ShipmentItem lShipmentItem = lDbOrder.getConsignees().get(i).getParentShipment().getShipment_items()
							.get(j);
					OrderItem itemToShip = new OrderItem();
					JSONObject product = new JSONObject();
					order_total_quantity = order_total_quantity.add(lDbOrder.getConsignees().get(i).getParentShipment()
							.getShipment_items().get(j).getQuantity());
					for (int v = 0; v < lDbOrder.getOrderItems().size(); v++) {
						if (lDbOrder.getConsignees().get(i).getParentShipment().getShipment_items().get(j)
								.getOrder_item_id().equals(lDbOrder.getOrderItems().get(v).getItemId())) {
							itemToShip = lDbOrder.getOrderItems().get(v);
							break;
						}
					}
					String product_title = itemToShip.getTitle();
					String product_qty = String.valueOf(lShipmentItem.getQuantity());
					String quantity_unit = itemToShip.getUom();
					String product_price = String.valueOf(itemToShip.getUnitPrice().getValue());
					String product_expected_delivery_date = StringUtils.getDateAsString(lDbOrder.getConsignees().get(i)
							.getParentShipment().getShipment_items().get(j).getExpected_delivery_date());
					product.put(WorkflowConstants.PRODUCT_TITLE, StringUtils.getValueOrHyphen(product_title));
					product.put("quantity", StringUtils.getValueOrHyphen(product_qty));
					product.put("quantity_unit", StringUtils.getValueOrHyphen(quantity_unit));
					product.put("price", StringUtils.getValueOrHyphen(product_price));
					product.put("expected_delivery_date", StringUtils.getValueOrHyphen(product_expected_delivery_date));
					product_per_consignee.put(product);
				}
				consignee.put("consignee_name", StringUtils.getValueOrHyphen(consignee_name));
				consignee.put("location", StringUtils.getValueOrHyphen(consignee_location.toString()));
				consignee.put("contact", StringUtils.getValueOrHyphen(consignee_contact_number));
				consignee.put(WorkflowConstants.PRODUCTS, product_per_consignee);
				consignees.put(consignee);
			}
			payLoadData.put("consignees", consignees);
			payLoadData.put("order_qty", StringUtils.getValueOrHyphen(String.valueOf(order_total_quantity)));
			if (CollectionUtils.isNotEmpty(lDbOrder.getOrderItems())) {
				if (lDbOrder.getOrderItems().size() == 1) {
					payLoadData.put("other_products_count", "");
				} else {
					payLoadData.put("other_products_count", String.valueOf(lDbOrder.getOrderItems().size() - 1));
				}
			}
			sendMail(payLoadData, getRecipientArray(lDbOrder, WorkflowConstants.SELLER), eventId, notificationAction,
					pContractNumber);
			return "Success";
		} catch (Exception e) {
			LOGGER.fatal("Exception in notifySellerForOrderPlaced : ", e);
			return WorkflowConstants.FAILURE_1;
		}
	}

	public static void overDueEDDMail(Order pOrder) throws JSONException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering overDueEDDMail method");

		JSONObject payLoadData = new JSONObject();
		payLoadData.put(WorkflowConstants.ORDER_NUMBER, pOrder.getContract().getNumber() != null ? pOrder.getContract().getNumber() : "");
		payLoadData.put("date", pOrder.getCreateOn() != null ? StringUtils.getDateAsString(pOrder.getCreateOn()) : "");
		payLoadData.put(WorkflowConstants.BUYER_ORG, pOrder.getBuyer().getOrganizationName() != null ? pOrder.getBuyer().getOrganizationName() : "");
		payLoadData.put(WorkflowConstants.BUYER_OFFICE, pOrder.getBuyer().getDepartmentName() != null ? pOrder.getBuyer().getDepartmentName() : "");

		sendMail(payLoadData, getRecipientArray(pOrder, WorkflowConstants.SELLER), WorkflowConstants.OVER_DUE_EDD_EVENT_ID, "OverDueEDDNotification",
				pOrder.getContract().getNumber());
	}

	public static void everyThirdDayOfDueEDDMail(Order pOrder) throws JSONException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering everyThirdDayOfDueEDDMail method");

		JSONObject payLoadData = new JSONObject();
		payLoadData.put(WorkflowConstants.ORDER_NUMBER, pOrder.getContract().getNumber() != null ? pOrder.getContract().getNumber() : "");
		payLoadData.put("date", pOrder.getCreateOn() != null ? String.valueOf(pOrder.getCreateOn()) : "");
		payLoadData.put(WorkflowConstants.BUYER_ORG, pOrder.getBuyer().getOrganizationName() != null ? pOrder.getBuyer().getOrganizationName() : "");
		payLoadData.put(WorkflowConstants.BUYER_OFFICE, pOrder.getBuyer().getOrganizationName() != null ? pOrder.getBuyer().getOrganizationName() : "");
		payLoadData.put("reminder_date", addOrSubtractDaysFromDate(new Date(), -3));

		sendMail(payLoadData, getRecipientArray(pOrder, WorkflowConstants.SELLER), WorkflowConstants.EVERY_THIRD_DAY_OF_DUE_EDD_EVENT_ID, "EveryThirdDayOfDueEDDNotification",
				pOrder.getContract().getNumber());
	}

	public static void generationOfCRACMail(Shipment pShipment) throws JSONException, SystemException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering generationOfCRACMail method");

		IOrderService iOrderService = new OrderServiceImpl();
		Order lDbOrder = iOrderService.getOrder(pShipment.getOrder_number());
		JSONObject payLoadData = new JSONObject();
		payLoadData.put(WorkflowConstants.ORDER_NUMBER, lDbOrder.getContract().getNumber() != null ? lDbOrder.getContract().getNumber() : "");
		payLoadData.put(WorkflowConstants.ORDER_CREATE_DATE, lDbOrder.getCreateOn() != null ? StringUtils.getDateAsString(lDbOrder.getCreateOn()) : "");
		payLoadData.put("invoice_number", pShipment.getGemInvoiceNo() != null ? pShipment.getGemInvoiceNo() : "");
		payLoadData.put("crac_number", pShipment.getCrac_id() != null ? pShipment.getCrac_id() : "");
		payLoadData.put("crac_date", pShipment.getAcceptanceDate() != null ? StringUtils.getDateAsString(pShipment.getAcceptanceDate()) : StringUtils.getDateAsString(new Date()));
		
		JSONArray shipmentItemJSONArray = new JSONArray();
		List<ShipmentItem> shipmentItemList = pShipment.getShipment_items();
		List<OrderItem> orderItemList = lDbOrder.getOrderItems();
		
		shipmentItemList.forEach(shipmentItem -> orderItemList.stream()
				.filter(orderItem -> orderItem.getItemId().equals(shipmentItem.getOrder_item_id()))
				.forEach(orderItem -> {
					try {
						JSONObject shipmentItemJSON = new JSONObject();
						shipmentItemJSON.put(WorkflowConstants.PRODUCT_TITLE, orderItem.getTitle() != null ? orderItem.getTitle() : "");
						shipmentItemJSON.put("ordered_qty", String.valueOf(orderItem.getQuantity()));
						shipmentItemJSON.put("dispatched_qty", String.valueOf(shipmentItem.getDispatchedQty()));
						shipmentItemJSON.put("received_qty", String.valueOf(shipmentItem.getReceivedQty()));
						shipmentItemJSON.put("accepted_qty", String.valueOf(shipmentItem.getAcceptedQty()));
						shipmentItemJSONArray.put(shipmentItemJSON);
					} catch (JSONException e) {
						LOGGER.fatal("Can't prepare data of generationOfCRACMail: ", e);
					}
				}));

		payLoadData.put(WorkflowConstants.PRODUCTS, shipmentItemJSONArray);

		sendMail(payLoadData, getRecipientArray(lDbOrder, WorkflowConstants.SELLER), WorkflowConstants.GENERATION_OF_CRAC_EVENT_ID, "GenerationOfCRACNotification",
				lDbOrder.getContract().getNumber());
	}
	
	public static void sendCancelOrderMailToBuyer(Order pOrder) throws JSONException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering generationOfCRACMail method");

		JSONObject payLoadData = new JSONObject();
		payLoadData.put(WorkflowConstants.ORDER_NUMBER, pOrder.getContract().getNumber());
		payLoadData.put("qty", pOrder.getOrderItems().get(0).getQuantity());
		payLoadData.put(WorkflowConstants.PRODUCT_NAME_1, pOrder.getOrderItems().get(0).getTitle());
		List<OrderItem> orderItemList = pOrder.getOrderItems();
		if (CollectionUtils.isNotEmpty(orderItemList)) {
			if (orderItemList.size() == 1)
				payLoadData.put(WorkflowConstants.REMAINING_PRODUCT_COUNT_OTHERS, " ");
			else if (orderItemList.size() > 1)
				payLoadData.put(WorkflowConstants.REMAINING_PRODUCT_COUNT_OTHERS, "and " + (orderItemList.size()-1) + WorkflowConstants.OTHERS);
		}
		IOrderService lIOrderService = new OrderServiceImpl();
		String lLeftTime = lIOrderService.getLeftTimeByDate(pOrder.getCreateOn());
		payLoadData.put(WorkflowConstants.TIME_LEFT, lLeftTime);
		
		sendMail(payLoadData, getRecipientArray(pOrder, WorkflowConstants.BUYER), WorkflowConstants.SELLER_CANCELLED_ORDER_EMAIL_TO_BUYER_EVENT_ID, "CancelOrderNotificationToBuyer", pOrder.getContract().getNumber());
	}

	/**
	 * This method is used to get the array of recipient from the provided
	 * {@code Order} object
	 * 
	 * @param pOrder
	 * @param pTypeOfRecipient
	 * @return {@code JSONArray} of Recipient
	 * @throws JSONException
	 */
	private static JSONArray getRecipientArray(Order pOrder, String pTypeOfRecipient) throws JSONException {
		JSONArray lRecipientArray = new JSONArray();
		if (pOrder != null && StringUtils.isNotBlank(pTypeOfRecipient)) {
			JSONObject lObjInRecipients = new JSONObject();
			JSONArray lRecipients = new JSONArray();
			if (pTypeOfRecipient.equals(WorkflowConstants.SELLER) && pOrder.getSeller() != null) {
				if (pOrder.getSeller().getSecondarySellerDetails() != null
						&& pOrder.getSeller().getSecondarySellerDetails().size() > 0) {
					JsonArray lSecondrySellerDetailsJsonArray = new JsonArray();
					lSecondrySellerDetailsJsonArray = pOrder.getSeller().getSecondarySellerDetails();
					for (int i = 0; i < lSecondrySellerDetailsJsonArray.size(); i++) {
						JSONObject lObjInRecipientsSecondarySeller = new JSONObject();
						JSONObject lSecondarySeller = new JSONObject(lSecondrySellerDetailsJsonArray.get(i).toString());
						lObjInRecipientsSecondarySeller.put(WorkflowConstants.FIRST_NAME, "");
						lObjInRecipientsSecondarySeller.put(WorkflowConstants.LAST_NAME, "");
						if (lSecondarySeller.has(WorkflowConstants.EMAIL)) {
							lObjInRecipientsSecondarySeller.put(WorkflowConstants.EMAILID, lSecondarySeller.get(WorkflowConstants.EMAIL) != null ? lSecondarySeller.get(WorkflowConstants.EMAIL) : "");
						}
						if (lSecondarySeller.has(WorkflowConstants.MOBILE)) {
							lObjInRecipientsSecondarySeller.put(WorkflowConstants.MOBILE_NUMBER, lSecondarySeller.get(WorkflowConstants.MOBILE) != null ? lSecondarySeller.get(WorkflowConstants.MOBILE) : "");
						}
						lRecipients.put(lObjInRecipientsSecondarySeller);
					}
				} else {
					lObjInRecipients.put(WorkflowConstants.FIRST_NAME, pOrder.getSeller().getOrganizationName() != null ? pOrder.getSeller().getOrganizationName() : "");
					lObjInRecipients.put(WorkflowConstants.LAST_NAME, "");
					lObjInRecipients.put(WorkflowConstants.MOBILE_NUMBER, pOrder.getSeller().getMobile() != null ? pOrder.getSeller().getMobile() : "");
					lObjInRecipients.put(WorkflowConstants.EMAILID, pOrder.getSeller().getEmail() != null ? pOrder.getSeller().getEmail() : "");
					lRecipients.put(lObjInRecipients);
				}
			} else if (pTypeOfRecipient.equals(WorkflowConstants.BUYER) && pOrder.getBuyer() != null) {
				lObjInRecipients.put(WorkflowConstants.FIRST_NAME, pOrder.getBuyer().getOrganizationName() != null ? pOrder.getBuyer().getOrganizationName() : "");
				lObjInRecipients.put(WorkflowConstants.LAST_NAME, "");
				lObjInRecipients.put(WorkflowConstants.MOBILE_NUMBER, pOrder.getBuyer().getMobile() != null ? pOrder.getBuyer().getMobile() : "");
				lObjInRecipients.put(WorkflowConstants.EMAILID, pOrder.getBuyer().getEmail() != null ? pOrder.getBuyer().getEmail() : "");
				lRecipients.put(lObjInRecipients);
			}
			JSONObject lObjInMainArray = new JSONObject();
			lObjInMainArray.put("recipients", lRecipients);
			lObjInMainArray.put("recipientCategory", "GEM");

			lRecipientArray.put(lObjInMainArray);
		}
		return lRecipientArray;
	}

	/**
	 * This method is used to send the notifications
	 * @param pPayLoadData
	 * @param pRecipientArray
	 * @param pEventId
	 * @param pNotificationAction
	 * @param pContractNumber
	 * @return true or false
	 */
	private static boolean sendMail(JSONObject pPayLoadData, JSONArray pRecipientArray, String pEventId,
			String pNotificationAction, String pContractNumber) {
		try {
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			JSONObject lDataToSendJson = new JSONObject();
			String lCorrelationId = "CR-" + String.valueOf(new Date().getTime());
			lDataToSendJson.put("correlationId", lCorrelationId);
			lDataToSendJson.put("eventId", pEventId);
			lDataToSendJson.put("notificationData", pPayLoadData);
			lDataToSendJson.put("recipientDetails", pRecipientArray);
			lDataToSendJson.put("referenceNumber", "GEM-" + lCorrelationId);
			lDataToSendJson.put("initiatingAppId", "Fulfilment");
			lDataToSendJson.put("initiatingUser", "Fulfilment");

			String lNotificationUrl = ConfigReader.getProperty("notificationURL");
			String lStrResponse = WebServiceUtil.getResponse(lNotificationUrl, lDataToSendJson.toString(),
					WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON, WorkflowConstants.REQUEST_TYPE_POST);
			JSONObject lResponseJson = new JSONObject();
			if (!lStrResponse.equals("")) {
				lResponseJson = new JSONObject(lStrResponse);
			}
			String lStatus = WorkflowConstants.FAILURE_1;
			if (lResponseJson.has(WorkflowConstants.STATUS)) {
				lStatus = lResponseJson.getString(WorkflowConstants.STATUS);
			}
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(pContractNumber);
			lQueryParams.add(lCorrelationId);
			lQueryParams.add(lNotificationUrl);
			lQueryParams.add(lDataToSendJson.toString());
			lQueryParams.add(lStrResponse);
			lQueryParams.add(lStatus);
			lQueryParams.add(pNotificationAction);

			if (lStatus.equalsIgnoreCase("success")) {
				String lQueryToInsertMailNotificationHistory = QueryHelper
						.getQueryByName("insert_mailNotificationHistory");
				lmDataAccessObject.executeUpdate(lQueryToInsertMailNotificationHistory, lQueryParams);
			}
			if (lStatus.equalsIgnoreCase(WorkflowConstants.FAILURE_1) || lStatus.equals("")) {
				String lQueryToInsertPendingMailNotification = QueryHelper
						.getQueryByName("insert_pendingMailNotification");
				lmDataAccessObject.executeUpdate(lQueryToInsertPendingMailNotification, lQueryParams);
			}
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("Mail send successfully : ");
				LOGGER.debug("Exit form sendMail : ");
			}
			return true;
		} catch (Exception exception) {
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("Exception in sendMail : ", exception);
				LOGGER.debug("Exit form sendMail : ");
			}
			return false;
		}
	}
	
	/**
	 * This method is used to add or subtract number of days from the provided date
	 * @param pDate
	 * @param pDays
	 * @return {@code Date}
	 */
	private static Date addOrSubtractDaysFromDate(Date pDate, int pDays) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering addOrSubtractDaysFromDate method");
		Date calculatedDate = null;
		if (pDate != null) {
			Calendar cal = Calendar.getInstance();
			cal.setTime(pDate);
			cal.add(Calendar.DATE, pDays);
			calculatedDate = cal.getTime();
		}
		return calculatedDate;
	}

	public static void paymentStatusNotification(JSONObject pInputParams, String paymentStatus,
			String pNotificationAction) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in SuccessPaymentStatusNotification + ", pInputParams);
		}

		try {
			JSONObject paymentDetails = new JSONObject();
			paymentDetails.put("order_id", pInputParams.getString(WorkflowConstants.DB_CONTRACT_NUMBER));
			paymentDetails.put(WorkflowConstants.ORDER_NUMBER, pInputParams.getString(WorkflowConstants.DB_CONTRACT_NUMBER));
			paymentDetails.put(WorkflowConstants.REFERENCE_NUMBER, pInputParams.getString(WorkflowConstants.REFERENCE_NUMBER));
			paymentDetails.put(WorkflowConstants.PAYMENT_DATE, pInputParams.getString(WorkflowConstants.PAYMENT_DATE));
			paymentDetails.put(WorkflowConstants.AMOUNT_IN_INR, pInputParams.getString(WorkflowConstants.AMOUNT_IN_INR));

			OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
			Order lOrder = orderServiceImpl.getOrder(pInputParams.getString(WorkflowConstants.DB_CONTRACT_NUMBER));
			JSONArray recipientArray = getRecipientArray(lOrder, WorkflowConstants.SELLER);
			String eventId = "";
			if (paymentStatus.equalsIgnoreCase(WorkflowConstants.PAYMENT_STATUS_SUCCESS))
				eventId = WorkflowConstants.PAYMENT_SUCCESS_EMAIL_EVENT_ID;
			if (paymentStatus.equalsIgnoreCase(WorkflowConstants.PAYMENT_STATUS_PENDING))
				eventId = WorkflowConstants.PAYMENT_PENDING_EMAIL_EVENT_ID;
			if (paymentStatus.equalsIgnoreCase(WorkflowConstants.PAYMENT_STATUS_FAILURE))
				eventId = WorkflowConstants.PAYMENT_FAILURE_EMAIL_EVENT_ID;

			sendMail(paymentDetails, recipientArray, eventId, pNotificationAction,
					pInputParams.getString(WorkflowConstants.DB_CONTRACT_NUMBER));
		} catch (Exception exception) {
			LOGGER.debug("Exception while creation of data for payment cuccess :: ", exception);
		}
	}

	public static void sendBlindMail(JSONArray recipentDetails, JSONObject notificationData, String contract_number,
			String notificationAction) throws SystemException
	{
		if(LOGGER.isDebugEnabled()){
			LOGGER.debug("Entering in send blind mail :: ", notificationData);
		}
		JSONObject dataToSend = new JSONObject();
		Long currentTime = new Date().getTime();
		String lStatus = "";
		String url = "";
		String lStrResponse = "";
		try
		{
			dataToSend.put("eventId", WorkflowConstants.BLIND_MAIL_EVENT_ID);
			dataToSend.put("channel", "mail");
			dataToSend.put("correlationId", "CR-"+currentTime);
			dataToSend.put("initiatingAppId", " ");
			dataToSend.put("locale", " ");
			dataToSend.put("initiatingUser", "IDA");
			dataToSend.put("tenantId", "IDA");
			dataToSend.put("referenceNumber", currentTime);
			dataToSend.put("recipientDetails", recipentDetails);
			dataToSend.put("notificationData", notificationData);

			url = ConfigReader.getProperty("blindEmailSenderUrl");
			lStrResponse = WebServiceUtil.getResponse(url, dataToSend.toString(), "application/json", "POST");
			JSONObject responseJson = null;
			if (!lStrResponse.equals("")) {
				responseJson = new JSONObject(lStrResponse);
			}
			lStatus = WorkflowConstants.FAILURE_1;
			if (responseJson != null && responseJson.has(WorkflowConstants.STATUS)) {
				lStatus = responseJson.getString(WorkflowConstants.STATUS);
			}
		}
		catch(JSONException exception)
		{
			LOGGER.fatal("Exception while putting data into json object :: ", exception);
			throw new SystemException("","Exception while putting data into JSON object for sending to notification services");
		}
		List<String> queryParams = new ArrayList<>();
		queryParams.add(contract_number);
		queryParams.add("CR-" + currentTime);
		queryParams.add(url);
		queryParams.add(dataToSend.toString());
		queryParams.add(lStrResponse);
		queryParams.add(lStatus);
		queryParams.add(notificationAction);

		try
		{
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			if (lStatus.equals("success") || lStatus.equals("SUCCESS")) {
				String queryToInsertMailNotificationHistory = QueryHelper.getQueryByName("insert_mailNotificationHistory");
				lmDataAccessObject.executeUpdate(queryToInsertMailNotificationHistory, queryParams);
			}
			if (lStatus.equals(WorkflowConstants.FAILURE_1) || lStatus.equals("FAILURE") || lStatus.equals("")) {
				String queryToInsertMailNotificationHistory = QueryHelper.getQueryByName("insert_pendingMailNotification");
				lmDataAccessObject.executeUpdate(queryToInsertMailNotificationHistory, queryParams);
			}
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("Exit form sendMail Method :: ");
			}
		}
		catch(Exception exception)
		{
			LOGGER.fatal("Exception while saving data into notification table for success or failure case :: ");
		}
	}

	public static void serviceStartDateReminderMailToSeller(Order pOrder) throws JSONException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in serviceStartDateReminderMailToSeller");

		JSONObject payLoadData = new JSONObject();
		payLoadData.put(WorkflowConstants.ORDER_NUMBER, pOrder.getContract().getNumber() != null ? pOrder.getContract().getNumber() : "");
		payLoadData.put(WorkflowConstants.ORDER_DATE_1, pOrder.getCreateOn());

		sendMail(payLoadData, getRecipientArray(pOrder, WorkflowConstants.SELLER),
				WorkflowConstants.SERVICE_START_DATE_REMINDER_EVENT_ID, "ServiceStartDateReminder",
				pOrder.getContract().getNumber());
	}

	public static void serviceStartDateReachedResourcesNotAssignedReminderMailToSeller(Order pOrder) throws JSONException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in serviceStartDateReachedResourcesNotAssignedReminderMailToSeller");

		JSONObject payLoadData = new JSONObject();
		payLoadData.put(WorkflowConstants.ORDER_NUMBER, pOrder.getContract().getNumber() != null ? pOrder.getContract().getNumber() : "");
		payLoadData.put(WorkflowConstants.ORDER_DATE_1, pOrder.getCreateOn());
		payLoadData.put(WorkflowConstants.CONSIGNEE_NAME_LOCATION, pOrder.getConsignees().get(0).getShipping_address().getName());

		sendMail(payLoadData, getRecipientArray(pOrder, WorkflowConstants.SELLER),
				WorkflowConstants.SERVICE_START_DATE_REACHED_RESOURCE_NOT_ASSIGNED_EVENT_ID,
				"ServiceStartDateReachedResourcesNotAssignedReminder", pOrder.getContract().getNumber());
	}

	public static void resourceProvidedBySellerMailToBuyer(Order pOrder, String pOrderItemId) throws JSONException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in resourceProvidedBySellerMailToBuyer");

		JSONObject payLoadData = new JSONObject();
		payLoadData.put(WorkflowConstants.ORDER_NUMBER, pOrder.getContract().getNumber() != null ? pOrder.getContract().getNumber() : "");
		String lServiceName = "";
		if (pOrder != null && pOrder.getOrderItems() != null) {
			for (OrderItem lOrderItem : pOrder.getOrderItems()) {
				if (pOrderItemId.equalsIgnoreCase(lOrderItem.getItemId())) {
					lServiceName = lOrderItem.getTitle();
					break;
				}
			}
		}
		payLoadData.put("service_name", lServiceName);
		payLoadData.put(WorkflowConstants.ORDER_DATE_1, pOrder.getCreateOn());

		sendMail(payLoadData, getRecipientArray(pOrder, WorkflowConstants.BUYER),
				WorkflowConstants.SERVICE_RESOURCE_PROVIDED_BY_SELLER_EVENT_ID,
				"ResourceProvidedBySeller", pOrder.getContract().getNumber());
	}

	public static void resourceRejectedByConsigneeMailToSeller(Order pOrder, int pNoOfRejectedResource, JSONArray pResourceJSONArray) throws JSONException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in resourceRejectedByConsigneeMailToSeller");

		JSONObject payLoadData = new JSONObject();
		payLoadData.put(WorkflowConstants.ORDER_NUMBER, pOrder.getContract().getNumber() != null ? pOrder.getContract().getNumber() : "");
		payLoadData.put("no_of_res_rejected", pNoOfRejectedResource);
		payLoadData.put("resource_names", pResourceJSONArray);
		payLoadData.put(WorkflowConstants.CONSIGNEE_NAME_LOCATION, pOrder.getConsignees().get(0).getShipping_address().getName());

		sendMail(payLoadData, getRecipientArray(pOrder, WorkflowConstants.SELLER),
				WorkflowConstants.SERVICE_RESOURCE_REJECTED_BY_CONSIGNEE_EVENT_ID,
				"ResourceRejectedByConsignee", pOrder.getContract().getNumber());
	}


	public static void afterVerificationAndSubmissionOfLogSheetMailToSeller(String pContractNumber, String pDateTime) throws JSONException, SystemException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in afterVerificationAndSubmissionOfLogSheetMailToSeller");

		IOrderService lIOrderService = new OrderServiceImpl();
		Order lOrder = lIOrderService.getOrder(pContractNumber);
		JSONObject payLoadData = new JSONObject();
		payLoadData.put(WorkflowConstants.ORDER_NUMBER, lOrder.getContract().getNumber() != null ? lOrder.getContract().getNumber() : "");
		payLoadData.put(WorkflowConstants.CONSIGNEE_NAME_LOCATION, lOrder.getConsignees().get(0).getShipping_address().getName());
		payLoadData.put("date_time", pDateTime);

		sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.SELLER),
				WorkflowConstants.SERVICE_AFTER_VERIFICATION_AND_SUBMISSION_OF_LOG_SHEET_EVENT_ID,
				"AfterVerificationAndSubmissionOfLogSheet", lOrder.getContract().getNumber());
	}

	public static void serviceLevelViolationsRecordedMailToSeller(String pContractNumber, JSONArray pSlaDataJSONArray, String pDateTime) throws JSONException, SystemException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in serviceLevelViolationsRecordedMailToSeller");

		IOrderService lIOrderService = new OrderServiceImpl();
		Order lOrder = lIOrderService.getOrder(pContractNumber);
		JSONObject payLoadData = new JSONObject();
		payLoadData.put(WorkflowConstants.ORDER_NUMBER, lOrder.getContract().getNumber() != null ? lOrder.getContract().getNumber() : "");
		payLoadData.put(WorkflowConstants.CONSIGNEE_NAME_LOCATION, lOrder.getConsignees().get(0).getShipping_address().getName());
		payLoadData.put("sla_data", pSlaDataJSONArray);
		payLoadData.put("date_time", pDateTime);

		sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.SELLER),
				WorkflowConstants.SERVICE_VIOLATIONS_RECORDER_BY_CONSIGNEE_EVENT_ID,
				"ServiceLevelViolationsRecorded", lOrder.getContract().getNumber());
	}
	
	public static void orderAmendmentNotification(String newContractNumber, String oldContractNumber) throws JSONException, SystemException
	{
		if(LOGGER.isDebugEnabled())
		{
			LOGGER.debug("Entering in orderAmendmentNotification with new contract number :- " + newContractNumber + ", old contract number :- " + oldContractNumber);
		}
		
		IOrderService lOrderService = new OrderServiceImpl();
		Order lDbOrder = lOrderService.getOrder(newContractNumber);
		JSONObject lPayload = new JSONObject();
		lPayload.put("old_contract_number", oldContractNumber);
		lPayload.put("new_contract_number", newContractNumber);
		
		
		sendMail(lPayload, getRecipientArray(lDbOrder, WorkflowConstants.SELLER), WorkflowConstants.AMENDMENT_CONTRACT_CREATION_EMAIL_TEMPLATE, "CreationOfAmendmentOrder", lDbOrder.getContract().getNumber());
	}

	public static void startupMailToSeller(JSONObject pInputDetails) throws JSONException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in startupMailToSeller");

		JSONObject lPayload = new JSONObject();
		lPayload.put("startup_name", pInputDetails.getString("startup_name"));
		lPayload.put("product_name", pInputDetails.getString("product_name"));
		lPayload.put("sector", pInputDetails.getString("sector"));

		Seller lSeller = new Seller();
		lSeller.setOrganizationName("");
		lSeller.setMobile("");
		lSeller.setEmail(pInputDetails.getString("seller_email"));
		Order lOrder = new Order();
		lOrder.setSeller(lSeller);

		sendMail(lPayload, getRecipientArray(lOrder, WorkflowConstants.SELLER), WorkflowConstants.STARTUP_EVENT_ID,
				"Startup", pInputDetails.getString("arx_seller_id"));
	}

	/**
	 * On the basis of payment status, this method is used to send the notification
	 * for OEM subscription payment
	 * 
	 * @param pInputParams
	 * @param pPaymentStatus
	 * @param pNotificationAction
	 */
	public static void oemSubscriptionPaymentStatusNotification(JSONObject pInputParams, String pPaymentStatus,
			String pNotificationAction) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in oemSubscriptionPaymentStatusNotification : " + pInputParams);
		}

		try {
			IOemService lIOemService = new OemServiceImpl();
			OemSubscriptionDetails lOemSubscriptionDetails = lIOemService
					.getOemSubscriptionDetailsById(pInputParams.getString("oem_subscription_details_id"));
			JSONObject lPaymentDetailJson = new JSONObject();
			lPaymentDetailJson.put("subscription_type", lOemSubscriptionDetails.getSubscriptionType().toUpperCase());
			lPaymentDetailJson.put(WorkflowConstants.REFERENCE_NUMBER, pInputParams.getString(WorkflowConstants.REFERENCE_NUMBER));
			lPaymentDetailJson.put(WorkflowConstants.PAYMENT_DATE, pInputParams.getString(WorkflowConstants.PAYMENT_DATE));
			lPaymentDetailJson.put(WorkflowConstants.AMOUNT_IN_INR, pInputParams.getString(WorkflowConstants.AMOUNT_IN_INR));

			JSONObject lUserDetailJSON = ArxUtility.getUserDetailsByArxUserId(lOemSubscriptionDetails.getArxSellerId());
			Seller lSeller = new Seller();
			lSeller.setOrganizationName("");
			lSeller.setMobile(lUserDetailJSON.getString(WorkflowConstants.MOBILE_NUMBER));
			lSeller.setEmail(lUserDetailJSON.getString("emailAddress"));
			Order lOrder = new Order();
			lOrder.setSeller(lSeller);

			JSONArray lRecipientArray = getRecipientArray(lOrder, WorkflowConstants.SELLER);
			String lEventId = "";
			if (pPaymentStatus.equalsIgnoreCase(WorkflowConstants.PAYMENT_STATUS_SUCCESS)) {
				//START Changes for GEMFMT-2118
				if(pInputParams.getBoolean("is_tds_applicable_on_invoice")) {
					lEventId = WorkflowConstants.TDS_APPLICABLE_OEM_PAYMENT_SUCCESS_EMAIL_EVENT_ID;
				} else {
					lEventId = WorkflowConstants.OEM_PAYMENT_SUCCESS_EMAIL_EVENT_ID;
				}
				//END Changes for GEMFMT-2118
			}
			if (pPaymentStatus.equalsIgnoreCase(WorkflowConstants.PAYMENT_STATUS_PENDING))
				lEventId = WorkflowConstants.OEM_PAYMENT_PENDING_EMAIL_EVENT_ID;
			if (pPaymentStatus.equalsIgnoreCase(WorkflowConstants.PAYMENT_STATUS_FAILURE))
				lEventId = WorkflowConstants.OEM_PAYMENT_FAILURE_EMAIL_EVENT_ID;

			sendMail(lPaymentDetailJson, lRecipientArray, lEventId, pNotificationAction,
					lOemSubscriptionDetails.getArxSellerId());
		} catch (Exception e) {
			LOGGER.fatal("Exception in oemSubscriptionPaymentStatusNotification ", e);
		}

		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving oemSubscriptionPaymentStatusNotification : ");
		}
	}

	/**
	 * On the basis of payment status, this method is used to send the notification
	 * for epbg challan payment
	 * 
	 * @param pInputParams
	 * @param pPaymentStatus
	 * @param pNotificationAction
	 */
	public static void epbgChallanPaymentStatusNotification(JSONObject pInputParams, String pPaymentStatus,
			String pNotificationAction) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in epbgChallanPaymentStatusNotification : " + pInputParams);
		}

		try {
			IEpbgService lIEpbgService = new EpbgServiceImpl();
			ChallanMaster lChallanMaster = lIEpbgService.getChallan(pInputParams.getString(WorkflowConstants.CHALLAN_NUMBER));
			JSONObject lPaymentDetailJson = new JSONObject();
			lPaymentDetailJson.put(WorkflowConstants.CHALLAN_NUMBER, lChallanMaster.getGemChallanNumber());
			lPaymentDetailJson.put(WorkflowConstants.REFERENCE_NUMBER, pInputParams.getString(WorkflowConstants.REFERENCE_NUMBER));
			lPaymentDetailJson.put(WorkflowConstants.PAYMENT_DATE, pInputParams.getString(WorkflowConstants.PAYMENT_DATE));
			lPaymentDetailJson.put(WorkflowConstants.AMOUNT_IN_INR, pInputParams.getString(WorkflowConstants.AMOUNT_IN_INR));

			IOrderService lIOrderService = new OrderServiceImpl();
			Order lOrder = lIOrderService.getOrder(lChallanMaster.getLedgerMasters().get(0).getContractNumber());
			JSONArray lRecipientArray = getRecipientArray(lOrder, WorkflowConstants.SELLER);
			String lEventId = "";
			if (pPaymentStatus.equalsIgnoreCase(WorkflowConstants.PAYMENT_STATUS_SUCCESS))
				lEventId = WorkflowConstants.EPBG_CHALLAN_PAYMENT_SUCCESS_EMAIL_EVENT_ID;
			if (pPaymentStatus.equalsIgnoreCase(WorkflowConstants.PAYMENT_STATUS_PENDING))
				lEventId = WorkflowConstants.EPBG_CHALLAN_PAYMENT_PENDING_EMAIL_EVENT_ID;
			if (pPaymentStatus.equalsIgnoreCase(WorkflowConstants.PAYMENT_STATUS_FAILURE))
				lEventId = WorkflowConstants.EPBG_CHALLAN_PAYMENT_FAILURE_EMAIL_EVENT_ID;

			sendMail(lPaymentDetailJson, lRecipientArray, lEventId, pNotificationAction,
					lChallanMaster.getGemChallanNumber());
		} catch (Exception e) {
			LOGGER.fatal("Exception in epbgChallanPaymentStatusNotification ", e);
		}

		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving epbgChallanPaymentStatusNotification : ");
		}
	}

	/**
	 * this method is used to send the notification to seller on generation of epbg
	 * challan
	 * 
	 * @param pInputParams
	 * @throws JSONException
	 */
	public static void epbgChallanGenerationMailToSeller(JSONObject pInputParams) throws JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in epbgChallanGenerationMailToSeller : " + pInputParams);
		}

		try {
			IEpbgService lIEpbgService = new EpbgServiceImpl();
			ChallanMaster lChallanMaster = lIEpbgService.getChallan(pInputParams.getString(WorkflowConstants.CHALLAN_NUMBER));
			IOrderService lIOrderService = new OrderServiceImpl();
			Order lOrder = lIOrderService.getOrder(lChallanMaster.getLedgerMasters().get(0).getContractNumber());
			JSONArray lRecipientArray = getRecipientArray(lOrder, WorkflowConstants.SELLER);
			JSONObject lPayloadData = new JSONObject();
			lPayloadData.put(WorkflowConstants.CHALLAN_NUMBER, lChallanMaster.getGemChallanNumber());
			lPayloadData.put(WorkflowConstants.AMOUNT_IN_INR, lChallanMaster.getChallanAmount().toString());
			lPayloadData.put("payment_due_date", lChallanMaster.getPaymentDueDate());
			sendMail(lPayloadData, lRecipientArray, WorkflowConstants.EPBG_GENERATE_CHALLAN_EMAIL_EVENT_ID,
					"EpbgChallanGeneration", lChallanMaster.getGemChallanNumber());
		} catch (Exception e) {
			LOGGER.fatal("Exception in epbgChallanGenerationMailToSeller : ", e);
		}

		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving epbgChallanGenerationMailToSeller : ");
		}
	}

	public static void cancellationRequestAcceptedBySellerMailToBuyer(Order pOrder) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in cancellationRequestAcceptedBySellerMailToBuyer");
		}

		try {
			JSONObject payloadData = new JSONObject();
			payloadData.put(WorkflowConstants.ORDER_NUMBER, pOrder.getContract().getNumber());
			payloadData.put("qty", pOrder.getOrderItems().get(0).getQuantity());
			payloadData.put(WorkflowConstants.PRODUCT_NAME_1, pOrder.getOrderItems().get(0).getTitle());
			List<OrderItem> orderItemList = pOrder.getOrderItems();
			if (CollectionUtils.isNotEmpty(orderItemList)) {
				if (orderItemList.size() == 1)
					payloadData.put(WorkflowConstants.REMAINING_PRODUCT_COUNT_OTHERS, " ");
				else if (orderItemList.size() > 1)
					payloadData.put(WorkflowConstants.REMAINING_PRODUCT_COUNT_OTHERS, "and " + (orderItemList.size() - 1) + WorkflowConstants.OTHERS);
			}

			sendMail(payloadData, getRecipientArray(pOrder, WorkflowConstants.BUYER),
					WorkflowConstants.ORDER_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER_EMAIL_TO_BUYER_EVENT_ID,
					WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER,
					pOrder.getContract().getNumber());
		} catch (Exception e) {
			LOGGER.fatal("Exception in cancellationRequestAcceptedBySellerMailToBuyer : ", e);
		}

		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving cancellationRequestAcceptedBySellerMailToBuyer");
		}
	}

	public static void cancellationRequestAcceptedBySellerMailToSeller(Order pOrder) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in cancellationRequestAcceptedBySellerMailToSeller");
		}

		try {
			JSONObject payloadData = new JSONObject();
			payloadData.put(WorkflowConstants.ORDER_NUMBER, pOrder.getContract().getNumber());
			payloadData.put(WorkflowConstants.ORDER_CREATE_DATE, pOrder.getCreateOn());
			payloadData.put(WorkflowConstants.CANCELLATION_DATE, pOrder.getRejectionDate());

			sendMail(payloadData, getRecipientArray(pOrder, WorkflowConstants.SELLER),
					WorkflowConstants.ORDER_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER_EMAIL_TO_SELLER_EVENT_ID,
					WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER,
					pOrder.getContract().getNumber());
		} catch (Exception e) {
			LOGGER.fatal("Exception in cancellationRequestAcceptedBySellerMailToSeller : ", e);
		}

		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving cancellationRequestAcceptedBySellerMailToSeller");
		}
	}

	public static void sellerCancelledOrderMailToBuyer(Order pOrder) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in sellerCancelledOrderMailToBuyer");
		}

		try {
			JSONObject payloadData = new JSONObject();
			payloadData.put(WorkflowConstants.ORDER_NUMBER, pOrder.getContract().getNumber());
			payloadData.put("qty", pOrder.getOrderItems().get(0).getQuantity());
			payloadData.put(WorkflowConstants.PRODUCT_NAME_1, pOrder.getOrderItems().get(0).getTitle());
			List<OrderItem> orderItemList = pOrder.getOrderItems();
			if (CollectionUtils.isNotEmpty(orderItemList)) {
				if (orderItemList.size() == 1)
					payloadData.put(WorkflowConstants.REMAINING_PRODUCT_COUNT_OTHERS, " ");
				else if (orderItemList.size() > 1)
					payloadData.put(WorkflowConstants.REMAINING_PRODUCT_COUNT_OTHERS, "and " + (orderItemList.size() - 1) + WorkflowConstants.OTHERS);
			}
			payloadData.put(WorkflowConstants.REASON, pOrder.getRejectionReason());
			IOrderService lIOrderService = new OrderServiceImpl();
			String lLeftTime = lIOrderService.getLeftTimeByDate(pOrder.getCreateOn());
			payloadData.put(WorkflowConstants.TIME_LEFT, lLeftTime);

			sendMail(payloadData, getRecipientArray(pOrder, WorkflowConstants.BUYER),
					WorkflowConstants.CANCEL_ORDER_EVENT_ID, "sellerCancelledOrderNotificationToBuyer",
					pOrder.getContract().getNumber());
		} catch (Exception e) {
			LOGGER.fatal("Exception in sellerCancelledOrderMailToBuyer : ", e);
		}

		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving sellerCancelledOrderMailToBuyer");
		}
	}

	public static void sellerCancelledOrderMailToSeller(Order pOrder) throws JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in sellerCancelledOrderMailToSeller");
		}

		try {
			JSONObject payloadData = new JSONObject();
			payloadData.put(WorkflowConstants.ORDER_NUMBER, pOrder.getContract().getNumber());
			payloadData.put(WorkflowConstants.ORDER_CREATE_DATE, StringUtils.getDateAsString(pOrder.getCreateOn()));
			payloadData.put(WorkflowConstants.CANCELLATION_DATE, StringUtils.getDateAsString(pOrder.getRejectionDate()));

			sendMail(payloadData, getRecipientArray(pOrder, WorkflowConstants.SELLER),
					WorkflowConstants.CANCEL_ORDER_BUYER_EVENT_ID, "sellerCancelledOrderNotificationToSeller",
					pOrder.getContract().getNumber());
		} catch (Exception e) {
			LOGGER.fatal("Exception in sellerCancelledOrderMailToSeller : ", e);
		}

		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving sellerCancelledOrderMailToSeller");
		}
	}

	public static void quantityIncresingAmendmentNotification(Order pOrder) throws JSONException, SystemException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in quantityIncresingAmendmentNotification with new contract number :- "
					+ pOrder.getContract().getNumber() + ", parent contract number :- "
					+ pOrder.getAmendment().getAmended_purchase_number());
		}
		JSONObject lPayload = new JSONObject();
		lPayload.put(WorkflowConstants.BUYER_OFFICE, StringUtils.getValueOrHyphen(pOrder.getBuyer().getOrganizationName()));
		lPayload.put("number", StringUtils.getValueOrHyphen(pOrder.getContract().getNumber()));
		JSONObject lBidJson = new JSONObject(pOrder.getTender_details().toString());
		lPayload.put("BidNo", StringUtils.getValueOrHyphen(lBidJson.getString("bid_no")));

		JSONArray lProductJson = new JSONArray();
		List<OrderItem> lOrderItemList = pOrder.getOrder_items();
		for (OrderItem lOrderItem : lOrderItemList) {
			JSONObject lProductObject = new JSONObject();
			lProductObject.put(WorkflowConstants.PRODUCT_TITLE, StringUtils.getValueOrHyphen(lOrderItem.getTitle()));
			lProductObject.put("qty", StringUtils.getValueOrHyphen(String.valueOf(lOrderItem.getQuantity())));
			lProductObject.put("unit_price",
					StringUtils.getValueOrHyphen(String.valueOf(lOrderItem.getUnitPrice().getValue())));
			lProductJson.put(lProductObject);
		}
		lPayload.put(WorkflowConstants.PRODUCTS, lProductJson);
		sendMail(lPayload, getRecipientArray(pOrder, WorkflowConstants.SELLER),
				WorkflowConstants.QUANTITY_INCRESING_AMENDMENT_CONTRACT_CREATION_EVENT_ID,
				"CreationOfQuantityIncresingOrder", pOrder.getContract().getNumber());
	}

	public static void oemExpirationNotification(List<HashMap<String, Object>> lOemNotificationList,
			String pContractExpiration) throws JSONException {
		JSONObject lUserDetailJSON = new JSONObject();
		Seller lSeller = new Seller();
		lSeller.setOrganizationName("");
		Order lOrder = new Order();
		JSONArray lRecipientArray = new JSONArray();
		JSONObject lOemDetailJson = new JSONObject();
		String lEventId = "";
		String lArxId = "";
		for (HashMap<String, Object> lOemData : lOemNotificationList) {
			lArxId = lOemData.get("arx_seller_id").toString();
			lUserDetailJSON = ArxUtility.getUserDetailsByArxUserId(lArxId);
			lSeller.setMobile(lUserDetailJSON.getString(WorkflowConstants.MOBILE_NUMBER));
			lSeller.setEmail(lUserDetailJSON.getString("emailAddress"));
			lOrder.setSeller(lSeller);
			lRecipientArray = getRecipientArray(lOrder, WorkflowConstants.SELLER);
			String subscriptionEndDate = lOemData.get("subscription_end_date").toString();
			subscriptionEndDate = subscriptionEndDate.split(" ")[0];
			lOemDetailJson.put("subscription_end_date", subscriptionEndDate);
			if (pContractExpiration.equalsIgnoreCase(WorkflowConstants.GEM_PRE_OEM_SUBSCRIPTION_EXPIRATAION)) {
				lEventId = WorkflowConstants.PRE_OEM_SUBSCRIPTION_EXPIRATION_EVENT_ID;
			} else if (pContractExpiration.equalsIgnoreCase(WorkflowConstants.GEM_POST_OEM_SUBSCRIPTION_EXPIRATAION)) {
				lEventId = WorkflowConstants.POST_OEM_SUBSCRIPTION_EXPIRATION_EVENT_ID;
			}
			sendMail(lOemDetailJson, lRecipientArray, lEventId, pContractExpiration, lArxId);
		}
	}

	public static void amcPaymentStatusNotification(JSONObject pInputParams, String pPaymentStatus,
			String pNotificationAction) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in amcPaymentStatusNotification + ", pInputParams);
		}
		try {
			JSONObject lPaymentDetailJson = new JSONObject();
			lPaymentDetailJson.put(WorkflowConstants.ORDER_NUMBER, pInputParams.getString(WorkflowConstants.DB_CONTRACT_NUMBER));
			lPaymentDetailJson.put(WorkflowConstants.REFERENCE_NUMBER, pInputParams.getString(WorkflowConstants.REFERENCE_NUMBER));
			lPaymentDetailJson.put(WorkflowConstants.PAYMENT_DATE, pInputParams.getString(WorkflowConstants.PAYMENT_DATE));
			lPaymentDetailJson.put(WorkflowConstants.AMOUNT_IN_INR, pInputParams.getString(WorkflowConstants.AMOUNT_IN_INR));
			lPaymentDetailJson.put(WorkflowConstants.AMCFY, pInputParams.getString(WorkflowConstants.AMCFY));

			JSONArray lRecipientArray = getRecipientArray(
					new OrderServiceImpl().getOrder(pInputParams.getString(WorkflowConstants.DB_CONTRACT_NUMBER)),
					WorkflowConstants.SELLER);
			String lEventId = "";
			if (pPaymentStatus.equalsIgnoreCase(WorkflowConstants.PAYMENT_STATUS_PENDING))
				lEventId = MailEventConstants.AMC_PAYMENT_PENDING_EMAIL_EVENT_ID;
			if (pPaymentStatus.equalsIgnoreCase(WorkflowConstants.PAYMENT_STATUS_SUCCESS))
				lEventId = MailEventConstants.AMC_PAYMENT_SUCCESS_EMAIL_EVENT_ID;
			if (pPaymentStatus.equalsIgnoreCase(WorkflowConstants.PAYMENT_STATUS_FAILURE))
				lEventId = MailEventConstants.AMC_PAYMENT_FAILURE_EMAIL_EVENT_ID;

			sendMail(lPaymentDetailJson, lRecipientArray, lEventId, pNotificationAction,
					pInputParams.getString(WorkflowConstants.DB_CONTRACT_NUMBER));
		} catch (Exception exception) {
			LOGGER.debug("Exception in amcPaymentStatusNotification : ", exception);
		}
	}

	public static void cmAccountCreationNotification(JSONObject pInputParams) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in cmAccountCreationNotification : " + pInputParams);
		}
		try {
			JSONObject lPayloadJson = new JSONObject();
			lPayloadJson.put("account_number", pInputParams.getString("seller_account_no"));
			lPayloadJson.put("ifsc_code", pInputParams.getString("ifsc_code"));

			Seller lSeller = new Seller();
			lSeller.setOrganizationName("");
			lSeller.setMobile("");
			lSeller.setEmail(pInputParams.getString("seller_email_id"));
			Order lOrder = new Order();
			lOrder.setSeller(lSeller);

			sendMail(lPayloadJson, getRecipientArray(lOrder, WorkflowConstants.SELLER),
					MailEventConstants.CM_ACCOUNT_CREATION_EMAIL_EVENT_ID, "CmCreateAccount",
					pInputParams.getString("seller_email_id"));
		} catch (Exception exception) {
			LOGGER.debug("Exception in cmAccountCreationNotification : ", exception);
		}
	}

	public static void notifySellerForServiceQuantityIncreases(String pContractNumber) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in notifySellerForServiceQuantityIncreases : ");
		try {
			IOrderService iOrderService = new OrderServiceImpl();
			Order lDbOrder = iOrderService.getOrder(pContractNumber);
			JSONObject lPayload = new JSONObject();
			lPayload.put("quantity", StringUtils.getValueOrHyphen(String.valueOf(lDbOrder.getTotalQuantity())));
			lPayload.put(WorkflowConstants.DB_CONTRACT_NUMBER,
					StringUtils.getValueOrHyphen(lDbOrder.getAmendment().getAmended_purchase_number()));
			lPayload.put("child_contract_number", StringUtils.getValueOrHyphen(pContractNumber));
			lPayload.put("start_date", StringUtils.getValueOrHyphen(lDbOrder.getContract().getStart_date().toString()));
			lPayload.put("end_date", StringUtils.getValueOrHyphen(lDbOrder.getContract().getEnd_date().toString()));
			sendMail(lPayload, getRecipientArray(lDbOrder, WorkflowConstants.SELLER),
					WorkflowConstants.SERVICE_QUANTITY_INCRESING_EVENT_ID, "notifySellerForSeriviceQtyIncrease",
					pContractNumber);

		} catch (Exception e) {
			LOGGER.fatal("Exception in notifySellerForServiceQuantityIncreases : ", e);
		}
	}

	public static void notifySellerForCancellationRequestedByBuyerForEpbgOrTransaction(String pContractNumber) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in notifySellerForCancellationRequestedByBuyerForEpbgOrTransaction : ");
		try {
			IOrderService iOrderService = new OrderServiceImpl();
			Order lDbOrder = iOrderService.getOrder(pContractNumber);
			JSONObject lPayload = new JSONObject();
			lPayload.put(WorkflowConstants.REASON, StringUtils.getValueOrHyphen(lDbOrder.getRejectionReason()));
			lPayload.put(WorkflowConstants.DB_CONTRACT_NUMBER, StringUtils.getValueOrHyphen(pContractNumber));
			lPayload.put("date", StringUtils.getValueOrHyphen(lDbOrder.getNewContractEndDate().toString()));
			sendMail(lPayload, getRecipientArray(lDbOrder, WorkflowConstants.SELLER),
					WorkflowConstants.CANCELLATION_REQUEST_BY_BUYER_EVENT_ID, WorkflowConstants.FULFILMENT, pContractNumber);

		} catch (Exception e) {
			LOGGER.fatal("Exception in notifySellerForCancellationRequestedByBuyerForEpbgOrTransaction : ", e);
		}
	}

	public static void notifySellerForCancellationRequestedByBuyerForNotEpbgAndTransaction(String pContractNumber) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in notifySellerForCancellationRequestedByBuyerForNotEpbgAndTransaction : ");
		try {
			IOrderService iOrderService = new OrderServiceImpl();
			Order lDbOrder = iOrderService.getOrder(pContractNumber);
			JSONObject lPayload = new JSONObject();
			lPayload.put(WorkflowConstants.REASON, StringUtils.getValueOrHyphen(lDbOrder.getRejectionReason()));
			lPayload.put(WorkflowConstants.DB_CONTRACT_NUMBER, StringUtils.getValueOrHyphen(pContractNumber));
			lPayload.put("date", StringUtils.getValueOrHyphen(lDbOrder.getNewContractEndDate().toString()));
			sendMail(lPayload, getRecipientArray(lDbOrder, WorkflowConstants.SELLER),
					WorkflowConstants.CANCELLATION_REQUEST_BY_BUYER_NOT_EPBG_OR_TRANSACTION_EVENT_ID, WorkflowConstants.FULFILMENT,
					pContractNumber);

		} catch (Exception e) {
			LOGGER.fatal("Exception in notifySellerForCancellationRequestedByBuyerForNotEpbgAndTransaction : ", e);
		}
	}

	public static void reminderSellerForCancellationRequestedByBuyerForNotEpbgAndTransaction(String pContractNumber) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in reminderSellerForCancellationRequestedByBuyerForNotEpbgAndTransaction : ");
		try {
			IOrderService iOrderService = new OrderServiceImpl();
			Order lDbOrder = iOrderService.getOrder(pContractNumber);
			JSONObject lPayload = new JSONObject();
			lPayload.put(WorkflowConstants.DB_CONTRACT_NUMBER, StringUtils.getValueOrHyphen(pContractNumber));
			Calendar c = Calendar.getInstance();
			c.setTime(lDbOrder.getBuyerCancellationrequestDate());
			c.add(Calendar.DAY_OF_MONTH, 5);
			LocalDate lBuyerCancellationrequestDate = lDbOrder.getBuyerCancellationrequestDate().toInstant()
					.atZone(ZoneId.systemDefault()).toLocalDate();
			LocalDate lBuyerCancellationDate = lBuyerCancellationrequestDate.plusDays(5);
			lPayload.put("date", StringUtils.getValueOrHyphen(lBuyerCancellationDate.toString()));

			sendMail(lPayload, getRecipientArray(lDbOrder, WorkflowConstants.SELLER),
					WorkflowConstants.SELLER_REMINDER_FOR_CANCELLATION_REQUEST_BY_BUYER_EVENT_ID, WorkflowConstants.FULFILMENT,
					pContractNumber);

		} catch (Exception e) {
			LOGGER.fatal("Exception in reminderSellerForCancellationRequestedByBuyerForNotEpbgAndTransaction : ", e);
		}
	}

	public static void notifySellerForCancellationOrderDuetoNonpayment(String pContractNumber) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering seller notification method");
		try {
			IOrderService iOrderService = new OrderServiceImpl();
			Order lDbOrder = iOrderService.getOrder(pContractNumber);
			JSONObject lPayload = new JSONObject();
			lPayload.put(WorkflowConstants.DB_CONTRACT_NUMBER, StringUtils.getValueOrHyphen(pContractNumber));
			sendMail(lPayload, getRecipientArray(lDbOrder, WorkflowConstants.SELLER),
					WorkflowConstants.NOTIFICATION_FOR_PENDING_TRANSACTION_EVENT_ID, WorkflowConstants.FULFILMENT, pContractNumber);

		} catch (Exception e) {
			LOGGER.fatal(WorkflowConstants.FAILED_TO_SEND_NOTIFICATION_SELLER, e);
		}
	}

	public static void notifySellerForAmendment(String pContractNumber, String pAmendmentType, String pAmendmentUrl,
			String pAmendmentNumber) throws JSONException, SystemException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in notifySellerForAmendment" + pContractNumber);
		try {
			IOrderService lIOrderService = new OrderServiceImpl();
			Order lOrder = lIOrderService.getOrder(pContractNumber);
			JSONObject payLoadData = new JSONObject();
			payLoadData.put(WorkflowConstants.DB_CONTRACT_NUMBER, pContractNumber);
			payLoadData.put("buyer_org_name", lOrder.getBuyer().getOrganizationName());
			payLoadData.put("amendment_number", pAmendmentNumber);
			payLoadData.put("amendment_url", pAmendmentUrl);

			if (pAmendmentType.equalsIgnoreCase(WorkflowConstants.DP_REFIXATION))
				sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.SELLER),
						MailEventConstants.DP_REFIXATION_EMAIL_EVENT_ID, WorkflowConstants.DP_REFIXATION,
						lOrder.getContract().getNumber());
			else if (pAmendmentType.equalsIgnoreCase(WorkflowConstants.DP_PERFORMANCE_CUM_EXTENSION))
				sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.SELLER),
						MailEventConstants.DP_PERFORMANCE_CUM_EXTENSION_EMAIL_EVENT_ID, WorkflowConstants.DP_PERFORMANCE_CUM_EXTENSION,
						lOrder.getContract().getNumber());
		} catch (Exception ex) {
			LOGGER.fatal("Exception in notifySellerForAmendment: ", ex);
		}
	}

	public static void afterGenerationOfLogSheetMailToConsignee(String pContractNumber, String pLogVerificationCycle,
			String pDateTime) throws JSONException, SystemException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in afterGenerationOfLogSheetMailToConsignee");

		IOrderService lIOrderService = new OrderServiceImpl();
		Order lOrder = lIOrderService.getOrder(pContractNumber);
		JSONObject payLoadData = new JSONObject();
		payLoadData.put(WorkflowConstants.ORDER_NUMBER,
				lOrder.getContract().getNumber() != null ? lOrder.getContract().getNumber() : "");
		payLoadData.put("log_verification_date", pLogVerificationCycle);

		sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.BUYER),
				WorkflowConstants.SERVICE_AFTER_GENERATION_LOG_SHEET_EVENT_ID, "AfterGenerationOfLogSheet",
				lOrder.getContract().getNumber());
	}

	public static void afterVerificationAndSubmissionOfConsigneeLogSheetMailToSeller(String pContractNumber)
			throws JSONException, SystemException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in afterVerificationAndSubmissionOfConsigneeLogSheetMailToSeller");

		IOrderService lIOrderService = new OrderServiceImpl();
		Order lOrder = lIOrderService.getOrder(pContractNumber);
		JSONObject payLoadData = new JSONObject();
		payLoadData.put(WorkflowConstants.ORDER_NUMBER,
				lOrder.getContract().getNumber() != null ? lOrder.getContract().getNumber() : "");
		payLoadData.put("consignee_name", lOrder.getConsignees().get(0).getShipping_address().getName());

		sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.SELLER),
				WorkflowConstants.SERVICE_AFTER_VERIFICATION_AND_SUBMISSION_OF_CONSIGNEE_LOG_SHEET_EVENT_ID,
				"AfterVerificationAndSubmissionOfLogSheet", lOrder.getContract().getNumber());
	}

	public static void afterVerificationAndSubmissionOfSellerLogSheetMailToConsignee(String pAggregationCycleNumber)
			throws JSONException, SystemException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in afterVerificationAndSubmissionOfConsigneeLogSheetMailToSeller");
		try {
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String lContractNumber = null;
			String lAggregateStartDate = null;
			String lAggregateEndDate = null;
			String lBillingCycleId = null;
			String lBillingCycleEndDate = null;
			String lCurrentAggregateQuery = "select billing_cycle_id, contract_number, aggregate_cycle_start_date, aggregate_cycle_end_date from service_aggregate_cycle where aggregate_cycle_id = ?";
			List<String> lCurrentAggregateInputParam = new ArrayList<>();
			lCurrentAggregateInputParam.add(pAggregationCycleNumber);
			List<HashMap<String, Object>> lCurrentAggregateData = accessObject.fetchValues(lCurrentAggregateQuery,
					lCurrentAggregateInputParam);
			if (StringUtils.isNotEmpty(lCurrentAggregateData) && lCurrentAggregateData.get(0) != null) {
				lContractNumber = lCurrentAggregateData.get(0).get(WorkflowConstants.DB_CONTRACT_NUMBER) != null
						? lCurrentAggregateData.get(0).get(WorkflowConstants.DB_CONTRACT_NUMBER).toString()
						: null;
				lAggregateStartDate = lCurrentAggregateData.get(0).get("aggregate_cycle_start_date") != null
						? lCurrentAggregateData.get(0).get("aggregate_cycle_start_date").toString()
						: null;
				lAggregateEndDate = lCurrentAggregateData.get(0).get("aggregate_cycle_end_date") != null
						? lCurrentAggregateData.get(0).get("aggregate_cycle_end_date").toString()
						: null;
				lBillingCycleId = lCurrentAggregateData.get(0).get("billing_cycle_id") != null
						? lCurrentAggregateData.get(0).get("billing_cycle_id").toString()
						: null;
			}
			String lCurrentBillingQuery = "select billing_cycle_start_date, billing_cycle_end_date from service_billing_cycle where billing_cycle_id = ?";
			List<String> lCurrentBillingInputParam = new ArrayList<>();
			lCurrentBillingInputParam.add(lBillingCycleId);
			List<HashMap<String, Object>> lCurrentBillingData = accessObject.fetchValues(lCurrentBillingQuery,
					lCurrentBillingInputParam);
			if (StringUtils.isNotEmpty(lCurrentBillingData) && lCurrentBillingData.get(0) != null) {
				lBillingCycleEndDate = lCurrentBillingData.get(0).get(WorkflowConstants.BILLING_CYCLE_END_DATE) != null
						? lCurrentBillingData.get(0).get(WorkflowConstants.BILLING_CYCLE_END_DATE).toString()
						: null;
			}
			String lDaysRequired = ConfigReader.getProperty("serviceInvoiceGeneratedDueDays");
			Calendar cal = Calendar.getInstance();
			cal.setTime(StringUtils.getDateFromString(lBillingCycleEndDate));
			cal.add(Calendar.DATE, Integer.valueOf(lDaysRequired));
			IOrderService lIOrderService = new OrderServiceImpl();
			Order lOrder = lIOrderService.getOrder(lContractNumber);
			JSONObject payLoadData = new JSONObject();
			payLoadData.put(WorkflowConstants.ORDER_NUMBER,
					lOrder.getContract().getNumber() != null ? lOrder.getContract().getNumber() : "");
			payLoadData.put("log_varification_date", StringUtils.getValueOrHyphen(lAggregateStartDate) + "-"
					+ StringUtils.getValueOrHyphen(lAggregateEndDate));
			payLoadData.put("due_date", StringUtils.getValueOrHyphen(cal.getTime().toString()));
			sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.BUYER),
					WorkflowConstants.SERVICE_AFTER_VERIFICATION_AND_SUBMISSION_OF_SELLER_LOG_SHEET_EVENT_ID,
					"AfterVerificationAndSubmissionOfLogSheetOfSeller", lOrder.getContract().getNumber());
		} catch (Exception ex) {
			LOGGER.fatal(WorkflowConstants.FAILED_TO_SEND_NOTIFICATION_SELLER, ex);
		}
	}

	public static void afterApprovedAndSubmissionOfConsigneeLogSheetMail(String pAggregationCycleNumber,
			String pBillingCycleId, String pContractNumber) throws JSONException, SystemException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in afterApprovedAndSubmissionOfConsigneeLogSheetMail");
		try {
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			String lContractNumber = null;
			String lBillingCycleId = null;
			int lTotalNoOfRecords = -1;
			String lCountQuery = QueryHelper.getQueryByName("select_aggregate_cycle_count_by_billing_cycle_number");
			List<String> lInputParamas = new ArrayList<>();
			lInputParamas.add(pBillingCycleId);
			lInputParamas.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_CONSIGNEE_APPROVED);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lCountQuery, lInputParamas);
			if (StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null) {
				lTotalNoOfRecords = Integer.valueOf(lDataList.get(0).get(WorkflowConstants.TOTAL_NO_OF_RECORDS).toString());
			}
			JSONObject payLoadData = new JSONObject();
			if (lTotalNoOfRecords == 0) {
				payLoadData.put(WorkflowConstants.ORDER_NUMBER, pContractNumber);
				String lCurrentBillingQuery = "select billing_cycle_start_date, billing_cycle_end_date from service_billing_cycle where billing_cycle_id = ?";
				List<String> lCurrentBillingInputParam = new ArrayList<>();
				lCurrentBillingInputParam.add(lBillingCycleId);

				List<HashMap<String, Object>> lCurrentBillingData = lmDataAccessObject.fetchValues(lCurrentBillingQuery,
						lCurrentBillingInputParam);
				if (StringUtils.isNotEmpty(lCurrentBillingData) && lCurrentBillingData.get(0) != null) {
					payLoadData.put(WorkflowConstants.BILLING_START_DATE, lCurrentBillingData.get(0).get("billing_cycle_start_date"));
					payLoadData.put(WorkflowConstants.BILLING_END_DATE, lCurrentBillingData.get(0).get(WorkflowConstants.BILLING_CYCLE_END_DATE));
				}
				IOrderService lIOrderService = new OrderServiceImpl();
				Order lOrder = lIOrderService.getOrder(lContractNumber);
				sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.SELLER),
						WorkflowConstants.SERVICE_AFTER_APPROVED_AND_SUBMISSION_LOG_SHEET_EVENT_ID,
						"AfterApprovedAndSubmissionOfLogSheet", lOrder.getContract().getNumber());
				String updateServiceBillingStatus = QueryHelper
						.getQueryByName("update_billing_cycle_by_billing_cycle_number");
				List<String> queryParams = new ArrayList<>();
				queryParams.add(pBillingCycleId);
				lmDataAccessObject.executeUpdate(updateServiceBillingStatus, queryParams);
			}
		} catch (Exception ex) {
			LOGGER.fatal(WorkflowConstants.FAILED_TO_SEND_NOTIFICATION_SELLER, ex);
		}
	}

	public static void notificationForSubmitLogCycle(String pBillingCycleId, String pContractNumber,
			String pBillingStartDate, String pBillingEndDate) throws JSONException, SystemException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in notificationForSubmitLogCycle");
		try {
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			int lTotalNoOfRecords = -1;
			String lCountQuery = "SELECT COUNT(1) AS totalNoOfRecords FROM `service_aggregate_cycle` WHERE billing_cycle_id = ? AND wfStatus  NOT IN(?,?)";
			List<String> lInputParamas = new ArrayList<>();
			lInputParamas.add(pBillingCycleId);
			lInputParamas.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_CONSIGNEE_APPROVED);
			lInputParamas.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_SELLER_REVIEWED);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lCountQuery, lInputParamas);
			if (StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null) {
				lTotalNoOfRecords = Integer.valueOf(lDataList.get(0).get(WorkflowConstants.TOTAL_NO_OF_RECORDS).toString());
			}
			JSONObject payLoadData = new JSONObject();
			if (lTotalNoOfRecords == 0) {
				payLoadData.put(WorkflowConstants.ORDER_NUMBER, pContractNumber);
				payLoadData.put(WorkflowConstants.BILLING_START_DATE, pBillingStartDate);
				payLoadData.put(WorkflowConstants.BILLING_END_DATE, pBillingEndDate);
				IOrderService lIOrderService = new OrderServiceImpl();
				Order lOrder = lIOrderService.getOrder(pContractNumber);
				sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.SELLER),
						WorkflowConstants.SERVICE_AFTER_APPROVED_AND_SUBMISSION_LOG_SHEET_EVENT_ID,
						"AfterApprovedAndSubmissionOfLogSheet", lOrder.getContract().getNumber());
				String updateServiceBillingStatus = QueryHelper
						.getQueryByName("update_billing_cycle_by_billing_cycle_number");
				List<String> queryParams = new ArrayList<>();
				queryParams.add(pBillingCycleId);
				lmDataAccessObject.executeUpdate(updateServiceBillingStatus, queryParams);
			}

		} catch (Exception ex) {
			LOGGER.fatal(WorkflowConstants.FAILED_TO_SEND_NOTIFICATION_SELLER, ex);
		}
	}

	public static void notificationForNotSubmitedLogCycle(String pBillingCycleId, String pContractNumber,
			String pBillingStartDate, String pBillingEndDate) throws JSONException, SystemException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in notificationForNotSubmitedLogCycle");
		try {
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			int lTotalNoOfRecords = -1;
			String lCountQuery = QueryHelper
					.getQueryByName("select_aggregate_cycle_count_by_billing_cycle_number_and_status");
			List<String> lInputParamas = new ArrayList<>();
			lInputParamas.add(pBillingCycleId);
			lInputParamas.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_WAITING_FOR_CONSIGNEE_REVIEW);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lCountQuery, lInputParamas);
			if (StringUtils.isNotEmpty(lDataList) && lDataList.get(0) != null) {
				lTotalNoOfRecords = Integer.valueOf(lDataList.get(0).get(WorkflowConstants.TOTAL_NO_OF_RECORDS).toString());
			}
			JSONObject payLoadData = new JSONObject();
			if (lTotalNoOfRecords > 0) {
				payLoadData.put(WorkflowConstants.ORDER_NUMBER, pContractNumber);
				payLoadData.put(WorkflowConstants.BILLING_START_DATE, pBillingStartDate);
				payLoadData.put(WorkflowConstants.BILLING_END_DATE, pBillingEndDate);
				IOrderService lIOrderService = new OrderServiceImpl();
				Order lOrder = lIOrderService.getOrder(pContractNumber);
				sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.BUYER),
						WorkflowConstants.SERVICE_AFTER_NOT_SUBMISSION_LOG_SHEET_EVENT_ID,
						"AfterNotSubmissionOfLogSheet", lOrder.getContract().getNumber());
			}
			List<String> lInputParamasForSeller = new ArrayList<>();
			lInputParamasForSeller.add(pBillingCycleId);
			lInputParamasForSeller.add(WorkflowConstants.AGGRIGATE_CYCLE_STATUS_CONSIGNEE_REVIEWED);
			List<HashMap<String, Object>> lSellerDataList = lmDataAccessObject.fetchValues(lCountQuery,
					lInputParamasForSeller);
			if (StringUtils.isNotEmpty(lSellerDataList) && lSellerDataList.get(0) != null) {
				lTotalNoOfRecords = Integer.valueOf(lSellerDataList.get(0).get(WorkflowConstants.TOTAL_NO_OF_RECORDS).toString());
			}
			JSONObject lSellerpayLoadData = new JSONObject();
			if (lTotalNoOfRecords > 0) {
				lSellerpayLoadData.put(WorkflowConstants.ORDER_NUMBER, pContractNumber);
				lSellerpayLoadData.put(WorkflowConstants.BILLING_START_DATE, pBillingStartDate);
				lSellerpayLoadData.put(WorkflowConstants.BILLING_END_DATE, pBillingEndDate);
				IOrderService lIOrderService = new OrderServiceImpl();
				Order lOrder = lIOrderService.getOrder(pContractNumber);
				sendMail(lSellerpayLoadData, getRecipientArray(lOrder, WorkflowConstants.SELLER),
						WorkflowConstants.SERVICE_AFTER_NOT_SUBMISSION_LOG_SHEET_EVENT_ID,
						"AfterNotSubmissionOfLogSheet", lOrder.getContract().getNumber());
			}
		} catch (Exception ex) {
			LOGGER.fatal(WorkflowConstants.FAILED_TO_SEND_NOTIFICATION_SELLER, ex);
		}
	}
	public static void sendCabOrderPlacedMail(Order pOrder) {
		try {
			LoggerUtility.printDebugLog(LOGGER, "Entering in module for sending notification to seller for sendCabOrderPlacedMail ");

			JSONObject payLoadData = new JSONObject();
			if(pOrder.getContract() != null) {
			payLoadData.put(WorkflowConstants.ORDER_NUMBER, pOrder.getContract().getNumber());
			payLoadData.put("contract_start_date", StringUtils.getDateAsString(pOrder.getContract().getStart_date(),WorkflowConstants.DATE_FORMAT_1));
			payLoadData.put("contract_end_date", StringUtils.getDateAsString(pOrder.getContract().getEnd_date(),WorkflowConstants.DATE_FORMAT_1));
			}
			payLoadData.put(WorkflowConstants.ORDER_CREATE_DATE, StringUtils.getDateAsString(pOrder.getCreateOn(),WorkflowConstants.DATE_FORMAT_1));
			if(pOrder.getTotal() != null) {
			payLoadData.put("total_price", pOrder.getTotal().getValue());
			}
			StringBuilder buyerLocation = new StringBuilder();
			if (pOrder.getBuyer() != null) {
				if (pOrder.getBuyer().getCity() != null) {
					buyerLocation.append(pOrder.getBuyer().getCity());
					buyerLocation.append(", ");
				}
				if (pOrder.getBuyer().getState() != null) {
					buyerLocation.append(pOrder.getBuyer().getState());
				}
				payLoadData.put(WorkflowConstants.BUYER_ORG, pOrder.getBuyer().getOrganizationName());
				payLoadData.put("buyer_phone_number", pOrder.getBuyer().getMobile());
				payLoadData.put("buyer_email_id", pOrder.getBuyer().getEmail());
				payLoadData.put(WorkflowConstants.BUYER_OFFICE, StringUtils.getValueOrHyphen(buyerLocation.toString()));
				// GEMFMT-1708 start
				payLoadData.put("buyer_gst_number",
						pOrder.getBuyer().getGstin() != null ? pOrder.getBuyer().getGstin() : WorkflowConstants.EMPTY_STRING);
				payLoadData.put("buyer_org_name",
						pOrder.getBuyer().getOrganizationName() != null ? pOrder.getBuyer().getOrganizationName() : WorkflowConstants.EMPTY_STRING);
				payLoadData.put("buyer_address",
						pOrder.getBuyer().getAddress() != null ? pOrder.getBuyer().getAddress() : WorkflowConstants.EMPTY_STRING);
			}
			//GEMFMT-1708 end
			sendMail(payLoadData, getRecipientArray(pOrder, WorkflowConstants.SELLER), MailEventConstants.CAB_ORDER_PLACED_EMAIL_EVENT_ID, "caborderplacednotification", pOrder.getContract().getNumber());
		} catch (Exception e) {
			LOGGER.fatal("Exception in sendCabOrderPlacedMail: ", e);
		}
	}
	//GEMFMT-1720 starts
	public static void notifySellerForAmendmentAcceptedByBuyer(String pContractNumber, String pAmendmentType,
			String pAmendmentNumber) throws JSONException, SystemException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in notifySellerForAmendmentAcceptedByBuyer" + pContractNumber);
		try {
			IOrderService lIOrderService = new OrderServiceImpl();
			Order lOrder = lIOrderService.getOrder(pContractNumber);
			JSONObject payLoadData = new JSONObject();
			payLoadData.put("Contract_No", pContractNumber);
			payLoadData.put("amendment_number", pAmendmentNumber);
			
			if (pAmendmentType.equalsIgnoreCase(WorkflowConstants.DP_REFIXATION))
				sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.SELLER),
						MailEventConstants.BUYER_ACCEPTS_AMENDMENT_DP_REFIXATION_EMAIL_EVENT_ID, "BuyerAcceptAmendmentDPRefixation",
						pContractNumber);
			else if (pAmendmentType.equalsIgnoreCase(WorkflowConstants.DP_PERFORMANCE_CUM_EXTENSION))
				sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.SELLER),
						MailEventConstants.BUYER_ACCEPTS_AMENDMENT_DP_PERFORMANCE_CUM_EXTENSION_EMAIL_EVENT_ID, "BuyerAcceptAmendmentDPPerformanceCumExtension",
						pContractNumber);
		}
		catch (Exception ex) {
			LOGGER.fatal("Exception in notifySellerForAmendmentAcceptedByBuyer: ", ex);
		}
	}
	
	public static void notifySellerForAmendmentRejectedByBuyer(String pContractNumber, String pAmendmentType) throws JSONException, SystemException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in notifySellerForAmendmentRejectedByBuyer" + pContractNumber);
		try {
			IOrderService lIOrderService = new OrderServiceImpl();
			Order lOrder = lIOrderService.getOrder(pContractNumber);
			JSONObject payLoadData = new JSONObject();
			payLoadData.put("Contract_No", pContractNumber);
			
			if (pAmendmentType.equalsIgnoreCase(WorkflowConstants.DP_REFIXATION))
				sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.SELLER),
						MailEventConstants.BUYER_REJECTS_AMENDMENT_DP_REFIXATION_EMAIL_EVENT_ID, "BuyerRejectAmendmentDPRefixation",
						pContractNumber);
			else if (pAmendmentType.equalsIgnoreCase(WorkflowConstants.DP_PERFORMANCE_CUM_EXTENSION))
				sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.SELLER),
						MailEventConstants.BUYER_REJECTS_AMENDMENT_DP_PERFORMANCE_CUM_EXTENSION_EMAIL_EVENT_ID, "BuyerRejectAmendmentDPPerformanceCumExtension",
						pContractNumber);
		}
		catch (Exception ex) {
			LOGGER.fatal("Exception in notifySellerForAmendmentRejectedByBuyer: ", ex);
		}
	}
	//GEMFMT-1720 ends
	
	//GEMFMT-1788 start
	//for AMC intimation event
		public static void sendAmcIntimationMail (Order lOrder) {
			try {
				if (LOGGER.isDebugEnabled()) {
					LOGGER.debug("Entering in module for sending notification to seller for sendAmcIntimationMail-  "+ lOrder.getContract().getNumber());
				}
				JSONObject payLoadData = new JSONObject();
				String lFinancialYear = DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn());
				payLoadData.put(WorkflowConstants.AMCFY, lFinancialYear);
				
				sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.SELLER), MailEventConstants.AMC_PAYMENT_INTIMATION_EMAIL_EVENT_ID, "amcpaymentintimationnotification", lOrder.getContract().getNumber());
			}
			catch (Exception e) {
				LOGGER.fatal("Can't send notification as seller dont have any email id or a invalid emailID ", e);
			}
		}
		
		//GEMFMT-1788 end
		
		//GEMFMT-2012 START
		public static void generateEInvoiceNotification(JSONObject pInputParams) {
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("Entering in generateEInvoiceNotification + ", pInputParams);
			}
			try {
				String lEventId = "";
				JSONObject lPaymentDetailJson = new JSONObject();
				JSONArray lRecipientArray = getRecipientArray(
						new OrderServiceImpl().getOrder(pInputParams.getString(WorkflowConstants.ORDER_NUMBER)),
						WorkflowConstants.SELLER);
				if(pInputParams.optString("isAmcApplicable").equalsIgnoreCase("Y")) {
					lPaymentDetailJson.put("irn", pInputParams.getString("irn"));
					lPaymentDetailJson.put(WorkflowConstants.AMCFY, pInputParams.getString(WorkflowConstants.AMCFY));
					String pNotificationAction=WorkflowConstants.IRN_GENERATED_FOR_AMC_CHARGES_NOTIFICATION_ACTION;
					lEventId = MailEventConstants.IRN_GENERATED_FOR_AMC_EVENT_ID;
					sendMail(lPaymentDetailJson, lRecipientArray, lEventId, pNotificationAction,
							pInputParams.getString(WorkflowConstants.ORDER_NUMBER));
				}
				else if(pInputParams.optString("isTcApplicable").equalsIgnoreCase("Y")) {
					lPaymentDetailJson.put("irn", pInputParams.getString("irn"));
					lPaymentDetailJson.put(WorkflowConstants.ORDER_NUMBER, pInputParams.getString(WorkflowConstants.ORDER_NUMBER));
					String pNotificationAction=WorkflowConstants.IRN_GENERATED_FOR_TRANSACTION_CHARGES_NOTIFICATION_ACTION;
					lEventId = MailEventConstants.IRN_GENERATED_FOR_TRANSACTION_CHARGES_EVENT_ID;
					sendMail(lPaymentDetailJson, lRecipientArray, lEventId, pNotificationAction,
							pInputParams.getString(WorkflowConstants.ORDER_NUMBER));
				} 
				
			} catch (Exception exception) {
				LOGGER.debug("Exception in generateEInvoiceNotification : ", exception);
			}
		}
		
		//GEMFMT-2012 END
		
		//GEMFMT-1985 Starts
		public static void notifySellerForInvoiceVerification(String pContractNumber, String pInvoiceNumber, String pResponse) throws JSONException, SystemException {
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("Entering in notifySellerForInvoiceVerification" + pContractNumber);
			try {
				IOrderService lIOrderService = new OrderServiceImpl();
				Order lOrder = lIOrderService.getOrder(pContractNumber);
				JSONObject payLoadData = new JSONObject();
				payLoadData.put("invoice_number", pInvoiceNumber);
				payLoadData.put(WorkflowConstants.ORDER_NUMBER, pContractNumber);
				
				if (pResponse.equalsIgnoreCase(WorkflowConstants.SUCCESS))
					sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.SELLER),
							MailEventConstants.ESIGN_INVOICE_VERIFICATION_SUCCESS_EMAIL_EVENT_ID, WorkflowConstants.ESIGN_INVOICE_VERIFICATION_SUCCESS,
							pContractNumber);
				else if (pResponse.equalsIgnoreCase(WorkflowConstants.FAILURE))
					sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.SELLER),
							MailEventConstants.ESIGN_INVOICE_VERIFICATION_FALIURE_EMAIL_EVENT_ID, WorkflowConstants.ESIGN_INVOICE_VERIFICATION_FAILURE,
							pContractNumber);
			}
			catch (Exception ex) {
				LOGGER.fatal("Exception in notifySellerForInvoiceVerification: ", ex);
			}
		}
		//GEMFMT-1985 ends
		//GEMFMT-1708 start
		public static void notifySellerForUberAMCLimit (Order lOrder) {
			try {
				LoggerUtility.printDebugLog(LOGGER, "Entering in module for sending notification to seller for notifySellerForUberAMCLimit %s" , lOrder.getContract().getNumber());
				JSONObject payLoadData = new JSONObject();
				String lFinancialYear = DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn());
				if(lFinancialYear != null) {
				payLoadData.put(WorkflowConstants.AMCFY, lFinancialYear);
				
				sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.SELLER), MailEventConstants.UBER_AMC_LIMIT_REACHED_EVENT_ID, "UberAMCLimit", lOrder.getContract().getNumber());
			}
			}
			catch (Exception e) {
				LOGGER.fatal("Exception in notifySellerForUberAMCLimit: ", e);
			}
		}
		// GEMFMT-1708 end
		
		//GEMFMT-2285
		public static void reminderEmailAfter24HrsFromCancellationRequestInitiated(String pContractNumber) {
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("Entering in reminderSellerForCancellationRequestedByBuyerForNotEpbgAndTransaction : ");
			try {
				IOrderService iOrderService = new OrderServiceImpl();
				Order lDbOrder = iOrderService.getOrder(pContractNumber);
				JSONObject lPayload = new JSONObject();
				Date newDate = new Date(lDbOrder.getBuyerCancellationrequestDate().getTime() + TimeUnit.HOURS.toMillis(120));
					SimpleDateFormat finalDate = new SimpleDateFormat("dd-MMM-yyyy");
					lPayload.put("Date", finalDate.format(newDate.getTime()));
				    lPayload.put(WorkflowConstants.DB_CONTRACT_NUMBER, StringUtils.getValueOrHyphen(pContractNumber));
				
				sendMail(lPayload, getRecipientArray(lDbOrder, WorkflowConstants.SELLER),
						WorkflowConstants.SELLER_REMINDER_FOR_CANCELLATION_REQUEST_BY_BUYER_AFTER_24_HR_EVENT_ID, "ReminderForPostContractCancellation",
						pContractNumber);

			} catch (Exception e) {
				LOGGER.fatal("Exception in reminderSellerForCancellationRequestedByBuyerForNotEpbgAndTransaction : ", e);
			}
		}
		
		public static void buyerCancellationRequestMailToSellerForService(Order pOrder)
		{
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("Entering in module for sending notification to seller for buyerCancellationRequestMailToSellerForService + ");
			}
			JSONObject payloadData = new JSONObject();
			try
			{
				payloadData.put(WorkflowConstants.DB_CONTRACT_NUMBER, pOrder.getContract().getNumber());
				payloadData.put(WorkflowConstants.REASON, pOrder.getRejectionReason());
				
				sendMail(payloadData, getRecipientArray(pOrder, WorkflowConstants.SELLER),
						WorkflowConstants.ORDER_CANCELLATION_REQUEST_BY_BUYER_EMAIL_FOR_SERVICE_EVENT_ID, WorkflowConstants.BUYER_CANCELLATION_REQUEST, pOrder.getContract().getNumber());
			}
			catch(JSONException jsonException)
			{
				
			}
		}
		public static void cancellationRequestAcceptedBySellerMailToSellerForService(Order pOrder) {
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("Entering in cancellationRequestAcceptedBySellerMailToSeller");
			}

			try {
				JSONObject payloadData = new JSONObject();
				payloadData.put(WorkflowConstants.DB_CONTRACT_NUMBER, pOrder.getContract().getNumber());
				payloadData.put(WorkflowConstants.ORDER_CREATE_DATE, pOrder.getCreateOn());
				payloadData.put(WorkflowConstants.CANCELLATION_DATE, pOrder.getRejectionDate());

				sendMail(payloadData, getRecipientArray(pOrder, WorkflowConstants.SELLER),
						WorkflowConstants.ORDER_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER_EMAIL_TO_SELLER_FOR_SERVICE_EVENT_ID,
						WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER,
						pOrder.getContract().getNumber());
			} catch (Exception e) {
				LOGGER.fatal("Exception in cancellationRequestAcceptedBySellerMailToSeller : ", e);
			}

			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("Leaving cancellationRequestAcceptedBySellerMailToSeller");
			}
		}
		public static void cancellationRequestRejectedBySellerMailToSellerForService(Order pOrder) {
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("Entering in cancellationRequestAcceptedBySellerMailToBuyer");
			}

			try {
				JSONObject payloadData = new JSONObject();
				JSONObject lAdditionalDetails = null;
				payloadData.put(WorkflowConstants.DB_CONTRACT_NUMBER, pOrder.getContract().getNumber());
				if (StringUtils.isEmpty(pOrder.getAdditionalDetails())) {
					payloadData.put(WorkflowConstants.SERVICE_PROVIDER_REMARKS, "");
				} else {
					lAdditionalDetails = new JSONObject(pOrder.getAdditionalDetails());
					if(lAdditionalDetails.has("seller_remark")){
						payloadData.put(WorkflowConstants.SERVICE_PROVIDER_REMARKS, lAdditionalDetails.get("seller_remark"));
					}else
						payloadData.put(WorkflowConstants.SERVICE_PROVIDER_REMARKS, "");
				}
				sendMail(payloadData, getRecipientArray(pOrder, WorkflowConstants.BUYER),
						WorkflowConstants.ORDER_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER_EMAIL_TO_BUYER_FOR_SERVICE_EVENT_ID,
						WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER,
						pOrder.getContract().getNumber());
			} catch (Exception e) {
				LOGGER.fatal("Exception in cancellationRequestAcceptedBySellerMailToBuyer : ", e);
			}

			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("Leaving cancellationRequestAcceptedBySellerMailToBuyer");
			}
		}

		public static void autoAcceptOfBuyerCancellationRequest(Order lDbOrder) {
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("Entering in autoAcceptOfBuyerCancellationRequest");
			}

			try {
				JSONObject payloadData = new JSONObject();
				payloadData.put("contract_number", lDbOrder.getContract().getNumber());
				sendMail(payloadData, getRecipientArray(lDbOrder, WorkflowConstants.SELLER),
						WorkflowConstants.ORDER_CANCELLATION_REQUEST_AUTO_ACCEPTED_BY_SELLER_EMAIL_FOR_SERVICE_EVENT_ID,
						WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER,
						lDbOrder.getContract().getNumber());
			} catch (Exception e) {
				LOGGER.fatal("Exception in autoAcceptOfBuyerCancellationRequest : ", e);
			}

			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("Leaving autoAcceptOfBuyerCancellationRequest");
			}
			
		}
		public static void sendOrderLevelSettelmentEmail(Order pOrder, String pPaymentDate, String pPaidAmount) {
			try {
				if (LOGGER.isDebugEnabled()) {
					LOGGER.debug("Entering in module for sending notification to seller for order cancelled + ");
				}

				JSONObject payLoadData = new JSONObject();
				payLoadData.put(WorkflowConstants.ORDER_NUMBER, pOrder.getContract().getNumber());
				payLoadData.put(LiteralConstants.PAYMENT_DATE, StringUtils.getDateAsString(StringUtils.getDateFromString(pPaymentDate), "dd-MM-yyyy"));
				payLoadData.put(LiteralConstants.ORDER_PAID_AMOUNT, pPaidAmount);
				sendMail(payLoadData, getRecipientArray(pOrder, WorkflowConstants.SELLER), MailEventConstants.ORDER_LEVEL_SETTELMENT_EVENT_ID, "orderlevelsettelment", pOrder.getContract().getNumber());
			} catch (Exception e) {
				LOGGER.fatal("Can't send notification as seller dont have any email id or a invalid emailID ", e);
			}
		}
		
		public static void sendInvoiceLevelSettelmentEmail(Order pOrder,String pPaymentDate, String pPaidAmount,String pInvoiceNumber) {
			try {
				if (LOGGER.isDebugEnabled()) {
					LOGGER.debug("Entering in module for sending notification to sendInvoiceLevelSettelmentEmail + ");
				}

				JSONObject payLoadData = new JSONObject();
				payLoadData.put(WorkflowConstants.ORDER_NUMBER, pOrder.getContract().getNumber());
				payLoadData.put(LiteralConstants.PAYMENT_DATE,  StringUtils.getDateAsString(StringUtils.getDateFromString(pPaymentDate), "dd-MM-yyyy"));
				payLoadData.put(LiteralConstants.INVOICE_PAID_AMOUNT, pPaidAmount);
				payLoadData.put(LiteralConstants.INVOICE_NUMBER,pInvoiceNumber);

				sendMail(payLoadData, getRecipientArray(pOrder, WorkflowConstants.SELLER), MailEventConstants.INVOICE_LEVEL_SETTELMENT_EVENT_ID, "invoicelevelsettlement,", pOrder.getContract().getNumber());
			} catch (Exception e) {
				LOGGER.fatal("Can't send notification as seller dont have any email id or a invalid emailID ", e);
			}
		}
		
		//GEMFMT-2746
		public static void sendMailForAutoEinvoiceGenerated (String pOrderId, String pGstin) {
			try {
				LoggerUtility.printDebugLog(LOGGER, "Entering in module for sending notification to sendMailForAutoEinvoiceGenerated %s" , pOrderId);
				JSONObject payLoadData = new JSONObject();
				OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
				Order lOrder = orderServiceImpl.getOrder(pOrderId);
				payLoadData.put(LiteralConstants.ORDER_ID, pOrderId);
				payLoadData.put(LiteralConstants.DEFAULT_GSTIN, pGstin);
				sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.SELLER), MailEventConstants.AUTO_EINVOICE_GENERATED_EVENT_ID, "autoEinvoiceGenerated", pOrderId);
			} catch (Exception e) {
				LOGGER.fatal("Exception in sendMailForAutoEinvoiceGenerated: ", e);
			}
		}
		
		public static void reminderMailForAutoEinvoiceGenerated (String pOrderId) {
			try {
				LoggerUtility.printDebugLog(LOGGER, "Entering in module for sending notification to reminderMailForAutoEinvoiceGenerated %s" , pOrderId);
				JSONObject payLoadData = new JSONObject();
				OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
				Order lOrder = orderServiceImpl.getOrder(pOrderId);
				payLoadData.put(LiteralConstants.ORDER_ID, pOrderId);
				sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.SELLER), MailEventConstants.REMINDER_AUTO_EINVOICE_GENERATED_EVENT_ID, "ReminderAutoEinvoiceGenerated", pOrderId);
			} catch (Exception e) {
				LOGGER.fatal("Exception in reminderMailForAutoEinvoiceGenerated: ", e);
			}
		}
		
		public static void reminderMailForAMCTCPayment (String pOrderId) {
			try {
				LoggerUtility.printDebugLog(LOGGER, "Entering in module for sending notification to reminderMailForAMCTCPayment %s" , pOrderId);
				JSONObject payLoadData = new JSONObject();
				OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
				Order lOrder = orderServiceImpl.getOrder(pOrderId);
				payLoadData.put(LiteralConstants.ORDER_ID, pOrderId);
				sendMail(payLoadData, getRecipientArray(lOrder, WorkflowConstants.SELLER), MailEventConstants.REMINDER_FOR_PAYMENT_EVENT_ID, "ReminderForPayment", pOrderId);
			} catch (Exception e) {
				LOGGER.fatal("Exception in reminderMailForAMCTCPayment: ", e);
			}
		}
}