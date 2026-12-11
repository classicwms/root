package com.tekclover.wms.api.transaction.model.kafka;


import com.tekclover.wms.api.transaction.model.inbound.gr.v2.GrHeaderV2;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class GrHeaderSaveEvent {

    public GrHeaderV2 grHeaderV2 = new GrHeaderV2();
}
