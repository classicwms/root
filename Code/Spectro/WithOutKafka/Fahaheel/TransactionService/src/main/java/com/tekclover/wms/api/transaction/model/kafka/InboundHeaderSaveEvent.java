package com.tekclover.wms.api.transaction.model.kafka;


import com.tekclover.wms.api.transaction.model.inbound.v2.InboundHeaderV2;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class InboundHeaderSaveEvent {

    public InboundHeaderV2 inboundHeaderV2 = new InboundHeaderV2();
}
