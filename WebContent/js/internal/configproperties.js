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
		url : './ConfigProperties',
		type : 'GET',
		data : {
			'fetch' : 'getAll',
			'authKey' : userPassword
		},
		success : function(data) {
			if (data != 'Error')
				$('#configPropertiesTable').html(data);
			else
				alert(data);
		}
	});
}

function editConfig(key) {
	clearForm();
	clearValdiation();
	$.ajax({
		url : './ConfigProperties',
		type : 'GET',
		data : {
			'fetch' : 'edit',
			'key' : key
		},
		success : function(data) {
			if (data != 'Error') {
				showFormModal();
				var jsonResponse = JSON.parse(data);
				$('#key').val(jsonResponse.key);
				$('#value').val(jsonResponse.value);
				$('#isCached').val(jsonResponse.isCached);
				$('#isActive').val(jsonResponse.isActive);
				$('#key').focus();
			} else
				alert(data);
		}
	});
}

function saveConfig() {
	if (!validateConfig())
		return;
	var jsonObject = {};
	var authKey = getAuthKey();
	jsonObject["key"] = $('#key').val();
	jsonObject["value"] = $('#value').val();
	jsonObject["isCached"] = $('#isCached').val();
	jsonObject["isActive"] = $('#isActive').val();
	var dataToSend = JSON.stringify(jsonObject);

	$.ajax({
		url : './ConfigProperties',
		type : 'GET',
		data : {
			'fetch' : 'save',
			'dataToSend' : dataToSend,
			'authKey' : authKey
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
	if ($("#key").val().trim() == "") {
		$('#errorDiv').append("&#149; Please enter Key<br>");
		if (cnt == 0)
			$('#key').focus();
		$('#key').css("background-color", backgroundColor);
		cnt++;
	}
	if ($("#value").val().trim() == "") {
		$('#errorDiv').append("&#149; Please enter Value<br>");
		if (cnt == 0)
			$('#value').focus();
		$('#value').css("background-color", backgroundColor);
		cnt++;
	}
	if ($("#isCached").val().trim() == "") {
		$('#errorDiv').append("&#149; Please enter isCached<br>");
		if (cnt == 0)
			$('#isCached').focus();
		$('#isCached').css("background-color", backgroundColor);
		cnt++;
	}
	if ($("#isActive").val().trim() == "") {
		$('#errorDiv').append("&#149; Please enter isActive<br>");
		if (cnt == 0)
			$('#isActive').focus();
		$('#isActive').css("background-color", backgroundColor);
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
		url : './ConfigProperties',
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
	$('#key').val('');
	$('#value').val('');
	$('#isCached').val('');
	$('#isActive').val('');
}

function clearValdiation() {
	$('#errorDiv').empty();
	$('#key').css("background-color", "");
	$('#value').css("background-color", "");
	$('#isCached').css("background-color", "");
	$('#isActive').css("background-color", "");
}
