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
import java.util.Date;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.ProRata;
import com.idal.gem.entities.ServiceBillingCycle;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.EncryptionUtility;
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
public class ServiceInvoiceCreation {

	Logger logger = LogManager.getLogger(ServiceInvoiceCreation.class);

	@SuppressWarnings({ "unchecked", "rawtypes" })
	public void execute(ServiceBillingCycle pBillingCycle) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entered in ServiceInvoiceCreation for contract number :: ");
		}

		JSONObject payload = new JSONObject();
		try {
			String infiAuthToken = ConfigReader.getProperty(WorkflowConstants.INFI_AUTH_TOKEN);
			payload.put(LiteralConstants.CONTRACT_NUMBER, pBillingCycle.getContract_number());
			payload.put(WorkflowConstants.CONSIGNEE_POST_ID, pBillingCycle.getConsignee_post_id());

			JSONObject dispatchDetails = new JSONObject();
			dispatchDetails.put("shipped_at", StringUtils.getDateAsString(pBillingCycle.getShipment_at()));

			payload.put("dispatch_details", dispatchDetails);
			payload.put(WorkflowConstants.ACCOUNT_DETAILS_1, new JSONObject(pBillingCycle.getAccount_details()));
			payload.put(WorkflowConstants.BILLING_ADDRESS_1, new JSONObject(pBillingCycle.getBilling_address()));

			JSONObject invoice = new JSONObject();
			String lSellerTaxInvoiceFilePath = ConfigReader.getProperty(WorkflowConstants.FULFILMENT_BASE_URL)
					+ ConfigReader.getProperty("FMT_SERVICE_SELLER_TAX_INVOICE")
					+ pBillingCycle.getEncryptedBillingCycleId();
			invoice.put("seller_tax_invoice_url", lSellerTaxInvoiceFilePath);
			invoice.put(WorkflowConstants.NUMBER, pBillingCycle.getGemInvoiceNumber());

			JSONObject amount = new JSONObject();
			BigDecimal lNetPayableValue = pBillingCycle.getPro_rata().getValue();
			if (pBillingCycle.getCrac_deduction_amount() != null
					&& pBillingCycle.getCrac_deduction_amount().getValue() != null) {
				lNetPayableValue = pBillingCycle.getPro_rata().getValue()
						.subtract(pBillingCycle.getCrac_deduction_amount().getValue());
			}
			amount.put(WorkflowConstants.VALUE, lNetPayableValue);
			amount.put(WorkflowConstants.CURRENCY, pBillingCycle.getPro_rata().getCurrency());
			invoice.put(WorkflowConstants.BILLING_START_DATE, StringUtils.getDateAsString(pBillingCycle.getBilling_cycle_start_date()));
			invoice.put(WorkflowConstants.BILLING_END_DATE, StringUtils.getDateAsString(pBillingCycle.getBilling_cycle_end_date()));
			invoice.put(LiteralConstants.AMOUNT, amount);
			invoice.put("service_non_delivery_charges_included", true);
			invoice.put(WorkflowConstants.SELLER_INVOICE_NUMBER, pBillingCycle.getSeller_invoice_number());
			invoice.put(WorkflowConstants.INVOICED_AT, StringUtils.getDateAsString(pBillingCycle.getInvoice_date()));
			invoice.put("gem_invoice_date", StringUtils.getDateAsString(new Date()));
			invoice.put(LiteralConstants.URL, pBillingCycle.getInvoice_pdf_url());
			invoice.put(WorkflowConstants.GSTIN_LOWERCASE, pBillingCycle.getGstin());
			invoice.put(LiteralConstants.PLACE_OF_SUPPLY, pBillingCycle.getPlaceOfSupply());
			if (StringUtils.isNotBlank(pBillingCycle.getPlaceOfSupplyState())) {
				String[] lPlaceOfSupply = pBillingCycle.getPlaceOfSupplyState().split(" / ");
				invoice.put(LiteralConstants.PLACE_OF_SUUPLY_STATE, lPlaceOfSupply[0]);
				invoice.put(LiteralConstants.PLACE_OF_SUPPLY_STATE_CODE, lPlaceOfSupply[1]);
			}
			if (StringUtils.isNotBlank(pBillingCycle.getSupplyType())) {
				invoice.put(LiteralConstants.SUPPLY_TYPE, pBillingCycle.getSupplyType());
			}
			if (StringUtils.isNotBlank(pBillingCycle.geteInvoiceData())) {
				invoice.put(WorkflowConstants.EINVOICE_DATA, new JSONObject(pBillingCycle.geteInvoiceData()));
			}
			payload.put(WorkflowConstants.INVOICE, invoice);

			JSONArray items = new JSONArray();
			JSONObject item = new JSONObject();

			item.put(WorkflowConstants.ORDER_ITEM_ID, pBillingCycle.getOrder_item_id());

			JSONObject cgst = new JSONObject();
			cgst.put(WorkflowConstants.VALUE, pBillingCycle.getPro_rata().getCGST());
			cgst.put(WorkflowConstants.CURRENCY, pBillingCycle.getPro_rata().getCurrency());

			JSONObject sgst = new JSONObject();
			sgst.put(WorkflowConstants.VALUE, pBillingCycle.getPro_rata().getSGST());
			sgst.put(WorkflowConstants.CURRENCY, pBillingCycle.getPro_rata().getCurrency());

			JSONObject utgst = new JSONObject();
			utgst.put(WorkflowConstants.VALUE, pBillingCycle.getPro_rata().getUTGST());
			utgst.put(WorkflowConstants.CURRENCY, pBillingCycle.getPro_rata().getCurrency());

			JSONObject igst = new JSONObject();
			igst.put(WorkflowConstants.VALUE, pBillingCycle.getPro_rata().getIGST());
			igst.put(WorkflowConstants.CURRENCY, pBillingCycle.getPro_rata().getCurrency());

			JSONObject cess = new JSONObject();
			cess.put(WorkflowConstants.VALUE, pBillingCycle.getPro_rata().getCESS());
			cess.put(WorkflowConstants.CURRENCY, pBillingCycle.getPro_rata().getCurrency());

			JSONObject freight = new JSONObject();
			freight.put(WorkflowConstants.VALUE, pBillingCycle.getFreight().getTotalValue());
			freight.put(WorkflowConstants.CURRENCY, pBillingCycle.getFreight().getCurrency());

			JSONObject freight_cgst = new JSONObject();
			freight_cgst.put(WorkflowConstants.VALUE, pBillingCycle.getFreight().getCGST());
			freight_cgst.put(WorkflowConstants.CURRENCY, pBillingCycle.getFreight().getCurrency());

			JSONObject freight_sgst = new JSONObject();
			freight_sgst.put(WorkflowConstants.VALUE, pBillingCycle.getFreight().getSGST_UGST_IGST());
			freight_sgst.put(WorkflowConstants.CURRENCY, pBillingCycle.getFreight().getCurrency());

			JSONObject freight_cess = new JSONObject();
			freight_cess.put(WorkflowConstants.VALUE, pBillingCycle.getFreight().getCESS());
			freight_cess.put(WorkflowConstants.CURRENCY, pBillingCycle.getFreight().getCurrency());

			item.put(LiteralConstants.CGST, cgst);
			item.put(LiteralConstants.SGST, sgst);
			item.put("utgst", utgst);
			item.put(LiteralConstants.IGST, igst);
			item.put(LiteralConstants.CESS, cess);
			item.put(WorkflowConstants.FREIGHT, freight);
			item.put("freight_cgst", freight_cgst);
			item.put("freight_cess", freight_cess);
			item.put(LiteralConstants.FREIGHT_SGST, freight_sgst);
			ProRata lProRata = pBillingCycle.getPro_rata();
			if (lProRata != null) {
				item.put(WorkflowConstants.TAXABLE_AMOUNT, lProRata.getTaxableAmount());
				item.put(WorkflowConstants.TAX_RATE, lProRata.getTaxRate());
				item.put(WorkflowConstants.CESS_RATE, lProRata.getCessRate());
				item.put(WorkflowConstants.CESS_PER_QUANTUM, lProRata.getCessPerQuantum());
				item.put(WorkflowConstants.ROUNDING_OFF, lProRata.getRoundingOff());
				item.put(WorkflowConstants.CESS_AMOUNT, lProRata.getCessAmount());
			}
			items.put(item);

			payload.put(LiteralConstants.ITEMS, items);
			payload.put(WorkflowConstants.CONSIGNEE_POST_ID, pBillingCycle.getConsignee_post_id());
			payload.put(WorkflowConstants.BILLING_CYCLE_ID, pBillingCycle.getBilling_cycle_id());

			JSONObject objectToSend = new JSONObject();
			objectToSend.put(WorkflowConstants.PAYLOAD, payload);
			objectToSend.put(LiteralConstants.AUTH_TOKEN, infiAuthToken);

			LMDataAccessObject dataAccessObject = new LMDataAccessObject();
			String lQuery = "insert into service_invoice_notification(billing_cycle_id, url, input, status, `action`,`is_esign_done`) values (?,?,?,?,?,?)";
			List lQueryParams = new ArrayList<>();
			lQueryParams.add(pBillingCycle.getBilling_cycle_id());
			lQueryParams.add(ConfigReader.getProperty("infiInvoiceURL"));
			lQueryParams.add(objectToSend.toString());
			lQueryParams.add("New");
			lQueryParams.add("ServiceInvoiceCreation");
			lQueryParams.add("0");

			dataAccessObject.executeUpdate(lQuery, lQueryParams);
			serviceInvoiceNotificationInsert(dataAccessObject, lQuery, pBillingCycle.getBilling_cycle_id(), objectToSend,
					pBillingCycle.getConsignee_post_id());
		} catch (Exception exception) {
			logger.fatal("Exception in ServiceInvoiceCreation :: ", exception);
		}
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private void serviceInvoiceNotificationInsert(LMDataAccessObject dataAccessObject, String query,
			int pBillingCycleId, JSONObject objectToSend, String pConsigneePostId) throws Exception {
		String lPaymentMode = WorkflowConstants.RAIL;
		String lRequestType = "INVOICE";
		String lClientId = "Fulfilment";
		Long lTimeStamp = new Date().getTime();

		StringBuilder lCheckSumInputString = new StringBuilder();
		lCheckSumInputString.append(lPaymentMode);
		lCheckSumInputString.append(lRequestType);
		lCheckSumInputString.append(lClientId);
		lCheckSumInputString.append(ConfigReader.getProperty(LiteralConstants.PAYMENT_SYSTEM_INVOICE_PUSH_CHECKSUM_CONSTANT));
		lCheckSumInputString.append(lTimeStamp.toString());
		lCheckSumInputString.append(pConsigneePostId);
		lCheckSumInputString.append(pBillingCycleId);

		String checkSum = EncryptionUtility.paymentCheckSumLogic(lCheckSumInputString.toString());

		objectToSend.put(LiteralConstants.REQUEST_TYPE, lRequestType);
		objectToSend.put("PAYMENT_MODE", lPaymentMode);
		objectToSend.put("USER_ID", pConsigneePostId);
		objectToSend.put(LiteralConstants.TIMESTAMP, lTimeStamp.toString());
		objectToSend.put(LiteralConstants.CHECKSUM, checkSum);
		objectToSend.put("GEM_UID", String.valueOf(pBillingCycleId));
		objectToSend.put(LiteralConstants.CLIENT_ID, lClientId);

		String paymentURL = ConfigReader.getProperty(LiteralConstants.PAYMENT_SYSTEM_INVOICE_PUSH_URL);
		List lQueryParam = new ArrayList<>();
		lQueryParam.add(pBillingCycleId);
		lQueryParam.add(paymentURL);
		lQueryParam.add(objectToSend.toString());
		lQueryParam.add("New");
		lQueryParam.add("ServiceInvoiceCreation");
		lQueryParam.add("0");

		dataAccessObject.executeUpdate(query, lQueryParam);
	}
}
