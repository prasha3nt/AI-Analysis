/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.dms;

import java.io.File;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.allcolor.yahp.converter.CYaHPConverter;
import org.allcolor.yahp.converter.IHtmlToPdfTransformer;

import com.idal.gem.dms.interfaces.IDMSConnector;
import com.idal.gem.exception.SystemException;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.DmsConfigReader;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class IFileDMSConnector implements IDMSConnector {

	@Override
	public void upload(OutputStream out, String invoiceHTml) throws Exception {
		CYaHPConverter lConverter = new CYaHPConverter();
		try {

			List headerFooterList = new ArrayList();
			Map properties = new HashMap();
			properties.put(IHtmlToPdfTransformer.PDF_RENDERER_CLASS, IHtmlToPdfTransformer.FLYINGSAUCER_PDF_RENDERER);
			String fontsPath = ConfigReader.getProperty("fontsPath");
			File dir = new File(fontsPath);
			properties.put(IHtmlToPdfTransformer.FOP_TTF_FONT_PATH, fontsPath);
			lConverter.convertToPdf(invoiceHTml, IHtmlToPdfTransformer.A4P, headerFooterList,
					DmsConfigReader.getProperty("urlBase"), out, properties);
			out.flush();
			out.close();

		} catch (Exception e) {
			throw new SystemException("300", e);
		} finally {
			if (lConverter != null)
				CYaHPConverter.destroy();
		}

	}

}
