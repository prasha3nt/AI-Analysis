<%@ page language="java" contentType="text/html;charset=UTF-8" %>
<%@ page import="org.apache.logging.log4j.LogManager"%>
<%@ page import="org.apache.logging.log4j.Logger,org.apache.logging.log4j.core.config.*" %>
<%@ page import="org.apache.logging.log4j.core.LoggerContext" %>
<%@ page import="org.apache.logging.log4j.Level" %>
<%@ page import="java.util.ArrayList" %>
<%@ page import="java.util.Iterator" %>
<%@ page import="java.util.Enumeration" %>
<%@ page import="java.util.TreeMap" %>
<%@ page import="java.util.Map" %>
<%@ page import="java.util.Set" %>
<%@ page import="java.util.Collection" %>
<%@ page import="com.idal.gem.tools.StringUtils"%>

<%

String[] loglevels = {"-Select-","TRACE","DEBUG", "INFO", "WARN", "ERROR", "FATAL","OFF"};
String targetClass="";
String newLevl="";
String resetAll="";

if(request.getParameter("resetAll")!=null){
	resetAll=request.getParameter("resetAll");
}

if(request.getParameter("clsname")!=null){
	targetClass=request.getParameter("clsname");
}

if(request.getParameter("newLvl")!=null){
	newLevl=request.getParameter("newLvl");
}


if(!targetClass.equals("")){
	
	 
	 //targetlogger.setLevel(Level.toLevel(newLevl));
	 LoggerContext logContext = (LoggerContext) LogManager.getContext(false);
	
	 Configuration logConfig = logContext.getConfiguration();
	
	 LoggerConfig loggerConfig = logConfig.getLoggerConfig(targetClass); 
	
	 Level newLvl = Level.getLevel(newLevl);
	 loggerConfig.setLevel(newLvl);
	 logContext.updateLoggers();
}

if(!resetAll.equals("")){
	//LogManager.resetConfiguration();
	 
	 
}

System.out.println("TargetClass :---> "+targetClass);
System.out.println("NewLevel :---> "+newLevl);
%>


<html>
<head>
    <title></title>
   <script type="text/javascript">
   function setNewLogLevel(x){
	 if(x.value != "-Select-")
	   document.loggermanagerfrm.action="logmanager.jsp";	 
	   document.loggermanagerfrm.method="POST"; 
	   x.form.clsname.value=x.id;
	   x.form.newLvl.value=x.value;	  
	   x.form.submit();
	  }
   
   function resetAllLoggers(y){
	   document.loggermanagerfrm.action="logmanager.jsp";	 
	   document.loggermanagerfrm.method="POST"; 
	   y.form.resetAll.value=y.name;
	   y.form.submit();
   }
   </script>
</head>
<body >
<form name="loggermanagerfrm" id="loggermanagerfrm" action="" method="POST" >
<table border="1">

<tr>
<th>Class Name</th>
<th>Parent Logger</th>
<th>Current Log Level</th>
<th>Set Log Level to</th>
</tr>

<%
/* Enumeration loggers = LogManager.getCurrentLoggers();
TreeMap loggermap=new TreeMap();
while (loggers.hasMoreElements()) {
    Logger logger = (Logger) loggers.nextElement();  
    loggermap.put(logger.getName(),logger);
} */


LoggerContext logContext = (LoggerContext) LogManager.getContext(false);
Configuration logConfig = logContext.getConfiguration();
//Collection<org.apache.logging.log4j.core.Logger> allLoggers  = logConfig.getLoggers();
Collection<org.apache.logging.log4j.core.Logger> allLoggers = logContext.getLoggers();

Map<String, LoggerConfig> map = logContext.getConfiguration().getLoggers();



Iterator itr = allLoggers.iterator();

while (itr.hasNext()){
	// for (Map.Entry<String,LoggerConfig> entry : map.entrySet()) {
    Logger lLoggerConfig = (Logger)itr.next();
    //LoggerConfig lLoggerConfig  = entry.getValue();
    //Logger logger = (Logger)itr.next();
%>


<tr>
<%--1.1 Start--%>
<td><%=StringUtils.escapeHTML(lLoggerConfig.getName()) %></td>
<td></td>
<td><%=StringUtils.escapeHTML(String.valueOf(lLoggerConfig.getLevel())) %></td>
<%--1.1 End--%>
<td>
<select name="newloglevel" id="<%=lLoggerConfig.getName() %>" onchange="setNewLogLevel(this);"  >
<% for(int i=0;i<loglevels.length;i++){ %>
<option value="<%=loglevels[i]%>"><%=loglevels[i]%></option>
<%} %>
</select>
</td>
<tr>
<% }%>
</table>
<!-- <input type="button" value="Reset All loggers" name="bttn" onclick="resetAllLoggers(this);"/>-->
<input type="hidden" name="clsname"/>
<input type="hidden" name="newLvl"/>
<!-- <input type="hidden" name="resetAll"/>-->
</form>
</body>
</html> 
 