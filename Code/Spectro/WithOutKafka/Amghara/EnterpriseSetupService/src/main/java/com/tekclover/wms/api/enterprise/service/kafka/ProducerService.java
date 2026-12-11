package com.tekclover.wms.api.enterprise.service.kafka;


import com.tekclover.wms.api.enterprise.model.kafka.*;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProducerService {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    // Outbound Order Processing Event
    public void salesInvoiceEvent(SalesInvoiceEvent event) {
        kafkaTemplate.send("sales-invoice-topic-v1", event);
    }

    // PreOutboundHeader Save Event
    public void preOutboundHeaderSaveEvent(PreOutboundHeaderSaveEvent event) {
        kafkaTemplate.send("preoutboundheader-save-topic-v1", event);
    }

    // OrderManagementHeader Save Event
    public void orderManagementHeaderSaveEvent(OrderManagementHeaderEvent event) {
        kafkaTemplate.send("ordermanagementheader-save-topic-v1", event);
    }

    public void outboundHeaderSaveEvent(OutboundHeaderSaveEvent event) {
        kafkaTemplate.send("outboundheader-save-topic-v1", event);
    }

    public void preOutboundLineSaveEvent(PreOutboundLineEvent event) {
        kafkaTemplate.send("preoutboundline-save-topic-v1", event);
    }

    public void outboundLineSaveEvent(OutboundLineSaveEvent event) {
        kafkaTemplate.send("outboundline-save-topic-v1", event);
    }

    public void sendPickupHeaderV2Event(PickupHeaderV2Event event) {
        kafkaTemplate.send("pickupheader-save-topic-v1", event);
    }

    public void sendPickupLineV2Event(PickListCancellationEvent event) {
        kafkaTemplate.send("picklist-cancellation-event-v1", event);
    }
}
