//package com.tekclover.wms.api.enterprise.service.kafka;
//
//
//import com.tekclover.wms.api.enterprise.model.kafka.*;
//import com.tekclover.wms.api.enterprise.transaction.repository.*;
//import com.tekclover.wms.api.enterprise.transaction.service.PreOutboundHeaderService;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.kafka.annotation.KafkaListener;
//import org.springframework.stereotype.Service;
//
//import java.util.Date;
//
//@Service
//@Slf4j
//public class ConsumerService {
//
//    @Autowired
//    private OutboundOrderProcessingService orderService;
//    @Autowired
//    private OutboundHeaderV2Repository outboundHeaderV2Repository;
//    @Autowired
//    private PreOutboundHeaderV2Repository preOutboundHeaderV2Repository;
//    @Autowired
//    private OrderManagementHeaderV2Repository orderManagementHeaderV2Repository;
//    @Autowired
//    private PreOutboundLineV2Repository preOutboundLineV2Repository;
//    @Autowired
//    private OutboundLineV2Repository outboundLineV2Repository;
//    @Autowired
//    private PickupHeaderV2Repository pickupHeaderV2Repository;
//    @Autowired
//    private PreOutboundHeaderService preOutboundHeaderService;
//    @Autowired
//    private OutboundOrderV2Repository outboundOrderV2Repository;
//    @Autowired
//    private OutboundOrderProcessingService outboundOrderProcessingService;
//
//
//    // OutboundOrder Process
//    @KafkaListener(topics = "outboundorder-processing-topic-v1", groupId = "outboundorder-processing-group-v1", containerFactory = "outboundOrderProcessingListenerFactory")
//    public void consume(OutboundOrderEvent event) throws Exception {
//        try {
//            log.info("Outbound Order Processing Consumer received message: {}", event);
//            orderService.outboundOrderProcessing(event.getOutboundOrderV2());
//            log.info("Outbond Order Processed Completed : {} ", event.getOutboundOrderV2().getOrderId());
//            outboundOrderV2Repository.updateProcessStatus(event.getOutboundOrderV2().getOrderId(), 10L, new Date());
//        } catch (Exception e) {
//            log.info("Exception throwing in outbound order kafka :{}", e.getMessage());
//            log.info("Outbond Order Processed Failed : {} ", event.getOutboundOrderV2().getOrderId());
//            outboundOrderV2Repository.updateProcessStatus(event.getOutboundOrderV2().getOrderId(), 400L, new Date());
//        }
//    }
//
//    // SalesInvoice Process
//    @KafkaListener(topics = "sales-invoice-topic-v1", groupId = "sales-invoice-group-v1", containerFactory = "salesInvoiceListenerFactory")
//    public void consumeSalesInvoice(SalesInvoiceEvent event) throws Exception {
//
//        try {
//            log.info("Sales Invoice Consumer received message: {}", event);
//            int outboundHeader = outboundHeaderV2Repository.updateSalesInvoiceOutboundHeaderV2(
//                    event.getCompanyCode(), event.getBranchCode(), "EN", event.getWarehouseId(),
//                    event.getPickListNumber(), event.getSalesOrderNumber(),
//                    event.getSalesInvoiceNumber(), event.getRequiredDeliveryDate(),
//                    event.getDeliveryType(), event.getCustomerId(),
//                    event.getCustomerName(), event.getAddress(),
//                    event.getPhoneNumber(), event.getAlternateNo(),
//                    event.getStatus(), new Date());
//            log.info("Outbound Header updated Affected Row's: {}", outboundHeader);
//
//            int outboundLine = outboundHeaderV2Repository.updateSalesInvoiceOutboundLineV2(
//                    event.getCompanyCode(), event.getBranchCode(), "EN", event.getWarehouseId(),
//                    event.getPickListNumber(), event.getSalesOrderNumber(),
//                    event.getSalesInvoiceNumber(), event.getRequiredDeliveryDate(),
//                    event.getDeliveryType(), event.getCustomerId(),
//                    event.getCustomerName(), event.getAddress(),
//                    event.getPhoneNumber(), event.getAlternateNo(),
//                    event.getStatus(), new Date());
//            log.info("Outbound Line updated Affected Row's: {}", outboundLine);
//        } catch (Exception e) {
//            log.info("Exception throw in sales invoice : {} ", e.getMessage());
//        }
//    }
//
//    @KafkaListener(topics = "preoutboundheader-save-topic-v1", groupId = "preoutboundheader-save-group-v1", containerFactory = "preOutboundHeaderSaveListenerFactory")
//    public void consumePreOutboundHeaderSaveEvent(PreOutboundHeaderSaveEvent event) throws Exception {
//       try {
//           log.info("PreOutboundHeader Save Consumer received message: {}", event);
//           preOutboundHeaderV2Repository.save(event.getPreOutboundHeaderV2());
//       } catch (Exception e) {
//           log.info("Exception throwing in preoutbound header save process : {} ", e.getMessage());
//       }
//    }
//
//    @KafkaListener(topics = "ordermanagementheader-save-topic-v1", groupId = "ordermanagementheader-save-group-v1", containerFactory = "orderManagementHeaderSaveListenerFactory")
//    public void consumeOrderManagementHeaderSaveEvent(OrderManagementHeaderEvent event) throws Exception {
//        try {
//            log.info("OrderManagementHeader Save Consumer received message: {}", event);
//            orderManagementHeaderV2Repository.save(event.getOrderManagementHeaderV2());
//        } catch (Exception e) {
//            log.info("Exception throwing in OrderManagementHeader save : {} ", e.getMessage());
//        }
//    }
//
//    @KafkaListener(topics = "outboundheader-save-topic-v1", groupId = "outboundheader-save-group-v1", containerFactory = "outboundHeaderSaveListenerFactory")
//    public void consumeOutboundHeaderSaveEvent(OutboundHeaderSaveEvent event) throws Exception {
//        try {
//            log.info("OutboundHeader Save Consumer received message: {}", event);
//            outboundHeaderV2Repository.save(event.getOutboundHeaderV2());
//        } catch (Exception e) {
//            log.info("OutboundHeader Save Consumer Exception : {}", e.getMessage());
//        }
//    }
//
//    @KafkaListener(topics = "preoutboundline-save-topic-v1", groupId = "preoutboundline-save-group-v1", containerFactory = "preOutboundLineSaveListenerFactory")
//    public void consumePreOutboundLineSaveEvent(PreOutboundLineEvent event) throws Exception {
//        try {
//            log.info("PreOutboundLine Save Consumer received message: {}", event);
//            preOutboundLineV2Repository.saveAll(event.getPreOutboundLineV2List());
//        } catch (Exception e) {
//            log.info("PreOutboundLine Save Consumer Exception throwing :{}", e.getMessage());
//        }
//    }
//
//    @KafkaListener(topics = "outboundline-save-topic-v1", groupId = "outboundline-save-group-v1", containerFactory = "outboundLineSaveListenerFactory")
//    public void consumeOutboundLineSaveEvent(OutboundLineSaveEvent event) throws Exception {
//        try {
//            log.info("OutboundLine Save Consumer received message: {}", event);
//            outboundLineV2Repository.saveAll(event.getOutboundLineV2List());
//        } catch (Exception e) {
//            log.info("OutboundLine Save Consumer Exception throwing : {} ", e.getMessage());
//        }
//    }
//
//    @KafkaListener(topics = "pickupheader-save-topic-v1", groupId = "pickupheader-save-group-v1", containerFactory = "pickupHeaderSaveListenerFactory")
//    public void consumePickupHeaderV2Event(PickupHeaderV2Event event) throws Exception {
//        try {
//            log.info("PickupHeader Save Consumer received message: {}", event);
//            pickupHeaderV2Repository.saveAll(event.getPickupHeaderV2List());
//            log.info("Notification Process Started ");
//            outboundOrderProcessingService.sendPushNotification(event.getPickupHeaderV2List().get(0).getPreOutboundNo(), event.getPickupHeaderV2List().get(0).getWarehouseId());
//            log.info("Notification Process Completed ");
//        } catch (Exception e) {
//            log.info("Exception thrwoing in PickupHeader Save : {} ", e.getMessage());
//        }
//    }
//
//    @KafkaListener(topics = "picklist-cancellation-event-v1", groupId = "picklist-cancellation-group-v1", containerFactory = "pickListCancellationListenerFactory")
//    public void consumePickupLineV2Event(PickListCancellationEvent event) throws Exception {
//       try {
//           log.info("PickList Cancellation Consumer received message: {}", event);
//           preOutboundHeaderService.createPickListCancellation(event.getCompanyCodeId(), event.getPlantId(), event.getLanguageId(), event.getWarehouseId(),
//                   event.getOldPickListNumber(), event.getNewPickListNumber(),
//                   event.getPreOutboundNo(), event.getCreatePickListCancellation(), event.getLoginUserID());
//       } catch (Exception e) {
//           log.info("Picklist Cancellation Consumer Exception throwing : {} ", e.getMessage());
//       }
//    }
//
//
//}
