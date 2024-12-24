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
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lQuery, lQueryParam);
						
			if (lDataList != null && !lDataList.isEmpty()) {
				LOGGER.debug("list for organization  :: lDataList :: " + lDataList);
				for (int i = 0; i < lDataList.size(); i++) {
					String nQuery = QueryHelper.getQueryByName("tds_document_not_upload_contractnum");
					List<String> nQueryParam = new ArrayList<>();
					nQueryParam.add(lDataList.get(i).get("organization_id").toString());
					nQueryParam.add("1");
					nQueryParam.add("1");
					nQueryParam.add("Success");
					List<HashMap<String, Object>> nDataList = lmDataAccessObject.fetchValues(nQuery, nQueryParam);
					
					
					if (nDataList != null && !nDataList.isEmpty()) {
						LOGGER.debug("list for contract  :: lDataList :: " + nDataList);
						MailNotificationUtility.reminderMailForTDSUpload(nDataList,
								nDataList.get(0).get("reference_number").toString());
					}
					
					else {
						LOGGER.debug("list for contract is empty");
					}
					
				}
			}
			
			else {
				LOGGER.debug("list for organization is empty");

			}
			
		} catch (Exception ex) {
			LOGGER.fatal("Error while autoEInvoiceReminder - ", ex);
		}
	}

}
