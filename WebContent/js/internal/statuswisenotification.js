/**
 * 
 */
var backgroundColor = "#F5E7E1";

function addNotification() {
	showFormModal();
	clearForm();
	clearValdiation();
}

function getNotifications(status) {
	$.ajax({
		url : '/GEMWS/servlet/StatusWiseNotification',
		type : 'GET',
		data : {
			'fetch' : 'getAll',
			'status' : status
		},
		success : function(data) {
			if (data != 'Error')
				$('#notificationTable').html(data);
			else
				alert(data);
		}
	});
}

function editNotification(shipmentNumber, action) {
	clearForm();
	clearValdiation();
	$.ajax({
		url : '/GEMWS/servlet/StatusWiseNotification',
		type : 'GET',
		data : {
			'fetch' : 'edit',
			'shipmentNumber' : shipmentNumber,
			'action' : action
		},
		success : function(data) {
			if (data != 'Error') {
				showFormModal();
				var jsonResponse = JSON.parse(data);
				$('#shipmentNumber').val(jsonResponse.shipmentNumber);
				$('#url').val(jsonResponse.url);
				$('#input').val(jsonResponse.input);
				$('#output').val(jsonResponse.output);
				$('#status').val(jsonResponse.status);
				$('#action').val(jsonResponse.action);
//				$('#key').focus();
			} else
				alert(data);
		}
	});
}

function saveNotification() {
	if (!validateNotification())
		return;
	var jsonObject = {};
	jsonObject["shipmentNumber"] = $('#shipmentNumber').val();
	jsonObject["url"] = $('#url').val();
	jsonObject["input"] = $('#input').val();
	jsonObject["output"] = $('#output').val();
	jsonObject["status"] = $('#status').val();
	jsonObject["action"] = $('#action').val();
	var dataToSend = JSON.stringify(jsonObject);

	$.ajax({
		url : '/GEMWS/servlet/StatusWiseNotification',
		type : 'GET',
		data : {
			'fetch' : 'save',
			'dataToSend' : dataToSend
		},
		success : function(data) {
			if (data != 'Error') {
				hideFormModal();
				getNotifications('NEW');
			} else
				alert(data);
		}
	});
}

function validateNotification() {
	clearValdiation();
	var cnt = 0;
	if ($("#shipmentNumber").val().trim() == "") {
		$('#errorDiv').append("&#149; Please enter Shipment Number<br>");
		if (cnt == 0)
			$('#shipmentNumber').focus();
		$('#shipmentNumber').css("background-color", backgroundColor);
		cnt++;
	}
	if ($("#url").val().trim() == "") {
		$('#errorDiv').append("&#149; Please enter URL<br>");
		if (cnt == 0)
			$('#url').focus();
		$('#url').css("background-color", backgroundColor);
		cnt++;
	}
	if ($("#input").val().trim() == "") {
		$('#errorDiv').append("&#149; Please enter Input<br>");
		if (cnt == 0)
			$('#input').focus();
		$('#input').css("background-color", backgroundColor);
		cnt++;
	}
	if ($("#input").val().trim() != "") {
		try {
			  $.parseJSON($("#input").val().trim());
			}
			catch (err) {
				$('#errorDiv').append("&#149; Please enter valid JSON for Input<br>");
				if (cnt == 0)
					$('#input').focus();
				$('#input').css("background-color", backgroundColor);
				cnt++;
			}
	}
	/*if ($("#output").val().trim() == "") {
		$('#errorDiv').append("&#149; Please enter Output<br>");
		if (cnt == 0)
			$('#output').focus();
		$('#output').css("background-color", backgroundColor);
		cnt++;
	}*/
	if ($("#output").val().trim() != "") {
		try {
			  $.parseJSON($("#output").val().trim());
			}
			catch (err) {
				$('#errorDiv').append("&#149; Please enter valid JSON for Output<br>");
				if (cnt == 0)
					$('#output').focus();
				$('#output').css("background-color", backgroundColor);
				cnt++;
			}
	}
	if ($("#status").val().trim() == "") {
		$('#errorDiv').append("&#149; Please enter Status<br>");
		if (cnt == 0)
			$('#status').focus();
		$('#status').css("background-color", backgroundColor);
		cnt++;
	}
	if ($("#action").val().trim() == "") {
		$('#errorDiv').append("&#149; Please enter Action<br>");
		if (cnt == 0)
			$('#action').focus();
		$('#action').css("background-color", backgroundColor);
		cnt++;
	}
	
	if (cnt == 0)
		return true;
	else {
		$('#errorDiv').show();
		return false;
	}
}

function deleteConfig() {
	var keyHidden = $('#keyHidden').val();
	$.ajax({
		url : '/GEMWS/servlet/StatusWiseNotification',
		type : 'GET',
		data : {
			'fetch' : 'delete',
			'keyHidden' : keyHidden
		},
		success : function(data) {
			if (data != 'Error') {
				hideDeleteModal();
				getConfigProperties();
			} else
				alert(data);
		}
	});
}

function showDeleteModal(key) {
	$('#keyHidden').val(key);
	$('#deleteModal').modal('show');
}

function hideDeleteModal() {
	$('#numberHidden').val('');
	$('#deleteModal').modal('hide');
}

function showFormModal() {
	$('#formModal').modal('show');
}

function hideFormModal() {
	$('#formModal').modal('hide');
}

function clearForm() {
	$('#errorDiv').empty();
	$('#errorDiv').hide();
	$('#shipmentNumber').val('');
	$('#url').val('');
	$('#input').val('');
	$('#output').val('');
	$('#status').val('');
	$('#action').val('');
}

function clearValdiation() {
	$('#errorDiv').empty();
	$('#shipmentNumber').css("background-color", "");
	$('#url').css("background-color", "");
	$('#input').css("background-color", "");
	$('#output').css("background-color", "");
	$('#status').css("background-color", "");
	$('#action').css("background-color", "");
}
