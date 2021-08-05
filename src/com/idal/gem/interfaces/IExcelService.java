/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.interfaces;

import java.io.File;

import org.jboss.resteasy.plugins.providers.multipart.MultipartFormDataInput;
import org.json.JSONObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public interface IExcelService {
	public File downloadConsumableExcelSheet(JSONObject pConsumableDetailJson);
	public JSONObject uploadConsumableExcelSheet(MultipartFormDataInput pMultipartFormDataInput);
	public void downloadLogExcelSheet(String pServiceLogDetails);
	public JSONObject uploadLogExcelSheet(MultipartFormDataInput pMultipartFormDataInput);
}
