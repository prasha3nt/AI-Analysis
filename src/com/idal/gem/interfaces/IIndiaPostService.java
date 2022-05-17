/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.interfaces;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * @author Intellect Design Arena
 */
public interface IIndiaPostService {

	/**
	 * Retrieval of data for pincodes being searched from India Post.
	 *
	 * @param request - source and destination pincode
	 * @return
	 * @throws JSONException
	 */
	JSONObject searchPincode(String pRequest) throws JSONException;
	
	/**
	 * Retrieval of tariff details from India Post,
	 * based on the data being provided - weight, length, breadth, height.
	 *  
	 * @param pRequest - data having pincode and dimension details
	 * @return
	 * @throws JSONException
	 */
	JSONObject retrieveTariff(String pRequest) throws JSONException;
	
	/**
	 * Booking parcel from India post, the parcel can either be dropped or picked up.
	 * 
	 * @param pRequest - booking data
	 * @return
	 * @throws JSONException
	 */
	JSONObject bookParcel(String pRequest) throws JSONException;
	
	/**
	 * Fetching details of parcels booked from India post for respective users.
	 * 
	 * @param pOrganizationId - organizationId of the logged in user
	 * @return
	 * @throws JSONException
	 */
	JSONObject fetchDetails(String pOrganizationId) throws JSONException;
	
	/**
	 * Tracking details of an article booked from India post.
	 * 
	 * @param pArticleNumber - article number generated
	 * @param pStatus - status of tracking id
	 * @param pUpdateFlag - flag to update data in database or not
	 * @return
	 * @throws JSONException
	 */
	JSONObject trackArticle(String pArticleNumber, String pStatus, boolean pUpdateFlag) throws JSONException;
	
	/**
	 * Cancellation of booking of an article booked from India post.
	 * 
	 * @param pArticleNumber - article number generated
	 * @param pUpdateBypassed - flag to update data in database or not
	 * @return
	 * @throws JSONException
	 */
	JSONObject cancelBooking(String pArticleNumber, boolean pUpdateBypassed) throws JSONException;
	
	/**
	 * Label generation for details of booking of an article from India post.
	 * 
	 * @param pRequest
	 * @return
	 * @throws JSONException
	 */
	JSONObject downloadLabel(String pRequest) throws JSONException;
}
