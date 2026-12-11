package com.tekclover.wms.core.model.spark;

import lombok.Data;

import java.sql.Timestamp;

@Data
public class StagingLineNew {

    private String refDocNumber;
    private String itemCode;
    private String itemBarcode;
    private String partner_item_barcode;
    private String manufactureName;
    private String plantId;
    private Timestamp createdOn;
}
