/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.events;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.ChallanMaster;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class ChallanPaid implements IWorkflowEvent {
	private static final Logger logger = LogManager.getLogger(ChallanPaid.class);

	@Override
	public void execute(WFEntity pEntity) throws SystemException {
		this.doChallanPaidPostProcess(pEntity);
	}

	private void doChallanPaidPostProcess(WFEntity pWfEntity) throws SystemException {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in doChallanPaidPostProcess : " + pWfEntity);
		}

		ChallanMaster lChallanMaster = (ChallanMaster) pWfEntity;
		if (StringUtils.isNotBlank(lChallanMaster.getWfStage()) && StringUtils.isNotBlank(lChallanMaster.getWfStatus())
				&& lChallanMaster.getWfStage().equals(WorkflowConstants.GEM_CHALLAN_STAGE_CHALLAN_PAID)
				&& lChallanMaster.getWfStatus().equals(WorkflowConstants.GEM_CHALLAN_STATUS_CHALLAN_PAID)) {
			try {
				LMDataAccessObject lmDataAccessObject = new LMDataAccessObject();
				String lLedgerRollupSelectQuery = "select * from ot_ledger_rollup where organization_id = ? for update";
				List<String> lSelectInputParam = new ArrayList<>();
				lSelectInputParam.add(lChallanMaster.getOrganizationId());
				List<HashMap<String, Object>> lDataList = lmDataAccessObject
						.fetchValues(lLedgerRollupSelectQuery.toString(), lSelectInputParam);
				if (StringUtils.isNotEmpty(lDataList)) {
					HashMap<String, Object> lDataMap = lDataList.get(0);
					BigDecimal lNetDebitAmount = new BigDecimal(lDataMap.get(LiteralConstants.NET_DEBIT_AMOUNT).toString());
					BigDecimal lEpbgExaustedLimit = new BigDecimal(lDataMap.get(LiteralConstants.EPBG_EXAUSTED_LIMIT).toString());
					BigDecimal lChallanAmount = lChallanMaster.getChallanAmount();
					BigDecimal lUpdatedNetDebitAmount = lNetDebitAmount.add(lChallanAmount).setScale(2,
							BigDecimal.ROUND_HALF_EVEN);
					BigDecimal lUpdatedEpbgExaustedLimit = lEpbgExaustedLimit.subtract(lChallanAmount).setScale(2,
							BigDecimal.ROUND_HALF_EVEN);

					StringBuilder lLedgerRollupUpdateQuery = new StringBuilder("update ot_ledger_rollup set ");
					lLedgerRollupUpdateQuery.append("net_debit_amount = ?, epbg_exausted_limit = ? ");
					lLedgerRollupUpdateQuery.append("where organization_id = ?");
					List<String> lUpdateInputParam = new ArrayList<>();
					lUpdateInputParam.add(lUpdatedNetDebitAmount.toString());
					lUpdateInputParam.add(lUpdatedEpbgExaustedLimit.toString());
					lUpdateInputParam.add(lChallanMaster.getOrganizationId());
					int lNoOfRowInserted = lmDataAccessObject.executeUpdate(lLedgerRollupUpdateQuery.toString(),
							lUpdateInputParam);
					if (lNoOfRowInserted < 0) {
						throw new SystemException("Exception in ChallanPaid event : doChallanPaidPostProcess : ", "");
					}
				}
			} catch (Exception e) {
				throw new SystemException("Exception in ChallanPaid event : doChallanPaidPostProcess :: ", e);
			}
		}

		if (logger.isDebugEnabled()) {
			logger.debug("Leaving doChallanPaidPostProcess : " + pWfEntity);
		}
	}
}
