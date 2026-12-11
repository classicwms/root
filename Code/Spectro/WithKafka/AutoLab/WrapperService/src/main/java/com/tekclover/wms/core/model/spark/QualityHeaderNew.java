package com.tekclover.wms.core.model.spark;

import lombok.Data;

import java.sql.Timestamp;

@Data
public class QualityHeaderNew {

    private String refDocNumber;
//    private String qualityInspectionNo;
//    private String qcToQty;
//    private Timestamp qualityConfirmedOn;
//    private String qualityUpdatedBy;
    private String plantDescription;
    private String warehouseDescription;
    private String statusDescription;
    private String referenceDocumentType;
    private String salesOrderNumber;
    private String manufacturerName;
    private String targetBranchCode;
    private Integer imsSaleTypeCode;
//    private String referenceField1;
//    private String referenceField3;
//    private String referenceField6;
    private Long statusId;
    private String preOutboundNo;
//    private String pickupNumber;
    private String tokenNumber;
    private String qualityCreatedBy;
    private Timestamp qualityCreatedOn;
}
