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
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.constants.WfActionConstants;
import com.idal.gem.entities.Order;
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
		lQueryParam.add(LiteralConstants.PENDING);
		lQueryParam.add(LiteralConstants.PENDING);

		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
		String lStatus = null;
		List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lStrQuery, lQueryParam);
		if (lDataList != null && !lDataList.isEmpty()) {
				for (HashMap<String, Object> lRow : lDataList) {
					if (isRecordValid(lRow)) {
						Order lOrder = new Order();
						lOrder.setNumber(lRow.get(WorkflowConstants.DB_CONTACT_NUMBER_1).toString());
						lOrder.setPaymentId(lRow.get(WorkflowConstants.PAYMNET_ID).toString());
						lOrder.setPanNumber(lRow.get(WorkflowConstants.PAN_NUMBER).toString());
						lOrder.setStatusUpdateTransaction(true);
						try {
						lStatus = lRow.get(WorkflowConstants.TRANSACTION_STATUS).toString();
						if (lStatus.equalsIgnoreCase(LiteralConstants.SUCCESS)) {
							lOrder.setWfAction(WfActionConstants.paymentSuccessful);
							this.processTdsPaymentStatus(lOrder);
						} else if (lStatus.equalsIgnoreCase(LiteralConstants.FAILURE) || lStatus.equalsIgnoreCase(LiteralConstants.CANCELLED)) {
							lOrder.setWfAction(WfActionConstants.paymentFailed);
							this.processTdsPaymentStatus(lOrder);
						}

					}catch (Exception e) {
						logger.fatal("Exception in verifyTdsPaymentStatus: " + e.getMessage());
					 }
						}
				}
			}
		}catch (Exception e) {
			logger.fatal("Error while executing verifyTdsPaymentStatuss", e);
		}
		if (logger.isDebugEnabled())
			logger.debug("Finished verifyTdsPaymentStatus");
	}

	private boolean isRecordValid(HashMap<String, Object> pRow) {
		if (logger.isDebugEnabled())
			logger.debug("Entering isRecordValid in VerifyTdsPaymentStatus");
		if(pRow.get(LiteralConstants.ORGANIZATION_ID) == null || pRow.get(LiteralConstants.ORGANIZATION_ID).toString().isEmpty()) {
			return false;
		}
		if(pRow.get(WorkflowConstants.DB_CONTACT_NUMBER_1) == null || pRow.get(WorkflowConstants.DB_CONTACT_NUMBER_1).toString().isEmpty()) {
			return false;
		}
		if(pRow.get(WorkflowConstants.TRANSACTION_STATUS) == null || pRow.get(WorkflowConstants.TRANSACTION_STATUS).toString().isEmpty()) {
			return false;
		}
		if(pRow.get("tds_status") == null || pRow.get("tds_status").toString().isEmpty()) {
			return false;
		}
		if(pRow.get(WorkflowConstants.PAN_NUMBER) == null || pRow.get(WorkflowConstants.PAN_NUMBER).toString().isEmpty()) {
			return false;
		}
		if(pRow.get(WorkflowConstants.PAYMNET_ID) == null || pRow.get(WorkflowConstants.PAYMNET_ID).toString().isEmpty()) {
			return false;
		}
		if(pRow.get(LiteralConstants.TDS_FY) == null || pRow.get(LiteralConstants.TDS_FY).toString().isEmpty()) {
			return false;
		}
		
		return true;
	}
	public void processTdsPaymentStatus(Order pOrder) {
		TransactionManager lTransactionManager = new TransactionManager();
		JSONObject lResponse = new JSONObject();
		try {
					lTransactionManager.begin();
					IOrderService lIOrderService = new OrderServiceImpl();
					lResponse = lIOrderService.updateOrderPaymentStatus(pOrder);
					if (!JSONUtility.isSuccessResponse(lResponse)) {
						throw new Exception("Exception while processTdsPaymentStatus");	
					}
			lTransactionManager.commit();
		} catch (JSONException e) {
			logger.fatal(
					"Error while processing processTdsPaymentStatus ",e);
		} catch (Exception e) {
			logger.fatal(
					"Error while processing processTdsPaymentStatus", e);
		} finally {
			lTransactionManager.rollback();
		}
	}
}
