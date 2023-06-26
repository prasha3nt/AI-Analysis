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
	 * contract number literal
	 */
	private static final String CONTRACT_NUMBER = LiteralConstants.CONTRACT_NUMBER;

	private JSONArray constructIncidentResponse(final List<HashMap<String, Object>> lDataList) throws JSONException {
		final JSONArray lJsonArray = new JSONArray();
		JSONObject lResponseJson;
		for (final HashMap<String, Object> lResultRow : lDataList) {
			lResponseJson = JSONUtility.getEmptyJSONObject();
			lResponseJson.put(CONTRACT_NUMBER, StringUtils.getCheckedValue(lResultRow, CONTRACT_NUMBER));
			lResponseJson.put(LiteralConstants.BUYER_ARX_USER_ID, StringUtils.getCheckedValue(lResultRow, LiteralConstants.BUYER_ARX_USER_ID));
			lResponseJson.put(LiteralConstants.BUYER_POST_ID, StringUtils.getCheckedValue(lResultRow, LiteralConstants.BUYER_POST_ID));
			lResponseJson.put(LiteralConstants.BUYER_PARENT_ID,
					StringUtils.getCheckedValue(lResultRow, LiteralConstants.BUYER_PARENT_ID));
			lResponseJson.put(LiteralConstants.BUYER_ORGANIZATION_NAME,
					StringUtils.getCheckedValue(lResultRow, LiteralConstants.BUYER_ORGANIZATION_NAME));
			lResponseJson.put(LiteralConstants.ARX_SELLER_ID, StringUtils.getCheckedValue(lResultRow, LiteralConstants.ARX_SELLER_ID));
			lResponseJson.put("seller_organization_id",
					StringUtils.getCheckedValue(lResultRow, "seller_organization_id"));
			lResponseJson.put(LiteralConstants.STATUS, StringUtils.getCheckedValue(lResultRow, LiteralConstants.STATUS));
			lResponseJson.put(LiteralConstants.TOTAL_VALUE, StringUtils.getCheckedValue(lResultRow, LiteralConstants.TOTAL_VALUE));
			lResponseJson.put(LiteralConstants.OFFERING_TTPE, StringUtils.getCheckedValue(lResultRow, LiteralConstants.OFFERING_TTPE));
			lResponseJson.put("seller_organizationName",
					StringUtils.getCheckedValue(lResultRow, "seller_organizationName"));
			lResponseJson.put("creation_date", StringUtils.getCheckedValue(lResultRow, LiteralConstants.CREATED_ON));
			lJsonArray.put(lResponseJson);
		}
		return lJsonArray;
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
						lContractNumber = (String) lRow.get(CONTRACT_NUMBER);
						lRowJson.put(LiteralConstants.CONSIGNEE_ARX_ID, lConsigneeArxId);
						lRowJson.put(CONTRACT_NUMBER, lContractNumber);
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

	public String getQueryWithFilter(final String pFilterString, final String pStartDate, final String pEndDate,
			List<String> lQueryParam, String pQueryName) {
		final String AND_CONNECTOR = StringUtils.addLeftAndRightPadding(LiteralConstants.AND, 1, 1, " ");
		final StringBuilder lQuery = new StringBuilder(100);
		try {
			lQuery.append(QueryHelper.getQueryByName(pQueryName));
			if (StringUtils.isNotBlank(pStartDate) && StringUtils.isNotBlank(pEndDate)) {
				lQueryParam.add(pStartDate);
				lQueryParam.add(pEndDate);
				if (!lQuery.toString().contains(LiteralConstants.WHERE)) {
					lQuery.append(StringUtils.addLeftAndRightPadding(LiteralConstants.WHERE, 1, 1, " "));
				} else {
					lQuery.append(AND_CONNECTOR);
				}
				lQuery.append("(B.createOn) >= ? AND (B.createOn) <= ? ");
			}

			if (StringUtils.isNotBlank(pFilterString)) {
				final JSONArray lFilterArray = new JSONArray(pFilterString);
				if (lFilterArray.length() != 0) {
					if (!lQuery.toString().contains(LiteralConstants.WHERE)) {
						lQuery.append(StringUtils.addLeftAndRightPadding(LiteralConstants.WHERE, 1, 1, " "));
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
	public JSONObject contractNumberNotRejected(String pRequest) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in contractNumberNotRejected pRequest: %s", pRequest);
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequest);
			final String lFilterString = lRequest.optString(LiteralConstants.FILTER);
			final String lContractNumber = lRequest.optString(CONTRACT_NUMBER);
			final List<String> lQueryParam = new ArrayList<>();
			if (StringUtils.isEmpty(lContractNumber)) {
				throw new SystemException("Invalid/Missing contract number");
			}
			lQueryParam.add(lContractNumber);
			final String lQuery = this.getQueryWithFilter(lFilterString, null, null, lQueryParam,
					"select_buyer_seller_details_by_contract_number");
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
			lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving contractNumberNotRejected lResponse : %s", lResponse);
		return lResponse;
	}

	@Override
	public JSONObject getPrcCracDetailsByInvoiceNumber(String pRequest) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getPrcCracDetailsByInvoiceNumber pRequest: %s", pRequest);
		final JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequest = new JSONObject(pRequest);
			final String lInvoiceNumber = lRequest.optString(LiteralConstants.INVOICE_NUMBER);
			final String lContractNumber = lRequest.optString(CONTRACT_NUMBER);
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
					BigDecimal lReceivedQty = new BigDecimal((String) lDataList.get(0).get(LiteralConstants.RECEIVED_QTY));
					BigDecimal lRejectedQty = new BigDecimal((String) lDataList.get(0).get(LiteralConstants.REJECTED_QTY));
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
