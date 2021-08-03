<%@ page language="java" contentType="text/html; charset=ISO-8859-1"
	pageEncoding="ISO-8859-1"%>
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=ISO-8859-1">
<title>Workflow Config Properties</title>
<style>
table {
	font-family: arial, sans-serif;
	border-collapse: collapse;
	width: 100%;
}

td, th {
	border: 1px solid #dddddd;
	text-align: left;
	padding: 8px;
}

tr:nth-child(even) {
	background-color: #dddddd;
}
</style>
<script type="text/javascript" src="js/external/jquery-3.3.1.min.js"></script>
<link rel="stylesheet" href="css/external/font-awesome-4.7.0.min.css">
<link rel="stylesheet" href="css/external/bootstrap-3.3.7.min.css">
<script type="text/javascript"src="js/external/bootstrap-3.3.7.min.js"></script>
<script type="text/javascript" src="js/internal/workflowconfigproperties.js"></script>
<script type="text/javascript" src="js/internal/UiUtils.js"></script>
</head>
<body onload="getConfigProperties();">
	<div>
		<div>
			<h2 style="margin-left: 10px;">Workflow Config Table</h2>
			<div style="margin-left:50px; margin-top:0px; margin-right:50px; margin-bottom:100px;">
				<div id="addConfigProperty" align="right">
					<a href="#" onclick="addConfigProperty();">+ Add Workflow</a>
				</div>
				<br />
				<table id="configPropertiesTable" align="center" cellpadding="0"
					cellspacing="0">

				</table>
			</div>
		</div>
	</div>

	<!--Delete Modal Start -->
	<div class="modal fade" id="deleteModal" role="dialog">
		<div class="modal-dialog">
			<!-- Modal content-->
			<div class="modal-content">
				<div class="modal-header">
					<button type="button" class="close" data-dismiss="modal">&times;</button>
					<h4 class="modal-title">Workflow Config Properties</h4>
				</div>
				<div class="modal-body">
					<p>Do you want to delete this workflow configuration?</p>
				</div>
				<div class="modal-footer">
					<button type="button" class="btn btn-success" onclick="deleteConfig();">Yes</button>
					<button type="button" class="btn btn-danger" onclick="hideDeleteModal();">No</button>
				</div>
			</div>
		</div>
	</div>
	<!--Delete Modal End -->
	<input type="hidden" id="keyHidden" value="" />
	
	<!--Form Modal Start -->
	<div class="modal fade" id="formModal" role="dialog">
		<div class="modal-dialog">
			<!-- Modal content-->
			<div class="modal-content">
				<div class="modal-header">
					<button type="button" class="close" data-dismiss="modal">&times;</button>
					<h4 class="modal-title">Workflow Config Properties</h4>
				</div>
				<div class="modal-body">
					<div id="errorDiv" style="display: none; color: red;"></div>
					<div>
						<form>
							<div class="form-group">
								<label for="wfStage">WFStage:</label>
								<input type="text" class="form-control" id="wfStage" value="" />
							</div>
							<div class="form-group">
								<label for="wfStatus">WFStatus:</label>
								<input type="text" class="form-control" id="wfStatus" value="" />
							</div>
							<div class="form-group">
								<label for="project">Project:</label>
								<input type="text" class="form-control" id="project" value="" />
							</div>
							<div class="form-group">
								<label for="rule">Rule:</label>
								<textarea class="form-control" rows="5" id="rule"></textarea>
							</div>
						</form>
					</div>
				</div>
				<div class="modal-footer">
					<button type="button" class="btn btn-success" onclick="saveConfig();">Save</button>
					<button type="button" class="btn btn-danger" onclick="hideFormModal();">Cancel</button>
				</div>
			</div>
		</div>
	</div>
	<!--Form Modal End -->
</body>
</html>