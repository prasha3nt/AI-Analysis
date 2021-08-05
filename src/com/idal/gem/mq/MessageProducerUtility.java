/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.mq;

import java.util.ArrayList;

import javax.jms.Connection;
import javax.jms.ConnectionFactory;
import javax.jms.DeliveryMode;
import javax.jms.MessageProducer;
import javax.jms.ObjectMessage;
import javax.jms.Queue;
import javax.jms.QueueSession;
import javax.jms.Session;
import javax.naming.Context;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.idal.gem.exception.SystemException;
import com.idal.gem.tools.ConfigReader;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class MessageProducerUtility {

	private static final Logger logger = LogManager.getLogger(MessageProducerUtility.class.getName());

	public static void sendMessage(ArrayList<Object> message) throws SystemException {
		if (logger.isDebugEnabled())
			logger.debug("Entered sendMessage..." + message);
		Context namingContext = null;
		Connection connection = null;
		Session session = null;
		Queue queue = null;
		MessageProducer messageProducer = null;
		try {
			String userName = ConfigReader.getProperty("DEFAULT_USERNAME");
			String password = ConfigReader.getProperty("DEFAULT_PASSWORD");
			namingContext = MessageUtility.getNamingContext();
			// Perform the JNDI lookups
			ConnectionFactory connectionFactory = (ConnectionFactory) namingContext
					.lookup(ConfigReader.getProperty("DEFAULT_CONNECTION_FACTORY"));
			queue = (Queue) namingContext.lookup(ConfigReader.getProperty("DEFAULT_DESTINATION"));
			connection = connectionFactory.createConnection(userName, password);
			session = connection.createSession(false, QueueSession.CLIENT_ACKNOWLEDGE);
			messageProducer = session.createProducer(queue);
			messageProducer.setDeliveryMode(DeliveryMode.PERSISTENT);
			ObjectMessage objectMessage = session.createObjectMessage();
			objectMessage.setObject(message);
			messageProducer.send(objectMessage);
			if (logger.isDebugEnabled())
				logger.debug("Message sent to MQ " + message);
		} catch (Exception e) {
			logger.fatal("Exception in Sending message to MQ", e);
			throw new SystemException("100", e);
		} finally {
			try {
				if (session != null) {
					session.close();
				}
				if (connection != null) {
					connection.close();
				}
			} catch (Exception e) {
				logger.fatal("Exception in sendMessage : ", e);
			}
		}
	}
}