package com.idal.gem.servlets;

/* Created for GEMMISC-558*/

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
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
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author i_vbhavya
 * @since 1.0
 * @version 1.0 Servlet implementation class ExpireOrder
 * 
 */
@WebServlet("/OrderAutoRejected")
public class OrderAutoRejected extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger logger = LogManager.getLogger(OrderAutoRejected.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public OrderAutoRejected() {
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
		expireOrders(request, response);
	}

	public void expireOrders(HttpServletRequest request, HttpServletResponse response) {
		if (logger.isDebugEnabled())
			logger.debug("Starting OrderAutoRejected Servlet");
		System.out.println("Hi");
		String lOrderExpireDurationAfterSpecificDate = ConfigReader.getProperty("orderExpirePeriodAfterSpecificDate");
		String lCancelOrderDate = ConfigReader.getProperty("cancelOrderDate");
		StringBuilder lStrQuery = new StringBuilder();
		lStrQuery.append("select contract_number,wfStage,wfStatus,project from `order` ");
		lStrQuery.append("where wfStage= ? AND wfStatus in (?) AND scope_of_work_document_for_lumpsum_amendment = ?");
		lStrQuery.append(" AND date(createOn) >= ? AND createOn <= now() - INTERVAL ");
		lStrQuery.append(lOrderExpireDurationAfterSpecificDate);

		List<String> lQueryParam = new ArrayList<String>();
		lQueryParam.add("OrderPlaced");
		lQueryParam.add("WaitingForSellerConfirmation");
		lQueryParam.add("true");
		/*lQueryParam.add(WorkflowConstants.BID_ORDER);
		lQueryParam.add(WorkflowConstants.DA_ORDER);
		lQueryParam.add(WorkflowConstants.RA_ORDER);
		lQueryParam.add(WorkflowConstants.SOFT_BID_ORDER);*/
		lQueryParam.add(lCancelOrderDate);

		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			lConnection = ServiceUtil.getInstance().getConnection();

			lmDataAccessObject.setConnection(lConnection);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lStrQuery.toString(), lQueryParam);
			IOrderService orderServiceImpl = new OrderServiceImpl();
			Order lOrder = null;
			if (lDataList != null && lDataList.size() > 0) {
				if (logger.isDebugEnabled())
					logger.debug("No Of Auto rejected Orders : " + lDataList.size());
				for (int i = 0; i < lDataList.size(); i++) {
					lOrder = new Order();
					lOrder.setNumber(lDataList.get(i).get("contract_number").toString());
					lOrder.setRejectionDate((new Date()));
					lOrder.setIsEsignDone("O");
					lOrder.setReason("Auto Rejected by system after " + lOrderExpireDurationAfterSpecificDate + " of non-acceptance");
					orderServiceImpl.rejectOrder(lOrder);
				}
			}
		} catch (Exception e) {
			logger.fatal("Error while executing auto Rejection scheduler", e);
		} finally {
			if (lConnection != null) {
				try {
					lConnection.close();
				} catch (SQLException e) {
					logger.fatal("Unable to close connection in OrderAutoRejected Servlet");
				}
				lConnection = null;
				lmDataAccessObject.setConnection(null);
			}
		}
		if (logger.isDebugEnabled())
			logger.debug("Finished OrderAutoRejected Servlet");
	}
}

