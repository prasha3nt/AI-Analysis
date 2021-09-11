package com.idal.gem.servlets;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.idal.gem.entities.Order;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.JSONUtility;
import com.idal.gem.tools.TransactionManager;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

@WebServlet("/VerifyTdsPaymentStatus")
public class VerifyTdsPaymentStatus extends HttpServlet{

	private static final long serialVersionUID = 2284468295873870015L;
	private static final Logger logger = LogManager.getLogger(VerifyTdsPaymentStatus.class.getName());
	
	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public VerifyTdsPaymentStatus() {
		super();
	}

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		doPost(request, response);
	}
	

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		try {
			verifyTdsPaymentStatus(request, response);			
		} catch(Exception e) {
			logger.fatal("Exception in verifyTdsPaymentStatus : " + e.getMessage());
		}
	}

	private void verifyTdsPaymentStatus(HttpServletRequest request, HttpServletResponse response) throws Exception {
		if (logger.isDebugEnabled())
			logger.debug("Starting verify order payment status");
		String lStrQuery = "select a.PAYMENT_ID, a.CONTRACT_NUMBER, a.TRANSACTION_STATUS, b.TRANSACTION_STATUS as tds_status, b.pan_number, b.organization_id, b.tds_fy from order_payment_transaction a"
				+ " inner join ot_seller_tds_ledger_master b on a.PAYMENT_ID = b.PAYMENT_ID where a.TRANSACTION_STATUS <> ? and b.TRANSACTION_STATUS = ? limit 200";
		List<String> lQueryParam = new ArrayList<String>();
		lQueryParam.add("Pending");
		lQueryParam.add("Pending");

		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		TransactionManager lTransactionManager = null;
		IOrderService lOrderService = null;
		Order lOrder = null;
		String lStatus = null;
		List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lStrQuery, lQueryParam);
		if (lDataList != null && !lDataList.isEmpty()) {
				for (HashMap<String, Object> lRow : lDataList) {
					Boolean lResult = null;
					if (isRecordValid(lRow)) {
						lTransactionManager = new TransactionManager();
						lTransactionManager.begin();
						lOrder = new Order();
						lOrder.setNumber(lRow.get("CONTRACT_NUMBER").toString());
						lOrder.setPaymentId(lRow.get("PAYMENT_ID").toString());
						lOrder.setPanNumber(lRow.get("pan_number").toString());
						lOrder.setStatusUpdateTransaction(true);
						
						lOrderService = new OrderServiceImpl();
						try {
						lStatus = lRow.get("TRANSACTION_STATUS").toString();
						if (lStatus.equalsIgnoreCase("Success")) {
							lOrder.setWfAction("paymentSuccessful");
							if(JSONUtility.isSuccessResponse(lOrderService.updateOrderPaymentStatus(lOrder))){
								lResult = true;
							} else {
								lResult = false;								
							}
						} else if (lStatus.equalsIgnoreCase("Failure") || lStatus.equalsIgnoreCase("Cancelled")) {
							lOrder.setWfAction("paymentFailed");
							if(JSONUtility.isSuccessResponse(lOrderService.updateOrderPaymentStatus(lOrder))){
								lResult = true;
							} else {
								lResult = false;								
							}
						}

					}catch (SystemException e) {
						logger.fatal("Exception in sellerTdsTransactionStatusHandler: " + e.getMessage());
						if (lTransactionManager != null) {
							lTransactionManager.rollback();
						}
					}}
					
					if(lTransactionManager != null && lResult != null && lResult) {
						lTransactionManager.commit();
					} else if(lTransactionManager != null) {
						lTransactionManager.rollback();
					}
					lTransactionManager = null;
					lOrderService = null;
					lOrder = null;
				}
			}
	}

	private boolean isRecordValid(HashMap<String, Object> pRow) {
		if (logger.isDebugEnabled())
			logger.debug("Entering isRecordValid in VerifyTdsPaymentStatus");
		if(pRow.get("organization_id") == null || pRow.get("organization_id").toString().isEmpty()) {
			return false;
		}
		if(pRow.get("CONTRACT_NUMBER") == null || pRow.get("CONTRACT_NUMBER").toString().isEmpty()) {
			return false;
		}
		if(pRow.get("TRANSACTION_STATUS") == null || pRow.get("TRANSACTION_STATUS").toString().isEmpty()) {
			return false;
		}
		if(pRow.get("tds_status") == null || pRow.get("tds_status").toString().isEmpty()) {
			return false;
		}
		if(pRow.get("pan_number") == null || pRow.get("pan_number").toString().isEmpty()) {
			return false;
		}
		if(pRow.get("PAYMENT_ID") == null || pRow.get("PAYMENT_ID").toString().isEmpty()) {
			return false;
		}
		if(pRow.get("tds_fy") == null || pRow.get("tds_fy").toString().isEmpty()) {
			return false;
		}
		
		return true;
	}
}
