package com.tekclover.wms.api.transaction.service.kafka;

import com.tekclover.wms.api.transaction.model.kafka.*;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProducerService {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    // PutAwayLine Save
    public void savePickupLine(PickupLineCreateEvent event) {
        kafkaTemplate.send("pickupline-save-topic-v1", event);
    }

    // Update PickupHeader
    public void updatePickupHeader(UpdatePickupHeaderEvent event) {
        kafkaTemplate.send("pickupheader-update-topic-v1", event);
    }

    // QualityLine Save
    public void qualityLineSave(QualityLineSaveEvent event) {
        kafkaTemplate.send("qualityline-save-topic-v1", event);
    }

    // QualityHeader Update
    public void qualityHeaderUpdate(QualityHeaderUpdateEvent event) {
        kafkaTemplate.send("qualityheader-update-topic-v1", event);
    }

    // OutboundLineInterim Save
//    public void outboundLineInterimSave(OutboundLineInterimSaveEvent event) {
//        kafkaTemplate.send("outboundlineinterim-save-topic-v1", event);
//    }

    // DLV_QTY Update
//    public void dlvQTYUpdate(QualityLineSaveEvent event) {
//        kafkaTemplate.send("dlv_qty-update-topic-v1", event);
//    }

    // Delivery Confirm
    public void deliveryConfirm(DeliveryConfirmEvent event) {
        kafkaTemplate.send("delivery-confirm-topic-v1", event);
    }

    // Inbound Order Create Event
    public void inboundOrderCreateEvent(InboundOrderEvent event) {
        kafkaTemplate.send("inboundorder-create-topic-v1", event);
    }

    // IM Basic Data  Event
    public void imBasicData1Event(ImBasicData1Event event) {
        kafkaTemplate.send("imbasicdata1-create-topic-v1", event);
    }

    // PreInboundHeader Save Event
    public void preInboundHeaderSaveEvent(PreInboundHeaderSaveEvent event) {
        kafkaTemplate.send("preinboundheader-save-topic-v1", event);
    }

    // InboundHeader Save Event
    public void inboundHeaderSaveEvent(InboundHeaderSaveEvent event) {
        kafkaTemplate.send("inboundheader-save-topic-v1", event);
    }

    // StagingHeader Save Event
    public void stagingHeaderSaveEvent(StagingHeaderSaveEvent event) {
        kafkaTemplate.send("stagingheader-save-topic-v1", event);
    }

    // GR Header Save Event
    public void grHeaderSaveEvent(GrHeaderSaveEvent event) {
        kafkaTemplate.send("grheader-save-topic-v1", event);
    }

    // PreInboundLine Save Event
    public void preInboundLineSaveEvent(PreInboundLineSaveEvent event) {
        kafkaTemplate.send("preinboundline-save-topic-v1", event);
    }

    // StagingLine Save Event
    public void stagingLineSaveEvent(StagingLineSaveEvent event) {
        kafkaTemplate.send("stagingline-save-topic-v1", event);
    }

    // InboundLine Save Event
    public void inboundLineSaveEvent(InboundLineSaveEvent event) {
        kafkaTemplate.send("inboundline-save-topic-v1", event);
    }

    // Direct Stock Recepit Event
    public void directStockRecepitEvent(InboundLineSaveEvent event) {
        kafkaTemplate.send("directstockrecepit-save-topic-v1", event);
    }

    // Outbound Order Processing Event
    public void outboundOrderProcessingEvent(OutboundOrderEvent event) {
        kafkaTemplate.send("outboundorder-processing-topic-v1", event);
    }

    // Cycle Count Order Processing Event
    public void cycleCountOrderProcessingEvent(CycleCountOrderEvent event) {
        kafkaTemplate.send("cyclecountorder-processing-topic-v1", event);
    }

    // Stock Adjustment
    public void stockAdjustmentEvent(StockAdjustmentEvent event) {
        kafkaTemplate.send("stockadjustment-save-topic-v1", event);
    }

}
