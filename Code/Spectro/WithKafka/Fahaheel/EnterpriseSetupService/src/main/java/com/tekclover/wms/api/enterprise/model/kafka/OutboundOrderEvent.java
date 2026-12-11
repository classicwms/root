package com.tekclover.wms.api.enterprise.model.kafka;


import com.tekclover.wms.api.enterprise.transaction.model.warehouse.outbound.v2.OutboundOrderV2;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OutboundOrderEvent {

    private OutboundOrderV2 outboundOrderV2;
}
