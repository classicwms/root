package com.tekclover.wms.api.transaction.model.dto;

import lombok.Data;

@Data
public class BinLocationResponse {

    private String statusCode;
    private String message;

    private String timestamp;
    private String status;
    private String error;

}
