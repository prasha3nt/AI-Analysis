/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.tools;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.exception.SystemException;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class QueryHelper {

	private static final Logger logger = LogManager.getLogger(QueryHelper.class.getName());
	private static Map<String, String> queryMap = new HashMap<String, String>();
	private static final String DEFAULT_QUERY_XML_FILE = "query.xml";
	private static final String TAG_INCLUDE = "include";
	private static final String TAG_FILE = "file";
	private static final String TAG_QUERIES = "queries";
	private static final String TAG_QUERY = "query";
	private static final String TAG_NAME = "name";
	
	/**
	 * 
	 * @return
	 * @throws LMBusinessException
	 */
	public static void parseQueryXml() throws SystemException {
		//File file = null;
		DocumentBuilder builder = null;
		Document doc = null;
		Document doc1 = null;
		NodeList includeNodeList = null;
		String strFileName = null;
		try{
			if(queryMap == null){
				queryMap = new HashMap<String, String>();
			}
			//file = new File( "query.xml");
			builder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
			//doc = builder.parse(file);
			logger.debug("Parsing queries file: " + DEFAULT_QUERY_XML_FILE);
			doc = builder.parse(QueryHelper.class.getClassLoader().getResourceAsStream(DEFAULT_QUERY_XML_FILE));
			parseQueries(doc);
			
			includeNodeList = doc.getElementsByTagName(TAG_INCLUDE);
			if(includeNodeList != null && includeNodeList.getLength() > 0) {
				for (int i = 0; i < includeNodeList.getLength(); i++) {
					strFileName = ((Element)includeNodeList.item(i)).getAttribute(TAG_FILE);
					
					logger.debug("Included queries file: " + strFileName);
					if(strFileName != null && !"".equals(strFileName)){
						doc1 = builder.parse(QueryHelper.class.getClassLoader().getResourceAsStream(strFileName));
						parseQueries(doc1);
					}
				}
			}
		}catch(Exception e){
			Object[] objects = new Object[1];
			objects[0] = e.getMessage();
			throw new SystemException("100",  e);
		}
	}
	
	private static void parseQueries(Document doc) throws SystemException {
		NodeList queriesNodeList = null;
		NodeList queryNodeList = null;
		Element queriesElement = null;
		Element queryElement = null;
		String strName = null;
		String strQuery = null;
		
		try{
			logger.debug("Entering parseQueries : " + doc);
			queriesNodeList = doc.getElementsByTagName(TAG_QUERIES);
			
			if(queriesNodeList != null){
				queriesElement = (Element) queriesNodeList.item(0);
			}
			
			if(queriesElement != null){
				queryNodeList = queriesElement.getElementsByTagName(TAG_QUERY);
			}
			
			if(queryNodeList != null && queryNodeList.getLength()>0){
				for (int j = 0; j < queryNodeList.getLength(); j++) {
					queryElement = (Element)queryNodeList.item(j);
					strName = queryElement.getAttribute(TAG_NAME);
					strQuery = getCharacterDataFromElement(queryElement);
					if(strQuery != null){
						queryMap.put(strName, strQuery);
					}
				}
			}
		}catch(Exception e){
			Object[] objects = new Object[1];
			objects[0] = e.getMessage();
			throw new SystemException("100" , e);
		}
	}
	
	/**
	 * 
	 * @param strQueryName
	 * @return
	 * @throws LMBusinessException
	 */
	public static String getQueryByName(String strQueryName) throws SystemException {

		logger.debug("Entering getQueryByName : "+strQueryName);
		String strQuery = null;
		
		try {
			if(queryMap != null && queryMap.get(strQueryName) != null){
				strQuery = queryMap.get(strQueryName);
				logger.debug(" strQuery : " + strQuery);
				return strQuery;
			}
			
			parseQueryXml();
			
			strQuery = queryMap.get(strQueryName);
			logger.debug(" strQuery : " + strQuery);
			
		} catch(Exception e){
			Object[] objects = new Object[1];
			objects[0] = e.getMessage();
			throw new SystemException("100",  e);
		}
		
		return strQuery;
	}
	
	/**
	 * 
	 * @return
	 * @throws LMBusinessException
	 */
	/*public static Document parseQueryXml() throws FrameWorkBusinessException {
		//File 			file 		= null;
		DocumentBuilder builder 	= null;
		try{
			if(doc == null){
				//file 		= new File( "query.xml");
				builder 	= DocumentBuilderFactory.newInstance().newDocumentBuilder();
				//doc 		= builder.parse(file);
				doc 		= builder.parse(QueryHelper.class.getClassLoader().getResourceAsStream("query.xml"));
			}
		}catch(Exception e){
			Object[] objects = new Object[1];
			objects[0] = e.getMessage();
			throw new FrameWorkBusinessException(QueryHelper.class, "HUBS_FWK_BSN_H_116", objects, e);
		}
		return doc;
	}*/
	
	/**
	 * 
	 * @param strQueryName
	 * @return
	 * @throws LMBusinessException
	 */
	/*public static String getQueryByName(String strQueryName) throws FrameWorkBusinessException {

		if(logger.isDebugEnabled())logger.debug("Entering getQueryByName : "+strQueryName);

		String 			strQuery 		= null;
		String 			strName 		= null;
		Element 		queryElement 	= null;
		//Element			line			= null;
		
		try {

			Document 	doc 				= parseQueryXml();
			NodeList 	nodes 				= doc.getElementsByTagName("queries");
			//NodeList 	nodesQueriesList 	= doc.getElementsByTagName("query");
			Element 	element 			= (Element) nodes.item(0);
			NodeList 	queryItems 				= element.getElementsByTagName("query");
			
			for (int j = 0; j < queryItems.getLength(); j++) {
				queryElement = (Element)queryItems.item(j);
				strName = queryElement.getAttribute("name");
				
				if(strQueryName.equalsIgnoreCase(strName)){
					//line = (Element) queryItems.item(j);
					strQuery = getCharacterDataFromElement(queryElement);
					if(logger.isDebugEnabled())logger.debug(" strQuery : "+strQuery);
					return strQuery;
				}
				
			}
		}catch(Exception e){
			Object[] objects = new Object[1];
			objects[0] = e.getMessage();
			throw new FrameWorkBusinessException(QueryHelper.class, "HUBS_FWK_BSN_H_117", objects, e);
		}
		if(logger.isDebugEnabled())logger.debug(" strQuery : "+strQuery);
		return strQuery;
	}*/
	
	/**
	 * 
	 * @param e
	 * @return
	 * @throws LMBusinessException
	 */
	private static String getCharacterDataFromElement(Element e)  {
		String queryText = null;
		if(e == null){
			return queryText;
		}
		
		NodeList nl = e.getChildNodes();
		for(int i=0; i<nl.getLength();i++){
			if(nl.item(i).getNodeType() == Node.CDATA_SECTION_NODE){
				queryText = nl.item(i).getNodeValue().trim();
				break;
			}
		}
		return queryText;
	}

	/**
	 * This method is used to get the ORDER BY clause for the provided column
	 * @param pOrderByColumn
	 * @param isDesc
	 * @return {@code ORDER BY} clause as {@code String}
	 */
	public static String getOrderByClause(String pOrderByColumn, boolean isDesc) {
		StringBuilder sb = null;
		if (StringUtils.isNotBlank(pOrderByColumn)) {
			sb = new StringBuilder();
			sb.append(" order by ");
			sb.append(pOrderByColumn);
			if (isDesc)
				sb.append(" desc");
			else
				sb.append(" asc");
		}
		return sb != null ? sb.toString() : "";
	}

	/**
	 * This method is used to get the {@code LIMIT} clause as per provided {@code StartNumber} and {@code NoOfRecords}
	 * @param pStartNumber
	 * @param pNoOfRecords
	 * @return {@code LIMIT} clause as {@code String}
	 */
	public static String getLimitClause(String pStartNumber, String pNoOfRecords) {
		StringBuilder sb = null;
		if (StringUtils.isNotBlank(pStartNumber) && StringUtils.isNotBlank(pNoOfRecords)) {
			sb = new StringBuilder();
			sb.append(" limit ");
			sb.append(pStartNumber);
			sb.append(",");
			sb.append(pNoOfRecords);
		}
		return sb != null ? sb.toString() : "";
	}
	
	/**
	 * This method is used to get the comma ( , ) separated {@code String} for
	 * <strong>select/update/delete</strong> script as per the provided {@code List}
	 * of Columns
	 * 
	 * @param pColumnList as {@code List} of Columns
	 * @return Comma ( , ) separated {@code String}
	 */
	public static String getColumnStringForQuery(List<String> pColumnList) {
		StringBuilder sb = null;
		if (StringUtils.isNotEmpty(pColumnList)) {
			int listSize = pColumnList.size();
			int count = 1;
			sb = new StringBuilder();
			for (String column : pColumnList) {
				sb.append(" ");
				sb.append(column);
				if (listSize != count)
					sb.append(",");
				count++;
			}
		}
		return sb != null ? sb.toString() : "";
	}

	public static String getSelectScript(JSONObject pDataJSON) throws JSONException {
		StringBuilder lScript = null;
		if (isDataValidForScript(pDataJSON)) {
			String lTableName = pDataJSON.getString("table_name");
			String lColumnString = " * ";
			if (pDataJSON.has("column_list") && pDataJSON.get("column_list") != null) {
				JSONArray lColumnJsonArray = pDataJSON.getJSONArray("column_list");
				List<String> lColumnList = new ArrayList<>();
				if (lColumnJsonArray != null && lColumnJsonArray.length() > 0)
					for (int i = 0; i < lColumnJsonArray.length(); i++) {
						lColumnList.add(lColumnJsonArray.getJSONObject(i).getString("column_name"));
					}
				lColumnString = QueryHelper.getColumnStringForQuery(lColumnList);
			}
			JSONArray lFilterJSONArray = pDataJSON.getJSONArray("filters");
			String lOrderByColumn = "";
			String lOrderBy = "";
			String lStart = "";
			String lNoOfRecords = "";
			if (pDataJSON.has("order_by_column") && StringUtils.isNotBlank(pDataJSON.getString("order_by_column")))
				lOrderByColumn = pDataJSON.getString("order_by_column");
			if (pDataJSON.has("order_by") && StringUtils.isNotBlank(pDataJSON.getString("order_by")))
				lOrderBy = pDataJSON.getString("order_by");
			if (pDataJSON.has("start") && StringUtils.isNotBlank(pDataJSON.getString("start")))
				lStart = pDataJSON.getString("start");
			if (pDataJSON.has("no_of_records") && StringUtils.isNotBlank(pDataJSON.getString("no_of_records")))
				lNoOfRecords = pDataJSON.getString("no_of_records");
			boolean isDesc = false;
			if (StringUtils.isNotBlank(lOrderBy) && lOrderBy.equalsIgnoreCase("desc"))
				isDesc = true;

			// create select script start
			lScript = new StringBuilder("select");
			lScript.append(lColumnString);
			lScript.append(" from ");
			lScript.append(lTableName);
			lScript.append(" where ");
			
			for (int i = 0; i < lFilterJSONArray.length(); i++) {
				JSONObject lJsonObject = lFilterJSONArray.getJSONObject(i);
				String lColumnName = lJsonObject.getString("column_name");
				String lOperator = lJsonObject.getString("operator");
				String lColumnValue = lJsonObject.getString("column_value");
				String lConnector = "";
				if (lJsonObject.has("connector") && lJsonObject.getString("connector") != null)
					lConnector = lJsonObject.getString("connector");
				
				lScript.append(lColumnName);
				lScript.append(lOperator);
				lScript.append("'" + lColumnValue + "'");
				lScript.append(" ");
				lScript.append(lConnector);
				lScript.append(" ");
			}

			lScript.append(QueryHelper.getOrderByClause(lOrderByColumn, isDesc));
			lScript.append(QueryHelper.getLimitClause(lStart, lNoOfRecords));
			// create select script end
		}
		return lScript != null ? lScript.toString() : "";
	}

	private static boolean isDataValidForScript(JSONObject pDataJSON) {
		
		return true;
	}
	
	public static String getFilterMap(final JSONArray pFilterArray, final List<String> pQueryParam)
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
				if (LiteralConstants.CONTRACT_NUMBER.equalsIgnoreCase(lFilterColumn) || LiteralConstants.ORGANIZATION_ID.equalsIgnoreCase(lFilterColumn)) {
					lFilterQuery.append("B.");
				} else if (lFilterColumn.equalsIgnoreCase("transaction_status") || lFilterColumn.equalsIgnoreCase("challan_number")) {
					lFilterQuery.append("a.");
				}
				
				if("creation_date".equalsIgnoreCase(lFilterColumn)) {
					lFilterQuery.append("createOn");
				} else {
					lFilterQuery.append(lFilterColumn);
				}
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
			if (lSize != LiteralConstants.ONE && i < lSize - 1) {
				lFilterQuery.append(StringUtils.addLeftAndRightPadding("and", 1, 1, " "));
			}
		}
		return lFilterQuery.toString();
	}
	
	public static String getPaginationQuery(final String pQuery, final int pPageSize, final int pStart,
			final JSONObject pSortObj) throws SystemException {
		final String CONTRACT_NUMBER = LiteralConstants.CONTRACT_NUMBER;
		final StringBuilder lPaginationQuery = new StringBuilder(pQuery);
		lPaginationQuery.append(" order by ");
		if (pSortObj != null) {
			final String lColumn = pSortObj.optString("column");
			final String lValue = pSortObj.optString("value");
			if (StringUtils.isNotBlank(lColumn) && StringUtils.isNotBlank(lValue)) {
				if (CONTRACT_NUMBER.equalsIgnoreCase(lColumn)) {
					lPaginationQuery.append("B.");
				}
				if ("creation_date".equalsIgnoreCase(lColumn)) {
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
}
