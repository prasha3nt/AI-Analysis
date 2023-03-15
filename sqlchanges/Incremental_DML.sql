UPDATE `workflow` SET Rule = '{\"StageCaption\": \"Shipment Accepted\",\"StatusCaption\": \"Shipment Accepted\",\"WFStage\": \"ShipmentAccepted\",\"WFStatus\": \"ShipmentAccepted\",\"Project\": \"GEMShipment\",\"entryBean\": \"ShipmentCompleted\",\"exitBean\": \"\",\"ruleType\" : \"script\",\"Expression\" : \"if(entity.wfAction == \'ShipmentPaid\') return [\'ShipmentPaid\',\'ShipmentPaid\']\"}' where WFStage = 'ShipmentAccepted' and WFStage = 'ShipmentAccepted';

INSERT INTO `workflow` VALUES (19,'OrderPaid','OrderPaid','GEMOrder','{"StageCaption": "Order Paid","StatusCaption": "Order Paid","WFStage": "OrderPaid","WFStatus":"OrderPaid","Project": "GEMOrder","entryBean": "","exitBean": "","ruleType" : "script","Expression" : ""}');
UPDATE `workflow` SET `Rule`='{\"StageCaption\": \"Shipment Paid\","StatusCaption": "Shipment Paid","WFStage": "ShipmentPaid","WFStatus":"ShipmentPaid","Project": "GEMShipment","entryBean": "ShipmentPaid","exitBean": "","ruleType" : "script","Expression" :"" }' WHERE `number`='18';
UPDATE `workflow` SET Rule = '{"StageCaption": "Order Completed","StatusCaption": "Order Completed","WFStage": "OrderCompleted","WFStatus": "OrderCompleted","Project": "GEMOrder","entryBean": "","exitBean": "","ruleType" : "script","Expression" : "if(entity.wfAction == \'orderPaid\') return [\'OrderPaid\', \'OrderPaid\']"}' where `number` = 7;

----------------------------GEMOMSUP-6104----------------------------------
UPDATE invoice_details_state_list SET registration_state_name = 'ANDHRA PRADESH (NEW)' WHERE id = '37' and alphabetical_code = 'AD';
UPDATE invoice_details_state_list SET registration_state_name = 'ANDAMAN & NICOBAR' WHERE id = '35' and alphabetical_code = 'AN';
UPDATE invoice_details_state_list SET registration_state_name = 'ANDHRA PRADESH' WHERE id = '28' and alphabetical_code = 'AP';
UPDATE invoice_details_state_list SET registration_state_name = 'ARUNACHAL PRADESH' WHERE id = '12' and alphabetical_code = 'AR';
UPDATE invoice_details_state_list SET registration_state_name = 'ASSAM' WHERE id = '18' and alphabetical_code = 'AS';
UPDATE invoice_details_state_list SET registration_state_name = 'BIHAR' WHERE id = '10' and alphabetical_code = 'BH';
UPDATE invoice_details_state_list SET registration_state_name = 'CHANDIGARH' WHERE id = '4' and alphabetical_code = 'CH';
UPDATE invoice_details_state_list SET registration_state_name = 'CHHATTISGARH' WHERE id = '22' and alphabetical_code = 'CT';
UPDATE invoice_details_state_list SET registration_state_name = 'DAMAN & DIU' WHERE id = '25' and alphabetical_code = 'DD';
UPDATE invoice_details_state_list SET registration_state_name = 'DELHI' WHERE id = '7' and alphabetical_code = 'DL';
UPDATE invoice_details_state_list SET registration_state_name = 'DADRA & NAGAR HAVELI' WHERE id = '26' and alphabetical_code = 'DN';
UPDATE invoice_details_state_list SET registration_state_name = 'GOA' WHERE id = '30' and alphabetical_code = 'GA';
UPDATE invoice_details_state_list SET registration_state_name = 'GUJARAT' WHERE id = '24' and alphabetical_code = 'GJ';
UPDATE invoice_details_state_list SET registration_state_name = 'HIMACHAL PRADESH' WHERE id = '2' and alphabetical_code = 'HP';
UPDATE invoice_details_state_list SET registration_state_name = 'HARYANA' WHERE id = '6' and alphabetical_code = 'HR';
UPDATE invoice_details_state_list SET registration_state_name = 'JHARKHAND' WHERE id = '20' and alphabetical_code = 'JH';
UPDATE invoice_details_state_list SET registration_state_name = 'JAMMU & KASHMIR' WHERE id = '1' and alphabetical_code = 'JK';
UPDATE invoice_details_state_list SET registration_state_name = 'KARNATAKA' WHERE id = '29' and alphabetical_code = 'KA';
UPDATE invoice_details_state_list SET registration_state_name = 'KERALA' WHERE id = '32' and alphabetical_code = 'KL';
UPDATE invoice_details_state_list SET registration_state_name = 'LADAKH' WHERE id = '38' and alphabetical_code = 'LA';
UPDATE invoice_details_state_list SET registration_state_name = 'LAKSHADWEEP' WHERE id = '31' and alphabetical_code = 'LD';
UPDATE invoice_details_state_list SET registration_state_name = 'MEGHALAYA' WHERE id = '17' and alphabetical_code = 'ME';
UPDATE invoice_details_state_list SET registration_state_name = 'MAHARASHTRA' WHERE id = '27' and alphabetical_code = 'MH';
UPDATE invoice_details_state_list SET registration_state_name = 'MIZORAM' WHERE id = '15' and alphabetical_code = 'MI';
UPDATE invoice_details_state_list SET registration_state_name = 'MANIPUR' WHERE id = '14' and alphabetical_code = 'MN';
UPDATE invoice_details_state_list SET registration_state_name = 'MADHYA PRADESH' WHERE id = '23' and alphabetical_code = 'MP';
UPDATE invoice_details_state_list SET registration_state_name = 'NAGALAND' WHERE id = '13' and alphabetical_code = 'NL';
UPDATE invoice_details_state_list SET registration_state_name = 'ODISHA' WHERE id = '21' and alphabetical_code = 'OR';
UPDATE invoice_details_state_list SET registration_state_name = 'OTHER TERRITORY' WHERE id = '39' and alphabetical_code = 'OT';
UPDATE invoice_details_state_list SET registration_state_name = 'PUNJAB' WHERE id = '3' and alphabetical_code = 'PB';
UPDATE invoice_details_state_list SET registration_state_name = 'PUDUCHERRY' WHERE id = '34' and alphabetical_code = 'PY';
UPDATE invoice_details_state_list SET registration_state_name = 'RAJASTHAN' WHERE id = '8' and alphabetical_code = 'RJ';
UPDATE invoice_details_state_list SET registration_state_name = 'SIKKIM' WHERE id = '11' and alphabetical_code = 'SK';
UPDATE invoice_details_state_list SET registration_state_name = 'TAMIL NADU' WHERE id = '33' and alphabetical_code = 'TN';
UPDATE invoice_details_state_list SET registration_state_name = 'TRIPURA' WHERE id = '16' and alphabetical_code = 'TR';
UPDATE invoice_details_state_list SET registration_state_name = 'TELANGANA' WHERE id = '36' and alphabetical_code = 'TS';
UPDATE invoice_details_state_list SET registration_state_name = 'UTTAR PRADESH' WHERE id = '9' and alphabetical_code = 'UP';
UPDATE invoice_details_state_list SET registration_state_name = 'UTTARAKHAND' WHERE id = '5' and alphabetical_code = 'UT';
UPDATE invoice_details_state_list SET registration_state_name = 'WEST BENGAL' WHERE id = '19' and alphabetical_code = 'WB';
----------------------------GEMOMSUP-6104----------------------------------