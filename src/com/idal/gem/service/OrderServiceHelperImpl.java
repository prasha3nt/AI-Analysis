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
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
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
import com.idal.gem.entities.Consignee;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.Seller;
import com.idal.gem.entities.Shipment;
import com.idal.gem.entities.ShipmentItem;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IOrderServiceHelper;
import com.idal.gem.interfaces.IShipmentService;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.servlets.VerifyOrderPaymentTransactionStatus;
import com.idal.gem.tools.AESUtility;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.EncryptionUtility;
import com.idal.gem.tools.JSONUtility;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.MailNotificationUtility;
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
								lBuyerJSON.getString("arx_user_id"), null, null, null, pAmendmentDetailsJSON.toString(), null,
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
													lDeliverySlotsUpdateParams
															.add(lDeliveryObject.getString("slot_id"));
													lDeliverySlotsUpdateParams
															.add(lConsigneesJSON.getString("post_id"));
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
											int[] lUpdateRecordCount = lmDataAccessObject.batchExecution(
													lUpdateDeliverySlots, lDeliverySlotsUpdateParamsList);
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
											JSONObject lShipmentItemObject = lConsigneesOrderItemsArray
													.getJSONObject(j);
												for (ShipmentItem lShipmentItem : lShipmentItems) {
													if (lShipmentItem.getOrder_item_id()
															.equalsIgnoreCase(lShipmentItemObject.getString("id"))) {
														lShipmentItemUpdateParams = new ArrayList<>();
														if (lShipmentItemObject.has("delivery_date")
																&& !lShipmentItemObject.isNull("delivery_date")
																&& lShipmentItemObject.optString("delivery_date") != null) {
															String lExpectedDeliveryDate = lShipmentItemObject
																	.getString("delivery_date");
															lShipmentItemUpdateParams.add(StringUtils
																	.getDateFromString(lExpectedDeliveryDate));
														} else if (allowSlotInvoicing && lMaxDeliveryDate != null) {
															if(lShipmentItem.getExpected_delivery_date() != null && 
																	lShipmentItem.getExpected_delivery_date().compareTo(lMaxDeliveryDate) < 0) {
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
						} else if(!allowSlotInvoicing){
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
						MailNotificationUtility.notifySellerForAmendmentAcceptedByBuyer(pAmendmentDetailsJSON.getString("contract_number"),
								lAmendmentJSON.getString("type"),lAmendmentJSON.getString("number"));
	         		}
					//GEMFMT-1720 ends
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
				noOfOrders.add("'"+lResultSet.getString("contract_number")+"'");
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
					pAmendmentDetailsJSON.toString(), null, null, pLMDataAccessObject);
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
			String pSellerAccepted, String pSellerRequest, String pBuyerRequest, String pAmendmentInitiatedDate, LMDataAccessObject pLMDataAccessObject)
			throws SystemException {
		String lInsertOrderAmendmentDetails = QueryHelper.getQueryByName("insert_order_amendment_details");
		List<String> lOrderAmendmentDetailsParams = new ArrayList<>();
		lOrderAmendmentDetailsParams.add(pContractNumber);
		lOrderAmendmentDetailsParams.add(pMkpId);
		lOrderAmendmentDetailsParams.add(pAmendmentNumber);
		lOrderAmendmentDetailsParams.add(pAmendmentType);
		lOrderAmendmentDetailsParams.add(pAmendmentLetterUrl);
		lOrderAmendmentDetailsParams.add(pAmendmentInitiatedBy);
		if(pAmendmentInitiatedDate==null) {
		lOrderAmendmentDetailsParams.add(StringUtils.getDateAsString(new Date(), "yyyy-MM-dd HH:mm:ss"));
		}
		else {
		lOrderAmendmentDetailsParams.add(pAmendmentInitiatedDate);
		}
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
			//GEMFMT-1720 starts			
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
			//GEMFMT-1720 ends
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
	public void rollBackOrders(List<String> pSelectQueryParam, boolean pIsContractNumberIncluded, String pFinancialYear) throws Exception {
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
			for (HashMap<String, Object> lMap : lSelectQueryResult) {
				lUpdateQueryParam = new ArrayList<>();
					lUpdateQueryParam.add(WfStageConstants.ORDER_ACCEPTED);
					lUpdateQueryParam.add(WfStatusConstants.ORDER_ACCEPTED);
					lUpdateQueryParam.add(StageCaptionConstants.ORDER_ACCEPTED);
					lUpdateQueryParam.add(StatusCaptionConstants.ORDER_ACCEPTED);
					lOrderList.add(lMap.get("contract_number").toString());
				lUpdateQueryParam.add(lMap.get("contract_number").toString());
				lQueryParamList.add(lUpdateQueryParam);
			}
			int[] noOfRowUpdated = lmDataAccessObject.batchExecution(lUpdateOrderQuery, lQueryParamList);
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("Rollback the orders from WFSP/WFEC to WFSC/OA : noOfRowUpdated : " + noOfRowUpdated[0]);
			if (lOrderList.size() > 0)
				this.insertOrderAcceptancePush(lOrderList);
		}
	}
	
	@Override
	public JSONObject getTimeBasedOrderReport(String pTimeFrame) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getTimeBasedOrderReport pTimeFrame : " + pTimeFrame);
		}
		JSONObject lResponse = new JSONObject();
		try {
			boolean isValidTimeFrame = false;
			JSONArray lDataArray = new JSONArray();
			if (StringUtils.isNotBlank(pTimeFrame)) {
				JSONObject lRequestJson = new JSONObject(pTimeFrame);
				String lFromDt = lRequestJson.optString("from");
				String lToDt = lRequestJson.optString("to");
				if (StringUtils.isNotBlank(lFromDt) && StringUtils.isNotBlank(lToDt)) {
					String lTimeFrameRange = ConfigReader.getProperty("ORDER_TIME_BASED_REPORT_MAX_RANGE");
					double lTimeRangeHour = 0;
					if (StringUtils.isNotBlank(lTimeFrameRange)) {
						isValidTimeFrame = true;
						lTimeRangeHour = Double.valueOf(lTimeFrameRange);
					}
					Date lFromDate = StringUtils.getDateFromString(lFromDt);
					Date lToDate = StringUtils.getDateFromString(lToDt);
					if (lFromDate != null && lToDate != null) {
						double lDifference = (double) lToDate.getTime() - (double) lFromDate.getTime();
						double lHours = lDifference / (1000 * 60 * 60);
						if (lHours > 0 && lHours <= lTimeRangeHour) {
							String lOrganizationId = ConfigReader.getProperty("ORDER_TIME_BASED_REPORT_ORG_ID");
							String lQuery = QueryHelper.getQueryByName("get_time_org_based_order_report");
							List<String> lInputParam = new ArrayList<String>();
							lInputParam.add(lOrganizationId);
							lInputParam.add(lFromDt.replace("T", " "));
							lInputParam.add(lToDt.replace("T", " "));
							lInputParam.add(lFromDt.replace("T", " "));
							lInputParam.add(lToDt.replace("T", " "));
							LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
							List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery,
									lInputParam);
							if (StringUtils.isNotEmpty(lDataList)) {
								JSONObject lOrderObject, lOrderItem;
								JSONArray lOrderItemArray;
								HashMap<String, JSONObject> lOrders = new HashMap<String, JSONObject>();
								for (HashMap<String, Object> lResultRow : lDataList) {
									if (lOrders.get(lResultRow.get("contract_number")) == null) {
										lOrderObject = new JSONObject();
										lOrderObject.put("order_number", lResultRow.get("contract_number"));
										switch (lResultRow.get("wfStage").toString()) {
										case WorkflowConstants.GEMORDER_STAGE_ORDER_PLACED:
											lOrderObject.put("order_status", "Order Placed");
											break;
										case WorkflowConstants.GEMORDER_STAGE_ORDER_CANCELLED:
											lOrderObject.put("order_status", "Order Cancelled");
											break;
										case WorkflowConstants.ORDER_STAGE_CONTRACT_CHANGE_REQUESTED:
											lOrderObject.put("order_status", "");
											break;
										default:
											lOrderObject.put("order_status", "Order Accepted");
											break;
										}
										lOrderObject.put("order_creation_date", lResultRow.get("createOn"));
										lOrderObject.put("order_rejection_date",
												lResultRow.get("rejectedDate") == null ? ""
														: lResultRow.get("rejectedDate"));
										lOrderItemArray = new JSONArray();
										lOrderItem = new JSONObject();
										lOrderItem.put("title", lResultRow.get("title"));
										lOrderItem.put("quantity", lResultRow.get("quantity"));
										if (lResultRow.get("additional_details") != null) {
											JSONObject lAdditionalDetailsJson = new JSONObject(
													lResultRow.get("additional_details").toString());
											lOrderItem.put("sku_id", lAdditionalDetailsJson.optString("sku_id", "-1"));
										} else {
											lOrderItem.put("sku_id", "-1");
										}
										lOrderItemArray.put(lOrderItem);
										lOrderObject.put("order_items", lOrderItemArray);
									} else {
										lOrderObject = lOrders.get(lResultRow.get("contract_number"));
										lOrderItemArray = lOrderObject.getJSONArray("order_items");
										lOrderItem = new JSONObject();
										lOrderItem.put("title", lResultRow.get("title"));
										lOrderItem.put("quantity", lResultRow.get("quantity"));
										if (lResultRow.get("additional_details") != null) {
											JSONObject lAdditionalDetailsJson = new JSONObject(
													lResultRow.get("additional_details").toString());
											lOrderItem.put("sku_id", lAdditionalDetailsJson.optString("sku_id", "-1"));
										} else {
											lOrderItem.put("sku_id", "-1");
										}
										lOrderItemArray.put(lOrderItem);
										lOrderObject.put("order_items", lOrderItemArray);
									}
									lOrders.put(lResultRow.get("contract_number").toString(), lOrderObject);
								}
								lOrders.values().forEach(val -> lDataArray.put(val));
							}
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.STATUS_SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.STATUS_SUCCESS);
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Exceeded Time Range");
						}
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid date time format");
					}
				}
				lResponse.put("data", lDataArray);
				lResponse.put("meta", new JSONObject().put("request", lRequestJson));
			} else {
				lResponse.put("meta", new JSONObject().put("request", pTimeFrame));
			}
			if (!isValidTimeFrame) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid time frame");
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getTimeBasedOrderReport : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
			} catch (JSONException ex) {
				LOGGER.fatal("Exception in getTimeBasedOrderReport :: ", ex);
			}
		}
		return lResponse;
	}
	
	@Override
	public JSONObject validateOrderNumber(String pOrderNumber, String pEncodedOrderNumber) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in validateOrderNumber pOrderNumber : " + pOrderNumber + " pEncodedOrderNumber : " + pEncodedOrderNumber);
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
	
	@Override
	public JSONObject getQuaterlyTdsDetails(String pRequestData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getQuaterlyTdsDetails pRequestData : %s", pRequestData);
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lRequest = new JSONObject(pRequestData);
			String lFinancialYear = lRequest.optString("financial_year");
			String lQuater = lRequest.optString("quater");
			String lOrganizationId = lRequest.optString("organization_id");
			if(StringUtils.isNotBlank(lFinancialYear) && StringUtils.isNotBlank(lQuater) && StringUtils.isNotBlank(lOrganizationId)) {
				String[] lQuaterArray = lQuater.split("-");
				String lTdsDetailsQuery = QueryHelper.getQueryByName("select_ot_seller_tds_ledger_master_quater_details");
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
				if(lDataList != null && !lDataList.isEmpty()) {
					JSONObject lDataJson;
					JSONArray lData = new JSONArray();
					for(HashMap<String, Object> lResultRow: lDataList) {
						lDataJson = new JSONObject();
						String lContractNumber = lResultRow.get("reference_number").toString();
						lDataJson.put("contract_number", lContractNumber);
						lDataJson.put(LiteralConstants.INVOICE_NUMBER, lResultRow.get(LiteralConstants.INVOICE_NUMBER) != null ? lResultRow.get(LiteralConstants.INVOICE_NUMBER).toString() : "");
						lDataJson.put("upload_status", lResultRow.get(LiteralConstants.TDS_CERTIFICATE_PATH) != null ? "uploaded" : "not_uploaded");
						lDataJson.put("encoded_contract_number", EncryptionUtility.doBase64Encode(
								AESUtility.doEncrypt(lContractNumber, ConfigReader.getProperty("FMT_SECRET_KEY"))));
						
						lData.put(lDataJson);
					}
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put("data", lData);					
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No Data Found for financial year " + lFinancialYear + " and quater " + lQuater);
				}
				
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid/Missing financial year or qauter or seller id");
			}
		}catch(Exception e) {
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
			if(StringUtils.isNotBlank(lFilePath) && StringUtils.isNotBlank(lParameterList)) {
					final List<String> lQueryParams = new ArrayList<>();				
					lQueryParams.addAll(Arrays.asList(lParameterList.split(",")));
					String lUpdateCertificatePathQuery = getTdsPathUpdateQuery(lRequest, lQueryParams.size());
					LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
					lQueryParams.add(0, lFilePath);
					final int lResult = lmDataAccessObject.executeUpdate(lUpdateCertificatePathQuery, lQueryParams);
					if(lResult == 0) {
						throw new SystemException("Exception while updating tds file path");
					}
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "File uploaded successfully!");
			}else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid file path/contract_number/invoice_number");
			}
		} catch(SystemException | SQLException | JSONException e) {
			LOGGER.fatal("Exception in updateTdsCertificatePath :: pRequestData :",e);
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
		if(lIsOem) {
			lUpdateTdsCertificatePathQuery = new StringBuilder("update oem_payment_transaction set tds_certificate_document_path = ? where oem_subscription_details_id in (");
		}
		else if(lIsEpbg){
			lUpdateTdsCertificatePathQuery = new StringBuilder("update ot_seller_tds_ledger_master set tds_certificate_document_path = ? where is_active = '1' and payment_id in (");
		}
		else {
			lUpdateTdsCertificatePathQuery = new StringBuilder("update ot_seller_tds_ledger_master set tds_certificate_document_path = ? where is_active = '1' and reference_number in (");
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
			String lTdsDocumentQuery = QueryHelper.getQueryByName("select_tds_certificate_document_path_by_contract_number");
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
		List<HashMap<String, Object>> lSelectQueryResult = pLMDataAccessObject.fetchValues(lRollbackSelectQuery.toString(),lQueryParam);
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
				List<HashMap<String, Object>> lSelectQueryResult = lmDataAccessObject.fetchValues(lSelectOrderQuery, lInputParam);
				if (lSelectQueryResult != null) {
					List<String> lTdsFyList = new ArrayList<>();
					for (HashMap<String, Object> lMap : lSelectQueryResult) {
						lTdsFyList.add(lMap.get(LiteralConstants.TDS_FY).toString());
					}
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(LiteralConstants.TDS_FY, lTdsFyList);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(LiteralConstants.TDS_FY,	Collections.singletonList(DateUtility.getFinancialYearFromDateWithoutDate(new Date())));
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
				final Map<String, Object> lResultMap= lRevenueServiceImpl.isSellerAmcPending(lPanNumber, lFinancialYear);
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
	
	//GEMFMT-1901
	@Override
	public JSONObject serviceAmendmentRequest(final String pRequestData) throws SystemException, JSONException{
		LoggerUtility.printDebugLog(LOGGER, "Entering in OrderServiceHelperImpl class serviceAmendmentDetails method: %s", pRequestData);
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lAmendmentDetails = new JSONObject(pRequestData);
			final String lContractNumber=lAmendmentDetails.optString("contract_number");
			final IOrderService lIOrderService = new OrderServiceImpl();
			
			SystemException systemException = null;
			systemException = serviceAmendmentJsonValidator(lAmendmentDetails);
			if (systemException.getListException() != null) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put("errors", SystemException.getListException(systemException));
				return lResponse;
			}
			final Order lOrder = lIOrderService.getOrder(lContractNumber);
			if (lOrder != null) {
				
					final JSONObject lAdditionalDetails = new JSONObject();
					lAdditionalDetails.put("newStartDate", lAmendmentDetails.getString("new_start_date"));
					lAdditionalDetails.put("newEndDate", lAmendmentDetails.getString("new_end_date"));
					lAdditionalDetails.put("amount", lAmendmentDetails.getDouble("amount"));
					if(!JSONUtility.isValueBlank(lAmendmentDetails,"qty"))
					lAdditionalDetails.put("quantity", lAmendmentDetails.getDouble("qty"));
					
					LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				final int lRecordId = this.insertOrderAmendmentDetail(lContractNumber,
						lAmendmentDetails.getString("mkp_reference_id"), "-1",
						lAmendmentDetails.getString("amendment_type"), "-1",
						lAmendmentDetails.getString("amendment_initiated_by"), lAdditionalDetails.toString(), "-1",
						null, lAmendmentDetails.toString(), lAmendmentDetails.getString("amendment_initiated_date"),
						lmDataAccessObject);
				if (lRecordId == 0) {
					throw new SystemException("Error while inserting order amendment details");
				}
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Amendment Request saved successfully");
			}else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order does not exists");
			}
		} catch (SystemException e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			LOGGER.fatal("Exception in OrderServiceHelperImpl class serviceAmendmentRequest method:: ", e);
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving in OrderServiceHelperImpl class serviceAmendmentDetails method lResponse : %s", lResponse);
		return lResponse;
	}
	
	private SystemException serviceAmendmentJsonValidator(JSONObject pAmendmentDetailsJSON) throws JSONException {
		
		final SystemException systemExceptionObj = new SystemException("100", "");

		if (JSONUtility.isValueBlank(pAmendmentDetailsJSON, "contract_number")) {
			SystemException systemExceptionStatus = new SystemException("1242", new Throwable());
			systemExceptionObj.addException(systemExceptionStatus);
		}else if (JSONUtility.isValueBlank(pAmendmentDetailsJSON, "mkp_reference_id")) {
			SystemException systemExceptionStatus = new SystemException("1243", new Throwable());
			systemExceptionObj.addException(systemExceptionStatus);
		} else if (JSONUtility.isValueBlank(pAmendmentDetailsJSON, "amendment_type")) {
			SystemException systemExceptionStatus = new SystemException("1244", new Throwable());
			systemExceptionObj.addException(systemExceptionStatus);
		} else if (JSONUtility.isValueBlank(pAmendmentDetailsJSON, "amendment_initiated_by")) {
			SystemException systemExceptionStatus = new SystemException("1245", new Throwable());
			systemExceptionObj.addException(systemExceptionStatus);
		} else if (JSONUtility.isValueBlank(pAmendmentDetailsJSON, "amendment_request_date")) {
			SystemException systemExceptionStatus = new SystemException("1247", new Throwable());
			systemExceptionObj.addException(systemExceptionStatus);
		} else if (JSONUtility.isValueBlank(pAmendmentDetailsJSON, "new_start_date")) {
			SystemException systemExceptionStatus = new SystemException("1248", new Throwable());
			systemExceptionObj.addException(systemExceptionStatus);
		} else if (JSONUtility.isValueBlank(pAmendmentDetailsJSON, "new_end_date")) {
			SystemException systemExceptionStatus = new SystemException("1249", new Throwable());
			systemExceptionObj.addException(systemExceptionStatus);
		}else if (JSONUtility.isValueBlank(pAmendmentDetailsJSON, "amount")) {
			SystemException systemExceptionStatus = new SystemException("1251", new Throwable());
			systemExceptionObj.addException(systemExceptionStatus);
		}
		return systemExceptionObj;
	}
	
	@Override
	public JSONObject serviceSellerAmendmentResponse(String pRequestData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in serviceSellerAmendmentResponse : %s", pRequestData);
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequestData);
			if (StringUtils.isNotBlank(lRequest.optString(LiteralConstants.CONTRACT_NUMBER)) && !lRequest.isNull("amenment_id")) {
				LMDataAccessObject accessObject = new LMDataAccessObject();
				String queryToUpdateSellerResponse = QueryHelper
						.getQueryByName("update_seller_response_by_id");
				List<String> queryParams = new ArrayList<>();
				queryParams.add(lRequest.optString("seller_accepted"));
				queryParams.add(lRequest.optString(lRequest.toString()));
				queryParams.add(lRequest.optString("amenment_id"));
				int rowUpdated = accessObject.executeUpdate(queryToUpdateSellerResponse, queryParams);
				if (rowUpdated > 0) {
					String lOrderAmendmentDetailsQuery = QueryHelper.getQueryByName("select_order_amendment_details_by_id");
					List<String> lInputParamas = new ArrayList<>();
					lInputParamas.add(lRequest.optString("amenment_id"));
					LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
					List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lOrderAmendmentDetailsQuery,
							lInputParamas);
					if (StringUtils.isNotEmpty(lDataList)) {
						String lContractNumber = lDataList.get(0).get("contract_number").toString();
						String lMkpReferenceId = lDataList.get(0).get("mkp_reference_id").toString();
						String lAmendmentNumber = lDataList.get(0).get("amendment_number").toString();
						String lSellerAccepted = lDataList.get(0).get("seller_accepted").toString();
						JSONObject lJsonInfiRequest = new JSONObject();
						lJsonInfiRequest.put("contract_number", lContractNumber);
						lJsonInfiRequest.put("amendment_reference_id", lAmendmentNumber);
						lJsonInfiRequest.put("seller_accepted", lSellerAccepted);
						lJsonInfiRequest.put("mkp_reference_id", lMkpReferenceId);
						lJsonInfiRequest.put("reason", lRequest.optString("reason"));
						
						JSONObject lJsonOrderAmendmentDetails = new JSONObject();
						String infiAuthToken = ConfigReader.getProperty("INFI_AUTH_TOKEN");
						lJsonOrderAmendmentDetails.put("auth_token", infiAuthToken);
						lJsonOrderAmendmentDetails.put("payload", lJsonInfiRequest);
						String infiStoreSellerResponceURL = ConfigReader.getProperty("infiStoreSellerResponceURL");

						String queryInsertOrderNotification = QueryHelper.getQueryByName("insert_ordernotification");
						List<String> queryParams1 = new ArrayList<>();
						queryParams1.add(lContractNumber);
						queryParams1.add(infiStoreSellerResponceURL);
						queryParams1.add(lJsonOrderAmendmentDetails.toString());
						queryParams1.add("");
						queryParams1.add("NEW");
						queryParams1.add("orderAmendmentSellerResponce");

						int rowInsert = lmDataAccessObject.executeUpdate(queryInsertOrderNotification, queryParams1);
						if (rowInsert != 1)
							throw new SystemException("1252", new Throwable());
					}
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Amendment seller response saved successfully");
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Error while updating the seller response");
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.INVALID_REQUEST);
			}
		} catch (Exception e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal(String.format("JSONException in serviceSellerAmendmentResponse ::  %s", e1.getMessage()));
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving in serviceSellerAmendmentResponse lResponse : %s", lResponse);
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
					if(lCheckStatusTime != null) {
						LocalDateTime lCheckStatusLocalTime = lCheckStatusTime.toInstant()
								.atZone(ZoneId.systemDefault()).toLocalDateTime();
						LocalDateTime lNow = LocalDateTime.now();
						Duration lDuration = Duration.between(lCheckStatusLocalTime, lNow);
					    long lTimeDifference = Math.abs(lDuration.toMinutes());
						if(lTimeDifference < 5) {
							String lInitiationTime = DateUtility.getTimeFromDate(lCheckStatusTime);
							lStatus = LiteralConstants.PENDING;
							lResponse.put(LiteralConstants.PAYMENT_STATUS, lStatus);
							throw new SystemException("Request initiated at " + lInitiationTime + ".Kindly recheck after 5 Mins.");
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
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in fetchStateCode pBillingAddressState : " + pOrderDetails);
		}
		
		JSONObject lResponse = new JSONObject();
		String status = WorkflowConstants.FAILURE;
		try {
			JSONObject lRequest = new JSONObject(pOrderDetails);
			
			JSONArray billingAddressStates = fetchBillingAddressStates(lRequest);
			if (billingAddressStates.length() > 0) { 
				int statesCount = billingAddressStates.length();
				Set<String> lUniqueStates = new HashSet<>();
				for(int j = 0; j < statesCount; j++) {
					String lState = billingAddressStates.getString(j);
					if(StringUtils.isNotBlank(lState)) {
						lUniqueStates.add(lState.trim().toUpperCase());
					}
				}
				
				
				if (CollectionUtils.isNotEmpty(lUniqueStates)) {
					List<String> lStates = new ArrayList<>();
					for (String uniqueStates : lUniqueStates) {
						lStates.add("%" +uniqueStates+ "%");
						lStates.add("%" +uniqueStates+ "%");
					}
					StringBuilder lQuery = new StringBuilder("SELECT state_code, state_name, registration_state_name from invoice_details_state_list where is_active = 1 && (");
					List<String> lQueryParams = lUniqueStates.stream().map(s -> "(upper(state_name) LIKE ? OR upper(registration_state_name) LIKE ?)").collect(Collectors.toList());
					lQuery.append(org.apache.commons.lang.StringUtils.join(lQueryParams, " OR ")).append(")");

					LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
					List<HashMap<String, Object>> lStateList = lmDataAccessObject.fetchValues(lQuery.toString(), lStates.stream().collect(Collectors.toList()));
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
			LOGGER.fatal("Exception in fetchStateCode ::  " + e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in fetchStateCode ::  " + e1);
			}
		}
		
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving fetchStateCode lResponse : " + lResponse);
		}

		return lResponse;
	}
	
	private JSONArray fetchBillingAddressStates(JSONObject lRequest) throws JSONException {
		JSONArray lBillingAddressStates = new JSONArray();
		if(null != lRequest && lRequest.has(WorkflowConstants.BILLING_ADDRESS_STATE)){
			String states = lRequest.getString(WorkflowConstants.BILLING_ADDRESS_STATE);
			if(StringUtils.isNotBlank(states)) {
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
					String pdfstorepath = ConfigReader.getProperty("PAYMENT_CHARGE_INVOICE_STORAGE_PATH");
					String lPaymentId = lOrder.getPaymentId();
					String lPercentageQuery = "select DATE_FORMAT(TRANSACTION_DATE,'%d-%b-%Y') as TRANSACTION_DATE FROM ORDER_PAYMENT_TRANSACTION where PAYMENT_ID = ?";
					LMDataAccessObject lAccessObject = new LMDataAccessObject();
					List<String> lQueryParam = new ArrayList<String>();
					lQueryParam.add(lPaymentId);
					List<HashMap<String, Object>> lPercentageQueryResult = lAccessObject.fetchValues(lPercentageQuery,
							lQueryParam);
					if (lPercentageQueryResult != null && !lPercentageQueryResult.isEmpty()) {
						String lTransactionDate = lPercentageQueryResult.get(0).get("TRANSACTION_DATE").toString();
						SimpleDateFormat lTransactionDateFormat = new SimpleDateFormat("dd-MMM-yyyy");
						Date lDateTransactionDate = lTransactionDateFormat.parse(lTransactionDate);
						Calendar calendar = new GregorianCalendar();
						calendar.setTime(lDateTransactionDate);
						String year = String.valueOf(calendar.get(Calendar.YEAR));
						String month = String.valueOf(calendar.get(Calendar.MONTH) + 1);
						String day = String.valueOf(calendar.get(Calendar.DAY_OF_MONTH));
						String lPdfstorepath = ConfigReader.getProperty("NAS_PAYMENT_CHARGE_INVOICE_STORAGE_PATH");
						String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
						String lInvoiceStoragePath = basePath + year + lPdfstorepath;
						String pdfFilePath = pdfstorepath + File.separator + year + File.separator + month
								+ File.separator + day + File.separator + lPaymentId + ".pdf";
						String nasPdfFilePath = lInvoiceStoragePath + File.separator + year + File.separator + month
								+ File.separator + day + File.separator + lPaymentId + ".pdf";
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

			if(!lPaymentData.has("is_order_level_settlement")) {
				SystemException exception = new SystemException("1501", new Throwable());
				exceptionList.addException(exception);
			}else if(!lPaymentData.has("is_fulfilment_required")) {
				SystemException exception = new SystemException("1502", new Throwable());
				exceptionList.addException(exception);
			}else if(!lPaymentData.has("contract_number")) {
				SystemException exception = new SystemException("406", new Throwable());
				exceptionList.addException(exception);
			}
			else {
				if(lPaymentData.getBoolean("is_order_level_settlement") == false) {
					if (!lPaymentData.has("shipment_number")) {
						SystemException exception = new SystemException("388", new Throwable());
						exceptionList.addException(exception);
					}
					else {
						if(lPaymentData.getBoolean("is_fulfilment_required")== false){						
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
			  }else {
				  String pContractNumber = lPaymentData.getString("contract_number");
				  IOrderService lOrderService = new OrderServiceImpl();
				  Order lDbOrder = lOrderService.getOrder(pContractNumber);
				 if(lDbOrder.getWfStage().contentEquals("OrderPaid")){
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
			if(lPaymentData.has("paid_amount"))
				lPaymentAmount = lPaymentData.getJSONObject("paid_amount");
			 String lPaymentDate = lPaymentData.optString("payment_date");
			// Validation Finish
			 String plContractNumber = lPaymentData.getString("contract_number");
			 IOrderService lOrderService = new OrderServiceImpl();
			  Order lDbOrder = lOrderService.getOrder(plContractNumber);	
			if(lPaymentData.getBoolean("is_order_level_settlement") == true && lPaymentData.getBoolean("is_fulfilment_required")== false) {
				JSONObject lAdditionalDetails = null;
				if(lDbOrder.getAdditionalDetails() !=null) {
				 lAdditionalDetails = new JSONObject(lDbOrder.getAdditionalDetails());
				}else {
					lAdditionalDetails = new JSONObject();
				}
				lAdditionalDetails.put("payment_data", lPaymentData);
				lDbOrder.setAdditionalDetails(lAdditionalDetails.toString());
				List<Consignee> lConsigneeList = lDbOrder.getConsignees();			
				boolean isOrderPaid = true;
				for(Consignee lConsignee : lConsigneeList)
				{
					List<Shipment> lShipmentList = lConsignee.getShipment();
					for(Shipment lShipment : lShipmentList)
					{
							if(!lShipment.getWfStage().equals("ShipmentPaid") )
							{
								isOrderPaid = false;
							}
					}
				}
				if(isOrderPaid)
				{
					lDbOrder.setWfAction("orderPaid");
				}else {
					lDbOrder.setWfAction("orderCompleted");
				}				
				lResponse = lOrderService.updateAndRoute(lDbOrder);
				MailNotificationUtility.sendOrderLevelSettelmentEmail(lDbOrder,lPaymentDate,lPaymentAmount.optString("value"));
			}else if(lPaymentData.getBoolean("is_order_level_settlement") == true && lPaymentData.getBoolean("is_fulfilment_required")== true) {
				JSONObject lAdditionalDetails = null;
				if(lDbOrder.getAdditionalDetails() !=null) {
				 lAdditionalDetails = new JSONObject(lDbOrder.getAdditionalDetails());
				}else {
					lAdditionalDetails = new JSONObject();
				}
				lAdditionalDetails.put("payment_data", lPaymentData);
				lDbOrder.setAdditionalDetails(lAdditionalDetails.toString());
				lDbOrder.setWfAction("orderPaid");		
				lResponse = lOrderService.updateAndRoute(lDbOrder);
				MailNotificationUtility.sendOrderLevelSettelmentEmail(lDbOrder,lPaymentDate,lPaymentAmount.optString("value"));
			}else if(lPaymentData.getBoolean("is_order_level_settlement") == false && lPaymentData.getBoolean("is_fulfilment_required")== false){
				Shipment lDbShipment = shipmentService.getShipmentByNumber(lShipmentNumber);
				JSONObject lShipmentAdditionalDetails = null;
				if(lDbShipment.getAdditionalDetails() !=null) {
					lShipmentAdditionalDetails = new JSONObject(lDbShipment.getAdditionalDetails());
					}else {
						lShipmentAdditionalDetails = new JSONObject();
					}
				lShipmentAdditionalDetails.put("payment_data", lPaymentData);
				lDbShipment.setAdditionalDetails(lShipmentAdditionalDetails.toString());
				lDbShipment.setWfAction("ShipmentPaid");
				lResponse = shipmentService.updateAndRoute(lDbShipment);
				MailNotificationUtility.sendInvoiceLevelSettelmentEmail(lDbOrder,lPaymentDate,lPaymentAmount.optString("value"), lDbShipment.getGemInvoiceNo());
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
		LoggerUtility.printDebugLog(LOGGER, "Entering in transactionChargesPendingOrders :: transactionChargesPendingOrders :: %s", pRequest);
		JSONObject lResponse = new JSONObject();
		JSONObject lRequest = new JSONObject(pRequest);
		String lDate = lRequest.optString(LiteralConstants.ORDER_CREATION_DATE);
		Boolean lIsDateValid = false;
		StringBuilder lStartTime = new StringBuilder();
		StringBuilder lEndTime = new StringBuilder();
		try {
			lIsDateValid = DateUtility.isValidDate(lDate, WorkflowConstants.DATE_FORMAT_1);
			if(lIsDateValid) {
				lStartTime.append(lDate);
				lStartTime.append(" 00:00:00");
				lEndTime.append(lDate);
				lEndTime.append(" 23:59:59");
				String lOrdersPendingPayemntQuery = QueryHelper.getQueryByName("select_orders_pending_payment");
				List<String> lInputParamas = new ArrayList<>();
				lInputParamas.add(lStartTime.toString());
				lInputParamas.add(lEndTime.toString());
				
				lInputParamas.add(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT);
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lOrdersPendingPayemntQuery,
						lInputParamas);
				List<String> lResult = new ArrayList<>();
			if(lDataList != null && !lDataList.isEmpty()) {
				JSONObject lDataJson = new JSONObject();
				for(HashMap<String, Object> lResultRow: lDataList) {
					lDataJson.put(LiteralConstants.CONTRACT_NUMBER, lResultRow.get(LiteralConstants.CONTRACT_NUMBER));
					lDataJson.put(LiteralConstants.STATUS, lResultRow.get(LiteralConstants.WFSTATUS));
					lResult.add(lDataJson.toString());
					}
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(LiteralConstants.DATA ,lResult);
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
				String lSelectOrderQuery = QueryHelper.getQueryByName("select_order_payment_transaction_by_contract_number");
				List<String> lInputParam = new ArrayList<>();
				lInputParam.add(lContractNumber);
				lInputParam.add(LiteralConstants.SUCCESS);
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lSelectQueryResult = lmDataAccessObject.fetchValues(lSelectOrderQuery, lInputParam);
				if (StringUtils.isNotEmpty(lSelectQueryResult) && lSelectQueryResult.get(0) != null) {
					lResponse.put(LiteralConstants.IS_TRANSACTION_STATUS, true);
					lResponse.put(LiteralConstants.CONTRACT_NUMBER, lContractNumber);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				}else {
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

	@Override
	public JSONObject initiatedPartialCancellation(String pRequest) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in initiatedPartialCancellation : %s", pRequest);

		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lJsonObject = new JSONObject(pRequest);
			        
			        String lAuthToken = ConfigReader.getProperty("FMT_PAYMENT_AUTH_TOKEN");
					String lContract_number = lJsonObject.getString("contract_number");
					String lcancellation_reason = lJsonObject.getString("cancellation_reason");
					String lIncident_id = lJsonObject.getString("incident_id");
					String lIs_partial_cancellation = lJsonObject.getString("is_partial_cancellation");
					
					if (StringUtils.isNotBlank(lContract_number) && StringUtils.isNotBlank(lcancellation_reason)) {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
								"contract number or cancellation reason not found");
					}
		} catch (Exception e) {
			LOGGER.fatal("Excpetion in initiatedPartialCancellation : ", e);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
		}
		return lResponse;
	}
}
