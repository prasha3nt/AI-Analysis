/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.events;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.constants.WfStatusConstants;
import com.idal.gem.entities.Buyer;
import com.idal.gem.entities.BuyerRating;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.SellerAmcLedgerMaster;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IOrderServiceHelper;
import com.idal.gem.interfaces.IRevenueService;
import com.idal.gem.interfaces.IUtlityWS;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.service.OrderServiceHelperImpl;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.service.RevenueServiceImpl;
import com.idal.gem.service.UtilityWsImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.JSONUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class OrderCancelled implements IWorkflowEvent {

	private static final Logger logger = LogManager.getLogger(OrderCancelled.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		if (pEntity.getWfAction()
				.equalsIgnoreCase(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER)) {
			this.cancellationRequeestedAcceptedBySeller(pEntity);
		}
		if (pEntity.getWfAction().equalsIgnoreCase("cancelOrder")) {
			this.orderCancelled(pEntity);
		}
	}

	private void cancellationRequeestedAcceptedBySeller(WFEntity pEntity) {
		Order orderFormEntity = (Order) pEntity;
		String contractNumber = orderFormEntity.getContract().getNumber();
		String reason = orderFormEntity.getSellerResponseOnCancellationRequest();
		JSONObject inputJSON = new JSONObject();
		try {
			JSONObject payload = new JSONObject();
			payload.put(WorkflowConstants.DB_CONTRACT_NUMBER, contractNumber);
			payload.put(LiteralConstants.CANCELLATION_RESPONSE, LiteralConstants.ACCEPTED);
			payload.put(WorkflowConstants.REASON, reason);

			inputJSON.put(WorkflowConstants.PAYLOAD, payload);
			inputJSON.put(WorkflowConstants.AUTH_TOKEN, ConfigReader.getProperty(WorkflowConstants.INFI_AUTH_TOKEN));

			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			String url = ConfigReader.getProperty(LiteralConstants.INFI_URL_ORDER_CANCELLATION);

			String queryInsertOrderNotification = QueryHelper.getQueryByName(WorkflowConstants.INSERT_ORDER_NOTIFICATION);
			List<String> queryParams = new ArrayList<String>();
			queryParams.add(inputJSON.getJSONObject(WorkflowConstants.PAYLOAD).getString(WorkflowConstants.DB_CONTRACT_NUMBER));
			queryParams.add(url);
			queryParams.add(inputJSON.toString());
			queryParams.add("");
			queryParams.add(WorkflowConstants.NEW);
			queryParams.add("SellerResponseOnOrderCancellation");

			int rowInsert = lmDataAccessObject.executeUpdate(queryInsertOrderNotification, queryParams);
			if (rowInsert < 0) {
				logger.fatal("No row is inserted for this notification ", queryInsertOrderNotification, queryParams);
			}
			this.updateSellerAmcLedgerMaster(contractNumber);
		} catch (JSONException jsonException) {
			logger.fatal("Exception while preparejson to send in notification", jsonException);
		} catch (SystemException systemException) {
			logger.fatal("Exception while getting property from data base :: ", systemException);
		} catch (Exception exception) {
			logger.fatal("Exception while putting data in to ordernotification table : ", exception);
		}
	}

	private void orderCancelled(WFEntity pEntity) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in OrderRejected execute :: WFEntity Details :: " + pEntity);
		}
		try {
			Order lOrder = (Order) pEntity;
			if(lOrder.getOffering_type().equalsIgnoreCase("services")) {
				String contractNumber = lOrder.getContract().getNumber();
				String reason = lOrder.getSellerResponseOnCancellationRequest();
				JSONObject inputJSON = new JSONObject();
				try {
					JSONObject payload = new JSONObject();
					payload.put(WorkflowConstants.DB_CONTRACT_NUMBER, contractNumber);
					payload.put(WorkflowConstants.REASON , reason);
					payload.put(WorkflowConstants.ORDER_STATUS, LiteralConstants.REJECTED);
					inputJSON.put(WorkflowConstants.PAYLOAD, payload);
					inputJSON.put(WorkflowConstants.AUTH_TOKEN, ConfigReader.getProperty(WorkflowConstants.INFI_AUTH_TOKEN));

					LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
					String url = ConfigReader.getProperty("infi_url_seller_response_on_order_partial_compelte");

					String queryInsertOrderNotification = QueryHelper.getQueryByName(WorkflowConstants.INSERT_ORDER_NOTIFICATION);
					List<String> queryParams = new ArrayList<String>();
					queryParams.add(inputJSON.getJSONObject(WorkflowConstants.PAYLOAD).getString(WorkflowConstants.DB_CONTRACT_NUMBER));
					queryParams.add(url);
					queryParams.add(inputJSON.toString());
					queryParams.add("");
					queryParams.add(WorkflowConstants.NEW);
					queryParams.add("orderCancel");

					int rowInsert = lmDataAccessObject.executeUpdate(queryInsertOrderNotification, queryParams);
					if (rowInsert < 0) {
						logger.fatal("No row is inserted for this notification ", queryInsertOrderNotification, queryParams);
					}
				} catch (JSONException jsonException) {
					logger.fatal("Exception while preparejson to send in notification", jsonException);
				} catch (SystemException systemException) {
					logger.fatal("Exception while getting property from data base :: ", systemException);
				} catch (Exception exception) {
					logger.fatal("Exception while putting data in to ordernotification table : ", exception);
				}
			}else {
			JSONObject lJsonInfiRequest = new JSONObject();
			lJsonInfiRequest.put(WorkflowConstants.DB_CONTRACT_NUMBER, lOrder.getContract().getNumber());
			lJsonInfiRequest.put(WorkflowConstants.REASON, lOrder.getRejectionReason());
			if (Stream.of(ConfigReader.getProperty("FREIGHT_CHARGES_REASONS").split("###"))
					.anyMatch(str -> str.equalsIgnoreCase(lOrder.getRejectionReason())))
				lJsonInfiRequest.put("avoid_penalty_for_rejection", true);
			lJsonInfiRequest.put(LiteralConstants.ORGANIZATION_ID, lOrder.getSeller().getOrganizationId());
			lJsonInfiRequest.put(LiteralConstants.BUYER_ARX_USER_ID, lOrder.getBuyer().getArxUserId());
			lJsonInfiRequest.put(LiteralConstants.BUYER_POST_ID, lOrder.getBuyer().getPostId());
			lJsonInfiRequest.put(LiteralConstants.BUYER_PARENT_ID, lOrder.getBuyer().getBuyerParentId());
			lJsonInfiRequest.put(LiteralConstants.OFFERING_TTPE, lOrder.getOffering_type());
			JSONObject lJsonOrderRejected = new JSONObject();
			String infiAuthToken = ConfigReader.getProperty(WorkflowConstants.INFI_AUTH_TOKEN);
			lJsonOrderRejected.put(WorkflowConstants.AUTH_TOKEN, infiAuthToken);
			lJsonOrderRejected.put(WorkflowConstants.PAYLOAD, lJsonInfiRequest);

			if (logger.isDebugEnabled())
				logger.debug("Infibeam JSON for order rejection" + lJsonInfiRequest);

			String infiOrderRejectedURL = ConfigReader.getProperty(LiteralConstants.INFI_ORDER_REJECTED_URL);

			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();

			String lInsetrOrderNotificationQuery = QueryHelper.getQueryByName(WorkflowConstants.INSERT_ORDER_NOTIFICATION);
			List<String> lQueryParams = new ArrayList<>();
			lQueryParams.add(lOrder.getNumber());
			lQueryParams.add(infiOrderRejectedURL);
			lQueryParams.add(lJsonOrderRejected.toString());
			lQueryParams.add("");
			lQueryParams.add(WorkflowConstants.NEW);
			lQueryParams.add("orderCancel");
			
			int rowInsert = lmDataAccessObject.executeUpdate(lInsetrOrderNotificationQuery, lQueryParams);
			if (rowInsert != 1) {
				throw new SystemException("302", new Throwable());
			}
		}
			Buyer lBuyer = null;
			IUtlityWS iUtlityWS = new UtilityWsImpl();
			JSONObject lRequestJson = new JSONObject();
			lRequestJson.put(WorkflowConstants.USER_ID, lOrder.getBuyer().getArxUserId());
			JSONObject lResponseJson = iUtlityWS.getBuyerRatingData(lRequestJson.toString());
			if (JSONUtility.isSuccessResponse(lResponseJson)) {
				IOrderService iOrderService = new OrderServiceImpl();
				 lBuyer = lOrder.getBuyer();
				lBuyer.setBuyerRating(new BuyerRating());
				lBuyer.getBuyerRating()
						.setCrac70Status(lResponseJson.getJSONObject(LiteralConstants.DATA).getString(LiteralConstants.COLOR_NUMBER));
				lBuyer.getBuyerRating()
						.setCrac70Count(lResponseJson.getJSONObject(LiteralConstants.DATA).optString(LiteralConstants.CRAC_70_COUNT, ""));
				iOrderService.updateBuyerRating(lBuyer);
			}
			/*
			 * if (ConfigReader.getProperty("IM_ORDER_CANCELLATION_PUSH_REQUIRED")
			 * .equalsIgnoreCase(WorkflowConstants.GEM_YES) &&
			 * lOrder.isSellerRaiseCancellation() ||
			 * StringUtils.isNotBlank(lOrder.getRejectionReason()) &&
			 * lOrder.getRejectionReason().contains("Auto cancelled by system after ")){
			 * if(lBuyer == null || lBuyer.getBuyerRating()== null ||
			 * lBuyer.getBuyerRating().getCrac70Status() == null ||
			 * !(lBuyer.getBuyerRating().getCrac70Status().equalsIgnoreCase("0"))){
			 * rowInsert = this.orderNotificationInsertForIm(lOrder.getNumber(),
			 * lJsonOrderRejected, lmDataAccessObject, lInsetrOrderNotificationQuery); if
			 * (rowInsert != 1) { throw new SystemException("302", new Throwable()); } } }
			 */

			this.updateSellerAmcLedgerMaster(lOrder.getContract().getNumber());

			// Buyer Rating start
			if (StringUtils.isNotBlank(lOrder.getWfStage())
					&& !lOrder.getWfStage().equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_CANCELLATION_REQUESTED_BY_BUYER)
					&& !lOrder.getWfStage().equalsIgnoreCase(WorkflowConstants.ORDER_STAGE_CONTRACT_CHANGE_REQUESTED)
					&& lOrder.getBuyerCancellationrequestDate() == null) {
				if (lBuyer !=null) {
					IOrderService iOrderService = new OrderServiceImpl();
					iOrderService.updateBuyerRating(lBuyer);
				}
			}
			// Buyer Rating end
		} catch (Exception e) {
			logger.fatal("Exception in orderCancelled : ", e);
			throw new SystemException("302", e);
		}
	}

	private void updateSellerAmcLedgerMaster(String pContractNumber) throws JSONException, SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in updateSellerAmcLedgerMaster : pContractNumber : " + pContractNumber);
		}
		SellerAmcLedgerMaster lAmcLedgerMaster = new SellerAmcLedgerMaster();
		lAmcLedgerMaster.setContractNumber(pContractNumber);
		lAmcLedgerMaster.setIsActive("N");
		IRevenueService lIRevenueService = new RevenueServiceImpl();
		JSONObject lResponse = lIRevenueService.updateSellerAmcLedgerMaster(lAmcLedgerMaster);
		if (JSONUtility.isSuccessResponse(lResponse)) {
			try {
				IOrderService lIOrderService = new OrderServiceImpl();
				Order lDBOrder = lIOrderService.getOrder(pContractNumber);
				BigDecimal lAmcLimit = new BigDecimal(ConfigReader.getProperty(LiteralConstants.AMC_LIMIT));
				BigDecimal lRemainingInCurrentFy = lAmcLimit.subtract(new BigDecimal(lIRevenueService
						.getOrderTotalForCurrentFinancialYear(lDBOrder.getSeller().getPanNumber(),
								DateUtility.getFinancialYearFromDateWithoutDate(lDBOrder.getCreateOn()))));
				// Rollback the orders from WFSP/WFEC to WFSC/OA
				List<String> lSelectQueryParam = new ArrayList<>();
				lSelectQueryParam.add(WfStatusConstants.WAITING_FOR_SELLER_PAYMENT);
				lSelectQueryParam.add(WfStatusConstants.WAITING_FOR_EPBG_CONFIRMATION);
				lSelectQueryParam.add(lDBOrder.getSeller().getPanNumber());
				lSelectQueryParam.add("Y");
				lSelectQueryParam.add(lRemainingInCurrentFy.toString());
				lSelectQueryParam.add(pContractNumber);
			
				IOrderServiceHelper orderServiceHelper = new OrderServiceHelperImpl();
				orderServiceHelper.rollBackOrders(lSelectQueryParam, true,  DateUtility.getFinancialYearFromDateWithDate(lDBOrder.getCreateOn()));
			} catch (Exception ex) {
				throw new SystemException("1221", ex);
			}
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving updateSellerAmcLedgerMaster : lResponse : " + lResponse);
		}
	}

	private int orderNotificationInsertForIm(String pOrderNumber, JSONObject pOrderRejectionJson,
			LMDataAccessObject pLMDataAccessObject, String pInsetrOrderNotificationQuery) throws Exception {
		if (logger.isDebugEnabled())
			logger.debug("Entering in orderNotificationInsertForIm : ");

		List<String> lQueryParam = new ArrayList<String>();
		lQueryParam.add(pOrderNumber);
		lQueryParam.add(ConfigReader.getProperty("IM_ORDER_CANCELLATION_PUSH_URL"));
		lQueryParam.add(pOrderRejectionJson.toString());
		lQueryParam.add("");
		lQueryParam.add(WorkflowConstants.NEW);
		lQueryParam.add("imOrderCancel");

		return pLMDataAccessObject.executeUpdate(pInsetrOrderNotificationQuery, lQueryParam);
	}
}
