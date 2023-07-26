package com.polaris.tools;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;

import org.json.JSONException;
import org.json.JSONObject;

import com.idal.gem.entities.Order;
import com.idal.gem.events.GeneratePaymentReceipt;
import com.idal.gem.exception.SystemException;
import com.idal.gem.interfaces.IOrderService;
import com.idal.gem.interfaces.IWorkflowEvent;
import com.idal.gem.service.OrderServiceImpl;
import com.idal.gem.tools.ConfigReader;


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
	// Comment by aman for PR requests1
	public static Integer i1;
	//comment by risha
	public static void main(String args[]) throws SystemException, JSONException {
		String str = ConfigReader.getProperty("TDS_ALERT_CUTOFF");
		String basePath = ConfigReader.getProperty("NAS_FILE_STORE_BASE_PATH");
		System.out.println(str);
		System.out.println(basePath);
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

		
	}
	
	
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
