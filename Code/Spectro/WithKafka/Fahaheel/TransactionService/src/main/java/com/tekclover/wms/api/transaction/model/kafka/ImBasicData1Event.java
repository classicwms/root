package com.tekclover.wms.api.transaction.model.kafka;


import com.tekclover.wms.api.transaction.model.dto.ImBasicData1V2;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ImBasicData1Event {

    public ImBasicData1V2 imBasicData1 =  new ImBasicData1V2();
}
