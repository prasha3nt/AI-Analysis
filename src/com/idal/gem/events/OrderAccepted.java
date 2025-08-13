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
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.WfStatusConstants;
import com.idal.gem.entities.Buyer;
import com.idal.gem.entities.BuyerRating;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.OrderItem;
import com.idal.gem.entities.Seller;
import com.idal.gem.entities.SellerAmcLedgerMaster;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IEpbgService;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IRevenueService;
import com.idal.gem.interfaces.IUtlityWS;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.service.EpbgServiceImpl;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.service.RevenueServiceImpl;
import com.idal.gem.service.UtilityWsImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.JSONUtility;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.ServiceUtil;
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
public class OrderAccepted implements IWorkflowEvent {

	private static final Logger logger = LogManager.getLogger(OrderAccepted.class.getName());

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		if (pEntity.getWfAction() != null && (pEntity.getWfAction()
				.equalsIgnoreCase(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_REJECTED_BY_SELLER)
				|| pEntity.getWfAction()
						.equalsIgnoreCase(WorkflowConstants.GEMORDER_ACTION_PAYMENT_SUCCESS_ORDER_ACCEPTED))) {
			this.orderCancellationRejectBySeller(pEntity);
		} else if (pEntity.getWfAction() != null && (pEntity.getWfAction()
				.equalsIgnoreCase(WorkflowConstants.GEMORDER_ACTION_CANCELLATION_REQUEST_ACCEPTED_BY_SELLER_PCM))) {
			this.cancellationRequestedAcceptedBySeller(pEntity);
		} else {
			this.orderAccepted(pEntity);
		}
	}

	public void orderAccepted(WFEntity pEntity) throws SystemException {
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObejct = new LMDataAccessObject();
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in OrderAccepted execute :: WFEntity Details :: " + pEntity);
		}
		try {
			Order lOrder = (Order) pEntity;
			String lFinancialYear = DateUtility.getFinancialYearFromDateWithoutDate(lOrder.getCreateOn());
			
			// GEMMISC-3748 
			String lBuyingMode = lOrder.getBuying_mode();
			String tenderType=  lOrder.getTender_details().toString();
			JSONObject tenderTypeRec = new JSONObject(tenderType);
			Boolean checkTenderType = false;
			if(tenderTypeRec.has("tender_Type")){
				String typeOfTender = tenderTypeRec.getString("tender_type");
				checkTenderType =true;
			}			
			// BG checks start
			if (StringUtils.isNotBlank(lOrder.getWfAction())
					&& lOrder.getWfAction().equals(WorkflowConstants.GEMC_ORDER_ACTION_ACCEPT_ORDER_WITH_EPBG)) {
				String lContractNumber = lOrder.getContract().getNumber();
				IEpbgService iEpbgService = new EpbgServiceImpl();
				JSONObject lResponse = iEpbgService.checkEpbgStatus(lContractNumber);
				if (JSONUtility.isSuccessResponse(lResponse)) {
					if (lResponse.getString("epbg_status").equals("acceptOrderWithInEpbg")) {
						JSONObject lLedgerResponse = iEpbgService.addLedgerAndUpdateRollup(lContractNumber);
						if (JSONUtility.isSuccessResponse(lLedgerResponse)) {
							// need to confirm, anything else need to be add or not........// completed
						}
					} else if (lResponse.getString("epbg_status").equals("epbgExausting")) {
						JSONObject lLedgerResponse = iEpbgService.addLedgerAndUpdateRollup(lContractNumber);
						if (JSONUtility.isSuccessResponse(lLedgerResponse) && !lLedgerResponse.getBoolean("is_challan_generated")) {
							String lCurrentChallanNumber = lLedgerResponse.getString("current_challan_number");
							// generate the challan
							boolean isEpbgChallanGenerated = iEpbgService.generateEpbgChallanPdf(lCurrentChallanNumber,
									null, new Date(), true);
							if (!isEpbgChallanGenerated) {
								throw new SystemException("301", new Throwable());
							}
						}
					}
				}
			}
			// BG checks end

			// AMC check start
			//start GEMFMT-2838 
			IRevenueService lIRevenueService = new RevenueServiceImpl();
			boolean isSellerPaidAmc = lIRevenueService.isSellerPaidAmc(lOrder.getSeller().getPanNumber(), lFinancialYear);
			Seller lSeller = lOrder.getSeller();
            //start changes for GEMMISC-3649-new
			if ((lOrder.getSeller().getIsExemptedFromTransactionCharges().equalsIgnoreCase("No")
					&& !lIRevenueService.isExemptedFromTc(lOrder)
					&& !lOrder.getAmendment().getAmendment_type().equalsIgnoreCase(WorkflowConstants.AMENDMENT_TYPE_DELIVERY_DATE_EXTENSION)
					&& lOrder.getIsSlabWiseTcApplicable().equalsIgnoreCase("Y") && !isSellerPaidAmc ) ||(  lSeller.getIsCpse().equalsIgnoreCase("1")  && lOrder.getBuyer().getIsCpse().equalsIgnoreCase("1") && !isSellerPaidAmc ) || (!lOrder.getBuying_mode().equalsIgnoreCase("RC")) || (StringUtils.isNotBlank(lBuyingMode) && lBuyingMode.equalsIgnoreCase("tender") && checkTenderType)) {
				//end GEMFMT-2838
				SellerAmcLedgerMaster lSellerAmcLedgerMaster = new SellerAmcLedgerMaster();
				lSellerAmcLedgerMaster.setOrgId(lOrder.getSeller().getOrganizationId());
				lSellerAmcLedgerMaster.setPanNumber(lOrder.getSeller().getPanNumber());
				lSellerAmcLedgerMaster.setContractNumber(lOrder.getContract().getNumber());
				lSellerAmcLedgerMaster.setTotalValue(lOrder.getTotal().getValue());
				lSellerAmcLedgerMaster.setAmcFinancialYear(lFinancialYear);
				lSellerAmcLedgerMaster.setIsActive("Y");
				JSONObject lResponse = lIRevenueService.createSellerAmcLedgerMaster(lSellerAmcLedgerMaster);
				if (!JSONUtility.isSuccessResponse(lResponse)) {
					throw new SystemException("301", new Throwable());
				}
				try {
					BigDecimal lAmcLimit = new BigDecimal(ConfigReader.getProperty("AMC_LIMIT"));
					BigDecimal lRemainingInCurrentFy = lAmcLimit.subtract(new BigDecimal(lIRevenueService
							.getOrderTotalForCurrentFinancialYear(lOrder.getSeller().getPanNumber(),lFinancialYear)));
					// Rollback the orders from WFSC to WFSP
					String lSelectContractQuery = "SELECT contract_number FROM `order` where  createOn >= ? and createOn <= ? and wfStatus = ? and pan_number = ? and is_slab_wise_tc_applicable = ? and totalValue >= ? and contract_number != ? ";
					List<String> lSelectQueryParam = new ArrayList<>();
					String lFinancialYearWithDate = DateUtility.getFinancialYearFromDateWithDate(lOrder.getCreateOn());
					String lFinancialYearDate[] = lFinancialYearWithDate.split("#");
					lSelectQueryParam.add(lFinancialYearDate[0] + " 00:00:00");
					lSelectQueryParam.add(lFinancialYearDate[1] + " 23::59");
					lSelectQueryParam.add(WfStatusConstants.WAITING_FOR_SELLER_CONFIRMATION);
					lSelectQueryParam.add(lOrder.getSeller().getPanNumber());
					lSelectQueryParam.add("Y");
					lSelectQueryParam.add(lRemainingInCurrentFy.toString());
					lSelectQueryParam.add(lOrder.getContract().getNumber());			
					LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
					List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lSelectContractQuery.toString(), lSelectQueryParam);
					if (lDataList != null && lDataList.size() > 0) {
						List<List> itemDataAsArgumentList = new ArrayList<List>();
						String lUpdateOrderQuery = "update `order` set wfStatus = ? where  contract_number = ? ";
						for (int i = 0; i < lDataList.size(); i++) {
							List<String> lUpdateQueryParam = new ArrayList<>();
							try {
								if (StringUtils.isNotBlank(lOrder.getSeller().getOrderTransactionEbgEnabled()) && lOrder.getSeller()
										.getOrderTransactionEbgEnabled().equalsIgnoreCase((WorkflowConstants.GEM_YES))) {
									lUpdateQueryParam.add(WfStatusConstants.WAITING_FOR_EPBG_CONFIRMATION);
								} else {
									lUpdateQueryParam.add(WfStatusConstants.WAITING_FOR_SELLER_PAYMENT);
								}
								lUpdateQueryParam.add(lDataList.get(i).get("contract_number").toString());
								itemDataAsArgumentList.add(lUpdateQueryParam);
							}catch(Exception ex) {
								logger.fatal("Error while executing auto UpdateAndRouteOrder scheduler"+ lOrder.getNumber() , ex);
							}
						}
						int[] numberOfitems = lmDataAccessObject.batchExecution(lUpdateOrderQuery, itemDataAsArgumentList);
						if (logger.isDebugEnabled())
							logger.debug("Rollback the orders from WFSC to WFSP : noOfRowUpdated : " + numberOfitems);
					}
					//int noOfRowUpdated = lmDataAccessObject.executeUpdate(lUpdateOrderQuery, lUpdateQueryParam);
					
				} catch (Exception ex) {
					throw new SystemException("1222", ex);
				}
			}
			
			// AMC check end

			JSONObject lJsonInfiRequest = new JSONObject();
			lJsonInfiRequest.put("contract_number", lOrder.getContract().getNumber());
			if (StringUtils.isNotBlank(lOrder.getWfStage()) && StringUtils.isNotBlank(lOrder.getWfStatus())
					&& lOrder.getWfStage().equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_ACCEPTED)
					&& lOrder.getWfStatus().equalsIgnoreCase(WorkflowConstants.GEMORDER_STAGE_ORDER_ACCEPTED)
					&& lOrder.getAcceptanceDate() == null) {
				
				if(lOrder.getFreightIntesive()=="Y") {
					
					logger.debug("Entering in OrderAccepted execute for freight " +lOrder.getContract().getNumber() + "wfaction" + lOrder.getWfAction());
					logger.debug("Entering in OrderAccepted execute for freight acceptance date  " + new Date());
				}
				lOrder.setAcceptanceDate(new Date());
			}
			lJsonInfiRequest.put("acceptance_date", StringUtils.getDateAsString(lOrder.getAcceptanceDate()));
			JSONObject lJsonOrderAcceptance = new JSONObject();
			String infiAuthToken = ConfigReader.getProperty("INFI_AUTH_TOKEN");
			lJsonOrderAcceptance.put("auth_token", infiAuthToken);
			lJsonOrderAcceptance.put("payload", lJsonInfiRequest);
			String infiOrderAcceptedURL = ConfigReader.getProperty("infiOrderAcceptedURL");

			lConnection = ServiceUtil.getInstance().getConnection();
			lmDataAccessObejct.setConnection(lConnection);

			String queryInsertOrderNotification = QueryHelper.getQueryByName("insert_ordernotification");
			List<String> queryParams = new ArrayList<>();
			queryParams.add(lOrder.getNumber());
			queryParams.add(infiOrderAcceptedURL);
			queryParams.add(lJsonOrderAcceptance.toString());
			queryParams.add("");
			queryParams.add("NEW");
			queryParams.add("orderAccept");

			int rowInsert = lmDataAccessObejct.executeUpdate(queryInsertOrderNotification, queryParams);
			if (rowInsert != 1)
				throw new SystemException("301", new Throwable());

			// ServiceStartDate Reminder Start
			boolean isNotificationRequired = false;
			if (StringUtils.isNotBlank(lOrder.getOffering_type())
					&& WorkflowConstants.ORDER_OFFERING_TYPE_SERVICES.equalsIgnoreCase(lOrder.getOffering_type())
					&& lOrder.getOrderItems() != null && ConfigReader.getProperty("LOGGING_ENABLED") != null
					&& ConfigReader.getProperty("LOGGING_ENABLED").equalsIgnoreCase("YES")) {
				for (OrderItem lOrderItem : lOrder.getOrderItems()) {
					if (lOrderItem != null && StringUtils.isNotBlank(lOrderItem.getVersion())
							&& WorkflowConstants.VERSION_2_0.equalsIgnoreCase(lOrderItem.getVersion())
							&& StringUtils.isNotBlank(lOrderItem.getIsFulfilmentRequired())
							&& "true".equalsIgnoreCase(lOrderItem.getIsFulfilmentRequired())) {
						isNotificationRequired = true;
						break;
					}
				}
			}
			if (isNotificationRequired)
				MailNotificationUtility.serviceStartDateReminderMailToSeller(lOrder);
			// ServiceStartDate Reminder end

			// Buyer Rating start
			if (StringUtils.isNotBlank(lOrder.getWfStage()) && StringUtils.isNotBlank(lOrder.getWfAction())
					&& StringUtils.isNotBlank(lOrder.getBuying_mode())
					&& !lOrder.getBuying_mode().equalsIgnoreCase(WorkflowConstants.BID_ORDER)
					&& !lOrder.getBuying_mode().equalsIgnoreCase(WorkflowConstants.SOFT_BID_ORDER)
					&& !lOrder.getWfStage().equalsIgnoreCase("CancellationRequestedByBuyer")
					&& !lOrder.getWfStage().equalsIgnoreCase("ContractChangeRequested")
					&& !lOrder.getWfAction().equalsIgnoreCase("amendmentRejected")
					&& lOrder.getBuyerCancellationrequestDate() == null) {
				IUtlityWS iUtlityWS = new UtilityWsImpl();
				JSONObject lRequestJson = new JSONObject();
				lRequestJson.put("userId", lOrder.getBuyer().getArxUserId());
				JSONObject lResponseJson = iUtlityWS.getBuyerRatingData(lRequestJson.toString());
				if (JSONUtility.isSuccessResponse(lResponseJson)) {
					IOrderService iOrderService = new OrderServiceImpl();
					Buyer lBuyer = lOrder.getBuyer();
					lBuyer.setBuyerRating(new BuyerRating());
					lBuyer.getBuyerRating()
							.setCrac70Status(lResponseJson.getJSONObject("data").getString("color_number"));
					lBuyer.getBuyerRating()
							.setCrac70Count(lResponseJson.getJSONObject("data").optString("crac_70_count", ""));
					iOrderService.updateBuyerRating(lBuyer);
				}
			}
			// Buyer Rating end
		} catch (Exception e) {
			logger.fatal("Exception in orderAccepted : ", e);
			throw new SystemException("301", e);
		} finally {
			if (lConnection != null) {
				try {
					lConnection.close();
				} catch (SQLException e) {
					logger.fatal("Unable to close connection");
				}
				lmDataAccessObejct.setConnection(null);
			}
		}
	}

	public void orderCancellationRejectBySeller(WFEntity pEntity) {
		Order orderFormEntity = (Order) pEntity;
		String contractNumber = orderFormEntity.getContract().getNumber();
		String reason = orderFormEntity.getSellerResponseOnCancellationRequest();
		JSONObject lAdditionalDetails = null;
		String sellerRemark="";
		if (!StringUtils.isEmpty(orderFormEntity.getAdditionalDetails())) {
			try {
				lAdditionalDetails = new JSONObject(orderFormEntity.getAdditionalDetails());
				sellerRemark=lAdditionalDetails.optString("seller_remark");
			} catch (JSONException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
		JSONObject inputJSON = new JSONObject();
		try {
			JSONObject payload = new JSONObject();
			payload.put("contract_number", contractNumber);
			payload.put("cancellation_response", "rejected");
			payload.put("reason", reason);
			if(!StringUtils.isEmpty(sellerRemark)) {
				payload.put("rejection_remarks", sellerRemark);
			}
			inputJSON.put("payload", payload);
			inputJSON.put("auth_token", ConfigReader.getProperty("INFI_AUTH_TOKEN"));

			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			String url = ConfigReader.getProperty("infi_url_seller_response_on_order_cancellation");

			String queryInsertOrderNotification = QueryHelper.getQueryByName("insert_ordernotification");
			List<String> queryParams = new ArrayList<String>();
			queryParams.add(inputJSON.getJSONObject("payload").getString("contract_number"));
			queryParams.add(url);
			queryParams.add(inputJSON.toString());
			queryParams.add("");
			queryParams.add("NEW");
			queryParams.add("SellerResponseOnOrderCancellation");

			int rowInsert = lmDataAccessObject.executeUpdate(queryInsertOrderNotification, queryParams);
			if (rowInsert < 0) {
				logger.fatal("No row is inserted for this notification ");
			}
		} catch (JSONException jsonException) {
			logger.fatal("Exception while preparejson to send in notification");
		} catch (SystemException systemException) {
			logger.fatal("Exception while getting property from data base :: ", systemException);
		} catch (Exception exception) {
			logger.fatal(
					"Exception while putting data in to order notification table :: HINT:- Data base exception :: ",
					exception);
		}
	}

	private void cancellationRequestedAcceptedBySeller(WFEntity pEntity) {
		Order orderFormEntity = (Order) pEntity;
		String contractNumber = orderFormEntity.getContract().getNumber();
		String reason = orderFormEntity.getSellerResponseOnCancellationRequest();
		JSONObject inputJSON = new JSONObject();
		try {
			JSONObject payload = new JSONObject();
			payload.put("contract_number", contractNumber);
			payload.put("cancellation_response", "accepted");
			payload.put("reason", reason);

			inputJSON.put("payload", payload);
			inputJSON.put("auth_token", ConfigReader.getProperty("INFI_AUTH_TOKEN"));

			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			String url = ConfigReader.getProperty("infi_url_seller_response_on_order_cancellation");

			String queryInsertOrderNotification = QueryHelper.getQueryByName("insert_ordernotification");
			List<String> queryParams = new ArrayList<String>();
			queryParams.add(inputJSON.getJSONObject("payload").getString("contract_number"));
			queryParams.add(url);
			queryParams.add(inputJSON.toString());
			queryParams.add("");
			queryParams.add("NEW");
			queryParams.add("SellerResponseOnOrderCancellation");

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
	}
}
