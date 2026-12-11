package com.tekclover.wms.api.enterprise.model.kafka;


import com.tekclover.wms.api.enterprise.transaction.model.outbound.v2.PickListCancellation;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PickListCancellationEvent {

    private String companyCodeId;
    private String plantId;
    private String languageId;
    private String warehouseId;
    private String oldPickListNumber;
    private String newPickListNumber;
    private String preOutboundNo;
    private PickListCancellation createPickListCancellation;
    private String loginUserID;
}
