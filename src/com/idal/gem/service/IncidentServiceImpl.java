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
	public JSONObject getSellerBuyerDetailsAsAdmin(final String pRequest) {

		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerBuyerDetailsAsAdmin pRequest: %s", pRequest);

		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequest);
			final int lStart = lRequest.optInt(LiteralConstants.START);
			final int lPageSize = lRequest.optInt(LiteralConstants.PAGE_SIZE);
			if (lStart == 0 || lPageSize == 0) {
				throw new SystemException("Invalid/Missing query parameters");
			}
			final String lFilterString = lRequest.optString(LiteralConstants.FILTER);
			final String lStartDate = lRequest.optString(LiteralConstants.STARTDATE);
			final String lEndDate = lRequest.optString(LiteralConstants.ENDDATE);
			final List<String> lQueryParam = new ArrayList<>();
			final String lQuery = this.getQueryWithFilter(lFilterString, lStartDate, lEndDate, lQueryParam,
					"seller_buyer_order_organization_data_incident");
			final JSONObject lSortObj = lRequest.optJSONObject(LiteralConstants.SORTBY);
			final String lSelectQuery = this.getPaginationQuery(lQuery, lPageSize, lStart, lSortObj);
			final LMDataAccessObject lAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lAccessObject.fetchValues(lSelectQuery, lQueryParam);
			if (StringUtils.isNotEmpty(lDataList)) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(LiteralConstants.DATA, this.constructIncidentResponse(lDataList));
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.DATA_NOT_FOUND_MSG);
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

	private String getPaginationQuery(final String pQuery, final int pPageSize, final int pStart,
			final JSONObject pSortObj) throws SystemException {
		final StringBuilder lPaginationQuery = new StringBuilder(pQuery);
		lPaginationQuery.append(" order by ");

		if (pSortObj != null) {
			final String lColumn = pSortObj.optString("column");
			final String lValue = pSortObj.optString("value");
			if (StringUtils.isNotBlank(lColumn) && StringUtils.isNotBlank(lValue)) {
				if (CONTRACT_NUMBER.equalsIgnoreCase(lColumn)) {
					lPaginationQuery.append("B.");
				}
				if("creation_date".equalsIgnoreCase(lColumn)) {
					lPaginationQuery.append("createOn");
				} else {
					lPaginationQuery.append(lColumn);
				}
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
	public JSONObject getSellerBuyerOrderDetailsByOrgId(final String pRequest) {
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
			final String lStartDate = lRequest.optString(LiteralConstants.STARTDATE);
			final String lEndDate = lRequest.optString(LiteralConstants.ENDDATE);
			final String lFilterString = lRequest.optString(LiteralConstants.FILTER);

			final List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(lOrganizationId);
			final String lQuery = this.getQueryWithFilter(lFilterString, lStartDate, lEndDate, lQueryParam,
					"seller_buyer_order_organization_data_incident_by_organization_id");

			final JSONObject lSortObj = lRequest.optJSONObject(LiteralConstants.SORTBY);
			final String lSelectQuery = this.getPaginationQuery(lQuery, lPageSize, lStart, lSortObj);
			final LMDataAccessObject lDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lDataAccessObject.fetchValues(lSelectQuery, lQueryParam);
			if (StringUtils.isNotEmpty(lDataList)) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(LiteralConstants.DATA, this.constructIncidentResponse(lDataList));
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.DATA_NOT_FOUND_MSG);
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
				throw new SystemException("Invalid/Missing buyer parent id, page parameters");
			}

			final String lStartDate = lRequest.optString(LiteralConstants.STARTDATE);
			final String lEndDate = lRequest.optString(LiteralConstants.ENDDATE);
			final String lFilterString = lRequest.optString(LiteralConstants.FILTER);

			final List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(lBuyerParentId);
			lQueryParam.add("0");
			lQueryParam.add("OrderCancelled");
			final String lQuery = this.getQueryWithFilter(lFilterString, lStartDate, lEndDate, lQueryParam,
					"seller_buyer_order_organization_data_incident_by_buyer_parent_id");
			final JSONObject lSortObj = lRequest.optJSONObject(LiteralConstants.SORTBY);
			final String lSelectQuery = this.getPaginationQuery(lQuery, lPageSize, lStart, lSortObj);
			final LMDataAccessObject lDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lDataAccessObject.fetchValues(lSelectQuery, lQueryParam);
			if (StringUtils.isNotEmpty(lDataList)) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(LiteralConstants.DATA, this.constructIncidentResponse(lDataList));
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.DATA_NOT_FOUND_MSG);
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
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getContractByConsigneeId :: ", e1);
			}
		}
		return lResponse;
	}

//IM API Separation getSellerBuyerCountAsAdmin
	@Override
	public JSONObject getSellerBuyerCountAsAdmin(final String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerBuyerCountAsAdmin pRequest: %s", pRequest);
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequest);
			final String lFilterString = lRequest.optString(LiteralConstants.FILTER);
			final String lStartDate = lRequest.optString(LiteralConstants.STARTDATE);
			final String lEndDate = lRequest.optString(LiteralConstants.ENDDATE);
			final List<String> lQueryParam = new ArrayList<>();
			final String lQuery = this.getQueryWithFilter(lFilterString, lStartDate, lEndDate, lQueryParam,
					"seller_buyer_order_organization_data_incident_count");
			final LMDataAccessObject lAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lAccessObject.fetchValues(lQuery, lQueryParam);
			final int lCount = Integer.parseInt(lDataList.get(0).get(LiteralConstants.NO_OF_RECORD).toString());
			lResponse.put(LiteralConstants.NO_OF_RECORD, lCount);
			if (lCount == 0) {
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.DATA_NOT_FOUND_MSG);
			}
			lResponse.put(LiteralConstants.NO_OF_RECORD, lCount);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
		} catch (SystemException | JSONException e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getSellerBuyerCountAsAdmin :: ", e1);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving getSellerBuyerCountAsAdmin lResponse : %s", lResponse);

		return lResponse;
	}

//IM API Separation getSellerBuyerOrderCountByOrgId
	@Override
	public JSONObject getSellerBuyerOrderCountByOrgId(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerBuyerOrderCountByOrgId pRequest: %s", pRequest);
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequest);
			final String lFilterString = lRequest.optString(LiteralConstants.FILTER);
			final String lStartDate = lRequest.optString(LiteralConstants.STARTDATE);
			final String lEndDate = lRequest.optString(LiteralConstants.ENDDATE);
			final List<String> lQueryParam = new ArrayList<>();
			final String lOrganizationId = lRequest.optString("organization_id", null);
			if (StringUtils.isEmpty(lOrganizationId)) {
				throw new SystemException("Invalid/Missing organization id");
			}
			lQueryParam.add(lOrganizationId);
			final String lQuery = this.getQueryWithFilter(lFilterString, lStartDate, lEndDate, lQueryParam,
					"seller_buyer_order_organization_data_incident_by_organization_id_count");
			final LMDataAccessObject lDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lDataAccessObject.fetchValues(lQuery, lQueryParam);
			final int lCount = Integer.parseInt(lDataList.get(0).get(LiteralConstants.NO_OF_RECORD).toString());
			if (lCount == 0) {
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.DATA_NOT_FOUND_MSG);
			}
			lResponse.put(LiteralConstants.NO_OF_RECORD, lCount);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
		} catch (SystemException | JSONException e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getSellerBuyerOrderCountByOrgId :: ", e1);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving getSellerBuyerOrderCountByOrgId lResponse : %s", lResponse);

		return lResponse;
	}

// IM API Separation getSellerBuyerOrderCountByBuyerId
	@Override
	public JSONObject getSellerBuyerOrderCountByBuyerId(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerBuyerOrderCountByBuyerId pRequest: %s", pRequest);
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequest);

			final String lBuyerParentId = lRequest.optString(LiteralConstants.BUYER_PARENT_ID, null);
			if (StringUtils.isEmpty(lBuyerParentId)) {
				throw new SystemException("Invalid/Missing buyer parent id");
			}
			final String lFilterString = lRequest.optString(LiteralConstants.FILTER);
			final String lStartDate = lRequest.optString(LiteralConstants.STARTDATE);
			final String lEndDate = lRequest.optString(LiteralConstants.ENDDATE);
			final List<String> lQueryParam = new ArrayList<>();
			lQueryParam.add(lBuyerParentId);
			lQueryParam.add("0");
			lQueryParam.add("OrderCancelled");
			final String lQuery = this.getQueryWithFilter(lFilterString, lStartDate, lEndDate, lQueryParam,
					"seller_buyer_order_organization_data_incident_by_buyer_parent_id_count");
			final LMDataAccessObject lDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lDataAccessObject.fetchValues(lQuery, lQueryParam);
			final int lCount = Integer.parseInt(lDataList.get(0).get(LiteralConstants.NO_OF_RECORD).toString());
			if (lCount == 0) {
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.DATA_NOT_FOUND_MSG);
			}
			lResponse.put(LiteralConstants.NO_OF_RECORD, lCount);
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
		} catch (SystemException | JSONException e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getSellerBuyerOrderCountByOrgId :: ", e1);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving getSellerBuyerOrderCountByBuyerId lResponse : %s", lResponse);
		return lResponse;
	}

	public String getQueryWithFilter(final String pFilterString, final String pStartDate, final String pEndDate,
			List<String> lQueryParam, String pQueryName) {
		final StringBuilder lQuery = new StringBuilder(100);
		try {
			lQuery.append(QueryHelper.getQueryByName(pQueryName));
			if (StringUtils.isNotBlank(pStartDate) && StringUtils.isNotBlank(pEndDate)) {
				lQueryParam.add(pStartDate);
				lQueryParam.add(pEndDate);
				if (!lQuery.toString().contains("where")) {
					lQuery.append(StringUtils.addLeftAndRightPadding("where", 1, 1, " "));
				} else {
					lQuery.append(AND_CONNECTOR);
				}
				lQuery.append("(B.createOn) >= ? AND (B.createOn) <= ? ");
			}

			if (StringUtils.isNotBlank(pFilterString)) {
				final JSONArray lFilterArray = new JSONArray(pFilterString);
				if (lFilterArray.length() != 0) {
					if (!lQuery.toString().contains("where")) {
						lQuery.append(StringUtils.addLeftAndRightPadding("where", 1, 1, " "));
					} else {
						lQuery.append(AND_CONNECTOR);
					}
					lQuery.append(QueryHelper.getFilterMap(lFilterArray, lQueryParam));
				}
			}
		} catch (SystemException | JSONException e) {
			LOGGER.fatal("JSONException in filterOnSellerBuyerDetailsAsAdmin :: ", e);
		}
		return lQuery.toString();
	}

	@Override
	public JSONObject contractNumberNotRejected(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in contractNumberNotRejected pRequest: %s", pRequest);
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequest);
			final String lFilterString = lRequest.optString(LiteralConstants.FILTER);
			final String lContractNumber = lRequest.optString(LiteralConstants.CONTRACT_NUMBER);
			final List<String> lQueryParam = new ArrayList<>();
			if (StringUtils.isEmpty(lContractNumber)) {
				throw new SystemException("Invalid/Missing contract number");
			}
			lQueryParam.add(lContractNumber);
			final String lQuery = this.getQueryWithFilter(lFilterString, null, null, lQueryParam, "select_buyer_seller_details_by_contract_number");
			final LMDataAccessObject lDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lDataAccessObject.fetchValues(lQuery, lQueryParam);
			if (StringUtils.isNotEmpty(lDataList)) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(LiteralConstants.DATA, this.constructIncidentResponse(lDataList));
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.DATA_NOT_FOUND_MSG);
			}
		} catch (SystemException | JSONException e) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in contractNumberNotRejected :: ", e1);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving contractNumberNotRejected lResponse : %s", lResponse);
		return lResponse;
	}

	@Override
	public JSONObject getPrcCracDetailsByInvoiceNumber(String pRequest) {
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
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getPrcCracDetailsByInvoiceNumber :: ", e1);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving getPrcCracDetailsByInvoiceNumber lResponse : %s", lResponse);
		return lResponse;
	}
}
