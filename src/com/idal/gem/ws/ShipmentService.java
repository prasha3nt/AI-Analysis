/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.ws;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;

import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.ResponseBuilder;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.ServiceBillingCycle;
import com.idal.gem.entities.Shipment;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOemService;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IServicesService;
import com.idal.gem.interfaces.IShipmentService;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.service.OemServiceImpl;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.service.ServicesServiceImpl;
import com.idal.gem.service.ShipmentServiceImpl;
import com.idal.gem.tools.AESUtility;
import com.idal.gem.tools.ConfigReader;
import com.idal.gem.tools.EncryptionUtility;
import com.idal.gem.tools.LoggerUtility;
import com.idal.gem.tools.ServiceUtil;
import com.idal.gem.tools.StringUtils;
import com.idal.gem.tools.WorkflowConstants;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
@Path("/shipmentws")
public class ShipmentService {

	private static final Logger LOGGER = LogManager.getLogger(ShipmentService.class.getName());

	@POST
	@Path("/getShipmentByNumber")
	public String getShipmentByNumber(String pShipmentDetail) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getShipmentByNumber :: pShipmentDetail :: " + pShipmentDetail);
		}
		JSONObject lResponse = new JSONObject();
		if (pShipmentDetail != null) {
			try {
				JSONObject lJsonObject = new JSONObject(pShipmentDetail);
				String lShipmentNumber = lJsonObject.getString("shipmentNumber");
				IShipmentService lShipmentService = new ShipmentServiceImpl();
				Shipment lShipment = lShipmentService.getShipmentByNumber(lShipmentNumber);
				if (lShipment != null) {
					String lShipmentString = StringUtils.convertEntityToJson(lShipment, Shipment.class);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put("data", lShipmentString);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
				}
			} catch (Exception ex) {
				LOGGER.fatal("Exception in getShipmentByNumber :: ", ex);
				LOGGER.fatal("Exception in getShipmentByNumber :: " + pShipmentDetail);
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving getShipmentByNumber :: response :: " + lResponse);
		}
		return lResponse.toString();
	}
	
	@POST
	@Path("/shipmentDispatch")
	public String shipmentDispatch(String pShipmentDetails) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in shipmentDispatch :: pShipmentDetails :: " + pShipmentDetails);			
		}

		JSONObject lResponse = new JSONObject();
		if (pShipmentDetails != null) {
			try {
				IShipmentService lShipmentService = new ShipmentServiceImpl();
				Shipment lShipment = (Shipment) StringUtils.convertJsonToEntity(pShipmentDetails, Shipment.class); 
				lResponse = lShipmentService.shipmentDispatch(lShipment);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in Shipment Dispatch :: ", syex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService shipmentDispatch ",e);
				}

			} catch (Exception ex) {
				LOGGER.fatal("Exception in ShipmentDispatch :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService shipmentDispatch ",e);
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving shipmentDispatch :: response :: " + lResponse);
		}
		return lResponse.toString();
	}
	
	@POST
	@Path("/shipmentDelivered")
	public String shipmentDelivered(String pShipmentDetails) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in shipmentDelivered :: pShipmentDetails :: " + pShipmentDetails);			
		}
		JSONObject lResponse = new JSONObject();
		if (pShipmentDetails != null) {
			try {
				IShipmentService lShipmentService = new ShipmentServiceImpl();
				Shipment lShipment = (Shipment) StringUtils.convertJsonToEntity(pShipmentDetails, Shipment.class); 
				lResponse = lShipmentService.shipmentDelivered(lShipment);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in shipmentDelivered :: ", syex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService ShipmentDelivered ",e);
				}
			} catch (Exception ex) {
				LOGGER.fatal("Exception in shipmentDelivered :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService ShipmentDelivered ",e);
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving shipmentDelivered :: response :: " + lResponse);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/shipmentReceived")
	public String shipmentReceived(String pShipmentDetails) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in shipmentReceived :: pShipmentDetails :: " + pShipmentDetails);			
		}
		JSONObject lResponse = new JSONObject();
		if (pShipmentDetails != null) {
			try {
				IShipmentService lShipmentService = new ShipmentServiceImpl();
				Shipment lShipment = (Shipment) StringUtils.convertJsonToEntity(pShipmentDetails, Shipment.class);
				lResponse = lShipmentService.shipmentReceived(lShipment);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in ShipmentReceived :: ", syex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService ShipmentReceived ",e);
				}
			} catch (Exception ex) {
				LOGGER.fatal("Exception in shipmentReceived :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService ShipmentReceived ",e);
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving shipmentReceived :: response :: " + lResponse);
		}
		return lResponse.toString();
	}
	
	@POST
	@Path("/shipmentAccepted")
	public String shipmentAccepted(String pShipmentDetails) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in shipmentAccepted :: pShipmentDetails :: " + pShipmentDetails);			
		}
		JSONObject lResponse = new JSONObject();
		if (pShipmentDetails != null) {
			try {
				IShipmentService lShipmentService = new ShipmentServiceImpl();
				Shipment lShipment = (Shipment) StringUtils.convertJsonToEntity(pShipmentDetails, Shipment.class);
				lResponse = lShipmentService.shipmentAccepted(lShipment);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in shipmentAccepted :: ", syex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService ShipmentAccepted ",e);
				}
			} catch (Exception ex) {
				LOGGER.fatal("Exception in shipmentAccepted :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService ShipmentAccepted ",e);
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving shipmentAccepted :: response :: " + lResponse);
		}
		return lResponse.toString();
	}
	
	@POST
	@Path("/updateAndRoute")
	public String updateAndRoute(String pShipmentDetails) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in updateAndRoute :: pShipmentDetails :: " + pShipmentDetails);			
		}
		JSONObject lResponse = new JSONObject();
		if (pShipmentDetails != null) {
			try {
				IShipmentService lShipmenetService = new ShipmentServiceImpl();
				Shipment lShipment = (Shipment) StringUtils.convertJsonToEntity(pShipmentDetails, Shipment.class);
				lResponse = lShipmenetService.updateAndRoute(lShipment);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in updateAndRoute :: ", syex);
			} catch (Exception ex) {
				LOGGER.fatal("Exception in updateAndRoute :: ", ex);
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving updateAndRoute :: response :: " + lResponse);
		}
		return lResponse.toString();
	}
	
	@POST
	@Path("/InvoicePayment")
	public String orderPayment(String pShipmentPaymentDetails) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in Invoice Payment :: pOrderDetails :: " + pShipmentPaymentDetails);			
		}
		JSONObject lResponse = new JSONObject();
		if (pShipmentPaymentDetails != null) {
			try {
				IShipmentService shipmentSrv = new ShipmentServiceImpl();
				lResponse = shipmentSrv.shipmentPayment(pShipmentPaymentDetails);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in Invoice Payment :: ", syex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentPayment ",e);
				}
			} catch (Exception ex) {
				LOGGER.fatal("Exception in Invoice Payment :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentPayment ",e);
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving Invoice Payment :: lResponse :: " + lResponse);
		}
		return lResponse.toString();
	}
	
	@GET
	@Produces("application/pdf")
	@Path("{shipmentnumber}")
	public Response generateInvoicePDF(@PathParam("shipmentnumber") String shipmentNumber) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getInvoice PDF for " + shipmentNumber);
		}
		ResponseBuilder lResponse;
		if (shipmentNumber != null) {
			try {
				IShipmentService shipmentServiceImpl = new ShipmentServiceImpl();
				Shipment lDBShipment = shipmentServiceImpl.getShipmentByNumber(shipmentNumber);
				if (lDBShipment == null) {
					shipmentNumber = AESUtility.doDecrypt(EncryptionUtility.doBase64Decode(shipmentNumber),
							ConfigReader.getProperty("FMT_SECRET_KEY"));
					lDBShipment = shipmentServiceImpl.getShipmentByNumber(shipmentNumber);
				} 
				else {
					LocalDate lInvoiceEncryptionCutOffDate = StringUtils
							.getDateFromString(ConfigReader.getProperty("INVOICE_ENCRYPTION_CUTOFF")).toInstant()
							.atZone(ZoneId.systemDefault()).toLocalDate();
					if (lDBShipment.getInvoiceDate() != null
							&& lDBShipment.getInvoiceDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
									.compareTo(lInvoiceEncryptionCutOffDate) >= 0) {
						if (LOGGER.isDebugEnabled())
							LOGGER.debug("Not Authorized to access the file");
						lResponse = Response.status(404);
						return lResponse.build();
					}
				}
				if(lDBShipment !=null) {
				String lNasPdfStorePath = ConfigReader.getProperty("naspdfstorepath");
				String lNasFileStoreBasePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
			//	int lYear = Calendar.getInstance().get(Calendar.YEAR);
				String lPdfStorePath = ConfigReader.getProperty("pdfstorepath");
				Date lInvoiceDate = lDBShipment.getInvoiceDate();
				Calendar calendar = new GregorianCalendar();
				calendar.setTime(lInvoiceDate);
				
				String lYear = String.valueOf(calendar.get(Calendar.YEAR));
				String lMonth = String.valueOf(calendar.get(Calendar.MONTH) + 1);
				String lDay = String.valueOf(calendar.get(Calendar.DAY_OF_MONTH));
				
				String lNasPdfFilePath = lNasFileStoreBasePath + lYear + lNasPdfStorePath + lYear + File.separator + lMonth + File.separator + lDay
						+ File.separator + shipmentNumber + ".pdf";
				
				File lNasPdfFile = new File(lNasPdfFilePath);
				if(lNasPdfFile.exists() && lNasPdfFile.length() != 0) {
					lResponse = Response.ok((Object) lNasPdfFile);
					lResponse.header("Content-Disposition", "attachment; " + lNasPdfFile);
					return lResponse.build();					
				} else {
					String lPdfFilePath = lPdfStorePath + lYear + File.separator + lMonth + File.separator + lDay + File.separator + shipmentNumber + ".pdf";
					File lPdfFile = new File(lPdfFilePath);
					if(lPdfFile.exists() && lPdfFile.length() != 0) {
						lResponse = Response.ok((Object) lPdfFile);
						lResponse.header("Content-Disposition", "attachment; " + lPdfFile);
						return lResponse.build();						
					} else {
						IWorkflowEvent lWorkflowEvent = (IWorkflowEvent) ServiceUtil.getInstance()
								.getBean("GenerateInvoice");
						lWorkflowEvent.execute(lDBShipment);
						lPdfFile = new File(lNasPdfFilePath);
						if(lPdfFile.exists()) {
							lResponse = Response.ok((Object) lPdfFile);
							lResponse.header("Content-Disposition", "attachment; " + lPdfFile);
							return lResponse.build();
						} else {
							return null;
						}
						
					}
				}
			}
				else {
					lResponse = Response.status(404);
					return lResponse.build();
				}
				
			}
				catch (SystemException syex) {
				LOGGER.fatal("SystemException in createInvoicePDF :: ", syex);
				lResponse = Response.serverError();
				return lResponse.build();
			} catch (Exception ex) {
				LOGGER.fatal("Exception in createInvoicePDF :: ", ex);
				lResponse = Response.serverError();
				return lResponse.build();
			}
		}
		lResponse = Response.status(404);
		return lResponse.build();
	}
	
	@POST
	@Path("/generateDuplicateInvoice")
	public String generateDuplicateInvoice(String pShipmentDetails) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in Generate Duplicate Invoice :: pShipmentDetails :: " + pShipmentDetails);			
		}
		JSONObject lResponse = new JSONObject();
		if (pShipmentDetails != null) {
			try {
				IShipmentService lShipmentService = new ShipmentServiceImpl();
				Shipment lShipment = (Shipment) StringUtils.convertJsonToEntity(pShipmentDetails, Shipment.class);
				lResponse = lShipmentService.generateDuplicateInvoice(lShipment);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in Generate Duplicate Invoice :: ", syex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in Generate Duplicate Invoice ",e);
				}
			} catch (Exception ex) {
				LOGGER.fatal("Exception in Generate Duplicate Invoice :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in Generate Duplicate Invoice ",e);
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving Generate Duplicate Invoice :: response :: " + lResponse);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/generateInvoicePreview")
	public String getnerateInvoicePreview(String pShipment) {
		
		LoggerUtility.printDebugLog(LOGGER, "Entering in class ShipmentServiceImpl method getnerateInvoicePreview pShipment : %s", pShipment);
		JSONObject lResponse = new JSONObject();
		try {
			IShipmentService shipmentService = new ShipmentServiceImpl();
			Shipment lShipment = (Shipment) StringUtils.convertJsonToEntity(pShipment, Shipment.class);
			lResponse = shipmentService.generateShipmentPreview(lShipment);
		} catch (Exception exc) {
			LOGGER.fatal("Exception while getting data ::  " , exc);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/editShipment")
	public String updateShipment(String pShipment) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Enter in updateShipment with values  ::  " + pShipment);
		}
		JSONObject lResponse = new JSONObject();
		try {
			IShipmentService iShipmentService = new ShipmentServiceImpl();
			Shipment lShipment = (Shipment) StringUtils.convertJsonToEntity(pShipment, Shipment.class);
			lResponse = iShipmentService.shipmentEdit(lShipment);
		} catch (Exception exception) {
			LOGGER.fatal("Exception in Service Class :: ", exception);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/generateServiceInvoice")
	public String generateServiceInvoice(String pServiceBillingCycle) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in generateServiceInvoice "+ pServiceBillingCycle);
		}
		JSONObject lResponse = new JSONObject();
		try {
			ServiceBillingCycle lServiceBillingCycle = (ServiceBillingCycle) StringUtils.convertJsonToEntity(pServiceBillingCycle, ServiceBillingCycle.class);
			IServicesService servicesService = new ServicesServiceImpl();
			lResponse = servicesService.generateServiceInvoice(lServiceBillingCycle);
		} catch (SystemException systemException) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid Input");
			} catch (JSONException jsonException) {

			}
		}
		return lResponse.toString();
	}

	@POST
	@Path("/generateServiceInvoicePreview")
	public String generateServiceInvoicePreview(String pServiceBillingCycle) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in generateServiceInvoicePreview "+ pServiceBillingCycle);
		}
		JSONObject lResponse = new JSONObject();
		try {
			ServiceBillingCycle lServiceBillingCycle = (ServiceBillingCycle) StringUtils.convertJsonToEntity(pServiceBillingCycle, ServiceBillingCycle.class);
			IServicesService servicesService = new ServicesServiceImpl();
			lResponse = servicesService.serviceInvoicePreview(lServiceBillingCycle);
		} catch (SystemException systemException) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid Input");
			} catch (JSONException jsonException) {

			}
		}
		return lResponse.toString();
	}

	@GET
	@Produces("application/pdf")
	@Path("/serviceinvoice/{billingCycleId}")
	public Response getServiceInvoicePdf(@PathParam("billingCycleId") String pBillingCycleId) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in getServiceInvoicePdf : billingCycleId : " + pBillingCycleId);
		try {
			IServicesService iServicesService = new ServicesServiceImpl();
			return iServicesService.getServiceInvoicePdf(pBillingCycleId);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getServiceInvoicePdf : ", e);
			ResponseBuilder lResponse = Response.serverError();
			return lResponse.build();
		}
	}

	@POST
	@Path("/checkPrcCracByShipment")
	public String checkPrcCracByShipment(String pShipmentDetails) {
		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Entering in checkPrcCracByShipment : pShipmentDetails : " + pShipmentDetails);

		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pShipmentDetails)) {
			try {
				IShipmentService lShipmentService = new ShipmentServiceImpl();
				lResponse = lShipmentService.checkPrcCracByShipment(pShipmentDetails);
			} catch (Exception ex) {
				LOGGER.fatal("Exception in checkPrcCracByShipment : ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService checkPrcCracByShipment ", e);
				}
			}
		}

		if (LOGGER.isDebugEnabled())
			LOGGER.debug("Leaving checkPrcCracByShipment : response : " + lResponse);

		return lResponse.toString();
	}

	@GET
	@Produces({ "application/pdf", "image/jpeg", "image/ief", "image/png", "image/jpg" })
	@Path("sellertaxinvoice/{shipmentnumber}")
	public Response getSellerTaxInvoice(@PathParam("shipmentnumber") String shipmentNumber) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getSellerTaxInvoice : " + shipmentNumber);
		}
		try {
			IShipmentService lShipmentService = new ShipmentServiceImpl();
			return lShipmentService.getSellerTaxInvoice(shipmentNumber);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getSellerTaxInvoice : ", e);
			ResponseBuilder lResponse = Response.serverError();

			return lResponse.build();
		}
	}

	@GET
	@Produces("application/pdf")
	@Path("/dispatchslip/{shipmentnumber}")
	public Response generateDispatchSlipPdf(@PathParam("shipmentnumber") String pShipmentNumber) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in generateDispatchSlipPdf : " + pShipmentNumber);
		}
		ResponseBuilder lResponse;
		if (StringUtils.isNotBlank(pShipmentNumber)) {
			try {
				IShipmentService shipmentServiceImpl = new ShipmentServiceImpl();
				String lEncodedString = EncryptionUtility.doBase64Decode(pShipmentNumber);
				String lShipmentNumber = AESUtility.doDecrypt(lEncodedString, ConfigReader.getProperty("FMT_SECRET_KEY"));
				Shipment lDBShipment = shipmentServiceImpl.getShipmentByNumber(lShipmentNumber);
				String lDispatchSlipFilePath = ConfigReader.getProperty("DISPATCH_SLIP_FILE_PATH");
				String lPdfstorepath = ConfigReader.getProperty("NAS_DISPATCH_SLIP_FILE_PATH");
				String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
			//	int lYearBase = Calendar.getInstance().get(Calendar.YEAR);				
				Date lInvoiceDate = lDBShipment.getInvoiceDate();
				Calendar lCalendar = new GregorianCalendar();
				lCalendar.setTime(lInvoiceDate);
				String lYear = String.valueOf(lCalendar.get(Calendar.YEAR));
				String lNasDispatchSlipFilePath = basePath+lYear+lPdfstorepath;
				String lMonth = String.valueOf(lCalendar.get(Calendar.MONTH) + 1);
				String lDay = String.valueOf(lCalendar.get(Calendar.DAY_OF_MONTH));
				String lPdfFilePath = lDispatchSlipFilePath + lYear + File.separator + lMonth + File.separator + lDay
						+ File.separator + lShipmentNumber + ".pdf";
				File lPdfFile = new File(lPdfFilePath);
				boolean isFileExists = lPdfFile.exists();
				String lNasPdfFilePath = lNasDispatchSlipFilePath + lYear + File.separator + lMonth + File.separator + lDay
						+ File.separator + lShipmentNumber + ".pdf";
				File lNasPdfFile = new File(lNasPdfFilePath);
				boolean isNasFileExists = lNasPdfFile.exists();
				if (isFileExists && lPdfFile.length() != 0) {
					lResponse = Response.ok((Object) lPdfFile);
					lResponse.header("Content-Disposition", "attachment; " + lPdfFile);
					return lResponse.build();
				} else if (isNasFileExists && lNasPdfFile.length() != 0) {
					lResponse = Response.ok((Object) lNasPdfFile);
					lResponse.header("Content-Disposition", "attachment; " + lNasPdfFile);
					return lResponse.build();
				}
				else {
					IWorkflowEvent lWorkflowEvent = (IWorkflowEvent) ServiceUtil.getInstance()
							.getBean("GenerateDispatchSlip");
					lWorkflowEvent.execute(lDBShipment);
					lPdfFile = new File(lNasPdfFilePath);
					isFileExists = lPdfFile.exists();
					if (isFileExists) {
						lResponse = Response.ok((Object) lPdfFile);
						lResponse.header("Content-Disposition", "attachment; " + lPdfFile);
						return lResponse.build();
					} else {
						lResponse = Response.status(404);
						return lResponse.build();
					}
				}
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in generateDispatchSlipPdf : ", syex);
				lResponse = Response.serverError();
				return lResponse.build();
			} catch (Exception ex) {
				LOGGER.fatal("Exception in generateDispatchSlipPdf : ", ex);
				lResponse = Response.serverError();
				return lResponse.build();
			}
		}
		lResponse = Response.status(404);
		return lResponse.build();
	}

	@GET
	@Produces({ "application/pdf", "image/jpeg", "image/ief", "image/png", "image/jpg" })
	@Path("sellerDeliveryProof/{shipmentnumber}")
	public Response getSellerDeliveryProof(@PathParam("shipmentnumber") String shipmentNumber) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getSellerDeliveryProof : " + shipmentNumber);
		}
		try {
			IShipmentService lShipmentService = new ShipmentServiceImpl();
			return lShipmentService.getSellerDeliveryProof(shipmentNumber);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getSellerDeliveryProof : ", e);
			ResponseBuilder lResponse = Response.serverError();
			return lResponse.build();
		}
	}

	@POST
	@Path("/updateSupplementaryInvoiceDetails")
	public String updateSupplementaryInvoiceDetails(String pShipmentItemDetails) throws SystemException, JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in updateSupplementaryInvoiceDetails :: pShipmentItemDetails :: " + pShipmentItemDetails);
		}
		JSONObject inputJson = new JSONObject(pShipmentItemDetails);
		IShipmentService shipmentServiceImpl = new ShipmentServiceImpl();
		JSONObject lResponse = shipmentServiceImpl.updateSupplementaryInvoiceDetails(inputJson);
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving updateSupplementaryInvoiceDetails :: response :: " + lResponse);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/serviceShipmentDispatch")
	public String serviceShipmentDispatch(String pShipmentDetails) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in shipmentDispatch :: pShipmentDetails :: " + pShipmentDetails);
		}

		JSONObject lResponse = new JSONObject();
		if (pShipmentDetails != null) {
			try {
				IShipmentService lShipmentService = new ShipmentServiceImpl();
				Shipment lShipment = (Shipment) StringUtils.convertJsonToEntity(pShipmentDetails, Shipment.class);
				lResponse = lShipmentService.serviceShipmentDispatch(lShipment);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in Shipment Dispatch :: ", syex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService shipmentDispatch ", e);
				}

			} catch (Exception ex) {
				LOGGER.fatal("Exception in ShipmentDispatch :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService shipmentDispatch ", e);
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving shipmentDispatch :: response :: " + lResponse);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/generateServiceShipmentPreview")
	public String generateServiceShipmentPreview(String pShipment) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug(
					"Entering in getnerateServiceInvoicePreview in service class with shipment number " + pShipment);
		}
		JSONObject lResponse = new JSONObject();
		try {
			IShipmentService shipmentService = new ShipmentServiceImpl();
			Shipment lShipment = (Shipment) StringUtils.convertJsonToEntity(pShipment, Shipment.class);
			lResponse = shipmentService.generateServiceShipmentPreview(lShipment);
		} catch (Exception exc) {
			LOGGER.fatal("Exception while getting data :: " + exc);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/getTotalForFulfilment")
	public String getTotalForFulfilment(String pInput) throws SystemException, JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getTotalForFulfilment : " + pInput);
		}
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject pInputJson = new JSONObject(pInput);
			IShipmentService shipmentServiceImpl = new ShipmentServiceImpl();
			lResponse = shipmentServiceImpl.getTotalForFulfilment(pInputJson);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getTotalForFulfilment : ", e);
		}
		return lResponse.toString();
	}

	@GET
	@Produces({ "application/pdf", "image/jpeg", "image/ief", "image/png", "image/jpg" })
	@Path("sellerSupportingDoc/{shipmentnumber}")
	public Response getSellerSupportingDoc(@PathParam("shipmentnumber") String shipmentNumber) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getSellerSupportingDoc : " + shipmentNumber);
		}
		try {
			IShipmentService lShipmentService = new ShipmentServiceImpl();
			return lShipmentService.getSellerSupportingDoc(shipmentNumber);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getSellerTaxInvoice : ", e);
			ResponseBuilder lResponse = Response.serverError();
			return lResponse.build();
		}
	}

	@POST
	@Path("/serviceShipmentAccepted")
	public String serviceShipmentAccepted(String pShipmentDetails) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in serviceShipmentAccepted :: pShipmentDetails :: " + pShipmentDetails);
		}
		JSONObject lResponse = new JSONObject();
		if (pShipmentDetails != null) {
			try {
				JSONObject IShipmentJson = new JSONObject(pShipmentDetails);
				IShipmentService lShipmentService = new ShipmentServiceImpl();
				lResponse = lShipmentService.serviceShipmentAccepted(IShipmentJson);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in serviceShipmentAccepted :: ", syex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService serviceShipmentAccepted ", e);
				}
			} catch (Exception ex) {
				LOGGER.fatal("Exception in serviceShipmentAccepted :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService serviceShipmentAccepted ", e);
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving serviceShipmentAccepted :: response :: " + lResponse);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/serviceShipmentRejected")
	public String serviceShipmentRejected(String pShipmentDetails) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in serviceShipmentRejected :: pShipmentDetails :: " + pShipmentDetails);
		}
		JSONObject lResponse = new JSONObject();
		if (pShipmentDetails != null) {
			try {
				JSONObject IShipmentJson = new JSONObject(pShipmentDetails);
				IShipmentService lShipmentService = new ShipmentServiceImpl();
				lResponse = lShipmentService.serviceShipmentRejected(IShipmentJson);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in serviceShipmentRejected :: ", syex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService serviceShipmentRejected ", e);
				}
			} catch (Exception ex) {
				LOGGER.fatal("Exception in serviceShipmentRejected :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService serviceShipmentRejected ", e);
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving serviceShipmentRejected :: response :: " + lResponse);
		}
		return lResponse.toString();
	}

	@GET
	@Produces({ "application/pdf" })
	@Path("servicesellertaxinvoice/{billingcyclenumber}")
	public Response getServiceSellerTaxInvoice(@PathParam("billingcyclenumber") String billingCycleNumber) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getServiceSellerTaxInvoice : " + billingCycleNumber);
		}
		try {
			IServicesService lServicesService = new ServicesServiceImpl();
			return lServicesService.getServiceSellerTaxInvoice(billingCycleNumber);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getServiceSellerTaxInvoice : ", e);
			ResponseBuilder lResponse = Response.serverError();
			return lResponse.build();
		}
	}

	@POST
	@Path("/getInvoiceEntity")
	public String getInvoiceEntity(String pEntityDetails) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getInvoiceEntity :: " + pEntityDetails);
		}
		JSONObject lResponse = new JSONObject();
		if (pEntityDetails != null) {
			try {
				IShipmentService lShipmentService = new ShipmentServiceImpl();
				lResponse = lShipmentService.getInvoiceEntity(pEntityDetails);
			} catch (Exception ex) {
				LOGGER.fatal("Exception in getInvoiceEntity :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService getInvoiceEntity " + e.getMessage());
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving getInvoiceEntity :: response :: " + lResponse);
		}
		return lResponse.toString();
	}

	@GET
	@Produces({ "application/pdf" })
	@Path("sellerEwayBillDocument/{shipmentnumber}")
	public Response getEwayBillDocument(@PathParam("shipmentnumber") String shipmentNumber) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getEwayBillDocument : " + shipmentNumber);
		}
		try {
			IShipmentService lShipmentService = new ShipmentServiceImpl();
			return lShipmentService.getEwayBillDocument(shipmentNumber);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getEwayBillDocument : ", e);
			ResponseBuilder lResponse = Response.serverError();
			return lResponse.build();
		}
	}

	@POST
	@Path("/raisePaymentRequest")
	public String raisePaymentRequest(String pShipmentNumber) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in raisePaymentRequest :: " + pShipmentNumber);
		}
		JSONObject lResponse = new JSONObject();
		if (pShipmentNumber != null) {
			try {
				IShipmentService lShipmentService = new ShipmentServiceImpl();
				JSONObject lJsonObject = new JSONObject(pShipmentNumber);
				String lShipmentNumber = lJsonObject.getString("shipment_number");
				lResponse = lShipmentService.raisePaymentRequest(lShipmentNumber);
			} catch (Exception ex) {
				LOGGER.fatal("Exception in raisePaymentRequest :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService raisePaymentRequest " + e.getMessage());
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving raisePaymentRequest :: response :: " + lResponse);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/paymentReleaseResponse")
	public String paymentReleaseResponse(String pShipmentDetails) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in paymentReleaseResponse :: pShipmentDetails :: " + pShipmentDetails);
		}
		JSONObject lResponse = new JSONObject();
		if (pShipmentDetails != null) {
			try {
				IShipmentService lShipmentService = new ShipmentServiceImpl();
				lResponse = lShipmentService.paymentReleaseResponse(pShipmentDetails);
			} catch (Exception ex) {
				LOGGER.fatal("Exception in paymentReleaseResponse :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService paymentReleaseResponse ", e);
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving paymentReleaseResponse :: response :: " + lResponse);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/generateDuplicateDispatchSlip")
	public String generateDuplicateDispatchSlip(String pShipmentNumber) throws JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in Generate Duplicate Dispatch Slip :: pShipmentNumber :: " + pShipmentNumber);
		}
		JSONObject lResponse = new JSONObject();
		if (pShipmentNumber != null) {
			JSONObject lShipmentNumberJson = new JSONObject(pShipmentNumber);
			IShipmentService shipmentServiceImpl = new ShipmentServiceImpl();
			lResponse = shipmentServiceImpl.generateDuplicateDispatchSlip(lShipmentNumberJson.optString("number"));
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving Generate Duplicate Dispatch Slip :: response :: " + lResponse);
		}
		return lResponse.toString();
	}

	@GET
	@Produces({ "application/pdf" })
	@Path("sellerPVCDocument/{shipmentitemnumber}")
	public Response getPVCDocument(@PathParam("shipmentitemnumber") String shipmentItemNumber) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getPVCDocument : " + shipmentItemNumber);
		}
		try {
			IShipmentService lShipmentService = new ShipmentServiceImpl();
			return lShipmentService.getPVCDocument(shipmentItemNumber);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getPVCDocument : ", e);
			ResponseBuilder lResponse = Response.serverError();
			return lResponse.build();
		}
	}
		
	@POST
	@Path("/generateRailwayInvoicePreview")
	public String generateRailwayInvoicePreview(String pShipment) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getnerateRailwayInvoicePreview in service class with shipment number " + pShipment);
		}
		JSONObject lResponse = new JSONObject();
		try {
			IShipmentService shipmentService = new ShipmentServiceImpl();
			Shipment lShipment = (Shipment) StringUtils.convertJsonToEntity(pShipment, Shipment.class);
			lResponse = shipmentService.generateRailwayShipmentPreview(lShipment);
		} catch (Exception exc) {
			LOGGER.fatal("Exception while getting data :: " + exc);
		}
		return lResponse.toString();
	}
	
	@POST
	@Path("/shipmentDispatchForRailway")
	public String shipmentDispatchForRailway(String pShipmentDetails) { 
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in shipmentDispatchForRailway :: pShipmentDetails :: " + pShipmentDetails);			
		}

		JSONObject lResponse = new JSONObject();
		if (pShipmentDetails != null) {
			try {
				IShipmentService lShipmentService = new ShipmentServiceImpl();
				Shipment lShipment = (Shipment) StringUtils.convertJsonToEntity(pShipmentDetails, Shipment.class); 
				lResponse = lShipmentService.shipmentDispatchForRailway(lShipment);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in shipmentDispatchForRailway :: ", syex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService shipmentDispatchForRailway ",e);
				}

			} catch (Exception ex) {
				LOGGER.fatal("Exception in ShipmentDispatch :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService shipmentDispatchForRailway ",e);
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving shipmentDispatch :: response :: " + lResponse);
		}
		return lResponse.toString();
	}
	
	@POST
	@Path("/editShipmentForRailway")
	public String updateShipmentForRailway(String pShipment) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Enter in updateShipmentForRailway with values  ::  " + pShipment);
		}
		JSONObject lResponse = new JSONObject();
		try {
			IShipmentService iShipmentService = new ShipmentServiceImpl();
			Shipment lShipment = (Shipment) StringUtils.convertJsonToEntity(pShipment, Shipment.class);
			lResponse = iShipmentService.shipmentEditForRailway(lShipment);
		} catch (Exception exception) {
			LOGGER.fatal("Exception in Service Class :: ", exception);
		}
		return lResponse.toString();
	}


	@POST
	@Path("/checkShahayOrderInvoiceStatus")
	public String checkShahayOrderInvoiceStatus(String pOrderDetails) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in checkShahayOrderInvoiceStatus :: pOrderDetails :: " + pOrderDetails);			
		}
		JSONObject lResponse = new JSONObject();
		if (pOrderDetails != null) {
			try {
				String contractNumber = null;
				String pAuthToken = null;
				JSONObject lJsonObject = new JSONObject(pOrderDetails);				
				if(lJsonObject.has(LiteralConstants.AUTHTOKEN)){
					pAuthToken = lJsonObject.getString(LiteralConstants.AUTHTOKEN);	
					String lAuthToken = ConfigReader.getProperty("FMT_PAYMENT_AUTH_TOKEN");
					if(lAuthToken.compareTo(pAuthToken) == 0) {
						if(lJsonObject.has("payload")) {
							JSONObject lContractJson = lJsonObject.getJSONObject("payload");
					if(lContractJson.has("contract_number")) {
						contractNumber = lContractJson.getString("contract_number");
					IShipmentService iShipmentService = new ShipmentServiceImpl();
					lResponse = iShipmentService.checkShahayOrderInvoiceStatus(contractNumber);
					}				
					else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input parameter");
						return lResponse.toString();
					}
				   }else {
					   lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input parameter");
						return lResponse.toString();
				   }
				  }	
					else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid auth token");
						return lResponse.toString();
					}
				}
				else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "auth token is not present");
					return lResponse.toString();
				}

			} 
			catch (JSONException e) {
				LOGGER.fatal("JSONException in ShipmentService checkShahayOrderInvoiceStatus " + e.getMessage());
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,"Invalid input parameter");
				} catch (JSONException ex) {
					LOGGER.fatal("JSONException in ShipmentService checkShahayOrderInvoiceStatus " + e.getMessage());
				}
			}
			catch (Exception ex) {
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,"Invalid input parameter");
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in ShipmentService checkShahayOrderInvoiceStatus " + e.getMessage());
				}
				LOGGER.fatal("Exception in ShipmentService checkShahayOrderInvoiceStatus:: ", ex);
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("leaving ShipmentService checkShahayOrderInvoiceStatus :: response :: " ,lResponse);
		}
		return lResponse.toString();
	
	}
	
	@POST
	@Path("/cabServiceInvoiceCreation")
	public String cabServiceInvoiceCreation(String pInputJson) throws JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in cabServiceInvoiceCreation :: pInputJson :: " + pInputJson);			
		}
		JSONObject lResponse = new JSONObject();
		lResponse.put("status", WorkflowConstants.SUCCESS);
		lResponse.put("errMsg","");
		lResponse.put("response","Invoice created successfully");
		return lResponse.toString();
	}
	
	@POST
	@Path("/invokeCabServiceInvoicing")
	public String invokeCabServiceInvoicing(String pInputJson) throws JSONException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in invokeCabServiceInvoicing :: pInputJson :: " + pInputJson);			
		}
		JSONObject lResponse = new JSONObject();
		
		if(pInputJson != null && !pInputJson.isEmpty()) {
			JSONObject lInputJson = new JSONObject(pInputJson);
			IShipmentService iShipmentService = new ShipmentServiceImpl();
			lResponse = iShipmentService.invokeCabServiceInvoicing(lInputJson);			
		} else {
			lResponse.put(WorkflowConstants.RESPONSE_STATUS, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,"Invalid input parameter");
		}
		
		return lResponse.toString();
	}
	
	//GEMFMT-2148
	@POST
	@Path("/isMaxBaseTotalCostReached")
	public String isMaxBaseTotalCostReached(String pInputJson) throws JSONException, SystemException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in isMaxBaseTotalCostReached :: pInputJson :: " + pInputJson);			
		}
		String lStatus = WorkflowConstants.FAILURE;
		JSONObject lResponse = new JSONObject();
		try {
			if (pInputJson != null && !pInputJson.isEmpty()) {
				JSONObject lInputJson = new JSONObject(pInputJson);
				if (!lInputJson.isNull("Order_number") && !lInputJson.isNull("MaxTotalBaseCost")
						&& !lInputJson.isNull("TotalBaseCost") && !lInputJson.isNull("Consignee_arx_id")
						&& !lInputJson.isNull("Order_item_id")) {
					String lOrderNumber = lInputJson.optString("Order_number");
					BigDecimal lMaxTotalBaseCost = new BigDecimal(lInputJson.getString("MaxTotalBaseCost"));
					BigDecimal lTotalBaseCost = new BigDecimal(lInputJson.getString("TotalBaseCost"));
					String lConsigneeArxId = lInputJson.optString("Consignee_arx_id");
					String lOrderItemId = lInputJson.optString("Order_item_id");
					if (StringUtils.isNotBlank(lOrderNumber) && StringUtils.isNotBlank(lConsigneeArxId)
							&& StringUtils.isNotBlank(lOrderItemId)) {
						lStatus = WorkflowConstants.SUCCESS;
						IShipmentService iShipmentService = new ShipmentServiceImpl();
						lResponse = iShipmentService.isMaxBaseTotalCostReached(lOrderNumber, lMaxTotalBaseCost,
								lTotalBaseCost, lConsigneeArxId, lOrderItemId);
					}
				}
			}
			if (lStatus.equals(WorkflowConstants.FAILURE)) {
				lResponse.put(WorkflowConstants.RESPONSE_STATUS, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input parameter");
			}
		}catch(Exception ex) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,"Invalid input parameter");
			} catch (JSONException e) {
				LOGGER.fatal("JSONException in ShipmentService isMaxBaseTotalCostReached " + e.getMessage());
			}
			LOGGER.fatal("Exception in ShipmentService isMaxBaseTotalCostReached:: ", ex);
		}
		
		return lResponse.toString();
	}
	
	//GEMFMT-1787 starts
	@POST
	@Path("/isMaxInvoiceAmountReached")
	public String isMaxInvoiceAmountReached(String pInputJson) throws JSONException, SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in isMaxInvoiceAmountReached : %s", pInputJson);
		JSONObject lResponse = new JSONObject();
		try {
			if (pInputJson != null && !pInputJson.isEmpty()) {
				JSONObject lInputJson = new JSONObject(pInputJson);
				String lOrderNumber = lInputJson.optString("orderNumber");
				String lConsigneeArxId = lInputJson.optString("consigneeArxId");
				if (StringUtils.isNotBlank(lOrderNumber) && StringUtils.isNotBlank(lConsigneeArxId)
						&& !lInputJson.isNull("maxTotalBaseCost") && !lInputJson.isNull("totalInvoiceAmount")) {
					BigDecimal lMaxTotalBaseCost = new BigDecimal(lInputJson.getString("maxTotalBaseCost"));
					BigDecimal lTotalInvoiceAmount = new BigDecimal(lInputJson.getString("totalInvoiceAmount"));
					IShipmentService lShipmentService = new ShipmentServiceImpl();
					lResponse = lShipmentService.isMaxInvoiceAmountReached(lOrderNumber, lMaxTotalBaseCost,
							lTotalInvoiceAmount, lConsigneeArxId);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_STATUS, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input parameter");
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_STATUS, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input parameter");
			}
		}catch(Exception ex) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,"Invalid input parameter");
			} catch (JSONException e) {
				LOGGER.fatal("JSONException in ShipmentService isMaxInvoiceAmountReached :: ", e);
			}
			LOGGER.fatal("Exception in ShipmentService isMaxInvoiceAmountReached:: ", ex);
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving isMaxInvoiceAmountReached lResponse : %s", lResponse);
		return lResponse.toString();
	}
	//GEMFMT-1787 ends

	//GEMFMT-1517 start
	@GET
	@Produces({ "application/pdf" })
	@Path("sellerSVCDocument/{shipmentitemnumber}")
	public Response getSVCDocument(@PathParam("shipmentitemnumber") String shipmentItemNumber) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in getSVCDocument : " + shipmentItemNumber);
		}
		try {
			IShipmentService lShipmentService = new ShipmentServiceImpl();
			return lShipmentService.getSVCDocument(shipmentItemNumber);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getSVCDocument : ", e);
			ResponseBuilder lResponse = Response.serverError();
			return lResponse.build();
		}
	}
	//GEMFMT-1517 end
	
	//GEMFMT-2432 Starts
	@POST
	@Path("/getUninvoicedShipmentDetails")
	public String getUninvoicedShipmentDetails(String pInputJson) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getUninvoicedShipmentDetails : %s", pInputJson);

		JSONObject lResponse = new JSONObject();
		try {
			if (pInputJson != null && !pInputJson.isEmpty()) {
				JSONObject lInputJson = new JSONObject(pInputJson);
				String lOrganizationId = lInputJson.optString("organization_id");

				if (lOrganizationId != null && !lOrganizationId.isEmpty()) {
					IShipmentService lShipmentService = new ShipmentServiceImpl();
					lResponse = lShipmentService.getUninvoicedShipmentDetails(lOrganizationId);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input parameter");
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input parameter");
			}
		} catch (JSONException e) {
			LOGGER.fatal("JSONException in ShipmentService getUninvoicedShipmentDetails :: ", e);
		}
		return lResponse.toString();
	}
	
	@POST
	@Path("/getViewShipmentDetails")
	public String getViewShipmentDetails(String pInputJson) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getUninvoicedShipmentDetails : %s", pInputJson);

		JSONObject lResponse = new JSONObject();
		try {
			if (pInputJson != null && !pInputJson.isEmpty()) {
				JSONObject lInputJson = new JSONObject(pInputJson);
				String lContractNumber = lInputJson.optString("contract_number");
				String lOrderItemId = lInputJson.optString("orderItemId");
				String lConsigneeArxId = lInputJson.optString("consignee_arx_id");

				if (lContractNumber != null && !lContractNumber.isEmpty() && lOrderItemId != null
						&& !lOrderItemId.isEmpty() && lConsigneeArxId != null && !lConsigneeArxId.isEmpty()) {
					IShipmentService lShipmentService = new ShipmentServiceImpl();
					lResponse = lShipmentService.getViewShipmentDetails(lContractNumber, lOrderItemId, lConsigneeArxId);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input parameter");
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid input parameter");
			}
		} catch (JSONException e) {
			LOGGER.fatal("JSONException in ShipmentService getViewShipmentDetails :: ", e);
		}
		return lResponse.toString();
	}
	
	@GET
	@Produces({ "application/pdf", "image/jpeg", "image/ief", "image/png", "image/jpg" })
	@Path("/getPdfForbulkPayment/{bulkPaymentId}")
	public Response getPdfForbulkPayment(@PathParam("bulkPaymentId") String bulkPaymentId) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getPdfForbulkPayment : %s", bulkPaymentId);
		try {
			IShipmentService lShipmentService = new ShipmentServiceImpl();
			return lShipmentService.getPdfForbulkPayment(bulkPaymentId);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getPdfForbulkPayment : ", e);
			ResponseBuilder lResponse = Response.noContent();
			return lResponse.build();
		}
	}
	
	@POST
	@Path("/updatePendingOrder")
	public String updatePendingOrder(String pOrderDetails) {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Entering in fetchStateCode with value " + pOrderDetails);
		}
		JSONObject lResponse = new JSONObject();
		try {
			IShipmentService lShipmentService = new ShipmentServiceImpl();
			lResponse = lShipmentService.updatePendingOrder(pOrderDetails);
		} catch (Exception e) {
			LOGGER.fatal("Exception in updatePendingOrder : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in updatePendingOrder : ", e1);
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("Leaving updatePendingOrder with response " + lResponse.toString());
		}
		return lResponse.toString();
	}
	
	@POST
	@Path("/getPendingCracOrders")
	public String getPendingCracOrders(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getPendingCracOrders");
		JSONObject lResponse = new JSONObject();
		JSONArray lResponseArray = new JSONArray();
			try {
				IShipmentService lShipmentService = new ShipmentServiceImpl();
				lResponseArray = lShipmentService.getPendingCracOrders(pRequest);
				if (lResponseArray != null && lResponseArray.length() > 0) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put("data", lResponseArray);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Data not found");
				}
			} catch (Exception ex) {
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService getOrders " + e.getMessage());
				}
				LOGGER.fatal("Exception in getOrder :: ", ex);
			}
		LoggerUtility.printDebugLog(LOGGER, "leaving getOrders");
		return lResponse.toString();
	}
	//GEMFMT-2432 ends
}
