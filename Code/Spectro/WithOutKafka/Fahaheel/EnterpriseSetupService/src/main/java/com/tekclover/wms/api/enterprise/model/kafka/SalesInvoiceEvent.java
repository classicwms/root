package com.tekclover.wms.api.enterprise.model.kafka;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SalesInvoiceEvent {

    private String companyCode;
    private String branchCode;
    private String languageId;
    private String warehouseId;
    private String pickListNumber;
    private String salesOrderNumber;
    private String salesInvoiceNumber;
    private Date requiredDeliveryDate;
    private String deliveryType;
    private String customerId;
    private String customerName;
    private String address;
    private String phoneNumber;
    private String alternateNo;
    private String status;
}
