/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.ws;

import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.ResponseBuilder;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.ServiceBillingCycle;
import com.idal.gem.entities.Shipment;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IServicesService;
import com.idal.gem.interfaces.IShipmentService;
import com.idal.gem.service.ServicesServiceImpl;
import com.idal.gem.service.ShipmentServiceImpl;
import com.idal.gem.tools.LoggerUtility;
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
		LoggerUtility.printDebugLog(LOGGER, "Entering in getShipmentByNumber :: pShipmentDetail :: %s", pShipmentDetail);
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
					lResponse.put(LiteralConstants.DATA, lShipmentString);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.FAILURE);
				}
			} catch (Exception ex) {
				LOGGER.fatal("Exception in getShipmentByNumber :: ", ex);
				LOGGER.fatal("Exception in getShipmentByNumber :: " + pShipmentDetail);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving getShipmentByNumber :: response :: %s", lResponse);
		return lResponse.toString();
	}
	
	@POST
	@Path("/shipmentDispatch")
	public String shipmentDispatch(String pShipmentDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in shipmentDispatch :: pShipmentDetails :: %s", pShipmentDetails);			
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
					LOGGER.fatal(LiteralConstants.JSON_EXCEPTION_IN_SHIPMENT_DISPATCH,e);
				}

			} catch (Exception ex) {
				LOGGER.fatal("Exception in ShipmentDispatch :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal(LiteralConstants.JSON_EXCEPTION_IN_SHIPMENT_DISPATCH,e);
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving shipmentDispatch :: response :: %s", lResponse);
		return lResponse.toString();
	}
	
	@POST
	@Path("/shipmentDelivered")
	public String shipmentDelivered(String pShipmentDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in shipmentDelivered :: pShipmentDetails ::%s ", pShipmentDetails);			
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
		LoggerUtility.printDebugLog(LOGGER, "leaving shipmentDelivered :: response :: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/shipmentReceived")
	public String shipmentReceived(String pShipmentDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in shipmentReceived :: pShipmentDetails :: %s", pShipmentDetails);			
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
		LoggerUtility.printDebugLog(LOGGER, "leaving shipmentReceived :: response :: %s", lResponse);
		return lResponse.toString();
	}
	
	@POST
	@Path("/shipmentAccepted")
	public String shipmentAccepted(String pShipmentDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in shipmentAccepted :: pShipmentDetails :: %s", pShipmentDetails);			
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
		LoggerUtility.printDebugLog(LOGGER, "leaving shipmentAccepted :: response :: %s", lResponse);
		return lResponse.toString();
	}
	
	@POST
	@Path("/updateAndRoute")
	public String updateAndRoute(String pShipmentDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateAndRoute :: pShipmentDetails :: %s", pShipmentDetails);			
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
		LoggerUtility.printDebugLog(LOGGER, "leaving updateAndRoute :: response :: %s", lResponse);
		return lResponse.toString();
	}
	
	@POST
	@Path("/InvoicePayment")
	public String orderPayment(String pShipmentPaymentDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in Invoice Payment :: pOrderDetails :: %s", pShipmentPaymentDetails);			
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
		LoggerUtility.printDebugLog(LOGGER, "leaving Invoice Payment :: lResponse :: %s", lResponse);
		return lResponse.toString();
	}
	
	@GET
	@Produces("application/pdf")
	@Path("{shipmentnumber}")
	public Response generateInvoicePDF(@PathParam("shipmentnumber") String pShipmentNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getInvoice PDF for %s", pShipmentNumber);
		IShipmentService lIShipmentService = new ShipmentServiceImpl();
		Response lResponse = lIShipmentService.generateInvoicePdf(pShipmentNumber); 
		return lResponse;
	}
	
	@POST
	@Path("/generateDuplicateInvoice")
	public String generateDuplicateInvoice(String pShipmentDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in Generate Duplicate Invoice :: pShipmentDetails :: %s", pShipmentDetails);			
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
		LoggerUtility.printDebugLog(LOGGER, "leaving Generate Duplicate Invoice :: response :: %s", lResponse);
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
		LoggerUtility.printDebugLog(LOGGER, "Enter in updateShipment with values  ::  %s", pShipment);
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
		LoggerUtility.printDebugLog(LOGGER, "Entering in generateServiceInvoice %s", pServiceBillingCycle);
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
		LoggerUtility.printDebugLog(LOGGER, "Entering in generateServiceInvoicePreview %s", pServiceBillingCycle);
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
	public Response getServiceInvoicePdf(@PathParam(LiteralConstants.BILLING_CYCLE_ID_1) String pBillingCycleId) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getServiceInvoicePdf : billingCycleId : %s", pBillingCycleId);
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
		LoggerUtility.printDebugLog(LOGGER, "Entering in checkPrcCracByShipment : pShipmentDetails : %s", pShipmentDetails);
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
		LoggerUtility.printDebugLog(LOGGER, "Leaving checkPrcCracByShipment : response : %s", lResponse);
		return lResponse.toString();
	}

	@GET
	@Produces({ "application/pdf", "image/jpeg", "image/ief", "image/png", "image/jpg" })
	@Path("sellertaxinvoice/{shipmentnumber}")
	public Response getSellerTaxInvoice(@PathParam("shipmentnumber") String shipmentNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerTaxInvoice : %s", shipmentNumber);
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
		LoggerUtility.printDebugLog(LOGGER, "Entering in generateDispatchSlipPdf : %s", pShipmentNumber);
		IShipmentService lIShipmentService = new ShipmentServiceImpl();
		Response lResponse = lIShipmentService.generateDispatchSlipPdf(pShipmentNumber);
		return lResponse;
	}

	@GET
	@Produces({ "application/pdf", "image/jpeg", "image/ief", "image/png", "image/jpg" })
	@Path("sellerDeliveryProof/{shipmentnumber}")
	public Response getSellerDeliveryProof(@PathParam("shipmentnumber") String shipmentNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerDeliveryProof : %s", shipmentNumber);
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
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateSupplementaryInvoiceDetails :: pShipmentItemDetails :: %s", pShipmentItemDetails);
		JSONObject inputJson = new JSONObject(pShipmentItemDetails);
		IShipmentService shipmentServiceImpl = new ShipmentServiceImpl();
		JSONObject lResponse = shipmentServiceImpl.updateSupplementaryInvoiceDetails(inputJson);
		LoggerUtility.printDebugLog(LOGGER, "leaving updateSupplementaryInvoiceDetails :: response :: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/serviceShipmentDispatch")
	public String serviceShipmentDispatch(String pShipmentDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in shipmentDispatch :: pShipmentDetails :: %s", pShipmentDetails);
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
					LOGGER.fatal(LiteralConstants.JSON_EXCEPTION_IN_SHIPMENT_DISPATCH, e);
				}

			} catch (Exception ex) {
				LOGGER.fatal("Exception in ShipmentDispatch :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal(LiteralConstants.JSON_EXCEPTION_IN_SHIPMENT_DISPATCH, e);
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving shipmentDispatch :: response :: %s", lResponse);
		return lResponse.toString();
	}
	
	//start GEMFMT-2737
	@POST
	@Path("/generateInvoiceDetailsChecksData")
	public String generateInvoiceDetailsChecksData(String pShipment) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getnerateServiceInvoicePreview in service class with shipment number %s", pShipment);
		JSONObject lResponse = new JSONObject();
		try {
			IShipmentService lShipmentService = new ShipmentServiceImpl();
			Shipment lShipment = (Shipment) StringUtils.convertJsonToEntity(pShipment, Shipment.class);
			lResponse = lShipmentService.generateInvoiceDetailsChecksData(lShipment);
		} catch (Exception exc) {
			LOGGER.fatal("Exception while getting data :: " + exc);
		}
		return lResponse.toString();
	}
	//end GEMFMT-2737

	@POST
	@Path("/generateServiceShipmentPreview")
	public String generateServiceShipmentPreview(String pShipment) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getnerateServiceInvoicePreview in service class with shipment number %s", pShipment);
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
		LoggerUtility.printDebugLog(LOGGER, "Entering in getTotalForFulfilment : %s", pInput);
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
		LoggerUtility.printDebugLog(LOGGER, "Entering in getSellerSupportingDoc : %s", shipmentNumber);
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
		LoggerUtility.printDebugLog(LOGGER,"Entering in serviceShipmentAccepted :: pShipmentDetails :: %s", pShipmentDetails);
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
		
		LoggerUtility.printDebugLog(LOGGER, "leaving serviceShipmentAccepted :: response :: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/serviceShipmentRejected")
	public String serviceShipmentRejected(String pShipmentDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in serviceShipmentRejected :: pShipmentDetails :: %s", pShipmentDetails);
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
		LoggerUtility.printDebugLog(LOGGER, "leaving serviceShipmentRejected :: response :: %s", lResponse);
		return lResponse.toString();
	}

	@GET
	@Produces({ "application/pdf" })
	@Path("servicesellertaxinvoice/{billingcyclenumber}")
	public Response getServiceSellerTaxInvoice(@PathParam("billingcyclenumber") String billingCycleNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getServiceSellerTaxInvoice : %s", billingCycleNumber);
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
		LoggerUtility.printDebugLog(LOGGER, "Entering in getInvoiceEntity :: %s", pEntityDetails);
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
		LoggerUtility.printDebugLog(LOGGER, "leaving getInvoiceEntity :: response :: %s", lResponse);
		return lResponse.toString();
	}

	@GET
	@Produces({ "application/pdf" })
	@Path("sellerEwayBillDocument/{shipmentnumber}")
	public Response getEwayBillDocument(@PathParam("shipmentnumber") String shipmentNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getEwayBillDocument : %s", shipmentNumber);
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
		LoggerUtility.printDebugLog(LOGGER, "Entering in raisePaymentRequest :: %s", pShipmentNumber);
		JSONObject lResponse = new JSONObject();
		if (pShipmentNumber != null) {
			try {
				IShipmentService lShipmentService = new ShipmentServiceImpl();
				JSONObject lJsonObject = new JSONObject(pShipmentNumber);
				String lShipmentNumber = lJsonObject.getString(WorkflowConstants.SHIPMENT_NUMBER);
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
		LoggerUtility.printDebugLog(LOGGER, "leaving raisePaymentRequest :: response :: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/paymentReleaseResponse")
	public String paymentReleaseResponse(String pShipmentDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in paymentReleaseResponse :: pShipmentDetails :: %s", pShipmentDetails);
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
		LoggerUtility.printDebugLog(LOGGER, "leaving paymentReleaseResponse :: response :: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/generateDuplicateDispatchSlip")
	public String generateDuplicateDispatchSlip(String pShipmentNumber) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in Generate Duplicate Dispatch Slip :: pShipmentNumber :: %s", pShipmentNumber);
		JSONObject lResponse = new JSONObject();
		if (pShipmentNumber != null) {
			JSONObject lShipmentNumberJson = new JSONObject(pShipmentNumber);
			IShipmentService shipmentServiceImpl = new ShipmentServiceImpl();
			lResponse = shipmentServiceImpl.generateDuplicateDispatchSlip(lShipmentNumberJson.optString(WorkflowConstants.NUMBER));
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving Generate Duplicate Dispatch Slip :: response :: %s", lResponse);
		return lResponse.toString();
	}

	@GET
	@Produces({ "application/pdf" })
	@Path("sellerPVCDocument/{shipmentitemnumber}")
	public Response getPVCDocument(@PathParam("shipmentitemnumber") String shipmentItemNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getPVCDocument : %s", shipmentItemNumber);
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
	@Path("/checkShahayOrderInvoiceStatus")
	public String checkShahayOrderInvoiceStatus(String pOrderDetails) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in checkShahayOrderInvoiceStatus :: pOrderDetails :: %s", pOrderDetails);
		IShipmentService iShipmentService = new ShipmentServiceImpl();
		JSONObject lResponse = iShipmentService.checkShahayOrderInvoiceStatus(pOrderDetails);
		LoggerUtility.printDebugLog(LOGGER, "leaving ShipmentService checkShahayOrderInvoiceStatus :: response :: %s",
				lResponse);
		return lResponse.toString();

	}
		
	@POST
	@Path("/invokeCabServiceInvoicing")
	public String invokeCabServiceInvoicing(String pInputJson) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in invokeCabServiceInvoicing :: pInputJson :: %s", pInputJson);			
		JSONObject lResponse = new JSONObject();
		if(pInputJson != null && !pInputJson.isEmpty()) {
			JSONObject lInputJson = new JSONObject(pInputJson);
			IShipmentService iShipmentService = new ShipmentServiceImpl();
			lResponse = iShipmentService.invokeCabServiceInvoicing(lInputJson);			
		} else {
			lResponse.put(WorkflowConstants.RESPONSE_STATUS, WorkflowConstants.FAILURE);
			lResponse.put(WorkflowConstants.RESPONSE_MESSAGE,WorkflowConstants.INVALID_INPUT_PARAMETER);
		}
		return lResponse.toString();
	}
	
	//GEMFMT-2148
	@POST
	@Path("/isMaxBaseTotalCostReached")
	public String isMaxBaseTotalCostReached(String pInputJson) throws JSONException, SystemException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in isMaxBaseTotalCostReached :: pInputJson :: %s", pInputJson);
		JSONObject lResponse = new JSONObject();
		try {
			if (StringUtils.isNotBlank(pInputJson)) {
				IShipmentService iShipmentService = new ShipmentServiceImpl();
				lResponse = iShipmentService.isMaxBaseTotalCostReached(pInputJson);
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_STATUS, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT_PARAMETER);
			}

		} catch (Exception ex) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT_PARAMETER);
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
			if (StringUtils.isNotBlank(pInputJson)) {
				IShipmentService lShipmentService = new ShipmentServiceImpl();
				lResponse = lShipmentService.isMaxInvoiceAmountReached(pInputJson);
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_STATUS, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT_PARAMETER);
			}
		} catch (Exception ex) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT_PARAMETER);
			} catch (JSONException e) {
				LOGGER.fatal("JSONException in ShipmentService isMaxInvoiceAmountReached :: ", e);
			}
			LOGGER.fatal("Exception in ShipmentService isMaxInvoiceAmountReached:: ", ex);
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving isMaxInvoiceAmountReached lResponse : %s", lResponse);
		return lResponse.toString();
	}
	//GEMFMT-1787 ends

	//GEMFMT-2432 Starts
	@POST
	@Path("/getUninvoicedShipmentDetails")
	public String getUninvoicedShipmentDetails(String pInputJson) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getUninvoicedShipmentDetails : %s", pInputJson);
		JSONObject lResponse = new JSONObject();
		try {
			if (pInputJson != null && !pInputJson.isEmpty()) {
				IShipmentService lShipmentService = new ShipmentServiceImpl();
				lResponse = lShipmentService.getUninvoicedShipmentDetails(pInputJson);
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT_PARAMETER);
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
				String lContractNumber = lInputJson.optString(LiteralConstants.CONTRACT_NUMBER);
				String lOrderItemId = lInputJson.optString(LiteralConstants.ORDER_ITEM_ID);
				String lConsigneeArxId = lInputJson.optString(LiteralConstants.CONSIGNEE_ARX_ID);

				if (lContractNumber != null && !lContractNumber.isEmpty() && lOrderItemId != null
						&& !lOrderItemId.isEmpty() && lConsigneeArxId != null && !lConsigneeArxId.isEmpty()) {
					IShipmentService lShipmentService = new ShipmentServiceImpl();
					lResponse = lShipmentService.getViewShipmentDetails(lContractNumber, lOrderItemId, lConsigneeArxId);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT_PARAMETER);
				}
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT_PARAMETER);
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
		LoggerUtility.printDebugLog(LOGGER, "Entering in fetchStateCode with value %s", pOrderDetails);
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
		LoggerUtility.printDebugLog(LOGGER, "Leaving updatePendingOrder with response %s", lResponse.toString());
		return lResponse.toString();
	}
	
	@POST
	@Path("/getPendingCracOrders")
	public String getPendingCracOrders(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getPendingCracOrders");
		JSONObject lResponse = new JSONObject();
			try {
				if (pRequest != null && !pRequest.isEmpty()) {
					IShipmentService lShipmentService = new ShipmentServiceImpl();
					lResponse.put(LiteralConstants.DATA, lShipmentService.getPendingCracOrders(pRequest));
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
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
	
	@POST
	@Path("/pushEbillStatus")
	public String pushEbillStatus(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in pushEbillStatus with value %s", pRequest);
		JSONObject lResponse = new JSONObject();
		try {
			IShipmentService lShipmentService = new ShipmentServiceImpl();
			lResponse = lShipmentService.pushEbillStatus(pRequest);
		} catch (Exception e) {
			LOGGER.fatal("Exception in pushEbillStatus : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in pushEbillStatus : ", e1);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving pushEbillStatus with response %s", lResponse.toString());
		return lResponse.toString();
	}
}
