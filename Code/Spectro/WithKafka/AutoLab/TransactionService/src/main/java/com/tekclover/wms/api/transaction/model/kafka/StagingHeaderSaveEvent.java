package com.tekclover.wms.api.transaction.model.kafka;


import com.tekclover.wms.api.transaction.model.inbound.staging.v2.StagingHeaderV2;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class StagingHeaderSaveEvent {

    public StagingHeaderV2 stagingHeader = new StagingHeaderV2();
}
