<%@ page language="java" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="ISO-8859-1"%>
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
	 <meta name="viewport" content="width=device-width, initial-scale=1">
  	 <link rel="stylesheet" href="css/external/bootstrap-3.3.7.min.css">
  	 <link rel="stylesheet" href="css/external/font-awesome-4.7.0.min.css">
  	 <script src="js/external/jquery-3.3.1.min.js"></script>
 	 <script src="js/external/bootstrap-3.3.7.min.js"></script>
 	 <script src="js/internal/NotificationMaster.js"></script>
 	 <script src="js/internal/UiUtils.js"></script>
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
</head>
<meta http-equiv="Content-Type" content="text/html; charset=ISO-8859-1">
<title>Notifiation Mst</title>
</head>
<body>
	
	<div class = "well well-sm">
	<div class = "container">
	
	<div class= "col-sm-4">
		<h1>
		 	Notification Bar
		</h1>
	</div>
	<div class = "col-sm-8">
		<div class = "form-group">
		<table class = "table">
			<thead>
			<th>
			<select class = "form-control" id = "notificationType" onchange = "notificationTypeChange(this.value)">
				<option value = "">Notification Type</option>
				<option value = "order">Order</option>
				<option value = "shipment">Shipment</option>
				
			</select>
			</th>
			<th>
			<select class = "form-control" id = "notificationStatus">
				<option value = "">Notification Status</option>
				<option value = "success">Success</option>
				<option value = "fail">Fail</option>
			</select>
			</th>
			</thead>
			<tdata>
				<tr>
					<td><div id = "pagination"></div></td>
					<td><input type = "text" class = "form-control" id = "primaryKeyValue" placeholder = "Order or Shipment Num"></td>
					<td><button type = "submit" class = "btn btn-primary" onClick = "getNotificationClickHandler()">Find Notification</button></td>
				</tr>
			</tdata>
		</table>
		</div>
		</div>
		</div>
	</div>
	<div class="table-responsive">
		<table id="notificationTable" align="center" cellpadding="0" cellspacing="0">
		</table>
	</div>
	<!-- Modal MainTable-->
  <div class="modal fade" id="myModal" role="dialog">
    <div class="modal-dialog">
    
      <!-- Modal content-->
      <div class="modal-content">
        <div class="modal-header">
          <button type="button" class="close" data-dismiss="modal">&times;</button>
          <h4 class="modal-title" id = "modelHeader"></h4>
        </div>
        <div class="modal-body">
          <p id = "modelBodyContent"></p>
        </div>
        <div class="modal-footer">
          <button type="button" class="btn btn-default" data-dismiss="modal">Close</button>
        </div>
      </div>
      
    </div>
  </div>
  <!-- Modal Edit -->
  <div class="modal fade" id="editModel" role="dialog">
    <div class="modal-dialog">
    
      <!-- Modal content-->
      <div class="modal-content">
        <div class="modal-header">
          <button type="button" class="close" data-dismiss="modal">&times;</button>
          <h4 class="modal-title" id = "modelHeader">Edit Notification</h4>
        </div>
        <div class = form-group>
        <div class="modal-body">
          
          	Number
          	<input type = "text" class = "form-control" id = "number" disabled>
          	Url
          	<input type = "text" class = "form-control" id = "url">
          	Input
          	<textArea rows = "6" class = "form-control" id = "input"></textArea>
          	Output
          	<input type = "text" class = "form-control" id = "output" disabled>
          	Status
          	<input type = "text" class = "form-control" id = "status" disabled>
          	Action
          	<input type = "text" class = "form-control" id = "action" disabled>
          
        </div>
        <div class="modal-footer">
          <button type = "submit" class = "btn btn-primary" onclick = "saveNotification()">Save </button>
          <button type="button" id = "closeEditModel" class="btn btn-default" data-dismiss="modal">Close</button>
        </div>
        </div>
      </div>
    </div>
  </div>
  <!-- Edit model End -->
  
  
    <!-- Move to HIstory Edit -->
  <div class="modal fade" id="moveToHistoryModel" role="dialog">
    <div class="modal-dialog">
    
      <!-- Modal content-->
      <div class="modal-content">
        <div class="modal-header">
          <button type="button" class="close" data-dismiss="modal">&times;</button>
          <h4 class="modal-title" id = "modelHeader">Move Notification To History</h4>
        </div>
        <div class = form-group>
        <div class="modal-body">
          
          	Number
          	<input type = "text" class = "form-control" id = "numberHistory" disabled>
          	Url
          	<input type = "text" class = "form-control" id = "urlHistory" disabled>
          	Input
          	<textArea rows = "6" class = "form-control" id = "inputHistory" disabled></textArea>
          	Output
          	<input type = "text" class = "form-control" id = "outputHistory" disabled>
          	Status
          	<input type = "text" class = "form-control" id = "statusHistory" disabled>
          	Action
          	<input type = "text" class = "form-control" id = "actionHistory" disabled>
          	Try Count
          	<input type = "text" class = "form-control" id = "tryCount" disabled>
        </div>
        <div class="modal-footer">
        <button type = "submit" class = "btn btn-warning" onclick = "sendNotification()">Send Notification </button>
          <button type = "submit" class = "btn btn-danger" onclick = "moveNotificationToHistory()">Move To History </button>
          <button type="button" id = "closeEditModel" class="btn btn-default" data-dismiss="modal">Close</button>
        </div>
        </div>
      </div>
    </div>
  </div>
  <!-- Move to history model end -->
  
</body>
</html>