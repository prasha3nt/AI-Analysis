function getAuthKey()
{
	var passwordPicker = prompt("Please Enter auth Key ", "here");
	
	if(passwordPicker != null && passwordPicker != "")
	{
		return passwordPicker;
	}
	else
	{
		alert("cancelled!");
	}
}