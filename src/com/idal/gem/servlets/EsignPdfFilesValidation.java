package com.idal.gem.servlets;

import java.io.IOException;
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
import com.idal.gem.service.EsignServiceImpl;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.LoggerUtility;
import com.polaris.tools.LMDataAccessObject;
import com.idal.gem.tools.FileUtility;

/**
 * Servlet implementation class EsignPdfFilesValidation
 */
@WebServlet("/EsignPdfFilesDeletion")
public class EsignPdfFilesValidation extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger LOGGER = LogManager.getLogger(VerifyEsignStatus.class.getName());
       
    /**
     * @see HttpServlet#HttpServlet()
     */
    public EsignPdfFilesValidation() {
    	LoggerUtility.printDebugLog(LOGGER, "Starting Esign pdf files deletion");
    	final EsignServiceImpl lEsignService = new EsignServiceImpl();
		String lStrQuery = "select id, file_name, file_path, is_valid, is_deleted, error_msg, try_count FROM esign_pdf_validation_history WHERE `is_valid` = 0 AND is_deleted = 0 order by id desc";
		final LMDataAccessObject lDataAccessObj = new LMDataAccessObject();
		final String lNasStoreBasePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
		final String lUnsignedPdfStoreBasePath = ConfigReader.getProperty("UNSIGNED_PDF_STORE_PATH");
		try {
			final List<String> lQueryParam = new ArrayList<>();
			final List<HashMap<String, Object>> lDataList = lDataAccessObj.fetchValues(lStrQuery, lQueryParam);
			
			for(final HashMap<String, Object> lResultRow : lDataList) {
				String lFileName = lResultRow.get("filename").toString();
				String lFileRelPath = lResultRow.get("filepath").toString();
				int lId = Integer.parseInt(lResultRow.get("id").toString());
				int lTryCount =  Integer.parseInt(lResultRow.get("try_count").toString());
				String lIsDeleted = lResultRow.get("is_deleted").toString();
				String lExceptionMsg = null;
				
				final String lNasStorePath = lNasStoreBasePath + lFileRelPath + lFileName;
				final String lUnsignedPdfStorePath = lUnsignedPdfStoreBasePath + lFileRelPath + lFileName;
				try {
					if(FileUtility.deleteFile(lNasStorePath) && FileUtility.deleteFile(lUnsignedPdfStorePath)) {
						lTryCount++;
						lIsDeleted = LiteralConstants.STR_ONE;
					}
				}catch(Exception ex) {
					LOGGER.fatal("Exception in deleteFile : ", ex);
					lTryCount++;
					lExceptionMsg = ex.getMessage();
				}
				
				lEsignService.updateFileRecords(String.valueOf(lId), lIsDeleted, lExceptionMsg, String.valueOf(lTryCount));
			}
			
		}catch(Exception e) {
			LOGGER.fatal("Error while Esign pdf files deletion", e);
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving Esign pdf files deletion");
    }

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse response)
	 */
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		// TODO Auto-generated method stub
		response.getWriter().append("Served at: ").append(request.getContextPath());
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse response)
	 */
	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		// TODO Auto-generated method stub
		doGet(request, response);
	}

}
