package com.idal.gem.servlets;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import com.idal.gem.interfaces.IRevenueService;
import com.idal.gem.service.RevenueServiceImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * Servlet implementation class AutoTDSUploadReminder
 */
@WebServlet("/AutoTDSUploadReminder")
public class AutoTDSUploadReminder extends HttpServlet {
	private static final long serialVersionUID = -1L;
	private static final Logger LOGGER = LogManager.getLogger(AutoTDSUploadReminder.class.getName());

       
    /**
     * @see HttpServlet#HttpServlet()
     */
    public AutoTDSUploadReminder() {
        super();
        // TODO Auto-generated constructor stub
    }

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse response)
	 */
    @Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		doPost(request, response);
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse response)
	 */
    @Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
    	autoTDSUploadReminder(request, response);
	}
	
	
	private void autoTDSUploadReminder(HttpServletRequest request, HttpServletResponse response) {
		try {
			
			String lQuery = QueryHelper.getQueryByName("tds_document_not_upload_organization");
			List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add("1");
			lQueryParam.add("1");
			lQueryParam.add("Success");
			final LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			final List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery, lQueryParam);
			
			if (lDataList != null && !lDataList.isEmpty()) {
				for (int i = 0; i < lDataList.size(); i++) {
					MailNotificationUtility.reminderMailForAMCTCPayment(lDataList.get(i).get("contract_number").toString());
				}
			}
			
			
			StringBuilder lAutoEinvoiceReminderQuery = new StringBuilder(QueryHelper.getQueryByName("select_orders_with_pending_einvoice"));
			lAutoEinvoiceReminderQuery.append(" = ? order BY a.createOn");
			List<String> lQueryParams = new ArrayList<>();
			//lQueryParams.add(WorkflowConstants.ORDER_STATUS_WAITING_FOR_SELLER_PAYMENT);
			//lQueryParams.add(ConfigReader.getProperty("EINVOICE_CUT_OFF_DATE"));
			lQueryParams.add(lAutoEinvoiceDetails.optString("AutoInvoiceReminderDay"));
			List<HashMap<String, Object>> lData = lAccessObject.fetchValues(lAutoEinvoiceReminderQuery.toString(), lQueryParams);
			if (lData != null && !lData.isEmpty()) {
				for (int i = 0; i < lData.size(); i++) {
					String lContractNumber = lData.get(i).get("contract_number").toString();
					String lPanNumber = lData.get(i).get("pan_number").toString();
					String lFinancialYear = DateUtility
							.getFinancialYearFromDateWithoutDate((Date) lData.get(i).get("createOn"));
					IRevenueService lIRevenueService = new RevenueServiceImpl();
					boolean lIsSellerPaidAmc = lIRevenueService.isSellerPaidAmc(lPanNumber, lFinancialYear);
					Map<String, Object> lResult = lIRevenueService.isTransactionEinvoiceCreated(lPanNumber, lFinancialYear,
							lContractNumber);
					if ((!lIsSellerPaidAmc && !(boolean) lResult.get("result")) || lIsSellerPaidAmc) {
						MailNotificationUtility.reminderMailForAutoEinvoiceGenerated(lContractNumber);
					}
				}
			}
			
		} catch (Exception ex) {
			LOGGER.fatal("Error while autoEInvoiceReminder - ", ex);
		}
	}

}
