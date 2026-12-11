package com.tekclover.wms.api.masters.model.dto;


import lombok.Data;

@Data
public class BinLocationRequest {

    private String companyCode;
    private String branchCode;
    private String locationNumber;
    private String locationDescription1;
    private String binType;
    private String binCapacity;
}
