<%@page import="com.idal.gem.tools.StringUtils"%>
<%@page import="com.idal.gem.entities.WorkflowConfig"%>
<%@page import="com.idal.gem.ws.WorkflowService"%>
<%@page import="com.idal.gem.tools.ServiceUtil"%>
<html>
	<head>
	<script type="text/javascript" src = "js/internal/UiUtils.js"></script>
	<script>
	
	</script>
	</head>
	
	<body>
			<form method = "POST" action = "WFCacheReset.jsp">
				<select class="form-control" name="chache_to_be_reset"id="select_Event" >
						
						<option value = "workflowEventCache">Workflow Event Cache</option>
						<option value = "workFlowCache">WorkFlow Cache</option>
				</select>
				<br>
				<br>
				<input class = "form-control" type = "password" name = "userPassword" id = "userPassword"placeholder = "password">
				<br>
				<Button>Reset</Button>
			</form>
			
			<%
				
				if(request.getMethod().equalsIgnoreCase("POST"))
				{
					String userpassword = request.getParameter("userPassword");	
					if(StringUtils.checkPasswordForConfigJsps(userpassword) == true)
					{
						String selectedOption = request.getParameter("chache_to_be_reset");
						if(selectedOption.equals("workflowEventCache"))
						{
							ServiceUtil serviceUtil = ServiceUtil.getInstance();
							serviceUtil.clearCache();
						}
						
						if(selectedOption.equals("workFlowCache"))
						{
							try
							{
								WorkflowService workflowService = WorkflowService.getInstance();
								workflowService.clearCache();
							}
							catch(Exception e)
							{
								
							}
						}
					}
					else
					{
						%> <script>
							alert("Invalid Password");
						   </script>
						<% 
					}
				}
			%>
	</body>
</html>