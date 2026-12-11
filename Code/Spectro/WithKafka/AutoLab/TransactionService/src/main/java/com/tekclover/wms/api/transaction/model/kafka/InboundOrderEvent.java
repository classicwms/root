package com.tekclover.wms.api.transaction.model.kafka;


import com.tekclover.wms.api.transaction.model.warehouse.inbound.v2.InboundOrderV2;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class InboundOrderEvent {

    InboundOrderV2 inboundOrderV2 = new InboundOrderV2();
}
