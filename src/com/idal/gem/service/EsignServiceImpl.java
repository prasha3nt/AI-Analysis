/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.service;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;

import javax.ws.rs.core.MediaType;

import org.apache.commons.io.FilenameUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.ErrorMessageConstants;
import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.Order;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IEsignService;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.tools.AESUtility;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.EncryptionUtility;
import com.idal.gem.tools.FileUtility;
import com.idal.gem.tools.JSONUtility;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;
import com.polaris.tools.WebServiceUtil;
import com.sun.jersey.api.client.ClientResponse;
import com.sun.jersey.api.client.ClientResponse.Status;

/**
 * 
 * @author rishabh.goel
 * @since 1.0
 * @version 1.0
 *
 */
public class EsignServiceImpl implements IEsignService {
	private static final Logger LOGGER = LogManager.getLogger(EsignServiceImpl.class.getName());

	private static final String FMT_SECRET_KEY = ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY);
	private static final String ESIGN_AUTH_TOKEN = ConfigReader.getProperty("eSignFMTAuthToken");

	@Override
	public JSONObject eSignRequest(final String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in eSignRequest : %s", pRequest);
		JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lInputJson = new JSONObject(pRequest);
			final String lEditInvoice = lInputJson.optString("editInvoice", "N");
			final boolean isOldService = lInputJson.getBoolean(LiteralConstants.IS_OLD_SERVICE);
			final Long lTimeStamp = new Date().getTime();
			final String lShipmentNumber = lInputJson.getString(LiteralConstants.TRANSACTIONID);
			final String lUserTicket = lInputJson.optString("userToken");
			String lTransactionId = null;
			String lRequestId = null;
			lInputJson.put(LiteralConstants.TRANSACTIONID, lTimeStamp.toString());
			lInputJson.put(LiteralConstants.AUTHTOKEN, ESIGN_AUTH_TOKEN);
			lInputJson.put(LiteralConstants.REQUESTID, lShipmentNumber);
			lInputJson.remove("editInvoice");
			
			String lRegenerateQuery = QueryHelper.getQueryByName("select_regenerated_invoice");
			final LMDataAccessObject lDataAccessObj = new LMDataAccessObject();
			
			List<String> lQueryParam = new ArrayList<String>();
			lQueryParam.add(lInputJson.getString(LiteralConstants.REQUESTID));
			lQueryParam.add(LiteralConstants.PENDING);

			List<HashMap<String, Object>> lQueryResult = lDataAccessObj.fetchValues(lRegenerateQuery, lQueryParam);
			if (lQueryResult != null && !lQueryResult.isEmpty()) {
				final String lUpdateQuery = QueryHelper.getQueryByName("update_esign_transaction_log_status");
				List<List> lInpurParamsBatchList = new ArrayList<>();
				for (final HashMap<String, Object> lResultRow : lQueryResult) {
					final List<String> lInputParam = new ArrayList<>();
					lTransactionId = lResultRow.get(LiteralConstants.TRANSACTION_ID).toString();
					lRequestId = lResultRow.get(LiteralConstants.REQUEST_ID).toString();
					lInputParam.add(LiteralConstants.REGENRATED);
					lInputParam.add(lTransactionId);
					lInputParam.add(lRequestId);
					lInpurParamsBatchList.add(lInputParam);
				}
				int[] lNumberOfItemsInserted = lDataAccessObj.batchExecution(lUpdateQuery, lInpurParamsBatchList);
				for (int lInsertedItemIndex : lNumberOfItemsInserted) {
					if (lInsertedItemIndex == 0)
						throw new SystemException("1234", new Throwable());
				}
			}

			/* START changes for GEMFMT-2204 - Utility to resolve corrupt Invoice pdf cases of E-Sign/DSC */
			final boolean lIsSystemTriggered = lInputJson.optString(LiteralConstants.INITIATOR).equalsIgnoreCase(LiteralConstants.MANUAL) ? false : true;
			lInputJson.remove(LiteralConstants.INITIATOR);
			/* END changes for GEMFMT-2204 - Utility to resolve corrupt Invoice pdf cases of E-Sign/DSC */

			String lPdfStorePath;
			String lNasPdfStorePath;
			String lShipmentQuery;
			if (isOldService) {
				lShipmentQuery = QueryHelper.getQueryByName("select_service_billing_data_by_billing_cycle_id");
				lPdfStorePath = ConfigReader.getProperty("ServiceInvoiceFilePath");
				lNasPdfStorePath = ConfigReader.getProperty("nasServiceInvoiceFilePath");
			} else {
				lPdfStorePath = ConfigReader.getProperty("pdfstorepath");
				lNasPdfStorePath = ConfigReader.getProperty(LiteralConstants.NAS_PDF_STORE_PATH);
				lShipmentQuery = QueryHelper.getQueryByName("select_shipment_by_shipment_number");
			}


			final List<HashMap<String, Object>> lDataList = lDataAccessObj.fetchValues(lShipmentQuery,
					Collections.singletonList(lShipmentNumber));

			final JSONArray lDocumentList = this.getDocumentList(lDataList, lResponse, lPdfStorePath,
					lNasPdfStorePath, lShipmentNumber, lEditInvoice);
			final int lCount = lDocumentList.length();
			final String lSignatureMethod = lInputJson.optString(LiteralConstants.SIGNATURE_METHOD,
					LiteralConstants.ESIGN);
			final String lEsignResponseURL = this.generateResponseUrl(lShipmentNumber, lTimeStamp.toString(),
					String.valueOf(lCount), String.valueOf(isOldService), lSignatureMethod, lIsSystemTriggered);
			lInputJson.put(LiteralConstants.DOCUMENT_LIST, lDocumentList);
			lInputJson.put("esignResponseUrl", lEsignResponseURL);
			if("DSC".equalsIgnoreCase(lSignatureMethod) && lIsSystemTriggered) { //GEMFMT-2047 for DSC // Adding AND condition as part of GEMFMT-2204 
				lInputJson.put(LiteralConstants.USER_TICKET, lUserTicket);
			}else {
				lInputJson.put(LiteralConstants.USER_TICKET, new OrderServiceImpl().getUserTicket());	
			}
			lInputJson.put(LiteralConstants.SIGNATURE_METHOD, lSignatureMethod);
			lInputJson.put(LiteralConstants.IS_SELLER, true);
			final String lEsignRequestURL = ConfigReader.getProperty("ESIGN_REQUEST_URL");
			final ClientResponse response = WebServiceUtil.getClientResponse(lEsignRequestURL, lInputJson.toString(),
					MediaType.APPLICATION_JSON);
			lResponse = new JSONObject(response.getEntity(String.class));
			LoggerUtility.printDebugLog(LOGGER, "Entering eSignRequest URL:: %s inputJSON :: %s lResponseJSON : %s",
					lEsignRequestURL, lInputJson.toString(), lResponse.toString());

			this.insertEsignLog(lShipmentNumber, lTimeStamp.toString(), lInputJson.toString(), lResponse.toString(),
					lEsignResponseURL, lSignatureMethod);

			if (response.getStatus() == Status.OK.getStatusCode()) {
				final String lEncryptedRedirectUrl = lResponse.getString("redirectUrl");
				lResponse.put("redirectUrl",
						AESUtility.eSignDecryption(lEncryptedRedirectUrl, ConfigReader.getProperty("ESIGN_URL_KEY")));
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getEsignedRequest : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getEsignedResponse : ", e1);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving getEsignedResponse : lResponse : %s ", lResponse.toString());
		return lResponse;
	}

	private JSONArray getDocumentList(final List<HashMap<String, Object>> pDataList, final JSONObject pResponse,
			final String pPdfStorePath, final String pNasPdfStorePath, final String pShipmentNumber,
			final String pEditInvoice) throws FileNotFoundException, JSONException, SystemException {
		
		LoggerUtility.printDebugLog(LOGGER, "Entering getDocumentList pDataList:: %s pShipmentNumber:: %s ", pDataList.toString(), pShipmentNumber);

		final String lNasStoreBasePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
		final String lFileStoreBasePath = ConfigReader.getProperty("FILE_STORE_BASE_PATH");
		final String lUnsignedPdfStorePath = ConfigReader.getProperty("UNSIGNED_PDF_STORE_PATH");

		final JSONArray lDocumentList = new JSONArray();
		for (final HashMap<String, Object> lResultRow : pDataList) {
			final String lInvoiceDate = lResultRow.get(WorkflowConstants.INVOICE_DATE).toString();
			final JSONObject lInvoiceDocument = this.getInvoiceDocumentJSONObj(lInvoiceDate, pShipmentNumber,
					lNasStoreBasePath, pNasPdfStorePath, pPdfStorePath, lFileStoreBasePath, lUnsignedPdfStorePath,
					pResponse);

			lDocumentList.put(lInvoiceDocument);
			if ("N".equalsIgnoreCase(pEditInvoice)) {
				final String lSellerTaxInvoicePath = lResultRow.get(LiteralConstants.SELLER_INVOICE_DOCUMENT_PATH).toString();
				final JSONObject lSellerTaxInvoiceObj = this.getSellerTaxInvoiceJSONObj(lSellerTaxInvoicePath,
						lFileStoreBasePath, lNasStoreBasePath, lUnsignedPdfStorePath, pResponse);
				lSellerTaxInvoiceObj.put("docId", lResultRow.get("sellerInvoiceNo"));
				lDocumentList.put(lSellerTaxInvoiceObj);
			}
		}
		
		LoggerUtility.printDebugLog(LOGGER, "Leaving getDocumentList lDocumentList:: %s", lDocumentList.toString());
		return lDocumentList;
	}

	private JSONObject getSellerTaxInvoiceJSONObj(final String pSellerTaxInvoicePath, final String pFileStoreBasePath,
			final String pNasStoreBasePath, final String pUnsignedPdfStorePath, final JSONObject pResponse)
			throws FileNotFoundException, JSONException, SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering getSellerTaxInvoiceJSONObj pSellerTaxInvoicePath:: %s pResponse:: %s", pSellerTaxInvoicePath, pResponse.toString());
		final File lSellerTaxInvoiceFile = new File(pSellerTaxInvoicePath);
		if (!lSellerTaxInvoiceFile.exists()) {
			throw new FileNotFoundException(String.format(LiteralConstants.FILE_NOT_FOUND, pSellerTaxInvoicePath));
		}
		String lDestinationPath;
		final JSONObject lSellerTaxInvoice = new JSONObject();
		if (pSellerTaxInvoicePath.contains(pFileStoreBasePath)) {
			lDestinationPath = pSellerTaxInvoicePath.replace(pFileStoreBasePath, "");
			lSellerTaxInvoice.put(LiteralConstants.RELATIVE_PATH,
					FilenameUtils.getFullPath(pSellerTaxInvoicePath).replace(pFileStoreBasePath, ""));
		} else {
			lDestinationPath = pSellerTaxInvoicePath.replace(pNasStoreBasePath, File.separator);
			lSellerTaxInvoice.put(LiteralConstants.RELATIVE_PATH,
					FilenameUtils.getFullPath(pSellerTaxInvoicePath).replace(pNasStoreBasePath, File.separator));
		}
		lDestinationPath = lDestinationPath.replace(File.separator + lSellerTaxInvoiceFile.getName(), File.separator);
		final boolean isCopied = FileUtility.copyFile(pSellerTaxInvoicePath, pUnsignedPdfStorePath + lDestinationPath);

		if (!isCopied) {
			pResponse.put("dest", pUnsignedPdfStorePath + lDestinationPath);
			pResponse.put("src", pSellerTaxInvoicePath);
			throw new SystemException(ErrorMessageConstants.COPY_FILE_ERR_MSG);
		}

		lSellerTaxInvoice.put(LiteralConstants.DOC_TITLE, "Seller-Tax-Invoice");
		lSellerTaxInvoice.put(LiteralConstants.FILE_NAME, lSellerTaxInvoiceFile.getName());

		LoggerUtility.printDebugLog(LOGGER, "Leaving getSellerTaxInvoiceJSONObj lSellerTaxInvoice:: %s", lSellerTaxInvoice.toString());
		return lSellerTaxInvoice;
	}

	private JSONObject getInvoiceDocumentJSONObj(final String pInvoiceDate, final String pShipmentNumber,
			final String pNasStoreBasePath, final String pNasPdfStoreagePath, final String pPdfStorePath, final String pFileStoreBasePath,
			final String pUnsignedPdfStorePath, final JSONObject pResponse)
			throws FileNotFoundException, JSONException, SystemException {
		final String lInvoiceDate = pInvoiceDate.split(" ")[0];
		final String[] lDateSplit = lInvoiceDate.split("-");
		final String lYear = lDateSplit[0];
		final int lMonth = Integer.parseInt(lDateSplit[1]);
		final int lDay = Integer.parseInt(lDateSplit[2]);
		final String lInvoiceDocumentPath = lYear + File.separator + lMonth + File.separator + lDay + File.separator;
		final String pdfNasStorepath = pNasStoreBasePath + lYear + pNasPdfStoreagePath;
		String lPdfFilePath = pdfNasStorepath + lInvoiceDocumentPath + pShipmentNumber + ".pdf";
		File lPdfFile = new File(lPdfFilePath);
		final boolean isNasFileExists = lPdfFile.exists();

		String lDestinationPath = "";

		if (isNasFileExists) {
			lDestinationPath = pdfNasStorepath.replace(pNasStoreBasePath, File.separator) + lInvoiceDocumentPath;
		} else {
			lPdfFilePath = pPdfStorePath + lInvoiceDocumentPath;
			lPdfFile = new File(lPdfFilePath);
			if (lPdfFile.exists()) {
				lDestinationPath = pPdfStorePath.replace(pFileStoreBasePath, "") + lInvoiceDocumentPath;
			}
		}

		if (lDestinationPath.isEmpty()) {
			throw new FileNotFoundException(String.format(LiteralConstants.FILE_NOT_FOUND, lPdfFilePath));
		}

		final boolean isCopied = FileUtility.copyFile(lPdfFilePath, pUnsignedPdfStorePath + lDestinationPath);

		if (!isCopied) {
			pResponse.put("dest", pUnsignedPdfStorePath + lDestinationPath);
			pResponse.put("src", lPdfFilePath);
			throw new SystemException(ErrorMessageConstants.COPY_FILE_ERR_MSG);
		}
		
		final JSONObject lInvoiceDocument = new JSONObject();
		lInvoiceDocument.put(LiteralConstants.RELATIVE_PATH, lDestinationPath + File.separator);
		lInvoiceDocument.put(LiteralConstants.DOC_TITLE, "GeM-Invoice");
		lInvoiceDocument.put(LiteralConstants.FILE_NAME, pShipmentNumber + ".pdf");
		lInvoiceDocument.put("docId", pShipmentNumber);
		return lInvoiceDocument;
	}

	private String generateResponseUrl(final String pRequestId, final String pTransactionId, final String pCount,
			final String pIsOldService, final String pSignatureMethod, final boolean pIsSystemTriggered) throws Exception {
		final StringBuilder lResponseURL = new StringBuilder(100);
		/* START changes for GEMFMT-2204 - Utility to resolve corrupt Invoice pdf cases of E-Sign/DSC */
		if(!pIsSystemTriggered) {
			lResponseURL.append(ConfigReader.getProperty("DIGITAL_SIGN_REDIRECTION_URL"));
		}else {
			lResponseURL.append(ConfigReader.getProperty("ESIGN_RESPONSE_BASE_URL"));
		}
		/* END changes for GEMFMT-2204 - Utility to resolve corrupt Invoice pdf cases of E-Sign/DSC */
		
		lResponseURL.append(EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(pTransactionId, FMT_SECRET_KEY)))
				.append("&requestId=")
				.append(EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(pRequestId, FMT_SECRET_KEY)))
				.append("&c=").append(EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(pCount, FMT_SECRET_KEY)))
				.append("&isOldService=")
				.append(EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(pIsOldService, FMT_SECRET_KEY)))
				.append("&signatureMethod=")
				.append(EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(pSignatureMethod, FMT_SECRET_KEY)));
		return lResponseURL.toString();
	}

	@Override
	public JSONObject getEsignedResponse(final String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getEsignedResponse : %s", pRequest);
		JSONObject lResponse = new JSONObject();
		String lTransactionId = "";
		String lRequestId = "";
		int lTryCount = 1;
		final JSONObject lInputJson = new JSONObject();
		try {
			final JSONObject lRequestJson = new JSONObject(pRequest);
			/* START changes for GEMFMT-2204 - Utility to resolve corrupt Invoice pdf cases of E-Sign/DSC */
			final boolean lIsSystemTriggered = lRequestJson.optString(LiteralConstants.INITIATOR).equalsIgnoreCase(LiteralConstants.MANUAL) ? false : true;
			/* END changes for GEMFMT-2204 - Utility to resolve corrupt Invoice pdf cases of E-Sign/DSC */
			lTransactionId = AESUtility.doDecrypt(
					EncryptionUtility.doBase64Decode(lRequestJson.getString(LiteralConstants.TRANSACTIONID)),
					FMT_SECRET_KEY);
			final String lEncryptRequestId = lRequestJson.getString(LiteralConstants.REQUESTID);
			lRequestId = AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(lEncryptRequestId),
					FMT_SECRET_KEY);
			final String count = lRequestJson.getString("c");
			final String lIsOldService = lRequestJson.getString(LiteralConstants.IS_OLD_SERVICE);
			final String lSignatureMethod = AESUtility.doDecrypt(
					EncryptionUtility.doBase64Decode(lRequestJson.optString(LiteralConstants.SIGNATURE_METHOD)),
					FMT_SECRET_KEY);
			lInputJson.put(LiteralConstants.AUTHTOKEN, ESIGN_AUTH_TOKEN);
			lInputJson.put(LiteralConstants.TRANSACTIONID, lTransactionId);
			lInputJson.put(LiteralConstants.REQUESTID, lRequestId);

			final int lCount = Integer
					.parseInt(AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(count), FMT_SECRET_KEY));
			final boolean isOldService = Boolean
					.parseBoolean(AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(lIsOldService), FMT_SECRET_KEY));

			final ClientResponse response = WebServiceUtil.getClientResponse(
					ConfigReader.getProperty("ESIGN_GET_ESIGN_RESPONSE_URL"), lInputJson.toString(),
					MediaType.APPLICATION_JSON);
			if (response.getStatus() == Status.OK.getStatusCode()) {
				lResponse = new JSONObject(response.getEntity(String.class));
				LoggerUtility.printDebugLog(LOGGER, "lResponseJSON : ESIGN_GET_ESIGN_RESPONSE_URL : %s",
						lResponse.toString());
				final String lStatus = lResponse.optString(LiteralConstants.STATUS, "");
				if (Integer.toString(LiteralConstants.ONE).equalsIgnoreCase(lStatus)) {
					final JSONArray lDocumentList = lResponse.optJSONArray(LiteralConstants.DOCUMENT_LIST);
					if (lDocumentList == null) {
						throw new SystemException(
								lResponse.optString(LiteralConstants.ERRMSG, WorkflowConstants.FAILURE));
					}
					if (lDocumentList.length() != lCount) {
						throw new SystemException("All Documents are not signed. Please try again.");
					}

					final String lFilePath = this.moveFilesAfterSigning(lDocumentList);

					String lMessage = "e-sign successfully done";
					String lMethod = LiteralConstants.ESIGN;
					if (LiteralConstants.DSC.equalsIgnoreCase(lSignatureMethod)) {
						lMessage = "DSC successfully done";
						lMethod = LiteralConstants.DSC;
					}
					lTryCount = lRequestJson.has(LiteralConstants.TRY_COUNT)? Integer.parseInt(lRequestJson.getString(LiteralConstants.TRY_COUNT)) : 1;
					updateEsignLog(lTransactionId, lRequestId, lInputJson.toString(), lResponse.toString(),
							LiteralConstants.SUCCESS, Integer.toString(lTryCount));

					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lMessage);
					if(lIsSystemTriggered) { /* Adding changes for GEMFMT-2204 - Utility to resolve corrupt Invoice pdf cases of E-Sign/DSC */
						if (isOldService) {
							updateServiceEsignFlag(lRequestId, lMethod, lFilePath);
						} else {
							updateEsignFlag(lRequestId, lMethod, lFilePath);
						}
					}

				} else if(Integer.toString(LiteralConstants.TWO).equalsIgnoreCase(lStatus)){
					/* START changes for GEMFMT-2204 - Utility to resolve corrupt Invoice pdf cases of E-Sign/DSC */
					String lSignStatus =  lIsSystemTriggered ? LiteralConstants.PENDING : LiteralConstants.FAILURE;
					updateEsignLog(lTransactionId, lRequestId, lInputJson.toString(), lResponse.toString(), lSignStatus, Integer.toString(lTryCount));
					/* END changes for GEMFMT-2204 - Utility to resolve corrupt Invoice pdf cases of E-Sign/DSC */
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lResponse.optString(LiteralConstants.ERRORMESSAGE));
				} else if(LiteralConstants.THREE.equalsIgnoreCase(lStatus)){
					updateEsignLog(lTransactionId, lRequestId, lInputJson.toString(), lResponse.toString(), LiteralConstants.CANCELLED, Integer.toString(lTryCount));
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lResponse.optString(LiteralConstants.ERRORMESSAGE));
				} else if(LiteralConstants.FOUR.equalsIgnoreCase(lStatus)){
					updateEsignLog(lTransactionId, lRequestId, lInputJson.toString(), lResponse.toString(), LiteralConstants.ABANDON, Integer.toString(lTryCount));
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, lResponse.optString(LiteralConstants.ERRORMESSAGE));
				} else {
					throw new SystemException(lResponse.optString(LiteralConstants.ERRMSG, WorkflowConstants.FAILURE));
				}
			} else {
				throw new SystemException(WorkflowConstants.FAILURE);
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getEsignedResponse : ", e);
			try {
				updateEsignLog(lTransactionId, lRequestId, lInputJson.toString(), lResponse.toString(),
						LiteralConstants.FAILURE, Integer.toString(lTryCount));
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException | SystemException | SQLException e1) {
				LOGGER.fatal("Exception in getEsignedResponse : ", e1);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving getEsignedResponse : lResponse : %s", lResponse.toString());
		return lResponse;
	}

	private String moveFilesAfterSigning(final JSONArray pDocumentList) throws SystemException {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering moveFilesAfterSigning pDocumentList::%s", pDocumentList.toString());
		final String lSignedPdfStorePath = ConfigReader.getProperty("SIGNED_PDF_STORE_PATH");
		final String lNasFileStoreBasePath = ConfigReader.getProperty("NAS_ESIGN_STORE_BASE_PATH");
		final String lUnsignedSuffix = ConfigReader.getProperty("UNSIGNED_SUFFIX");
		final String lSignedSuffix = ConfigReader.getProperty("SIGNED_SUFFIX");
		StringBuilder lSrcPath;
		StringBuilder lDestPath;
		String lFilePath = "";
		JSONObject lDoc;
		String lFileName;
		String lRelativePath;
		String lDocTitle;
		try {
			for (int i = 0; i < pDocumentList.length(); i++) {
				lDoc = pDocumentList.optJSONObject(i);
				lFileName = lDoc.getString(LiteralConstants.FILE_NAME);
				lRelativePath = lDoc.getString(LiteralConstants.RELATIVE_PATH);

				lSrcPath = new StringBuilder(lSignedPdfStorePath);
				lSrcPath.append(lRelativePath).append(lFileName);

				final File lSignedPdfFile = new File(lSrcPath.toString());
				if (!lSignedPdfFile.exists()) {
					throw new SystemException(String.format(LiteralConstants.FILE_NOT_FOUND, lSrcPath.toString()));
				}

				lDestPath = new StringBuilder(lNasFileStoreBasePath)
						.append(lDoc.getString(LiteralConstants.RELATIVE_PATH));
				lDocTitle = lDoc.optString(LiteralConstants.DOC_TITLE, "");
				if (lDocTitle.isEmpty()) {
					throw new SystemException("Invalid docTitle");
				} else {
					lFilePath = this.returnFilePath(lDocTitle, lFileName, lUnsignedSuffix, lSignedSuffix,
							lDestPath.toString(), lSrcPath.toString());
				}
			}
		} catch (SystemException | JSONException e) {
			throw new SystemException(e.getMessage());
		}

		return lFilePath;
	}

	private String returnFilePath(final String pDocTitle, final String pFileName, final String pUnsignedSuffix, final String pSignedSuffix,
			final String pDestPath, final String pSrcPath) throws SystemException {
		final Long lTimeStamp = new Date().getTime();
		String lFilePath = "";
		if ("GeM-Invoice".equalsIgnoreCase(pDocTitle)) {
			String lOldFileName = pFileName;
			final String extension = lOldFileName.substring(lOldFileName.lastIndexOf('.'));
			lOldFileName = lOldFileName.substring(0, lOldFileName.lastIndexOf(pSignedSuffix));

			final String lNewFileName = lOldFileName + pUnsignedSuffix + lTimeStamp + extension;

			renameFile(pDestPath, lOldFileName + extension, lNewFileName);
			final boolean isCopied = FileUtility.copyFile(pSrcPath, pDestPath);
			if (isCopied) {
				renameFile(pDestPath, pFileName, lOldFileName + extension);
			} else {
				renameFile(pDestPath, lNewFileName, lOldFileName);
				throw new SystemException(ErrorMessageConstants.COPY_FILE_ERR_MSG);
			}
		} else if ("Seller-Tax-Invoice".equalsIgnoreCase(pDocTitle)) {
			final boolean isCopied = FileUtility.copyFile(pSrcPath, pDestPath);
			if (!isCopied) {
				throw new SystemException(ErrorMessageConstants.COPY_FILE_ERR_MSG);
			}
			lFilePath = pDestPath + pFileName;
		} else {
			throw new SystemException("Invalid docTitle");
		}
		return lFilePath;
	}

	@Override
	public void updateEsignFlag(final String pShipmentNumber, final String pRefreance, final String pFilePath)
			throws SystemException {
		final LMDataAccessObject lDataAccessObj = new LMDataAccessObject();
		String additionalDetails;
		try {
			final String lShipmentQuery = QueryHelper.getQueryByName("select_additional_details_by_shipment_number");
			final List<HashMap<String, Object>> lDataList = lDataAccessObj.fetchValues(lShipmentQuery,
					Collections.singletonList(pShipmentNumber));
			final List<String> lListParamShipment = new ArrayList<>();
			String lInvoiceHashvalue = "";
			String lInvoiceDate = "";
			for (final HashMap<String, Object> lResultRow : lDataList) {
				if (lResultRow.get(LiteralConstants.ADDITIONAL_DETAILS) != null) {
					additionalDetails = lResultRow.get(LiteralConstants.ADDITIONAL_DETAILS).toString();
				} else {
					additionalDetails = "";
				}
				lInvoiceDate = lResultRow.get("invoiceDate").toString();

				if (!StringUtils.isEmpty(lInvoiceDate)) {
					lInvoiceHashvalue = this.getInvoicePath(pShipmentNumber, lInvoiceDate);
				}

				final JSONObject additionalDetailJson = JSONUtility.convertStringToJson(additionalDetails);
				additionalDetailJson.put(LiteralConstants.IS_ESIGN_DONE, this.getSignatureMethod(pRefreance));
				additionalDetails = additionalDetailJson.toString();
				lListParamShipment.clear();
				lListParamShipment.add(additionalDetails);
				final StringBuilder lUpdateQueryBuilder = new StringBuilder(200);
				lUpdateQueryBuilder.append("update `shipment` set additional_details = ? ");
				if (!pFilePath.isEmpty()) {
					lUpdateQueryBuilder
							.append(", seller_invoice_document_path = ?, seller_shipment_invoice_doc_name = ? ");
					lListParamShipment.add(pFilePath);
					lListParamShipment.add(pFilePath.substring(pFilePath.lastIndexOf('/') + 1));
				}
				lUpdateQueryBuilder.append("where shipment_number = ?");
				lListParamShipment.add(pShipmentNumber);

				int lStatus = lDataAccessObj.executeUpdate(lUpdateQueryBuilder.toString(), lListParamShipment);
				if (lStatus == 0) {
					throw new SystemException("317", "Error while updating shipment");
				}

				String lInput, lUrl, lAction,lPayload;
				JSONObject inputJson = null;
				JSONObject finalInputJson = null;
				final String lQuery = QueryHelper.getQueryByName("select_shipmentnotification_by_shipmentnumber");
				lListParamShipment.clear();
				lListParamShipment.add(pShipmentNumber);
				lListParamShipment.add("0");
				final List<HashMap<String, Object>> lShipmentNotificationList = lDataAccessObj.fetchValues(lQuery,
						lListParamShipment);

				if (lShipmentNotificationList == null) {
					throw new SystemException("328", "Error while updating service invoice notification");
				}
				for (final HashMap<String, Object> lResultShipment : lShipmentNotificationList) {
					lInput = lResultShipment.get("input") != null ? lResultShipment.get("input").toString() : "{}";

					inputJson = JSONUtility.convertStringToJson(lInput);
					if(inputJson.has("payload")) {
						lPayload= inputJson.getString("payload");
						inputJson = JSONUtility.convertStringToJson(lPayload);
						inputJson.put("gem_invoice_hash", lInvoiceHashvalue);
						finalInputJson=new JSONObject().put("payload", inputJson);
					}else {
						finalInputJson=new JSONObject().put("payload", new JSONObject().put("gem_invoice_hash", lInvoiceHashvalue));
					}
					lInput = finalInputJson.toString();
					lUrl = lResultShipment.get("url").toString();
					lAction = lResultShipment.get("action").toString();
					final String lQueryUpdateShipmentNotitfication = QueryHelper
							.getQueryByName("update_esign_flag_by_shipment_number_shipmentnotification");

					lListParamShipment.clear();
					lListParamShipment.add("1");
					lListParamShipment.add(lInput);
					lListParamShipment.add(pShipmentNumber);
					lListParamShipment.add(lUrl);
					lListParamShipment.add(lAction);

					lStatus = lDataAccessObj.executeUpdate(lQueryUpdateShipmentNotitfication, lListParamShipment);
					if (lStatus == 0) {
						throw new SystemException("328", "Error while updating shipment notification");
					}
				}

			}
		} catch (SystemException | JSONException | SQLException e) {
			throw new SystemException(String.format("Exception in updateEsignFlag:: %s", e.getMessage()));
		}
	}

	private String getSignatureMethod(final String pRefreance) {
		String lSignatureMethod;
		if (LiteralConstants.ESIGN.equalsIgnoreCase(pRefreance)) {
			lSignatureMethod = "E";
		} else if (LiteralConstants.DSC.equalsIgnoreCase(pRefreance)) {
			lSignatureMethod = "D";
		} else {
			lSignatureMethod = "O";
		}
		return lSignatureMethod;
	}

	private Boolean renameFile(final String pFilePath, final String pFileName, final String pNewFileName) {
		final File oldFile = new File(pFilePath + pFileName);
		final File newFile = new File(pFilePath + pNewFileName);
		return oldFile.renameTo(newFile);
	}

	@Override
	public JSONObject getEsignedStatus(final String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getEsignedStatus : %s", pRequest);
		JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lInputJson = new JSONObject(pRequest);
			lInputJson.put(LiteralConstants.AUTHTOKEN, ESIGN_AUTH_TOKEN);
			final ClientResponse response = WebServiceUtil.getClientResponse(ConfigReader.getProperty("ESIGN_GET_STATUS_URL"),
					lInputJson.toString(), MediaType.APPLICATION_JSON);
			if (response.getStatus() == Status.OK.getStatusCode()) {
				lResponse = new JSONObject(response.getEntity(String.class));
				final String lStatus = lResponse.optString(LiteralConstants.STATUS, "");
				if (Integer.toString(LiteralConstants.ONE).equalsIgnoreCase(lStatus)) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				} else if(Integer.toString(LiteralConstants.TWO).equalsIgnoreCase(lStatus)){
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.PENDING);
				} else if(LiteralConstants.THREE.equalsIgnoreCase(lStatus)){
					lResponse.put(WorkflowConstants.RESPONSE_CODE, LiteralConstants.CANCELLED);					
				} else if(LiteralConstants.FOUR.equalsIgnoreCase(lStatus)) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, LiteralConstants.ABANDON);					
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				}
				LoggerUtility.printDebugLog(LOGGER, "lResponseJSON : %s", lResponse.toString());
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
			}
		} catch (JSONException e) {
			LOGGER.fatal("Exception in getEsignedStatus : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getEsignedStatus : ", e1);
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving getEsignedStatus : lResponse : %s", lResponse);
		return lResponse;
	}

	@Override
	public void updateServiceEsignFlag(final String pBillingCycleNumber, final String pRefreance,
			final String pFilePath) throws SystemException {
		final LMDataAccessObject lDataAccessObj = new LMDataAccessObject();
		String additionalDetails = null;
		try {
			final String lServiceBillingCycleQuery = QueryHelper
					.getQueryByName("select_additional_details_by_billing_cycle_number");
			final List<HashMap<String, Object>> lDataList = lDataAccessObj.fetchValues(lServiceBillingCycleQuery,
					Collections.singletonList(pBillingCycleNumber));
			String lInvoiceDate = "";
			String lInvoiceHashvalue = "";
			if (lDataList != null && lDataList.get(0).get("invoice_date") != null) {
				lInvoiceDate = lDataList.get(0).get("invoice_date").toString();
			}
			if (!StringUtils.isEmpty(lInvoiceDate)) {
				lInvoiceHashvalue = this.getInvoicePath(pBillingCycleNumber, lInvoiceDate);
			}
			final List<String> lListParamShipment = new ArrayList<>();
			for (final HashMap<String, Object> lResultRow : lDataList) {
				if (lResultRow.get(LiteralConstants.ADDITIONAL_DETAILS) != null) {
					additionalDetails = lResultRow.get(LiteralConstants.ADDITIONAL_DETAILS).toString();
				} else {
					additionalDetails = "";
				}

				final JSONObject additionalDetailJson = JSONUtility.convertStringToJson(additionalDetails);
				additionalDetailJson.put(LiteralConstants.IS_ESIGN_DONE, this.getSignatureMethod(pRefreance));
				additionalDetails = additionalDetailJson.toString();
			}
			lListParamShipment.clear();
			lListParamShipment.add(additionalDetails);
			final StringBuilder lUpdateQueryBuilder = new StringBuilder(200);
			lUpdateQueryBuilder.append("update `service_billing_cycle` set additional_details = ? ");
			if (!pFilePath.isEmpty()) {
				lUpdateQueryBuilder.append(", seller_invoice_document_path = ?, seller_invoice_document_name = ? ");
				lListParamShipment.add(pFilePath);
				lListParamShipment.add(pFilePath.substring(pFilePath.lastIndexOf('/') + 1));
			}
			lUpdateQueryBuilder.append("where billing_cycle_id = ?");
			lListParamShipment.add(pBillingCycleNumber);
			int lStatus = lDataAccessObj.executeUpdate(lUpdateQueryBuilder.toString(), lListParamShipment);
			if (lStatus == 0) {
				throw new SystemException("317", "Error while updating service billing cycle");
			}

			String lInput, lUrl, lAction, lPayload;
			JSONObject inputJson = null;
			JSONObject finalInputJson = null;
			final String lQueryUpdateShipmentNotitfication = QueryHelper
					.getQueryByName("update_esign_flag_by_billing_cycle_number_service_invoice_notification");
			final String lQuery = QueryHelper.getQueryByName("select_service_invoice_notification_by_billing_cycle_id");
			lListParamShipment.clear();
			lListParamShipment.add(pBillingCycleNumber);
			lListParamShipment.add("0");
			final List<HashMap<String, Object>> lShipmentNotificationList = lDataAccessObj.fetchValues(lQuery,
					lListParamShipment);
			if (lShipmentNotificationList == null) {
				throw new SystemException("328", "Error while updating service invoice notification");
			}
			for (final HashMap<String, Object> lResultShipment : lShipmentNotificationList) {
				lInput = lResultShipment.get("input") != null ? lResultShipment.get("input").toString() : "{}";

				inputJson = JSONUtility.convertStringToJson(lInput);
				if(inputJson.has("payload")) {
					lPayload= inputJson.getString("payload");
					inputJson = JSONUtility.convertStringToJson(lPayload);
					inputJson.put("gem_invoice_hash", lInvoiceHashvalue);
					finalInputJson=new JSONObject().put("payload", inputJson);
				}else {
					finalInputJson=new JSONObject().put("payload", new JSONObject().put("gem_invoice_hash", lInvoiceHashvalue));
				}
				lInput = finalInputJson.toString();
				lUrl = lResultShipment.get("url").toString();
				lAction = lResultShipment.get("action").toString();

				lListParamShipment.clear();
				lListParamShipment.add("1");
				lListParamShipment.add(lInput);
				lListParamShipment.add(pBillingCycleNumber);
				lListParamShipment.add(lUrl);
				lListParamShipment.add(lAction);
				lStatus = lDataAccessObj.executeUpdate(lQueryUpdateShipmentNotitfication, lListParamShipment);
				if (lStatus == 0) {
					throw new SystemException("328", "Error while updating service invoice notification");
				}
			}
		} catch (SQLException | SystemException | JSONException e) {
			throw new SystemException(e.getMessage());
		}
	}

	private String generateResponseUrlOrderAcceptance(final String pTransactionId, final String pRequestId, final String pSignatureMethod) throws Exception {
		final StringBuilder lResponseURL = new StringBuilder(100);
		lResponseURL.append(ConfigReader.getProperty("ESIGN_RESPONSE_ORDER_ACCEPTANCE_BASE_URL"))
				.append(EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(pTransactionId, FMT_SECRET_KEY)))
				.append("&requestId=")
				.append(EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(pRequestId, FMT_SECRET_KEY)))
				.append("&signatureMethod=")
				.append(EncryptionUtility.doBase64Encode(AESUtility.doEncrypt(pSignatureMethod, FMT_SECRET_KEY)));
		return lResponseURL.toString();
	}

	@Override
	public JSONObject eSignRequestOrderAcceptance(final String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in eSignRequestOrderAcceptance : %s", pRequest);
		JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lInputJson = new JSONObject(pRequest);

			final Long lTimeStamp = new Date().getTime();
			final String lOrderNumber = lInputJson.getString(LiteralConstants.CONTRACT_NUMBER);
			final String lSignatureMethod = lInputJson.optString(LiteralConstants.SIGNATURE_METHOD, LiteralConstants.ESIGN);
			final String lUserTicket =lInputJson.optString("userToken");
			lInputJson.put("redirectingUrl",
					generateResponseUrlOrderAcceptance(lTimeStamp.toString(), lOrderNumber, lSignatureMethod));
			lInputJson.put(LiteralConstants.IS_SELLER, true);
			if("DSC".equalsIgnoreCase(lSignatureMethod)) { //GEMFMT-2047 for DSC
				lInputJson.put(LiteralConstants.USER_TICKET, lUserTicket);
			}else {
				lInputJson.put(LiteralConstants.USER_TICKET, new OrderServiceImpl().getUserTicket());	
			}
			
			lInputJson.put(LiteralConstants.TRANSACTIONID, lTimeStamp.toString());
			lInputJson.put(LiteralConstants.REQUESTID, lOrderNumber);
			lInputJson.put(LiteralConstants.ORDER_ID_1, lOrderNumber);
			lInputJson.put(LiteralConstants.SIGNATURE_METHOD, lSignatureMethod);

			final ClientResponse response = WebServiceUtil.getClientResponse(
					ConfigReader.getProperty("ESIGN_REQUEST_CONTRACT_URL"), lInputJson.toString(),
					MediaType.APPLICATION_JSON);
			if (response.getStatus() == Status.OK.getStatusCode()) {
				lResponse = new JSONObject(response.getEntity(String.class));
				LoggerUtility.printDebugLog(LOGGER, "eSignRequestOrderAcceptance lResponseJSON : %s",
						lResponse.toString());
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in eSignRequestOrderAcceptance : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in eSignRequestOrderAcceptance : ", e1);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving eSignRequestOrderAcceptance : lResponse : %s", lResponse);
		return lResponse;
	}

	@Override
	public JSONObject getEsignedResponseOrderAcceptance(final String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getEsignedResponseOrderAcceptance : %s", pRequest);
		JSONObject lResponse = new JSONObject();
		try {
			final JSONObject lRequestJson = new JSONObject(pRequest);
			final String transactionId = lRequestJson.getString(LiteralConstants.TRANSACTIONID);
			final String requestId = lRequestJson.getString(LiteralConstants.REQUESTID);
			final String orderId = lRequestJson.getString(LiteralConstants.ORDER_ID_1);
			final String lSignatureMethod = AESUtility.doDecrypt(
					EncryptionUtility.doBase64Decode(lRequestJson.optString(LiteralConstants.SIGNATURE_METHOD)),
					FMT_SECRET_KEY);

			final JSONObject lInputJson = new JSONObject();
			lInputJson.put(LiteralConstants.TRANSACTIONID,
					AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(transactionId), FMT_SECRET_KEY));
			lInputJson.put(LiteralConstants.REQUESTID,
					AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(requestId), FMT_SECRET_KEY));
			lInputJson.put(LiteralConstants.ORDER_ID_1, AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(orderId), FMT_SECRET_KEY));
			lInputJson.put(LiteralConstants.IS_SELLER, true);

			final ClientResponse response = WebServiceUtil.getClientResponse(
					ConfigReader.getProperty("ESIGN_CONTRACT_RESPONSE_URL"), lInputJson.toString(),
					MediaType.APPLICATION_JSON);
			if (response.getStatus() == Status.OK.getStatusCode()) {
				lResponse = new JSONObject(response.getEntity(String.class));
				LoggerUtility.printDebugLog(LOGGER, "lResponseJSON : getEsignedResponseOrderAcceptance : %s",
						lResponse.toString());
				if (lResponse.optString(LiteralConstants.STATUS) != null
						&& lResponse.optString(LiteralConstants.STATUS).equals("1")) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
							LiteralConstants.DSC.equalsIgnoreCase(lSignatureMethod) ? "DSC successfully done"
									: "e-sign successfully done");

					final IOrderService lIOrderService = new OrderServiceImpl();
					final Order lOrder = new Order();
					lOrder.setNumber(
							"GEMC-" + AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(orderId), FMT_SECRET_KEY));
					lOrder.setAcceptanceDate(new Date());
					lOrder.setIsEsignDone(StringUtils.isNotBlank(lSignatureMethod)
							&& LiteralConstants.DSC.equalsIgnoreCase(lSignatureMethod) ? "D" : "E");
					lResponse = lIOrderService.acceptOrder(lOrder);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
							lResponse.optString(LiteralConstants.ERRMSG, WorkflowConstants.FAILURE));
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
			}
		} catch (Exception e) {
			LOGGER.fatal("Exception in getEsignedResponseOrderAcceptance : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in getEsignedResponseOrderAcceptance : ", e1);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving getEsignedResponseOrderAcceptance : lResponse : %s", lResponse);
		return lResponse;
	}

	private void insertEsignLog(final String pRequestId, final String pTransactionId, final String pInputJSON,
			final String pOutput, final String pRedirectionUrl, final String pMethod)
			throws SystemException, SQLException {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering insertEsignLog pTransactionId:: %s  pRequestId:: %s  pInputJSON:: %s  pRedirectionUrl:: %s  pMethod:: %s",
				pTransactionId, pRequestId, pInputJSON, pRedirectionUrl, pMethod);
		final String lInsertQuery = QueryHelper.getQueryByName("insert_into_esign_transaction_log");
		final LMDataAccessObject lDataAccessObj = new LMDataAccessObject();
		final List<String> lInputParam = new ArrayList<>();
		lInputParam.add(pTransactionId);
		lInputParam.add(pRequestId);
		lInputParam.add(pInputJSON);
		lInputParam.add(pOutput);
		lInputParam.add(pRedirectionUrl);
		lInputParam.add(pMethod);
		lInputParam.add(LiteralConstants.PENDING);
		final int lResult = lDataAccessObj.executeUpdate(lInsertQuery, lInputParam);
		if (lResult == 0) {
			throw new SystemException("Exception while inserting esign logs");
		}
	}

	public void updateEsignLog(final String pTransactionId, final String pRequestId, final String pInputJSON,
			final String pOutput, final String pStatus, final String pTryCount) throws SystemException, SQLException {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering updateEsignLog pTransactionId:: %s  pRequestId:: %s  pInputJSON:: %s  pOutput:: %s ",
				pTransactionId, pRequestId, pInputJSON, pOutput);
		final LocalDate lCurrentDate = LocalDate.now();
		final LocalDate lEsignCutOff = StringUtils
				.getDateFromString(ConfigReader.getProperty("ESIGN_LOG_CUTOFF_DATE")).toInstant()
				.atZone(ZoneId.systemDefault()).toLocalDate();
		 if(lCurrentDate.isEqual(lEsignCutOff) || lCurrentDate.isAfter(lEsignCutOff)) {
			 final String lUpdateQuery = QueryHelper.getQueryByName("update_esign_transaction_log");
			 final LMDataAccessObject lDataAccessObj = new LMDataAccessObject();
			 final List<String> lInputParam = new ArrayList<>();
			 lInputParam.add(pInputJSON);
			 lInputParam.add(pOutput);
			 lInputParam.add(pStatus);
			 lInputParam.add(pTryCount);
			 lInputParam.add(pTransactionId);
			 lInputParam.add(pRequestId);
			 
			 final int lResult = lDataAccessObj.executeUpdate(lUpdateQuery, lInputParam);
			 if (lResult == 0) {
				 throw new SystemException("Exception while updating esign logs");
			 }
		 }
		
	}
	
	public JSONObject validatePdf(final String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering validatePdf pRequest :: %s", pRequest);
		JSONObject lResponse = new JSONObject();
		String lIsValid = LiteralConstants.STR_ZERO;
		String lIsDeleted = LiteralConstants.STR_ZERO;
		try {
			final JSONObject lRequestJson = new JSONObject(pRequest);
			final String lFilepath = lRequestJson.getString("filepath");
 			final String lNasStoreBasePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
			final String lFileStoreBasePath = ConfigReader.getProperty("FILE_STORE_BASE_PATH");
			final String lUnsignedPdfStorePath = ConfigReader.getProperty("UNSIGNED_PDF_STORE_PATH");
			final String lEsignRequestURL = ConfigReader.getProperty("ESIGN_PDF_VALIDATION_URL");
	        final JSONObject lSellerTaxInvoiceObj = this.getSellerTaxInvoiceJSONObj(lFilepath,
					lFileStoreBasePath, lNasStoreBasePath, lUnsignedPdfStorePath, lResponse);
	        
			String lFileName = lSellerTaxInvoiceObj.getString(LiteralConstants.FILE_NAME);
			String lFilePath = lSellerTaxInvoiceObj.getString(LiteralConstants.RELATIVE_PATH);
			String lExceptionMsg = null;

			final JSONArray lJsonArray = new JSONArray();
			lJsonArray.put(lSellerTaxInvoiceObj);
	        final JSONObject lClientRequest = new JSONObject();
	        lClientRequest.put(LiteralConstants.AUTHTOKEN, ESIGN_AUTH_TOKEN);
	        lClientRequest.put(LiteralConstants.DOCUMENT_LIST, lJsonArray);
	        
	        final ClientResponse lClientResponse = WebServiceUtil.getClientResponse(lEsignRequestURL, lClientRequest.toString(),
					MediaType.APPLICATION_JSON);
	        JSONArray lClientResponseJsonArray = new JSONArray(lClientResponse.getEntity(String.class));
	        JSONObject lClientResponseJsonObj = lClientResponseJsonArray.getJSONObject(0);
			if(lClientResponseJsonObj.has(LiteralConstants.FILE_NAME) && lClientResponseJsonObj.has(LiteralConstants.STATUS)) {
				lResponse = new JSONObject();
				if(LiteralConstants.ONE == lClientResponseJsonObj.optInt(LiteralConstants.STATUS)) {
					lResponse.put(LiteralConstants.STATUS, true);
					lIsValid = LiteralConstants.STR_ONE;
				} else {
					lResponse.put(LiteralConstants.STATUS, false);
					final String lUnSignedPdfPath = lUnsignedPdfStorePath + lSellerTaxInvoiceObj.getString(LiteralConstants.RELATIVE_PATH) + lSellerTaxInvoiceObj.getString(LiteralConstants.FILE_NAME);
					try {
						if(FileUtility.deleteFile(lFilepath) && FileUtility.deleteFile(lUnSignedPdfPath)) {
							lIsDeleted = LiteralConstants.STR_ONE;
						}
					}catch(SystemException ex) {
						LOGGER.fatal("Exception in deleteFile : ", ex);
						lExceptionMsg = ex.toString();
					}
				}
			} else {
				lResponse.put(LiteralConstants.STATUS, false);
			}
			this.insertPdfValidationRecord(lFileName, lFilePath, lIsValid, lIsDeleted, lExceptionMsg);
			lResponse.put("isFileCopied", true);
			
		} catch(SystemException | SQLException | JSONException | FileNotFoundException e) {
			LOGGER.fatal("Exception in validatePdf : ", e);
			try {
				if(lResponse.has("src") && lResponse.has("dest")) {
					lResponse.put("isFileCopied", false);
				}
				lResponse.put(LiteralConstants.STATUS, false);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in validatePdf : ", e1);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving validatePdf lResponse :: %s", lResponse);
		return lResponse;
	}
	
	private void insertPdfValidationRecord(final String pFilename, final String pFilepath, final String pIsValid, final String pIsDeleted, final String pExceptionMsg)
			throws SystemException, SQLException {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering insertFileRecordToDB pFilename:: %s  pFilepath:: %s  isValid:: %s  isDeleted:: %s",
				pFilename, pFilepath, pIsValid, pIsDeleted);
		final String lInsertQuery = QueryHelper.getQueryByName("insert_esign_pdf_validation_history");
		final LMDataAccessObject lDataAccessObj = new LMDataAccessObject();
		final List<String> lInputParam = new ArrayList<>();
		lInputParam.add(pFilename);
		lInputParam.add(pFilepath);
		lInputParam.add(pIsValid);
		lInputParam.add(pIsDeleted);
		lInputParam.add(pExceptionMsg);
		final int lResult = lDataAccessObj.executeUpdate(lInsertQuery, lInputParam);
		if (lResult == 0) {
			throw new SystemException("Exception while inserting file records");
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving insertFileRecordToDB");
	}
	
	/* START changes for GEMFMT-2204 - Utility to resolve corrupt Invoice pdf cases of E-Sign/DSC */
	/**
	 * Method to validate and map the input request for digital sign request in case of manual trigger.
	 */
	public JSONObject digitalSignRequestRedirection(
			String pSignInput
			) throws JSONException, SystemException {
		
		JSONObject lResponse = null;
		 
		String lSignInput = new String(EncryptionUtility.doBase64Decode(pSignInput));
		JSONObject lInputJson = new JSONObject(lSignInput);
		String lShipmentNumber = lInputJson.optString(LiteralConstants.TRANSACTIONID, null);
		
		if (StringUtils.isNotBlank(lShipmentNumber)) {
			lInputJson.put(LiteralConstants.INITIATOR, LiteralConstants.MANUAL);
			lInputJson.put(LiteralConstants.IS_OLD_SERVICE, lInputJson.optBoolean(LiteralConstants.IS_OLD_SERVICE, false));
			lResponse = this.eSignRequest(lInputJson.toString());
		} else {
			throw new SystemException(ErrorMessageConstants.INVALID_REQUEST);
		}
		return lResponse;
	}
	
	/**
	 * Method to map the input request into JSON object for digital sign response in case of manual trigger.
	 */
	public JSONObject digitalSignResponseRedirection(
			String pSignInput
			) throws JSONException {

		JSONObject lInputJson = new JSONObject();
		JSONObject lResponse = null;
		
		if(pSignInput.contains("&")) {
			String[] inputParams = pSignInput.split("&");
			for (String inputParam : inputParams) {
				if(inputParam.contains("=")) {
					String[] inputs = inputParam.split("=");
					lInputJson.put(inputs[0], inputs[1]);
				}
			}
		}
		lResponse = this.getEsignedResponse(lInputJson.toString());
		return lResponse;
	}
	/* END changes for GEMFMT-2204 - Utility to resolve corrupt Invoice pdf cases of E-Sign/DSC */
	
	private String getInvoicePath(String shipmentNumber, String invoiceDate) {

		LoggerUtility.printDebugLog(LOGGER, "Enter method getInvoicePath :: %s", shipmentNumber);
		String hash = "";
		try {
			String lNasPdfStorePath = ConfigReader.getProperty("naspdfstorepath");
			String lNasFileStoreBasePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
			String lPdfStorePath = ConfigReader.getProperty("pdfstorepath");
			Date lInvoiceDate = new SimpleDateFormat("yyyy-MM-dd").parse(invoiceDate);
			Calendar calendar = new GregorianCalendar();
			calendar.setTime(lInvoiceDate);

			String lYear = String.valueOf(calendar.get(Calendar.YEAR));
			String lMonth = String.valueOf(calendar.get(Calendar.MONTH) + 1);
			String lDay = String.valueOf(calendar.get(Calendar.DAY_OF_MONTH));

			String lNasPdfFilePath = lNasFileStoreBasePath + lYear + lNasPdfStorePath + lYear + File.separator + lMonth
					+ File.separator + lDay + File.separator + shipmentNumber + ".pdf";

			File lNasPdfFile = new File(lNasPdfFilePath);
			if (lNasPdfFile.exists() && lNasPdfFile.length() != 0) {
				hash = EncryptionUtility.getSha256HashFromFilePath(lNasPdfFilePath);
				return hash;
			} else {
				String lPdfFilePath = lPdfStorePath + lYear + File.separator + lMonth + File.separator + lDay
						+ File.separator + shipmentNumber + ".pdf";
				File lPdfFile = new File(lPdfFilePath);
				if (lPdfFile.exists() && lPdfFile.length() != 0) {
					hash = EncryptionUtility.getSha256HashFromFilePath(lPdfFilePath);
					return hash;
				} else {
					return "";
				}

			}
		} catch (Exception e) {
			LOGGER.fatal("Exception while getInvoicePath::: ", e);
		}
		return hash;

	}
	
	
}
