/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.service;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

import javax.ws.rs.core.MediaType;

import org.apache.commons.io.FilenameUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.entities.Order;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IEsignService;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.tools.AESUtility;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.EncryptionUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;
import com.polaris.tools.WebServiceUtil;
import com.sun.jersey.api.client.ClientResponse;
import com.sun.jersey.api.client.ClientResponse.Status;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class EsignServiceImpl implements IEsignService {
	private static final Logger logger = LogManager.getLogger();

	@Override
	public JSONObject eSignRequest(String pRequest) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getEsignedResponse : " + pRequest);
		}
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lInputJson = new JSONObject(pRequest);
			String editInvoice = lInputJson.optString("editInvoice", "N");
			String lAuthToken = ConfigReader.getProperty("eSignFMTAuthToken");
			boolean isOldService = lInputJson.getBoolean("isOldService");
			String pdfStorePath = ConfigReader.getProperty("pdfstorepath");
			String lPdfstorepath = ConfigReader.getProperty("naspdfstorepath");
			String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
	//		int lYear = Calendar.getInstance().get(Calendar.YEAR);
				
			String unsignedPdfStorePath = ConfigReader.getProperty("UNSIGNED_PDF_STORE_PATH");
			String fileStoreBasePath = ConfigReader.getProperty("FILE_STORE_BASE_PATH");
			int lCount = 0;
			Long lTimeStamp = new Date().getTime();

			lInputJson.put("authToken", lAuthToken);
			lInputJson.put("requestId", lTimeStamp.toString());
			lInputJson.remove("editInvoice");

			String lShipmentNumber = lInputJson.getString("transactionId");
			String shipmentQuery = QueryHelper.getQueryByName("select_shipment_by_shipment_number");
			if (isOldService)
				shipmentQuery = QueryHelper.getQueryByName("select_service_billing_data_by_billing_cycle_id");

			JSONArray lDocumentList = new JSONArray();
			LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
			List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(shipmentQuery,
					Collections.singletonList(lShipmentNumber));

			for (HashMap<String, Object> lResultRow : lDataList) {
				String lInvoiceDate = lResultRow.get("invoiceDate").toString();
				lInvoiceDate = lInvoiceDate.split(" ")[0];
				String[] lDateSplit = lInvoiceDate.split("-");
				String year = lDateSplit[0];
				int month = Integer.parseInt(lDateSplit[1]);
				int day = Integer.parseInt(lDateSplit[2]);
				String pdfNasStorepath = basePath+year+lPdfstorepath;
				
				if (isOldService) {
					pdfStorePath = ConfigReader.getProperty("ServiceInvoiceFilePath");
					 lPdfstorepath = ConfigReader.getProperty("nasServiceInvoiceFilePath");
					 pdfNasStorepath = basePath+year+lPdfstorepath;
				}

				String pdfFilePath = pdfStorePath + year + File.separator + month + File.separator + day
						+ File.separator + lShipmentNumber + ".pdf";
				String pdfNasFilePath = pdfNasStorepath + year + File.separator + month + File.separator + day
						+ File.separator + lShipmentNumber + ".pdf";
				File lPdfFile = new File(pdfFilePath);
				boolean isFileExists = lPdfFile.exists();
				//nas
				File lNasPdfFile = new File(pdfNasFilePath);
				boolean isNasFileExists = lNasPdfFile.exists();
				String destinationPath = pdfStorePath.replace(fileStoreBasePath, "") + year + File.separator + month
						+ File.separator + day;
				String destinationNasPath = pdfNasStorepath.replace(basePath, File.separator) + year + File.separator + month
						+ File.separator + day;
				Boolean isCopied = false;
				if(isFileExists) {
					 isCopied = copyFile(pdfFilePath, unsignedPdfStorePath + destinationPath);
				}else if(isNasFileExists) {
					isCopied = copyFile(pdfNasFilePath, unsignedPdfStorePath + destinationNasPath);
				}
				if (!isCopied) {
					throw new Exception("Error While copying file");
				}

				JSONObject lInvoiceDocument = new JSONObject();
				if(isFileExists) {
					lInvoiceDocument.put("relativePath", destinationPath + File.separator);
				}else if(isNasFileExists) {
					lInvoiceDocument.put("relativePath", destinationNasPath + File.separator);
				}				
				lInvoiceDocument.put("docTitle", "GeM-Invoice");
				lInvoiceDocument.put("fileName", lShipmentNumber + ".pdf");
				lInvoiceDocument.put("docId", lShipmentNumber);

				lDocumentList.put(lInvoiceDocument);
				lCount++;
				if ("N".equalsIgnoreCase(editInvoice)) {
					String lSellerTaxInvoicePath = lResultRow.get("seller_invoice_document_path").toString();
					File lSellerTaxInvoiceFile = new File(lSellerTaxInvoicePath);
					if(lSellerTaxInvoicePath.contains(fileStoreBasePath)) {
					destinationPath = lSellerTaxInvoicePath.replace(fileStoreBasePath, "")
							.replace(File.separator + lSellerTaxInvoiceFile.getName(), File.separator);
					}
					else
					destinationPath = lSellerTaxInvoicePath.replace(basePath, File.separator)
							.replace(File.separator + lSellerTaxInvoiceFile.getName(), File.separator);
					isCopied = copyFile(lSellerTaxInvoicePath, unsignedPdfStorePath + destinationPath);

					if (!isCopied) {
						throw new Exception("Error While copying file");
					}

					JSONObject lSellerTaxInvoice = new JSONObject();
					if(isFileExists) {
						lSellerTaxInvoice.put("relativePath",
								FilenameUtils.getFullPath(lSellerTaxInvoicePath).replace(fileStoreBasePath, ""));
					}else if(isNasFileExists) {
						lSellerTaxInvoice.put("relativePath",
								FilenameUtils.getFullPath(lSellerTaxInvoicePath).replace(basePath, File.separator));
					}	
					lSellerTaxInvoice.put("docTitle", "Seller-Tax-Invoice");
					lSellerTaxInvoice.put("fileName", lSellerTaxInvoiceFile.getName());
					lSellerTaxInvoice.put("docId", lResultRow.get("sellerInvoiceNo"));

					lDocumentList.put(lSellerTaxInvoice);
					lCount++;
				}
			}
			String lSignatureMethod = lInputJson.optString("signatureMethod","esign");
			lInputJson.put("documentList", lDocumentList);
			lInputJson.put("esignResponseUrl", generateResponseUrl(lShipmentNumber, lTimeStamp.toString(),
					String.valueOf(lCount), String.valueOf(isOldService), lSignatureMethod));
			lInputJson.put("userTicket", new OrderServiceImpl().getUserTicket());
			lInputJson.put("signatureMethod", lSignatureMethod);
			lInputJson.put("isSeller", true);

			ClientResponse response = WebServiceUtil.getClientResponse(ConfigReader.getProperty("ESIGN_REQUEST_URL"),
					lInputJson.toString(), MediaType.APPLICATION_JSON);
			lResponse = new JSONObject(response.getEntity(String.class));
			if (logger.isDebugEnabled())
				logger.debug("lResponseJSON : " + lResponse.toString());
			if (response.getStatus() == Status.OK.getStatusCode()) {
				String lEncryptedRedirectUrl = lResponse.getString("redirectUrl");
				lResponse.put("redirectUrl",
						AESUtility.eSignDecryption(lEncryptedRedirectUrl, ConfigReader.getProperty("ESIGN_URL_KEY")));
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
			}
		} catch (Exception e) {
			logger.fatal("Exception in getEsignedResponse : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in getEsignedResponse : ", e1);
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving getEsignedResponse : lResponse : " + lResponse);
		}
		return lResponse;
	}

	private String generateResponseUrl(String pShipmentNumber, String pRequestId, String pCount, String pIsOldService,
			String pSignatureMethod) {
		StringBuilder lResponseURL = new StringBuilder();
		lResponseURL.append(ConfigReader.getProperty("ESIGN_RESPONSE_BASE_URL"));
		lResponseURL.append(EncryptionUtility
				.doBase64Encode(AESUtility.doEncrypt(pShipmentNumber, ConfigReader.getProperty("FMT_SECRET_KEY"))));
		lResponseURL.append("&requestId=");
		lResponseURL.append(EncryptionUtility
				.doBase64Encode(AESUtility.doEncrypt(pRequestId, ConfigReader.getProperty("FMT_SECRET_KEY"))));
		lResponseURL.append("&c=");
		lResponseURL.append(EncryptionUtility
				.doBase64Encode(AESUtility.doEncrypt(pCount, ConfigReader.getProperty("FMT_SECRET_KEY"))));
		lResponseURL.append("&isOldService=");
		lResponseURL.append(EncryptionUtility
				.doBase64Encode(AESUtility.doEncrypt(pIsOldService, ConfigReader.getProperty("FMT_SECRET_KEY"))));
		lResponseURL.append("&signatureMethod=");
		lResponseURL.append(EncryptionUtility
				.doBase64Encode(AESUtility.doEncrypt(pSignatureMethod, ConfigReader.getProperty("FMT_SECRET_KEY"))));
		return lResponseURL.toString();
	}

	private Boolean copyFile(String pSrcPath, String pDstPath) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in copyFile : pSrcPath : " + pSrcPath + " : pDstPath :" + pDstPath);
		Path src = Paths.get(pSrcPath);
		File srcFile = new File(pSrcPath);
		Path dest = Paths.get(pDstPath);

		try {
			if (!Files.exists(dest)) {
				Files.createDirectories(dest);
			}
			dest = Paths.get(dest.toString() + File.separator + srcFile.getName());
			Files.copy(src, dest, StandardCopyOption.REPLACE_EXISTING);
		} catch (Exception e) {
			logger.fatal("Exception while copying file : ", e);
			return false;
		}
		if (logger.isDebugEnabled())
			logger.debug("Leaving copyFile");
		return true;
	}

	@Override
	public JSONObject getEsignedResponse(String pRequest) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getEsignedResponse : " + pRequest);
		}
		JSONObject lResponse = new JSONObject();
		try {
			String lAuthToken = ConfigReader.getProperty("eSignFMTAuthToken");
			String signedPdfStorePath = ConfigReader.getProperty("SIGNED_PDF_STORE_PATH");
			String unsignedSuffix = ConfigReader.getProperty("UNSIGNED_SUFFIX");
			String signedSuffix = ConfigReader.getProperty("SIGNED_SUFFIX");
			String fileStoreBasePath = ConfigReader.getProperty("FILE_STORE_BASE_PATH");
			String nasFileStoreBasePath = ConfigReader.getProperty("NAS_ESIGN_STORE_BASE_PATH");
			Long lTimeStamp = new Date().getTime();

			JSONObject lRequestJson = new JSONObject(pRequest);
			String transactionId = lRequestJson.getString("transactionId");
			String requestId = lRequestJson.getString("requestId");
			String count = lRequestJson.getString("c");
			String isOldService = lRequestJson.getString("isOldService");
			String lSignatureMethod = AESUtility.doDecrypt(
					EncryptionUtility.doBase64Decode(lRequestJson.optString("signatureMethod")),
					ConfigReader.getProperty("FMT_SECRET_KEY"));
			JSONObject lInputJson = new JSONObject();
			lInputJson.put("authToken", lAuthToken);
			lInputJson.put("transactionId", AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(transactionId),
					ConfigReader.getProperty("FMT_SECRET_KEY")));
			lInputJson.put("requestId", AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(requestId),
					ConfigReader.getProperty("FMT_SECRET_KEY")));

			int lCount = Integer.parseInt(AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(count),
					ConfigReader.getProperty("FMT_SECRET_KEY")));
			boolean lIsOldService = Boolean.parseBoolean(AESUtility.doDecrypt(
					EncryptionUtility.doBase64Decode(isOldService), ConfigReader.getProperty("FMT_SECRET_KEY")));

			ClientResponse response = WebServiceUtil.getClientResponse(
					ConfigReader.getProperty("ESIGN_GET_ESIGN_RESPONSE_URL"), lInputJson.toString(),
					MediaType.APPLICATION_JSON);
			if (response.getStatus() == Status.OK.getStatusCode()) {
				lResponse = new JSONObject(response.getEntity(String.class));
				logger.debug("lResponseJSON : ESIGN_GET_ESIGN_RESPONSE_URL : " + lResponse.toString());
				if (lResponse.optString("status") != null && lResponse.optString("status").equals("1")) {
					JSONArray lDocumentList = lResponse.optJSONArray("documentList");
					if (lDocumentList.length() != lCount) {
						throw new Exception("All Documents are not signed. Please try again.");
					}
					if (lDocumentList != null) {
						// update
						StringBuilder lSrcPath, lDestPath,lDestNasPath;
						for (int i = 0; i < lDocumentList.length(); i++) {
							JSONObject lDoc = lDocumentList.optJSONObject(i);
							String lFileName = lDoc.getString("fileName");
							lSrcPath = new StringBuilder();
							lSrcPath.append(signedPdfStorePath);
							lSrcPath.append(lDoc.getString("relativePath"));
							lSrcPath.append(lFileName);

							String lOldFileName = lFileName;
							String extension = lOldFileName.substring(lOldFileName.lastIndexOf("."));
							lOldFileName = lOldFileName.substring(0, lOldFileName.lastIndexOf(signedSuffix));

							lDestPath = new StringBuilder();
							lDestPath.append(fileStoreBasePath);
							lDestPath.append(lDoc.getString("relativePath"));
							File lPdfFile = new File(lDestPath.toString());
							boolean isFileExists = lPdfFile.exists();
							
							//Nas changes 
							lDestNasPath = new StringBuilder();
							lDestNasPath.append(nasFileStoreBasePath);
							lDestNasPath.append(lDoc.getString("relativePath"));
							File lPdfNasFile = new File(lDestNasPath.toString());
							boolean isFileNasExists = lPdfNasFile.exists();
							boolean isNas = false;
							if(isFileExists) {
								isNas = false;
							}else if(isFileNasExists) {
								isNas = true;
							}
													
							String lNewFileName = lOldFileName + unsignedSuffix + lTimeStamp + extension;
							if(!isNas)
							renameFile(lDestPath.toString(), lOldFileName + extension, lNewFileName);
							else
								renameFile(lDestNasPath.toString(), lOldFileName + extension, lNewFileName);
							Boolean isCopied = false;
							if(!isNas)
									isCopied = copyFile(lSrcPath.toString(), lDestPath.toString());
								else
									 isCopied = copyFile(lSrcPath.toString(), lDestNasPath.toString());
							
							if (!isCopied) {
								if(!isNas)
									renameFile(lDestPath.toString(), lNewFileName, lOldFileName);
									else
										renameFile(lDestNasPath.toString(), lNewFileName, lOldFileName);							
								throw new Exception("Error While copying file");
							} else {
								if(!isNas)
									renameFile(lDestPath.toString(), lFileName, lOldFileName + extension);
									else
										renameFile(lDestNasPath.toString(), lFileName, lOldFileName + extension);
							}
						}
						if (lSignatureMethod.equalsIgnoreCase("DSC")) {
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "DSC successfully done");
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						} else {
							lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "e-sign successfully done");
							lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
						}
						if (lIsOldService) {
							if (lSignatureMethod.equalsIgnoreCase("DSC"))
								updateServiceEsignFlag(lInputJson.getString("transactionId"), "DSC");
							else
								updateServiceEsignFlag(lInputJson.getString("transactionId"), "eSign");
						} else {
							if (lSignatureMethod.equalsIgnoreCase("DSC"))
								updateEsignFlag(lInputJson.getString("transactionId"), "DSC");
							else
								updateEsignFlag(lInputJson.getString("transactionId"), "eSign");
						}
					}
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
							lResponse.optString("errMsg", WorkflowConstants.FAILURE));
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
			}
		} catch (Exception e) {
			logger.fatal("Exception in getEsignedResponse : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in getEsignedResponse : ", e1);
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving getEsignedResponse : lResponse : " + lResponse);
		}
		return lResponse;
	}

	@Override
	public void updateEsignFlag(String pShipmentNumber, String pRefreance) throws Exception {
		String lShipmentQuery = QueryHelper.getQueryByName("select_additional_details_by_shipment_number");

		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lShipmentQuery,
				Collections.singletonList(pShipmentNumber));

		String additionalDetails = null;
		for (HashMap<String, Object> lResultRow : lDataList) {
			if (lResultRow.get("additional_details") != null) {
				additionalDetails = lResultRow.get("additional_details").toString();
			} else {
				additionalDetails = "";
			}
			JSONObject additionalDetailJson = new JSONObject();
			additionalDetailJson = new JSONObject(additionalDetails);
			if (pRefreance.equalsIgnoreCase("eSign"))
				additionalDetailJson.put("is_esign_done", "E");
			else if (pRefreance.equalsIgnoreCase("DSC"))
				additionalDetailJson.put("is_esign_done", "D");
			else
				additionalDetailJson.put("is_esign_done", "O");
			additionalDetails = additionalDetailJson.toString();
		}

		String lQueryUpdateShipment = QueryHelper.getQueryByName("update_additional_details_by_shipment_number");

		List<String> lListParamShipment = new ArrayList<>();
		lListParamShipment.add(additionalDetails);
		lListParamShipment.add(pShipmentNumber);

		int lStatus = lmDataAccessObject.executeUpdate(lQueryUpdateShipment, lListParamShipment);
		if (lStatus == 0) {
			throw new SystemException("317", "Error while updating shipment");
		}

		String lQueryUpdateShipmentNotitfication = QueryHelper
				.getQueryByName("update_esign_flag_by_shipment_number_shipmentnotification");

		lListParamShipment.clear();
		lListParamShipment.add("1");
		lListParamShipment.add(pShipmentNumber);

		lStatus = lmDataAccessObject.executeUpdate(lQueryUpdateShipmentNotitfication, lListParamShipment);
		if (lStatus == 0) {
			throw new SystemException("328", "Error while updating shipment notification");
		}
	}

	private Boolean renameFile(String pFilePath, String pFileName, String pNewFileName) {
		File oldFile = new File(pFilePath + pFileName);
		File newFile = new File(pFilePath + pNewFileName);
		return oldFile.renameTo(newFile);
	}

	@Override
	public JSONObject getEsignedStatus(String pRequest) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getEsignedStatus : " + pRequest);
		}
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lInputJson = new JSONObject(pRequest);
			String lAuthToken = ConfigReader.getProperty("eSignFMTAuthToken");
			lInputJson.put("authToken", lAuthToken);
			ClientResponse response = WebServiceUtil.getClientResponse(ConfigReader.getProperty("ESIGN_GET_STATUS_URL"),
					lInputJson.toString(), MediaType.APPLICATION_JSON);
			if (response.getStatus() == Status.OK.getStatusCode()) {
				lResponse = new JSONObject(response.getEntity(String.class));
				logger.debug("lResponseJSON : " + lResponse.toString());
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
			}
		} catch (Exception e) {
			logger.fatal("Exception in getEsignedStatus : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in getEsignedStatus : ", e1);
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving getEsignedStatus : lResponse : " + lResponse);
		}
		return lResponse;
	}

	@Override
	public void updateServiceEsignFlag(String pBillingCycleNumber, String pRefreance) throws Exception {
		String lServiceBillingCycleQuery = QueryHelper
				.getQueryByName("select_additional_details_by_billing_cycle_number");

		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		List<HashMap<String, Object>> lDataList = lmDataAccessObject.fetchValues(lServiceBillingCycleQuery,
				Collections.singletonList(pBillingCycleNumber));

		String additionalDetails = null;
		for (HashMap<String, Object> lResultRow : lDataList) {
			if (lResultRow.get("additional_details") != null) {
				additionalDetails = lResultRow.get("additional_details").toString();
			} else {
				additionalDetails = "";
			}
			JSONObject additionalDetailJson = new JSONObject();
			additionalDetailJson = new JSONObject(additionalDetails);
			if (pRefreance.equalsIgnoreCase("eSign"))
				additionalDetailJson.put("is_esign_done", "E");
			else if (pRefreance.equalsIgnoreCase("DSC"))
				additionalDetailJson.put("is_esign_done", "D");
			else
				additionalDetailJson.put("is_esign_done", "O");
			additionalDetails = additionalDetailJson.toString();
		}

		String lQueryUpdateBillingCycle = QueryHelper
				.getQueryByName("update_additional_details_by_billing_cycle_number");

		List<String> lListParamShipment = new ArrayList<>();
		lListParamShipment.add(additionalDetails);
		lListParamShipment.add(pBillingCycleNumber);

		int lStatus = lmDataAccessObject.executeUpdate(lQueryUpdateBillingCycle, lListParamShipment);
		if (lStatus == 0) {
			throw new SystemException("317", "Error while updating service billing cycle");
		}

		String lQueryUpdateShipmentNotitfication = QueryHelper
				.getQueryByName("update_esign_flag_by_billing_cycle_number_service_invoice_notification");

		lListParamShipment.clear();
		lListParamShipment.add("1");
		lListParamShipment.add(pBillingCycleNumber);

		lStatus = lmDataAccessObject.executeUpdate(lQueryUpdateShipmentNotitfication, lListParamShipment);
		if (lStatus == 0) {
			throw new SystemException("328", "Error while updating service invoice notification");
		}
	}

	private String generateResponseUrlOrderAcceptance(String pOrderId, String pRequestId, String pSignatureMethod) {
		StringBuilder lResponseURL = new StringBuilder();
		lResponseURL.append(ConfigReader.getProperty("ESIGN_RESPONSE_ORDER_ACCEPTANCE_BASE_URL"));
		lResponseURL.append(EncryptionUtility
				.doBase64Encode(AESUtility.doEncrypt(pOrderId, ConfigReader.getProperty("FMT_SECRET_KEY"))));
		lResponseURL.append("&requestId=");
		lResponseURL.append(EncryptionUtility
				.doBase64Encode(AESUtility.doEncrypt(pRequestId, ConfigReader.getProperty("FMT_SECRET_KEY"))));
		lResponseURL.append("&signatureMethod=");
		lResponseURL.append(EncryptionUtility
				.doBase64Encode(AESUtility.doEncrypt(pSignatureMethod, ConfigReader.getProperty("FMT_SECRET_KEY"))));
		return lResponseURL.toString();
	}

	@Override
	public JSONObject eSignRequestOrderAcceptance(String pRequest) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in eSignRequestOrderAcceptance : " + pRequest);
		}
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lInputJson = new JSONObject(pRequest);

			Long lTimeStamp = new Date().getTime();
			String lOrderNumber = lInputJson.getString("transactionId");
			String lSignatureMethod =  lInputJson.optString("signatureMethod","esign");
			lInputJson.put("redirectingUrl",
					generateResponseUrlOrderAcceptance(lOrderNumber, lTimeStamp.toString(), lSignatureMethod));
			lInputJson.put("isSeller", true);
			lInputJson.put("userTicket", new OrderServiceImpl().getUserTicket());
			lInputJson.put("requestId", lTimeStamp.toString());
			lInputJson.put("signatureMethod", lSignatureMethod);

			ClientResponse response = WebServiceUtil.getClientResponse(
					ConfigReader.getProperty("ESIGN_REQUEST_CONTRACT_URL"), lInputJson.toString(),
					MediaType.APPLICATION_JSON);
			if (response.getStatus() == Status.OK.getStatusCode()) {
				lResponse = new JSONObject(response.getEntity(String.class));
				logger.debug("lResponseJSON : " + lResponse.toString());
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
			}
		} catch (Exception e) {
			logger.fatal("Exception in eSignRequestOrderAcceptance : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in eSignRequestOrderAcceptance : ", e1);
			}
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving eSignRequestOrderAcceptance : lResponse : " + lResponse);
		}
		return lResponse;
	}

	@Override
	public JSONObject getEsignedResponseOrderAcceptance(String pRequest) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getEsignedResponseOrderAcceptance : " + pRequest);
		}
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lRequestJson = new JSONObject(pRequest);
			String transactionId = lRequestJson.getString("transactionId");
			String requestId = lRequestJson.getString("requestId");
			String orderId = lRequestJson.getString("orderId");
			String lSignatureMethod = AESUtility.doDecrypt(
					EncryptionUtility.doBase64Decode(lRequestJson.optString("signatureMethod")),
					ConfigReader.getProperty("FMT_SECRET_KEY"));

			JSONObject lInputJson = new JSONObject();
			lInputJson.put("transactionId", AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(transactionId),
					ConfigReader.getProperty("FMT_SECRET_KEY")));
			lInputJson.put("requestId", AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(requestId),
					ConfigReader.getProperty("FMT_SECRET_KEY")));
			lInputJson.put("orderId", AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(orderId),
					ConfigReader.getProperty("FMT_SECRET_KEY")));
			lInputJson.put("isSeller", true);

			ClientResponse response = WebServiceUtil.getClientResponse(
					ConfigReader.getProperty("ESIGN_CONTRACT_RESPONSE_URL"), lInputJson.toString(),
					MediaType.APPLICATION_JSON);
			if (response.getStatus() == Status.OK.getStatusCode()) {
				lResponse = new JSONObject(response.getEntity(String.class));
				logger.debug("lResponseJSON : getEsignedResponseOrderAcceptance : " + lResponse.toString());
				if (lResponse.optString("status") != null && lResponse.optString("status").equals("1")) {
					if (lSignatureMethod.equalsIgnoreCase("DSC")) {
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "DSC successfully done");
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					} else {
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "e-sign successfully done");
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					}
					IOrderService lIOrderService = new OrderServiceImpl();
					Order lOrder = new Order();
					lOrder.setNumber("GEMC-" + AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(orderId),
							ConfigReader.getProperty("FMT_SECRET_KEY")));
					lOrder.setAcceptanceDate(new Date());
					if (StringUtils.isNotBlank(lSignatureMethod) && lSignatureMethod.equalsIgnoreCase("DSC"))
						lOrder.setIsEsignDone("D");
					else
						lOrder.setIsEsignDone("E");
					lResponse = lIOrderService.acceptOrder(lOrder);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,
							lResponse.optString("errMsg", WorkflowConstants.FAILURE));
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
			}
		} catch (Exception e) {
			logger.fatal("Exception in getEsignedResponseOrderAcceptance : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				logger.fatal("JSONException in getEsignedResponseOrderAcceptance : ", e1);
			}
		}
		if (logger.isDebugEnabled()) {
			logger.debug("Leaving getEsignedResponseOrderAcceptance : lResponse : " + lResponse);
		}
		return lResponse;
	}
}
