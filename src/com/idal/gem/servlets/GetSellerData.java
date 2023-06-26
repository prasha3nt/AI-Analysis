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
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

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
import com.idal.gem.entities.Seller;
import com.idal.gem.exception.SystemException;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;
import com.polaris.tools.WebServiceUtil;
import com.sun.jersey.api.client.ClientResponse;
import com.sun.jersey.api.client.ClientResponse.Status;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0 Servlet implementation class ExpireOrder
 */
@WebServlet("/GetSellerData")
public class GetSellerData extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger logger = LogManager.getLogger(GetSellerData.class.getName());

	/**
	 * @see HttpServlet#HttpServlet()
	 */
	public GetSellerData() {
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
			logger.debug("Starting Expire Order Servlet");

		List<String> lQueryParam = new ArrayList<String>();
		Connection lConnection = null;
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		try {
			String lStrQuery = QueryHelper.getQueryByName("select_sellerentitynotificationtobeset");
			lConnection = ServiceUtil.getInstance().getConnection();

			lmDataAccessObject.setConnection(lConnection);
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lStrQuery, lQueryParam);

			if (lDataList != null && lDataList.size() > 0) {
				if (logger.isDebugEnabled())
					logger.debug("No Of Expired Orders : " + lDataList.size());
				for (int i = 0; i < lDataList.size(); i++) {
					String organizationId = lDataList.get(i).get(LiteralConstants.ENTITY).toString();
					Seller lSeller = new Seller();
					lSeller.setCompany_id(organizationId);
					getUserDetails("-1",
							"%26%3AARMAAL%3AARMAAL%3ABank%3A1%3A86d79179a9b3d212f425d42741477a5c10362653%7EUuVaCKAFiP4FDdBVvQHw28coFl%2BM7lNe9n5fY2EgDWwqJLdLU0rjzcNoMF1trAOl4GcekLS4USg9cLGro9OXE7x3xlLUvtXP5lX9hzdtoVoNDvubnxcoJWFu8RadgwTok0ANNTUhwzl4vJ4nqeH%2FXv2lTlgTkgtKxuT6QL3I%2Bvs%3D",
							lSeller);
					String updateSellerData = QueryHelper.getQueryByName("update_sellerentitynotificationtobeset");
					List sellerData = new ArrayList();
					sellerData.add(lSeller.getMobile());
					sellerData.add(lSeller.getEmail());
					sellerData.add(lSeller.getOrganizationName());
					sellerData.add(lSeller.getCompany_id());
					lmDataAccessObject.executeUpdate(updateSellerData, sellerData);
				}
			}
		} catch (Exception e) {
			logger.fatal(e);
		} finally {
			if (lConnection != null) {
				try {
					lConnection.close();
				} catch (SQLException e) {
					logger.fatal("Unable to close connection in Expire Order Servlet");
				}
				lConnection = null;
				lmDataAccessObject.setConnection(null);
			}
		}
		if (logger.isDebugEnabled())
			logger.debug("Finished Expire Order Servlet");
	}

	private void putSellerDetails(Object lEntity, JSONObject pEntityDetails) throws JSONException {
		Seller seller = (Seller) lEntity;
		boolean isSellerOrgExists = false;
		if (pEntityDetails.has("entityList")) {
			JSONArray lListEntity = pEntityDetails.getJSONArray("entityList");
			for (int i = 0; i < lListEntity.length(); i++) {
				JSONObject lJsonEntity = lListEntity.getJSONObject(i);
				if (lJsonEntity.has(LiteralConstants.PARENTID)) {
					if (lJsonEntity.getString(LiteralConstants.PARENTID).equals(WorkflowConstants.SELLER_PARENT_ID)) {
						isSellerOrgExists = true;
						if (lJsonEntity.has("seqId")) {
							seller.setOrganizationId(lJsonEntity.getString("seqId"));
						}
						if (lJsonEntity.has(LiteralConstants.ENTITY_DESCR)) {
							seller.setOrganizationName(lJsonEntity.getString(LiteralConstants.ENTITY_DESCR));
						}
						if (lJsonEntity.has(LiteralConstants.ENTITYENV)) {
							JSONObject entityEnv = lJsonEntity.getJSONObject(LiteralConstants.ENTITYENV);
							if (entityEnv.has("GSTIN")) {
								seller.setGSTIN(entityEnv.getString("GSTIN"));
							}
							if (entityEnv.has("COMPANY_DETAIL")) {
								JSONObject companyDetails = new JSONObject(entityEnv.getString("COMPANY_DETAIL"));
								if (companyDetails.has("companyAddress")) {
									JSONArray lCompanyAddresses = companyDetails.getJSONArray("companyAddress");
									JSONObject lFirstBillingAddress = null;
									JSONObject lFirstRegisteredAddress = null;
									JSONObject lFirstAddress = null;
									for (int j = 0; j < lCompanyAddresses.length(); j++) {
										JSONObject lJsonCompanyAddress = lCompanyAddresses.getJSONObject(j);
										if (lJsonCompanyAddress.has(WorkflowConstants.TYPE_OF_ADDRESS)) {
											if (lFirstBillingAddress == null
													&& lJsonCompanyAddress.getString(WorkflowConstants.TYPE_OF_ADDRESS) != null
													&& lJsonCompanyAddress.getString(WorkflowConstants.TYPE_OF_ADDRESS).equalsIgnoreCase(
															WorkflowConstants.TYPE_OF_SELLER_ADDRESS_BILLING)) {
												lFirstBillingAddress = lJsonCompanyAddress;
												break;
											}
											if (lFirstRegisteredAddress == null
													&& lJsonCompanyAddress.getString(WorkflowConstants.TYPE_OF_ADDRESS) != null
													&& lJsonCompanyAddress.getString(WorkflowConstants.TYPE_OF_ADDRESS).equalsIgnoreCase(
															WorkflowConstants.TYPE_OF_SELLER_ADDRESS_REGISTERED))
												lFirstRegisteredAddress = lJsonCompanyAddress;

											if (lFirstAddress == null
													&& lJsonCompanyAddress.getString(WorkflowConstants.TYPE_OF_ADDRESS) != null
													&& !lJsonCompanyAddress.getString(WorkflowConstants.TYPE_OF_ADDRESS).equalsIgnoreCase(
															WorkflowConstants.TYPE_OF_SELLER_ADDRESS_BILLING)
													&& !lJsonCompanyAddress.getString(WorkflowConstants.TYPE_OF_ADDRESS).equalsIgnoreCase(
															WorkflowConstants.TYPE_OF_SELLER_ADDRESS_REGISTERED))
												lFirstAddress = lJsonCompanyAddress;
										}
									}
									if (lFirstBillingAddress != null) {
										if (lFirstBillingAddress.has(WorkflowConstants.MOBILE_NO))
											seller.setMobile(lFirstBillingAddress.getString(WorkflowConstants.MOBILE_NO));
										if (lFirstBillingAddress.has(WorkflowConstants.EMAILID))
											seller.setEmail(lFirstBillingAddress.getString(WorkflowConstants.EMAILID));
										if (lFirstBillingAddress.has(WorkflowConstants.STATE))
											seller.setState(lFirstBillingAddress.getString(WorkflowConstants.STATE));
										if (lFirstBillingAddress.has(WorkflowConstants.ROAD_STREET_POST))
											seller.setAddress(lFirstBillingAddress.getString(WorkflowConstants.ROAD_STREET_POST));
										if (lFirstBillingAddress.has(WorkflowConstants.PINCODE_1))
											seller.setZip(lFirstBillingAddress.getString(WorkflowConstants.PINCODE_1));
										if (lFirstBillingAddress.has(WorkflowConstants.TOWN_CITY_DISTRICT))
											seller.setCity(lFirstBillingAddress.getString(WorkflowConstants.TOWN_CITY_DISTRICT));
										seller.setCountry(" ");

									} else if (lFirstRegisteredAddress != null) {
										if (lFirstRegisteredAddress.has(WorkflowConstants.MOBILE_NO))
											seller.setMobile(lFirstRegisteredAddress.getString(WorkflowConstants.MOBILE_NO));
										if (lFirstRegisteredAddress.has(WorkflowConstants.EMAILID))
											seller.setEmail(lFirstRegisteredAddress.getString(WorkflowConstants.EMAILID));
										if (lFirstRegisteredAddress.has(WorkflowConstants.STATE))
											seller.setState(lFirstRegisteredAddress.getString(WorkflowConstants.STATE));
										if (lFirstRegisteredAddress.has(WorkflowConstants.ROAD_STREET_POST))
											seller.setAddress(lFirstRegisteredAddress.getString(WorkflowConstants.ROAD_STREET_POST));
										if (lFirstRegisteredAddress.has(WorkflowConstants.PINCODE_1))
											seller.setZip(lFirstRegisteredAddress.getString(WorkflowConstants.PINCODE_1));
										if (lFirstRegisteredAddress.has(WorkflowConstants.TOWN_CITY_DISTRICT))
											seller.setCity(lFirstRegisteredAddress.getString(WorkflowConstants.TOWN_CITY_DISTRICT));
										seller.setCountry(" ");
									} else if (lFirstAddress != null) {
										if (lFirstAddress.has(WorkflowConstants.MOBILE_NO))
											seller.setMobile(lFirstAddress.getString(WorkflowConstants.MOBILE_NO));
										if (lFirstAddress.has(WorkflowConstants.EMAILID))
											seller.setEmail(lFirstAddress.getString(WorkflowConstants.EMAILID));
										if (lFirstAddress.has(WorkflowConstants.STATE))
											seller.setState(lFirstAddress.getString(WorkflowConstants.STATE));
										if (lFirstAddress.has(WorkflowConstants.ROAD_STREET_POST))
											seller.setAddress(lFirstAddress.getString(WorkflowConstants.ROAD_STREET_POST));
										if (lFirstAddress.has(WorkflowConstants.PINCODE_1))
											seller.setZip(lFirstAddress.getString(WorkflowConstants.PINCODE_1));
										if (lFirstAddress.has(WorkflowConstants.TOWN_CITY_DISTRICT))
											seller.setCity(lFirstAddress.getString(WorkflowConstants.TOWN_CITY_DISTRICT));
										seller.setCountry(" ");
									}
								}
								if (companyDetails.has(LiteralConstants.COMPANY_BANK_DETAILS)) {
									JSONArray lBankDetails = companyDetails.getJSONArray(LiteralConstants.COMPANY_BANK_DETAILS);

									for (int m = 0; m < lBankDetails.length(); m++) {
										JSONObject lBankDetail = lBankDetails.getJSONObject(m);

										if (lBankDetail.has("primaryAccount")) {
											if (lBankDetail.getString("primaryAccount").equalsIgnoreCase(LiteralConstants.BOOLEAN_TRUE)) {
												if (lBankDetail.has(WorkflowConstants.ACCOUNT_NO) && lBankDetail.has(WorkflowConstants.IFSC_CODE)) {
													seller.setBankAccountNo(lBankDetail.getString(WorkflowConstants.ACCOUNT_NO));
													seller.setIFSCCode(lBankDetail.getString(WorkflowConstants.IFSC_CODE));
												}
												break;
											} else {
												if (lBankDetail.has(WorkflowConstants.ACCOUNT_NO) && lBankDetail.has(WorkflowConstants.IFSC_CODE)) {
													seller.setBankAccountNo(lBankDetail.getString(WorkflowConstants.ACCOUNT_NO));
													seller.setIFSCCode(lBankDetail.getString(WorkflowConstants.IFSC_CODE));
												}
											}
										}
									}
								} else {
									logger.debug("Company address not found in company details ::  ");
								}
							}
						}
						if (lJsonEntity.has(WorkflowConstants.USER_DETAIL_LIST)) {
							for (int k = 0; k < lJsonEntity.getJSONArray(WorkflowConstants.USER_DETAIL_LIST).length(); k++) {
								JSONObject lUserDetails = lJsonEntity.getJSONArray(WorkflowConstants.USER_DETAIL_LIST).getJSONObject(k);

								if (lUserDetails.has("extraAttribute")) {
									JSONObject lExtraAttribute = lUserDetails.getJSONObject("extraAttribute");
									if (lExtraAttribute.has("u_migrated")) {
										if (lExtraAttribute.getString("u_migrated").equalsIgnoreCase("Y")) {
											if (lUserDetails.has(WorkflowConstants.MOBILE_NUMBER)) {
												seller.setMobile(lUserDetails.getString(WorkflowConstants.MOBILE_NUMBER));
											}
											if (lUserDetails.has(WorkflowConstants.EMAIL_ADDRESS)) {
												seller.setEmail(lUserDetails.getString(WorkflowConstants.EMAIL_ADDRESS));
											}
											break;
										}
										else {
											if (lExtraAttribute.has(WorkflowConstants.ADMIN_USER)) {
												if (lExtraAttribute.getString(WorkflowConstants.ADMIN_USER).equalsIgnoreCase("1")
														|| lExtraAttribute.getString(WorkflowConstants.ADMIN_USER)
																.equalsIgnoreCase("Y")) {
													if (lUserDetails.has(WorkflowConstants.MOBILE_NUMBER)) {
														seller.setMobile(lUserDetails.getString(WorkflowConstants.MOBILE_NUMBER));
													}
													if (lUserDetails.has(WorkflowConstants.EMAIL_ADDRESS)) {
														seller.setEmail(lUserDetails.getString(WorkflowConstants.EMAIL_ADDRESS));
													}
												}
												break;
											} else {
												if (lUserDetails.has(WorkflowConstants.MOBILE_NUMBER)) {
													seller.setMobile(lUserDetails.getString(WorkflowConstants.MOBILE_NUMBER));
												}
												if (lUserDetails.has(WorkflowConstants.EMAIL_ADDRESS)) {
													seller.setEmail(lUserDetails.getString(WorkflowConstants.EMAIL_ADDRESS));
												}
											}
										}

									}
								}
							}
						}
					}
					else {
						logger.debug("entityEnv is not present in entityList json index object");
					}
				} else {
					logger.debug("Parent ID is not present in entityList json");
				}
			}
		} else {
			logger.debug("Entity List is not present in the output ::   ");
		}
	}

	private void getUserDetails(String pUserId, String pUserTicket, Object lEntity)
			throws JSONException, SystemException {

		if (lEntity instanceof Seller) {
			JSONObject json = new JSONObject();
			json.put(LiteralConstants.USER_TICKET, pUserTicket);
			json.put(LiteralConstants.ENTITY, ((Seller) lEntity).getCompany_id());

			ClientResponse response = WebServiceUtil.getClientResponse(
					"http://100.114.2.71:8080/ARXAL/rest/ArmorSOAServices/GetUserDetailsByEntity", json.toString(),
					MediaType.APPLICATION_JSON);
			if (response.getStatus() == Status.OK.getStatusCode()) {
				JSONObject responseJson = new JSONObject(response.getEntity(String.class));
				JSONObject statusResponse = (JSONObject) responseJson.get(LiteralConstants.SERVICE_STATUS_RESPONSE);
				int responseCode = (Integer) statusResponse.get(WorkflowConstants.RESPONSE_CODE);
				String responseMsg = (String) statusResponse.get(LiteralConstants.RESPONSE_MSG);
				if (responseCode == 0) {
					this.putSellerDetails(lEntity, responseJson);
				} else if (responseCode > 0) {
					SystemException systemExceptionStatus = new SystemException("249", responseMsg);// Some errors
					logger.fatal("Error while getting buyer information from ARX" + responseCode + "-" + responseMsg);
					throw systemExceptionStatus;
				}
			}
		}
	}
}
