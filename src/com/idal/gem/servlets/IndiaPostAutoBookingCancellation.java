package com.idal.gem.servlets;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.commons.collections.CollectionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import com.idal.gem.exception.SystemException;
import com.idal.gem.service.IndiaPostServiceHelperImpl;
import com.idal.gem.service.IndiaPostServiceImpl;
import com.idal.gem.tools.QueryHelper;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * Servlet implementation class
 * Non initiated India post booking cancellation
 */
@WebServlet("/AutoBookingCancellation")
public class IndiaPostAutoBookingCancellation extends HttpServlet {
	private static final long serialVersionUID = -7885754793972750623L;
	

	/**
	 * Declaring variable for class logger.
	 */
	private static final Logger LOG = LogManager.getLogger();

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	@Override
	protected void doGet(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		doPost(request, response);
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse
	 *      response)
	 */
	@Override
	protected void doPost(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		LMDataAccessObject lmDataAccess = new LMDataAccessObject();
		
		try {
			String lStrSelect = QueryHelper
					.getQueryByName(WorkflowConstants.QUERY_SELECT_BOOKING_AUTO_CANCELLATION);
			List<HashMap<String, Object>> lArticleDetails = lmDataAccess.fetchValues(lStrSelect, null);

			List<Object> lArticleNumbers = new ArrayList<>();
			Optional.ofNullable(lArticleDetails).ifPresent(l -> l.forEach(item -> lArticleNumbers.addAll(item.values())));
			
			if (LOG.isDebugEnabled()) {
				LOG.debug("IndiaPostAutoBookingCancellation db retrieval List : " + lArticleNumbers.toString());
			}
			
			List<String> lCancellationList = new ArrayList<>();
			for (Object article : lArticleNumbers) {
				String lArticle = (String) article;
				JSONObject lTrackingResponse = new IndiaPostServiceImpl().trackArticle(lArticle, WorkflowConstants.CANCELLED);
				JSONObject lResponseStatus = lTrackingResponse.optJSONObject("responseStatus");
				String trackingDataFlag = null != lResponseStatus ? lResponseStatus.optString("IsSucc") : WorkflowConstants.EMPTY_STRING;
				if ("N".equals(trackingDataFlag)) {
					JSONObject lCancellationResponse = new IndiaPostServiceImpl().cancelBooking(lArticle, true);
					String lCancellationStatus = lCancellationResponse.optString(WorkflowConstants.RESPONSE_CODE);
					if(WorkflowConstants.SUCCESS.equals(lCancellationStatus)) {
						lCancellationList.add(lArticle);
					}
				}
			}
			
			if (LOG.isDebugEnabled()) {
				LOG.debug("IndiaPostAutoBookingCancellation cancellation List : " + lCancellationList.toString());
			}
			
			if(CollectionUtils.isNotEmpty(lCancellationList)) {
				String lStrUpdate = QueryHelper.getQueryByName(WorkflowConstants.QUERY_CANCEL_BOOKING);
				List<List> lBatchDetails = new ArrayList<>();
				for (String articleNumber : lCancellationList) {
					List<Object> lQueryParams = new ArrayList<>();
					lQueryParams.add(WorkflowConstants.CANCELLED);
					lQueryParams.add(IndiaPostServiceHelperImpl.getCurrentDate(WorkflowConstants.IP_DATE_TIME_FORMAT));
					lQueryParams.add(WorkflowConstants.SYSTEM);
					lQueryParams.add(IndiaPostServiceHelperImpl.getCurrentDate(WorkflowConstants.IP_DATE_TIME_FORMAT));
					lQueryParams.add(articleNumber);
					lBatchDetails.add(lQueryParams);
				}

				int[] lExecutionStatus = lmDataAccess.batchExecution(lStrUpdate,
						lBatchDetails);
				checkExecutionStatus(lExecutionStatus);
			}
			
		} catch (Exception e) {
			LOG.fatal("Exception in IndiaPostAutoBookingCancellation :: ", e);
		} finally {
			lmDataAccess.setConnection(null);
		}
	}

	private void checkExecutionStatus(final int... lExecutionStatus) throws SystemException {
		for (int i : lExecutionStatus) {
			if (i == 0) {
				throw new SystemException("930", "");
			}
		}
	}
}
