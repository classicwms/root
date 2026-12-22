package com.tekclover.wms.api.transaction.service.kafka;


import com.tekclover.wms.api.transaction.model.dto.ImBasicData1;
import com.tekclover.wms.api.transaction.model.dto.ImBasicData1V2;
import com.tekclover.wms.api.transaction.model.kafka.*;
import com.tekclover.wms.api.transaction.model.outbound.quality.v2.AddQualityLineV2;
import com.tekclover.wms.api.transaction.repository.*;
import com.tekclover.wms.api.transaction.service.*;
import com.tekclover.wms.api.transaction.util.CommonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Service;

import javax.persistence.EntityNotFoundException;
import java.lang.reflect.InvocationTargetException;
import java.text.ParseException;
import java.util.Date;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConsumerService {

    @Autowired
    PickupLineV2Repository pickupLineV2Repository;

    @Autowired
    PickupLineService pickupLineService;

    @Autowired
    PickupHeaderV2Repository pickupHeaderV2Repository;
    @Autowired
    QualityLineService qualityLineService;
    @Autowired
    QualityHeaderV2Repository qualityHeaderV2Repository;
    @Autowired
    OutboundLineInterimRepository outboundLineInterimRepository;
    @Autowired
    QualityLineV2Repository qualityLineV2Repository;
    @Autowired
    OutboundLineService outboundLineService;
    @Autowired
    InboundOrderService inboundOrderService;
    @Autowired
    PreInboundHeaderV2Repository preInboundHeaderV2Repository;
    @Autowired
    InboundHeaderV2Repository inboundHeaderV2Repository;
    @Autowired
    StagingHeaderV2Repository stagingHeaderV2Repository;
    @Autowired
    PreInboundLineV2Repository preInboundLineV2Repository;
    @Autowired
    StagingLineV2Repository stagingLineV2Repository;
    @Autowired
    InboundLineV2Repository inboundLineV2Repository;
    @Autowired
    GrHeaderV2Repository grHeaderV2Repository;
    @Autowired
    StagingLineService stagingLineService;
    @Autowired
    PreInboundHeaderService preInboundHeaderService;
    @Autowired
    StockAdjustmentService stockAdjustmentService;
    @Autowired
    InboundOrderV2Repository inboundOrderV2Repository;
    @Autowired
    StockAdjustmentMiddlewareService stockAdjustmentMiddlewareService;
    @Autowired
    ImBasicData1V2Repository imbasicdata1Repository;


    // PickupLine Creation Process
    @KafkaListener(topics = "pickupline-topic-v1", groupId = "pickupline-group-v1", containerFactory = "pickupLineListenerFactory")
    public void consume(PickupLineEvent event) throws Exception {
        try {
        pickupLineService.createPickupLineNonCBMV2(event.getPickupLines(), event.getLoginUserID());
        } catch (Exception e) {
            log.info("PickupLine Creation Exception in kafka " + e.getMessage());
    }
    }


    @KafkaListener(topics = "inboundorder-create-topic-v1", groupId = "inboundorder-create-group-v1", containerFactory = "inboundOrderCreateListenerFactory")
    public void consume(InboundOrderEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
        try {
        log.info("Inbound Order Create Event {} ", event);
        inboundOrderService.inboundOrderProcess(event.getInboundOrderV2());
            inboundOrderV2Repository.updateProcessStatus(event.getInboundOrderV2().getOrderId(), 10L, new Date());
        } catch (Exception e) {
            log.info("Inbound Order Creation Exception in kafka " + e.getMessage());
            inboundOrderV2Repository.updateProcessStatus(event.getInboundOrderV2().getOrderId(), 400L, new Date());
        }
    }

    @KafkaListener(topics = "preinboundheader-save-topic-v1", groupId = "preinboundheader-save-group-v1", containerFactory = "preInboundHeaderSaveListenerFactory")
    public void consume(PreInboundHeaderSaveEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
        try {
        log.info("PreInbound Header Save Event {} ", event);
        preInboundHeaderV2Repository.save(event.getPreInboundHeaderV2());
        log.info("PreInbound Header Save Event Completed {} ", event);
        } catch (Exception e) {
            log.info("PreInbound Header Save Exception in kafka " + e.getMessage());
        }
    }

    @KafkaListener(topics = "inboundheader-save-topic-v1", groupId = "inboundheader-save-group-v1", containerFactory = "inboundHeaderSaveListenerFactory")
    public void consume(InboundHeaderSaveEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
        try {
        log.info("Inbound Header Save Event {} ", event);
        inboundHeaderV2Repository.save(event.getInboundHeaderV2());
        log.info("Inbound Header Save Event Completed {} ", event);
        } catch (Exception e) {
            log.info("Inbound Header Save Exception in kafka " + e.getMessage());
        }
    }

    @KafkaListener(topics = "stagingheader-save-topic-v1", groupId = "stagingheader-save-group-v1", containerFactory = "stagingHeaderSaveListenerFactory")
    public void consume(StagingHeaderSaveEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
        try {
        log.info("Staging Header Save Event {} ", event);
        stagingHeaderV2Repository.save(event.getStagingHeader());
        log.info("Staging Header Save Event Completed {} ", event);
        } catch (Exception e) {
            log.info("Staging Header Save Exception in kafka " + e.getMessage());
        }
    }

    @KafkaListener(topics = "preinboundline-save-topic-v1", groupId = "preinboundline-save-group-v1", containerFactory = "preInboundLineSaveListenerFactory")
    public void consume(PreInboundLineSaveEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
        try {
        log.info("PreInbound Line Save Event {} ", event);
        preInboundLineV2Repository.saveAll(event.getPreInboundLineV2());
        log.info("PreInbound Line Save Event Completed {} ", event);
        } catch (Exception e) {
            log.info("PreInbound Line Save Exception in kafka " + e.getMessage());
        }
    }

    @KafkaListener(topics = "stagingline-save-topic-v1", groupId = "stagingline-save-group-v1", containerFactory = "stagingLineSaveListenerFactory")
    public void consume(StagingLineSaveEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
        try {
        log.info("Staging Line Save Event {} ", event);
        stagingLineV2Repository.saveAll(event.getStagingLineEntityV2());
        log.info("Staging Line Save Event Completed {} ", event);
        } catch (Exception e) {
            log.info("Staging Line Save Exception in kafka " + e.getMessage());
        }
    }

    @KafkaListener(topics = "inboundline-save-topic-v1", groupId = "inboundline-save-group-v1", containerFactory = "inboundLineSaveListenerFactory")
    public void consume(InboundLineSaveEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
        try {
        log.info("Inbound Line Save Event {} ", event);
        inboundLineV2Repository.saveAll(event.getInboundLineV2());
        log.info("Inbound Line Save Event Completed {} ", event);
        stagingLineService.updateStagingLineInOrderProcess(event.getInboundLineV2().get(0).getCompanyCode(), event.getInboundLineV2().get(0).getPlantId(),
                event.getInboundLineV2().get(0).getLanguageId(), event.getInboundLineV2().get(0).getWarehouseId(), event.getInboundLineV2().get(0).getRefDocNumber(),
                event.getInboundLineV2().get(0).getPreInboundNo());
        } catch (Exception e) {
            log.info("Inbound Line Save Exception in kafka " + e.getMessage());
        }
    }

    @KafkaListener(topics = "grheader-save-topic-v1", groupId = "grheader-save-group-v1", containerFactory = "grHeaderSaveListenerFactory")
    public void consume(GrHeaderSaveEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
        try {
        log.info("GR Header Save Event {} ", event);
        grHeaderV2Repository.save(event.getGrHeaderV2());
        log.info("GR Header Save Event Completed {} ", event);
        } catch (Exception e) {
            log.info("GR Header Save Exception in kafka " + e.getMessage());
        }
    }

    @KafkaListener(topics = "directstockrecepit-save-topic-v1", groupId = "directstockrecepit-save-group-v1", containerFactory = "directStockRecepitListenerFactory")
    public void consumeDirectStockRecepit(InboundLineSaveEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
        try {
        log.info("Direct Stock Recepit Save Event {} ", event);
        preInboundHeaderService.createPutAwayLine(event.getInboundLineV2());
        log.info("Direct Stock Recepit Save Event Completed {} ", event);
        } catch (Exception e) {
            log.info("Direct Stock Recepit Save Exception in kafka " + e.getMessage());
        }
    }


    @KafkaListener(topics = "imbasicdata1-create-topic-v1", groupId = "imbasicdata1-create-group-v1", containerFactory = "imBasicDataListenerFactory")
    public void consumeImBasicData1(ImBasicData1Event event) throws ParseException, InvocationTargetException, IllegalAccessException {
        try {
        log.info("ImBasicData1 Save Event Started {} ", event);
        ImBasicData1 im1 = event.getImBasicData1();
                ImBasicData1V2 dbImBasicData1 = new ImBasicData1V2();
                Optional<ImBasicData1V2> duplicateImBasicData1 =
                        imbasicdata1Repository.findByItemCodeAndCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndManufacturerPartNoAndDeletionIndicator(
                                im1.getItemCode(), im1.getCompanyCodeId(), im1.getPlantId(), im1.getLanguageId(), im1.getWarehouseId(), im1.getManufacturerPartNo(), 0L);

                if (!duplicateImBasicData1.isEmpty()) {
                    log.info("ImbasicData1 is getting duplicate");
                } else {
                    BeanUtils.copyProperties(im1, dbImBasicData1, CommonUtils.getNullPropertyNames(im1));
                    if(im1.getCapacityCheck() != null) {
                        dbImBasicData1.setCapacityCheck(im1.getCapacityCheck());
                    }
                    if(im1.getCapacityCheck() == null) {
                        dbImBasicData1.setCapacityCheck(false);
                    }
                    if(im1.getItemType() == null) {
                        dbImBasicData1.setItemType(1L);
                    }
                    dbImBasicData1.setDeletionIndicator(0L);
                    dbImBasicData1.setCreatedBy("AMS");
                    dbImBasicData1.setUpdatedBy("AMS");
                    dbImBasicData1.setCreatedOn(new Date());
                    dbImBasicData1.setUpdatedOn(new Date());
                    imbasicdata1Repository.save(dbImBasicData1);
                }
        log.info("ImBasicData1 Save Event Completed {} ", event);
        } catch (Exception e) {
            log.info("ImBasicData1 Save Exception in kafka " + e.getMessage());
        }
    }



    @KafkaListener(topics = "cyclecountorder-processing-topic-v1", groupId = "cyclecountorder-processing-group-v1", containerFactory = "cycleCountOrderListenerFactory")
    public void consume(CycleCountOrderEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
        try {
        log.info("Cycle Count Order Processing Event {} ", event);
        inboundOrderService.cycleCountOrderProcess(event.getCycleCountHeader());
        } catch (Exception e) {
            log.info("Cycle Count Order Processing Exception in kafka " + e.getMessage());
        }
    }

    @KafkaListener(topics = "stockadjustment-save-topic-v1", groupId = "stockadjustment-save-group-v1", containerFactory = "stockAdjustmentListenerFactory")
    public void consume(StockAdjustmentEvent event) throws ParseException, InvocationTargetException, IllegalAccessException {
        try {
        log.info("Stock Adjustment Processing Event {} ", event.getStockAdjustment());
        stockAdjustmentService.processStockAdjustment(event.getStockAdjustment());
        stockAdjustmentMiddlewareService.updateProcessedOrderV2(event.getStockAdjustment().getStockAdjustmentId(), 10L);
        } catch (Exception e) {
            log.info("Stock Adjustment Processing Exception in kafka " + e.getMessage());
            stockAdjustmentMiddlewareService.updateProcessedOrderV2(event.getStockAdjustment().getStockAdjustmentId(), 400L);
        }
    }

//    // QualityLine Creation Processa
//    @KafkaListener(topics = "qualityline-create-topic-v7", groupId = "qualityline-create-topic-v7", containerFactory = "qualityLineProcessListenerFactory")
//    public void consume(QualityLineCreateEvent event) throws Exception {
//        try {
//            log.info("Stock Adjustment Processing Event {} ", event.getQualityLineV2s());
//        qualityLineService.createQualityLineV2(event.getQualityLineV2s(), event.getLoginUserID());
//        } catch (Exception e) {
//            log.info("Quality Line Creation Exception in kafka " + e.getMessage());
//        }
//    }

    @KafkaListener(topics = "qualityline-create-topic-v7", groupId = "qualityline-create-topic-v7",
            containerFactory = "qualityLineProcessListenerFactory")
    public void consume(QualityLineCreateEvent event,
                        @Header(KafkaHeaders.RECEIVED_PARTITION_ID) int partition,
                        @Header(KafkaHeaders.OFFSET) long offset) {
        long start = System.currentTimeMillis();
        log.info("QualityLine Create Event START partition={} offset={} lines={}",
                partition, offset, event.getQualityLineV2s().size());
        try {
            qualityLineService.createQualityLineV2(event.getQualityLineV2s(), event.getLoginUserID());
            log.info("QualityLine Create Event DONE offset={} in {} ms", offset, System.currentTimeMillis() - start);
        } catch (Throwable e) {
            log.error("Quality Line Creation failed partition={} offset={}", partition, offset, e);
        }
    }
}
