/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.exception;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * 
 */
public class SystemException extends Exception {
	private static final long serialVersionUID = -1853119635583337744L;
	private static final Logger logger = LogManager.getLogger(SystemException.class.getName());
	private static ResourceBundle rb = ResourceBundle.getBundle("ErrorMessages", Locale.US);

	private String errorCode;
	private String message;
	private ArrayList<SystemException> listException;

	public ArrayList<SystemException> getListException() {
		return listException;
	}

	public void setListException(ArrayList<SystemException> listException) {
		this.listException = listException;
	}

	public SystemException(String erroCode, Throwable throwable) {
		super();
		this.errorCode = erroCode;
		this.message = rb.getString(erroCode);
		// logErrorToDb(throwable);
		logger.fatal(this.message, throwable);
	}

	public SystemException(String erroCode, Throwable throwable, List<String> list) {
		super();
		this.errorCode = erroCode;
		this.message = rb.getString(erroCode);

		if (list.size() > 0) {
			for (int i = 0; i < list.size(); i++) {
				if (this.message.contains("@")) {
					this.message = this.message.replaceFirst("@", list.get(i));
				}
			}
		}
		// logErrorToDb(throwable);
		logger.fatal(this.message, throwable);
	}

	public SystemException(Exception e) {
		super(e);
		logger.fatal(e.getMessage(), e);
	}

	public SystemException(String erroCode, String messagez) {
		super();
		this.errorCode = erroCode;
		this.message = messagez;
		logger.fatal(rb.getString(erroCode), message);
	}

	public String getErrorCode() {
		return this.errorCode;
	}

	public void setErrorCode(String errorCode) {
		this.errorCode = errorCode;
	}

	public String getMessage() {
		return this.message;
	}

	public void addException(SystemException systemExeption) {
		if (listException == null) {
			listException = new ArrayList<SystemException>();
		}
		listException.add(systemExeption);

	}

	public static JSONArray getListException(SystemException systemException) {
		JSONArray response = new JSONArray();
		try {
			for (int i = 0; i < systemException.getListException().size(); i++) {
				JSONObject responseObj = new JSONObject();
				responseObj.put("errorCode", systemException.getListException().get(i).getErrorCode());
				responseObj.put("message", systemException.getListException().get(i).getMessage());
				response.put(responseObj);
			}
			// jsonObj.put("", response);
		} catch (JSONException e) {
			logger.fatal("Error while getting list of exceptions from SystemException " + e.getMessage());
		}
		return response;
	}
	
	public SystemException(String message) {
		this.message = message;
		logger.fatal(message);
	}

}
