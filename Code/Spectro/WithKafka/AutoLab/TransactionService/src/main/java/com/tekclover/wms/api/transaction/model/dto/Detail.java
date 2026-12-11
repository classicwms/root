package com.tekclover.wms.api.transaction.model.dto;


import lombok.Data;

@Data
public class Detail {

    private Long cycleCountLineNumber;
    private String manufacturerShortName;
    private String itemCode;
    private Double actualCountQuantity;
//    private Long manufacturerCode;


}
