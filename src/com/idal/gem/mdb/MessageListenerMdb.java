/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.mdb;

import java.util.ArrayList;

import javax.ejb.ActivationConfigProperty;
import javax.ejb.EJBException;
import javax.ejb.MessageDriven;
import javax.ejb.MessageDrivenContext;
import javax.ejb.TransactionManagement;
import javax.ejb.TransactionManagementType;
import javax.jms.JMSException;
import javax.jms.Message;
import javax.jms.MessageListener;
import javax.jms.ObjectMessage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.idal.gem.entities.WFEntity;
import javax.ejb.MessageDrivenBean;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.tools.ServiceUtil;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * Message-Driven Bean implementation class for: MessageListenerMdb
 */
@MessageDriven(activationConfig = {
		@ActivationConfigProperty(propertyName = "destinationLookup", propertyValue = "queue/OrderFulfillmentQueue"),
		@ActivationConfigProperty(propertyName = "destinationType", propertyValue = "javax.jms.Queue"),
		@ActivationConfigProperty(propertyName = "acknowledgeMode", propertyValue = "client"),
		@ActivationConfigProperty(propertyName = "minSession", propertyValue = "1"),
		@ActivationConfigProperty(propertyName = "maxSession", propertyValue = "1"),
		@ActivationConfigProperty(propertyName = "reconnectInterval", propertyValue = "5") })
@TransactionManagement(value = TransactionManagementType.BEAN)
public class MessageListenerMdb implements MessageDrivenBean, MessageListener {

	private static final long serialVersionUID = -8439071078088339601L;
	private static final Logger logger = LogManager.getLogger(MessageListenerMdb.class.getName());
	private MessageDrivenContext messageDrivenContext;

	public MessageListenerMdb() {
		if (logger.isDebugEnabled())
			logger.debug("Started MDB");
	}

	public void onMessage(Message message) {
		if (logger.isDebugEnabled())
			logger.debug("Entered onMessage message received" + message);
		if (message != null && message instanceof ObjectMessage) {
			ObjectMessage objectMessage = (ObjectMessage) message;
			try {
				if (logger.isDebugEnabled())
					logger.debug("Text Received--" + objectMessage.getObject());
				Object object = objectMessage.getObject();
				if (object != null && object instanceof ArrayList) {
					ArrayList<Object> listMessage = (ArrayList<Object>) object;
					IWorkflowEvent lWorkflowEvent = (IWorkflowEvent) ServiceUtil.getInstance()
							.getBean((String) listMessage.get(0));
					lWorkflowEvent.execute((WFEntity) listMessage.get(1));
				}
				message.acknowledge();
			} catch (JMSException e) {
				logger.fatal("JMS Exception in MessageListenerMDB ", e);
				// messageDrivenContext.setRollbackOnly();
				try {
					message.acknowledge();
				} catch (JMSException e1) {
					logger.fatal("JMS Exception in MessageListenerMDB ", e1);
				}
			} catch (Exception e) {
				logger.fatal("Exception in MessageListenerMDB", e);
				// messageDrivenContext.setRollbackOnly();
				try {
					message.acknowledge();
				} catch (JMSException e1) {
					logger.fatal("JMS Exception in MessageListenerMDB ", e1);
				}
			}
		}
	}

	@Override
	public void ejbRemove() throws EJBException {

	}

	@Override
	public void setMessageDrivenContext(MessageDrivenContext arg0) throws EJBException {
		this.messageDrivenContext = arg0;
	}

}
