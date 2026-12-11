package com.tekclover.wms.api.enterprise.model.kafka;


import com.tekclover.wms.api.enterprise.transaction.model.outbound.ordermangement.v2.OrderManagementHeaderV2;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderManagementHeaderEvent {

    OrderManagementHeaderV2 orderManagementHeaderV2;
}
