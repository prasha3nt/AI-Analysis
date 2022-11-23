package com.polaris.tools;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.idal.gem.entities.Order;
import com.idal.gem.entities.Shipment;
import com.idal.gem.entities.WorkflowConfig;
import com.idal.gem.events.GeneratePaymentReceipt;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.mq.MessageProducerUtility;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.service.ShipmentServiceImpl;
import com.idal.gem.ws.OrderService;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
/*import org.apache.commons.io.IOUtils;
import org.apache.http.HttpEntity;
import org.apache.http.HttpResponse;
import org.apache.http.client.HttpClient;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.HttpClientBuilder;*/

class MyThread extends Thread{
	MyThread(){
		System.out.println("MyThread  ");
	}
	public void run(){
		System.out.println(" bar");
	}
	public void run(String s){
		System.out.println(" baz");		
	}
	
}
public class TestJava<R> {
	// Comment by aman for PR requests - Series 2/3
	public static Integer i1;
	//comment by rishabhG
	public static void main(String args[]) throws SystemException, JSONException {
		IOrderService impl = new OrderServiceImpl();
		Order lOrder = impl.getOrderOrNull("GEMC-511687763875035");
		IWorkflowEvent lEvent = new GeneratePaymentReceipt();
		lEvent.execute(lOrder);
		//		String lWorkflowConfig = "{\"StageCaption\": \"Order Placed\",\"StatusCaption\": \"Order Placed\",\"WFStage\": \"OrderPlaced\",\"WFStatus\": \"OrderPlaced\",\"Project\": \"GEMOrder\",\"lEntryEvents\": [{\"Name\":\"GenerateInvoice\",\"Sync\":\"Y\"},{\"Name\":\"ShipmentDispatched\",\"Sync\":\"N\"}],\"ruleType\" : \"script\",\"exitBean\": \"\",\"Expression\" : \"if(entity.buying_mode == 'DA' || entity.buying_mode == 'RA' || entity.buying_mode == 'Tender'){return ['OrderAccepted','OrderAccepted'];}else {return ['OrderPlaced','WaitingForSellerConfirmation']; }\"}";
//		
//		try 
//		{
//			
//			
//			JSONObject objInRecipients = new JSONObject();
//			objInRecipients.put("firstName", "");
//			objInRecipients.put("lastName", "");
//			objInRecipients.put("mobileNumber", "");
//			objInRecipients.put("userNo", "");
//			objInRecipients.put("emailId", "");
//			
//			JSONArray recipients = new JSONArray();
//			recipients.put(objInRecipients);
//			
//			JSONObject objInMainArray = new JSONObject();
//			objInMainArray.put("recipients", recipients);
//			objInMainArray.put("recipientCategory", "GEM");
//			
//			JSONArray recepientArray = new JSONArray();
//			recepientArray.put(objInMainArray);
//			
//			
//			JSONObject payLoadData = new JSONObject();
//			
//			payLoadData.put("product_title", "");
//			payLoadData.put("product_title", "");
//			payLoadData.put("buyer_name", "");
//			payLoadData.put("order_create_date", "");
//			
//			
//			JSONObject dataToSend = new JSONObject();
//			
//			dataToSend.put("correlationId", "123124");
//			dataToSend.put("eventId", "1002");
//			dataToSend.put("notificationData", payLoadData);
//			dataToSend.put("recipientDetails", recepientArray);
//			dataToSend.put("referenceNumber", "");
//			dataToSend.put("initiatingAppId", "");
//			dataToSend.put("initiatingUser", "");
//			
//			System.out.println(dataToSend);
//		} 
//		catch (Exception e) 
//		{
//			// TODO Auto-generated catch block
//			e.printStackTrace();
//		}
//		
//		
//
//		Gson lgson = new Gson();
//		WorkflowConfig lWrkflowConfig = lgson.fromJson(lWorkflowConfig,WorkflowConfig.class);
//		System.out.println("1235");
//		/*
//		List<String> lList = new ArrayList<String>(Arrays.asList(new String[]{"A","B","C","D"}));
//		for(String item :lList){
//			if("D".equals(item))
//				lList.add("E");
//		}
//		System.out.println(lList);
//			int i2;
//			i2=i1;
//			System.out.println(i1 + "-" + i2);
//*/		/*
//		Thread t = new MyThread(){
//			public void run(){
//				System.out.println("test");
//			}
//		};
//		t.start();
//*/		/*try{
//			throw new RuntimeException();
//		}catch(Throwable e){
//			System.out.println("A");
//		}finally{
//			System.out.println("B");
//		}*/
//		/*
//		 * String lOrder = TestJava.fetchOrderfromDB("1010");
//		 * System.out.println("-----"); System.out.println(lOrder);
//		 * System.out.println("-----");
//		 */
//		/*
//		 * List<Order> lOrderList = TestJava.fetchOrdersfromDB();
//		 * System.out.println("-----"); JSONObject response = new JSONObject();
//		 * JSONArray returnArrayObj = new JSONArray(); Type listType = new
//		 * TypeToken<List<Order>>() {}.getType(); Gson lgson = new
//		 * GsonBuilder().setDateFormat(WorkflowConstants.DATE_FORMAT).create();
//		 * String orderStr = lgson.toJson(lOrderList, listType); JSONArray
//		 * lJsonArray = new JSONArray(orderStr); response.put("responseCode",
//		 * "SUCCESS"); response.put("totalNoOfRecords","2");
//		 * response.put("data", lJsonArray); response.put("NoOfRecords",
//		 * returnArrayObj.length()); System.out.println(response);
//		 */
//		// System.out.println(StringUtils.convertEntityToJson(lOrderList,
//		// lOrderList.getClass()));
//
//		// TestJava.generateInvoicePDF("248100-5");
//		// System.out.psrintln("-----");
//		// TestJava.selectQueryExample();
//		// TestJava.insertQueryExample();
//		// System.out.println(TestJava.generateInvoiceHtmlText());
//		//TestJava.addOrderToSolr();
//
//	}
//public static void runMQExample(){
//	try {
//		ArrayList<Object> message=new ArrayList<>();
//		message.add("sendEmail");
//		Shipment lShipment = new Shipment();
//		lShipment.setNumber("123");
//		message.add(lShipment);
//		MessageProducerUtility.sendMessage(message);
//
//	} catch (Exception e) {
//		// TODO Auto-generated catch block
//		e.printStackTrace();
//	}

}
	public static void generateInvoice(){
		IOrderService impl = new OrderServiceImpl();
		Order lOrder = impl.getOrderOrNull("GEMC-511687763875035");
		lOrder.setWfAction("paymentSuccessful");
		
	
		IWorkflowEvent lEvent = new GeneratePaymentReceipt();
		try {
			lEvent.execute(lOrder);
		} catch (SystemException e) {
			e.printStackTrace();
		}

		
		/*
		IOrderService impl = new OrderServiceImpl();
		File lFile = new File("123");
		try {
			FileOutputStream lFOP = new FileOutputStream(lFile);
			impl.getOrderPaymentPdf("GEMC-511687763875035", lFOP);
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		*/
	}
	
	/*
	public static void addOrderToSolr() {
		try {

			// HttpSolrClient lHttpSolrClient = new HttpSolrClient();
			// HttpSolrClient lHttpSolrClient =
			// HttpSolrClient.Builder("http://localhost:8983/solr/collection1").build();

			SolrClient sclient = new HttpSolrClient.Builder("http://localhost:8983/solr/jcg").build();
			HttpSolrClient solr = new HttpSolrClient.Builder("http://localhost:8983/solr/jcg").build();
			SolrInputDocument doc = new SolrInputDocument();
			doc.addField("contract_number", "1");
			doc.addField("demandNo", "2");
			UpdateResponse lResponse = sclient.add(doc);

			System.out.println(lResponse.toString());
			HttpClient client = HttpClientBuilder.create().build();
			//HttpGet request = new HttpGet("http://localhost:8983/solr/jcg/update/json?wt=json&commit=true");
			HttpPost post = new HttpPost("http://localhost:8983/solr/jcg/update/json?wt=json&commit=true&split=/order_items&echo=true");
			StringEntity entity  = new StringEntity("{\"add\": { \"doc\": {\"number\":\"14421143\",\"confirmed_at\":\"2017-12-22T00:00:00\",\"status\":\"fulfillment_in_progress\",\"purchaseMessages\":[\"Y\"],\"phoneNumber\":0,\"demand\":{\"number\":\"14456232\",\"created_at\":\"2017-08-17T00:00:00\"},\"contract\":{\"number\":\"14421143\"},\"promotionAmount\":{\"value\":0.00,\"currency\":\"INR\"},\"isSubscriptionPaymentPurchase\":false,\"instructions\":\"\",\"total\":{\"value\":100000.00,\"currency\":\"INR\"},\"paymentMethodsUsed\":[\"Y\"],\"shippingCharge\":{\"value\":0.00,\"currency\":\"INR\"},\"totalQuantity\":10,\"buying_mode\":\"Direct\",\"order_items\":[{\"id\":\"1234\",\"giftWrap\":false,\"giftWrapCharge\":{\"value\":0.00,\"currency\":\"INR\"},\"max_delivery_date\":\"2017-08-17T00:00:00\",\"webSellingPrice\":{\"value\":0.00,\"currency\":\"INR\"},\"quantity\":10,\"dispatchedQty\":0,\"acceptedQty\":0,\"rejectedQty\":0,\"receivedQty\":0,\"promotions\":[\"[]\"],\"unit_price\":{\"value\":10000.00,\"currency\":\"INR\"},\"promotionAmount\":{\"value\":0.00,\"currency\":\"INR\"},\"taxCharge\":{\"value\":0.00,\"currency\":\"INR\"},\"subscribable\":false,\"base_price\":{\"value\":10000.00,\"currency\":\"INR\"},\"total\":{\"value\":100000.00,\"currency\":\"INR\"},\"title\":\"Nokia N8\",\"variant_id\":\"1577275-34508087916\",\"min_delivery_date\":\"2017-08-17T00:00:00\",\"image_url\":\"https://bab-assets2.babapi.ooo/img/appa/1577275/a1/20/royalenfieldbullet500v.jpg.7be0a0a120.999x200x200.jpg\",\"maxAllowedQuantity\":0,\"shippingCharge\":{\"value\":0.00,\"currency\":\"INR\"},\"minAllowedQuantity\":0,\"hsn_code\":\"H45454\",\"pdp_url\":\"http://www.gem.ooo/pugree-cloth-cotton-khadi-black/p-5116877-42214763296-cat.html\"}],\"ddoId\":0,\"purchaserId\":0,\"payAuthorityId\":0,\"paymentFlag\":0,\"seller\":{\"arx_seller_id\":\"vinay\",\"name\":\"vinay null\",\"nickName\":\"vinay\",\"country\":\"IND\",\"gstin\":\"2344345\"},\"buyer\":{\"arx_user_id\":\"democoal_b\",\"post_id\":\"CIVILNORTH-ZONE_CIVIL-NORTH-ZONE_PURCHASE-MANAGER-DELHI\",\"name\":\"Naina Arjun\",\"nickName\":\"democoal_b\",\"mobile\":\"9698602939\",\"email\":\"buyer23@infibeam.net\",\"country\":\"IND\",\"gstin\":\"23423523345\"},\"consignees\":[{\"arx_user_id\":\"2564\",\"post_id\":\"254\",\"shipping_address\":{\"id\":0,\"name\":\"Ram\",\"email\":\"consignee26@infibeam.net\",\"address\":\"Bangalore\",\"city\":\"Bangalore\",\"state\":\"Karnataka\",\"zip\":\"560094\",\"country\":\"India\",\"landline\":\"\",\"mobile\":\"9698602939\"},\"orderNumber\":\"14421143\",\"order_items\":[],\"shipments\":[{\"number\":\"34\",\"post_id\":\"254\",\"order_number\":\"14421143\",\"parentShipmentNumber\":\"33\",\"gemInvoiceNo\":\"GEM-1515035037965\",\"sellerInvoiceNo\":\"SEL2017-12-12-12\",\"invoiceDate\":\"2017-12-12T00:00:00\",\"shipment_items\":[{\"number\":\"34\",\"id\":\"34\",\"order_item_id\":\"1234\",\"HSNCode\":\"H45454\",\"CGST\":0.00,\"SGST\":0.00,\"totalGST\":0.00,\"CESS\":0.00,\"frieght\":{\"value\":0.00,\"currency\":\"INR\"},\"quantity\":2,\"unitPrice\":{\"value\":10000.00,\"currency\":\"INR\"},\"totalPrice\":{\"value\":20000.00,\"currency\":\"INR\"},\"dispatchedQty\":2,\"receivedQty\":0,\"acceptedQty\":0,\"rejectedQty\":0}],\"total\":{\"value\":100000.00,\"currency\":\"INR\"},\"invoiceFileName\":\"http://fulfilmentapi.ida.uat.gemorion.org/GEMWS/rest/shipmentws/34\",\"wfStage\":\"ShipmentDispatched\",\"wfStatus\":\"ShipmentDispatched\",\"wfAction\":\"acceptOrder\",\"project\":\"GEMShipment\",\"stageCaption\":\"ShipmentDispatched\",\"statusCaption\":\"ShipmentDispatched\"},{\"number\":\"35\",\"post_id\":\"254\",\"order_number\":\"14421143\",\"parentShipmentNumber\":\"33\",\"gemInvoiceNo\":\"GEM-1515036163925\",\"sellerInvoiceNo\":\"SEL2017-12-12-12\",\"invoiceDate\":\"2017-12-12T00:00:00\",\"shipment_items\":[{\"number\":\"35\",\"id\":\"35\",\"order_item_id\":\"1234\",\"HSNCode\":\"H45454\",\"CGST\":0.00,\"SGST\":0.00,\"totalGST\":0.00,\"CESS\":0.00,\"frieght\":{\"value\":0.00,\"currency\":\"INR\"},\"quantity\":2,\"unitPrice\":{\"value\":10000.00,\"currency\":\"INR\"},\"totalPrice\":{\"value\":20000.00,\"currency\":\"INR\"},\"dispatchedQty\":2,\"receivedQty\":0,\"acceptedQty\":0,\"rejectedQty\":0}],\"total\":{\"value\":100000.00,\"currency\":\"INR\"},\"invoiceFileName\":\"http://fulfilmentapi.ida.uat.gemorion.org/GEMWS/rest/shipmentws/35\",\"wfStage\":\"ShipmentDispatched\",\"wfStatus\":\"ShipmentDispatched\",\"wfAction\":\"acceptOrder\",\"project\":\"GEMShipment\",\"stageCaption\":\"ShipmentDispatched\",\"statusCaption\":\"ShipmentDispatched\"},{\"number\":\"36\",\"post_id\":\"254\",\"order_number\":\"14421143\",\"parentShipmentNumber\":\"33\",\"gemInvoiceNo\":\"GEM-1515036283710\",\"sellerInvoiceNo\":\"SEL2017-12-12-12\",\"invoiceDate\":\"2017-12-12T00:00:00\",\"shipment_items\":[{\"number\":\"36\",\"id\":\"36\",\"order_item_id\":\"1234\",\"HSNCode\":\"H45454\",\"CGST\":0.00,\"SGST\":0.00,\"totalGST\":0.00,\"CESS\":0.00,\"frieght\":{\"value\":0.00,\"currency\":\"INR\"},\"quantity\":2,\"unitPrice\":{\"value\":10000.00,\"currency\":\"INR\"},\"totalPrice\":{\"value\":20000.00,\"currency\":\"INR\"},\"dispatchedQty\":2,\"receivedQty\":0,\"acceptedQty\":0,\"rejectedQty\":0}],\"total\":{\"value\":100000.00,\"currency\":\"INR\"},\"invoiceFileName\":\"http://fulfilmentapi.ida.uat.gemorion.org/GEMWS/rest/shipmentws/36\",\"wfStage\":\"ShipmentDispatched\",\"wfStatus\":\"ShipmentDispatched\",\"wfAction\":\"acceptOrder\",\"project\":\"GEMShipment\",\"stageCaption\":\"ShipmentDispatched\",\"statusCaption\":\"ShipmentDispatched\"},{\"number\":\"37\",\"post_id\":\"254\",\"order_number\":\"14421143\",\"parentShipmentNumber\":\"33\",\"gemInvoiceNo\":\"GEM-1515036308059\",\"sellerInvoiceNo\":\"SEL2017-12-12-12\",\"invoiceDate\":\"2017-12-12T00:00:00\",\"shipment_items\":[{\"number\":\"37\",\"id\":\"37\",\"order_item_id\":\"1234\",\"HSNCode\":\"H45454\",\"CGST\":0.00,\"SGST\":0.00,\"totalGST\":0.00,\"CESS\":0.00,\"frieght\":{\"value\":0.00,\"currency\":\"INR\"},\"quantity\":2,\"unitPrice\":{\"value\":10000.00,\"currency\":\"INR\"},\"totalPrice\":{\"value\":20000.00,\"currency\":\"INR\"},\"dispatchedQty\":2,\"receivedQty\":0,\"acceptedQty\":0,\"rejectedQty\":0}],\"total\":{\"value\":100000.00,\"currency\":\"INR\"},\"invoiceFileName\":\"http://fulfilmentapi.ida.uat.gemorion.org/GEMWS/rest/shipmentws/37\",\"wfStage\":\"ShipmentDispatched\",\"wfStatus\":\"ShipmentDispatched\",\"wfAction\":\"acceptOrder\",\"project\":\"GEMShipment\",\"stageCaption\":\"ShipmentDispatched\",\"statusCaption\":\"ShipmentDispatched\"},{\"number\":\"38\",\"post_id\":\"254\",\"order_number\":\"14421143\",\"parentShipmentNumber\":\"33\",\"gemInvoiceNo\":\"GEM-1515036393951\",\"sellerInvoiceNo\":\"SEL2017-12-12-12\",\"invoiceDate\":\"2017-12-12T00:00:00\",\"shipment_items\":[{\"number\":\"38\",\"id\":\"38\",\"order_item_id\":\"1234\",\"HSNCode\":\"H45454\",\"CGST\":0.00,\"SGST\":0.00,\"totalGST\":0.00,\"CESS\":0.00,\"frieght\":{\"value\":0.00,\"currency\":\"INR\"},\"quantity\":2,\"unitPrice\":{\"value\":10000.00,\"currency\":\"INR\"},\"totalPrice\":{\"value\":20000.00,\"currency\":\"INR\"},\"dispatchedQty\":2,\"receivedQty\":0,\"acceptedQty\":0,\"rejectedQty\":0}],\"total\":{\"value\":100000.00,\"currency\":\"INR\"},\"invoiceFileName\":\"http://fulfilmentapi.ida.uat.gemorion.org/GEMWS/rest/shipmentws/38\",\"wfStage\":\"ShipmentDispatched\",\"wfStatus\":\"ShipmentDispatched\",\"wfAction\":\"acceptOrder\",\"project\":\"GEMShipment\",\"stageCaption\":\"ShipmentDispatched\",\"statusCaption\":\"ShipmentDispatched\"}],\"parentShipment\":{\"number\":\"33\",\"post_id\":\"254\",\"order_number\":\"14421143\",\"parentShipmentNumber\":\"-1\",\"gemInvoiceNo\":\"\",\"sellerInvoiceNo\":\"\",\"invoiceDate\":\"2018-01-04T00:00:00\",\"receivedDateTime\":\"2018-01-04T00:00:00\",\"shipment_items\":[{\"number\":\"33\",\"id\":\"33\",\"order_item_id\":\"1234\",\"HSNCode\":\"H45454\",\"frieght\":{},\"quantity\":5,\"unitPrice\":{\"value\":10000.00,\"currency\":\"INR\"},\"totalPrice\":{\"value\":50000.00,\"currency\":\"INR\"},\"dispatchedQty\":0,\"receivedQty\":0,\"acceptedQty\":0,\"rejectedQty\":0}],\"total\":{\"value\":100000.00,\"currency\":\"INR\"},\"invoiceFileName\":\"\",\"wfStage\":\"ShipmentCreated\",\"wfStatus\":\"ShipmentCreated\",\"wfAction\":\"acceptOrder\",\"project\":\"GEMShipment\",\"stageCaption\":\"Shipment Created\",\"statusCaption\":\"Shipment Created\"}},{\"arx_user_id\":\"256\",\"post_id\":\"25\",\"shipping_address\":{\"id\":0,\"name\":\"Kumar\",\"email\":\"consignee25@infibeam.net\",\"address\":\"Bangalore\",\"city\":\"Bangalore\",\"state\":\"Karnataka\",\"zip\":\"560094\",\"country\":\"India\",\"landline\":\"\",\"mobile\":\"9698602939\"},\"orderNumber\":\"14421143\",\"order_items\":[],\"shipments\":[],\"parentShipment\":{\"number\":\"32\",\"post_id\":\"25\",\"order_number\":\"14421143\",\"parentShipmentNumber\":\"-1\",\"gemInvoiceNo\":\"\",\"sellerInvoiceNo\":\"\",\"invoiceDate\":\"2018-01-04T00:00:00\",\"receivedDateTime\":\"2018-01-04T00:00:00\",\"shipment_items\":[{\"number\":\"32\",\"id\":\"32\",\"order_item_id\":\"1234\",\"HSNCode\":\"H45454\",\"frieght\":{},\"quantity\":5,\"unitPrice\":{\"value\":10000.00,\"currency\":\"INR\"},\"totalPrice\":{\"value\":50000.00,\"currency\":\"INR\"},\"dispatchedQty\":0,\"receivedQty\":0,\"acceptedQty\":0,\"rejectedQty\":0}],\"total\":{\"value\":100000.00,\"currency\":\"INR\"},\"invoiceFileName\":\"\",\"wfStage\":\"ShipmentCreated\",\"wfStatus\":\"ShipmentCreated\",\"wfAction\":\"acceptOrder\",\"project\":\"GEMShipment\",\"stageCaption\":\"Shipment Created\",\"statusCaption\":\"Shipment Created\"}}],\"wfStage\":\"OrderAccepted\",\"wfStatus\":\"OrderAccepted\",\"wfAction\":\"acceptOrder\",\"project\":\"GEMOrder\",\"stageCaption\":\"OrderAccepted\",\"statusCaption\":\"OrderAccepted\"}}}", "UTF-8");
			    
			entity.setContentType("application/json");
			post.setEntity(entity);
			HttpResponse response = client.execute(post);
			HttpEntity httpEntity = response.getEntity();

			InputStream in = httpEntity.getContent();

			String encoding = httpEntity.getContentEncoding() == null ? "UTF-8"
					: httpEntity.getContentEncoding().getName();
			encoding = encoding == null ? "UTF-8" : encoding;
			String responseText = IOUtils.toString(in, encoding);
			System.out.println("response Text is " + responseText);
		} catch (UnsupportedEncodingException e) {
			e.printStackTrace();
		} catch (IOException e) {
			e.printStackTrace();
		} catch (Exception e) {
			e.printStackTrace();
		}

	}
*/
	
	
	public static void sendPost() throws Exception {

		String url = "http://gem-admin.inf.sit.gemorion.org/i/api/shipments/create_invoice.json";
		URL obj = new URL(url);
		HttpURLConnection con = (HttpURLConnection) obj.openConnection();

		//add reuqest header
		con.setRequestMethod("POST");
		con.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
		String urlParameters = "{'auth_token':'3f6f971f343d1956a857027c671cd443','payload':{'contract_number':'511687720440666','consignee_post_id':'13','shipment_id':'511687720440666-3','invoice':{'number':'GEM2017-12-12-12','seller_invoice_number':'SEL2017-12-12-12','invoiced_at':'2017-12-12T16:17:52+05:30','amount':{'value':250,'currency':'INR'},'url':'http://www.example.com/invoice.pdf'},'items':[{'order_item_id':940,'quantity':10}],'dispatch_details':{'shipping_agent_code':'Ajay','tracking_code':'10001','public_tracking_url':'http://www.exapmle.com/fghj','shipped_at':'2017-12-12T16:17:52+05:30'}}}";

		// Send post request
		con.setDoOutput(true);
		DataOutputStream wr = new DataOutputStream(con.getOutputStream());
		wr.writeBytes(urlParameters);
		wr.flush();
		wr.close();

		int responseCode = con.getResponseCode();
		System.out.println("\nSending 'POST' request to URL : " + url);
		System.out.println("Post parameters : " + urlParameters);
		System.out.println("Response Code : " + responseCode);

		BufferedReader in = new BufferedReader(
		        new InputStreamReader(con.getInputStream()));
		String inputLine;
		StringBuffer response = new StringBuffer();

		while ((inputLine = in.readLine()) != null) {
			response.append(inputLine);
		}
		in.close();

		//print result
		System.out.println(response.toString());
		
	}
}
