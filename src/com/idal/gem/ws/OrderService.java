/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.ws;

import java.util.List;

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

import com.idal.gem.constants.ErrorMessageConstants;
import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.entities.ConsumableUnitData;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.ServiceAggregateCycle;
import com.idal.gem.entities.ServiceLog;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IEpbgService;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IOrderServiceHelper;
import com.idal.gem.interfaces.IServicesService;
import com.idal.gem.interfaces.IShipmentService;
import com.idal.gem.service.EpbgServiceImpl;
import com.idal.gem.service.OrderServiceHelperImpl;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.service.ServicesServiceImpl;
import com.idal.gem.service.ShipmentServiceImpl;
import com.idal.gem.tools.JSONUtility;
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
@Path("/orderws")
public class OrderService {

	private static final Logger LOGGER = LogManager.getLogger(OrderService.class.getName());

	@POST
	@Path("/createOrder")
	public String createOrder(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in createOrder :: pOrderDetails :: %s", pOrderDetails);
		JSONObject lResponse = new JSONObject();
		if (pOrderDetails != null) {
			try {
				IOrderService orderSrv = new OrderServiceImpl();
				Order lOrder = (Order) StringUtils.convertJsonToEntity(pOrderDetails, Order.class);
					lResponse = orderSrv.createOrder(lOrder, pOrderDetails);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in createOrder :: ", syex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService createOrder " + e.getMessage());
				}

			} catch (Exception ex) {
				LOGGER.fatal("Exception in createOrder :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService createOrder " + e.getMessage());
				}

			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving createOrder :: response :: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/updateOrder")
	public String updateOrder(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateOrder :: pOrderDetails :: %s", pOrderDetails);
		JSONObject lResponse = new JSONObject();
		if (pOrderDetails != null) {
			try {
				IOrderService orderSrv = new OrderServiceImpl();
				Order lOrder = (Order) StringUtils.convertJsonToEntity(pOrderDetails, Order.class);
				lResponse = orderSrv.updateOrder(lOrder);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in updateOrder :: ", syex);
			} catch (Exception ex) {
				LOGGER.fatal("Exception in updateOrder :: ", ex);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving updateOrder :: response ::  %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/cancelOrder")
	public String orderCancelled(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in cancelOrder :: pOrderDetails :: %s", pOrderDetails);
		JSONObject lResponse = new JSONObject();
		if (pOrderDetails != null) {
			try {
				IOrderService orderSrv = new OrderServiceImpl();
				Order lOrder = (Order) StringUtils.convertJsonToEntity(pOrderDetails, Order.class);
				lResponse = orderSrv.cancelOrder(lOrder);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in Order Cancelled :: ", syex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in Order Cancelled", e);
				}

			} catch (Exception ex) {
				LOGGER.fatal("Exception in Order Cancelled :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in Order Cancelled", e);
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving orderCancelled :: response :: %s", lResponse);
		
		return lResponse.toString();
	}

	@POST
	@Path("/updateAndRoute")
	public String updateAndRoute(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateAndRoute :: pOrderDetails :: %s", pOrderDetails);
		JSONObject lResponse = new JSONObject();
		if (pOrderDetails != null) {
			try {
				IOrderService orderSrv = new OrderServiceImpl();
				Order lOrder = (Order) StringUtils.convertJsonToEntity(pOrderDetails, Order.class);
				lResponse = orderSrv.updateAndRoute(lOrder);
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
	@Path("/getOrder")
	public String getOrder(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getOrder :: pOrderDetails :: %s", pOrderDetails);
		JSONObject lResponse = new JSONObject();
		if (pOrderDetails != null) {
			try {
				IOrderService lOrderService = new OrderServiceImpl();
				JSONObject lJsonObject = new JSONObject(pOrderDetails);
				String contractNumber = lJsonObject.getString(WorkflowConstants.NUMBER);
				Order lOrder = null;
				if (contractNumber != null)
					lOrder = lOrderService.getOrder(contractNumber);
				if (lOrder != null) {
					String lStrOrder = StringUtils.convertEntityToJson(lOrder, Order.class);
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(LiteralConstants.DATA, lStrOrder);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order id not found");
				}

			} catch (SystemException syex) {
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService getOrder " + e.getMessage());
				}

				LOGGER.fatal("SystemException in OrderService getOrder :: ", syex);
			} catch (Exception ex) {
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService getOrder " + e.getMessage());
				}

				LOGGER.fatal("Exception in getOrder :: ", ex);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving getOrder :: response :: ");
		return lResponse.toString();
	}

	@POST
	@Path("/getOrders")
	public String getOrders(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getOrders :: pOrderDetails :: %s", pOrderDetails);

		JSONObject lResponse = new JSONObject();
		if (pOrderDetails != null) {
			try {
				IOrderService orderSrv = new OrderServiceImpl();
				lResponse = orderSrv.getOrders(pOrderDetails);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in getOrders :: ", syex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService getOrders " + e.getMessage());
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
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving getOrders");
		return lResponse.toString();
	}

	@POST
	@Path("/expireOrder")
	public String expireOrder(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in expireOrder :: pOrderDetails :: %s", pOrderDetails);
		JSONObject lResponse = new JSONObject();
		if (pOrderDetails != null) {
			try {
				IOrderService orderSrv = new OrderServiceImpl();
				Order lOrder = (Order) StringUtils.convertJsonToEntity(pOrderDetails, Order.class);
				lResponse = orderSrv.expireOrder(lOrder);
			} catch (SystemException syex) {
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService expireOrder ", e);
				}
				LOGGER.fatal("SystemException in expireOrder :: ", syex);
			} catch (Exception ex) {
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService expireOrder ", e);
				}
				LOGGER.fatal("Exception in extendOrder :: ", ex);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving expireOrder :: lResponse ::  %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/rejectOrder")
	public String rejectOrder(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in rejectOrder :: pOrderDetails :: %s", pOrderDetails);
		JSONObject lResponse = new JSONObject();
		if (pOrderDetails != null) {
			try {
				IOrderService orderSrv = new OrderServiceImpl();
				Order lOrder = (Order) StringUtils.convertJsonToEntity(pOrderDetails, Order.class);
				lResponse = orderSrv.rejectOrder(lOrder);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in rejectOrder :: ", syex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService rejectOrder ", syex);
				}
			} catch (Exception ex) {
				LOGGER.fatal("Exception in rejectOrder :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService rejectOrder ", ex);
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving rejectOrder :: lResponse ::  %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/acceptOrder")
	public String acceptOrder(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in acceptOrder :: pOrderDetails :: %s", pOrderDetails);
		JSONObject lResponse = new JSONObject();
		if (pOrderDetails != null) {
			try {
				IOrderService orderSrv = new OrderServiceImpl();
				Order lOrder = (Order) StringUtils.convertJsonToEntity(pOrderDetails, Order.class);
				lResponse = orderSrv.acceptOrder(lOrder);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in acceptOrder :: ", syex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService acceptOrder ", syex);
				}
			} catch (Exception ex) {
				LOGGER.fatal("Exception in acceptOrder :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService acceptOrder ", ex);
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving acceptOrder :: lResponse :: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/adhocOrderRoute")
	public String adhocOrderRoute(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in adhoc order Route :: pOrderDetails :: %s", pOrderDetails);
		JSONObject lResponse = new JSONObject();
		if (pOrderDetails != null) {
			try {
				IOrderService orderSrv = new OrderServiceImpl();
				Order lOrder = (Order) StringUtils.convertJsonToEntity(pOrderDetails, Order.class);
				lResponse = orderSrv.adhocRoute(lOrder);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in adhoc route :: ", syex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService adhoc order route ", syex);
				}
			} catch (Exception ex) {
				LOGGER.fatal("Exception in adhocOrderRoute :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService adhoc Order Route ", ex);
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving adhoc Order Route :: lResponse :: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/createServiceLog")
	public String createServiceLog(String pServiceLogDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in createServiceLog methos in Service class :: %s", pServiceLogDetails);
		ServiceLog lServiceLog = null;
		JSONObject lResponse = new JSONObject();
		try {
			IOrderService orderSrv = new OrderServiceImpl();
			lServiceLog = (ServiceLog) StringUtils.convertJsonToEntity(pServiceLogDetails, ServiceLog.class);
			lResponse = orderSrv.createServiceLog(lServiceLog);
		} catch (Exception exception) {
			LOGGER.fatal("exception in Create Service Log Service Class :: " + exception);
			try {
				if(lServiceLog != null) {
				lResponse.put("Service Log id", lServiceLog.getService_log_id());
				}
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Failure in sercice log creation");
			} catch (JSONException e) {

				LOGGER.fatal(
						"Exception in Converting the failure response to json in createServiceLog Service Class ::  "
								+ e);
			}
		}

		return null;
	}

	@POST
	@Path("/getBillingCycles")
	public String getBillingCycles(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getBillingCycles : pOrderDetails : %s", pOrderDetails);

		JSONObject lResponse = new JSONObject();
		if (pOrderDetails != null) {
			try {
				JSONObject lJsonObject = new JSONObject(pOrderDetails);
				String pOrderItemId = lJsonObject.getString(WorkflowConstants.ORDER_ITEM_ID);
				String pConsigneeArxId = lJsonObject.getString(WorkflowConstants.CONSIGNEE_ARX_ID);
				IOrderService lOrderService = new OrderServiceImpl();
				JSONArray jsonArray = null;
				if (pOrderItemId != null && pConsigneeArxId != null)
					jsonArray = lOrderService.getBillingCycles(pOrderItemId, pConsigneeArxId);
				if (jsonArray != null && jsonArray.length() > 0) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(LiteralConstants.DATA, jsonArray);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Billing cycle not found");
				}
			} catch (SystemException syex) {
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService getBillingCycles : ", e);
				}
				LOGGER.fatal("SystemException in OrderService getBillingCycles : ", syex);
			} catch (Exception ex) {
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService getBillingCycles : ", e);
				}
				LOGGER.fatal("Exception in getBillingCycles : ", ex);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving getBillingCycles : response : %s", lResponse);

		return lResponse.toString();
	}

	@POST
	@Path("/getAggregateCycles")
	public String getAggregateCycles(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getAggregateCycles : pOrderDetails : %s", pOrderDetails);
		JSONObject lResponse = new JSONObject();
		if (pOrderDetails != null) {
			try {
				JSONObject lJsonObject = new JSONObject(pOrderDetails);
				String pBillingCycleId = lJsonObject.getString(WorkflowConstants.BILLING_CYCLE_ID);
				String pConsumer = lJsonObject.getString("consumer");
				IOrderService lOrderService = new OrderServiceImpl();
				JSONArray jsonArray = null;
				if (pBillingCycleId != null && pConsumer != null)
					jsonArray = lOrderService.getAggregateCycles(pBillingCycleId, pConsumer);
				if (jsonArray != null && jsonArray.length() > 0) {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
					lResponse.put(LiteralConstants.DATA, jsonArray);
				} else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Aggregate cycle not found");
				}
			} catch (SystemException syex) {
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService getAggregateCycles : ", e);
				}
				LOGGER.fatal("SystemException in OrderService getAggregateCycles : ", syex);
			} catch (Exception ex) {
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService getAggregateCycles : ", e);
				}
				LOGGER.fatal("Exception in getAggregateCycles : ", ex);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving getAggregateCycles : response : %s", lResponse);

		return lResponse.toString();
	}

	@POST
	@Path("/getLogCycles")
	public String getLogCycles(String pLogCycleDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getLogCycles : pLogCycleDetails : %s", pLogCycleDetails);

		JSONObject lResponse = new JSONObject();
		try {
			IOrderService lOrderService = new OrderServiceImpl();
			lResponse = lOrderService.getLogCycles(pLogCycleDetails);
		} catch (SystemException | JSONException exception) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, exception.getMessage());
			} catch (JSONException e) {
				LOGGER.fatal("JSONException in OrderService getLogCycles : ", e);
			}
			LOGGER.fatal("SystemException in OrderService getLogCycles : ", exception);
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving getLogCycles : lResponse : %s", lResponse);

		return lResponse.toString();
	}

	@POST
	@Path("/getTpParams")
	public String getTpParams(String orderItemJSON) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getTpParams with input :: %s", orderItemJSON);
		JSONObject lResponse = new JSONObject();

		try {
			IOrderService iOrderService = new OrderServiceImpl();
			JSONObject input = new JSONObject(orderItemJSON);
			String order_item_id = input.getString(WorkflowConstants.ORDER_ITEM_ID);
			lResponse = iOrderService.getTpParams(order_item_id);
		} catch (Exception exception) {
			LOGGER.fatal("Exception while service call : getTpParams :", exception);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/updateServiceLogSheetWithSellerData")
	public String updateServiceLogSheetWithSellerData(String serviceLogJSON) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateServiceLogSheetWithSellerData with input :: %s", serviceLogJSON);
		JSONObject lResponse = new JSONObject();
		try {
			IOrderService iOrderService = new OrderServiceImpl();
			List<ServiceLog> lServiceLogList = StringUtils.convertJsonToServiceLogList(serviceLogJSON,
					ServiceLog.class);
			lResponse = iOrderService.updateServiceLogSellerData(lServiceLogList);

		} catch (Exception exception) {
			LOGGER.fatal("Exception while service call : updateServiceLogSheetWithSellerData :", exception);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/updateServiceLogSheetWithConsigneeApprovedData")
	public String updateServiceLogSheetWithConsigneeApprovedData(String pServiceLog) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateServiceLogSheetWithConsigneeApprovedData : pServiceLog : %s", pServiceLog);
		JSONObject lResponse = new JSONObject();
		try {
			IOrderService iOrderService = new OrderServiceImpl();
			List<ServiceLog> lServiceLogList = StringUtils.convertJsonToServiceLogList(pServiceLog, ServiceLog.class);
			lResponse = iOrderService.updateServiceLogConsigneeData(lServiceLogList);
		} catch (Exception exception) {
			LOGGER.fatal("Exception in updateServiceLogSheetWithConsigneeApprovedData : ", exception);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/updateServiceAggregateCycleSellerData")
	public String updateServiceAggregateCycleSellerData(String pServiceAggregateCycle) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateServiceAggregateCycleSellerData with input :: %s", pServiceAggregateCycle);
		JSONObject lResponse = new JSONObject();
		try {
			IOrderService iOrderService = new OrderServiceImpl();
			ServiceAggregateCycle lServiceAggregateCycle = (ServiceAggregateCycle) StringUtils
					.convertJsonToEntity(pServiceAggregateCycle, ServiceAggregateCycle.class);
			lResponse = iOrderService.updateAggregateCycleSellerData(lServiceAggregateCycle);
		} catch (Exception exception) {
			LOGGER.fatal("Exception while service call : updateServiceAggregateCycleSellerData : ", exception);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/updateServiceAggregateCycleConsigneeData")
	public String updateServiceAggregateCycleConsigneeData(String pServiceAggregateCycle) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateServiceAggregateCycleConsigneeData with input :: %s", pServiceAggregateCycle);
		JSONObject lResponse = new JSONObject();
		try {
			IOrderService iOrderService = new OrderServiceImpl();
			ServiceAggregateCycle lServiceAggregateCycle = (ServiceAggregateCycle) StringUtils
					.convertJsonToEntity(pServiceAggregateCycle, ServiceAggregateCycle.class);
			lResponse = iOrderService.updateAggregateCycleConsigneeData(lServiceAggregateCycle);
		} catch (Exception exception) {
			LOGGER.fatal("Exception while service	 call : updateServiceAggregateCycleConsigneeData :", exception);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/createConsumableUnitData")
	public String createConsumableUnitData(String pConsumableIdentity) {
		JSONObject lResponse = new JSONObject();
		try {
			IOrderService iOrderService = new OrderServiceImpl();
			ConsumableUnitData consumableUnitData = (ConsumableUnitData) StringUtils
					.convertJsonToEntity(pConsumableIdentity, ConsumableUnitData.class);
			lResponse = iOrderService.createConsumableUnitData(consumableUnitData);
		} catch (Exception exception) {
			LOGGER.fatal("Exception while getting createConsumableUnitData : ", exception);
		}

		return lResponse.toString();
	}

	@POST
	@Path("getConsumableUnitdata")
	public String getConsumableUnitdata(String inputString) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getConsumableUnitdata with input :: %s", inputString);
		JSONObject lResponse = new JSONObject();
		try {
			IOrderService orderService = new OrderServiceImpl();
			JSONObject inputJOSN = new JSONObject(inputString);
			lResponse = orderService.getConsumableUnitData(inputJOSN);
		} catch (Exception exception) {
			LOGGER.fatal("Exception while getting getConsumableUnitdata : ", exception);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/getLogDetails")
	public String getLogDetails(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getLogDetails : pOrderDetails : %s", pOrderDetails);

		JSONObject lResponse = new JSONObject();
		if (pOrderDetails != null) {
			try {
				JSONObject lJsonObject = new JSONObject(pOrderDetails);
				IOrderService lOrderService = new OrderServiceImpl();
				JSONObject jsonObject = lOrderService.getLogDetails(lJsonObject);
			} catch (SystemException syex) {
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService getLogDetails : ", e);
				}
				LOGGER.fatal("SystemException in OrderService getLogDetails : ", syex);
			} catch (Exception ex) {
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService getLogDetails : ", e);
				}
				LOGGER.fatal("Exception in getLogDetails : ", ex);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving getLogDetails : lResponse : %s", lResponse);

		return lResponse.toString();
	}

	@POST
	@Path("/viewLogDiary")
	public String viewLogDiary(String pInputData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in viewLogDiary Service class with input json  :: %s", pInputData);
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject pInputJSON = new JSONObject(pInputData);
			IOrderService orderService = new OrderServiceImpl();
			lResponse = orderService.viewLogDiary(pInputJSON);
		} catch (Exception exception) {
			LOGGER.fatal("Exception while view log Diary :: ", exception);
		}

		return lResponse.toString();
	}

	@POST
	@Path("/updateConsumableIdentityUnitData")
	public String updateConsumableIdentity(String pInputData) {
		LoggerUtility.printDebugLog(LOGGER, "Enter in Consumable Identity Service :: %s", pInputData);
		JSONObject lReponse = new JSONObject();
		try {
			JSONObject inputJOSN = new JSONObject(pInputData);
			if (inputJOSN.has(LiteralConstants.DATA) && inputJOSN.has(WorkflowConstants.ORDER_ITEM_ID) && inputJOSN.has(WorkflowConstants.CONSIGNEE_ARX_ID)
					&& inputJOSN.has(WorkflowConstants.DB_CONTRACT_NUMBER)) {
				String contract_number = inputJOSN.getString(WorkflowConstants.DB_CONTRACT_NUMBER);
				String order_item_id = inputJOSN.getString(WorkflowConstants.ORDER_ITEM_ID);
				String consignee_arx_id = inputJOSN.getString(WorkflowConstants.CONSIGNEE_ARX_ID);
				IOrderService orderService = new OrderServiceImpl();
				List<ConsumableUnitData> consumableList = StringUtils.convertJsonToConsumableUnitDataList(
						inputJOSN.getJSONArray(LiteralConstants.DATA).toString(), ConsumableUnitData.class);
				lReponse = orderService.updateConsumableUnitIFields(consumableList, contract_number, order_item_id,
						consignee_arx_id);
			}
		} catch (Exception exception) {
			LOGGER.fatal("Exception in Service Class ", exception);

			try {
				lReponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lReponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Enable to update Data");
			} catch (Exception exception2) {
				LOGGER.fatal("exception while parse failure data into json object .");
			}
		}
		return lReponse.toString();
	}

	@POST
	@Path("/orderCancelBuyerRequest")
	public String orderCancelBuyerRequest(String pOrderNuber) {
		LoggerUtility.printDebugLog(LOGGER, "Enter in orderCancelBuyerRequest with input %s", pOrderNuber);
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject inputJSON = null;
			if (pOrderNuber != null) {
				inputJSON = new JSONObject(pOrderNuber);
				if (inputJSON.has(WorkflowConstants.DB_CONTRACT_NUMBER) && (inputJSON.has("rejection_reason") || inputJSON.has("rejection_remarks"))) {
					String lnewContractEndDate = "";
					String contractNumber = inputJSON.getString(WorkflowConstants.DB_CONTRACT_NUMBER);
					String rejectionReason = inputJSON.optString("rejection_reason");
					if (inputJSON.has(WorkflowConstants.NEW_CONTRACT_END_DATE) && inputJSON.get(WorkflowConstants.NEW_CONTRACT_END_DATE) != null)
						lnewContractEndDate = inputJSON.getString(WorkflowConstants.NEW_CONTRACT_END_DATE);
					IOrderService orderService = new OrderServiceImpl();
					lResponse = orderService.orderCancellationBuyerRequest(contractNumber, rejectionReason,
							lnewContractEndDate, pOrderNuber);
				}
			}
		} catch (Exception exception) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				LOGGER.fatal("Exception in orderCancelBuyerRequest : ", exception);
			} catch (JSONException e) {
				e.printStackTrace();
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving orderCancelBuyerRequest : lResponse : %s", lResponse);

		return lResponse.toString();
	}

	@POST
	@Path("/orderCancellationSellerResponse")
	public String orderCancellationSellerResponse(String pOrderNuber) {
		LoggerUtility.printDebugLog(LOGGER, "Enter in orderCancellationSellerResponse with input %s", pOrderNuber);
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject inputJSON = null;
			if (pOrderNuber != null) {
				inputJSON = new JSONObject(pOrderNuber);
				if (inputJSON.has(WorkflowConstants.DB_CONTRACT_NUMBER) && inputJSON.has(WorkflowConstants.RESPONSE)) {
					String contract_number = inputJSON.getString(WorkflowConstants.DB_CONTRACT_NUMBER);
					String response = inputJSON.getString(WorkflowConstants.RESPONSE);
					String reason = "";
					String sellerRemark=inputJSON.optString("sellerRemark", "");
					IOrderService orderService = new OrderServiceImpl();

					lResponse = orderService.orderCancellationSellerResponse(contract_number, response, reason,sellerRemark);
				}
			}
		} catch (Exception exception) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				LOGGER.fatal("Exception in OrdeServiceImpl class :: ", exception);
			} catch (JSONException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
		return lResponse.toString();
	}

	@POST
	@Path("/approveOrRejectConsumableDataByConsignee")
	public String approveOrRejectConsumableDataByConsignee(String pInputData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in approveOrRejectConsumableDataByConsignee : pInputData : %s", pInputData);
		JSONObject lReponse = new JSONObject();
		try {
			JSONObject lInputJSON = new JSONObject(pInputData);
			if (lInputJSON.has(WorkflowConstants.ORDER_ITEM_ID) && lInputJSON.has(WorkflowConstants.CONSIGNEE_ARX_ID)
					&& lInputJSON.has(WorkflowConstants.DB_CONTRACT_NUMBER) && lInputJSON.has("consumable_data")) {
				String lContractNumber = lInputJSON.getString(WorkflowConstants.DB_CONTRACT_NUMBER);
				String lOrderItemId = lInputJSON.getString(WorkflowConstants.ORDER_ITEM_ID);
				String lConsigneeArxId = lInputJSON.getString(WorkflowConstants.CONSIGNEE_ARX_ID);
				JSONArray lConsumableData = lInputJSON.getJSONArray("consumable_data");
				IOrderService orderService = new OrderServiceImpl();
				lReponse = orderService.approveOrRejectConsumableDataByConsignee(lContractNumber, lOrderItemId,
						lConsigneeArxId, lConsumableData);
			} else {
				lReponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lReponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT);
			}
		} catch (Exception exception) {
			LOGGER.fatal("Exception in approveOrRejectConsumableDataByConsignee : ", exception);
			try {
				lReponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lReponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Enable to approve consumable data.");
			} catch (Exception exception2) {
				LOGGER.fatal(
						"exception while parse failure data into json object : approveOrRejectConsumableDataByConsignee : ",
						exception2);
			}
		}
		return lReponse.toString();
	}

	@POST
	@Path("/submitSellerAggregateCycle")
	public String submitSellerAggregateCycle(String pInputData) {
		LoggerUtility.printDebugLog(LOGGER, "Enter in submitSellerAggregateCycle with agregate cycle id :: %s", pInputData);
		JSONObject lResponse = new JSONObject();
		try {
			IOrderService orderService = new OrderServiceImpl();
			JSONObject inputDataJson = new JSONObject(pInputData);

			if (inputDataJson.has(WorkflowConstants.AGGREGATE_CYCLE_ID) || !inputDataJson.getString(WorkflowConstants.AGGREGATE_CYCLE_ID).equals("0")) {
				lResponse = orderService.submitSellerAggregateCycle(inputDataJson.getString(WorkflowConstants.AGGREGATE_CYCLE_ID));
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT);
			}
		} catch (JSONException jsonException) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT);
			} catch (JSONException jsonException2) {
				LOGGER.fatal(LiteralConstants.FAILURE_RESPONSE_PARSE_EXCEPTION, jsonException2);
			}
		} catch (Exception exception) {
			LOGGER.fatal("Exception in submitSellerAggregateCycle method in service class :: ", exception);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/submitConsigneeAggregateCycle")
	public String submitConsigneeAggregateCycle(String pInputData) {
		LoggerUtility.printDebugLog(LOGGER, "Enter in submitSellerAggregateCycle with agregate cycle id :: %s", pInputData);
		JSONObject lResponse = new JSONObject();
		try {
			IOrderService orderService = new OrderServiceImpl();
			JSONObject inputDataJson = new JSONObject(pInputData);
			if (inputDataJson.has(WorkflowConstants.AGGREGATE_CYCLE_ID) || !inputDataJson.getString(WorkflowConstants.AGGREGATE_CYCLE_ID).equals("0")) {
				lResponse = orderService.submitConsigneeAggregateCycle(inputDataJson.getString(WorkflowConstants.AGGREGATE_CYCLE_ID));
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT);
			}
		} catch (JSONException jsonException) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT);
			} catch (JSONException jsonException2) {
				LOGGER.fatal(LiteralConstants.FAILURE_RESPONSE_PARSE_EXCEPTION, jsonException2);
			}
		} catch (Exception exception) {
			LOGGER.fatal("Exception in submitSellerAggregateCycle method in service class :: ", exception);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/updateServiceStartDate")
	public String updateServiceStartDate(String pInputData) {
		LoggerUtility.printDebugLog(LOGGER, "Enter in updateServiceStartDate : pInputData : %s", pInputData);

		JSONObject lResponse = new JSONObject();
		try {
			IOrderService orderService = new OrderServiceImpl();
			JSONObject inputDataJson = new JSONObject(pInputData);
			if (inputDataJson.has(WorkflowConstants.SERVICE_START_DATE) || !inputDataJson.getString(WorkflowConstants.SERVICE_START_DATE).equals("0")
					|| inputDataJson.has(WorkflowConstants.DB_CONTRACT_NUMBER)
					|| !inputDataJson.getString(WorkflowConstants.DB_CONTRACT_NUMBER).equals("0")) {
				lResponse = orderService.updateServiceStartDate(inputDataJson.getString(WorkflowConstants.SERVICE_START_DATE),
						inputDataJson.getString(WorkflowConstants.DB_CONTRACT_NUMBER));
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, WorkflowConstants.INVALID_INPUT);
			}
		} catch (JSONException jsonException) {
			LOGGER.fatal("Exception in updateServiceStartDate : ", jsonException);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, jsonException.getMessage());
			} catch (JSONException jsonException2) {
				LOGGER.fatal(LiteralConstants.FAILURE_RESPONSE_PARSE_EXCEPTION, jsonException2);
			}
		} catch (Exception exception) {
			LOGGER.fatal("Exception in updateServiceStartDate :: ", exception);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/generateDuplicatePaymentReceipt")
	public String generateDuplicatePaymentReceipt(String input) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in generateDuplicatePaymentReceipt with input :: %s", input);
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject inputObject = new JSONObject(input);
			if (inputObject != null) {
				OrderServiceImpl impl = new OrderServiceImpl();
				lResponse = impl.generateDuplicatePaymentReceipt(inputObject);
			}
		} catch (Exception exception) {
			LOGGER.fatal("Exception : generateDuplicatePaymentReceipt : ", exception);
		}

		return lResponse.toString();
	}

	@POST
	@Path("/bidEpbgIntimitation")
	public String bidEpbgIntimitation(String pInput) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in bidEpbgIntimitation with data :: %s", pInput);
		JSONObject lRepsonse = new JSONObject();

		try {
			JSONObject contractNumberObject = new JSONObject(pInput);
			if (contractNumberObject != null) {
				EpbgServiceImpl epbgServiceImpl = new EpbgServiceImpl();
				String contractNumber = contractNumberObject.getString(WorkflowConstants.DB_CONTRACT_NUMBER);
				lRepsonse = epbgServiceImpl.bidEpbgIntimitation(contractNumber);
			}
		} catch (JSONException jsonException) {
			LOGGER.fatal("Exception in json ", jsonException);
		}

		return lRepsonse.toString();
	}

	@POST
	@Path("/insertIssueBankDetailsBidEpbg")
	public String insertIssueBankDetailsBidEpbg(String lInput) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in insertIssueBankDetailsBidEpbg  :: %s", lInput);
		JSONObject lResponse = new JSONObject();
		try {
			if (lInput != null) {
				EpbgServiceImpl epbgServiceImpl = new EpbgServiceImpl();
				JSONObject lInputJsonObject = new JSONObject(lInput);
				lResponse = epbgServiceImpl.insertIssueBankDetailsBidEpbg(lInputJsonObject);
			}
		} catch (Exception exception) {
			LOGGER.fatal("exception while insertIssueBankDetailsBidEpbg in service class ", exception);
		}

		return lResponse.toString();
	}

	@POST
	@Path("/getIssuerBankDetails")
	public String getIssuerBankdetails(String input) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getIssuerBankdetails with details :: %s", input);
		JSONObject lRsponse = new JSONObject();
		try {
			JSONObject inputObject = new JSONObject(input);
			String contractNumber = inputObject.getString(WorkflowConstants.DB_CONTRACT_NUMBER);
			String uinNumber = inputObject.getString("uin_no");
			EpbgServiceImpl epbgServiceImpl = new EpbgServiceImpl();
			lRsponse = epbgServiceImpl.getIssuerBankdetails(contractNumber, uinNumber);
		} catch (JSONException jsonException) {
			LOGGER.fatal("Exception in input json which is comming from UI :: ", input);
			try {
				lRsponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.SUCCESS);
				lRsponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid Input");
			} catch (JSONException jsonException2) {

			}
		}
		return lRsponse.toString();
	}

	@POST
	@Path("/getOrderStatsForSeller")
	public String getOrderStatsForSeller(String pInputDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getOrderStatsForSeller :: input details :: %s", pInputDetails);
		JSONObject lResponse = new JSONObject();
		if (pInputDetails != null) {
			try {
				IOrderService lOrderService = new OrderServiceImpl();
				JSONObject lJsonObject = new JSONObject(pInputDetails);
				String lOrganizationId = lJsonObject.getString(LiteralConstants.ORGANIZATION_ID);

				if (lOrganizationId != null)
					lResponse = lOrderService.getOrderStatsForSeller(lOrganizationId);
				else {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Organization id can not be blank");
				}

			} catch (Exception ex) {
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService getOrderStatsForSeller " + e.getMessage());
				}

				LOGGER.fatal("Exception in getOrderStatsForSeller :: ", ex);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving getOrderStatsForSeller :: response :: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/getTransactionPaymentDetails")
	public String getTransactionPaymentDetails(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getTransactionPaymentDetails with value %s", pOrderDetails); 
		
		JSONObject lResponse = new JSONObject();
		if (pOrderDetails != null) {
			try {
				IOrderService orderSrv = new OrderServiceImpl();
				lResponse = orderSrv.getTransactionPaymentDetails(pOrderDetails);
			} catch (Exception syex) {
				LOGGER.fatal("SystemException in getTransactionPaymentDetails :: ", syex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService getTransactionPaymentDetails " + e.getMessage());
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving getTransactionPaymentDetails %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/getServiceInvoiceData")
	public String getServiceInvoiceData(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getServiceInvoiceData :: pOrderDetails : %s", pOrderDetails);

		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pOrderDetails)) {
			try {
				IServicesService lIServicesService = new ServicesServiceImpl();
				lResponse = lIServicesService.getServiceInvoiceData(pOrderDetails);
			} catch (Exception e1) {
				LOGGER.fatal("Exception in getServiceInvoiceData : ", e1);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e1.getMessage());
				} catch (JSONException e2) {
					LOGGER.fatal("JSONException in getServiceInvoiceData : ", e2);
				}
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving getServiceInvoiceData : lResponse : %s", lResponse);

		return lResponse.toString();
	}

	@POST
	@Path("/getBillingData")
	public String getBillingData(String pBillingDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getBillingData : pBillingDetails : %s", pBillingDetails);
		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pBillingDetails)) {
			try {
				IServicesService lIServicesService = new ServicesServiceImpl();
				lResponse = lIServicesService.getBillingData(pBillingDetails);
			} catch (Exception e1) {
				LOGGER.fatal("Exception in getBillingData : ", e1);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e1.getMessage());
				} catch (JSONException e2) {
					LOGGER.fatal("JSONException in getBillingData : ", e2);
				}
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving getBillingData : lResponse : %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/regeneratePaymentReceipt")
	public String regeneratePaymentReceipt(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in regeneratePaymentReceipt :: pOrderDetails :: %s", pOrderDetails);
		JSONObject lResponse = new JSONObject();
		if (pOrderDetails != null) {
			try {
				IOrderService lOrderService = new OrderServiceImpl();
				JSONObject lJsonObject = new JSONObject(pOrderDetails);
				String contractNumber = lJsonObject.getString(WorkflowConstants.NUMBER);
				lResponse = lOrderService.regeneratePaymentReceipt(contractNumber);

			} catch (Exception ex) {
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService regeneratePaymentReceipt " + e.getMessage());
				}
				LOGGER.fatal("Exception in regeneratePaymentReceipt :: ", ex);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving regeneratePaymentReceipt :: response :: %s", lResponse);
		return lResponse.toString();
	}

	@GET
	@Produces("application/pdf")
	@Path("/paymentreceipt/{contractNumber}")
	public Response generatePaymentReciptPDF(@PathParam(WorkflowConstants.CONTRACT_NUMBER) String contractNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in generatePaymentReciptPDF for %s", contractNumber);
		IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
		return lOrderServiceHelper.generatePaymentReceiptPDF(contractNumber);
	}

	@POST
	@Path("/getTaxPercentage")
	public String getTaxPercentage(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getTaxPercentage : getTaxPercentage : %s", pOrderDetails);
		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pOrderDetails)) {
			try {
				JSONObject lJsonObject = new JSONObject(pOrderDetails);
				String lContractNumber = lJsonObject.getString(WorkflowConstants.DB_CONTRACT_NUMBER);
				String lState = lJsonObject.getString(WorkflowConstants.STATE);
				boolean isTdsApplicable = !JSONUtility.isValueBlank(lJsonObject, LiteralConstants.TAN_NO);
				IOrderService lOrderService = new OrderServiceImpl();
				lResponse = lOrderService.getTaxPercentage(lContractNumber, lState, isTdsApplicable);
			} catch (Exception e1) {
				LOGGER.fatal("Exception in getTaxPercentage : ", e1);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e1.getMessage());
				} catch (JSONException e2) {
					LOGGER.fatal("JSONException in getTaxPercentage : ", e2);
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving getTaxPercentage : lResponse : %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/initiateOrderPayment")
	public String initiateOrderPayment(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in initiateOrderPayment : initiateOrderPayment : %s", pOrderDetails);
		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pOrderDetails)) {
			try {
				JSONObject lJsonObject = new JSONObject(pOrderDetails);
				String lContractNumber = lJsonObject.getString(WorkflowConstants.DB_CONTRACT_NUMBER);
				String lStrAddress = lJsonObject.getString(LiteralConstants.ADDRESS);
				JSONObject lAddress = new JSONObject(lStrAddress);
				String lTanNumber =lJsonObject.optString(LiteralConstants.TAN_NO, null);
				IOrderService lOrderService = new OrderServiceImpl();
				lResponse = lOrderService.initiateOrderPayment(lContractNumber, lAddress, lTanNumber);
			} catch (Exception e1) {
				LOGGER.fatal("Exception in initiateOrderPayment : ", e1);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e1.getMessage());
				} catch (JSONException e2) {
					LOGGER.fatal("JSONException in initiateOrderPayment : ", e2);
				}
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving initiateOrderPayment : lResponse : %s", lResponse);

		return lResponse.toString();
	}

	@POST
	@Path("/cancelOrderPayment")
	public String cancelOrderPayment(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in cancelOrderPayment : cancelOrderPayment : %s", pOrderDetails);

		JSONObject lResponse = new JSONObject();
		if (StringUtils.isNotBlank(pOrderDetails)) {
			try {
				JSONObject lJsonObject = new JSONObject(pOrderDetails);
				String lContractNumber = lJsonObject.getString(WorkflowConstants.DB_CONTRACT_NUMBER);
				IOrderService lOrderService = new OrderServiceImpl();
				lResponse = lOrderService.cancelOrderPayment(lContractNumber,false);
			} catch (Exception e1) {
				LOGGER.fatal("Exception in cancelOrderPayment : ", e1);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e1.getMessage());
				} catch (JSONException e2) {
					LOGGER.fatal("JSONException in cancelOrderPayment : ", e2);
				}
			}
		}

		LoggerUtility.printDebugLog(LOGGER, "Leaving cancelOrderPayment : lResponse : %s", lResponse);
		return lResponse.toString();
	}

	@GET
	@Produces("application/pdf")
	@Path("/bidepbgpdf/{contractNumber}")
	public Response getBidEpbgPdf(@PathParam(WorkflowConstants.CONTRACT_NUMBER) String pContractNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getBidEpbgPdf : contractNumber : %s", pContractNumber);
		try {
			IEpbgService iEpbgService = new EpbgServiceImpl();
			return iEpbgService.getBidEpbgPdf(pContractNumber);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getBidEpbgPdf : ", e);
			ResponseBuilder lResponse = Response.serverError();
			return lResponse.build();
		}
	}

	@POST
	@Path("/getOrderMeta")
	public String getOrderMeta(String pInputPayload) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getOrderMeta in service class with input :: %s", pInputPayload);
		JSONObject lResponse = new JSONObject();
		try {
			if (pInputPayload != null) {
				JSONObject pContractNumber = new JSONObject(pInputPayload);
				String contractNumber = pContractNumber.getString(WorkflowConstants.DB_CONTRACT_NUMBER);
				IOrderService iOrderService = new OrderServiceImpl();
				lResponse = iOrderService.getOrderMeta(contractNumber);
			} else {
				LOGGER.fatal("Invalid input for getOrderMeta for contract number :: ", pInputPayload);
			}
		} catch (JSONException jsonException) {
			LOGGER.fatal("JSON Exception in getOrderMeta for contract number::", pInputPayload, jsonException);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/getContractPreview")
	public String getContractPreview(String pOrderNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getContractPreview : pOrderNumber : %s", pOrderNumber);
		JSONObject lResponse = new JSONObject();
		try {
			IOrderService lIOrderService = new OrderServiceImpl();
			lResponse = lIOrderService.getContractPreview(pOrderNumber);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getContractPreview : ", e);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/uploadLogSheet")
	public String uploadLogSheetData(String pServiceAggregateCycle) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in uploadLogSheetData with input :: %s", pServiceAggregateCycle);
		JSONObject lResponse = new JSONObject();
		try {
			IServicesService lServicesService = new ServicesServiceImpl();
			ServiceAggregateCycle lServiceAggregateCycle = (ServiceAggregateCycle) StringUtils
					.convertJsonToEntity(pServiceAggregateCycle, ServiceAggregateCycle.class);
			lResponse = lServicesService.uploadLogSheetData(lServiceAggregateCycle);
		} catch (Exception exception) {
			LOGGER.fatal("Exception while service call : uploadLogSheetData : ", exception);
		}
		return lResponse.toString();
	}

	@GET
	@Produces({ "application/pdf" })
	@Path("serviceLogSheet/{aggregatecyclenumber}")
	public Response getServiceLogSheet(@PathParam("aggregatecyclenumber") String pAggregateCycleNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getServiceLogSheet : %s", pAggregateCycleNumber);
		try {
			IServicesService lServicesService = new ServicesServiceImpl();
			return lServicesService.getServiceLogSheet(pAggregateCycleNumber);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getServiceLogSheet : ", e);
			ResponseBuilder lResponse = Response.serverError();
			return lResponse.build();
		}
	}

	@POST
	@Path("/raiseAmendmentRequest")
	public String raiseAmendmentRequest(String pAmendmentDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in raiseAmendmentRequest :: pAmendmentDetails :: %s", pAmendmentDetails);
		
		JSONObject lResponse = new JSONObject();
		if (pAmendmentDetails != null) {
			try {
				IOrderServiceHelper lOIOrderServiceHelper = new OrderServiceHelperImpl();
				lResponse = lOIOrderServiceHelper.raiseAmendmentRequest(pAmendmentDetails);
			} catch (Exception ex) {
				LOGGER.fatal(LiteralConstants.EXCEPTION_IN_RAISE_AMENDMENT_REQUEST, ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService raiseAmendmentRequest ", e);
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving raiseAmendmentRequest :: response :: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/orderAmendmentSellerResponse")
	public String orderAmendmentSellerResponse(String pOrderNuber) {
		LoggerUtility.printDebugLog(LOGGER, "Enter in orderAmendmentSellerResponse with input %s", pOrderNuber);
		JSONObject lResponse = new JSONObject();
		try {
			if (pOrderNuber != null) {
				JSONObject inputJSON = new JSONObject(pOrderNuber);
				if (inputJSON.has(LiteralConstants.ORDER_ID) && inputJSON.has(WorkflowConstants.RESPONSE)) {
					String contractNumber = inputJSON.getString(LiteralConstants.ORDER_ID);
					String response = inputJSON.getString(WorkflowConstants.RESPONSE);
					IOrderServiceHelper orderService = new OrderServiceHelperImpl();
					lResponse = orderService.orderAmendmentSellerResponse(contractNumber, response);
				}
			}
		} catch (Exception exception) {
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				LOGGER.fatal("Exception in orderService class :: ", exception);
			} catch (JSONException e) {
				e.printStackTrace();
			}
		}
		return lResponse.toString();
	}

	@POST
	@Path("/raiseAmendmentRequestBySeller")
	public String raiseAmendmentRequestBySeller(String pAmendmentDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in raiseAmendmentRequestBySeller :: pAmendmentDetails :: %s", pAmendmentDetails);
		JSONObject lResponse = new JSONObject();
		if (pAmendmentDetails != null) {
			try {
				IOrderServiceHelper lOIOrderServiceHelper = new OrderServiceHelperImpl();
				lResponse = lOIOrderServiceHelper.raiseAmendmentRequestBySeller(pAmendmentDetails);
			} catch (Exception ex) {
				LOGGER.fatal("Exception in raiseAmendmentRequestBySeller :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in OrderService raiseAmendmentRequestBySeller ", e);
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving raiseAmendmentRequestBySeller :: response :: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/cancelAmendmentRequest")
	public String cancelAmendmentRequest(String pAmendmentDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in cancelAmendmentRequest :: pAmendmentDetails :: %s", pAmendmentDetails);
		JSONObject lResponse = new JSONObject();
		try {
			IOrderServiceHelper lOIOrderServiceHelper = new OrderServiceHelperImpl();
			lResponse = lOIOrderServiceHelper.cancelAmendmentRequest(pAmendmentDetails);
		} catch (Exception ex) {
			LOGGER.fatal("Exception in cancelAmendmentRequest :: ", ex);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
			} catch (JSONException e) {
				LOGGER.fatal("JSONException in OrderService raiseAmendmentRequestBySeller ", e);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving cancelAmendmentRequest :: response :: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/getTimeBasedOrderReport")
	public String getTimeBasedOrderReport(String pTimeFrame) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getTimeBasedOrderReport with timeFrame : %s", pTimeFrame);
		JSONObject lResponse = new JSONObject();
		try {
			IOrderServiceHelper lIOrderServiceHelper = new OrderServiceHelperImpl();
			lResponse = lIOrderServiceHelper.getTimeBasedOrderReport(pTimeFrame);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getTimeBasedOrderReport : ", e);
		}
		return lResponse.toString();
	}

	@POST
	@Path("/validateOrderNumber")
	public String validateOrderNumber(String pOrderDetailJson) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in validateOrderNumber with value %s", pOrderDetailJson);
		JSONObject lResponse = new JSONObject();
		try {
			JSONObject lOrderDetailJson = new JSONObject(pOrderDetailJson);
			String lOrderNumber = lOrderDetailJson.getString(LiteralConstants.ORDER_NUMBER);
			String lEncryptedOrderNumber = lOrderDetailJson.getString("encOrderNumber");
			IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
			if (lOrderNumber != null && lEncryptedOrderNumber != null) {
				lResponse = lOrderServiceHelper.validateOrderNumber(lOrderNumber, lEncryptedOrderNumber);
			} else {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Invalid request.");
			}

		} catch (Exception e) {
			LOGGER.fatal("Exception in validateOrderNumber : ", e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal("JSONException in validateOrderNumber : ", e1);
			}

		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving validateOrderNumber with response %s", lResponse.toString());
		return lResponse.toString();
	}

	@POST
	@Path("/getQuaterlyTdsDetails")
	public String getQuaterlyTdsDetails(String pRequestData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getQuaterlyTdsDetails with value %s", pRequestData);
		IOrderServiceHelper lOIOrderServiceHelper = new OrderServiceHelperImpl();
		JSONObject lResponse = lOIOrderServiceHelper.getQuaterlyTdsDetails(pRequestData);
		LoggerUtility.printDebugLog(LOGGER, "leaving getQuaterlyTdsDetails with resposen: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/updateTdsCertificatePath")
	public String updateTdsCertificatePath(String pRequestData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateTdsCertificatePath with value : %s", pRequestData);
		IOrderServiceHelper lOIOrderServiceHelper = new OrderServiceHelperImpl();
		JSONObject lResponse = lOIOrderServiceHelper.updateTdsCertificatePath(pRequestData);
		LoggerUtility.printDebugLog(LOGGER, "leaving updateTdsCertificatePath with response: %s", lResponse);
		return lResponse.toString();
	}

	@GET
	@Produces({ "application/pdf", "image/jpeg", "image/ief", "image/png", "image/jpg" })
	@Path("/tdsCertificate/{contractNumber}")
	public Response getTdsCertificate(@PathParam(WorkflowConstants.CONTRACT_NUMBER) String pContractNumber) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getTdsCertificate : %s", pContractNumber);
		try {
			IOrderServiceHelper lOIOrderServiceHelper = new OrderServiceHelperImpl();
			return lOIOrderServiceHelper.getTdsCertificate(pContractNumber);
		} catch (Exception e) {
			LOGGER.fatal("Exception in getTdsCertificate : ", e);
			ResponseBuilder lResponse = Response.noContent();
			return lResponse.build();
		}
	}

	@POST
	@Path("/getFyTdsDetails")
	public String getFyTdsDetails(String pRequestData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getFyTdsDetails with value %s", pRequestData);
		IOrderServiceHelper lOIOrderServiceHelper = new OrderServiceHelperImpl();
		JSONObject lResponse = lOIOrderServiceHelper.getFyTdsDetails(pRequestData);
		LoggerUtility.printDebugLog(LOGGER, "leaving getFyTdsDetails with resposen: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/isSellerAmcPending")
	public String isSellerAmcPending(String pRequestData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in isSellerAmcPending with value %s", pRequestData);
		IOrderServiceHelper lOIOrderServiceHelper = new OrderServiceHelperImpl();
		JSONObject lResponse = lOIOrderServiceHelper.isSellerAmcPending(pRequestData);
		LoggerUtility.printDebugLog(LOGGER, "leaving isSellerAmcPending with respomse %s", lResponse);
		return lResponse.toString();
	}

	// GEMFMT-1901
	@POST
	@Path("/serviceAmendmentRequest")
	public String serviceAmendmentRequest(String pRequestData) {
		LoggerUtility.printDebugLog(LOGGER,
				"Entering in OrderService class serviceAmendmentRequest method with value %s", pRequestData);
		JSONObject lResponse = new JSONObject();
		try {
			IOrderServiceHelper lOIOrderServiceHelper = new OrderServiceHelperImpl();
			lResponse = lOIOrderServiceHelper.serviceAmendmentRequest(pRequestData);
		} catch (Exception e) {
			LOGGER.fatal("Exception in OrderService class serviceAmendmentRequest method: ", e);
		}
		LoggerUtility.printDebugLog(LOGGER,
				"Leaving OrderService class serviceAmendmentRequest method with respomse %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/serviceSellerAmendmentResponse")
	public String serviceSellerAmendmentResponse(String pRequestData) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in serviceSellerAmendmentResponse with value %s", pRequestData);
		IOrderServiceHelper lOIOrderServiceHelper = new OrderServiceHelperImpl();
		JSONObject lResponse = lOIOrderServiceHelper.serviceSellerAmendmentResponse(pRequestData);
		LoggerUtility.printDebugLog(LOGGER, "leaving serviceSellerAmendmentResponse with respomse %s", lResponse);
		return lResponse.toString();
	}
	
	@POST
	@Path("/routeOrderByContractNumber")
	public String routeOrderByContractNumber(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateOrder :: pOrderDetails :: %s", pOrderDetails);
		JSONObject lResponse = new JSONObject();
		if (pOrderDetails != null) {
			try {
				IOrderService orderSrv = new OrderServiceImpl();
				Order lOrder = (Order) StringUtils.convertJsonToEntity(pOrderDetails, Order.class);
				lResponse = orderSrv.updateOrder(lOrder);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in updateOrder :: ", syex);
			} catch (Exception ex) {
				LOGGER.fatal("Exception in updateOrder :: ", ex);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving updateOrder :: response :: %s", lResponse);
		return lResponse.toString();
	}
	
	@POST
	@Path("/checkPaymentStatus")
	public String checkPaymentStatus(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in checkPaymentStatus :: %s", pOrderDetails);
		JSONObject lResponse = new JSONObject();
		try{
			IOrderServiceHelper lOrderService = new OrderServiceHelperImpl();
			lResponse = lOrderService.checkPaymentStatus(pOrderDetails);
		}catch (JSONException e) {
			LOGGER.fatal("JSONException in checkPaymentStatus :: ", e);
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving checkPaymentStatus ::", lResponse);
		return lResponse.toString();
	}
	
	/* START changes for E-Invoice functionality - GEMFMT-2301 */
    /**
     * Method to retrieve state codes based on the parameters provided.
     * @param pOrderDetails
     * @return
     */
    @POST
    @Path("/fetchStateCode")
    public String fetchStateCode(String pOrderDetails) {
        LoggerUtility.printDebugLog(LOGGER, "Entering in fetchStateCode with value : %s", pOrderDetails);
        JSONObject lResponse = new JSONObject();
        try {
            IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
            lResponse = lOrderServiceHelper.fetchStateCode(pOrderDetails);
        } catch (Exception e) {
            LOGGER.fatal(LiteralConstants.GENERIC_EXCEPTION_IN_ORDER_SERVICE, e);
            try {
                lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
                lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
            } catch (JSONException e1) {
                LOGGER.fatal(LiteralConstants.JSON_EXCEPTION_IN_ORDER_SERVICE, e1);
            }
        }
        LoggerUtility.printDebugLog(LOGGER, "Leaving OrderService:fetchStateCode with response : %s", lResponse.toString());
        return lResponse.toString();
    }
    /* END changes for E-Invoice functionality - GEMFMT-2301 */
	
	@POST
	@Path("/getOrderJson")
	public String getOrderJson(String pOrderDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in getOrderJson with value: %s", pOrderDetails);
		JSONObject lResponse = new JSONObject();
        try {
            IOrderService lOrderService = new OrderServiceImpl();
            lResponse = lOrderService.getOrderJson(pOrderDetails);
        } catch (Exception e) {
            LOGGER.fatal(LiteralConstants.GENERIC_EXCEPTION_IN_ORDER_SERVICE, e);
            try {
                lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
                lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
            } catch (JSONException e1) {
                LOGGER.fatal(LiteralConstants.JSON_EXCEPTION_IN_ORDER_SERVICE, e1);
            }
        }
        LoggerUtility.printDebugLog(LOGGER, "Leaving OrderService:fetchStateCode with response : %s", lResponse.toString());
        return lResponse.toString();
	}
	
	@POST
	@Path("/updateOrderPaymentStatus")
	public String updateOrderPaymentStatus(String pOrderPaymentDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in updateOrderPaymentStatus with value: %s",
				pOrderPaymentDetails);
		JSONObject lResponse = new JSONObject();
		try {
			IOrderService lOrderService = new OrderServiceImpl();
			lResponse = lOrderService.updateOrderPaymentStatus(pOrderPaymentDetails);
		} catch (Exception e) {
			LOGGER.fatal(LiteralConstants.GENERIC_EXCEPTION_IN_ORDER_SERVICE, e);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e.getMessage());
			} catch (JSONException e1) {
				LOGGER.fatal(LiteralConstants.JSON_EXCEPTION_IN_ORDER_SERVICE, e1);
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "Leaving OrderService:updateOrderPaymentStatus with response : %s",
				lResponse);
		return lResponse.toString();
	}
	
	@POST
	@Path("/servicePaymentStatus")
	public String servicePaymentStatus(String pServicePaymentDetails) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in servicePaymentStatus :: pServicePaymenttDetails :: %s", pServicePaymentDetails);			
		JSONObject lResponse = new JSONObject();
		if (pServicePaymentDetails != null) {
			try {
				IOrderServiceHelper lOrderServiceHelper =  new OrderServiceHelperImpl();
				lResponse = lOrderServiceHelper.servicePaymentStatus(pServicePaymentDetails);
			} catch (SystemException syex) {
				LOGGER.fatal("SystemException in servicePaymentStatus :: ", syex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in servicePaymentStatus ",e);
				}
			} catch (Exception ex) {
				LOGGER.fatal("Exception in Invoice Payment :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in servicePaymentStatus ",e);
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving servicePaymentStatus :: lResponse :: %s", lResponse);
		return lResponse.toString();
	}

	@POST
	@Path("/transactionChargesPendingOrders")
	public String ordersPaymentPending(String pRequest) throws JSONException {
		LoggerUtility.printDebugLog(LOGGER, "Entering in transactionChargesPendingOrders :: transactionChargesPendingOrders :: %s", pRequest);			
		JSONObject lResponse = new JSONObject();
		if(pRequest != null) {
			try {
				IOrderServiceHelper lOrderServiceHelper =  new OrderServiceHelperImpl();
				lResponse = lOrderServiceHelper.transactionChargesPendingOrders(pRequest);
			} catch (Exception ex) {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving transactionChargesPendingOrders :: lResponse :: %s", lResponse);
		return lResponse.toString();
	}
@POST
@Path("/orderTransactionStatus")
public String orderTransactionStatus(String pContractNumber) {
	LoggerUtility.printDebugLog(LOGGER, "Entering in orderTransactionStatus :: pContractNumber :: %s", pContractNumber);			
	JSONObject lResponse = new JSONObject();
	if (pContractNumber != null) {
		try {
			IOrderServiceHelper lOrderServiceHelper =  new OrderServiceHelperImpl();
			lResponse = lOrderServiceHelper.orderTransactionStatus(pContractNumber);
		} catch (Exception ex) {
			LOGGER.fatal("Exception in orderTransactionStatus :: ", ex);
			try {
				lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
				lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
			} catch (JSONException e) {
				LOGGER.fatal("JSONException in orderTransactionStatus ",e);
			}
		}
	}
	LoggerUtility.printDebugLog(LOGGER, "leaving orderTransactionStatus :: lResponse :: %s", lResponse);
	return lResponse.toString();
}

@POST
@Path("/initiatedPartialCancellation")
	public String initiatedPartialCancellation(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in initiatedPartialCancellation :: pRequest :: %s", pRequest);
		JSONObject lResponse = new JSONObject();
		if (pRequest != null) {
			try {
				IOrderService lOrderService = new OrderServiceImpl();
				lResponse = lOrderService.initiatedPartialCancellation(pRequest);
			} catch (Exception ex) {
				LOGGER.fatal("Exception in initiatedPartialCancellation :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in initiatedPartialCancellation ", e);
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving orderTransactionStatus :: lResponse :: %s", lResponse);
		return lResponse.toString();
	}

@POST
@Path("/responseForPartialCancellation")
	public String responcePartialCancellationByBuyer(String pRequest) {
		LoggerUtility.printDebugLog(LOGGER, "Entering in responcePartialCancellationByBuyer :: pRequest :: %s", pRequest);
		JSONObject lResponse = new JSONObject();
		if (pRequest != null) {
			try {
				IOrderService lOrderService = new OrderServiceImpl();
				lResponse = lOrderService.responcePartialCancellationByBuyer(pRequest);
			} catch (Exception ex) {
				LOGGER.fatal("Exception in responcePartialCancellationByBuyer :: ", ex);
				try {
					lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
					lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
				} catch (JSONException e) {
					LOGGER.fatal("JSONException in responcePartialCancellationByBuyer ", e);
				}
			}
		}
		LoggerUtility.printDebugLog(LOGGER, "leaving orderTransactionStatus :: lResponse :: %s", lResponse);
		return lResponse.toString();
	}
	//GEMFMT-2746 starts
	@POST
	@Path("/generateEInvoice")
		public String generateEInvoice(String pRequest) {
			LoggerUtility.printDebugLog(LOGGER, "Entering in generateEInvoice :: pRequest :: %s", pRequest);
			JSONObject lResponse = new JSONObject();
			if (pRequest != null) {
				try {
					IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
					lResponse = lOrderServiceHelper.generateEInvoice(pRequest);
				} catch (Exception ex) {
					LOGGER.fatal("Exception in generateEInvoice :: ", ex);
					try {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ErrorMessageConstants.EINVOICE_ERROR);
					} catch (JSONException e) {
						LOGGER.fatal("JSONException in generateEInvoice ", e);
					}
				}
			}
			LoggerUtility.printDebugLog(LOGGER, "leaving generateEInvoice :: lResponse :: %s", lResponse);
			return lResponse.toString();
		}
	
		@GET
		@Produces("application/pdf")
		@Path("/eInvoice/{contract_number}")
		public Response einvoicePdfDwonload(@PathParam("contract_number") String contract_number) {
			LoggerUtility.printDebugLog(LOGGER, "Entering in einvoicePdfDwonload for %s", contract_number);
			IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
			return lOrderServiceHelper.einvoicePdfDwonload(contract_number);
		}
		
		@POST
		@Path("/getAddressAfterEinvoice")
		public String getAddressAfterEinvoice(String pRequest) {
			LoggerUtility.printDebugLog(LOGGER, "Entering in getAddressAfterEinvoice :: pRequest :: %s", pRequest);
			JSONObject lResponse = new JSONObject();
			if (pRequest != null) {
				try {
					IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
					lResponse = lOrderServiceHelper.getAddressAfterEinvoice(pRequest);
				} catch (Exception ex) {
					LOGGER.fatal("Exception in getAddressAfterEinvoice :: ", ex);
					try {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
					} catch (JSONException e) {
						LOGGER.fatal("JSONException in getAddressAfterEinvoice ", e);
					}
				}
			}
			LoggerUtility.printDebugLog(LOGGER, "leaving getAddressAfterEinvoice :: lResponse :: %s", lResponse);
			return lResponse.toString();
		}
		
		@POST
		@Path("/getTransactionEinvoiceDetails")
		public String getTransactionEinvoiceDetails(String pOrderDetails) {
			LoggerUtility.printDebugLog(LOGGER, "Entering in getTransactionEinvoiceDetails with value %s", pOrderDetails); 
			
			JSONObject lResponse = new JSONObject();
			if (pOrderDetails != null) {
				try {
					IOrderServiceHelper lOrderServiceHelper = new OrderServiceHelperImpl();
					lResponse = lOrderServiceHelper.getTransactionEinvoiceDetails(pOrderDetails);
				} catch (Exception syex) {
					LOGGER.fatal("SystemException in getTransactionEinvoiceDetails :: ", syex);
					try {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
					} catch (JSONException e) {
						LOGGER.fatal("JSONException in OrderService getTransactionEinvoiceDetails " + e.getMessage());
					}
				}
			}
			LoggerUtility.printDebugLog(LOGGER, "leaving getTransactionEinvoiceDetails %s", lResponse);
			return lResponse.toString();
		}
	//GEMFMT-2746 ends
		
		//GEMPRODSUP-831 starts
		@POST
		@Path("/gstData")
		public String gstData(String pOrderDetails) throws JSONException {
			LoggerUtility.printDebugLog(LOGGER, "Entering in captureGST with value %s", pOrderDetails);
			
			JSONObject lJsonObject = new JSONObject(pOrderDetails);
			String pContractNumber = lJsonObject.getString("contractNumber");
			LoggerUtility.printDebugLog(LOGGER, "ContractNumber %s", pContractNumber);
			double gstAmount =  lJsonObject.getDouble("gstValue");
			LoggerUtility.printDebugLog(LOGGER, "gstAmount %s", gstAmount);
			JSONObject lResponse = new JSONObject();
			if (pContractNumber != null) {
				try {
					IOrderService lOrderService = new OrderServiceImpl();
					lResponse = lOrderService.gstData(pContractNumber, gstAmount);
					LoggerUtility.printDebugLog(LOGGER, "lResponse %s", lResponse);
				} catch (Exception syex) {
					LOGGER.fatal("SystemException in captureGST :: ", syex);
					try {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
					} catch (JSONException e) {
						LOGGER.fatal("JSONException in OrderService captureGST " + e.getMessage());
					}
				}
			}
			LoggerUtility.printDebugLog(LOGGER, "leaving captureGST %s", lResponse);
			return lResponse.toString();
		}
		//GEMPRODSUP-831 ends
		
		@POST
		@Path("/getGSTData")
		public String getGSTData(String pOrderDetails) {
			LoggerUtility.printDebugLog(LOGGER, "Entering in getGSTData :: pOrderDetails :: %s", pOrderDetails);
			JSONObject lResponse = new JSONObject();
			if (pOrderDetails != null) {
				try {
					IOrderService lOrderService = new OrderServiceImpl();
					JSONObject lJsonObject = new JSONObject(pOrderDetails);
					String pContractNumber = lJsonObject.getString("contractNumber");
					Order lOrder = null;
					if (pContractNumber != null)
						lResponse = lOrderService.getGSTData(pContractNumber);
					 else {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, "Order id not found");
					}

				} catch (SystemException syex) {
					try {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
					} catch (JSONException e) {
						LOGGER.fatal("JSONException in OrderService getGSTData " + e.getMessage());
					}

					LOGGER.fatal("SystemException in OrderService getOrder :: ", syex);
				} catch (Exception ex) {
					try {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
					} catch (JSONException e) {
						LOGGER.fatal("JSONException in OrderService getGSTData " + e.getMessage());
					}

					LOGGER.fatal("Exception in getGSTData :: ", ex);
				}
			}
			LoggerUtility.printDebugLog(LOGGER, "leaving getGSTData :: response :: ");
			return lResponse.toString();
		}
		
		//Nesl epbg
		
		@POST
		@Path("/verifyNeslEpbg")
		public String verifyNeslEpbg(String pOrderDetails) throws JSONException {
			LoggerUtility.printDebugLog(LOGGER, "Entering in verifyNeslEpbg with value %s", pOrderDetails);
			
			JSONObject lJsonObject = new JSONObject(pOrderDetails);
			String bgRefNo = lJsonObject.getString("bgRefNo");
			String pContractNumber = lJsonObject.getString("contractNumber");
			JSONObject lResponse = new JSONObject();
			if (bgRefNo != null) {
				try {
					EpbgServiceImpl epbgServiceImpl = new EpbgServiceImpl();
					lResponse = epbgServiceImpl.verifyNeslEpbg(pContractNumber, bgRefNo);
					LoggerUtility.printDebugLog(LOGGER, "lResponse %s", lResponse);
				} catch (Exception syex) {
					LOGGER.fatal("SystemException in verifyNeslEpbg :: ", syex);
					try {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, syex.getMessage());
					} catch (JSONException e) {
						LOGGER.fatal("JSONException in OrderService verifyNeslEpbg " + e.getMessage());
					}
				}
			}
			LoggerUtility.printDebugLog(LOGGER, "leaving verifyNeslEpbg %s", lResponse);
			return lResponse.toString();
		}
		
		@GET
		@Produces("application/pdf")
		@Path("/neslepbgpdf/{contractNumber}")
		public Response getNeslVerifiedEpbgPdf(@PathParam(WorkflowConstants.CONTRACT_NUMBER) String pContractNumber) {
			LoggerUtility.printDebugLog(LOGGER, "Entering in neslepbgpdf : contractNumber : %s", pContractNumber);
			try {
				EpbgServiceImpl epbgServiceImpl = new EpbgServiceImpl();
				return epbgServiceImpl.getNeslVerifiedEpbgPdf(pContractNumber);
			} catch (Exception e) {
				LOGGER.fatal("Exception in neslepbgpdf : ", e);
				ResponseBuilder lResponse = Response.serverError();
				return lResponse.build();
			}
		}
		
		@POST
		@Path("/getNeslEpbgIssuingBankDetails")
		public String getNeslEpbgIssuingBankDetails(String pOrderDetails) throws JSONException {
			LoggerUtility.printDebugLog(LOGGER, "Entering in getNeslEpbgIssuingBankDetails with value %s", pOrderDetails);
			JSONObject lResponse = new JSONObject();
			JSONObject lJsonObject = new JSONObject(pOrderDetails);
			String pContractNumber = lJsonObject.getString("contractNumber");
			if (pContractNumber != null) {
				try {
					EpbgServiceImpl epbgServiceImpl = new EpbgServiceImpl();
					lResponse = epbgServiceImpl.getNeslEpbgIssuingBankDetails(pContractNumber);
				} catch (Exception ex) {
					LOGGER.fatal("SystemException in getNeslEpbgIssuingBankDetails :: ", ex);
					try {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, "FAIL");
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, ex.getMessage());
					} catch (JSONException e) {
						LOGGER.fatal("JSONException in OrderService getNeslEpbgIssuingBankDetails " + e.getMessage());
					}
				}
			}
			LoggerUtility.printDebugLog(LOGGER, "leaving getNeslEpbgIssuingBankDetails %s", lResponse);
			return lResponse.toString();
		}
		
		@POST
		@Path("/cancelOrderPaymentByUser")
		public String cancelOrderPaymentByUser(String pOrderDetails) {
			LoggerUtility.printDebugLog(LOGGER, "Entering in cancelOrderPaymentByUser : cancelOrderPaymentByUser : %s", pOrderDetails);

			JSONObject lResponse = new JSONObject();
			if (StringUtils.isNotBlank(pOrderDetails)) {
				try {
					JSONObject lJsonObject = new JSONObject(pOrderDetails);
					String lContractNumber = lJsonObject.getString("contract_number");
					IOrderService lOrderService = new OrderServiceImpl();
					lResponse = lOrderService.cancelOrderPaymentByUser(lContractNumber);
				} catch (Exception e1) {
					LOGGER.fatal("Exception in cancelOrderPaymentByUser : ", e1);
					try {
						lResponse.put(WorkflowConstants.RESPONSE_CODE, WorkflowConstants.FAILURE);
						lResponse.put(WorkflowConstants.RESPONSE_MESSAGE, e1.getMessage());
					} catch (JSONException e2) {
						LOGGER.fatal("JSONException in cancelOrderPaymentByUser : ", e2);
					}
				}
			}

			LoggerUtility.printDebugLog(LOGGER, "Leaving cancelOrderPaymentByUser : lResponse : %s", lResponse);
			return lResponse.toString();
		}

	}
