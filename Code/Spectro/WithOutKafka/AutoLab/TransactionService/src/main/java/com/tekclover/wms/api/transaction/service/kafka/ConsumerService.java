//package com.tekclover.wms.api.transaction.service.kafka;
//
//
//import com.tekclover.wms.api.transaction.model.kafka.*;
//import com.tekclover.wms.api.transaction.model.outbound.pickup.v2.PickupLineV2;
//import com.tekclover.wms.api.transaction.repository.*;
//import com.tekclover.wms.api.transaction.service.*;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.kafka.annotation.KafkaListener;
//import org.springframework.stereotype.Service;
//
//import java.lang.reflect.InvocationTargetException;
//import java.text.ParseException;
//import java.util.Date;
//import java.util.List;
//
//@Service
//@RequiredArgsConstructor
//@Slf4j
//public class ConsumerService {
//
//    @Autowired
//    PickupLineV2Repository pickupLineV2Repository;
//
//    @Autowired
//    PickupLineService pickupLineService;
//
//    @Autowired
//    PickupHeaderV2Repository pickupHeaderV2Repository;
//    @Autowired
//    QualityLineService qualityLineService;
//    @Autowired
//    QualityHeaderV2Repository qualityHeaderV2Repository;
//    @Autowired
//    OutboundLineInterimRepository outboundLineInterimRepository;
//    @Autowired
//    QualityLineV2Repository qualityLineV2Repository;
//    @Autowired
//    OutboundLineService outboundLineService;
//    @Autowired
//    InboundOrderService inboundOrderService;
//    @Autowired
//    PreInboundHeaderV2Repository preInboundHeaderV2Repository;
//    @Autowired
//    InboundHeaderV2Repository inboundHeaderV2Repository;
//    @Autowired
//    StagingHeaderV2Repository stagingHeaderV2Repository;
//    @Autowired
//    PreInboundLineV2Repository preInboundLineV2Repository;
//    @Autowired
//    StagingLineV2Repository stagingLineV2Repository;
//    @Autowired
//    InboundLineV2Repository inboundLineV2Repository;
//    @Autowired
//    GrHeaderV2Repository grHeaderV2Repository;
//    @Autowired
//    StagingLineService stagingLineService;
//    @Autowired
//    PreInboundHeaderService preInboundHeaderService;
//    @Autowired
//    StockAdjustmentService stockAdjustmentService;
//    @Autowired
//    InboundOrderV2Repository inboundOrderV2Repository;
//
//    // PickupLine Creation Process
//    @KafkaListener(topics = "pickupline-topic-v1", groupId = "pickupline-group-v1", containerFactory = "pickupLineListenerFactory")
//    public void consume(PickupLineEvent event) throws Exception {
//        try {
//            pickupLineService.createPickupLineNonCBMV2(event.getPickupLines(), event.getLoginUserID());
//        } catch (Exception e) {
//            log.warn("error in pickup line creation in kafka {}", e.getMessage());
//        }
//    }
//
//    // PickupLine Save
//    @KafkaListener(topics = "pickupline-save-topic-v1", groupId = "pickupline-save-group-v1", containerFactory = "pickupLineSaveListenerFactory")
//    public void consume(PickupLineCreateEvent event) {
//        try {
//            List<PickupLineV2> pickupLineV2List = event.getPickupLineV2List();
//            log.info("Saving {} records", pickupLineV2List.size());
//            pickupLineV2Repository.saveAll(pickupLineV2List);
//        } catch (Exception e) {
//            log.warn("pickup line save error in kafka : {} ", e.getMessage());
//        }
//    }
//
//    // Inventory Creation
//    @KafkaListener(topics = "pickupheader-update-topic-v1", groupId = "pickupHeader-update-group-v1", containerFactory = "updatePickupHeaderListenerFactory")
//    public void consume(UpdatePickupHeaderEvent event) {
//        try {
//            log.info("Update PickupHeader Event {}", event);
//            pickupHeaderV2Repository.updatePickupheader(event.getRefDocNumber(), event.getPickupNumber(), event.getStatusId(), event.getStatusDescription(), event.getLoginUserID(), new Date());
//        } catch (Exception e) {
//            log.info("pickup header save error in kafka : {}", e.getMessage());
//        }
//    }
//
//    // QualityLine Creation
//    @KafkaListener(topics = "qualityline-save-topic-v1", groupId = "qualityline-save-group-v1", containerFactory = "qualitylineListenerFactory")
//    public void saveConsume(QualityLineSaveEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
//        try {
//            log.info("Quality Line Create Event {} ", event);
//            qualityLineV2Repository.saveAll(event.getQualityLineV2List());
////        qualityLineService.createQualityLineV2(event.getQualityLineV2s(), event.getLoginUserID());
//        } catch (Exception e) {
//            log.warn("exception throwing quality line creation in kafka : {}", e.getMessage());
//        }
//    }
//
//    // QualityHeader Update
//    @KafkaListener(topics = "qualityheader-update-topic-v1", groupId = "qualityheader-update-group-v1", containerFactory = "qualityHeaderUpdateListenerFactory")
//    public void consume(QualityHeaderUpdateEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
//        try {
//            log.info("Quality Header Update Event {} ", event);
//            int qualityHeader = qualityHeaderV2Repository.updateQualityHeader(event.getCompanyCodeId(), event.getPlantId(),
//                    event.getLanguageId(), event.getWarehouseId(), event.getQualityInspectionNo(),
//                    event.getStatusId(), event.getStatusDescription(), event.getQualityCreatedBy());
//            log.info("QualityHeader Updated Affected Row's: {} ", qualityHeader);
//        } catch (Exception e) {
//            log.info("Exception throwing in quality header creation in kafka : {}", e.getMessage());
//        }
//    }
//
//    // OutboundLine Interim Save
//    @KafkaListener(topics = "outboundlineinterim-save-topic-v1", groupId = "outboundlineinterim-save-group-v1", containerFactory = "outboundlineInterimListenerFactory")
//    public void consume(OutboundLineInterimSaveEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
//        try {
//            log.info("OutboundLine Interim Save Event {} ", event.getOutboundLineInterimList());
//            outboundLineInterimRepository.saveAll(event.getOutboundLineInterimList());
//        } catch (Exception e) {
//            log.warn("Exception throw in outbound line interim save exception in kafka : {} ", e.getMessage());
//        }
//    }
//    // DLV_QTY Update
////    @KafkaListener(topics = "dlv_qty-update-topic-v1", groupId = "dlv_qty-update-group-v1", containerFactory = "dlvQtyInterimListenerFactory")
////    public void consume(QualityLineSaveEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
////        log.info("DLV_QTY Update Save Event {} ", event.getQualityLineV2List());
////        qualityLineService.updateDeliveryQty(event.getQualityLineV2List());
////    }
//    // Delivery Confirm
//    @KafkaListener(topics = "delivery-confirm-topic-v1", groupId = "delivery-confirm-group-v1", containerFactory = "deliveryConfirmInterimListenerFactory")
//    public void consume(DeliveryConfirmEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
//        try {
//            log.info("Delivery Confirm Process Started from Kafka: {} ", event);
//            outboundLineService.deliveryConfirmationInKafka(event.getCompanyCodeId(), event.getPlantId(), event.getLanguageId(), event.getWarehouseId(),
//                    event.getPreOutboundNo(), event.getRefDocNumber(), event.getPartnerCode(), event.getLoginUserID());
//        } catch (Exception e) {
//            log.warn("Delivery Confirm error throwing in kafka :{}", e.getMessage());
//        }
//    }
//
//    @KafkaListener(topics = "inboundorder-create-topic-v1", groupId = "inboundorder-create-group-v1", containerFactory = "inboundOrderCreateListenerFactory")
//    public void consume(InboundOrderEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
//        try {
//            log.info("Inbound Order Create Event {} ", event);
//            inboundOrderService.inboundOrderProcess(event.getInboundOrderV2());
//        } catch (Exception e) {
//            int inboundOrder = inboundOrderV2Repository.updateProcessStatus(event.getInboundOrderV2().getOrderId(), 400L, new Date());
//            log.info("Inbound Order Failed status updated Count :{}", inboundOrder);
//            log.warn("Inbound order creation error throwing in kafka : {} ", e.getMessage());
//        }
//    }
//
//    @KafkaListener(topics = "preinboundheader-save-topic-v1", groupId = "preinboundheader-save-group-v1", containerFactory = "preInboundHeaderSaveListenerFactory")
//    public void consume(PreInboundHeaderSaveEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
//        try {
//            log.info("PreInbound Header Save Event {} ", event);
//            preInboundHeaderV2Repository.save(event.getPreInboundHeaderV2());
//            log.info("PreInbound Header Save Event Completed {} ", event);
//        } catch (Exception e) {
//            log.warn("preinboundHeader Save Error in kafka :{}", e.getMessage());
//        }
//    }
//
//    @KafkaListener(topics = "inboundheader-save-topic-v1", groupId = "inboundheader-save-group-v1", containerFactory = "inboundHeaderSaveListenerFactory")
//    public void consume(InboundHeaderSaveEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
//        try {
//            log.info("Inbound Header Save Event {} ", event);
//            inboundHeaderV2Repository.save(event.getInboundHeaderV2());
//            log.info("Inbound Header Save Event Completed {} ", event);
//        } catch (Exception e) {
//            log.warn("Inbound Header save exception throwing {} ", e.getMessage());
//        }
//    }
//
//    @KafkaListener(topics = "stagingheader-save-topic-v1", groupId = "stagingheader-save-group-v1", containerFactory = "stagingHeaderSaveListenerFactory")
//    public void consume(StagingHeaderSaveEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
//        try {
//            log.info("Staging Header Save Event {} ", event);
//            stagingHeaderV2Repository.save(event.getStagingHeader());
//            log.info("Staging Header Save Event Completed {} ", event);
//        } catch (Exception e) {
//            log.warn("Exception throwing in staging header save {}", e.getMessage());
//        }
//    }
//
//
//    @KafkaListener(topics = "preinboundline-save-topic-v1", groupId = "preinboundline-save-group-v1", containerFactory = "preInboundLineSaveListenerFactory")
//    public void consume(PreInboundLineSaveEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
//        try {
//            log.info("PreInbound Line Save Event {} ", event);
//            preInboundLineV2Repository.saveAll(event.getPreInboundLineV2());
//            log.info("PreInbound Line Save Event Completed {} ", event);
//        } catch (Exception e) {
//            log.warn("Exception throwing in preinboundline save {}", e.getMessage());
//        }
//    }
//
//    @KafkaListener(topics = "stagingline-save-topic-v1", groupId = "stagingline-save-group-v1", containerFactory = "stagingLineSaveListenerFactory")
//    public void consume(StagingLineSaveEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
//        try {
//            log.info("Staging Line Save Event {} ", event);
//            stagingLineV2Repository.saveAll(event.getStagingLineEntityV2());
//            log.info("Staging Line Save Event Completed {} ", event);
//        } catch (Exception e) {
//            log.warn("Exception throwing in staging line save : {} ", e.getMessage());
//        }
//    }
//
//    @KafkaListener(topics = "inboundline-save-topic-v1", groupId = "inboundline-save-group-v1", containerFactory = "inboundLineSaveListenerFactory")
//    public void consume(InboundLineSaveEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
//        try {
//            log.info("Inbound Line Save Event {} ", event);
//            inboundLineV2Repository.saveAll(event.getInboundLineV2());
//            log.info("Inbound Line Save Event Completed {} ", event);
//            stagingLineService.updateStagingLineInOrderProcess(event.getInboundLineV2().get(0).getCompanyCode(), event.getInboundLineV2().get(0).getPlantId(),
//                    event.getInboundLineV2().get(0).getLanguageId(), event.getInboundLineV2().get(0).getWarehouseId(), event.getInboundLineV2().get(0).getRefDocNumber(),
//                    event.getInboundLineV2().get(0).getPreInboundNo());
//        } catch (Exception e) {
//            log.warn("Exception throwing in inbound line save {} ", e.getMessage());
//        }
//    }
//
//    @KafkaListener(topics = "grheader-save-topic-v1", groupId = "grheader-save-group-v1", containerFactory = "grHeaderSaveListenerFactory")
//    public void consume(GrHeaderSaveEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
//        try {
//            log.info("GR Header Save Event {} ", event);
//            grHeaderV2Repository.save(event.getGrHeaderV2());
//            log.info("GR Header Save Event Completed {} ", event);
//        } catch (Exception e) {
//            log.info("Gr Exception throw in kafka : {} ", e.getMessage());
//        }
//    }
//
//    @KafkaListener(topics = "directstockrecepit-save-topic-v1", groupId = "directstockrecepit-save-group-v1", containerFactory = "directStockRecepitListenerFactory")
//    public void consumeDirectStockRecepit(InboundLineSaveEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
//        try {
//            log.info("Direct Stock Recepit Save Event {} ", event);
//            preInboundHeaderService.createPutAwayLine(event.getInboundLineV2());
//            log.info("Direct Stock Recepit Save Event Completed {} ", event);
//        } catch (Exception e) {
//            log.info("Exception throw in Direct Stock Receipt {}", e.getMessage());
//        }
//    }
//
//    @KafkaListener(topics = "cyclecountorder-processing-topic-v1", groupId = "cyclecountorder-processing-group-v1", containerFactory = "cycleCountOrderListenerFactory")
//    public void consume(CycleCountOrderEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
//        try {
//            log.info("Cycle Count Order Processing Event {} ", event);
//            inboundOrderService.cycleCountOrderProcess(event.getCycleCountHeader());
//        } catch (Exception e) {
//            log.info("CycleCount Order Exception throwing in kafka {} ", e.getMessage());
//        }
//    }
//
//    @KafkaListener(topics = "stockadjustment-save-topic-v1", groupId = "stockadjustment-save-group-v1", containerFactory = "stockAdjustmentListenerFactory")
//    public void consume(StockAdjustmentEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
//        try {
//            log.info("Stock Adjustment Processing Event {} ", event.getStockAdjustment());
//            stockAdjustmentService.processStockAdjustment(event.getStockAdjustment());
//        } catch (Exception e) {
//            log.info("Exception throwing stock adjustment : {} ", e.getMessage());
//        }
//    }
//
//}
