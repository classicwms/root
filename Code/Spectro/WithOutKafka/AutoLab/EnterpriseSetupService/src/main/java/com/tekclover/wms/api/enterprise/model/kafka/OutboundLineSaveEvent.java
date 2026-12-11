package com.tekclover.wms.api.enterprise.model.kafka;


import com.tekclover.wms.api.enterprise.transaction.model.outbound.v2.OutboundLineV2;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OutboundLineSaveEvent {

    List<OutboundLineV2> outboundLineV2List = new ArrayList<>();
}
