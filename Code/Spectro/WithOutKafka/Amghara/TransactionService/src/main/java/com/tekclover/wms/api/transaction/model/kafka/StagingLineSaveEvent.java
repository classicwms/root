package com.tekclover.wms.api.transaction.model.kafka;


import com.tekclover.wms.api.transaction.model.inbound.staging.v2.StagingLineEntityV2;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class StagingLineSaveEvent {

    public List<StagingLineEntityV2> stagingLineEntityV2 = new ArrayList<>();
}
