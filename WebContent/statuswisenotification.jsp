<%@ page language="java" contentType="text/html; charset=ISO-8859-1"
	pageEncoding="ISO-8859-1"%>
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=ISO-8859-1">
<title>Status Wise Notification</title>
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

.table-responsive {
	max-height: 500px;
}
.max-width-shipmentNumber {
	max-width: 100px;
	max-height: 30px;
}

.max-width-url {
	overflow: hidden;
	max-width: 150px;
	max-height: 30px;
	text-overflow: ellipsis;
}

.max-width-input {
	overflow: hidden;
	max-width: 250px;
	max-height: 30px;
	text-overflow: ellipsis;
}

.modal-dialog {
	overflow-y: initial !important
}

.modal-body {
	height: 450px;
	overflow-y: auto;
}
</style>
<script type="text/javascript" src="js/external/jquery-3.3.1.min.js"></script>
<link rel="stylesheet" href="css/external/font-awesome-4.7.0.min.css">
<link rel="stylesheet" href="css/external/bootstrap-3.3.7.min.css">
<script type="text/javascript"src="js/external/bootstrap-3.3.7.min.js"></script>
<script type="text/javascript" src="js/internal/statuswisenotification.js"></script>
</head>
<body onload="getNotifications('NEW');">
	<div>
		<div>
			<h2 style="margin-left: 10px;">Shipment Notification Table</h2>
			<div style="margin-left:50px; margin-top:0px; margin-right:50px; margin-bottom:0px;">
				<div class="row">
					<div class="col-md-3" id="selectNotificationDiv" align="left">
						<select class="form-control" onchange="getNotifications(this.value)">
							<option id="new" value="NEW">NEW</option>
							<option id="success" value="SUCCESS">SUCCESS</option>
							<option id="failure" value="FAILURE">FAILURE</option>
							<option id="error" value="ERROR">ERROR</option>
						</select>
					</div>
					<div class="col-md-9" id="addNotification" align="right">
						<a href="#" onclick="addNotification();">+ Add Notification</a>
					</div>
				</div>
				<br />
				<div class="table-responsive">
					<table id="notificationTable" align="center" cellpadding="0"
					cellspacing="0">

					</table>
				</div>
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
					<h4 class="modal-title">Shipment Notification</h4>
				</div>
				<div class="modal-body">
					<p>Do you want to delete this notification?</p>
				</div>
				<div class="modal-footer">
					<button type="button" class="btn btn-success" onclick="deleteNotification();">Yes</button>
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
					<h4 class="modal-title">Shipment Notification</h4>
				</div>
				<div class="modal-body">
					<div>
						<div id="errorDiv" style="display: none; color: red;"></div>
						<form>
							<div class="form-group">
								<label for="shipmentNumber">Shipment Number:</label>
								<input type="text" class="form-control" id="shipmentNumber" value="" />
							</div>
							<div class="form-group">
								<label for="url">URL:</label>
								<input type="text" class="form-control" id="url" value="" />
							</div>
							<div class="form-group">
								<label for="input">Input:</label>
								<textarea class="form-control" rows="5" id="input"></textarea>
							</div>
							<div class="form-group">
								<label for="output">Output:</label>
								<textarea class="form-control" rows="5" id="output"></textarea>
							</div>
							<div class="form-group">
								<label for="status">Status:</label>
								<input type="text" class="form-control" id="status" value="" />
							</div>
							<div class="form-group">
								<label for="action">Action:</label>
								<input type="text" class="form-control" id="action" value="" />
							</div>
						</form>
					</div>
				</div>
				<div class="modal-footer">
					<button type="button" class="btn btn-success" onclick="saveNotification();">Save</button>
					<button type="button" class="btn btn-danger" onclick="hideFormModal();">Cancel</button>
				</div>
			</div>
		</div>
	</div>
	<!--Form Modal End -->
</body>
</html>