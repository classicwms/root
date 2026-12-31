package com.tekclover.wms.api.transaction.service;

import com.tekclover.wms.api.transaction.model.inbound.gr.v2.GrLineV2;
import com.tekclover.wms.api.transaction.model.inbound.v2.InboundLinePartialConfirm;
import com.tekclover.wms.api.transaction.model.outbound.pickup.v2.PickupLineV2;
import com.tekclover.wms.api.transaction.model.warehouse.inbound.WarehouseApiResponse;
import com.tekclover.wms.api.transaction.repository.GrLineV2Repository;
import com.tekclover.wms.api.transaction.repository.InboundLinePartialConfirmRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.lang.reflect.InvocationTargetException;
import java.text.ParseException;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
public class ScheduleAsyncService {

    @Autowired
    TransactionService transactionService;

    @Autowired
    InboundHeaderService inboundHeaderService;

    @Autowired
    PickupLineService pickupLineService;

    @Autowired
    InboundLinePartialConfirmRepository inboundLinePartialConfirmRepository;

    @Autowired
    GrLineService grLineService;

    @Autowired
    GrLineV2Repository grLineV2Repository;

    //-------------------------------------------------------------------Inbound---------------------------------------------------------------
    @Async("asyncTaskExecutor") // YES
    public CompletableFuture<WarehouseApiResponse> processInboundOrder() throws InterruptedException, InvocationTargetException, IllegalAccessException, ParseException{
        WarehouseApiResponse inboundOrder = transactionService.processInboundOrder();
        return CompletableFuture.completedFuture(inboundOrder);
    }

    
    //-------------------------------------------------------------------StockCount---------------------------------------------------------------
    @Async("asyncTaskExecutor") // YES
    public CompletableFuture<WarehouseApiResponse> processPerpetualStockCountOrder() throws InterruptedException, InvocationTargetException, IllegalAccessException, ParseException {
        WarehouseApiResponse perpetualStockCountOrder = transactionService.processPerpetualStockCountOrder();
        return CompletableFuture.completedFuture(perpetualStockCountOrder);
    }


    //-------------------------------------------------------------------StockAdjustment---------------------------------------------------------------
    @Async("asyncTaskExecutor") // YES
    public CompletableFuture<WarehouseApiResponse> processStockAdjustmentOrder() throws InterruptedException, InvocationTargetException, IllegalAccessException, ParseException {
        WarehouseApiResponse stockAdjustmentOrder = transactionService.processStockAdjustmentOrder();
        return CompletableFuture.completedFuture(stockAdjustmentOrder);
    }

    //-------------------------------------------------------------------Inbound-Failed-Order-------------------------------------------------------------
    @Async("asyncTaskExecutor") // YES
    public CompletableFuture<WarehouseApiResponse> processInboundFailedOrder() throws InterruptedException {
        WarehouseApiResponse inboundFailedOrder = transactionService.processInboundFailedOrder();
        return CompletableFuture.completedFuture(inboundFailedOrder);
    }

    // --------------------------------------------------------------PickUp Confirm Confirm ------------------------------------------------------
   public void pickupLineConfirmProcess() {
        log.info("PickupLine Confirm Process in Schedule ---STEP 1");
       PickupLineV2 dbPickupLine = pickupLineService.getPickUpLineV2();
       if(dbPickupLine != null) {
           pickupLineConfirm(dbPickupLine);
       }
       log.info("PickUpLine Confirm Schedule Process Completed");
   }

    @Async("asyncTaskExecutor") // YES
    public void pickupLineConfirm(PickupLineV2 dbPickupLine) {
        log.info("PickupLine Process Values : {}", dbPickupLine);
        pickupLineService.schedulePostPickupLineProcessV2(dbPickupLine);
        log.info("PickupLine Process ASYNC Completed");
    }

    // --------------------------------------------------------------InBound Partial Confirm ------------------------------------------------------
    public void inboundPartialConfirm() {
        log.info("-----scheduleInboundLinePartialConfirmation--1-->: ");
        int claimed = inboundLinePartialConfirmRepository.claimAll();
        log.info("InboundLine PartialConfirm InProcess Update Size : {} ", claimed);
        if (claimed == 0) {
            log.info("No records to process In Inbound PartialConfirm");
            return;
        }
        List<InboundLinePartialConfirm> inboundLinePartialConfirmList = inboundLinePartialConfirmRepository
                .findByStatusIdAndIsExecutedAndAcceptedQtyNot(24L, 5L, 0D);
        log.info("InboundLine PartialConfirm In Schedule value size : {} ", inboundLinePartialConfirmList.size());
        processOfInboundConfirm(inboundLinePartialConfirmList);
    }

    @Async("asyncTaskExecutor")
    public void processOfInboundConfirm(List<InboundLinePartialConfirm> inboundLinePartialConfirmList) {
        log.info("-----scheduleInboundLinePartialConfirmation--2-->: ");
        inboundHeaderService.scheduleInboundLinePartialConfirmationV2(inboundLinePartialConfirmList);
        log.info("----Schedule Inbound PartialConfirmation ASYNC Completed -->");
    }
    //----------------------------------------------------------------GrLine to PutAwayHeader Creation-----------------------------

    public void grLineCreation() {
        log.info("------------GrLine Creation In Schedule Process Started");
        int claimed = grLineV2Repository.claimGrLines();
        if (claimed == 0) {
            log.info("No records to process");
            return;
        }
        log.info("Claimed {} records", claimed);
        List<GrLineV2> lines = grLineV2Repository.findClaimedGrLines();
        log.info("GrLines List: {} ", lines);
        processOfGrLine(lines);
        log.info("------------GrLine Creation In Schedule Process Completed");
    }

    @Async("asyncTaskExecutor")
    public void processOfGrLine(List<GrLineV2> grLineV2List) {
        log.info("GrLine Process Step 1 ------------>");
        grLineService.schedulePostGRLineProcessV2(grLineV2List);
        log.info("GrLine Process ASYNC Completed");
    }


}