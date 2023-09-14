alter table `orderaudit` add rejectedReason varchar(1000) NULL;
alter table `shipment` add paymentData text NULL;
alter table `shipment` add paymentType varchar(255) NULL; 

alter table `shipmentaudit` add paymentData text NULL;
alter table `shipmentaudit` add paymentType varchar(255) NULL; 

alter table `shipment` add dispatch_date datetime DEFAULT NULL;
alter table `shipment` add delivery_date datetime DEFAULT NULL;


alter table `shipmentaudit` add dispatch_date datetime DEFAULT NULL;
alter table `shipmentaudit` add delivery_date datetime DEFAULT NULL;
alter table `shipmentitem` add expected_delivery_date datetime DEFAULT NULL;
alter table `shipmentitemaudit` add expected_delivery_date datetime DEFAULT NULL;

alter table `shipment` add billing_address text DEFAULT NULL;
alter table `shipmentaudit` add billing_address text DEFAULT NULL;


alter table `order` add index(contract_number,wfStage,organization_id);
alter table `orderitem` add index(contract_number,id);
alter table `seller` add index(contract_number,arx_seller_id,organization_id);
alter table `buyer` add index(contract_number,buyer_parent_id,buyer_arx_user_id);
alter table `consignee` add index(contract_number,consignee_arx_id,consignee_post_id);
alter table `shipment` add index(contract_number,shipment_number);
alter table `shipmentitem` add index(shipment_number,order_item_id);

create table shipmentNotification(
shipment_number varchar(255),
url varchar(1000),
input text,
output text,
`status` varchar(255),
`action` varchar(50)
)


alter table orderitem add column frieght_intensive varchar(3);

_____________________________ Order cancelled Change__________________________________________

update workflow set rule = '{"StageCaption":"Order Placed","StatusCaption":"Waiting for seller confirmation","WFStage":"OrderPlaced","WFStatus":"WaitingForSellerConfirmation","Project":"GEMOrder","entryBean":"","exitBean":"","ruleType":"script","Expression":"if(entity.wfAction == \'acceptOrder\'){return [\'OrderAccepted\',\'OrderAccepted\'];}if(entity.wfAction == \'rejectOrder\') {return [\'OrderRejected\',\'OrderRejectedBySeller\'];}if(entity.wfAction == \'expireOrder\') {return [\'OrderPlaced\',\'OrderExpired\'];} if(entity.wfAction == \'cancelOrder\'){return [\'OrderCancelled\',\'OrderCancelled\']}"}' where `number` = '3' and WFStage = 'OrderPlaced' and WFStatus = 'WaitingForSellerConfirmation';

insert into workflow(WFStage, WFStatus, Project, Rule) value('OrderCancelled', 'OrderCancelled', 'GEMOrder', '{"StageCaption": "Order Cancelled","StatusCaption": "Order Cancelled","WFStage": "OrderCancelled","WFStatus": "OrderCancelled","Project": "GEMOrder","entryBean": "OrderCancelled","ruleType" : "script","exitBean": "","Expression" : ""}');



____________________________Order Cancelled Changes Exit__________________________________
alter table orderaudit add offering_type varchar(255);
alter table orderaudit add start_date datetime;
alter table orderaudit add end_date datetime;
 
alter table shipmentaudit add accountDetails text;

____________________________Changes Related to Freight Tax Script__________________________

alter table shipmentitem add column freight_CGST decimal(14,2) after frieghtCurrency;
alter table shipmentitem add column freight_SGST_UGST_IGST decimal(14,2) after freight_CGST;
alter table shipmentitem add column freight_CESS decimal(14,2) after freight_SGST_UGST_IGST;
alter table shipmentitem add column freight_GST decimal(14,2) after freight_CESS;
alter table shipmentitem add column total_freight_value decimal(14,2) after freight_GST;


___________________________Order Tracking Change________________________________
alter table ordertracking add column `status` varchar(50);

---------------------------add INVOICE_TEMPLATE_PATH---------------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('INVOICE_TEMPLATE_PATH', '/opt/FulfilmentAPI/invoice/template/invoice-template.html', 'Y', 'Y');
---------------------------removed `number` column from `configproperties` table and change `key` column as primary and unique---------------------------
ALTER TABLE `configproperties` 
DROP COLUMN `number`,
CHANGE COLUMN `key` `key` VARCHAR(255) NOT NULL ,
DROP PRIMARY KEY,
ADD PRIMARY KEY (`key`),
ADD UNIQUE INDEX `key_UNIQUE` (`key` ASC);
---------------------------modify `consignee_post_id` column length to 255 from 100 : already run on production server---------------------------
ALTER TABLE shipmentaudit modify consignee_post_id VARCHAR(255) CHARACTER SET utf8 NOT NULL;
---------------------------modify `HSNCode` column length to 100 from 20 : already run on sit, uat and production server---------------------------
alter table shipmentitem modify `HSNCode` varchar(100) COLLATE utf8_unicode_ci DEFAULT NULL;
alter table shipmentitemaudit modify `HSNCode` varchar(100) CHARACTER SET utf8 DEFAULT NULL;

----------after 11-05-2018 ----------------------------Service_params at Consignee level--------UAT DONE----------------------
alter table shipmentitem add column service_params text default null; 
alter table orderitem add column rate_sheet text default '{}';
alter table shipmentitem add column rate_sheet_item_id text;

------------after 16-05-2018------------------------Tender details on order level---------UAT DONE------------
alter table `order` add column tender_details text;

------- Service Related Changes ------------------UAT DONE-------------------------
--  Add column for log_sheet_config --UAT DONE
alter table `orderitem` add column logging_frequency_value int;
alter table `orderitem` add column logging_frequency_unit varchar(100);
alter table `orderitem` add column aggregation_frequency_value int;
alter table `orderitem` add column aggregation_frequency_unit varchar(100);
alter table `orderitem` add column billing_frequency_value int;
alter table `orderitem` add column billing_frequency_unit varchar(100);
alter table orderitem add column log_level varchar(50); 
alter table orderitem add column log_params text;

-- create new table ------------------------------don't run on any server------------------
/* create table consumable_unit_master(
service_id varchar(255) not null primary key,
service_name varchar(1000) not null,
consumable_unit_fields text not null,
is_enabled boolean not null default true
); */

CREATE TABLE `consumable_unit_data` (
   `consumable_unit_data_id` int(11) NOT NULL AUTO_INCREMENT,
   `contract_number` varchar(255) COLLATE utf8_unicode_ci NOT NULL,
   `order_item_id` varchar(255) COLLATE utf8_unicode_ci NOT NULL,
   `consumable_unit_fields_data` text COLLATE utf8_unicode_ci NOT NULL,
   `created_date` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
   `modified_date` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
   `is_active` varchar(10) NOT NULL DEFAULT 'true',
   PRIMARY KEY (`consumable_unit_data_id`)
 ) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_unicode_ci;

---------------------------Service related changes : 30052018--------UAT DONE-------------------
CREATE TABLE `service_billing_cycle` (
  `billing_cycle_id` int(11) NOT NULL AUTO_INCREMENT,
  `contract_number` varchar(255) NOT NULL,
  `order_item_id` varchar(255) NOT NULL,
  `consignee_arx_id` varchar(100) NOT NULL,
  `consignee_post_id` varchar(100) NOT NULL,
  `billing_cycle_number` int(6) NOT NULL,
  `billing_cycle_start_date` datetime NOT NULL,
  `billing_cycle_end_date` datetime NOT NULL,
  `billing_frequency` varchar(50) NOT NULL,
  `billing_status` varchar(50) NOT NULL,
  `billing_cycle_seller_data` text,
  `billing_cycle_approved_data` text,
  `created_on` timestamp default current_timestamp,
  `last_updated_on` timestamp default current_timestamp on update current_timestamp,
  PRIMARY KEY (`billing_cycle_id`)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;
 
CREATE TABLE `service_aggregate_cycle` (
  `aggregate_cycle_id` int(11) NOT NULL AUTO_INCREMENT,
  `contract_number` varchar(255) NOT NULL,
  `order_item_id` varchar(255) NOT NULL,
  `consignee_arx_id` varchar(100) NOT NULL,
  `consignee_post_id` varchar(100) NOT NULL,
  `aggregate_cycle_number` int(6) NOT NULL,
  `aggregate_frequency_value` int(11) NOT NULL,
  `aggregate_frequency_unit` varchar(50) NOT NULL,
  `billing_cycle_id` int(11) NOT NULL,
  `aggregate_cycle_start_date` datetime NOT NULL,
  `aggregate_cycle_end_date` datetime NOT NULL,
  `aggregate_cycle_seller_data` text,
  `aggregate_cycle_approved_data` text,
  `wfStatus` varchar(255) DEFAULT NULL,
  `create_date` timestamp default current_timestamp,
  `last_updated_on` timestamp default current_timestamp on update current_timestamp,
  PRIMARY KEY (`aggregate_cycle_id`)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;

drop table if exists service_log;
CREATE TABLE `service_log` (
  `service_log_id` int(11) NOT NULL AUTO_INCREMENT,
  `shipment_number` varchar(255) COLLATE utf8_unicode_ci NOT NULL DEFAULT '-1',
  `invoice_number` varchar(255) COLLATE utf8_unicode_ci DEFAULT '-1',
  `order_item_id` varchar(255) COLLATE utf8_unicode_ci NOT NULL,
  `start_date` datetime DEFAULT NULL,
  `end_date` datetime DEFAULT NULL,
  `seller_entered_data` longtext COLLATE utf8_unicode_ci,
  `consignee_approved_data` longtext COLLATE utf8_unicode_ci,
  `submittedDate` datetime DEFAULT NULL,
  `approvedDate` datetime DEFAULT NULL,
  `isSubmitted` varchar(2) COLLATE utf8_unicode_ci DEFAULT NULL,
  `isApproved` varchar(2) COLLATE utf8_unicode_ci DEFAULT NULL,
  `isInvoiced` varchar(2) COLLATE utf8_unicode_ci DEFAULT NULL,
  `logTotalValue` decimal(23,2) DEFAULT NULL,
  `logTotalCurrency` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
  `logging_frequency_value` int(11) NOT NULL,
  `logging_frequency_unit` varchar(50) COLLATE utf8_unicode_ci NOT NULL,
  `aggregate_cycle_id` int(11) NOT NULL,
  `consumable_unit_id` varchar(255) COLLATE utf8_unicode_ci NOT NULL DEFAULT '-1',
  `wfStage` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
  `wfStatus` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
  `makerId` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
  `checkerId` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
  `createdOn` timestamp default current_timestamp,
  `lastUpdatedOn` timestamp default current_timestamp on update current_timestamp,
  PRIMARY KEY (`service_log_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_unicode_ci;

---------------------------Service related changes : 07062018-----------UAT DONE----------------
alter table `orderitem` add column technical_params text after rate_sheet;
alter table service_log add column contract_number varchar(255) not null after service_log_id;
alter table service_billing_cycle add column billing_frequency_value int(11) not null after billing_cycle_end_date;
alter table service_billing_cycle change column billing_frequency billing_frequency_unit varchar(50) not null;
---------------------------Service related changes : add consumable_unit_fields column in orderitem table : 14062018-----UAT DONE----------------------
alter table orderitem add column consumable_unit_fields text;
alter table consumable_unit_data  add column consignee_arx_id varchar(255) not null after order_item_id;
alter table consumable_unit_data  add column slot varchar(255) not null after consignee_arx_id;
alter table consumable_unit_data add column is_defined varchar(10) not null;
---------------------------Service related changes : add foreign keys : 19062018-----UAT DONE----------------------
alter table service_aggregate_cycle add foreign key (billing_cycle_id) references service_billing_cycle(billing_cycle_id);
alter table service_log add foreign key (aggregate_cycle_id) references service_aggregate_cycle(aggregate_cycle_id);
---------------------------Service related changes : add slot column in service_log table : 19062018-------UAT DONE--------------------
alter table service_log add column slot_id varchar(255) not null default '-1' after consumable_unit_id;
alter table service_log  add column consignee_arx_id varchar(255) not null after order_item_id;
---------------------------Service related changes : 20062018--------UAT DONE-------------------
alter table service_log drop column isSubmitted;
alter table service_log drop column isApproved;
alter table service_log drop column isInvoiced;
---------------------------Service related changes : 23062018-------UAT DONE--------------------
alter table service_log add column `is_delivered` varchar(10) not null default 'true';
alter table service_log add column `seller_comments` text after seller_entered_data;
alter table service_log add column `consignee_comments` text after consignee_approved_data;
---------------------------Service related changes : 25062018--------UAT DONE-----don't run this on production--------------
alter table orderitem modify column billing_frequency_value int(11) default 1;
alter table orderitem modify column billing_frequency_unit varchar(100) default 'month';
---------------------------Invoice edit related changes : 27062018--------SIT DONE-------------------
alter table shipmentNotification drop primary key;
---------------------------Payment related changes : 28062018 & 29062018--------SIT DONE-------------------
DELETE FROM `workflow_config` WHERE `WFStage`='OrderPlaced' AND `WFStatus`='OrderPlaced' AND `Project`='GEMOrder';
INSERT INTO `workflow_config` (`WFStage`, `WFStatus`, `Project`, `Rule`) VALUES ('OrderPlaced', 'OrderPlaced', 'GEMOrder', '{"StageCaption": "Order Placed","StatusCaption": "Order Placed","WFStage": "OrderPlaced","WFStatus": "OrderPlaced","Project": "GEMOrder","entryBean": [],"ruleType" : "script","exitBean": [],"Expression" : "if(entity.total.value > 3000000){return [\'OrderPlaced\',\'WaitingForSellerPayment\'];} if(entity.buying_mode == \'DA\' || entity.buying_mode == \'RA\' || entity.buying_mode == \'Tender\'){return [\'OrderAccepted\',\'OrderAccepted\'];}else {return [\'OrderPlaced\',\'WaitingForSellerConfirmation\']; }"}');

DELETE FROM `workflow_config` WHERE `WFStage`='OrderPlaced' AND `WFStatus`='WaitingForPaymentConfirmation' AND `Project`='GEMOrder';
INSERT INTO `workflow_config` (`WFStage`, `WFStatus`, `Project`, `Rule`) VALUES ('OrderPlaced', 'WaitingForPaymentConfirmation', 'GEMOrder', '{"StageCaption": "Order Placed","StatusCaption": "Waiting For Payment Confirmation","WFStage": "OrderPlaced","WFStatus": "WaitingForPaymentConfirmation","Project": "GEMOrder","entryBean": [],"ruleType" : "script","exitBean": [],"Expression" : "if(entity.wfAction == \'paymentSuccessful\'){return [\'OrderPlaced\',\'WaitingForSellerConfirmation\'];} if(entity.wfAction == \'paymentFailed\') {return [\'OrderPlaced\',\'WaitingForSellerPayment\']; }"}');

DELETE FROM `workflow_config` WHERE `WFStage`='OrderPlaced' AND `WFStatus`='WaitingForSellerConfirmation' AND `Project`='GEMOrder';
INSERT INTO `workflow_config` (`WFStage`, `WFStatus`, `Project`, `Rule`) VALUES ('OrderPlaced', 'WaitingForSellerConfirmation', 'GEMOrder', '{"StageCaption": "Order Placed","StatusCaption": "Waiting for seller confirmation","WFStage": "OrderPlaced","WFStatus": "WaitingForSellerConfirmation","Project": "GEMOrder","entryBean": [],"exitBean": [],"ruleType" : "script","Expression" : "if(entity.wfAction == \'acceptOrder\'){return [\'OrderAccepted\',\'OrderAccepted\'];}if(entity.wfAction == \'rejectOrder\') {return [\'OrderRejected\',\'OrderRejectedBySeller\'];}if(entity.wfAction == \'expireOrder\') {return [\'OrderPlaced\',\'OrderExpired\'];} if(entity.wfAction == \'cancelOrder\'){return [\'OrderCancelled\',\'OrderCancelled\']}"}');

DELETE FROM `workflow_config` WHERE `WFStage`='OrderPlaced' AND `WFStatus`='WaitingForSellerPayment' AND `Project`='GEMOrder';
INSERT INTO `workflow_config` (`WFStage`, `WFStatus`, `Project`, `Rule`) VALUES ('OrderPlaced', 'WaitingForSellerPayment', 'GEMOrder', '{"StageCaption": "Order Placed","StatusCaption": "Waiting For Payment","WFStage": "OrderPlaced","WFStatus": "WaitingForSellerPayment","Project": "GEMOrder","entryBean": [],"ruleType" : "script","exitBean": [],"Expression" : "if(entity.wfAction == \'paymentSuccessful\'){return [\'OrderPlaced\',\'WaitingForSellerConfirmation\'];} if(entity.wfAction == \'paymentPending\') {return [\'OrderPlaced\',\'WaitingForPaymentConfirmation\']; }"}');

insert into configproperties (`key`,value,isCached,isActive) values ('PAYMENT_GATEWAY_CLIENT_ID','Test231','Y','Y');
insert into configproperties (`key`,value,isCached,isActive) values ('PAYMENT_GATEWAY_CLIENT_TOKEN','asjdhjefefev12vr3213sd','Y','Y');
insert into configproperties (`key`,value,isCached,isActive) values ('PAYMENT_GATEWAY_URL','https://api.gemorion.org/payment_gateway','Y','Y');
insert into configproperties (`key`,value,isCached,isActive) values ('PAYMENT_GATEWAY_REDIRECT_URL','http://fulfilment.gemorion.org/fulfilment/paymentResponse.jsp','Y','Y');
insert into configproperties (`key`,value,isCached,isActive) values ('PAYMENT_GATEWAY_STATUSAPI_URL','http://api.gemorion.org/paymentstatus','Y','Y');
insert into configproperties (`key`,value,isCached,isActive) values ('GEM_BANK_ACCOUNT_NUMBER','071912345671','Y','Y');
insert into configproperties (`key`,value,isCached,isActive) values ('GEM_BANK_ACCOUNT_IFSC','ICIC0000719','Y','Y');
insert into configproperties (`key`,value,isCached,isActive) values ('GEM_BANK_ACCOUNT_NAME','GEM','Y','Y');
insert into configproperties (`key`,value,isCached,isActive) values ('GEM_PAYMENT_ENABLED','GEM','Y','Y');
insert into configproperties (`key`,value,isCached,isActive) values ('PAYMENT_ENABLED','YES','Y','Y');
insert into configproperties (`key`,value,isCached,isActive) values ('LOGGING_ENABLED','YES','Y','Y');

alter table `order` add payment_id varchar(255) DEFAULT "-1";
alter table `order` add payment_transaction_charges decimal(14,2) DEFAULT "0";
alter table `orderaudit` add payment_id varchar(255) DEFAULT "-1";
alter table `orderaudit` add payment_transaction_charges decimal(14,2) DEFAULT "0";

DROP TABLE IF EXISTS `ORDER_PAYMENT_TRANSACTION`;
CREATE TABLE `order_payment_transaction` (
  `PAYMENT_ID` varchar(255) NOT NULL,
  `BANK_TRANSACTION_ID` varchar(255) DEFAULT NULL,
  `BILL_NUMBER` varchar(255) DEFAULT NULL,
  `CONTRACT_NUMBER` varchar(255) DEFAULT NULL,
  `PAYMENT_GATEWAY_NAME` varchar(255) DEFAULT NULL,
  `REQUEST_DATE` datetime DEFAULT NULL,
  `BUYER_ID` varchar(255) DEFAULT NULL,
  `REQUEST_DATA` text,
  `RESPONSE` text,
  `PAYMENT_STATUS` varchar(255) DEFAULT NULL,
  `AMOUNT` decimal(14,2) DEFAULT NULL,
  `CGST` decimal(14,2) DEFAULT NULL,
  `SGST` decimal(14,2) DEFAULT NULL,
  `IGST` decimal(14,2) DEFAULT NULL,
  `CREATEDON` datetime DEFAULT NULL,
  `MODIFIEDON` datetime DEFAULT NULL,
  `TRANSACTION_DATE` datetime DEFAULT NULL,
  `cess` decimal(13,2) DEFAULT NULL,
  `verification_request_data` text,
  `verification_response_data` text,
  `verification_request_date` datetime DEFAULT NULL,
  `status_request_data` text,
  `status_response_data` text,
  `status_request_date` datetime DEFAULT NULL
);

DROP TABLE IF EXISTS `ORDER_PAYMENT_TRANSACTION_CHARGES_RULE`;
CREATE TABLE `order_payment_transaction_charges_rule` (
  `RULE_ID` int(10) NOT NULL AUTO_INCREMENT,
  `MIN_AMOUNT` decimal(23,2) DEFAULT "0",
  `MAX_AMOUNT` decimal(23,2) DEFAULT "0",
  `TRANSACTION_CHARGES_PERCENTAGE` decimal(10,4) DEFAULT "0",
  `CGST` decimal(23,4) DEFAULT "0",
  `SGST` decimal(23,4) DEFAULT "0",
  `IGST` decimal(23,4) DEFAULT "0",
  `offering_type` varchar(255) NOT NULL,
  `CESS` decimal(10,2) DEFAULT "0",
  PRIMARY KEY (`RULE_ID`)
);
		
INSERT INTO `order_payment_transaction_charges_rule` (`RULE_ID`, `MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`) VALUES
(1, 0.00, 1000000000.00, 0.0025, 0.0900, 0.0900, 0.0000, 'goods', 0.00),
(2, 0.00, 1000000000.00, 0.0025, 0.0900, 0.0900, 0.0000, 'services', 0.00);
---------------------------Service related changes : 30062018 : add version on order item level--------UAT DONE-------------------
alter table `order` add column version varchar(10) default '1.0';
alter table orderitem add column version varchar(10) default '1.0';
---------------------------Invoice edit related changes : 01072018 : add infiShipmentEditUrl in configproperties table--------UAT DONE-------------------
insert into configproperties (`key`,value,isCached,isActive) values ('infiShipmentEditUrl', 'http://admin-mkp-int-uat.gemorion.org/pvt/api/shipments/update_invoice.json','Y','Y');
---------------------------Service related changes : 07072018 : add service started flag on order item level
alter table orderitem add column isServiceStarted varchar(10) default 'N' after consumable_unit_fields;
---------------------------Order fail notification : 09072018 : add blindEmailSenderUrl in configproperties table---------------------------
insert into configproperties (`key`,value,isCached,isActive) values ('blindEmailSenderUrl', 'http://100.70.177.142:9080/notification/rest/notification/blind/send','Y','Y');
insert into configproperties (`key`,value,isCached,isActive) values ('GEM_PAYMENT_INVOICE_NUMBER', '0','Y','Y');

alter table shipmentnotification add column try_count int default 0;
alter table orderNotification add column try_count int default 0;
alter table order_payment_transaction add invoice_number varchar(255);

-----------------Rule for cancellation request by buyer-----------------------UAT DONE
alter table `order` add column cancellation_request_by_buyer_date datetime default null;
INSERT INTO `hubs_dev`.`workflow_config` (`WFStage`, `WFStatus`, `Project`, `Rule`) VALUES ('CancellationRequestedByBuyer', 'CancellationRequestedByBuyer', 'GEMOrder', '{\"StageCaption\":\"Cancellation Requested By Buyer\",\"StatusCaption\":\"Cancellation Requested By Buyer\",\"WFStage\":\"CancellationRequestedByBuyer\",\"WFStatus\":\"CancellationRequestedByBuyer\",\"Project\":\"GEMOrder\",\"entryBean\":[],\"exitBean\":[],\"ruleType\":\"script\",\"Expression\":\"if(entity.wfAction == \'cancellationRequestAcceptedBySeller\'){ return [\'OrderCancelled\',\'OrderCancelled\'];} else if(entity.wfAction == \'cancellationRequestRejectedBySeller\'){ return [\'OrderAccepted\',\'OrderAccepted\'];}\"}');
UPDATE `hubs_dev`.`workflow_config` SET `Rule`='{\"StageCaption\":\"Order Accepted\",\"StatusCaption\":\"Order Accepted\",\"WFStage\":\"OrderAccepted\",\"WFStatus\":\"OrderAccepted\",\"Project\":\"GEMOrder\",\"entryBean\":[{\"name\":\"OrderAccepted\",\"sync\":\"Y\"}],\"exitBean\":[],\"ruleType\":\"script\",\"Expression\":\"if(entity.wfAction == \'fullfillmentInProgress\'){return[\'FullfillmentInProgress\',\'FullfillmentInProgress\']; } if(entity.wfAction == \'cancelOrder\'){return [\'OrderCancelled\',\'OrderCancelled\']} if(entity.wfAction == \'buyerCancelRequest\'){return [\'CancellationRequestedByBuyer\',\'CancellationRequestedByBuyer\']}\"}' WHERE `WFStage`='OrderAccepted' and`WFStatus`='OrderAccepted' and`Project`='GEMOrder';
UPDATE `hubs_dev`.`workflow_config` SET `Rule`='{\"StageCaption\":\"Cancellation Requested By Buyer\",\"StatusCaption\":\"Cancellation Requested By Buyer\",\"WFStage\":\"CancellationRequestedByBuyer\",\"WFStatus\":\"CancellationRequestedByBuyer\",\"Project\":\"GEMOrder\",\"entryBean\":[],\"exitBean\":[],\"ruleType\":\"script\",\"Expression\":\"if(entity.wfAction == \'cancellationRequestAcceptedBySeller\'){ return [\'OrderCancelled\',\'OrderCancelled\'];} else if(entity.wfAction == \'cancellationRequestRejectedBySeller\'){ return [\'OrderAccepted\',\'OrderAccepted\'];} else if(entity.wfAction == \'cancelOrder\'){ return[OrderCancelled,OrderCancelled]}\"}' WHERE `WFStage`='CancellationRequestedByBuyer' and`WFStatus`='CancellationRequestedByBuyer' and`Project`='GEMOrder';
---------------------------buyer cancellation related changes : 25072018---------------------------UAT DONE
alter table `order` add column seller_response_on_cancellation_request varchar(500) default null;
---------------------------Service related changes : 26072018---------------------------UAT DONE
alter table consumable_unit_data add column wfStage varchar(255) not null;
alter table consumable_unit_data add column wfStatus varchar(255) not null;
---------------------------ePBG related changes : 30072018---------------------------UAT DONE
alter table seller add column order_transaction_ebg_enabled varchar(10) default 'No';
---------------------------service start date related changes---------------------------UAT DONE
alter table `order` add column service_start_date datetime default null;
---------------------------ePBG related changes : 30072018---------------------------UAT DONE
drop table if exists ot_challan_master;
create table ot_challan_master(
challan_number int(11) NOT NULL AUTO_INCREMENT,
organization_id varchar(255),
challan_status varchar(255),
generated_date datetime,
payment_date datetime,
bank_transaction_id varchar(255),
challan_amount decimal(14,2) DEFAULT "0",
challan_amount_without_tax decimal(14,2) DEFAULT "0",
challan_cgst decimal(14,2) DEFAULT "0",
challan_sgst decimal(14,2) DEFAULT "0",
challan_igst decimal(14,2) DEFAULT "0",
challan_cess decimal(14,2) DEFAULT "0",
created_date timestamp default current_timestamp,
modified_date timestamp default current_timestamp on update current_timestamp,
PRIMARY KEY (challan_number));

alter table order_payment_transaction add column challan_number int(11);

drop table if exists ot_ledger_master;
create table ot_ledger_master(
ledger_id int(11) NOT NULL AUTO_INCREMENT,
organization_id varchar(255) DEFAULT "0",
contract_number varchar(255) DEFAULT "0",
contract_amount decimal(14,2) DEFAULT "0",
transaction_type varchar(255),
transaction_charge decimal(14,2) DEFAULT "0",
transaction_charge_without_tax decimal(14,2) DEFAULT "0",
transaction_charge_cgst decimal(14,2) DEFAULT "0",
transaction_charge_sgst decimal(14,2) DEFAULT "0",
transaction_charge_igst decimal(14,2) DEFAULT "0",
transaction_charge_cess decimal(14,2) DEFAULT "0",
transaction_percentage_charge decimal(14,2) DEFAULT "0",
transaction_percentage_cgst decimal(14,2) DEFAULT "0",
transaction_percentage_sgst decimal(14,2) DEFAULT "0",
transaction_percentage_igst decimal(14,2) DEFAULT "0",
transaction_percentage_cess decimal(14,2) DEFAULT "0",
challan_number int(11),
seller_data text,
created_date timestamp default current_timestamp,
modified_date timestamp default current_timestamp on update current_timestamp,
PRIMARY KEY (ledger_id));

drop table if exists ot_seller_epbg_master;
create table ot_seller_epbg_master(
organization_id varchar(255),
epbg_reference_number varchar(255),
seller_name varchar(255),
epbg_total_limit decimal(14,2) DEFAULT "0",
epbg_status varchar(255),
epbg_initiated_date datetime,
epbg_approved_date datetime,
epbg_expired_date datetime,
is_active varchar(10),
created_date timestamp default current_timestamp,
modified_date timestamp default current_timestamp on update current_timestamp,
maker_id varchar(255),
epgb_data text,
PRIMARY KEY (organization_id, epbg_reference_number));

drop table if exists ot_ledger_rollup;
create table ot_ledger_rollup(
organization_id varchar(255),
epbg_total_limit decimal(14,2) DEFAULT "0",
net_debit_amount decimal(14,2) DEFAULT "0",
epbg_exausted_limit decimal(14,2) DEFAULT "0" comment 'epbg_total_limit - net_debit_amt',
current_challan_number int(11),
created_date timestamp default current_timestamp,
modified_date timestamp default current_timestamp on update current_timestamp,
PRIMARY KEY (organization_id));

insert into configproperties (`key`,value,isCached,isActive) values ('EPBG_PERCENTAGE', '80.00','Y','Y');
insert into configproperties (`key`,value,isCached,isActive) values ('EPBG_CLIENT_AUTH_TOKEN', 'wSG6xIBGbuKbTz4cemEFk','Y','Y');
insert into configproperties (`key`,value,isCached,isActive) values ('EPBG_CLIENT_PASS_KEY', 'gem-fullfilment','Y','Y');
insert into configproperties (`key`,value,isCached,isActive) values ('EPBG_REQUEST_EPBG_TRANSACTION_URL', 'http://bidplus.gemorion.org/bg_emd/RequestePBG_Transaction','Y','Y');
insert into configproperties (`key`,value,isCached,isActive) values ('EPBG_CALL_EPBG_TRANSACTION_STATUS_URL', 'http://bidplus.gemorion.org/bg_emd/CallePBG_Transaction_Status','Y','Y');
insert into configproperties (`key`,value,isCached,isActive) values ('EPBG_PDF_STORAGE_PATH', '/nfs_data/fulfilmentapi/epbg_pdf/','Y','Y');
insert into configproperties (`key`,value,isCached,isActive) values ('EPBG_CHALLAN_PDF_STORAGE_PATH', '/nfs_data/fulfilmentapi/epbg_challan_pdf/','Y','Y');
---------------------------add fulfilment required flag for logsheet : 30072018---------------------------UAT DONE
alter table orderitem add column is_fulfilment_required varchar(10) not null default 'false';
---------------------------------------------------------------------------------------------------------------------------------------
---------------------------07082018---------------------------Production Done----------------------------------------------------------
---------------------------------------------------------------------------------------------------------------------------------------
---------------------------logsheet related changes : 10082018---------------------------
alter table consumable_unit_data add column `is_approved` varchar(10) NOT NULL DEFAULT 'true' after is_active;
alter table service_log add column `sla_required` varchar(10) NOT NULL DEFAULT 'false' after is_delivered;
alter table service_log add column `sla_clause_id` varchar(255) DEFAULT null after sla_required;
alter table service_log add column `sla_instance` int(11) NOT NULL DEFAULT 0 after sla_clause_id;
alter table service_log add column `sla_amount` decimal(14,2) DEFAULT "0" after sla_instance;

drop table if exists service_sla_clause_master;
create table service_sla_clause_master(
sla_clause_id int(11) not null AUTO_INCREMENT,
sla_clause_name varchar(255) not null,
is_active varchar(10) not null default 'true',
created_date timestamp default current_timestamp,
modified_date timestamp default current_timestamp on update current_timestamp,
PRIMARY KEY (sla_clause_id),
UNIQUE KEY `sla_clause_name_UNIQUE` (sla_clause_name));

insert into service_sla_clause_master(sla_clause_name) values ('SLA Clause 1');
insert into service_sla_clause_master(sla_clause_name) values ('SLA Clause 2');
insert into service_sla_clause_master(sla_clause_name) values ('SLA Clause 3');
insert into service_sla_clause_master(sla_clause_name) values ('SLA Clause 4');
insert into service_sla_clause_master(sla_clause_name) values ('SLA Clause 5');
insert into service_sla_clause_master(sla_clause_name) values ('SLA Clause 6');

alter table orderitem change column technical_params technical_params longblob;
---------------------------13082018---------------------------Production Done----------------------------------------------------------


use fulfilment_prod;

create table `bid_epbg_transaction`(
transaction_id varchar(100),
contract_number varchar(250), 
bid_number  varchar(250), -- 
order_total_amount decimal(14,2) not null,
epbg_percentage_required decimal(3,2) not null,
epbg_amount decimal(14,2),
epbg_request_document_path text,
epbg_transaction_status varchar(100) not null default 'pending',
epbg_transaction_message varchar(500),
seller_details varchar(1000),
buyer_details varchar(1000),
issuer_bank_key varchar(100),
createdOn datetime default current_timestamp not null,
last_updated_on datetime default current_timestamp on update current_timestamp not null
);
truncate table by_issuer_bank
create table `bt_issuer_bank`(
issung_ref_number varchar(200),
issung_ref_status varchar(200),
contract_number varchar(200) primary key,
arx_seller_id varchar(200),
seller_organization_id varchar(200),
issuer_bank_name varchar(500),
issuer_bank_branch varchar(500),
issuer_bank_IFSC varchar(100),
issuer_bank_manager_name varchar(200),
issuer_bank_manager_email varchar(100),
epbg_document_path varchar(1000),
sfmc_documnet_path varchar(500)
);

alter table `order` add column is_bid_epbg_enable varchar(10) not null;

alter table `order` add column is_bidEpbg_issuer_Detail_filled varchar(10) default 'No'

insert into configproperties (`key`,`value`,isCached,isActive) values ('PAYMENT_NEW_CHECKSUM_ENABLED', 'No','Y','Y');
insert into configproperties (`key`,`value`,isCached,isActive) values ('FulfilmentBaseURL','https://fulfilment.gemorion.org/fulfilment/','Y','Y');

---------------------------service invoice related changes : 21092018---------------------------UAT DONE on 21092018-----------
alter table service_billing_cycle add column parent_shipment_id varchar(100) after billing_cycle_approved_data;
alter table service_billing_cycle add column seller_invoice_number varchar (500) after parent_shipment_id;
alter table service_billing_cycle add column gem_invoice_number varchar(100) after seller_invoice_number;
alter table service_billing_cycle add column invoice_date datetime after gem_invoice_number;
alter table service_billing_cycle add column account_details text after invoice_date;
alter table service_billing_cycle add column billing_address text  after account_details;
alter table service_billing_cycle add column shipment_at datetime after billing_address;
alter table service_billing_cycle add column shipping_address text after shipment_at;
alter table service_billing_cycle add column bill_amount_value decimal(14,2) after shipping_address;
alter table service_billing_cycle add column bill_amount_currency varchar(50) after bill_amount_value;
alter table service_billing_cycle add column crac_deduction_amount_value decimal(14,2) after bill_amount_currency;
alter table service_billing_cycle add column crac_deduction_amount_currency varchar(50) after crac_deduction_amount_value;
alter table service_billing_cycle add column sla_deduction_amount_value decimal(14,2)  after crac_deduction_amount_currency;
alter table service_billing_cycle add column sla_deduction_amount_currency varchar(50) after sla_deduction_amount_value;
alter table service_billing_cycle add column pro_rata_amount_value decimal(14,2) after sla_deduction_amount_currency;
alter table service_billing_cycle add column pro_rata_amount_currency varchar(50) after pro_rata_amount_value;
alter table service_billing_cycle add column pro_rata_CGST_value decimal(14,2) after pro_rata_amount_currency;
alter table service_billing_cycle add column pro_rata_CGST_currency varchar(30) after pro_rata_CGST_value;
alter table service_billing_cycle add column pro_rata_SGST_value decimal(14,2) after pro_rata_CGST_currency;
alter table service_billing_cycle add column pro_rata_SGST_currency varchar(30) after pro_rata_SGST_value;
alter table service_billing_cycle add column pro_rata_GST_value decimal(14,2) after pro_rata_SGST_currency;
alter table service_billing_cycle add column pro_rata_GST_currency varchar(30) after pro_rata_GST_value;
alter table service_billing_cycle add column pro_rata_CESS_value decimal(14,2) after pro_rata_GST_currency;
alter table service_billing_cycle add column pro_rata_CESS_currency varchar(30) after pro_rata_CESS_value;
alter table service_billing_cycle add column freight_charges_value decimal (14,2) after pro_rata_CESS_currency;
alter table service_billing_cycle add column freight_charges_currency varchar(30) after freight_charges_value;
alter table service_billing_cycle add column freight_charges_CGST_value decimal(14,2) after freight_charges_currency;
alter table service_billing_cycle add column freight_charges_CGST_currency varchar(30) after freight_charges_CGST_value;
alter table service_billing_cycle add column freight_charges_SGST_UGST_IGST_value decimal(14,2) after freight_charges_CGST_currency;
alter table service_billing_cycle add column freight_charges_SGST_UGST_IGST_currency varchar(30) after freight_charges_SGST_UGST_IGST_value;
alter table service_billing_cycle add column freight_charges_GST_value decimal(14,2) after freight_charges_SGST_UGST_IGST_currency;
alter table service_billing_cycle add column freight_charges_GST_currency varchar(30) after freight_charges_GST_value;
alter table service_billing_cycle add column freight_charges_CESS_value decimal(14,2) after freight_charges_GST_currency;
alter table service_billing_cycle add column freight_charges_CESS_currency varchar(30) after freight_charges_CESS_value;
alter table service_billing_cycle add column other_charges_value decimal(14,2) after freight_charges_CESS_currency;
alter table service_billing_cycle add column other_charges_currency varchar(30) after other_charges_value;
alter table service_billing_cycle add column other_charges_remark varchar(500)after other_charges_currency;
alter table service_billing_cycle add column wf_stage varchar(200) not null after other_charges_remark;
alter table service_billing_cycle add column wf_status varchar(200) not null after wf_stage;
alter table service_billing_cycle add column wf_action varchar(200) not null after wf_status;
alter table service_billing_cycle add column stage_caption varchar(200) not null after wf_action;
alter table service_billing_cycle add column status_caption varchar(200) not null after stage_caption;
alter table service_billing_cycle add column service_invoice_path text after invoice_date;
alter table service_log add column crac_deduction_amount decimal(14,2) DEFAULT "0" after sla_amount;
--
INSERT INTO `configproperties` (`key`, `value`) VALUES ('ServiceInvoiceFilePath', '/nfs_data/fulfilmentapi/serviceInvoice/');
INSERT INTO `configproperties` (`key`, `value`) VALUES ('ServiceInvoiceTemplatePath', '/u01/fulfilmentapi/invoice/template/ServiceInvoiceTemplate.html');

--
alter table `seller` add column is_exempted_from_transaction_charges varchar(10) not null default 'No';

--
alter table service_billing_cycle add column invoice_pdf_url text after other_charges_remark;
alter table service_billing_cycle add column gstin varchar(255) after gem_invoice_number;

drop table if exists service_invoice_notification;
CREATE TABLE `service_invoice_notification` (
   `service_invoice_notification_id` int(11) not null AUTO_INCREMENT,
   `billing_cycle_id` int(11) not null,
   `url` varchar(1000) DEFAULT NULL,
   `input` text,
   `output` text,
   `status` varchar(255) DEFAULT NULL,
   `action` varchar(50) DEFAULT NULL,
   `creation_time` datetime DEFAULT CURRENT_TIMESTAMP,
   `modification_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
   `try_count` int(11) DEFAULT '0',
   PRIMARY KEY (service_invoice_notification_id)
 ) ENGINE=InnoDB DEFAULT CHARSET=latin1;

ALTER TABLE service_invoice_notification ADD CONSTRAINT billing_cycle_id_action UNIQUE (billing_cycle_id,`action`);

drop table if exists service_invoice_notification_history;
CREATE TABLE `service_invoice_notification_history` (
   `service_invoice_notification_history_id` int(11) not null AUTO_INCREMENT,
   `billing_cycle_id` int(11) not null,
   `url` varchar(1000) DEFAULT NULL,
   `input` text,
   `output` text,
   `status` varchar(255) DEFAULT NULL,
   `action` varchar(50) DEFAULT NULL,
   `creation_time` datetime DEFAULT CURRENT_TIMESTAMP,
   `modification_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
   `try_count` int(11) DEFAULT '0',
   PRIMARY KEY (service_invoice_notification_history_id)
 ) ENGINE=InnoDB DEFAULT CHARSET=latin1;

ALTER TABLE service_invoice_notification_history ADD CONSTRAINT billing_cycle_id_action UNIQUE (billing_cycle_id,`action`);

---------------------------service invoice related changes : 27092018---------------------------UAT DONE on 27092018-----------

----Bueyr Ministry and office zone changes
alter table buyer add column buyer_office_zone varchar(255) default " ";
alter table buyer add column buyer_ministry varchar(255) default " ";
alter table buyer add column buyer_zone varchar(255) default " ";
---------------------------service invoice related changes : 09102018
alter table service_billing_cycle add column service_code varchar(255) after parent_shipment_id;

---------------------------PROD DONE on 09102018-----------
---------------------------buyer cancelltion related change---------------------------
INSERT INTO `configproperties` (`key`, `value`) VALUES ('BuyerCancelltionRequestAutoRejectionPeriodInDays', '5');
---------------------------OTP related changes : 15102018---------------------------
INSERT INTO `configproperties` (`key`, `value`) VALUES ('ArxGenerateOTP', 'http://100.70.177.140:8430/ARXAL/rest/ArmorSOAServices/GenerateOTP');
INSERT INTO `configproperties` (`key`, `value`) VALUES ('ArxValidateOTP', 'http://100.70.177.140:8430/ARXAL/rest/ArmorSOAServices/ValidateOTP');
drop table if exists otp_notification;
CREATE TABLE `otp_notification` (
   `otp_notification_id` int(11) not null AUTO_INCREMENT,
   `otp_reference` varchar(255) not NULL,
   `input` text,
   `output` text,
   `url` varchar(1000) DEFAULT NULL,
   `action` varchar(50) DEFAULT NULL,
   `creation_time` datetime DEFAULT CURRENT_TIMESTAMP,
   `modification_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
   PRIMARY KEY (otp_notification_id)
 ) ENGINE=InnoDB DEFAULT CHARSET=latin1;

---------------------------add SELLER_ADDRESS in transaction chareges---------------------------
alter table order_payment_transaction add SELLER_ADDRESS text;
update order_payment_transaction set SELLER_ADDRESS ="-1";
---------------------------PROD DONE on 25102018-----------
---------------------------GEMFMT-623 : Exempt the Transaction charges for Commission based Services---------------------------
alter table orderitem add column product_category_id varchar(255) default '-1';
---------------------------PROD DONE on 01112018-----------
--Post contract management -------------------
alter table `order` add column `amended_purchase_number` varchar(50) not null default '-1';
-- Other then that have to add rule also using UI.
---------------------------GEMFMT-324 : EBG - Phase 2 for transaction charges - Generation of Challans : 13122018--------------------------- 
INSERT INTO `gem_fulfilment`.`configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('EPBG_CHALLAN_TEMPLATE_PATH', '/u01/fulfilmentapi/invoice/template/EpbgChallanTemplate.html', 'Y', 'Y');
INSERT INTO `gem_fulfilment`.`configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('EPBG_CHALLAN_STORAGE_PATH', '/nfs_data/fulfilmentapi/epbg_challan_pdf/', 'Y', 'Y');
alter table ot_seller_epbg_master add column epbg_document_path varchar(1000) after epbg_status;
alter table ot_challan_master add column epbg_challan_document_path varchar(1000) after challan_status;
alter table ot_challan_master add column gem_challan_number varchar(100) after epbg_challan_document_path;
insert into configproperties (`key`,value,isCached,isActive) values ('GEM_EPBG_CHALLAN_NUMBER', '0','Y','Y');

alter table ot_seller_epbg_master add column request_data text after epgb_data;
alter table ot_seller_epbg_master add column response_data longblob after request_data;
alter table ot_seller_epbg_master add column verification_request_data text after response_data;
alter table ot_seller_epbg_master add column verification_response_data text after verification_request_data;
alter table ot_seller_epbg_master add column verification_request_date datetime after verification_response_data;
alter table ot_ledger_rollup add column created_date timestamp default current_timestamp;
alter table ot_ledger_rollup add column modified_date timestamp default current_timestamp on update current_timestamp;
---------------------------UAT DONE on 13122018-----------
---------------------------PCM related changes : original_contract_url : 20122018---------------------------
alter table `order` add column original_contract_url varchar(2000) not null default '-1' after amended_purchase_number;
---------------------------UAT DONE on 20122018-----------
alter table orderitem change column rate_sheet rate_sheet longtext;
---------------------------UAT and PROD DONE on 24122018-----------
---------------------------GEMFMT-686 : Create a standalone Utility to generate Transaction charges Invoice for Offline Payments : 07012019-----------
alter table ot_challan_master drop column payment_date;
alter table ot_challan_master drop column bank_transaction_id;
alter table ot_challan_master drop column challan_amount_without_tax;
alter table ot_challan_master drop column challan_cgst;
alter table ot_challan_master drop column challan_sgst;
alter table ot_challan_master drop column challan_igst;
alter table ot_challan_master drop column challan_cess;
alter table ot_challan_master drop column created_date;
alter table ot_challan_master drop column modified_date;
alter table ot_challan_master add payment_id varchar(255) DEFAULT "-1" after generated_date;
alter table ot_challan_master add column `wfStage` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL;
alter table ot_challan_master add column `wfStatus` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL;
alter table ot_challan_master add column `wfAction` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL;
alter table ot_challan_master add column `stageCaption` varchar(500) COLLATE utf8_unicode_ci DEFAULT NULL;
alter table ot_challan_master add column `statusCaption` varchar(500) COLLATE utf8_unicode_ci DEFAULT NULL;
alter table ot_challan_master add column `project` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL;
alter table ot_challan_master add column `comments` varchar(300) COLLATE utf8_unicode_ci DEFAULT NULL;
alter table ot_challan_master add column `createOn` timestamp default current_timestamp;
alter table ot_challan_master add column `lastUpdatedOn` timestamp default current_timestamp on update current_timestamp;
alter table ot_challan_master add column `makerId` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL;
alter table ot_challan_master add column `checkerId` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL;

CREATE TABLE `ot_payment_transaction` (
`payment_id` varchar(255) COLLATE utf8_unicode_ci NOT NULL,
`challan_number` int(11) DEFAULT NULL,
`buyer_id` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`bank_transaction_id` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`bill_number` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`payment_gateway_name` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`amount` decimal(14,2) DEFAULT '0.00',
`amount_without_tax` decimal(14,2) DEFAULT '0.00',
`percentage_charge` decimal(14,4) DEFAULT '0.0000',
`cgst` decimal(14,2) DEFAULT '0.00',
`percentage_cgst` decimal(14,4) DEFAULT '0.0000',
`sgst` decimal(14,2) DEFAULT '0.00',
`percentage_sgst` decimal(14,4) DEFAULT '0.0000',
`igst` decimal(14,2) DEFAULT '0.00',
`percentage_igst` decimal(14,4) DEFAULT '0.0000',
`cess` decimal(13,2) DEFAULT '0.00',
`percentage_cess` decimal(14,4) DEFAULT '0.0000',
`request_date` datetime DEFAULT NULL,
`request_data` text COLLATE utf8_unicode_ci,
`response_data` text COLLATE utf8_unicode_ci,
`verification_request_date` datetime DEFAULT NULL,
`verification_request_data` text COLLATE utf8_unicode_ci,
`verification_response_data` text COLLATE utf8_unicode_ci,
`status_request_date` datetime DEFAULT NULL,
`status_request_data` text COLLATE utf8_unicode_ci,
`status_response_data` text COLLATE utf8_unicode_ci,
`transaction_date` datetime DEFAULT NULL,
`transaction_status` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`payment_status` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`invoice_number` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`seller_address` text COLLATE utf8_unicode_ci,
`createdOn` timestamp default current_timestamp,
`lastUpdatedOn` timestamp default current_timestamp on update current_timestamp,
PRIMARY KEY (`payment_id`)) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_unicode_ci;
---------------------------UAT DONE on 07012019-----------
------------------------Addition of shipment doc path and shipment doc name in shipment table------------UAT DONE : 16012019-------------------------
alter table shipment add column seller_invoice_document_path text;
alter table shipment add column seller_shipment_invoice_doc_name text; 
------------------------GEMFMT-692 : Product Invoice GST bifurcation------------UAT DONE : 16012019-------------------------
alter table shipmentitem add column b_sgst decimal(14,2) default -1 after SGST;
alter table shipmentitem add column b_igst decimal(14,2) default -1 after b_sgst;
alter table shipmentitem add column b_utgst decimal(14,2) default -1 after b_igst;
alter table shipmentitem add column freight_sgst decimal(14,2) default -1 after freight_SGST_UGST_IGST;
alter table shipmentitem add column freight_igst decimal(14,2) default -1 after freight_sgst;
alter table shipmentitem add column freight_utgst decimal(14,2) default -1 after freight_igst;
------------------------GEMFMT-705 : Service Invoice Minimum Wage related changes------------UAT DONE : 16012019-------------------------
alter table service_billing_cycle add column isMinWageRequired varchar(10) default 'N' after other_charges_remark;
alter table service_billing_cycle add column min_wage text after isMinWageRequired;
insert into configproperties (`key`,value,isCached,isActive) values ('MIN_WAGE_REQUIRED_PRODUCT_CATEGORIES', 'home_huma,home_se74317522,home_se81018762,home_tech','Y','Y');
------------------------GEMFMT-692 : Service Invoice GST bifurcation : ------------UAT DONE : 16012019-------------------------
alter table service_billing_cycle add column pro_rata_UTGST_value decimal(14,2) after pro_rata_SGST_currency;
alter table service_billing_cycle add column pro_rata_UTGST_currency varchar(30) after pro_rata_UTGST_value;
alter table service_billing_cycle add column pro_rata_IGST_value decimal(14,2) after pro_rata_UTGST_currency;
alter table service_billing_cycle add column pro_rata_IGST_currency varchar(30) after pro_rata_IGST_value;
alter table service_billing_cycle add column freight_charges_SGST_value decimal(14,2) after freight_charges_CGST_currency;
alter table service_billing_cycle add column freight_charges_SGST_currency varchar(30) after freight_charges_SGST_value;
alter table service_billing_cycle add column freight_charges_UTGST_value decimal(14,2) after freight_charges_SGST_currency;
alter table service_billing_cycle add column freight_charges_UTGST_currency varchar(30) after freight_charges_UTGST_value;
alter table service_billing_cycle add column freight_charges_IGST_value decimal(14,2) after freight_charges_UTGST_currency;
alter table service_billing_cycle add column freight_charges_IGST_currency varchar(30) after freight_charges_IGST_value;
alter table service_billing_cycle drop column freight_charges_SGST_UGST_IGST_value;
alter table service_billing_cycle drop column freight_charges_SGST_UGST_IGST_currency;
---------------------------05022019---------------------------Production Done----------------------------------------------------------
------------------------GEMFMT-788 and GEMFMT-789 : buyer rating related changes : ------------UAT DONE : 11022019-------------------------
alter table buyer add column crac_70_status varchar(10) default '-1' comment '0-RED, 1-ORANGE, 2-GREEN';
alter table buyer add column crac_70_count varchar(10) default '-1';
------------------------GEMIM-733 : Performance improvement for Notification : ------------UAT and PROD DONE : 16022019-------------------------
alter table OD_PENDING_MAIL add index(OD_RETRY_CNT);
alter table OD_UNDELIVERED_ALERTS  add index(SMS_RETRY_COUNT);
------------------------GEMFMT-801 : API changes for Start up changes : ------------UAT and PROD DONE : 18022019-------------------------
CREATE TABLE `startup_runway` (
`startup_runway_id` int(11) NOT NULL AUTO_INCREMENT,
`arx_seller_id` varchar(255) COLLATE utf8_unicode_ci NOT NULL,
`dippRegistrationNumber` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`dateOfIncorporation` datetime DEFAULT NULL,
`nameOfStartup` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`typeOfEntity` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`classOfEntity` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`isSubsidiary` varchar(10) COLLATE utf8_unicode_ci DEFAULT NULL,
`productNameAndDescription` text COLLATE utf8_unicode_ci,
`functionalUtility` text COLLATE utf8_unicode_ci,
`productUniqueness` text COLLATE utf8_unicode_ci,
`productDemonstrationUrl` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`isMakeInIndia` varchar(10) COLLATE utf8_unicode_ci DEFAULT NULL,
`similarProduct` text COLLATE utf8_unicode_ci,
`existingProduct` text COLLATE utf8_unicode_ci,
`technicalSpecificationDocPath` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`unitValueOfProduct` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`sector` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`industry` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`categories` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`firstAlignedMinistry` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`secondAlignedMinistry` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`thirdAlignedMinistry` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`teamStrength` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`coreTeamMembers` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`nameAndDesignationOfAuthorizedRepresentative` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`emailId` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`presentStageOfStartup` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`intellectualPropertyRights` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`awards` text COLLATE utf8_unicode_ci,
`journalPublications` text COLLATE utf8_unicode_ci,
`publicTalks` text COLLATE utf8_unicode_ci,
`createdOn` timestamp default current_timestamp,
`lastUpdatedOn` timestamp default current_timestamp on update current_timestamp,
PRIMARY KEY (`arx_seller_id`),
KEY `startup_runway_id` (`startup_runway_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_unicode_ci;
----------------------------------------GEMFMT-799 ----------------UAT and PROD DONE : 26022019-------------------------
alter table seller add column is_msme_verified varchar(10) not null default 'N';
alter table seller add column is_startup_verified varchar(10) not null default 'N';
alter table buyer add column buyer_designation varchar(255) after buyer_ministry;
------------------------GEMFMT-820 : Generate epBG invoice for off line payment-------------UAT and PROD DONE : 26022019-------------------------
alter table ot_ledger_master modify column transaction_percentage_charge decimal(14,4) default '0.0000';
alter table ot_ledger_master modify column transaction_percentage_cgst decimal(14,4) default '0.0000';
alter table ot_ledger_master modify column transaction_percentage_sgst decimal(14,4) default '0.0000';
alter table ot_ledger_master modify column transaction_percentage_igst decimal(14,4) default '0.0000';
alter table ot_ledger_master modify column transaction_percentage_cess decimal(14,4) default '0.0000';
------------------------GEMFMT-836 : -------------UAT and PROD DONE : 08032019-------------------------
alter table startup_runway add column isFreeTrial varchar(10) COLLATE utf8_unicode_ci DEFAULT NULL after publicTalks;
------------------------GEMFMT-841 : -------------UAT DONE : 12032019 and PROD DONE : 18032019-------------------------
alter table startup_runway add column isApproved varchar(10) not null DEFAULT 'N' after isFreeTrial;
------------------------GEMFMT-837 : -------------UAT DONE : 14032019 and PROD DONE : 18032019-------------------------
create table `query_details` (
`query_details_id` int(11) NOT NULL AUTO_INCREMENT,
`query_id` int(11) NOT NULL,
`auth_token` varchar(255) NOT NULL,
`query` text,
`query_params` text,
`query_consumers` varchar(100) not null,
`isActive` varchar(10) not null DEFAULT 'Y',
`createdOn` timestamp default current_timestamp,
`lastUpdatedOn` timestamp default current_timestamp on update current_timestamp,
PRIMARY KEY (`query_details_id`)
) ENGINE=InnoDB;

INSERT INTO `query_details` (`query_id`, `auth_token`, `query`, `query_params`, `query_consumers`, `isActive`) VALUES ('1001', 'd89f3a35931c386956c1a402a8e09941', 'select * from startup_runway', '[{\"columnName\":\"isApproved\",\"isMandatory\":\"N\"},{\"columnName\":\"startup_runway_id\",\"isMandatory\":\"N\"}]', 'ADMIN', 'Y');

------------------------GEMFMT-857 : -------------UAT DONE and PROD DONE : 26032019-------------------------
alter table service_billing_cycle modify consignee_post_id varchar(500) not null;
alter table service_aggregate_cycle modify consignee_post_id varchar(500) not null;
------------------------GEMFMT-862 / GEMOMSUP-14 : -------------UAT DONE : ----10042019-------------------------
alter table startup_runway change column productNameAndDescription productName text COLLATE utf8_unicode_ci;
alter table startup_runway add column productDescription text COLLATE utf8_unicode_ci after productName;
alter table startup_runway add column productImagePath varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL after technicalSpecificationDocPath;
------------------------FMT_AUTH_TOKEN------------------------
-- 7463b761d4c084a33acef6a8f708d669 - 'GEM-FMT-UAT-2019'
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('FMT_AUTH_TOKEN', '7463b761d4c084a33acef6a8f708d669', 'Y', 'Y');
-- 4bc7ec654d569808b1cf035183781dbb - 'GEM-FMT-PROD-2019'
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('FMT_AUTH_TOKEN', '4bc7ec654d569808b1cf035183781dbb', 'Y', 'Y');
------------------------GEMFMT-880 : Business Cockpit - Premium Plan------------------------PROD DONE : 22052019-------------------------
CREATE TABLE `oem_payment_transaction` (
`payment_id` varchar(255) COLLATE utf8_unicode_ci NOT NULL,
`oem_subscription_details_id` int(11) DEFAULT NULL,
`buyer_id` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`bank_transaction_id` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`bill_number` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`payment_gateway_name` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`amount` decimal(14,2) DEFAULT '0.00',
`amount_without_tax` decimal(14,2) DEFAULT '0.00',
`percentage_charge` decimal(14,4) DEFAULT '0.0000',
`cgst` decimal(14,2) DEFAULT '0.00',
`percentage_cgst` decimal(14,4) DEFAULT '0.0000',
`sgst` decimal(14,2) DEFAULT '0.00',
`percentage_sgst` decimal(14,4) DEFAULT '0.0000',
`igst` decimal(14,2) DEFAULT '0.00',
`percentage_igst` decimal(14,4) DEFAULT '0.0000',
`cess` decimal(13,2) DEFAULT '0.00',
`percentage_cess` decimal(14,4) DEFAULT '0.0000',
`request_date` datetime DEFAULT NULL,
`request_data` text COLLATE utf8_unicode_ci,
`response` text COLLATE utf8_unicode_ci,
`verification_request_date` datetime DEFAULT NULL,
`verification_request_data` text COLLATE utf8_unicode_ci,
`verification_response_data` text COLLATE utf8_unicode_ci,
`status_request_date` datetime DEFAULT NULL,
`status_request_data` text COLLATE utf8_unicode_ci,
`status_response_data` text COLLATE utf8_unicode_ci,
`transaction_date` datetime DEFAULT NULL,
`transaction_status` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`payment_status` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`invoice_number` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`seller_address` text COLLATE utf8_unicode_ci,
`createdOn` timestamp default current_timestamp,
`lastUpdatedOn` timestamp default current_timestamp on update current_timestamp,
PRIMARY KEY (`payment_id`)) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_unicode_ci;

create table `oem_subscription_details` (
`oem_subscription_details_id` int(11) NOT NULL AUTO_INCREMENT,
`arx_seller_id` varchar(255) COLLATE utf8_unicode_ci NOT NULL,
`subscription_type` varchar(255) COLLATE utf8_unicode_ci NOT NULL,
`subscription_categories` text,
`subscription_amount` decimal(14,2) DEFAULT '0.00' not null,
`subscription_start_date` datetime not null,
`subscription_end_date` datetime not null,
`isActive` varchar(10) not null DEFAULT 'Y',
`payment_id` varchar(255) DEFAULT '-1',
`transaction_charges` decimal(14,2) DEFAULT '0.00' not null,
`wfStage` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`wfStatus` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`wfAction` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`stageCaption` varchar(500) COLLATE utf8_unicode_ci DEFAULT NULL,
`statusCaption` varchar(500) COLLATE utf8_unicode_ci DEFAULT NULL,
`project` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`comments` varchar(300) COLLATE utf8_unicode_ci DEFAULT NULL,
`createOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
`lastUpdatedOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
`makerId` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
`checkerId` varchar(255) COLLATE utf8_unicode_ci DEFAULT NULL,
PRIMARY KEY (`oem_subscription_details_id`)
) ENGINE=InnoDB;

------------------------GEMPRODSUP-9114 : Service Invoice - Billing Cycle Not Found error------------------------PROD DONE
alter table service_billing_cycle add column `isNextCreated` varchar(10) DEFAULT NULL after status_caption;
alter table service_aggregate_cycle add column `isNextCreated` varchar(10) DEFAULT NULL after wfStatus;
alter table service_log add column `isNextCreated` varchar(10) DEFAULT NULL after crac_deduction_amount;
alter table service_billing_cycle  add index(isNextCreated);
alter table service_aggregate_cycle  add index(isNextCreated);
alter table service_log  add index(isNextCreated);

------------------------GEMOMSUP-178 : Startup Runway - Form Level changes II------------------------PROD DONE : 27062019-------------------------
ALTER TABLE startup_runway ADD COLUMN startUpSiteUrl VARCHAR(255) AFTER isFreeTrial;

------------------------GEMFMT-852 : Online Payment enabling for EBG transaction Charges----------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('EPBG_QUARTER_START_DATE', '2018-04-01', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('EPBG_QUARTER_END_DATE', '2018-06-30', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('EPBG_TC_PERCENTAGE', '0.0050', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('EPBG_MIN_LIMIT', '500000.00', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('EPBG_MAX_PERCENTAGE', '95.00', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('EPBG_CHALLAN_PAYMENT_DUE_DAYS', '21', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('GEM_GST_PERCENTAGE', '0.18', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('EPBG_PAYMENT_GATEWAY_CLIENT_ID', 'GEM-Intellect', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('EPBG_PAYMENT_GATEWAY_CLIENT_TOKEN', '6um4tP1DFMoM7eR5rL6NkW8zMrcxbkcS', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('EPBG_PAYMENT_GATEWAY_REDIRECT_URL', 'http://fulfilment.gemorion.org/fulfilment/epbgChallanPaymentResponse.jsp', 'Y', 'Y');

alter table ot_challan_master add transaction_charges decimal(14,2) DEFAULT "0" after payment_id;
alter table ot_challan_master add payment_due_date datetime after generated_date;
alter table ot_challan_master add column challan_amount_without_tax decimal(14,2) DEFAULT "0" after transaction_charges;

alter table startup_runway modify `industry` varchar(1000);

------------------------GEMFMT-1006 : Invoice changes for the GSTIN of the vendor------------------------ 
alter table shipment add vendor_gstin_status varchar(30) after seller_shipment_invoice_doc_name;

------------------------GEMPRODSUP-9858 : Market-Seller Address Exceed 500 Chars------------------------
alter table seller modify seller_address varchar(1000);

------------------------done on prodcution : 01102019------------------------

------------------------GEMMP-1697 : Market - Order Cancellation Enhancement - Cancellation after Invoice generations------------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('BuyerCancellationDaysRequiredAfterMaxExpectedDeliveryDate', '15', 'Y', 'Y');

------------------------done on prodcution : 10102019------------------------

------------------------GEMMP-2770 : Decimal Handling - Invoice Generation----------------------
alter table orderitem add column is_decimal_qty_enabled varchar(10) DEFAULT 'N' after product_category_id;
alter table orderitem modify dispatchedQty decimal(14,3) DEFAULT '0.000';
alter table orderitem modify acceptedQty decimal(14,3) DEFAULT '0.000';
alter table orderitem modify rejectedQty decimal(14,3) DEFAULT '0.000';
alter table orderitem modify receivedQty decimal(14,3) DEFAULT '0.000';

alter table shipmentitem modify quantity decimal(14,3) DEFAULT '0.000';
alter table shipmentitem modify dispatchedQty decimal(14,3) DEFAULT '0.000';
alter table shipmentitem modify receivedQty decimal(14,3) DEFAULT '0.000';
alter table shipmentitem modify acceptedQty decimal(14,3) DEFAULT '0.000';
alter table shipmentitem modify rejectedQty decimal(14,3) DEFAULT '0.000';

------------------------done on prodcution : 15102019------------------------

------------------------GEMMP-2027 : Services - Buyer to have an option to Cancel Service before Contract Start Date----------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('BuyerCancelltionRequestAutoRejectionPeriodInDaysForServiceOrder', '3', 'Y', 'Y');

------------------------GEMFMT-997 : Implementation of Feedback form(VoC) in Fulfillment module 
alter table query_details add column additional_params text after query_params;
alter table query_details add column ds_name varchar(100) NOT NULL after query_consumers;

UPDATE `query_details` SET `ds_name`='FULFILMENT_DS' WHERE `query_details_id`='1';
UPDATE `query_details` SET `query_params`='[{\"columnName\":\"isApproved\",\"isMandatory\":\"Y\",\"alias\":\"isApproved\"},{\"columnName\":\"startup_runway_id\",\"isMandatory\":\"N\",\"alias\":\"startup_runway_id\"}]' WHERE `query_details_id`='1';

------------------------done on prodcution : 11112019------------------------

------------------------GEMFMT-989 : Adding validation for Freight Charges during Invoice generation----------------------
ALTER TABLE `order` ADD COLUMN `freightChargeslimitValue` DECIMAL(14,2) DEFAULT '0.00' AFTER totalCurrency;
ALTER TABLE `order` ADD COLUMN `freightChargeslimitCurrency` VARCHAR(10) DEFAULT 'INR' AFTER freightChargeslimitValue;

------------------------GEMAP-1330 : Weekly/Daily Pre-Contract Incident Management Report------------------------
INSERT INTO `query_details` (`query_details_id`, `query_id`, `auth_token`, `query`, `query_params`, `additional_params`, `query_consumers`, `ds_name`, `isActive`) VALUES (2, 1002, '9103c8c82514f39d8360c7430c4ee557', 'select contract_number, wfStage, wfStatus from `order`', '[{"columnName":"contract_number","isMandatory":"Y","alias":"contract_number"}]', NULL, 'BID', 'DS_FULFILMENT', 'Y');
INSERT INTO `query_details` (`query_details_id`, `query_id`, `auth_token`, `query`, `query_params`, `additional_params`, `query_consumers`, `ds_name`, `isActive`) VALUES (3, 1003, 'f5dffc111454b227fbcdf36178dfe6ac', 'select case when count(1) > 0 then \'true\' else \'false\' end as `is_feedback_submitted` from voc_user_feedback_details vufd inner join voc_event_question_detail veqd on vufd.q_id = veqd.question_id', '[{"columnName":"arx_id","isMandatory":"Y","alias":"vufd.arx_id"},{"columnName":"event_id","isMandatory":"Y","alias":"veqd.event_id"}]', 'and date(vufd.created_at) = curdate()', 'ALL', 'DS_BI_DASHBOARD', 'Y');
INSERT INTO `query_details` (`query_details_id`, `query_id`, `auth_token`, `query`, `query_params`, `additional_params`, `query_consumers`, `ds_name`, `isActive`) VALUES (4, 1004, 'd783823cc6284b929c2cd8df2167d212', 'select `status` as \'incident_status\', count(`status`) as \'status_wise_count\' from incident_master', NULL, 'where INCIDENT_FOR = \'catalog\' and incident_date < curdate() group by `status`', 'ADMIN', 'DS_FULFILMENT', 'Y');

------------------------done on prodcution : 28112019------------------------

------------------------GEMFMT-1063 : "Seller Invoice Number" & "Seller Invoice Date" shall be replaced with "Seller Tax Invoice Number" & "Seller Tax Invoice Date"------------------------
UPDATE `form_item_definition` SET `PLAIN_LBL`='Seller Tax Invoice Number' WHERE  `FORM_ID`='INVOICE_CREATION_FORM' AND `ITEM_ID`='SELL_INVOICE_NO' AND `PARENT_ID`='PANEL_ITEM566';
UPDATE `form_item_definition` SET `PLAIN_LBL`='Seller Tax Invoice Date' WHERE  `FORM_ID`='INVOICE_CREATION_FORM' AND `ITEM_ID`='INVOICE_DATE' AND `PARENT_ID`='PANEL_ITEM566';

------------------------GEMFMT-1034 : TReDS integration: Fullfilment: Taking Sellers Consent and Invoice chnages------------------------
ALTER TABLE `order` ADD COLUMN is_treds_eligible VARCHAR(20) DEFAULT 'false';
ALTER TABLE `shipment` ADD COLUMN treds_seller_eligible VARCHAR(20) DEFAULT 'false';

------------------------done on prodcution : 13022020------------------------

------------------------GEMFMT-1086 : Reduce Order Acceptance time from 5 days to 3 days------------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('orderExpirePeriodAfterSpecificDate', '72 HOUR', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('cancelOrderDate', '2020-03-05', 'Y', 'Y');
INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `SORT_COL_ID`, `FILTER_COL_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `SORT_POSITION`, `SORT_ORDER`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `X_SERIES_IND`, `Y_SERIES_IND`, `DATA_SERIES_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `LINKED_SOURCE_AMT`, `LINKED_SOURCE_CCY`, `LOOKUP_FILTER_EXTPARAMS`, `PARENT_COLUMN_ID`, `PRIMARY_IND`, `SECONDARY_1`, `SECONDARY_2`, `SUMMARY_TYPE`, `APPEND_CURRENCY_MODE`, `LINKED_DATA_SERIES`, `CUSTOM_TOOLTEXT`, `CHANNEL_ID`, `PRIORITY`, `TEMPLATE_ID`, `COL_WIDTH_IN_PERCENTAGE`) VALUES ('ORDERS_VIEW2', 'remainingExpireDuration', NULL, NULL, 'remainingExpireDuration', 31, 'N', 'N', 'Y', NULL, NULL, 'string', 'N', 'N', 'N', 'NONE', 0, 'N', 'N', 'N', NULL, NULL, NULL, 'N', 'N', NULL, NULL, NULL, NULL, 'N', 'N', NULL, NULL, 'NONE', NULL, NULL, 'A', NULL, 'NONE', NULL);

------------------------done on prodcution : 04032020------------------------

------------------------GEMMP-3348 : Notification related to order fulfillment-NRLM users------------------------
ALTER TABLE seller ADD COLUMN secondary_seller_details TEXT;

------------------------done on prodcution : 11032020------------------------

------------------------GEMOMSUP-1205 : Add index for notification related tables----------------------
alter table od_pending_mail add index(OD_TO_ID (255));
alter table od_pending_mail add index(OD_DATE);
alter table od_pending_mail add index(EVENT_ID);

alter table od_pending_mail_hb add index(OD_TO_ID (255));
alter table od_pending_mail_hb add index(OD_DATE);
alter table od_pending_mail_hb add index(EVENT_ID);

alter table od_undelivered_alerts add index(OD_MOBILE_NO);
alter table od_undelivered_alerts add index(RECEIVED_DATE);
alter table od_undelivered_alerts add index(EVENT_ID);

alter table od_undelivered_alerts_hb add index(OD_MOBILE_NO);
alter table od_undelivered_alerts_hb add index(RECEIVED_DATE);
alter table od_undelivered_alerts_hb add index(EVENT_ID);

------------------------GEMOMSUP-1507 : last modifiled column to be created in notification------------------------
alter table od_undelivered_alerts modify `LAST_RETRY_DATE` datetime;
alter table od_undelivered_alerts_hb modify `LAST_RETRY_DATE` datetime;

------------------------GEMPRODSUP-10406 : CRAC Not Updated, 2014898------------------------
alter table shipmentitem modify inspection_cert_no varchar(255);
alter table shipmentitem modify agency_name varchar(255);
alter table shipmentitemaudit modify agency_name varchar(255);

------------------------GEMFMT-967 : Post Contract - Quantity Increase by Buyer----------------------
ALTER TABLE `order` ADD COLUMN amendment_type VARCHAR(255) DEFAULT '-1' AFTER `is_amended`;

------------------------done on prodcution : 18032020------------------------

------------------------GEMFMT-1068 : Invoice format changes as per Railways recommendation------------------------
ALTER TABLE `consignee` ADD COLUMN `consignee_gstin` VARCHAR(50) default null;

------------------------GEMFMT-1052 : Add Tax Invoice upload option on the Generate Invoice page------------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('FMT_SELLER_TAX_INVOICE_URL', 'fds?sellerTaxInvoice=', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('FMT_SECRET_KEY', '6327b79fee02d134ac10eb7e71f436d9', 'Y', 'Y');

------------------------done on prodcution : 01042020------------------------

------------------------GEMPRODSUP-11141 : Service - Log Notification for Cancelled Contract------------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('LOGSHEET_MAIL_REQUIRED', 'NO', 'Y', 'Y');

------------------------done on prodcution : 15042020------------------------

------------------------GEMFMT-1137 : OEM Subscription (Business Cockpit) Renewal Process Requirements------------------------ 
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('preOemExpirationPeriod', '30', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('postOemExpirationPeriod', '14', 'Y', 'Y');

------------------------done on prodcution : 06052020------------------------

------------------------GEMFMT-1112 : New Revenue Model implementation------------------------
CREATE TABLE `ot_seller_amc_details` (
	`id` int(11) NOT NULL AUTO_INCREMENT,
	`organization_id` varchar(255) COLLATE utf8_unicode_ci NOT NULL,
	`payment_id` varchar(255) COLLATE utf8_unicode_ci NOT NULL,
	`transaction_status` varchar(255) COLLATE utf8_unicode_ci NOT NULL,
	`amc_fy` varchar(20) NOT NULL,
	`is_active` varchar(10) COLLATE utf8_unicode_ci DEFAULT 'N',
	`createdOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
	`lastUpdatedOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
	PRIMARY KEY (`id`),
	INDEX `idx_orgId_isActive_amcFy` (`organization_id`, `is_active`, `amc_fy`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_unicode_ci;

CREATE TABLE `ot_seller_amc_ledger_master` (
	`id` int(11) NOT NULL AUTO_INCREMENT,
	`organization_id` varchar(255) COLLATE utf8_unicode_ci NOT NULL,
	`contract_number` varchar(255) COLLATE utf8_unicode_ci NOT NULL,
	`total_value` decimal(14,2),
	`amc_fy` varchar(20) NOT NULL,
	`is_active` varchar(10) COLLATE utf8_unicode_ci DEFAULT 'Y',
	`createdOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
	`lastUpdatedOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
	PRIMARY KEY (`id`),
	INDEX `idx_orgId_isActive_amcFy` (`organization_id`, `is_active`, `amc_fy`),
	INDEX `idx_contractNumber` (`contract_number`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=utf8_unicode_ci;

INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('AMC_START_DATE', '2020-05-31T23:59:59', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('AMC_LIMIT', '2000000', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('FY_TRANSACTION_CUT_CHARGE_LIMIT', '500000', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('tcExemptedCategories', 'home_hu04433075,home_te24522404,home_se23278550,home_he31556500', 'Y', 'Y');

ALTER TABLE `order` ADD COLUMN is_slab_wise_tc_applicable VARCHAR(10) DEFAULT 'N' AFTER `payment_transaction_charges`;
alter table order_payment_transaction add column is_new_payment_structure varchar(10) default 'N' not null;
alter table order_payment_transaction add column is_tc_applicable varchar(10) default 'Y' not null;
alter table order_payment_transaction add column is_amc_applicable varchar(10) default 'N' not null;
alter table order_payment_transaction add column tc_details text;
update order_payment_transaction set tc_details ='-1';

alter table order_payment_transaction_charges_rule add column amc_fy varchar(20) NOT NULL;
alter table order_payment_transaction_charges_rule ADD COLUMN `IS_NEW_RULE` VARCHAR(1) default 'N' AFTER `RULE_TYPE`;

UPDATE `order_payment_transaction_charges_rule` SET `amc_fy`='2019-2020' WHERE `RULE_ID` in ('1','2','3','4');

INSERT INTO `order_payment_transaction_charges_rule` (`RULE_ID`, `MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES (5, 0.00, 500000000.00, 0.0050, 0.0000, 0.0000, 0.1800, 'goods', 0.00, 'INTERSTATE', 'Y', '2020-2021');
INSERT INTO `order_payment_transaction_charges_rule` (`RULE_ID`, `MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES (6, 0.00, 500000000.00, 0.0050, 0.0000, 0.0000, 0.1800, 'services', 0.00, 'INTERSTATE', 'Y', '2020-2021');
INSERT INTO `order_payment_transaction_charges_rule` (`RULE_ID`, `MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES (7, 0.00, 500000000.00, 0.0050, 0.0900, 0.0900, 0.0000, 'goods', 0.00, 'INTRASTATE', 'Y', '2020-2021');
INSERT INTO `order_payment_transaction_charges_rule` (`RULE_ID`, `MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES (8, 0.00, 500000000.00, 0.0050, 0.0900, 0.0900, 0.0000, 'services', 0.00, 'INTRASTATE', 'Y', '2020-2021');
INSERT INTO `order_payment_transaction_charges_rule` (`RULE_ID`, `MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES (9, 500000000.00, 1000000000.00, 0.0040, 0.0000, 0.0000, 0.1800, 'goods', 0.00, 'INTERSTATE', 'Y', '2020-2021');
INSERT INTO `order_payment_transaction_charges_rule` (`RULE_ID`, `MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES (10, 500000000.00, 1000000000.00, 0.0040, 0.0000, 0.0000, 0.1800, 'services', 0.00, 'INTERSTATE', 'Y', '2020-2021');
INSERT INTO `order_payment_transaction_charges_rule` (`RULE_ID`, `MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES (11, 500000000.00, 1000000000.00, 0.0040, 0.0900, 0.0900, 0.0000, 'goods', 0.00, 'INTRASTATE', 'Y', '2020-2021');
INSERT INTO `order_payment_transaction_charges_rule` (`RULE_ID`, `MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES (12, 500000000.00, 1000000000.00, 0.0040, 0.0900, 0.0900, 0.0000, 'services', 0.00, 'INTRASTATE', 'Y', '2020-2021');
INSERT INTO `order_payment_transaction_charges_rule` (`RULE_ID`, `MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES (13, 1000000000.00, 2000000000.00, 0.0030, 0.0000, 0.0000, 0.1800, 'goods', 0.00, 'INTERSTATE', 'Y', '2020-2021');
INSERT INTO `order_payment_transaction_charges_rule` (`RULE_ID`, `MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES (14, 1000000000.00, 2000000000.00, 0.0030, 0.0000, 0.0000, 0.1800, 'services', 0.00, 'INTERSTATE', 'Y', '2020-2021');
INSERT INTO `order_payment_transaction_charges_rule` (`RULE_ID`, `MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES (15, 1000000000.00, 2000000000.00, 0.0030, 0.0900, 0.0900, 0.0000, 'goods', 0.00, 'INTRASTATE', 'Y', '2020-2021');
INSERT INTO `order_payment_transaction_charges_rule` (`RULE_ID`, `MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES (16, 1000000000.00, 2000000000.00, 0.0030, 0.0900, 0.0900, 0.0000, 'services', 0.00, 'INTRASTATE', 'Y', '2020-2021');
INSERT INTO `order_payment_transaction_charges_rule` (`RULE_ID`, `MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES (17, 2000000000.00, 50000000000.00, 0.0020, 0.0000, 0.0000, 0.1800, 'goods', 0.00, 'INTERSTATE', 'Y', '2020-2021');
INSERT INTO `order_payment_transaction_charges_rule` (`RULE_ID`, `MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES (18, 2000000000.00, 50000000000.00, 0.0020, 0.0000, 0.0000, 0.1800, 'services', 0.00, 'INTERSTATE', 'Y', '2020-2021');
INSERT INTO `order_payment_transaction_charges_rule` (`RULE_ID`, `MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES (19, 2000000000.00, 50000000000.00, 0.0020, 0.0900, 0.0900, 0.0000, 'goods', 0.00, 'INTRASTATE', 'Y', '2020-2021');
INSERT INTO `order_payment_transaction_charges_rule` (`RULE_ID`, `MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES (20, 2000000000.00, 50000000000.00, 0.0020, 0.0900, 0.0900, 0.0000, 'services', 0.00, 'INTRASTATE', 'Y', '2020-2021');

alter table ot_ledger_master add column is_new_payment_structure varchar(10) default 'N' not null after challan_number;
alter table ot_ledger_master add column is_tc_applicable varchar(10) default 'Y' not null after is_new_payment_structure;
alter table ot_ledger_master add column is_amc_applicable varchar(10) default 'N' not null after is_tc_applicable;
update ot_ledger_master set seller_data ='-1';

alter table ot_challan_master add column is_amc_applicable varchar(10) default 'N' not null after payment_id;

INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `PRIMARY_IND`, `SECONDARY_1`, `APPEND_CURRENCY_MODE`, `CHANNEL_ID`, `TEMPLATE_ID`) VALUES ('ACCEPT_ORDERS_VW', 'isSlabWiseTcApplicable', 'isSlabWiseTcApplicable', '12', 'N', 'N', 'Y', 'string', 'N', 'N', 'N', 'NONE', '0', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'NONE', 'A', 'NONE');
INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `PRIMARY_IND`, `SECONDARY_1`, `APPEND_CURRENCY_MODE`, `CHANNEL_ID`, `TEMPLATE_ID`) VALUES ('ORDERS_VIEW2', 'isSlabWiseTcApplicable', 'isSlabWiseTcApplicable', '32', 'N', 'N', 'Y', 'string', 'N', 'N', 'N', 'NONE', '0', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'NONE', 'A', 'NONE');
INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `SORT_COL_ID`, `FILTER_COL_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `SORT_POSITION`, `SORT_ORDER`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `X_SERIES_IND`, `Y_SERIES_IND`, `DATA_SERIES_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `LINKED_SOURCE_AMT`, `LINKED_SOURCE_CCY`, `LOOKUP_FILTER_EXTPARAMS`, `PARENT_COLUMN_ID`, `PRIMARY_IND`, `SECONDARY_1`, `SECONDARY_2`, `SUMMARY_TYPE`, `APPEND_CURRENCY_MODE`, `LINKED_DATA_SERIES`, `CUSTOM_TOOLTEXT`, `CHANNEL_ID`, `PRIORITY`, `TEMPLATE_ID`, `COL_WIDTH_IN_PERCENTAGE`) VALUES ('SERVICES_VIEW', 'remainingExpireDuration', NULL, NULL, 'remainingExpireDuration', 31, 'N', 'N', 'Y', NULL, NULL, 'string', 'N', 'N', 'N', 'NONE', 0, 'N', 'N', 'N', NULL, NULL, NULL, 'N', 'N', NULL, NULL, NULL, NULL, 'N', 'N', NULL, NULL, 'NONE', NULL, NULL, 'A', NULL, 'NONE', NULL);
INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `SORT_COL_ID`, `FILTER_COL_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `SORT_POSITION`, `SORT_ORDER`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `X_SERIES_IND`, `Y_SERIES_IND`, `DATA_SERIES_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `LINKED_SOURCE_AMT`, `LINKED_SOURCE_CCY`, `LOOKUP_FILTER_EXTPARAMS`, `PARENT_COLUMN_ID`, `PRIMARY_IND`, `SECONDARY_1`, `SECONDARY_2`, `SUMMARY_TYPE`, `APPEND_CURRENCY_MODE`, `LINKED_DATA_SERIES`, `CUSTOM_TOOLTEXT`, `CHANNEL_ID`, `PRIORITY`, `TEMPLATE_ID`, `COL_WIDTH_IN_PERCENTAGE`) VALUES ('SERVICES_VIEW', 'isSlabWiseTcApplicable', NULL, NULL, 'isSlabWiseTcApplicable', 32, 'N', 'N', 'Y', NULL, NULL, 'string', 'N', 'N', 'N', 'NONE', 0, 'N', 'N', 'N', NULL, NULL, NULL, 'N', 'N', NULL, NULL, NULL, NULL, 'N', 'N', NULL, NULL, 'NONE', NULL, NULL, 'A', NULL, 'NONE', NULL);

------------------------done on prodcution : 30052020------------------------

------------------------GEMFMT-1111 : Service Fulfilment - to remove time bound limitations in Logsheet------------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('serviceInvoiceGeneratedDueDays', '10', 'Y', 'Y');

------------------------done on prodcution : 03062020------------------------

------------------------GEMFMT-1050 : QR Code Generation------------------------
alter table shipment add column onlineMediumName VARCHAR(200) after tracking_code;
alter table shipment add column typeOfTransport VARCHAR(200) after onlineMediumName;
alter table shipment add column typeOfPackages VARCHAR(200) after typeOfTransport;
alter table shipment add column numberOfPackages VARCHAR(200) after typeOfPackages;
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('QR_CODE_STORAGE_PATH', '/nfs_data/fulfilmentapi/qr_codes/', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('LOGISTICS_QR_CODE_URL', 'https://sso.gem.gov.in/ARXSSO/oauth/doLogin', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('DISPATCH_SLIP_TEMPLATE_PATH', '/opt/FulfilmentAPI/invoice/template/DispatchSlipTemplate.html', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('DISPATCH_SLIP_FILE_PATH', '/nfs_data/fulfilmentapi/dispatch_slip/', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('DISPATCH_SLIP_START_DATE', '2020-06-17T20:00:00', 'Y', 'Y');

------------------------done on prodcution : 17062020------------------------

------------------------GEMMP-3153 : API for Order Count and Volume against Category------------------------
------------------------GEMMP-3127 : Enable mechanism for Buyers to generate "GeM Availability and Past Transactions Summary Report" for ensuring adherence to the GFR Rules------------------------
INSERT INTO `query_details` (`query_details_id`, `query_id`, `auth_token`, `query`, `query_params`, `additional_params`, `query_consumers`, `ds_name`, `isActive`) VALUES (9, 1009, '483d8df877b31405c1e8fe4247f02d86', 'select category_id, total_direct_val, total_direct_vol, total_tender_val, total_tender_vol, total_ra_val, total_ra_vol, prod_count from slr_category_val_vol_d', NULL, NULL, 'MKP', 'DS_BI_DASHBOARD', 'Y');

------------------------done on prodcution : 24062020------------------------

------------------------GEMFMT-1204 : Uploading Proof of Delivery by Seller-------------------------
alter table shipment add column delivery_proof_document_path text after seller_shipment_invoice_doc_name;
alter table shipment add column delivery_proof_document_name text after delivery_proof_document_path;
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('FMT_SELLER_DELIVERY_PROOF_URL', 'fds?sellerDeliveryProof=', 'Y', 'Y');

------------------------GEMOMSUP-2529 : Contract number should be encrypted and passed for downloading the same------------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('CONTRACT_DOWNLOAD_SECRET_KEY', 'HPEdeGZeWJbUCxgRhkdpkw', 'Y', 'Y');

------------------------GEMFMT-1114 : Supplementary Invoice creation by Sellers-------------------------
ALTER TABLE `shipment` ADD COLUMN `mkp_shipment_id` VARCHAR(100) NULL DEFAULT NULL after crac_id;
ALTER TABLE `shipment` ADD COLUMN `invoice_type` VARCHAR(15) NULL DEFAULT 'NEW' after invoiceDate;

ALTER TABLE `shipmentitem` ADD COLUMN acknowledgement VARCHAR(5) after reason;
ALTER TABLE `shipmentitem` ADD COLUMN supplementary_reason text after acknowledgement;
ALTER TABLE `shipmentitem` ADD COLUMN rectification_qty DECIMAL(14,3) after supplementary_reason;
ALTER TABLE `shipmentitem` ADD COLUMN replacement_qty DECIMAL(14,3) after rectification_qty;

INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('INVOICE_CUTOFF', '2020-07-09T00:00:00', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('SUPPLEMENTARY_INVOICE_START_DATE', '2020-07-09T00:00:00', 'Y', 'Y');

INSERT INTO `widget_definition` (`WIDGET_ID`, `DEFAULT_VIEW_ID`, `OD_USER_NO`, `OD_GCIF`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `CONTAINER_FLAG`, `LAYOUT`, `WGT_DISPLAY_NM`, `CLIENT_DEVICE`, `EXTERNAL_IND`, `IN_CATALOGUE_IND`, `NEW_APP_IND`, `NO_OF_ROWS`, `OD_FUNCTION`, `THIRD_PARTY_IND`, `UPGRADE_IND`, `WGT_HT_IN_PIXELS`, `WGT_RESIZE_IND`, `APPS_IN_A_ROW`, `WIDGET_HEADER_IND`, `CHANNEL_ID`, `BUNDLE_KEY`) VALUES ('SUPPLEMENTARY_INVOICE_FORM_APP', 'SUPPLEMENTARY_INVOICE_FORM_VIEW', '-1', '-1', 'CUSER', 'CUSER', 'N', '', 'SUPPLEMENTARY_INVOICE_FORM_NM', NULL, 'N', 'N', 'N', NULL, 'VSBLTY', 'N', 'N', NULL, 'N', NULL, 'N', 'A', 'fulfilment');
INSERT INTO `widget_definition_tool_pref` (`WIDGET_ID`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `HISTORY_IND`, `FILTER_IND`, `PULL_OUT_IND`, `PRINT_IND`, `EXP_TO_EXCEL_IND`, `EXP_TO_JPG_IND`, `CUSTOMIZE_IND`, `HELP_IND`, `REFRESH_IND`, `EXP_TO_PDF_IND`, `EXP_TO_CSV_IND`, `CHART_TOOL_IND`, `COLLAPSE_IND`, `EXP_TO_RTF_IND`, `HIGHLIGHT_IND`, `MAXIMIZE_IND`, `SHOW_AS_TOOLBAR_IND`, `CUSTOM_TOOLS_ID`) VALUES ('SUPPLEMENTARY_INVOICE_FORM_APP', 'CUSER', 'CUSER', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N');
INSERT INTO `view_definition` (`VIEW_ID`, `VIEW_DISPLAY_NM`, `DEFAULT_VIEW_IND`, `INSTRUCTION_CLASS`, `PARENT_VIEW_ID`, `PRODUCT`, `SUB_PRODUCT`, `USER_NO`, `GCIF`, `RECORDS_PER_PAGE`, `SQL_PARAM_MAP_ID`, `OVERRIDDEN_FLAG`, `SYSTEM_VIEW_ID`, `FILTER_ENABLED`, `COLUMN_ORDERING`, `GROUPING_ENABLED_IND`, `VIEW_TYPE`, `CHART_TYPE`, `CONTEXT_ACTION_IND`, `CONTEXT_COLUMN`, `DATA_SRC_ID`, `DETAIL_ACTION_IND`, `DISPLAY_TOTAL_RESULT_IND`, `FUNCTION_CODE`, `GLOBAL_DATE_FILTER_IND`, `GROUP_HEADER_REQD_IND`, `HIGHLIGHT_IND`, `INIT_COLLAPSED`, `INIT_GROUP_STAGE`, `IS_DATA_CACHED`, `IS_GROUP_MODIFIABLE`, `IS_SUMMARY_REQUIRED`, `SELECTION_TYPE`, `DATA_CACHE_SCOPE`, `DETAIL_MSG_IND`, `DETAIL_MSG_LBL`, `INITIAL_RECORDS_COUNT`, `CHART_YAXIS_MAX`, `CHART_YAXIS_MIN`, `CHART_NO_TREAD_LINES`, `LOGO_URL`, `LOGO_PROPERTY`, `BORDER_IND`, `SWITCHING_CHARTS`, `BUNDLE_KEY`, `RESPONSIVE_TEMPLATE`, `TEMPLATE_ID`, `AUTOLOAD_IND`, `COMPACT_VIEW_IND`) VALUES ('SUPPLEMENTARY_INVOICE_FORM_VIEW', 'Supplementary Form', 'Y', 'DEFAULT', NULL, 'CUSER', 'CUSER', '-1', '-1', 45, NULL, NULL, 'SUPPLEMENTARY_INVOICE_FORM_VIEW', 'N', 'Y', 'N', 'FORM', NULL, 'N', 'N', 'SUPPLEMENTARY_INVOICE_PARENT_FORM', 'Y', 'N', 'VSBLTY', 'N', 'N', 'N', 'N', 'CA', 'N', 'N', 'N', NULL, 'INSTANCE', 'N', NULL, 0, 0, 0, 0, NULL, NULL, 'N', NULL, 'fulfilment', NULL, 'NONE', 'Y', NULL);
INSERT INTO `view_definition_tool_pref` (`VIEW_ID`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `HISTORY_IND`, `FILTER_IND`, `PULL_OUT_IND`, `PRINT_IND`, `EXP_TO_EXCEL_IND`, `EXP_TO_JPG_IND`, `CUSTOMIZE_IND`, `HELP_IND`, `REFRESH_IND`, `EXP_TO_PDF_IND`, `EXP_TO_CSV_IND`, `CHART_TOOL_IND`, `COLLAPSE_IND`, `EXP_TO_RTF_IND`, `HIGHLIGHT_IND`, `MAXIMIZE_IND`, `SHOW_AS_TOOLBAR_IND`, `CUSTOM_TOOLS_ID`) VALUES ('SUPPLEMENTARY_INVOICE_FORM_VIEW', 'CUSER', 'CUSER', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N');
INSERT INTO `form_definition` (`FORM_ID`, `FORM_DESC`, `FORM_TITLE`, `LAYOUT`, `TOTAL_COLUMNS`, `BUNDLE_KEY`, `DATASOURCE_CLASS`, `FORM_LOGO`, `LABEL_ALIGN_TYPE`, `INITIAL_MULTIPLICITY`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`) VALUES ('SUPPLEMENTARY_INVOICE_FORM', 'Supplementary Invoice Form', 'Supplementary Invoice Form', NULL, 12, 'fulfilment', 'com.intellectdesign.canvas.formdefinition.addinfo.DefaultAdditionalDataSupport', NULL, NULL, 1, 'A', NULL);
INSERT INTO `form_definition` (`FORM_ID`, `FORM_DESC`, `FORM_TITLE`, `LAYOUT`, `TOTAL_COLUMNS`, `BUNDLE_KEY`, `DATASOURCE_CLASS`, `FORM_LOGO`, `LABEL_ALIGN_TYPE`, `INITIAL_MULTIPLICITY`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`) VALUES ('SUPPLEMENTARY_INVOICE_LABEL_FORM', 'Supplementary Invoice Form label', '', 'TAB', 12, 'fulfilment', 'com.intellectdesign.canvas.formdefinition.addinfo.DefaultAdditionalDataSupport', NULL, NULL, 1, 'A', NULL);
INSERT INTO `form_definition` (`FORM_ID`, `FORM_DESC`, `FORM_TITLE`, `LAYOUT`, `TOTAL_COLUMNS`, `BUNDLE_KEY`, `DATASOURCE_CLASS`, `FORM_LOGO`, `LABEL_ALIGN_TYPE`, `INITIAL_MULTIPLICITY`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`) VALUES ('SUPPLEMENTARY_INVOICE_PARENT_FORM', 'Supplementary Invoice Parent Form', 'Supplementary Invoice', 'STACK', 1, 'fulfilment', 'com.intellectdesign.canvas.formdefinition.addinfo.DefaultAdditionalDataSupport', NULL, NULL, 1, 'A', NULL);
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SUPPLEMENTARY_INVOICE_FORM', 'DECLINE_REASON', 'SUPPLEMENTARY_INVOICE_FORM', 7, 13, 'Reason to Decline', 'Reason to Decline', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '3', 'ALPHANUMERIC', '', '', 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, '', '', '', NULL, 'N', 'N', 'Y', 'N', 'N', 'Y', 'N', NULL, 'Y', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SUPPLEMENTARY_INVOICE_FORM', 'ORDER_ITEM_ID', 'SUPPLEMENTARY_INVOICE_FORM', 1, 11, '', '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '1', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SUPPLEMENTARY_INVOICE_FORM', 'ORDER_ITEM_NAME', 'SUPPLEMENTARY_INVOICE_FORM', 2, 11, '', '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '2', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SUPPLEMENTARY_INVOICE_FORM', 'RECTIF_QTY', 'SUPPLEMENTARY_INVOICE_FORM', 5, 5, 'Rectification Quantity', 'Rectification Quantity', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '1', 'DECIMAL', '', '', 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, '', '', '', NULL, 'N', 'N', 'Y', 'N', 'N', 'Y', 'N', NULL, 'Y', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SUPPLEMENTARY_INVOICE_FORM', 'REJECTED_QTY', 'SUPPLEMENTARY_INVOICE_FORM', 3, 5, 'Rejected Quantity', 'Rejected Quantity', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '1', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'Y', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SUPPLEMENTARY_INVOICE_FORM', 'REPL_QTY', 'SUPPLEMENTARY_INVOICE_FORM', 6, 5, 'Replacement Quantity', 'Replacement Quantity', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '1', 'DECIMAL', '', '', 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, '', '', '', NULL, 'N', 'N', 'Y', 'N', 'N', 'Y', 'N', NULL, 'Y', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SUPPLEMENTARY_INVOICE_LABEL_FORM', 'DECLINE_REASON_LABEL', 'SUPPLEMENTARY_INVOICE_LABEL_FORM', 7, 11, 'Reason', 'Reason', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '3', 'ALPHANUMERIC', '', '', 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, '', '', '', NULL, 'N', 'N', 'Y', 'N', 'N', 'N', 'N', NULL, 'Y', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SUPPLEMENTARY_INVOICE_LABEL_FORM', 'ORDER_ITEM_ID_LABEL', 'SUPPLEMENTARY_INVOICE_LABEL_FORM', 1, 11, 'Item Id', 'Item Id', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '1', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SUPPLEMENTARY_INVOICE_LABEL_FORM', 'ORDER_ITEM_NAME_LABEL', 'SUPPLEMENTARY_INVOICE_LABEL_FORM', 2, 11, 'Item Name', 'Item Name', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '2', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SUPPLEMENTARY_INVOICE_LABEL_FORM', 'RECTIF_QTY_LABEL', 'SUPPLEMENTARY_INVOICE_LABEL_FORM', 5, 11, 'Rectification Quantity', 'Rectification Quantity', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '1', 'DECIMAL', '', '', 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, '', '', '', NULL, 'N', 'N', 'Y', 'N', 'N', 'N', 'N', NULL, 'Y', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SUPPLEMENTARY_INVOICE_LABEL_FORM', 'REJECTED_QTY_LABEL', 'SUPPLEMENTARY_INVOICE_LABEL_FORM', 3, 11, 'Rejected Quantity', 'Rejected Quantity', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '1', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'Y', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SUPPLEMENTARY_INVOICE_LABEL_FORM', 'REPL_QTY_LABEL', 'SUPPLEMENTARY_INVOICE_LABEL_FORM', 6, 11, 'Replacement Quantity', 'Replacement Quantity', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '1', 'DECIMAL', '', '', 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, '', '', '', NULL, 'N', 'N', 'Y', 'N', 'N', 'N', 'N', NULL, 'Y', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SUPPLEMENTARY_INVOICE_LABEL_FORM', 'SUPPLEMENTARY_TYPE_LABEL', 'SUPPLEMENTARY_INVOICE_LABEL_FORM', 4, 11, 'Supplementary Type', 'Supplementary Type', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '4', '', NULL, NULL, 'Y', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SUPPLEMENTARY_INVOICE_PARENT_FORM', 'SUBMIT_BTN', 'SUPPLEMENTARY_INVOICE_PARENT_FORM', 3, 16, 'Submit', 'Submit', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, '', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SUPPLEMENTARY_INVOICE_PARENT_FORM', 'SUPPLEMENTARY_INVOICE_FORM', 'SUPPLEMENTARY_INVOICE_PARENT_FORM', 2, 18, '', '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'Y', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, '', NULL, 1, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SUPPLEMENTARY_INVOICE_PARENT_FORM', 'SUPPLEMENTARY_INVOICE_LABEL_FORM', 'SUPPLEMENTARY_INVOICE_PARENT_FORM', 1, 18, '', '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'Y', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, '', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');

CREATE TABLE IF NOT EXISTS `supplementary_invoice_type` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `code` varchar(45) DEFAULT NULL,
  `value` varchar(100) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;

INSERT INTO `supplementary_invoice_type` (`code`, `value`) VALUES
	('RECORD1', 'Rectification at Consignee End'),
	('RECORD2', 'Replacement at Seller End'),
	('RECORD3', 'Rectification at Seller End'),
	('RECORD4', 'Replacement and Rectification at the Seller End'),
	('RECORD5', 'Rectification at Consignee End and Replacement at Seller End'),
	('RECORD6', 'Don\'t want to ship'');

INSERT INTO `view_definition` (`VIEW_ID`, `VIEW_DISPLAY_NM`, `DEFAULT_VIEW_IND`, `INSTRUCTION_CLASS`, `PARENT_VIEW_ID`, `PRODUCT`, `SUB_PRODUCT`, `USER_NO`, `GCIF`, `RECORDS_PER_PAGE`, `SQL_PARAM_MAP_ID`, `OVERRIDDEN_FLAG`, `SYSTEM_VIEW_ID`, `FILTER_ENABLED`, `COLUMN_ORDERING`, `GROUPING_ENABLED_IND`, `VIEW_TYPE`, `CHART_TYPE`, `CONTEXT_ACTION_IND`, `CONTEXT_COLUMN`, `DATA_SRC_ID`, `DETAIL_ACTION_IND`, `DISPLAY_TOTAL_RESULT_IND`, `FUNCTION_CODE`, `GLOBAL_DATE_FILTER_IND`, `GROUP_HEADER_REQD_IND`, `HIGHLIGHT_IND`, `INIT_COLLAPSED`, `INIT_GROUP_STAGE`, `IS_DATA_CACHED`, `IS_GROUP_MODIFIABLE`, `IS_SUMMARY_REQUIRED`, `SELECTION_TYPE`, `DATA_CACHE_SCOPE`, `DETAIL_MSG_IND`, `DETAIL_MSG_LBL`, `INITIAL_RECORDS_COUNT`, `CHART_YAXIS_MAX`, `CHART_YAXIS_MIN`, `CHART_NO_TREAD_LINES`, `LOGO_URL`, `LOGO_PROPERTY`, `BORDER_IND`, `SWITCHING_CHARTS`, `BUNDLE_KEY`, `RESPONSIVE_TEMPLATE`, `TEMPLATE_ID`, `AUTOLOAD_IND`, `COMPACT_VIEW_IND`) VALUES ('SUPPLEMENTARY_INVOICE_TYPE_COMBO_VIEW', 'Supplementary Type', 'Y', 'DEFAULT', NULL, 'CUSER', 'CUSER', '-1', '-1', 45, 'SUPPLEMENTARY_INVOICE_LIST', 'N', 'SUPPLEMENTARY_INVOICE_TYPE_COMBO_VIEW', 'N', 'Y', 'N', 'CLASSIC_GRID', '', 'N', 'N', NULL, 'Y', 'N', 'VSBLTY', 'N', 'N', 'N', NULL, 'CA', 'Y', 'N', 'N', 'NONE', 'INSTANCE', 'N', NULL, 0, 0, 0, 0, NULL, NULL, 'N', NULL, 'common', NULL, 'NONE', 'Y', NULL);
INSERT INTO `view_definition_tool_pref` (`VIEW_ID`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `HISTORY_IND`, `FILTER_IND`, `PULL_OUT_IND`, `PRINT_IND`, `EXP_TO_EXCEL_IND`, `EXP_TO_JPG_IND`, `CUSTOMIZE_IND`, `HELP_IND`, `REFRESH_IND`, `EXP_TO_PDF_IND`, `EXP_TO_CSV_IND`, `CHART_TOOL_IND`, `COLLAPSE_IND`, `EXP_TO_RTF_IND`, `HIGHLIGHT_IND`, `MAXIMIZE_IND`, `SHOW_AS_TOOLBAR_IND`, `CUSTOM_TOOLS_ID`) VALUES ('SUPPLEMENTARY_INVOICE_TYPE_COMBO_VIEW', 'CUSER', 'CUSER', 'N', 'N', 'N', 'Y', 'Y', 'N', 'Y', 'Y', 'Y', 'Y', 'Y', 'N', 'Y', 'Y', 'N', 'Y', 'Y', NULL);
INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `SORT_COL_ID`, `FILTER_COL_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `SORT_POSITION`, `SORT_ORDER`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `X_SERIES_IND`, `Y_SERIES_IND`, `DATA_SERIES_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `LINKED_SOURCE_AMT`, `LINKED_SOURCE_CCY`, `LOOKUP_FILTER_EXTPARAMS`, `PARENT_COLUMN_ID`, `PRIMARY_IND`, `SECONDARY_1`, `SECONDARY_2`, `SUMMARY_TYPE`, `APPEND_CURRENCY_MODE`, `LINKED_DATA_SERIES`, `CUSTOM_TOOLTEXT`, `CHANNEL_ID`, `PRIORITY`, `TEMPLATE_ID`, `COL_WIDTH_IN_PERCENTAGE`) VALUES ('SUPPLEMENTARY_INVOICE_TYPE_COMBO_VIEW', 'SUPPLEMENTARY_INVOICE_TYPE_ID', NULL, NULL, 'Invoice Type Id', 1, 'N', 'N', 'Y', NULL, NULL, 'string', 'N', 'N', 'N', 'NONE', 0, 'N', 'N', 'N', NULL, NULL, NULL, 'N', 'N', NULL, NULL, NULL, NULL, 'N', 'N', NULL, NULL, 'NONE', NULL, NULL, 'A', NULL, 'NONE', NULL);
INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `SORT_COL_ID`, `FILTER_COL_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `SORT_POSITION`, `SORT_ORDER`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `X_SERIES_IND`, `Y_SERIES_IND`, `DATA_SERIES_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `LINKED_SOURCE_AMT`, `LINKED_SOURCE_CCY`, `LOOKUP_FILTER_EXTPARAMS`, `PARENT_COLUMN_ID`, `PRIMARY_IND`, `SECONDARY_1`, `SECONDARY_2`, `SUMMARY_TYPE`, `APPEND_CURRENCY_MODE`, `LINKED_DATA_SERIES`, `CUSTOM_TOOLTEXT`, `CHANNEL_ID`, `PRIORITY`, `TEMPLATE_ID`, `COL_WIDTH_IN_PERCENTAGE`) VALUES ('SUPPLEMENTARY_INVOICE_TYPE_COMBO_VIEW', 'SUPPLEMENTARY_INVOICE_TYPE_NAME', NULL, NULL, 'Invoice Type Name', 1, 'N', 'N', 'Y', 1, 'ASC', 'string', 'N', 'Y', 'N', 'NONE', 0, 'N', 'N', 'N', NULL, NULL, NULL, 'N', 'N', NULL, NULL, NULL, NULL, 'N', 'N', NULL, NULL, 'NONE', NULL, NULL, 'A', NULL, 'NONE', NULL);
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SUPPLEMENTARY_INVOICE_FORM', 'SUPPLEMENTARY_TYPE', 'SUPPLEMENTARY_INVOICE_FORM', 4, 3, 'Supplementary Type', 'Supplementary Type', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '4', '', NULL, NULL, 'Y', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, 'SUPPLEMENTARY_INVOICE_TYPE_COMBO_VIEW', 'SUPPLEMENTARY_INVOICE_TYPE_ID', 'SUPPLEMENTARY_INVOICE_TYPE_NAME', NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');

------------------------GEMPRODSUP-11554 : 2549895: User is not able to pay transaction charge "JSON Object Error"------------------------
INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `PRIMARY_IND`, `SECONDARY_1`, `APPEND_CURRENCY_MODE`, `CHANNEL_ID`, `TEMPLATE_ID`) VALUES ('ACCEPT_ORDERS_VW', 'wfAction', 'wfAction', '13', 'N', 'N', 'Y', 'string', 'N', 'N', 'N', 'NONE', '0', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'NONE', 'A', 'NONE');
INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `PRIMARY_IND`, `SECONDARY_1`, `APPEND_CURRENCY_MODE`, `CHANNEL_ID`, `TEMPLATE_ID`) VALUES ('ORDERS_VIEW2', 'wfAction', 'wfAction', '33', 'N', 'N', 'Y', 'string', 'N', 'N', 'N', 'NONE', '0', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'NONE', 'A', 'NONE');
INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `SORT_COL_ID`, `FILTER_COL_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `SORT_POSITION`, `SORT_ORDER`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `X_SERIES_IND`, `Y_SERIES_IND`, `DATA_SERIES_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `LINKED_SOURCE_AMT`, `LINKED_SOURCE_CCY`, `LOOKUP_FILTER_EXTPARAMS`, `PARENT_COLUMN_ID`, `PRIMARY_IND`, `SECONDARY_1`, `SECONDARY_2`, `SUMMARY_TYPE`, `APPEND_CURRENCY_MODE`, `LINKED_DATA_SERIES`, `CUSTOM_TOOLTEXT`, `CHANNEL_ID`, `PRIORITY`, `TEMPLATE_ID`, `COL_WIDTH_IN_PERCENTAGE`) VALUES ('SERVICES_VIEW', 'wfAction', NULL, NULL, 'wfAction', 33, 'N', 'N', 'Y', NULL, NULL, 'string', 'N', 'N', 'N', 'NONE', 0, 'N', 'N', 'N', NULL, NULL, NULL, 'N', 'N', NULL, NULL, NULL, NULL, 'N', 'N', NULL, NULL, 'NONE', NULL, NULL, 'A', NULL, 'NONE', NULL);

------------------------done on prodcution : 08072020------------------------

------------------------GEMFMT-1062 : Invoice once generated by Seller shall be passed on to Railways via API and PDF------------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('paymentSystemInvoicePushURL', 'http://100.65.232.204:5000/paymentservice/erp', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('paymentSystemInvoicePushcheckSumConstant', 'Gem-CON-SIT12345', 'Y', 'Y');
alter table service_invoice_notification drop index billing_cycle_id_action;
alter table service_invoice_notification_history drop index billing_cycle_id_action;
alter table service_invoice_notification add index(billing_cycle_id);
alter table service_invoice_notification_history add index(billing_cycle_id);

------------------------done on prodcution : 22072020------------------------

------------------------GEMOMSUP-2688 : Invoice is breaking due to lengthy tracking url mentioned by the seller at the time of Invoice creation------------------------
select MAX_LENGTH from form_item_definition WHERE (`FORM_ID` = 'INVOICE_CREATION_FORM') and (`ITEM_ID` = 'tracking_code') and (`PARENT_ID` = 'PANEL_ITEM566');
UPDATE `form_item_definition` SET `MAX_LENGTH` = '40' WHERE (`FORM_ID` = 'INVOICE_CREATION_FORM') and (`ITEM_ID` = 'tracking_code') and (`PARENT_ID` = 'PANEL_ITEM566');

------------------------GEMFMT-1088 : Freight charge intensive order changes------------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('FREIGHT_CHARGES_REASONS', 'Insufficient Freight Charges###', 'Y', 'Y');

------------------------done on prodcution : 19082020------------------------

------------------------GEMFMT-1275 : Implementation of Staggered Delivery------------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('STAGGERED_DELIVERY_CUTOFF', '2020-09-10T00:00:00', 'Y', 'Y');
alter table shipmentitem add delivery_slot_id int(11) after expected_delivery_date;
CREATE TABLE `order_delivery_slot_details` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `contract_number` varchar(45) DEFAULT NULL,
  `order_item_id` varchar(45) DEFAULT NULL,
  `consignee_arx_id` varchar(45) DEFAULT NULL,
  `consignee_post_id` varchar(45) NOT NULL,
  `slot_id` varchar(45) DEFAULT NULL,
  `quantity` decimal(14,3) DEFAULT NULL,
  `min_delivery_date` datetime DEFAULT NULL,
  `max_delivery_date` datetime DEFAULT NULL,
  `isActive` varchar(1) DEFAULT NULL,
  `created_on` timestamp DEFAULT CURRENT_TIMESTAMP,
  `last_updated_on` timestamp DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `contract_index` (`contract_number`, `isActive`)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM', 'SLOT_ID', 'PANEL_03', 11, 3, NULL, 'Lot No.', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
UPDATE form_item_definition SET POSITION = 12 WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `PARENT_ID`='PANEL_03' AND `ITEM_ID`='SuppliedQty';
UPDATE form_item_definition SET POSITION = 13 WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `PARENT_ID`='PANEL_03' AND `ITEM_ID`='CGST';
UPDATE form_item_definition SET POSITION = 13 WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `PARENT_ID`='PANEL_03' AND `ITEM_ID`='GST_TYPE';
UPDATE form_item_definition SET POSITION = 13 WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `PARENT_ID`='PANEL_03' AND `ITEM_ID`='NEW_SGST';
UPDATE form_item_definition SET POSITION = 14 WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `PARENT_ID`='PANEL_03' AND `ITEM_ID`='IGST';
UPDATE form_item_definition SET POSITION = 14 WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `PARENT_ID`='PANEL_03' AND `ITEM_ID`='UGST';
UPDATE form_item_definition SET POSITION = 15 WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `PARENT_ID`='PANEL_03' AND `ITEM_ID`='GST';
UPDATE form_item_definition SET POSITION = 16 WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `PARENT_ID`='PANEL_03' AND `ITEM_ID`='CESS';

------------------------done on prodcution : 09092020------------------------

------------------------GEMFMT-1302 : GST provisions on GeM - Part 1: Product Seller Invoice changes------------------------
alter table orderitem add column additional_details text;
alter table shipment add column additional_details TEXT;
alter table shipmentitem add column additional_details TEXT;
CREATE TABLE `invoice_details_state_list` (
	`id` INT(11) NOT NULL AUTO_INCREMENT,
	`state_code` VARCHAR(100) NULL DEFAULT NULL,
	`state_name` VARCHAR(100) NULL DEFAULT NULL,
	`alphabetical_code` VARCHAR(100) NULL DEFAULT NULL,
	`is_active` tinyint(1) DEFAULT 1,
	`createdOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
	`lastUpdatedOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
	PRIMARY KEY (`id`)
) ENGINE=InnoDB;
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('01', 'Jammu and Kashmir', 'JK');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('02', 'Himachal Pradesh', 'HP');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('03', 'Punjab', 'PB');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('04', 'Chandigarh', 'CH');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('05', 'Uttarakhand', 'UT');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('06', 'Haryana', 'HR');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('07', 'Delhi', 'DL');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('08', 'Rajasthan', 'RJ');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('09', 'Uttar Pradesh', 'UP');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('10', 'Bihar', 'BH');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('11', 'Sikkim', 'SK');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('12', 'Arunachal Pradesh', 'AR');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('13', 'Nagaland', 'NL');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('14', 'Manipur', 'MN');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('15', 'Mizoram', 'MI');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('16', 'Tripura', 'TR');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('17', 'Meghalaya', 'ME');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('18', 'Assam', 'AS');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('19', 'West Bengal', 'WB');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('20', 'Jharkhand', 'JH');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('21', 'Odisha', 'OR');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('22', 'Chattisgarh', 'CT');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('23', 'Madhya Pradesh', 'MP');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('24', 'Gujarat', 'GJ');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('25', 'Daman and Diu', 'DD');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('26', 'Dadra and Nagar Haveli', 'DN');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('27', 'Maharashtra', 'MH');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('28', 'Andhra Pradesh', 'AP');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('29', 'Karnataka', 'KA');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('30', 'Goa', 'GA');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('31', 'Lakshadweep Islands', 'LD');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('32', 'Kerala', 'KL');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('33', 'Tamil Nadu', 'TN');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('34', 'Pondicherry', 'PY');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('35', 'Andaman and Nicobar Islands', 'AN');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('36', 'Telangana', 'TS');
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `alphabetical_code`) VALUES ('37', 'Andhra Pradesh (New)', 'AD');
INSERT INTO `view_definition` (`VIEW_ID`, `VIEW_DISPLAY_NM`, `DEFAULT_VIEW_IND`, `INSTRUCTION_CLASS`, `PARENT_VIEW_ID`, `PRODUCT`, `SUB_PRODUCT`, `USER_NO`, `GCIF`, `RECORDS_PER_PAGE`, `SQL_PARAM_MAP_ID`, `OVERRIDDEN_FLAG`, `SYSTEM_VIEW_ID`, `FILTER_ENABLED`, `COLUMN_ORDERING`, `GROUPING_ENABLED_IND`, `VIEW_TYPE`, `CHART_TYPE`, `CONTEXT_ACTION_IND`, `CONTEXT_COLUMN`, `DATA_SRC_ID`, `DETAIL_ACTION_IND`, `DISPLAY_TOTAL_RESULT_IND`, `FUNCTION_CODE`, `GLOBAL_DATE_FILTER_IND`, `GROUP_HEADER_REQD_IND`, `HIGHLIGHT_IND`, `INIT_COLLAPSED`, `INIT_GROUP_STAGE`, `IS_DATA_CACHED`, `IS_GROUP_MODIFIABLE`, `IS_SUMMARY_REQUIRED`, `SELECTION_TYPE`, `DATA_CACHE_SCOPE`, `DETAIL_MSG_IND`, `DETAIL_MSG_LBL`, `INITIAL_RECORDS_COUNT`, `CHART_YAXIS_MAX`, `CHART_YAXIS_MIN`, `CHART_NO_TREAD_LINES`, `LOGO_URL`, `LOGO_PROPERTY`, `BORDER_IND`, `SWITCHING_CHARTS`, `BUNDLE_KEY`, `RESPONSIVE_TEMPLATE`, `TEMPLATE_ID`, `AUTOLOAD_IND`, `COMPACT_VIEW_IND`) VALUES ('INVOICE_STATE_LIST_COMBO_VIEW', 'State Type', 'Y', 'DEFAULT', NULL, 'CUSER', 'CUSER', '-1', '-1', 45, 'INVOICE_DETAILS_STATE_LIST', 'N', 'INVOICE_STATE_LIST_COMBO_VIEW', 'N', 'Y', 'N', 'CLASSIC_GRID', '', 'N', 'N', NULL, 'Y', 'N', 'VSBLTY', 'N', 'N', 'N', NULL, 'CA', 'Y', 'N', 'N', 'NONE', 'INSTANCE', 'N', NULL, 0, 0, 0, 0, NULL, NULL, 'N', NULL, 'common', NULL, 'NONE', 'Y', NULL);
INSERT INTO `view_definition_tool_pref` (`VIEW_ID`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `HISTORY_IND`, `FILTER_IND`, `PULL_OUT_IND`, `PRINT_IND`, `EXP_TO_EXCEL_IND`, `EXP_TO_JPG_IND`, `CUSTOMIZE_IND`, `HELP_IND`, `REFRESH_IND`, `EXP_TO_PDF_IND`, `EXP_TO_CSV_IND`, `CHART_TOOL_IND`, `COLLAPSE_IND`, `EXP_TO_RTF_IND`, `HIGHLIGHT_IND`, `MAXIMIZE_IND`, `SHOW_AS_TOOLBAR_IND`, `CUSTOM_TOOLS_ID`) VALUES ('INVOICE_STATE_LIST_COMBO_VIEW', 'CUSER', 'CUSER', 'N', 'N', 'N', 'Y', 'Y', 'N', 'Y', 'Y', 'Y', 'Y', 'Y', 'N', 'Y', 'Y', 'N', 'Y', 'Y', NULL);
INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `SORT_COL_ID`, `FILTER_COL_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `SORT_POSITION`, `SORT_ORDER`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `X_SERIES_IND`, `Y_SERIES_IND`, `DATA_SERIES_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `LINKED_SOURCE_AMT`, `LINKED_SOURCE_CCY`, `LOOKUP_FILTER_EXTPARAMS`, `PARENT_COLUMN_ID`, `PRIMARY_IND`, `SECONDARY_1`, `SECONDARY_2`, `SUMMARY_TYPE`, `APPEND_CURRENCY_MODE`, `LINKED_DATA_SERIES`, `CUSTOM_TOOLTEXT`, `CHANNEL_ID`, `PRIORITY`, `TEMPLATE_ID`, `COL_WIDTH_IN_PERCENTAGE`) VALUES ('INVOICE_STATE_LIST_COMBO_VIEW', 'INVOICE_DETAILS_STATE_TYPE_ID', NULL, NULL, 'Invoice  State Type Id', 1, 'N', 'N', 'Y', NULL, NULL, 'string', 'N', 'N', 'N', 'NONE', 0, 'N', 'N', 'N', NULL, NULL, NULL, 'N', 'N', NULL, NULL, NULL, NULL, 'N', 'N', NULL, NULL, 'NONE', NULL, NULL, 'A', NULL, 'NONE', NULL);
INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `SORT_COL_ID`, `FILTER_COL_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `SORT_POSITION`, `SORT_ORDER`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `X_SERIES_IND`, `Y_SERIES_IND`, `DATA_SERIES_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `LINKED_SOURCE_AMT`, `LINKED_SOURCE_CCY`, `LOOKUP_FILTER_EXTPARAMS`, `PARENT_COLUMN_ID`, `PRIMARY_IND`, `SECONDARY_1`, `SECONDARY_2`, `SUMMARY_TYPE`, `APPEND_CURRENCY_MODE`, `LINKED_DATA_SERIES`, `CUSTOM_TOOLTEXT`, `CHANNEL_ID`, `PRIORITY`, `TEMPLATE_ID`, `COL_WIDTH_IN_PERCENTAGE`) VALUES ('INVOICE_STATE_LIST_COMBO_VIEW', 'INVOICE_DETAILS_STATE_TYPE_NAME', NULL, NULL, 'Invoice  State Type Name', 1, 'N', 'N', 'Y', 1, 'ASC', 'string', 'N', 'Y', 'N', 'NONE', 0, 'N', 'N', 'N', NULL, NULL, NULL, 'N', 'N', NULL, NULL, NULL, NULL, 'N', 'N', NULL, NULL, 'NONE', NULL, NULL, 'A', NULL, 'NONE', NULL);
CREATE TABLE `gst_uqc_units` (
	`id` int(11) NOT NULL AUTO_INCREMENT,
	`quantity` varchar(20) COLLATE utf8_unicode_ci,
	`quantity_type` varchar(20) COLLATE utf8_unicode_ci,
	`uqc_code` varchar(20),
	`is_active` tinyint(1) DEFAULT 1,
	`createdOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
	`lastUpdatedOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
	PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=UTF8_UNICODE_CI;
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('BAGS', 'Measure', 'BAG');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('BALE', 'Measure', 'BAL');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('BUNDLES', 'Measure', 'BDL');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('BUCKLES', 'Measure', 'BKL');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('BILLIONS OF UNITS', 'Measure', 'BOU');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('BOX', 'Measure', 'BOX');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('BOTTLES', 'Measure', 'BTL');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('BUNCHES', 'Measure', 'BUN');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('CANS', 'Measure', 'CAN');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('CUBIC METER', 'Volume', 'CBM');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('CUBIC CENTIMETER', 'Volume', 'CCM');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('CENTIMETER', 'Length', 'CMS');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('CARTONS', 'Measure', 'CTN');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('DOZEN', 'Measure', 'DOZ');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('DRUM', 'Measure', 'DRM');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('GREAT GROSS', 'Measure', 'GGR');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('GRAMS', 'Weight', 'GMS');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('GROSS', 'Measure', 'GRS');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('GROSS YARDS', 'Length', 'GYD');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('KILOGRAMS', 'Weight', 'KGS');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('KILOLITER', 'Volume', 'KLR');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('KILOMETRE', 'Length', 'KME');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('MILLILITRE', 'Volume', 'MLT');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('METERS', 'Length', 'MTR');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('METRIC TON', 'Weight', 'MTS');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('NUMBERS', 'Measure', 'NOS');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('PACKS', 'Measure', 'PAC');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('PIECES', 'Measure', 'PCS');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('PAIRS', 'Measure', 'PRS');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('QUINTAL', 'Weight', 'QTL');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('ROLLS', 'Measure', 'ROL');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('SETS', 'Measure', 'SET');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('SQUARE FEET', 'Area', 'SQF');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('SQUARE METERS', 'Area', 'SQM');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('SQUARE YARDS', 'Area', 'SQY');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('TABLETS', 'Measure', 'TBS');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('TEN GRAMS', 'Measure', 'TGM');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('THOUSANDS', 'Measure', 'THD');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('TONNES', 'Weight', 'TON');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('TUBES', 'Measure', 'TUB');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('US GALLONS', 'Volume', 'UGS');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('UNITS', 'Measure', 'UNT');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('YARDS', 'Length', 'YDS');
INSERT INTO `gst_uqc_units` (`quantity`, `quantity_type`, `uqc_code`) VALUES ('OTHERS', NULL, 'OTH');
INSERT INTO `view_definition` (`VIEW_ID`, `VIEW_DISPLAY_NM`, `DEFAULT_VIEW_IND`, `INSTRUCTION_CLASS`, `PARENT_VIEW_ID`, `PRODUCT`, `SUB_PRODUCT`, `USER_NO`, `GCIF`, `RECORDS_PER_PAGE`, `SQL_PARAM_MAP_ID`, `OVERRIDDEN_FLAG`, `SYSTEM_VIEW_ID`, `FILTER_ENABLED`, `COLUMN_ORDERING`, `GROUPING_ENABLED_IND`, `VIEW_TYPE`, `CHART_TYPE`, `CONTEXT_ACTION_IND`, `CONTEXT_COLUMN`, `DATA_SRC_ID`, `DETAIL_ACTION_IND`, `DISPLAY_TOTAL_RESULT_IND`, `FUNCTION_CODE`, `GLOBAL_DATE_FILTER_IND`, `GROUP_HEADER_REQD_IND`, `HIGHLIGHT_IND`, `INIT_COLLAPSED`, `INIT_GROUP_STAGE`, `IS_DATA_CACHED`, `IS_GROUP_MODIFIABLE`, `IS_SUMMARY_REQUIRED`, `SELECTION_TYPE`, `DATA_CACHE_SCOPE`, `DETAIL_MSG_IND`, `DETAIL_MSG_LBL`, `INITIAL_RECORDS_COUNT`, `CHART_YAXIS_MAX`, `CHART_YAXIS_MIN`, `CHART_NO_TREAD_LINES`, `LOGO_URL`, `LOGO_PROPERTY`, `BORDER_IND`, `SWITCHING_CHARTS`, `BUNDLE_KEY`, `RESPONSIVE_TEMPLATE`, `TEMPLATE_ID`, `AUTOLOAD_IND`, `COMPACT_VIEW_IND`) VALUES ('GST_UQC_UNITS_COMBO_VIEW', 'GST_UQ_NAME', 'Y', 'DEFAULT', NULL, 'CUSER', 'CUSER', '-1', '-1', 45, 'GST_UQC_UNITS_LIST', 'N', 'GST_UQC_UNITS_COMBO_VIEW', 'N', 'Y', 'N', 'CLASSIC_GRID', '', 'N', 'N', NULL, 'Y', 'N', 'VSBLTY', 'N', 'N', 'N', NULL, 'CA', 'Y', 'N', 'N', 'NONE', 'INSTANCE', 'N', NULL, 0, 0, 0, 0, NULL, NULL, 'N', NULL, 'common', NULL, 'NONE', 'Y', NULL);
INSERT INTO `view_definition_tool_pref` (`VIEW_ID`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `HISTORY_IND`, `FILTER_IND`, `PULL_OUT_IND`, `PRINT_IND`, `EXP_TO_EXCEL_IND`, `EXP_TO_JPG_IND`, `CUSTOMIZE_IND`, `HELP_IND`, `REFRESH_IND`, `EXP_TO_PDF_IND`, `EXP_TO_CSV_IND`, `CHART_TOOL_IND`, `COLLAPSE_IND`, `EXP_TO_RTF_IND`, `HIGHLIGHT_IND`, `MAXIMIZE_IND`, `SHOW_AS_TOOLBAR_IND`, `CUSTOM_TOOLS_ID`) VALUES ('GST_UQC_UNITS_COMBO_VIEW', 'CUSER', 'CUSER', 'N', 'N', 'N', 'Y', 'Y', 'N', 'Y', 'Y', 'Y', 'Y', 'Y', 'N', 'Y', 'Y', 'N', 'Y', 'Y', NULL);
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM', 'GST_UQ_NAME', 'PANEL_03', 25, 3, 'GST_UQ_NAME', '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, '', NULL, NULL, 'Y', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, 'GST_UQC_UNITS_COMBO_VIEW', 'GST_UQC_NAME', 'GST_UQC_NAME', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `SORT_COL_ID`, `FILTER_COL_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `SORT_POSITION`, `SORT_ORDER`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `X_SERIES_IND`, `Y_SERIES_IND`, `DATA_SERIES_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `LINKED_SOURCE_AMT`, `LINKED_SOURCE_CCY`, `LOOKUP_FILTER_EXTPARAMS`, `PARENT_COLUMN_ID`, `PRIMARY_IND`, `SECONDARY_1`, `SECONDARY_2`, `SUMMARY_TYPE`, `APPEND_CURRENCY_MODE`, `LINKED_DATA_SERIES`, `CUSTOM_TOOLTEXT`, `CHANNEL_ID`, `PRIORITY`, `TEMPLATE_ID`, `COL_WIDTH_IN_PERCENTAGE`) VALUES ('GST_UQC_UNITS_COMBO_VIEW', 'GST_UQC_CODE', NULL, NULL, 'GST_UQC_CODE', 1, 'N', 'N', 'Y', NULL, NULL, 'string', 'N', 'N', 'N', 'NONE', 0, 'N', 'N', 'N', NULL, NULL, NULL, 'N', 'N', NULL, NULL, NULL, NULL, 'N', 'N', NULL, NULL, 'NONE', NULL, NULL, 'A', NULL, 'NONE', NULL);
INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `SORT_COL_ID`, `FILTER_COL_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `SORT_POSITION`, `SORT_ORDER`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `X_SERIES_IND`, `Y_SERIES_IND`, `DATA_SERIES_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `LINKED_SOURCE_AMT`, `LINKED_SOURCE_CCY`, `LOOKUP_FILTER_EXTPARAMS`, `PARENT_COLUMN_ID`, `PRIMARY_IND`, `SECONDARY_1`, `SECONDARY_2`, `SUMMARY_TYPE`, `APPEND_CURRENCY_MODE`, `LINKED_DATA_SERIES`, `CUSTOM_TOOLTEXT`, `CHANNEL_ID`, `PRIORITY`, `TEMPLATE_ID`, `COL_WIDTH_IN_PERCENTAGE`) VALUES ('GST_UQC_UNITS_COMBO_VIEW', 'GST_UQC_NAME', NULL, NULL, 'GST_UQC_NAME', 1, 'N', 'N', 'Y', 1, 'ASC', 'string', 'N', 'Y', 'N', 'NONE', 0, 'N', 'N', 'N', NULL, NULL, NULL, 'N', 'N', NULL, NULL, NULL, NULL, 'N', 'N', NULL, NULL, 'NONE', NULL, NULL, 'A', NULL, 'NONE', NULL);
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM', 'UNIT_PRICE', 'PANEL_03', 13, 5, 'UNIT_PRICE', '', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM', 'TAXABLE_AMOUNT', 'PANEL_03', 14, 2, 'TAXABLE_AMOUNT', '', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM', 'TAX_RATE', 'PANEL_03', 15, 3, 'TAX_RATE', '', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, '', '0,5,12,18,28', '0,5,12,18,28', 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM', 'CESS_RATE', 'PANEL_03', 22, 5, 'CESS_RATE', '', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM', 'CESS_IN_QUANTUM', 'PANEL_03', 23, 5, 'CESS_IN_QUANTUM', '', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM', 'PRODUCT_HSN_CODE', 'PANEL_03', 26, 5, 'PRODUCT_HSN_CODE', '', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'ALPHANUMERIC', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_CREATION_FORM', 'PLACE_OF_SUPPLY', 'PANEL_ITEM566', 39, 3, '', 'Place of Supply', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', 'Buyer Location,Consignee Location', 'Buyer Location,Consignee Location', 'Y', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_CREATION_FORM', 'PLACE_OF_SUPPLY_STATE_UT', 'PANEL_ITEM566', 40, 3, '', 'Place of Supply (State /UT Code)', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', '', '', 'Y', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, 'INVOICE_STATE_LIST_COMBO_VIEW', 'INVOICE_DETAILS_STATE_TYPE_NAME', 'INVOICE_DETAILS_STATE_TYPE_NAME', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_CREATION_FORM', 'GSTIN', 'PANEL_ITEM566', 41, 5, '', 'GSTIN', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', '', '', 'Y', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_CREATION_FORM', 'SUPPLY_TYPE', 'PANEL_ITEM566', 41, 3, '', 'Supply Type', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', 'Intra-State,Inter-State', 'Intra-State,Inter-State', 'Y', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `PLAIN_LBL`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `VALIDATION_TYPE`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `RESIZABLE_IND`, `LABEL_ALIGN_TYPE`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM', 'ROUNDING_OFF', 'PANEL_03', '20', '2', 'Rounding Off', '100', 'fulfilment', '0', '1000', 'POSITIVE', 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'top', 'Y', 'N', 'N');
update form_item_definition set POSITION=42  where ITEM_ID='LINE' and FORM_ID='INVOICE_CREATION_FORM' and PARENT_ID = 'INVOICE_CREATION_FORM';
update form_item_definition set POSITION=43  where ITEM_ID='PRODUCT_DETAILS_TITLE' and FORM_ID='INVOICE_CREATION_FORM' and PARENT_ID = 'INVOICE_CREATION_FORM';
update form_item_definition set POSITION=44  where ITEM_ID='INVOICE_ITEMS_FORM' and FORM_ID='INVOICE_CREATION_FORM' and PARENT_ID = 'INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='16' WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `ITEM_ID`='CGST' AND `PARENT_ID`='PANEL_03';
UPDATE `form_item_definition` SET `POSITION`='17' WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `ITEM_ID`='IGST' AND `PARENT_ID`='PANEL_03';
UPDATE `form_item_definition` SET `POSITION`='18' WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `ITEM_ID`='NEW_SGST' AND `PARENT_ID`='PANEL_03';
UPDATE `form_item_definition` SET `POSITION`='19' WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `ITEM_ID`='GST' AND `PARENT_ID`='PANEL_03';
UPDATE `form_item_definition` SET `POSITION`='20' WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `ITEM_ID`='GST_TYPE' AND `PARENT_ID`='PANEL_03';
UPDATE `form_item_definition` SET `POSITION`='24', `PLAIN_LBL`='Total Cess ( &#8377; )' WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `ITEM_ID`='CESS' AND `PARENT_ID`='PANEL_03';
UPDATE `form_item_definition` SET `POSITION`='16' WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `ITEM_ID`='UGST' AND `PARENT_ID`='PANEL_03';
UPDATE `form_item_definition` SET `POSITION`='26' WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `ITEM_ID`='GST_UQ_NAME' AND `PARENT_ID`='PANEL_03';
UPDATE `form_item_definition` SET `POSITION`='25' WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `ITEM_ID`='PRODUCT_HSN_CODE' AND `PARENT_ID`='PANEL_03';
UPDATE `form_item_definition` SET `REQUIRED_IND`='N' WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `ITEM_ID`='PRODUCT_HSN_CODE' AND `PARENT_ID`='PANEL_03';
UPDATE `form_item_definition` SET `HELP_ICON_IND`='Y' WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `ITEM_ID`='TAXABLE_AMOUNT' AND `PARENT_ID`='PANEL_03';
UPDATE `form_item_definition` SET `REQUIRED_IND`='N', `HELP_ICON_IND`='Y' WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `ITEM_ID`='GST_UQ_NAME' AND `PARENT_ID`='PANEL_03';
UPDATE `form_item_definition` SET `HELP_ICON_IND`='Y' WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `ITEM_ID`='PRODUCT_HSN_CODE' AND `PARENT_ID`='PANEL_03';
UPDATE `form_item_definition` SET `REQUIRED_IND`='N' WHERE `FORM_ID`='INVOICE_CREATION_FORM' AND `ITEM_ID`='GSTIN' AND `PARENT_ID`='PANEL_ITEM566';
UPDATE `form_item_definition` SET `DS_KEY_COLUMN_ID`='GST_UQC_CODE' WHERE `FORM_ID`='INVOICE_ITEMS_FORM' AND `ITEM_ID`='GST_UQ_NAME' AND `PARENT_ID`='PANEL_03';
UPDATE `form_item_definition` SET `HELP_ICON_IND`='Y' WHERE `FORM_ID`='INVOICE_ITEMS_FORM' and`ITEM_ID`='ROUNDING_OFF' and`PARENT_ID`='PANEL_03'

------------------------done on prodcution : 16092020------------------------

------------------------GEMFMT-1362 : Service Fulfilment - Logsheet pdf upload functionality------------------------
ALTER TABLE `service_aggregate_cycle` ADD COLUMN seller_comments TEXT after aggregate_cycle_end_date;
ALTER TABLE `service_aggregate_cycle` ADD COLUMN consignee_comments TEXT after seller_comments;
ALTER TABLE `service_aggregate_cycle` ADD COLUMN crac_deduction_amount DECIMAL(14,2) DEFAULT 0.00 after consignee_comments;
ALTER TABLE `service_aggregate_cycle` ADD COLUMN service_logsheet_name VARCHAR(1000) after crac_deduction_amount;
ALTER TABLE `service_aggregate_cycle` ADD COLUMN service_logsheet_path TEXT after service_logsheet_name;
INSERT INTO `widget_definition` (`WIDGET_ID`, `DEFAULT_VIEW_ID`, `OD_USER_NO`, `OD_GCIF`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `CONTAINER_FLAG`, `LAYOUT`, `WGT_DISPLAY_NM`, `CLIENT_DEVICE`, `EXTERNAL_IND`, `IN_CATALOGUE_IND`, `NEW_APP_IND`, `NO_OF_ROWS`, `OD_FUNCTION`, `THIRD_PARTY_IND`, `UPGRADE_IND`, `WGT_HT_IN_PIXELS`, `WGT_RESIZE_IND`, `APPS_IN_A_ROW`, `WIDGET_HEADER_IND`, `CHANNEL_ID`, `BUNDLE_KEY`) VALUES ('LOG_DIARY_UPLOAD_APP', 'LOG_DIARY_UPLOAD_VW', '-1', '-1', 'CUSER', 'CUSER', 'N', '', 'LOG_DIARY_UPLOAD_APP', NULL, 'N', 'N', 'N', NULL, 'VSBLTY', 'N', 'N', NULL, 'N', NULL, 'N', 'A', 'fulfilment');
INSERT INTO `widget_definition_tool_pref` (`WIDGET_ID`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `HISTORY_IND`, `FILTER_IND`, `PULL_OUT_IND`, `PRINT_IND`, `EXP_TO_EXCEL_IND`, `EXP_TO_JPG_IND`, `CUSTOMIZE_IND`, `HELP_IND`, `REFRESH_IND`, `EXP_TO_PDF_IND`, `EXP_TO_CSV_IND`, `CHART_TOOL_IND`, `COLLAPSE_IND`, `EXP_TO_RTF_IND`, `HIGHLIGHT_IND`, `MAXIMIZE_IND`, `SHOW_AS_TOOLBAR_IND`, `CUSTOM_TOOLS_ID`) VALUES ('LOG_DIARY_UPLOAD_APP', 'CUSER', 'CUSER', 'N', 'Y', 'N', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'N', 'Y', 'Y', 'Y');
INSERT INTO `view_definition` (`VIEW_ID`, `VIEW_DISPLAY_NM`, `DEFAULT_VIEW_IND`, `INSTRUCTION_CLASS`, `PARENT_VIEW_ID`, `PRODUCT`, `SUB_PRODUCT`, `USER_NO`, `GCIF`, `RECORDS_PER_PAGE`, `SQL_PARAM_MAP_ID`, `OVERRIDDEN_FLAG`, `SYSTEM_VIEW_ID`, `FILTER_ENABLED`, `COLUMN_ORDERING`, `GROUPING_ENABLED_IND`, `VIEW_TYPE`, `CHART_TYPE`, `CONTEXT_ACTION_IND`, `CONTEXT_COLUMN`, `DATA_SRC_ID`, `DETAIL_ACTION_IND`, `DISPLAY_TOTAL_RESULT_IND`, `FUNCTION_CODE`, `GLOBAL_DATE_FILTER_IND`, `GROUP_HEADER_REQD_IND`, `HIGHLIGHT_IND`, `INIT_COLLAPSED`, `INIT_GROUP_STAGE`, `IS_DATA_CACHED`, `IS_GROUP_MODIFIABLE`, `IS_SUMMARY_REQUIRED`, `SELECTION_TYPE`, `DATA_CACHE_SCOPE`, `DETAIL_MSG_IND`, `DETAIL_MSG_LBL`, `INITIAL_RECORDS_COUNT`, `CHART_YAXIS_MAX`, `CHART_YAXIS_MIN`, `CHART_NO_TREAD_LINES`, `LOGO_URL`, `LOGO_PROPERTY`, `BORDER_IND`, `SWITCHING_CHARTS`, `BUNDLE_KEY`, `RESPONSIVE_TEMPLATE`, `TEMPLATE_ID`, `AUTOLOAD_IND`, `COMPACT_VIEW_IND`) VALUES ('LOG_DIARY_UPLOAD_VW', 'Upload Logsheet', 'Y', 'DEFAULT', NULL, 'CUSER', 'CUSER', '-1', '-1', NULL, NULL, NULL, 'LOG_DIARY_UPLOAD_VW', 'N', 'N', 'N', 'FORM', NULL, 'N', 'N', 'LOG_DIARY_UPLOAD_FORM', 'Y', 'N', 'VSBLTY', 'N', 'N', 'N', 'N', 'CA', 'N', 'N', 'N', NULL, 'INSTANCE', 'N', NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', NULL, 'fulfilment', NULL, 'NONE', 'Y', NULL);
INSERT INTO `view_definition_tool_pref` (`VIEW_ID`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `HISTORY_IND`, `FILTER_IND`, `PULL_OUT_IND`, `PRINT_IND`, `EXP_TO_EXCEL_IND`, `EXP_TO_JPG_IND`, `CUSTOMIZE_IND`, `HELP_IND`, `REFRESH_IND`, `EXP_TO_PDF_IND`, `EXP_TO_CSV_IND`, `CHART_TOOL_IND`, `COLLAPSE_IND`, `EXP_TO_RTF_IND`, `HIGHLIGHT_IND`, `MAXIMIZE_IND`, `SHOW_AS_TOOLBAR_IND`, `CUSTOM_TOOLS_ID`) VALUES ('LOG_DIARY_UPLOAD_VW', 'CUSER', 'CUSER', 'N', 'Y', 'N', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'N', 'Y', 'Y', NULL);
INSERT INTO `form_definition` (`FORM_ID`, `FORM_DESC`, `FORM_TITLE`, `LAYOUT`, `TOTAL_COLUMNS`, `BUNDLE_KEY`, `DATASOURCE_CLASS`, `FORM_LOGO`, `LABEL_ALIGN_TYPE`, `INITIAL_MULTIPLICITY`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`) VALUES ('LOG_DIARY_UPLOAD_FORM', 'Log Sheet Upload Form', 'Log Shhet Upload Form', 'STACK', 2, 'fulfilment', 'com.intellectdesign.canvas.formdefinition.addinfo.DefaultAdditionalDataSupport', NULL, NULL, NULL, 'A', NULL);
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('LOG_DIARY_UPLOAD_FORM', 'PANEL_ITEM_5654', 'LOG_DIARY_UPLOAD_FORM', 1, 19, '', 'Panel Field', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, '4', '', '2', '', NULL, NULL, 'N', 'Y', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('LOG_DIARY_UPLOAD_FORM', 'SUPPORTING_UPLOAD_FILE', 'PANEL_ITEM_5654', 2, 23, '', 'Upload Logsheet Document', NULL, '100', 'fulfilment', '0', '1', NULL, NULL, NULL, '', '4', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'pdf', 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('LOG_DIARY_UPLOAD_FORM', 'UPLOAD_HELP_TEXT', 'PANEL_ITEM_5654', 3, 11, 'Upload', 'Supported File Format: .pdf (Max Size: 5 MB)', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '3', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', '', 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('LOG_DIARY_UPLOAD_FORM', 'UPLOAD_SUBMIT_BUTTON', 'LOG_DIARY_UPLOAD_FORM', 5, 16, 'Submit', 'Submit', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '2', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', '', 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('LOG_DIARY_UPLOAD_FORM', 'UPLOAD_SUPPORTING_DOC_BUTTON', 'PANEL_ITEM_5654', 4, 16, 'Upload', 'Upload', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '1', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', '', 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');

------------------------done on prodcution : 08102020------------------------

------------------------GEMFMT-1362 : Service Fulfilment - Logsheet pdf upload functionality------------------------
ALTER TABLE `shipment` ADD COLUMN service_accepted_data TEXT after additional_details;
ALTER TABLE `shipmentitem` ADD COLUMN service_accepted_data TEXT after additional_details;
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('GET_TOTAL_FOR_FULFILMENT_URL', 'http://mkp.gem.gov.in:31080/pub/api/services/get_total_for_fulfillment.json', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('SERVICE_INVOICE_TEMPLATE_PATH', '/opt/FulfilmentAPI/invoice/template/service-invoice-template.html', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('FMT_SELLER_SUPPORTING_DOC_URL', 'fds?sellerSupportingDoc=', 'Y', 'Y')
INSERT INTO `workspace_definition` (`WORKSPACE_ID`, `LAYOUT`, `WORKSPACE_DISPLAY_NM`, `OD_USER_NO`, `OD_GCIF`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `POSITION`, `SYSTEM_WORKSPACE_IND`, `WORKSPACE_ACTIVATE_HANDLER`, `CUSTOMSPACE_BLOCKPOSITION`, `TFD_REQ`, `CHANNEL_ID`, `BUNDLE_KEY`) VALUES ('GEM_SERVICE_ORDER_SUMMARY', 'STACK', 'NEW INVOICE', '-1', '-1', 'CUSER', 'CUSER', 3, 'Y', NULL, NULL, NULL, 'A', 'fulfilment');
INSERT INTO `layout_definition` (`LAYOUT_ID`, `LAYOUT`, `LAYOUT_DISPLAY_NM`, `OD_USER_NO`, `OD_GCIF`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `PROPORTION`, `CONTEXT_APP_WIDGET`, `IS_PARENT_IND`, `CHANNEL_ID`, `BUNDLE_KEY`) VALUES ('GEM_SERVICE_ORDER_SUM_SWS', 'STACK', 'GEM_SERVICE_ORDER_SUM_SWS', '-1', '-1', 'CUSER', 'CUSER', '100', NULL, 'N', 'A', 'fulfilment');
INSERT INTO `workspace_layout_map` (`LAYOUT_ID`, `WORKSPACE_ID`, `POSITION`, `PARENT_LAYOUT`) VALUES ('GEM_SERVICE_ORDER_SUM_SWS', 'GEM_SERVICE_ORDER_SUMMARY', 1, NULL);
INSERT INTO `layout_widget_map` (`WIDGET_ID`, `LAYOUT_ID`, `POSITION`, `BLOCK_POSITION`, `CLOSED_IND`, `DEFAULT_WIDGET_IND`) VALUES ('SERVICE_INVOICE_FORM_APP1', 'GEM_SERVICE_ORDER_SUM_SWS', 1, NULL, 'N', 'N');
INSERT INTO `widget_definition` (`WIDGET_ID`, `DEFAULT_VIEW_ID`, `OD_USER_NO`, `OD_GCIF`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `CONTAINER_FLAG`, `LAYOUT`, `WGT_DISPLAY_NM`, `CLIENT_DEVICE`, `EXTERNAL_IND`, `IN_CATALOGUE_IND`, `NEW_APP_IND`, `NO_OF_ROWS`, `OD_FUNCTION`, `THIRD_PARTY_IND`, `UPGRADE_IND`, `WGT_HT_IN_PIXELS`, `WGT_RESIZE_IND`, `APPS_IN_A_ROW`, `WIDGET_HEADER_IND`, `CHANNEL_ID`, `BUNDLE_KEY`) VALUES ('SERVICE_INVOICE_FORM_APP1', 'SERVICE_INVOICE_FORM_VIEW1', '-1', '-1', 'CUSER', 'CUSER', 'N', '', 'SERVICE_INVOICE_FORM_APP1', NULL, 'N', 'N', 'N', NULL, 'VSBLTY', 'N', 'N', NULL, 'N', NULL, 'N', 'A', 'fulfilment');
INSERT INTO `widget_definition_tool_pref` (`WIDGET_ID`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `HISTORY_IND`, `FILTER_IND`, `PULL_OUT_IND`, `PRINT_IND`, `EXP_TO_EXCEL_IND`, `EXP_TO_JPG_IND`, `CUSTOMIZE_IND`, `HELP_IND`, `REFRESH_IND`, `EXP_TO_PDF_IND`, `EXP_TO_CSV_IND`, `CHART_TOOL_IND`, `COLLAPSE_IND`, `EXP_TO_RTF_IND`, `HIGHLIGHT_IND`, `MAXIMIZE_IND`, `SHOW_AS_TOOLBAR_IND`, `CUSTOM_TOOLS_ID`) VALUES ('SERVICE_INVOICE_FORM_APP1', 'CUSER', 'CUSER', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N');
INSERT INTO `view_definition` (`VIEW_ID`, `VIEW_DISPLAY_NM`, `DEFAULT_VIEW_IND`, `INSTRUCTION_CLASS`, `PARENT_VIEW_ID`, `PRODUCT`, `SUB_PRODUCT`, `USER_NO`, `GCIF`, `RECORDS_PER_PAGE`, `SQL_PARAM_MAP_ID`, `OVERRIDDEN_FLAG`, `SYSTEM_VIEW_ID`, `FILTER_ENABLED`, `COLUMN_ORDERING`, `GROUPING_ENABLED_IND`, `VIEW_TYPE`, `CHART_TYPE`, `CONTEXT_ACTION_IND`, `CONTEXT_COLUMN`, `DATA_SRC_ID`, `DETAIL_ACTION_IND`, `DISPLAY_TOTAL_RESULT_IND`, `FUNCTION_CODE`, `GLOBAL_DATE_FILTER_IND`, `GROUP_HEADER_REQD_IND`, `HIGHLIGHT_IND`, `INIT_COLLAPSED`, `INIT_GROUP_STAGE`, `IS_DATA_CACHED`, `IS_GROUP_MODIFIABLE`, `IS_SUMMARY_REQUIRED`, `SELECTION_TYPE`, `DATA_CACHE_SCOPE`, `DETAIL_MSG_IND`, `DETAIL_MSG_LBL`, `INITIAL_RECORDS_COUNT`, `CHART_YAXIS_MAX`, `CHART_YAXIS_MIN`, `CHART_NO_TREAD_LINES`, `LOGO_URL`, `LOGO_PROPERTY`, `BORDER_IND`, `SWITCHING_CHARTS`, `BUNDLE_KEY`, `RESPONSIVE_TEMPLATE`, `TEMPLATE_ID`, `AUTOLOAD_IND`, `COMPACT_VIEW_IND`) VALUES ('SERVICE_INVOICE_FORM_VIEW1', 'SERVICE_INVOICE_FORM_VIEW1', 'Y', 'DEFAULT', NULL, 'CUSER', 'CUSER', '-1', '-1', 45, NULL, NULL, 'SERVICE_INVOICE_FORM_VIEW1', 'N', 'Y', 'N', 'FORM', NULL, 'N', 'N', 'SERVICE_INVOICE_CREATION_FORM1', 'Y', 'N', 'VSBLTY', 'N', 'N', 'N', 'N', 'CA', 'N', 'N', 'N', NULL, NULL, 'N', NULL, 0, 0, 0, 0, NULL, NULL, 'N', NULL, 'fulfilment', NULL, 'NONE', 'Y', NULL);
INSERT INTO `view_definition_tool_pref` (`VIEW_ID`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `HISTORY_IND`, `FILTER_IND`, `PULL_OUT_IND`, `PRINT_IND`, `EXP_TO_EXCEL_IND`, `EXP_TO_JPG_IND`, `CUSTOMIZE_IND`, `HELP_IND`, `REFRESH_IND`, `EXP_TO_PDF_IND`, `EXP_TO_CSV_IND`, `CHART_TOOL_IND`, `COLLAPSE_IND`, `EXP_TO_RTF_IND`, `HIGHLIGHT_IND`, `MAXIMIZE_IND`, `SHOW_AS_TOOLBAR_IND`, `CUSTOM_TOOLS_ID`) VALUES ('SERVICE_INVOICE_FORM_VIEW1', 'CUSER', 'CUSER', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N');
INSERT INTO `form_definition` (`FORM_ID`, `FORM_DESC`, `FORM_TITLE`, `LAYOUT`, `TOTAL_COLUMNS`, `BUNDLE_KEY`, `DATASOURCE_CLASS`, `FORM_LOGO`, `LABEL_ALIGN_TYPE`, `INITIAL_MULTIPLICITY`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`) VALUES ('SERVICE_INVOICE_CREATION_FORM1', 'This is a Test Form', 'Test Form', 'STACK', 1, 'fulfilment', 'com.intellectdesign.canvas.formdefinition.addinfo.DefaultAdditionalDataSupport', '', 'top', NULL, 'A', NULL);
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SERVICE_INVOICE_CREATION_FORM1', 'WIDGET_ITEM854', 'SERVICE_INVOICE_CREATION_FORM1', 1, 15, '', '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, 'INVOICE_TEMPLATE_APP', 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'Y', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_definition` (`FORM_ID`, `FORM_DESC`, `FORM_TITLE`, `LAYOUT`, `TOTAL_COLUMNS`, `BUNDLE_KEY`, `DATASOURCE_CLASS`, `FORM_LOGO`, `LABEL_ALIGN_TYPE`, `INITIAL_MULTIPLICITY`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`) VALUES ('INVOICE_ITEMS_FORM1', 'This is a Test Form', 'Test Form', 'STACK', 1, 'fulfilment', 'com.intellectdesign.canvas.formdefinition.addinfo.DefaultAdditionalDataSupport', NULL, NULL, 1, 'A', NULL);
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'COMP_PRIME', 'INVOICE_ITEMS_FORM1', 1, 12, NULL, 'Composite Field', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', 'Y', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'PANEL_01', 'COMP_PRIME', 2, 19, NULL, 'Panel Field', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', 'Y', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ITEM_SELECTED', 'PANEL_01', 3, 36, NULL, NULL, NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', 'n', 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'PANEL_02', 'COMP_PRIME', 4, 19, NULL, 'Panel Field', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', 'Y', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'PROD_IMG', 'PANEL_02', 5, 31, NULL, NULL, NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, '1', 'images/headerlogo.png', 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'PROD_NAME', 'PANEL_02', 6, 11, NULL, '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'PROD_HSNCODE', 'PANEL_02', 7, 11, NULL, '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'PROD_DESC', 'PANEL_02', 8, 11, NULL, '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'REMAINING_QNTY_BTN', 'PANEL_02', 9, 16, NULL, 'Calculate Amount', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'PANEL_03', 'COMP_PRIME', 10, 19, NULL, 'Panel Field', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, '3', NULL, NULL, NULL, NULL, NULL, 'N', 'Y', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, NULL, NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'totalBaseCost', 'PANEL_03', 11, 5, NULL, 'Total Base Cost', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'Y', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_1', 'PANEL_03', 12, 2, NULL, 'Add On 1', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_2', 'PANEL_03', 12, 2, NULL, 'Add On 2', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_3', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_4', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_5', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_6', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_7', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_8', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_9', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_10', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_11', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_12', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_13', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_14', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_15', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_16', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_17', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_18', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_19', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_20', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'CRAC_DEDUCTION', 'PANEL_03', 15, 5, NULL, 'Service Non Delivery Deduction ( &#8377; )', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'NUMBER', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'CGST', 'PANEL_03', 16, 2, NULL, 'CGST ( &#8377; )', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'NEW_SGST', 'PANEL_03', 17, 2, NULL, 'SGST ( &#8377; )', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'GST_TYPE', 'PANEL_03', 18, 2, NULL, 'SGST/IGST/UTGST ( &#8377; )', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'IGST', 'PANEL_03', 19, 2, NULL, 'IGST ( &#8377; )', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'UGST', 'PANEL_03', 20, 2, NULL, 'UTGST ( &#8377; )', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'GST', 'PANEL_03', 21, 2, NULL, 'GST ( &#8377; )', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'Y', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'CESS', 'PANEL_03', 22, 2, NULL, 'Cess ( &#8377; )', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'PANEL_04', 'COMP_PRIME', 23, 19, NULL, 'Panel Field', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', 'Y', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ITEM_PRICE', 'PANEL_04', 24, 5, NULL, 'Total', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'PANEL_05', 'COMP_PRIME', 25, 19, NULL, 'Panel Field', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', 'Y', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'FREIGHT', 'PANEL_05', 26, 2, NULL, 'Freight ( &#8377; )', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'FREIGHT_CGST', 'PANEL_05', 27, 2, NULL, 'Freight CGST ( &#8377; )', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'FREIGHT_GST_TYPE', 'PANEL_05', 28, 2, NULL, 'Freight SGST/IGST/UTGST ( &#8377; )', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'FREIGHT_GST', 'PANEL_05', 29, 2, NULL, 'Freight GST ( &#8377; )', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'Y', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'FREIGHT_NEW_SGST', 'PANEL_05', 29, 2, NULL, 'Freight SGST ( &#8377; )', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'FREIGHT_CESS', 'PANEL_05', 30, 2, NULL, 'Freight Cess ( &#8377; )', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'FREIGHT_IGST', 'PANEL_05', 30, 2, NULL, 'Freight IGST ( &#8377; )', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'PANEL_06', 'COMP_PRIME', 31, 19, NULL, 'Panel Field', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', 'Y', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'FREIGHT_UGST', 'PANEL_05', 31, 2, NULL, 'Freight UTGST ( &#8377; )', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'FREIGHT_ITEM_PRICE', 'PANEL_06', 32, 5, NULL, 'Total Freight', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'itemTotalPrice', 'INVOICE_ITEMS_FORM1', 33, 5, NULL, '', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'FINAL', 'INVOICE_ITEMS_FORM1', 34, 5, NULL, '', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');

------------------------done on prodcution : 14102020------------------------

------------------------GEMFMT-1205 : GeM: Caution Money Implementation------------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('PAYMENT_CM_BANK_LIST_URL', 'http://100.65.232.204:5000/iCautionMoneyService/iBankLst','Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('PAYMENT_CM_CREATE_ACCOUNT_URL', 'http://100.65.232.204:5000/iCautionMoneyService/createAccount','Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('PAYMENT_CM_SELLER_ACCOUNT_MANAGEMENT_URL', 'http://100.65.232.204:5000/iCautionMoneyService/accountMgt','Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('PAYMENT_CM_SELLER_BALANCE_ENQUIRY_URL','http://100.65.232.204:5000/iCautionMoneyService/balanceEnquiry','Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('CM_THRESHOLD_BASE_LIMIT', '5000.00', 'Y', 'Y');

CREATE TABLE `cm_turnover_wise_slab_rule` (
   `rule_id` int(11) NOT NULL AUTO_INCREMENT,
   `min_amount` decimal(23,2) DEFAULT '0.00',
   `max_amount` decimal(23,2) DEFAULT '0.00',
   `threshold_limit` decimal(23,2) DEFAULT '0.00',
   `is_active` varchar(1) DEFAULT 'N',
   `slab_fy` varchar(20) NOT NULL,
   `createdOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
   `lastUpdatedOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
   PRIMARY KEY (`rule_id`)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;

INSERT INTO `cm_turnover_wise_slab_rule` (`rule_id`, `min_amount`, `max_amount`, `threshold_limit`, `is_active`, `slab_fy`) VALUES (1, 0.00, 10000000.00, 5000.00, 'Y', '2020-2021');
INSERT INTO `cm_turnover_wise_slab_rule` (`rule_id`, `min_amount`, `max_amount`, `threshold_limit`, `is_active`, `slab_fy`) VALUES (2, 10000000.00, 100000000.00, 10000.00, 'Y', '2020-2021');
INSERT INTO `cm_turnover_wise_slab_rule` (`rule_id`, `min_amount`, `max_amount`, `threshold_limit`, `is_active`, `slab_fy`) VALUES (3, 100000000.00, 1000000000000000.00, 25000.00, 'Y', '2020-2021');

CREATE TABLE `cm_seller_penalty_refund_details` (
	`id` int(11) NOT NULL AUTO_INCREMENT,
	`organization_id` varchar(255) COLLATE utf8_unicode_ci NOT NULL,
	`reference_number` varchar(255) COLLATE utf8_unicode_ci NOT NULL,
	`request_date` datetime,
	`transaction_id` varchar(20),
	`transaction_date` datetime,
	`transaction_type` varchar(20),
	`transaction_status` varchar(20),
	`payment_status` varchar(20),
	`payment_date` datetime,
	`amount` decimal(14,2),
	`reason` TEXT,
	`client_id` varchar(255) COLLATE utf8_unicode_ci,
	`is_active` varchar(2) COLLATE utf8_unicode_ci DEFAULT 'Y',
	`createdOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
	`lastUpdatedOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
	PRIMARY KEY (`id`),
	INDEX `idx_orgId_isActive` (`organization_id`, `is_active`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE=UTF8_UNICODE_CI;

------------------------done on prodcution : 21102020------------------------

------------------------GEMFMT-1381 : GST provisions on GeM - Part 1: Services Seller Invoice changes------------------------
ALTER TABLE service_billing_cycle ADD COLUMN additional_details TEXT after invoice_pdf_url;
ALTER TABLE service_billing_cycle ADD COLUMN seller_invoice_document_name VARCHAR(255) after service_invoice_path;
ALTER TABLE service_billing_cycle ADD COLUMN seller_invoice_document_path TEXT after seller_invoice_document_name;
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('FMT_SERVICE_SELLER_TAX_INVOICE', 'fds?serviceSellerTaxInvoice=', 'Y', 'Y');
DELETE FROM `form_item_definition` WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='ORDER_NO' AND `PARENT_ID`='ORDER_DETAILS_PANEL_ITEM';
DELETE FROM `form_item_definition` WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='ORDER_DETAILS_PANEL_ITEM' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
DELETE FROM `form_item_definition` WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='CONTRACT_START_DATE' AND `PARENT_ID`='ORDER_DETAILS_PANEL_ITEM';
DELETE FROM `form_item_definition` WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='CONTRACT_END_DATE' AND `PARENT_ID`='ORDER_DETAILS_PANEL_ITEM';
DELETE FROM `form_item_definition` WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='ORDER_DATE' AND `PARENT_ID`='ORDER_DETAILS_PANEL_ITEM';
DELETE FROM `form_item_definition` WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='ORDER_DETAILS_TITLE' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
DELETE FROM `form_item_definition` WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SERVICE_CODE' AND `PARENT_ID`='INVOICE_DETAILS_PANEL_ITEM';
DELETE FROM `form_item_definition` WHERE `FORM_ID`='SERVICE_INVOICE_ITEMS_FORM' AND `ITEM_ID`='UGST' AND `PARENT_ID`='SERVICE_DETAILS_PANEL_ITEM';
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SERVICE_INVOICE_CREATION_FORM', 'UPLOAD_INVOICE_TITLE', 'SERVICE_INVOICE_CREATION_FORM', 2, 1, '', 'Upload GST Tax Invoice Document', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, '', 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'Y', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SERVICE_INVOICE_CREATION_FORM', 'UPLOAD_INVOICE_LB', 'SERVICE_INVOICE_CREATION_FORM', 3, 11, 'UPLOAD_INVOICE_LB_NM', '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, '', 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'Y', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SERVICE_INVOICE_CREATION_FORM', 'PANEL_ITEM565', 'SERVICE_INVOICE_CREATION_FORM', 4, 19, '', 'Panel Field', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, '1', '', '', '', NULL, NULL, 'N', 'Y', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SERVICE_INVOICE_CREATION_FORM', 'INVOICE_UPLOAD', 'PANEL_ITEM565', 5, 23, '', 'Upload GST Tax Invoice Document', NULL, '100', 'fulfilment', '0', '1', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', 'pdf', 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SERVICE_INVOICE_CREATION_FORM', 'UPLOAD_INVOICE_LABEL', 'SERVICE_INVOICE_CREATION_FORM', 6, 11, 'UPLOAD_INVOICE_LABEL_NM', '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, '', 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'Y', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SERVICE_INVOICE_CREATION_FORM', 'UPLOAD_INVOICE_BUTTON', 'SERVICE_INVOICE_CREATION_FORM', 7, 16, 'Upload', 'Upload', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', '', 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SERVICE_INVOICE_CREATION_FORM', 'PLACE_OF_SUPPLY', 'INVOICE_DETAILS_PANEL_ITEM', 23, 3, '', 'Place of Supply', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', 'Buyer Location,Consignee Location', 'Buyer Location,Consignee Location', 'Y', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SERVICE_INVOICE_CREATION_FORM', 'PLACE_OF_SUPPLY_STATE_UT', 'INVOICE_DETAILS_PANEL_ITEM', 24, 3, '', 'Place of Supply (State /UT Code)', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', '', '', 'Y', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, 'INVOICE_STATE_LIST_COMBO_VIEW', 'INVOICE_DETAILS_STATE_TYPE_NAME', 'INVOICE_DETAILS_STATE_TYPE_NAME', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SERVICE_INVOICE_CREATION_FORM', 'GSTIN', 'INVOICE_DETAILS_PANEL_ITEM', 25, 5, '', 'GSTIN', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', '', '', 'Y', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SERVICE_INVOICE_CREATION_FORM', 'SUPPLY_TYPE', 'INVOICE_DETAILS_PANEL_ITEM', 26, 3, '', 'Supply Type', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', 'Intra-State,Inter-State', 'Intra-State,Inter-State', 'Y', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SERVICE_INVOICE_ITEMS_FORM', 'TAXABLE_AMOUNT', 'SERVICE_DETAILS_PANEL_ITEM', 5, 5, NULL, 'Taxable Amount ( &#8377; )', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'DECIMAL', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'Y', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SERVICE_INVOICE_ITEMS_FORM', 'TAX_RATE', 'SERVICE_DETAILS_PANEL_ITEM', 6, 3, NULL, 'Tax Rate ( % )', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'INTEGER', '0,5,12,18,28', '0,5,12,18,28', 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SERVICE_INVOICE_ITEMS_FORM', 'ROUNDING_OFF', 'SERVICE_DETAILS_PANEL_ITEM', 10, 5, NULL, 'Rounding Off', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'DECIMAL', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'Y', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SERVICE_INVOICE_ITEMS_FORM', 'CESS_PER_QUANTUM', 'SERVICE_DETAILS_PANEL_ITEM', 11, 5, NULL, 'Cess in Quantum ( &#8377; )', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'DECIMAL', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SERVICE_INVOICE_ITEMS_FORM', 'SAC_CODE', 'SERVICE_DETAILS_PANEL_ITEM', 13, 5, NULL, 'SAC Code', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'ALPHANUMERIC', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'Y', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SERVICE_INVOICE_ITEMS_FORM', 'CESS_RATE', 'SERVICE_DETAILS_PANEL_ITEM', 11, 5, NULL, 'Cess Rate ( % )', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'DECIMAL', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SERVICE_INVOICE_CREATION_FORM', 'WIDGET_ITEM854', 'SERVICE_INVOICE_CREATION_FORM', 1, 15, '', '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, 'INVOICE_TEMPLATE_APP', 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'Y', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
UPDATE `form_item_definition` SET `POSITION`='7' WHERE `FORM_ID`='SERVICE_INVOICE_ITEMS_FORM' AND `ITEM_ID`='CGST' AND `PARENT_ID`='SERVICE_DETAILS_PANEL_ITEM';
UPDATE `form_item_definition` SET `POSITION`='7' WHERE `FORM_ID`='SERVICE_INVOICE_ITEMS_FORM' AND `ITEM_ID`='SGST_UTGST_IGST' AND `PARENT_ID`='SERVICE_DETAILS_PANEL_ITEM';
UPDATE `form_item_definition` SET `POSITION`='8' WHERE `FORM_ID`='SERVICE_INVOICE_ITEMS_FORM' AND `ITEM_ID`='UGST' AND `PARENT_ID`='SERVICE_DETAILS_PANEL_ITEM';
UPDATE `form_item_definition` SET `POSITION`='9' WHERE `FORM_ID`='SERVICE_INVOICE_ITEMS_FORM' AND `ITEM_ID`='TAXES_OTHERS' AND `PARENT_ID`='SERVICE_DETAILS_PANEL_ITEM';
UPDATE `form_item_definition` SET `POSITION`='12', `PLAIN_LBL`='Total Cess ( &#8377; )' WHERE `FORM_ID`='SERVICE_INVOICE_ITEMS_FORM' AND `ITEM_ID`='CESS' AND `PARENT_ID`='SERVICE_DETAILS_PANEL_ITEM';
UPDATE `form_item_definition` SET `POSITION`='15' WHERE `FORM_ID`='SERVICE_INVOICE_ITEMS_FORM' AND `ITEM_ID`='OTHER_CHARGES' AND `PARENT_ID`='SERVICE_DETAILS_PANEL_ITEM';
UPDATE `form_item_definition` SET `POSITION`='15' WHERE `FORM_ID`='SERVICE_INVOICE_ITEMS_FORM' AND `ITEM_ID`='OTHER_CHARGES_REMARKS' AND `PARENT_ID`='SERVICE_DETAILS_PANEL_ITEM';
UPDATE `form_item_definition` SET `POSITION`='15' WHERE `FORM_ID`='SERVICE_INVOICE_ITEMS_FORM' AND `ITEM_ID`='SLA_PENALTIES' AND `PARENT_ID`='SERVICE_DETAILS_PANEL_ITEM';
UPDATE `form_item_definition` SET  HELP_ICON_IND = 'Y' WHERE `FORM_ID`='SERVICE_INVOICE_ITEMS_FORM' AND `ITEM_ID`='CESS' AND `PARENT_ID`='SERVICE_DETAILS_PANEL_ITEM';
UPDATE `form_item_definition` SET  HELP_ICON_IND = 'Y' WHERE `FORM_ID`='SERVICE_INVOICE_ITEMS_FORM' AND `ITEM_ID`='TAXES_OTHERS' AND `PARENT_ID`='SERVICE_DETAILS_PANEL_ITEM';
UPDATE `form_item_definition` SET `POSITION`='8',VISIBLE_IND = 'N' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SERVICE_INVOICE_LINE_1' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='9' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SERVICE_INVOICE_DETAILS_TITLE' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='10' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='INVOICE_DETAILS_PANEL_ITEM' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='14' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SERVICE_NAME' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='15' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SERVICE_CODE' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='16' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SERVICE_PROVIDED_TO' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='17' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='BILLING_CYCLE' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='18' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='BILLING_TO' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='19' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='BILLING_ADDRESS' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='20' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='INVOICE_DATE' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='21' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='Invoice_NO' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='22' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='ACCOUNT_NUMBER' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='27' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SERVICE_INVOICE_LINE_3' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='28' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SERVICE_EXTRA_USAGE_TITLE' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='29' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SERVICE_INVOICE_LINE_4' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='30' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SERVICE_ADD_ON_TITLE' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='37' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SERVICE_INVOICE_LINE_2' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='38' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SERVICE_INFO_DETAILS_TITLE' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='39' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SERVICE_INVOICE_ITEMS_FORM' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='40' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SER_TOTAL_PANEL_ITEM' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='41' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='EMPTY_CELL_1' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='42' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='EMPTY_CELL_2' AND `PARENT_ID`='SER_TOTAL_PANEL_ITEM';
UPDATE `form_item_definition` SET `POSITION`='43' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SERVICE_TOTAL_AMOUNT_DUE' AND `PARENT_ID`='SER_TOTAL_PANEL_ITEM';
UPDATE `form_item_definition` SET `POSITION`='44' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SERVICE_INVOICE_LINE_BOTTOM' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='45' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SERVICE_INVOICE_COMPOSITE_FIELD' AND `PARENT_ID`='SERVICE_INVOICE_CREATION_FORM';
UPDATE `form_item_definition` SET `POSITION`='46' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SERVICE_INVOICE_PREVIEW_BTN' AND `PARENT_ID`='SERVICE_INVOICE_COMPOSITE_FIELD';
UPDATE `form_item_definition` SET `POSITION`='47' WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SERVICE_INVOICE_CANCEL_BTN' AND `PARENT_ID`='SERVICE_INVOICE_COMPOSITE_FIELD';
UPDATE `form_item_definition` SET `PLAIN_LBL`='SGST / UTGST ( &#8377; )' WHERE `FORM_ID`='SERVICE_INVOICE_ITEMS_FORM' AND `ITEM_ID`='SGST_UTGST_IGST' AND `PARENT_ID`='SERVICE_DETAILS_PANEL_ITEM';

------------------------done on prodcution : 28102020------------------------

------------------------GEMIM-1316 : Platform Job for Auto Cancelled or Declined for DP/L1 purchase (Upto 2 Contracts in 30 rolling days)------------------------
insert into `configproperties` (`key`, `value`, `isCached`, `isActive`) values ('IM_ORDER_CANCELLATION_PUSH_URL', 'http://fulfilment.gem.gov.in:8180/fulfilment/rest/frs/incidents/GetOrderData', 'Y', 'Y');
insert into `configproperties` (`key`, `value`, `isCached`, `isActive`) values ('IM_ORDER_CANCELLATION_PUSH_REQUIRED', 'YES', 'Y', 'Y');

------------------------done on prodcution : 18112020------------------------

------------------------GEMFMT-1425 : GST provisions on GeM - Part 2: Invoice Changes for Composition Scheme / Unregistered Dealer------------------------
------------------------GEMFMT-1426 : GST provisions on GeM - Part 2: E-Way bill------------------------
INSERT INTO configproperties (`key`,VALUE,isCached,isActive) VALUES ('FMT_SELLER_E_WAY_BILL_URL','fds?eWayBillDocument=','Y','Y');

INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_CREATION_FORM', 'UPLOAD_EWAY_BILL_TITLE', 'INVOICE_CREATION_FORM', 43, 1, '', 'Upload e-Way Bill', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, '', 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'Y', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_CREATION_FORM', 'UPLOAD_EWAY_BILL_LB', 'INVOICE_CREATION_FORM', 44, 11, 'UPLOAD_EWAY_BILL_LB_NM', '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, '', 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'Y', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_CREATION_FORM', 'PANEL_EWAY_BILL', 'INVOICE_CREATION_FORM', 45, 19, '', 'Panel Field', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, '1', '', '', '', NULL, NULL, 'N', 'Y', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_CREATION_FORM', 'EWAY_BILL_UPLOAD', 'PANEL_EWAY_BILL', 46, 23, '', 'Upload e-Way Bill', NULL, '100', 'fulfilment', '0', '1', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', 'pdf', 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_CREATION_FORM', 'UPLOAD_EWAY_BILL_LABEL', 'INVOICE_CREATION_FORM', 47, 11, 'UPLOAD_EWAY_BILL_LABEL_NM', '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, '', 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'Y', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_CREATION_FORM', 'UPLOAD_EWAY_BILL_BUTTON', 'INVOICE_CREATION_FORM', 48, 16, 'Upload', 'Upload', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', '', 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');

UPDATE form_item_definition SET `POSITION` = '50' WHERE `FORM_ID`='INVOICE_CREATION_FORM' AND `ITEM_ID`='PRODUCT_DETAILS_TITLE' AND `PARENT_ID`='INVOICE_CREATION_FORM';
UPDATE form_item_definition SET `POSITION` = '51' WHERE `FORM_ID`='INVOICE_CREATION_FORM' AND `ITEM_ID`='INVOICE_ITEMS_FORM' AND `PARENT_ID`='INVOICE_CREATION_FORM';
UPDATE form_item_definition SET `POSITION` = '52' WHERE `FORM_ID`='INVOICE_CREATION_FORM' AND `ITEM_ID`='PANEL_ITEM111' AND `PARENT_ID`='INVOICE_CREATION_FORM';
UPDATE form_item_definition SET `POSITION` = '53' WHERE `FORM_ID`='INVOICE_CREATION_FORM' AND `ITEM_ID`='EMPTY_CELL_1' AND `PARENT_ID`='PANEL_ITEM111';
UPDATE form_item_definition SET `POSITION` = '54' WHERE `FORM_ID`='INVOICE_CREATION_FORM' AND `ITEM_ID`='EMPTY_CELL_2' AND `PARENT_ID`='PANEL_ITEM111';
UPDATE form_item_definition SET `POSITION` = '55' WHERE `FORM_ID`='INVOICE_CREATION_FORM' AND `ITEM_ID`='TOTAL_PRODUCT_QNTY' AND `PARENT_ID`='PANEL_ITEM111';
UPDATE form_item_definition SET `POSITION` = '56' WHERE `FORM_ID`='INVOICE_CREATION_FORM' AND `ITEM_ID`='LINE_BOTTOM' AND `PARENT_ID`='INVOICE_CREATION_FORM';
UPDATE form_item_definition SET `POSITION` = '57' WHERE `FORM_ID`='INVOICE_CREATION_FORM' AND `ITEM_ID`='TREDS_DETAILS_TITLE' AND `PARENT_ID`='INVOICE_CREATION_FORM';
UPDATE form_item_definition SET `POSITION` = '58' WHERE `FORM_ID`='INVOICE_CREATION_FORM' AND `ITEM_ID`='PANEL_ITEM112' AND `PARENT_ID`='INVOICE_CREATION_FORM';
UPDATE form_item_definition SET `POSITION` = '59' WHERE `FORM_ID`='INVOICE_CREATION_FORM' AND `ITEM_ID`='TREDS_STATIC_LABEL' AND `PARENT_ID`='PANEL_ITEM112';
UPDATE form_item_definition SET `POSITION` = '60' WHERE `FORM_ID`='INVOICE_CREATION_FORM' AND `ITEM_ID`='IS_TREDS' AND `PARENT_ID`='PANEL_ITEM112';
UPDATE form_item_definition SET `POSITION` = '61' WHERE `FORM_ID`='INVOICE_CREATION_FORM' AND `ITEM_ID`='COMPOSITE_FIELD389' AND `PARENT_ID`='INVOICE_CREATION_FORM';
UPDATE form_item_definition SET `POSITION` = '62' WHERE `FORM_ID`='INVOICE_CREATION_FORM' AND `ITEM_ID`='TERMS_CONDITION' AND `PARENT_ID`='COMPOSITE_FIELD389';
UPDATE form_item_definition SET `POSITION` = '63' WHERE `FORM_ID`='INVOICE_CREATION_FORM' AND `ITEM_ID`='PROCRESS_BTN' AND `PARENT_ID`='COMPOSITE_FIELD389';
UPDATE form_item_definition SET `POSITION` = '64' WHERE `FORM_ID`='INVOICE_CREATION_FORM' AND `ITEM_ID`='BACK_BTN' AND `PARENT_ID`='COMPOSITE_FIELD389';
UPDATE `form_item_definition` SET `MAX_LENGTH` = '20' WHERE `FORM_ID` = 'INVOICE_ITEMS_FORM' and `ITEM_ID` = 'PRODUCT_HSN_CODE' and `PARENT_ID` = 'PANEL_03';
UPDATE `form_item_definition` SET `MIN_LENGTH` = '0', `MAX_LENGTH` = '20' WHERE `FORM_ID` = 'SERVICE_INVOICE_ITEMS_FORM' and `ITEM_ID` = 'SAC_CODE' and `PARENT_ID` = 'SERVICE_DETAILS_PANEL_ITEM';
UPDATE `form_item_definition` SET `MAX_LENGTH` = '20' WHERE `FORM_ID` = 'INVOICE_ITEMS_FORM1' and `ITEM_ID` = 'SAC_CODE' and `PARENT_ID` = 'PANEL_03';

------------------------GEMOMSUP-2582 : Invoice download URL has shipment number in the query string------------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('INVOICE_ENCRYPTION_CUTOFF', '2020-11-26T00:00:00', 'Y', 'Y');
INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `PRIMARY_IND`, `SECONDARY_1`, `APPEND_CURRENCY_MODE`, `CHANNEL_ID`, `TEMPLATE_ID`) VALUES ('GEM_SERVICE_INVOICE_DETAILS_VIEW', 'displayEncryptedBillingCycleId', 'displayEncryptedBillingCycleId', '12', 'N', 'N', 'Y', 'string', 'N', 'N', 'N', 'NONE', '0', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'NONE', 'A', 'NONE');
INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `PRIMARY_IND`, `SECONDARY_1`, `APPEND_CURRENCY_MODE`, `CHANNEL_ID`, `TEMPLATE_ID`) VALUES ('GEM_SERVICE_INVOICE_DETAILS_VIEW', 'encryptedBillingCycleId', 'encryptedBillingCycleId', '13', 'N', 'N', 'Y', 'string', 'N', 'N', 'N', 'NONE', '0', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'NONE', 'A', 'NONE');

------------------------done on prodcution : 25112020------------------------

------------------------GEMMP-2058 : Services - To have an option to cancel Service during contract period(ongoing contract)------------------------
------------------------GEMFMT-1145 : Notifications For PCM------------------------
alter table `order` add column new_contract_end_date datetime after end_date;
insert into `configproperties` (`key`, `value`, `isCached`, `isActive`) values ('BuyerCancelltionRequestAutoRejectionPeriodInHoursForServiceOrder', '72', 'Y', 'Y');
INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `SORT_COL_ID`, `FILTER_COL_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `SORT_POSITION`, `SORT_ORDER`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `X_SERIES_IND`, `Y_SERIES_IND`, `DATA_SERIES_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `LINKED_SOURCE_AMT`, `LINKED_SOURCE_CCY`, `LOOKUP_FILTER_EXTPARAMS`, `PARENT_COLUMN_ID`, `PRIMARY_IND`, `SECONDARY_1`, `SECONDARY_2`, `SUMMARY_TYPE`, `APPEND_CURRENCY_MODE`, `LINKED_DATA_SERIES`, `CUSTOM_TOOLTEXT`, `CHANNEL_ID`, `PRIORITY`, `TEMPLATE_ID`, `COL_WIDTH_IN_PERCENTAGE`) VALUES ('SERVICES_VIEW', 'newContractEndDate', NULL, NULL, 'newContractEndDate', 30, 'N', 'N', 'Y', NULL, NULL, 'string', 'N', 'N', 'N', 'NONE', 0, 'N', 'N', 'N', NULL, NULL, NULL, 'N', 'N', NULL, NULL, NULL, NULL, 'N', 'N', NULL, NULL, 'NONE', NULL, NULL, 'A', NULL, 'NONE', NULL);

------------------------GEMPRODSUP-12584 : 2813924: Unable to upload tax invoice------------------------
DELETE FROM `form_item_definition` WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='SERVICE_PROVIDED_TO' AND `PARENT_ID`='INVOICE_DETAILS_PANEL_ITEM';
DELETE FROM `form_item_definition` WHERE `FORM_ID`='SERVICE_INVOICE_CREATION_FORM' AND `ITEM_ID`='BILLING_TO' AND `PARENT_ID`='INVOICE_DETAILS_PANEL_ITEM';

------------------------done on prodcution : 02122020------------------------

------------------------GEMFMT-1474 : ICT Handling in contract and fulfilment------------------------
insert into `configproperties` (`key`, `value`, `isCached`, `isActive`) values ('RAISE_PAYMENT_REQUEST_URL', 'http://admin-mkp-int-prod.gemorion.org:31080/pvt/api/shipments/payment_release_request.json', 'Y', 'Y');
create table `ict_payment_release_details` (
   `id` int(11) not null auto_increment,
   `contract_number` varchar(255) not null,
   `shipment_number` int(11) not null,
   `request` text collate utf8_unicode_ci,
   `response` text collate utf8_unicode_ci,
   `is_active` tinyint(1) default '1',
   `createdOn` timestamp not null default current_timestamp,
   `lastUpdatedOn` timestamp not null default current_timestamp on update current_timestamp,
   primary key (`id`)
) ENGINE=InnoDB;

------------------------GEMFMT-1471 : e-Sign Implementation in Fullfilment - Invoice generation/regeneration, supplementary - Goods/Services------------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('eSignFMTAuthToken', ' ChxI7uT39ejx5smkc7y37WDMbkBXCAGd', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('ESIGN_URL_KEY', 'kz7qPD7pIBVCRMh2uQpXH7ojozlbBv9E', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('ESIGN_REQUEST_URL', 'http://esignapi.gem.gov.in:8380/esignservice/api/esignrequest', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('ESIGN_GET_ESIGN_RESPONSE_URL', 'http://esignapi.gem.gov.in:8380/esignservice/api/getesignedresponse', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('ESIGN_GET_STATUS_URL', 'http://esignapi.gem.gov.in:8380/esignservice/api/getstatus', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('ESIGN_RESPONSE_BASE_URL', 'https://fulfilment.gem.gov.in/fulfilment/eSign?transactionId=', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('FILE_STORE_BASE_PATH', '/nfs_data', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('UNSIGNED_SUFFIX', '_unsigned_', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('SIGNED_SUFFIX', '_signed', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('UNSIGNED_PDF_STORE_PATH', '/esign/fmt-e_sign/un_signed', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('SIGNED_PDF_STORE_PATH', '/esign/fmt-e_sign/signed', 'Y', 'Y');
ALTER TABLE shipmentnotification ADD COLUMN `is_esign_done` TINYINT(1) NULL DEFAULT 0;
update shipmentnotification set is_esign_done = 1;
ALTER TABLE service_invoice_notification ADD COLUMN is_esign_done TINYINT(1) DEFAULT 0;
update service_invoice_notification set is_esign_done = 1;
INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `SORT_COL_ID`, `FILTER_COL_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `SORT_POSITION`, `SORT_ORDER`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `X_SERIES_IND`, `Y_SERIES_IND`, `DATA_SERIES_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `LINKED_SOURCE_AMT`, `LINKED_SOURCE_CCY`, `LOOKUP_FILTER_EXTPARAMS`, `PARENT_COLUMN_ID`, `PRIMARY_IND`, `SECONDARY_1`, `SECONDARY_2`, `SUMMARY_TYPE`, `APPEND_CURRENCY_MODE`, `LINKED_DATA_SERIES`, `CUSTOM_TOOLTEXT`, `CHANNEL_ID`, `PRIORITY`, `TEMPLATE_ID`, `COL_WIDTH_IN_PERCENTAGE`) VALUES ('GEM_SERVICE_INVOICE_DETAILS_VIEW', 'displayEsignDocuments', NULL, NULL, 'displayEsignDocuments', 14, 'N', 'N', 'Y', NULL, NULL, 'string', 'N', 'N', 'N', 'NONE', 0, 'N', 'N', 'N', NULL, NULL, NULL, 'N', 'N', NULL, NULL, NULL, NULL, 'N', 'N', NULL, NULL, 'NONE', NULL, NULL, 'A', NULL, 'NONE', NULL);

------------------------done on prodcution : 16122020------------------------

------------------------GEMPRODSUP-12798 : Maruti Suzuki-Not able to generate GeM invoice------------------------
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `VALIDATION_TYPE`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `RESIZABLE_IND`, `LABEL_ALIGN_TYPE`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM', 'CESS_AMOUNT', 'PANEL_03', '23', '5', 'CESS_AMOUNT', 'Cess Amount ( &#8377; )', '100', 'fulfilment', '0', '1000', 'POSITIVE', 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'top', 'Y', 'N', 'A', 'N', 'N');
UPDATE `form_item_definition` SET `POSITION` = '24' WHERE `FORM_ID` = 'INVOICE_ITEMS_FORM' and `ITEM_ID` = 'CESS_IN_QUANTUM' and `PARENT_ID` = 'PANEL_03';
UPDATE `form_item_definition` SET `POSITION` = '25' WHERE `FORM_ID` = 'INVOICE_ITEMS_FORM' and `ITEM_ID` = 'CESS' and `PARENT_ID` = 'PANEL_03';
UPDATE `form_item_definition` SET `POSITION` = '26' WHERE `FORM_ID` = 'INVOICE_ITEMS_FORM' and `ITEM_ID` = 'PRODUCT_HSN_CODE' and `PARENT_ID` = 'PANEL_03';
UPDATE `form_item_definition` SET `POSITION` = '27' WHERE `FORM_ID` = 'INVOICE_ITEMS_FORM' and `ITEM_ID` = 'GST_UQ_NAME' and `PARENT_ID` = 'PANEL_03';
UPDATE `form_item_definition` SET `VALIDATION_TYPE` = 'INTEGER' WHERE `FORM_ID` = 'INVOICE_ITEMS_FORM' and `ITEM_ID` = 'ROUNDING_OFF' and `PARENT_ID` = 'PANEL_03';

------------------------done on prodcution : 23122020------------------------

------------------------GEMFMT-1417 : Service fulfillment & delivery acceptance for Quantity bound------------------------
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'supplied_qty', 'PANEL_03', 10, 5, NULL, 'Supplied Quantity', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_21', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'ADD_ON_22', 'PANEL_03', 12, 2, NULL, 'Add On 3', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, NULL, NULL, 'POSITIVE', NULL, NULL, 'N', 'N', 'N', 'Y', 'Y', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');

------------------------GEMFMT-1472 : Add the GST invoice changes for time bound services------------------------
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `PLAIN_LBL`, `ANCHOR`, `BUNDLE_KEY`, `VALIDATION_TYPE`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `RESIZABLE_IND`, `LABEL_ALIGN_TYPE`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('SERVICE_INVOICE_ITEMS_FORM', 'CESS_AMOUNT', 'SERVICE_DETAILS_PANEL_ITEM', '12', '5', 'Cess Amount ( &#8377; )', '100', 'fulfilment', 'POSITIVE', 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'top', 'Y', 'N', 'A', 'N', 'N');
UPDATE `form_item_definition` SET `POSITION` = '13' WHERE `FORM_ID` = 'SERVICE_INVOICE_ITEMS_FORM' and `ITEM_ID` = 'CESS_PER_QUANTUM' and `PARENT_ID` = 'SERVICE_DETAILS_PANEL_ITEM';
UPDATE `form_item_definition` SET `POSITION` = '14' WHERE `FORM_ID` = 'SERVICE_INVOICE_ITEMS_FORM' and `ITEM_ID` = 'CESS' and `PARENT_ID` = 'SERVICE_DETAILS_PANEL_ITEM';
UPDATE `form_item_definition` SET `POSITION` = '15' WHERE `FORM_ID` = 'SERVICE_INVOICE_ITEMS_FORM' and `ITEM_ID` = 'SAC_CODE' and `PARENT_ID` = 'SERVICE_DETAILS_PANEL_ITEM';
UPDATE `form_item_definition` SET `POSITION` = '16' WHERE `FORM_ID` = 'SERVICE_INVOICE_ITEMS_FORM' and `ITEM_ID` = 'OTHER_CHARGES' and `PARENT_ID` = 'SERVICE_DETAILS_PANEL_ITEM';
UPDATE `form_item_definition` SET `POSITION` = '17' WHERE `FORM_ID` = 'SERVICE_INVOICE_ITEMS_FORM' and `ITEM_ID` = 'SLA_PENALTIES' and `PARENT_ID` = 'SERVICE_DETAILS_PANEL_ITEM';
UPDATE `form_item_definition` SET `POSITION` = '18' WHERE `FORM_ID` = 'SERVICE_INVOICE_ITEMS_FORM' and `ITEM_ID` = 'OTHER_CHARGES_REMARKS' and `PARENT_ID` = 'SERVICE_DETAILS_PANEL_ITEM';
UPDATE `form_item_definition` SET `VALIDATION_TYPE` = 'INTEGER' WHERE `FORM_ID` = 'SERVICE_INVOICE_ITEMS_FORM' and `ITEM_ID` = 'ROUNDING_OFF' and `PARENT_ID` = 'SERVICE_DETAILS_PANEL_ITEM';
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `VALIDATION_TYPE`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `RESIZABLE_IND`, `LABEL_ALIGN_TYPE`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_ITEMS_FORM1', 'CESS_AMOUNT', 'PANEL_03', '26', '5', 'CESS_AMOUNT', 'Cess Amount ( &#8377; )', '100', 'fulfilment', '0', '1000', 'POSITIVE', 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'top', 'Y', 'N', 'A', 'N', 'N');
UPDATE `form_item_definition` SET `POSITION` = '27' WHERE `FORM_ID` = 'INVOICE_ITEMS_FORM1' and `ITEM_ID` = 'CESS_IN_QUANTUM' and `PARENT_ID` = 'PANEL_03';
UPDATE `form_item_definition` SET `POSITION` = '28' WHERE `FORM_ID` = 'INVOICE_ITEMS_FORM1' and `ITEM_ID` = 'CESS' and `PARENT_ID` = 'PANEL_03';
UPDATE `form_item_definition` SET `POSITION` = '29',VALIDATION_TYPE = 'ALPHANUMERIC' WHERE `FORM_ID` = 'INVOICE_ITEMS_FORM1' and `ITEM_ID` = 'SAC_CODE' and `PARENT_ID` = 'PANEL_03';

------------------------done on prodcution : 29122020------------------------

------------------------GEMFMT-1519 : e-sign implementation on contract - Seller side------------------------
------------------------GEMFMT-1543 : Bypass e-sign by Seller for defence contracts------------------------
alter table `order` add column additional_details text;
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('ESIGN_REQUEST_CONTRACT_URL', 'http://contractapi.gem.gov.in:8180/contract/rest/contract/eSignRequest', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('ESIGN_CONTRACT_RESPONSE_URL', 'http://contractapi.gem.gov.in:8180/contract/rest/contract/getEsignedResponse', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('ESIGN_RESPONSE_ORDER_ACCEPTANCE_BASE_URL', 'https://fulfilment.gem.gov.in/fulfilment/eSignOrderAccerptance?transactionId=', 'Y', 'Y');

------------------------GEMPORTAL-919 : Gem seller App testing------------------------
alter table query_details add column extra_params text after query_params;
INSERT INTO `query_details` (`query_details_id`, `query_id`, `auth_token`, `query`, `query_params`, `extra_params`, `additional_params`, `query_consumers`, `ds_name`, `isActive`) VALUES (11, 1011, 'a2369958a9645eac52b58a8134e2ef5a', '(select \'PENDING ACTION\' AS \'ACTION\', count(*) AS \'COUNT\' from `order` where wfStatus in (\'WaitingForEpbgConfirmation\', \'WaitingForPaymentConfirmation\', \'WaitingForSellerConfirmation\', \'WaitingForSellerPayment\') AND offering_type=\'goods\' AND organization_id=\'#organization_id#\') union (select \'DELIVERY ACTION\' AS \'ACTION\', count(*) AS \'COUNT\' from `order` where wfStatus in (\'FullfillmentInProgress\') AND offering_type=\'goods\' AND organization_id=\'#organization_id#\') union (select \'TRANSACTION ACTION\' AS \'ACTION\', count(*) AS \'COUNT\' from `order` where wfStatus in (\'WaitingForEpbgConfirmation\', \'WaitingForPaymentConfirmation\', \'WaitingForSellerPayment\') AND offering_type=\'goods\' AND organization_id=\'#organization_id#\') union (select \'INVOICES ACTION\' AS \'ACTION\', count(*) AS \'COUNT\' from `order` where wfStatus in (\'OrderAccepted\',\'CancellationRequestedByBuyer\',\'ContractChangeRequested\') AND offering_type=\'goods\' AND organization_id=\'#organization_id#\')', NULL, '[{"columnName":"organization_id","isMandatory":"Y","alias":"#organization_id#"}]', NULL, 'SELLER-MOBILE-APP', 'DS_FULFILMENT', 'Y');

------------------------done on prodcution : 08012021------------------------

------------------------GEMMP-4993 : Contract Amendment- Delivery Period Amendment (Buyer initiated )------------------------
CREATE TABLE `order_amendment_details` (
   `id` int(11) NOT NULL AUTO_INCREMENT,
   `contract_number` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
   `mkp_reference_id` int(11) DEFAULT NULL,
   `amendment_number` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
   `amendment_initiated_date` datetime NOT NULL,
   `amendment_initiated_by` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci DEFAULT NULL,
   `amendment_type` varchar(50) CHARACTER SET utf8 COLLATE utf8_unicode_ci DEFAULT NULL,
   `amendment_letter_url` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
   `additional_details` text CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
   `is_active` tinyint(1) DEFAULT '1',
   `seller_accepted` tinyint(1) DEFAULT NULL,
   `createdOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
   `lastUpdatedOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
   PRIMARY KEY (`id`),
   KEY `idx_contractNum` (`contract_number`)
 ) ENGINE=InnoDB DEFAULT CHARSET=latin1;

insert into configproperties (`key`, `value`, isCached, isActive) values ('infiStoreSellerConsentURL', 'http://admin-mkp-int-prod.gemorion.org:31080/pvt/api/purchases/store_seller_consent_on_amendment.json', 'Y', 'Y');

------------------------done on prodcution : 28012021------------------------

------------------------GEMPRODSUP-13313 : Fwd: Zero Freight selection by buyer & no option to cancel the order------------------------
INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `LINKED_SOURCE_AMT`, `PRIMARY_IND`, `SECONDARY_1`, `APPEND_CURRENCY_MODE`, `CHANNEL_ID`, `TEMPLATE_ID`) VALUES ('ORDERS_VIEW2', 'showFrieghtItensiveOption', 'showFrieghtItensiveOption', '34', 'N', 'N', 'Y', 'string', 'N', 'N', 'N', 'NONE', '0', 'N', 'N', 'N', 'N', 'N', NULL, 'N', 'N', 'NONE', 'A', 'NONE');
INSERT INTO `view_column_definition` (`VIEW_ID`, `COLUMN_ID`, `COLUMN_DISPLAY_NM_KEY`, `POSITION`, `POSITION_FIXED_IND`, `MANDATORY_IND`, `VISIBLE_IND`, `DATA_TYPE`, `HIDDEN_IND`, `SORTABLE_IND`, `GROUPABLE_IND`, `REL_POS_IN_GRP`, `POS_IN_GRP`, `MANDATORY_IN_GRP_IND`, `IS_GROUPED`, `DRILL_DOWN_IND`, `FILTERING_ENABLED_IND`, `IS_DISABLED`, `PRIMARY_IND`, `SECONDARY_1`, `APPEND_CURRENCY_MODE`, `CHANNEL_ID`, `TEMPLATE_ID`) VALUES ('SERVICES_VIEW', 'showFrieghtItensiveOption', 'showFrieghtItensiveOption', '34', 'N', 'N', 'Y', 'string', 'N', 'N', 'N', 'NONE', '0', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'NONE', 'A', 'NONE');

------------------------done on prodcution : 17022021------------------------

------------------------GEMFMT-1516 : PVC request initiated by Seller at the time of Invoicing------------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('FMT_PVC_DOC_URL', 'fds?pvcDoc=', 'Y', 'Y');
INSERT INTO `widget_definition` (`WIDGET_ID`, `DEFAULT_VIEW_ID`, `OD_USER_NO`, `OD_GCIF`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `CONTAINER_FLAG`, `LAYOUT`, `WGT_DISPLAY_NM`, `CLIENT_DEVICE`, `EXTERNAL_IND`, `IN_CATALOGUE_IND`, `NEW_APP_IND`, `NO_OF_ROWS`, `OD_FUNCTION`, `THIRD_PARTY_IND`, `UPGRADE_IND`, `WGT_HT_IN_PIXELS`, `WGT_RESIZE_IND`, `APPS_IN_A_ROW`, `WIDGET_HEADER_IND`, `CHANNEL_ID`, `BUNDLE_KEY`) VALUES ('PVC_UPLOAD_APP', 'PVC_UPLOAD_VIEW', '-1', '-1', 'CUSER', 'CUSER', 'N', '', 'PVC_UPLOAD_APP', NULL, 'N', 'N', 'N', NULL, 'VSBLTY', 'N', 'N', NULL, 'N', NULL, 'N', 'A', 'fulfilment');
INSERT INTO `widget_definition_tool_pref` (`WIDGET_ID`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `HISTORY_IND`, `FILTER_IND`, `PULL_OUT_IND`, `PRINT_IND`, `EXP_TO_EXCEL_IND`, `EXP_TO_JPG_IND`, `CUSTOMIZE_IND`, `HELP_IND`, `REFRESH_IND`, `EXP_TO_PDF_IND`, `EXP_TO_CSV_IND`, `CHART_TOOL_IND`, `COLLAPSE_IND`, `EXP_TO_RTF_IND`, `HIGHLIGHT_IND`, `MAXIMIZE_IND`, `SHOW_AS_TOOLBAR_IND`, `CUSTOM_TOOLS_ID`) VALUES ('PVC_UPLOAD_APP', 'CUSER', 'CUSER', 'N', 'Y', 'N', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'N', 'Y', 'Y', 'Y');
INSERT INTO `view_definition` (`VIEW_ID`, `VIEW_DISPLAY_NM`, `DEFAULT_VIEW_IND`, `INSTRUCTION_CLASS`, `PARENT_VIEW_ID`, `PRODUCT`, `SUB_PRODUCT`, `USER_NO`, `GCIF`, `RECORDS_PER_PAGE`, `SQL_PARAM_MAP_ID`, `OVERRIDDEN_FLAG`, `SYSTEM_VIEW_ID`, `FILTER_ENABLED`, `COLUMN_ORDERING`, `GROUPING_ENABLED_IND`, `VIEW_TYPE`, `CHART_TYPE`, `CONTEXT_ACTION_IND`, `CONTEXT_COLUMN`, `DATA_SRC_ID`, `DETAIL_ACTION_IND`, `DISPLAY_TOTAL_RESULT_IND`, `FUNCTION_CODE`, `GLOBAL_DATE_FILTER_IND`, `GROUP_HEADER_REQD_IND`, `HIGHLIGHT_IND`, `INIT_COLLAPSED`, `INIT_GROUP_STAGE`, `IS_DATA_CACHED`, `IS_GROUP_MODIFIABLE`, `IS_SUMMARY_REQUIRED`, `SELECTION_TYPE`, `DATA_CACHE_SCOPE`, `DETAIL_MSG_IND`, `DETAIL_MSG_LBL`, `INITIAL_RECORDS_COUNT`, `CHART_YAXIS_MAX`, `CHART_YAXIS_MIN`, `CHART_NO_TREAD_LINES`, `LOGO_URL`, `LOGO_PROPERTY`, `BORDER_IND`, `SWITCHING_CHARTS`, `BUNDLE_KEY`, `RESPONSIVE_TEMPLATE`, `TEMPLATE_ID`, `AUTOLOAD_IND`, `COMPACT_VIEW_IND`) VALUES ('PVC_UPLOAD_VIEW', 'Upload PVC Document', 'Y', 'DEFAULT', NULL, 'CUSER', 'CUSER', '-1', '-1', NULL, NULL, NULL, 'PVC_UPLOAD_VIEW', 'N', 'N', 'N', 'FORM', NULL, 'N', 'N', 'PVC_UPLOAD_FORM', 'Y', 'N', 'VSBLTY', 'N', 'N', 'N', 'N', 'CA', 'N', 'N', 'N', NULL, 'INSTANCE', 'N', NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', NULL, 'fulfilment', NULL, 'NONE', 'Y', NULL);
INSERT INTO `view_definition_tool_pref` (`VIEW_ID`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `HISTORY_IND`, `FILTER_IND`, `PULL_OUT_IND`, `PRINT_IND`, `EXP_TO_EXCEL_IND`, `EXP_TO_JPG_IND`, `CUSTOMIZE_IND`, `HELP_IND`, `REFRESH_IND`, `EXP_TO_PDF_IND`, `EXP_TO_CSV_IND`, `CHART_TOOL_IND`, `COLLAPSE_IND`, `EXP_TO_RTF_IND`, `HIGHLIGHT_IND`, `MAXIMIZE_IND`, `SHOW_AS_TOOLBAR_IND`, `CUSTOM_TOOLS_ID`) VALUES ('PVC_UPLOAD_VIEW', 'CUSER', 'CUSER', 'N', 'Y', 'N', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'N', 'Y', 'Y', NULL);
INSERT INTO `form_definition` (`FORM_ID`, `FORM_DESC`, `FORM_TITLE`, `LAYOUT`, `TOTAL_COLUMNS`, `BUNDLE_KEY`, `DATASOURCE_CLASS`, `FORM_LOGO`, `LABEL_ALIGN_TYPE`, `INITIAL_MULTIPLICITY`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`) VALUES ('PVC_UPLOAD_FORM', 'PVC Upload Form', 'PVC Upload Form', 'STACK', 2, 'fulfilment', 'com.intellectdesign.canvas.formdefinition.addinfo.DefaultAdditionalDataSupport', NULL, NULL, NULL, 'A', NULL);
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('PVC_UPLOAD_FORM', 'PANEL_ITEM_PVC', 'PVC_UPLOAD_FORM', 1, 19, '', 'Panel Field', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, '4', '', '2', '', NULL, NULL, 'N', 'Y', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('PVC_UPLOAD_FORM', 'PVC_UPLOAD_FILE', 'PANEL_ITEM_PVC', 2, 23, '', 'Upload PVC Document', NULL, '100', 'fulfilment', '0', '1', NULL, NULL, NULL, '', '4', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'pdf', 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('PVC_UPLOAD_FORM', 'UPLOAD_HELP_TEXT', 'PANEL_ITEM_PVC', 3, 11, 'Upload', 'Supported File Format: .pdf (Max Size: 5 MB)', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '3', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', '', 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('PVC_UPLOAD_FORM', 'PVC_UPLOAD_DOC_BUTTON', 'PANEL_ITEM_PVC', 4, 16, 'Upload', 'Upload', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '1', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', '', 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('PVC_UPLOAD_FORM', 'PVC_UPLOAD_SUBMIT_BUTTON', 'PVC_UPLOAD_FORM', 5, 16, 'Submit', 'Submit', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '2', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', '', 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('INVOICE_CREATION_FORM', 'PVC_LB', 'INVOICE_CREATION_FORM', 49, 11, 'PVC_LB_NM', '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, '', 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'Y', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');

------------------------done on prodcution : 24022021------------------------

------------------------GEMPRODSUP-13365 : 3184207: Re: Problems faced while generating invoice on GeM portal against order------------------------
UPDATE form_item_definition SET ITEM_TYPE = '5' WHERE FORM_ID = 'INVOICE_ITEMS_FORM1' and ITEM_ID = 'CESS_RATE' and PARENT_ID = 'PANEL_03';

------------------------done on prodcution : 03032021------------------------

------------------------GEMFMT-1493 : Contract Amendment- Delivery Period Amendment (Seller initiated )------------------------
alter table `order_amendment_details` add column `reject_reason` varchar(255) null after `additional_details`, add column `is_amendment_accepted_by_buyer` TINYINT(1) null after `reject_reason`;
alter table `order_amendment_details` add column `seller_request` text after `additional_details`, add column `seller_response` text after `seller_request`, add column `buyer_request` text after `seller_response`, add column `buyer_response` text after `buyer_request`;
alter table order_amendment_details modify additional_details text;
INSERT INTO `workspace_definition` (`WORKSPACE_ID`, `LAYOUT`, `WORKSPACE_DISPLAY_NM`, `OD_USER_NO`, `OD_GCIF`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `POSITION`, `SYSTEM_WORKSPACE_IND`, `WORKSPACE_ACTIVATE_HANDLER`, `CUSTOMSPACE_BLOCKPOSITION`, `TFD_REQ`, `CHANNEL_ID`, `BUNDLE_KEY`) VALUES ('GEM_ORDER_AMENDMENT_SUMMARY', 'STACK', 'NEW INVOICE', '-1', '-1', 'CUSER', 'CUSER', 3, 'Y', NULL, NULL, NULL, 'A', 'fulfilment');
INSERT INTO `workspace_layout_map` (`LAYOUT_ID`, `WORKSPACE_ID`, `POSITION`, `PARENT_LAYOUT`) VALUES ('GEM_ORDER_AMENDMENT_SUM_SWS', 'GEM_ORDER_AMENDMENT_SUMMARY', 1, NULL);
INSERT INTO `layout_definition` (`LAYOUT_ID`, `LAYOUT`, `LAYOUT_DISPLAY_NM`, `OD_USER_NO`, `OD_GCIF`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `PROPORTION`, `CONTEXT_APP_WIDGET`, `IS_PARENT_IND`, `CHANNEL_ID`, `BUNDLE_KEY`) VALUES ('GEM_ORDER_AMENDMENT_SUM_SWS', 'STACK', 'GEM_ORDER_AMENDMENT_SUM_SWS', '-1', '-1', 'CUSER', 'CUSER', '100', NULL, 'N', 'A', 'fulfilment');
INSERT INTO `layout_widget_map` (`WIDGET_ID`, `LAYOUT_ID`, `POSITION`, `BLOCK_POSITION`, `CLOSED_IND`, `DEFAULT_WIDGET_IND`) VALUES ('ORDER_AMENDMENT_DETAILS_APP', 'GEM_ORDER_AMENDMENT_SUM_SWS', 1, NULL, 'N', 'N');
INSERT INTO `widget_definition` (`WIDGET_ID`, `DEFAULT_VIEW_ID`, `OD_USER_NO`, `OD_GCIF`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `CONTAINER_FLAG`, `LAYOUT`, `WGT_DISPLAY_NM`, `CLIENT_DEVICE`, `EXTERNAL_IND`, `IN_CATALOGUE_IND`, `NEW_APP_IND`, `NO_OF_ROWS`, `OD_FUNCTION`, `THIRD_PARTY_IND`, `UPGRADE_IND`, `WGT_HT_IN_PIXELS`, `WGT_RESIZE_IND`, `APPS_IN_A_ROW`, `WIDGET_HEADER_IND`, `CHANNEL_ID`, `BUNDLE_KEY`) VALUES ('ORDER_AMENDMENT_DETAILS_APP', 'ORDER_AMENDMENT_DETAILS_VIEW', '-1', '-1', 'CUSER', 'CUSER', 'N', '', 'SERVICE_INVOICE_FORM_APP1', NULL, 'N', 'N', 'N', NULL, 'VSBLTY', 'N', 'N', NULL, 'N', NULL, 'N', 'A', 'fulfilment');
INSERT INTO `widget_definition_tool_pref` (`WIDGET_ID`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `HISTORY_IND`, `FILTER_IND`, `PULL_OUT_IND`, `PRINT_IND`, `EXP_TO_EXCEL_IND`, `EXP_TO_JPG_IND`, `CUSTOMIZE_IND`, `HELP_IND`, `REFRESH_IND`, `EXP_TO_PDF_IND`, `EXP_TO_CSV_IND`, `CHART_TOOL_IND`, `COLLAPSE_IND`, `EXP_TO_RTF_IND`, `HIGHLIGHT_IND`, `MAXIMIZE_IND`, `SHOW_AS_TOOLBAR_IND`, `CUSTOM_TOOLS_ID`) VALUES ('ORDER_AMENDMENT_DETAILS_APP', 'CUSER', 'CUSER', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N');
INSERT INTO `view_definition` (`VIEW_ID`, `VIEW_DISPLAY_NM`, `DEFAULT_VIEW_IND`, `INSTRUCTION_CLASS`, `PARENT_VIEW_ID`, `PRODUCT`, `SUB_PRODUCT`, `USER_NO`, `GCIF`, `RECORDS_PER_PAGE`, `SQL_PARAM_MAP_ID`, `OVERRIDDEN_FLAG`, `SYSTEM_VIEW_ID`, `FILTER_ENABLED`, `COLUMN_ORDERING`, `GROUPING_ENABLED_IND`, `VIEW_TYPE`, `CHART_TYPE`, `CONTEXT_ACTION_IND`, `CONTEXT_COLUMN`, `DATA_SRC_ID`, `DETAIL_ACTION_IND`, `DISPLAY_TOTAL_RESULT_IND`, `FUNCTION_CODE`, `GLOBAL_DATE_FILTER_IND`, `GROUP_HEADER_REQD_IND`, `HIGHLIGHT_IND`, `INIT_COLLAPSED`, `INIT_GROUP_STAGE`, `IS_DATA_CACHED`, `IS_GROUP_MODIFIABLE`, `IS_SUMMARY_REQUIRED`, `SELECTION_TYPE`, `DATA_CACHE_SCOPE`, `DETAIL_MSG_IND`, `DETAIL_MSG_LBL`, `INITIAL_RECORDS_COUNT`, `CHART_YAXIS_MAX`, `CHART_YAXIS_MIN`, `CHART_NO_TREAD_LINES`, `LOGO_URL`, `LOGO_PROPERTY`, `BORDER_IND`, `SWITCHING_CHARTS`, `BUNDLE_KEY`, `RESPONSIVE_TEMPLATE`, `TEMPLATE_ID`, `AUTOLOAD_IND`, `COMPACT_VIEW_IND`) VALUES ('ORDER_AMENDMENT_DETAILS_VIEW', 'ORDER_AMENDMENT_DETAILS_VIEW', 'Y', 'DEFAULT', NULL, 'CUSER', 'CUSER', '-1', '-1', 45, NULL, NULL, 'ORDER_AMENDMENT_DETAILS_VIEW', 'N', 'Y', 'N', 'FORM', NULL, 'N', 'N', 'ORDER_AMENDMENT_DETAILS_FORM', 'Y', 'N', 'VSBLTY', 'N', 'N', 'N', 'N', 'CA', 'N', 'N', 'N', NULL, NULL, 'N', NULL, 0, 0, 0, 0, NULL, NULL, 'N', NULL, 'fulfilment', NULL, 'NONE', 'Y', NULL);
INSERT INTO `view_definition_tool_pref` (`VIEW_ID`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `HISTORY_IND`, `FILTER_IND`, `PULL_OUT_IND`, `PRINT_IND`, `EXP_TO_EXCEL_IND`, `EXP_TO_JPG_IND`, `CUSTOMIZE_IND`, `HELP_IND`, `REFRESH_IND`, `EXP_TO_PDF_IND`, `EXP_TO_CSV_IND`, `CHART_TOOL_IND`, `COLLAPSE_IND`, `EXP_TO_RTF_IND`, `HIGHLIGHT_IND`, `MAXIMIZE_IND`, `SHOW_AS_TOOLBAR_IND`, `CUSTOM_TOOLS_ID`) VALUES ('ORDER_AMENDMENT_DETAILS_VIEW', 'CUSER', 'CUSER', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'N');
INSERT INTO `form_definition` (`FORM_ID`, `FORM_DESC`, `FORM_TITLE`, `LAYOUT`, `TOTAL_COLUMNS`, `BUNDLE_KEY`, `DATASOURCE_CLASS`, `FORM_LOGO`, `LABEL_ALIGN_TYPE`, `INITIAL_MULTIPLICITY`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`) VALUES ('ORDER_AMENDMENT_DETAILS_FORM', 'This is a Test Form', 'Test Form', 'STACK', 1, 'fulfilment', 'com.intellectdesign.canvas.formdefinition.addinfo.DefaultAdditionalDataSupport', '', 'top', NULL, 'A', NULL);
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('ORDER_AMENDMENT_DETAILS_FORM', 'WIDGET_ITEM854', 'ORDER_AMENDMENT_DETAILS_FORM', 1, 15, '', '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, 'INVOICE_TEMPLATE_APP', 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'Y', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('ORDER_AMENDMENT_DETAILS_FORM', 'AMENDMENT_TYPE', 'ORDER_AMENDMENT_DETAILS_FORM', 2, 3, '', 'Amendment Type', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', 'DPRefixation,DPPerformanceCumExtension', 'DPRefixation,DPPerformanceCumExtension', 'Y', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('ORDER_AMENDMENT_DETAILS_FORM', 'WIDGET_ITEM_855', 'ORDER_AMENDMENT_DETAILS_FORM', 3, 15, '', '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, 'ORDER_AMENDMENT_TEMPLATE_APP', 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'Y', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('ORDER_AMENDMENT_DETAILS_FORM', 'COMPOSITE_FIELD389', 'ORDER_AMENDMENT_DETAILS_FORM', 5, 12, '', '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'Y', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('ORDER_AMENDMENT_DETAILS_FORM', 'PROCRESS_BTN', 'COMPOSITE_FIELD389', 6, 16, '', 'Submit', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` (`FORM_ID`, `ITEM_ID`, `PARENT_ID`, `POSITION`, `ITEM_TYPE`, `DISPLAY_NM_KEY`, `PLAIN_LBL`, `LAYOUT`, `ANCHOR`, `BUNDLE_KEY`, `MIN_LENGTH`, `MAX_LENGTH`, `MAX_NUM_LINES`, `MAX_CHAR_PER_LINES`, `TOTAL_COLS`, `ROW_SPAN`, `COL_SPAN`, `VALIDATION_TYPE`, `RAW_KEYS`, `RAW_VALUES`, `INCLUDE_SELECT_IND`, `CONTAINER_IND`, `VISIBLE_IND`, `EDITABLE_IND`, `READ_ONLY_IND`, `REQUIRED_IND`, `LOOKUP_IND`, `COLLAPSIBLE_FIRST_IND`, `DS_VIEW_ID`, `DS_KEY_COLUMN_ID`, `DS_VAL_COLUMN_ID`, `WIDGET_ID`, `CONDITIONAL_IND`, `CACHE_DATA_IND`, `VALIDATE_ON_SWITCH_IND`, `CRITERIA_ID_REQ_IND`, `CONTEXT_CONATINER_IND`, `HIDE_LABEL`, `MULTI_LANG_IND`, `UPLOAD_FILE_FORMATS`, `RESIZABLE_IND`, `LINKED_CURR_COL`, `LABEL_ALIGN_TYPE`, `APPEND_CURRENCY_MODE`, `INITIAL_MULTIPLICITY`, `PRINT_REQUIRED_IND`, `TOGGLE_IND`, `CHANNEL_ID`, `LABEL_CHAR_COUNT`, `HELP_ICON_IND`, `COPY_PASTE_IND`) VALUES ('ORDER_AMENDMENT_DETAILS_FORM', 'BACK_BTN', 'COMPOSITE_FIELD389', 7, 16, '', 'Cancel', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `widget_definition` (`WIDGET_ID`, `DEFAULT_VIEW_ID`, `OD_USER_NO`, `OD_GCIF`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `CONTAINER_FLAG`, `LAYOUT`, `WGT_DISPLAY_NM`, `CLIENT_DEVICE`, `EXTERNAL_IND`, `IN_CATALOGUE_IND`, `NEW_APP_IND`, `NO_OF_ROWS`, `OD_FUNCTION`, `THIRD_PARTY_IND`, `UPGRADE_IND`, `WGT_HT_IN_PIXELS`, `WGT_RESIZE_IND`, `APPS_IN_A_ROW`, `WIDGET_HEADER_IND`, `CHANNEL_ID`, `BUNDLE_KEY`) VALUES ('ORDER_AMENDMENT_TEMPLATE_APP', 'ORDER_AMENDMENT_TEMPLATE_APP', '-1', '-1', 'CUSER', 'CUSER', 'N', NULL, 'INVOICE_TEMPLATE_APP', NULL, 'N', 'N', 'N', NULL, 'VSBLTY', 'N', 'N', NULL, 'N', NULL, 'N', 'A', 'fulfilment');
INSERT INTO `widget_definition_tool_pref` (`WIDGET_ID`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `HISTORY_IND`, `FILTER_IND`, `PULL_OUT_IND`, `PRINT_IND`, `EXP_TO_EXCEL_IND`, `EXP_TO_JPG_IND`, `CUSTOMIZE_IND`, `HELP_IND`, `REFRESH_IND`, `EXP_TO_PDF_IND`, `EXP_TO_CSV_IND`, `CHART_TOOL_IND`, `COLLAPSE_IND`, `EXP_TO_RTF_IND`, `HIGHLIGHT_IND`, `MAXIMIZE_IND`, `SHOW_AS_TOOLBAR_IND`, `CUSTOM_TOOLS_ID`) VALUES ('ORDER_AMENDMENT_TEMPLATE_APP', 'CUSER', 'CUSER', 'N', 'Y', 'N', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'N', 'Y', 'Y', 'N');
INSERT INTO `view_definition` (`VIEW_ID`, `VIEW_DISPLAY_NM`, `DEFAULT_VIEW_IND`, `INSTRUCTION_CLASS`, `PARENT_VIEW_ID`, `PRODUCT`, `SUB_PRODUCT`, `USER_NO`, `GCIF`, `RECORDS_PER_PAGE`, `SQL_PARAM_MAP_ID`, `OVERRIDDEN_FLAG`, `SYSTEM_VIEW_ID`, `FILTER_ENABLED`, `COLUMN_ORDERING`, `GROUPING_ENABLED_IND`, `VIEW_TYPE`, `CHART_TYPE`, `CONTEXT_ACTION_IND`, `CONTEXT_COLUMN`, `DATA_SRC_ID`, `DETAIL_ACTION_IND`, `DISPLAY_TOTAL_RESULT_IND`, `FUNCTION_CODE`, `GLOBAL_DATE_FILTER_IND`, `GROUP_HEADER_REQD_IND`, `HIGHLIGHT_IND`, `INIT_COLLAPSED`, `INIT_GROUP_STAGE`, `IS_DATA_CACHED`, `IS_GROUP_MODIFIABLE`, `IS_SUMMARY_REQUIRED`, `SELECTION_TYPE`, `DATA_CACHE_SCOPE`, `DETAIL_MSG_IND`, `DETAIL_MSG_LBL`, `INITIAL_RECORDS_COUNT`, `CHART_YAXIS_MAX`, `CHART_YAXIS_MIN`, `CHART_NO_TREAD_LINES`, `LOGO_URL`, `LOGO_PROPERTY`, `BORDER_IND`, `SWITCHING_CHARTS`, `BUNDLE_KEY`, `RESPONSIVE_TEMPLATE`, `TEMPLATE_ID`, `AUTOLOAD_IND`, `COMPACT_VIEW_IND`) VALUES ('ORDER_AMENDMENT_TEMPLATE_APP', 'Order Amendment Template App', 'Y', 'in.gov.gem.fulfilment.OrderDetailsInstruction', NULL, 'CUSER', 'CUSER', '-1', '-1', NULL, 'DEFAULT_VIEW_DATA', 'Y', 'ORDER_AMENDMENT_TEMPLATE_APP', 'Y', 'Y', 'N', 'TEMPLATE', NULL, 'N', 'N', '', 'Y', 'N', 'VSBLTY', 'N', 'N', 'N', NULL, 'CA', 'N', 'N', 'N', NULL, NULL, 'N', NULL, 0, 0, 0, 0, NULL, NULL, 'N', NULL, 'fulfilment', NULL, 'ORDERAMENDMENTFORMAPPTMPL', 'Y', NULL);
INSERT INTO `view_definition_tool_pref` (`VIEW_ID`, `OD_PRODUCT`, `OD_SUB_PRODUCT`, `HISTORY_IND`, `FILTER_IND`, `PULL_OUT_IND`, `PRINT_IND`, `EXP_TO_EXCEL_IND`, `EXP_TO_JPG_IND`, `CUSTOMIZE_IND`, `HELP_IND`, `REFRESH_IND`, `EXP_TO_PDF_IND`, `EXP_TO_CSV_IND`, `CHART_TOOL_IND`, `COLLAPSE_IND`, `EXP_TO_RTF_IND`, `HIGHLIGHT_IND`, `MAXIMIZE_IND`, `SHOW_AS_TOOLBAR_IND`, `CUSTOM_TOOLS_ID`) VALUES ('ORDER_AMENDMENT_TEMPLATE_APP', 'CUSER', 'CUSER', 'N', 'Y', 'N', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'N', 'Y', 'Y', NULL);
INSERT INTO `view_template_master` (`TEMPLATE_ID`, `CHANNEL_ID`, `TEMPLATE_DESC`, `TEMPLATE_CONFIG`) VALUES ('ORDERAMENDMENTFORMAPPTMPL', 'A', 'ORDERAMENDMENTFORMAPPTMPL', 'templates/gem/fulfilment/raiseorderamendment.cttpl');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('infiCreateSellerInitiatedAmendmentURL', 'http://admin-mkp-int-prod.gemorion.org:31080/pvt/api/purchases/create_seller_initiated_amendment.json', 'Y', 'Y');

------------------------done on prodcution : 17032021------------------------

----------------------------GEMPRODSUP-14248------------------------
ALTER TABLE `service_aggregate_cycle` ADD is_active VARCHAR(10) DEFAULT 'Y';
ALTER TABLE `service_billing_cycle`  ADD is_active VARCHAR(10) DEFAULT 'Y';

----------------------------GEMPRODSUP-14248------------------------

----------------------------GEMFMT-1713----------------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('sellerEInvoiceDeclaration', 'http://mkp-int-prod.gemorion.org:31080/gvr/pvt/api/sellers/get_seller_einvoice_declaration.json?external_ref_id=', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('eInvoiceTurnOverAmountLimit', '500000000', 'Y', 'Y');
----------------------------GEMFMT-1713----------------------------
----------------------------GEMFMT-1494----------------------------
ALTER TABLE `order` 
ADD COLUMN `pan_number` VARCHAR(50) NULL AFTER `organization_id`;

ALTER TABLE `seller` 
ADD COLUMN `pan_number` VARCHAR(50) NULL AFTER `organization_id`,
ADD COLUMN `is_pan_verified` VARCHAR(10) NULL AFTER `pan_number`;

ALTER TABLE `ot_seller_amc_details` 
ADD COLUMN `pan_number` VARCHAR(50) NULL AFTER `organization_id`;

ALTER TABLE `ot_seller_amc_ledger_master` 
ADD COLUMN `pan_number` VARCHAR(50) NULL AFTER `organization_id`;

ALTER TABLE `ot_seller_epbg_master` 
ADD COLUMN `pan_number` VARCHAR(50) NULL AFTER `organization_id`;

ALTER TABLE `ot_ledger_rollup` 
ADD COLUMN `pan_number` VARCHAR(50) NULL AFTER `organization_id`;

ALTER TABLE `ot_ledger_master` 
ADD COLUMN `pan_number` VARCHAR(50) NULL AFTER `organization_id`;

ALTER TABLE `ot_challan_master` 
ADD COLUMN `pan_number` VARCHAR(50) NULL AFTER `organization_id`;

ALTER TABLE `ot_seller_amc_details` 
ADD INDEX `idx_panNumber_isActive_amcfy` (`pan_number` ASC, `amc_fy` ASC, `is_active` ASC) VISIBLE;

ALTER TABLE `ot_seller_amc_ledger_master` 
ADD INDEX `idx_panNumber_isActive_amcFy` (`pan_number` ASC, `amc_fy` ASC, `is_active` ASC) VISIBLE;

ALTER TABLE `ot_seller_epbg_master` 
ADD INDEX `idx_panNumber_epbgRef` (`pan_number` ASC, `epbg_reference_number` ASC) VISIBLE;

ALTER TABLE `ot_ledger_rollup` 
ADD INDEX `idx_pan_number` (`pan_number` ASC) VISIBLE;

CREATE TABLE `ot_seller_tds_ledger_master` (
  `id` int NOT NULL AUTO_INCREMENT,
  `organization_id` varchar(255) DEFAULT NULL,
  `pan_number` varchar(50) DEFAULT NULL,
  `reference_number` varchar(255) DEFAULT NULL,
  `base_tc_amount` decimal(14,2) DEFAULT NULL,
  `tc_accumulation` decimal(14,2) DEFAULT NULL,
  `tds_amount` decimal(14,2) DEFAULT NULL,
  `is_threshold_transaction` tinyint(1) DEFAULT '0',
  `is_tds_applicable` tinyint(1) DEFAULT '0',
  `payment_id` varchar(255) DEFAULT NULL,
  `transaction_status` varchar(255) DEFAULT NULL,
  `tds_fy` varchar(20) DEFAULT NULL,
  `tds_certificate_document_path` varchar(1000) DEFAULT NULL,
  `is_active` tinyint(1) DEFAULT '1',
  `createdOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `lastUpdatedOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_panNumber_isActive_tdsFy` (`pan_number`,`is_active`,`tds_fy`),
  KEY `idx_contractNumber` (`reference_number`),
  KEY `idx_payment_id` (`payment_id`)
);

CREATE TABLE `ot_seller_tds_details` (
  `id` int NOT NULL AUTO_INCREMENT,
  `organization_id` varchar(255) DEFAULT NULL,
  `pan_number` varchar(50) DEFAULT NULL,
  `current_tc_accumulation` decimal(14,2) DEFAULT NULL,
  `last_tc_accumulation` decimal(14,2) DEFAULT NULL,
  `is_threshold_passed` tinyint(1) DEFAULT '0',
  `tds_fy` varchar(20) DEFAULT NULL,
  `is_active` tinyint(1) DEFAULT '1',
  `createdOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `lastUpdatedOn` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_panNumber_isActive_tdsFy` (`pan_number`,`is_active`,`tds_fy`)
);

INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('TDS_THRESHOLD_LIMIT', '30000', 'Y', 'Y');

INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('TDS_PERCENTAGE', '0.02', 'Y', 'Y');

ALTER TABLE `order_payment_transaction` 
ADD COLUMN `tds_amount` DECIMAL(14,2) NULL DEFAULT '0.00' AFTER `AMOUNT_WITHOUT_TAX`;

INSERT INTO `workspace_definition` VALUES ('UPLOAD_TDS_DASHBOARD_WS', 'STACK', 'UPLOAD_TDS_DASHBOARD_WS', '-1', '-1', 'CUSER', 'CUSER', 1, 'Y', '', '', '', 'A', 'common');
INSERT INTO `workspace_layout_map` VALUES ('UPLOAD_TDS_DASHBOARD_LAYOUT', 'UPLOAD_TDS_DASHBOARD_WS', 1, NULL);
INSERT INTO `layout_definition` VALUES ('UPLOAD_TDS_DASHBOARD_LAYOUT', 'STACK', 'UPLOAD_TDS_DASHBOARD_LAYOUT', '-1', '-1', 'CUSER', 'CUSER', '100', NULL, 'N', 'A', 'fulfilment');
INSERT INTO `layout_widget_map` VALUES ('UPLOAD_TDS_DASHBOARD_MULTI_APP', 'UPLOAD_TDS_DASHBOARD_LAYOUT', 1, NULL, 'N', 'N');
INSERT INTO `widget_container_map` VALUES ('UPLOAD_TDS_DASHBOARD_MULTI_APP', 'UPLOAD_TDS_DASHBOARD_APP', 1, 'UPLOAD TDS DASHBOARD');
INSERT INTO `widget_container_map` VALUES ('UPLOAD_TDS_DASHBOARD_MULTI_APP', 'UPLOAD_TDS_TEMPLATE_APP', 2, 'UPLOAD TDS Certificate');

INSERT INTO `widget_definition` VALUES ('UPLOAD_TDS_CERTIFICATE_APP', 'UPLOAD_TDS_CERTIFICATE_VIEW', '-1', '-1', 'CUSER', 'CUSER', 'N', '', 'UPLOAD_TDS_CERTIFICATE_APP', NULL, 'N', 'N', 'N', NULL, 'VSBLTY', 'N', 'N', NULL, 'N', NULL, 'N', 'A', 'fulfilment');
INSERT INTO `widget_definition` VALUES ('UPLOAD_TDS_DASHBOARD_APP', 'UPLOAD_TDS_DASHBOARD_VIEW', '-1', '-1', 'CUSER', 'CUSER', 'N', 'STACK', 'UPLOAD_TDS_APP', NULL, 'N', 'N', 'N', NULL, 'VSBLTY', 'N', 'N', NULL, 'N', NULL, 'Y', 'A', 'fulfilment');
INSERT INTO `widget_definition` VALUES ('UPLOAD_TDS_DASHBOARD_MULTI_APP', 'UPLOAD_TDS_DASHBOARD_VIEW', '-1', '-1', 'CUSER', 'CUSER', 'Y', 'STACK', 'UPLOAD_TDS_DASHBOARD_MULTI_APP', NULL, 'N', 'N', 'N', NULL, 'VSBLTY', 'N', 'N', NULL, 'N', NULL, 'N', 'A', 'fulfilment');
INSERT INTO `widget_definition` VALUES ('UPLOAD_TDS_TEMPLATE_APP', 'UPLOAD_TDS_TEMPLATE_VIEW', '-1', '-1', 'CUSER', 'CUSER', 'N', 'STACK', 'UPLOAD_TDS_TEMPLATE_APP_NM', NULL, 'N', 'N', 'N', NULL, 'VSBLTY', 'N', 'N', NULL, 'N', NULL, 'Y', 'A', 'fulfilment');

INSERT INTO `view_definition` VALUES ('UPLOAD_TDS_CERTIFICATE_VIEW', 'Upload TDS  Certificate', 'Y', 'DEFAULT', NULL, 'CUSER', 'CUSER', '-1', '-1', NULL, NULL, NULL, 'UPLOAD_TDS_CERTIFICATE_VIEW', 'N', 'N', 'N', 'FORM', NULL, 'N', 'N', 'UPLOAD_TDS_CERTIFICATE_FORM', 'Y', 'N', 'VSBLTY', 'N', 'N', 'N', 'N', 'CA', 'N', 'N', 'N', NULL, 'INSTANCE', 'N', NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', NULL, 'fulfilment', NULL, 'NONE', 'Y', NULL);
INSERT INTO `view_definition` VALUES ('UPLOAD_TDS_DASHBOARD_VIEW', 'UPLOAD TDS DASHBOARD VIEW', 'Y', 'DEFAULT', NULL, 'CUSER', 'CUSER', '-1', '-1', 45, NULL, NULL, 'UPLOAD_TDS_DASHBOARD_VIEW', 'N', 'N', 'N', 'FORM', NULL, 'N', 'N', 'UPLOAD_TDS_DASHBOARD_FORM', 'Y', 'N', 'VSBLTY', 'N', 'N', 'N', 'N', 'CA', 'N', 'N', 'N', NULL, '', 'N', NULL, 0, 0, 0, 0, NULL, NULL, 'N', NULL, 'fulfilment', NULL, 'NONE', 'Y', NULL);
INSERT INTO `view_definition` VALUES ('UPLOAD_TDS_TEMPLATE_VIEW', 'Upload TDS Certificate', 'Y', 'DEFAULT', NULL, 'CUSER', 'CUSER', '-1', '-1', 45, NULL, NULL, 'UPLOAD_TDS_TEMPLATE_VIEW', 'N', 'Y', 'N', 'TEMPLATE', NULL, 'N', 'N', '', 'Y', 'N', 'VSBLTY', 'N', 'N', 'N', 'N', 'CA', 'N', 'N', 'N', NULL, '', 'N', NULL, 0, 0, 0, 0, NULL, NULL, 'N', NULL, 'fulfilment', NULL, 'UPLOAD_TDS_TEMPLATE', 'Y', NULL);

INSERT INTO `view_definition_tool_pref` VALUES ('UPLOAD_TDS_CERTIFICATE_VIEW', 'CUSER', 'CUSER', 'N', 'N', 'N', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'N', 'Y', 'Y', NULL, 'Y', 'Y', NULL);
INSERT INTO `view_definition_tool_pref` VALUES ('UPLOAD_TDS_DASHBOARD_VIEW', 'CUSER', 'CUSER', 'N', 'Y', 'N', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'N', 'Y', 'Y', 'N');
INSERT INTO `view_definition_tool_pref` VALUES ('UPLOAD_TDS_TEMPLATE_VIEW', 'CUSER', 'CUSER', 'N', 'Y', 'N', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'N', 'Y', 'Y', NULL);

INSERT INTO `form_definition` VALUES ('UPLOAD_TDS_CERTIFICATE_FORM', 'Upload TDS  Certificate Form', 'Upload TDS  Certificate Form', 'STACK', 2, 'fulfilment', 'com.intellectdesign.canvas.formdefinition.addinfo.DefaultAdditionalDataSupport', NULL, NULL, NULL, 'A', NULL);
INSERT INTO `form_definition` VALUES ('UPLOAD_TDS_DASHBOARD_FORM', 'Upload TDS form', 'Upload TDS ', 'TAB', 3, 'fulfilment', 'com.intellectdesign.canvas.formdefinition.addinfo.DefaultAdditionalDataSupport', '', 'top', NULL, 'A', NULL);

INSERT INTO `form_item_definition` VALUES ('UPLOAD_TDS_CERTIFICATE_FORM', 'UPLOAD_TDS_CERTIFICATE_DOC', 'UPLOAD_TDS_PANEL', 2, 23, 'Upload', 'Upload TDS  Certificate Document', NULL, '100', 'fulfilment', '0', '1', NULL, NULL, NULL, '', '4', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', 'pdf', 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('UPLOAD_TDS_CERTIFICATE_FORM', 'UPLOAD_TDS_CERTIFICATE_SUBMIT', 'UPLOAD_TDS_CERTIFICATE_FORM', 4, 16, 'Submit', 'Submit', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '2', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('UPLOAD_TDS_CERTIFICATE_FORM', 'UPLOAD_TDS_CERTIFICATE_TEXT', 'UPLOAD_TDS_PANEL', 3, 11, 'Upload', 'Supported File Format: .pdf (Max Size: 5 MB)', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '3', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', '', 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('UPLOAD_TDS_CERTIFICATE_FORM', 'UPLOAD_TDS_PANEL', 'UPLOAD_TDS_CERTIFICATE_FORM', 1, 19, '', '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, '4', '', '2', '', NULL, NULL, 'N', 'Y', 'Y', 'N', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('UPLOAD_TDS_DASHBOARD_FORM', 'UPLOAD_TDS_FINANCIAL_YEAR', 'UPLOAD_TDS_DASHBOARD_FORM', 1, 3, 'UPLOAD_TDS_FINANCIAL_YEAR', 'Financial Year', '', '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, '', '', 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('UPLOAD_TDS_DASHBOARD_FORM', 'UPLOAD_TDS_QUARTER', 'UPLOAD_TDS_DASHBOARD_FORM', 2, 3, 'UPLOAD_TDS_QUARTER', 'Quarter', '', '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, '1-3,4-6,7-9,10-12', 'Jan-Mar,Apr-June,July-Sep,Oct-Dec', 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('UPLOAD_TDS_DASHBOARD_FORM', 'UPLOAD_TDS_SEARCH_BTN', 'UPLOAD_TDS_DASHBOARD_FORM', 3, 16, 'UPLOAD_TDS_SEARCH_BTN', 'Search', '', '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');

INSERT INTO `view_template_master` VALUES ('UPLOAD_TDS_TEMPLATE', 'A', 'UPLOAD_TDS_TEMPLATE', 'templates/gem/fulfilment/upload_tds_certificate_temp.cttpl');
----------------------------GEMFMT-1494----------------------------
----------------------------GEMFMT-1740----------------------------
INSERT INTO `fulfilment_prod`.`configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('TDS_CUT_OFF_DATE', '2021-08-12T00:00:00', 'Y', 'Y');

ALTER TABLE `order_payment_transaction` 
ADD COLUMN `is_tds_applicable` TINYINT(1) NOT NULL DEFAULT '0' AFTER `is_amc_applicable`;
----------------------------GEMFMT-1740----------------------------
----------------------------GEMPERP-1199----------------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('FMT_PAYMENT_AUTH_TOKEN', 'cc5f38323b5617a2d4c6e00305a72dd8', 'Y', 'Y');
----------------------------GEMPERP-1199----------------------------
----------------------------GEMFMT-1903----------------------------
UPDATE configproperties SET `value` = '200000000' WHERE `key` = 'eInvoiceTurnOverAmountLimit';
----------------------------GEMFMT-1903----------------------------
----------------------------GEMFMT-1902----------------------------
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('0.00', '499999999.99', '0.0050', '0.0900', '0.0900', '0.0000', 'goods', '0.00', 'INTRASTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('500000000.00', '999999999.99', '0.0040', '0.0900', '0.0900', '0.0000', 'goods', '0.00', 'INTRASTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('1000000000.00', '1999999999.99', '0.0030', '0.0900', '0.0900', '0.0000', 'goods', '0.00', 'INTRASTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('2000000000.00', '2999999999.99', '0.0020', '0.0900', '0.0900', '0.0000', 'goods', '0.00', 'INTRASTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('3000000000.00', '4999999999.99', '0.0010', '0.0900', '0.0900', '0.0000', 'goods', '0.00', 'INTRASTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`,`CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('5000000000.00', '10000000000.00', '0.00','0.0900', '0.0900', '0.0000', 'goods', '0.00', 'INTRASTATE', 'Y', '2022-2023');

INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('0.00', '499999999.99', '0.0050', '0.0000', '0.0000', '0.1800', 'goods', '0.00', 'INTERSTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('500000000.00', '999999999.99', '0.0040', '0.0000', '0.0000', '0.1800', 'goods', '0.00', 'INTERSTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('1000000000.00', '1999999999.99', '0.0030', '0.0000', '0.0000', '0.1800', 'goods', '0.00', 'INTERSTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('2000000000.00', '2999999999.99', '0.0020', '0.0000', '0.0000', '0.1800', 'goods', '0.00', 'INTERSTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('3000000000.00', '4999999999.99', '0.0010', '0.0000', '0.0000', '0.1800', 'goods', '0.00', 'INTERSTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('5000000000.00', '10000000000.00', '0.00','0.0000', '0.0000', '0.1800', 'goods', '0.00', 'INTERSTATE', 'Y', '2022-2023');

INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('0.00', '499999999.99', '0.0050', '0.0900', '0.0900', '0.0000', 'services', '0.00', 'INTRASTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('500000000.00', '999999999.99', '0.0040', '0.0900', '0.0900', '0.0000', 'services', '0.00', 'INTRASTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('1000000000.00', '1999999999.99', '0.0030', '0.0900', '0.0900', '0.0000', 'services', '0.00', 'INTRASTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('2000000000.00', '2999999999.99', '0.0020', '0.0900', '0.0900', '0.0000', 'services', '0.00', 'INTRASTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('3000000000.00', '4999999999.99', '0.0010', '0.0900', '0.0900', '0.0000', 'services', '0.00', 'INTRASTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`,`CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('5000000000.00', '10000000000.00', '0.00','0.0900', '0.0900', '0.0000', 'services', '0.00', 'INTRASTATE', 'Y', '2022-2023');

INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('0.00', '499999999.99', '0.0050', '0.0000', '0.0000', '0.1800', 'services', '0.00', 'INTERSTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('500000000.00', '999999999.99', '0.0040', '0.0000', '0.0000', '0.1800', 'services', '0.00', 'INTERSTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('1000000000.00', '1999999999.99', '0.0030', '0.0000', '0.0000', '0.1800', 'services', '0.00', 'INTERSTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('2000000000.00', '2999999999.99', '0.0020', '0.0000', '0.0000', '0.1800', 'services', '0.00', 'INTERSTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('3000000000.00', '4999999999.99', '0.0010', '0.0000', '0.0000', '0.1800', 'services', '0.00', 'INTERSTATE', 'Y', '2022-2023');
INSERT INTO `order_payment_transaction_charges_rule` (`MIN_AMOUNT`, `MAX_AMOUNT`, `TRANSACTION_CHARGES_PERCENTAGE`, `CGST`, `SGST`, `IGST`, `offering_type`, `CESS`, `RULE_TYPE`, `IS_NEW_RULE`, `amc_fy`) VALUES ('5000000000.00', '10000000000.00', '0.00','0.0000', '0.0000', '0.1800', 'services', '0.00', 'INTERSTATE', 'Y', '2022-2023');

INSERT INTO `fulfilment_prod`.`configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('NEW_TRANSACTION_CHARGE_CUTOFF', '2022-04-01T00:00:00', 'Y', 'Y');
----------------------------GEMFMT-1902----------------------------
----------------------------GEMFMT-1904----------------------------
ALTER TABLE seller
ADD COLUMN `is_cpse` TINYINT(1) NULL DEFAULT NULL;
ALTER TABLE buyer
ADD COLUMN `is_cpse` TINYINT(1) NULL DEFAULT NULL;
----------------------------GEMFMT-1904----------------------------
----------------------------GEMFMT-1649----------------------------
SELECT form_id,ITEM_ID,position from form_item_definition WHERE form_id='OEM_DASHBOARD_FORM' AND ITEM_ID='OEM_FILTER_LABEL';
UPDATE form_item_definition position='6' WHERE form_id='OEM_DASHBOARD_FORM' AND ITEM_ID='OEM_FILTER_LABEL';
SELECT form_id,ITEM_ID,position from form_item_definition WHERE form_id='OEM_DASHBOARD_FORM' AND ITEM_ID='OEM_FILTER_LABEL';

SELECT form_id,TOTAL_COLUMNS FROM form_definition  WHERE form_id='OEM_DASHBOARD_FORM';
UPDATE form_definition SET TOTAL_COLUMNS='12' WHERE form_id='OEM_DASHBOARD_FORM';
SELECT form_id,TOTAL_COLUMNS FROM form_definition  WHERE form_id='OEM_DASHBOARD_FORM';

INSERT INTO form_item_definition VALUES ('OEM_DASHBOARD_FORM', 'OEM_BTN_DOWNLOAD_INVOICE', 'OEM_DASHBOARD_FORM', 5, 16, 'OEM_BTN_INVOICE_NM', 'Download Invoice', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '2', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', NULL, 'N', NULL, 'LEFT', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO widget_definition VALUES ('OEM_DOWNLOAD_INVOICE_TAB_APP', 'OEM_DOWNLOAD_INVOICE_VIEW', '-1', '-1', 'CUSER', 'CUSER', 'Y', '', 'DOWNLOAD_INVOICE_TAB_APP_NM', NULL, 'N', 'N', 'N', NULL, 'VSBLTY', 'N', 'N', NULL, 'N', NULL, 'Y', 'A', 'fulfilment');
INSERT INTO view_definition VALUES ('OEM_DOWNLOAD_INVOICE_VIEW', 'LBL_OEM_DOWNLOAD_INVOICE_VIEW', 'Y', 'DEFAULT', NULL, 'CUSER', 'CUSER', '-1', '-1', 45, NULL, NULL, 'OEM_DOWNLOAD_INVOICE_VIEW', 'N', 'Y', 'N', 'TEMPLATE', NULL, 'N', 'N', NULL, 'Y', 'N', 'VSBLTY', 'N', 'N', 'N', 'N', 'CA', 'N', 'N', 'N', NULL, NULL, 'N', NULL, 0, 0, 0, 0, NULL, NULL, 'N', NULL, 'fulfilment', NULL, 'OEM_INVOICE_DOWNLOAD_TEMP', 'Y', NULL);
INSERT INTO view_definition_tool_pref VALUES ('OEM_DOWNLOAD_INVOICE_VIEW', 'CUSER', 'CUSER', 'N', 'Y', 'N', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'N', 'Y', 'Y', NULL);
INSERT INTO view_template_master VALUES ('OEM_INVOICE_DOWNLOAD_TEMP', 'A', 'OEM_INVOICE_DOWNLOAD_TEMP', 'templates/gem/fulfilment/oem_invoice_download_temp.cttpl');
----------------------------GEMFMT-1649----------------------------

----------------------------GEMFMT-1804 India Post ----------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('INDIAPOST_URL', 'http://mhapi-preprod.gemuat.gov.in:8280/MH/RESTWS/ServicePost', 'Y', 'Y');

CREATE TABLE IF NOT EXISTS `india_post_booking` (
	`booking_number` INT(10) NOT NULL AUTO_INCREMENT,
	`contract_number` VARCHAR(100) NULL DEFAULT NULL COLLATE 'utf8_unicode_ci',
	`shipment_number` VARCHAR(100) NULL DEFAULT NULL COLLATE 'utf8_unicode_ci',
	`gemInvoiceNo` VARCHAR(60) NULL DEFAULT NULL COLLATE 'utf8_unicode_ci',
	`request_id` VARCHAR(100) NULL DEFAULT NULL COLLATE 'utf8_unicode_ci',
	`article_id` VARCHAR(100) NULL DEFAULT NULL COLLATE 'utf8_unicode_ci',
	`ref_id` VARCHAR(100) NULL DEFAULT NULL COLLATE 'utf8_unicode_ci',
	`booking_status` VARCHAR(100) NULL DEFAULT NULL COLLATE 'utf8_unicode_ci',
	`booking_data` LONGBLOB NULL DEFAULT NULL,
	`bookingCreationDate` TIMESTAMP NULL DEFAULT NULL,
	`bookingCancellationDate` TIMESTAMP NULL DEFAULT NULL,
	`bookingCancellationMode` VARCHAR(100) NULL DEFAULT NULL COLLATE 'utf8_unicode_ci',
	`lastUpdatedOn` TIMESTAMP NULL DEFAULT NULL,
	`label` TEXT NULL DEFAULT NULL COLLATE 'utf8_unicode_ci',
	`additional_details` TEXT NULL DEFAULT NULL COLLATE 'utf8_unicode_ci',
	PRIMARY KEY (`booking_number`) USING BTREE
)
COLLATE='utf8_unicode_ci'
ENGINE=InnoDB
AUTO_INCREMENT=1
;



INSERT INTO `widget_definition` VALUES ('INDIA_POST_APP', 'INDIA_POST_APP_VIEW', '-1', '-1', 'CUSER', 'CUSER', 'N', 'STACK', 'INDIA_POST_APP', NULL, 'N', 'N', 'N', NULL, 'VSBLTY', 'N', 'N', NULL, 'N', NULL, 'Y', 'A', 'fulfilment');
INSERT INTO `view_definition` VALUES ('INDIA_POST_APP_VIEW', 'LBL_INDIA_POST_APP_VIEW', 'Y', 'DEFAULT', NULL, 'CUSER', 'CUSER', '-1', '-1', 45, NULL, NULL, 'INDIA_POST_APP_VIEW', 'N', 'N', 'N', 'FORM', NULL, 'N', 'N', 'INDIA_POST_APP_FORM', 'Y', 'N', 'VSBLTY', 'N', 'N', 'N', 'N', 'CA', 'N', 'N', 'N', NULL, '', 'N', NULL, 0, 0, 0, 0, NULL, NULL, 'N', NULL, 'fulfilment', NULL, 'NONE', 'Y', NULL);
INSERT INTO `view_definition_tool_pref` VALUES ('INDIA_POST_APP_VIEW', 'CUSER', 'CUSER', 'N', 'Y', 'N', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'Y', 'N', 'Y', 'Y', 'N');
INSERT INTO `form_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_APP_FORM', 'INDIA_POST_APP_FORM', 'TAB', 3, 'fulfilment', 'com.intellectdesign.canvas.formdefinition.addinfo.DefaultAdditionalDataSupport', '', 'top', NULL, 'A', NULL);
INSERT INTO `form_definition` VALUES ('INDIA_POST_ITEMS_FORM', 'This is a Test Form', 'Test Form', 'STACK', 5, 'fulfilment', 'com.intellectdesign.canvas.formdefinition.addinfo.DefaultAdditionalDataSupport', NULL, NULL, 1, 'A', NULL);
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_SOURCE_PINCODE', 'INDIA_POST_APP_FORM', 1, 5, 'INDIA_POST_SOURCE_PINCODE', NULL, NULL, '100', 'fulfilment', '6', '6', NULL, NULL, NULL, '', '', 'INTEGER', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_DESTINATION_PINCODE', 'INDIA_POST_APP_FORM', 2, 5, 'INDIA_POST_DESTINATION_PINCODE', NULL, NULL, '100', 'fulfilment', '6', '6', NULL, NULL, NULL, '', '', 'INTEGER', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_PINCODE_SEARCH_BTN', 'INDIA_POST_APP_FORM', 3, 16, 'INDIA_POST_PINCODE_SEARCH_BTN', '', '', '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_CITY', 'INDIA_POST_APP_FORM', 4, 5, 'INDIA_POST_CITY', '', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'Y', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_DESTINATION_CITY', 'INDIA_POST_APP_FORM', 5, 5, 'INDIA_POST_DESTINATION_CITY', NULL, NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'Y', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_EMPTY_CELL_1', 'INDIA_POST_APP_FORM', 6, 4, '', '', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'Y', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_SOURCE_CIRCLE', 'INDIA_POST_APP_FORM', 7, 5, 'INDIA_POST_SOURCE_CIRCLE', NULL, NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'Y', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_DESTINATION_CIRCLE', 'INDIA_POST_APP_FORM', 8, 5, 'INDIA_POST_DESTINATION_CIRCLE', NULL, NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'Y', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_EMPTY_CELL_2', 'INDIA_POST_APP_FORM', 9, 4, '', '', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'Y', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_SOURCE_DIVISION', 'INDIA_POST_APP_FORM', 10, 5, 'INDIA_POST_SOURCE_DIVISION', NULL, NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'Y', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_DESTINATION_DIVISION', 'INDIA_POST_APP_FORM', 11, 5, 'POST_DESTINATION_DIVISION', NULL, NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'Y', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_EMPTY_CELL_3', 'INDIA_POST_APP_FORM', 12, 4, '', '', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'Y', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_SOURCE_OFFICE', 'INDIA_POST_APP_FORM', 13, 3, 'POST_SOURCE_OFFICE', NULL, NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, '', '', NULL, NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_DESTINATION_OFFICE', 'INDIA_POST_APP_FORM', 14, 3, 'POST_DESTINATION_OFFICE', NULL, NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, '', '', NULL, NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_EMPTY_CELL_4', 'INDIA_POST_APP_FORM', 15, 4, '', '', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'Y', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_LINE', 'INDIA_POST_APP_FORM', 16, 22, '', NULL, NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '3', '', '', '', 'N', 'N', 'Y', 'N', 'N', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_EMPTY_CELL_13', 'INDIA_POST_APP_FORM', 17, 4, '', '', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '3', '', '', '', 'N', 'N', 'Y', 'N', 'N', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_DELIVERY', 'INDIA_POST_APP_FORM', 18, 3, 'INDIA_POST_DELIVERY', NULL, NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, '', '', '', 'pickup,drop', 'Pickup,Drop', 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_EMPTY_CELL_5', 'INDIA_POST_APP_FORM', 19, 4, '', '', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, '', '2', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'Y', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_NO_OF_BOXES', 'INDIA_POST_APP_FORM', 20, 5, 'INDIA_POST_NO_OF_BOXES', NULL, NULL, '100', 'fulfilment', '0', '2', NULL, NULL, NULL, '', '', 'NUMBER', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_ITEMS_FORM', 'INDIA_POST_APP_FORM', 21, 18, '', '', NULL, '100', NULL, NULL, NULL, NULL, NULL, '5', '', '6', '', NULL, NULL, 'N', 'Y', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, '', NULL, 1, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_CAL_TARIFF_BTN', 'INDIA_POST_APP_FORM', 22, 16, 'INDIA_POST_CAL_TARIFF_BTN', '', '', '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, '3', NULL, NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_EDIT_TARIFF_BTN', 'INDIA_POST_APP_FORM', 22, 16, 'INDIA_POST_EDIT_TARIFF_BTN', '', '', '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, '3', NULL, NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_TITLE1', 'INDIA_POST_APP_FORM', 23, 1, NULL, 'Sender Details', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'Y', 'Y', 'N', 'Y', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'Y', 'N', 'A', NULL, 'N', NULL);
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_TITLE2', 'INDIA_POST_APP_FORM', 24, 1, NULL, 'Receipient Details', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'Y', 'Y', 'N', 'Y', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'Y', 'N', 'A', NULL, 'N', NULL);
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_TITLE3', 'INDIA_POST_APP_FORM', 25, 1, NULL, 'Pickup Details', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'Y', 'Y', 'N', 'Y', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'Y', 'N', 'A', NULL, 'N', NULL);
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_SENDER_NAME', 'INDIA_POST_APP_FORM', 26, 5, 'INDIA_POST_SENDER_NAME', NULL, NULL, '100', 'fulfilment', '', '', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_RECEIPIENT_NAME', 'INDIA_POST_APP_FORM', 27, 5, 'INDIA_POST_RECEIPIENT_NAME', NULL, NULL, '100', 'fulfilment', '', '', NULL, NULL, NULL, '', NULL, '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_PICKUP_NAME', 'INDIA_POST_APP_FORM', 28, 5, 'INDIA_POST_PICKUP_NAME', NULL, NULL, '100', 'fulfilment', '', '', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_SENDER_ADD_1', 'INDIA_POST_APP_FORM', 29, 5, 'INDIA_POST_SENDER_ADD_1', NULL, NULL, '100', 'fulfilment', '', '', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_RECEIPIENT_ADD_1', 'INDIA_POST_APP_FORM', 30, 5, 'INDIA_POST_RECEIPIENT_ADD_1', NULL, NULL, '100', 'fulfilment', '', '', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_PICKUP_ADD_1', 'INDIA_POST_APP_FORM', 31, 5, 'INDIA_POST_PICKUP_ADD_1', NULL, NULL, '100', 'fulfilment', '', '', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_SENDER_ADD_2', 'INDIA_POST_APP_FORM', 32, 5, 'INDIA_POST_SENDER_ADD_2', NULL, NULL, '100', 'fulfilment', '', '', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_RECEIPIENT_ADD_2', 'INDIA_POST_APP_FORM', 33, 5, 'INDIA_POST_RECEIPIENT_ADD_2', NULL, NULL, '100', 'fulfilment', '', '', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_PICKUP_ADD_2', 'INDIA_POST_APP_FORM', 34, 5, 'INDIA_POST_PICKUP_ADD_2', NULL, NULL, '100', 'fulfilment', '', '', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_SENDER_ADD_3', 'INDIA_POST_APP_FORM', 35, 5, 'INDIA_POST_SENDER_ADD_3', NULL, NULL, '100', 'fulfilment', '', '', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_RECEIPIENT_ADD_3', 'INDIA_POST_APP_FORM', 36, 5, 'INDIA_POST_RECEIPIENT_ADD_3', NULL, NULL, '100', 'fulfilment', '', '', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_PICKUP_ADD_3', 'INDIA_POST_APP_FORM', 37, 5, 'INDIA_POST_PICKUP_ADD_3', NULL, NULL, '100', 'fulfilment', '', '', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_SENDER_EMAIL', 'INDIA_POST_APP_FORM', 38, 5, 'INDIA_POST_SENDER_EMAIL', NULL, NULL, '100', 'fulfilment', '', '', NULL, NULL, NULL, '', '', 'EMAIL', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_EMPTY_CELL_11', 'INDIA_POST_APP_FORM', 39, 4, '', '', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'Y', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_PICKUP_CITY', 'INDIA_POST_APP_FORM', 40, 5, 'INDIA_POST_PICKUP_CITY', NULL, NULL, '100', 'fulfilment', '', '', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_SENDER_MOB_NO', 'INDIA_POST_APP_FORM', 41, 5, 'INDIA_POST_SENDER_MOB_NO', NULL, NULL, '100', 'fulfilment', '10', '10', NULL, NULL, NULL, '', '', 'INTEGER', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_EMPTY_CELL_12', 'INDIA_POST_APP_FORM', 42, 4, '', '', NULL, '100', 'fulfilment', '0', '1000', NULL, NULL, NULL, '', '', '', NULL, NULL, 'N', 'N', 'Y', 'N', 'Y', 'N', 'N', NULL, '', '', '', NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_PICKUP_PINCODE', 'INDIA_POST_APP_FORM', 43, 5, 'INDIA_POST_PICKUP_PINCODE', NULL, NULL, '100', 'fulfilment', '6', '6', NULL, NULL, NULL, '', '', 'INTEGER', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_APP_FORM', 'INDIA_POST_SUBMIT_BTN', 'INDIA_POST_APP_FORM', 44, 16, 'INDIA_POST_SUBMIT_BTN', '', '', '100', 'fulfilment', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', NULL, 'N', NULL, 'left', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_ITEMS_FORM', 'PANEL_01', 'INDIA_POST_ITEMS_FORM', 1, 19, NULL, 'Composite Field', NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, '5', NULL, '6', NULL, NULL, NULL, 'N', 'Y', 'Y', 'Y', 'N', 'N', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'Y', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_ITEMS_FORM', 'INDIA_POST_LENGTH', 'PANEL_01', 2, 5, 'POST_LENGTH', NULL, NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, '1', '', '', 'DECIMAL', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_ITEMS_FORM', 'INDIA_POST_WIDTH', 'PANEL_01', 3, 5, 'POST_WIDTH', NULL, NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, '1', '', '', 'DECIMAL', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_ITEMS_FORM', 'INDIA_POST_HEIGHT', 'PANEL_01', 4, 5, 'POST_HEIGHT', NULL, NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, '1', '', '', 'DECIMAL', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_ITEMS_FORM', 'INDIA_POST_WEIGHT', 'PANEL_01', 5, 5, 'POST_WEIGHT', NULL, NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, '1', '', '', 'DECIMAL', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');
INSERT INTO `form_item_definition` VALUES ('INDIA_POST_ITEMS_FORM', 'INDIA_POST_TARIFF_AMT', 'PANEL_01', 6, 5, 'POST_TARIFF_AMT', NULL, NULL, '100', 'fulfilment', NULL, NULL, NULL, NULL, '1', '', '', 'DECIMAL', NULL, NULL, 'N', 'N', 'Y', 'Y', 'N', 'Y', 'N', NULL, NULL, NULL, NULL, NULL, 'N', 'N', 'N', 'N', 'N', 'N', 'N', NULL, 'N', NULL, 'top', NULL, NULL, 'Y', 'N', 'A', NULL, 'N', 'N');

----------------------------GEMFMT-1878 Oem TDS ----------------------

ALTER TABLE oem_payment_transaction
ADD COLUMN tds_amount DECIMAL(14,2) NULL DEFAULT '0.00',
ADD COLUMN tds_certificate_document_path VARCHAR(1000) NULL DEFAULT NULL,
ADD COLUMN financial_year VARCHAR(15) NULL DEFAULT NULL;

INSERT INTO configproperties (`key`, `value`, isCached, isActive) VALUES('NEW_OEM_DASHBOARD_TDS_CUTOFF','2022-04-25T00:00:00','Y','Y');

----------------------------GEMFMT-2127 India Post ----------------------
ALTER TABLE `india_post_booking` ADD COLUMN `booking_type` VARCHAR(6) AFTER `booking_status`;
-----------------------------------------------------------

----------------------------GEMFMT-2127/ modification for GEMFMT-2167 India Post ----------------------
CREATE TABLE `india_post_tracking` (
  `id` int NOT NULL AUTO_INCREMENT,
  `article_id` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `tracking_data` text,
  `tracking_date` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE
);

INSERT INTO `india_post_tracking` (`article_id`,`tracking_data`,`tracking_date`) SELECT `article_id`,`trackingData`,`trackingDate` FROM `india_post_booking`;
-----------------------------------------------------------------

----------------------------GEMFMT-2084----------------------------------
INSERT INTO `configproperties` (`number`, `key`, `value`, `isCached`, `isActive`) VALUES (212, 'ESIGN_PDF_VALIDATION_URL', 'http://esignapi-preprod.gemuat.gov.in:8380/esignservice/api/pdfcheck', 'Y', 'Y');

CREATE TABLE IF NOT EXISTS `esign_pdf_validation_history` (
  `id` int NOT NULL AUTO_INCREMENT,
  `filename` varchar(255) NOT NULL,
  `filepath` varchar(1000) NOT NULL,
  `is_valid` tinyint(1) NOT NULL,
  `is_deleted` tinyint(1) NOT NULL,
  `error_msg` varchar(255) DEFAULT NULL,
  `try_count` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`)
);
----------------------------GEMFMT-2084----------------------------------

----------------------------GEMFMT-2204---------------------------------- 
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('DIGITAL_SIGN_REDIRECTION_URL', 'https://fulfilment.gem.gov.in/GEMWS/rest/esignws/digitalSignRedirection/response/initiator=manual&transactionId=', 'Y', 'Y');
-------------------------------------------------------------------------
----------------------------GEMFMT-1787----------------------------------
ALTER TABLE shipmentitem 
ADD COLUMN uber TEXT NULL DEFAULT NULL;
----------------------------GEMFMT-1787----------------------------------

----------------------------GEMOMSUP-6104----------------------------------
ALTER TABLE `invoice_details_state_list` 
ADD COLUMN `registration_state_name` VARCHAR(100) AFTER `state_name`;
----------------------------GEMOMSUP-6104----------------------------------

----------------------------GEMFMT-2118----------------------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('TDS_ALERT_CUTOFF', '45', 'Y', 'Y');
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('TDS_SUSPENSION_CUTOFF', '60', 'Y', 'Y');
----------------------------GEMFMT-2118----------------------------------

----------------------------GEMOMSUP-6488----------------------------------
INSERT INTO `invoice_details_state_list` (`state_code`, `state_name`, `registration_state_name`, `alphabetical_code`) VALUES ('26', 'Dadra and Nagar Haveli and Daman and Diu', 'Dadra & Nagar Haveli & Daman & Diu', 'DNDD');
----------------------------GEMOMSUP-6488----------------------------------

----------------------------GEMFMT-2667----------------------------------
INSERT INTO `configproperties` (`key`, `value`, `isCached`, `isActive`) VALUES ('DUPLICATE_IRN_RECORDS_SELECT_LIMIT', '100', 'Y', 'Y');
----------------------------GEMFMT-2667----------------------------------