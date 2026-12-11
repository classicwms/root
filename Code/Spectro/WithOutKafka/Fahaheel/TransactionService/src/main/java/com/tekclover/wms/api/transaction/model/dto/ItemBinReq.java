package com.tekclover.wms.api.transaction.model.dto;


import lombok.Data;

@Data
public class ItemBinReq {

    private String companyCode;
    private String branchCode;
    private String locationNumber;
    private String itemCode;
    private String manufacturerShortName;
}
