package com.tekclover.wms.core.model.spark;

import lombok.Data;

import java.sql.Timestamp;

@Data
public class PickupHeaderNew {

    private String refDocNumber; //
    private Long lineNumber;
    private String itemCode;
    private String proposedStorageBin;
    private String assignedPickerId;
//    private String manufacturerCode;
    private String manufacturerName; //
    private String partnerItemBarcode;
    private String levelId;
    private String plantDescription; //
    private String warehouseDescription; //
    private String statusDescription; //
    private String referenceDocumentType; //
    private String salesOrderNumber; //
    private String pickListNumber; //
    private String tokenNumber; //
    private String targetBranchCode; //
    private Integer imsSaleTypeCode; //
    private String customerCode; //
    private String customerName;
    private String transferRequestType;
    private Long statusId;

//    private String warehouseId;
//    private Long stockTypeId;
//    private String proposedPackBarCode;
//    private Double inventoryQuantity;

    private Double pickToQty;
    private Timestamp pickupCreatedOn;
    private String pickupNumber;

}
