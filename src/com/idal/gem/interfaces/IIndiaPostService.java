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

public interface IIndiaPostService {

	/**
	 * Retrieval of data for pincodes being searched from India Post.
	 *
	 * @param request - source and destination pincode, is validated and post validation the pincode is sent to the client to get the details
	 * @return
	 * @throws JSONException
	 */
	public JSONObject searchPincode(String request) throws JSONException;
	
	/**
	 * Retrieval of tariff details from India Post,
	 * based on the data being provided - weight, length, breadth, height.
	 *  
	 * @param request - data having pincode and dimension details to validate and fetch the tariffs details
	 * @return
	 * @throws JSONException
	 */
	public JSONObject retrieveTariff(String request) throws JSONException;
	
	/**
	 * Booking parcel from India post, the parcel can either be dropped or picked up.
	 * 
	 * @param request - data constitutes pincode, package dimensions, sender details, receiver and/or pickup details
	 * @return
	 * @throws JSONException
	 */
	public JSONObject bookParcel(String request) throws JSONException;
	
	/**
	 * Fetching details of parcels booked from India post for respective users.
	 * 
	 * @param organizationId - organizationId of the logged in user
	 * @return
	 * @throws JSONException
	 */
	public JSONObject fetchDetails(String organizationId) throws JSONException;
	
	/**
	 * Tracking details of an article booked from India post.
	 * 
	 * @param articleNumber - article number generated while booking the parcels from India post
	 * @return
	 * @throws JSONException
	 */
	public JSONObject trackArticle(String articleNumber) throws JSONException;
	
	/**
	 * Cancellation of booking of an article booked from India post.
	 *  
	 * @param articleNumber
	 * @return
	 * @throws JSONException
	 */
	public JSONObject cancelBooking(String articleNumber) throws JSONException;
	
	/**
	 * Label generation for details of booking of an article from India post.
	 * 
	 * @param request
	 * @return
	 * @throws JSONException
	 */
	public JSONObject downloadLabel(String request) throws JSONException;
}
