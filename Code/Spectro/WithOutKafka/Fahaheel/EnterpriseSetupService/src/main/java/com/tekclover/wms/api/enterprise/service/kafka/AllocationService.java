package com.tekclover.wms.api.enterprise.service.kafka;


import com.tekclover.wms.api.enterprise.model.kafka.DescriptionDTO;
import com.tekclover.wms.api.enterprise.transaction.config.PropertiesConfig;
import com.tekclover.wms.api.enterprise.transaction.model.IKeyValuePair;
import com.tekclover.wms.api.enterprise.transaction.model.inbound.inventory.v2.IInventoryImpl;
import com.tekclover.wms.api.enterprise.transaction.model.inbound.inventory.v2.InventoryV2;
import com.tekclover.wms.api.enterprise.transaction.model.outbound.ordermangement.v2.OrderManagementLineV2;
import com.tekclover.wms.api.enterprise.transaction.model.outbound.preoutbound.v2.OutboundIntegrationHeaderV2;
import com.tekclover.wms.api.enterprise.transaction.model.outbound.preoutbound.v2.PreOutboundLineV2;
import com.tekclover.wms.api.enterprise.transaction.model.trans.InventoryTrans;
import com.tekclover.wms.api.enterprise.transaction.repository.InventoryTransRepository;
import com.tekclover.wms.api.enterprise.transaction.repository.InventoryV2Repository;
import com.tekclover.wms.api.enterprise.transaction.repository.OrderManagementLineV2Repository;
import com.tekclover.wms.api.enterprise.transaction.repository.StagingLineV2Repository;
import com.tekclover.wms.api.enterprise.transaction.util.CommonUtils;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.criterion.Order;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.util.Date;
import java.util.List;

@Service
@Slf4j
public class AllocationService {


    @Autowired
    PropertiesConfig propertiesConfig;

    @Autowired
    InventoryV2Repository inventoryV2Repository;

    @Autowired
    RedisService redisService;

    @Autowired
    OrderManagementLineV2Repository orderManagementLineV2Repository;

    @Autowired
    InventoryTransRepository inventoryTransRepository;

    @Autowired
    StagingLineV2Repository stagingLineV2Repository;

    String statusDescription = "";

    // OrderAllocation
    public void createOrderManagementLine(OutboundIntegrationHeaderV2 outboundIntegrationHeader, List<PreOutboundLineV2> preOutboundLineList) throws Exception{
        OrderManagementLineV2 orderManagementLine = null;
        try {
            for(PreOutboundLineV2 preOutboundLine : preOutboundLineList) {
                orderManagementLine = createOrderManagementLineV2(outboundIntegrationHeader, preOutboundLine);
            }
        } catch (Exception e) {
            e.printStackTrace();
            throw e;
        }
        log.info("orderManagementLine created---1---> : " + orderManagementLine);

    }

    /**
     * ORDERMANAGEMENTLINE TABLE
     *
     * @param outboundIntegrationHeader outboundIntegrationHeader
     * @param preOutboundLine preOutboundLine
     * @return returns OrderManagementLineV2
     */
    public OrderManagementLineV2 createOrderManagementLineV2(OutboundIntegrationHeaderV2 outboundIntegrationHeader, PreOutboundLineV2 preOutboundLine) throws ParseException {
        OrderManagementLineV2 orderManagementLine = new OrderManagementLineV2();
        BeanUtils.copyProperties(preOutboundLine, orderManagementLine, CommonUtils.getNullPropertyNames(preOutboundLine));

        orderManagementLine.setMiddlewareId(preOutboundLine.getMiddlewareId());
        orderManagementLine.setMiddlewareHeaderId(preOutboundLine.getMiddlewareHeaderId());
        orderManagementLine.setMiddlewareTable(preOutboundLine.getMiddlewareTable());
        orderManagementLine.setReferenceDocumentType(preOutboundLine.getReferenceDocumentType());
        orderManagementLine.setSalesInvoiceNumber(preOutboundLine.getSalesInvoiceNumber());
        orderManagementLine.setManufacturerName(preOutboundLine.getManufacturerName());
        orderManagementLine.setItemCode(preOutboundLine.getItemCode());
        orderManagementLine.setReferenceField1(preOutboundLine.getReferenceField1());
        orderManagementLine.setManufacturerFullName(preOutboundLine.getManufacturerFullName());
        orderManagementLine.setPickListNumber(preOutboundLine.getPickListNumber());
        orderManagementLine.setSupplierInvoiceNo(preOutboundLine.getSupplierInvoiceNo());
        orderManagementLine.setTokenNumber(preOutboundLine.getTokenNumber());
        orderManagementLine.setTargetBranchCode(preOutboundLine.getTargetBranchCode());
        orderManagementLine.setPickupCreatedBy(preOutboundLine.getCreatedBy());
        orderManagementLine.setPickupCreatedOn(new Date());

        List<String> barcode = stagingLineV2Repository.getPartnerItemBarcode(preOutboundLine.getItemCode(),
                preOutboundLine.getCompanyCodeId(),
                preOutboundLine.getPlantId(),
                preOutboundLine.getWarehouseId(),
                preOutboundLine.getManufacturerName(),
                preOutboundLine.getLanguageId());
        log.info("Barcode : " + barcode);

        if (barcode != null && !barcode.isEmpty()) {
            orderManagementLine.setBarcodeId(barcode.get(0));
            orderManagementLine.setItemBarcode(barcode.get(0));
        }

        orderManagementLine.setTransferOrderNo(preOutboundLine.getTransferOrderNo());
        orderManagementLine.setReturnOrderNo(preOutboundLine.getReturnOrderNo());
        orderManagementLine.setIsCompleted(preOutboundLine.getIsCompleted());
        orderManagementLine.setIsCancelled(preOutboundLine.getIsCancelled());

        // INV_QTY
        log.info("orderManagementLine : " + orderManagementLine);

        Long OB_ORD_TYP_ID = outboundIntegrationHeader.getOutboundOrderTypeID();
        Long BIN_CLASS_ID;

        /*
        Aakash Vinayak S (10-11-2026)
        BinClassId = 1 for all outboundOrderType as per request
         */

        if (OB_ORD_TYP_ID == 0L || OB_ORD_TYP_ID == 1L || OB_ORD_TYP_ID == 3L || OB_ORD_TYP_ID == 2L) {
            BIN_CLASS_ID = 1L;
            log.info("OrderManagementLine Allocation Process Started RefDocNo is : {} ", orderManagementLine.getRefDocNumber());
            OrderManagementLineV2 orderManagementLineV2 = updateAllocationV2(orderManagementLine, BIN_CLASS_ID, preOutboundLine.getOrderQty(), "ORDER_PLACED");
            log.info("OrderManagementLine Allocation Process Completed RefDocNo is : {} ", orderManagementLine.getRefDocNumber());
        }

//        if (OB_ORD_TYP_ID == 2L) {
//            BIN_CLASS_ID = 7L;
//            log.info("OrderManagementLine Allocation Process Started RefDocNo is : {} ", orderManagementLine.getRefDocNumber());
//            OrderManagementLineV2 orderManagementLineV2 = updateAllocationV2(orderManagementLine, BIN_CLASS_ID, preOutboundLine.getOrderQty(), "ORDER_PLACED");
//            log.info("OrderManagementLine Allocation Process Completed RefDocNo is : {} ", orderManagementLine.getRefDocNumber());
//        }

        // PROP_ST_BIN
        return orderManagementLine;
    }



    /**
     * @param orderManagementLine orderManagementLine
     * @param binClassId binClassId
     * @param ORD_QTY ORD_QTY
     * @param loginUserID loginUserID
     * @return returns OrderManagementLineV2
     */
    public OrderManagementLineV2 updateAllocationV2(OrderManagementLineV2 orderManagementLine, Long binClassId,
                                                    Double ORD_QTY, String loginUserID)  {
        // Inventory Strategy Choices
        String INV_STRATEGY = propertiesConfig.getOrderAllocationStrategyCoice();
        log.info("Allocation Strategy: " + INV_STRATEGY);
        OrderManagementLineV2 newOrderManagementLine = null;

        if (INV_STRATEGY.equalsIgnoreCase("SB_BEST_FIT")) { // SB_BEST_FIT
            log.info("SB_BEST_FIT");

            List<InventoryV2> inventoryV2List = inventoryV2Repository.findInventoryGroupByLevel(orderManagementLine.getCompanyCodeId(), orderManagementLine.getPlantId(), orderManagementLine.getLanguageId(),
                    orderManagementLine.getWarehouseId(), orderManagementLine.getItemCode(), orderManagementLine.getManufacturerName(), 1L, binClassId);

            log.info("Group By LeveId Inventory: " + inventoryV2List.size());
            if (inventoryV2List.isEmpty()) {
                return updateOrderManagementLineV2(orderManagementLine);
            }
            for (InventoryV2 stBinInventory : inventoryV2List) {
                Long STATUS_ID = 0L;
                Double ALLOC_QTY = 0D;

                /*
                 * ALLOC_QTY 1. If ORD_QTY< INV_QTY , then ALLOC_QTY = ORD_QTY. 2. If
                 * ORD_QTY>INV_QTY, then ALLOC_QTY = INV_QTY. If INV_QTY = 0, Auto fill
                 * ALLOC_QTY=0
                 */
                Double INV_QTY = stBinInventory.getInventoryQuantity();

                // INV_QTY
                orderManagementLine.setInventoryQty(INV_QTY);

                if (ORD_QTY <= INV_QTY) {
                    ALLOC_QTY = ORD_QTY;
                } else if (ORD_QTY > INV_QTY) {
                    ALLOC_QTY = INV_QTY;
                } else if (INV_QTY == 0) {
                    ALLOC_QTY = 0D;
                }
                log.info("ALLOC_QTY -----1--->: " + ALLOC_QTY);

                if (orderManagementLine.getStatusId() == 47L) {
                    try {
                        orderManagementLineV2Repository.delete(orderManagementLine);
                        log.info("--#---orderManagementLine--deleted----: " + orderManagementLine);
                    } catch (Exception e) {
                        log.info("--Error---orderManagementLine--deleted----: " + orderManagementLine);
                        e.printStackTrace();
                    }
                }

                orderManagementLine.setAllocatedQty(ALLOC_QTY);
                orderManagementLine.setReAllocatedQty(ALLOC_QTY);

                // STATUS_ID
                /* if ORD_QTY> ALLOC_QTY , then STATUS_ID is hardcoded as "42" */
                if (ORD_QTY > ALLOC_QTY) {
                    STATUS_ID = 42L;
                }

                /* if ORD_QTY=ALLOC_QTY, then STATUS_ID is hardcoded as "43" */
                if (ORD_QTY == ALLOC_QTY) {
                    STATUS_ID = 43L;
                }

                statusDescription = redisService.getStatusDescription(STATUS_ID,
                        orderManagementLine.getLanguageId());
                orderManagementLine.setStatusId(STATUS_ID);
                orderManagementLine.setStatusDescription(statusDescription);
                orderManagementLine.setReferenceField7(statusDescription);
                orderManagementLine.setPickupUpdatedBy(loginUserID);
                orderManagementLine.setPickupUpdatedOn(new Date());

                double allocatedQtyFromOrderMgmt = 0.0;

                /*
                 * Deleting current record and inserting new record (since UK is not allowing to
                 * update prop_st_bin and Pack_bar_codes columns
                 */
                newOrderManagementLine = new OrderManagementLineV2();
                BeanUtils.copyProperties(orderManagementLine, newOrderManagementLine, CommonUtils.getNullPropertyNames(orderManagementLine));

                // V2 Code
                DescriptionDTO description = redisService.getDescription(
                        orderManagementLine.getCompanyCodeId(), orderManagementLine.getLanguageId(),
                        orderManagementLine.getPlantId(), orderManagementLine.getWarehouseId());

                newOrderManagementLine.setCompanyDescription(description.getCompanyDesc());
                newOrderManagementLine.setPlantDescription(description.getPlantDesc());
                newOrderManagementLine.setWarehouseDescription(description.getWarehouseDesc());
                newOrderManagementLine.setProposedStorageBin(stBinInventory.getStorageBin());

                if (stBinInventory.getBarcodeId() != null) {
                    newOrderManagementLine.setBarcodeId(stBinInventory.getBarcodeId());
                }
                if (stBinInventory.getLevelId() != null) {
                    newOrderManagementLine.setLevelId(stBinInventory.getLevelId());
                }
                newOrderManagementLine.setProposedPackBarCode(stBinInventory.getPackBarcodes());
                newOrderManagementLine.setReferenceField2(String.valueOf(newOrderManagementLine.getInventoryQty())); // INV_QTY
                newOrderManagementLine.setReferenceField3(newOrderManagementLine.getDescription()); // Item_Text
                OrderManagementLineV2 createdOrderManagementLine = orderManagementLineV2Repository.save(newOrderManagementLine);
                log.info("--else---createdOrderManagementLine newly created------: " + createdOrderManagementLine);
                allocatedQtyFromOrderMgmt = createdOrderManagementLine.getAllocatedQty();

                if (ORD_QTY > ALLOC_QTY) {
                    ORD_QTY = ORD_QTY - ALLOC_QTY;
                }

                if (allocatedQtyFromOrderMgmt > 0) {
                    // Update Inventory table
                    double dbInventoryQty = 0;
                    double dbInvAllocatedQty = 0;

                    if (stBinInventory.getInventoryQuantity() != null) {
                        dbInventoryQty = stBinInventory.getInventoryQuantity();
                    }

                    if (stBinInventory.getAllocatedQuantity() != null) {
                        dbInvAllocatedQty = stBinInventory.getAllocatedQuantity();
                    }

                    double inventoryQty = dbInventoryQty - allocatedQtyFromOrderMgmt;
                    double allocatedQty = dbInvAllocatedQty + allocatedQtyFromOrderMgmt;

                    /*
                     * [Prod Fix: 17-08] - Discussed to make negative inventory to zero
                     */
                    // Start
                    if (inventoryQty < 0) {
                        inventoryQty = 0;
                    }
                    // End
                    stBinInventory.setInventoryQuantity(inventoryQty);
                    stBinInventory.setAllocatedQuantity(allocatedQty);
                    stBinInventory.setReferenceField4(inventoryQty + allocatedQty);
                    // Create new Inventory Record
                    InventoryV2 inventoryV2 = new InventoryV2();
                    BeanUtils.copyProperties(stBinInventory, inventoryV2,
                            CommonUtils.getNullPropertyNames(stBinInventory));
                    inventoryV2.setUpdatedOn(new Date());
                    inventoryV2.setInventoryId(Long.valueOf(System.currentTimeMillis() + "" + 2));
                    try {
                        inventoryV2 = inventoryV2Repository.save(inventoryV2);
                        log.info("-----Inventory2 created-------: " + inventoryV2);
                    } catch (Exception e) {
                        log.error("--ERROR--createInventoryNonCBMV2 ----level1--inventory--error----> :" + e.toString());
                        e.printStackTrace();

                        // Inventory Error Handling
                        InventoryTrans newInventoryTrans = new InventoryTrans();
                        BeanUtils.copyProperties(inventoryV2, newInventoryTrans, CommonUtils.getNullPropertyNames(inventoryV2));
                        newInventoryTrans.setInventoryQuantity(inventoryQty);
                        newInventoryTrans.setReRun(0L);
                        InventoryTrans inventoryTransCreated = inventoryTransRepository.save(newInventoryTrans);
                        log.error("inventoryTransCreated -------- :" + inventoryTransCreated);
                    }
                }

                if (ORD_QTY.equals(ALLOC_QTY)) {
                    log.info("ORD_QTY fully allocated: " + ORD_QTY);
                    return newOrderManagementLine; // If the Inventory satisfied the Ord_qty
                }
            }
            if(ORD_QTY !=0) {
                return updateOrderManagementLineV2(orderManagementLine);
            }
            log.info("newOrderManagementLine updated ---#--->" + newOrderManagementLine);
            return newOrderManagementLine;
        }
        log.info("newOrderManagementLine updated ---#--->" + newOrderManagementLine);
        return newOrderManagementLine;
    }



    /**
     * @param orderManagementLine orderManagementLine
     * @return
     */
    private OrderManagementLineV2 updateOrderManagementLineV2(OrderManagementLineV2 orderManagementLine) {
        orderManagementLine.setStatusId(47L);
        statusDescription = redisService.getStatusDescription(47L, orderManagementLine.getLanguageId());
        orderManagementLine.setStatusDescription(statusDescription);
        orderManagementLine.setReferenceField7(statusDescription);
        orderManagementLine.setProposedStorageBin("");
        orderManagementLine.setProposedPackBarCode("");
        orderManagementLine.setInventoryQty(0D);
        orderManagementLine.setAllocatedQty(0D);
        orderManagementLine = orderManagementLineV2Repository.save(orderManagementLine);
        log.info("orderManagementLine created: " + orderManagementLine);
        return orderManagementLine;
    }

}
