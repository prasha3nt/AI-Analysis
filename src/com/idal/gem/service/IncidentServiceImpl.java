package com.idal.gem.service;

import java.math.BigDecimal;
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
	private static final String AND_CONNECTOR = StringUtils.addLeftAndRightPadding("and", 1, 1, " ");

	/**
	 * contract number literal
	 */
	private static final String CONTRACT_NUMBER = LiteralConstants.CONTRACT_NUMBER;

	@Override
	public JSONObject getSellerBuyerDetailsAsAdmin(final String pRequest) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerBuyerDetailsAsAdmin pRequest: %s", pRequest);
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequest);
			final int lStart = lRequest.optInt(LiteralConstants.START);
			final int lPageSize = lRequest.optInt(LiteralConstants.PAGE_SIZE);
			if (lStart == 0 || lPageSize == 0) {
				throw new SystemException("Invalid/Missing query parameters");
			}
			final List<String> lQueryParam = new ArrayList<>();
			final StringBuilder lCountQuery = new StringBuilder();
			lCountQuery.append(QueryHelper.getQueryByName("seller_buyer_order_organization_data_incident_count"));
			final StringBuilder lFilterQuery = new StringBuilder("");
			final String lFilterString = lRequest.optString(LiteralConstants.FILTER);
			final String lStartDate = lRequest.optString("startDate");
			final String lEndDate = lRequest.optString("endDate");
			if (StringUtils.isNotBlank(lFilterString)) {
				final JSONArray lFilterArray = new JSONArray(lFilterString);
				if (lFilterArray.length() != 0) {
					lFilterQuery.append(StringUtils.addLeftAndRightPadding("where", 1, 1, " "));
					lFilterQuery.append(this.getFilterMap(lFilterArray, lQueryParam));
				} else if (lFilterArray.length() == 0 && StringUtils.isNotBlank(lStartDate)
						&& StringUtils.isNotBlank(lEndDate)) {
					lQueryParam.add(lStartDate);
					lQueryParam.add(lEndDate);
					lFilterQuery.append(" where (B.createOn) >= ? AND (B.createOn) <= ? ");
				}
			}
			lCountQuery.append(lFilterQuery.toString());
			final LMDataAccessObject lAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lAccessObject.fetchValues(lCountQuery.toString(), lQueryParam);
			final int lCount = Integer.parseInt(lDataList.get(0).get(LiteralConstants.NO_OF_RECORD).toString());
			lResponse.put(LiteralConstants.NO_OF_RECORD, lCount);
			if (lCount == 0) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.DATA_NOT_FOUND_MSG);
			} else {
				final JSONObject lSortObj = lRequest.optJSONObject(LiteralConstants.SORTBY);
				final String lSelectQuery = this.getPaginationQuery("seller_buyer_order_organization_data_incident",
						lPageSize, lStart, lFilterQuery.toString(), lSortObj);
				lDataList = lAccessObject.fetchValues(lSelectQuery, lQueryParam);
				if (StringUtils.isNotEmpty(lDataList)) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(LiteralConstants.DATA, this.constructIncidentResponse(lDataList));
				}
			}

		} catch (SystemException | JSONException e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving getSellerBuyerDetailsAsAdmin lResponse : %s", lResponse);

		return lResponse;
	}

	private String getPaginationQuery(final String pQueryName, final int pPageSize, final int pStart,
			final String pFilterQuery, final JSONObject pSortObj) throws SystemException {
		final StringBuilder lPaginationQuery = new StringBuilder(QueryHelper.getQueryByName(pQueryName));
		lPaginationQuery.append(pFilterQuery).append(" order by ");

		if (pSortObj != null) {
			final String lColumn = pSortObj.optString("column");
			final String lValue = pSortObj.optString("value");
			if (StringUtils.isNotBlank(lColumn) && StringUtils.isNotBlank(lValue)) {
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

	private String getFilterMap(final JSONArray pFilterArray, final List<String> pQueryParam)
			throws SystemException, JSONException {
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
		for (final HashMap<String, Object> lResultRow : lDataList) {
			lResponseJson = JSONUtility.getEmptyJSONObject();
			lResponseJson.put(CONTRACT_NUMBER, StringUtils.getCheckedValue(lResultRow, CONTRACT_NUMBER));
			lResponseJson.put("buyer_arx_user_id", StringUtils.getCheckedValue(lResultRow, "buyer_arx_user_id"));
			lResponseJson.put("buyer_post_id", StringUtils.getCheckedValue(lResultRow, "buyer_post_id"));
			lResponseJson.put(LiteralConstants.BUYER_PARENT_ID,
					StringUtils.getCheckedValue(lResultRow, LiteralConstants.BUYER_PARENT_ID));
			lResponseJson.put("buyer_organizationName",
					StringUtils.getCheckedValue(lResultRow, "buyer_organizationName"));
			lResponseJson.put("arx_seller_id", StringUtils.getCheckedValue(lResultRow, "arx_seller_id"));
			lResponseJson.put("seller_organization_id",
					StringUtils.getCheckedValue(lResultRow, "seller_organization_id"));
			lResponseJson.put("status", StringUtils.getCheckedValue(lResultRow, "status"));
			lResponseJson.put("totalValue", StringUtils.getCheckedValue(lResultRow, "totalValue"));
			lResponseJson.put("offering_type", StringUtils.getCheckedValue(lResultRow, "offering_type"));
			lResponseJson.put("seller_organizationName",
					StringUtils.getCheckedValue(lResultRow, "seller_organizationName"));
			lResponseJson.put("creation_date", StringUtils.getCheckedValue(lResultRow, "createOn"));
			lJsonArray.put(lResponseJson);
		}
		return lJsonArray;
	}

	@Override
	public JSONObject getSellerBuyerOrderDetailsByOrgId(final String pRequest) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerBuyerOrderDetailsByOrgId pRequest: %s", pRequest);
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequest);
			final String lOrganizationId = lRequest.optString("organization_id", null);
			final int lStart = lRequest.optInt(LiteralConstants.START);
			final int lPageSize = lRequest.optInt(LiteralConstants.PAGE_SIZE);
			if (lStart == 0 || lPageSize == 0 || StringUtils.isEmpty(lOrganizationId)) {
				throw new SystemException("Invalid/Missing organization id, page parameters");
			}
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
			final int lCount = Integer.parseInt(lDataList.get(0).get(LiteralConstants.NO_OF_RECORD).toString());
			lResponse.put(LiteralConstants.NO_OF_RECORD, lCount);
			if (lCount == 0) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.DATA_NOT_FOUND_MSG);
			} else {
				final JSONObject lSortObj = lRequest.optJSONObject(LiteralConstants.SORTBY);
				final String lSelectQuery = this.getPaginationQuery(
						"seller_buyer_order_organization_data_incident_by_organization_id", lPageSize, lStart,
						lFilterQuery.toString(), lSortObj);
				lDataList = lDataAccessObject.fetchValues(lSelectQuery, lQueryParam);
				if (StringUtils.isNotEmpty(lDataList)) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(LiteralConstants.DATA, this.constructIncidentResponse(lDataList));
				}
			}

		} catch (SystemException | JSONException e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving getSellerBuyerOrderDetailsByOrgId lResponse : %s", lResponse);

		return lResponse;
	}

	@Override
	public JSONObject getSellerBuyerOrderDetailsByBuyerId(final String pRequest) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerBuyerOrderDetails pRequest: %s", pRequest);
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequest);
			final String lBuyerParentId = lRequest.optString(LiteralConstants.BUYER_PARENT_ID, null);
			final int lStart = lRequest.optInt(LiteralConstants.START);
			final int lPageSize = lRequest.optInt(LiteralConstants.PAGE_SIZE);
			if (StringUtils.isEmpty(lBuyerParentId) || lStart == 0 || lPageSize == 0) {
				throw new SystemException("Invalid/Missing buyer parent id, page parameters");
			}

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
			final int lCount = Integer.parseInt(lDataList.get(0).get(LiteralConstants.NO_OF_RECORD).toString());
			lResponse.put(LiteralConstants.NO_OF_RECORD, lCount);
			if (lCount == 0) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.DATA_NOT_FOUND_MSG);
			} else {
				final JSONObject lSortObj = lRequest.optJSONObject(LiteralConstants.SORTBY);
				final String lSelectQuery = this.getPaginationQuery(
						"seller_buyer_order_organization_data_incident_by_buyer_parent_id", lPageSize, lStart,
						lFilterQuery.toString(), lSortObj);
				lDataList = lDataAccessObject.fetchValues(lSelectQuery, lQueryParam);
				if (StringUtils.isNotEmpty(lDataList)) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(LiteralConstants.DATA, this.constructIncidentResponse(lDataList));
				}
			}

		} catch (SystemException | JSONException e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving getSellerBuyerOrderDetailsByOrgId lResponse : %s", lResponse);
		return lResponse;
	}

	@Override
	public JSONObject getContractByConsigneeId(final String pRequest) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getContractByConsigneeId pRequest: %s", pRequest);
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequest);
			final String lConsigneeArxId = lRequest.optString(LiteralConstants.CONSIGNEE_ARX_ID);
			if (StringUtils.isNotBlank(lConsigneeArxId)) {
				final String lQuery = QueryHelper.getQueryByName("select_consignee_details_by_arx_id");
				final LMDataAccessObject lDataAccessObject = new LMDataAccessObject();
				final List<HashMap<String, Object>> lDataList = lDataAccessObject.fetchValues(lQuery,
						Collections.singletonList(lConsigneeArxId));
				final JSONArray lJsonArray = new JSONArray();
				if (StringUtils.isNotEmpty(lDataList)) {
					JSONObject lRowJson;
					String lContractNumber;
					for (final HashMap<String, Object> lRow : lDataList) {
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
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.INVALID_REQUEST);
			}
		} catch (JSONException | SystemException e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
		}
		return lResponse;
	}

	@Override
	public JSONObject getPrcCracDetailsByInvoiceNumber(String pRequest) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getPrcCracDetailsByInvoiceNumber pRequest: %s", pRequest);
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequest);
			final String lInvoiceNumber = lRequest.optString("invoice_number");
			final String lContractNumber = lRequest.optString(LiteralConstants.CONTRACT_NUMBER);
			final List<String> lQueryParam = new ArrayList<>();
			if (StringUtils.isEmpty(lContractNumber) || StringUtils.isEmpty(lInvoiceNumber)) {
				throw new SystemException("Invalid/Missing contract number, invoice number");
			}
			final String lQuery = QueryHelper.getQueryByName("select_prc_crac_details_by_invoice_number");
			lQueryParam.add(lInvoiceNumber);
			lQueryParam.add(lContractNumber);
			final LMDataAccessObject lDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lDataAccessObject.fetchValues(lQuery, lQueryParam);
			if (StringUtils.isNotEmpty(lDataList)) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				boolean isPrcGenerated = StringUtils.isNotBlank((String) lDataList.get(0).get("prc_id"));
				boolean isCracGenerated = StringUtils.isNotBlank((String) lDataList.get(0).get("crac_id"));
				boolean isTotalQtyRejected = false;
				lResponse.put("isCracGenerated", isCracGenerated);
				lResponse.put("isPrcGenerated", isPrcGenerated);
				if (isCracGenerated) {
					BigDecimal lReceivedQty = new BigDecimal((String) lDataList.get(0).get("receivedQty"));
					BigDecimal lRejectedQty = new BigDecimal((String) lDataList.get(0).get("rejectedQty"));
					isTotalQtyRejected = lReceivedQty.compareTo(lRejectedQty) == 0;
				}
				lResponse.put("isTotalQtyRejected", isTotalQtyRejected);
			} else {
				throw new SystemException(ErrorMessageConstants.DATA_NOT_FOUND_MSG);
			}
		} catch (SystemException | JSONException e) {
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving getPrcCracDetailsByInvoiceNumber lResponse : %s", lResponse);
		return lResponse;
	}

}
