/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.tools;

import java.io.File;
import java.lang.reflect.Type;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collection;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.StringTokenizer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringEscapeUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.idal.gem.entities.Amount;
import com.idal.gem.entities.ConsumableUnitData;
import com.idal.gem.entities.Entity;
import com.idal.gem.entities.ServiceLog;
import com.idal.gem.exception.SystemException;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class StringUtils {

	private static final Logger logger = LogManager.getLogger(StringUtils.class.getName());

	public static List<String> getListFrmComaSepString(String str) {
		List<String> list = new ArrayList<String>();
		if (str != null) {
			StringTokenizer tokens = new StringTokenizer(str, ",");
			while (tokens.hasMoreTokens()) {
				String token = tokens.nextToken();
				list.add(token);
			}
		}
		return list;
	}

	public static String getValueOrHyphen(String pInput) {
		if (pInput == null || pInput.isEmpty())
			return "-";
		else
			return pInput;
	}

	public static String convertEntityToJson(Object pEntity, Class pClass) throws SystemException {
		String orderStr = null;
		try {
			JsonSerializer<Amount> amountSerializer = new JsonSerializer<Amount>() {
				@Override
				public JsonElement serialize(Amount pAmount, Type typeOfSrc, JsonSerializationContext context) {
					JsonObject jsonAmount = new JsonObject();
					if (pAmount != null && pAmount.getValue() != null)
						jsonAmount.addProperty("value", pAmount.getValue().toString());
					else
						jsonAmount.addProperty("value", "0.0");
					jsonAmount.addProperty("currency", pAmount.getCurrency());

					return jsonAmount;
				}
			};
			GsonBuilder gsonBuilder = new GsonBuilder();
			gsonBuilder.registerTypeAdapter(Amount.class, amountSerializer);
			Gson lgson = gsonBuilder.setDateFormat(WorkflowConstants.DATE_FORMAT).create();
			orderStr = lgson.toJson(pEntity, pClass);
		} catch (Exception e) {
			logger.fatal("Exception in readJson :: ", e);
			throw new SystemException("100", e);
		}
		return orderStr;
	}

	public static List<ServiceLog> convertJsonToServiceLogList(String pEntityJson, Class pClass)
			throws SystemException {
		List<ServiceLog> lEntity = null;
		try {

			Gson lgson = new GsonBuilder().setDateFormat(WorkflowConstants.DATE_FORMAT).create();

			ServiceLog[] mcArray = lgson.fromJson(pEntityJson, ServiceLog[].class);
			lEntity = Arrays.asList(mcArray);

			// Type pType = new TypeToken<List<ServiceLog>>(){}.getType();
			// lEntity = lgson.fromJson(pEntityJson, pType);

		} catch (Exception exception) {
			logger.fatal("Exception while converting json to entity " + exception);
		}

		return lEntity;
	}

	public static List<ConsumableUnitData> convertJsonToConsumableUnitDataList(String pEntityJson, Class pClass)
			throws SystemException {
		List<ConsumableUnitData> lEntity = null;
		try {

			Gson lgson = new GsonBuilder().setDateFormat(WorkflowConstants.DATE_FORMAT).create();

			ConsumableUnitData[] mcArray = lgson.fromJson(pEntityJson, ConsumableUnitData[].class);
			lEntity = Arrays.asList(mcArray);

			// Type pType = new TypeToken<List<ServiceLog>>(){}.getType();
			// lEntity = lgson.fromJson(pEntityJson, pType);

		} catch (Exception exception) {
			logger.fatal("Exception while converting json to entity " + exception);
		}

		return lEntity;
	}

	public static Entity convertJsonToEntity(String pEntityJson, Class pClass) throws SystemException {
		Entity lEntity = null;
		try {
			Gson lgson = new GsonBuilder().setDateFormat(WorkflowConstants.DATE_FORMAT).create();
			lEntity = (Entity) lgson.fromJson(pEntityJson, pClass);
		} catch (Exception e) {
			logger.fatal("Exception in readJson :: ", e);
			throw new SystemException(MessageConstants.SYS_GEN_EXCEPTION, e);
		}
		return lEntity;
	}

	public static String escapeHTML(String value) {

		String strEscapeHTML = "";
		if (value != null && !value.equals("")) {
			try {
				strEscapeHTML = StringEscapeUtils.escapeHtml(value);
				// System.out.println("strEscapeHTML: "+strEscapeHTML);
			} catch (Exception e) {
			}
		}
		return strEscapeHTML;
	}

	public static String unEscapeHTML(String value) {

		String strUnEscapeHTML = "";
		if (value != null && !value.equals("")) {
			try {
				strUnEscapeHTML = StringEscapeUtils.unescapeHtml(value);
				// System.out.println("strEscapeHTML: "+strEscapeHTML);
			} catch (Exception e) {
			}
		}
		return strUnEscapeHTML;
	}

	public static String getDateAsString(Date pDate) {
		if (pDate != null) {
			String pattern = "yyyy-MM-dd'T'HH:mm:ss";
			SimpleDateFormat simpleDateFormat = new SimpleDateFormat(pattern);
			String lStrDate = simpleDateFormat.format(pDate);
			return lStrDate;
		} else {
			return null;
		}
	}

	public static String getDateAsString(Date pDate, String pPattern) {
		if (pDate != null && StringUtils.isNotBlank(pPattern)) {
			SimpleDateFormat simpleDateFormat = new SimpleDateFormat(pPattern);
			return simpleDateFormat.format(pDate);
		} else {
			return null;
		}
	}

	public static Date getDateFromString(String strDate) {
		Date lDate = null;
		if (strDate != null) {
			String pattern = "yyyy-MM-dd'T'HH:mm:ss";
			SimpleDateFormat simpleDateFormat = new SimpleDateFormat(pattern);
			try {
				lDate = simpleDateFormat.parse(strDate);
			} catch (ParseException e) {
				logger.fatal("Error while converting Date from String in StrinUtils getDateFromString ", e);
			}
			return lDate;
		} else {
			return null;
		}
	}

	public static Date getDateFromString(String pDateAsString, String pPattern) {
		Date lDate = null;
		if (pDateAsString != null && StringUtils.isNotBlank(pPattern)) {
			SimpleDateFormat simpleDateFormat = new SimpleDateFormat(pPattern);
			try {
				lDate = simpleDateFormat.parse(pDateAsString);
			} catch (ParseException e) {
				logger.fatal("Error while converting Date from String in StrinUtils getDateFromString : ", e);
			}
			return lDate;
		} else {
			return null;
		}
	}

	public static boolean isNotBlank(String pString) {
		return org.apache.commons.lang.StringUtils.isNotBlank(pString);
	}

	public static boolean isEmpty(String pString) {
		return org.apache.commons.lang.StringUtils.isEmpty(pString);
	}

	public static boolean isNotEmpty(Collection<?> pCollection) {
		return CollectionUtils.isNotEmpty(pCollection);
	}

	public static String decorateString(String pString) {

		pString = pString.replace('_', ' ');
		pString = pString.replaceFirst(String.valueOf(pString.charAt(0)),
				String.valueOf(pString.charAt(0)).toUpperCase());

		return pString;
	}

	public static String getKeyFromDecoratedString(String pString) {
		pString = pString.replace(' ', '_');
		pString = pString.replaceFirst(String.valueOf(pString.charAt(0)),
				String.valueOf(pString.charAt(0)).toLowerCase());
		return pString;
	}

	public static String blindMailContentForOrderFail(String contract_number, String responseCode, String output,
			String creationDate, String input) {
		StringBuffer response = new StringBuffer();
		response.append("<!DOCTYPE html>");
		response.append("<html>");
		response.append("<head>");
		response.append("<style>");
		response.append("table {");
		response.append("font-family: arial, sans-serif;");
		response.append("border-collapse: collapse;");
		response.append("width: 100%;");
		response.append("}");
		response.append("td, th {");
		response.append("border: 1px solid #dddddd;");
		response.append("text-align: left;");
		response.append("padding: 8px;");
		response.append("}");
		response.append("tr:nth-child(even) {");
		response.append("background-color: #dddddd;");
		response.append("}");
		response.append("</style>");
		response.append("</head>");
		response.append("<body>");
		response.append("<p>Dear Admin,</p>");
		response.append("This is to inform you one order got fail while saving into fulfilment System.");
		response.append("<p>Please check the details!</p>");
		response.append("<table>");
		response.append("<tr>");
		response.append("<td>Contact Number</td>");
		response.append("<td>" + contract_number + "</td>");
		response.append("</tr>");
		response.append("<tr>");
		response.append("<td>Response Code</td>");
		response.append("<td>" + responseCode + "</td>");
		response.append("</tr>");
		response.append("<tr>");
		response.append("<td>Output</td>");
		response.append("<td>" + output + "</td>");
		response.append("</tr>");
		response.append("<tr>");
		response.append("<td>Creation Date</td>");
		response.append("<td>" + creationDate + "</td>");
		response.append("</tr>");
		response.append("</table>");
		response.append(input);
		response.append("<p><b>Thanks and Regards</b></p>");
		response.append("<p>FulfilmentAPI Team</p>");
		response.append("</body>");
		response.append("</html>");
		return response.toString();
	}

	public static String replaceCharacterFromString(String pString, CharSequence pOldChar, CharSequence pNewChar) {
		if (StringUtils.isNotBlank(pString) && pString.contains(pOldChar)) {
			pString = pString.replace(pOldChar, pNewChar);
		}
		return pString;
	}

	public static List<String> getListByStringAndRegex(String pString, String pRegex) {
		List<String> lResultList = null;
		if (StringUtils.isNotBlank(pString) && StringUtils.isNotBlank(pRegex)) {
			lResultList = new ArrayList<>();
			String[] lStringArray = pString.split(pRegex);
			for (String string : lStringArray) {
				lResultList.add(string);
			}
		}
		return lResultList;
	}

	public static String getDirectoryStructureByDate(Date pDate) {
		if (pDate != null) {
			Calendar calendar = new GregorianCalendar();
			calendar.setTime(pDate);
			String year = String.valueOf(calendar.get(Calendar.YEAR));
			String month = String.valueOf(calendar.get(Calendar.MONTH) + 1);
			String day = String.valueOf(calendar.get(Calendar.DATE));
			return year + File.separator + month + File.separator + day + File.separator;
		} else
			return null;
	}

	public static boolean checkPasswordForConfigJsps(String pUserString) {
		boolean isPasswordValid = false;
		String lCurrentDate = StringUtils.getDateAsString(new Date(), "dd-MM-YYYY");
		String pFinalString = lCurrentDate + "@fulfilment";
		if (pUserString.equals(pFinalString)) {
			isPasswordValid = true;
		}
		return isPasswordValid;
	}

	public static String getNumberByColor(String pColorString) {
		String lNumberString = null;
		if (StringUtils.isNotBlank(pColorString)) {
			switch (pColorString.toUpperCase()) {
			case "RED":
				lNumberString = "0";
				break;
			case "ORANGE":
				lNumberString = "1";
				break;
			case "GREEN":
				lNumberString = "2";
				break;
			}
		}
		return lNumberString;
	}

	public static String getColorByNumber(String pNumebrString) {
		String lColorString = null;
		if (StringUtils.isNotBlank(pNumebrString)) {
			switch (pNumebrString) {
			case "0":
				lColorString = "RED";
				break;
			case "1":
				lColorString = "ORANGE";
				break;
			case "2":
				lColorString = "GREEN";
				break;
			}
		}
		return lColorString;
	}

	public static boolean doValidateByRegex(String pInput, String pRegex) {
		Pattern pattern = Pattern.compile(pRegex);
		Matcher matcher = pattern.matcher(pInput);
		if (matcher.matches())
			return true;
		else
			return false;
	}

	public static String getMaskedvalue(String pInput) {
		return org.apache.commons.lang.StringUtils.repeat("X", pInput.length());
	}

	/**
	 * Method to return equivalent operator for a filter operator
	 * @param pFilterOperator
	 * @return operator
	 * @throws SystemException
	 */
	public static String getOperator(final String pFilterOperator) throws SystemException {
		String lOperator;
		switch (pFilterOperator.toLowerCase(Locale.ENGLISH)) {
		case "equals":
			lOperator = "=";
			break;
		case "contains":
			lOperator = "like";
			break;
		case "less_than_or_equal":
			lOperator = "<=";
			break;
		case "greater_than_or_equal":
			lOperator = ">=";
			break;
		default:
			throw new SystemException("Invalid operator!!!");
		}
		return lOperator;
	}
	
	/**
	 * Method to return input string with left side padding of specified size 
	 * @param pInput
	 * @param pSize
	 * @return padded string
	 */
	public static String addLeftPadding(final String pInput, final int pSize, final String pCharacter) {
		return org.apache.commons.lang.StringUtils.leftPad(pInput, pInput.length() + pSize, pCharacter);
	}
	
	/**
	 * Method to return input string with right side padding of specified size 
	 * @param pInput
	 * @param pSize
	 * @return padded string
	 */
	public static String addRightPadding(final String pInput, final int pSize, final String pCharacter) {
		return org.apache.commons.lang.StringUtils.rightPad(pInput, pInput.length() + pSize, pCharacter);
	}
	
	/**
	 * Method to return input string with left and right 
	 * side padding of specified size 
	 * @param pInput
	 * @param left
	 * @param right
	 * @return left and right padded string
	 */
	public static String addLeftAndRightPadding(final String pInput, final int left, final int right, final String pCharacter) {
		return addLeftPadding(addRightPadding(pInput, right, pCharacter), left, pCharacter); 
	}
	
	public static Map<String, String> getQueryMap(String pQuery) {
		int lIndex = pQuery.indexOf('?');
		String lQueryParams = pQuery.substring(lIndex + 1);
		String[] lParams = lQueryParams.split("&");
		Map<String, String> lMap = new HashMap<>();
		for (String lParam : lParams) {
			String[] p = lParam.split("=");
			String name = p[0];
			if (p.length > 1) {
				String value = p[1];
				lMap.put(name, value);
			}
		}
		return lMap;
	}
	
	public static String getCheckedValue(final Map<String, Object> pResultRow, final String pKey) {
		final Object lObj = pResultRow.get(pKey);
		String lValue = null; 
		if(lObj != null) {
			lValue = lObj.toString();
		}
		return lValue; 
	}

	/* START changes for E-Invoice functionality - GEMFMT-2301 */
	public static String subString(String input, int beginIndex, int endIndex) {
		if(StringUtils.isNotBlank(input) && input.length() > endIndex) {
			input = input.substring(beginIndex, endIndex);
		}
		return input;
	}
	/* END changes for E-Invoice functionality - GEMFMT-2301 */
	
	public static boolean isValidDate(String input) {
		DateTimeFormatter dateFormatter = DateTimeFormatter.BASIC_ISO_DATE;
		try {
			LocalDate.parse(input, dateFormatter);
		} catch(DateTimeParseException e) {
			return false;
		}
		return true;
	}
	
	/*public static boolean isValidDate(Date input) {
			String pattern = "yyyy-MM-dd'T'HH:mm:ss";
			SimpleDateFormat simpleDateFormat = new SimpleDateFormat(pattern);
			try {
				simpleDateFormat.format(input);
			} catch (ParseException e) {
				logger.fatal("Error while converting Date from String in StrinUtils getDateFromString ", e);
			}
			return lDate;
		} else {
			return null;
		}
	}*/
}
