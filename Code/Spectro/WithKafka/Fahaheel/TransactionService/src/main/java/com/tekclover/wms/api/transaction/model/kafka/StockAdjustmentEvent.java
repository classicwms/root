package com.tekclover.wms.api.transaction.model.kafka;


import com.tekclover.wms.api.transaction.model.warehouse.stockAdjustment.StockAdjustment;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class StockAdjustmentEvent {

    private StockAdjustment stockAdjustment;

}
