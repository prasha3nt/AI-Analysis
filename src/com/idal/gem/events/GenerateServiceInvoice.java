/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.events;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.OutputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.Writer;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.allcolor.yahp.converter.CYaHPConverter;
import org.allcolor.yahp.converter.IHtmlToPdfTransformer;
import org.allcolor.yahp.converter.IHtmlToPdfTransformer.CConvertException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.Consignee;
import com.idal.gem.entities.MinWage;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.OrderItem;
import com.idal.gem.entities.ServiceBillingCycle;
import com.idal.gem.entities.WFEntity;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;
import com.polaris.tools.LMDataAccessObject;

import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateException;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class GenerateServiceInvoice implements IWorkflowEvent {

	private static final Logger logger = LogManager.getLogger(GenerateServiceInvoice.class);

	public void execute(WFEntity entity) {
        // Do Nothing
	}

	public void startGeneratePDF(Order pOrder, ServiceBillingCycle pServiceBillingcycle) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in GenerateServiceInvoice start method :: ");
		}

		String fileName = String.valueOf(pServiceBillingcycle.getBilling_cycle_id()) + ".pdf";
		String basePath = ConfigReader.getProperty(WorkflowConstants.NAS_FILE_STORE_BASE_PATH);
		Calendar calendar = new GregorianCalendar();
		calendar.setTime(pServiceBillingcycle.getInvoice_date());
		String year = String.valueOf(calendar.get(Calendar.YEAR));
		String lFilePath = ConfigReader.getProperty("nasServiceInvoiceFilePath");
		String filePath = basePath+year+lFilePath;
		String templatePath = ConfigReader.getProperty("ServiceInvoiceTemplatePath");

		try {
			generateServiceInvoice(pServiceBillingcycle, pOrder, templatePath, filePath, fileName);
		} catch (Exception exception) {
			logger.fatal("Exception while generate Invoice  ", exception);
		}
	}

	public static void generateServiceInvoice(ServiceBillingCycle pServiceBillingCycle, Order pOrder,
			String pServiceInvoiceTemplatePath, String folderPath, String fileName)
			throws SystemException, JSONException, CConvertException {
		if (logger.isDebugEnabled())
			logger.debug("Entering generateServiceInvoice: " + pServiceBillingCycle.getBilling_cycle_id());
		File invoiceTemplateFile = new File(pServiceInvoiceTemplatePath);
		String tempString = "";
		StringBuilder sb = new StringBuilder();
		try (FileReader reader = new FileReader(invoiceTemplateFile)) {
			BufferedReader br = new BufferedReader(reader);
			while ((tempString = br.readLine()) != null) {
				sb.append(tempString);
			}
			br.close();
			// call generatePDF method to generate the invoice PDF
			generatePDF(applyTemplate(sb.toString(), getJsonForTemplate(pServiceBillingCycle, pOrder)), folderPath,
					fileName, pServiceBillingCycle.getInvoice_date(), pServiceBillingCycle.getBilling_cycle_id());
			if (logger.isDebugEnabled())
				logger.debug("Leaving generateShipmentInvoice: " + pServiceBillingCycle.getBilling_cycle_id());
		} catch (IOException e) {
			logger.fatal("Exception in generateInvoice: ", e);
			throw new SystemException("300", e);
		}
	}

	public static Map<String, Object> getJsonForTemplate(ServiceBillingCycle pServiceBillingCycle, Order pOrder) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in getJsonForTemplate for billing cycle number "
					+ pServiceBillingCycle.getBilling_cycle_id());
		}
		JSONObject lBillingAddress = null;
		JSONObject templateData = new JSONObject();
		Consignee lConsignee = null;
		OrderItem lOrderItem = null;
		String pattern = LiteralConstants.DATE_PATTERN;
		SimpleDateFormat simpleDateFormat = new SimpleDateFormat(pattern);
		Map<String, Object> dataMap = new HashMap<String, Object>();
		try {
			lBillingAddress = new JSONObject(pServiceBillingCycle.getBilling_address());
		} catch (JSONException jsonException) {
			logger.fatal("Exception in converting the billing address and account details into json obect :: ",
					jsonException);
		}
		try {
			List<Consignee> lConsigneeList = pOrder.getConsignees();
			for (Consignee lTempConsignee : lConsigneeList) {
				if (lTempConsignee.getArx_user_id().equals(pServiceBillingCycle.getConsignee_arx_id())) {
					lConsignee = lTempConsignee;
					break;
				}
			}
			List<OrderItem> lOrderItemList = pOrder.getOrderItems();
			for (OrderItem lTempOrderItem : lOrderItemList) {
				if (lTempOrderItem.getItemId().equals(pServiceBillingCycle.getOrder_item_id())) {
					lOrderItem = lTempOrderItem;
					break;
				}
			}
			templateData.put(WorkflowConstants.IS_COMPOSITION_SCHEME,
					pServiceBillingCycle.getIsCompositionScheme() != null
							? pServiceBillingCycle.getIsCompositionScheme()
							: false);
			templateData.put(WorkflowConstants.IS_UNREGISTERED_SELLER,
					pServiceBillingCycle.getIsUnregisteredSeller() != null
							? pServiceBillingCycle.getIsUnregisteredSeller()
							: false);
			templateData.put(WorkflowConstants.IS_NORMAL_TAX_PAYER,
					pServiceBillingCycle.getIsNormalTaxPayer() != null ? pServiceBillingCycle.getIsNormalTaxPayer()
							: false);
			if (StringUtils.isNotBlank(pServiceBillingCycle.geteInvoiceData())) {
				JSONObject eInvoiceData = new JSONObject(pServiceBillingCycle.geteInvoiceData());
				String lTurnOverAmount = eInvoiceData.optString(WorkflowConstants.TURNOVER, "0.0");
				templateData.put(WorkflowConstants.TURNOVER_AMOUNT, lTurnOverAmount);
			} else {
				templateData.put(WorkflowConstants.TURNOVER_AMOUNT, "0.0");
			}
			
			templateData.put(WorkflowConstants.DECLARATION_TYPE,
					StringUtils.isNotBlank(pServiceBillingCycle.getDeclarationType())
							? pServiceBillingCycle.getDeclarationType()
							: "");
			// add gem logo path in invoiceTemplateJson
			templateData.put(WorkflowConstants.GEM_IMAGE_LOGO_PATH, ConfigReader.getProperty(WorkflowConstants.GEM_LOGO_PATH));
			// add akam logo path in invoiceTemplateJson
			templateData.put(WorkflowConstants.AKAM_LOGO_PATH, ConfigReader.getProperty(WorkflowConstants.AKAM_LOGO_PATH_1));
			// setting empty string to any json value of billing address.
			if (!lBillingAddress.has(WorkflowConstants.BUILDING))
				lBillingAddress.put(WorkflowConstants.BUILDING, "");
			if (!lBillingAddress.has(WorkflowConstants.FLAT_DOOR_BLOCK))
				lBillingAddress.put(WorkflowConstants.FLAT_DOOR_BLOCK, "");
			if (!lBillingAddress.has(WorkflowConstants.ROAD_STREET_POST))
				lBillingAddress.put(WorkflowConstants.ROAD_STREET_POST, "");
			if (!lBillingAddress.has(WorkflowConstants.AREA_LOCALITY))
				lBillingAddress.put(WorkflowConstants.AREA_LOCALITY, "");
			if (!lBillingAddress.has(WorkflowConstants.TOWN_CITY_DISTRICT))
				lBillingAddress.put(WorkflowConstants.TOWN_CITY_DISTRICT, "");
			if (!lBillingAddress.has(WorkflowConstants.STATE))
				lBillingAddress.put(WorkflowConstants.STATE, "");
			if (!lBillingAddress.has(WorkflowConstants.PINCODE_1))
				lBillingAddress.put(WorkflowConstants.PINCODE_1, "");
			if (!lBillingAddress.has(WorkflowConstants.EMAILID))
				lBillingAddress.put(WorkflowConstants.EMAILID, "");
			if (!lBillingAddress.has(WorkflowConstants.MOBILE_NO))
				lBillingAddress.put(WorkflowConstants.MOBILE_NO, "");
			if (lBillingAddress.has(WorkflowConstants.GSTIN_1))
				lBillingAddress.put(WorkflowConstants.GSTIN_1, lBillingAddress.get(WorkflowConstants.GSTIN_1));
			else if (lBillingAddress.has(WorkflowConstants.GSTIN_LOWERCASE))
				lBillingAddress.put(WorkflowConstants.GSTIN_1, lBillingAddress.get(WorkflowConstants.GSTIN_LOWERCASE));
			else if (lBillingAddress.has(WorkflowConstants.GSTIN))
				lBillingAddress.put(WorkflowConstants.GSTIN_1, lBillingAddress.get(WorkflowConstants.GSTIN));
			else
				lBillingAddress.put(WorkflowConstants.GSTIN_1, "");

			templateData.put(WorkflowConstants.BILLING_ADDRESS, lBillingAddress);
			templateData.put("gemInvoiceNumber", pServiceBillingCycle.getGemInvoiceNumber());
			templateData.put(LiteralConstants.CONTRACT_NUMBER, pOrder.getContract().getNumber());
			templateData.put("contract_generate_date", simpleDateFormat.format(pOrder.getCreateOn()));
			templateData.put(LiteralConstants.CONTRACT_START_DATE, simpleDateFormat.format(pOrder.getContract().getStart_date()));
			templateData.put(LiteralConstants.CONTRACT_END_DATE, simpleDateFormat.format(pOrder.getContract().getEnd_date()));
			templateData.put(LiteralConstants.BILLING_CYCLE_START_DATE,
					simpleDateFormat.format(pServiceBillingCycle.getBilling_cycle_start_date()));
			templateData.put(WorkflowConstants.BILLING_CYCLE_END_DATE,
					simpleDateFormat.format(pServiceBillingCycle.getBilling_cycle_end_date()));
			String sellerTaxInvoiceUrl = ConfigReader.getProperty(WorkflowConstants.FULFILMENT_BASE_URL)
					+ ConfigReader.getProperty("FMT_SERVICE_SELLER_TAX_INVOICE")
					+ pServiceBillingCycle.getEncryptedBillingCycleId();
			templateData.put(WorkflowConstants.SELLER_TAX_INVOICE_URL, sellerTaxInvoiceUrl);
			templateData.put(LiteralConstants.SELLER_INVOICE_DOCUMENT_PATH, pServiceBillingCycle.getSeller_invoice_document_path());
			templateData.put(WorkflowConstants.BUYER_LOWERCASE, pOrder.getBuyer());
			templateData.put(WorkflowConstants.SELLER_LOWERCASE, pOrder.getSeller());
			templateData.put(WorkflowConstants.CONSIGNEE, lConsignee);
			templateData.put(WorkflowConstants.SELLER_INVOICE_NUMBER, pServiceBillingCycle.getSeller_invoice_number());
			templateData.put(LiteralConstants.INVOICE_DATE, simpleDateFormat.format(pServiceBillingCycle.getInvoice_date()));
			templateData.put(LiteralConstants.TITLE, lOrderItem.getTitle());
			templateData.put(LiteralConstants.PLACE_OF_SUPPLY, pServiceBillingCycle.getPlaceOfSupply());
			templateData.put(LiteralConstants.PLACE_OF_SUUPLY_STATE, pServiceBillingCycle.getPlaceOfSupplyState());
			if (StringUtils.isNotBlank(pServiceBillingCycle.getPosGstin())) {
				templateData.put(LiteralConstants.POS_GSTIN, pServiceBillingCycle.getPosGstin());
			} else {
				templateData.put(LiteralConstants.POS_GSTIN, "");
			}

			templateData.put(LiteralConstants.SUPPLY_TYPE, pServiceBillingCycle.getSupplyType());
			templateData.put("pro_rata_value",
					pServiceBillingCycle.getPro_rata().getValue().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
			templateData.put("pro_rata_cgst_value",
					pServiceBillingCycle.getPro_rata().getCGST().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
			templateData.put("pro_rata_sgst_value",
					pServiceBillingCycle.getPro_rata().getSGST().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
			templateData.put("pro_rata_igst_value",
					pServiceBillingCycle.getPro_rata().getIGST().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
			templateData.put("pro_rata_cess_amount", pServiceBillingCycle.getPro_rata().getCessAmount()
					.setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
			templateData.put("pro_rata_cess_value",
					pServiceBillingCycle.getPro_rata().getCESS().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
			templateData.put("pro_rata_taxable_amount_name_value", pServiceBillingCycle.getPro_rata().getTaxableAmount()
					.setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
			templateData.put("pro_rata_tax_rate_name_value",
					pServiceBillingCycle.getPro_rata().getTaxRate().toString());
			templateData.put("pro_rata_cess_rate_name_value", pServiceBillingCycle.getPro_rata().getCessRate()
					.setScale(3, BigDecimal.ROUND_HALF_EVEN).toString());
			templateData.put("pro_rata_cess_in_quantum_name_value", pServiceBillingCycle.getPro_rata()
					.getCessPerQuantum().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
			templateData.put("pro_rata_rounding_off_value", pServiceBillingCycle.getPro_rata().getRoundingOff()
					.setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
			if (StringUtils.isNotBlank(pServiceBillingCycle.getPro_rata().getSacCode())) {
				templateData.put("pro_rata_sac_code_value", pServiceBillingCycle.getPro_rata().getSacCode());
			} else {
				templateData.put("pro_rata_sac_code_value", "");
			}

			if (lOrderItem.getUom() != null && !lOrderItem.getUom().equalsIgnoreCase(LiteralConstants.NULL)) {
				templateData.put(WorkflowConstants.ITEM_UOM, lOrderItem.getUom());
			} else {
				templateData.put(WorkflowConstants.ITEM_UOM, "");
			}
			templateData.put("other_charges_value", pServiceBillingCycle.getOtherCharges().getValue()
					.setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
			String lServiceCode = "-";
			if (pServiceBillingCycle.getPro_rata().getSacCode() != null
					&& !pServiceBillingCycle.getPro_rata().getSacCode().equalsIgnoreCase(LiteralConstants.NULL)) {
				templateData.put(LiteralConstants.SERVICE_CODE, pServiceBillingCycle.getPro_rata().getSacCode());
			} else {
				templateData.put(LiteralConstants.SERVICE_CODE, "-");
			}
			boolean isMinWageRequired = pServiceBillingCycle.isMinWageRequired();
			templateData.put(LiteralConstants.IS_MIN_WAGE_REQUIRED, isMinWageRequired);
			if (isMinWageRequired) {
				MinWage lMinWage = pServiceBillingCycle.getMinWage();
				templateData.put(LiteralConstants.TOTAL_MIN_WAGE_PER_DAY,
						lMinWage.getTotalMinWagePerDay().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
				templateData.put("esi", lMinWage.getEsi().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
				templateData.put("epf", lMinWage.getEpf().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
				templateData.put("eldi", lMinWage.getEldi().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
				templateData.put("pf_admin_charge",
						lMinWage.getPfAdminCharge().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
				templateData.put("other_allowance",
						lMinWage.getOtherAllowance().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
				templateData.put("gross_wage_amount",
						lMinWage.getTotalAmount().setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
			}
			// add seller registered address's mobile number
			String lSellerRegMobileNo = "";
			if (StringUtils.isNotBlank(pServiceBillingCycle.getSellerRegMobileNo()))
				lSellerRegMobileNo = pServiceBillingCycle.getSellerRegMobileNo();
			templateData.put(WorkflowConstants.SELLER_REG_MOBILE_NO, lSellerRegMobileNo);
			templateData.put(LiteralConstants.CRAC_DEDUCTION_AMOUNT, pServiceBillingCycle.getCrac_deduction_amount().getValue()
					.setScale(2, BigDecimal.ROUND_HALF_EVEN).toString());
			// total_amount_due start
			BigDecimal lTotalAmountDue = new BigDecimal(WorkflowConstants.GEM_ZERO);
			BigDecimal lProRataAmount = pServiceBillingCycle.getPro_rata().getValue();
			BigDecimal lCracDeductionAmount = pServiceBillingCycle.getCrac_deduction_amount().getValue().setScale(2,
					BigDecimal.ROUND_HALF_EVEN);
			lTotalAmountDue = lProRataAmount.subtract(lCracDeductionAmount).setScale(2, BigDecimal.ROUND_HALF_EVEN);
			templateData.put("total_amount_due", lTotalAmountDue.toString());
			// total_amount_due end
			/* START changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */
			String gstInvoiceOwner = WorkflowConstants.BUYER;
			if(null != pOrder && null != pOrder.getOtherDetails()) {
				gstInvoiceOwner = pOrder.getOtherDetails().getGstInvoiceOwner();
			}
			templateData.put(WorkflowConstants.GST_INVOICE_OWNER, gstInvoiceOwner);
			/* END changes for GEMFMT-2259 - buyer/ consignee details under bill to section of the invoice */
			dataMap.put(WorkflowConstants.INVOICE_TEMPLATE, templateData);
		} catch (Exception exception) {
			logger.fatal("Exception in creating template data for service Invoice :: ", exception);
		}
		return dataMap;
	}

	public static String applyTemplate(String templateContent, Map rootMap) throws JSONException, SystemException {
		if (logger.isDebugEnabled())
			logger.debug("Entering applyTemplate: ");
		if (StringUtils.isEmpty(templateContent) || rootMap == null)
			return null;
		String updatedTemplateContent = null;
		try {
			Configuration config = new Configuration(Configuration.VERSION_2_3_23);
			Template template = new Template("SERVICE_INVOICE_TEMPLATE", new StringReader(templateContent), config);
			Writer out = new StringWriter();
			template.process(rootMap, out);
			updatedTemplateContent = out.toString();
			if (logger.isDebugEnabled())
				logger.debug("Leaving applyTemplate: ");
		} catch (IOException | TemplateException e) {
			logger.fatal("Exception in applyTemplate: ", e);
			throw new SystemException("300", e);
		}
		return updatedTemplateContent;
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private static void generatePDF(String content, String folderPath, String fileName, Date invoiceDate,
			int pBillingCycleId) throws CConvertException, SystemException {
		if (logger.isDebugEnabled())
			logger.debug("Entering generatePDF: ");
		String fontPath = ConfigReader.getProperty(LiteralConstants.PDF_FONT_PATH);
		String fileBaseURL = ConfigReader.getProperty(LiteralConstants.FILE_BASE_URL);
		CYaHPConverter converter = null;
		List headerFooterList = new ArrayList();
		Map properties = new HashMap();
		properties.put(IHtmlToPdfTransformer.PDF_RENDERER_CLASS, IHtmlToPdfTransformer.FLYINGSAUCER_PDF_RENDERER);
		properties.put(IHtmlToPdfTransformer.FOP_TTF_FONT_PATH, fontPath);
		Calendar calendar = new GregorianCalendar();
		calendar.setTime(invoiceDate);
		String year = String.valueOf(calendar.get(Calendar.YEAR));
		String month = String.valueOf(calendar.get(Calendar.MONTH) + 1);
		String day = String.valueOf(calendar.get(Calendar.DATE));
		String filePath = folderPath + year + File.separator + month + File.separator + day;
		String pdfFilePath = filePath + File.separator + fileName;

		File dir = new File(filePath);
		if (!dir.exists())
			dir.mkdirs();

		try (OutputStream outpdf = new FileOutputStream(new File(pdfFilePath));) {
			converter = new CYaHPConverter();
			converter.convertToPdf(content, IHtmlToPdfTransformer.A4P, headerFooterList, fileBaseURL, outpdf,
					properties);
			outpdf.flush();
			if (logger.isDebugEnabled())
				logger.debug("Service invoice PDF file successfully created and saved at : " + pdfFilePath);

			LMDataAccessObject dataAccessObject = new LMDataAccessObject();
			StringBuilder lSlaCracQuery = new StringBuilder();
			lSlaCracQuery.append(
					"select sum(sl.sla_amount) as sla_total_amount, sum(sl.crac_deduction_amount) as crac_deduction_total_amount from service_log sl ");
			lSlaCracQuery.append(
					"inner join service_aggregate_cycle sac on sl.aggregate_cycle_id = sac.aggregate_cycle_id ");
			lSlaCracQuery
					.append("inner join service_billing_cycle sbc on sbc.billing_cycle_id = sac.billing_cycle_id ");
			lSlaCracQuery.append("where sbc.billing_cycle_id = ? and sbc.is_active = 'Y' and sac.is_active = 'Y' ");
			List lSlaCracQueryParam = new ArrayList<>();
			lSlaCracQueryParam.add(pBillingCycleId);
			String lSlaTotalAmount = WorkflowConstants.GEM_ZERO;
			String lCracDeductionTotalAmount = WorkflowConstants.GEM_ZERO;
			List<HashMap<String, Object>> lDataList = dataAccessObject.fetchValues(lSlaCracQuery.toString(),
					lSlaCracQueryParam);
			if (StringUtils.isNotEmpty(lDataList)) {
				HashMap<String, Object> lDataMap = lDataList.get(0);
				if (lDataMap != null && lDataMap.get(LiteralConstants.SLA_TOTAL_AMOUNT) != null
						&& lDataMap.get(LiteralConstants.CRAC_DEDUCTION_TOTAL_AMOUNT) != null) {
					lSlaTotalAmount = lDataMap.get(LiteralConstants.SLA_TOTAL_AMOUNT).toString();
					lCracDeductionTotalAmount = lDataMap.get(LiteralConstants.CRAC_DEDUCTION_TOTAL_AMOUNT).toString();
				}
			}
			StringBuilder lUpdateQuery = new StringBuilder();
			lUpdateQuery.append(
					"update service_billing_cycle set service_invoice_path = ?, sla_deduction_amount_value = ?, sla_deduction_amount_currency = ?, ");
			lUpdateQuery.append(
					"crac_deduction_amount_value = ?, crac_deduction_amount_currency = ? where billing_cycle_id = ? and is_active = 'Y' limit 1");
			List lUpdateQueryParams = new ArrayList<>();
			lUpdateQueryParams.add(pdfFilePath);
			lUpdateQueryParams.add(lSlaTotalAmount);
			lUpdateQueryParams.add(LiteralConstants.INR);
			lUpdateQueryParams.add(lCracDeductionTotalAmount);
			lUpdateQueryParams.add(LiteralConstants.INR);
			lUpdateQueryParams.add(pBillingCycleId);
			int updatedRow = dataAccessObject.executeUpdate(lUpdateQuery.toString(), lUpdateQueryParams);
			if (updatedRow != 1)
				logger.debug("service_billing_cycle not updated for pBillingCycleId : " + pBillingCycleId);
		} catch (IOException e) {
			logger.fatal("Exception in generatePDF: ", e);
			throw new SystemException("300", e);
		} catch (Exception exception) {
			logger.fatal("Exception in generatePDF: ", exception);
		} finally {
			if (logger.isDebugEnabled())
				logger.debug("Leaving generatePDF: ");
		}
	}
}
