<%@ page language="java" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="ISO-8859-1"%>
    <%@ page import="org.apache.logging.log4j.LogManager"%>
<%@ page import="org.apache.logging.log4j.core.Logger,org.apache.logging.log4j.core.config.*" %>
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
    
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=ISO-8859-1">
<title>Insert title here</title>	
  <script type="text/javascript">
   function setNewLogLevel(x){
	 if(x.value != "-Select-")
	   document.loggermanagerfrm.action="LogConfiguration.jsp";	 
	   document.loggermanagerfrm.method="POST"; 
	   x.form.clsname.value=x.id;
	   x.form.newLvl.value=x.value;	  
	   x.form.submit();
	  }
   
   function resetAllLoggers(y){
	   document.loggermanagerfrm.action="LogConfiguration.jsp";	 
	   document.loggermanagerfrm.method="POST"; 
	   y.form.resetAll.value=y.name;
	   y.form.submit();
   }
   </script>

</head>
<body>
<form name="loggermanagerfrm" id="loggermanagerfrm" action="" method="POST" >
<table border="1">

<tr>
<th>Class Name</th>
<th>Parent Logger</th>
<th>Current Log Level</th>
<th>Set Log Level to</th>
</tr>
<%
	
	String[] loglevels = {"-Select-","TRACE","DEBUG", "INFO", "WARN", "ERROR", "FATAL","OFF"};
	String targetClass="";
	String newLevel ="";
	String resetAll="";

	if(request.getParameter("resetAll")!=null){
		resetAll=request.getParameter("resetAll");
	}

	if(request.getParameter("clsname")!=null){
		targetClass=request.getParameter("clsname");
	}

	if(request.getParameter("newLvl")!=null){
		newLevel=request.getParameter("newLvl");
	}
	
	if(!targetClass.equals("")){
		org.apache.logging.log4j.Logger logger = LogManager.getLogger(targetClass);
		final LoggerContext ctx = (LoggerContext) LogManager.getContext(false);
	    final Configuration lConfig = ctx.getConfiguration();

	    LoggerConfig loggerConfig = lConfig.getLoggerConfig(logger.getName());
	    LoggerConfig specificConfig = loggerConfig;
	   
	   Level lvlNewLevel =  Level.getLevel(newLevel);
	    
	    
	    if (!loggerConfig.getName().equals(logger.getName())) {
	        specificConfig = new LoggerConfig(logger.getName(), lvlNewLevel, true);
	        specificConfig.setParent(loggerConfig);
	        lConfig.addLogger(logger.getName(), specificConfig);
	    }
	    specificConfig.setLevel(lvlNewLevel);
	    ctx.updateLoggers();
	    
	}

	if(!resetAll.equals("")){
		//LogManager.resetConfiguration();
	}

	
	LoggerContext logContext = (LoggerContext) LogManager.getContext(false);
	Collection<Logger> allLoggers = logContext.getLoggers();
	Iterator itr = allLoggers.iterator();

	while (itr.hasNext()){
		 Logger lLoggerConfig = (Logger)itr.next();
%>

<tr>
<td>	<%=StringUtils.escapeHTML(lLoggerConfig.getName()) %>	</td>
<td></td>
<td>	<%=StringUtils.escapeHTML(String.valueOf(lLoggerConfig.getLevel())) %>	</td>
<td>
<select name="newloglevel" id="<%=lLoggerConfig.getName() %>" onchange="setNewLogLevel(this);"  >
<% for(int i=0;i<loglevels.length;i++){ %>
<option value="<%=loglevels[i]%>"><%=loglevels[i]%></option>
<%} %>
</select>
</td>
<tr>


<%} %>
</table>
<!-- <input type="button" value="Reset All loggers" name="bttn" onclick="resetAllLoggers(this);"/>-->
<input type="hidden" name="clsname"/>
<input type="hidden" name="newLvl"/>
<!-- <input type="hidden" name="resetAll"/>-->
</form>
</body>
</html>