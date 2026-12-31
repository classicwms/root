package com.tekclover.wms.api.transaction.scheduler;

import com.tekclover.wms.api.transaction.model.warehouse.inbound.WarehouseApiResponse;
import com.tekclover.wms.api.transaction.service.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.lang.reflect.InvocationTargetException;
import java.text.ParseException;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
public class BatchJobScheduler {

    @Autowired
    ScheduleAsyncService scheduleAsyncService;

    @Autowired
    GrLineService grLineService;

    //-------------------------------------------------------------------------------------------

    @Scheduled(fixedDelay = 20000)
    public void scheduleJob() throws InterruptedException, InvocationTargetException, IllegalAccessException, ParseException {

        CompletableFuture<WarehouseApiResponse> inboundOrder = scheduleAsyncService.processInboundOrder();
        CompletableFuture<WarehouseApiResponse> perpetualStockCountOrder = scheduleAsyncService.processPerpetualStockCountOrder();
        CompletableFuture<WarehouseApiResponse> stockAdjustmentOrder = scheduleAsyncService.processStockAdjustmentOrder();
        CompletableFuture<WarehouseApiResponse> inboundFailedOrder = scheduleAsyncService.processInboundFailedOrder();
    }

    @Scheduled(fixedDelay = 10000)
    public void grLineSchedule() {
        log.info("GrLine Schedule Started--------");
        scheduleAsyncService.grLineCreation();
        log.info("GrLine Schedule Completed--------");
    }

    @Scheduled(fixedDelay = 15000) // InboundLine partial Confirm
    private void scheduleInboundLinePartialConfirmation() {
        log.info("Partial Inbound Confirm Schedule Started ----------> ");
        scheduleAsyncService.inboundPartialConfirm();
        log.info("Partial Inbound Confirm Schedule Completed ----------> ");
    }

    @Scheduled(fixedDelay = 10000)
    private void scheduleInPickupLineCreation() {
        log.info("PickupLine Creation In Schedule Started ------------------>");
        scheduleAsyncService.pickupLineConfirmProcess();
        log.info("PickupLine Creation In Schedule Completed ------------------>");
    }
}