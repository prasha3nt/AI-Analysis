package com.idal.gem.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.ErrorMessageConstants;
import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IIncidentService;
import com.idal.gem.tools.JSONUtility;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 *  
 * @author Rishabh
 *
 */
public class IncidentServiceImpl implements IIncidentService {
	
	/**
	 * logger for class IncidentServiceImpl
	 */
	private static final Logger LOGGER = LogManager.getLogger(IncidentServiceImpl.class.getName());
	
	/**
	 * query filter connector and
	 */
	private static final String AND_CONNECTOR = StringUtils.addLeftAndRightPadding("and",1,1, " ");
	
	/**
	 * contract number literal
	 */
	private static final String CONTRACT_NUMBER = LiteralConstants.CONTRACT_NUMBER;

	
	@Override
	public JSONObject getSellerBuyerDetailsAsAdmin(final String pRequest) {
		
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerBuyerDetailsAsAdmin pRequest: %s", pRequest);
		
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequest);
			final int lStart = lRequest.optInt(LiteralConstants.START);
			final int lPageSize = lRequest.optInt(LiteralConstants.PAGE_SIZE);
			if (lStart == 0 || lPageSize == 0) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid/Missing query parameters");
			} else {
				final List<String> lQueryParam = new ArrayList<>();
				final StringBuilder lCountQuery = new StringBuilder();
				lCountQuery.append(QueryHelper.getQueryByName("seller_buyer_order_organization_data_incident_count"));
				final StringBuilder lFilterQuery = new StringBuilder("");
				final String lFilterString = lRequest.optString(LiteralConstants.FILTER);
				if (StringUtils.isNotBlank(lFilterString)) {
					final JSONArray lFilterArray = new JSONArray(lFilterString);
					if(lFilterArray.length() != 0 ) {
						lFilterQuery.append(StringUtils.addLeftAndRightPadding("where", 1, 1, " "));
						lFilterQuery.append(this.getFilterMap(lFilterArray, lQueryParam));
					}
				}
				lCountQuery.append(lFilterQuery.toString());
				final LMDataAccessObject lAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lDataList = lAccessObject.fetchValues(lCountQuery.toString(),
						lQueryParam);
				final int lCount = Integer.parseInt(lDataList.get(0).get(LiteralConstants.RECORD_COUNT).toString());
				lResponse.put(LiteralConstants.RECORD_COUNT, lCount);
				if (lCount == 0) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.DATA_NOT_FOUND_MSG);
				} else {
					final JSONObject lSortObj = lRequest.optJSONObject(LiteralConstants.SORTBY);
					final String lSelectQuery = this.getPaginationQuery("seller_buyer_order_organization_data_incident", lPageSize, lStart, lFilterQuery.toString(), lSortObj);
					lDataList = lAccessObject.fetchValues(lSelectQuery, lQueryParam);
					if (StringUtils.isNotEmpty(lDataList)) {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(LiteralConstants.DATA, this.constructIncidentResponse(lDataList));
					}
				}
			}

		} catch (SystemException | JSONException e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getSellerBuyerDetailsAsAdmin :: ", e1);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving getSellerBuyerDetailsAsAdmin lResponse : %s", lResponse);
		
		return lResponse;
	}

	private String getPaginationQuery(final String pQueryName, final int pPageSize, final int pStart, final String pFilterQuery, final JSONObject pSortObj) throws SystemException {
		final StringBuilder lPaginationQuery = new StringBuilder(QueryHelper.getQueryByName(pQueryName));
		lPaginationQuery.append(pFilterQuery).append(" order by ");
		
		if(pSortObj != null) {
			final String lColumn = pSortObj.optString("column");
			final String lValue = pSortObj.optString("value");
			if(StringUtils.isNotBlank(lColumn) && StringUtils.isNotBlank(lValue)) {
				if (CONTRACT_NUMBER.equalsIgnoreCase(lColumn)) {
					lPaginationQuery.append("B.");
				}
				lPaginationQuery.append(lColumn);
				lPaginationQuery.append(StringUtils.addLeftAndRightPadding(lValue, 1, 1, " "));
			} else {
				throw new SystemException("Invalid Sort object");
			}
		} else {
			lPaginationQuery.append("B.createOn desc ");
		}
		
		lPaginationQuery.append("limit ").append(pStart - 1).append(',').append(pPageSize);
		return lPaginationQuery.toString();
	}

	private String getFilterMap(final JSONArray pFilterArray,final List<String> pQueryParam) throws SystemException, JSONException {
		final StringBuilder lFilterQuery = new StringBuilder();
		JSONObject lFilterObject;
		String lFilterColumn;
		String lFilterValue;
		String lFilterOperator;
		String lOperator;
		final int lSize = pFilterArray.length();
		for (int i = 0; i < lSize; i++) {
			lFilterObject = pFilterArray.getJSONObject(i);
			lFilterColumn = lFilterObject.optString("coloumn");
			lFilterValue = lFilterObject.optString("value");
			lFilterOperator = lFilterObject.optString("operator");
			if (StringUtils.isNotBlank(lFilterColumn) && StringUtils.isNotBlank(lFilterValue)
					&& StringUtils.isNotBlank(lFilterOperator)) {
				if (CONTRACT_NUMBER.equalsIgnoreCase(lFilterColumn)) {
					lFilterQuery.append("B.");
				}
				lFilterQuery.append(lFilterColumn);
				lOperator = StringUtils.addLeftAndRightPadding(StringUtils.getOperator(lFilterOperator), 1, 1, " ");
				lFilterQuery.append(lOperator);
				lFilterQuery.append('?');
				if (" like ".equalsIgnoreCase(lOperator)) {
					pQueryParam.add("%" + lFilterValue + "%");
				} else {
					pQueryParam.add(lFilterValue);
				}

			} else {
				throw new SystemException("Invalid filter object");
			}
			if (lSize != LiteralConstants.ONE) {
				lFilterQuery.append(AND_CONNECTOR);
			}
		}
		return lFilterQuery.toString();
	}

	private JSONArray constructIncidentResponse(final List<HashMap<String, Object>> lDataList) throws JSONException {
		final JSONArray lJsonArray = new JSONArray();
		JSONObject lResponseJson; 
		String lContractNumber;
		String lBuyerArxUserId;
		String lBuyerPostId;
		String lBuyerParentId;
		String lBuyerOrgName;
		String lArxSellerId;
		String lSellerOrgId;
		String lStatus;
		String lTotalValue;
		String lOfferingType;
		String lSellerOrgName;
		String lCreationDate;
		for (final HashMap<String, Object> lResultRow : lDataList) {
			lResponseJson = JSONUtility.getEmptyJSONObject();
			lContractNumber = (String) lResultRow.get(CONTRACT_NUMBER);
			lResponseJson.put(CONTRACT_NUMBER, lContractNumber);
			lBuyerArxUserId = (String) lResultRow.get("buyer_arx_user_id");
			lResponseJson.put("buyer_arx_user_id", lBuyerArxUserId);
			lBuyerPostId = (String) lResultRow.get("buyer_post_id");
			lResponseJson.put("buyer_post_id", lBuyerPostId);
			lBuyerParentId = (String) lResultRow.get(LiteralConstants.BUYER_PARENT_ID);
			lResponseJson.put(LiteralConstants.BUYER_PARENT_ID, lBuyerParentId);
			lBuyerOrgName = (String) lResultRow.get("buyer_organizationName");
			lResponseJson.put("buyer_organizationName", lBuyerOrgName);
			lArxSellerId = (String) lResultRow.get("arx_seller_id");
			lResponseJson.put("arx_seller_id", lArxSellerId);
			lSellerOrgId = (String) lResultRow.get("seller_organization_id");
			lResponseJson.put("seller_organization_id", lSellerOrgId);
			lStatus = (String) lResultRow.get("status");
			lResponseJson.put("status", lStatus);
			lTotalValue = (String) lResultRow.get("totalValue");
			lResponseJson.put("totalValue", lTotalValue);
			lOfferingType = (String) lResultRow.get("offering_type");
			lResponseJson.put("offering_type", lOfferingType);
			lSellerOrgName = (String) lResultRow.get("seller_organizationName");
			lResponseJson.put("seller_organizationName", lSellerOrgName);
			lCreationDate = lResultRow.get("createOn").toString();
			lResponseJson.put("creation_date", lCreationDate);
			lJsonArray.put(lResponseJson);
		}
		return lJsonArray;
	}

	@Override
	public JSONObject getSellerBuyerOrderDetailsByOrgId(final String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerBuyerOrderDetailsByOrgId pRequest: %s", pRequest);
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequest);
			final String lOrganizationId = lRequest.optString("organization_id", null);
			final int lStart = lRequest.optInt(LiteralConstants.START);
			final int lPageSize = lRequest.optInt(LiteralConstants.PAGE_SIZE);
			if (lStart == 0 || lPageSize == 0 || StringUtils.isEmpty(lOrganizationId)) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid/Missing organization id, page parameters");
			} else {
				final List<String> lQueryParam = new ArrayList<>();
				final StringBuilder lCountQuery = new StringBuilder();
				lCountQuery.append(QueryHelper
						.getQueryByName("seller_buyer_order_organization_data_incident_by_organization_id_count"));
				lQueryParam.add(lOrganizationId);
				final String lFilterString = lRequest.optString(LiteralConstants.FILTER);
				final StringBuilder lFilterQuery = new StringBuilder("");
				if (StringUtils.isNotBlank(lFilterString)) {
					final JSONArray lFilterArray = new JSONArray(lFilterString);
					if (lFilterArray.length() != 0) {
						lFilterQuery.append(AND_CONNECTOR);
						lFilterQuery.append(this.getFilterMap(lFilterArray, lQueryParam));
					}
				}
				lCountQuery.append(lFilterQuery.toString());
				final LMDataAccessObject lDataAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lDataList = lDataAccessObject.fetchValues(lCountQuery.toString(),
						lQueryParam);
				final int lCount = Integer.parseInt(lDataList.get(0).get(LiteralConstants.RECORD_COUNT).toString());
				lResponse.put(LiteralConstants.RECORD_COUNT, lCount);
				if (lCount == 0) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.DATA_NOT_FOUND_MSG);
				} else {
					final JSONObject lSortObj = lRequest.optJSONObject(LiteralConstants.SORTBY);
					final String lSelectQuery = this.getPaginationQuery("seller_buyer_order_organization_data_incident_by_organization_id", lPageSize, lStart, lFilterQuery.toString(), lSortObj);
					lDataList = lDataAccessObject.fetchValues(lSelectQuery, lQueryParam);
					if (StringUtils.isNotEmpty(lDataList)) {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(LiteralConstants.DATA, this.constructIncidentResponse(lDataList));
					}
				}
			
			}

		} catch (SystemException | JSONException e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getSellerBuyerOrderDetailsByOrgId :: ", e1);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving getSellerBuyerOrderDetailsByOrgId lResponse : %s", lResponse);
		
		return lResponse;
	}

	@Override
	public JSONObject getSellerBuyerOrderDetailsByBuyerId(final String pRequest) {
		
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerBuyerOrderDetails pRequest: %s", pRequest);
		
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequest);
			final String lBuyerParentId = lRequest.optString(LiteralConstants.BUYER_PARENT_ID, null);
			final int lStart = lRequest.optInt(LiteralConstants.START);
			final int lPageSize = lRequest.optInt(LiteralConstants.PAGE_SIZE);
			if (StringUtils.isEmpty(lBuyerParentId) || lStart == 0 || lPageSize == 0) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
						"Invalid/Missing buyer parent id, page parameters");
			} else {
				final List<String> lQueryParam = new ArrayList<>();
				final StringBuilder lCountQuery = new StringBuilder();
				lCountQuery.append(QueryHelper
						.getQueryByName("seller_buyer_order_organization_data_incident_by_buyer_parent_id_count"));
				lQueryParam.add(lBuyerParentId);
				lQueryParam.add("0");
				lQueryParam.add("OrderCancelled");
				final String lFilterString = lRequest.optString(LiteralConstants.FILTER);
				final StringBuilder lFilterQuery = new StringBuilder("");
				if (StringUtils.isNotBlank(lFilterString)) {
					final JSONArray lFilterArray = new JSONArray(lFilterString);
					if (lFilterArray.length() != 0) {
						lFilterQuery.append(AND_CONNECTOR);
						lFilterQuery.append(this.getFilterMap(lFilterArray, lQueryParam));
					}
				}
				lCountQuery.append(lFilterQuery.toString());
				final LMDataAccessObject lDataAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lDataList = lDataAccessObject.fetchValues(lCountQuery.toString(),
						lQueryParam);
				final int lCount = Integer.parseInt(lDataList.get(0).get(LiteralConstants.RECORD_COUNT).toString());
				lResponse.put(LiteralConstants.RECORD_COUNT, lCount);
				if (lCount == 0) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.DATA_NOT_FOUND_MSG);
				} else {
					final JSONObject lSortObj = lRequest.optJSONObject(LiteralConstants.SORTBY);
					final String lSelectQuery = this.getPaginationQuery("seller_buyer_order_organization_data_incident_by_buyer_parent_id", lPageSize, lStart, lFilterQuery.toString(), lSortObj);
					lDataList = lDataAccessObject.fetchValues(lSelectQuery, lQueryParam);
					if (StringUtils.isNotEmpty(lDataList)) {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						lResponse.put(LiteralConstants.DATA, this.constructIncidentResponse(lDataList));
					}
				}
			
			}

		} catch (SystemException | JSONException e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getSellerBuyerOrderDetailsByOrgId :: ", e1);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving getSellerBuyerOrderDetailsByOrgId lResponse : %s", lResponse);
		return lResponse;
	}

	@Override
	public JSONObject getContractByConsigneeId(final String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getContractByConsigneeId pRequest: %s", pRequest);
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequest);
			final String lConsigneeArxId = lRequest.optString(LiteralConstants.CONSIGNEE_ARX_ID);
			if(StringUtils.isNotBlank(lConsigneeArxId)) {
				final String lQuery = QueryHelper.getQueryByName("select_consignee_details_by_arx_id");
				final LMDataAccessObject lDataAccessObject = new LMDataAccessObject();
				final List<HashMap<String, Object>> lDataList = lDataAccessObject.fetchValues(lQuery, Collections.singletonList(lConsigneeArxId));
				final JSONArray lJsonArray = new JSONArray();
				if(StringUtils.isNotEmpty(lDataList)){
					JSONObject lRowJson;
					String lContractNumber; 
					for(final HashMap<String, Object> lRow: lDataList) {
						lRowJson = JSONUtility.getEmptyJSONObject();
						lContractNumber = (String) lRow.get(LiteralConstants.CONTRACT_NUMBER);
						lRowJson.put(LiteralConstants.CONSIGNEE_ARX_ID, lConsigneeArxId);
						lRowJson.put(LiteralConstants.CONTRACT_NUMBER, lContractNumber);
						lJsonArray.put(lRowJson);
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.DATA_NOT_FOUND_MSG);
				}
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(LiteralConstants.DATA, lJsonArray);
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,ErrorMessageConstants.INVALID_REQUEST);
			}
		} catch (JSONException | SystemException e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getContractByConsigneeId :: ", e1);
			}
		}
		return lResponse;
	}

}
