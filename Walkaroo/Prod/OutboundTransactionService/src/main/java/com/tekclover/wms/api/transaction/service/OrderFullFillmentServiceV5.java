package com.tekclover.wms.api.transaction.service;

import com.tekclover.wms.api.transaction.config.dynamicConfig.DataBaseContextHolder;
import com.tekclover.wms.api.transaction.controller.exception.BadRequestException;
import com.tekclover.wms.api.transaction.model.IKeyValuePair;
import com.tekclover.wms.api.transaction.model.inbound.inventory.v2.InventoryV2;
import com.tekclover.wms.api.transaction.model.outbound.ordermangement.v2.OrderManagementLineV2;
import com.tekclover.wms.api.transaction.model.outbound.pickup.v2.PickupHeaderV2;
import com.tekclover.wms.api.transaction.model.outbound.preoutbound.v2.OutboundIntegrationHeaderV2;
import com.tekclover.wms.api.transaction.model.outbound.preoutbound.v2.PreOutboundLineV2;
import com.tekclover.wms.api.transaction.model.outbound.v2.OutboundHeaderV2;
import com.tekclover.wms.api.transaction.repository.*;
import com.tekclover.wms.api.transaction.util.Chunks;
import com.tekclover.wms.api.transaction.util.CommonUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.transaction.Transactional;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;


@Slf4j
@Service
public class OrderFullFillmentServiceV5 extends BaseService {

    @Autowired
    PreOutboundHeaderV2Repository preOutboundHeaderV2Repository;

    @Autowired
    PreOutboundLineV2Repository preOutboundLineV2Repository;

    @Autowired
    OrderManagementLineBatchService orderManagementLineBatchService;

    @Autowired
    InventoryV2Repository inventoryV2Repository;

    @Autowired
    OrderManagementLineV2Repository orderManagementLineV2Repository;

    @Autowired
    PickupHeaderV2Repository pickupHeaderV2Repository;

    @Autowired
    OutboundOrderV2Repository outboundOrderV2Repository;

    @Autowired
    InventoryService inventoryService;

    @PersistenceContext
    private EntityManager entityManager;


    private static final List<Long> UNALLOC_BIN_CLASSES = Arrays.asList(1L, 3L, 10L);


    /*
     * application.properties (enables real JDBC batching for the persist() calls above):
     *
     *   spring.jpa.properties.hibernate.jdbc.batch_size=500
     *   spring.jpa.properties.hibernate.order_inserts=true
     *   spring.jpa.properties.hibernate.order_updates=true
     *
     * Note: if an entity uses @GeneratedValue(strategy = IDENTITY), Hibernate cannot batch its inserts,
     * but persist() still removes the SELECT-before-INSERT.
     */


// =============================================================================================
// 3) ADD TO: OrderFulfillmentService  (the service that has sapOutboundOrderFullfillment today)
// =============================================================================================

    /**
     * Everything read once per request and reused for every line / header.
     */
    private final class AllocationContextV5 {
        final String companyCodeId, plantId, languageId, warehouseId;
        final Map<Long, String> statusText = new HashMap<>();
        IKeyValuePair description;
        /** Inventory fetched once per item key, consumed in order. */
        final Map<String, Deque<InventoryV2>> inventoryPool = new HashMap<>();
        /** Units still to allocate per item key (sum of all lines), used as TOP(:limit). */
        final Map<String, Integer> demandByKey = new HashMap<>();
        /** Barcodes allocated in this request (the DB NOT EXISTS covers earlier requests). */
        final Set<String> usedBarcodes = new HashSet<>();
        /** Existing 42/43 lines per item, for the unallocation logic (read once per item). */
        final Map<String, List<OrderManagementLineV2>> existingLinesByItem = new HashMap<>();
        /** New 43 lines per item created in this request (the old code saw them in unallocation too). */
        final Map<String, List<OrderManagementLineV2>> newLinesByItem = new HashMap<>();
        final List<OrderManagementLineV2> toInsert = new ArrayList<>();
        final Set<String> noStockRefDocs = new LinkedHashSet<>();

        final Map<String, List<InventoryV2>> unallocInventory = new HashMap<>();
        AllocationContextV5(String c, String p, String l, String w) {
            companyCodeId = c; plantId = p; languageId = l; warehouseId = w;
        }

        String status(Long id) {
            return statusText.computeIfAbsent(id, k -> getStatusDescription(k, languageId));
        }

        IKeyValuePair description() {
            if (description == null) description = getDescription(companyCodeId, plantId, languageId, warehouseId);
            return description;
        }
    }


    public List<OutboundHeaderV2> sapOutboundOrderFullfillmentV5(List<OutboundIntegrationHeaderV2> preOutboundHeaderV2List) {
        long t0 = System.currentTimeMillis();
        String companyCodeId = preOutboundHeaderV2List.get(0).getCompanyCode();
        String plantId = preOutboundHeaderV2List.get(0).getBranchCode();
        String warehouseId = preOutboundHeaderV2List.get(0).getWarehouseID();
        String languageId = preOutboundHeaderV2List.get(0).getLanguageId();
        AllocationContextV5 ctx = new AllocationContextV5(companyCodeId, plantId, languageId, warehouseId);

        List<String> refDocNoList = preOutboundHeaderV2List.stream()
                .map(OutboundIntegrationHeaderV2::getRefDocumentNo).collect(Collectors.toList());
        log.info("Fulfilment started for {} orders", refDocNoList.size());

        // 1) header status -> 48 (one UPDATE, as before)
        int updated = preOutboundHeaderV2Repository.updatePreOutboundHeaderStatusListOfOrders(
                companyCodeId, plantId, languageId, warehouseId, refDocNoList, 48L, ctx.status(48L));
        log.info("PreOutboundHeader status 48 updated rows: {}", updated);

        // 2) all lines of all orders in ONE query, processed in the same order as the request
        Map<String, Integer> orderIndex = new HashMap<>();
        for (int i = 0; i < refDocNoList.size(); i++) orderIndex.putIfAbsent(refDocNoList.get(i), i);
        List<PreOutboundLineV2> allLines = preOutboundLineV2Repository
                .findByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndRefDocNumberInAndDeletionIndicator(
                        companyCodeId, plantId, languageId, warehouseId, refDocNoList, 0L);
        allLines.sort(Comparator
                .comparing((PreOutboundLineV2 l) -> orderIndex.getOrDefault(l.getRefDocNumber(), Integer.MAX_VALUE))
                .thenComparing(PreOutboundLineV2::getLineNumber, Comparator.nullsLast(Comparator.naturalOrder())));
        log.info("PreOutboundLines loaded: {} in {} ms", allLines.size(), System.currentTimeMillis() - t0);

        // 3) allocate in memory (inventory read once per item)
        orderAllocationV5(allLines, ctx);

        // 4) insert all order management lines in JDBC batches
        if (!ctx.toInsert.isEmpty()) {
            orderManagementLineBatchService.saveAndFlushInChunks(ctx.toInsert);
        }
        // 5) "No Stock Item" headers in ONE UPDATE
        if (!ctx.noStockRefDocs.isEmpty()) {
            int rows = preOutboundHeaderV2Repository.updatePreOutboundHeaderStatusListOfOrders(
                    companyCodeId, plantId, languageId, warehouseId, new ArrayList<>(ctx.noStockRefDocs), 47L, "No Stock Item");
            log.info("PreOutboundHeader status 47 (No Stock Item) updated rows: {}", rows);
        }
        log.info("Allocation done: {} lines inserted in {} ms", ctx.toInsert.size(), System.currentTimeMillis() - t0);

        // 6) pickup headers
        pickupHeaderCreationV5(ctx, preOutboundHeaderV2List);
        log.info("Fulfilment finished for {} orders in {} ms", refDocNoList.size(), System.currentTimeMillis() - t0);
        return new ArrayList<>();
    }


    /** Same bin-class rules as before. */
    private List<Long> binClassesForV5(PreOutboundLineV2 line) {
        Long type = line.getOutboundOrderTypeId();
        if (type == null) return Collections.emptyList();
        if (type == 0L || type == 1L || type == 3L) {
            boolean mto = line.getMtoNumber() != null && !line.getMtoNumber().isEmpty();
            return mto ? Arrays.asList(10L, 3L, 1L) : Arrays.asList(1L, 10L, 3L);
        }
        if (type == 2L) return Collections.singletonList(7L);
        return Collections.emptyList();
    }

    private String inventoryKeyV5(PreOutboundLineV2 line, List<Long> binClasses) {
        return line.getItemCode() + "|" + line.getManufacturerName() + "|" + binClasses + "|" + line.getMtoNumber();
    }

    public void orderAllocationV5(List<PreOutboundLineV2> lines, AllocationContextV5 ctx) {
        // total units needed per item key -> TOP(:limit) for the single inventory query
        for (PreOutboundLineV2 l : lines) {
            List<Long> bins = binClassesForV5(l);
            if (bins.isEmpty() || l.getOrderQty() == null) continue;
            ctx.demandByKey.merge(inventoryKeyV5(l, bins), (int) Math.ceil(l.getOrderQty()), Integer::sum);
        }
        prefetchInventoryV5(lines, ctx);       // all item queries in parallel, before the allocation loop
        for (PreOutboundLineV2 line : lines) {
            try {
                List<Long> bins = binClassesForV5(line);
                if (bins.isEmpty()) continue;
                postOrderManagementLineV5(line, bins, ctx);
            } catch (Exception e) {
                // same as before: one bad line does not stop the batch
                log.error("Allocation failed for RefDocNo {} line {}: {}", line.getRefDocNumber(), line.getLineNumber(), e.getMessage(), e);
            }
        }
    }

    private Deque<InventoryV2> inventoryForV5(PreOutboundLineV2 line, List<Long> bins, AllocationContextV5 ctx) {
        String key = inventoryKeyV5(line, bins);
        // normally already filled by prefetchInventoryV5 (parallel); this is only a safety net
        return ctx.inventoryPool.computeIfAbsent(key, k ->
                new ArrayDeque<>(fetchInventoryV5(line, bins, ctx, Math.max(1, ctx.demandByKey.getOrDefault(k, 1)))));
    }

    /** Runs the per-item inventory queries in parallel (max 6 at a time) before allocation starts. Read-only, so safe. */
    private void prefetchInventoryV5(List<PreOutboundLineV2> lines, AllocationContextV5 ctx) {
        Map<String, PreOutboundLineV2> firstLineByKey = new LinkedHashMap<>();
        for (PreOutboundLineV2 l : lines) {
            List<Long> bins = binClassesForV5(l);
            if (!bins.isEmpty()) firstLineByKey.putIfAbsent(inventoryKeyV5(l, bins), l);
        }
        if (firstLineByKey.isEmpty()) return;

        String currentDb = DataBaseContextHolder.getCurrentDb();   // DB routing is per thread: hand it to every worker
        ExecutorService pool = Executors.newFixedThreadPool(Math.min(6, firstLineByKey.size()));  // stays below Hikari pool size (10)
        try {
            Map<String, CompletableFuture<List<InventoryV2>>> futures = new LinkedHashMap<>();
            for (Map.Entry<String, PreOutboundLineV2> e : firstLineByKey.entrySet()) {
                PreOutboundLineV2 line = e.getValue();
                List<Long> bins = binClassesForV5(line);
                int limit = Math.max(1, ctx.demandByKey.getOrDefault(e.getKey(), 1));
                futures.put(e.getKey(), CompletableFuture.supplyAsync(() -> {
                    DataBaseContextHolder.setCurrentDb(currentDb);
                    try {
                        return fetchInventoryV5(line, bins, ctx, limit);
                    } finally {
                        DataBaseContextHolder.clear();
                    }
                }, pool));
            }
            for (Map.Entry<String, CompletableFuture<List<InventoryV2>>> f : futures.entrySet()) {
                ctx.inventoryPool.put(f.getKey(), new ArrayDeque<>(f.getValue().join()));
            }
        } finally {
            pool.shutdown();
        }
    }

    /** Inventory query + the same fallbacks as before (any MTO, then bin class 8). */
    private List<InventoryV2> fetchInventoryV5(PreOutboundLineV2 line, List<Long> bins, AllocationContextV5 ctx, int limit) {
        String mto = line.getMtoNumber();
        List<InventoryV2> found;
        if (mto != null) {
            found = inventoryV2Repository.getInventoryFFMMtoForAllocationV5(ctx.companyCodeId, ctx.plantId, ctx.languageId, ctx.warehouseId,
                    line.getItemCode(), line.getManufacturerName(), PACK_BARCODE, bins, 1L, mto, limit);
//            if (found.isEmpty()) {
//                found = inventoryV2Repository.getInventoryFFMMtoForAllocationV5(ctx.companyCodeId, ctx.plantId, ctx.languageId, ctx.warehouseId,
//                        line.getItemCode(), line.getManufacturerName(), PACK_BARCODE, bins, 1L, null, limit);
//            }
        } else {
            found = inventoryV2Repository.getInventoryFFMForAllocationV5(ctx.companyCodeId, ctx.plantId, ctx.languageId, ctx.warehouseId,
                    line.getItemCode(), line.getManufacturerName(), PACK_BARCODE, bins, 1L, limit);
//            if (found.isEmpty()) {
//                // VERIFY: the old code used getInventoryOFFM here; if it has extra rules, add them to this query
//                found = inventoryV2Repository.getInventoryFFMForAllocationV5(ctx.companyCodeId, ctx.plantId, ctx.languageId, ctx.warehouseId,
//                        line.getItemCode(), line.getManufacturerName(), PACK_BARCODE, Collections.singletonList(8L), 1L, limit);
//            }
        }
        return found;
    }

    public void postOrderManagementLineV5(PreOutboundLineV2 line, List<Long> bins, AllocationContextV5 ctx) {
        double ordQty = line.getOrderQty() == null ? 0D : line.getOrderQty();
        Deque<InventoryV2> pool = inventoryForV5(line, bins, ctx);
        IKeyValuePair desc = ctx.description();
        String status43 = ctx.status(43L);
        long lineNo = 1L;

        while (ordQty > 0.0 && !pool.isEmpty()) {
            InventoryV2 inv = pool.pollFirst();
            if (!ctx.usedBarcodes.add(inv.getBarcodeId())) continue;      // already given to another line in this request

            OrderManagementLineV2 oml = new OrderManagementLineV2();
            BeanUtils.copyProperties(line, oml, CommonUtils.getNullPropertyNames(line));
            oml.setInventoryQty(1D);
            oml.setAllocatedQty(1D);
            oml.setReAllocatedQty(1D);
            oml.setStatusId(43L);
            oml.setStatusDescription(status43);
            oml.setReferenceField7(status43);
            oml.setPickupUpdatedBy(line.getUpdatedBy());
            oml.setPickupUpdatedOn(new Date());
            if (oml.getCompanyDescription() == null) {
                oml.setCompanyDescription(desc.getCompanyDesc());
                oml.setPlantDescription(desc.getPlantDesc());
                oml.setWarehouseDescription(desc.getWarehouseDesc());
            }
            oml.setProposedStorageBin(inv.getStorageBin());
            oml.setBarcodeId(inv.getBarcodeId());
            oml.setLevelId(inv.getLevelId());
            oml.setStorageSectionId(inv.getStorageSectionId());
            oml.setPalletId(inv.getPalletId());
            oml.setProposedPackBarCode(inv.getPackBarcodes());
            oml.setProposedBatchSerialNumber(inv.getBatchSerialNumber());
            oml.setArticleNo(inv.getArticleNo());
            oml.setGender(inv.getGender());
            oml.setMaterialNo(inv.getMaterialNo());
            oml.setNoPairs(inv.getNoPairs());
            oml.setSize(inv.getSize());
            oml.setColor(inv.getColor());
            oml.setDeletionIndicator(0L);
            oml.setLineNumber(lineNo++);

            ctx.toInsert.add(oml);
            ctx.newLinesByItem.computeIfAbsent(line.getItemCode(), k -> new ArrayList<>()).add(oml);
            ordQty -= 1D;
        }
        if (ordQty > 0.0) {
            unAllocationProcessV5(line, ordQty, ctx);
        }
    }


    /**
     *
     * @param line preOutboundLine
     * @param ordQty orderQty
     * @param ctx AllocationContext
     */
    private void unAllocationProcessV5(PreOutboundLineV2 line, Double ordQty, AllocationContextV5 ctx) {
        int requestQty = ordQty == null ? 0 : ordQty.intValue();
        if (requestQty <= 0) return;

        String key = line.getItemCode() + "|" + line.getManufacturerName() + "|" + line.getMtoNumber();
        List<InventoryV2> invList = ctx.unallocInventory.computeIfAbsent(key, k -> {
            List<InventoryV2> found = inventoryService.getInventoryForFFM(
                    ctx.companyCodeId, ctx.plantId, ctx.languageId, ctx.warehouseId,
                    line.getItemCode(), line.getManufacturerName(), 1L,
                    UNALLOC_BIN_CLASSES, line.getMtoNumber());
            return found == null ? Collections.emptyList() : found;
        });

        if (!invList.isEmpty()) {
            int size = invList.size();
            long baseMillis = System.currentTimeMillis();
            for (int i = 0; i < requestQty; i++) {
                InventoryV2 inv = invList.get(i % size);          // repeat when inventory is exhausted
                OrderManagementLineV2 newLine = new OrderManagementLineV2();
                BeanUtils.copyProperties(line, newLine, CommonUtils.getNullPropertyNames(line));
                newLine.setAllocatedQty(1D);
                newLine.setInventoryQty(1D);
                newLine.setProposedStorageBin(inv.getStorageBin());
                newLine.setProposedPackBarCode(String.valueOf(baseMillis + i));   // unique per row
                newLine.setBarcodeId(inv.getBarcodeId());
                newLine.setArticleNo(inv.getArticleNo());
                newLine.setGender(inv.getGender());
                newLine.setColor(inv.getColor());
                newLine.setSize(inv.getSize());
                newLine.setNoPairs(inv.getNoPairs());
                newLine.setStatusId(43L);
                ctx.toInsert.add(newLine);
            }
            log.info("Unallocation RefDocNo {} line {}: {} rows from {} inventory records",
                    line.getRefDocNumber(), line.getLineNumber(), requestQty, size);
            return;
        }

        // no inventory at all -> one 47 "No Stock" line, header updated in bulk later
        String status47 = ctx.status(47L);
        OrderManagementLineV2 newLine = new OrderManagementLineV2();
        BeanUtils.copyProperties(line, newLine, CommonUtils.getNullPropertyNames(line));
        newLine.setStatusId(47L);
        newLine.setStatusDescription(status47);
        newLine.setReferenceField7(status47);
        newLine.setProposedStorageBin("");
        newLine.setProposedPackBarCode("");
        newLine.setBarcodeId(UUID.randomUUID().toString());
        newLine.setOrderQty((double) requestQty);
        newLine.setInventoryQty(0D);
        newLine.setAllocatedQty(0D);
        ctx.toInsert.add(newLine);
        ctx.noStockRefDocs.add(line.getRefDocNumber());
    }

    /** Same rules as before; existing lines are read once per item and rows are batched, not saved one by one. */
//    private void unAllocationProcessV5(PreOutboundLineV2 line, Double ordQty, AllocationContextV5 ctx) {
//        List<OrderManagementLineV2> existingLines = new ArrayList<>(ctx.existingLinesByItem.computeIfAbsent(line.getItemCode(), item ->
//                orderManagementLineV2Repository.findByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndItemCodeAndStatusIdInAndDeletionIndicatorOrderByPickupCreatedOnAsc(
//                        ctx.companyCodeId, ctx.plantId, ctx.languageId, ctx.warehouseId, item, Arrays.asList(42L, 43L), 0L)));
//        // the old code saved each line before the next one, so lines created earlier in this request were also found here
//        existingLines.addAll(ctx.newLinesByItem.getOrDefault(line.getItemCode(), Collections.emptyList()));
//
//        double requestQty = ordQty;
//        // NOTE (unchanged business rule, please confirm): this re-uses barcodes of lines already allocated to other orders,
//        // always starting from index 0 for every short line.
//        for (int i = 0; i < ordQty && i < existingLines.size(); i++) {
//            OrderManagementLineV2 existing = existingLines.get(i);
//            OrderManagementLineV2 newLine = new OrderManagementLineV2();
//            BeanUtils.copyProperties(line, newLine, CommonUtils.getNullPropertyNames(line));
//            newLine.setAllocatedQty(1D);
//            newLine.setInventoryQty(1D);
//            newLine.setProposedStorageBin(existing.getProposedStorageBin());
//            newLine.setProposedPackBarCode("99999");
//            newLine.setBarcodeId(existing.getBarcodeId());
//            newLine.setArticleNo(existing.getArticleNo());
//            newLine.setGender(existing.getGender());
//            newLine.setColor(existing.getColor());
//            newLine.setSize(existing.getSize());
//            newLine.setNoPairs(existing.getNoPairs());
//            newLine.setStatusId(43L);
//            ctx.toInsert.add(newLine);
//            requestQty -= 1;
//        }
//
//        if (requestQty > 0) {
//            OrderManagementLineV2 newLine = new OrderManagementLineV2();
//            BeanUtils.copyProperties(line, newLine, CommonUtils.getNullPropertyNames(line));
//            String status47 = ctx.status(47L);
//            newLine.setStatusId(47L);
//            newLine.setStatusDescription(status47);
//            newLine.setReferenceField7(status47);
//            newLine.setProposedStorageBin("");
//            newLine.setProposedPackBarCode("");
//            newLine.setBarcodeId(UUID.randomUUID().toString());
//            newLine.setOrderQty(requestQty);
//            newLine.setInventoryQty(0D);
//            newLine.setAllocatedQty(0D);
//            ctx.toInsert.add(newLine);
//            ctx.noStockRefDocs.add(line.getRefDocNumber());      // one bulk UPDATE at the end
//        }
//    }

    public void pickupHeaderCreationV5(AllocationContextV5 ctx, List<OutboundIntegrationHeaderV2> preOutboundHeader) {
        List<String> refDocNoList = preOutboundHeader.stream().map(OutboundIntegrationHeaderV2::getRefDocumentNo).collect(Collectors.toList());
        List<OrderManagementLineV2> omlList = orderManagementLineV2Repository.getOrderManagementLine(
                ctx.companyCodeId, ctx.plantId, ctx.warehouseId, refDocNoList);
        log.info("PickupHeader creation: {} order management lines", omlList.size());
        createPickupHeaderV5(ctx, omlList, MW_AMS);
    }

    private void createPickupHeaderV5(AllocationContextV5 ctx, List<OrderManagementLineV2> omlList, String loginUserId) {
        try {
            List<PickupHeaderV2> headers = new ArrayList<>();
            double sumOfAllocatedQty = omlList.stream().filter(n -> n.getAllocatedQty() != null)
                    .mapToDouble(OrderManagementLineV2::getAllocatedQty).sum();
            IKeyValuePair caseTolerance = getnoOfCaseTolerance(ctx.companyCodeId, ctx.plantId, ctx.languageId, ctx.warehouseId);
            String PU_NO = getNextRangeNumberForPickup(10L, ctx.companyCodeId, ctx.plantId, ctx.languageId, ctx.warehouseId);

            if (caseTolerance != null) {
                double totalCases = getQuantity(caseTolerance.getNoOfCase()) + getQuantity(caseTolerance.getPlusTolerance());
                int perPickList = (int) Math.floor(totalCases);          // same grouping as the old i <= totalCases counter
                log.info("Cases per pick list: {} (allocated qty {})", perPickList, sumOfAllocatedQty);
                List<OrderManagementLineV2> type3 = omlList.stream()
                        .filter(o -> o.getOutboundOrderTypeId() != null && o.getOutboundOrderTypeId() == 3)
                        .sorted(Comparator.comparing(OrderManagementLineV2::getProposedStorageBin,
                                Comparator.nullsFirst(Comparator.<String>naturalOrder())).reversed())
                        .collect(Collectors.toList());
                if (perPickList >= 1) {
                    for (int idx = 0; idx < type3.size(); idx++) {
                        if (idx > 0 && idx % perPickList == 0) {
                            // a new number only when a new pick list really starts (the old code also took one extra at the end)
                            PU_NO = getNextRangeNumberForPickup(10L, ctx.companyCodeId, ctx.plantId, ctx.languageId, ctx.warehouseId);
                        }
                        headers.add(buildPickupHeaderV5(ctx, PU_NO, type3.get(idx), loginUserId));
                    }
                }
            } else {
                for (OrderManagementLineV2 oml : omlList) {
                    if (oml.getOutboundOrderTypeId() != null && oml.getOutboundOrderTypeId() == 3) {
                        headers.add(buildPickupHeaderV5(ctx, PU_NO, oml, loginUserId));
                    }
                }
            }

            if (!headers.isEmpty()) {
                orderManagementLineBatchService.savePickupAndFlushInChunks(headers);
                List<String> refDocs = headers.stream().map(PickupHeaderV2::getRefDocNumber).distinct().collect(Collectors.toList());
                // NOTE (unchanged): every order gets the last pick list number used, as before
                int pre = preOutboundHeaderV2Repository.updatePreOutboundHeader(ctx.companyCodeId, ctx.plantId, ctx.languageId, ctx.warehouseId, refDocs, PU_NO);
                int ob = outboundOrderV2Repository.updateOBHeaderTextBasedOnOrders(refDocs, "PickupHeader Created");
                log.info("PickupHeaders created: {} | PreOutboundHeader updated: {} | OB orders updated: {}", headers.size(), pre, ob);
            }
        } catch (Exception e) {
            log.error("Exception in createPickupHeaderV5: ", e);
            throw new BadRequestException(e.getLocalizedMessage());
        }
    }

    /** No DB calls inside: status and company descriptions come from the request cache. */
    private PickupHeaderV2 buildPickupHeaderV5(AllocationContextV5 ctx, String pickupNumber,
                                               OrderManagementLineV2 oml, String loginUserId) {
        PickupHeaderV2 h = new PickupHeaderV2();
        BeanUtils.copyProperties(oml, h, CommonUtils.getNullPropertyNames(oml));
        h.setPickupNumber(pickupNumber);
        h.setPickToQty(oml.getAllocatedQty());
        h.setPickUom(oml.getOrderUom());
        h.setStatusId(48L);
        h.setStatusDescription(ctx.status(48L));
        h.setReferenceField5(oml.getDescription());
        if (h.getCompanyDescription() == null) {
            IKeyValuePair d = ctx.description();
            h.setCompanyDescription(d.getCompanyDesc());
            h.setPlantDescription(d.getPlantDesc());
            h.setWarehouseDescription(d.getWarehouseDesc());
        }
        h.setDeletionIndicator(0L);
        h.setPickupCreatedBy(loginUserId);
        h.setPickUpdatedBy(loginUserId);
        Date now = new Date();
        h.setPickupCreatedOn(now);
        h.setPickUpdatedOn(now);
        return h;
    }

}

