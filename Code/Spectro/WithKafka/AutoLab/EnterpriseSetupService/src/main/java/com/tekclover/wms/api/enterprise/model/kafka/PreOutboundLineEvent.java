package com.tekclover.wms.api.enterprise.model.kafka;


import com.tekclover.wms.api.enterprise.transaction.model.outbound.preoutbound.v2.PreOutboundLineV2;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PreOutboundLineEvent {

    List<PreOutboundLineV2> preOutboundLineV2List = new ArrayList<>();


}
