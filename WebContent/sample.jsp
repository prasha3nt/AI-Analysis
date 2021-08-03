<%@ page language="java" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="ISO-8859-1"%>
<%@ page import="java.util.Date,org.json.*,com.idal.gem.service.*,com.idal.gem.entities.*,com.idal.gem.interfaces.*,java.math.BigDecimal"%>
<%
JSONObject lRequestData = new JSONObject();
String lPaymentGateWayURL = "";
boolean errorOccurred = false;
try{
String lContractNumber = request.getParameter("contract_number");
IOrderService lOrderService = new OrderServiceImpl();
JSONObject lOutputData = null;//lOrderService.initiateOrderPayment(lContractNumber);
if(lOutputData.has("responseCode") && lOutputData.getString("responseCode").equalsIgnoreCase("SUCCESS")){
	lRequestData = lOutputData.getJSONObject("data");
	lPaymentGateWayURL = lOutputData.getString("payment_gateway_url");
	
}else{
	errorOccurred = true;
}


}catch(Exception e){
	errorOccurred = true;
}
%>

<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=ISO-8859-1">
<title>Insert title here</title>
</head>
<body>
<form method="POST" action="<%= lPaymentGateWayURL %>">
<input type ="text" id="json_data" name="json_data" value='<%=lRequestData.toString() %>' />    
<input type="submit" value="Submit"/>
</form>
</body>
</html>