/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.servlets;

import java.io.IOException;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;
import com.polaris.tools.WebServiceUtil;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * Servlet implementation class FulfilmentMailSchedular
 */
@WebServlet("/FulfilmentMailSchedular")
public class FulfilmentMailScheduler extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger logger = LogManager.getLogger(ShipmentNotification.class.getName());
       
    /**
     * @see HttpServlet#HttpServlet()
     */
    public FulfilmentMailScheduler() {
        super();
        // TODO Auto-generated constructor stub
    }

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse response)
	 */
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		// TODO Auto-generated method stub
		response.getWriter().append("Served at: ").append(request.getContextPath());
		
		
		logger.debug("Entering in FulfilmentMail Schedular ::  ");
		LMDataAccessObject accessObject = new LMDataAccessObject();
		
		ServiceUtil serviceUtil = ServiceUtil.getInstance();
		Connection connection;
				
		try
		{
			
			String queryToGetPendingMail = "select * from PendingMailNotification;";
			List<String> queryParams = new ArrayList<String>();
			List<HashMap<String, Object>> pendingMainData = accessObject.fetchValues(queryToGetPendingMail, queryParams);
			try
			{
				if(pendingMainData != null && pendingMainData.size() > 0)
				{
					for(int i = 0; i < pendingMainData.size(); i++)
					{
						HashMap<String, Object> rowdata = pendingMainData.get(i);
						
						if(rowdata.containsKey(LiteralConstants.URL) && rowdata.containsKey(WorkflowConstants.INPUT) && rowdata.containsKey(LiteralConstants.CONTRACT_NUMBER) && rowdata.containsKey("correlationId"))
						{
							String url = rowdata.get(LiteralConstants.URL).toString();
							String input = rowdata.get(WorkflowConstants.INPUT).toString();
							String contract_number = rowdata.get(LiteralConstants.CONTRACT_NUMBER).toString();
							String correlationId = rowdata.get("correlationId").toString();
							
							String lStrResponse = WebServiceUtil.getResponse(url, input, WorkflowConstants.CONTENT_TYPE_APPLICATION_JSON, WorkflowConstants.REQUEST_TYPE_POST);
							JSONObject responseJson = new JSONObject(lStrResponse);
							
							String lStatus = "";
							if(responseJson.has(LiteralConstants.STATUS))
							{
								lStatus = responseJson.getString(LiteralConstants.STATUS);
							}
							else
							{
								lStatus = "";
							}
							
							
							if(lStatus.equals("success") || lStatus.equals("SUCCESS"))
							{
								connection = serviceUtil.getConnection();
								connection.setAutoCommit(false);
								accessObject.setConnection(connection);
								
								String successedMailhistoryTableInsert = QueryHelper.getQueryByName("insert_mailNotificationHistory");
	
								List<String> queryParamsForHistoryTable = new LinkedList<String>();
								queryParamsForHistoryTable.add(contract_number);
								queryParamsForHistoryTable.add(correlationId);
								queryParamsForHistoryTable.add(url);
								queryParamsForHistoryTable.add(input);
								queryParamsForHistoryTable.add(lStrResponse);
								queryParamsForHistoryTable.add(lStatus);
								queryParamsForHistoryTable.add("OrderPlaceSellerNotification");
								
								int rowAdded = accessObject.executeUpdate(successedMailhistoryTableInsert, queryParamsForHistoryTable);
								logger.debug("Mail send successful by Schedular ::  ");
								logger.debug("Data Added in mail histtory table with order number :: " + contract_number);
								
								String queryDeleteSucceedMail = "delete from PendingMailNotification where correlationId = ?;";
								List<String> deleteQueryParams = new ArrayList<String>();
								deleteQueryParams.add(correlationId);
								
								int deletedRow = accessObject.executeUpdate(queryDeleteSucceedMail, deleteQueryParams);
								connection.commit();
							}
							if(lStatus.equals("failure") || lStatus.equals("FAILURE") || lStatus.equals(""))
							{
								// In case scheduler send the pending mail again but get the failure response again
								String updateMailTable = QueryHelper.getQueryByName("update_pendingMailNotification");
								List<String> queryParamToUpadte = new ArrayList<String>();
								queryParamToUpadte.add(lStatus);
								queryParamToUpadte.add(correlationId);
								
								int updateRow = accessObject.executeUpdate(updateMailTable, queryParamToUpadte);
								
								logger.debug("Pending mail For correlationId : "  + correlationId + " hit by the scheduler but again its fail");
							}
							
						}
						
					}
				}
			}
			catch(Exception exc)
			{
				logger.fatal("Exception in updating the succeed mail in history table or deleting from pending mail table ::  " + exc.getMessage());
			}
		} 
		catch(Exception e)
		{
			logger.fatal("Exception to pull the pending mail from the Pending Mail Notification Tbale ::  " + e.getMessage());
		}
		
		logger.debug("Exit FULfilmentMail Schedular ::  ");

		
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse response)
	 */
	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		// TODO Auto-generated method stub
		doGet(request, response);
	}

}
