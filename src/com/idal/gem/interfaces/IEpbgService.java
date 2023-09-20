/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.interfaces;

import java.io.FileOutputStream;
import java.util.Date;

import javax.ws.rs.core.Response;

import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.entities.ChallanMaster;
import com.idal.gem.entities.LedgerMaster;
import com.idal.gem.entities.LedgerRollup;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.SellerEpbgMaster;
import com.idal.gem.exception.SystemException;
import com.polaris.tools.LMDataAccessObject;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public interface IEpbgService {
	public JSONObject createChallan(ChallanMaster pChallanMaster) throws SystemException;
	public JSONObject updateChallan(ChallanMaster pChallanMaster) throws SystemException;
	public JSONObject createLedgerEntry(LedgerMaster pledgerMaster) throws SystemException;
	public JSONObject createLedgerRollup(LedgerRollup pLedgerRollup) throws SystemException;
	public JSONObject updateLedgerRollup(LedgerRollup pLedgerRollup) throws SystemException;
	public JSONObject updateSellerEpbgMaster(SellerEpbgMaster pSellerEpbgMaster) throws SystemException;
	public JSONObject addLedgerAndUpdateRollup(String pContractNumber) throws SystemException;
	public JSONObject checkEpbgStatus(String pContractNumber) throws SystemException;
	public JSONObject requestEpbg(String pContractNumber) throws SystemException;
	public FileOutputStream getEpbgPdf(String pOrganizationId, FileOutputStream pFileOutputStream);
	public JSONObject bidEpbgIntimitation(String contractNumber);
	public Response getEpbgPdf(String pOrganizationId);
	public Response getBidEpbgPdf(String pContractNumber);
	public boolean generateEpbgChallanPdf(String pChallanNumber, String pGemChallanNumber, Date pDate, boolean isNextChallanNeedToCreate);
	public Response getEpbgChallanPdf(String pChallanNumber);
	public int getEpbgChallanNumber() throws Exception;
	public ChallanMaster getChallan(String pChallanNumber) throws SystemException;
	public JSONObject getTaxPercentageByChallan(String pChallanNumber, String pState) throws Exception;
	public JSONObject initiateChallanPayment(String pInputDetails);
	public JSONObject updateChallanPaymentStatusByJsonResponse(String pInputDetails);
	public JSONObject updateChallanPaymentStatusByChallan(ChallanMaster pChallanMaster) throws SystemException, JSONException;
	public Response getEpbgChallanPaymentReceipt(String pChallanNumber);
	public Order checkBidEpbgStatus(Order pOrder) throws SystemException;
	public JSONObject getEpbgTdsDetails(String pRequestData);
	public JSONObject getEpbgTdsFy(String pRequestData);
	public Response getEpbgTdsCertificate(String pChallanNumber);
	public JSONObject insertChallanEinvoiceData(ChallanMaster pChallanMaster) throws JSONException, SystemException;
	public JSONObject epbgDetailsForAdmin(String pRequestData);
	public JSONObject generateEpbgEInvoice(String pRequest) throws JSONException;
	public Response getEpbgEinvoiceReceipt(String pChallanNumber);
	public JSONObject getAddressAfterEPBGEinvoice(String pRequest) throws JSONException;
	public JSONObject updateChallanPaymentStatusInTransactionEinvoice(ChallanMaster lChallanMaster) throws SystemException,JSONException;
	public JSONObject epbgEinvoiceDetailsForAdmin(String pRequestData) throws JSONException,SystemException;
	
}
