/**
 * 
 */

var backgroundColor = "#F5E7E1";

function addConfigProperty() {
	showFormModal();
	clearForm();
	clearValdiation();
}

function getConfigProperties() {
	var userPassword = getAuthKey();
	$.ajax({
		url : './WorkflowConfigProperties',
		type : 'GET',
		data : {
			'fetch' : 'getAll',
			'authKey' :userPassword
		},
		success : function(data) {
			if (data != 'Error')
				$('#configPropertiesTable').html(data);
			else
				alert(data);
		}
	});
}

function editConfig(wfStage, wfStatus, project) {
	clearForm();
	clearValdiation();
	$.ajax({
		url : './WorkflowConfigProperties',
		type : 'GET',
		data : {
			'fetch' : 'edit',
			'wfStage' : wfStage,
			'wfStatus' : wfStatus,
			'project' : project
		},
		success : function(data) {
			if (data != 'Error') {
				showFormModal();
				var jsonResponse = JSON.parse(data);
				$('#wfStage').val(jsonResponse.wfStage);
				$('#wfStatus').val(jsonResponse.wfStatus);
				$('#project').val(jsonResponse.project);
				$('#rule').val(jsonResponse.rule);
				$('#rule').focus();
			} else
				alert(data);
		}
	});
}

function saveConfig() {
	if (!validateConfig())
		return;
	var userPassword = getAuthKey();
	var jsonObject = {};
	jsonObject["wfStage"] = $('#wfStage').val();
	jsonObject["wfStatus"] = $('#wfStatus').val();
	jsonObject["project"] = $('#project').val();
	jsonObject["rule"] = $('#rule').val();
	var dataToSend = JSON.stringify(jsonObject);

	$.ajax({
		url : './WorkflowConfigProperties',
		type : 'GET',
		data : {
			'fetch' : 'save',
			'dataToSend' : dataToSend,
			'authKey' : userPassword
		},
		success : function(data) {
			if (data != 'Error') {
				hideFormModal();
				getConfigProperties();
			} else
				alert(data);
		}
	});
}

function validateConfig() {
	clearValdiation();
	var cnt = 0;
	if ($("#wfStage").val().trim() == "") {
		$('#errorDiv').append("&#149; Please enter WFStage<br>");
		if (cnt == 0)
			$('#wfStage').focus();
		$('#wfStage').css("background-color", backgroundColor);
		cnt++;
	}
	if ($("#wfStatus").val().trim() == "") {
		$('#errorDiv').append("&#149; Please enter WFStatus<br>");
		if (cnt == 0)
			$('#wfStatus').focus();
		$('#wfStatus').css("background-color", backgroundColor);
		cnt++;
	}
	if ($("#project").val().trim() == "") {
		$('#errorDiv').append("&#149; Please enter Project<br>");
		if (cnt == 0)
			$('#project').focus();
		$('#project').css("background-color", backgroundColor);
		cnt++;
	}
	if ($("#rule").val().trim() == "") {
		$('#errorDiv').append("&#149; Please enter Rule<br>");
		if (cnt == 0)
			$('#rule').focus();
		$('#rule').css("background-color", backgroundColor);
		cnt++;
	}
	if ($("#rule").val().trim() != "") {
		try {
			  $.parseJSON($("#rule").val().trim());
			}
			catch (err) {
				$('#errorDiv').append("&#149; Please enter valid JSON for Rule");
				if (cnt == 0)
					$('#rule').focus();
				$('#rule').css("background-color", backgroundColor);
				cnt++;
			}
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
		url : './WorkflowConfigProperties',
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
	$('#wfStage').val('');
	$('#wfStatus').val('');
	$('#project').val('');
	$('#rule').val('');
	$('#wfStage').focus();
}

function clearValdiation() {
	$('#errorDiv').empty();
	$('#wfStage').css("background-color", "");
	$('#wfStatus').css("background-color", "");
	$('#project').css("background-color", "");
	$('#rule').css("background-color", "");
}
