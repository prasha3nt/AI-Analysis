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
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import javax.transaction.SystemException;
import javax.ws.rs.core.MultivaluedMap;

import org.apache.commons.io.FileUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.jboss.resteasy.plugins.providers.multipart.InputPart;
import org.jboss.resteasy.plugins.providers.multipart.MultipartFormDataInput;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.idal.gem.entities.ConsumableUnitData;
import com.idal.gem.interfaces.IExcelService;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WriteExcel;
import com.idal.gem.ws.OrderService;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class ExcelServiceImpl implements IExcelService {

	private static final Logger logger = LogManager.getLogger(ExcelServiceImpl.class.getName());

	private boolean isValidateConsumableDetailJson(JSONObject pConsumableDetailJson) {
		if (pConsumableDetailJson != null && pConsumableDetailJson.has("contract_number")
				&& pConsumableDetailJson.has("consignee_arx_id") && pConsumableDetailJson.has("order_item_id"))
			return true;
		else
			return false;
	}
	
	@Override
	public File downloadConsumableExcelSheet(JSONObject pConsumableDetailJson) {
		if (logger.isDebugEnabled())
			logger.debug("Enter in downloadConsumableExcelSheet : pConsumableDetailJson : " + pConsumableDetailJson);

		File lFile = null;
		if (isValidateConsumableDetailJson(pConsumableDetailJson)) {
			try {
				JSONArray lConsumableUnitFieldsDataJsonArray = getConsumableJsonArray(pConsumableDetailJson);
				JSONObject lDataJSON = getJsonForSelectScript(pConsumableDetailJson);
				String lSelectScript = QueryHelper.getSelectScript(lDataJSON);
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				List<HashMap<String, Object>> lDataMapList = lmDataAccessObject.fetchValues(lSelectScript, null);
				if (StringUtils.isNotEmpty(lDataMapList)) {
					JSONArray lHeaderMetaData = new JSONArray();
					List<JSONObject> lDataList = new ArrayList<>();
					if (lDataJSON.has("column_list") && lDataJSON.getJSONArray("column_list") != null) {
						JSONArray lColumnJsonArray = lDataJSON.getJSONArray("column_list");
						if (lColumnJsonArray != null && lColumnJsonArray.length() > 0
								&& lConsumableUnitFieldsDataJsonArray != null
								&& lConsumableUnitFieldsDataJsonArray.length() > 0) {
							lHeaderMetaData = getConsumableHeaderMetaData(lColumnJsonArray,
									lConsumableUnitFieldsDataJsonArray);
						}
					}
					for (HashMap<String, Object> dataMap : lDataMapList) {
						JSONObject lJsonObject = new JSONObject();
						lJsonObject.put("consumable_unit_data_id", dataMap.get("consumable_unit_data_id").toString());
						lJsonObject.put("contract_number", dataMap.get("contract_number").toString());
						lJsonObject.put("order_item_id", dataMap.get("order_item_id").toString());
						lJsonObject.put("consignee_arx_id", dataMap.get("consignee_arx_id").toString());
						lJsonObject.put("slot", dataMap.get("slot").toString());
						lDataList.add(lJsonObject);
					}
					lFile = createExcel(lHeaderMetaData, lDataList);
				}
			} catch (Exception exception) {
				logger.fatal("Exception in downloadConsumableExcelSheet ", exception);
			}
			return lFile;
		} else
			return lFile;
	}
	
	@Override
	public JSONObject uploadConsumableExcelSheet(MultipartFormDataInput pMultipartFormDataInput) {
		if (logger.isDebugEnabled())
			logger.debug("Entering in uploadConsumableExcelSheet : pMultipartFormDataInput  :" + pMultipartFormDataInput);
		
		JSONObject lResponse = null;
		MultivaluedMap<String, String> lMultivaluedMap = null;
		String lFileName = null;
		InputStream lInputStream = null;
		
		try {
			Map<String, List<InputPart>> lMap = pMultipartFormDataInput.getFormDataMap();
			List<InputPart> lInputPartList = lMap.get("uploadedFile");
			if (StringUtils.isNotEmpty(lInputPartList)) {
				for (InputPart inputPart : lInputPartList) {
					lMultivaluedMap = inputPart.getHeaders();
					lFileName = getFileName(lMultivaluedMap);
					if (StringUtils.isNotBlank(lFileName)) {
						// write & upload file to UPLOAD_FILE_SERVER
						lInputStream = inputPart.getBody(InputStream.class, null);
//						uploadFilePath = writeToFileServer(lInputStream, lFileName);
						XSSFWorkbook lWorkbook = new XSSFWorkbook(lInputStream);
						if (lWorkbook != null) {
							XSSFSheet lFirstSheet = lWorkbook.getSheetAt(0);
							if (lFirstSheet != null) {
								// get header element list start
								List<String> lHeaderElementList = new ArrayList<>();
								Row lHeaderRow = lFirstSheet.getRow(0);
								Iterator<Cell> lHeaderCellIterator = lHeaderRow.cellIterator();
								while (lHeaderCellIterator.hasNext())
									lHeaderElementList.add(lHeaderCellIterator.next().getStringCellValue());
								// get header element list end

								// get data from row 1 start
								JSONArray lConsumableJsonAarray = new JSONArray();
								List<ConsumableUnitData> lConsumableUnitDataList = new ArrayList<>();
								String lContractNumber = null, lOrderItemId = null, lConsigneeArxId = null;
								for (int rowIndex = 1; rowIndex < lFirstSheet.getPhysicalNumberOfRows(); rowIndex++) {
									int lHeaderKeyIndex = 0;
									JSONObject lConsumableJson = new JSONObject();
									JSONObject lConsumableUnitFieldsJson = new JSONObject();
									Row lDataRow = lFirstSheet.getRow(rowIndex);
									for (int columnIndex = 0; columnIndex < lHeaderElementList.size(); columnIndex++) {
										Cell lCell = lDataRow.getCell(columnIndex);
										String lCellValue = null;
										if (lCell.getCellTypeEnum() == CellType.STRING) {
											lCellValue = lCell.getStringCellValue();
										} else if (lCell.getCellTypeEnum() == CellType.NUMERIC) {
											lCellValue = String.valueOf((int)lCell.getNumericCellValue());
										} else {
											lCellValue = lCell.getStringCellValue();
										}
										try {
											if (columnIndex <= 4) {
												lConsumableJson.put(lHeaderElementList.get(lHeaderKeyIndex), lCellValue);
											} else {
												lConsumableUnitFieldsJson.put(lHeaderElementList.get(lHeaderKeyIndex), lCellValue);
											}
										} catch (JSONException e) {
											logger.fatal("exception in uploadConsumableExcelSheet : lConsumableJsonObject : ", e);
										}
										lHeaderKeyIndex++;
									}
									try {
										lConsumableJson.put("consumable_unit_fields_data", lConsumableUnitFieldsJson);
									} catch (JSONException e) {
										logger.fatal("exception in uploadConsumableExcelSheet : lConsumableUnitFieldsJson : ", e);
									}
									lConsumableJsonAarray.put(lConsumableJson);
								}
								logger.debug("lConsumableJsonAarray : " + lConsumableJsonAarray);
								// get data from row 1 end
								if (lConsumableJsonAarray.length() > 0) {
									for (int i = 0; i < lConsumableJsonAarray.length(); i++) {
										JSONObject lConsumableJson = lConsumableJsonAarray.getJSONObject(i);
										if (i == 0) {
											lContractNumber = lConsumableJson.getString("consumable_unit_data_id");
											lOrderItemId = lConsumableJson.getString("order_item_id");
											lConsigneeArxId = lConsumableJson.getString("contract_number");
										}
										ConsumableUnitData lConsumableUnitData = new ConsumableUnitData();
										lConsumableUnitData.setConsumable_unit_data_id(lConsumableJson.getString("consumable_unit_data_id"));
										JSONObject lConsumableUnitFieldsJson = lConsumableJson.getJSONObject("consumable_unit_fields_data");
										JsonElement jsonElement = new Gson().fromJson(lConsumableUnitFieldsJson.toString(), JsonElement.class);
										lConsumableUnitData.setConsumable_unit_fields_data(jsonElement);
										lConsumableUnitData.set_is_active("true");
										lConsumableUnitDataList.add(lConsumableUnitData);
									}
								}
								if (StringUtils.isNotEmpty(lConsumableUnitDataList)
										&& StringUtils.isNotBlank(lContractNumber)
										&& StringUtils.isNotBlank(lOrderItemId)
										&& StringUtils.isNotBlank(lConsigneeArxId)) {
									logger.debug("lConsumableUnitDataList : " + lConsumableUnitDataList);
									logger.debug("lContractNumber : " + lContractNumber);
									logger.debug("lOrderItemId : " + lOrderItemId);
									logger.debug("lConsigneeArxId : " + lConsigneeArxId);
									IOrderService iOrderService = new OrderServiceImpl();
									lResponse = iOrderService.updateConsumableUnitIFields(lConsumableUnitDataList, lContractNumber, lOrderItemId, lConsigneeArxId);
								}
							}
						}
						lWorkbook.close();// close work book
						lInputStream.close();// close input stream
					}
				}
			}
		} catch (IOException | JSONException e) {
			logger.fatal("exception in uploadConsumableExcelSheet : ", e);
		}
		
		if (logger.isDebugEnabled())
			logger.debug("Leaving uploadConsumableExcelSheet : lResponse  :" + lResponse);
		
		return lResponse;
	}

	@Override
	public void downloadLogExcelSheet(String pServiceLogDetails) {
		if (logger.isDebugEnabled())
			logger.debug("Enter in downloadLogExcelSheet pServiceLogDetails : " + pServiceLogDetails);

		if (logger.isDebugEnabled())
			logger.debug("Leaving downloadLogExcelSheet : ");
	}

	@Override
	public JSONObject uploadLogExcelSheet(MultipartFormDataInput pMultipartFormDataInput) {
		if (logger.isDebugEnabled())
			logger.debug("Enter in uploadLogExcelSheet pMultipartFormDataInput : " + pMultipartFormDataInput);

		JSONObject lResponse = null;

		if (logger.isDebugEnabled())
			logger.debug("Leaving uploadLogExcelSheet : lResponse : " + lResponse);

		return lResponse;
	}

	private JSONArray getConsumableJsonArray(JSONObject pConsumableDetailJson) throws Exception {
		JSONArray lConsumableUnitFieldsDataJsonArray = null;
		String lConsumableFieldsScript = "select consumable_unit_fields from orderitem where contract_number = ? and id = ?";
		LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
		List<String> lInputParamList = new ArrayList<>();
		lInputParamList.add(pConsumableDetailJson.getString("contract_number"));
		lInputParamList.add(pConsumableDetailJson.getString("order_item_id"));
		List<HashMap<String, Object>> lConsumableDataMapList = lmDataAccessObject.fetchValues(lConsumableFieldsScript, lInputParamList);
		if (StringUtils.isNotEmpty(lConsumableDataMapList)) {
			HashMap<String, Object> lConsumableDataMap = lConsumableDataMapList.get(0);
			if (lConsumableDataMap.get("consumable_unit_fields") != null)
				lConsumableUnitFieldsDataJsonArray = new JSONArray(lConsumableDataMap.get("consumable_unit_fields").toString());
		}
		return lConsumableUnitFieldsDataJsonArray;
	}

	private JSONObject getJsonForSelectScript(JSONObject pConsumableDetailJson) throws SystemException {
		JSONObject lDataJson = new JSONObject();
		try {
			lDataJson.put("table_name", "consumable_unit_data");
			JSONArray lColumnJsonArray = new JSONArray();
			JSONObject lConsumableUnitDataIdJsonObject = new JSONObject();
			lConsumableUnitDataIdJsonObject.put("column_name", "consumable_unit_data_id");
			lConsumableUnitDataIdJsonObject.put("data_type", "number");
			JSONObject lContractNumberJsonObject = new JSONObject();
			lContractNumberJsonObject.put("column_name", "contract_number");
			lContractNumberJsonObject.put("data_type", "text");
			JSONObject lOrderItemIdJsonObject = new JSONObject();
			lOrderItemIdJsonObject.put("column_name", "order_item_id");
			lOrderItemIdJsonObject.put("data_type", "number");
			JSONObject lConsigneeArxIdJsonObject = new JSONObject();
			lConsigneeArxIdJsonObject.put("column_name", "consignee_arx_id");
			lConsigneeArxIdJsonObject.put("data_type", "text");
			JSONObject lSlotJsonObject = new JSONObject();
			lSlotJsonObject.put("column_name", "slot");
			lSlotJsonObject.put("data_type", "text");
			lColumnJsonArray.put(lConsumableUnitDataIdJsonObject);
			lColumnJsonArray.put(lContractNumberJsonObject);
			lColumnJsonArray.put(lOrderItemIdJsonObject);
			lColumnJsonArray.put(lConsigneeArxIdJsonObject);
			lColumnJsonArray.put(lSlotJsonObject);
			lDataJson.put("column_list", lColumnJsonArray);
			JSONArray lFilters = new JSONArray();
			JSONObject lJsonObject = new JSONObject();
			lJsonObject.put("column_name", "consignee_arx_id");
			lJsonObject.put("operator", "=");
			lJsonObject.put("column_value", pConsumableDetailJson.getString("consignee_arx_id"));
			lJsonObject.put("connector", "and");
			lFilters.put(lJsonObject);
			lJsonObject = new JSONObject();
			lJsonObject.put("column_name", "order_item_id");
			lJsonObject.put("operator", "=");
			lJsonObject.put("column_value", pConsumableDetailJson.getString("order_item_id"));
			lJsonObject.put("connector", "and");
			lFilters.put(lJsonObject);
			lJsonObject = new JSONObject();
			lJsonObject.put("column_name", "contract_number");
			lJsonObject.put("operator", "=");
			lJsonObject.put("column_value", pConsumableDetailJson.getString("contract_number"));
			lFilters.put(lJsonObject);
			lDataJson.put("filters", lFilters);
	//		lDataJson.put("order_by_column", "consumable_unit_data_id");
	//		lDataJson.put("order_by", "desc");
	//		lDataJson.put("start", "0");
	//		lDataJson.put("no_of_records", "1");
		} catch (JSONException e) {
			logger.fatal("Exception in getJsonForSelectScript : ", e);
			throw new SystemException();
		}
		return lDataJson;
	}

	private JSONArray getConsumableHeaderMetaData(JSONArray pColumnJsonArray, JSONArray pConsumableJsonArray)
			throws JSONException {
		if (logger.isDebugEnabled())
			logger.debug("Entering in getConsumableHeaderMetaData : pColumnJsonArray : " + pColumnJsonArray + " : pConsumableJsonArray : " + pConsumableJsonArray);

		JSONArray lHeaderMetaData = new JSONArray();
		if (pColumnJsonArray != null && pColumnJsonArray.length() > 0) {
			for (int i = 0; i < pColumnJsonArray.length(); i++) {
				JSONObject lMetaData = new JSONObject();
				lMetaData.put("header_label", pColumnJsonArray.getJSONObject(i).getString("column_name"));
				lMetaData.put("data_type", pColumnJsonArray.getJSONObject(i).getString("data_type"));
				lMetaData.put("is_editable", false);
				lHeaderMetaData.put(lMetaData);
			}
		}
		if (pConsumableJsonArray != null && pConsumableJsonArray.length() > 0) {
			for (int i = 0; i < pConsumableJsonArray.length(); i++) {
				JSONObject lConsumableJsonObject = pConsumableJsonArray.getJSONObject(i);
				JSONObject lMetaData = new JSONObject();
				lMetaData.put("header_label", lConsumableJsonObject.getString("code"));
				lMetaData.put("data_type", lConsumableJsonObject.getString("data_type"));
				lMetaData.put("is_editable", true);
				lHeaderMetaData.put(lMetaData);
			}
		}

		if (logger.isDebugEnabled())
			logger.debug("Leaving getConsumableHeaderMetaData : lHeaderMetaData : " + lHeaderMetaData);

		return lHeaderMetaData;
	}

	public File createExcel(JSONArray pHeaderMetaData, List<JSONObject> pDataList)
			throws JSONException, IOException {
		if (logger.isDebugEnabled())
			logger.debug("Entering in createExcel : ");

		XSSFWorkbook lWorkbook = WriteExcel.getWorkbook();
		XSSFSheet lSheet = WriteExcel.addSheetInWorkbook(lWorkbook, "ConsumableData");
		lSheet.lockDeleteColumns(true);
		lSheet.lockDeleteRows(true);
		lSheet.lockFormatCells(true);
		lSheet.lockFormatColumns(true);
		lSheet.lockFormatRows(true);
		lSheet.lockInsertColumns(true);
		lSheet.lockInsertRows(true);
		lSheet.lockSelectLockedCells(true);
		XSSFFont lBoldFont = WriteExcel.addFontInWorkbook(lWorkbook, true);
//		XSSFFont lNormalFont = WriteExcel.addFontInWorkbook(lWorkbook, false);
		XSSFColor lColorYellow = new XSSFColor(java.awt.Color.yellow);
		XSSFCellStyle lHeaderCellStyle = WriteExcel.addCellStyleInWorkbook(lWorkbook, lColorYellow, lBoldFont, true);
		XSSFCellStyle lLockedCellStyle = WriteExcel.addCellStyleInWorkbook(lWorkbook, null, null, true);
		XSSFCellStyle lCellStyle = WriteExcel.addCellStyleInWorkbook(lWorkbook, null, null, false);

		int lRowId = 0;
		int lHeaderCount = 0;

		Row lHeaderRow = lSheet.createRow(lRowId);
		Cell lHeaderCell = null;
		for (int i = 0; i < pHeaderMetaData.length(); i++) {
			JSONObject lMetaData = pHeaderMetaData.getJSONObject(i);
			lHeaderCell = lHeaderRow.createCell(lHeaderCount++);
			lHeaderCell.setCellStyle(lHeaderCellStyle);
			lHeaderCell.setCellValue(lMetaData.getString("header_label"));
		}

		for (JSONObject lJsonObject : pDataList) {
			Row lRow = lSheet.createRow(++lRowId);
			int n = 0;
			Cell lCell = null;
			for (int i = 0; i < pHeaderMetaData.length(); i++) {
				JSONObject lMetaData = pHeaderMetaData.getJSONObject(i);
				lCell = lRow.createCell(n++);
				if (lJsonObject.has(lMetaData.getString("header_label")) && lJsonObject.get(lMetaData.getString("header_label")) != null && !lJsonObject.get(lMetaData.getString("header_label")).equals("")) {
					if (StringUtils.isNotBlank(lMetaData.getString("data_type")) && lMetaData.getString("data_type").equalsIgnoreCase("text"))
						lCell.setCellValue(lJsonObject.getString(lMetaData.getString("header_label")));
					else if (StringUtils.isNotBlank(lMetaData.getString("data_type")) && lMetaData.getString("data_type").equalsIgnoreCase("number")) {
						lCell.setCellType(CellType.NUMERIC);
						lCell.setCellValue(lJsonObject.getInt(lMetaData.getString("header_label")));
					}
					else {
						lCell.setCellValue(lJsonObject.getString(lMetaData.getString("header_label")));
					}
				} else
					lCell.setCellValue("-");
				if (lMetaData.getBoolean("is_editable"))
					lCell.setCellStyle(lCellStyle);
				else
					lCell.setCellStyle(lLockedCellStyle);
			}
		}
		int lNoOfColumns = lSheet.getRow(0).getLastCellNum();
		for (int i = 0; i < lNoOfColumns; i++)
			lSheet.autoSizeColumn(i);
		lSheet.enableLocking();

		File lFile = new File("D:/GeM/Fulfilment/templates/excel-sheet-upload/consumable-excel-sheet.xlsx");
		FileOutputStream fileOutputStream = new FileOutputStream(lFile);
		lWorkbook.write(fileOutputStream);
		fileOutputStream.close();

		if (logger.isDebugEnabled())
			logger.debug("Leaving createExcel : ");
		
		return lFile;
	}

	/**
    *
    * @param multivaluedMap
    * @return
    */
	private String getFileName(MultivaluedMap<String, String> multivaluedMap) {
		String[] contentDisposition = multivaluedMap.getFirst("Content-Disposition").split(";");
		for (String filename : contentDisposition) {
			if ((filename.trim().startsWith("filename"))) {
				String[] name = filename.split("=");
				String exactFileName = name[1].trim().replaceAll("\"", "");
				return exactFileName;
			}
		}
		return "UnknownFile";
	}

	public void analizeUploadedXLSX() {
		if (logger.isDebugEnabled()) {
			logger.debug("Enter into analizeUploadedXLSX");
		}
		File file = new File("D:/GeM/Fulfilment/tamplates/excel-sheet-upload/consumable-excel-sheet.xlsx");
		XSSFWorkbook workbook = null;
		if (true) {
			try {
				InputStream pInputStream = FileUtils.openInputStream(file);
				workbook = new XSSFWorkbook(pInputStream);
			} catch (IOException ioException) {
				logger.fatal("Exception ioException while putting inputstream into Workbook object ::  ", ioException);
			}
		} else {
			logger.fatal("Input Stream is null :: ");
		}
		if (workbook != null) {
			XSSFSheet sheet = workbook.getSheetAt(0);
			if (sheet != null) {
				JSONArray arrayForUpdateServiceLog = new JSONArray();
				int rowID = sheet.getPhysicalNumberOfRows();

				Row jsonKeyRow = sheet.getRow(0);
				List<String> jsonKeys = new ArrayList<String>();
				Iterator<Cell> headerCellIterator = jsonKeyRow.cellIterator();
				while (headerCellIterator.hasNext()) {
					Cell cell = headerCellIterator.next();
					jsonKeys.add(StringUtils.getKeyFromDecoratedString(cell.getStringCellValue()));
				}
				for (rowID = 1; rowID < sheet.getPhysicalNumberOfRows(); rowID++) {
					int counter = 0;
					JSONObject singleRowServiceLog = new JSONObject();
					JSONObject sellerEnteredData = new JSONObject();
					JSONObject tepm = new JSONObject();
					Row dataRows = sheet.getRow(rowID);
					Iterator<Cell> dataCell = dataRows.cellIterator();
					while (dataCell.hasNext()) {
						// XSSFRow xssfRow = sheet.getRow(rowID);
						Cell headerCellTemp = jsonKeyRow.getCell(counter);
						Cell cell = dataCell.next();
						// XSSFCell cell2 = xssfRow.getCell(4);

						try {
							switch (StringUtils.getKeyFromDecoratedString(headerCellTemp.getStringCellValue())) {
							case "end_date": {
								break;
							}
							case "start_date": {
								break;
							}
							case "slot_id": {
								break;
							}
							case "is_delivered": {

								singleRowServiceLog.put("is_delivered", cell.getStringCellValue());
								break;
							}
							case "service_log_id": {
								singleRowServiceLog.put("service_log_id", cell.getStringCellValue());
								break;
							}
							default: {
								switch (cell.getCellType()) {
								case Cell.CELL_TYPE_STRING: {
									sellerEnteredData.put(
											StringUtils.getKeyFromDecoratedString(headerCellTemp.getStringCellValue()),
											cell.getStringCellValue());
									break;
								}

								case Cell.CELL_TYPE_NUMERIC: {
									sellerEnteredData.put(
											StringUtils.getKeyFromDecoratedString(headerCellTemp.getStringCellValue()),
											String.valueOf(cell.getNumericCellValue()));
									break;
								}
								}
								break;
							}
							}
							counter++;
						} catch (JSONException exception) {
							logger.fatal("Exception While putting data into json ", exception);
						}
					}
					try {
						singleRowServiceLog.put("seller_entered_data", sellerEnteredData);
					} catch (JSONException exception) {
						logger.fatal("Unable to parse data into json object ::", exception);
					}
					arrayForUpdateServiceLog.put(singleRowServiceLog);
				}
				OrderService orderService = new OrderService();
				String updateSellerEnteredData = orderService
						.updateServiceLogSheetWithSellerData(arrayForUpdateServiceLog.toString());
				System.out.print(updateSellerEnteredData + "asvegfegdf");
			}
		}
	}
}
