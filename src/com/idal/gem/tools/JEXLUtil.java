/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.tools;

import org.apache.commons.jexl3.JexlBuilder;
import org.apache.commons.jexl3.JexlContext;
import org.apache.commons.jexl3.JexlEngine;
import org.apache.commons.jexl3.JexlExpression;
import org.apache.commons.jexl3.JexlScript;
import org.apache.commons.jexl3.JxltEngine;
import org.apache.commons.jexl3.MapContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.idal.gem.entities.Entity;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.entities.WorkflowConfig;
import com.idal.gem.entities.WorkflowPK;
import com.idal.gem.exception.SystemException;
import com.idal.gem.ws.WorkflowService;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class JEXLUtil {
	private static final Logger logger = LogManager.getLogger(JEXLUtil.class.getName());
	private static JexlEngine ENGINE = new JexlBuilder().silent(false).cache(128).strict(true).create();

	private static final JEXLUtil jexlUtil = new JEXLUtil();

	private JEXLUtil() {

	}

	public static JEXLUtil getInstance() {
		return JEXLUtil.jexlUtil;
	}

	public Object parseTemplate(String pTemplate, JexlContext pContext) {
		JxltEngine JXLT = ENGINE.createJxltEngine();
		JxltEngine.Expression lExpression = JXLT.createExpression(pTemplate);
		Object lResult = lExpression.evaluate(pContext);
		return lResult;
	}

	public Object parseTemplate(String pTemplate, Entity pEntity) {
		JxltEngine JXLT = ENGINE.createJxltEngine();
		JxltEngine.Expression lExpression = JXLT.createExpression(pTemplate);
		JexlContext context = new MapContext();
		context.set("entity", pEntity);
		Object lResult = lExpression.evaluate(context);
		return lResult;
	}

	public boolean evaluateWorkflowRule(WFEntity pWFEntity, WorkflowConfig pWorkflowConfig) throws SystemException {
		logger.entry();
		logger.debug("pWFEntity" + pWFEntity + " pWorkflowConfig " + pWorkflowConfig);
		boolean lResult = true;
		try {
			JexlContext context = buildJEXLContext(pWFEntity);
			// JexlEngine jexl = new JexlBuilder().create();
			String jexlExp = pWorkflowConfig.getExpression();
			if (pWorkflowConfig.getRuleType().equalsIgnoreCase("expression")) {
				JexlExpression e = ENGINE.createExpression(jexlExp);
				lResult = (Boolean) e.evaluate(context);
				logger.info("Rule Result : " + lResult);
			} else {
				JexlScript jc = ENGINE.createScript(jexlExp);
				Object result = jc.execute(context);
				if (result instanceof String[]) {
					String[] lResultArray = (String[]) result;
					if (lResultArray.length < 2) {
						throw new SystemException("104", new Throwable());
					}
					pWFEntity.setWfStage(lResultArray[0]);
					pWFEntity.setWfStatus(lResultArray[1]);
					logger.info("Rule Result : " + lResultArray[0] + "--> " + lResultArray[1]);
				} else {
					throw new SystemException("104", new Throwable());
				}

			}
		} catch (Exception e) {
			logger.fatal(e);
			throw new SystemException("150", e);
		}
		return lResult;
	}

	private JexlContext buildJEXLContext(Entity pEntity) {
		JexlContext context = new MapContext();
		context.set("entity", pEntity);
		context.set("WorkflowConstats", WorkflowConstants.class);
		return context;
	}

	public static void main(String[] args) throws SystemException {
		//WFEntity lead = new WFEntity();
		//lead.setWfAction("CreateSales");
		//lead.setWfStage(1);
		//lead.setWfStatus(1);
		//lead.setAREA("vasai");

		WorkflowConfig lWorkflowConfig = new WorkflowConfig();
		lWorkflowConfig.setExpression(
				" if(entity.wfAction == 'CreateSales' ){ return [2,1] } else if (entity.wfAction == 'Followup'){ return [1,5] }else if(entity.wfAction == 'NotIntrested'){ return [5,5] }");
		lWorkflowConfig.setProject("MW_LEAD");
		lWorkflowConfig.setRuleType("expression1");
		lWorkflowConfig.setWFStage("1");
		lWorkflowConfig.setWFStatus("1");
		WorkflowPK lWFPK = lWorkflowConfig.getWorkflowPK();
		WorkflowService lWFService = WorkflowService.getInstance();
		lWFService.putWorkflowConfig(lWFPK, lWorkflowConfig);

		System.out.println("Piy,abc".split(",").length);

		boolean lResult = lWFService.route(null);
		System.out.println("Result " + lResult);
		//System.out.println("Stage : " + lead.getWfStage() + " ---> Status : " + lead.getWfStatus());

	}

}
