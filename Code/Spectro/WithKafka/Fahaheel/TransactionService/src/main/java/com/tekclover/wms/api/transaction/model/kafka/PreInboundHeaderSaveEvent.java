package com.tekclover.wms.api.transaction.model.kafka;


import com.tekclover.wms.api.transaction.model.inbound.preinbound.v2.PreInboundHeaderEntityV2;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PreInboundHeaderSaveEvent {
    public PreInboundHeaderEntityV2 preInboundHeaderV2 = new PreInboundHeaderEntityV2();
}
