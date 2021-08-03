
function clearDropdown()
{
	$("#pagination").html("");
}
function getNotificationClickHandler()
{
	clearDropdown();
	onSubmitClick();
}

function onDropDownClickHandler()
{
	onSubmitClick();
}

function onSubmitClick()
{
	var authKey = getAuthKey();
	var notificationType = document.getElementById("notificationType").value;
	var notificationStatus = document.getElementById("notificationStatus").value;
	var primaryKeyValue = document.getElementById("primaryKeyValue").value;
	if(document.getElementById("startRecord") == null)
		var startRecord = 0;
	else
		var startRecord = document.getElementById("startRecord").value;
	var endRecord = 50;
	
	var pagination = {};
	pagination["start"] = startRecord;
	pagination["end"] = endRecord;
	
	var filter = [];
	var filterObject = {};
	filterObject["column_name"] = getColumnName(notificationType);
	filterObject["column_value"] = primaryKeyValue;
	filterObject["operator"] = "=";
	
	filter[0] = filterObject;
	
	var jsonToSend = {};
	jsonToSend["pagination"] = pagination;
	jsonToSend["filter"] = filter;
	jsonToSend["table_name"] = notificationType;
	jsonToSend["notificationStatus"] = notificationStatus;
	jsonToSend["operation"] = "get_records";
	jsonToSend["authKey"] = authKey;
	
	
	var outputJSON = {};
	$.ajax({
		data : JSON.stringify(jsonToSend),
		url : "../GEMWS/NotificationMasterRequestHandler",
		type: "POST",
		contentType: "application/json; charset=utf-8",
		
		success : function(output)
		{
			
			if (output != 'Error')
				{
					var response = JSON.parse(output);
					$('#notificationTable').html(response.datatable);
					$('#pagination').html(response.paginationDropDown);
				}
			else
				alert(output);
		}
	});
	
	
	
}

function getColumnName(input)
{
	if(input.localeCompare("order") == 0)
		return "contract_number";
	
	else if(input.localeCompare("shipment") == 0)
		return "shipment_number";
}

function setModelHeaderAndBody(header, body)
{
	
	document.getElementById("modelBodyContent").innerHTML = body;
	document.getElementById("modelHeader").innerHTML = Header;
}



function notificationTypeChange(notificationType)
{
	if(notificationType.localeCompare("order"))
	{
		document.getElementById("selectionPrimaryKeyLebal").value = "Order Number";
	}
	else if(notificationType.localeCompare("shipment"))
	{
		document.getElementById("selectionPrimaryKeyLebal").value = "Shipment Number";
	}
}

function editNotification()
{
	var data = $(event.target).parents('tr')[0];
	var number = $($(data).find('td')[0]).text();
	var url = $($(data).find('td')[1]).text();
	var input = $($(data).find('td')[2]).text();
	var output = $($(data).find('td')[3]).text();
	var status = $($(data).find('td')[4]).text();
	var action = $($(data).find('td')[5]).text();
	
	$("#number").val(number);
	$("#url").val(url);
	$("#input").val(input);
	$("#output").val(output);
	$("#status").val(status);
	$("#action").val(action);
}

function saveNotification()
{
	
	var number = $("#number").val();
	var action = $("#action").val();
	var url = $("#url").val();
	var input = $("#input").val();
	var notificationType = $("#notificationType").val();
	var notificationStatus = $("#notificationStatus").val();
	
	
	var notificationType = document.getElementById("notificationType").value;
	var notificationStatus = document.getElementById("notificationStatus").value;
	
	var json = {};
	json["number"] = number;
	json["action"] = action;
	json["url"] = url;
	json["input"] = input;
	json["operation"] = "edit";
	json["notificationType"] = notificationType;
	json["notificationStatus"] = notificationStatus;
	
	$.ajax({
		data : JSON.stringify(json),
		url : "../GEMWS/NotificationMasterRequestHandler",
		type: "POST",
		contentType: "application/json; charset=utf-8",
		success : function(output)
		{
			
			if (output != 'Error')
			{
				alert(output);
				closeModelPopUp();
				onSubmitClick();
			}
				
			else
				alert(output);
		}
	});
	
	
}

function closeModelPopUp()
{
	$("#closeEditModel").click();
	$("#moveToHistoryModel").click();
	
}

function showSelectedDataInModel()
{

	var data = $(event.target).parents('tr')[0];
	var number = $($(data).find('td')[0]).text();
	var url = $($(data).find('td')[1]).text();
	var input = $($(data).find('td')[2]).text();
	var output = $($(data).find('td')[3]).text();
	var status = $($(data).find('td')[4]).text();
	var action = $($(data).find('td')[5]).text();
	var tryCount = $($(data).find('td')[6]).text();
	
	$("#numberHistory").val(number);
	$("#urlHistory").val(url);
	$("#inputHistory").val(input);
	$("#outputHistory").val(output);
	$("#statusHistory").val(status);
	$("#actionHistory").val(action);
	$("#tryCount").val(tryCount);
}

function moveNotificationToHistory()
{
	var number = $("#numberHistory").val();
	var action = $("#actionHistory").val();
	var url = $("#urlHistory").val();
	var input = $("#inputHistory").val();
	var output = $("#outputHistory").val();
	var status = $("#statusHistory").val();
	
	var notificationType = $("#notificationType").val();
	var notificationStatus = $("#notificationStatus").val();
	
	var json = {};
	json["numberHistory"] = number;
	json["actionHistory"] = action;
	json["urlHistory"] = url;
	json["inputHistory"] = input;
	json["statusHistory"] = status;
	json["outputHistory"] = output;
	json["operation"] = "move_to_history";
	json["notificationType"] = notificationType;
	json["notificationStatus"] = notificationStatus;
	
	$.ajax({
		data : JSON.stringify(json),
		url : "../GEMWS/NotificationMasterRequestHandler",
		type: "POST",
		contentType: "application/json; charset=utf-8",
		success : function(output)
		{
			
			if (output != 'Error')
			{
				alert(output);
				closeModelPopUp();
				onSubmitClick();
			}
				
			else
				alert(output);
		}
	});
}

function sendNotification()
{	
	var number = $("#numberHistory").val();
	var action = $("#actionHistory").val();
	var url = $("#urlHistory").val();
	var input = $("#inputHistory").val();
	var output = $("#outputHistory").val();
	var status = $("#statusHistory").val();
	var notificationType = $("#notificationType").val();
	var tryCount = $("#tryCount").val();
	
	
	var json = {};
	json["numberHistory"] = number;
	json["actionHistory"] = action;
	json["urlHistory"] = url;
	json["inputHistory"] = input;
	json["outputHistory"] = output;
	json["operation"] = "send_notification";
	json["notificationStatus"] = status;
	json["notificationType"] = notificationType;
	json["tryCountHistory"] = tryCount;
	
	$.ajax({
		data : JSON.stringify(json),
		url : "../GEMWS/NotificationMasterRequestHandler",
		type: "POST",
		contentType: "application/json; charset=utf-8",
		success : function(output)
		{
			
			if (output != 'Error')
			{
				alert(output);
				closeModelPopUp();
				onSubmitClick();
			}
				
			else
				alert(output);
		}
	});
	
}