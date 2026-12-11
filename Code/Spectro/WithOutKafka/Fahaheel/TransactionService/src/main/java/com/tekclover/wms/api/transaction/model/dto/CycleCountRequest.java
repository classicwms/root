package com.tekclover.wms.api.transaction.model.dto;

import lombok.Data;

import java.util.List;

@Data
public class CycleCountRequest {

    private Header header;
    private List<Detail> details;
}
