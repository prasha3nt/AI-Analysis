/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.mq;

import java.util.Properties;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;

import com.idal.gem.tools.ConfigReader;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class MessageUtility {
	private static Context namingContext = null;

	public static Context getNamingContext() throws NamingException{
		// Set up the namingContext for the JNDI lookup
       if(namingContext==null){
		final Properties env = new Properties();
        env.put(Context.INITIAL_CONTEXT_FACTORY, ConfigReader.getProperty("INITIAL_CONTEXT_FACTORY"));
        env.put(Context.PROVIDER_URL,System.getProperty("PROVIDER_URL"));
        env.put(Context.SECURITY_PRINCIPAL, ConfigReader.getProperty("DEFAULT_USERNAME"));
        env.put(Context.SECURITY_CREDENTIALS, ConfigReader.getProperty("DEFAULT_PASSWORD"));
        namingContext = new InitialContext(env);
       }
       return namingContext;
	}

	private MessageUtility() {

	}
}
