package com.tekclover.wms.api.enterprise.model.kafka;


import com.tekclover.wms.api.enterprise.transaction.model.outbound.v2.OutboundHeaderV2;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OutboundHeaderSaveEvent {

    OutboundHeaderV2 outboundHeaderV2;
}
