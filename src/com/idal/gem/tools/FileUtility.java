/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.tools;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.allcolor.yahp.converter.CYaHPConverter;
import org.allcolor.yahp.converter.IHtmlToPdfTransformer;
import org.allcolor.yahp.converter.IHtmlToPdfTransformer.CConvertException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.idal.gem.exception.SystemException;

import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateException;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class FileUtility {

	private static final Logger LOGGER = LogManager.getLogger(FileUtility.class.getName());

	private FileUtility() {
		/* Private Constructor will prevent the instantiation of this class directly */
	}

	public static String applyTemplate(String templatePath, String templateName, Map rootMap) throws SystemException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering applyTemplate");
		if (rootMap == null)
			return null;
		String updatedTemplateContent = null;
		try (InputStreamReader lInputStreamReader = new InputStreamReader(new FileInputStream(templatePath), "UTF-8")) {
			String tempString = "";
			StringBuilder sb = new StringBuilder();
			BufferedReader br = new BufferedReader(lInputStreamReader);
			while ((tempString = br.readLine()) != null) {
				sb.append(tempString);
			}
			br.close();
			Configuration config = new Configuration(Configuration.VERSION_2_3_23);
			Template template = new Template(templateName, new StringReader(sb.toString()), config);
			Writer out = new StringWriter();
			template.process(rootMap, out);
			updatedTemplateContent = out.toString();
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("Leaving applyTemplate: ");
		} catch (IOException | TemplateException e) {
			LOGGER.debug("Exception in applyTemplate: " + e.getMessage());
			throw new SystemException("300", e);
		}
		return updatedTemplateContent;
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	public static boolean generatePDF(String content, String folderPath, String fileName)
			throws CConvertException, SystemException {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering generatePDF: ");
		boolean isPdfGenerated = false;
		String fontPath = ConfigReader.getProperty("pdffontpath");
		String fileBaseURL = ConfigReader.getProperty("fileBaseURL");
		CYaHPConverter converter = null;
		List headerFooterList = new ArrayList();
		Map properties = new HashMap();
		properties.put(IHtmlToPdfTransformer.PDF_RENDERER_CLASS, IHtmlToPdfTransformer.FLYINGSAUCER_PDF_RENDERER);
		properties.put(IHtmlToPdfTransformer.FOP_TTF_FONT_PATH, fontPath);
		File dir = new File(folderPath);
		if (!dir.exists())
			dir.mkdirs();

		try (OutputStream outpdf = new FileOutputStream(new File(folderPath + fileName));) {
			converter = new CYaHPConverter();
			converter.convertToPdf(content, IHtmlToPdfTransformer.A4P, headerFooterList, fileBaseURL, outpdf,
					properties);
			outpdf.flush();
			if (LOGGER.isDebugEnabled())
				LOGGER.debug("PDF file successfully created and saved at : " + folderPath + fileName);
			isPdfGenerated = true;
		} catch (IOException e) {
			LOGGER.debug("Exception in generatePDF: " + e.getMessage());
			throw new SystemException("300", e);
		}
		return isPdfGenerated;
	}
	
	public static boolean copyFile(final String pSrcPath, final String pDstPath) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in copyFile : pSrcPath:: %s   pDstPath:: %s", pSrcPath, pDstPath);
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
			LOGGER.fatal("Exception while copying file : ", e);
			return false;
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving copyFile");
		return true;
	}
	
	public static boolean deleteFile(final String pFilepath) throws SystemException{
		boolean lResult = true;
		try {
			LoggerUtility.printDebugLog(LOGGER, "Entering in deleteFile : pFilepath :: %s ", pFilepath);
			Path lPath = Paths.get(pFilepath);
			Files.delete(lPath);
			LoggerUtility.printDebugLog(LOGGER, "Leaving deleteFile");
			
		}catch(IOException | SecurityException e) {
			LOGGER.fatal("Exception while deleting file : ", e);
			throw new SystemException(e.getMessage());
		}
		return lResult;
	}

}
