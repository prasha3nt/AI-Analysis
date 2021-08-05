/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.tools;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class WriteExcel {
	private static final Logger LOGGER = LogManager.getLogger(WriteExcel.class.getName());

	private WriteExcel() {
		/* Private Constructor will prevent the instantiation of this class directly */
	}

	public static XSSFWorkbook getWorkbook() {
		return new XSSFWorkbook();
	}

	public static XSSFSheet addSheetInWorkbook(XSSFWorkbook pXssfWorkbook, String pSheetName) {
		return pXssfWorkbook.createSheet(StringUtils.isNotBlank(pSheetName) ? pSheetName : "");
	}

	public static XSSFFont addFontInWorkbook(XSSFWorkbook pXssfWorkbook, boolean isBold) {
		XSSFFont lFont = pXssfWorkbook.createFont();
		if (isBold)
			lFont.setBold(true);
		return lFont;
	}

	public static XSSFCellStyle addCellStyleInWorkbook(XSSFWorkbook pXssfWorkbook, XSSFColor pColor, XSSFFont pFont, boolean isLocked) {
		XSSFCellStyle lCellStyle = pXssfWorkbook.createCellStyle();
		if (pColor != null)
			lCellStyle.setFillBackgroundColor(pColor);
		if (pFont != null)
			lCellStyle.setFont(pFont);
		lCellStyle.setLocked(isLocked);
		return lCellStyle;
	}
}
