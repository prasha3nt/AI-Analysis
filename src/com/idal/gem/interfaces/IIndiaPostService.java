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

	public JSONObject searchPincode(String request) throws JSONException;
	public JSONObject retrieveTariff(String request) throws JSONException;
	public JSONObject bookParcel(String request) throws JSONException;
	public JSONObject trackArticle(String articleNumber) throws JSONException;
	public JSONObject cancelBooking(String articleNumber) throws JSONException;
	public JSONObject fetchDetails(String organizationId) throws JSONException;
	public JSONObject downloadLabel(String request) throws JSONException;
}
