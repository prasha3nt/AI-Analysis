package com.idal.gem.servlets;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.exception.SystemException;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;
import com.idal.gem.tools.FileUtility;

/**
 * Servlet implementation class EsignPdfFilesValidation
 */
@WebServlet("/EsignPdfFilesDeletion")
public class EsignPdfFilesDeletion extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger LOGGER = LogManager.getLogger(VerifyEsignStatus.class.getName());
       
    /**
     * @see HttpServlet#HttpServlet()
     */
	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse response)
	 */
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		doPost(request, response);
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse response)
	 */
	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		esignPdfFilesDeletion();
	}
	
    private void esignPdfFilesDeletion() {
    	LoggerUtility.printDebugLog(LOGGER, "Starting Esign pdf files deletion");
		String lStrQuery = "select id, filename, filepath, is_valid, is_deleted, error_msg, try_count FROM esign_pdf_validation_history WHERE `is_valid` = 0 AND is_deleted = 0 order by id desc";
		final LMDataAccessObject lDataAccessObj = new LMDataAccessObject();
		final String lNasStoreBasePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
		final String lUnsignedPdfStoreBasePath = ConfigReader.getProperty("UNSIGNED_PDF_STORE_PATH");
		try {
			final List<String> lQueryParam = new ArrayList<>();
			final List<HashMap<String, Object>> lDataList = lDataAccessObj.fetchValues(lStrQuery, lQueryParam);
			
			for(final HashMap<String, Object> lResultRow : lDataList) {
				String lFileName = lResultRow.get("filename").toString();
				String lFileRelPath = lResultRow.get("filepath").toString();
				int lId = Integer.parseInt(lResultRow.get("id").toString());
				int lTryCount =  Integer.parseInt(lResultRow.get(LiteralConstants.TRY_COUNT).toString());
				String lIsDeleted = lResultRow.get("is_deleted").toString();
				String lExceptionMsg = lResultRow.get("error_msg").toString(); 
				final String lNasStorePathStr = lNasStoreBasePath + lFileRelPath + lFileName;
				final String lUnsignedPdfStorePathStr = lUnsignedPdfStoreBasePath + lFileRelPath + lFileName;
				final Path lNasStorePath = Paths.get(lNasStorePathStr);
				final Path lUnsignedPdfStorePath = Paths.get(lUnsignedPdfStorePathStr);
				
				if(Files.exists(lNasStorePath)) { 
					try {
						FileUtility.deleteFile(lNasStorePathStr);
					}catch(SystemException ex) {
						LOGGER.fatal("Exception in deleteFile : ", ex);
						lExceptionMsg = ex.toString();
					}
				}
				if(Files.exists(lUnsignedPdfStorePath)) {
					try {
						FileUtility.deleteFile(lUnsignedPdfStorePathStr);
					}catch(SystemException ex) {
						LOGGER.fatal("Exception in deleteFile : ", ex);
						lExceptionMsg = ex.toString();
					}
				}
				lTryCount++;
				if(!Files.exists(lNasStorePath) && !Files.exists(lUnsignedPdfStorePath))
					lIsDeleted = LiteralConstants.STR_ONE;
				updatePdfValidationRecord(String.valueOf(lId), lIsDeleted, lExceptionMsg, String.valueOf(lTryCount));
			}
			
		}catch(Exception e) {
			LOGGER.fatal("Error while Esign pdf files deletion", e);
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving Esign pdf files deletion");
    }
    
    private void updatePdfValidationRecord(final String pId, final String pIsDeleted, final String pExceptionMsg, final String pTryCount) 
			throws SystemException, SQLException {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering updateFileRecords pId:: %s  isDeleted:: %s  pExceptionMsg:: %s  pTryCount:: %s ",
				pId, pIsDeleted, pExceptionMsg, pTryCount);
		final String lInsertQuery = QueryHelper.getQueryByName("update_esign_pdf_validation_history");
		final LMDataAccessObject lDataAccessObj = new LMDataAccessObject();
		final List<String> lInputParam = new ArrayList<>();
		lInputParam.add(pIsDeleted);
		lInputParam.add(pExceptionMsg);
		lInputParam.add(pTryCount);
		lInputParam.add(pId);
		final int lResult = lDataAccessObj.executeUpdate(lInsertQuery, lInputParam);
		if (lResult == 0) {
			throw new SystemException("Exception while updating file records");
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving insertFileRecordToDB");
	}
    
}