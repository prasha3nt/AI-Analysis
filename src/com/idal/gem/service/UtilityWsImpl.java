/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.service;

import java.math.BigDecimal;
import java.net.UnknownHostException;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.ws.rs.core.MediaType;

import org.apache.commons.collections.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.idal.gem.constants.ErrorMessageConstants;
import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.constants.WfActionConstants;
import com.idal.gem.database.DatabaseRequest;
import com.idal.gem.entities.ChallanMaster;
import com.idal.gem.entities.Duration;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.Seller;
import com.idal.gem.entities.ServiceLog;
import com.idal.gem.entities.StartupRunway;
import com.idal.gem.events.GenerateEpbgPaymentReceipt;
import com.idal.gem.events.GeneratePaymentReceipt;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IEpbgService;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IUtlityWS;
import com.idal.gem.tools.AESUtility;
import com.idal.gem.tools.AdminUtility;
import com.idal.gem.tools.ArxUtility;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.EncryptionUtility;
import com.idal.gem.tools.JSONUtility;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.TransactionManager;
import com.idal.gem.tools.WorkflowConstants;
import com.idal.gem.ws.ShipmentService;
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
public class UtilityWsImpl implements IUtlityWS {

	private static Logger logger = LogManager.getLogger(UtilityWsImpl.class.getName());
	
	@Override
	public JSONObject updateHSN(JSONObject pInput) {
		if(logger.isDebugEnabled())
			logger.debug("Entering in updateHSN in implementation class " + pInput);
		
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		SystemException exceptionList = new SystemException("1200","");
		JSONObject response = new JSONObject();
		try
		{
			String columnValue = null;
			String orderItemId = null;
			String variantId = null;
			String lHSNCode = "";
			String columnName = null;
			Seller sellerDetail = new Seller();
			String sellerOrganizationId = "";
			String companyId = "";
			
			OrderServiceImpl orderService = new OrderServiceImpl();
			
			if(pInput.has("variant_id") && !pInput.getString("variant_id").equalsIgnoreCase(""))
			{
				variantId = pInput.getString("variant_id");
				columnName = "variant_id";
				columnValue = variantId;
			}
			
			if(pInput.has("order_item_id") && !pInput.getString("order_item_id").equalsIgnoreCase(""))
			{
				orderItemId = pInput.getString("order_item_id");
				columnName = "id";
				columnValue = orderItemId;
			}
			
			if(pInput.has("hsn_code") && !pInput.getString("hsn_code").equalsIgnoreCase(""))
			{
				lHSNCode = pInput.getString("hsn_code");
			}
			else
			{
				exceptionList.addException(new SystemException("1202", new Throwable()));
			}
			if(pInput.has("company_id") && !pInput.getString("company_id").equalsIgnoreCase(""))
			{
				companyId = pInput.getString("company_id");
				sellerDetail.setCompany_id(companyId);
			}
			else
			{
				exceptionList.addException(new SystemException("1203", new Throwable()));
			}
			orderService.getUserDetails(sellerDetail.getCompany_id(), orderService.getUserTicket(), sellerDetail);
			sellerOrganizationId = sellerDetail.getOrganizationId();
			if(exceptionList.getListException() != null)
			{
				
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				response.put(WorkflowConstants.RESPONSE_MESSAGE, exceptionList.getListException());
			}
			
			StringBuilder queryBuilder = new StringBuilder();
			queryBuilder.append("update orderitem as OI1 set OI1.HSNCode = ? where OI1.");
			queryBuilder.append(columnName);
			queryBuilder.append(" = ? and OI1.id in (select id from (select * from orderitem) as OI2 where OI2.contract_number in (select contract_number from `order` where organization_id = ?));");
			List<String> paramUpdateOrderitemHSN = new ArrayList<>();
			paramUpdateOrderitemHSN.add(lHSNCode);
			paramUpdateOrderitemHSN.add(columnValue);
			paramUpdateOrderitemHSN.add(sellerOrganizationId);
			
			int updatedOrderItemHSNRow = lmDataAccessObject.executeUpdate(queryBuilder.toString(), paramUpdateOrderitemHSN);
			
			if(updatedOrderItemHSNRow > 0)
			{
					response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					response.put(WorkflowConstants.RESPONSE_MESSAGE, "HSN updated Successfully");
			}else{
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				response.put(WorkflowConstants.RESPONSE_MESSAGE, "No data found for update");
			}
		}
		catch(Exception e)
		{
			try
			{
				response.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				response.put(WorkflowConstants.RESPONSE_MESSAGE, "Unable to Update HSN code");
				logger.fatal("Exception while update HSN :: ",e);
			}
			catch(Exception a)
			{
				
			}
		}
		return response;
	}

	@Override
	public JSONObject generateOTP(String pInputDetails) throws UnknownHostException, SystemException {
		if (logger.isDebugEnabled())
			logger.debug("Entering in generateOTP : ");

		JSONObject lResponse = new JSONObject();
		if (isGenerateOtpJsonValid(pInputDetails)) {
			try {
				JSONObject lRequest = new JSONObject(pInputDetails);
				JSONObject lRequestToGenerateOtp = new JSONObject();
				OrderServiceImpl lOrderServiceImpl = new OrderServiceImpl();
				String lUserTicket = lOrderServiceImpl.getUserTicket();
				String lOtpReference = "";
				String lAction = "";
				if (lRequest.has("otp_reference") && StringUtils.isNotBlank(lRequest.getString("otp_reference")))
					lOtpReference = lRequest.getString("otp_reference");
				else {
					StringBuilder sb = new StringBuilder();
					int lCurrentTimeStamp = (int) new Date().getTime();
					long lReferenceNumber = (lCurrentTimeStamp * lRequest.getLong("organization_id")) ;
					sb.append("OFOTP");
					sb.append("-");
					sb.append(lRequest.getString(WorkflowConstants.DB_CONTRACT_NUMBER));
					sb.append("-");
					sb.append(lReferenceNumber);
					lOtpReference = sb.toString();
				}
				if (lRequest.has("action") && StringUtils.isNotBlank(lRequest.getString("action")))
					lAction = lRequest.getString("action");
				lRequestToGenerateOtp.put("userTicket", lUserTicket);
				lRequestToGenerateOtp.put("otpIpaddress", lRequest.get("otp_ip_address"));
				lRequestToGenerateOtp.put(WorkflowConstants.USER_ID, lRequest.get("user_id"));
				lRequestToGenerateOtp.put("otpReference", lOtpReference);
				lRequestToGenerateOtp.put("otpResend", lRequest.get("otp_resend"));

				if(logger.isDebugEnabled())
					logger.debug("lRequestToGenerateOtp : "+ lRequestToGenerateOtp);

				String lArxGenerateOtpUrl = ConfigReader.getProperty("ArxGenerateOTP");
				String lArxGenerateOtpResponseString = WebServiceUtil.getResponse(lArxGenerateOtpUrl, lRequestToGenerateOtp.toString(), WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON, WorkflowConstants.REQUEST_TYPE_POST);

				if(logger.isDebugEnabled())
					logger.debug("lArxGenerateOtpResponseString : "+ lArxGenerateOtpResponseString);

				if (StringUtils.isNotBlank(lArxGenerateOtpResponseString)) {
					JSONObject lArxGenerateOtpResponseJson = new JSONObject(lArxGenerateOtpResponseString);
					if (lArxGenerateOtpResponseJson.has("serviceStatusResponse")) {
						JSONObject lServiceStatusResponseJson = lArxGenerateOtpResponseJson.getJSONObject("serviceStatusResponse");
						if (lServiceStatusResponseJson.has("responseCode") && lServiceStatusResponseJson.get("responseCode") != null) {
							if (lServiceStatusResponseJson.getInt("responseCode") == 0) {
								lResponse.put("otp_reference", lOtpReference);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put("arx_response_code", lServiceStatusResponseJson.get("responseCode"));
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lServiceStatusResponseJson.get("responseMsg"));
							} else {
								lResponse.put("otp_reference", lOtpReference);
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put("arx_response_code", lServiceStatusResponseJson.get("responseCode"));
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lServiceStatusResponseJson.get("responseMsg"));
							}
						}
					}
				}
				Map<String, String> lOtpNotificationQueryParamMap = new HashMap<>();
				lOtpNotificationQueryParamMap.put("otp_reference", lOtpReference);
				lOtpNotificationQueryParamMap.put("input", lRequestToGenerateOtp.toString());
				lOtpNotificationQueryParamMap.put("output", lArxGenerateOtpResponseString);
				lOtpNotificationQueryParamMap.put(LiteralConstants.URL, lArxGenerateOtpUrl);
				lOtpNotificationQueryParamMap.put("action", lAction);
				addOtpReference(lOtpNotificationQueryParamMap);
			} catch (JSONException e) {
				logger.fatal("Exception in generateOTP : ", e);
			}
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving generateOTP : " + lResponse.toString());

		return lResponse;
	}

	private boolean isGenerateOtpJsonValid(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in isGenerateOtpJsonValid : ");

		boolean isValidate = true;
		try {
			JSONObject lResponse = new JSONObject(pInputDetails);
		} catch (JSONException e) {
			logger.fatal("Exception in isGenerateOtpJsonValid : ", e);
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving isGenerateOtpJsonValid : isValidate : " + isValidate);
		
		return isValidate;
	}

	@Override
	public JSONObject validateOTP(String pInputDetails) throws UnknownHostException, SystemException {
		if (logger.isDebugEnabled())
			logger.debug("Entering in validateOTP : ");

		JSONObject lResponse = new JSONObject();
		if (isValidateOtpJsonValid(pInputDetails)) {
			try {
				JSONObject lRequest = new JSONObject(pInputDetails);
				JSONObject lRequestToValidateOtp = new JSONObject();
				OrderServiceImpl lOrderServiceImpl = new OrderServiceImpl();
				String lUserTicket = lOrderServiceImpl.getUserTicket();
				String lOtpReference = "";
				String lAction = "";
				if (lRequest.has("otp_reference") && StringUtils.isNotBlank(lRequest.getString("otp_reference")))
					lOtpReference = lRequest.getString("otp_reference");
				if (lRequest.has("action") && StringUtils.isNotBlank(lRequest.getString("action")))
					lAction = lRequest.getString("action");
				lRequestToValidateOtp.put("userTicket", lUserTicket);
				lRequestToValidateOtp.put("otpIpaddress", lRequest.get("otp_ip_address"));
				lRequestToValidateOtp.put(WorkflowConstants.USER_ID, lRequest.get("user_id"));
				lRequestToValidateOtp.put("otpReference", lOtpReference);
				lRequestToValidateOtp.put("otp", lRequest.get("otp"));

				if(logger.isDebugEnabled())
					logger.debug("lRequestToValidateOtp : "+ lRequestToValidateOtp);

				String lArxValidateOtpUrl = ConfigReader.getProperty("ArxValidateOTP");
				String lArxValidateOtpResponseString = WebServiceUtil.getResponse(lArxValidateOtpUrl, lRequestToValidateOtp.toString(), WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON, WorkflowConstants.REQUEST_TYPE_POST);

				if(logger.isDebugEnabled())
					logger.debug("lArxValidateOtpResponseString : "+ lArxValidateOtpResponseString);

				if (StringUtils.isNotBlank(lArxValidateOtpResponseString)) {
					JSONObject lArxValidateOtpResponseJson = new JSONObject(lArxValidateOtpResponseString);
					if (lArxValidateOtpResponseJson.has("responseCode") && lArxValidateOtpResponseJson.get("responseCode") != null) {
						if (lArxValidateOtpResponseJson.getInt("responseCode") == 0) {
							lResponse.put("otp_reference", lOtpReference);
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put("arx_response_code", lArxValidateOtpResponseJson.get("responseCode"));
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lArxValidateOtpResponseJson.get("responseMsg"));
						} else {
							lResponse.put("otp_reference", lOtpReference);
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put("arx_response_code", lArxValidateOtpResponseJson.get("responseCode"));
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lArxValidateOtpResponseJson.get("responseMsg"));
						}
					}
				}
				Map<String, String> lOtpNotificationQueryParamMap = new HashMap<>();
				lOtpNotificationQueryParamMap.put("otp_reference", lOtpReference);
				lOtpNotificationQueryParamMap.put("input", lRequestToValidateOtp.toString());
				lOtpNotificationQueryParamMap.put("output", lArxValidateOtpResponseString);
				lOtpNotificationQueryParamMap.put(LiteralConstants.URL, lArxValidateOtpUrl);
				lOtpNotificationQueryParamMap.put("action", lAction);
				addOtpReference(lOtpNotificationQueryParamMap);
			} catch (JSONException e) {
				logger.fatal("Exception in validateOTP : ", e);
			}
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving validateOTP : " + lResponse.toString());
		return lResponse;
	}

	private boolean isValidateOtpJsonValid(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in isValidateOtpJsonValid : ");

		boolean isValidate = true;
		try {
			JSONObject lResponse = new JSONObject(pInputDetails);
		} catch (JSONException e) {
			logger.fatal("Exception in isValidateOtpJsonValid : ", e);
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving isValidateOtpJsonValid : isValidate : " + isValidate);
		
		return isValidate;
	}

	/**
	 * 
	 * @param pOtpNotificationQueryParamMap
	 */
	private void addOtpReference(Map<String, String> pOtpNotificationQueryParamMap) {
		String lOtpNotificationInsertQuery = "insert into otp_notification(otp_reference, `input`, `output`, `url`, `action`) values (?,?,?,?,?)";
		List<String> lOtpNotificationQueryParam = new ArrayList<>();
		lOtpNotificationQueryParam.add(pOtpNotificationQueryParamMap.get("otp_reference"));
		lOtpNotificationQueryParam.add(pOtpNotificationQueryParamMap.get("input"));
		lOtpNotificationQueryParam.add(pOtpNotificationQueryParamMap.get("output"));
		lOtpNotificationQueryParam.add(pOtpNotificationQueryParamMap.get(LiteralConstants.URL));
		lOtpNotificationQueryParam.add(pOtpNotificationQueryParamMap.get("action"));
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			lmDataAccessObject.executeUpdate(lOtpNotificationInsertQuery, lOtpNotificationQueryParam);
		} catch (Exception e) {
			logger.fatal("Exception in addOtpReference : ", e);
		}
	}

	@Override
	public JSONObject generatePaymentReceipt(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in generatePaymentReceipt");

		JSONObject lResponse = new JSONObject();
		try {
			lResponse = validateGeneratePaymentReceiptJSON(pInputDetails);
			if (JSONUtility.isSuccessResponse(lResponse)) {
				JSONObject lRequest = new JSONObject(pInputDetails);
				if (lRequest.getString("type").equalsIgnoreCase("TC")) {
					if (lRequest.getString("isDataAlreadyExist").equalsIgnoreCase("Y")) {
						String lContractNumber = lRequest.getString(WorkflowConstants.DB_CONTRACT_NUMBER);
						IOrderService iOrderService = new OrderServiceImpl();
						Order lDbOrder = iOrderService.getOrder(lContractNumber);
						if (lDbOrder != null) {
							if (lRequest.getString("isAddressNeedToUpdate").equalsIgnoreCase("Y")) {
								if (StringUtils.isNotBlank(lDbOrder.getPaymentId())
										&& !lDbOrder.getPaymentId().equalsIgnoreCase("-1")
										&& !lDbOrder.getWfStatus().equalsIgnoreCase("WaitingForSellerPayment")
										&& !lDbOrder.getWfStatus().equalsIgnoreCase("WaitingForPaymentConfirmation")) {
									JSONObject lSellerAddressJson = lRequest.getJSONObject(LiteralConstants.SELLER_ADDRESS);
									String lOrderPaymentTransactionUpdate = "update order_payment_transaction set SELLER_ADDRESS = ? where PAYMENT_ID = ? and CONTRACT_NUMBER = ? limit 1";
									List<String> lOrderPaymentTransactionInputParam = new ArrayList<>();
									lOrderPaymentTransactionInputParam.add(lSellerAddressJson.toString());
									lOrderPaymentTransactionInputParam.add(lDbOrder.getPaymentId());
									lOrderPaymentTransactionInputParam.add(lDbOrder.getContract().getNumber());
									LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
									int lNumberOfRowUpdated = lmDataAccessObject.executeUpdate(lOrderPaymentTransactionUpdate, lOrderPaymentTransactionInputParam);
									if (lNumberOfRowUpdated == 1) {
										GeneratePaymentReceipt generatePaymentReceipt = new GeneratePaymentReceipt();
										lDbOrder.setWfAction(WfActionConstants.paymentSuccessful);
										generatePaymentReceipt.execute(lDbOrder);
										logger.debug("Payment receipt generated for Order number " + lContractNumber + " successfully");
										lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
										lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Payment receipt generated for Order number " + lContractNumber + " successfully");
										return lResponse;
									} else {
										lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
										lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "SELLER_ADDRESS is not updated");
										return lResponse;
									}
								} else {
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No payment id is available for this contract number.");
									return lResponse;
								}
							}
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order does not exist.");
							return lResponse;
						}
					} else if (lRequest.getString("isDataAlreadyExist").equalsIgnoreCase("N")) {
						String lContractNumber = lRequest.getString(WorkflowConstants.DB_CONTRACT_NUMBER);
						IOrderService iOrderService = new OrderServiceImpl();
						Order lDbOrder = iOrderService.getOrder(lContractNumber);
						TransactionManager lTransactionManager = new TransactionManager();
						if (lDbOrder != null && lDbOrder.getWfStatus().equals("WaitingForSellerPayment")) {
							Date lDateTransactionDate = new Date();
							Long lCurrentTimeInMillSeconds = lDateTransactionDate.getTime();
							String lPaymentId = lCurrentTimeInMillSeconds.toString();
							String lBillNumber = lCurrentTimeInMillSeconds.toString();
							String lBuyerId = lDbOrder.getBuyer().getArxUserId();
							JSONObject lSellerAddressJson = lRequest.getJSONObject(LiteralConstants.SELLER_ADDRESS);
							String lState = lSellerAddressJson.optString("state", "");
							String lTanNumber = lRequest.optString("tan_no");
							boolean isTdsApplicable = StringUtils.isNotBlank(lTanNumber);
							JSONObject lTransactionChargeDetails = iOrderService.getTaxPercentage(lContractNumber, lState, isTdsApplicable);
							BigDecimal lBigDecimalTransactionCharge = new BigDecimal(lTransactionChargeDetails.get("TOTAL_TRANSACTION_CHARGE").toString());
							int lReceiptNumber = iOrderService.getOrderPaymentReceiptNumber();
							Calendar now = Calendar.getInstance();
							int year = now.get(Calendar.YEAR);
							String yearInString = String.valueOf(year);
							String lGemReceiptNumber = "GEM-" + yearInString + "-" + lReceiptNumber;
							lTransactionManager.begin();
							LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
							String lStrInsertPaymentTransaction = "insert into order_payment_transaction(payment_id,bill_number,contract_number,transaction_date,amount,buyer_id,cgst,sgst,igst,cess,amount_without_tax,percentage_charge,percentage_cgst,percentage_sgst,percentage_igst,percentage_cess,TRANSACTION_STATUS,REQUEST_DATA,SELLER_ADDRESS,invoice_number) values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
							List<String> lOrderPaymentTransactionParamList = new ArrayList<>();
							lOrderPaymentTransactionParamList.add(lPaymentId);
							lOrderPaymentTransactionParamList.add(lBillNumber);
							lOrderPaymentTransactionParamList.add(lContractNumber);
							lOrderPaymentTransactionParamList.add(StringUtils.getDateAsString(lDateTransactionDate));
							lOrderPaymentTransactionParamList.add(lBigDecimalTransactionCharge.toString());
							lOrderPaymentTransactionParamList.add(lBuyerId);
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
							lOrderPaymentTransactionParamList.add("Success");
							lOrderPaymentTransactionParamList.add("Offline");
							lOrderPaymentTransactionParamList.add(lSellerAddressJson.toString());
							lOrderPaymentTransactionParamList.add(lGemReceiptNumber);

							int lQueryStatus = lmDataAccessObject.executeUpdate(lStrInsertPaymentTransaction, lOrderPaymentTransactionParamList);
							if(lQueryStatus != 1)
								throw new SystemException("1000","Unable to intitiate payment transaction");

							lDbOrder.setWfAction(WfActionConstants.paymentSuccessful);
							lDbOrder.setPaymentId(lPaymentId);
							lDbOrder.setPaymentTransactionCharge(lBigDecimalTransactionCharge);
							lResponse = iOrderService.updateOrderPaymentStatus(lDbOrder);
							if (JSONUtility.isSuccessResponse(lResponse)) {
								lTransactionManager.commit();
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Payment receipt generated for order number " + lContractNumber + " successfully");
								return lResponse;
							} else {
								lTransactionManager.rollback();
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order payment status not updated");
								return lResponse;
							}
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order should be in WaitingForSellerPayment status.");
						}
					}
				} else if (lRequest.getString("type").equalsIgnoreCase("EPBG")) {
					if (lRequest.getString("isDataAlreadyExist").equalsIgnoreCase("Y")) {
						String lChallanNumber = lRequest.getString(LiteralConstants.CHALLAN_NUMBER);
						IEpbgService iEpbgService = new EpbgServiceImpl();
						ChallanMaster lDbChallanMaster = iEpbgService.getChallan(lChallanNumber);
						if (lDbChallanMaster != null) {
							if (lRequest.getString("isAddressNeedToUpdate").equalsIgnoreCase("Y")) {
								if (StringUtils.isNotBlank(lDbChallanMaster.getPaymentId())
										&& !lDbChallanMaster.getPaymentId().equalsIgnoreCase("-1")) {
									JSONObject lSellerAddressJson = lRequest.getJSONObject(LiteralConstants.SELLER_ADDRESS);
									String lPaymentTransactionUpdate = "update ot_payment_transaction set seller_address = ? where payment_id = ? and challan_number = ? limit 1";
									List<String> lPaymentTransactionInputParam = new ArrayList<>();
									lPaymentTransactionInputParam.add(lSellerAddressJson.toString());
									lPaymentTransactionInputParam.add(lDbChallanMaster.getPaymentId());
									lPaymentTransactionInputParam.add(lChallanNumber);
									LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
									int lNumberOfRowUpdated = lmDataAccessObject.executeUpdate(lPaymentTransactionUpdate, lPaymentTransactionInputParam);
									if (lNumberOfRowUpdated == 1) {
										GenerateEpbgPaymentReceipt lGenerateEpbgPaymentReceipt = new GenerateEpbgPaymentReceipt();
										lDbChallanMaster.setWfAction(WfActionConstants.paymentSuccessful);
										boolean isPdfGenerated = lGenerateEpbgPaymentReceipt.generateEpbgPaymentReceipt(lDbChallanMaster);
										if (isPdfGenerated) {
											logger.debug("Payment receipt generated for challan number " + lChallanNumber + " successfully");
											lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
											lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Payment receipt generated for challan number " + lChallanNumber + " successfully");
											return lResponse;
										} else {
											lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
											lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Payment receipt not generated for challan number " + lChallanNumber);
											return lResponse;
										}
									} else {
										lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
										lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "SELLER_ADDRESS is not updated");
										return lResponse;
									}
								} else {
									lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
									lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No payment id is available for this challan number.");
									return lResponse;
								}
							}
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Challan does not exist.");
							return lResponse;
						}
					} else if (lRequest.getString("isDataAlreadyExist").equalsIgnoreCase("N")) {
						// TODO
						String lChallanNumber = lRequest.getString(LiteralConstants.CHALLAN_NUMBER);
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No Ledger Data found for Challan " + lChallanNumber);
						return lResponse;
					}
				} else if (lRequest.getString("type").equalsIgnoreCase("CHALLAN")) {
					if (lRequest.getString("isDataAlreadyExist").equalsIgnoreCase("Y")) {
						String lChallanNumber = lRequest.getString(LiteralConstants.CHALLAN_NUMBER);
						String lGemChallanNumber = lRequest.getString(LiteralConstants.GEM_CHALLAN_NUMBER);
						String lChallanDate = lRequest.getString("challan_date");
						Date lDate = new SimpleDateFormat(WorkflowConstants.DATE_PATTERN).parse(lChallanDate);
						IEpbgService iEpbgService = new EpbgServiceImpl();
						ChallanMaster lDbChallanMaster = iEpbgService.getChallan(lChallanNumber);
						if (lDbChallanMaster != null) {
							boolean isPdfGenerated = iEpbgService.generateEpbgChallanPdf(lChallanNumber, lGemChallanNumber, lDate, false);
							if (isPdfGenerated) {
								logger.debug("Challan generated for challan number " + lChallanNumber + " successfully");
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Challan generated for challan number " + lChallanNumber + " successfully");
								return lResponse;
							} else {
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,"Challan not generated for challan number " + lChallanNumber);
								return lResponse;
							}
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Challan does not exist.");
							return lResponse;
						}
					} else if (lRequest.getString("isDataAlreadyExist").equalsIgnoreCase("N")) {
						// TODO
						String lChallanNumber = lRequest.getString(LiteralConstants.CHALLAN_NUMBER);
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No Ledger Data found for Challan " + lChallanNumber);
						return lResponse;
					}
				}
			}
		} catch (JSONException e) {
			logger.fatal("Exception in generatePaymentReceipt : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in generatePaymentReceipt : ", e1);
			}
		} catch (Exception e) {
			logger.fatal("Exception in generatePaymentReceipt :: ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in generatePaymentReceipt :: ", e1);
			}
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving generatePaymentReceipt : " + lResponse);

		return lResponse;
	}

	@Override
	public JSONObject validateGeneratePaymentReceiptJSON(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in validateGeneratePaymentReceiptJSON");

		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lRequest = new JSONObject(pInputDetails);
			if (lRequest != null && !lRequest.isNull("type")) {
				if (lRequest.getString("type").equalsIgnoreCase("TC")) {
					if (!lRequest.isNull("isDataAlreadyExist")
							&& (lRequest.getString("isDataAlreadyExist").equalsIgnoreCase("Y")
									|| lRequest.getString("isDataAlreadyExist").equalsIgnoreCase("N"))) {
						if (!lRequest.isNull(WorkflowConstants.DB_CONTRACT_NUMBER)) {

						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid value for contract_number");
							return lResponse;
						}
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid value for isDataAlreadyExist");
						return lResponse;
					}
					if (!lRequest.isNull("isAddressNeedToUpdate")
							&& lRequest.getString("isAddressNeedToUpdate").equalsIgnoreCase("Y")) {
						if (!lRequest.isNull(LiteralConstants.SELLER_ADDRESS)) {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Valid value for seller_address");
							return lResponse;
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid value for seller_address");
							return lResponse;
						}
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid value for isAddressNeedToUpdate");
						return lResponse;
					}
				} else if (lRequest.getString("type").equalsIgnoreCase("EPBG")) {
					if (!lRequest.isNull("isDataAlreadyExist")
							&& lRequest.getString("isDataAlreadyExist").equalsIgnoreCase("Y")) {
						if (!lRequest.isNull(LiteralConstants.CHALLAN_NUMBER)) {

						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid value for challan_number");
							return lResponse;
						}
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid value for isDataAlreadyExist");
						return lResponse;
					}
					if (!lRequest.isNull("isAddressNeedToUpdate")
							&& lRequest.getString("isAddressNeedToUpdate").equalsIgnoreCase("Y")) {
						if (!lRequest.isNull(LiteralConstants.SELLER_ADDRESS)) {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Valid value for seller_address");
							return lResponse;
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid value for seller_address");
							return lResponse;
						}
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid value for isAddressNeedToUpdate");
						return lResponse;
					}
				} else if (lRequest.getString("type").equalsIgnoreCase("CHALLAN")) {
					if (!lRequest.isNull("isDataAlreadyExist")
							&& lRequest.getString("isDataAlreadyExist").equalsIgnoreCase("Y")) {
						if (!lRequest.isNull(LiteralConstants.CHALLAN_NUMBER)) {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Valid value for challan_number");
							return lResponse;
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid value for challan_number");
							return lResponse;
						}
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid value for isDataAlreadyExist");
						return lResponse;
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid value for type");
					return lResponse;
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid value for type");
				return lResponse;
			}
		} catch (JSONException e) {
			logger.fatal("Exception in validateGeneratePaymentReceiptJSON : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
				return lResponse;
			} catch (JSONException e1) {
				logger.fatal("JSONException in validateGeneratePaymentReceiptJSON : ", e1);
			}
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving validateGeneratePaymentReceiptJSON : " + lResponse);

		return lResponse;
	}

	@Override
	public JSONObject getBuyerRatingData(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getBuyerRatingData");

		JSONObject lResponse = new JSONObject();
		try {
			if (isBuyerRatingJsonValid(pInputDetails))  {
				JSONObject lRequestedJson = new JSONObject(pInputDetails);
				OrderServiceImpl lOrderService = new OrderServiceImpl();
				JSONObject lRequestJson = new JSONObject();
				lRequestJson.put("ticket", lOrderService.getUserTicket());
				lRequestJson.put(WorkflowConstants.USER_ID, lRequestedJson.getString(WorkflowConstants.USER_ID));
				lRequestJson.put("userAttributes", "crac_40_status,crac_40_count,crac_70_count,crac_70_status");
				ClientResponse lClientResponse = WebServiceUtil.getClientResponse(
						ConfigReader.getProperty("ArxLoggedInUserInfo"), lRequestJson.toString(),
						MediaType.APPLICATION_JSON);
				if (lClientResponse.getStatus() == Status.OK.getStatusCode()) {
					JSONObject lResponseJson = new JSONObject(lClientResponse.getEntity(String.class));
					JSONObject lServiceStatusResponseJson = (JSONObject) lResponseJson.get("serviceStatusResponse");
					int lResponseCode = lServiceStatusResponseJson.getInt("responseCode");
					String lResponseMsg = lServiceStatusResponseJson.getString("responseMsg");
					JSONObject lDataJson = new JSONObject();
					if (lResponseCode == 0) {
						JSONObject lExtraAttributeJson = lResponseJson.getJSONObject("extraAttribute");
						String lCrac70Status = "";
						if (lExtraAttributeJson != null && (lExtraAttributeJson.has("crac_40_status")
								|| lExtraAttributeJson.has("crac_40_count") || lExtraAttributeJson.has("crac_70_status")
								|| lExtraAttributeJson.has("crac_70_count"))) {
							if (lExtraAttributeJson.has("crac_40_status"))
								lDataJson.put("crac_40_status", lExtraAttributeJson.getString("crac_40_status"));
							if (lExtraAttributeJson.has("crac_40_count"))
								lDataJson.put("crac_40_count", lExtraAttributeJson.getString("crac_40_count"));
							if (lExtraAttributeJson.has("crac_70_status")) {
								lCrac70Status = lExtraAttributeJson.getString("crac_70_status");
								lDataJson.put("crac_70_status", lCrac70Status);
							}
							if (lExtraAttributeJson.has("crac_70_count"))
								lDataJson.put("crac_70_count", lExtraAttributeJson.getString("crac_70_count"));

							String lColorNumber = StringUtils.getNumberByColor(lExtraAttributeJson.getString("crac_70_status"));
							boolean isIconRequired = false;
							if (StringUtils.isNotBlank(lColorNumber) && lColorNumber.equals("0"))
								isIconRequired = true;
							lDataJson.put("is_icon_required", isIconRequired);
							if (!StringUtils.isNotBlank(lColorNumber))
								lColorNumber = lCrac70Status;
							lDataJson.put("color_number", lColorNumber);
							lResponse.put(LiteralConstants.DATA, lDataJson);
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No data found");
						}
					} else if (lResponseCode > 0) {
						SystemException systemExceptionStatus = new SystemException("249", lResponseMsg);
						logger.fatal("Error while getting buyer information from ARX" + lResponseCode + "-" + lResponseMsg);
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lResponseMsg);
						throw systemExceptionStatus;
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No data found");
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid request");
			}
		} catch (UnknownHostException | JSONException | SystemException e) {
			logger.fatal("Exception in getBuyerRatingData : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No data found");
			} catch (JSONException jsonException) {
				logger.fatal("Exception in getBuyerRatingData : while converting the failure response into json object : ", jsonException);
			}
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving getBuyerRatingData : " + lResponse);

		return lResponse;
	}

	private boolean isBuyerRatingJsonValid(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in isBuyerRatingJsonValid : ");

		boolean isValidate = false;
		if (StringUtils.isNotBlank(pInputDetails)) {
			try {
				JSONObject lRequestJson = new JSONObject(pInputDetails);
				if (lRequestJson.has(WorkflowConstants.USER_ID) && StringUtils.isNotBlank(lRequestJson.getString(WorkflowConstants.USER_ID)))
					isValidate = true;
			} catch (JSONException e) {
				logger.fatal("Exception in isBuyerRatingJsonValid : ", e);
			}
		}
		if (logger.isDebugEnabled())
			logger.debug("Leaving isBuyerRatingJsonValid : isValidate : " + isValidate);

		return isValidate;
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	@Override
	public JSONObject doStartupRunway(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in doStartupRunway : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lValidatedJson = validateDoStartupRunWayJson(pInputDetails);
			if (JSONUtility.isSuccessResponse(lValidatedJson)) {
				StartupRunway lStartupRunway = (StartupRunway) StringUtils.convertJsonToEntity(pInputDetails, StartupRunway.class);
				if (lStartupRunway.getAction().equalsIgnoreCase("read")) {
					boolean isDataAlreadyExist = false;
					String lReadStartupRunwayQuery = "select * from startup_runway where arx_seller_id = ?";
					List<String> lReadStartupRunwayInputParam = new ArrayList<>();
					lReadStartupRunwayInputParam.add(lStartupRunway.getArxSellerId());
					LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
					List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lReadStartupRunwayQuery,
							lReadStartupRunwayInputParam);
					JSONArray lJSONArray = new JSONArray();
					if (StringUtils.isNotEmpty(lDataList)) {
						HashMap<String, Object> lDataMap = lDataList.get(0);
						Set<String> lKeys = lDataMap.keySet();
						for (HashMap<String, Object> dataMap : lDataList) {
							JSONObject lJsonObject = new JSONObject();
							for (String key : lKeys) {
								lJsonObject.put(key, dataMap.get(key));
							}
							lJSONArray.put(lJsonObject);
						}
						isDataAlreadyExist = true;
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No data found");
					}
					JSONObject lMetaJson = new JSONObject();
					JSONObject lRequestJson = new JSONObject(pInputDetails);
					lMetaJson.put("request", lRequestJson);
					lMetaJson.put("isDataAlreadyExist", isDataAlreadyExist);
					lResponse.put(LiteralConstants.DATA, lJSONArray);
					lResponse.put("meta", lMetaJson);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				} else if (lStartupRunway.getAction().equalsIgnoreCase("create")) {
					StringBuilder lCreateStartupRunwayQuery = new StringBuilder();
					lCreateStartupRunwayQuery.append("insert into startup_runway(arx_seller_id, dippRegistrationNumber, dateOfIncorporation, nameOfStartup, typeOfEntity, ");
					lCreateStartupRunwayQuery.append("classOfEntity, isSubsidiary, productName, productDescription, functionalUtility, productUniqueness, productDemonstrationUrl, ");
					lCreateStartupRunwayQuery.append("isMakeInIndia, similarProduct, existingProduct, technicalSpecificationDocPath, productImagePath, unitValueOfProduct, sector, industry, ");
					lCreateStartupRunwayQuery.append("categories, firstAlignedMinistry, secondAlignedMinistry, thirdAlignedMinistry, teamStrength, coreTeamMembers, ");
					lCreateStartupRunwayQuery.append("nameAndDesignationOfAuthorizedRepresentative, emailId, presentStageOfStartup, intellectualPropertyRights, awards, ");
					lCreateStartupRunwayQuery.append("journalPublications, publicTalks, isFreeTrial, startUpSiteUrl) values ");
					lCreateStartupRunwayQuery.append("(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)");
					List lCreateStartupRunwayInputParam = new ArrayList<>();
					lCreateStartupRunwayInputParam.add(lStartupRunway.getArxSellerId());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getDippRegistrationNumber());
					lCreateStartupRunwayInputParam.add(StringUtils.getDateAsString(lStartupRunway.getDateOfIncorporation()));
					lCreateStartupRunwayInputParam.add(lStartupRunway.getNameOfStartup());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getTypeOfEntity());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getClassOfEntity());
					lCreateStartupRunwayInputParam.add(lStartupRunway.isSubsidiary());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getProductName());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getProductDescription());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getFunctionalUtility());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getProductUniqueness());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getProductDemonstrationUrl());
					lCreateStartupRunwayInputParam.add(lStartupRunway.isMakeInIndia());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getSimilarProduct());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getExistingProduct());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getTechnicalSpecificationDocPath());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getProductImagePath());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getUnitValueOfProduct());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getSector());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getIndustry());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getCategories());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getFirstAlignedMinistry());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getSecondAlignedMinistry());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getThirdAlignedMinistry());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getTeamStrength());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getCoreTeamMembers());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getNameAndDesignationOfAuthorizedRepresentative());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getEmailId());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getPresentStageOfStartup());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getIntellectualPropertyRights());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getAwards());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getJournalPublications());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getPublicTalks());
					lCreateStartupRunwayInputParam.add(lStartupRunway.isFreeTrial());
					lCreateStartupRunwayInputParam.add(lStartupRunway.getStartUpSiteUrl());
					LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
					int lNoOfRows = lmDataAccessObject.executeUpdate(lCreateStartupRunwayQuery.toString(), lCreateStartupRunwayInputParam);
					if(lNoOfRows != 1)
						throw new SystemException("", "");
					else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Startup runway data submitted successfully");
						JSONObject lInputJson = new JSONObject();
						lInputJson.put("startup_name", lStartupRunway.getNameOfStartup());
						lInputJson.put("product_name", lStartupRunway.getProductName());
						lInputJson.put("sector", lStartupRunway.getSector());
						lInputJson.put("seller_email", lStartupRunway.getSellerEmail());
						lInputJson.put("arx_seller_id", lStartupRunway.getArxSellerId());
						// trigger the mail
						MailNotificationUtility.startupMailToSeller(lInputJson);
					}
				} else if (lStartupRunway.getAction().equalsIgnoreCase("update")) {
					StringBuilder lUpdateStartupRunwayQuery = new StringBuilder();
					lUpdateStartupRunwayQuery.append("update startup_runway set ");
					lUpdateStartupRunwayQuery.append("dippRegistrationNumber = ?, dateOfIncorporation = ?, nameOfStartup = ?, ");
					lUpdateStartupRunwayQuery.append("typeOfEntity = ?, classOfEntity = ?, isSubsidiary = ?, productName = ?,  productDescription = ?, ");
					lUpdateStartupRunwayQuery.append("functionalUtility = ?, productUniqueness = ?, productDemonstrationUrl = ?, isMakeInIndia = ?, ");
					lUpdateStartupRunwayQuery.append("similarProduct = ?, existingProduct = ?, technicalSpecificationDocPath = ?, productImagePath = ?, ");
					lUpdateStartupRunwayQuery.append("unitValueOfProduct = ?, sector = ?, industry = ?, categories = ?, firstAlignedMinistry = ?, ");
					lUpdateStartupRunwayQuery.append("secondAlignedMinistry = ?, thirdAlignedMinistry = ?, teamStrength = ?, coreTeamMembers = ?, ");
					lUpdateStartupRunwayQuery.append("nameAndDesignationOfAuthorizedRepresentative = ?, emailId = ?, presentStageOfStartup = ?, ");
					lUpdateStartupRunwayQuery.append("intellectualPropertyRights = ?, awards = ?, journalPublications = ?, publicTalks = ?, ");
					lUpdateStartupRunwayQuery.append("isFreeTrial = ?, startUpSiteUrl = ? where arx_seller_id = ? limit 1");

					List lUpdateStartupRunwayInputParam = new ArrayList<>();
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getDippRegistrationNumber());
					lUpdateStartupRunwayInputParam.add(StringUtils.getDateAsString(lStartupRunway.getDateOfIncorporation()));
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getNameOfStartup());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getTypeOfEntity());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getClassOfEntity());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.isSubsidiary());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getProductName());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getProductDescription());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getFunctionalUtility());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getProductUniqueness());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getProductDemonstrationUrl());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.isMakeInIndia());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getSimilarProduct());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getExistingProduct());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getTechnicalSpecificationDocPath());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getProductImagePath());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getUnitValueOfProduct());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getSector());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getIndustry());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getCategories());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getFirstAlignedMinistry());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getSecondAlignedMinistry());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getThirdAlignedMinistry());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getTeamStrength());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getCoreTeamMembers());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getNameAndDesignationOfAuthorizedRepresentative());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getEmailId());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getPresentStageOfStartup());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getIntellectualPropertyRights());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getAwards());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getJournalPublications());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getPublicTalks());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.isFreeTrial());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getStartUpSiteUrl());
					lUpdateStartupRunwayInputParam.add(lStartupRunway.getArxSellerId());
					LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
					int lNoOfRows = lmDataAccessObject.executeUpdate(lUpdateStartupRunwayQuery.toString(),
							lUpdateStartupRunwayInputParam);
					if (lNoOfRows != 1)
						throw new SystemException("", "");
					else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Startup runway data submitted successfully");
						JSONObject lInputJson = new JSONObject();
						lInputJson.put("startup_name", lStartupRunway.getNameOfStartup());
						lInputJson.put("product_name", lStartupRunway.getProductName());
						lInputJson.put("sector", lStartupRunway.getSector());
						lInputJson.put("seller_email", lStartupRunway.getSellerEmail());
						lInputJson.put("arx_seller_id", lStartupRunway.getArxSellerId());
						// trigger the mail
						MailNotificationUtility.startupMailToSeller(lInputJson);
					}
				}
			} else {
				lResponse = lValidatedJson;
			}
		} catch (Exception e) {
			logger.fatal("Exception in doStartupRunway : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException j) {
				logger.fatal("JSONException : ", j);
			}
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving doStartupRunway : lResponse : " + lResponse);

		return lResponse;
	}

	private JSONObject validateDoStartupRunWayJson(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in validateDoStartupRunWayJson : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lRequest = new JSONObject(pInputDetails);
			if (lRequest != null && lRequest.has("arx_seller_id")) {
				if (StringUtils.isNotBlank(lRequest.getString("arx_seller_id"))) {
					if (lRequest.has("action") && StringUtils.isNotBlank(lRequest.getString("action"))
							&& (lRequest.getString("action").equalsIgnoreCase("create")
									|| lRequest.getString("action").equalsIgnoreCase("read")
									|| lRequest.getString("action").equalsIgnoreCase("update"))) {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid value for action");
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid value for arx_seller_id");
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "arx_seller_id not found");
			}
		} catch (Exception e) {
			logger.fatal("Exception in validateDoStartupRunWayJson : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException j) {
				logger.fatal("JSONException : ", j);
			}
		}
		return lResponse;
	}

	public JSONObject dashboardNotificationAPI(JSONObject pNotificationData)
	{
		JSONObject lResponse = new JSONObject();
		String[] operations = {"insert","delete","select"};
		try
		{
			if(pNotificationData.has("operation") && !pNotificationData.getString("operation").equals("") 
					&& pNotificationData.has("notificationData") && pNotificationData.getJSONObject("notificationData") != null)
			{
				ArrayList<String> primaryInputValues = new ArrayList<String>();
				primaryInputValues.add("BULLETIN_ID");
				primaryInputValues.add("LANGUAGE");
				primaryInputValues.add("BULLETIN_TYPE");
				primaryInputValues.add("BULLETIN_PRIORITY");
				primaryInputValues.add("BULLETIN_TITLE");
				primaryInputValues.add("BULLETIN_MSG");
				primaryInputValues.add("BULLETIN_ENABLED_IND");
				primaryInputValues.add("MAKER_DATE");
				
				Map<String, String> lInputDataMap = new LinkedHashMap<String, String>();
				class ValidateJOSN
				{
					boolean isValidforInsert(JSONObject pInputObjForInsert)
					{
						boolean isValid = true;
						try
						{
							for(int i = 0; i <= primaryInputValues.size() - 1; i++)
							{
								if(pInputObjForInsert.has(primaryInputValues.get(i)) || !pInputObjForInsert.get(primaryInputValues.get(i)).equals(""))
								{
									lInputDataMap.put(primaryInputValues.get(i), pInputObjForInsert.getString(primaryInputValues.get(i)));
								}
								else
								{
									lInputDataMap.clear();
									isValid = false;
									break;
								}
							}
						}
						catch(Exception exception)
						{
							logger.fatal("Exception in ValidateJSON class :: ", exception);
						}
						return isValid;
					}
					boolean isValidfordelete(JSONObject pInputObjForDelete)
					{
						boolean isValid = true;
						try
						{
							if(!pInputObjForDelete.has("BULLETIN_ID") || pInputObjForDelete.get("BULLETIN_ID").equals(""))
							{
								isValid = false;
							}
						}
						catch(JSONException jsonException)
						{
							try
							{
								lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
								lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input : ERR-00003");
							}
							catch(JSONException jsonException2)
							{
								
							}
						}
						return isValid;
					}
				}
				String operation = pNotificationData.getString("operation");
				ValidateJOSN validateJOSN = new ValidateJOSN();
				JSONObject notificationData = pNotificationData.getJSONObject("notificationData");
				if(operation.equals(operations[0]))
				{
					
					if(validateJOSN.isValidforInsert(notificationData))
					{
						StringBuilder queryStringBuilder = new StringBuilder();
						queryStringBuilder.append("insert into `ct_bulletin_mb`(");
						for(int i = 0; i <= primaryInputValues.size() - 1; i++)
						{
							if(i == primaryInputValues.size() - 1)
							{
								queryStringBuilder.append(primaryInputValues.get(i));
							}
							else
							{
								queryStringBuilder.append(primaryInputValues.get(i));
								queryStringBuilder.append(",");
							}
						}
						queryStringBuilder.append(") ");
						queryStringBuilder.append("values( ");
						for(int j = 0; j <= primaryInputValues.size() - 1; j++)
						{
							if(j == primaryInputValues.size() - 1)
							{
								queryStringBuilder.append("?");
							}
							else
							{
								queryStringBuilder.append("?");
								queryStringBuilder.append(",");
							}
						}
						queryStringBuilder.append(")");
						
						String queryInsertNotification = queryStringBuilder.toString();
						LMDataAccessObject dataAccessObject = new LMDataAccessObject();
						int insertedDataRow = dataAccessObject.executeUpdate(queryInsertNotification, primaryInputValues);
						if(insertedDataRow == 1)
						{
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Data saved successfully");
						}
						else
						{
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Data Not saved. Something went wrong");
						}
						
					}
					else
					{
						logger.fatal("Invalid input inside the 'notificationData json object for json '", notificationData.toString());
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input, Invalid data or key not present in input json. Kyes Name = operation, notificationData");
					}
				}
				else if(operation.equals(operations[1]))
				{
					validateJOSN.isValidfordelete(notificationData);
					
				}
				else if(operation.equals(operations[2]))
				{
					
				}
			}
			else
			{
				logger.fatal("Invalid input, Invalid data or key not present in input json. Kyes Name = operation, notificationData", pNotificationData);
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input, Invalid data or key not present in input json. Kyes Name = operation, notificationData");
			}
		}
		catch(Exception exception)
		{
			logger.fatal("Exception while opertation on ct_bulletion table for value " + pNotificationData, exception);
			try
			{
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Data not saved successfully. Something went wrong");
			}
			catch(JSONException jsonException)
			{
				logger.fatal("Exception while putting the data into json object in failure case :: ", jsonException);
			}
		}
		return lResponse;
	}

	@Override
	public JSONObject getEntityDetailsById(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getEntityDetailsById : pInputDetails : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lValidatedJson = validateGetDetailsByIdRequest(pInputDetails);
			if (JSONUtility.isSuccessResponse(lValidatedJson)) {
				String lQuery = lValidatedJson.getJSONObject(LiteralConstants.DATA).getString("query");
				String lDSName = lValidatedJson.getJSONObject(LiteralConstants.DATA).getString("ds_name");
				DatabaseRequest lDatabaseRequest = new DatabaseRequest();
				lDatabaseRequest.setDataSource(ConfigReader.getProperty(lDSName));
				List<HashMap<String, Object>> lDataList = lDatabaseRequest.fetchValues(lQuery, null);
				JSONArray lJSONArray = new JSONArray();
				if (StringUtils.isNotEmpty(lDataList)) {
					HashMap<String, Object> lDataMap = lDataList.get(0);
					Set<String> lKeys = lDataMap.keySet();
					for (HashMap<String, Object> dataMap : lDataList) {
						JSONObject lJsonObject = new JSONObject();
						for (String key : lKeys) {
							lJsonObject.put(key, dataMap.get(key));
						}
						lJSONArray.put(lJsonObject);
					}
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No data found");
				}
				JSONObject lMetaJson = new JSONObject();
				JSONObject lRequestJson = new JSONObject(pInputDetails);
				lMetaJson.put("request", lRequestJson);
				lResponse.put(LiteralConstants.DATA, lJSONArray);
				lResponse.put("meta", lMetaJson);
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			} else {
				lResponse = lValidatedJson;
				JSONObject lMetaJson = new JSONObject();
				JSONObject lRequestJson = new JSONObject(pInputDetails);
				lMetaJson.put("request", lRequestJson);
				lResponse.put("meta", lMetaJson);
			}
		} catch (Exception e) {
			logger.fatal("Exception in getEntityDetailsById : ", e);
		}

		return lResponse;
	}

	private JSONObject validateGetDetailsByIdRequest(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in validateGetDetailsByIdRequest : ");
		JSONObject lResponse = new JSONObject();
		try {
			if (StringUtils.isNotBlank(pInputDetails)) {
				JSONObject lReuqestJson = new JSONObject(pInputDetails);
				if (lReuqestJson.has("queryId") && StringUtils.isNotBlank(lReuqestJson.getString("queryId"))) {
					if (lReuqestJson.has(LiteralConstants.AUTHTOKEN) && StringUtils.isNotBlank(lReuqestJson.getString(LiteralConstants.AUTHTOKEN))) {
						String lQueryId = lReuqestJson.getString("queryId");
						String lAuthToken = lReuqestJson.getString(LiteralConstants.AUTHTOKEN);
						String lQueryDetails = ConfigReader.getQueryDetailsProperty(lQueryId + "##" + lAuthToken);
						if (StringUtils.isNotBlank(lQueryDetails)) {
							String[] lQueryDetailsArray = lQueryDetails.split("##");
							String lQuery = lQueryDetailsArray[0];
							String lQueryParams = null;
							String lExtraParams = null;
							String lAdditionalParams = null;
							String lDSName = null;
							if (lQueryDetailsArray.length > 1) {
								lQueryParams = lQueryDetailsArray[1];
								lExtraParams = lQueryDetailsArray[2];
								lAdditionalParams = lQueryDetailsArray[3];
								lDSName = lQueryDetailsArray[4];
							}
							StringBuilder lQueryBuilder = new StringBuilder(lQuery);
							lQueryBuilder.append(" ");
							StringBuilder lWhereConditionBuilder = null;
							StringBuilder lAdditionalParamsBuilder = null;
							if (StringUtils.isNotBlank(lQueryParams)) {
								JSONArray lQueryParamsJsonArray = new JSONArray(lQueryParams);
								if (lQueryParamsJsonArray != null && lQueryParamsJsonArray.length() > 0) {
									for (int i = 0; i < lQueryParamsJsonArray.length(); i++) {
										JSONObject lQueryParamsJson = lQueryParamsJsonArray.getJSONObject(i);
										String lColumnName = lQueryParamsJson.getString("columnName");
										String lIsMandatory = lQueryParamsJson.getString("isMandatory");
										String lAlias = lQueryParamsJson.getString("alias");
										if (StringUtils.isNotBlank(lIsMandatory)
												&& lIsMandatory.equalsIgnoreCase("Y")) {
											if (lReuqestJson.has(lColumnName)
													&& StringUtils.isNotBlank(lReuqestJson.getString(lColumnName))) {
												if (lWhereConditionBuilder == null) {
													lWhereConditionBuilder = new StringBuilder();
													lWhereConditionBuilder.append("where ");
												} else {
													lWhereConditionBuilder.append("and ");
												}
												lWhereConditionBuilder.append(lAlias);
												lWhereConditionBuilder.append(" = ");
												lWhereConditionBuilder.append("'");
												lWhereConditionBuilder.append(lReuqestJson.getString(lColumnName));
												lWhereConditionBuilder.append("' ");
											} else {
												lResponse.put(WorkflowConstants.RESPONSE_CODE,
														WorkflowConstants.FAILURE);
												lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
														"Invalid value of " + lColumnName);
												return lResponse;
											}
										} else if (StringUtils.isNotBlank(lIsMandatory)
												&& lIsMandatory.equalsIgnoreCase("N")) {
											if (lReuqestJson.has(lColumnName)
													&& StringUtils.isNotBlank(lReuqestJson.getString(lColumnName))) {
												if (lWhereConditionBuilder == null) {
													lWhereConditionBuilder = new StringBuilder();
													lWhereConditionBuilder.append("where ");
												} else {
													lWhereConditionBuilder.append("and ");
												}
												lWhereConditionBuilder.append(lAlias);
												lWhereConditionBuilder.append(" = ");
												lWhereConditionBuilder.append("'");
												lWhereConditionBuilder.append(lReuqestJson.getString(lColumnName));
												lWhereConditionBuilder.append("' ");
											}
										}
									}
								}
							}
							if (StringUtils.isNotBlank(lAdditionalParams)) {
								lAdditionalParamsBuilder = new StringBuilder();
								lAdditionalParamsBuilder.append(lAdditionalParams);
							}
							if (lWhereConditionBuilder != null)
								lQueryBuilder.append(lWhereConditionBuilder);
							if (lAdditionalParamsBuilder != null)
								lQueryBuilder.append(lAdditionalParamsBuilder);

							if (StringUtils.isNotBlank(lExtraParams)) {
								JSONArray lExtraParamsJsonArray = new JSONArray(lExtraParams);
								if (lExtraParamsJsonArray != null && lExtraParamsJsonArray.length() > 0) {
									for (int i = 0; i < lExtraParamsJsonArray.length(); i++) {
										JSONObject lExtraParamsJson = lExtraParamsJsonArray.getJSONObject(i);
										String lColumnName = lExtraParamsJson.getString("columnName");
										String lIsMandatory = lExtraParamsJson.getString("isMandatory");
										String lAlias = lExtraParamsJson.getString("alias");
										if (StringUtils.isNotBlank(lIsMandatory)
												&& lIsMandatory.equalsIgnoreCase("Y")) {
											if (lReuqestJson.has(lColumnName)
													&& StringUtils.isNotBlank(lReuqestJson.getString(lColumnName))) {
												lQueryBuilder = new StringBuilder(lQueryBuilder.toString()
														.replaceAll(lAlias, lReuqestJson.getString(lColumnName)));
											} else {
												lResponse.put(WorkflowConstants.RESPONSE_CODE,
														WorkflowConstants.FAILURE);
												lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
														"Invalid value of " + lColumnName);
												return lResponse;
											}
										} else if (StringUtils.isNotBlank(lIsMandatory)
												&& lIsMandatory.equalsIgnoreCase("N")) {
											if (lReuqestJson.has(lColumnName)
													&& StringUtils.isNotBlank(lReuqestJson.getString(lColumnName))) {
												lQueryBuilder.toString().replaceAll(lAlias,
														lReuqestJson.getString(lColumnName));
											}
										}
									}
								}
							}

							JSONObject lDataJson = new JSONObject();
							lDataJson.put("query", lQueryBuilder.toString());
							lDataJson.put("ds_name", lDSName != null ? lDSName : "");
							lResponse.put(LiteralConstants.DATA, lDataJson);
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No query found for this request");
						}
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid value of authToken");
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid value of queryId");
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid request");
			}
		} catch (JSONException e) {
			logger.fatal("Exception in validateGetDetailsByIdRequest : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException ex) {
				logger.fatal("Exception in validateGetDetailsByIdRequest : ", ex);
			}
		}
		return lResponse;
	}
	
	public JSONObject updateGemInvoiceNumber(JSONObject inputDataJSON)
	{
		
		JSONObject lResponse = new JSONObject();
		try
		{
			int lCount = Integer.parseInt(inputDataJSON.getString("count"));
			String lStartDate = inputDataJSON.getString("startDate");
			String lEndDate = inputDataJSON.getString("endDate");
			LMDataAccessObject accessObject = new LMDataAccessObject();
			String queryToGetData = "select shipment_number, `input`, `action`, creation_time from shipmentNotification where date(creation_time) between ? and ? and `action` in ('Shipment Dispatched', 'ShipmentEditWhileDelivered', 'ShipmentEditWhileDipatched') limit ?";
			List queryParams = new ArrayList<>();
			queryParams.add(lStartDate);
			queryParams.add(lEndDate);
			queryParams.add(lCount);
			List<HashMap<String, Object>> result = accessObject.fetchValues(queryToGetData, queryParams);
			int j = 0;
			for(HashMap<String, Object> resultRow : result)
			{
				j++;
				String shipmentNumber = "";
				JSONObject subResponseJson = new JSONObject();
				try
				{
					shipmentNumber = resultRow.get("shipment_number").toString();
					String inputData = resultRow.get("input").toString();
					String action = resultRow.get("action").toString();
					Date creationDate = (Date) resultRow.get("creation_time");
					Long creationDateInLong = creationDate.getTime();
					
					JSONObject inputJson = new JSONObject(inputData);
					JSONObject payload = inputJson.getJSONObject(WorkflowConstants.PAYLOAD);
					JSONObject invoice = payload.getJSONObject("invoice");
					String oldGemInvoiceNumber = invoice.getString("number");
					invoice.remove("number");
					String newGemInvoiceNumber = "GEM-" + shipmentNumber;
					invoice.put("number", newGemInvoiceNumber);
					
					String queryToUpdateShipmentNotification = "update shipmentNotification set `input` = ? where shipment_number = ? and `action` = ? and `creation_time` = ? limit 1";
					List queryParamsShipmentNotification = new ArrayList<>();
					queryParamsShipmentNotification.add(inputJson.toString());
					queryParamsShipmentNotification.add(shipmentNumber);
					queryParamsShipmentNotification.add(action);
					SimpleDateFormat dateFormat = new SimpleDateFormat("YYYY-MM-dd HH:mm:ss");
					String formatedDate = dateFormat.format(creationDate);
					queryParamsShipmentNotification.add(formatedDate);
					
					subResponseJson.put("ShipmentNumber", shipmentNumber);
					subResponseJson.put("oldGemInvoiceNumber", oldGemInvoiceNumber);
					subResponseJson.put("newGemInvoiceNumber", newGemInvoiceNumber);
					int shipmentNotificationUpdatedRow = accessObject.executeUpdate(queryToUpdateShipmentNotification, queryParamsShipmentNotification);
					if(shipmentNotificationUpdatedRow == 1)
					{
						subResponseJson.put("isUpdatedInNotification", "yes");
						
						String queryToUpdateShipment = "update shipment set gemInvoiceNo = ? where shipment_number = ? limit 1";
						List shipmentQueryParam = new ArrayList<>();
						shipmentQueryParam.add(newGemInvoiceNumber);
						shipmentQueryParam.add(shipmentNumber);
						int shipmenttableUpdatedRow = accessObject.executeUpdate(queryToUpdateShipment, shipmentQueryParam);
						if(shipmenttableUpdatedRow == 1)
						{
							subResponseJson.put("isUpdatedInShipment", WorkflowConstants.GEM_YES);
						}
						else
						{
							subResponseJson.put("isUpdatedInShipment", WorkflowConstants.GEM_NO);
						}
					}
					else
					{
						subResponseJson.put("isUpdatedInNotification", WorkflowConstants.GEM_NO);
					}
					
					ShipmentService shipmentService = new ShipmentService();
					JSONObject temp = new JSONObject();
					temp.put("number", shipmentNumber);
					String tempString = temp.toString();
					String pdfValidateJson = shipmentService.generateDuplicateInvoice(tempString);
					
					JSONObject pdfValidateJSONO = new JSONObject(pdfValidateJson);
					if(pdfValidateJSONO.get("responseCode").equals("SUCCESS"))
						subResponseJson.put("isInvoiceRegenerated", WorkflowConstants.GEM_YES);
					
					else
						subResponseJson.put("isInvoiceRegenerated", WorkflowConstants.GEM_NO);
					
					if(j >= lCount)
					{
						break;
					}
				}
				catch(Exception exception1)
				{
					subResponseJson.put("exception" , exception1);
				}
				finally
				{
					lResponse.put(shipmentNumber, subResponseJson);
				}
			}
		}
		catch(Exception exception)
		{
			try
			{
				lResponse.put("outerException", exception);
			}
			catch(JSONException jsonException)
			{
				
			}
		}
		
		
		return lResponse;
	}

	public JSONObject updateApprovedFlagByStartup(JSONObject pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in updateApprovedFlagByStartup with input" + pInputDetails.toString());

		JSONObject lResponse = new JSONObject();
		try {
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			String lArxSellerId = pInputDetails.getString("arx_seller_id");
			String lStartupRunwayId = pInputDetails.getString("startup_runway_id");
			String lIsAprovedFlagTUpdate = pInputDetails.getString("isApproved");

			String lQueryToSelectData = "select isApproved from startup_runway where arx_seller_id = ? and startup_runway_id = ?";
			List<String> lQueryParamsSelectIsApproved = new ArrayList<String>();
			lQueryParamsSelectIsApproved.add(lArxSellerId);
			lQueryParamsSelectIsApproved.add(lStartupRunwayId);
			List<HashMap<String, Object>> lResultSet = lmDataAccessObject.fetchValues(lQueryToSelectData,
					lQueryParamsSelectIsApproved);
			if (lResultSet == null) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No data exist for the requested startup");
				logger.fatal("Invalid input in updateApprovedFlagByStartup " + pInputDetails.toString());
				return lResponse;
			} else {
				String lCurrentDbFlag = lResultSet.get(0).get("isApproved").toString();
				if (lCurrentDbFlag.equalsIgnoreCase(lIsAprovedFlagTUpdate)) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
							"Flag is already set to '" + lCurrentDbFlag + "' for this startup");
					return lResponse;
				} else {
					String queryToUpdate = "update startup_runway set isApproved = ? where arx_seller_id = ? and startup_runway_id = ? limit 1";
					List<String> queryParams = new ArrayList<String>();
					queryParams.add(lIsAprovedFlagTUpdate);
					queryParams.add(lArxSellerId);
					queryParams.add(lStartupRunwayId);

					int noOfRecordsUpdated = lmDataAccessObject.executeUpdate(queryToUpdate, queryParams);
					if (noOfRecordsUpdated == 1) {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Flag updated successfully");
						return lResponse;
					}
				}
			}
		} catch (Exception e) {
			logger.fatal("Exception in updateApprovedFlagByStartup : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException jsonException) {

			}
		}

		return lResponse;
	}

	@Override
	public JSONObject getTransactionDueDetails(String pInputDetails) throws SystemException {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getTransactionDueDetails : pInputDetails : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lValidatedJson = validateGetTransactionDueDetailsJson(pInputDetails);
			if (JSONUtility.isSuccessResponse(lValidatedJson)) {
				JSONObject lRequestJson = lValidatedJson.getJSONObject("meta").getJSONObject("request");
				StringBuilder lQuery = new StringBuilder("");
				lQuery.append("select o.contract_number, o.createOn, o.totalValue, s.seller_name, s.arx_seller_id ");
				lQuery.append("from `order` o ");
				lQuery.append("inner join seller s on o.contract_number = s.contract_number ");
				lQuery.append("where o.totalValue > ? ");
				lQuery.append("and o.createOn > ? ");
				if (lRequestJson.getString("transaction_type").equalsIgnoreCase("EBG")) {
					lQuery.append("and s.order_transaction_ebg_enabled = 'Yes'");
				} else if (lRequestJson.getString("transaction_type").equalsIgnoreCase("NON-EBG")) {
					lQuery.append("and s.order_transaction_ebg_enabled = 'No'");
				}
				List<String> lParamList = new ArrayList<>();
				lParamList.add(ConfigReader.getProperty("transactionCutChargeLimit"));
				lParamList.add(ConfigReader.getProperty("PAYMENT_START_DATE"));

				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery.toString(), lParamList);
				JSONArray lJSONArray = new JSONArray();
				if (StringUtils.isNotEmpty(lDataList)) {
					lDataList.forEach(item -> {
						String lContractNumber = (String) item.get(WorkflowConstants.DB_CONTRACT_NUMBER);
						Date lCreateOnDate = (Date) item.get("createOn");
						String lCreateOnString = StringUtils.getDateAsString(lCreateOnDate);
						String lTotalValue = (String) item.get("totalValue");
						String lSellerName = (String) item.get("seller_name");
						String lArxSellerId = (String) item.get("arx_seller_id");
						JSONObject lJson = new JSONObject();
						try {
							lJson.put(WorkflowConstants.DB_CONTRACT_NUMBER, lContractNumber);
							lJson.put("create_on", lCreateOnString);
							lJson.put("total_value", lTotalValue);
							lJson.put("seller_name", lSellerName);
							lJson.put("arx_seller_id", lArxSellerId);
							BigDecimal lTotalAmount = new BigDecimal(lTotalValue);
							BigDecimal lPercentageCharge = new BigDecimal("0.0050");
							BigDecimal lPercentageGST = new BigDecimal("0.1800");
							BigDecimal lTransactionCharge = lTotalAmount.multiply(lPercentageCharge).setScale(2,
									BigDecimal.ROUND_HALF_EVEN);
							BigDecimal lGST = lTransactionCharge.multiply(lPercentageGST).setScale(2,
									BigDecimal.ROUND_HALF_EVEN);
							BigDecimal lNetTransactionCharge = lTransactionCharge.add(lGST).setScale(2,
									BigDecimal.ROUND_HALF_EVEN);
							lJson.put("transaction_charges_without_tax", lTransactionCharge.toString());
							lJson.put("gst", lGST.toString());
							lJson.put("net_transaction_charges", lNetTransactionCharge.toString());

							lJSONArray.put(lJson);
						} catch (JSONException e) {
							logger.fatal("Error in getTransactionDueDetails while adding data to jsonarray", e);
						}
					});
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No data found");
				}
				lResponse.put(LiteralConstants.DATA, lJSONArray);
				lResponse.put("meta", lValidatedJson.getJSONObject("meta"));
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			} else {
				lResponse = lValidatedJson;
			}
		} catch (JSONException jse) {
			logger.fatal("JSONException in getTransactionDueDetails : ", jse);
			throw new SystemException("100", jse);
		} catch (Exception jse) {
			logger.fatal("Exception in getTransactionDueDetails : ", jse);
			throw new SystemException("100", jse);
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving getTransactionDueDetails : response : ");

		return lResponse;
	}

	private JSONObject validateGetTransactionDueDetailsJson(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in validateGetTransactionDueDetailsJson : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lRequestJson = new JSONObject(pInputDetails);
			if (lRequestJson != null && lRequestJson.has(WorkflowConstants.AUTH_TOKEN)) {
				if (StringUtils.isNotBlank(lRequestJson.getString(WorkflowConstants.AUTH_TOKEN)) && lRequestJson.getString(WorkflowConstants.AUTH_TOKEN)
						.equalsIgnoreCase(ConfigReader.getProperty("FMT_AUTH_TOKEN"))) {
					if (lRequestJson.has("transaction_type")
							&& StringUtils.isNotBlank(lRequestJson.getString("transaction_type"))
							&& (lRequestJson.getString("transaction_type").equalsIgnoreCase("ALL")
									|| lRequestJson.getString("transaction_type").equalsIgnoreCase("EBG")
									|| lRequestJson.getString("transaction_type").equalsIgnoreCase("NON-EBG"))) {
						JSONObject lDataJsonArray = new JSONObject();
						JSONObject lMetaJson = new JSONObject();
						lMetaJson.put("request", lRequestJson);
						lResponse.put(LiteralConstants.DATA, lDataJsonArray);
						lResponse.put("meta", lMetaJson);
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid transaction_type");
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid auth_token");
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "auth_token not found");
			}
		} catch (Exception e) {
			logger.fatal("Exception in validateGetTransactionDueDetailsJson : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException j) {
				logger.fatal("JSONException in validateGetTransactionDueDetailsJson : ", j);
			}
		}
		return lResponse;
	}
	
	/*
	 * getSoftBidStatus(JSONObject pInputDetails)
	 * 
	 * @return JSONObject 
	 * this method returns the information of soft bid status
	 * 
	 */
	@Override
	public JSONObject getSoftBidStatus(JSONObject pInputDetails) throws SystemException {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getSoftBidStatus : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		try {
			if (pInputDetails.has("company_id") && pInputDetails.has(WorkflowConstants.AUTH_TOKEN)
					&& StringUtils.isNotBlank(pInputDetails.getString(WorkflowConstants.AUTH_TOKEN)) && pInputDetails
							.getString(WorkflowConstants.AUTH_TOKEN).equalsIgnoreCase(ConfigReader.getProperty("FMT_AUTH_TOKEN"))) {
				String lCompanyId = pInputDetails.getString("company_id");
				String lSellerBidStatusUrl = ConfigReader.getProperty("SB_STATUS_URL");
				String lBidAuthToken = ConfigReader.getProperty("SB_AUTH_TOKEN");
				String response = WebServiceUtil.getResponse(
						lSellerBidStatusUrl + "company_id=" + lCompanyId + "&auth_token=" + lBidAuthToken, "",
						WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON, WorkflowConstants.REQUEST_TYPE_GET);
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "");
				JSONObject lOutputJSON = new JSONObject(response);
				JSONObject subJson = (JSONObject) lOutputJSON.get("result");
				lResponse.put("eligible_count", subJson.get("eligible_count"));
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invaild input.");
			}
		} catch (Exception ex) {
			logger.fatal("Exception in getSoftBidStatus : ", ex);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Unable to request bid status.");
			} catch (Exception exception) {
				logger.fatal("exception while parse failure data into json object : getSoftBidStatus : ", exception);
			}
		}

		return lResponse;
	}

	@Override
	public JSONObject getBuyerFeedbacksForStartup(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getBuyerFeedbacksForStartup : pInputDetails : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lValidatedJson = validateGetBuyerFeedbacksForStartupJson(pInputDetails);
			if (JSONUtility.isSuccessResponse(lValidatedJson)) {
				JSONObject lRequestJson = lValidatedJson.getJSONObject("meta").getJSONObject("request");
				JSONArray lStartupJsonArray = new JSONArray();
				JSONArray lFeedbackJsonArray = new JSONArray();
				StringBuilder lQuery = new StringBuilder("");
				lQuery.append("select startup_runway_id, arx_seller_id, nameOfStartup, productName, productImagePath ");
				lQuery.append("from startup_runway ");
				lQuery.append("where arx_seller_id = ?");
				List<String> lParamList = new ArrayList<>();
				lParamList.add(lRequestJson.getString("arx_seller_id"));
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery.toString(), lParamList);
				if (StringUtils.isNotEmpty(lDataList)) {
					lDataList.forEach(item -> {
						String lStartupRunwayId = (String) item.get("startup_runway_id");
						String lArxSellerId = (String) item.get("arx_seller_id");
						String lNameOfStartup = (String) item.get("nameOfStartup");
						String lProductName = (String) item.get("productName");
						String lProductImagePath = (String) item.get("productImagePath");
						JSONObject lJson = new JSONObject();
						try {
							lJson.put("arx_seller_id", lArxSellerId);
							lJson.put("startup_runway_id", lStartupRunwayId);
							lJson.put("startup_name", lNameOfStartup);
							lJson.put("product_name", lProductName == null ? "" : lProductName);
							lJson.put("product_image_path", lProductImagePath == null ? "" : lProductImagePath);
							lStartupJsonArray.put(lJson);
						} catch (JSONException e) {
							logger.fatal("Error in getBuyerFeedbacksForStartup while adding data to jsonarray", e);
						}
					});

					JSONObject lAdminResponse = AdminUtility
							.getBuyerFeedbacksForStartupByArxUserId(lRequestJson.getString("arx_seller_id"));
					if (JSONUtility.isSuccessResponse(lAdminResponse) && lAdminResponse.has(LiteralConstants.DATA)
							&& lAdminResponse.getJSONArray(LiteralConstants.DATA) != null
							&& lAdminResponse.getJSONArray(LiteralConstants.DATA).length() > 0) {
						lFeedbackJsonArray = lAdminResponse.getJSONArray(LiteralConstants.DATA);
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No data found");
				}

				JSONObject lDataJson = new JSONObject();
				lDataJson.put("startup_details", lStartupJsonArray);
				lDataJson.put("feedback_details", lFeedbackJsonArray);
				lResponse.put(LiteralConstants.DATA, lDataJson);
				lResponse.put("meta", lValidatedJson.getJSONObject("meta"));
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			} else {
				lResponse = lValidatedJson;
			}
		} catch (JSONException je) {
			logger.fatal("JSONException in getBuyerFeedbacksForStartup : ", je);
		} catch (Exception ex) {
			logger.fatal("Exception in getBuyerFeedbacksForStartup : ", ex);
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving getBuyerFeedbacksForStartup : response : " + lResponse.toString());

		return lResponse;
	}

	private JSONObject validateGetBuyerFeedbacksForStartupJson(String pInputDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in validateGetBuyerFeedbacksForStartupJson : " + pInputDetails);

		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lRequestJson = new JSONObject(pInputDetails);
			if (lRequestJson != null && lRequestJson.has(WorkflowConstants.AUTH_TOKEN)) {
				if (StringUtils.isNotBlank(lRequestJson.getString(WorkflowConstants.AUTH_TOKEN)) && lRequestJson.getString(WorkflowConstants.AUTH_TOKEN)
						.equalsIgnoreCase(ConfigReader.getProperty("FMT_AUTH_TOKEN"))) {
					if (lRequestJson.has("arx_seller_id")
							&& StringUtils.isNotBlank(lRequestJson.getString("arx_seller_id"))) {
						JSONObject lDataJson = new JSONObject();
						lDataJson.put("startup_details", new JSONArray());
						lDataJson.put("feedback_details", new JSONArray());
						JSONObject lMetaJson = new JSONObject();
						lMetaJson.put("request", lRequestJson);
						lResponse.put(LiteralConstants.DATA, lDataJson);
						lResponse.put("meta", lMetaJson);
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.SUCCESS);
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid arx_seller_id");
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid auth_token");
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "auth_token not found");
			}
		} catch (Exception e) {
			logger.fatal("Exception in validateGetBuyerFeedbacksForStartupJson : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException j) {
				logger.fatal("JSONException in validateGetBuyerFeedbacksForStartupJson : ", j);
			}
		}
		return lResponse;
	}

	@Override
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public JSONObject doCreateServiceLogs(String pInputDetails) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in doCreateServiceLogs : ");
		}
		JSONObject lResponse = new JSONObject();
		TransactionManager lTransactionManager = null;
		Connection lConnection = null;
		try {
			lTransactionManager = new TransactionManager();
			lTransactionManager.begin();
			lConnection = ServiceUtil.getInstance().getConnection();
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			lmDataAccessObject.setConnection(lConnection);
			JSONObject lRequestJson = new JSONObject(pInputDetails);
			// Generate logging cycles
			int j = 0;
			for (int i = 0; i < lRequestJson.getInt("total"); i++) {
				SimpleDateFormat lDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
				StringBuilder lLoggingQuery = new StringBuilder();
				lLoggingQuery.append("select sl.*, o.end_date as contract_end_date, ");
				lLoggingQuery.append("oi.log_params as oi_log_params, ");
				lLoggingQuery.append("oi.log_level as oi_log_level, oi.quantity as oi_quantity ");
				lLoggingQuery.append("from service_log sl ");
				lLoggingQuery.append("inner join `order` o on sl.contract_number = o.contract_number ");
				lLoggingQuery.append("inner join orderitem oi on sl.order_item_id = oi.id and sl.contract_number = oi.contract_number ");
				lLoggingQuery.append("where date(sl.end_date) <= curdate() and sl.isNextCreated = 'N' ");
				lLoggingQuery.append("and o.wfStage != 'OrderCancelled' and sl.contract_number = ? limit 5000");
				LMDataAccessObject lmDataAccessObjectForLogging = new LMDataAccessObject();
				List<String> lParamList = new ArrayList<>();
				lParamList.add(lRequestJson.getString(WorkflowConstants.DB_CONTRACT_NUMBER));
				List<HashMap<String, Object>> lLoggingQueryResult = lmDataAccessObjectForLogging
						.fetchValues(lLoggingQuery.toString(), lParamList);
				if (CollectionUtils.isNotEmpty(lLoggingQueryResult)) {
					logger.debug("lLoggingQueryResult.size() = " + lLoggingQueryResult.size());
					for (HashMap<String, Object> lLoggingMap : lLoggingQueryResult) {
						int lLastLogCycleId = Integer.parseInt(lLoggingMap.get("service_log_id").toString());
						String lCurrentAggregateCycleId = lLoggingMap.get("aggregate_cycle_id").toString();
						String lContractNumber = String.valueOf(lLoggingMap.get(WorkflowConstants.DB_CONTRACT_NUMBER));
						Date lContractEndDate = StringUtils
								.getDateFromString(lLoggingMap.get("contract_end_date").toString(), "yyyy-MM-dd");
						ServiceLog lServiceLog = new ServiceLog();
						String lLastLogCycleEndDateAsString = lLoggingMap.get("end_date").toString();
						Date lLastLogCycleEndDate = lDateFormat.parse(lLastLogCycleEndDateAsString);
						if (StringUtils.isNotBlank(lLoggingMap.get("oi_log_level").toString()) && lLoggingMap
								.get("oi_log_level").toString().equalsIgnoreCase(WorkflowConstants.CONSUMABLE_UNIT)) {
							Map<String, String> lConsumableDataMap = this.getConsumableUnitData(lContractNumber,
									lLoggingMap.get("order_item_id").toString(),
									lLoggingMap.get("consignee_arx_id").toString(), lLoggingMap.get("slot_id").toString());
							if (lConsumableDataMap != null && lConsumableDataMap.size() > 0) {
								lServiceLog.setConsumable_unit_id(
										lConsumableDataMap.get(lLoggingMap.get("consignee_arx_id").toString() + "##"
												+ lLoggingMap.get("slot_id").toString()));
								lServiceLog.setSlot_id(lLoggingMap.get("slot_id").toString());
							}
						}
						lServiceLog.setContract_number(lContractNumber);
						lServiceLog.setOrder_item_id(String.valueOf(lLoggingMap.get("order_item_id")));
						lServiceLog.setConsignee_arx_id(lLoggingMap.get("consignee_arx_id").toString());
						Date lLogCycleStartDate = DateUtility.addOrSubtractDays(lLastLogCycleEndDate, 2);
						Date lLogCycleEndDate = DateUtility
								.getEndDateByDuration(lLastLogCycleEndDate,
										new Duration(String.valueOf(lLoggingMap.get("logging_frequency_unit")),
												Integer.parseInt(lLoggingMap.get("logging_frequency_value").toString())),
										true);
						boolean isNextCreated = false;
						Date lComparableLogEndDate = StringUtils
								.getDateFromString(StringUtils.getDateAsString(lLogCycleEndDate), "yyyy-MM-dd");
						if (lComparableLogEndDate != null && lContractEndDate != null
								&& lComparableLogEndDate.after(lContractEndDate)) {
							lLogCycleEndDate = lContractEndDate;
							isNextCreated = true;
							logger.debug("lLogCycleEndDate : " + lLogCycleEndDate + " : lContractEndDate : " + lContractEndDate + " : isNextCreated : " + isNextCreated);
						}
						lServiceLog.setStart_date(lLogCycleStartDate);
						lServiceLog.setEnd_date(lLogCycleEndDate);
						JsonElement lSellerEnteredData = new JsonParser().parse(JSONUtility
								.getSellerEnteredDataFromLogParams(String.valueOf(lLoggingMap.get("oi_log_params")),
										String.valueOf(lLoggingMap.get("oi_log_level")),
										Integer.parseInt(lLoggingMap.get("oi_quantity").toString()), lLogCycleStartDate)
								.toString());
						lServiceLog.setSeller_entered_data(lSellerEnteredData);
						lServiceLog.setConsignee_approved_data(lSellerEnteredData);
						lServiceLog.setLogging_frequency_value(
								Integer.parseInt(lLoggingMap.get("logging_frequency_value").toString()));
						lServiceLog.setLogging_frequency_unit(String.valueOf(lLoggingMap.get("logging_frequency_unit")));
						lServiceLog.setWfStage("New");
						lServiceLog.setWfStatus("New");
						lServiceLog.setNextCreated(isNextCreated);

						StringBuilder lAggregateSelectQuery = new StringBuilder();
						lAggregateSelectQuery.append("select ");
						lAggregateSelectQuery.append("aggregate_cycle_end_date, isNextCreated ");
						lAggregateSelectQuery.append("from service_aggregate_cycle ");
						lAggregateSelectQuery.append("where aggregate_cycle_id = ? and is_active = 'Y'");
						List<String> lAggregateSelectQueryParams = new ArrayList<>();
						lAggregateSelectQueryParams.add(lCurrentAggregateCycleId);
						LMDataAccessObject lmDataAccessObjectForAggregateEnd = new LMDataAccessObject();
						List<HashMap<String, Object>> lAggregateResult = lmDataAccessObjectForAggregateEnd
								.fetchValues(lAggregateSelectQuery.toString(), lAggregateSelectQueryParams);
						if (StringUtils.isNotEmpty(lAggregateResult)) {
							logger.debug("lAggregateResult.size() : " + lAggregateResult.size());
							HashMap<String, Object> lDataMap = lAggregateResult.get(0);
							Date lAggregateEndDate = StringUtils
									.getDateFromString(lDataMap.get("aggregate_cycle_end_date").toString(), "yyyy-MM-dd");
							Date lLogStartDate = StringUtils
									.getDateFromString(StringUtils.getDateAsString(lLogCycleStartDate), "yyyy-MM-dd");
							Date lLogEndDate = StringUtils.getDateFromString(StringUtils.getDateAsString(lLogCycleEndDate),
									"yyyy-MM-dd");
							if (lLogEndDate.after(lAggregateEndDate) && (lAggregateEndDate.after(lLogStartDate))
									|| lAggregateEndDate.equals(lLogStartDate)) {
								lServiceLog.setEnd_date(lAggregateEndDate);
								lLogEndDate = lAggregateEndDate;
								lServiceLog.setAggregate_cycle_id(Integer.parseInt(lCurrentAggregateCycleId));
							}
								StringBuilder lDateWiseAggregateQuery = new StringBuilder();
								lDateWiseAggregateQuery.append("select aggregate_cycle_id, aggregate_cycle_end_date ");
								lDateWiseAggregateQuery.append("from service_aggregate_cycle ");
								lDateWiseAggregateQuery.append("where contract_number = ? ");
								lDateWiseAggregateQuery.append("and order_item_id = ? ");
								lDateWiseAggregateQuery.append("and consignee_arx_id = ? ");
								lDateWiseAggregateQuery.append("and date(?) >= date(aggregate_cycle_start_date) ");
								lDateWiseAggregateQuery.append("and date(?) <= date(aggregate_cycle_end_date) and is_active = 'Y' ");
								List<String> lDateWiseAggregateQueryParams = new ArrayList<>();
								lDateWiseAggregateQueryParams.add(lContractNumber);
								lDateWiseAggregateQueryParams.add(String.valueOf(lLoggingMap.get("order_item_id")));
								lDateWiseAggregateQueryParams.add(lLoggingMap.get("consignee_arx_id").toString());
								lDateWiseAggregateQueryParams.add(StringUtils.getDateAsString(lLogCycleStartDate));
								lDateWiseAggregateQueryParams.add(StringUtils.getDateAsString(lLogEndDate));
								List<HashMap<String, Object>> lDateWiseResult = lmDataAccessObjectForAggregateEnd
										.fetchValues(lDateWiseAggregateQuery.toString(), lDateWiseAggregateQueryParams);
								if (StringUtils.isNotEmpty(lDateWiseResult)) {
									logger.debug("lDateWiseResult.size() : " + lDateWiseResult.size());
									HashMap<String, Object> lDateWiseMap = lDateWiseResult.get(0);
									String lDateWiseAggregateCycleId = lDateWiseMap.get("aggregate_cycle_id").toString();
									Date lAggregateCycleEndDate = StringUtils
											.getDateFromString(lDateWiseMap.get("aggregate_cycle_end_date").toString(), "yyyy-MM-dd");
									lServiceLog.setAggregate_cycle_id(Integer.parseInt(lDateWiseAggregateCycleId));
									if (lLogEndDate.after(lAggregateCycleEndDate)) {
										lServiceLog.setEnd_date(lAggregateCycleEndDate);
									}
								}
								else {
									continue;
								}
//							}
						}

						boolean isNextLogNeedToCreate = true;
						Date lLastLogEndDate = StringUtils.getDateFromString(lLoggingMap.get("end_date").toString(),
								"yyyy-MM-dd");
						Date lLogStartDate = StringUtils.getDateFromString(StringUtils.getDateAsString(lLogCycleStartDate),
								"yyyy-MM-dd");
						Date lLogEndDate = StringUtils.getDateFromString(StringUtils.getDateAsString(lLogCycleEndDate),
								"yyyy-MM-dd");
						if (lLastLogEndDate.equals(lLogStartDate) || lLastLogEndDate.equals(lLogEndDate)) {
							isNextLogNeedToCreate = false;
						}
						logger.debug("isNextLogNeedToCreate : " + isNextLogNeedToCreate);
						if (isNextLogNeedToCreate) {
							IOrderService lOrderService = new OrderServiceImpl();
							JSONObject lCreateLogResponse = lOrderService.createServiceLog(lServiceLog);
							if (lCreateLogResponse.has(WorkflowConstants.RESPONSE_CODE) && lCreateLogResponse
									.getString(WorkflowConstants.RESPONSE_CODE).equalsIgnoreCase(WorkflowConstants.SUCCESS)
									&& lCreateLogResponse.has("service_log_id")) {
								logger.debug("isNextLogNeedToCreate :::: " + isNextLogNeedToCreate);
								// update last log cycle status
								StringBuilder lUpdateLogCycleQuery = new StringBuilder();
								lUpdateLogCycleQuery.append("update service_log ");
								lUpdateLogCycleQuery.append("set isNextCreated = ? ");
								lUpdateLogCycleQuery.append("where service_log_id = ? limit 1");
								List lUpdateQueryParams = new ArrayList<>();
								lUpdateQueryParams.add(true);
								lUpdateQueryParams.add(lLastLogCycleId);
								int numberOfRowUpdated = lmDataAccessObject.executeUpdate(lUpdateLogCycleQuery.toString(),
										lUpdateQueryParams);
								if (numberOfRowUpdated <= 0) {
									logger.fatal("Last log cycle status is not updated");
									throw new SystemException("",
											"Exception in doCreateServiceLogs : last log cycle status is not updated : ");
								}
							} else {
								throw new SystemException("", "Exception in doCreateServiceLogs : log not created : ");
							}
						}
						if (isNextCreated) {
							logger.debug("isNextCreated ::::: " + isNextCreated);
							// update last log cycle status
							StringBuilder lUpdateLogCycleQuery = new StringBuilder();
							lUpdateLogCycleQuery.append("update service_log ");
							lUpdateLogCycleQuery.append("set isNextCreated = ? ");
							lUpdateLogCycleQuery.append("where service_log_id = ? limit 1");
							List lUpdateQueryParams = new ArrayList<>();
							lUpdateQueryParams.add(true);
							lUpdateQueryParams.add(lLastLogCycleId);
							int numberOfRowUpdated = lmDataAccessObject.executeUpdate(lUpdateLogCycleQuery.toString(),
									lUpdateQueryParams);
							if (numberOfRowUpdated <= 0) {
								logger.fatal("Last log cycle status is not updated:");
								throw new SystemException("",
										"Exception in doCreateServiceLogs :: last log cycle status is not updated :: ");
							}
						}
						logger.debug("before commit ::::: " + lLastLogCycleId);
						//commit the transaction
						lTransactionManager.commit();
						j++;
					}
				}
			}
			lResponse.put("total_execution", j);
		} catch (Exception e1) {
			logger.fatal("Exception in doCreateServiceLogs : ", e1);
			try {
				lTransactionManager.rollback();
				try {
					lConnection.close();
				} catch (SQLException sqlException) {
					logger.fatal("Exception while closing the connection : ", sqlException);
				}
			} catch (Exception e2) {
				logger.fatal("Exception while rolling back the transaction : ", e2);
			}
		} finally {
			lTransactionManager.rollback();
			try {
				if (lConnection != null && !lConnection.isClosed()) {
					lConnection.close();
				}
			} catch (SQLException sqlException) {
				logger.fatal("Exception while closing the connection : ", sqlException);
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving from doCreateServiceLogs : lResponse : " + lResponse.toString());
		}

		return lResponse;
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private Map<String, String> getConsumableUnitData(String pContractNumber, String pOrderItemId,
			String pConsigneeArxId, String pSlotId) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getConsumableUnitData : ");
		}

		LMDataAccessObject accessObject = new LMDataAccessObject();
		StringBuilder lConsumableUnitQuery = new StringBuilder();
		lConsumableUnitQuery.append("select consumable_unit_data_id, consignee_arx_id, slot ");
		lConsumableUnitQuery.append("from consumable_unit_data ");
		lConsumableUnitQuery.append("where contract_number = ? and ");
		lConsumableUnitQuery.append("order_item_id = ? and ");
		lConsumableUnitQuery.append("consignee_arx_id = ? and ");
		lConsumableUnitQuery.append("slot = ? and ");
		lConsumableUnitQuery.append("is_active = ? ");
		List lConsumableUnitQueryParams = new ArrayList<>();
		lConsumableUnitQueryParams.add(pContractNumber);
		lConsumableUnitQueryParams.add(pOrderItemId);
		lConsumableUnitQueryParams.add(pConsigneeArxId);
		lConsumableUnitQueryParams.add(pSlotId);
		lConsumableUnitQueryParams.add(LiteralConstants.BOOLEAN_TRUE);

		Map<String, String> lReturnMap = new HashMap<>();
		List<HashMap<String, Object>> lConsumableUnitDataList = null;
		try {
			lConsumableUnitDataList = accessObject.fetchValues(lConsumableUnitQuery.toString(),
					lConsumableUnitQueryParams);
			if (StringUtils.isNotEmpty(lConsumableUnitDataList)) {
				logger.debug("lConsumableUnitDataList.size() = " + lConsumableUnitDataList.size());
				for (HashMap<String, Object> lConsumableUnitDataMap : lConsumableUnitDataList) {
					lReturnMap.put(
							lConsumableUnitDataMap.get("consignee_arx_id").toString() + "##"
									+ lConsumableUnitDataMap.get("slot").toString(),
							lConsumableUnitDataMap.get("consumable_unit_data_id").toString());
				}
			}
		} catch (Exception e) {
			logger.fatal("Exception in getConsumableUnitData : ", e);
		}

		return lReturnMap;
	}
	
	@Override
	public JSONObject insertDashboardNotification(JSONObject inputJson) throws JSONException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in insertDashboardNotification : inputJson : " + inputJson);
		}
		JSONObject lResponse = new JSONObject();
		try {
			if (!inputJson.has("message")) {
				throw new Exception("Invalid JSON Object. Message is missing");
			}
			LMDataAccessObject lLmDataAccessObject = new LMDataAccessObject();
			int id = this.getLastBulletinId(lLmDataAccessObject) + 1;
			String lBulletinType = inputJson.optString("type", "DASHBOARDNOTF");
			List<String> lQueryParams = new ArrayList<String>();
			lQueryParams.add(String.valueOf(id));
			lQueryParams.add("en_US");
			lQueryParams.add(lBulletinType);
			lQueryParams.add("Normal");
			lQueryParams.add(lBulletinType);
			lQueryParams.add(inputJson.getString("message"));
			lQueryParams.add("Y");
			lQueryParams.add(inputJson.optString("endDate",
					StringUtils.getDateAsString(
							Date.from(new Date().toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime()
									.plusMonths(1).atZone(ZoneId.systemDefault()).toInstant()),
							"yyyy-MM-dd HH:mm:ss")));
			lQueryParams.add(StringUtils.getDateAsString(new Date(), "yyyy-MM-dd HH:mm:ss"));
			String lBulletinQuery = QueryHelper.getQueryByName("insert_ct_bulletin_mb");
			int lRecordInserted = lLmDataAccessObject.executeUpdate(lBulletinQuery, lQueryParams);

			if (lRecordInserted == 0) {
				throw new Exception("Error while saving notification in bulletin");
			}
			lResponse.put(WorkflowConstants.RESPONSE_STATUS, WorkflowConstants.SUCCESS);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Notification saved successfully");
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_STATUS, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Exiting in insertDashboardNotification : lResponse: " + lResponse);
		}
		return lResponse;
	}
	
	private int getLastBulletinId(LMDataAccessObject pLmDataAccessObject) throws Exception {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in insertDashboardNotification : ");
		}

		String lBulletinQuery = QueryHelper.getQueryByName("select_max_id_ct_bulletin_mb");
		List<HashMap<String, Object>> lResultList = pLmDataAccessObject.fetchValues(lBulletinQuery,
				Collections.EMPTY_LIST);
		for (HashMap<String, Object> lResultMap : lResultList) {
			return Integer.valueOf(lResultMap.get("id").toString());
		}
		return 0;
	}
	
	@Override
	public JSONObject updateArxSahayConcent(JSONObject pArxSellerConcent) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in updateArxSahayConcent : ");
		}
		JSONObject lResponse = ArxUtility.updateSellerSahayConcent(pArxSellerConcent.optString("seqId", ""),
				pArxSellerConcent.optString("seller_consent_sahay", ""));
		if (logger.isDebugEnabled()) {
			logger.debug("Exiting in updateArxSahayConcent : lResponse: " + lResponse);
		}
		return lResponse;
	}
	
	@Override
	public Map<String, Object> retrieveClientResponse(JSONObject requestJson, String responseCode,
			String responseMessage) throws JSONException {

		String message = responseMessage;
		String code = responseCode;
		
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in UtilityWsImpl retrieveClientResponse - Request :: " + requestJson);
		}
		final ClientResponse clientResponse = WebServiceUtil.getClientResponse(
				ConfigReader.getProperty("MH_EINVOICE_URL"), requestJson.toString(),
				MediaType.APPLICATION_JSON);
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in UtilityWsImpl retrieveClientResponse - Response :: " + clientResponse);
		}

		Map<String, Object> responseMap = new HashMap<>();
		if (null != clientResponse && clientResponse.getStatus() == Status.OK.getStatusCode()) {
			code = WorkflowConstants.SUCCESS;

			JSONObject responseJson = new JSONObject(clientResponse.getEntity(String.class));

			if (null != responseJson && responseJson.has(WorkflowConstants.MH_RESPONSE)
					&& null != responseJson.get(WorkflowConstants.MH_RESPONSE)) {
				JSONObject responseJsonObject = (JSONObject) responseJson.get(WorkflowConstants.MH_RESPONSE);
				if (responseJsonObject.has(WorkflowConstants.MH_EXT_SYS_RESPONSE)) {
					responseMap.put(WorkflowConstants.RESPONSE, responseJsonObject
							.get(WorkflowConstants.MH_EXT_SYS_RESPONSE));
				}
			}
		} else {
			message = WorkflowConstants.ERR_INCORRECT_INVALID_INPUT;
		}

		responseMap.put(WorkflowConstants.RESPONSE_CODE, code);
		responseMap.put(WorkflowConstants.RESPONSE_MESSAGE, message);
		return responseMap;
	}

	@Override
	public JSONObject activeDashboardNotifications(JSONObject inputJson) throws JSONException{
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in activeDashboardNotifications : inputJson : " + inputJson);
		}
		JSONObject lResponse = new JSONObject();
		List<JSONObject> lListArray =new ArrayList();
		try {
			
			LMDataAccessObject lLmDataAccessObject = new LMDataAccessObject();
			String lLanguageType = inputJson.optString("LANGUAGE", "en_us");
			List<String> lQueryParams = new ArrayList<String>();
			lQueryParams.add(lLanguageType);
			lQueryParams.add("DASHBOARDNOTF");
			String lBulletinQuery = QueryHelper.getQueryByName("select_active_bulletin_notification_for_mobile_app");
			List<HashMap<String, Object>> lDataList = lLmDataAccessObject.fetchValues(lBulletinQuery, lQueryParams);
			
			
			
			if (StringUtils.isNotEmpty(lDataList)) {
				
				for (HashMap<String, Object> datalist: lDataList)
				{
				JSONObject lJsonObj	=new JSONObject();
				lJsonObj.put("BULLETIN_MSG", datalist.get("BULLETIN_MSG"));
				lListArray.add(lJsonObj);
				}
				lResponse.put(LiteralConstants.DATA,lListArray);
				lResponse.put(WorkflowConstants.RESPONSE_STATUS, WorkflowConstants.SUCCESS);
			}else {
				lResponse.put(WorkflowConstants.RESPONSE_STATUS, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "No Data Found");
			}
			
		} catch (Exception e) {
			lResponse.put(WorkflowConstants.RESPONSE_STATUS, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Exiting in activeDashboardNotifications : lResponse: " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject getEncryptedStringValue(String inputString) {

		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getEncryptedStringValue : inputString : " + inputString);
		}
		JSONObject lResponse = new JSONObject();
		try {
			String encryptionValue=EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(
					inputString, ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY)));
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
			lResponse.put("value", encryptionValue);
		} catch (Exception e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				e1.printStackTrace();
			}
			
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Exiting in getEncryptedStringValue : lResponse: " + lResponse);
		}
		return lResponse;
	
	}
}
