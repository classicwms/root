package com.tekclover.wms.core.model.spark;

import lombok.Data;

@Data
public class PutAwayHeaderNew {

    private String refDocNumber;
    private String barcodeId;
    private String proPosedStorageBin;
    private String referenceField5;

}
