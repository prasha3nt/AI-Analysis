/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.service;

import org.apache.commons.io.IOUtils;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.ResponseBuilder;

import org.apache.commons.collections.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.ErrorMessageConstants;
import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.constants.StageCaptionConstants;
import com.idal.gem.constants.StatusCaptionConstants;
import com.idal.gem.constants.WfStageConstants;
import com.idal.gem.constants.WfStatusConstants;
import com.idal.gem.entities.Buyer;
import com.idal.gem.entities.Consignee;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.Seller;
import com.idal.gem.entities.SellerTdsDetails;
import com.idal.gem.entities.Shipment;
import com.idal.gem.entities.ShipmentItem;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IOrderServiceHelper;
import com.idal.gem.interfaces.IRevenueService;
import com.idal.gem.interfaces.IShipmentService;
import com.idal.gem.interfaces.IUtlityWS;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.servlets.GenerateEinvoiceHelper;
import com.idal.gem.servlets.VerifyOrderPaymentTransactionStatus;
import com.idal.gem.tools.AESUtility;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.EncryptionUtility;
import com.idal.gem.tools.FileUtility;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.QRCodeUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.TransactionManager;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class OrderServiceHelperImpl implements IOrderServiceHelper {
	private static final Logger LOGGER = LogManager.getLogger(OrderServiceHelperImpl.class.getName());

	@SuppressWarnings("rawtypes")
	@Override
	public void insertOrderAcceptancePush(List<String> pOrderList) throws SystemException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in insertOrderAcceptancePush : size : " + pOrderList.size());
		try {
			List<List> lQueryParamsBatchList = new ArrayList<List>();
			for (String lContractNumber : pOrderList) {
				JSONObject lRequestJson = new JSONObject();
				JSONObject lPayloadJson = new JSONObject();
				lPayloadJson.put("contract_number", lContractNumber);
				lPayloadJson.put("acceptance_date", StringUtils.getDateAsString(new Date()));
				lRequestJson.put("payload", lPayloadJson);
				lRequestJson.put("auth_token", ConfigReader.getProperty("INFI_AUTH_TOKEN"));
				List<String> lQueryParams = new ArrayList<>();
				lQueryParams.add(lContractNumber);
				lQueryParams.add(ConfigReader.getProperty("infiOrderAcceptedURL"));
				lQueryParams.add(lRequestJson.toString());
				lQueryParams.add("");
				lQueryParams.add("NEW");
				lQueryParams.add("orderAccept");
				lQueryParamsBatchList.add(lQueryParams);
			}
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			int[] lNumberOfItemsInserted = lmDataAccessObject
					.batchExecution(QueryHelper.getQueryByName("insert_ordernotification"), lQueryParamsBatchList);
			for (int lInsertedItemIndex : lNumberOfItemsInserted) {
				if (lInsertedItemIndex == 0)
					throw new SystemException("1234", new Throwable());
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in insertOrderAcceptancePush : ", e);
			throw new SystemException("1234", new Throwable());
		}
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving insertOrderAcceptancePush : ");
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	@Override
	public JSONObject raiseAmendmentRequest(String pAmendmentDetails) throws SystemException, JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in raiseAmendmentRequest : pAmendmentDetails : " + pAmendmentDetails);
		}
		JSONObject lResponse = new JSONObject();
		TransactionManager lTransactionManager = new TransactionManager();
		lTransactionManager.begin();
		try {
			JSONObject pAmendmentDetailsJSON = new JSONObject(pAmendmentDetails);
			Map<String, String> lResultMap = this.amendmentJsonValidator(pAmendmentDetailsJSON);

			if (lResultMap.get("isValid").equalsIgnoreCase("false")) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lResultMap.get("message"));
				return lResponse;
			} else {
				IOrderService lIOrderService = new OrderServiceImpl();
				Order lOrder = lIOrderService.getOrder(pAmendmentDetailsJSON.getString("contract_number"));
				boolean allowSlotInvoicing = false;
				if (pAmendmentDetailsJSON.has("allow_slot_invoicing"))
					allowSlotInvoicing = pAmendmentDetailsJSON.getBoolean("allow_slot_invoicing");
				if (lOrder != null) {
					LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
					JSONObject lAmendmentJSON = pAmendmentDetailsJSON.getJSONObject("amendment");
					JSONObject lBuyerJSON = pAmendmentDetailsJSON.getJSONObject("buyer");
					int lRecordId = 0;
					if (lAmendmentJSON.has("fmt_refrence_id") && lAmendmentJSON.getString("fmt_refrence_id") != null) {
						lRecordId = this.updateOrderAmendmentDetail(pAmendmentDetailsJSON.getString("contract_number"),
								lAmendmentJSON.getString("id"), lAmendmentJSON.getString("fmt_refrence_id"),
								lAmendmentJSON.getString("number"), lAmendmentJSON.getString("letter_url"),
								pAmendmentDetailsJSON.toString(), lmDataAccessObject);
					} else {
						lRecordId = this.insertOrderAmendmentDetail(pAmendmentDetailsJSON.getString("contract_number"),
								lAmendmentJSON.getString("id"), lAmendmentJSON.getString("number"),
								lAmendmentJSON.getString("type"), lAmendmentJSON.getString("letter_url"),
								lBuyerJSON.getString("arx_user_id"), null, null, null, pAmendmentDetailsJSON.toString(),
								lmDataAccessObject);
					}
					if (lRecordId == 0) {
						throw new Exception("Error while inserting/updating order amendment details");
					}
					JSONObject lConsigneesJSON = new JSONObject();
					JSONArray lConsigneesOrderItemsArray = new JSONArray();
					JSONArray lConsigneesJSONArray = lAmendmentJSON.getJSONArray("consignees");
					List<List> lShipmentItemUpdateParamsList = new ArrayList<List>();
					List lShipmentItemUpdateParams = null;
					List<Consignee> lConsignees = lOrder.getConsignees();
					for (int i = 0; i < lConsigneesJSONArray.length(); i++) {
						lConsigneesJSON = lConsigneesJSONArray.getJSONObject(i);
						lConsigneesOrderItemsArray = lConsigneesJSON.getJSONArray("order_items");
						for (Consignee lConsignee : lConsignees) {
							if (lConsignee.getPost_id().equalsIgnoreCase(lConsigneesJSON.getString("post_id"))) {
								Shipment lShipment = lConsignee.getParentShipment();
								Date lMaxDeliveryDate = null;
								if (allowSlotInvoicing) {
									JSONArray lDeliverySlotsArray = new JSONArray();
									JSONObject lDeliveryObject = new JSONObject();
									List<List> lDeliverySlotsUpdateParamsList = new ArrayList<List>();
									List lDeliverySlotsUpdateParams = null;
									Date lMaxDeliverySlotDate = null;
									for (int lOrderItemCount = 0; lOrderItemCount < lConsigneesOrderItemsArray
											.length(); lOrderItemCount++) {
										if (lConsigneesOrderItemsArray.getJSONObject(lOrderItemCount)
												.has("delivery_slots")) {
											lDeliverySlotsArray = lConsigneesOrderItemsArray
													.getJSONObject(lOrderItemCount).getJSONArray("delivery_slots");
											for (int lDeliveryCount = 0; lDeliveryCount < lDeliverySlotsArray
													.length(); lDeliveryCount++) {
												lDeliveryObject = lDeliverySlotsArray.getJSONObject(lDeliveryCount);
												lMaxDeliverySlotDate = StringUtils.getDateFromString(
														lDeliveryObject.getString("max_delivery_date"));
												lDeliverySlotsUpdateParams = new ArrayList<List>();
												lDeliverySlotsUpdateParams.add(StringUtils.getDateFromString(
														lDeliveryObject.getString("min_delivery_date")));
												lDeliverySlotsUpdateParams.add(lMaxDeliverySlotDate);
												lDeliverySlotsUpdateParams.add(lDeliveryObject.getString("slot_id"));
												lDeliverySlotsUpdateParams.add(lConsigneesJSON.getString("post_id"));
												lDeliverySlotsUpdateParams.add(lOrder.getContract().getNumber());
												lDeliverySlotsUpdateParamsList.add(lDeliverySlotsUpdateParams);
												if (lMaxDeliveryDate == null) {
													lMaxDeliveryDate = lMaxDeliverySlotDate;
												} else if (lMaxDeliverySlotDate.compareTo(lMaxDeliveryDate) > 0) {
													lMaxDeliveryDate = lMaxDeliverySlotDate;
												}
												lMaxDeliverySlotDate = null;
											}
										}
									}

									if (!lDeliverySlotsUpdateParamsList.isEmpty()) {
										String lUpdateDeliverySlots = QueryHelper
												.getQueryByName("update_delivery_slots");
										int[] lUpdateRecordCount = lmDataAccessObject
												.batchExecution(lUpdateDeliverySlots, lDeliverySlotsUpdateParamsList);
										for (int count : lUpdateRecordCount) {
											if (count == 0) {
												throw new Exception("Exception while updating delivery slots");
											}
										}
									}
								}

								if (lShipment.getParentShipmentNumber().equalsIgnoreCase("-1")) {
									List<ShipmentItem> lShipmentItems = lShipment.getShipment_items();
									for (int j = 0; j < lConsigneesOrderItemsArray.length(); j++) {
										JSONObject lShipmentItemObject = lConsigneesOrderItemsArray.getJSONObject(j);
										for (ShipmentItem lShipmentItem : lShipmentItems) {
											if (lShipmentItem.getOrder_item_id()
													.equalsIgnoreCase(lShipmentItemObject.getString("id"))) {
												lShipmentItemUpdateParams = new ArrayList<>();
												if (lShipmentItemObject.has("delivery_date")
														&& !lShipmentItemObject.isNull("delivery_date")
														&& lShipmentItemObject.optString("delivery_date") != null) {
													String lExpectedDeliveryDate = lShipmentItemObject
															.getString("delivery_date");
													lShipmentItemUpdateParams
															.add(StringUtils.getDateFromString(lExpectedDeliveryDate));
												} else if (allowSlotInvoicing && lMaxDeliveryDate != null) {
													if (lShipmentItem.getExpected_delivery_date() != null
															&& lShipmentItem.getExpected_delivery_date()
																	.compareTo(lMaxDeliveryDate) < 0) {
														lShipmentItemUpdateParams.add(lMaxDeliveryDate);
													} else {
														continue;
													}
												} else {
													throw new Exception("Invalid Order Item Object");
												}
												lShipmentItemUpdateParams.add(lShipmentItem.getItemId());
												lShipmentItemUpdateParamsList.add(lShipmentItemUpdateParams);
											}
										}
									}
								}
							}
						}
					}

					if (!lShipmentItemUpdateParamsList.isEmpty()) {
						String lUpdateShipmentItemQuery = QueryHelper
								.getQueryByName("update_shipment_item_with_delivery_date");
						int[] lUpdateRecordCount = lmDataAccessObject.batchExecution(lUpdateShipmentItemQuery,
								lShipmentItemUpdateParamsList);
						for (int count : lUpdateRecordCount) {
							if (count == 0) {
								throw new Exception("Exception while updating shipment item");
							}
						}
					} else if (!allowSlotInvoicing) {
						throw new Exception("No record found to update shipment item");
					}

					lTransactionManager.commit();
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order amendment updated successfully");
					MailNotificationUtility.notifySellerForAmendment(pAmendmentDetailsJSON.getString("contract_number"),
							lAmendmentJSON.getString("type"), lAmendmentJSON.getString("letter_url"),
							lAmendmentJSON.getString("number"));
					// GEMFMT-1720 starts
					if (lAmendmentJSON.has("fmt_refrence_id") && lAmendmentJSON.getString("fmt_refrence_id") != null) {
						MailNotificationUtility.notifySellerForAmendmentAcceptedByBuyer(
								pAmendmentDetailsJSON.getString("contract_number"), lAmendmentJSON.getString("type"),
								lAmendmentJSON.getString("number"));
					}
					// GEMFMT-1720 ends
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid Contract Number");
				}
			}
		} catch (Exception e) {
			lTransactionManager.rollback();
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("Exception in raiseAmendmentRequest :: ", e);
		}

		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving raiseAmendmentRequest : lResponse : " + lResponse);
		}
		return lResponse;
	}

	public List<String> getNoOfContractRecord(String pQuery) throws SystemException {
		List<String> noOfOrders = new ArrayList<String>();
		StringBuilder lQueryCount = new StringBuilder();
		lQueryCount.append("select contract_number  from (");
		lQueryCount.append(pQuery);
		lQueryCount.append(") as A");
		ResultSet lResultSet = null;
		Connection lConnection = null;
		try {
			lConnection = ServiceUtil.getInstance().getConnection();
			PreparedStatement stmt = lConnection.prepareStatement(lQueryCount.toString());
			lResultSet = stmt.executeQuery();
			while (lResultSet.next()) {
				noOfOrders.add("'" + lResultSet.getString("contract_number") + "'");
			}
		} catch (Exception e) {
			throw new SystemException("100", e);
		} finally {
			try {
				if (lConnection != null) {
					lConnection.close();
					lConnection = null;
				}
			} catch (SQLException e) {
				LOGGER.fatal("Unable to close connection in Get NoOfRecords", e);
			}
		}
		return noOfOrders;
	}

	private Map<String, String> amendmentJsonValidator(JSONObject pAmendmentDetailsJSON) throws JSONException {
		Map<String, String> lResultMap = new HashMap<>();
		lResultMap.put("isValid", "true");
		lResultMap.put("message", "Json is Valid");

		if (!pAmendmentDetailsJSON.has("contract_number") || pAmendmentDetailsJSON.isNull("contract_number")
				|| StringUtils.isEmpty(pAmendmentDetailsJSON.getString("contract_number"))) {
			lResultMap.put("isValid", "false");
			lResultMap.put("message", "Invalid Contract Number");
			return lResultMap;
		} else if (!pAmendmentDetailsJSON.has("amendment")
				|| pAmendmentDetailsJSON.optJSONObject("amendment") == null) {
			lResultMap.put("isValid", "false");
			lResultMap.put("message", "Amendment details are not provided");
			return lResultMap;
		}
		JSONObject lAmendmentJSON = pAmendmentDetailsJSON.getJSONObject("amendment");

		if (!lAmendmentJSON.has("id") || lAmendmentJSON.isNull("id")
				|| StringUtils.isEmpty(lAmendmentJSON.getString("id"))) {
			lResultMap.put("isValid", "false");
			lResultMap.put("message", "Invalid MKP Reference id");
			return lResultMap;
		} else if (!lAmendmentJSON.has("number") || lAmendmentJSON.isNull("number")
				|| StringUtils.isEmpty(lAmendmentJSON.getString("number"))) {
			lResultMap.put("isValid", "false");
			lResultMap.put("message", "Invalid Amendment Number");
			return lResultMap;
		} else if (!lAmendmentJSON.has("type") || lAmendmentJSON.isNull("type")
				|| StringUtils.isEmpty(lAmendmentJSON.getString("type"))) {
			lResultMap.put("isValid", "false");
			lResultMap.put("message", "Invalid Amendment Type");
			return lResultMap;
		} else if (!lAmendmentJSON.has("letter_url") || lAmendmentJSON.isNull("letter_url")
				|| StringUtils.isEmpty(lAmendmentJSON.getString("letter_url"))) {
			lResultMap.put("isValid", "false");
			lResultMap.put("message", "Invalid Amendment Letter Url");
			return lResultMap;
		} else if (!pAmendmentDetailsJSON.has("buyer") || pAmendmentDetailsJSON.optJSONObject("buyer") == null) {
			lResultMap.put("isValid", "false");
			lResultMap.put("message", "Invalid Buyer Details");
			return lResultMap;
		} else if (!pAmendmentDetailsJSON.optJSONObject("buyer").has("arx_user_id")
				|| pAmendmentDetailsJSON.optJSONObject("buyer").isNull("arx_user_id")
				|| StringUtils.isEmpty(pAmendmentDetailsJSON.optJSONObject("buyer").getString("arx_user_id"))) {
			lResultMap.put("isValid", "false");
			lResultMap.put("message", "Invalid Buyer Arx User Id");
			return lResultMap;
		} else if (!lAmendmentJSON.has("consignees") || lAmendmentJSON.optJSONArray("consignees") == null) {
			lResultMap.put("isValid", "false");
			lResultMap.put("message", "Invalid Consignee Details");
			return lResultMap;
		}

		JSONArray lConsigneesJSONArray = lAmendmentJSON.getJSONArray("consignees");
		JSONObject lConsigneesJSON = new JSONObject();

		for (int i = 0; i < lConsigneesJSONArray.length(); i++) {
			lConsigneesJSON = lConsigneesJSONArray.getJSONObject(i);
			if (!lConsigneesJSON.has("arx_user_id") || lConsigneesJSON.isNull("arx_user_id")
					|| StringUtils.isEmpty(lConsigneesJSON.getString("arx_user_id"))) {
				lResultMap.put("isValid", "false");
				lResultMap.put("message", "Invalid Consignee Arx User Id");
				return lResultMap;
			} else if (!lConsigneesJSON.has("order_items") || lConsigneesJSON.optJSONArray("order_items") == null
					|| lConsigneesJSON.optJSONArray("order_items").length() == 0) {
				lResultMap.put("isValid", "false");
				lResultMap.put("message", "Invalid order item details");
				return lResultMap;
			}
		}

		return lResultMap;
	}

	@Override
	public JSONObject orderAmendmentSellerResponse(String orderNumber, String response) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in orderAmendmentSellerResponse method with input :: " + orderNumber);
		}
		JSONObject lResponse = new JSONObject();
		try {
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String queryToUpdateOrderAmendmentDetails = QueryHelper
					.getQueryByName("update_order_amendment_details_by_id");
			List<String> queryParams = new ArrayList<>();
			queryParams.add(response);
			queryParams.add(orderNumber);
			int numberofrowUpdated = accessObject.executeUpdate(queryToUpdateOrderAmendmentDetails, queryParams);
			if (numberofrowUpdated > 0) {
				String lOrderAmendmentDetailsQuery = QueryHelper.getQueryByName("select_order_amendment_details_by_id");
				List<String> lInputParamas = new ArrayList<>();
				lInputParamas.add(orderNumber);
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lOrderAmendmentDetailsQuery,
						lInputParamas);
				if (StringUtils.isNotEmpty(lDataList)) {
					String lContractNumber = lDataList.get(0).get("contract_number").toString();
					String lMkpReferenceId = lDataList.get(0).get("mkp_reference_id").toString();
					String lAmendmentNumber = lDataList.get(0).get("amendment_number").toString();
					boolean seller_accepted = false;
					if (response.equalsIgnoreCase("1"))
						seller_accepted = true;
					JSONObject lJsonInfiRequest = new JSONObject();
					lJsonInfiRequest.put("contract_number", lContractNumber);
					lJsonInfiRequest.put("amendment_reference_id", lAmendmentNumber);
					lJsonInfiRequest.put("seller_accepted", seller_accepted);
					lJsonInfiRequest.put("mkp_reference_id", lMkpReferenceId);

					JSONObject lJsonOrderAmendmentDetails = new JSONObject();
					String infiAuthToken = ConfigReader.getProperty("INFI_AUTH_TOKEN");
					lJsonOrderAmendmentDetails.put("auth_token", infiAuthToken);
					lJsonOrderAmendmentDetails.put("payload", lJsonInfiRequest);
					String infiOrderAcceptedURL = ConfigReader.getProperty("infiStoreSellerConsentURL");

					String queryInsertOrderNotification = QueryHelper.getQueryByName("insert_ordernotification");
					List<String> queryParams1 = new ArrayList<>();
					queryParams1.add(lContractNumber);
					queryParams1.add(infiOrderAcceptedURL);
					queryParams1.add(lJsonOrderAmendmentDetails.toString());
					queryParams1.add("");
					queryParams1.add("NEW");
					queryParams1.add("orderAmedmentDetails");

					int rowInsert = lmDataAccessObject.executeUpdate(queryInsertOrderNotification, queryParams1);
					if (rowInsert != 1)
						throw new SystemException("1240", new Throwable());
				}
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Amendment consent recorded successfully");
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in orderAmendmentSellerResponse : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			} catch (JSONException jsonException) {
				LOGGER.fatal("Exception in orderAmendmentSellerResponse :: ", jsonException);
			}
		}
		return lResponse;
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	@Override
	public JSONObject orderAmendmentRequest(String pAmendmentDetails) throws SystemException, JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in orderAmendmentRequest : pAmendmentDetails : " + pAmendmentDetails);
		}
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject pAmendmentDetailsJSON = new JSONObject(pAmendmentDetails);
			if (pAmendmentDetailsJSON.has("is_amendment")) {
				Boolean isAmendment = pAmendmentDetailsJSON.getBoolean("is_amendment");
				if (isAmendment) {
					if (pAmendmentDetailsJSON.has("reference_id") && pAmendmentDetailsJSON.has("amendment_doc_url")) {
						LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
						List lOrderAmendmentDetailsParams = new ArrayList<>();
						lOrderAmendmentDetailsParams.add(pAmendmentDetailsJSON.getString("contract_number"));
						lOrderAmendmentDetailsParams.add(null);
						lOrderAmendmentDetailsParams.add(pAmendmentDetailsJSON.getString("reference_id"));
						lOrderAmendmentDetailsParams.add(null);
						lOrderAmendmentDetailsParams.add(pAmendmentDetailsJSON.getString("amendment_doc_url"));
						lOrderAmendmentDetailsParams.add(null);
						lOrderAmendmentDetailsParams
								.add(StringUtils.getDateAsString(new Date(), "yyyy-MM-dd HH:mm:ss"));
						lOrderAmendmentDetailsParams.add(null);
						lOrderAmendmentDetailsParams.add(1);
						lOrderAmendmentDetailsParams.add(pAmendmentDetails);
						lOrderAmendmentDetailsParams.add(null);
						String lInsertOrderAmendmentDetails = QueryHelper
								.getQueryByName("insert_order_amendment_details");
						int lRecordCount = lmDataAccessObject.executeUpdate(lInsertOrderAmendmentDetails,
								lOrderAmendmentDetailsParams);
						if (lRecordCount == 0) {
							throw new Exception("Error while inserting order amendment details");
						}
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					} else {
						throw new Exception("Error while inserting order amendment details");
					}
				}
			}
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("Exception in orderAmendmentRequest :: ", e);
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving orderAmendmentRequest : lResponse : " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject raiseAmendmentRequestBySeller(String pAmendmentDetails) throws SystemException, JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in raiseAmendmentRequest : pAmendmentDetails : " + pAmendmentDetails);
		}
		JSONObject lResponse = new JSONObject();
		TransactionManager lTransactionManager = new TransactionManager();
		lTransactionManager.begin();
		try {
			JSONObject pAmendmentDetailsJSON = new JSONObject(pAmendmentDetails);
			LMDataAccessObject pLMDataAccessObject = new LMDataAccessObject();
			if (!pAmendmentDetailsJSON.has("contract_number")) {
				throw new Exception("Invalid Json object. contract_number not found");
			}
			String lContractNumber = pAmendmentDetailsJSON.getString("contract_number");
			JSONObject lAmendmentJson = pAmendmentDetailsJSON.optJSONObject("amendment");
			if (lAmendmentJson == null) {
				throw new Exception("Invalid amendment Json object.");
			}

			IOrderService lOrderServiceImpl = new OrderServiceImpl();
			Order lDbOrder = lOrderServiceImpl.getOrder(lContractNumber);
			Seller lSellerDetails = lDbOrder.getSeller();
			int lRecordId = this.insertOrderAmendmentDetail(lContractNumber, "-1", "-1",
					lAmendmentJson.getString("type"), "-1", lSellerDetails.getArx_seller_id(), null, "1",
					pAmendmentDetailsJSON.toString(), null, pLMDataAccessObject);
			if (lRecordId == 0) {
				throw new Exception("Error while inserting in order amendment details");
			}
			lAmendmentJson.put("id", lRecordId);
			pAmendmentDetailsJSON.put("amendment", lAmendmentJson);
			JSONObject lInputObject = new JSONObject();
			lInputObject.put("payload", pAmendmentDetailsJSON);
			String infiAuthToken = ConfigReader.getProperty("INFI_AUTH_TOKEN");
			lInputObject.put("auth_token", infiAuthToken);

			String infiOrderAcceptedURL = ConfigReader.getProperty("infiCreateSellerInitiatedAmendmentURL");

			String queryInsertOrderNotification = QueryHelper.getQueryByName("insert_ordernotification");
			List<String> queryParams = new ArrayList<>();
			queryParams.add(lContractNumber);
			queryParams.add(infiOrderAcceptedURL);
			queryParams.add(lInputObject.toString());
			queryParams.add("");
			queryParams.add("NEW");
			queryParams.add("sellerOrderAmendment");

			int lRowInsert = pLMDataAccessObject.executeUpdate(queryInsertOrderNotification, queryParams);
			if (lRowInsert != 1) {
				throw new Exception("Error while insert order notification");
			}

			lTransactionManager.commit();
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order amendment raised successfully");

		} catch (Exception e) {
			lTransactionManager.rollback();
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("Exception in raiseAmendmentRequest :: ", e);
		}

		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving raiseAmendmentRequest : lResponse : " + lResponse);
		}

		return lResponse;
	}

	private int insertOrderAmendmentDetail(String pContractNumber, String pMkpId, String pAmendmentNumber,
			String pAmendmentType, String pAmendmentLetterUrl, String pAmendmentInitiatedBy, String pAdditionalDetails,
			String pSellerAccepted, String pSellerRequest, String pBuyerRequest, LMDataAccessObject pLMDataAccessObject)
			throws Exception {
		String lInsertOrderAmendmentDetails = QueryHelper.getQueryByName("insert_order_amendment_details");
		List<String> lOrderAmendmentDetailsParams = new ArrayList<>();
		lOrderAmendmentDetailsParams.add(pContractNumber);
		lOrderAmendmentDetailsParams.add(pMkpId);
		lOrderAmendmentDetailsParams.add(pAmendmentNumber);
		lOrderAmendmentDetailsParams.add(pAmendmentType);
		lOrderAmendmentDetailsParams.add(pAmendmentLetterUrl);
		lOrderAmendmentDetailsParams.add(pAmendmentInitiatedBy);
		lOrderAmendmentDetailsParams.add(StringUtils.getDateAsString(new Date(), "yyyy-MM-dd HH:mm:ss"));
		lOrderAmendmentDetailsParams.add(pAdditionalDetails);
		lOrderAmendmentDetailsParams.add(pSellerAccepted);
		lOrderAmendmentDetailsParams.add(pBuyerRequest);
		lOrderAmendmentDetailsParams.add(pSellerRequest);
		return pLMDataAccessObject.executeUpdateWithAutoGeneratedKeys(lInsertOrderAmendmentDetails,
				lOrderAmendmentDetailsParams);
	}

	@Override
	public JSONObject cancelAmendmentRequest(String pAmendmentDetails) throws JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in cancelAmendmentRequest : pAmendmentDetails : " + pAmendmentDetails);
		}
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject pAmendmentJSON = new JSONObject(pAmendmentDetails);
			LMDataAccessObject pLMDataAccessObject = new LMDataAccessObject();

			int lOrderAmendmentId = pAmendmentJSON.optInt("id");
			if (lOrderAmendmentId == 0) {
				throw new Exception("Invalid request JSON. id missing");
			}

			String lContractNumber = pAmendmentJSON.optString("contract_number");
			if (StringUtils.isEmpty(lContractNumber)) {
				throw new Exception("Invalid request JSON. contract_number missing");
			}

			String lReason = pAmendmentJSON.optString("reason");
			if (StringUtils.isEmpty(lReason)) {
				throw new Exception("Invalid request JSON. reason missing");
			}

			String lUpdateQuery = QueryHelper.getQueryByName("update_order_amendment_details_rejection");
			List<String> lUpdateQueryParam = new ArrayList<String>();
			lUpdateQueryParam.add(lReason);
			lUpdateQueryParam.add("0");
			lUpdateQueryParam.add(pAmendmentJSON.toString());
			lUpdateQueryParam.add(String.valueOf(lOrderAmendmentId));
			lUpdateQueryParam.add(lContractNumber);

			int lResult = pLMDataAccessObject.executeUpdate(lUpdateQuery, lUpdateQueryParam);

			if (lResult == 0) {
				throw new Exception("Error while updating status.");
			}
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Amendment updated successfully");
			// GEMFMT-1720 starts
			String lOrderAmendmentDetailsQuery = QueryHelper.getQueryByName("select_order_amendment_details_by_id");
			List<String> lInputParamas = new ArrayList<>();
			lInputParamas.add(String.valueOf(lOrderAmendmentId));
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lOrderAmendmentDetailsQuery,
					lInputParamas);
			String lAmendmentType = "";
			if (StringUtils.isNotEmpty(lDataList)) {
				lAmendmentType = lDataList.get(0).get("amendment_type").toString();
			}
			MailNotificationUtility.notifySellerForAmendmentRejectedByBuyer(pAmendmentJSON.getString("contract_number"),
					lAmendmentType);
			// GEMFMT-1720 ends
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.debug("Exception in raiseAmendmentRequest :: ", e);
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving cancelAmendmentRequest : lResponse : " + lResponse);
		}
		return lResponse;
	}

	private int updateOrderAmendmentDetail(String pContractNumber, String pMkpId, String pFmtId,
			String pAmendmentNumber, String pAmendmentLetterUrl, String pBuyerResponse,
			LMDataAccessObject pLMDataAccessObject) throws Exception {
		String lUpdateOrderAmendmentDetails = QueryHelper.getQueryByName("update_order_amendment_details_acceptance");
		List<String> lOrderAmendmentDetailsParams = new ArrayList<>();
		lOrderAmendmentDetailsParams.add(pMkpId);
		lOrderAmendmentDetailsParams.add(pAmendmentNumber);
		lOrderAmendmentDetailsParams.add(pAmendmentLetterUrl);
		lOrderAmendmentDetailsParams.add(pBuyerResponse);
		lOrderAmendmentDetailsParams.add("1");
		lOrderAmendmentDetailsParams.add(String.valueOf(pContractNumber));
		lOrderAmendmentDetailsParams.add(pFmtId);

		return pLMDataAccessObject.executeUpdate(lUpdateOrderAmendmentDetails, lOrderAmendmentDetailsParams);
	}

	@SuppressWarnings("rawtypes")
	@Override
	public void rollBackOrders(List<String> pSelectQueryParam, boolean pIsContractNumberIncluded, String pFinancialYear)
			throws Exception {
		StringBuilder lSelectOrderQuery = new StringBuilder();
		lSelectOrderQuery.append(
				"select contract_number, buying_mode from `order` where wfStatus in (?, ?) and pan_number = ? and is_slab_wise_tc_applicable = ? and totalValue < ?");
		if (pIsContractNumberIncluded) {
			lSelectOrderQuery.append(" and contract_number != ?");
		}
		lSelectOrderQuery.append("and  date(createOn) between ? and ?");

		String lFinancialYearDate[] = pFinancialYear.split("#");
		pSelectQueryParam.add(lFinancialYearDate[0]);
		pSelectQueryParam.add(lFinancialYearDate[1]);

		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		List<HashMap<String, Object>> lSelectQueryResult = lmDataAccessObject.fetchValues(lSelectOrderQuery.toString(),
				pSelectQueryParam);
		if (StringUtils.isNotEmpty(lSelectQueryResult)) {
			String lUpdateOrderQuery = "update `order` set wfStage = ?, wfStatus = ?, stageCaption = ?, statusCaption = ? where contract_number = ?";
			List<List> lQueryParamList = new ArrayList<>();
			List<String> lUpdateQueryParam = null;
			List<String> lOrderList = new ArrayList<>();
			// start change for GEMPRODSUP-22960 cancel
			for (HashMap<String, Object> lMap : lSelectQueryResult) {
				String pContractNumber = lMap.get("contract_number").toString();
				IOrderService lIOrderService = new OrderServiceImpl();
				Order lOrder = lIOrderService.getOrder(pContractNumber);
				//start changes for GEMMISC-3828
				if (!lOrder.isEinvoiceGenerated() && !lOrder.getBuying_mode().equalsIgnoreCase("RC")) {
					
					lUpdateQueryParam = new ArrayList<>();
					lUpdateQueryParam.add(WfStageConstants.ORDER_ACCEPTED);
					lUpdateQueryParam.add(WfStatusConstants.ORDER_ACCEPTED);
					lUpdateQueryParam.add(StageCaptionConstants.ORDER_ACCEPTED);
					lUpdateQueryParam.add(StatusCaptionConstants.ORDER_ACCEPTED);
					lOrderList.add(pContractNumber);
					lUpdateQueryParam.add(pContractNumber);
					lQueryParamList.add(lUpdateQueryParam);
				} else {
					LoggerUtility.printDebugLog(LOGGER, "Einvoice already generated will not autoaccept : %s",
							pContractNumber);
				}
			}
			// end change for GEMPRODSUP-22960 cancel

			// start GEMFMT-2862 changes

			if (!lQueryParamList.isEmpty() && lQueryParamList != null) {
				int[] noOfRowUpdated = lmDataAccessObject.batchExecution(lUpdateOrderQuery, lQueryParamList);
				LOGGER.debug("Rollback the orders from WFSP/WFEC to WFSC/OA : noOfRowUpdated : " + noOfRowUpdated[0]);
			} else {
				LOGGER.debug("lQueryParamList for update is Empty");
			}

			// end GEMFMT-2862 changes

			if (lOrderList.size() > 0)
				this.insertOrderAcceptancePush(lOrderList);
		}
	}

	// Start GEMFMT-2838 CPSE
	@SuppressWarnings("rawtypes")
	public void rollBackOrdersCPSE(List<String> pSelectQueryParam, boolean pIsContractNumberIncluded,
			String pFinancialYear, String LcontractNum, String pan) throws Exception {
		rollBackOrders(pSelectQueryParam, true, pFinancialYear);
		StringBuilder lCPSESelectOrderQuery = new StringBuilder();
		LoggerUtility.printDebugLog(LOGGER, "Entering in cpse rollback CPSE function :: %s", pSelectQueryParam,
				pIsContractNumberIncluded, pFinancialYear, LcontractNum);
		lCPSESelectOrderQuery.append("SELECT O.contract_number  FROM `order` O JOIN buyer B ON O.contract_number = B.contract_number JOIN seller S ON O.contract_number =S.contract_number  AND B.contract_number= S.contract_number  WHERE (O.tender_details LIKE '%\"tender_type\":\"Single\"%' OR (B.is_cpse = 1 AND S.is_cpse = 1)) AND  O.wfStatus IN ('WaitingForSellerPayment', 'WaitingForEpbgConfirmation') AND O.pan_number  = ?  AND O.is_slab_wise_tc_applicable = 'Y'");
		if (pIsContractNumberIncluded) {
			lCPSESelectOrderQuery.append(" and O.contract_number != ?");
		}
		lCPSESelectOrderQuery.append(" and  date(createOn) between ? and ?");

		List<String> lSelectQueryParam = new ArrayList<>();
		lSelectQueryParam.add(pan);
		lSelectQueryParam.add(LcontractNum);

		String lFinancialYearDate[] = pFinancialYear.split("#");
		lSelectQueryParam.add(lFinancialYearDate[0]);
		lSelectQueryParam.add(lFinancialYearDate[1]);
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		List<HashMap<String, Object>> lSelectQueryResult = lmDataAccessObject
				.fetchValues(lCPSESelectOrderQuery.toString(), lSelectQueryParam);

		LoggerUtility.printDebugLog(LOGGER, "lSelectQueryResult :: %s", lSelectQueryResult, lCPSESelectOrderQuery);
		if (StringUtils.isNotEmpty(lSelectQueryResult)) {
			String lUpdateOrderQuery = "update `order` set wfStage = ?, wfStatus = ?, stageCaption = ?, statusCaption = ? where contract_number = ?";
			List<List> lQueryParamList = new ArrayList<>();
			List<String> lUpdateQueryParamdata = null;
			List<String> lOrderList = new ArrayList<>();
			// start change for GEMPRODSUP-22960 cancel
			for (HashMap<String, Object> lMap : lSelectQueryResult) {
				String pContractNumber = lMap.get("contract_number").toString();
				IOrderService lIOrderService = new OrderServiceImpl();
				Order lOrder = lIOrderService.getOrder(pContractNumber);
				if (!lOrder.isEinvoiceGenerated()) {

					lUpdateQueryParamdata = new ArrayList<>();
					lUpdateQueryParamdata.add(WfStageConstants.ORDER_ACCEPTED);
					lUpdateQueryParamdata.add(WfStatusConstants.ORDER_ACCEPTED);
					lUpdateQueryParamdata.add(StageCaptionConstants.ORDER_ACCEPTED);
					lUpdateQueryParamdata.add(StatusCaptionConstants.ORDER_ACCEPTED);
					lOrderList.add(pContractNumber);
					lUpdateQueryParamdata.add(pContractNumber);
					lQueryParamList.add(lUpdateQueryParamdata);
				}

				else {
					LoggerUtility.printDebugLog(LOGGER, "Einvoice already generated will not autoaccept : %s",
							pContractNumber);
				}
			}
			// end change for GEMPRODSUP-22960 cancel
			int[] noOfRowUpdated = lmDataAccessObject.batchExecution(lUpdateOrderQuery, lQueryParamList);
			LoggerUtility.printDebugLog(LOGGER, "Entering in cpse rollback CPSE function :: %s", lUpdateOrderQuery,
					lQueryParamList);
			if (LOGGER.isDebugEnabled())
				LOGGER.debug(
						"Rollback the CPSE orders from WFSP/WFEC to WFSC/OA : noOfRowUpdated : " + noOfRowUpdated[0]);
			if (lOrderList.size() > 0)
				this.insertOrderAcceptancePush(lOrderList);
		}

	}
	// end GEMFMT-2838 CPSE

	/* START changes for GEMPRODSUP-RP */
	@Override
	public JSONObject validateOrderNumber(String pOrderNumber, String pEncodedOrderNumber) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in validateOrderNumber pOrderNumber : " + pOrderNumber + " pEncodedOrderNumber : "
					+ pEncodedOrderNumber);
		}
		JSONObject lResponse = new JSONObject();
		try {
			String lDecryptedOrderNumber = AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(pEncodedOrderNumber),
					ConfigReader.getProperty("CONTRACT_DOWNLOAD_SECRET_KEY"));
			if (lDecryptedOrderNumber != null && pOrderNumber.equals(lDecryptedOrderNumber)) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Cannot Proceed, Data tampered");
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in validateOrderNumber ::  " + e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in validateOrderNumber ::  " + e1);
			}
		}

		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving validateOrderNumber lResponse : " + lResponse);
		}

		return lResponse;
	}
	/* End changes for GEMPRODSUP-RP */

	@Override
	public JSONObject getQuaterlyTdsDetails(String pRequestData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getQuaterlyTdsDetails pRequestData : %s", pRequestData);
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lRequest = new JSONObject(pRequestData);
			String lFinancialYear = lRequest.optString("financial_year");
			String lQuater = lRequest.optString("quater");
			String lOrganizationId = lRequest.optString("organization_id");
			if (StringUtils.isNotBlank(lFinancialYear) && StringUtils.isNotBlank(lQuater)
					&& StringUtils.isNotBlank(lOrganizationId)) {
				String[] lQuaterArray = lQuater.split("-");
				String lTdsDetailsQuery = QueryHelper
						.getQueryByName("select_ot_seller_tds_ledger_master_quater_details");
				List<String> lQueryParam = new ArrayList<>();
				lQueryParam.add(lOrganizationId);
				lQueryParam.add(lQuaterArray[0]);
				lQueryParam.add(lQuaterArray[1]);
				lQueryParam.add("Success");
				lQueryParam.add(lFinancialYear);
				lQueryParam.add("1");
				lQueryParam.add("1");
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lTdsDetailsQuery, lQueryParam);
				if (lDataList != null && !lDataList.isEmpty()) {
					JSONObject lDataJson;
					JSONArray lData = new JSONArray();
					for (HashMap<String, Object> lResultRow : lDataList) {
						lDataJson = new JSONObject();
						String lContractNumber = lResultRow.get("reference_number").toString();
						lDataJson.put("contract_number", lContractNumber);
						lDataJson.put(LiteralConstants.INVOICE_NUMBER,
								lResultRow.get(LiteralConstants.INVOICE_NUMBER) != null
										? lResultRow.get(LiteralConstants.INVOICE_NUMBER).toString()
										: "");
						lDataJson.put("upload_status",
								lResultRow.get(LiteralConstants.TDS_CERTIFICATE_PATH) != null ? "uploaded"
										: "not_uploaded");
						lDataJson.put("encoded_contract_number", EncryptionUtility.doBase64Encode(
								AESUtility.doEncrypt(lContractNumber, ConfigReader.getProperty("FMT_SECRET_KEY"))));

						lData.put(lDataJson);
					}
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put("data", lData);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
							"No Data Found for financial year " + lFinancialYear + " and quater " + lQuater);
				}

			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
						"Invalid/Missing financial year or qauter or seller id");
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getQuaterlyTdsDetails :: pRequestData : " + pRequestData + " error: " + e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getQuaterlyTdsDetails ::  " + e1);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "leaving getQuaterlyTdsDetails lResponse : %s", lResponse);
		return lResponse;
	}

	@Override
	public JSONObject updateTdsCertificatePath(final String pRequestData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateTdsCertificatePath pRequestData : %s", pRequestData);

		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequestData);
			final String lFilePath = lRequest.optString("file_path");

			final String lParameterList = lRequest.optString("param_list");
			if (StringUtils.isNotBlank(lFilePath) && StringUtils.isNotBlank(lParameterList)) {
				final List<String> lQueryParams = new ArrayList<>();
				lQueryParams.addAll(Arrays.asList(lParameterList.split(",")));
				String lUpdateCertificatePathQuery = getTdsPathUpdateQuery(lRequest, lQueryParams.size());
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				lQueryParams.add(0, lFilePath);
				final int lResult = lmDataAccessObject.executeUpdate(lUpdateCertificatePathQuery, lQueryParams);
				if (lResult == 0) {
					throw new SystemException("Exception while updating tds file path");
				}
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "File uploaded successfully!");
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid file path/contract_number/invoice_number");
			}
		} catch (SystemException | SQLException | JSONException e) {
			LOGGER.fatal("Exception in updateTdsCertificatePath :: pRequestData :", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Something went wrong!");
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in updateTdsCertificatePath ::  ", e1);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "leaving updateTdsCertificatePath lResponse : %s", lResponse);
		return lResponse;
	}

	private String getTdsPathUpdateQuery(JSONObject pRequest, int pQueryParamSize) {
		final boolean lIsOem = pRequest.optBoolean("isOemTransaction");
		final boolean lIsEpbg = pRequest.optBoolean("isEpbgSeller");
		StringBuilder lUpdateTdsCertificatePathQuery;
		if (lIsOem) {
			lUpdateTdsCertificatePathQuery = new StringBuilder(
					"update oem_payment_transaction set tds_certificate_document_path = ? where oem_subscription_details_id in (");
		} else if (lIsEpbg) {
			lUpdateTdsCertificatePathQuery = new StringBuilder(
					"update ot_seller_tds_ledger_master set tds_certificate_document_path = ? where is_active = '1' and payment_id in (");
		} else {
			lUpdateTdsCertificatePathQuery = new StringBuilder(
					"update ot_seller_tds_ledger_master set tds_certificate_document_path = ? where is_active = '1' and reference_number in (");
		}

		lUpdateTdsCertificatePathQuery.append(LMDataAccessObject.getQueryPlaceHolder(pQueryParamSize)).append(")");
		return lUpdateTdsCertificatePathQuery.toString();
	}

	@Override
	public Response getTdsCertificate(String pContractNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getTdsCertificate : %s", pContractNumber);
		ResponseBuilder lResponse;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			String lContractNumber = AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(pContractNumber),
					ConfigReader.getProperty("FMT_SECRET_KEY"));
			String lTdsDocumentQuery = QueryHelper
					.getQueryByName("select_tds_certificate_document_path_by_contract_number");
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(lContractNumber);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lTdsDocumentQuery, lQueryParam);
			if (StringUtils.isNotEmpty(lDataList)) {
				HashMap<String, Object> lResultRow = lDataList.get(0);
				if (lResultRow.get(LiteralConstants.TDS_CERTIFICATE_PATH) != null) {
					String lTDSRequestDocPath = lResultRow.get(LiteralConstants.TDS_CERTIFICATE_PATH).toString();
					if (StringUtils.isNotBlank(lTDSRequestDocPath)) {
						File lPdfFile = new File(lTDSRequestDocPath);
						boolean isFileExists = lPdfFile.exists();
						if (isFileExists) {
							lResponse = Response.ok((Object) lPdfFile);
							lResponse.header(LiteralConstants.CONTENT_DISPOSITION, "attachment; " + lPdfFile);
							return lResponse.build();
						}
					}
				}
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getTdsCertificate :: ", e);
			lResponse = Response.serverError();
			return lResponse.build();
		}
		lResponse = Response.status(404);
		return lResponse.build();
	}

	@SuppressWarnings("rawtypes")
	@Override
	public void rollBackOrders(Order pOrder, LMDataAccessObject pLMDataAccessObject) throws Exception {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering rollback orders from WFSC to WFSP/WFEC ");
		}
		String lRollbackSelectQuery = "select contract_number, buying_mode from `order` where wfStatus in (?) and pan_number = ? "
				+ "and is_slab_wise_tc_applicable = ? and totalValue >= ? and  date(createOn) between ? and ?";

		List<String> lQueryParam = new ArrayList<String>();
		lQueryParam.add(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_CONFIRMATION);
		lQueryParam.add(pOrder.getSeller().getPanNumber());
		lQueryParam.add("Y");
		lQueryParam.add(new BigDecimal(ConfigReader.getProperty("FY_TRANSACTION_CUT_CHARGE_LIMIT")).toString());
		String lFinancialYearWithDate = DateUtility.getFinancialYearFromDateWithDate(pOrder.getCreateOn());
		String lFinancialYearDate[] = lFinancialYearWithDate.split("#");
		lQueryParam.add(lFinancialYearDate[0]);
		lQueryParam.add(lFinancialYearDate[1]);
		List<HashMap<String, Object>> lSelectQueryResult = pLMDataAccessObject
				.fetchValues(lRollbackSelectQuery.toString(), lQueryParam);
		if (StringUtils.isNotEmpty(lSelectQueryResult)) {
			String lUpdateOrderQuery = "update `order` set wfStatus = ? where contract_number = ?";
			List<List> lQueryParamList = new ArrayList<>();
			List<String> lUpdateQueryParam = null;
			for (HashMap<String, Object> lMap : lSelectQueryResult) {
				lUpdateQueryParam = new ArrayList<>();
				if (StringUtils.isNotBlank(pOrder.getSeller().getOrderTransactionEbgEnabled()) && pOrder.getSeller()
						.getOrderTransactionEbgEnabled().equalsIgnoreCase((WorkflowConstants.GEM_YES))) {
					lUpdateQueryParam.add(WfStatusConstants.WAITING_FOR_EPBG_CONFIRMATION);
				} else {
					lUpdateQueryParam.add(WfStatusConstants.WAITING_FOR_SELLER_PAYMENT);
				}
				lUpdateQueryParam.add(lMap.get("contract_number").toString());
				lQueryParamList.add(lUpdateQueryParam);
			}
			int[] noOfRowUpdated = pLMDataAccessObject.batchExecution(lUpdateOrderQuery, lQueryParamList);
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("Rollback the orders from WFSC to WFSP/WFEC : noOfRowUpdated : " + noOfRowUpdated[0]);
		}
	}

	@Override
	public JSONObject getFyTdsDetails(String pRequestData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getFyTdsDetails pRequestData : %s", pRequestData);
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lRequest = new JSONObject(pRequestData);
			String lOrganizationId = lRequest.optString("organization_id");
			if (StringUtils.isNotBlank(lOrganizationId)) {
				String lSelectOrderQuery = QueryHelper.getQueryByName("select_tds_fy_ot_seller_tds_ledger_master");
				List<String> lInputParam = new ArrayList<>();
				lInputParam.add(lOrganizationId);
				lInputParam.add("Success");
				lInputParam.add("1");
				lInputParam.add("1");
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lSelectQueryResult = lmDataAccessObject.fetchValues(lSelectOrderQuery,
						lInputParam);
				if (lSelectQueryResult != null) {
					List<String> lTdsFyList = new ArrayList<>();
					for (HashMap<String, Object> lMap : lSelectQueryResult) {
						lTdsFyList.add(lMap.get(LiteralConstants.TDS_FY).toString());
					}
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(LiteralConstants.TDS_FY, lTdsFyList);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(LiteralConstants.TDS_FY,
							Collections.singletonList(DateUtility.getFinancialYearFromDateWithoutDate(new Date())));
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid/Missing organization id");
			}

		} catch (Exception e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getFyTdsDetails ::  " + e1);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving in getFyTdsDetails lResponse : %s", lResponse);
		return lResponse;
	}

	@Override
	public JSONObject isSellerAmcPending(String pRequestData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in isSellerAmcPending : %s", pRequestData);
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequestData);
			final String lContractNumber = lRequest.optString(LiteralConstants.CONTRACT_NUMBER, null);
			if (StringUtils.isNotBlank(lContractNumber)) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				final OrderServiceImpl lOrderImpl = new OrderServiceImpl();
				final Order lOrder = lOrderImpl.getOrder(lContractNumber);
				final RevenueServiceImpl lRevenueServiceImpl = new RevenueServiceImpl();
				final String lPanNumber = lOrder.getPanNumber();
				final String lFinancialYear = DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn());
				final Map<String, Object> lResultMap = lRevenueServiceImpl.isSellerAmcPending(lPanNumber,
						lFinancialYear);
				lResponse.put("isSellerAmcPending", (boolean) lResultMap.get("result"));
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.INVALID_REQUEST);
			}
		} catch (JSONException | SystemException e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal(String.format("JSONException in isSellerAmcPending ::  %s", e1.getMessage()));
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving in isSellerAmcPending lResponse : %s", lResponse);
		return lResponse;
	}

	@Override
	public JSONObject checkPaymentStatus(String pOrderDetails) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering checkPaymentStatus :: pOrderDetails :: %s", pOrderDetails);
		JSONObject lResponse = new JSONObject();
		String lWspaceId = "";
		try {
			JSONObject lRequest = new JSONObject(pOrderDetails);
			String lPaymentId = lRequest.getString(LiteralConstants.PAYMENT_ID);
			lWspaceId = lRequest.getString("wspace_id");
			String lQuery = QueryHelper.getQueryByName("select_payment_details_check_payment_status");
			String lStatus = null;
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery,
					Collections.singletonList(lPaymentId));
			if (StringUtils.isNotEmpty(lDataList)) {
				for (HashMap<String, Object> lRecord : lDataList) {
					Date lCheckStatusTime = (Date) lRecord.get("check_status_time");
					if (lCheckStatusTime != null) {
						LocalDateTime lCheckStatusLocalTime = lCheckStatusTime.toInstant()
								.atZone(ZoneId.systemDefault()).toLocalDateTime();
						LocalDateTime lNow = LocalDateTime.now();
						Duration lDuration = Duration.between(lCheckStatusLocalTime, lNow);
						long lTimeDifference = Math.abs(lDuration.toMinutes());
						if (lTimeDifference < 15) {
							Calendar calendar = Calendar.getInstance();
							calendar.setTime(lCheckStatusTime);
							calendar.add(Calendar.MINUTE, 15);
							Date lCheckShowDateTime = calendar.getTime();
							String lCheckShowTime = DateUtility.getTimeFromDate(lCheckShowDateTime);
							String lInitiationTime = DateUtility.getTimeFromDate(lCheckStatusTime);
							lStatus = LiteralConstants.PENDING;
							lResponse.put(LiteralConstants.PAYMENT_STATUS, lStatus);
							throw new SystemException("Request initiated at " + lInitiationTime
									+ ". Kindly recheck after " + lCheckShowTime + ".");
						}
					}
					lQuery = QueryHelper.getQueryByName("update_check_status_date");
					List<String> lQueryParam = new ArrayList<>();
					lQueryParam.add(StringUtils.getDateAsString(new Date()));
					lQueryParam.add(lPaymentId);
					lmDataAccessObject.executeUpdate(lQuery, lQueryParam);
					String lClientId = ConfigReader.getProperty("PAYMENT_GATEWAY_CLIENT_ID");
					String lClientToken = ConfigReader.getProperty("PAYMENT_GATEWAY_CLIENT_TOKEN");
					String lUrlPaymentStatus = ConfigReader.getProperty("PAYMENT_GATEWAY_STATUSAPI_URL");
					VerifyOrderPaymentTransactionStatus lVerifyOrderPaymentStatus = new VerifyOrderPaymentTransactionStatus();
					lResponse = lVerifyOrderPaymentStatus.makeApiCall(lRecord, lClientId, lClientToken,
							lUrlPaymentStatus);
					String lPaymentStatus = lResponse.optString(LiteralConstants.PAYMENT_STATUS);
					String lResponseMessage = null;
					if (lPaymentStatus != null) {
						switch (lPaymentStatus) {
						case "Success":
							lResponseMessage = "Your Transaction was successful. Payment receipt available for Download.";
							break;
						case "Failure":
							lResponseMessage = "Your Transaction was Failed. Kindly reinitate payment.";
							break;
						case "Pending":
							lResponseMessage = "We are awaiting the payment confirmation from the payment gateway. If the Payment mode was Netbanking, it may take 1-2 hours. For Neft/ RTGS,"
									+ " kindly ensure that you have made the payment & it may take upto 48 hours to reflect in the system.";
							break;
						default:
							lResponseMessage = "";
							break;

						}
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lResponseMessage);
					} else {
						throw new SystemException("Something went wrong!!!");
					}
				}
			} else {
				throw new SystemException("No Transaction found with paymentId " + lPaymentId);
			}
		} catch (SystemException | SQLException e) {
			LOGGER.fatal("Exception in checkPaymentStatus:: ", e);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
		}
		lResponse.put("wspace_id", lWspaceId);
		LoggerUtility.printDebugLog(LOGGER, "Leaving in checkPaymentStatus lResponse : %s", lResponse);
		return lResponse;
	}

	/* START changes for E-Invoice functionality - GEMFMT-2301 */
	/**
	 * Changes to fetch state code list based on the state specified in the address
	 */
	@Override
	public JSONObject fetchStateCode(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering in OrderServiceHelperImpl:fetchStateCode pBillingAddressState : %s", pOrderDetails);

		JSONObject lResponse = new JSONObject();
		String status = WorkflowConstants.FAILURE;
		try {
			JSONObject lRequest = new JSONObject(pOrderDetails);

			JSONArray billingAddressStates = fetchBillingAddressStates(lRequest);
			if (billingAddressStates.length() > 0) {
				int statesCount = billingAddressStates.length();
				Set<String> lUniqueStates = new HashSet<>();
				for (int j = 0; j < statesCount; j++) {
					String lState = billingAddressStates.getString(j);
					if (StringUtils.isNotBlank(lState)) {
						lUniqueStates.add(lState.trim().toUpperCase());
					}
				}

				if (CollectionUtils.isNotEmpty(lUniqueStates)) {
					List<String> lStates = new ArrayList<>();
					for (String uniqueStates : lUniqueStates) {
						lStates.add("%" + uniqueStates + "%");
						lStates.add("%" + uniqueStates + "%");
					}
					StringBuilder lQuery = new StringBuilder(
							"SELECT state_code, state_name, registration_state_name from invoice_details_state_list where is_active = 1 && (");
					List<String> lQueryParams = lUniqueStates.stream()
							.map(s -> "(upper(state_name) LIKE ? OR upper(registration_state_name) LIKE ?)")
							.collect(Collectors.toList());
					lQuery.append(org.apache.commons.lang.StringUtils.join(lQueryParams, " OR ")).append(")");

					LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
					List<HashMap<String, Object>> lStateList = lmDataAccessObject.fetchValues(lQuery.toString(),
							lStates.stream().collect(Collectors.toList()));
					if (CollectionUtils.isNotEmpty(lStateList)) {
						status = WorkflowConstants.SUCCESS;
						lResponse.put("stateList", new JSONArray(
								lStateList.stream().map((map) -> new JSONObject(map)).collect(Collectors.toList())));
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No Data Found.");
					}
				}
			}
			lResponse.put(WorkflowConstants.RESPONSE_CODE, status);
		} catch (Exception e) {
			LOGGER.fatal("Exception in OrderServiceHelperImpl:fetchStateCode : " + e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in OrderServiceHelperImpl:fetchStateCode : " + e1);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving OrderServiceHelperImpl:fetchStateCode lResponse : %s", lResponse);
		return lResponse;
	}

	private JSONArray fetchBillingAddressStates(JSONObject lRequest) throws JSONException {
		JSONArray lBillingAddressStates = new JSONArray();
		if (null != lRequest && lRequest.has(WorkflowConstants.BILLING_ADDRESS_STATE)) {
			String states = lRequest.getString(WorkflowConstants.BILLING_ADDRESS_STATE);
			if (StringUtils.isNotBlank(states)) {
				lBillingAddressStates = new JSONArray(states);
			}
		}
		return lBillingAddressStates;
	}
	/* END changes for E-Invoice functionality - GEMFMT-2301 */

	@Override
	public Response generatePaymentReceiptPDF(String contractNumber) {
		ResponseBuilder lResponse;
		if (contractNumber != null) {
			try {
				IOrderService lIOrderService = new OrderServiceImpl();
				Order lOrder = lIOrderService.getOrderOrNull(contractNumber);
				if (lOrder != null) {
					// GEMPRODSUP-16978 Start
					String pdfFilePath = "";
					String nasPdfFilePath = "";
					String pdfstorepathBackend = ConfigReader
							.getProperty("PAYMENT_CHARGE_INVOICE_STORAGE_PATH_BACKEND");
					String lPdfstorepathBackend = ConfigReader
							.getProperty("NAS_PAYMENT_CHARGE_INVOICE_STORAGE_PATH_BACKEND");
					// GEMPRODSUP-16978 End

					String pdfstorepath = ConfigReader.getProperty("PAYMENT_CHARGE_INVOICE_STORAGE_PATH");
					String lPaymentId = lOrder.getPaymentId();
					String lPercentageQuery = "select DATE_FORMAT(TRANSACTION_DATE,'%d-%b-%Y') as TRANSACTION_DATE FROM ORDER_PAYMENT_TRANSACTION where PAYMENT_ID = ?";
					LMDataAccessObject lAccessObject = new LMDataAccessObject();
					List<String> lQueryParam = new ArrayList<String>();
					lQueryParam.add(lPaymentId);
					List<HashMap<String, Object>> lPercentageQueryResult = lAccessObject.fetchValues(lPercentageQuery,
							lQueryParam);

					// GEMPRODSUP-16978 Start
					String lEinvoiceFromBackendQuery = QueryHelper.getQueryByName("select_orders_backend_generated");
					LMDataAccessObject lAccessObject2 = new LMDataAccessObject();
					List<String> lQueryParamBackend = new ArrayList<>();
					lQueryParamBackend.add(lOrder.getContract().getNumber());
					List<HashMap<String, Object>> lBackendDataResult = lAccessObject2
							.fetchValues(lEinvoiceFromBackendQuery.toString(), lQueryParamBackend);
					// GEMPRODSUP-16978 End

					if (lPercentageQueryResult != null && !lPercentageQueryResult.isEmpty()) {
						String lTransactionDate = lPercentageQueryResult.get(0).get("TRANSACTION_DATE").toString();
						SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd-MMM-yyyy");
						Date lDateTransactionDate = lTransactionDateFormat.parse(lTransactionDate);
						Calendar calendar = new GregorianCalendar();
						calendar.setTime(lDateTransactionDate);
						String lPdfstorepath = ConfigReader.getProperty("NAS_PAYMENT_CHARGE_INVOICE_STORAGE_PATH");
						String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
						// GEMPRODSUP-16978 Start
						String year = "";
						String month = "";
						String day = "";

//						String lInvoiceStoragePath = basePath + year + lPdfstorepath;
//						String pdfFilePath = pdfstorepath + File.separator + year + File.separator + month
//								+ File.separator + day + File.separator + lPaymentId + ".pdf";
//						String nasPdfFilePath = lInvoiceStoragePath + File.separator + year + File.separator + month
//								+ File.separator + day + File.separator + lPaymentId + ".pdf";
						if (lBackendDataResult != null && !lBackendDataResult.isEmpty()) {
							String lNewPaymentId = lBackendDataResult.get(0).get("payment_id").toString();
							month = "5";
							day = "11";
							year = "2024";

							String lInvoiceStoragePath = basePath + year + lPdfstorepathBackend;
							pdfFilePath = pdfstorepathBackend + File.separator + year + File.separator + month
									+ File.separator + day + File.separator + lNewPaymentId + ".pdf";
							nasPdfFilePath = lInvoiceStoragePath + File.separator + year + File.separator + month
									+ File.separator + day + File.separator + lNewPaymentId + ".pdf";

						} else {
							month = String.valueOf(calendar.get(Calendar.MONTH) + 1);
							day = String.valueOf(calendar.get(Calendar.DAY_OF_MONTH));
							year = String.valueOf(calendar.get(Calendar.YEAR));
							String lInvoiceStoragePath = basePath + year + lPdfstorepath;
							pdfFilePath = pdfstorepath + File.separator + year + File.separator + month + File.separator
									+ day + File.separator + lPaymentId + ".pdf";
							nasPdfFilePath = lInvoiceStoragePath + File.separator + year + File.separator + month
									+ File.separator + day + File.separator + lPaymentId + ".pdf";
						}
						// GEMPRODSUP-16978 End
						File pdfFile = new File(pdfFilePath);
						boolean fileExists = pdfFile.exists();
						File pdfFileNas = new File(nasPdfFilePath);
						boolean fileExistsNas = pdfFileNas.exists();
						if (fileExists) {
							lResponse = Response.ok((Object) pdfFile);
							lResponse.header("Content-Disposition", "attachment; " + pdfFile);
						} else if (fileExistsNas) {
							lResponse = Response.ok((Object) pdfFileNas);
							lResponse.header("Content-Disposition", "attachment; " + pdfFileNas);
						} else {
							IWorkflowEvent lWorkflowEvent = (IWorkflowEvent) ServiceUtil.getInstance()
									.getBean("GeneratePaymentReceipt");
							lWorkflowEvent.execute(lOrder);
							pdfFile = new File(nasPdfFilePath);
							fileExists = pdfFile.exists();
							if (fileExists) {
								lResponse = Response.ok((Object) pdfFile);
								lResponse.header("Content-Disposition", "attachment; " + pdfFile);
							} else {
								lResponse = Response.serverError();
							}
						}
						return lResponse.build();
					}
				}
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in getPaymentReceipt :: ", syex);
				lResponse = Response.serverError();
				return lResponse.build();
			} catch (Exception ex) {
				LOGGER.fatal("Exception in getPaymentReceipt :: ", ex);
				lResponse = Response.serverError();
				return lResponse.build();
			}
		}
		lResponse = Response.serverError();
		return lResponse.build();
	}

	@Override
	public JSONObject servicePaymentStatus(String pOrderPaymentDetails) throws SystemException, JSONException {
		JSONObject lResponse = new JSONObject();
		JSONObject lPaymentData = new JSONObject(pOrderPaymentDetails);
		SystemException exceptionList = new SystemException("100", "");
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in servicePaymentStatus Payment :: payment details :: " + pOrderPaymentDetails);
		}
		ServiceUtil lServiceUtil = ServiceUtil.getInstance();
		Connection lConnection = lServiceUtil.getConnection();
		TransactionManager lTransactionManager = new TransactionManager();
		lTransactionManager.begin();
		IShipmentService shipmentService = new ShipmentServiceImpl();
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			lmDataAccessObject.setConnection(lConnection);
			String lShipmentNumber = "";
			String lContractNumber = "-1";

			if (!lPaymentData.has("is_order_level_settlement")) {
				SystemException exception = new SystemException("1501", new Throwable());
				exceptionList.addException(exception);
			} else if (!lPaymentData.has("is_fulfilment_required")) {
				SystemException exception = new SystemException("1502", new Throwable());
				exceptionList.addException(exception);
			} else if (!lPaymentData.has("contract_number")) {
				SystemException exception = new SystemException("406", new Throwable());
				exceptionList.addException(exception);
			} else {
				if (lPaymentData.getBoolean("is_order_level_settlement") == false) {
					if (!lPaymentData.has("shipment_number")) {
						SystemException exception = new SystemException("388", new Throwable());
						exceptionList.addException(exception);
					} else {
						if (lPaymentData.getBoolean("is_fulfilment_required") == false) {
							lShipmentNumber = lPaymentData.getString("shipment_number");
							Shipment lDbShipment = shipmentService.getShipmentByNumber(lShipmentNumber);
							if (lDbShipment != null) {
								lContractNumber = lDbShipment.getOrder_number();
								if (lDbShipment.getWfStage().equals("ShipmentPaid")) {
									lResponse.put("ShipmentNumber", lShipmentNumber);
									lResponse.put(WorkflowConstants.RESPONSE_CODE, "Fail");
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Shipment Already Paid");
									return lResponse;
								}
								if (!lPaymentData.getString("contract_number").equals(lContractNumber)) {
									SystemException exception = new SystemException("407", new Throwable());
									exceptionList.addException(exception);
								}
							}
						}
					}
				} else {
					String pContractNumber = lPaymentData.getString("contract_number");
					IOrderService lOrderService = new OrderServiceImpl();
					Order lDbOrder = lOrderService.getOrder(pContractNumber);
					if (lDbOrder.getWfStage().contentEquals("OrderPaid")) {
						lResponse.put("orderNumber", pContractNumber);
						lResponse.put(WorkflowConstants.RESPONSE_CODE, "Fail");
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order is already Paid");
						return lResponse;
					}
				}
			}
			if (exceptionList.getListException() != null) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put("errors", SystemException.getListException(exceptionList));
				return lResponse;
			}
			JSONObject lPaymentAmount = new JSONObject();
			if (lPaymentData.has("paid_amount"))
				lPaymentAmount = lPaymentData.getJSONObject("paid_amount");
			String lPaymentDate = lPaymentData.optString("payment_date");
			// Validation Finish
			String plContractNumber = lPaymentData.getString("contract_number");
			IOrderService lOrderService = new OrderServiceImpl();
			Order lDbOrder = lOrderService.getOrder(plContractNumber);
			if (lPaymentData.getBoolean("is_order_level_settlement") == true
					&& lPaymentData.getBoolean("is_fulfilment_required") == false) {
				JSONObject lAdditionalDetails = null;
				if (lDbOrder.getAdditionalDetails() != null) {
					lAdditionalDetails = new JSONObject(lDbOrder.getAdditionalDetails());
				} else {
					lAdditionalDetails = new JSONObject();
				}
				lAdditionalDetails.put("payment_data", lPaymentData);
				lDbOrder.setAdditionalDetails(lAdditionalDetails.toString());
				List<Consignee> lConsigneeList = lDbOrder.getConsignees();
				boolean isOrderPaid = true;
				for (Consignee lConsignee : lConsigneeList) {
					List<Shipment> lShipmentList = lConsignee.getShipment();
					for (Shipment lShipment : lShipmentList) {
						if (!lShipment.getWfStage().equals("ShipmentPaid")) {
							isOrderPaid = false;
						}
					}
				}
				if (isOrderPaid) {
					lDbOrder.setWfAction("orderPaid");
				} else {
					lDbOrder.setWfAction("orderCompleted");
				}
				lResponse = lOrderService.updateAndRoute(lDbOrder);
				MailNotificationUtility.sendOrderLevelSettelmentEmail(lDbOrder, lPaymentDate,
						lPaymentAmount.optString("value"));
			} else if (lPaymentData.getBoolean("is_order_level_settlement") == true
					&& lPaymentData.getBoolean("is_fulfilment_required") == true) {
				JSONObject lAdditionalDetails = null;
				if (lDbOrder.getAdditionalDetails() != null) {
					lAdditionalDetails = new JSONObject(lDbOrder.getAdditionalDetails());
				} else {
					lAdditionalDetails = new JSONObject();
				}
				lAdditionalDetails.put("payment_data", lPaymentData);
				lDbOrder.setAdditionalDetails(lAdditionalDetails.toString());
				lDbOrder.setWfAction("orderPaid");
				lResponse = lOrderService.updateAndRoute(lDbOrder);
				MailNotificationUtility.sendOrderLevelSettelmentEmail(lDbOrder, lPaymentDate,
						lPaymentAmount.optString("value"));
			} else if (lPaymentData.getBoolean("is_order_level_settlement") == false
					&& lPaymentData.getBoolean("is_fulfilment_required") == false) {
				Shipment lDbShipment = shipmentService.getShipmentByNumber(lShipmentNumber);
				JSONObject lShipmentAdditionalDetails = null;
				if (lDbShipment.getAdditionalDetails() != null) {
					lShipmentAdditionalDetails = new JSONObject(lDbShipment.getAdditionalDetails());
				} else {
					lShipmentAdditionalDetails = new JSONObject();
				}
				lShipmentAdditionalDetails.put("payment_data", lPaymentData);
				lDbShipment.setAdditionalDetails(lShipmentAdditionalDetails.toString());
				lDbShipment.setWfAction("ShipmentPaid");
				lResponse = shipmentService.updateAndRoute(lDbShipment);
				MailNotificationUtility.sendInvoiceLevelSettelmentEmail(lDbOrder, lPaymentDate,
						lPaymentAmount.optString("value"), lDbShipment.getGemInvoiceNo());
			}
			lTransactionManager.commit();
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("Exception in servicePaymentStatus payment :: ", e);
		} finally {
			try {
				lTransactionManager.rollback();
			} catch (Exception e) {
				LOGGER.fatal("Failed to rollback transaction in servicePaymentStatus payment method", e);
			}
			if (lConnection != null) {
				try {
					lConnection.close();
					lmDataAccessObject.setConnection(null);
					lConnection = null;
				} catch (SQLException e) {
					LOGGER.fatal("Unable to close connection " + e.getMessage());
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving shipment payment  :: lResponse :: " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject transactionChargesPendingOrders(String pRequest) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering in transactionChargesPendingOrders :: transactionChargesPendingOrders :: %s", pRequest);
		JSONObject lResponse = new JSONObject();
		JSONObject lRequest = new JSONObject(pRequest);
		String lDate = lRequest.optString(LiteralConstants.ORDER_CREATION_DATE);
		Boolean lIsDateValid = false;
		StringBuilder lStartTime = new StringBuilder();
		StringBuilder lEndTime = new StringBuilder();
		try {
			lIsDateValid = DateUtility.isValidDate(lDate, WorkflowConstants.DATE_FORMAT_1);
			if (lIsDateValid) {
				lStartTime.append(lDate);
				lStartTime.append(" 23:59:59");
				/*
				 * Commented for GEMFMT-2840 lEndTime.append(lDate);
				 * lEndTime.append(" 23:59:59");
				 */
				String lOrdersPendingPayemntQuery = QueryHelper.getQueryByName("select_orders_pending_payment");
				List<String> lInputParamas = new ArrayList<>();
				lInputParamas.add(lStartTime.toString());
//				lInputParamas.add(lEndTime.toString());

				lInputParamas.add(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT);
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lOrdersPendingPayemntQuery,
						lInputParamas);
				List<String> lResult = new ArrayList<>();
				if (lDataList != null && !lDataList.isEmpty()) {
					JSONObject lDataJson = new JSONObject();
					for (HashMap<String, Object> lResultRow : lDataList) {
						lDataJson.put(LiteralConstants.CONTRACT_NUMBER,
								lResultRow.get(LiteralConstants.CONTRACT_NUMBER));
						lDataJson.put(LiteralConstants.STATUS, lResultRow.get(LiteralConstants.WFSTATUS));
						lResult.add(lDataJson.toString());
					}
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(LiteralConstants.DATA, lResult);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.ERR_NO_DATA_AVAILABLE);
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, LiteralConstants.MISSING_OR_INVALID_DATE);
			}
		} catch (Exception ex) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving transactionChargesPendingOrders :: lResponse :: %s", lResponse);
		return lResponse;
	}

	@Override
	public JSONObject orderTransactionStatus(String pContractNumber) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in orderTransactionStatus pContractNumber : %s", pContractNumber);
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lRequest = new JSONObject(pContractNumber);
			String lContractNumber = lRequest.optString(LiteralConstants.CONTRACT_NUMBER);
			if (StringUtils.isNotBlank(lContractNumber)) {
				OrderServiceImpl orderServiceImpl = new OrderServiceImpl();
				Order lDbOrder = orderServiceImpl.getOrder(lContractNumber);
				if (lDbOrder != null
						&& !lDbOrder.getWfStatus()
								.equalsIgnoreCase(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT)
						&& !lDbOrder.getWfStatus().equalsIgnoreCase(
								WorkflowConstants.GEM_CHALLAN_STATUS_WAITING_FOR_PAYMENT_CONFIRMATION)) {
					lResponse.put(LiteralConstants.IS_TRANSACTION_STATUS, true);
					lResponse.put(LiteralConstants.CONTRACT_NUMBER, lContractNumber);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				} else {
					lResponse.put(LiteralConstants.IS_TRANSACTION_STATUS, false);
					lResponse.put(LiteralConstants.CONTRACT_NUMBER, lContractNumber);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid/Missing contract number");
			}

		} catch (Exception e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in orderTransactionStatus ::  " + e1);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "Exit in orderTransactionStatus lResponse : %s", lResponse);
		return lResponse;
	}

	/* Started By 2503988 */
	public boolean checkEInvoicePresent(String pRequest) throws JSONException, SystemException {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering in checkEeckInvoicePresent to check EInvoice is Present or Not :: generateEInvoice :: %s",
				pRequest);
		JSONObject lRequest = new JSONObject(pRequest);

		String lContractNumber = lRequest.getString(WorkflowConstants.CONTRACT_NUMBER);
		String eInvoiceData = QueryHelper.getQueryByName("select_orders_EInvoice_present");
		LMDataAccessObject lAccessObject = new LMDataAccessObject();
		List<String> lQueryParamBackend = new ArrayList<>();
		lQueryParamBackend.add(lContractNumber);
		try {
			List<HashMap<String, Object>> eInvoiceResult = lAccessObject.fetchValues(eInvoiceData.toString(),
					lQueryParamBackend);
			LoggerUtility.printDebugLog(LOGGER, "eInvoiceResult %s", eInvoiceResult);

			if (CollectionUtils.isNotEmpty(eInvoiceResult)) {
				LoggerUtility.printDebugLog(LOGGER, "Record found for contract number having eInvoice exist %s",
						lContractNumber);
				HashMap<String, Object> hashMap = eInvoiceResult.get(0);
				LoggerUtility.printDebugLog(LOGGER, "eInvoiceResult %s", eInvoiceResult.get(0));

				String isEinvoiceGenerated = hashMap.get("isEinvoiceGenerated").toString();
				if (isEinvoiceGenerated.equalsIgnoreCase("true")) {
					LoggerUtility.printDebugLog(LOGGER,
							"Leaving in checkEInvoicePresent method having eInvoice exist %s", lContractNumber,
							" " + isEinvoiceGenerated);
					return Boolean.TRUE.booleanValue();
				} else {
					LoggerUtility.printDebugLog(LOGGER,
							"Leaving in checkEeckInvoicePresent method with eInvoice not exist %s", lContractNumber,
							" " + isEinvoiceGenerated);
					return Boolean.FALSE.booleanValue();
				}
			} else {
				LoggerUtility.printDebugLog(LOGGER,
						"Leaving in checkEeckInvoicePresent having eInvoiceResult is empty - no record found for contract number %s",
						lContractNumber + " ", eInvoiceResult);
				return Boolean.FALSE.booleanValue();
			}

		} catch (Exception e) {
			e.printStackTrace();
			LoggerUtility.printDebugLog(LOGGER, "Exception while Fetching the Data : %s", e);
			throw new SystemException("Exception while checkEInvoicePresent : ", e);
		}
	}

	/* START changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */
	@Override
	public JSONObject generateEInvoice(String pRequest) throws JSONException, SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in generateEInvoice :: generateEInvoice :: %s", pRequest);
		JSONObject lResponse = new JSONObject();
		//GEMPRODSUP-38667-Finance-issue start
		boolean isEInvoicePDFGenerated = false;
		JSONObject lRequest = new JSONObject(pRequest);
		String lContractNumber = lRequest.getString(WorkflowConstants.CONTRACT_NUMBER);
		BigDecimal txncharge = new BigDecimal(WorkflowConstants.GEM_ZERO).setScale(2, BigDecimal.ROUND_HALF_EVEN);
		JSONObject lAdditionalDetails = new JSONObject();
		LMDataAccessObject lmDataAccessObject1 = new LMDataAccessObject();
		String lQuery1 = QueryHelper.getQueryByName("select_einvoice_transaction_details");
		List<String> lQueryParam1 = new ArrayList<>();
		lQueryParam1.add(lContractNumber);
		List<HashMap<String, Object>> isEInvoiceAlreadyExist = lmDataAccessObject1.fetchValues(lQuery1, lQueryParam1);
		boolean isEInvoiceGeneratedFlagExist = this.checkEInvoicePresent(pRequest);
		//GEMPRODSUP-38667-Finance-issue End
		if(isEInvoiceGeneratedFlagExist || StringUtils.isNotEmpty(isEInvoiceAlreadyExist)) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Einvoice Already Exist");
			LoggerUtility.printDebugLog(LOGGER, "leaving generateEInvoice :: lResponse :: %s", lResponse);
			return lResponse;
		}
		//JSONObject lRequest = new JSONObject(pRequest);
		//GEMFMT-2863 address unicode replacement issue starts
		LoggerUtility.printDebugLog(LOGGER, "Before unicode replacement :: completeAddress :: %s", lRequest.getString("completeAddress"));
		String regex = "\\\\u[0-9A-Fa-f]{4}";
		String completeAddress = lRequest.getString("completeAddress").replaceAll(regex, "");
		LoggerUtility.printDebugLog(LOGGER, "After unicode replacement :: completeAddress :: %s", completeAddress);
		JSONObject lSellerAddress = new JSONObject(completeAddress);
		//GEMFMT-2863 address unicode replacement issue ends
		
		String lState = lSellerAddress.optString(WorkflowConstants.STATE, "");
		String lTanNumber = lRequest.getString(LiteralConstants.TAN_NUM);
		//String lContractNumber = lRequest.getString(WorkflowConstants.CONTRACT_NUMBER);
		boolean lIsTdsApplicable = StringUtils.isNotBlank(lTanNumber);
		Date lCreationDate = new Date();
		Date dateRequest = new Date();
		Long lCurrentTimeInMillSeconds = dateRequest.getTime();
		//GEMPRODSUP-16978 STart
		String lPaymentId = "";
		//GEMPRODSUP-16978 End
		String lGemReceiptNumber = null;
		try {
			IOrderService lOrderService = new OrderServiceImpl();
			Order lOrder = lOrderService.getOrder(lContractNumber);
			
			/*
			String lReceiptNumber = lOrderService.getOrderPaymentReceiptNumberforAutoEinvoice();
			Calendar now = Calendar.getInstance();
			int year = now.get(Calendar.YEAR);
			String yearInString = String.valueOf(year);
			lGemReceiptNumber = "GEM-CRJ24-" + lReceiptNumber;  */
			
			//GEMPRODSUP-16978 STart
			String lEinvoiceFromBackendQuery = QueryHelper.getQueryByName("select_orders_backend_generated");
			LMDataAccessObject lAccessObject = new LMDataAccessObject();
			List<String> lQueryParamBackend = new ArrayList<>();
			lQueryParamBackend.add(lContractNumber);
			List<HashMap<String, Object>> lBackendDataResult = lAccessObject.fetchValues(lEinvoiceFromBackendQuery.toString(), lQueryParamBackend);
			//GEMPRODSUP-16978 End
			
			//int lReceiptNumber = lOrderService.getOrderPaymentReceiptNumber();
			Calendar now = Calendar.getInstance();
			int year = now.get(Calendar.YEAR);
			String yearInString = String.valueOf(year);
			//GEMPRODSUP-16978 STart
			if(lBackendDataResult != null && !lBackendDataResult.isEmpty()) {
				//lGemReceiptNumber = lBackendDataResult.get(0).get("invoice_number").toString();
				lPaymentId = lBackendDataResult.get(0).get("payment_id").toString();
			} else {
				//lGemReceiptNumber = "GEM-" + yearInString + "-" + lReceiptNumber;
				lPaymentId = lCurrentTimeInMillSeconds.toString();
			}
			//GEMPRODSUP-16978 End
			String lFinancialYear = DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn());
			JSONObject lTransactionChargeDetails = lOrderService.getTaxPercentage(lContractNumber, lState, lIsTdsApplicable);
			String interfaceName = ConfigReader.getProperty("EINVOICE_MH_INTERFACE_NAME");
			String gemGstin = ConfigReader.getProperty("MH_GSTIN");
			String invoiveTransactionDetails = ConfigReader.getProperty("invoice_transaction_details");
			JSONObject lSellerDetails = new JSONObject(ConfigReader.getProperty("invoice_seller_details"));
			JSONObject lBuyerDetails = new JSONObject();
			String buyetGstin = lSellerAddress.optString("gstin", "-").toUpperCase();
			boolean lIsBuyerGstinMissing = false;
			lBuyerDetails.put("Gstin", buyetGstin);
			lBuyerDetails.put("LglNm", lOrder.getSeller().getOrganizationName());
			lBuyerDetails.put("TrdNm", lOrder.getSeller().getOrganizationName());
			if (!buyetGstin.equalsIgnoreCase("-") && !StringUtils.isEmpty(buyetGstin)) {
				lBuyerDetails.put("Pos", buyetGstin.substring(0, 2));
				lTransactionChargeDetails.put("stateCode", buyetGstin.substring(0, 2));
			} else {
				lIsBuyerGstinMissing = true;
				lBuyerDetails.put("Pos", buyetGstin);
				lTransactionChargeDetails.put("stateCode", buyetGstin);
			}
			lTransactionChargeDetails.put("state", lState);
			lTransactionChargeDetails.put("tanNumber", lTanNumber);
			GenerateEinvoiceHelper.buyerAddressMapper(lSellerAddress, lBuyerDetails);
			String pinCode = lSellerAddress.optString("pinCode", " ");
			if (StringUtils.isNotBlank(pinCode)) {
				lBuyerDetails.put("Pin", Integer.valueOf(pinCode));
			} else {
				lBuyerDetails.put("Pin", pinCode);
			}
			lBuyerDetails.put("Loc", lSellerAddress.optString("townCityDistrict", " "));
			if (!buyetGstin.equalsIgnoreCase("-") && !StringUtils.isEmpty(buyetGstin))
				lBuyerDetails.put("Stcd", buyetGstin.substring(0, 2));
			else
				lBuyerDetails.put("Stcd", buyetGstin);
			lBuyerDetails.put("Ph", lSellerAddress.optString("mobileNo", " "));
			lBuyerDetails.put("Em", lSellerAddress.optString("emailId", " "));
 
			JSONObject lMhInvoiceObject = new JSONObject();
			lMhInvoiceObject.put("InterfaceName", interfaceName);
			lMhInvoiceObject.put("gstin", gemGstin);
			JSONObject lTransactionDetailsJson = new JSONObject(invoiveTransactionDetails);
			JSONObject lGstinInfo = new JSONObject();
			lGstinInfo.put("Version", "1.1");
			lGstinInfo.put("TranDtls", lTransactionDetailsJson);
			lGstinInfo.put("SellerDtls", lSellerDetails);
			lGstinInfo.put("BuyerDtls", lBuyerDetails);
			String lIsNewPaymentStructure = lTransactionChargeDetails.get("is_new_payment_structure").toString()
					.equalsIgnoreCase("true") ? "true" : "false";
			String lIsTcApplicable = lTransactionChargeDetails.get("is_tc_applicable").toString().equalsIgnoreCase("true") ? "true"
					: "false";
			String lIsAmcApplicable = lTransactionChargeDetails.get("is_amc_applicable").toString().equalsIgnoreCase("true")
					? "true"
					: "false";
			BigDecimal lCGST = null;
			BigDecimal lSGST = null;
			BigDecimal lIGST = null;
			BigDecimal lTransactionCharge = null;
			BigDecimal lTotalTransactionCharge = null;
			BigDecimal lEinvoiceTotalTransactionCharge = new BigDecimal("0.00");
 
			ArrayList<JSONObject> eInvoiceItemArray = new ArrayList<>();
			if (lIsNewPaymentStructure.equalsIgnoreCase("true")) {
				JSONObject lNetTransactionDetails = lTransactionChargeDetails.optJSONObject("net_transaction_details");
				if (lIsTcApplicable.equalsIgnoreCase("true")) {
					JSONObject lOrderTcDetailsJson = lTransactionChargeDetails.optJSONObject("order_transaction_details");
					lTransactionCharge = new BigDecimal(
							lOrderTcDetailsJson.get("TRANSACTION_CHARGE").toString())
							.setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lCGST = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_CGST").toString())
							.setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lSGST = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_SGST").toString())
							.setScale(2, BigDecimal.ROUND_HALF_EVEN);
					lIGST = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_IGST").toString())
							.setScale(2, BigDecimal.ROUND_HALF_EVEN);
					if (lIsAmcApplicable.equalsIgnoreCase("true")) {
						lTotalTransactionCharge = new BigDecimal(
								lOrderTcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
								.setScale(2, BigDecimal.ROUND_HALF_EVEN);
					} else {
						if (lOrderTcDetailsJson.has("TDS_AMOUNT"))
							lTotalTransactionCharge = new BigDecimal(
									lOrderTcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
									.add(new BigDecimal(lOrderTcDetailsJson.get("TDS_AMOUNT").toString()))
									.setScale(2, BigDecimal.ROUND_HALF_EVEN);
						else
							lTotalTransactionCharge = new BigDecimal(
									lOrderTcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
									.setScale(2, BigDecimal.ROUND_HALF_EVEN);
					}
					lEinvoiceTotalTransactionCharge = lTotalTransactionCharge;
					JSONObject eInvoiceItemJson = new JSONObject();
					eInvoiceItemJson.put("SlNo", "1");
					eInvoiceItemJson.put("PrdDesc",
							"Transaction charges for Order No" + lOrder.getNumber());
					eInvoiceItemJson.put("IsServc", "Y");
					eInvoiceItemJson.put("HsnCd", "998599");
					eInvoiceItemJson.put("UnitPrice", lTransactionCharge);
					eInvoiceItemJson.put("TotAmt", lTransactionCharge);
					eInvoiceItemJson.put("AssAmt", lTransactionCharge);
					eInvoiceItemJson.put("GstRt", 18);
					eInvoiceItemJson.put("IgstAmt", lIGST);
					eInvoiceItemJson.put("CgstAmt", lCGST);
					eInvoiceItemJson.put("SgstAmt", lSGST);
					eInvoiceItemJson.put("TotItemVal", lTotalTransactionCharge);
					eInvoiceItemArray.add(eInvoiceItemJson);
				}
				if (lIsAmcApplicable.equalsIgnoreCase("true")) {
					JSONObject lSellerAmcDetailsJson = lTransactionChargeDetails.optJSONObject("seller_amc_transaction_details");
 
					JSONObject eInvoiceItemJson = new JSONObject();
					if (eInvoiceItemArray.isEmpty())
						eInvoiceItemJson.put("SlNo", "1");
					else
						eInvoiceItemJson.put("SlNo", "2");
					eInvoiceItemJson.put("PrdDesc", "AMC charges for fy"
							+ DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn()));
					eInvoiceItemJson.put("IsServc", "Y");
					eInvoiceItemJson.put("HsnCd", "998599");
					eInvoiceItemJson.put("UnitPrice",
							new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_CHARGE").toString())
									.setScale(2));
					eInvoiceItemJson.put("TotAmt",
							new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_CHARGE").toString())
									.setScale(2));
					eInvoiceItemJson.put("AssAmt",
							new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_CHARGE").toString())
									.setScale(2));
					eInvoiceItemJson.put("GstRt", 18);
					eInvoiceItemJson.put("IgstAmt",
							new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_IGST").toString())
									.setScale(2, BigDecimal.ROUND_HALF_EVEN));
					eInvoiceItemJson.put("CgstAmt",
							new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_CGST").toString())
									.setScale(2, BigDecimal.ROUND_HALF_EVEN));
					eInvoiceItemJson.put("SgstAmt",
							new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_SGST").toString())
									.setScale(2, BigDecimal.ROUND_HALF_EVEN));
					eInvoiceItemJson.put("TotItemVal",
							new BigDecimal(lSellerAmcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
									.setScale(2, BigDecimal.ROUND_HALF_EVEN));
					lEinvoiceTotalTransactionCharge = lEinvoiceTotalTransactionCharge.add(
							new BigDecimal(lSellerAmcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
									.setScale(2, BigDecimal.ROUND_HALF_EVEN));
					eInvoiceItemArray.add(eInvoiceItemJson);
				}
				JSONObject lValueDetails = new JSONObject();
				lValueDetails.put("AssVal",
						new BigDecimal(lNetTransactionDetails.get("TRANSACTION_CHARGE").toString()).setScale(2,
							BigDecimal.ROUND_HALF_EVEN));
				lValueDetails.put("CgstVal",
						new BigDecimal(lNetTransactionDetails.get("TRANSACTION_CGST").toString())
								.setScale(2, BigDecimal.ROUND_HALF_EVEN));
				lValueDetails.put("SgstVal",
						new BigDecimal(lNetTransactionDetails.get("TRANSACTION_SGST").toString())
								.setScale(2, BigDecimal.ROUND_HALF_EVEN));
				lValueDetails.put("IgstVal",
						new BigDecimal(lNetTransactionDetails.get("TRANSACTION_IGST").toString())
								.setScale(2, BigDecimal.ROUND_HALF_EVEN));
				lValueDetails.put("TotInvVal", lEinvoiceTotalTransactionCharge);
				
				//Start of GEMMISC-2905- TDS-accumulation-fix
				txncharge=new BigDecimal(lNetTransactionDetails.get("TRANSACTION_CHARGE").toString());
				
				
				final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				RevenueServiceImpl lRevenueServiceImpl = new RevenueServiceImpl();
				OrderServiceHelperImpl lOrderServiceHelperImpl = new OrderServiceHelperImpl();
				final BigDecimal lTdsThresholdLimit = new BigDecimal(ConfigReader.getProperty("TDS_THRESHOLD_LIMIT")).setScale(2,BigDecimal.ROUND_HALF_EVEN);
				BigDecimal lAccumulatedTCAmount = new BigDecimal(WorkflowConstants.GEM_ZERO);
				
				final SellerTdsDetails lSellerTdsDetails = lRevenueServiceImpl.isTdsLimitReached(lOrder.getSeller().getOrganizationId(), 
						DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn()), lmDataAccessObject,
						lOrder.getPanNumber());
				JSONObject isTdsConsideredFalseEinvoiceAdditionalDetails = lOrderServiceHelperImpl.getEinvoiceAdditionalDetailsByPanNumber(lOrder.getPanNumber(), lFinancialYear);
				Boolean isTdsConsideredTrueReached = lRevenueServiceImpl.isTDSThresholdreached(lOrder.getPanNumber(), lFinancialYear);
				
				JSONObject isSoftDeletedEinvoiceDetailsPresent = lOrderServiceHelperImpl.getSoftDeletedEinvoiceAdditionalDetails(lContractNumber);
				
				if(StringUtils.isNotBlank(lTanNumber)) {
				if(isTdsConsideredFalseEinvoiceAdditionalDetails.has("is_tds_considered") && !isTdsConsideredTrueReached ) {
					lAccumulatedTCAmount = new BigDecimal(isTdsConsideredFalseEinvoiceAdditionalDetails.optString("tc_accumulation", "0.00"));
					lAccumulatedTCAmount = lAccumulatedTCAmount.add(txncharge).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					
					if (lAccumulatedTCAmount.compareTo(lTdsThresholdLimit) == 0
							|| lAccumulatedTCAmount.compareTo(lTdsThresholdLimit) > 0) {
						lAdditionalDetails.put("base_tc_amount", txncharge);
						lAdditionalDetails.put("tc_accumulation", lAccumulatedTCAmount);
						lAdditionalDetails.put("is_tds_considered", true);
						lAdditionalDetails.put("is_tds_threshold_passed", true);
						
					}else {
						lAdditionalDetails.put("base_tc_amount", txncharge);
						lAdditionalDetails.put("tc_accumulation", lAccumulatedTCAmount);
						lAdditionalDetails.put("is_tds_considered", false);
					}
				} else if (isTdsConsideredFalseEinvoiceAdditionalDetails.has("is_tds_considered") && isTdsConsideredTrueReached){
					lAccumulatedTCAmount = txncharge.setScale(2, BigDecimal.ROUND_HALF_EVEN);
					
					lAdditionalDetails.put("base_tc_amount", txncharge);
					lAdditionalDetails.put("tc_accumulation", lAccumulatedTCAmount);
					lAdditionalDetails.put("is_tds_considered", true);
					
					if(isSoftDeletedEinvoiceDetailsPresent.has("ADDITIONAL_DETAILS")) {
						lAdditionalDetails = new JSONObject(isSoftDeletedEinvoiceDetailsPresent.optString("ADDITIONAL_DETAILS"));
					}
					
				} else if (!(boolean)lSellerTdsDetails.getIsTdsLimitReached()){
					
					lAccumulatedTCAmount = lRevenueServiceImpl.getAccumulatedAmount(lmDataAccessObject, lOrder.getPanNumber(),
							lFinancialYear, WorkflowConstants.TDS_PAYMENT_STATUS_PENDING,
										WorkflowConstants.TDS_PAYMENT_STATUS_SUCCESS, "1");
					lAccumulatedTCAmount = lAccumulatedTCAmount.add(txncharge).setScale(2, BigDecimal.ROUND_HALF_EVEN);
					
					if(lSellerTdsDetails.getId() == null) {
						if (lAccumulatedTCAmount.compareTo(lTdsThresholdLimit) == 0
								|| lAccumulatedTCAmount.compareTo(lTdsThresholdLimit) > 0) {
							lAdditionalDetails.put("base_tc_amount", txncharge);
							lAdditionalDetails.put("tc_accumulation", lAccumulatedTCAmount);
							lAdditionalDetails.put("is_tds_considered", true);
							lAdditionalDetails.put("is_tds_threshold_passed", true);
							
						}else {
							lAdditionalDetails.put("base_tc_amount", txncharge);
							lAdditionalDetails.put("tc_accumulation", lAccumulatedTCAmount);
							lAdditionalDetails.put("is_tds_considered", false);
						}
					}
					if (isTdsConsideredTrueReached) {
						lAdditionalDetails.put("base_tc_amount", txncharge);
						lAdditionalDetails.put("tc_accumulation", txncharge);
						lAdditionalDetails.put("is_tds_considered", true);
						lAdditionalDetails.remove("is_tds_threshold_passed");
					}
				} else {
					lAdditionalDetails.put("base_tc_amount", txncharge);
					lAdditionalDetails.put("tc_accumulation", txncharge);
					lAdditionalDetails.put("is_tds_considered", true);
				}
				lAdditionalDetails.put("pannumber", lOrder.getPanNumber());
				lAdditionalDetails.put("tannumber", lTanNumber);
				} else {
					lAdditionalDetails.put("tannumber", lTanNumber);
				}
				//End of GEMMISC-2905-TDS-accumulation-fix
				
				//this.updateTransactionEinvoiceAdditionalDetails(lContractNumber, "tc_accumulation", lNetTransactionDetails.get("TRANSACTION_CHARGE").toString());
				
				/*
				 * int lReceiptNumber = lOrderService.getOrderPaymentReceiptNumber(); Calendar
				 * now = Calendar.getInstance(); int year = now.get(Calendar.YEAR); String
				 * yearInString = String.valueOf(year); lGemReceiptNumber = "GEM-" +
				 * yearInString + "-" + lReceiptNumber;
				 */
				//Start bug Counter changes
				//int lReceiptNumber = lOrderService.getOrderPaymentReceiptNumber();
				if(lBackendDataResult != null && !lBackendDataResult.isEmpty()) {
					lGemReceiptNumber = lBackendDataResult.get(0).get("invoice_number").toString();
				} else {
					synchronized (this) {
					int lReceiptNumber = lOrderService.getOrderPaymentReceiptNumber();
					lGemReceiptNumber = "GEM-" + yearInString + "-" + lReceiptNumber;
					}
				}
				//End bug Counter changes
				
				JSONObject lDocDetails = new JSONObject();
				lDocDetails.put("Typ", "INV");
				lDocDetails.put("No", lGemReceiptNumber);
				SimpleDateFormat lParser = new SimpleDateFormat("EEE MMM d HH:mm:ss zzz yyyy");
				Date lDateCreationDate = lParser.parse(lCreationDate.toString());
				SimpleDateFormat lFormatter = new SimpleDateFormat("dd/MM/yyyy");
				String lCreationFormattedDate = lFormatter.format(lDateCreationDate);
				lDocDetails.put("Dt", lCreationFormattedDate);
 
				lGstinInfo.put("ItemList", eInvoiceItemArray);
				lGstinInfo.put("ValDtls", lValueDetails);
				lGstinInfo.put("DocDtls", lDocDetails);
				lMhInvoiceObject.put("gstn_info", lGstinInfo);
			} else if (lIsNewPaymentStructure.equalsIgnoreCase("false")) {
				SimpleDateFormat lParser = new SimpleDateFormat("EEE MMM d HH:mm:ss zzz yyyy");
				Date lDateCreationDate = lParser.parse(lCreationDate.toString());
				SimpleDateFormat lFormatter = new SimpleDateFormat("dd/MM/yyyy");
				String lCreationFormattedDate = lFormatter.format(lDateCreationDate);
				
				//Start bug Counter changes
				//int lReceiptNumber = lOrderService.getOrderPaymentReceiptNumber();
				if(lBackendDataResult != null && !lBackendDataResult.isEmpty()) {
					lGemReceiptNumber = lBackendDataResult.get(0).get("invoice_number").toString();
				} else {
					synchronized (this) {
					int lReceiptNumber = lOrderService.getOrderPaymentReceiptNumber();
					lGemReceiptNumber = "GEM-" + yearInString + "-" + lReceiptNumber;
					}
				}
				//End bug Counter changes
				
				JSONObject lDocDetails = new JSONObject();
				lDocDetails.put("Typ", "INV");
				lDocDetails.put("No", lGemReceiptNumber);
				lDocDetails.put("Dt", lCreationFormattedDate);
				lGstinInfo.put("ItemList", eInvoiceItemArray);
				lGstinInfo.put("DocDtls", lDocDetails);
				lMhInvoiceObject.put("gstn_info", lGstinInfo);
 			}
			String lAckNo = null;
			String lAckDate = null;
			String lIrnNo = null;
			String lStatus = LiteralConstants.FAILURE;
			String lSignedQRCode = null;
			String lEinvoiceStatus = null;
			JSONObject responseJson = new JSONObject();
			String responseCode = WorkflowConstants.SUCCESS;
			String responseMessage = null;
			if (!lIsBuyerGstinMissing) {
				IUtlityWS iUtlityWS = new UtilityWsImpl();		
				
				//GEMPRODSUP-16978 STart
				if(!(lBackendDataResult != null && !lBackendDataResult.isEmpty())) {
					//GEMPRODSUP-38667-Finance-issue start.
					synchronized (this) {
						Map<String, Object> responseMap = iUtlityWS.retrieveClientResponse(lMhInvoiceObject,
								responseCode, responseMessage);
						if (null != responseMap) {
							responseJson = responseMap.containsKey(WorkflowConstants.RESPONSE)
									? (JSONObject) responseMap.get(WorkflowConstants.RESPONSE)
									: responseJson;
						}
					}
					LoggerUtility.printDebugLog(LOGGER, "Entering in MH Response Because no backend invoice is there ");
					//GEMPRODSUP-38667-Finance-issue end.
				}
				//GEMPRODSUP-16978 End
				
				
//				try {
//					File f = new File("C:\\Users\\2605988\\git\\gem-fulfillment-api\\file.json");
//					if (f.exists()) {
//						InputStream is = new FileInputStream("C:\\Users\\2605988\\git\\gem-fulfillment-api\\file.json");
//						String jsonTxt = IOUtils.toString(is, "UTF-8");
//						responseJson = new JSONObject(jsonTxt);
//					}
//				} catch (Exception e) {
//				}
				 
				
 
				if (responseJson != null && responseJson.has("Irn")) {
					lIrnNo = responseJson.getString("Irn");
					lAckNo = responseJson.getString("AckNo");
					lAckDate = responseJson.getString("AckDt");
					lEinvoiceStatus = responseJson.getString("Status");
					lSignedQRCode = responseJson.getString("SignedQRCode");
					lStatus = LiteralConstants.SUCCESS;
				}
			}
			
			//start changes GEMMISC-2905
			//this.updateTransactionEinvoiceAdditionalDetails(lContractNumber, "pannumber", lOrder.getPanNumber());
			//this.updateTransactionEinvoiceAdditionalDetails(lContractNumber, "is_tds_considered", "false");
			
			
			//end changes GEMMISC-2905
			//GEMPRODSUP-38667-Finance-issue start
			synchronized (this) {
				if(!isEInvoiceGeneratedFlagExist && !StringUtils.isNotEmpty(isEInvoiceAlreadyExist))
					isEInvoicePDFGenerated = this.generateEInvoicePDF(lTransactionChargeDetails, lSellerDetails, lSellerAddress, lOrder, lCreationDate, lGemReceiptNumber, lTanNumber, responseJson, lPaymentId);
				
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				//Start bug Counter changes
				String lQuery = QueryHelper.getQueryByName("select_einvoice_transaction_details");
				List<String> lQueryParam = new ArrayList<>();
				lQueryParam.add(lOrder.getNumber());
				List<HashMap<String, Object>> isEInvoiceAlreadyPresent = lmDataAccessObject.fetchValues(lQuery, lQueryParam);
				//End bug Counter changes
				if (isEInvoicePDFGenerated && !StringUtils.isNotEmpty(isEInvoiceAlreadyPresent)) {
					this.insertNewTransactionEinvoiceData(lPaymentId, lContractNumber, lmDataAccessObject, lCreationDate,
							lSellerDetails.toString(), lSellerAddress.toString(), lTransactionChargeDetails.toString(),
							lMhInvoiceObject.toString(), responseJson.toString(), lAckNo, lAckDate, lIrnNo, lStatus, lEinvoiceStatus,
							lSignedQRCode, lFinancialYear, lGemReceiptNumber,lAdditionalDetails);
						this.updateOrderAdditionalDetails(lOrder, "isEinvoiceGenerated", true);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "E-invoice generated successfully");
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error ocured while creating Einvoice");
				}
			}
			//GEMPRODSUP-38667-Finance-issue end.
 
		} catch (Exception ex) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving generateEInvoice :: lResponse :: %s", lResponse);
		return lResponse;
	}
	
	
	public JSONObject insertNewTransactionEinvoiceData(final String pPaymentId, final String pContractNumber,
			final LMDataAccessObject pLMDataAccessObject,final Date pCreationDate, final String pSellerDetails, final String pBuyerDetails,
				final String pTransactionChargeDetails, final String pEinvoiceRequest, final String pEinvoiceResponse,
				final String pAckNo, final String pAckDate, final String pIrnNo, final String pStatus, final String pEInvoiceStatus,
				final String pSignedQR, final String pFinancialYear, final String lGemReceiptNumber, JSONObject lAdditionalDetails) throws JSONException, SystemException {
		
			LoggerUtility.printDebugLog(LOGGER, "Entering in insertNewTransactionEinvoiceData : pOrder : %s",
					pContractNumber);
			final JSONObject lResponse = new JSONObject();
			try {
				final String lTransactionEinvoiceQuery = QueryHelper.getQueryByName("insert_einvoice_new");
				final List<Object> lQueryParams = new ArrayList<>();
				lQueryParams.add(pPaymentId);
				lQueryParams.add(pContractNumber);
				lQueryParams.add(WorkflowConstants.EMPTY_STRING);
				lQueryParams.add(pCreationDate);
				lQueryParams.add(pSellerDetails);
				lQueryParams.add(pBuyerDetails);
				lQueryParams.add(pTransactionChargeDetails);
				lQueryParams.add(pEinvoiceRequest);
				lQueryParams.add(pEinvoiceResponse);
				lQueryParams.add(pAckNo);
				lQueryParams.add(pAckDate);
				lQueryParams.add(pIrnNo);
				lQueryParams.add(pEInvoiceStatus);
				lQueryParams.add(pStatus);
				lQueryParams.add(pSignedQR);
				lQueryParams.add(pFinancialYear);
				lQueryParams.add(lGemReceiptNumber);
				lQueryParams.add(lAdditionalDetails.toString());
				//end changes 2905
				final int lResult = pLMDataAccessObject.executeUpdate(lTransactionEinvoiceQuery, lQueryParams);
				if (lResult == 0) {
					throw new SystemException("Unable to insert Transaction E-invoice details : " + pContractNumber);
				}
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			} catch (SystemException | SQLException e) {
				LOGGER.fatal("Exception in insertTransactionEinvoiceData : ", e);
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				throw new SystemException("Exception while insertTransactionEinvoiceData : ", e);
			}
			LoggerUtility.printDebugLog(LOGGER,
					"Leaving insertNewTransactionEinvoiceData : insertNewTransactionEinvoiceData : %s", pContractNumber);
			return lResponse;
		}
	
	
	public JSONObject insertNewTransactionEinvoice(final String pPaymentId, final String pContractNumber,
			final LMDataAccessObject pLMDataAccessObject, final Date pCreationDate, final String pSellerDetails,
			final String pBuyerDetails, final String pTransactionChargeDetails, final String pEinvoiceRequest,
			final String pEinvoiceResponse, final String pAckNo, final String pAckDate, final String pIrnNo,
			final String pStatus, final String pEInvoiceStatus, final String pSignedQR, final String pFinancialYear,
			final String lGemReceiptNumber) throws JSONException, SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in insertNewTransactionEinvoiceData : pOrder : %s",
				pContractNumber);
		final JSONObject lResponse = new JSONObject();
		try {
			final String lTransactionEinvoiceQuery = QueryHelper.getQueryByName("insert_einvoice_new");
			final List<Object> lQueryParams = new ArrayList<>();
			lQueryParams.add(pPaymentId);
			lQueryParams.add(pContractNumber);
			lQueryParams.add(WorkflowConstants.EMPTY_STRING);
			lQueryParams.add(pCreationDate);
			lQueryParams.add(pSellerDetails);
			lQueryParams.add(pBuyerDetails);
			lQueryParams.add(pTransactionChargeDetails);
			lQueryParams.add(pEinvoiceRequest);
			lQueryParams.add(pEinvoiceResponse);
			lQueryParams.add(pAckNo);
			lQueryParams.add(pAckDate);
			lQueryParams.add(pIrnNo);
			lQueryParams.add(pEInvoiceStatus);
			lQueryParams.add(pStatus);
			lQueryParams.add(pSignedQR);
			lQueryParams.add(pFinancialYear);
			lQueryParams.add(lGemReceiptNumber);
			final int lResult = pLMDataAccessObject.executeUpdate(lTransactionEinvoiceQuery, lQueryParams);
			if (lResult == 0) {
				throw new SystemException("Unable to insert Transaction E-invoice details : " + pContractNumber);
			}
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
		} catch (SystemException | SQLException e) {
			LOGGER.fatal("Exception in insertTransactionEinvoiceData : ", e);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			throw new SystemException("Exception while insertTransactionEinvoiceData : ", e);
		}
		LoggerUtility.printDebugLog(LOGGER,
				"Leaving insertNewTransactionEinvoiceData : insertNewTransactionEinvoiceData : %s", pContractNumber);
		return lResponse;
	}

	public boolean generateEInvoicePDF(JSONObject pTransactionChargesDetails, JSONObject pSellerDetails,
			JSONObject pBuyerDetails, Order pOrder, Date pCreationDate, String pGemReceiptNumber, String pTanNo,
			JSONObject pMhResonse, String pPaymentId) throws JSONException, SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in generateEInvoice :: generateEInvoice :: %s",
				pOrder.getNumber());
		boolean lResult = false;
		try {
			String lIsNewPaymentStructure = pTransactionChargesDetails.get("is_new_payment_structure").toString()
					.equalsIgnoreCase("true") ? "true" : "false";
			String lIsTcApplicable = pTransactionChargesDetails.get("is_tc_applicable").toString()
					.equalsIgnoreCase("true") ? "true" : "false";
			String lIsAmcApplicable = pTransactionChargesDetails.get("is_amc_applicable").toString()
					.equalsIgnoreCase("true") ? "true" : "false";
			String lGemReceiptNumber = pGemReceiptNumber;
			String lIsTdsApplicable = pTransactionChargesDetails.get("is_tds_applicable").toString()
					.equalsIgnoreCase("true") ? "true" : "false";
			BigDecimal lTdsAmount = lIsTdsApplicable.equalsIgnoreCase("true")
					? new BigDecimal(pTransactionChargesDetails.optString("TDS_AMOUNT"))
					: null;
			String lTanNumber = pTanNo;
			String lIrnNumber = "";
			String lAckNumber = "";
			String lAckDate = "";
			String lQrCode = "";
			String lIsEinvoiceApplicable = "false";

			JSONObject invoiceTemplateJson = new JSONObject();
			if (pMhResonse != null) {
				if (StringUtils.isNotBlank(pMhResonse.optString("Irn"))) {
					lIrnNumber = pMhResonse.optString("Irn");
					lIsEinvoiceApplicable = "true";
				}
				if (StringUtils.isNotBlank(pMhResonse.optString("AckNo"))) {
					lAckNumber = pMhResonse.optString("AckNo");
				}
				if (StringUtils.isNotBlank(pMhResonse.optString("AckDt"))) {
					Date lAckDatePattern = StringUtils.getDateFromString(pMhResonse.optString("AckDt"),
							"yyyy-MM-dd HH:mm:ss");
					SimpleDateFormat lFormatter = new SimpleDateFormat(WorkflowConstants.DATE_PATTERN);
					lAckDate = lFormatter.format(lAckDatePattern);
				}
			}
			if (StringUtils.isNotBlank(pMhResonse.optString("SignedQRCode"))) {
				lQrCode = pMhResonse.optString("SignedQRCode");
				String lQRCodeFilePathString = null;
				StringBuilder lQRCodeText = new StringBuilder();
				lQRCodeText.append(lQrCode);
				String lPdfstorepath = ConfigReader.getProperty(LiteralConstants.NAS_QR_CODE_STORAGE_PATH);
				String basePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
				int lYear = Calendar.getInstance().get(Calendar.YEAR);
				String lQRCodeFileStoragePath = basePath + lYear + lPdfstorepath;
				String lQRCodeFileName = pPaymentId;
				String lQRCodeFileType = LiteralConstants.FILE_TYPE_PNG;
				StringBuilder lQRCodeFilePath = new StringBuilder();
				lQRCodeFilePath.append(lQRCodeFileStoragePath);
				lQRCodeFilePath.append(lYear);
				lQRCodeFilePath.append(File.separator);
				lQRCodeFilePath.append(LiteralConstants.EINVOICE);
				lQRCodeFilePath.append(File.separator);
				lQRCodeFilePath.append(lQRCodeFileName);
				lQRCodeFilePath.append(File.separator);
				File lQRCodeDirPath = new File(lQRCodeFilePath.toString());
				if (!lQRCodeDirPath.exists())
					lQRCodeDirPath.mkdirs();
				lQRCodeFilePath.append(lQRCodeFileName);
				lQRCodeFilePath.append(".");
				lQRCodeFilePath.append(lQRCodeFileType);
				lQRCodeFilePathString = "file:" + File.separator + File.separator + lQRCodeFilePath.toString();
				File lQRCodeFile = new File(lQRCodeFilePath.toString());
				QRCodeUtility.createQRImage(lQRCodeFile, lQRCodeText.toString(), 250, lQRCodeFileType);
				// QRCode end
				// add QRCode in invoiceTemplate JSON
				invoiceTemplateJson.put(LiteralConstants.QR_CODE_PATH,
						lQRCodeFilePathString != null ? lQRCodeFilePathString : "");
			}
			Calendar calendar = new GregorianCalendar();
			SimpleDateFormat lCreationDateFormat = new SimpleDateFormat("EEE MMM dd HH:mm:ss z yyyy");
			calendar.setTime(lCreationDateFormat.parse(pCreationDate.toString()));
			String year = String.valueOf(calendar.get(Calendar.YEAR));
			String month = String.valueOf(calendar.get(Calendar.MONTH) + 1);
			String day = String.valueOf(calendar.get(Calendar.DATE));
			String lInvoiceTemplatePath = ConfigReader.getProperty(LiteralConstants.EINVOICE_TEMPLATE_PATH);
			String lPdfstorepath = ConfigReader.getProperty(LiteralConstants.NAS_EINVOICE_STORAGE_PATH);
			String basePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
			String lInvoiceStoragePath = basePath + year + lPdfstorepath;
			lInvoiceStoragePath = lInvoiceStoragePath + year + File.separator + month + File.separator + day
					+ File.separator;
			BigDecimal lHundread = new BigDecimal(100);
			BigDecimal lPercentageCharge = null;
			BigDecimal lPercentageCGST = null;
			BigDecimal lPercentageSGST = null;
			BigDecimal lPercentageIGST = null;
			BigDecimal lPercentageCESS = null;
			BigDecimal lCGST = null;
			BigDecimal lSGST = null;
			BigDecimal lIGST = null;
			BigDecimal lCESS = null;
			BigDecimal lTransactionCharge = null;
			BigDecimal lRoundOffdiff = null;
			BigDecimal lTotalTransactionCharge = null;
			BigDecimal lGrandTotal = new BigDecimal("0.00");
			BigDecimal lNetTransactionCharge = new BigDecimal(
					pTransactionChargesDetails.get("net_payable_amount").toString())
					.setScale(2, BigDecimal.ROUND_HALF_EVEN);
			if (lIsNewPaymentStructure.equalsIgnoreCase("false")) {
				lPercentageCharge = new BigDecimal(pTransactionChargesDetails.get("PERCENTAGE_CHARGE").toString())
						.multiply(lHundread).setScale(2);
				lPercentageCGST = new BigDecimal(pTransactionChargesDetails.get("PERCENTAGE_CSGT").toString())
						.multiply(lHundread).setScale(2);
				lPercentageSGST = new BigDecimal(pTransactionChargesDetails.get("PERCENTAGE_SGST").toString())
						.multiply(lHundread).setScale(2);
				lPercentageIGST = new BigDecimal(pTransactionChargesDetails.get("PERCENTAGE_IGST").toString())
						.multiply(lHundread).setScale(2);
				lPercentageCESS = new BigDecimal(pTransactionChargesDetails.get("PERCENTAGE_CESS").toString())
						.multiply(lHundread).setScale(2);
				lTransactionCharge = new BigDecimal(pTransactionChargesDetails.get("TRANSACTION_CHARGE").toString())
						.setScale(2, BigDecimal.ROUND_HALF_EVEN);
				
				lCGST = new BigDecimal(pTransactionChargesDetails.get("TRANSACTION_CGST").toString()).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				lSGST = new BigDecimal(pTransactionChargesDetails.get("TRANSACTION_SGST").toString()).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				lIGST = new BigDecimal(pTransactionChargesDetails.get("TRANSACTION_IGST").toString()).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				lCESS = new BigDecimal(pTransactionChargesDetails.get("TRANSACTION_CESS").toString()).setScale(2,
						BigDecimal.ROUND_HALF_EVEN);
				lTotalTransactionCharge = lNetTransactionCharge;
				lGrandTotal = lTotalTransactionCharge;

			} else if (lIsNewPaymentStructure.equalsIgnoreCase("true")) {
				if (lIsTcApplicable.equalsIgnoreCase("true")) {
					JSONObject lOrderTcDetailsJson = pTransactionChargesDetails
							.getJSONObject("order_transaction_details");
					lPercentageCharge = new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_CHARGE").toString())
							.multiply(lHundread).setScale(2);
					lPercentageCGST = new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_CSGT").toString())
							.multiply(lHundread).setScale(2);
					lPercentageSGST = new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_SGST").toString())
							.multiply(lHundread).setScale(2);
					lPercentageIGST = new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_IGST").toString())
							.multiply(lHundread).setScale(2);
					lPercentageCESS = new BigDecimal(lOrderTcDetailsJson.get("PERCENTAGE_CESS").toString())
							.multiply(lHundread).setScale(2);
					lTransactionCharge = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_CHARGE").toString())
							.setScale(2, BigDecimal.ROUND_HALF_EVEN);
					
					lCGST = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_CGST").toString()).setScale(2,
							BigDecimal.ROUND_HALF_EVEN);
					lSGST = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_SGST").toString()).setScale(2,
							BigDecimal.ROUND_HALF_EVEN);
					lIGST = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_IGST").toString()).setScale(2,
							BigDecimal.ROUND_HALF_EVEN);
					lCESS = new BigDecimal(lOrderTcDetailsJson.get("TRANSACTION_CESS").toString()).setScale(2,
							BigDecimal.ROUND_HALF_EVEN);
					if (lIsAmcApplicable.equalsIgnoreCase("true")) {
						lTotalTransactionCharge = new BigDecimal(
								lOrderTcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
								.setScale(2, BigDecimal.ROUND_HALF_EVEN);
					} else {
						if (lOrderTcDetailsJson.has("TDS_AMOUNT")) {
							lTotalTransactionCharge = new BigDecimal(
									lOrderTcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
									.add(new BigDecimal(lOrderTcDetailsJson.get("TDS_AMOUNT").toString()))
									.setScale(2, BigDecimal.ROUND_HALF_EVEN);
						} else {
							lTotalTransactionCharge = new BigDecimal(
									lOrderTcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
									.setScale(2, BigDecimal.ROUND_HALF_EVEN);
						}
					}
					lGrandTotal = lTotalTransactionCharge;
				}
				if (lIsAmcApplicable.equalsIgnoreCase("true")) {
					JSONObject lSellerAmcDetailsJson = pTransactionChargesDetails
							.getJSONObject("seller_amc_transaction_details");
					JSONObject lSellerAmcTc = new JSONObject();
					lSellerAmcTc.put("percentageCGST",
							new BigDecimal(lSellerAmcDetailsJson.get("PERCENTAGE_CSGT").toString()).multiply(lHundread)
									.setScale(2));
					lSellerAmcTc.put("percentageSGST",
							new BigDecimal(lSellerAmcDetailsJson.get("PERCENTAGE_SGST").toString()).multiply(lHundread)
									.setScale(2));
					lSellerAmcTc.put("percentageIGST",
							new BigDecimal(lSellerAmcDetailsJson.get("PERCENTAGE_IGST").toString()).multiply(lHundread)
									.setScale(2));
					lSellerAmcTc.put("percentageCESS",
							new BigDecimal(lSellerAmcDetailsJson.get("PERCENTAGE_CESS").toString()).multiply(lHundread)
									.setScale(2));
					lSellerAmcTc.put("CGST", new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_CGST").toString())
							.setScale(2, BigDecimal.ROUND_HALF_EVEN));
					lSellerAmcTc.put("SGST", new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_SGST").toString())
							.setScale(2, BigDecimal.ROUND_HALF_EVEN));
					lSellerAmcTc.put("IGST", new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_IGST").toString())
							.setScale(2, BigDecimal.ROUND_HALF_EVEN));
					lSellerAmcTc.put("CESS", new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_CESS").toString())
							.setScale(2, BigDecimal.ROUND_HALF_EVEN));
					lSellerAmcTc.put("percentageCharge",
							new BigDecimal(lSellerAmcDetailsJson.get("PERCENTAGE_CHARGE").toString())
									.multiply(lHundread).setScale(2));
					lSellerAmcTc.put("amountWithoutTax",
							new BigDecimal(lSellerAmcDetailsJson.get("TRANSACTION_CHARGE").toString()).setScale(2));
					lSellerAmcTc.put("totalTc",
							new BigDecimal(lSellerAmcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString()).setScale(2,
									BigDecimal.ROUND_HALF_EVEN));
					invoiceTemplateJson.put("sellerAmcTc", lSellerAmcTc);
					lGrandTotal = lGrandTotal
							.add(new BigDecimal(lSellerAmcDetailsJson.get("TOTAL_TRANSACTION_CHARGE").toString())
									.setScale(2, BigDecimal.ROUND_HALF_EVEN));
				}
			}
			JSONObject billingAddress = new JSONObject();
			if (pBuyerDetails != null && pBuyerDetails.toString().equalsIgnoreCase("-1")) {
				billingAddress.put("address", pOrder.getSeller().getAddress());
				billingAddress.put("city", pOrder.getSeller().getCity());
				billingAddress.put("zip", pOrder.getSeller().getZip());
				billingAddress.put("state", pOrder.getSeller().getState());
				billingAddress.put("country", pOrder.getSeller().getCountry());
				billingAddress.put("mobile", pOrder.getSeller().getMobile());
				billingAddress.put("email", pOrder.getSeller().getEmail());
				billingAddress.put("gstin", pOrder.getSeller().getGSTIN());
				billingAddress.put("name", pOrder.getSeller().getOrganizationName());
			} else {
				JSONObject lJsonSellerAddress = pBuyerDetails;
				StringBuilder address = new StringBuilder();
				String flatDoorBlock = lJsonSellerAddress.optString("flatDoorBlock", WorkflowConstants.EMPTY_STRING);
				if (org.apache.commons.lang.StringUtils.isNotBlank(flatDoorBlock)) {
					address.append(flatDoorBlock).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
				}
				String building = lJsonSellerAddress.optString("building", WorkflowConstants.EMPTY_STRING);
				if (org.apache.commons.lang.StringUtils.isNotBlank(building)) {
					address.append(building).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
				}
				String roadStreetPost = lJsonSellerAddress.optString("roadStreetPost", WorkflowConstants.EMPTY_STRING);
				if (org.apache.commons.lang.StringUtils.isNotBlank(roadStreetPost)) {
					address.append(roadStreetPost).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
				}
				String areaLocality = lJsonSellerAddress.optString("areaLocality", WorkflowConstants.EMPTY_STRING);
				if (org.apache.commons.lang.StringUtils.isNotBlank(areaLocality)) {
					address.append(areaLocality).append(WorkflowConstants.COMMA).append(WorkflowConstants.SPACE);
				}
				billingAddress.put("address", address);
				billingAddress.put("city", lJsonSellerAddress.optString("townCityDistrict", " "));
				billingAddress.put("zip", lJsonSellerAddress.optString("pinCode", " "));
				billingAddress.put("state", lJsonSellerAddress.optString("state", " "));
				billingAddress.put("country", lJsonSellerAddress.optString("country", " "));
				billingAddress.put("mobile", lJsonSellerAddress.optString("mobileNo", " "));
				billingAddress.put("email", lJsonSellerAddress.optString("emailId", " "));
				billingAddress.put("gstin", lJsonSellerAddress.optString("gstin", "-"));
				billingAddress.put("name", pOrder.getSeller().getOrganizationName());
			}

			String lInvoiceDatelInvoiceDate = "";
			// LocalDateTime invoiceDate = LocalDateTime.parse("2024-03-31T17:10:10");
			LocalDateTime invoiceDate = LocalDateTime.parse(LocalDateTime.now().toString());
			DateTimeFormatter IFormateDate = DateTimeFormatter.ofPattern("dd-MMM-yyyy");
			lInvoiceDatelInvoiceDate = invoiceDate.format(IFormateDate).toString();
			LoggerUtility.printDebugLog(LOGGER, "Invoice Date :: lAckDate :: %s", lInvoiceDatelInvoiceDate);

			String lDecodingPanNumber = EncryptionUtility.doBase64Decode(AESUtility.doDecrypt(pOrder.getPanNumber(),
					ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY)));
			invoiceTemplateJson.put("isNewPaymentStructure", lIsNewPaymentStructure);
			invoiceTemplateJson.put("isTcApplicable", lIsTcApplicable);
			invoiceTemplateJson.put("isAmcApplicable", lIsAmcApplicable);
			invoiceTemplateJson.put("isTdsApplicable", lIsTdsApplicable);
			invoiceTemplateJson.put("tdsAmount", lTdsAmount);
			invoiceTemplateJson.put("gemImageLogoPath", ConfigReader.getProperty("GemLogoPath"));
			invoiceTemplateJson.put("akamLogoPath", ConfigReader.getProperty("AkamLogoPath"));
			invoiceTemplateJson.put("invoiceNumber", lGemReceiptNumber);
			invoiceTemplateJson.put("contractNumber", pOrder.getContract().getNumber());
			invoiceTemplateJson.put("challanNumber", "");
			invoiceTemplateJson.put("oemSubscriptionDetailsId", "");
			invoiceTemplateJson.put("orderTotalValue", pOrder.getTotal().getValue());
			invoiceTemplateJson.put("invoiceDate", lInvoiceDatelInvoiceDate);
			invoiceTemplateJson.put(WorkflowConstants.BILLING_ADDRESS, billingAddress);
			invoiceTemplateJson.put("amountWithoutTax", lTransactionCharge);
			invoiceTemplateJson.put("percentageCharge", lPercentageCharge);
			invoiceTemplateJson.put("percentageCGST", lPercentageCGST);
			invoiceTemplateJson.put("percentageIGST", lPercentageIGST);
			invoiceTemplateJson.put("percentageSGST", lPercentageSGST);
			invoiceTemplateJson.put("percentageCESS", lPercentageCESS);
			invoiceTemplateJson.put("CGST", lCGST);
			invoiceTemplateJson.put("IGST", lIGST);
			invoiceTemplateJson.put("SGST", lSGST);
			invoiceTemplateJson.put("CESS", lCESS);
			invoiceTemplateJson.put("totalTc", lTotalTransactionCharge);
			invoiceTemplateJson.put(LiteralConstants.TOTAL_AMOUNT, lNetTransactionCharge);
			invoiceTemplateJson.put("amc_fy", DateUtility.getFinancialYearFromDateWithoutDate(pOrder.getCreateOn()));
			invoiceTemplateJson.put("isEinvoiceApplicable", lIsEinvoiceApplicable);
			invoiceTemplateJson.put("ackNo", lAckNumber);
			invoiceTemplateJson.put("irnNo", lIrnNumber);
			invoiceTemplateJson.put("ackDate", lAckDate);
			invoiceTemplateJson.put("grandTotal", lGrandTotal);
			invoiceTemplateJson.put("is_oem_invoice", Boolean.FALSE.toString());
			invoiceTemplateJson.put("tan_number", lTanNumber);
			invoiceTemplateJson.put("pan_number", lDecodingPanNumber);
			invoiceTemplateJson.put("state_code", pTransactionChargesDetails.getString("stateCode"));
			invoiceTemplateJson.put("state", pTransactionChargesDetails.getString("state"));
			LoggerUtility.printDebugLog(LOGGER, "invoiceTemplateJson : %s", invoiceTemplateJson);
			Map<String, Object> rootMap = new HashMap<>();
			rootMap.put("invoiceTemplate", invoiceTemplateJson);

			String lTemplateContent = FileUtility.applyTemplate(lInvoiceTemplatePath, "Einvoice", rootMap);
			lResult = FileUtility.generatePDF(lTemplateContent, lInvoiceStoragePath, pPaymentId + ".pdf");
		} catch (Exception e) {
			throw new SystemException("923", e);
		}
		return lResult;

	}

	public void updateOrderAdditionalDetails(final Order pOrder, final String pKey, final Boolean pValue)
			throws SystemException {
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			JSONObject lOrderAdditionalDetails = (pOrder.getAdditionalDetails() != null && !StringUtils.isEmpty(pOrder.getAdditionalDetails()))
					? new JSONObject(pOrder.getAdditionalDetails())
					: new JSONObject();
			lOrderAdditionalDetails.put(pKey, pValue);
			String lUpdateQueryForAdditionalDetails = QueryHelper.getQueryByName("update_order_additional_details");
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(lOrderAdditionalDetails.toString());
			lQueryParams.add(pOrder.getNumber());
			int lRowUpdated = lmDataAccessObject.executeUpdate(lUpdateQueryForAdditionalDetails, lQueryParams);
			if (lRowUpdated == 0) {
				throw new SystemException("Unable to update order additional details : " + pOrder.getNumber());
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in updateOrderAdditionalDetails : ", e);
			throw new SystemException("Unable to update order additional details", e);
		}
	}

	@Override
	public Response einvoicePdfDwonload(String pContractNumber) {
		ResponseBuilder lResponse;
		if (pContractNumber != null) {
			try {
				IOrderService lIOrderService = new OrderServiceImpl();
				Order lOrder = lIOrderService.getOrderOrNull(pContractNumber);
				if (lOrder != null) {
					String lPercentageQuery = "select DATE_FORMAT(CREATION_DATE,'%d-%b-%Y') as CREATION_DATE, PAYMENT_ID FROM transaction_einvoice where CONTRACT_NUMBER = ?;";
					LMDataAccessObject lAccessObject = new LMDataAccessObject();
					List<String> lQueryParam = new ArrayList<>();
					lQueryParam.add(pContractNumber);
					List<HashMap<String, Object>> lPercentageQueryResult = lAccessObject.fetchValues(lPercentageQuery,
							lQueryParam);

					// START changes for invoice_backend -->
					String lEinvoiceFromBackendQuery = QueryHelper.getQueryByName("select_orders_backend_generated");
					LMDataAccessObject lAccessObject2 = new LMDataAccessObject();
					List<String> lQueryParamBackend = new ArrayList<>();
					lQueryParamBackend.add(lOrder.getContract().getNumber());
					List<HashMap<String, Object>> lBackendDataResult = lAccessObject2
							.fetchValues(lEinvoiceFromBackendQuery.toString(), lQueryParamBackend);

					// END changes for invoice_backend -->
					if (lPercentageQueryResult != null && !lPercentageQueryResult.isEmpty()) {
						String lPaymentId = lPercentageQueryResult.get(0).get("PAYMENT_ID").toString();
						String lCreationDate = lPercentageQueryResult.get(0).get("CREATION_DATE").toString();
						SimpleDateFormat lCreationDateFormat = new SimpleDateFormat(WorkflowConstants.DATE_PATTERN);
						Date lDateCreationDate = lCreationDateFormat.parse(lCreationDate);
						Calendar calendar = new GregorianCalendar();
						calendar.setTime(lDateCreationDate);
//							String year = String.valueOf(calendar.get(Calendar.YEAR));
//							String month = String.valueOf(calendar.get(Calendar.MONTH) + 1);
//							String day = String.valueOf(calendar.get(Calendar.DAY_OF_MONTH));
						String year = "";
						String month = "";
						String day = "";
						String lPdfstorepathBackend = ConfigReader
								.getProperty("NAS_PAYMENT_CHARGE_INVOICE_STORAGE_PATH_BACKEND");
						String lPdfstorepath = ConfigReader.getProperty(LiteralConstants.NAS_EINVOICE_STORAGE_PATH);
						String basePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
						String nasPdfFilePath = "";
						if (lBackendDataResult != null && !lBackendDataResult.isEmpty()) {
							String lNewPaymentId = lBackendDataResult.get(0).get("payment_id").toString();
							month = "5";
							day = "11";
							year = "2024";
							String lInvoiceStoragePath = basePath + year + lPdfstorepathBackend;
							nasPdfFilePath = lInvoiceStoragePath + File.separator + year + File.separator + month
									+ File.separator + day + File.separator + lNewPaymentId + ".pdf";

						} else {
							year = String.valueOf(calendar.get(Calendar.YEAR));
							month = String.valueOf(calendar.get(Calendar.MONTH) + 1);
							day = String.valueOf(calendar.get(Calendar.DAY_OF_MONTH));
							String lInvoiceStoragePath = basePath + year + lPdfstorepath;
							nasPdfFilePath = lInvoiceStoragePath + File.separator + year + File.separator + month
									+ File.separator + day + File.separator + lPaymentId + ".pdf";

						}

						File pdfFileNas = new File(nasPdfFilePath);

						lResponse = Response.ok((Object) pdfFileNas);
						lResponse.header("Content-Disposition", "attachment; " + pdfFileNas);
						return lResponse.build();
					}
				}
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in einvoicePdfDwonload :: ", syex);
				lResponse = Response.serverError();
				return lResponse.build();
			} catch (Exception ex) {
				LOGGER.fatal("Exception in einvoicePdfDwonload :: ", ex);
				lResponse = Response.serverError();
				return lResponse.build();
			}
		}
		lResponse = Response.serverError();
		return lResponse.build();
	}
	/* END changes for GenerateAutoEinvoice-CRON - GEMPRODSUP-11897 */

	/* Start changes for GEMPRODSUP-RP */
	@Override
	public JSONObject getAddressAfterEinvoice(String pRequest) throws JSONException {

		LoggerUtility.printDebugLog(LOGGER, "Entering in getAddressAfterEinvoice pRequestData : %s", pRequest);
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequest);
			final String lContractNumber = lRequest.optString("contractNumber");
			if (StringUtils.isNotBlank(lContractNumber)) {
				final String lSelectOrderQuery = QueryHelper.getQueryByName("select_address_transaction_einvoice");
				final List<String> lInputParam = new ArrayList<>();
				lInputParam.add(lContractNumber);
				final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				final List<HashMap<String, Object>> lSelectQueryResult = lmDataAccessObject
						.fetchValues(lSelectOrderQuery, lInputParam);
				if (lSelectQueryResult != null) {
					String lBuyerDetails = lSelectQueryResult.get(0).get("BUYER_DETAILS").toString();
					String lTransactionDetails = lSelectQueryResult.get(0).get("TRANSACTION_DETAILS").toString();
					JSONObject lbuyerDetailsJson = new JSONObject(lBuyerDetails);
					JSONObject lTransactionDetailsJson = new JSONObject(lTransactionDetails);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put("address", lBuyerDetails);
					lResponse.put("tanNumber", lTransactionDetailsJson.optString("tanNumber"));
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid/Missing challan no");
			}

		} catch (Exception e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getAddressAfterEinvoice ::  ", e1);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving getAddressAfterEinvoice pRequestData : %s", pRequest);
		return lResponse;

	}
	/* END changes for GEMPRODSUP-RP */

	/**
	 * GEMPRODSUP-16353-Revenue Policy (Pending Chages) Admin - Start
	 */
	public JSONObject getTransactionEinvoiceDetails(String pInputDetails) throws SystemException {
		JSONObject response = new JSONObject();
		JSONObject inputObj = null;
		JSONArray filterObj = null;

		StringBuilder lQueryCountEinvoiceTransaction = new StringBuilder(
				"SELECT contract_number, totalValue, createOn, JSON_VALUE(additional_details, '$.isEinvoiceGenerated') from `order` where CASE WHEN JSON_VALID(additional_details) THEN JSON_EXTRACT(additional_details, '$.isEinvoiceGenerated')=TRUE ELSE null END");
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		if (pInputDetails != null) {
			try {
				String start = "0";
				String noOfRec = "20000";
				String startDate = "";
				String endDate = "";
				inputObj = new JSONObject(pInputDetails);
				filterObj = inputObj.getJSONArray("filters");
				if (filterObj.length() > 0) {
					JSONObject jsonObj = filterObj.getJSONObject(0);
					startDate = jsonObj.getString("startDate");
					endDate = jsonObj.getString("endDate");
					String columnname = jsonObj.getString("columnname");
					startDate = startDate + (" 00:00:00");
					endDate = endDate + (" 23:59:59");
				}

				if (inputObj.has("start")) {
					start = String.valueOf(inputObj.getInt("start"));
				}

				if (inputObj.has("noofRecords") && inputObj.getInt("noofRecords") > 0) {
					noOfRec = String.valueOf(inputObj.getInt("noofRecords"));
				}

				if (LOGGER.isDebugEnabled())
					LOGGER.debug("OrderCountQuery =" + lQueryCountEinvoiceTransaction.toString());
				StringBuilder lStrQueryPaymentData = new StringBuilder(); 
//				String lStrQueryPaymentData = "";

			 lStrQueryPaymentData.append("SELECT A.contract_number,A.totalValue,A.createOn,E.ACK_NO,E.ACK_DATE,E.IRN_NO,JSON_EXTRACT(e.buyer_details, '$.gstin') as GSTIN, "
				  + " B.organization_id,B.organization_name,B.seller_GSTIN,B.seller_state,"
				  + " E.INVOICE_NUMBER,E.CREATION_DATE,E.TRANSACTION_DETAILS, E.SELLER_DETAILS, E.EINVOICE_RESPONSE_DATA"
				  + " from ( " +lQueryCountEinvoiceTransaction +") A " 
				  + " INNER JOIN seller B ON A.contract_number = B.contract_number " 
				  + " INNER JOIN transaction_einvoice E ON A.contract_number = E.contract_number WHERE "
				  + " E.CREATION_DATE>= ? AND E.CREATION_DATE<= ? ");
			 
				List lParamList = new ArrayList();
				lParamList.add(startDate); 
				lParamList.add(endDate);
				 
				List<HashMap<String, Object>> listResult = lmDataAccessObject
						.fetchValues(lStrQueryPaymentData.toString(), lParamList);
				JSONArray lOrderData = new JSONArray();
				if (StringUtils.isNotEmpty(listResult)) {
					listResult.forEach(item -> {
						String lContractNumber = (String) item.get("contract_number");
						String lOrganizationId = (String) item.get("organization_id");
						String lOrganizationName = (String) item.get("organization_name");
						String lSellerGstin = (item.get("GSTIN") !=null) ? (String)item.get("GSTIN") : " ";
						String lSellerState = (String) item.get("seller_state");
						String lContractAmount = (String) item.get("totalValue");
						Date lDateRequestDate = (Date) item.get("createOn");
						String lRequestDate = StringUtils.getDateAsString(lDateRequestDate);
						/* String lSellerGstin = null; */
						String lTransactionCharges = null;
						String lParcentageCharges = null;
						String lCgst = null;
						String lSgst = null;
						String lIgst = null;
						String lTanNumber = null;
						String tds_Amt = null;
						String amc_Amt = null;
						String amc_CGST = null;
						String amc_IGST = null;
						String amc_SGST = null;
						String payable_Amt = null;
						String gst_Response = "";
						try {
							if (item.get("TRANSACTION_DETAILS") != null) {
								JSONObject lTransactionDetailsObject = new JSONObject(
										item.get("TRANSACTION_DETAILS").toString());
								if (lTransactionDetailsObject.get("is_tds_applicable").toString().equals("true")) {
									tds_Amt = lTransactionDetailsObject.getString("TDS_AMOUNT");
								}

								if (lTransactionDetailsObject.get("is_amc_applicable").toString().equals("true")) {
									if (lTransactionDetailsObject.toString()
											.contains("seller_amc_transaction_details")) {
										JSONObject seller_amc_TransactionObject = new JSONObject(
												lTransactionDetailsObject.get("seller_amc_transaction_details")
														.toString());
										amc_Amt = seller_amc_TransactionObject.getString("TRANSACTION_CHARGE");
										amc_CGST = seller_amc_TransactionObject.getString("TRANSACTION_CGST");
										amc_IGST = seller_amc_TransactionObject.getString("TRANSACTION_IGST");
										amc_SGST = seller_amc_TransactionObject.getString("TRANSACTION_SGST");
									}
								}
								if (lTransactionDetailsObject.get("is_tc_applicable").toString().equals("true")) {
									if (lTransactionDetailsObject.toString().contains("order_transaction_details")) {
										JSONObject seller_tc_TransactionObject = new JSONObject(
												lTransactionDetailsObject.get("order_transaction_details").toString());
										lTransactionCharges = seller_tc_TransactionObject
												.getString("TRANSACTION_CHARGE");
										lCgst = seller_tc_TransactionObject.getString("TRANSACTION_CGST");
										lIgst = seller_tc_TransactionObject.getString("TRANSACTION_IGST");
										lSgst = seller_tc_TransactionObject.getString("TRANSACTION_SGST");
									} else {
										lTransactionCharges = lTransactionDetailsObject.getString("TRANSACTION_CHARGE");
										lCgst = lTransactionDetailsObject.getString("TRANSACTION_CGST");
										lIgst = lTransactionDetailsObject.getString("TRANSACTION_IGST");
										lSgst = lTransactionDetailsObject.getString("TRANSACTION_SGST");
									}
								}

								gst_Response = (String) item.get("EINVOICE_RESPONSE_DATA");
								payable_Amt = lTransactionDetailsObject.getString("net_payable_amount");
								lParcentageCharges = lTransactionDetailsObject.getString("PERCENTAGE_CHARGE");
								if (lTransactionDetailsObject.has("tanNumber")
										&& lTransactionDetailsObject.getString("tanNumber") != null)
									lTanNumber = lTransactionDetailsObject.getString("tanNumber");
							}
							
							/*
							 * if(item.get("BUYER_DETAILS")!=null) { JSONObject sellerDetailsObject=new
							 * JSONObject(item.get("BUYER_DETAILS").toString()); lSellerGstin
							 * =sellerDetailsObject.getString("gstin"); }
							 */
							 
						} catch (JSONException e1) {
							LOGGER.fatal("Error while TRANSACTION_DETAILS adding to jsonarray", e1);
						}
						Date lDateEinvoice = (Date) item.get("CREATION_DATE");
						SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");
						String lEinvoiceDate = dateFormat.format(lDateEinvoice);
						String lInvoiceNumber = (String) item.get("INVOICE_NUMBER");
						String lInvoiceReferenceNumber = (String) item.get(LiteralConstants.IRN_NO);
						String lAckNo = (String) item.get(LiteralConstants.ACK_NO);
						Date lAckDate = (Date) item.get(LiteralConstants.ACK_DATE);

						JSONObject lData = new JSONObject();
						try {
							lData.put(WorkflowConstants.DB_CONTRACT_NUMBER, lContractNumber);
							lData.put("organization_id", lOrganizationId);
							lData.put("organization_name", lOrganizationName);
							lData.put("seller_GSTIN", lSellerGstin);
							lData.put("seller_state", lSellerState);
							lData.put("REQUEST_DATE", lRequestDate);
							lData.put("contract_total_value", lContractAmount);
							lData.put("Amount", lTransactionCharges);
							lData.put("ParcentageCharges", lParcentageCharges);
							lData.put("CGST", lCgst);
							lData.put("SGST", lSgst);
							lData.put("IGST", lIgst);
							lData.put("EInvoice_number", lInvoiceNumber);
							lData.put("EInvoiceDate", lEinvoiceDate);
							lData.put(LiteralConstants.IRN_NO, lInvoiceReferenceNumber);
							lData.put(LiteralConstants.ACK_NO, lAckNo);
							lData.put(LiteralConstants.ACK_DATE, lAckDate);
							lData.put(LiteralConstants.TAN_NO, lTanNumber);
							lData.put("TDS_Amount", tds_Amt);
							lData.put("AMC_Amount", amc_Amt);
							lData.put("AMC_CGST", amc_CGST);
							lData.put("AMC_IGST", amc_IGST);
							lData.put("AMC_SGST", amc_SGST);
							lData.put("gstResponse", gst_Response);
							lData.put("payable_Amount", payable_Amt);
							lData.put("EInvoice_url", ConfigReader.getProperty("FulfilmentBaseURL")
									+ "fds?einvoice_contract_number=" + lContractNumber);
							lData.put("PaymentRecipt_url", ConfigReader.getProperty("FulfilmentBaseURL")
									+ "fds?contractNumber=" + lContractNumber);

							lOrderData.put(lData);
						} catch (Exception e) {
							LOGGER.fatal("Error while adding data to jsonarray", e);
						}
					});
					response.put(LiteralConstants.DATA, lOrderData);
					response.put("totalNoOfRecords", listResult.size());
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
			// }
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("leaving getTransactionPaymentDetails :: response :: ");
			}

		}
		return response;
	}

	/**
	 * GEMPRODSUP-16353-Revenue Policy (Pending Chages) Admin - Start
	 */
		
	
	/**
	 * GEMFMT-2837 - Dashboard for Pending invoices for Service Orders - Start
	 * 
	 * @throws SystemException
	 */
	
	public JSONObject getPendingInvoiceData(String arxUserId) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering in checkEeckInvoicePresent to check EInvoice is Present or Not :: generateEInvoice :: %s",
				arxUserId);
		JSONObject response = new JSONObject();
		String lArxUserId;
		JSONArray lOrderArray = new JSONArray();
		JSONObject lDataJson = new JSONObject();
		Date today = new Date(); 
		// Create a date 30 days from today
		Calendar cal = Calendar.getInstance();
		cal.setTime(today);
		cal.add(Calendar.DAY_OF_YEAR, 30);
		Date dateAfter30Days = cal.getTime();
		LMDataAccessObject lAccessObject = new LMDataAccessObject();
		try {
			JSONObject lRequest = new JSONObject(arxUserId);
			lArxUserId = lRequest.getString(WorkflowConstants.ARX_USER_ID);
			String pendingInvoiceData = QueryHelper.getQueryByName("select_orders_Pending_Invoice_Data");
			List<String> lQueryParamBackend = new ArrayList<>();
			SimpleDateFormat dateFormatter = new SimpleDateFormat("yyyy-MM-dd");
			lQueryParamBackend.add(lArxUserId);
			List<HashMap<String, Object>> pendingInvoiceResult = lAccessObject
					.fetchValues(pendingInvoiceData.toString(), lQueryParamBackend);
			LoggerUtility.printDebugLog(LOGGER, "eInvoiceResult %s", pendingInvoiceResult);
			if (StringUtils.isNotEmpty(pendingInvoiceResult)) {
				for (int i = 0; i <= pendingInvoiceResult.size()-1; i++) {
					BigDecimal invoice_RaisedAmt = BigDecimal.ZERO;
					BigDecimal pending_Amt = BigDecimal.ZERO;
					if(pendingInvoiceResult.get(i).get("Contract Number")!=null) {
						String contract_number = (String) pendingInvoiceResult.get(i).get("Contract Number");
						String billingCycle = (String) pendingInvoiceResult.get(i).get("Billing Cycle");
						String purchaseMode = (String) pendingInvoiceResult.get(i).get("Purchase Mode");
						String orderStatus = (String) pendingInvoiceResult.get(i).get("Order Status");
						Date contract_end_date = (Date) pendingInvoiceResult.get(i).get("Contract End Date");
						Date contract_creation_date = (Date) pendingInvoiceResult.get(i).get("Contract Creation Date");
						Date contract_start_date = (Date) pendingInvoiceResult.get(i).get("Contract Start Date");
						BigDecimal contract_Amount = new BigDecimal(pendingInvoiceResult.get(i).get("Total Contract Value").toString());
						invoice_RaisedAmt = new BigDecimal(pendingInvoiceResult.get(i).get("Invoice Raised Amount").toString());
						pending_Amt = new BigDecimal(pendingInvoiceResult.get(i).get("Pending Invoice Amount").toString());
						JSONObject data = new JSONObject();
						try {
							data.put("Contract_Number", contract_number);
							data.put("Purchase_Mode", purchaseMode);
							if(contract_creation_date == null) {
								data.put("Contract_Creation_Date", " ");
							}else {
								data.put("Contract_Creation_Date", dateFormatter.format(contract_creation_date));
							}
							if(contract_start_date == null) {
								data.put("Contract_Start_Date", " ");
							}else {
								data.put("Contract_Start_Date", dateFormatter.format(contract_start_date));
							}
							if(contract_end_date == null) {
								data.put("Contract_End_Date", " ");
							}else {
								data.put("Contract_End_Date", dateFormatter.format(contract_end_date));
							}
							if(billingCycle == null) {
								data.put("Billing_Cycle", " ");
							}else {
								data.put("Billing_Cycle", billingCycle);
							}
							data.put("Total_Contract_Value", contract_Amount);
							data.put("Invoice_Raised_Amount", invoice_RaisedAmt);
							data.put("Pending_Invoice_Amount", pending_Amt);
							data.put("Invoice_Status", orderStatus);
							
							/*if(contract_Amount == invoice_RaisedAmt) {
								data.put("Invoice_Status", "No Action Required");
							} else if (contract_end_date != null && (!contract_end_date.before(today) && !contract_end_date.after(dateAfter30Days))) {
							    // contractEndDate is within the next 30 days
								data.put("Invoice_Status", "Action Required");
							} else if (contract_end_date != null && contract_end_date.before(today)) {
							    // contractEndDate is already past
								data.put("Invoice_Status", "Need Urgent Attention");
							} else {
								data.put("Invoice_Status", "Review Required");
							}*/							
							lOrderArray.put(data);
						} catch (JSONException e) {
							LOGGER.info("Error while adding data to jsonarray", e);
						}
					}
				}
				lDataJson.put("invoice_details", lOrderArray);
				response.put("data", lDataJson);
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			} else {
				LoggerUtility.printDebugLog(LOGGER, "No Order Found : %s", arxUserId);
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


	public JSONObject getPendingInvoiceDataByContract(String contract_number) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering in checkEeckInvoicePresent to check EInvoice is Present or Not :: generateEInvoice :: %s",
				contract_number);
		JSONObject response = new JSONObject();
		String lcontract_number;
		JSONArray lOrderArray = new JSONArray();
		JSONObject lDataJson = new JSONObject();
		Date today = new Date(); 
		// Create a date 30 days from today
		Calendar cal = Calendar.getInstance();
		cal.setTime(today);
		cal.add(Calendar.DAY_OF_YEAR, 30);
		Date dateAfter30Days = cal.getTime();
		LMDataAccessObject lAccessObject = new LMDataAccessObject();
		try {
			JSONObject lRequest = new JSONObject(contract_number);
			lcontract_number = lRequest.getString(WorkflowConstants.CONTRACT_NUMBER);
			String pendingInvoiceData = QueryHelper.getQueryByName("select_orders_Invoice_Data");
			List<String> lQueryParamBackend = new ArrayList<>();
			SimpleDateFormat dateFormatter = new SimpleDateFormat("yyyy-MM-dd");
			lQueryParamBackend.add(lcontract_number);
			List<HashMap<String, Object>> pendingInvoiceResult = lAccessObject
					.fetchValues(pendingInvoiceData.toString(), lQueryParamBackend);
			LoggerUtility.printDebugLog(LOGGER, "eInvoiceResult %s", pendingInvoiceResult);
			if (StringUtils.isNotEmpty(pendingInvoiceResult)) {
				for (int i = 0; i <= pendingInvoiceResult.size()-1; i++) {
					BigDecimal invoice_RaisedAmt = BigDecimal.ZERO;
					BigDecimal pending_Amt = BigDecimal.ZERO;
					if(pendingInvoiceResult.get(i).get("Contract Number")!=null) {
						String contractNumber = (String) pendingInvoiceResult.get(i).get("Contract Number");
						String billingCycle = (String) pendingInvoiceResult.get(i).get("Billing Cycle");
						String purchaseMode = (String) pendingInvoiceResult.get(i).get("Purchase Mode");
						String orderStatus = (String) pendingInvoiceResult.get(i).get("Order Status");
						Date contract_end_date = (Date) pendingInvoiceResult.get(i).get("Contract End Date");
						//Date contract_creation_date = (Date) pendingInvoiceResult.get(i).get("Contract Creation Date");
						Date contract_start_date = (Date) pendingInvoiceResult.get(i).get("Contract Start Date");
						BigDecimal contract_Amount = new BigDecimal(pendingInvoiceResult.get(i).get("Total Contract Value").toString());
						invoice_RaisedAmt = new BigDecimal(pendingInvoiceResult.get(i).get("Invoice Raised Amount").toString());
						pending_Amt = new BigDecimal(pendingInvoiceResult.get(i).get("Pending Invoice Amount").toString());
						JSONObject data = new JSONObject();
						try {
							data.put("Contract_Number", contractNumber);
							data.put("Purchase_Mode", purchaseMode);
							if(contract_start_date == null) {
								data.put("Contract_Start_Date", " ");
							}else {
								data.put("Contract_Start_Date", dateFormatter.format(contract_start_date));
							}
							if(contract_end_date == null) {
								data.put("Contract_End_Date", " ");
							}else {
								data.put("Contract_End_Date", dateFormatter.format(contract_end_date));
							}
							if(billingCycle == null) {
								data.put("Billing_Cycle", " ");
							}else {
								data.put("Billing_Cycle", billingCycle);
							}
							data.put("Total_Contract_Value", contract_Amount);
							data.put("Invoice_Raised_Amount", invoice_RaisedAmt);
							data.put("Pending_Invoice_Amount", pending_Amt);
							data.put("Invoice_Status", orderStatus);
							
							/*if(contract_Amount == invoice_RaisedAmt) {
								data.put("Invoice_Status", "No Action Required");
							} else if (contract_end_date != null && (!contract_end_date.before(today) && !contract_end_date.after(dateAfter30Days))) {
							    // contractEndDate is within the next 30 days
								data.put("Invoice_Status", "Action Required");
							} else if (contract_end_date != null && contract_end_date.before(today)) {
							    // contractEndDate is already past
								data.put("Invoice_Status", "Need Urgent Attention");
							} else {
								data.put("Invoice_Status", "Review Required");
							}*/							
							lOrderArray.put(data);
						} catch (JSONException e) {
							LOGGER.info("Error while adding data to jsonarray", e);
						}
					}
				}
				lDataJson.put("invoice_details", lOrderArray);
				response.put("data", lDataJson);
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			} else {
				LoggerUtility.printDebugLog(LOGGER, "No Order Found : %s", contract_number);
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
	//END changes for GEMFMT-2837
	/**
	 * Method used to delete Temp data from Transaction_Einvoice table
	 * 
	 * @param contractNumber
	 */
	public void deleteTransactionEInvoiceData(String contractNumber) {
		LoggerUtility.printDebugLog(LOGGER, " Entering in deleteTransactionEInvoiceData ");
		String eInvoiceData;
		try {
			eInvoiceData = QueryHelper.getQueryByName("delete_temp_insert_einvoice_data");
			LMDataAccessObject lAccessObject = new LMDataAccessObject();
			List<String> lQueryParamBackend = new ArrayList<>();
			lQueryParamBackend.add(contractNumber);
			lAccessObject.executeUpdate(eInvoiceData.toString(), lQueryParamBackend);
			LoggerUtility.printDebugLog(LOGGER, " Leaving in deleteTransactionEInvoiceData ");
		} catch (Exception ex) {
			LoggerUtility.printDebugLog(LOGGER,
					"Exception Occured while delete Transaction EInvoice Data :: lResponse :: %s", ex);
		}
	}

	/**
	 * Methos to update transaction Einvoice Data
	 * 
	 * @param pContractNumber
	 * @param pSellerDetails
	 * @param pBuyerDetails
	 * @param pTransactionChargeDetails
	 * @param pEinvoiceRequest
	 */
	/* START changes for GEMFMT-2866 GST Einvoice Re-development */
	public JSONObject updateTransactionEinvoiceData(final String pContractNumber, final String pSellerDetails,final String pBuyerDetails, 
			 final String pEinvoiceRequest, final String plFinancialYear) throws JSONException, SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in UpdateNewTransactionEinvoiceData : pOrder : %s",
				pContractNumber);
		final JSONObject lResponse = new JSONObject();
		try {
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			final String lTransactionEinvoiceQuery = QueryHelper.getQueryByName("update_einvoice_data");
			final List<Object> lQueryParams = new ArrayList<>();
			lQueryParams.add(pSellerDetails);
			lQueryParams.add(pBuyerDetails);
			lQueryParams.add(pEinvoiceRequest);
			lQueryParams.add(plFinancialYear);
			lQueryParams.add(pContractNumber);
			final int lResult = lmDataAccessObject.executeUpdate(lTransactionEinvoiceQuery, lQueryParams);
			if (lResult == 0) {
				throw new SystemException("Unable to Update Transaction E-invoice details : " + pContractNumber);
			}
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
		} catch (SystemException | SQLException e) {
			LOGGER.fatal("Exception in UpdateTransactionEinvoiceData : ", e);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			throw new SystemException("Exception while UpdateTransactionEinvoiceData : ", e);
		}
		LoggerUtility.printDebugLog(LOGGER,
				"Leaving UpdateTransactionEinvoiceData : UpdateNewTransactionEinvoiceData : %s", pContractNumber);
		return lResponse;
	}
	
	public JSONObject updateTransactionEinvoiceMHResponse(final String pContractNumber, final String pEinvoiceResponse, final String pAckNo, 
			final String pAckDate, final String pIrnNo, final String pStatus, final String pEInvoiceStatus, final String pSignedQR) throws JSONException, SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateTransactionEinvoiceMHResponse : pOrder : %s",
				pContractNumber);
		final JSONObject lResponse = new JSONObject();
		try {
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			final String lTransactionEinvoiceQuery = QueryHelper.getQueryByName("update_einvoice_gst_response");
			final List<Object> lQueryParams = new ArrayList<>();
			lQueryParams.add(pEinvoiceResponse);
			lQueryParams.add(pAckNo);
			lQueryParams.add(pAckDate);
			lQueryParams.add(pIrnNo);
			lQueryParams.add(pStatus);
			lQueryParams.add(pEInvoiceStatus);
			lQueryParams.add(pSignedQR);
			lQueryParams.add(pContractNumber);
			final int lResult = lmDataAccessObject.executeUpdate(lTransactionEinvoiceQuery, lQueryParams);
			if (lResult == 0) {
				throw new SystemException("Unable to Update Transaction E-invoice details : " + pContractNumber);
			}
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
		} catch (SystemException | SQLException e) {
			LOGGER.fatal("Exception in updateTransactionEinvoiceMHResponse : ", e);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			throw new SystemException("Exception while updateTransactionEinvoiceMHResponse : ", e);
		}
		LoggerUtility.printDebugLog(LOGGER,
				"Leaving UpdateTransactionEinvoiceData : updateTransactionEinvoiceMHResponse : %s", pContractNumber);
		return lResponse;
	}
	
	public void updateTransactionEinvoiceAdditionalDetails(final String lContractNumber, final String pKey, final Boolean pValue)
			throws SystemException {
		try {
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			String lQuery = QueryHelper.getQueryByName("select_einvoice_additional_details_by_contract_no");
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(lContractNumber);
			List<HashMap<String, Object>> iDataList = lmDataAccessObject.fetchValues(lQuery, lQueryParam);
			
			
			JSONObject lEinvoiceAdditionalDetails = iDataList.get(0).get("ADDITIONAL_DETAILS") != null
					? new JSONObject(iDataList.get(0).get("ADDITIONAL_DETAILS").toString())
					: new JSONObject();
			lEinvoiceAdditionalDetails.put(pKey, pValue);
			String lUpdateQueryForAdditionalDetails = QueryHelper.getQueryByName("update_einvoice_additional_details");
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(lEinvoiceAdditionalDetails.toString());
			lQueryParams.add(lContractNumber);
			int lRowUpdated = lmDataAccessObject.executeUpdate(lUpdateQueryForAdditionalDetails, lQueryParams);
			if (lRowUpdated == 0) {
				throw new SystemException("Unable to update transaction einvoice additional details : " + lContractNumber);
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in updateTransactionEinvoiceAdditionalDetails : ", e);
			throw new SystemException("Unable to update transaction einvoice additional details", e);
		}
	}

	/*
	 * @Override public JSONObject getBGSellerChallanDetailsImpl(String
	 * pOrderDetails) { // TODO Auto-generated method stub return null; }
	 */
	
	public JSONObject insertNewTransactionEinvoiceData1(final String pPaymentId, final String pContractNumber,
			final Date pCreationDate, final String lGemReceiptNumber, final JSONObject lAdditionalDetails, final JSONObject lTransactionalDetails) throws JSONException, SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in insertNewTransactionEinvoiceData1 : pOrder : %s",
				pContractNumber);
		final JSONObject lResponse = new JSONObject();
		LMDataAccessObject pLMDataAccessObject = new LMDataAccessObject();
		try {
			final String lTransactionEinvoiceQuery = QueryHelper.getQueryByName("insert_einvoice_InvoiceNo");
			final List<Object> lQueryParams = new ArrayList<>();
			lQueryParams.add(pPaymentId);
			lQueryParams.add(pContractNumber);
			lQueryParams.add(pCreationDate);
			lQueryParams.add(lGemReceiptNumber);
			lQueryParams.add(lAdditionalDetails.toString());
			lQueryParams.add(lTransactionalDetails.toString());
			final int lResult = pLMDataAccessObject.executeUpdate(lTransactionEinvoiceQuery, lQueryParams);
			if (lResult == 0) {
				throw new SystemException("Unable to insert invioce no deatils in Transaction E-invoice : " + pContractNumber);
			}
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
		} catch (SystemException | SQLException e) {
			LOGGER.fatal("Exception in insertNewTransactionEinvoiceData1 : ", e);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			throw new SystemException("Exception while insertNewTransactionEinvoiceData1 : ", e);
		}
		LoggerUtility.printDebugLog(LOGGER,
				"Leaving insertNewTransactionEinvoiceData1 : insertNewTransactionEinvoiceData1 : %s", pContractNumber);
		return lResponse;
	}
	
	public JSONObject getEinvoiceAdditionalDetails(final String pContractNumber) throws JSONException, SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getEinvoiceAdditionalDetails : pOrder : %s",
				pContractNumber);
		JSONObject lEinvoiceAdditionalDetails = new JSONObject();
		try {
			boolean additionDetailsKeyValue = false; 
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			String lQuery = QueryHelper.getQueryByName("select_einvoice_additional_details_by_contract_no");
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(pContractNumber);
			List<HashMap<String, Object>> iDataList = lmDataAccessObject.fetchValues(lQuery, lQueryParam);
			
			if (StringUtils.isNotEmpty(iDataList)) {
			
			lEinvoiceAdditionalDetails = iDataList.get(0).get("ADDITIONAL_DETAILS") != null
					? new JSONObject(iDataList.get(0).get("ADDITIONAL_DETAILS").toString())
					: new JSONObject();
			}
			return lEinvoiceAdditionalDetails ;
		} catch (Exception e) {
			LOGGER.fatal("Exception in getEinvoiceAdditionalDetails : ", e);
			throw new SystemException("Unable to Get transaction einvoice additional details", e);
		}
	}
	
	@Override
	public JSONObject getGstinstatus(String doctype, String docnum, String docdate) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering in statusGstinCheck: doctype : " + doctype + " docnum : " + docnum + " docdate : " + docdate);
		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(doctype) && StringUtils.isNotBlank(docnum) && StringUtils.isNotBlank(docdate)) {
			try {
				String interfaceName = ConfigReader.getProperty("STATUS_API_MH_INTERFACE_NAME");
				JSONObject lMhdocdetails = new JSONObject();
				lMhdocdetails.put("InterfaceName", interfaceName);
				lMhdocdetails.put("doctype", doctype);
				lMhdocdetails.put("docnum", docnum);
				lMhdocdetails.put("docdate", docdate);
				String responseCode = WorkflowConstants.SUCCESS;
				String responseMessage = null;
				JSONObject responseJson = new JSONObject();
				IUtlityWS iUtlityWS = new UtilityWsImpl();
				Map<String, Object> responseMap = iUtlityWS.retrieveClientResponse(lMhdocdetails, responseCode,
						responseMessage);
				if (responseMap != null) {
					responseJson = responseMap.containsKey(WorkflowConstants.RESPONSE)
							? (JSONObject) responseMap.get(WorkflowConstants.RESPONSE)
							: responseJson;
					lResponse.put(LiteralConstants.DATA, responseJson);
					lResponse.put(WorkflowConstants.RESPONSE_CODE,
							WorkflowConstants.SUCCESS);
					
				}			
				else {
					  
					  lResponse.put(WorkflowConstants.RESPONSE_CODE,
								WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
								"Didn't received irn detils from MH");
					  
				  }	
			} catch (Exception e) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			}
		}
		return lResponse;
	}
	/* END changes for GEMFMT-2866*/
	
	//start changes GEMMISC-2905
			public void updateTransactionEinvoiceAdditionalDetails(final String lContractNumber, final String pKey, final boolean pValue)
					throws SystemException {
				try {
					LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
					String lQuery = QueryHelper.getQueryByName("select_einvoice_additional_details_by_contract_no");
					List<String> lQueryParam = new ArrayList<>();
					lQueryParam.add(lContractNumber);
					List<HashMap<String, Object>> iDataList = lmDataAccessObject.fetchValues(lQuery, lQueryParam);
					
					
					JSONObject lEinvoiceAdditionalDetails = iDataList.get(0).get("ADDITIONAL_DETAILS") != null
							? new JSONObject(iDataList.get(0).get("ADDITIONAL_DETAILS").toString())
							: new JSONObject();
					lEinvoiceAdditionalDetails.put(pKey, pValue);
					String lUpdateQueryForAdditionalDetails = QueryHelper.getQueryByName("update_einvoice_additional_details");
					List<String> lQueryParams = new ArrayList<>();
					lQueryParams.add(lEinvoiceAdditionalDetails.toString());
					lQueryParams.add(lContractNumber);
					int lRowUpdated = lmDataAccessObject.executeUpdate(lUpdateQueryForAdditionalDetails, lQueryParams);
					if (lRowUpdated == 0) {
						throw new SystemException("Unable to update transaction einvoice additional details : " + lContractNumber);
					}
				} catch (Exception e) {
					LOGGER.fatal("Exception in updateTransactionEinvoiceAdditionalDetails : ", e);
					throw new SystemException("Unable to update transaction einvoice additional details", e);
				}
			}
			
			public JSONObject getEinvoiceAdditionalDetailsByPanNumber(final String pPanNumber, final String pFinancialYear) throws JSONException, SystemException {
				LoggerUtility.printDebugLog(LOGGER, "Entering in getEinvoiceAdditionalDetailsByPanNumber : pOrder : %s",
						pPanNumber, pFinancialYear);
				JSONObject lEinvoiceAdditionalDetails = new JSONObject();
				try {
					LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
					String lQuery = QueryHelper.getQueryByName("select_einvoice_additional_details_by_pan_no");
					List<String> lQueryParam = new ArrayList<>();
					lQueryParam.add(pPanNumber);
					lQueryParam.add(pFinancialYear);
					List<HashMap<String, Object>> iDataList = lmDataAccessObject.fetchValues(lQuery, lQueryParam);
					
					if (StringUtils.isNotEmpty(iDataList)) {
					lEinvoiceAdditionalDetails = iDataList.get(0).get("ADDITIONAL_DETAILS") != null
							? new JSONObject(iDataList.get(0).get("ADDITIONAL_DETAILS").toString())
							: new JSONObject();
					}
					return lEinvoiceAdditionalDetails ;
				} catch (Exception e) {
					LOGGER.fatal("Exception in getEinvoiceAdditionalDetailsByPanNumber : ", e);
					throw new SystemException("Unable to fetch transaction einvoice additional details by pan number", e);
				}
			}
			
			public JSONObject getSoftDeletedEinvoiceAdditionalDetails(final String lContractNumber) throws JSONException, SystemException {
				LoggerUtility.printDebugLog(LOGGER, "Entering in getSoftDeletedEinvoiceAdditionalDetails : pOrder : %s", lContractNumber);
				JSONObject lEinvoiceDetails = new JSONObject();
				try {
					LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
					
					String lQuery = "select TRANSACTION_DETAILS, ADDITIONAL_DETAILS from `transaction_einvoice` where `CONTRACT_NUMBER` LIKE \"%" + lContractNumber + "%\"";
					List<HashMap<String, Object>> iDataList = lmDataAccessObject.fetchValues(lQuery, null);
					
					if (iDataList != null && StringUtils.isNotEmpty(iDataList) && iDataList.get(0) != null) {
						lEinvoiceDetails.put("TRANSACTION_DETAILS", iDataList.get(0).get("TRANSACTION_DETAILS").toString());
						lEinvoiceDetails.put("ADDITIONAL_DETAILS", iDataList.get(0).get("ADDITIONAL_DETAILS").toString());
					}
					return lEinvoiceDetails ;
				} catch (Exception e) {
					LOGGER.fatal("Exception in getEinvoiceAdditionalDetailsByPanNumber : ", e);
					throw new SystemException("Unable to fetch transaction einvoice additional details by pan number", e);
				}
			}
			//end changes GEMMISC-2905
}
