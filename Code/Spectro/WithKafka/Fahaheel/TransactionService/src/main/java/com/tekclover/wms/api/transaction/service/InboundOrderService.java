package com.tekclover.wms.api.transaction.service;


import com.microsoft.sqlserver.jdbc.SQLServerException;
import com.tekclover.wms.api.transaction.controller.exception.BadRequestException;
import com.tekclover.wms.api.transaction.model.DescriptionDTO;
import com.tekclover.wms.api.transaction.model.IDescriptionProjection;
import com.tekclover.wms.api.transaction.model.auth.AuthToken;
import com.tekclover.wms.api.transaction.model.cyclecount.perpetual.v2.PerpetualHeaderEntityV2;
import com.tekclover.wms.api.transaction.model.dto.ImBasicData1;
import com.tekclover.wms.api.transaction.model.dto.ImBasicData1V2;
import com.tekclover.wms.api.transaction.model.inbound.gr.v2.GrHeaderV2;
import com.tekclover.wms.api.transaction.model.inbound.preinbound.InboundIntegrationHeader;
import com.tekclover.wms.api.transaction.model.inbound.preinbound.InboundIntegrationLine;
import com.tekclover.wms.api.transaction.model.inbound.preinbound.PreInboundHeader;
import com.tekclover.wms.api.transaction.model.inbound.preinbound.v2.PreInboundHeaderEntityV2;
import com.tekclover.wms.api.transaction.model.inbound.preinbound.v2.PreInboundLineEntityV2;
import com.tekclover.wms.api.transaction.model.inbound.putaway.v2.PutAwayLineV2;
import com.tekclover.wms.api.transaction.model.inbound.staging.v2.StagingHeaderV2;
import com.tekclover.wms.api.transaction.model.inbound.staging.v2.StagingLineEntityV2;
import com.tekclover.wms.api.transaction.model.inbound.v2.InboundHeaderV2;
import com.tekclover.wms.api.transaction.model.inbound.v2.InboundLineV2;
import com.tekclover.wms.api.transaction.model.inbound.v2.InboundOrderCancelInput;
import com.tekclover.wms.api.transaction.model.kafka.*;
import com.tekclover.wms.api.transaction.model.warehouse.cyclecount.CycleCountHeader;
import com.tekclover.wms.api.transaction.model.warehouse.inbound.WarehouseApiResponse;
import com.tekclover.wms.api.transaction.model.warehouse.inbound.v2.InboundOrderLinesV2;
import com.tekclover.wms.api.transaction.model.warehouse.inbound.v2.InboundOrderV2;
import com.tekclover.wms.api.transaction.repository.*;
import com.tekclover.wms.api.transaction.service.kafka.ProducerService;
import com.tekclover.wms.api.transaction.service.redis.RedisService;
import com.tekclover.wms.api.transaction.util.CommonUtils;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.LockAcquisitionException;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.stereotype.Service;

import java.lang.reflect.InvocationTargetException;
import java.sql.SQLException;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class InboundOrderService extends BaseService {

    @Autowired
    private InboundOrderV2Repository inboundOrderV2Repository;
    @Autowired
    private WarehouseRepository warehouseRepository;
    @Autowired
    private PreInboundHeaderV2Repository preInboundHeaderV2Repository;
    @Autowired
    ProducerService producerService;
    @Autowired
    ImBasicData1V2Repository imBasicData1V2Repository;
    @Autowired
    AuthTokenService authTokenService;
    @Autowired
    StagingLineService stagingLineService;
    @Autowired
    StagingLineV2Repository stagingLineV2Repository;
    @Autowired
    RedisService redisService;
    @Autowired
    CycleCountService cycleCountService;
    @Autowired
    PerpetualHeaderService perpetualHeaderService;
    @Autowired
    CycleCountHeaderRepository cycleCountHeaderRepository;
    String statusDescription = null;


    public void inboundOrderProcess(InboundOrderV2 inboundOrderV2){
        log.info("Inbound Order Process Start -------> Values is :{}", inboundOrderV2);


        InboundIntegrationHeader inboundIntegrationHeader = new InboundIntegrationHeader();
        BeanUtils.copyProperties(inboundOrderV2, inboundIntegrationHeader, CommonUtils.getNullPropertyNames(inboundOrderV2));
        inboundIntegrationHeader.setId(inboundOrderV2.getOrderId());
        inboundIntegrationHeader.setMiddlewareId(String.valueOf(inboundOrderV2.getMiddlewareId()));
        inboundIntegrationHeader.setMiddlewareTable(inboundOrderV2.getMiddlewareTable());
        inboundIntegrationHeader.setSourceBranchCode(inboundOrderV2.getSourceBranchCode());
        inboundIntegrationHeader.setSourceCompanyCode(inboundOrderV2.getSourceCompanyCode());

        log.info("ib line list: " + inboundOrderV2.getLine().size());
        List<InboundIntegrationLine> inboundIntegrationLineList = new ArrayList<>();
        for (InboundOrderLinesV2 line : inboundOrderV2.getLine()) {
            InboundIntegrationLine inboundIntegrationLine = new InboundIntegrationLine();
            BeanUtils.copyProperties(line, inboundIntegrationLine, CommonUtils.getNullPropertyNames(line));

            inboundIntegrationLine.setLineReference(line.getLineReference());
            inboundIntegrationLine.setItemCode(line.getItemCode());
            inboundIntegrationLine.setItemText(line.getItemText());
            inboundIntegrationLine.setInvoiceNumber(line.getInvoiceNumber());
            inboundIntegrationLine.setContainerNumber(line.getContainerNumber());
            inboundIntegrationLine.setSupplierCode(line.getSupplierCode());
            inboundIntegrationLine.setSupplierPartNumber(line.getSupplierPartNumber());
            inboundIntegrationLine.setManufacturerName(line.getManufacturerName());
            inboundIntegrationLine.setManufacturerPartNo(line.getManufacturerPartNo());
            inboundIntegrationLine.setExpectedDate(line.getExpectedDate());
            inboundIntegrationLine.setOrderedQty(line.getExpectedQty());
            inboundIntegrationLine.setUom(line.getUom());
            inboundIntegrationLine.setItemCaseQty(line.getItemCaseQty());
            inboundIntegrationLine.setSalesOrderReference(line.getSalesOrderReference());
            inboundIntegrationLine.setManufacturerCode(line.getManufacturerCode());
            inboundIntegrationLine.setOrigin(line.getOrigin());
            inboundIntegrationLine.setBrand(line.getBrand());
            inboundIntegrationLine.setSourceCompanyCode(inboundOrderV2.getSourceCompanyCode());
            inboundIntegrationLine.setSourceBranchCode(inboundOrderV2.getSourceBranchCode());

            inboundIntegrationLine.setSupplierName(line.getSupplierName());

            inboundIntegrationLine.setMiddlewareId(String.valueOf(line.getMiddlewareId()));
            inboundIntegrationLine.setMiddlewareHeaderId(String.valueOf(line.getMiddlewareHeaderId()));
            inboundIntegrationLine.setMiddlewareTable(line.getMiddlewareTable());
            inboundIntegrationLine.setManufacturerFullName(line.getManufacturerFullName());
            inboundIntegrationLine.setPurchaseOrderNumber(line.getPurchaseOrderNumber());
            inboundIntegrationLine.setContainerNumber(line.getContainerNumber());
            inboundIntegrationHeader.setContainerNo(line.getContainerNumber());

            inboundIntegrationLineList.add(inboundIntegrationLine);
        }
        inboundIntegrationHeader.setInboundIntegrationLine(inboundIntegrationLineList);

        log.info("Order Processing Started ------> " + inboundIntegrationHeader.getRefDocumentNo() + ", " + inboundIntegrationHeader.getInboundOrderTypeId());
        processInboundReceivedV2(inboundIntegrationHeader.getRefDocumentNo(), inboundIntegrationHeader);
        int inboundOrder = inboundOrderV2Repository.updateProcessStatus(inboundOrderV2.getOrderId(), 10L, new Date());
        log.info("Inbound Order {} Processed completed :: Success status updated and Affected Rows : {} ", inboundOrderV2.getOrderId(), inboundOrder);
    }


    /**
     *
     * @param refDocNumber refDocNumber
     * @param inboundOrder inboundOrder
     */
    void processInboundReceivedV2(String refDocNumber, InboundIntegrationHeader inboundOrder) {
        try {
            log.info("Inbound Process Initiated ------> " + refDocNumber + ", " + inboundOrder.getInboundOrderTypeId());
            Optional<PreInboundHeaderEntityV2> orderProcessedStatus = preInboundHeaderV2Repository.
                    findByRefDocNumberAndInboundOrderTypeIdAndDeletionIndicator(refDocNumber, inboundOrder.getInboundOrderTypeId(), 0L);
            if (!orderProcessedStatus.isEmpty()) {
                throw new BadRequestException("Order :" + refDocNumber + " already processed. Reprocessing can't be allowed.");
            }

            String warehouseId = inboundOrder.getWarehouseID();
            log.info("warehouseId : " + warehouseId);

            com.tekclover.wms.api.transaction.model.warehouse.Warehouse warehouse = null;
            try {
                Optional<com.tekclover.wms.api.transaction.model.warehouse.Warehouse> optWarehouse = warehouseRepository.findByCompanyCodeIdAndPlantIdAndLanguageIdAndDeletionIndicator(
                        inboundOrder.getCompanyCode(),
                        inboundOrder.getBranchCode(),
                        "EN",
                        0L
                );
                log.info("dbWarehouse : " + optWarehouse);

                if (optWarehouse.isEmpty()) {
                    log.info("warehouse not found.");
                    throw new BadRequestException("Warehouse cannot be null.");
                }
                warehouse = optWarehouse.get();
            } catch (Exception e) {
                e.printStackTrace();
                throw e;
            }

            // Getting PreInboundNo from NumberRangeTable
            String preInboundNo = getPreInboundNo(warehouseId, inboundOrder.getCompanyCode(), inboundOrder.getBranchCode(), warehouse.getLanguageId());

            /*------------------PreInboundHeader Creation Process-----------------------------*/
            PreInboundHeaderEntityV2 preInboundHeaderV2 = createPreInboundHeaderV2(warehouse, preInboundNo, inboundOrder);
            log.info("PreInboundHeader Process Completed RefDocNo is -----> " + preInboundHeaderV2.getRefDocNumber());

            /*------------------InboundHeader Creation Process----------------------------*/
            InboundHeaderV2 inboundHeader = createInboundHeaderProcess(preInboundHeaderV2, inboundOrder.getInboundIntegrationLine().size());
            log.info("InboundHeader Process Completed RefDocNo is -----> " + preInboundHeaderV2.getRefDocNumber());

            /*------------------StagingHeader Creation Process----------------------------*/
            StagingHeaderV2 stagingHeader = createStagingHeader(preInboundHeaderV2);
            log.info("StagingHeader Process Completed RefDocNo is -----> " + stagingHeader.getRefDocNumber());

            List<PreInboundLineEntityV2> preInboundLineListV2 = new ArrayList<>();

            for (InboundIntegrationLine inboundIntegrationLine : inboundOrder.getInboundIntegrationLine()) {
                log.info("inboundIntegrationLine : " + inboundIntegrationLine);
                ImBasicData1V2 imBasicData1 =
                        imBasicData1V2Repository.findByLanguageIdAndCompanyCodeIdAndPlantIdAndWarehouseIdAndItemCodeAndManufacturerPartNoAndDeletionIndicator(
                                warehouse.getLanguageId(),
                                warehouse.getCompanyCodeId(),
                                warehouse.getPlantId(),
                                warehouse.getWarehouseId(),
                                inboundIntegrationLine.getItemCode(),
                                inboundIntegrationLine.getManufacturerName(),
                                0L);
                log.info("imBasicData1 exists: " + imBasicData1);

                // If ITM_CODE value is Null, then insert a record in IMBASICDATA1 table as below
                if (imBasicData1 == null) {
                    imBasicData1 = new ImBasicData1V2();
                    imBasicData1.setLanguageId("EN");                                            // LANG_ID
                    imBasicData1.setWarehouseId(warehouseId);                                    // WH_ID
                    imBasicData1.setCompanyCodeId(warehouse.getCompanyCodeId());                    // C_ID
                    imBasicData1.setPlantId(warehouse.getPlantId());                            // PLANT_ID
                    imBasicData1.setItemCode(inboundIntegrationLine.getItemCode());                // ITM_CODE
                    imBasicData1.setUomId(inboundIntegrationLine.getUom());                    // UOM_ID
                    imBasicData1.setDescription(inboundIntegrationLine.getItemText());            // ITEM_TEXT
                    imBasicData1.setManufacturerPartNo(inboundIntegrationLine.getManufacturerName());
                    imBasicData1.setManufacturerName(inboundIntegrationLine.getManufacturerName());
                    imBasicData1.setCapacityCheck(false);
                    imBasicData1.setDeletionIndicator(0L);
                    imBasicData1.setStatusId(1L);                                                // STATUS_ID

                    log.info("ImBasicData Creation published in kafka ------> ItemCode is : {} ", inboundIntegrationLine.getItemCode());
                    producerService.imBasicData1Event(new ImBasicData1Event(imBasicData1));
                    log.info("ImBasicData Creation published in kafka completed ------> ItemCode is : {} ", inboundIntegrationLine.getItemCode());
                }

                String itemText = imBasicData1.getDescription() != null ? imBasicData1.getDescription() : inboundIntegrationLine.getItemText();
                log.info("Item Text is : {} ", itemText);

                // PreInbound Line Creation
                preInboundLineListV2.add(createPreInboundLineV2(warehouse, preInboundNo, inboundOrder, inboundIntegrationLine, itemText));
            }

            /*------------------StagingLine Creation Process----------------------------*/
            List<StagingLineEntityV2> stagingLines =
                    stagingLineService.createStagingLineV2(preInboundLineListV2, stagingHeader.getStagingNo(), stagingHeader.getWarehouseId(),
                            stagingHeader.getCompanyCode(), stagingHeader.getPlantId(), stagingHeader.getLanguageId(),
                            inboundHeader.getCreatedBy());
            log.info("StagingLine Process Completed RefDocNo is -----> {}, Size is {} ", preInboundHeaderV2.getRefDocNumber(), stagingLines.size());

            /*------------------GrHeader Creation Process----------------------------*/
            GrHeaderV2 grHeader = stagingLineService.createGrHeaderProcess(stagingHeader, stagingLines.get(0));
            log.info("GrHeader Process Completed RefDocNo is -----> " + grHeader.getRefDocNumber());

            /*------------------InboundLine Creation Process----------------------------*/
            List<InboundLineV2> createdInboundLineList = createInboundLineProcess(preInboundLineListV2, preInboundHeaderV2);
            log.info("InboundLine Process Completed RefDocNo is -----> {}, Size is {} ", preInboundHeaderV2.getRefDocNumber(), createdInboundLineList.size());

            log.info("All Order Saved Process Started -----------------> ");
            orderSaveProcessInKafka(preInboundHeaderV2, inboundHeader, stagingHeader, grHeader, preInboundLineListV2, createdInboundLineList, stagingLines);
            log.info("All Order Saved Process Completed -----------------> ");

//            log.info("Staging Line Inventory Qty Update Started ------------------------------->");
//            stagingLineService.updateStagingLineInOrderProcess(grHeader.getCompanyCode(), grHeader.getPlantId(), grHeader.getLanguageId(), warehouseId, refDocNumber, preInboundNo);

            if (grHeader.getInboundOrderTypeId() == 5) {  //Direct Stock Receipt Condition
                log.info("Direct Stock Receipt Event Published ------------------------------->");
                producerService.directStockRecepitEvent(new InboundLineSaveEvent(createdInboundLineList));
            }
        } catch (Exception e) {
            log.error("Error in Inbound Order Process : " + e.getMessage());
            throw new BadRequestException("Error in Inbound Order Process : " + e.getMessage());
        }
    }

    public void orderSaveProcessInKafka(PreInboundHeaderEntityV2 preInboundHeaderV2, InboundHeaderV2 inboundHeader, StagingHeaderV2 stagingHeader,
                                        GrHeaderV2 grHeader, List<PreInboundLineEntityV2> preInboundLineListV2,List<InboundLineV2> createdInboundLineList, List<StagingLineEntityV2> stagingLines) {

        log.info("PreInboundHeader Save Kafka published -----------------> " + preInboundHeaderV2.getRefDocNumber());
        producerService.preInboundHeaderSaveEvent(new PreInboundHeaderSaveEvent(preInboundHeaderV2));
        log.info("PreInboundHeader Save Kafka published completed -----------------> " + preInboundHeaderV2.getRefDocNumber());

        log.info("InboundHeader Save Kafka published -----------------> " + inboundHeader.getRefDocNumber());
        producerService.inboundHeaderSaveEvent(new InboundHeaderSaveEvent(inboundHeader));
        log.info("InboundHeader Save Kafka published completed -----------------> " + inboundHeader.getRefDocNumber());

        log.info("StagingHeader Save Kafka published -----------------> " + stagingHeader.getRefDocNumber());
        producerService.stagingHeaderSaveEvent(new StagingHeaderSaveEvent(stagingHeader));
        log.info("StagingHeader Save Kafka published completed -----------------> " + stagingHeader.getRefDocNumber());

        log.info("GrHeader Save Kafka published -----------------> " + grHeader.getRefDocNumber());
        producerService.grHeaderSaveEvent(new GrHeaderSaveEvent(grHeader));
        log.info("GrHeader Save Kafka published completed -----------------> " + grHeader.getRefDocNumber());

        log.info("Staging Line Save Process ------------> " + preInboundHeaderV2.getRefDocNumber());
        producerService.stagingLineSaveEvent(new StagingLineSaveEvent(stagingLines));
        log.info("Staging Line Save Process Completed ------------> " + preInboundHeaderV2.getRefDocNumber());

        log.info("PreInboundLine Save Kafka published -----------------> " + preInboundHeaderV2.getRefDocNumber());
        producerService.preInboundLineSaveEvent(new PreInboundLineSaveEvent(preInboundLineListV2));
        log.info("PreInboundLine Save Kafka published completed -----------------> " + preInboundHeaderV2.getRefDocNumber());

        log.info("InboundLine Save Kafka published -----------------> " + preInboundHeaderV2.getRefDocNumber());
        producerService.inboundLineSaveEvent(new InboundLineSaveEvent(createdInboundLineList));
        log.info("InboundLine Save Kafka published completed -----------------> " + preInboundHeaderV2.getRefDocNumber());
    }


    private PreInboundLineEntityV2 createPreInboundLineV2(com.tekclover.wms.api.transaction.model.warehouse.Warehouse warehouse,
                                                          String preInboundNo,
                                                          InboundIntegrationHeader inboundIntegrationHeader,
                                                          InboundIntegrationLine inboundIntegrationLine, String itemText) throws ParseException {
        PreInboundLineEntityV2 preInboundLine = new PreInboundLineEntityV2();

        preInboundLine.setLanguageId(warehouse.getLanguageId());
        preInboundLine.setCompanyCode(warehouse.getCompanyCodeId());
        preInboundLine.setPlantId(warehouse.getPlantId());
        preInboundLine.setWarehouseId(inboundIntegrationHeader.getWarehouseID());
        preInboundLine.setRefDocNumber(inboundIntegrationHeader.getRefDocumentNo());
        preInboundLine.setInboundOrderTypeId(inboundIntegrationHeader.getInboundOrderTypeId());

        // PRE_IB_NO
        preInboundLine.setPreInboundNo(preInboundNo);

        // IB__LINE_NO
        preInboundLine.setLineNo(inboundIntegrationLine.getLineReference());

        // ITM_CODE
        preInboundLine.setItemCode(inboundIntegrationLine.getItemCode());

        preInboundLine.setItemDescription(itemText);
        preInboundLine.setManufacturerPartNo(inboundIntegrationLine.getManufacturerPartNo());
        preInboundLine.setBusinessPartnerCode(inboundIntegrationLine.getSupplierCode());
        preInboundLine.setOrderQty(inboundIntegrationLine.getOrderedQty());
        preInboundLine.setOrderUom(inboundIntegrationLine.getUom());
        preInboundLine.setStockTypeId(1L);
        preInboundLine.setSpecialStockIndicatorId(1L);
        log.info("inboundIntegrationLine.getExpectedDate() : " + inboundIntegrationLine.getExpectedDate());
        preInboundLine.setExpectedArrivalDate(inboundIntegrationLine.getExpectedDate());
        preInboundLine.setItemCaseQty(inboundIntegrationLine.getItemCaseQty());
        preInboundLine.setReferenceField4(inboundIntegrationLine.getSalesOrderReference());
        preInboundLine.setStatusId(14L);
        statusDescription = redisService.getStatusDescription(14L, warehouse.getLanguageId());
        preInboundLine.setStatusDescription(statusDescription);
        IDescriptionProjection  description = stagingLineV2Repository.getDescription(
                String.valueOf(warehouse.getCompanyCodeId()), warehouse.getLanguageId(),
                warehouse.getPlantId(), warehouse.getWarehouseId());

        preInboundLine.setCompanyDescription(description.getCompanyDesc());
        preInboundLine.setPlantDescription(description.getPlantDesc());
        preInboundLine.setWarehouseDescription(description.getWarehouseDesc());
        preInboundLine.setOrigin(inboundIntegrationLine.getOrigin());
        preInboundLine.setBrandName(inboundIntegrationLine.getBrand());
        preInboundLine.setManufacturerCode(inboundIntegrationLine.getManufacturerName());
        preInboundLine.setManufacturerName(inboundIntegrationLine.getManufacturerName());
        preInboundLine.setPartnerItemNo(inboundIntegrationLine.getSupplierCode());
        preInboundLine.setContainerNo(inboundIntegrationLine.getContainerNumber());
        preInboundLine.setSupplierName(inboundIntegrationLine.getSupplierName());
        preInboundLine.setMiddlewareId(inboundIntegrationLine.getMiddlewareId());
        preInboundLine.setMiddlewareHeaderId(inboundIntegrationLine.getMiddlewareHeaderId());
        preInboundLine.setMiddlewareTable(inboundIntegrationLine.getMiddlewareTable());
        preInboundLine.setPurchaseOrderNumber(inboundIntegrationLine.getPurchaseOrderNumber());
        preInboundLine.setReferenceDocumentType(inboundIntegrationHeader.getRefDocumentType());
        preInboundLine.setManufacturerFullName(inboundIntegrationLine.getManufacturerFullName());
        preInboundLine.setBranchCode(inboundIntegrationLine.getBranchCode());
        preInboundLine.setTransferOrderNo(inboundIntegrationLine.getTransferOrderNo());
        preInboundLine.setIsCompleted(inboundIntegrationLine.getIsCompleted());
        preInboundLine.setDeletionIndicator(0L);
        preInboundLine.setCreatedBy("MW_AMS");
        preInboundLine.setCreatedOn(new Date());
        log.info("preInboundLine : " + preInboundLine);
        return preInboundLine;
    }


    /**
     * @return
     */
    private String getPreInboundNo(String warehouseId, String companyCodeId, String plantId, String languageId) {
        try {
            AuthToken authTokenForIDMasterService = authTokenService.getIDMasterServiceAuthToken();
            String nextRangeNumber = getNextRangeNumber(2L, companyCodeId, plantId, languageId, warehouseId, authTokenForIDMasterService.getAccess_token());
            return nextRangeNumber;
        } catch (Exception e) {
            throw new BadRequestException("Error on Number generation." + e.toString());
        }
    }

    private PreInboundHeaderEntityV2 createPreInboundHeaderV2(com.tekclover.wms.api.transaction.model.warehouse.Warehouse warehouse,
                                                              String preInboundNo, InboundIntegrationHeader inboundIntegrationHeader) throws ParseException {
        PreInboundHeaderEntityV2 preInboundHeader = new PreInboundHeaderEntityV2();
        preInboundHeader.setLanguageId(warehouse.getLanguageId());                                    // LANG_ID
        preInboundHeader.setWarehouseId(inboundIntegrationHeader.getWarehouseID());
        preInboundHeader.setCompanyCode(warehouse.getCompanyCodeId());
        preInboundHeader.setPlantId(warehouse.getPlantId());
        preInboundHeader.setRefDocNumber(inboundIntegrationHeader.getRefDocumentNo());
        preInboundHeader.setPreInboundNo(preInboundNo);                                                // PRE_IB_NO
        preInboundHeader.setReferenceDocumentType(inboundIntegrationHeader.getRefDocumentType());    // REF_DOC_TYP - Hard Coded Value "ASN"
        preInboundHeader.setInboundOrderTypeId(inboundIntegrationHeader.getInboundOrderTypeId());    // IB_ORD_TYP_ID
        preInboundHeader.setRefDocDate(inboundIntegrationHeader.getOrderReceivedOn());                // REF_DOC_DATE
        preInboundHeader.setStatusId(5L);

        statusDescription = redisService.getStatusDescription(5L, warehouse.getLanguageId());
        preInboundHeader.setStatusDescription(statusDescription);

        // V2 Code
        IDescriptionProjection description = stagingLineV2Repository.getDescription(
                String.valueOf(warehouse.getCompanyCodeId()), warehouse.getLanguageId(),
                warehouse.getPlantId(), warehouse.getWarehouseId());
        if (description != null) {
            preInboundHeader.setCompanyDescription(description.getCompanyDesc());
            preInboundHeader.setPlantDescription(description.getPlantDesc());
            preInboundHeader.setWarehouseDescription(description.getWarehouseDesc());
        }
        preInboundHeader.setMiddlewareId(inboundIntegrationHeader.getMiddlewareId());
        preInboundHeader.setMiddlewareTable(inboundIntegrationHeader.getMiddlewareTable());
//        preInboundHeader.setManufacturerFullName(inboundIntegrationHeader.getManufacturerFullName());
        preInboundHeader.setContainerNo(inboundIntegrationHeader.getContainerNo());
        preInboundHeader.setTransferOrderDate(inboundIntegrationHeader.getTransferOrderDate());
        preInboundHeader.setSourceBranchCode(inboundIntegrationHeader.getSourceBranchCode());
        preInboundHeader.setSourceCompanyCode(inboundIntegrationHeader.getSourceCompanyCode());
        preInboundHeader.setIsCompleted(inboundIntegrationHeader.getIsCompleted());
        preInboundHeader.setIsCancelled(inboundIntegrationHeader.getIsCancelled());
        preInboundHeader.setMUpdatedOn(inboundIntegrationHeader.getUpdatedOn());
        preInboundHeader.setDeletionIndicator(0L);
        preInboundHeader.setCreatedBy("MW_AMS");
        preInboundHeader.setCreatedOn(new Date());
        return preInboundHeader;
    }

    /**
     * @param preInboundHeader preInboundHeader
     * @param size size
     */
    private InboundHeaderV2 createInboundHeaderProcess(PreInboundHeaderEntityV2 preInboundHeader, long size) {
        InboundHeaderV2 inboundHeader = new InboundHeaderV2();
        BeanUtils.copyProperties(preInboundHeader, inboundHeader, CommonUtils.getNullPropertyNames(preInboundHeader));
        inboundHeader.setMiddlewareId(preInboundHeader.getMiddlewareId());
        inboundHeader.setMiddlewareTable(preInboundHeader.getMiddlewareTable());
        inboundHeader.setReferenceDocumentType(preInboundHeader.getReferenceDocumentType());
        inboundHeader.setManufacturerFullName(preInboundHeader.getManufacturerFullName());
        inboundHeader.setContainerNo(preInboundHeader.getContainerNo());
        inboundHeader.setTransferOrderDate(preInboundHeader.getTransferOrderDate());
        inboundHeader.setSourceBranchCode(preInboundHeader.getSourceBranchCode());
        inboundHeader.setSourceCompanyCode(preInboundHeader.getSourceCompanyCode());
        inboundHeader.setIsCompleted(preInboundHeader.getIsCompleted());
        inboundHeader.setIsCancelled(preInboundHeader.getIsCancelled());
        inboundHeader.setMUpdatedOn(preInboundHeader.getMUpdatedOn());
        inboundHeader.setCountOfOrderLines(size);       //count of lines
        inboundHeader.setDeletionIndicator(0L);
        inboundHeader.setCreatedBy(preInboundHeader.getCreatedBy());
        inboundHeader.setCreatedOn(preInboundHeader.getCreatedOn());
        return inboundHeader;
    }

    /**
     * To avoid Deadlock
     * @param preInboundHeader preInboundHeader
     * @return
     */
    public StagingHeaderV2 createStagingHeader(PreInboundHeaderEntityV2 preInboundHeader) {

        StagingHeaderV2 stagingHeader = new StagingHeaderV2();
        BeanUtils.copyProperties(preInboundHeader, stagingHeader, CommonUtils.getNullPropertyNames(preInboundHeader));
        // STG_NO
        AuthToken authTokenForIDMasterService = authTokenService.getIDMasterServiceAuthToken();

        long NUMBER_RANGE_CODE = 3;
        String nextRangeNumber = getNextRangeNumber(NUMBER_RANGE_CODE,
                preInboundHeader.getCompanyCode(), preInboundHeader.getPlantId(), preInboundHeader.getLanguageId(), preInboundHeader.getWarehouseId(),
                authTokenForIDMasterService.getAccess_token());
        stagingHeader.setStagingNo(nextRangeNumber);
        // GR_MTD
        stagingHeader.setGrMtd("INTEGRATION");
        stagingHeader.setContainerNo(preInboundHeader.getContainerNo());
        stagingHeader.setMiddlewareId(preInboundHeader.getMiddlewareId());
        stagingHeader.setMiddlewareTable(preInboundHeader.getMiddlewareTable());
        stagingHeader.setReferenceDocumentType(preInboundHeader.getReferenceDocumentType());
        stagingHeader.setManufacturerFullName(preInboundHeader.getManufacturerFullName());

        stagingHeader.setStatusId(14L);
        statusDescription = stagingLineV2Repository.getStatusDescription(14L, preInboundHeader.getLanguageId());
        stagingHeader.setStatusDescription(statusDescription);
        stagingHeader.setCompanyCode(preInboundHeader.getCompanyCode());
        stagingHeader.setPlantId(preInboundHeader.getPlantId());
        stagingHeader.setWarehouseId(preInboundHeader.getWarehouseId());
        stagingHeader.setTransferOrderDate(preInboundHeader.getTransferOrderDate());
        stagingHeader.setSourceBranchCode(preInboundHeader.getSourceBranchCode());
        stagingHeader.setSourceCompanyCode(preInboundHeader.getSourceCompanyCode());
        stagingHeader.setIsCompleted(preInboundHeader.getIsCompleted());
        stagingHeader.setIsCancelled(preInboundHeader.getIsCancelled());
        stagingHeader.setMUpdatedOn(preInboundHeader.getMUpdatedOn());

        stagingHeader.setCreatedBy(preInboundHeader.getCreatedBy());
        stagingHeader.setCreatedOn(preInboundHeader.getCreatedOn());
        return stagingHeader;
    }



    public List<InboundLineV2> createInboundLineProcess(List<PreInboundLineEntityV2> preInboundLineList, PreInboundHeaderEntityV2 preInboundHeader) {
        List<InboundLineV2> toBeCreatedInboundLineList = new ArrayList<>();
        for (PreInboundLineEntityV2 createdPreInboundLine : preInboundLineList) {
            InboundLineV2 inboundLine = new InboundLineV2();
            BeanUtils.copyProperties(createdPreInboundLine, inboundLine, CommonUtils.getNullPropertyNames(createdPreInboundLine));


            inboundLine.setOrderQty(createdPreInboundLine.getOrderQty());
//            inboundLine.setAcceptedQty(createdPreInboundLine.getOrderQty());
            inboundLine.setOrderUom(createdPreInboundLine.getOrderUom());
            inboundLine.setDescription(createdPreInboundLine.getItemDescription());
            inboundLine.setVendorCode(createdPreInboundLine.getBusinessPartnerCode());
            inboundLine.setReferenceField4(createdPreInboundLine.getReferenceField4());
            inboundLine.setContainerNo(createdPreInboundLine.getContainerNo());
            inboundLine.setSupplierName(createdPreInboundLine.getSupplierName());
            inboundLine.setMiddlewareId(createdPreInboundLine.getMiddlewareId());
            inboundLine.setMiddlewareHeaderId(createdPreInboundLine.getMiddlewareHeaderId());
            inboundLine.setMiddlewareTable(createdPreInboundLine.getMiddlewareTable());
            inboundLine.setReferenceDocumentType(preInboundHeader.getReferenceDocumentType());
            inboundLine.setManufacturerFullName(createdPreInboundLine.getManufacturerFullName());
            inboundLine.setPurchaseOrderNumber(createdPreInboundLine.getPurchaseOrderNumber());

            inboundLine.setManufacturerCode(createdPreInboundLine.getManufacturerName());
            inboundLine.setManufacturerName(createdPreInboundLine.getManufacturerName());
            inboundLine.setExpectedArrivalDate(createdPreInboundLine.getExpectedArrivalDate());
            inboundLine.setOrderQty(createdPreInboundLine.getOrderQty());
            inboundLine.setOrderUom(createdPreInboundLine.getOrderUom());

            inboundLine.setVendorCode(createdPreInboundLine.getBusinessPartnerCode());
            inboundLine.setManufacturerPartNo(createdPreInboundLine.getManufacturerPartNo());

            inboundLine.setBranchCode(createdPreInboundLine.getBranchCode());
            inboundLine.setTransferOrderNo(createdPreInboundLine.getTransferOrderNo());
            inboundLine.setIsCompleted(createdPreInboundLine.getIsCompleted());

            inboundLine.setSourceCompanyCode(preInboundHeader.getSourceCompanyCode());
            inboundLine.setSourceBranchCode(preInboundHeader.getSourceBranchCode());

//            statusDescription = stagingLineV2Repository.getStatusDescription(24L, preInboundHeader.getLanguageId());
//            inboundLine.setStatusId(24L);
//            inboundLine.setStatusDescription(statusDescription);
            inboundLine.setDeletionIndicator(0L);
            inboundLine.setCreatedBy(preInboundHeader.getCreatedBy());
            inboundLine.setCreatedOn(preInboundHeader.getCreatedOn());
            toBeCreatedInboundLineList.add(inboundLine);
        }
        return toBeCreatedInboundLineList;
    }


    /**
     *
     * @param stockCount stock_count
     * @throws ParseException parseException
     */
     public void cycleCountOrderProcess(CycleCountHeader stockCount) throws ParseException {

         try {
             log.info("Perpetual StockCount CycleCountNo : " + stockCount.getCycleCountNo());
             PerpetualHeaderEntityV2 perpetualStockCount = perpetualHeaderService.processStockCountReceivedV2(stockCount);
             if (perpetualStockCount != null) {
                 // Updating the Processed Status
                 int cycle = cycleCountHeaderRepository.updateProcessedStatusByCycleCountNo(stockCount.getCycleCountNo(), 10L, new Date());
                 log.info("CycleCountNo : " + stockCount.getCycleCountNo() + " Processed Status Updated Count : " + cycle);
             }
         } catch (Exception e) {
             e.printStackTrace();
             log.error("Error on PerpetualStockCount processing : " + e.toString());
             // Updating the Processed Status

             int cycle = cycleCountHeaderRepository.updateProcessedStatusByCycleCountNo(stockCount.getCycleCountNo(), 100L, new Date());
             log.info("CycleCountNo : " + stockCount.getCycleCountNo() + " Processed Status Updated Count : " + cycle);

         }
     }


}
