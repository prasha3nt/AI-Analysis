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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.collections.CollectionUtils;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.ws.rs.core.MediaType;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.Seller;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IOrderServiceHelper;
import com.idal.gem.interfaces.IRevenueService;
import com.idal.gem.service.OrderServiceHelperImpl;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.service.RevenueServiceImpl;
import com.idal.gem.tools.ArxUtility;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DateUtility;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.MailNotificationUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;
import com.sun.jersey.api.client.Client;
import com.sun.jersey.api.client.ClientResponse;
import com.sun.jersey.api.client.WebResource;

/**
 * 
 * @author 
 * @since 1.0
 * @version 1.0 
 * 
 */
@WebServlet("/GenerateEinvoiceAutoPDF") 
public class GenerateEinvoiceAutoPDF extends HttpServlet {

	private static final long serialVersionUID = -1L;
	private static final Logger LOGGER = LogManager.getLogger(GenerateEinvoice.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public GenerateEinvoiceAutoPDF() {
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
		generateEinvoiceAutoPDF(request, response);
	}
	
	
	private void generateEinvoiceAutoPDF(HttpServletRequest request, HttpServletResponse response) {
		
		try {
			String lEinvoiceAutoPDFQuery = QueryHelper.getQueryByName("select_orders_with_pending_einvoice_pdf");			
			StringBuilder lPercentageQuery = new StringBuilder();
			lPercentageQuery.append(lEinvoiceAutoPDFQuery);
			lPercentageQuery.append(" order BY CREATION_DATE");
			lPercentageQuery.append(" LIMIT ");
			lPercentageQuery.append(ConfigReader.getProperty("PDF_LIMIT"));
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lPercentageQuery.toString(), null);
			
			LOGGER.debug("AutoEinvoicePDF lDataList - ", lDataList.size());
			if (lDataList != null && CollectionUtils.isNotEmpty(lDataList)) {
				
				String lContractNumber=null;
				JSONObject lTransactionChargeDetails=null;
				JSONObject lSellerDetails=null;
				JSONObject lBuyerDetails=null;
				Date lCreationDate=null;
				String lGemReceiptNumber=null;
				String lTanNumber=null;
				JSONObject lEinvoiceResponse=null;
				String lPaymentId=null;
				
				IOrderService lOrderService = new OrderServiceImpl();
				OrderServiceHelperImpl orderServicehelper = new OrderServiceHelperImpl();
				for (int i = 0; i < lDataList.size(); i++) {
					try {
						lContractNumber = lDataList.get(i).get("CONTRACT_NUMBER").toString();
						Order lOrder = lOrderService.getOrder(lContractNumber);
						lTransactionChargeDetails = new JSONObject(lDataList.get(i).get("TRANSACTION_DETAILS").toString());
						lSellerDetails = new JSONObject(lDataList.get(i).get("SELLER_DETAILS").toString());
						lBuyerDetails = new JSONObject(lDataList.get(i).get("BUYER_DETAILS").toString());
						lCreationDate = (Date) lDataList.get(i).get("CREATION_DATE");
						lGemReceiptNumber = lDataList.get(i).get("INVOICE_NUMBER").toString();
						if (lTransactionChargeDetails.has("tanNumber")
								&& lTransactionChargeDetails.getString("tanNumber") != null)
							lTanNumber = lTransactionChargeDetails.getString("tanNumber");
						lEinvoiceResponse = new JSONObject(lDataList.get(i).get("EINVOICE_RESPONSE_DATA").toString());
						lPaymentId = lDataList.get(i).get("PAYMENT_ID").toString();
						
						boolean isEInvoicePDFGenerated = orderServicehelper.generateEInvoicePDF(lTransactionChargeDetails,
								lSellerDetails, lBuyerDetails, lOrder, lCreationDate, lGemReceiptNumber, lTanNumber,
								lEinvoiceResponse, lPaymentId);
						
						if (isEInvoicePDFGenerated) {
							orderServicehelper.updateTransactionEinvoiceAdditionalDetails(lContractNumber, "isEinvoicePDFGenerated", true);
							orderServicehelper.updateOrderAdditionalDetails(lOrder, "isEinvoiceGenerated", true);

							LOGGER.debug("E-invoice Auto PDF generated successfully ");
						}
						LOGGER.debug("is EInvoicePDFGenerated lResponse : " + isEInvoicePDFGenerated);

					}

					catch (Exception ex) {
						LOGGER.fatal("Error while GenerateEinvoiceAutoPDF - ", ex);
					}
				}

			}
		} catch (Exception ex) {
			LOGGER.fatal("Error while AutoEinvoicePDF - ", ex);
		}
	}
}
	