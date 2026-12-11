package com.tekclover.wms.api.transaction.model.kafka;


import com.tekclover.wms.api.transaction.model.inbound.preinbound.v2.PreInboundLineEntityV2;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PreInboundLineSaveEvent {

     List<PreInboundLineEntityV2> preInboundLineV2 = new ArrayList<>();
}
