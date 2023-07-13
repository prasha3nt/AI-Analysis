<%@ page language="java" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="ISO-8859-1"%>
<%@ page import = "java.io.*,java.util.*,org.json.*" %>
<%@ page import="java.util.Date,org.json.*,com.idal.gem.service.*,com.idal.gem.entities.*,com.idal.gem.interfaces.*,java.math.BigDecimal"%>
<% 
String lResponseData = request.getParameter("response_data");
JSONObject lJsonResponseData = new JSONObject(lResponseData);
String lResponseCode = "";
String lResponseStatus = "";
String lResponseMessage = "";
String lClientToken = "asjdhjefefev12vr3213sd";
boolean lTransactionFailed = false;
IOrderService lOrderService = new OrderServiceImpl();
JSONObject lOutputData = lOrderService.updateOrderPaymentStatus(lJsonResponseData.toString());
JSONObject lJsonPaymentData = new JSONObject();
String lBankReferenceId = "";
String lAmountPaid = "";
String lBillNumber = "";
if(lOutputData.has("responseCode") && lOutputData.getString("responseCode").equalsIgnoreCase("SUCCESS")){
	lJsonPaymentData = lOutputData.getJSONObject("data");
}else{
	lTransactionFailed = true;
}



%>   
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=ISO-8859-1">
<title>Insert title here</title>
</head>
<body>
<table width = "100%" border = "1" align = "center">
            <tr>
            <td>
           <%=lResponseData %> 
            </td>
            </tr>
            <tr>
            <td>
           <%=lOutputData %> 
            </td>
            </tr>
            
         </table>
</body>
</html>