package com.tekclover.wms.api.transaction.model.dto;


import lombok.Data;

@Data
public class Header {

    private Long companyCode;
    private Long branchCode;
    private Long cycleCountCode;
}
