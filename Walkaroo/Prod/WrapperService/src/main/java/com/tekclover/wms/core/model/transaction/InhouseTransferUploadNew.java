package com.tekclover.wms.core.model.transaction;

import lombok.Data;

@Data
public class InhouseTransferUploadNew {

    private String languageId;
    private String companyCodeId;
    private String plantId;
    private String warehouseId;

    private String sourceBarcodeId;
    private String targetStorageBin;

}
