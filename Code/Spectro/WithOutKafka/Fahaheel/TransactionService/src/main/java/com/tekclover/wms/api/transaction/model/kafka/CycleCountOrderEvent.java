package com.tekclover.wms.api.transaction.model.kafka;


import com.tekclover.wms.api.transaction.model.warehouse.cyclecount.CycleCountHeader;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CycleCountOrderEvent {
    private CycleCountHeader cycleCountHeader;
}
