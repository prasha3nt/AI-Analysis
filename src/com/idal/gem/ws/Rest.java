/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.ws;

import java.util.HashSet;
import java.util.Set;

import javax.ws.rs.ApplicationPath;
import javax.ws.rs.core.Application;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
@ApplicationPath("/rest")
public class Rest extends Application {

	private Set<Object> singletons = new HashSet<Object>();
	private Set<Class<?>> classes = new HashSet<Class<?>>();

	public Rest() {
		singletons.add(new OrderService());
		singletons.add(new ShipmentService());
		singletons.add(new UtilWS());
		singletons.add(new ExcelService());
		singletons.add(new EpbgService());
		singletons.add(new OemService());
		singletons.add(new CautionMoneyService());
		singletons.add(new EsignService());
		singletons.add(new IndiaPostService()); /* Added as part of changes for GEMFMT-1804 - Integration with India Post */
		singletons.add(new IncidentManagementService()); /* Added as part of changes for FMT-IM separation */
	}

	@Override
	public Set<Class<?>> getClasses() {
		return classes;
	}

	@Override
	public Set<Object> getSingletons() {
		return singletons;
	}

}
