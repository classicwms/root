package com.tekclover.wms.api.enterprise.service.kafka;

import com.tekclover.wms.api.enterprise.controller.exception.BadRequestException;
import com.tekclover.wms.api.enterprise.model.kafka.*;
import com.tekclover.wms.api.enterprise.transaction.model.IKeyValuePair;
import com.tekclover.wms.api.enterprise.transaction.model.auth.AuthToken;
import com.tekclover.wms.api.enterprise.transaction.model.dto.HHTUser;
import com.tekclover.wms.api.enterprise.transaction.model.outbound.ordermangement.v2.OrderManagementHeaderV2;
import com.tekclover.wms.api.enterprise.transaction.model.outbound.ordermangement.v2.OrderManagementLineV2;
import com.tekclover.wms.api.enterprise.transaction.model.outbound.pickup.v2.PickupHeaderV2;
import com.tekclover.wms.api.enterprise.transaction.model.outbound.preoutbound.v2.OutboundIntegrationHeaderV2;
import com.tekclover.wms.api.enterprise.transaction.model.outbound.preoutbound.v2.OutboundIntegrationLineV2;
import com.tekclover.wms.api.enterprise.transaction.model.outbound.preoutbound.v2.PreOutboundHeaderV2;
import com.tekclover.wms.api.enterprise.transaction.model.outbound.preoutbound.v2.PreOutboundLineV2;
import com.tekclover.wms.api.enterprise.transaction.model.outbound.v2.OutboundHeaderV2;
import com.tekclover.wms.api.enterprise.transaction.model.outbound.v2.OutboundLineV2;
import com.tekclover.wms.api.enterprise.transaction.model.outbound.v2.PickListCancellation;
import com.tekclover.wms.api.enterprise.transaction.model.warehouse.WarehouseId;
import com.tekclover.wms.api.enterprise.transaction.model.warehouse.outbound.v2.OutboundOrderLineV2;
import com.tekclover.wms.api.enterprise.transaction.model.warehouse.outbound.v2.OutboundOrderV2;
import com.tekclover.wms.api.enterprise.transaction.repository.*;
import com.tekclover.wms.api.enterprise.transaction.service.*;
import com.tekclover.wms.api.enterprise.transaction.util.CommonUtils;
import com.tekclover.wms.api.enterprise.transaction.util.DateUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class OutboundOrderProcessingService extends BaseService {

    @Autowired
    OutboundOrderV2Repository outboundOrderV2Repository;
    @Autowired
    PreOutboundHeaderV2Repository preOutboundHeaderV2Repository;
    @Autowired
    RedisService redisService;
    @Autowired
    ProducerService producerService;
    @Autowired
    ImBasicData1Repository imBasicData1Repository;
    @Autowired
    AllocationService allocationService;
    @Autowired
    OrderManagementLineV2Repository orderManagementLineV2Repository;
    @Autowired
    PickupHeaderV2Repository pickupHeaderV2Repository;
    @Autowired
    PushNotificationService pushNotificationService;
    @Autowired
    OutboundHeaderV2Repository outboundHeaderV2Repository;
    String statusDescription = null;
   @Autowired
   OrderManagementLineService orderManagementLineService;
   @Autowired
    PreOutboundHeaderService preOutboundHeaderService;
    @Autowired
    PickupHeaderService pickupHeaderService;
    /**
     * @param dbOBOrder outbound Order Processing
     */
    public void outboundOrderProcessing(OutboundOrderV2 dbOBOrder) throws Exception {

        log.info("Outbound Order Processing Service : " + dbOBOrder.getOrderId());
//        outboundOrderV2Repository.updateProcessStatus(dbOBOrder.getRefDocumentNo(), 1L, new Date());  // Update Process Status to 1 (Processing)
//        log.info("OB Process Initiated : " + dbOBOrder.getOrderId());
        OutboundIntegrationHeaderV2 outboundIntegrationHeader = new OutboundIntegrationHeaderV2();
        BeanUtils.copyProperties(dbOBOrder, outboundIntegrationHeader, CommonUtils.getNullPropertyNames(dbOBOrder));
        outboundIntegrationHeader.setId(dbOBOrder.getOrderId());
        outboundIntegrationHeader.setCompanyCode(dbOBOrder.getCompanyCode());
        outboundIntegrationHeader.setBranchCode(dbOBOrder.getBranchCode());
        outboundIntegrationHeader.setReferenceDocumentType(dbOBOrder.getRefDocumentType());
        outboundIntegrationHeader.setMiddlewareId(dbOBOrder.getMiddlewareId());
        outboundIntegrationHeader.setMiddlewareTable(dbOBOrder.getMiddlewareTable());
        outboundIntegrationHeader.setReferenceDocumentType(dbOBOrder.getRefDocumentType());
        outboundIntegrationHeader.setSalesOrderNumber(dbOBOrder.getSalesOrderNumber());
        outboundIntegrationHeader.setPickListNumber(dbOBOrder.getPickListNumber());
        outboundIntegrationHeader.setTokenNumber(dbOBOrder.getTokenNumber());
        outboundIntegrationHeader.setTargetCompanyCode(dbOBOrder.getTargetCompanyCode());
        outboundIntegrationHeader.setTargetBranchCode(dbOBOrder.getTargetBranchCode());
        if (dbOBOrder.getOutboundOrderTypeID() == 3L) {
            outboundIntegrationHeader.setStatus(dbOBOrder.getPickListStatus());
            outboundIntegrationHeader.setRequiredDeliveryDate(dbOBOrder.getRequiredDeliveryDate());
        }
        if (dbOBOrder.getOutboundOrderTypeID() != 3L) {
            outboundIntegrationHeader.setStatus(dbOBOrder.getStatus());
        }

        if (outboundIntegrationHeader.getOutboundOrderTypeID() == 4) {
            outboundIntegrationHeader.setSalesInvoiceNumber(dbOBOrder.getSalesInvoiceNumber());
            outboundIntegrationHeader.setSalesOrderNumber(dbOBOrder.getSalesOrderNumber());
            outboundIntegrationHeader.setRequiredDeliveryDate(dbOBOrder.getSalesInvoiceDate());
            outboundIntegrationHeader.setDeliveryType(dbOBOrder.getDeliveryType());
            outboundIntegrationHeader.setCustomerId(dbOBOrder.getCustomerId());
            outboundIntegrationHeader.setCustomerName(dbOBOrder.getCustomerName());
            outboundIntegrationHeader.setAddress(dbOBOrder.getAddress());
            outboundIntegrationHeader.setPhoneNumber(dbOBOrder.getPhoneNumber());
            outboundIntegrationHeader.setAlternateNo(dbOBOrder.getAlternateNo());
            outboundIntegrationHeader.setStatus(dbOBOrder.getStatus());
        }

        List<OutboundIntegrationLineV2> outboundIntegrationLineList = new ArrayList<>();
        log.info("ob line list: " + dbOBOrder.getLine().size());
        for (OutboundOrderLineV2 line : dbOBOrder.getLine()) {
            OutboundIntegrationLineV2 outboundIntegrationLine = new OutboundIntegrationLineV2();
            BeanUtils.copyProperties(line, outboundIntegrationLine, CommonUtils.getNullPropertyNames(line));
            outboundIntegrationLine.setCompanyCode(line.getFromCompanyCode());
            outboundIntegrationLine.setBranchCode(line.getSourceBranchCode());
            outboundIntegrationLine.setManufacturerName(line.getManufacturerName());
            outboundIntegrationLine.setManufacturerCode(line.getManufacturerName());
            outboundIntegrationLine.setMiddlewareId(line.getMiddlewareId());
            outboundIntegrationLine.setMiddlewareHeaderId(line.getMiddlewareHeaderId());
            outboundIntegrationLine.setMiddlewareTable(line.getMiddlewareTable());
            outboundIntegrationLine.setSalesInvoiceNo(line.getSalesInvoiceNo());
            outboundIntegrationLine.setReferenceDocumentType(dbOBOrder.getRefDocumentType());
            outboundIntegrationLine.setRefField1ForOrderType(line.getRefField1ForOrderType());
            outboundIntegrationLine.setSalesOrderNumber(line.getSalesOrderNo());
            outboundIntegrationLine.setSupplierInvoiceNo(line.getSupplierInvoiceNo());
            outboundIntegrationLine.setPickListNo(line.getPickListNo());
            outboundIntegrationLine.setManufacturerFullName(line.getManufacturerFullName());
            outboundIntegrationLineList.add(outboundIntegrationLine);
        }
        outboundIntegrationHeader.setOutboundIntegrationLines(outboundIntegrationLineList);
        // Processing Outbound Order
        processOutboundReceivedV2(outboundIntegrationHeader);
    }


    /**
     * @param outboundIntegrationHeader outboundValues
     */
    void processOutboundReceivedV2(OutboundIntegrationHeaderV2 outboundIntegrationHeader) throws Exception {
        try {
            /*
             * Checking whether received refDocNumber processed already.
             */
            log.info("Outbound Process Initiated----> " + outboundIntegrationHeader.getRefDocumentNo() + ", " + outboundIntegrationHeader.getOutboundOrderTypeID());
            Optional<PreOutboundHeaderV2> orderProcessedStatus =
                    preOutboundHeaderV2Repository.findByRefDocNumberAndCompanyCodeIdAndPlantIdAndOutboundOrderTypeIdAndDeletionIndicator(
                            outboundIntegrationHeader.getRefDocumentNo(), outboundIntegrationHeader.getCompanyCode(), outboundIntegrationHeader.getBranchCode(),
                            outboundIntegrationHeader.getOutboundOrderTypeID(), 0L);

            if (orderProcessedStatus.isPresent()) {
                throw new BadRequestException("Order :" + outboundIntegrationHeader.getRefDocumentNo() +
                        " already processed. Reprocessing can't be allowed.");
            }

            PickListCancellation createPickListCancellation = null;
            Optional<WarehouseId> warehouse = null;
            String warehouseId = null;
            String companyCodeId = null;
            String plantId = null;
            String languageId = null;

            try {
                warehouse = redisService.getWarehouseId(outboundIntegrationHeader.getCompanyCode(), outboundIntegrationHeader.getBranchCode());
                log.info("warehouse : " + warehouse.get().getWarehouseId());

                warehouseId = warehouse.get().getWarehouseId();
                companyCodeId = outboundIntegrationHeader.getCompanyCode();
                plantId = outboundIntegrationHeader.getBranchCode();
                languageId = warehouse.get().getLanguageId();
                log.info("warehouseId : " + warehouseId);
            } catch (Exception e) {
                e.printStackTrace();
                throw e;
            }

            if (outboundIntegrationHeader.getOutboundOrderTypeID() == 4 || outboundIntegrationHeader.getReferenceDocumentType().equalsIgnoreCase("Sales Invoice")) {
                log.info("Sales Invoice Process Kafka published for RefDocNumber is: {} ", outboundIntegrationHeader.getRefDocumentNo());
                producerService.salesInvoiceEvent(
                        new SalesInvoiceEvent(
                                outboundIntegrationHeader.getCompanyCode(), outboundIntegrationHeader.getBranchCode(), "EN", warehouseId,
                                outboundIntegrationHeader.getPickListNumber(), outboundIntegrationHeader.getSalesOrderNumber(),
                                outboundIntegrationHeader.getSalesInvoiceNumber(), outboundIntegrationHeader.getRequiredDeliveryDate(),
                                outboundIntegrationHeader.getDeliveryType(), outboundIntegrationHeader.getCustomerId(),
                                outboundIntegrationHeader.getCustomerName(), outboundIntegrationHeader.getAddress(),
                                outboundIntegrationHeader.getPhoneNumber(), outboundIntegrationHeader.getAlternateNo(),
                                outboundIntegrationHeader.getStatus()));
            } else {
                //PickList Cancellation
                if (outboundIntegrationHeader.getOutboundOrderTypeID() == 3) {
                    log.info("Executing PickList cancellation scenario pre - checkup process");
                    String salesOrderNumber = outboundIntegrationHeader.getSalesOrderNumber();
                    companyCodeId = outboundIntegrationHeader.getCompanyCode();
                    plantId = outboundIntegrationHeader.getBranchCode();
                    warehouseId = outboundIntegrationHeader.getWarehouseID();
                    languageId = outboundIntegrationHeader.getLanguageId();

                    //Check WMS order table
                    List<OutboundHeaderV2> outbound = outboundHeaderV2Repository.findBySalesOrderNumberAndOutboundOrderTypeIdAndDeletionIndicator(salesOrderNumber, outboundIntegrationHeader.getOutboundOrderTypeID(), 0L);
                    log.info("SalesOrderNumber already Exist: ---> PickList Cancellation to be executed " + salesOrderNumber);
                    String newPickListNo = outboundIntegrationHeader.getPickListNumber();
                    if (outbound != null && !outbound.isEmpty()) {
                        List<OutboundHeaderV2> oldPickListNo = outbound.stream().filter(n -> !n.getPickListNumber().equalsIgnoreCase(newPickListNo)).collect(Collectors.toList());
                        log.info("Old PickList Number, New PickList Number: " + oldPickListNo + ", " + newPickListNo);

                        if (oldPickListNo != null && !oldPickListNo.isEmpty()) {
                            for (OutboundHeaderV2 oldPickListNumber : oldPickListNo) {
                                OutboundHeaderV2 outboundOrderV2 =
                                        outboundHeaderV2Repository.findByCompanyCodeIdAndLanguageIdAndPlantIdAndWarehouseIdAndRefDocNumberAndPreOutboundNoAndDeletionIndicator(
                                                companyCodeId, languageId, plantId, warehouseId, oldPickListNumber.getPickListNumber(), oldPickListNumber.getPreOutboundNo(), 0L);
                                log.info("Outbound Order status ---> Delivered for old Picklist Number: " + outboundOrderV2 + ", " + oldPickListNumber);

                                if (outboundOrderV2 != null && outboundOrderV2.getInvoiceNumber() != null) {
                                    // Update error message for the new PicklistNo
                                    throw new BadRequestException("Picklist cannot be cancelled as Sales order associated with picklist - Invoice has been raised");
                                }

                                log.info("Old PickList Number: " + oldPickListNumber.getPickListNumber() + ", " +
                                        oldPickListNumber.getPreOutboundNo() + " Cancellation Initiated and followed by New PickList " + newPickListNo + " creation started");

                                //Delete old PickListData
                                createPickListCancellation = preOutboundHeaderService.pickListCancellationNew(companyCodeId, plantId, languageId, warehouseId, oldPickListNumber.getPickListNumber(), newPickListNo, oldPickListNumber.getPreOutboundNo(), "MW_AMS");
                            }
                        }
                    }
                }

                // Getting PreOutboundNo from NumberRangeTable
                String preOutboundNo = getPreOutboundNo(warehouseId, companyCodeId, plantId, languageId);
                String refField1ForOrderType = null;

                // PreOutboundHeader
                PreOutboundHeaderV2 createdPreOutboundHeader = createPreOutboundHeaderV2(companyCodeId,
                        plantId, languageId, warehouseId, preOutboundNo, outboundIntegrationHeader, refField1ForOrderType);
                log.info("preOutboundHeader Values : " + createdPreOutboundHeader);

                // OrderManagementHeder
                OrderManagementHeaderV2 createdOrderManagementHeader = createOrderManagementHeaderV2(createdPreOutboundHeader);
                log.info("OrderMangementHeader Values : " + createdOrderManagementHeader);

                // OutboundHeader
                OutboundHeaderV2 outboundHeader = createOutboundHeaderV2(createdPreOutboundHeader, outboundIntegrationHeader);
                log.info("OutboundHeader Values" + outboundHeader);

                // PreOutboundLine
                List<PreOutboundLineV2> createdPreOutboundLineList = new ArrayList<>();
                for (OutboundIntegrationLineV2 outboundIntegrationLine : outboundIntegrationHeader.getOutboundIntegrationLines()) {
                    // PreOutboundLine
                    PreOutboundLineV2 preOutboundLine = createPreOutboundLineV2(companyCodeId,
                            plantId, languageId, warehouseId, preOutboundNo, outboundIntegrationHeader, outboundIntegrationLine);
                    log.info("preOutboundLine created---1---> : " + preOutboundLine);
                    createdPreOutboundLineList.add(preOutboundLine);
                }

                // OrderManagementLine
                allocationService.createOrderManagementLine(outboundIntegrationHeader, createdPreOutboundLineList);

                // OutboundLine
                List<OutboundLineV2> createOutboundLineList = createOutboundLineV2(createdPreOutboundLineList, outboundIntegrationHeader);
                log.info("createOutboundLine created : " + createOutboundLineList);

                // Kafka
                log.info("PreOutboundHeader Save in kafka published for RefDocNumber is: {} ", outboundIntegrationHeader.getRefDocumentNo());
                producerService.preOutboundHeaderSaveEvent(new PreOutboundHeaderSaveEvent(createdPreOutboundHeader));

                log.info("OrderManagementHeader Save in kafka published for RefDocNumber is: {} ", outboundIntegrationHeader.getRefDocumentNo());
                producerService.orderManagementHeaderSaveEvent(new OrderManagementHeaderEvent(createdOrderManagementHeader));

                log.info("OutboundHeader Save in kafka published for RefDocNumber is: {} ", outboundIntegrationHeader.getRefDocumentNo());
                producerService.outboundHeaderSaveEvent(new OutboundHeaderSaveEvent(outboundHeader));

                log.info("PreOutboundLine Save in kafka published for RefDocNumber is: {} ", outboundIntegrationHeader.getRefDocumentNo());
                producerService.preOutboundLineSaveEvent(new PreOutboundLineEvent(createdPreOutboundLineList));

                log.info("OutboundLine Save in kafka published for RefDocNumber is: {} ", outboundIntegrationHeader.getRefDocumentNo());
                producerService.outboundLineSaveEvent(new OutboundLineSaveEvent(createOutboundLineList));

                // Updating the No Stock Status in PreOutboundHeader and PreOutboundLine when condition is satisfied
                statusDescription = redisService.getStatusDescription(47L, languageId);
                orderManagementLineV2Repository.updateNostockStatusUpdateProc(companyCodeId, plantId, languageId, warehouseId, outboundHeader.getRefDocNumber(), outboundHeader.getPreOutboundNo(), 47L, statusDescription);
                log.info("No stock status updated in preinbound header and line, outbound header using stored procedure when condition is satisfied");

                // Assign Picker
                if ((warehouseId.equalsIgnoreCase("300") && outboundIntegrationHeader.getOutboundOrderTypeID() == 3L)) {
                    createPickUpHeaderAssignPickerModified(companyCodeId, plantId, languageId, warehouseId, outboundIntegrationHeader,
                            preOutboundNo, outboundHeader.getRefDocNumber(), outboundHeader.getPartnerCode());
                }

                //PickList Cancellation
                if (outboundIntegrationHeader.getOutboundOrderTypeID() == 3) {
                    if (createPickListCancellation != null) {
                        log.info("Executing Post PickList cancellation scenario");
                        String salesOrderNumber = outboundIntegrationHeader.getSalesOrderNumber();
                        companyCodeId = outboundIntegrationHeader.getCompanyCode();
                        plantId = outboundIntegrationHeader.getBranchCode();
                        warehouseId = outboundIntegrationHeader.getWarehouseID();
                        languageId = outboundIntegrationHeader.getLanguageId();
                        //String loginUserID = "MW_AMS";                                     //Hard Coded

                        log.info("PickList Cancellation Event Kafka published for RefDocNumber is: {} ", outboundIntegrationHeader.getRefDocumentNo());
                        producerService.sendPickupLineV2Event(new PickListCancellationEvent(companyCodeId, plantId, languageId, warehouseId,
                                createPickListCancellation.getOldPickListNumber(), createPickListCancellation.getNewPickListNumber(),
                                preOutboundNo, createPickListCancellation, "MW_AMS"));

//                        Create PickListData
//                        preOutboundHeaderService.createPickListCancellation(companyCodeId, plantId, languageId, warehouseId,
//                                createPickListCancellation.getOldPickListNumber(), createPickListCancellation.getNewPickListNumber(),
//                                preOutboundNo, createPickListCancellation, "MW_AMS");
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();

            // Updating the Processed Status
            log.info("Rollback Initiated...!" + outboundIntegrationHeader.getRefDocumentNo());
            orderManagementLineService.rollback(outboundIntegrationHeader);

            throw e;
        }
    }


    // Get PreOutboundNo from NumberRange Table
    private String getPreOutboundNo(String warehouseId, String companyCodeId, String plantId, String languageId) {
        try {
            AuthToken authTokenForIDMasterService = authTokenService.getIDMasterServiceAuthToken();
            return getNextRangeNumber(9L, companyCodeId, plantId, languageId, warehouseId, authTokenForIDMasterService.getAccess_token());
        } catch (Exception e) {
            throw new BadRequestException("Error on Number generation." + e.toString());
        }
    }

    // PreOutboundHeader Creation
    private PreOutboundHeaderV2 createPreOutboundHeaderV2(String companyCodeId, String plantId, String languageId, String warehouseId, String preOutboundNo,
                                                          OutboundIntegrationHeaderV2 outboundIntegrationHeader, String refField1ForOrderType) throws ParseException {
        PreOutboundHeaderV2 preOutboundHeader = new PreOutboundHeaderV2();
        BeanUtils.copyProperties(outboundIntegrationHeader, preOutboundHeader, CommonUtils.getNullPropertyNames(outboundIntegrationHeader));
        preOutboundHeader.setLanguageId(languageId);
        preOutboundHeader.setCompanyCodeId(companyCodeId);
        preOutboundHeader.setPlantId(plantId);
        preOutboundHeader.setWarehouseId(warehouseId);
        preOutboundHeader.setRefDocNumber(outboundIntegrationHeader.getRefDocumentNo());
        preOutboundHeader.setPreOutboundNo(preOutboundNo);                                                // PRE_OB_NO
        preOutboundHeader.setPartnerCode(outboundIntegrationHeader.getPartnerCode());
        preOutboundHeader.setOutboundOrderTypeId(outboundIntegrationHeader.getOutboundOrderTypeID());    // Hardcoded value "0"
        preOutboundHeader.setRefDocDate(new Date());
        preOutboundHeader.setStatusId(39L);
        preOutboundHeader.setRequiredDeliveryDate(outboundIntegrationHeader.getRequiredDeliveryDate());
        // REF_FIELD_1
        preOutboundHeader.setReferenceField1(refField1ForOrderType);
        DescriptionDTO description = redisService.getDescription(companyCodeId,
                languageId,
                plantId,
                warehouseId);

        preOutboundHeader.setCompanyDescription(description.getCompanyDesc());
        preOutboundHeader.setPlantDescription(description.getPlantDesc());
        preOutboundHeader.setWarehouseDescription(description.getWarehouseDesc());
        preOutboundHeader.setMiddlewareId(outboundIntegrationHeader.getMiddlewareId());
        preOutboundHeader.setMiddlewareTable(outboundIntegrationHeader.getMiddlewareTable());
        preOutboundHeader.setReferenceDocumentType(outboundIntegrationHeader.getReferenceDocumentType());
        preOutboundHeader.setSalesOrderNumber(outboundIntegrationHeader.getSalesOrderNumber());
        preOutboundHeader.setPickListNumber(outboundIntegrationHeader.getPickListNumber());
        preOutboundHeader.setTokenNumber(outboundIntegrationHeader.getTokenNumber());
        preOutboundHeader.setTargetBranchCode(outboundIntegrationHeader.getTargetBranchCode());
        preOutboundHeader.setFromBranchCode(outboundIntegrationHeader.getFromBranchCode());
        preOutboundHeader.setIsCompleted(outboundIntegrationHeader.getIsCompleted());
        preOutboundHeader.setIsCancelled(outboundIntegrationHeader.getIsCancelled());
        preOutboundHeader.setMUpdatedOn(outboundIntegrationHeader.getMUpdatedOn());
        statusDescription = redisService.getStatusDescription(39L, languageId);
        log.info("PreOutboundHeader StatusDescription: " + statusDescription);
        preOutboundHeader.setReferenceField10(statusDescription);
        preOutboundHeader.setStatusDescription(statusDescription);
        preOutboundHeader.setDeletionIndicator(0L);
        preOutboundHeader.setCreatedBy("MW_AMS");
        preOutboundHeader.setCreatedOn(new Date());
        return preOutboundHeader;
    }


    // OrderManagementHeader Creation
    private OrderManagementHeaderV2 createOrderManagementHeaderV2(PreOutboundHeaderV2 createdPreOutboundHeader) {

        OrderManagementHeaderV2 newOrderManagementHeader = new OrderManagementHeaderV2();
        BeanUtils.copyProperties(createdPreOutboundHeader, newOrderManagementHeader, CommonUtils.getNullPropertyNames(createdPreOutboundHeader));
        newOrderManagementHeader.setStatusId(48L);
        statusDescription = redisService.getStatusDescription(48L, createdPreOutboundHeader.getLanguageId());
        newOrderManagementHeader.setStatusDescription(statusDescription);
        newOrderManagementHeader.setCompanyDescription(createdPreOutboundHeader.getCompanyDescription());
        newOrderManagementHeader.setPlantDescription(createdPreOutboundHeader.getPlantDescription());
        newOrderManagementHeader.setWarehouseDescription(createdPreOutboundHeader.getWarehouseDescription());
        newOrderManagementHeader.setMiddlewareId(createdPreOutboundHeader.getMiddlewareId());
        newOrderManagementHeader.setMiddlewareTable(createdPreOutboundHeader.getMiddlewareTable());
        newOrderManagementHeader.setReferenceDocumentType(createdPreOutboundHeader.getReferenceDocumentType());
        newOrderManagementHeader.setSalesOrderNumber(createdPreOutboundHeader.getSalesOrderNumber());
        newOrderManagementHeader.setPickListNumber(createdPreOutboundHeader.getPickListNumber());
        newOrderManagementHeader.setTokenNumber(createdPreOutboundHeader.getTokenNumber());
        newOrderManagementHeader.setTargetBranchCode(createdPreOutboundHeader.getTargetBranchCode());
        newOrderManagementHeader.setFromBranchCode(createdPreOutboundHeader.getFromBranchCode());
        newOrderManagementHeader.setIsCompleted(createdPreOutboundHeader.getIsCompleted());
        newOrderManagementHeader.setIsCancelled(createdPreOutboundHeader.getIsCancelled());
        newOrderManagementHeader.setMUpdatedOn(createdPreOutboundHeader.getMUpdatedOn());
        newOrderManagementHeader.setReferenceField7(statusDescription);
        return newOrderManagementHeader;
    }

    // OutboundHeader Creation
    private OutboundHeaderV2 createOutboundHeaderV2(PreOutboundHeaderV2 createdPreOutboundHeader,
                                                    OutboundIntegrationHeaderV2 outboundIntegrationHeader) {

        OutboundHeaderV2 outboundHeader = new OutboundHeaderV2();
        BeanUtils.copyProperties(createdPreOutboundHeader, outboundHeader, CommonUtils.getNullPropertyNames(createdPreOutboundHeader));
        outboundHeader.setRefDocDate(new Date());
        outboundHeader.setStatusId(48L);
        statusDescription = redisService.getStatusDescription(48L, createdPreOutboundHeader.getLanguageId());
        outboundHeader.setStatusDescription(statusDescription);
        outboundHeader.setCompanyDescription(createdPreOutboundHeader.getCompanyDescription());
        outboundHeader.setPlantDescription(createdPreOutboundHeader.getPlantDescription());
        outboundHeader.setWarehouseDescription(createdPreOutboundHeader.getWarehouseDescription());
        outboundHeader.setMiddlewareId(createdPreOutboundHeader.getMiddlewareId());
        outboundHeader.setMiddlewareTable(createdPreOutboundHeader.getMiddlewareTable());
        outboundHeader.setReferenceDocumentType(createdPreOutboundHeader.getReferenceDocumentType());
        outboundHeader.setInvoiceDate(outboundIntegrationHeader.getRequiredDeliveryDate());
        outboundHeader.setSalesOrderNumber(outboundIntegrationHeader.getSalesOrderNumber());
        outboundHeader.setSalesInvoiceNumber(outboundIntegrationHeader.getSalesInvoiceNumber());
        outboundHeader.setPickListNumber(outboundIntegrationHeader.getPickListNumber());
        outboundHeader.setTokenNumber(outboundIntegrationHeader.getTokenNumber());
        outboundHeader.setTargetBranchCode(outboundIntegrationHeader.getTargetBranchCode());
        outboundHeader.setFromBranchCode(outboundIntegrationHeader.getFromBranchCode());
        outboundHeader.setIsCompleted(outboundIntegrationHeader.getIsCompleted());
        outboundHeader.setIsCancelled(outboundIntegrationHeader.getIsCancelled());
        outboundHeader.setMUpdatedOn(outboundHeader.getMUpdatedOn());
        if (outboundHeader.getOutboundOrderTypeId() == 3L) {
            outboundHeader.setCustomerType("INVOICE");
        }
        if (outboundHeader.getOutboundOrderTypeId() == 0L || outboundHeader.getOutboundOrderTypeId() == 1L) {
            outboundHeader.setCustomerType("TRANSVERSE");
        }
        outboundHeader.setCreatedBy(createdPreOutboundHeader.getCreatedBy());
        outboundHeader.setCreatedOn(createdPreOutboundHeader.getCreatedOn());
        return outboundHeader;
    }


    // PreOutboundLine Processing
    private PreOutboundLineV2 createPreOutboundLineV2(String companyCodeId, String plantId, String languageId, String warehouseId, String preOutboundNo,
                                                      OutboundIntegrationHeaderV2 outboundIntegrationHeader, OutboundIntegrationLineV2 outboundIntegrationLine) {
        PreOutboundLineV2 preOutboundLine = new PreOutboundLineV2();
        BeanUtils.copyProperties(outboundIntegrationLine, preOutboundLine, CommonUtils.getNullPropertyNames(outboundIntegrationLine));
        preOutboundLine.setLanguageId(languageId);
        preOutboundLine.setCompanyCodeId(companyCodeId);
        preOutboundLine.setPlantId(plantId);
        preOutboundLine.setWarehouseId(warehouseId);
        preOutboundLine.setRefDocNumber(outboundIntegrationHeader.getRefDocumentNo());
        preOutboundLine.setPreOutboundNo(preOutboundNo);
        preOutboundLine.setPartnerCode(outboundIntegrationHeader.getPartnerCode());
        preOutboundLine.setLineNumber(outboundIntegrationLine.getLineReference());
        preOutboundLine.setItemCode(outboundIntegrationLine.getItemCode());
        preOutboundLine.setOutboundOrderTypeId(outboundIntegrationHeader.getOutboundOrderTypeID());
        preOutboundLine.setStatusId(39L);
        preOutboundLine.setStockTypeId(1L);
        preOutboundLine.setSpecialStockIndicatorId(1L);
        preOutboundLine.setManufacturerName(outboundIntegrationLine.getManufacturerName());
        DescriptionDTO description = redisService.getDescription(preOutboundLine.getCompanyCodeId(),
                preOutboundLine.getLanguageId(),
                preOutboundLine.getPlantId(),
                preOutboundLine.getWarehouseId());

        statusDescription = redisService.getStatusDescription(39L, languageId);
        preOutboundLine.setStatusDescription(statusDescription);

        preOutboundLine.setCompanyDescription(description.getCompanyDesc());
        preOutboundLine.setPlantDescription(description.getPlantDesc());
        preOutboundLine.setWarehouseDescription(description.getWarehouseDesc());

        preOutboundLine.setMiddlewareId(outboundIntegrationLine.getMiddlewareId());
        preOutboundLine.setMiddlewareHeaderId(outboundIntegrationLine.getMiddlewareHeaderId());
        preOutboundLine.setMiddlewareTable(outboundIntegrationLine.getMiddlewareTable());
        preOutboundLine.setReferenceDocumentType(outboundIntegrationLine.getReferenceDocumentType());
        preOutboundLine.setSalesInvoiceNumber(outboundIntegrationLine.getSalesInvoiceNo());
        preOutboundLine.setManufacturerFullName(outboundIntegrationLine.getManufacturerFullName());
        preOutboundLine.setManufacturerCode(outboundIntegrationLine.getManufacturerCode());
        preOutboundLine.setManufacturerName(outboundIntegrationLine.getManufacturerName());
        preOutboundLine.setPickListNumber(outboundIntegrationLine.getPickListNo());
        preOutboundLine.setSalesOrderNumber(outboundIntegrationLine.getSalesOrderNumber());
        preOutboundLine.setSupplierInvoiceNo(outboundIntegrationLine.getSupplierInvoiceNo());
        preOutboundLine.setTokenNumber(outboundIntegrationHeader.getTokenNumber());
        preOutboundLine.setTargetBranchCode(outboundIntegrationHeader.getTargetBranchCode());

        preOutboundLine.setTransferOrderNo(outboundIntegrationLine.getTransferOrderNo());
        preOutboundLine.setReturnOrderNo(outboundIntegrationLine.getReturnOrderNo());
        preOutboundLine.setIsCompleted(outboundIntegrationLine.getIsCompleted());
        preOutboundLine.setIsCancelled(outboundIntegrationLine.getIsCancelled());

        String itemText = imBasicData1Repository.getItemText(outboundIntegrationLine.getItemCode(), companyCodeId, plantId,
                languageId, outboundIntegrationLine.getManufacturerName(), warehouseId);
        log.info("itemText from ImBasicData1 : " + itemText);
        if (itemText != null) {
            preOutboundLine.setDescription(itemText);
        } else {
            preOutboundLine.setDescription(outboundIntegrationLine.getItemText());
        }

        // ORD_QTY
        preOutboundLine.setOrderQty(outboundIntegrationLine.getOrderedQty());

        // ORD_UOM
        preOutboundLine.setOrderUom(outboundIntegrationLine.getUom());

        // REQ_DEL_DATE
        preOutboundLine.setRequiredDeliveryDate(outboundIntegrationHeader.getRequiredDeliveryDate());

        // REF_FIELD_1
        preOutboundLine.setReferenceField1(outboundIntegrationLine.getRefField1ForOrderType());

        preOutboundLine.setDeletionIndicator(0L);
        preOutboundLine.setCreatedBy("MW_AMS");
        preOutboundLine.setCreatedOn(new Date());

        log.info("preOutboundLine : " + preOutboundLine);
        return preOutboundLine;
    }

    /**
     * @param createdPreOutboundLine
     * @return
     */
    private List<OutboundLineV2> createOutboundLineV2(List<PreOutboundLineV2> createdPreOutboundLine, OutboundIntegrationHeaderV2 outboundIntegrationHeader) {
        List<OutboundLineV2> outboundLines = new ArrayList<>();
        for (PreOutboundLineV2 preOutboundLine : createdPreOutboundLine) {
            List<OrderManagementLineV2> orderManagementLine = getOrderManagementLineV2(
                    preOutboundLine.getCompanyCodeId(),
                    preOutboundLine.getPlantId(),
                    preOutboundLine.getLanguageId(),
                    preOutboundLine.getWarehouseId(),
                    preOutboundLine.getPreOutboundNo(),
                    preOutboundLine.getLineNumber(),
                    preOutboundLine.getItemCode());
            for (OrderManagementLineV2 dbOrderManagementLine : orderManagementLine) {
                OutboundLineV2 outboundLine = new OutboundLineV2();
                BeanUtils.copyProperties(preOutboundLine, outboundLine, CommonUtils.getNullPropertyNames(preOutboundLine));
                outboundLine.setDeliveryQty(0D);
                outboundLine.setStatusId(48L);
                outboundLine.setCreatedBy(preOutboundLine.getCreatedBy());
                outboundLine.setCreatedOn(preOutboundLine.getCreatedOn());

                DescriptionDTO description = redisService.getDescription(preOutboundLine.getCompanyCodeId(),
                        preOutboundLine.getLanguageId(),
                        preOutboundLine.getPlantId(),
                        preOutboundLine.getWarehouseId());

                statusDescription = redisService.getStatusDescription(48L, dbOrderManagementLine.getLanguageId());
                outboundLine.setStatusDescription(statusDescription);
                outboundLine.setCompanyDescription(description.getCompanyDesc());
                outboundLine.setPlantDescription(description.getPlantDesc());
                outboundLine.setWarehouseDescription(description.getWarehouseDesc());

                outboundLine.setInvoiceDate(outboundIntegrationHeader.getRequiredDeliveryDate());
                outboundLine.setSalesInvoiceNumber(outboundIntegrationHeader.getSalesInvoiceNumber());
                outboundLine.setSalesOrderNumber(outboundIntegrationHeader.getSalesOrderNumber());
                outboundLine.setPickListNumber(outboundIntegrationHeader.getPickListNumber());
                outboundLine.setSupplierInvoiceNo(preOutboundLine.getSupplierInvoiceNo());
                outboundLine.setTokenNumber(preOutboundLine.getTokenNumber());

                outboundLine.setMiddlewareId(preOutboundLine.getMiddlewareId());
                outboundLine.setMiddlewareHeaderId(preOutboundLine.getMiddlewareHeaderId());
                outboundLine.setMiddlewareTable(preOutboundLine.getMiddlewareTable());
                outboundLine.setSalesInvoiceNumber(preOutboundLine.getSalesInvoiceNumber());
                outboundLine.setManufacturerFullName(preOutboundLine.getManufacturerFullName());
                outboundLine.setManufacturerName(preOutboundLine.getManufacturerName());
                outboundLine.setOutboundOrderTypeId(preOutboundLine.getOutboundOrderTypeId());
                outboundLine.setReferenceDocumentType(preOutboundLine.getReferenceDocumentType());
                outboundLine.setTargetBranchCode(preOutboundLine.getTargetBranchCode());
                outboundLine.setBarcodeId(dbOrderManagementLine.getBarcodeId());
                if (outboundLine.getOutboundOrderTypeId() == 3L) {
                    outboundLine.setCustomerType("INVOICE");
                }
                if (outboundLine.getOutboundOrderTypeId() == 0L || outboundLine.getOutboundOrderTypeId() == 1L) {
                    outboundLine.setCustomerType("TRANSVERSE");
                }

                outboundLine.setTransferOrderNo(preOutboundLine.getTransferOrderNo());
                outboundLine.setReturnOrderNo(preOutboundLine.getReturnOrderNo());
                outboundLine.setIsCompleted(preOutboundLine.getIsCompleted());
                outboundLine.setIsCancelled(preOutboundLine.getIsCancelled());

                outboundLines.add(outboundLine);
            }
        }

        return outboundLines;
    }

    // Get OrderManagementLine
    public List<OrderManagementLineV2> getOrderManagementLineV2(String companyCodeId, String plantId, String languageId, String warehouseId,
                                                                String preOutboundNo, Long lineNumber, String itemCode) {
        List<OrderManagementLineV2> orderManagementHeader = orderManagementLineV2Repository
                .findByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndPreOutboundNoAndLineNumberAndItemCodeAndDeletionIndicator(
                        companyCodeId, plantId, languageId, warehouseId, preOutboundNo, lineNumber, itemCode, 0L);
        if (orderManagementHeader != null) {
            return orderManagementHeader;
        }
        throw new BadRequestException("The given OrderManagementLine ID : " + "companyCodeId:" + companyCodeId + "plantId:" + plantId + "languageId:" + languageId
                + "warehouseId:" + warehouseId + "preOutboundNo" + preOutboundNo
                + ",lineNumber" + lineNumber + ",itemCode" + itemCode + " doesn't exist.");
    }

    // Get OrderManagementLine for Pickup Header Automation
    public List<OrderManagementLineV2> getOrderManagementLineForPickupLineV2(String companyCodeId, String plantId, String languageId, String warehouseId,
                                                                             String preOutboundNo, String refDocNumber) {
        List<OrderManagementLineV2> orderManagementHeader = orderManagementLineV2Repository
                .findByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndPreOutboundNoAndRefDocNumberAndDeletionIndicator(
                        companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, 0L);
        if (orderManagementHeader != null) {
            return orderManagementHeader;
        }
        return null;
    }

    // Pickup Header Automation for Assign Picker
    private void createPickUpHeaderAssignPickerModified(String companyCodeId, String plantId, String languageId, String warehouseId,
                                                        OutboundIntegrationHeaderV2 outboundIntegrationHeader,
                                                        String preOutboundNo, String refDocNumber, String partnerCode) throws Exception {

        try {
            List<OrderManagementLineV2> orderManagementLineV2List = getOrderManagementLineForPickupLineV2(companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber);

            //pickup header create
            Long hhtUserCount = 0L;
            Long lineCount = 0L;

            lineCount = orderManagementLineV2List.stream().count();
            log.info("total Order Lines Count: " + lineCount);

            List<String> assignPickerList = new ArrayList<>();
            List<OrderManagementLineV2> orderManagementLineOrderedList = new ArrayList<>();
            List<OrderManagementLineV2> orderManagementLineRemainingList = new ArrayList<>();
            List<OrderManagementLineV2> orderManagementLineFilterList = new ArrayList<>();
            Date[] dates = DateUtils.addTimeToDatesForSearch(new Date(), new Date());

            List<String> assignPickerPickUpHeaderList = pickupHeaderV2Repository.getPickupHeaderAssignPickerList(
                    companyCodeId, plantId, languageId, warehouseId, 48L, dates[0], dates[1]);
            log.info("assignPickerPickUpHeaderList : " + assignPickerPickUpHeaderList.size());
            if (assignPickerPickUpHeaderList != null && !assignPickerPickUpHeaderList.isEmpty()) {
                for(OrderManagementLineV2 dbOrderManagementLine : orderManagementLineV2List){
                    String itmMfrName = dbOrderManagementLine.getItemCode()+dbOrderManagementLine.getManufacturerName();
                    boolean itemPresent = assignPickerPickUpHeaderList.stream().allMatch(a -> a.equalsIgnoreCase(itmMfrName));
                    if(itemPresent) {
                        orderManagementLineFilterList.add(dbOrderManagementLine);
                    }
                    if(!itemPresent) {
                        orderManagementLineRemainingList.add(dbOrderManagementLine);
                    }
                }
                log.info("OrderManagementLine sameItem Present : " + orderManagementLineFilterList.size());
                log.info("OrderManagementLine No sameItem Present : " + orderManagementLineRemainingList.size());
            }
            if(orderManagementLineFilterList != null && !orderManagementLineFilterList.isEmpty()){
                orderManagementLineOrderedList.addAll(orderManagementLineFilterList);
            }
            if(orderManagementLineRemainingList != null && !orderManagementLineRemainingList.isEmpty()) {
                orderManagementLineOrderedList.addAll(orderManagementLineRemainingList);
            }
            if((orderManagementLineFilterList == null || orderManagementLineFilterList.isEmpty())
                    && (orderManagementLineRemainingList == null || orderManagementLineRemainingList.isEmpty())){
                orderManagementLineOrderedList = orderManagementLineV2List;
            }

            List<PickupHeaderV2> pickupHeaderV2List = new ArrayList<>();
            for (OrderManagementLineV2 orderManagementLine : orderManagementLineOrderedList) {
                String assignPickerId = null;

                if (orderManagementLine != null && orderManagementLine.getStatusId() != 47L) {
                    log.info("orderManagementLine: " + orderManagementLine);

                    int currentTime = DateUtils.getCurrentTime();
                    log.info("CurrentTime: " + currentTime);

//                    if (warehouseId.equalsIgnoreCase("200")) {
                        log.info("warehouseId: " + warehouseId);

                        Long LEVEL_ID = Long.valueOf(orderManagementLine.getLevelId());
                        log.info("levelId: " + LEVEL_ID);

                        List<HHTUser> hhtUserIdList = preOutboundHeaderV2Repository.getHHTUserListByLevelIdNew(LEVEL_ID, companyCodeId, plantId, languageId, warehouseId);
                        log.info("hhtUserList: " + hhtUserIdList);

                        List<String> hhtUserList = new ArrayList<>();
                        List<String> absentHhtUserList = new ArrayList<>();
                        if(hhtUserIdList != null && !hhtUserIdList.isEmpty()) {
                            for (HHTUser dbHhtUser : hhtUserIdList) {
                                if (dbHhtUser.getStartDate() != null && dbHhtUser.getEndDate() != null) {
                                    List<String> userPresent = preOutboundHeaderV2Repository.getHhtUserAttendance(
                                            dbHhtUser.getCompanyCodeId(),
                                            dbHhtUser.getLanguageId(),
                                            dbHhtUser.getPlantId(),
                                            dbHhtUser.getWarehouseId(),
                                            dbHhtUser.getUserId(),
                                            dbHhtUser.getStartDate(),
                                            dbHhtUser.getEndDate());
                                    log.info("HHt User Absent: " + userPresent);
                                    if (userPresent != null && !userPresent.isEmpty()) {
                                        absentHhtUserList.add(dbHhtUser.getUserId());
                                    } else {
                                        hhtUserList.add(dbHhtUser.getUserId());
                                    }
                                } else {
                                    hhtUserList.add(dbHhtUser.getUserId());
                                }
                            }
                        }
                        log.info("Present HHtUser List: " + hhtUserList);
                        log.info("Absent HHtUser List: " + absentHhtUserList);

                        if (!hhtUserList.isEmpty()) {

                            hhtUserCount = hhtUserList.stream().count();
                            log.info("hhtUserList count: " + hhtUserCount);

                            PickupHeaderV2 assignPickerPickUpHeader = pickupHeaderService.getPickupHeaderAutomationByLevelId(companyCodeId, plantId, languageId, warehouseId,
                                    orderManagementLine.getItemCode(), orderManagementLine.getManufacturerName(), String.valueOf(LEVEL_ID));
                            log.info("pickupHeader--> Status48---> assignPicker---> SameItem ---> same level: " + assignPickerPickUpHeader);
                            if (assignPickerPickUpHeader != null) {
                                List<String> userPresentInSelectedLevel = hhtUserList.stream().filter(n -> n.equalsIgnoreCase(assignPickerPickUpHeader.getAssignedPickerId())).collect(Collectors.toList());
                                log.info("userPresentInSelectedLevel: " + userPresentInSelectedLevel);
                                if (userPresentInSelectedLevel != null && !userPresentInSelectedLevel.isEmpty()) {
                                    log.info("Picker Assigned: " + assignPickerPickUpHeader.getAssignedPickerId());
                                    assignPickerId = assignPickerPickUpHeader.getAssignedPickerId();
                                }
                            }

                            if (assignPickerId == null) {
                                log.info("assignPickerId: " + assignPickerId);
                                assignPickerList = new ArrayList<>();
                                outerLoop2:
                                for (String hhtUser : hhtUserList) {
                                    PickupHeaderV2 pickerPickupHeaderSameList = pickupHeaderService.getPickupHeaderAutomateCurrentDateSameOrderNew(companyCodeId, plantId, languageId, warehouseId, hhtUser, refDocNumber);
                                    log.info("PickupHeader for Current Date same Order: " + pickerPickupHeaderSameList);
                                    if (pickerPickupHeaderSameList != null) {
                                        assignPickerList.add(hhtUser);
                                        if (assignPickerList.size() > 0) {
                                            break outerLoop2;
                                        }
                                    }
                                }
                                outerLoop1:
//                        if(assignPickerList == null || assignPickerList.isEmpty() || assignPickerList.size() == 0) {
//                            for (String hhtUser : hhtUserList) {
//                                List<PickupHeaderV2> pickupHeaderList = pickupHeaderService.getPickupHeaderAutomationWithOutStatusIdV2(companyCodeId, plantId, languageId, warehouseId, hhtUser);
//                                log.info("pickUpHeader: " + pickupHeaderList.size());
//                                if (pickupHeaderList == null || pickupHeaderList.isEmpty()) {
//                                    assignPickerList.add(hhtUser);
//                                    if (assignPickerList.size() > 0) {
//                                        break outerLoop1;
//                                    }
//                                }
//                            }
//                        }
                                outerLoop3:
                                if (assignPickerList == null || assignPickerList.isEmpty() || assignPickerList.size() == 0) {
                                    for (String hhtUser : hhtUserList) {
                                        List<PickupHeaderV2> pickupHeaderList = pickupHeaderService.getPickupHeaderAutomation(companyCodeId, plantId, languageId, warehouseId, hhtUser, 50L);
                                        List<PickupHeaderV2> pickupHeader48List = pickupHeaderService.getPickupHeaderAutomation(companyCodeId, plantId, languageId, warehouseId, hhtUser, 48L);
                                        log.info("pickUpHeader: " + pickupHeaderList.size());
                                        if ((pickupHeaderList == null || pickupHeaderList.isEmpty()) &&
                                                (pickupHeader48List == null || pickupHeader48List.isEmpty())) {
                                            assignPickerList.add(hhtUser);
                                            if (assignPickerList.size() > 0) {
                                                break outerLoop3;
                                            }
                                        }
                                    }
                                }
                                outerLoop:
                                if (assignPickerList == null || assignPickerList.isEmpty() || assignPickerList.size() == 0) {

                                    List<String> pickerCountList_50 = pickupHeaderV2Repository
                                            .getPickUpheader50AssignPickerList(companyCodeId, plantId, languageId, warehouseId, hhtUserList, LEVEL_ID, 50L, dates[0], dates[1]);
                                    Set<String> pickerCountList_50_filtered = pickerCountList_50.stream().collect(Collectors.toSet());
                                    log.info("assigned Picker status_50L: " + pickerCountList_50);
                                    log.info("assigned Picker status_50L_filtered: " + pickerCountList_50_filtered);
                                    if (pickerCountList_50_filtered != null && !pickerCountList_50_filtered.isEmpty()) {
                                        for (String dbAssignpickerId : pickerCountList_50_filtered) {
                                            List<String> pickerCountList_48 = pickupHeaderV2Repository
                                                    .getPickUpheaderAssignPickerListNew(companyCodeId, plantId, languageId, warehouseId, dbAssignpickerId, LEVEL_ID, 48L, dates[0], dates[1]);
                                            if (pickerCountList_48 == null || pickerCountList_48.isEmpty()) {
                                                IKeyValuePair pickupHeaderPickerByCount = pickupHeaderV2Repository.getAssignPickerNew(companyCodeId, plantId, languageId, warehouseId, hhtUserList, LEVEL_ID, 50L, dates[0], dates[1]);
                                                if (pickupHeaderPickerByCount != null) {
                                                    boolean isPickerSame = dbAssignpickerId.equalsIgnoreCase(pickupHeaderPickerByCount.getAssignPicker());
                                                    if (isPickerSame) {
                                                        assignPickerList.add(dbAssignpickerId);
                                                        log.info("assigned Picker: " + assignPickerList.get(0));
                                                        if (assignPickerList.size() > 0) {
                                                            break outerLoop;
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

//                            List<String> pickerCountList = pickupHeaderV2Repository
//                                            .getPickUpheaderAssignPickerList(companyCodeId, plantId, languageId, warehouseId, hhtUserList, LEVEL_ID, 48L, dates[0], dates[1]);
//                            log.info("assigned Picker status_48L: " + pickerCountList);
//                            if(pickerCountList != null && !pickerCountList.isEmpty()){
//                                assignPickerList.add(pickerCountList.get(0));
//                                log.info("assigned Picker: " + assignPickerList.get(0));
//                                if (assignPickerList.size() > 0) {
//                                    break outerLoop;
//                                }
//                            }

                                    String pickerIds = String.join(",", hhtUserList);
                                    log.info("48 Status Id Checking User Input's" + hhtUserList);
                                    IKeyValuePair pickerCountList = pickupHeaderV2Repository.findByAssignPickerId(companyCodeId, plantId, languageId, warehouseId, pickerIds, LEVEL_ID, 48L, dates[0], dates[1]);

                                    if (pickerCountList != null && pickerCountList.getAssignPicker() != null) {
                                        assignPickerId = pickerCountList.getAssignPicker();
                                        log.info("AssignPickerId from pickupHeader min count of picker " + assignPickerId);
                                    }
                                }
                                if (assignPickerId == null) {
                                    if (assignPickerList == null || assignPickerList.isEmpty() || assignPickerList.size() == 0) {
                                        assignPickerList.add(hhtUserList.get(0));
                                    }
                                    if (assignPickerList != null && !assignPickerList.isEmpty()) {
                                        assignPickerId = assignPickerList.get(0);
                                    }
                                    log.info("assignPickerId: " + assignPickerId);
                                }
                            }
                        }
//                    }

                    PickupHeaderV2 newPickupHeader = new PickupHeaderV2();
                    BeanUtils.copyProperties(orderManagementLine, newPickupHeader, CommonUtils.getNullPropertyNames(orderManagementLine));
                    long NUM_RAN_CODE = 10;
                    String PU_NO = getNextRangeNumber(NUM_RAN_CODE, companyCodeId, plantId, languageId, warehouseId);
                    log.info("PU_NO : " + PU_NO);

                    newPickupHeader.setAssignedPickerId(assignPickerId);
                    newPickupHeader.setPickupNumber(PU_NO);

                    newPickupHeader.setPickToQty(orderManagementLine.getAllocatedQty());
                    // PICK_UOM
                    newPickupHeader.setPickUom(orderManagementLine.getOrderUom());

                    // STATUS_ID
                    newPickupHeader.setStatusId(48L);
                    statusDescription = redisService.getStatusDescription(48L, languageId);
                    newPickupHeader.setStatusDescription(statusDescription);

                    // ProposedPackbarcode
                    newPickupHeader.setProposedPackBarCode(orderManagementLine.getProposedPackBarCode());

                    // REF_FIELD_1
                    newPickupHeader.setReferenceField1(orderManagementLine.getReferenceField1());

                    newPickupHeader.setManufacturerCode(orderManagementLine.getManufacturerCode());
                    newPickupHeader.setManufacturerName(orderManagementLine.getManufacturerName());
                    newPickupHeader.setManufacturerPartNo(orderManagementLine.getManufacturerPartNo());
                    newPickupHeader.setSalesOrderNumber(outboundIntegrationHeader.getSalesOrderNumber());
                    newPickupHeader.setPickListNumber(outboundIntegrationHeader.getPickListNumber());
                    newPickupHeader.setSalesInvoiceNumber(orderManagementLine.getSalesInvoiceNumber());
                    newPickupHeader.setOutboundOrderTypeId(orderManagementLine.getOutboundOrderTypeId());
                    newPickupHeader.setReferenceDocumentType(outboundIntegrationHeader.getReferenceDocumentType());
                    newPickupHeader.setSupplierInvoiceNo(orderManagementLine.getSupplierInvoiceNo());
                    newPickupHeader.setTokenNumber(outboundIntegrationHeader.getTokenNumber());
                    newPickupHeader.setLevelId(orderManagementLine.getLevelId());
                    newPickupHeader.setTargetBranchCode(orderManagementLine.getTargetBranchCode());
                    newPickupHeader.setLineNumber(orderManagementLine.getLineNumber());
                    newPickupHeader.setImsSaleTypeCode(orderManagementLine.getImsSaleTypeCode());

                    newPickupHeader.setFromBranchCode(outboundIntegrationHeader.getFromBranchCode());
                    newPickupHeader.setIsCompleted(outboundIntegrationHeader.getIsCompleted());
                    newPickupHeader.setIsCancelled(outboundIntegrationHeader.getIsCancelled());
                    newPickupHeader.setMUpdatedOn(outboundIntegrationHeader.getMUpdatedOn());
                    newPickupHeader.setReferenceField2(String.valueOf(orderManagementLine.getInventoryQty())); // inv_qty
                    newPickupHeader.setReferenceField3(orderManagementLine.getDescription()); // item_text

                    DescriptionDTO description = redisService.getDescription(newPickupHeader.getCompanyCodeId(),
                            newPickupHeader.getLanguageId(),
                            newPickupHeader.getPlantId(),
                            newPickupHeader.getWarehouseId());

                    if (newPickupHeader.getStatusId() != null) {
                        statusDescription = redisService.getStatusDescription(newPickupHeader.getStatusId(), newPickupHeader.getLanguageId());
                        newPickupHeader.setStatusDescription(statusDescription);
                    }
                    newPickupHeader.setCompanyDescription(description.getCompanyDesc());
                    newPickupHeader.setPlantDescription(description.getPlantDesc());
                    newPickupHeader.setWarehouseDescription(description.getWarehouseDesc());
                    newPickupHeader.setDeletionIndicator(0L);
                    newPickupHeader.setPickupCreatedBy(orderManagementLine.getPickupCreatedBy());
                    newPickupHeader.setPickupCreatedOn(new Date());

                    pickupHeaderV2List.add(newPickupHeader);
                    orderManagementLineV2Repository.updateOrderManagementLineV2(
                            companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, partnerCode,
                            orderManagementLine.getLineNumber(), orderManagementLine.getItemCode(),
                            48L, statusDescription, assignPickerId, PU_NO, new Date());
                }
            }

            log.info("PickupHeader Batch All Save Process Started----> " + pickupHeaderV2List.size());
            producerService.sendPickupHeaderV2Event(new PickupHeaderV2Event(pickupHeaderV2List));
            log.info("PickupHeader Batch All Save Process Completed----> " + pickupHeaderV2List.size());

//            sendPushNotification(preOutboundNo, warehouseId);
        } catch (Exception e) {
            log.error("create PickupHeader error : " + e);
            throw e;
        }
    }

    // Get PickupHeader for Pickup Header Automation by LevelId
    public PickupHeaderV2 getPickupHeaderAutomationByLevelId(String companyCodeId, String plantId, String languageId, String warehouseId, String itemCode, String manufacturerName, String levelId) {
        PickupHeaderV2 header =
                pickupHeaderV2Repository.findTopByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndItemCodeAndManufacturerNameAndStatusIdAndLevelIdAndDeletionIndicatorOrderByPickupCreatedOn(
                        companyCodeId, plantId, languageId, warehouseId, itemCode, manufacturerName, 48L, levelId, 0L);
        return header;
    }

    // Get PickupHeader for Pickup Header Automation by Current Date and Same Order
    public PickupHeaderV2 getPickupHeaderAutomateCurrentDateSameOrderNew(String companyCodeId, String plantId, String languageId,
                                                                         String warehouseId, String assignedPickerId, String refDocNumber)
            throws java.text.ParseException {

        Date[] dates = DateUtils.addTimeToDatesForSearch(new Date(), new Date());
        PickupHeaderV2 header =
                pickupHeaderV2Repository.findTopByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndAssignedPickerIdAndRefDocNumberAndStatusIdAndPickupCreatedOnBetweenAndDeletionIndicatorOrderByPickupCreatedOn(
                        companyCodeId, plantId, languageId, warehouseId, assignedPickerId, refDocNumber, 48L, dates[0], dates[1], 0L);
        return header;
    }

    // Get PickupHeader for Pickup Header Automation without StatusId
    public List<PickupHeaderV2> getPickupHeaderAutomationWithOutStatusIdV2(String companyCodeId, String plantId, String languageId,
                                                                           String warehouseId, String assignedPickerId) {
        List<PickupHeaderV2> header =
                pickupHeaderV2Repository.findAllByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndAssignedPickerIdAndDeletionIndicator(
                        companyCodeId, plantId, languageId, warehouseId, assignedPickerId, 0L);
        return header;
    }

    // Get PickupHeader for Pickup Header Automation
    public List<PickupHeaderV2> getPickupHeaderAutomation(String companyCodeId, String plantId, String languageId, String warehouseId, String assignedPickerId, Long statusId) throws java.text.ParseException {
        Date[] dates = DateUtils.addTimeToDatesForSearch(new Date(), new Date());
        List<PickupHeaderV2> header =
                pickupHeaderV2Repository.findAllByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndAssignedPickerIdAndStatusIdAndPickupCreatedOnBetweenAndDeletionIndicatorOrderByPickupCreatedOn(
                        companyCodeId, plantId, languageId, warehouseId, assignedPickerId, statusId, dates[0], dates[1], 0L);
        return header;
    }

    // Push Notification for Pickup Header Automation
    public void sendPushNotification(String preOutboundNo, String warehouseId) {
        try {
            List<IKeyValuePair> notification = pickupHeaderV2Repository
                    .findPushNotificationStatusByPreOutboundNo(preOutboundNo, warehouseId);
            log.info("Lit of size for notification :{}", notification.size());
            if (notification != null) {
                for (IKeyValuePair pickupHeaderV2 : notification) {
                    List<String> deviceToken = pickupHeaderV2Repository.getDeviceToken(pickupHeaderV2.getAssignPicker(),
                            pickupHeaderV2.getWarehouseId());
                    if (deviceToken != null && !deviceToken.isEmpty()) {
                        String title = "PICKING";
                        String message = pickupHeaderV2.getRefDocType() + " ORDER - " + pickupHeaderV2.getRefDocNumber()
                                + " - IS RECEIVED ";
                        String response = pushNotificationService.sendPushNotification(deviceToken, title, message);
                        if (response.equals("OK")) {
                            pickupHeaderV2Repository.updateNotificationStatus(pickupHeaderV2.getAssignPicker(),
                                    pickupHeaderV2.getRefDocNumber(), pickupHeaderV2.getWarehouseId());
                            log.info("status update successfully");
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("sendPushNotification error : " + e);
        }
    }
}
